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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VitroGeminiAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class GeminiAiService {

    private val organizeSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Titlu scurt în română (max 6 cuvinte)"),
            "summary" to Schema.string(description = "Rezumat concis în română al obiceiurilor și organizării (max 2 propoziții)"),
            "focusTip" to Schema.string(description = "Sfat practic de productivitate sau autonomie baterie în română"),
            "suggestedWidgetTitle" to Schema.string(description = "Titlu scurt pentru widgetul inteligent (2-3 cuvinte)"),
            "recommendedPackages" to Schema.array(
                items = Schema.string(),
                description = "Maxim 6 nume exacte de pachete din lista oferită"
            ),
            "folders" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Nume folder scurt în română"),
                        "packages" to Schema.array(
                            items = Schema.string(),
                            description = "Nume exacte de pachete care aparțin acestui folder"
                        )
                    )
                ),
                description = "Între 2 și 5 foldere contextuale inteligente"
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
        activeNotificationCount: Int
    ): Result<AiOrganizationResult> {
        if (visibleApps.isEmpty()) {
            return Result.failure(IllegalStateException("Nu există aplicații vizibile pentru analiză."))
        }
        return try {
            val appSummary = visibleApps
                .sortedByDescending { it.habitScore }
                .take(40)
                .joinToString("\n") { app ->
                    "- ${app.label} | pkg=${app.packageName} | cat=${app.category} | score=${"%.1f".format(app.habitScore)} | notif=${app.notificationCount}"
                }

            val prompt = """
                Ești asistentul de organizare pentru launcherul Android VitroOS.
                Răspunde STRICT în limba română, concis și util.
                Ora curentă: $hourOfDay:00. Baterie: $batteryPercent%. Notificări active: $activeNotificationCount.
                Aplicații instalate (sortate după scorul local de obicei):
                $appSummary

                Grupează aplicațiile în 2-5 foldere inteligente și recomandă până la 6 aplicații pentru momentul zilei.
                Folosește EXCLUSIV valorile exacte de `pkg=` din lista de mai sus. Nu inventa pachete.
            """.trimIndent()

            val jsonRaw = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString()
            }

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
                    headline = root.optString("headline", "Ritm inteligent").take(160),
                    summary = root.optString("summary", "Aplicațiile au fost grupate după obiceiurile tale.").take(600),
                    focusTip = root.optString("focusTip", "Folosește căutarea globală pentru lansări instant.").take(240),
                    suggestedWidgetTitle = root.optString("suggestedWidgetTitle", "Focus Zilnic").take(80),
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
            Result.failure(e)
        }
    }
}
