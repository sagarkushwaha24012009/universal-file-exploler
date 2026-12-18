package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AiSession
import com.example.data.model.ConversionPreset
import com.example.data.model.FileBookmark
import com.example.data.model.UserPreferences
import com.example.data.model.Workspace
import com.example.util.OperationType
import com.example.util.handleFirestoreError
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

class StudioRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> observeUserCollection(
        collectionName: String,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull(mapper) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkspaces(): Flow<List<Workspace>> =
        observeUserCollection("workspaces") { doc ->
            doc.toObject(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeBookmarks(): Flow<List<FileBookmark>> =
        observeUserCollection("bookmarks") { doc ->
            doc.toObject(FileBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAiSessions(): Flow<List<AiSession>> =
        observeUserCollection("aiSessions") { doc ->
            doc.toObject(AiSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observePresets(): Flow<List<ConversionPreset>> =
        observeUserCollection("presets") { doc ->
            doc.toObject(ConversionPreset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observePreferences(): Flow<UserPreferences?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/preferences/default"
        emitAll(
            db.collection("users").document(uid).collection("preferences").document("default")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createWorkspace(
        name: String,
        colorToken: String,
        description: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workspaces"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Workspace name cannot be empty." }
            val safeColor = if (colorToken in setOf("CORAL", "TEAL", "YELLOW", "INK")) colorToken else "CORAL"
            val docRef = db.collection("users").document(uid).collection("workspaces").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "colorToken" to safeColor,
                "description" to description.trim().take(300),
                "pinnedCount" to 0L,
                "itemUris" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun pinUriToWorkspace(workspace: Workspace, uriString: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workspaces/${workspace.id}"
        return try {
            val uid = requireUserId()
            require(workspace.id.isNotBlank()) { "Invalid workspace ID." }
            val safeUri = uriString.take(512)
            val updatedUris = (workspace.itemUris + safeUri).distinct().take(50)
            val docRef = db.collection("users").document(uid).collection("workspaces").document(workspace.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "itemUris" to updatedUris,
                    "pinnedCount" to updatedUris.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkspace(workspaceId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workspaces/$workspaceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("workspaces").document(workspaceId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(bookmark: FileBookmark): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("bookmarks")
            val existingId = bookmark.id.takeIf { it.isNotBlank() }
            if (existingId != null) {
                val docRef = col.document(existingId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "displayName" to bookmark.displayName.take(160).ifBlank { "file" },
                        "extension" to bookmark.extension.take(24),
                        "mimeType" to bookmark.mimeType.take(120),
                        "departmentId" to bookmark.departmentId.take(48).ifBlank { "system" },
                        "uriString" to bookmark.uriString.take(1024),
                        "sizeBytes" to bookmark.sizeBytes.coerceAtLeast(0L),
                        "sha256Hex" to bookmark.sha256Hex.take(64),
                        "tags" to bookmark.tags.take(10).map { it.take(40) },
                        "note" to bookmark.note.take(500),
                        "favorite" to bookmark.favorite,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to bookmark.displayName.take(160).ifBlank { "file" },
                        "extension" to bookmark.extension.take(24),
                        "mimeType" to bookmark.mimeType.take(120),
                        "departmentId" to bookmark.departmentId.take(48).ifBlank { "system" },
                        "uriString" to bookmark.uriString.take(1024),
                        "sizeBytes" to bookmark.sizeBytes.coerceAtLeast(0L),
                        "sha256Hex" to bookmark.sha256Hex.take(64),
                        "tags" to bookmark.tags.take(10).map { it.take(40) },
                        "note" to bookmark.note.take(500),
                        "favorite" to bookmark.favorite,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(bookmarkId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(bookmarkId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiSession(
        title: String,
        contextFileName: String,
        mode: String,
        lastPrompt: String,
        lastResponse: String,
        messageCount: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aiSessions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("aiSessions").document()
            path = docRef.path
            val safeMode = if (mode in setOf("CHAT", "QUICK", "DEEP", "SUMMARIZE", "CODE", "VISION", "IMAGE_GEN")) mode else "CHAT"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(120).ifBlank { "AI Session" },
                    "contextFileName" to contextFileName.take(160),
                    "mode" to safeMode,
                    "lastPrompt" to lastPrompt.take(2000),
                    "lastResponse" to lastResponse.take(8000),
                    "messageCount" to messageCount.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiSession(sessionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aiSessions/$sessionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("aiSessions").document(sessionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createPreset(
        name: String,
        sourceCategory: String,
        targetFormat: String,
        quality: Int,
        maxDimensionPx: Int,
        stripMetadata: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/presets"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("presets").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(80).ifBlank { "Preset" },
                    "sourceCategory" to sourceCategory.take(40).ifBlank { "Images" },
                    "targetFormat" to targetFormat.take(24).ifBlank { "webp" },
                    "quality" to quality.coerceIn(1, 100).toLong(),
                    "maxDimensionPx" to maxDimensionPx.coerceIn(0, 16384).toLong(),
                    "stripMetadata" to stripMetadata,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePreset(presetId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/presets/$presetId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("presets").document(presetId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(prefs: UserPreferences): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/default"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("preferences").document("default")
            path = docRef.path
            val safeView = if (prefs.defaultViewMode in setOf("GRID", "LIST")) prefs.defaultViewMode else "GRID"
            val safeAi = if (prefs.defaultAiMode in setOf("BALANCED", "QUICK", "DEEP")) prefs.defaultAiMode else "BALANCED"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "darkModeEnabled" to prefs.darkModeEnabled,
                    "highContrastBorders" to prefs.highContrastBorders,
                    "defaultViewMode" to safeView,
                    "aiConsentGranted" to prefs.aiConsentGranted,
                    "defaultAiMode" to safeAi,
                    "stripExifOnExport" to prefs.stripExifOnExport,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
