package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VitroCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Trebuie să fii conectat cu Google pentru sincronizare în cloud.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleStreamErrors(uid: String, operationType: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operationType, path)
            }
            throw error
        }

    fun observeSettings(): Flow<LauncherSettings?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/settings/profile"
        emitAll(
            userRoot(uid).collection("settings").document("profile")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(LauncherSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(uid, OperationType.GET, path)
        )
    }

    fun observeDailyThemes(): Flow<List<DailyThemeConfig>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/dailyThemes"
        emitAll(
            userRoot(uid).collection("dailyThemes")
                .snapshots()
                .map { it.toObjects(DailyThemeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeGestures(): Flow<List<GestureMapping>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/gestures"
        emitAll(
            userRoot(uid).collection("gestures")
                .snapshots()
                .map { it.toObjects(GestureMapping::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFolders(): Flow<List<AppFolder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/folders"
        emitAll(
            userRoot(uid).collection("folders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeVaultConfig(): Flow<VaultConfig?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/vault/config"
        emitAll(
            userRoot(uid).collection("vault").document("config")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(VaultConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(uid, OperationType.GET, path)
        )
    }

    fun observeSmartInsight(): Flow<SmartInsight?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/smartInsights/latest"
        emitAll(
            userRoot(uid).collection("smartInsights").document("latest")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(SmartInsight::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveSettings(settings: LauncherSettings): Result<Unit> {
        var path = "users/unauthenticated/settings/profile"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("settings").document("profile")
            path = ref.path
            val exists = ref.get().await().exists()
            val safeCols = settings.gridColumns.coerceIn(3L, 6L)
            val safeRows = settings.gridRows.coerceIn(5L, 6L)
            val safeScale = settings.iconScale.coerceIn(0.75, 1.30)
            val common = mapOf(
                "themeMode" to ThemeMode.fromRaw(settings.themeMode).name,
                "activeIconStyle" to IconStyle.fromRaw(settings.activeIconStyle).name,
                "iconPackPackage" to settings.iconPackPackage.take(200),
                "gridColumns" to safeCols,
                "gridRows" to safeRows,
                "iconScale" to safeScale,
                "batterySaverGlass" to settings.batterySaverGlass,
                "autoDailyTheme" to settings.autoDailyTheme,
                "showNotificationBadges" to settings.showNotificationBadges,
                "showSmartWidgets" to settings.showSmartWidgets,
                "showHomeLabels" to settings.showHomeLabels,
                "showSearchBar" to settings.showSearchBar,
                "dockPackages" to settings.dockPackages.take(6),
                "pinnedPackages" to settings.pinnedPackages.take(30),
                "customWallpaperUri" to settings.customWallpaperUri.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(common).await()
            } else {
                ref.set(common + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDailyTheme(theme: DailyThemeConfig): Result<Unit> {
        val docId = theme.dayOfWeek.uppercase()
        var path = "users/unauthenticated/dailyThemes/$docId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("dailyThemes").document(docId)
            path = ref.path
            val exists = ref.get().await().exists()
            val safeHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(theme.accentHex)) theme.accentHex else "#38BDF8"
            val common = mapOf(
                "dayOfWeek" to docId,
                "title" to theme.title.trim().ifBlank { "Glass" }.take(40),
                "accentHex" to safeHex,
                "glassOpacity" to theme.glassOpacity.coerceIn(0.1, 0.9),
                "blurIntensity" to theme.blurIntensity.coerceIn(0L, 32L),
                "backdropPreset" to BackdropPreset.fromRaw(theme.backdropPreset).name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(common).await()
            } else {
                ref.set(common + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveGesture(mapping: GestureMapping): Result<Unit> {
        val docId = GestureTrigger.fromRaw(mapping.trigger).name
        var path = "users/unauthenticated/gestures/$docId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("gestures").document(docId)
            path = ref.path
            val exists = ref.get().await().exists()
            val common = mapOf(
                "trigger" to docId,
                "action" to GestureAction.fromRaw(mapping.action).name,
                "enabled" to mapping.enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(common).await()
            } else {
                ref.set(common + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFolder(folderId: String, folder: AppFolder): Result<Unit> {
        val safeId = folderId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "folder_1" }
        var path = "users/unauthenticated/folders/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("folders").document(safeId)
            path = ref.path
            val exists = ref.get().await().exists()
            val common = mapOf(
                "name" to folder.name.trim().ifBlank { "Folder" }.take(40),
                "packages" to folder.packages.distinct().take(40),
                "source" to FolderSource.fromRaw(folder.source).name,
                "sortOrder" to folder.sortOrder.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(common).await()
            } else {
                ref.set(common + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        var path = "users/unauthenticated/folders/$folderId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("folders").document(folderId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVaultConfig(config: VaultConfig): Result<Unit> {
        var path = "users/unauthenticated/vault/config"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("vault").document("config")
            path = ref.path
            val exists = ref.get().await().exists()
            val common = mapOf(
                "hiddenPackages" to config.hiddenPackages.distinct().take(80),
                "lockedPackages" to config.lockedPackages.distinct().take(80),
                "requireBiometric" to config.requireBiometric,
                "autoLockSeconds" to config.autoLockSeconds.coerceIn(0L, 600L),
                "disguiseIcon" to config.disguiseIcon,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(common).await()
            } else {
                ref.set(common + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSmartInsight(insight: SmartInsight): Result<Unit> {
        var path = "users/unauthenticated/smartInsights/latest"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("smartInsights").document("latest")
            path = ref.path
            val exists = ref.get().await().exists()
            val common = mapOf(
                "headline" to insight.headline.trim().ifBlank { "Focus" }.take(160),
                "summary" to insight.summary.trim().ifBlank { "Organizare actualizată." }.take(600),
                "focusTip" to insight.focusTip.trim().ifBlank { "Deschide aplicațiile cheie rapid." }.take(240),
                "recommendedPackages" to insight.recommendedPackages.distinct().take(12),
                "suggestedWidgetTitle" to insight.suggestedWidgetTitle.trim().ifBlank { "Ritm Zilnic" }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                ref.update(common).await()
            } else {
                ref.set(common + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
