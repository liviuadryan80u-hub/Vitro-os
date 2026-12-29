package com.example.data

import android.util.Log
import com.example.launcher.InstalledApp
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "VitroGeminiAi"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 45_000L
private val AI_STUDIO_MODELS = listOf(
    "gemini-2.5-flash",
    "gemini-2.5-flash-lite",
    "gemini-flash-latest",
    "gemini-2.0-flash-lite",
    "gemini-2.0-flash"
)

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiOrganizationResult(
    val headline: String,
    val summary: String,
    val focusTip: String,
    val suggestedWidgetTitle: String,
    val recommendedPackages: List<String>,
    val folders: List<AiFolderSuggestion>
)

data class AiFolderSuggestion(
    val name: String,
    val packages: List<String>
)

data class AiPersonalizationResult(
    val themeMode: String,
    val activeIconStyle: String,
    val gridColumns: Long,
    val iconScale: Double,
    val showHomeLabels: Boolean,
    val showSearchBar: Boolean,
    val batterySaverGlass: Boolean,
    val accentHex: String,
    val glassOpacity: Double,
    val blurIntensity: Long,
    val focusProfile: String,
    val dockPackages: List<String>,
    val pinnedPackages: List<String>,
    val explanationRo: String,
    val isLocalPreset: Boolean = false
)

class GeminiAiService {

    private fun targetLanguageInstruction(langCode: String): String = when (langCode.trim().uppercase()) {
        "EN" -> "English"
        "ES" -> "Spanish (Español)"
        "FR" -> "French (Français)"
        "DE" -> "German (Deutsch)"
        "IT" -> "Italian (Italiano)"
        else -> "Romanian (limba română)"
    }

    private val organizeSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short headline in the requested language (max 6 words)"),
            "summary" to Schema.string(description = "Concise summary in the requested language about usage habits and organization (max 2 sentences)"),
            "focusTip" to Schema.string(description = "Practical productivity or battery tip in the requested language"),
            "suggestedWidgetTitle" to Schema.string(description = "Short title for the smart widget in the requested language (2-3 words)"),
            "recommendedPackages" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 exact package names from the provided list"
            ),
            "folders" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Short folder name in the requested language"),
                        "packages" to Schema.array(
                            items = Schema.string(),
                            description = "Exact package names belonging to this folder"
                        )
                    )
                ),
                description = "Between 2 and 5 contextual smart folders"
            )
        )
    )

    private fun config(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = organizeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val personalizationSchema = Schema.obj(
        properties = mapOf(
            "themeMode" to Schema.string(description = "Exact unul din: ADAPTIVE, DAY, NIGHT"),
            "activeIconStyle" to Schema.string(description = "Exact unul din: LIQUID_GLASS, FROSTED_MONO, VIVID_SQUIRCLE, MINIMAL_OUTLINE"),
            "gridColumns" to Schema.integer(description = "Numar intreg intre 3 si 6"),
            "iconScale" to Schema.double(description = "Numar intre 0.85 si 1.20"),
            "showHomeLabels" to Schema.boolean(description = "Afiseaza etichete sub iconite pe Home"),
            "showSearchBar" to Schema.boolean(description = "Afiseaza bara de cautare pe Home"),
            "batterySaverGlass" to Schema.boolean(description = "Mod economic pentru baterie"),
            "accentHex" to Schema.string(description = "Culoare hex valida #RRGGBB"),
            "glassOpacity" to Schema.double(description = "Opacitate sticla intre 0.20 si 0.75"),
            "blurIntensity" to Schema.integer(description = "Intensitate blur intre 6 si 26"),
            "focusProfile" to Schema.string(description = "Exact unul din: ALL, HOME, WORK, EVENING, DRIVE"),
            "dockPackages" to Schema.array(items = Schema.string(), description = "Maxim 4 pachete exacte din lista"),
            "pinnedPackages" to Schema.array(items = Schema.string(), description = "Maxim 12 pachete exacte din lista"),
            "explanationRo" to Schema.string(description = "Short explanation in the requested language (max 2 sentences) about these choices")
        )
    )

    private fun personalizeConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = personalizationSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires LOW (rejects MINIMAL with HTTP 400).
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = config(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = config(ThinkingLevel.MINIMAL)
        )
    }

    private val personalizePrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = personalizeConfig(ThinkingLevel.LOW)
        )
    }

    private val personalizeFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = personalizeConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .callTimeout(28, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private val verifyHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .writeTimeout(7, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private fun organizeJsonSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put("properties", JSONObject().apply {
            put("headline", JSONObject().put("type", "STRING"))
            put("summary", JSONObject().put("type", "STRING"))
            put("focusTip", JSONObject().put("type", "STRING"))
            put("suggestedWidgetTitle", JSONObject().put("type", "STRING"))
            put("recommendedPackages", JSONObject().apply {
                put("type", "ARRAY")
                put("items", JSONObject().put("type", "STRING"))
            })
            put("folders", JSONObject().apply {
                put("type", "ARRAY")
                put("items", JSONObject().apply {
                    put("type", "OBJECT")
                    put("properties", JSONObject().apply {
                        put("name", JSONObject().put("type", "STRING"))
                        put("packages", JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                        })
                    })
                    put("required", JSONArray().put("name").put("packages"))
                })
            })
        })
        put(
            "required",
            JSONArray()
                .put("headline")
                .put("summary")
                .put("focusTip")
                .put("suggestedWidgetTitle")
                .put("recommendedPackages")
                .put("folders")
        )
    }

    private fun personalizeJsonSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put("properties", JSONObject().apply {
            put("themeMode", JSONObject().put("type", "STRING"))
            put("activeIconStyle", JSONObject().put("type", "STRING"))
            put("gridColumns", JSONObject().put("type", "INTEGER"))
            put("iconScale", JSONObject().put("type", "NUMBER"))
            put("showHomeLabels", JSONObject().put("type", "BOOLEAN"))
            put("showSearchBar", JSONObject().put("type", "BOOLEAN"))
            put("batterySaverGlass", JSONObject().put("type", "BOOLEAN"))
            put("accentHex", JSONObject().put("type", "STRING"))
            put("glassOpacity", JSONObject().put("type", "NUMBER"))
            put("blurIntensity", JSONObject().put("type", "INTEGER"))
            put("focusProfile", JSONObject().put("type", "STRING"))
            put("dockPackages", JSONObject().apply {
                put("type", "ARRAY")
                put("items", JSONObject().put("type", "STRING"))
            })
            put("pinnedPackages", JSONObject().apply {
                put("type", "ARRAY")
                put("items", JSONObject().put("type", "STRING"))
            })
            put("explanationRo", JSONObject().put("type", "STRING"))
        })
        put(
            "required",
            JSONArray()
                .put("themeMode")
                .put("activeIconStyle")
                .put("gridColumns")
                .put("iconScale")
                .put("showHomeLabels")
                .put("showSearchBar")
                .put("batterySaverGlass")
                .put("accentHex")
                .put("glassOpacity")
                .put("blurIntensity")
                .put("focusProfile")
                .put("dockPackages")
                .put("pinnedPackages")
                .put("explanationRo")
        )
    }

    private fun stripMarkdownJsonFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        if (firstNewline < 0) return trimmed.removePrefix("```").removeSuffix("```").trim()
        return trimmed.substring(firstNewline + 1)
            .removeSuffix("```")
            .trim()
    }

    @Volatile
    private var discoveredModelsKey: String = ""

    @Volatile
    private var discoveredAiStudioModels: List<String> = emptyList()

    private fun discoverAiStudioModels(
        cleanKey: String,
        client: OkHttpClient = httpClient
    ): List<String> {
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=60")
            .addHeader("x-goog-api-key", cleanKey)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val apiErrMsg = try {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }
                when (resp.code) {
                    400 -> if ("api key" in apiErrMsg.lowercase() || "api_key" in apiErrMsg.lowercase() || "key not valid" in apiErrMsg.lowercase()) {
                        throw IllegalArgumentException("Cheia Google AI Studio este invalidă. Verifică să fie copiată complet.")
                    }
                    401, 403 -> throw SecurityException("Cheia nu are acces la Gemini API. Generează o cheie nouă în aistudio.google.com/apikey.")
                }
                return emptyList()
            }
            val arr = JSONObject(rawBody).optJSONArray("models") ?: return emptyList()
            val all = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").removePrefix("models/").trim()
                    val methods = obj.optJSONArray("supportedGenerationMethods")
                    var supportsGen = false
                    if (methods != null) {
                        for (j in 0 until methods.length()) {
                            if (methods.optString(j) == "generateContent") {
                                supportsGen = true
                                break
                            }
                        }
                    }
                    if (supportsGen && (name.startsWith("gemini-") || name.startsWith("gemma-3-")) &&
                        "embedding" !in name && "imagen" !in name && "veo" !in name &&
                        "tts" !in name && "robotics" !in name && "computer-use" !in name &&
                        "image" !in name && "audio" !in name && "live" !in name && "customtools" !in name &&
                        "exp" !in name
                    ) {
                        add(name)
                    }
                }
            }
            val sorted = all.sortedWith(
                compareByDescending<String> { it == "gemini-2.5-flash" }
                    .thenByDescending { it == "gemini-2.5-flash-lite" }
                    .thenByDescending { it == "gemini-flash-latest" }
                    .thenByDescending { "gemini-3" in it && "flash" in it }
                    .thenByDescending { "gemini-" in it && "flash" in it && "thinking" !in it && "preview" !in it }
                    .thenByDescending { "gemini-" in it && "flash" in it }
                    .thenByDescending { "gemini-" in it }
                    .thenByDescending { it }
            )
            discoveredModelsKey = cleanKey
            discoveredAiStudioModels = sorted
            return sorted
        }
    }

    private suspend fun callAiStudioDirect(
        apiKey: String,
        prompt: String,
        responseSchema: JSONObject?,
        maxTokens: Int,
        client: OkHttpClient = httpClient
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        var lastError: Exception? = null
        val jsonMediaType = "application/json; charset=utf-8".toMediaType()
        val rawCandidates = if (discoveredModelsKey == cleanKey && discoveredAiStudioModels.isNotEmpty()) {
            (discoveredAiStudioModels + AI_STUDIO_MODELS).distinct()
        } else {
            val live = try {
                discoverAiStudioModels(cleanKey, client)
            } catch (e: IllegalArgumentException) {
                throw e
            } catch (e: SecurityException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            (live + AI_STUDIO_MODELS).distinct()
        }
        // If structured JSON schema is required, skip Gemma models (they reject responseSchema) and pick up to 6 distinct candidates
        val baseModels = rawCandidates
            .filter { responseSchema == null || !it.startsWith("gemma-") }
            .distinctBy { it.replace(Regex("-\\d{3}$"), "") }
            .take(6)

        suspend fun tryModel(modelName: String, disableThinking: Boolean = true): String? {
            currentCoroutineContext().ensureActive()
            val isGemma = modelName.startsWith("gemma-")
            val generationConfigObj = JSONObject().apply {
                put("maxOutputTokens", maxTokens)
                put("temperature", 0.35)
                if (disableThinking && "2.5" in modelName && !isGemma) {
                    put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
                if (responseSchema != null && !isGemma) {
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                }
            }
            val bodyJson = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
                put("generationConfig", generationConfigObj)
            }.toString()

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
                .addHeader("x-goog-api-key", cleanKey)
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val respText = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val root = JSONObject(respText)
                        val candidates = root.optJSONArray("candidates")
                        val firstCandidate = candidates?.optJSONObject(0)
                        val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
                        val out = buildString {
                            if (parts != null) {
                                for (i in 0 until parts.length()) {
                                    val part = parts.optJSONObject(i) ?: continue
                                    if (!part.optBoolean("thought", false)) {
                                        append(part.optString("text"))
                                    }
                                }
                            }
                        }
                        if (out.isNotBlank()) return out
                        lastError = IllegalStateException("Modelul $modelName a returnat un răspuns gol.")
                        return null
                    }

                    val apiErrMsg = try {
                        JSONObject(respText).optJSONObject("error")?.optString("message").orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    val lower = apiErrMsg.lowercase()
                    when (response.code) {
                        400 -> {
                            if ("api key" in lower || "api_key" in lower || "key not valid" in lower) {
                                throw IllegalArgumentException("Cheia Google AI Studio este invalidă. Verifică să fie copiată corect din aistudio.google.com/apikey.")
                            }
                            if (disableThinking && "thinking" in lower) {
                                return tryModel(modelName, disableThinking = false)
                            }
                            lastError = IllegalStateException(apiErrMsg.ifBlank { "Cerere invalidă ($modelName)." })
                        }
                        401, 403 -> {
                            throw SecurityException("Cheia introdusă nu are acces la Gemini API. Generează o cheie nouă în aistudio.google.com/apikey.")
                        }
                        404, 429, 500, 502, 503, 504 -> {
                            Log.w(TAG, "AI Studio $modelName failed (${response.code}): $apiErrMsg")
                            lastError = IllegalStateException(
                                when {
                                    response.code == 429 && ("limit: 0" in lower || "limit:0" in lower) ->
                                        "Cota gratuită Google AI Studio este 0 (limit: 0) pentru acest proiect/regiune. Activează Free Tier/Billing în aistudio.google.com."
                                    response.code == 429 ->
                                        "Limită 429 ($modelName): ${apiErrMsg.replace('\n', ' ').take(150).ifBlank { "cotă atinsă" }}"
                                    else -> apiErrMsg.ifBlank { "Serviciul Gemini ($modelName) este ocupat (${response.code})." }
                                }
                            )
                        }
                        else -> {
                            lastError = IllegalStateException(apiErrMsg.ifBlank { "Eroare Gemini API (${response.code})." })
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                throw e
            } catch (e: SecurityException) {
                throw e
            } catch (e: IOException) {
                Log.w(TAG, "AI Studio network/IO error on $modelName: ${e.javaClass.simpleName}: ${e.message}", e)
                val netMsg = when (e) {
                    is java.net.SocketTimeoutException -> "Serverul Google AI Studio nu a răspuns la timp. Verifică internetul și reîncearcă."
                    is java.net.UnknownHostException -> "Nu s-a putut contacta Google AI Studio. Verifică DNS/Wi-Fi sau datele mobile."
                    else -> "Conexiune întreruptă cu Google AI Studio (${e.javaClass.simpleName}). Verifică internetul."
                }
                lastError = IOException(netMsg, e)
            }
            return null
        }

        for (modelName in baseModels) {
            tryModel(modelName)?.let { return@withContext it }
        }
        throw lastError ?: IllegalStateException("Nu s-a putut obține un răspuns de la Gemini API.")
    }

    suspend fun verifyPersonalApiKey(apiKey: String): Result<String> {
        val clean = apiKey.trim()
        if (clean.length < 20) {
            return Result.failure(IllegalArgumentException("Cheia pare prea scurtă. Copiază cheia completă din aistudio.google.com/apikey."))
        }
        return try {
            withTimeout(18_000L) {
                val liveModels = withContext(Dispatchers.IO) {
                    discoverAiStudioModels(clean, verifyHttpClient)
                }
                val activeModel = liveModels.firstOrNull() ?: AI_STUDIO_MODELS.first()
                try {
                    val reply = callAiStudioDirect(
                        apiKey = clean,
                        prompt = "Răspunde doar: OK",
                        responseSchema = null,
                        maxTokens = 8,
                        client = verifyHttpClient
                    )
                    if (reply.isNotBlank()) {
                        Result.success("Cheie Google AI Studio conectată! ($activeModel)")
                    } else if (liveModels.isNotEmpty()) {
                        Result.success("Cheie validată și salvată! ($activeModel pregătit)")
                    } else {
                        Result.failure(IllegalStateException("Răspuns gol de la Gemini API."))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IllegalArgumentException) {
                    throw e
                } catch (e: SecurityException) {
                    throw e
                } catch (e: Exception) {
                    val raw = e.localizedMessage.orEmpty()
                    val lower = raw.lowercase()
                    if (liveModels.isNotEmpty() && ("limit" in lower || "429" in lower || "cot" in lower || "quota" in lower || "ocupat" in lower)) {
                        Result.success("Cheie salvată! ($raw)")
                    } else {
                        throw e
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IOException("Verificarea cheii a expirat (18s). Verifică conexiunea Wi-Fi/4G/5G sau VPN-ul și reîncearcă."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun organizeAppsAndGenerateInsight(
        visibleApps: List<InstalledApp>,
        hourOfDay: Int,
        batteryPercent: Int,
        activeNotificationCount: Int,
        personalApiKey: String = "",
        langCode: String = "RO"
    ): Result<AiOrganizationResult> {
        val lang = langCode.trim().uppercase()
        val langName = targetLanguageInstruction(lang)
        if (visibleApps.isEmpty()) {
            return Result.failure(IllegalStateException("No visible apps available for analysis."))
        }
        return try {
            val appSummary = visibleApps
                .sortedByDescending { it.habitScore }
                .take(40)
                .joinToString("\n") { app ->
                    "- ${app.label} | pkg=${app.packageName} | cat=${app.category} | score=${"%.1f".format(app.habitScore)} | notif=${app.notificationCount}"
                }

            val prompt = """
                You are the smart organization assistant for the VitroOS Android launcher.
                Respond STRICTLY in $langName, concise and helpful.
                Every text field (headline, summary, focusTip, suggestedWidgetTitle, folder names) MUST be written in $langName.
                Current time: $hourOfDay:00. Battery: $batteryPercent%. Active notifications: $activeNotificationCount.
                Installed apps (sorted by local habit score):
                $appSummary

                Group apps into 2-5 smart folders and recommend up to 6 apps for this time of day.
                Use ONLY exact `pkg=` values from the list above. Do not invent package names.
            """.trimIndent()

            val rawOutput = if (personalApiKey.isNotBlank()) {
                callAiStudioDirect(
                    apiKey = personalApiKey,
                    prompt = prompt,
                    responseSchema = organizeJsonSchema(),
                    maxTokens = 4096
                )
            } else {
                runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buffer.append(delta)
                    }
                    buffer.toString()
                }
            }
            val jsonRaw = stripMarkdownJsonFences(rawOutput)

            if (jsonRaw.isBlank()) {
                return Result.failure(IllegalStateException("Modelul AI a returnat un răspuns gol."))
            }

            val validPackages = visibleApps.map { it.packageName }.toSet()
            val root = JSONObject(jsonRaw)
            val recArray = root.optJSONArray("recommendedPackages")
            val recommended = buildList {
                if (recArray != null) {
                    for (i in 0 until recArray.length()) {
                        val pkg = recArray.optString(i)
                        if (pkg in validPackages && pkg !in this) add(pkg)
                    }
                }
            }.take(6)

            val foldersArray = root.optJSONArray("folders")
            val folders = buildList {
                if (foldersArray != null) {
                    for (i in 0 until foldersArray.length()) {
                        val obj = foldersArray.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim().take(40)
                        val pkgsArr = obj.optJSONArray("packages") ?: continue
                        val pkgs = buildList {
                            for (j in 0 until pkgsArr.length()) {
                                val pkg = pkgsArr.optString(j)
                                if (pkg in validPackages && pkg !in this) add(pkg)
                            }
                        }.take(20)
                        if (name.isNotBlank() && pkgs.isNotEmpty()) {
                            add(AiFolderSuggestion(name, pkgs))
                        }
                    }
                }
            }.take(5)

            Result.success(
                AiOrganizationResult(
                    headline = root.optString("headline", when (lang) {
                        "EN" -> "Smart Rhythm"
                        "ES" -> "Ritmo Inteligente"
                        "FR" -> "Rythme Intelligent"
                        "DE" -> "Smarter Rhythmus"
                        "IT" -> "Ritmo Intelligente"
                        else -> "Ritm inteligent"
                    }).take(160),
                    summary = root.optString("summary", when (lang) {
                        "EN" -> "Your apps have been grouped based on your habits."
                        "ES" -> "Tus apps fueron agrupadas según tus hábitos."
                        "FR" -> "Vos applis ont été regroupées selon vos habitudes."
                        "DE" -> "Deine Apps wurden nach deinen Gewohnheiten sortiert."
                        "IT" -> "Le tue app sono state raggruppate secondo le tue abitudini."
                        else -> "Aplicațiile au fost grupate după obiceiurile tale."
                    }).take(600),
                    focusTip = root.optString("focusTip", when (lang) {
                        "EN" -> "Use global search for instant app launches."
                        "ES" -> "Usa la búsqueda global para abrir apps al instante."
                        "FR" -> "Utilisez la recherche globale pour tout ouvrir vite."
                        "DE" -> "Nutze die globale Suche für schnellen Zugriff."
                        "IT" -> "Usa la ricerca globale per aprire le app subito."
                        else -> "Folosește căutarea globală pentru lansări instant."
                    }).take(240),
                    suggestedWidgetTitle = root.optString("suggestedWidgetTitle", when (lang) {
                        "EN" -> "Daily Focus"
                        "ES" -> "Enfoque Diario"
                        "FR" -> "Focus Quotidien"
                        "DE" -> "Tagesfokus"
                        "IT" -> "Focus Giornaliero"
                        else -> "Focus Zilnic"
                    }).take(80),
                    recommendedPackages = recommended,
                    folders = folders
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini AI request timed out", e)
            Result.failure(Exception("Analiza Gemini AI a expirat. Încearcă din nou."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini AI organization failed", e)
            val rawMsg = e.localizedMessage.orEmpty()
            val friendlyError = if ("app check" in rawMsg.lowercase()) {
                Exception("Pentru Gemini AI pe telefon, adaugă cheia ta personală Google AI Studio în Setări → Sistem & Cloud, sau autorizează token-ul App Check în Firebase Console.")
            } else {
                e
            }
            Result.failure(friendlyError)
        }
    }

    suspend fun suggestPersonalizedLauncher(
        visibleApps: List<InstalledApp>,
        userPreferenceText: String,
        hourOfDay: Int,
        batteryPercent: Int,
        currentSettings: LauncherSettings,
        personalApiKey: String = "",
        langCode: String = "RO"
    ): Result<AiPersonalizationResult> {
        val langName = targetLanguageInstruction(langCode)
        if (visibleApps.isEmpty()) {
            return Result.failure(IllegalStateException("No visible apps available for personalization."))
        }
        return try {
            val appSummary = visibleApps
                .sortedByDescending { it.habitScore }
                .take(36)
                .joinToString("\n") { app ->
                    "- ${app.label} | pkg=${app.packageName} | cat=${app.category} | score=${"%.1f".format(app.habitScore)}"
                }
            val prefLine = userPreferenceText.trim().ifBlank { "Balanced optimization based on my habits" }
            val prompt = """
                You are the smart configurator for the VitroOS Android launcher.
                Respond STRICTLY in $langName using the requested JSON schema (write explanationRo in $langName).
                User preference: "$prefLine"
                Current time: $hourOfDay:00. Battery: $batteryPercent%.
                Current settings: themeMode=${currentSettings.themeMode}, iconStyle=${currentSettings.activeIconStyle}, cols=${currentSettings.gridColumns}, scale=${currentSettings.iconScale}.
                Installed apps (sorted by usage frequency):
                $appSummary

                Choose the best style, colors, grid, dock (max 4 exact pkg), and main apps (max 12 exact pkg).
                Use ONLY existing `pkg=` values from the list.
            """.trimIndent()

            val rawOutput = if (personalApiKey.isNotBlank()) {
                callAiStudioDirect(
                    apiKey = personalApiKey,
                    prompt = prompt,
                    responseSchema = personalizeJsonSchema(),
                    maxTokens = 2048
                )
            } else {
                try {
                    withTimeout(PRIMARY_TIMEOUT_MS) {
                        val buf = StringBuilder()
                        personalizePrimaryModel.generateContentStream(prompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) buf.append(delta)
                        }
                        buf.toString()
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        val buf = StringBuilder()
                        personalizeFallbackModel.generateContentStream(prompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) buf.append(delta)
                        }
                        buf.toString()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientAiFailure(e)) throw e
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        val buf = StringBuilder()
                        personalizeFallbackModel.generateContentStream(prompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) buf.append(delta)
                        }
                        buf.toString()
                    }
                }
            }
            val jsonRaw = stripMarkdownJsonFences(rawOutput)

            if (jsonRaw.isBlank()) {
                return Result.failure(IllegalStateException("Modelul AI a returnat un răspuns gol."))
            }

            val root = JSONObject(jsonRaw)
            val validPackages = visibleApps.map { it.packageName }.toSet()
            val rawAccent = root.optString("accentHex", "#38BDF8").trim()
            val safeAccent = if (Regex("^#[0-9A-Fa-f]{6}$").matches(rawAccent)) rawAccent else "#38BDF8"
            val dock = buildList {
                val arr = root.optJSONArray("dockPackages")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val p = arr.optString(i)
                        if (p in validPackages && p !in this) add(p)
                    }
                }
            }.take(4)
            val pinned = buildList {
                val arr = root.optJSONArray("pinnedPackages")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val p = arr.optString(i)
                        if (p in validPackages && p !in this) add(p)
                    }
                }
            }.take(12)

            Result.success(
                AiPersonalizationResult(
                    themeMode = ThemeMode.fromRaw(root.optString("themeMode", currentSettings.themeMode)).name,
                    activeIconStyle = IconStyle.fromRaw(root.optString("activeIconStyle", currentSettings.activeIconStyle)).name,
                    gridColumns = root.optLong("gridColumns", currentSettings.gridColumns).coerceIn(3L, 6L),
                    iconScale = root.optDouble("iconScale", currentSettings.iconScale).coerceIn(0.85, 1.20),
                    showHomeLabels = root.optBoolean("showHomeLabels", currentSettings.showHomeLabels),
                    showSearchBar = root.optBoolean("showSearchBar", currentSettings.showSearchBar),
                    batterySaverGlass = root.optBoolean("batterySaverGlass", currentSettings.batterySaverGlass),
                    accentHex = safeAccent,
                    glassOpacity = root.optDouble("glassOpacity", 0.36).coerceIn(0.20, 0.75),
                    blurIntensity = root.optLong("blurIntensity", 18L).coerceIn(6L, 26L),
                    focusProfile = com.example.launcher.FocusProfile.fromRaw(root.optString("focusProfile", "ALL")).name,
                    dockPackages = dock,
                    pinnedPackages = pinned,
                    explanationRo = root.optString("explanationRo", "Setări ajustate după obiceiurile și preferințele tale.").take(260),
                    isLocalPreset = false
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Configurarea Gemini AI a expirat. Încearcă din nou."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini personalization failed", e)
            val rawMsg = e.localizedMessage.orEmpty()
            val friendly = if ("app check" in rawMsg.lowercase()) {
                Exception("Pentru Gemini AI pe telefon, adaugă cheia ta personală Google AI Studio în Setări → Sistem & Cloud, sau autorizează token-ul App Check în Firebase Console.")
            } else {
                e
            }
            Result.failure(friendly)
        }
    }

    suspend fun askQuickQuestion(
        question: String,
        personalApiKey: String = "",
        langCode: String = "RO"
    ): Result<String> {
        val cleanQ = question.trim().take(320)
        val langName = targetLanguageInstruction(langCode)
        if (cleanQ.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a question for Gemini AI."))
        }
        return try {
            val prompt = "Answer clearly, concisely (max 3 sentences), and helpfully in $langName to the user's question:\n$cleanQ"
            val answer = if (personalApiKey.isNotBlank()) {
                callAiStudioDirect(
                    apiKey = personalApiKey,
                    prompt = prompt,
                    responseSchema = null,
                    maxTokens = 512
                )
            } else {
                val quickModel = Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite")
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    quickModel.generateContent(prompt).text.orEmpty()
                }
            }
            if (answer.isNotBlank()) Result.success(answer.trim())
            else Result.failure(IllegalStateException("Gemini AI nu a returnat un răspuns."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val rawMsg = e.localizedMessage.orEmpty()
            val friendly = if ("app check" in rawMsg.lowercase()) {
                Exception("Adaugă cheia ta Google AI Studio în Setări → Sistem & Cloud pentru întrebări directe din Căutare.")
            } else {
                e
            }
            Result.failure(friendly)
        }
    }
}
