package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.ADMIN_EMAIL_ADDRESS
import com.example.data.model.AiCreation
import com.example.data.model.ChatMessage
import com.example.data.model.ConversationSession
import com.example.data.model.FeatureConfig
import com.example.data.model.PaymentRequest
import com.example.data.model.SystemLogEntry
import com.example.data.model.THIRTY_DAYS_MILLIS
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private val ALLOWED_LANGUAGES = setOf("ENGLISH", "NEPALI", "HINDI", "JAPANESE", "AUTO")
private val ALLOWED_VOICES = setOf("FEMALE", "NEUTRAL")
private val ALLOWED_PERSONALITIES = setOf(
    "DARK_ASSISTANT",
    "FRIENDLY_GIRL",
    "SENIOR_DEV",
    "STUDY_TUTOR",
    "FILM_DIRECTOR"
)
private val ALLOWED_MODES = setOf("CHAT", "CODE", "GAMES", "IDEAS", "IMAGE", "VIDEO", "DOCS", "VOICE")
private val ALLOWED_RATIOS = setOf("1:1", "16:9", "9:16", "3:4", "4:3")
private val ALLOWED_MEDIA_TYPES = setOf("IMAGE", "VIDEO", "GAME", "CODE", "DOC")

class DarkGptRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    private fun isVerifiedAdmin(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email == ADMIN_EMAIL_ADDRESS && u.isEmailVerified
    }

    private fun todayUtcDateString(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User session changed." }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeFeatureConfig(): Flow<FeatureConfig> = flow {
        requireUserId()
        val docRef = db.collection("app_config").document("features")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        FeatureConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: FeatureConfig()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(FeatureConfig())
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        photoUrl: String?,
        preferredLanguage: String = "ENGLISH",
        voiceGender: String = "FEMALE",
        personality: String = "DARK_ASSISTANT",
        ttsEnabled: Boolean = true
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Creator" }.take(80)
            val safePhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
            val safeLang = preferredLanguage.takeIf { it in ALLOWED_LANGUAGES } ?: "ENGLISH"
            val safeVoice = voiceGender.takeIf { it in ALLOWED_VOICES } ?: "FEMALE"
            val safePersonality = personality.takeIf { it in ALLOWED_PERSONALITIES } ?: "DARK_ASSISTANT"
            val today = todayUtcDateString()

            val safeEmail = auth.currentUser?.email.orEmpty().trim().take(160)

            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("email", safeEmail)
                    put("displayName", safeName)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("preferredLanguage", safeLang)
                    put("voiceGender", safeVoice)
                    put("personality", safePersonality)
                    put("ttsEnabled", ttsEnabled)
                    put("plan", "FREE")
                    put("planExpiresAtMillis", 0L)
                    put("dailyRequestsUsed", 0L)
                    put("lastUsageDate", today)
                    put("totalRequests", 0L)
                    put("banned", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
                if (isVerifiedAdmin()) {
                    docRef.update(
                        mapOf(
                            "plan" to "PRO",
                            "planExpiresAtMillis" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val currentLastDate = existing.getString("lastUsageDate").orEmpty()
                val updates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safeEmail.isNotBlank()) put("email", safeEmail)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    if (currentLastDate != today) {
                        put("dailyRequestsUsed", 0L)
                        put("lastUsageDate", today)
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()

                val existingPlan = existing.getString("plan") ?: "FREE"
                val existingExpiry = existing.getLong("planExpiresAtMillis") ?: 0L
                if (isVerifiedAdmin() && existingPlan != "PRO") {
                    docRef.update(
                        mapOf(
                            "plan" to "PRO",
                            "planExpiresAtMillis" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (!isVerifiedAdmin() &&
                    (existingPlan == "PLUS" || existingPlan == "PRO") &&
                    existingExpiry > 0L &&
                    System.currentTimeMillis() >= existingExpiry
                ) {
                    docRef.update(
                        mapOf(
                            "plan" to "FREE",
                            "planExpiresAtMillis" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        preferredLanguage: String,
        voiceGender: String,
        personality: String,
        ttsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeLang = preferredLanguage.takeIf { it in ALLOWED_LANGUAGES } ?: "ENGLISH"
            val safeVoice = voiceGender.takeIf { it in ALLOWED_VOICES } ?: "FEMALE"
            val safePersonality = personality.takeIf { it in ALLOWED_PERSONALITIES } ?: "DARK_ASSISTANT"
            docRef.update(
                mapOf(
                    "preferredLanguage" to safeLang,
                    "voiceGender" to safeVoice,
                    "personality" to safePersonality,
                    "ttsEnabled" to ttsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun expirePlanIfNeeded(profile: UserProfile): Result<Unit> {
        var docPath = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            if (uid != profile.userId || isVerifiedAdmin()) return Result.success(Unit)
            if (profile.isPlanExpired()) {
                val docRef = db.collection("users").document(uid)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "plan" to "FREE",
                        "planExpiresAtMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkAndConsumeQuota(config: FeatureConfig): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.success(Unit)
            }
            val admin = isVerifiedAdmin()
            val banned = snap.getBoolean("banned") ?: false
            if (banned && !admin) {
                return Result.failure(IllegalStateException("This account is temporarily suspended by an administrator."))
            }

            val today = todayUtcDateString()
            val lastDate = snap.getString("lastUsageDate").orEmpty()
            val usedToday = if (lastDate == today) (snap.getLong("dailyRequestsUsed") ?: 0L) else 0L
            val total = snap.getLong("totalRequests") ?: 0L

            if (admin) {
                docRef.update(
                    mapOf(
                        "dailyRequestsUsed" to (usedToday + 1L),
                        "lastUsageDate" to today,
                        "totalRequests" to (total + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            val rawPlan = snap.getString("plan") ?: "FREE"
            val expiresAt = snap.getLong("planExpiresAtMillis") ?: 0L
            val now = System.currentTimeMillis()
            val expired = (rawPlan == "PLUS" || rawPlan == "PRO") && expiresAt > 0L && now >= expiresAt
            val effectivePlan = if (expired) "FREE" else rawPlan

            val limit = when (effectivePlan) {
                "PRO" -> config.proDailyLimit
                "PLUS" -> config.plusDailyLimit
                else -> config.freeDailyLimit
            }

            if (usedToday >= limit) {
                if (expired) {
                    docRef.update(
                        mapOf(
                            "plan" to "FREE",
                            "planExpiresAtMillis" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.failure(
                    IllegalStateException(
                        if (expired) {
                            "Your 1-month $rawPlan plan expired and switched to Free ($usedToday/$limit today). Upgrade again to continue!"
                        } else {
                            "Daily $effectivePlan plan limit reached ($usedToday/$limit requests). Upgrade to Plus or Pro for higher limits."
                        }
                    )
                )
            }

            val updates = buildMap<String, Any> {
                if (expired) {
                    put("plan", "FREE")
                    put("planExpiresAtMillis", 0L)
                }
                put("dailyRequestsUsed", usedToday + 1L)
                put("lastUsageDate", today)
                put("totalRequests", total + 1L)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChats(userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User session changed." }
        val path = "users/$userId/chats"
        emitAll(
            db.collection("users").document(userId).collection("chats")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeConversations(userId: String): Flow<List<ConversationSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User session changed." }
        val path = "users/$userId/conversations"
        emitAll(
            db.collection("users").document(userId).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConversationSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createConversation(
        conversationId: String,
        title: String,
        preview: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val safeId = conversationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            require(safeId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("conversations").document(safeId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "New Chat" }.take(120),
                    "lastMessagePreview" to preview.trim().take(240),
                    "pinned" to false,
                    "favorite" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateConversationMeta(
        conversationId: String,
        title: String? = null,
        lastMessagePreview: String? = null,
        pinned: Boolean? = null,
        favorite: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
            docPath = docRef.path
            val updates = buildMap<String, Any> {
                if (title != null) put("title", title.trim().ifBlank { "Untitled Chat" }.take(120))
                if (lastMessagePreview != null) put("lastMessagePreview", lastMessagePreview.trim().take(240))
                if (pinned != null) put("pinned", pinned)
                if (favorite != null) put("favorite", favorite)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        role: String,
        text: String,
        mode: String,
        conversationId: String? = null,
        favorite: Boolean = false
    ): Result<String> {
        var docPath = "users/unauthenticated/chats"
        return try {
            val uid = requireUserId()
            val cleanRole = if (role == "USER") "USER" else "MODEL"
            val cleanText = text.trim().ifBlank { "(empty)" }.take(12000)
            val cleanMode = mode.takeIf { it in ALLOWED_MODES } ?: "CHAT"
            val cleanConvId = conversationId?.trim()?.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")?.take(120)?.takeIf { it.isNotBlank() }
            val docRef = db.collection("users").document(uid).collection("chats").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                if (cleanConvId != null) put("conversationId", cleanConvId)
                put("role", cleanRole)
                put("text", cleanText)
                put("mode", cleanMode)
                put("favorite", favorite)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateChatMessageText(chatId: String, newText: String): Result<Unit> {
        var docPath = "users/unauthenticated/chats/$chatId"
        return try {
            val uid = requireUserId()
            require(chatId.isNotBlank())
            val cleanText = newText.trim().ifBlank { "(empty)" }.take(12000)
            val docRef = db.collection("users").document(uid).collection("chats").document(chatId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "text" to cleanText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleChatFavorite(chatId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/chats/$chatId"
        return try {
            val uid = requireUserId()
            require(chatId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("chats").document(chatId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(chatId: String): Result<Unit> {
        var docPath = "users/unauthenticated/chats/$chatId"
        return try {
            val uid = requireUserId()
            require(chatId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("chats").document(chatId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteDocumentsInBatches(docs: List<DocumentSnapshot>) {
        if (docs.isEmpty()) return
        docs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    suspend fun clearConversationMessages(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/chats"
        return try {
            val uid = requireUserId()
            path = "users/$uid/chats"
            val snapshot = db.collection("users").document(uid).collection("chats")
                .whereEqualTo("conversationId", conversationId)
                .get()
                .await()
            deleteDocumentsInBatches(snapshot.documents)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversationAndMessages(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations/$conversationId"
            clearConversationMessages(conversationId)
            db.collection("users").document(uid).collection("conversations").document(conversationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllChats(): Result<Unit> {
        var path = "users/unauthenticated/chats"
        return try {
            val uid = requireUserId()
            path = "users/$uid/chats"
            val chatsSnap = db.collection("users").document(uid).collection("chats").get().await()
            deleteDocumentsInBatches(chatsSnap.documents)
            val convsSnap = db.collection("users").document(uid).collection("conversations").get().await()
            deleteDocumentsInBatches(convsSnap.documents)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCreations(userId: String): Flow<List<AiCreation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User session changed." }
        val path = "users/$userId/creations"
        emitAll(
            db.collection("users").document(userId).collection("creations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiCreation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCreation(
        creationId: String,
        mediaType: String,
        prompt: String,
        title: String,
        aspectRatio: String,
        localFileName: String,
        sceneCount: Long,
        scriptSummary: String? = null
    ): Result<String> {
        var docPath = "users/unauthenticated/creations/$creationId"
        return try {
            val uid = requireUserId()
            val safeId = creationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            require(safeId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("creations").document(safeId)
            docPath = docRef.path

            val cleanType = mediaType.takeIf { it in ALLOWED_MEDIA_TYPES } ?: "IMAGE"
            val cleanRatio = aspectRatio.takeIf { it in ALLOWED_RATIOS } ?: "1:1"
            val cleanPrompt = prompt.trim().ifBlank { "Untitled prompt" }.take(1000)
            val cleanTitle = title.trim().ifBlank { cleanPrompt.take(48) }.take(140)
            val cleanFile = localFileName.trim().ifBlank { safeId }.take(200)
            val cleanScenes = sceneCount.coerceIn(0L, 10L)
            val cleanSummary = scriptSummary?.trim()?.take(4000)?.takeIf { it.isNotBlank() }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("mediaType", cleanType)
                put("prompt", cleanPrompt)
                put("title", cleanTitle)
                put("aspectRatio", cleanRatio)
                put("localFileName", cleanFile)
                put("sceneCount", cleanScenes)
                if (cleanSummary != null) put("scriptSummary", cleanSummary)
                put("favorite", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCreationFavorite(creationId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/creations/$creationId"
        return try {
            val uid = requireUserId()
            require(creationId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("creations").document(creationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCreation(creationId: String): Result<Unit> {
        var docPath = "users/unauthenticated/creations/$creationId"
        return try {
            val uid = requireUserId()
            require(creationId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("creations").document(creationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserFirestoreData(): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val userDoc = db.collection("users").document(uid)
            val chatsSnap = userDoc.collection("chats").get().await()
            deleteDocumentsInBatches(chatsSnap.documents)
            val convsSnap = userDoc.collection("conversations").get().await()
            deleteDocumentsInBatches(convsSnap.documents)
            val creationsSnap = userDoc.collection("creations").get().await()
            deleteDocumentsInBatches(creationsSnap.documents)
            val paySnap = db.collection("payment_requests")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            deleteDocumentsInBatches(paySnap.documents)
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- QR PAYMENT REQUESTS ---

    suspend fun submitPaymentRequest(
        planRequested: String,
        amount: Long,
        screenshotBase64: String,
        note: String,
        userName: String
    ): Result<String> {
        var docPath = "payment_requests"
        return try {
            val uid = requireUserId()
            val cleanPlan = if (planRequested == "PRO") "PRO" else "PLUS"
            val expectedAmount = if (cleanPlan == "PRO") 499L else 199L
            require(amount == expectedAmount) { "Invalid plan price." }
            require(screenshotBase64.length in 100..350_000) {
                "Invalid payment screenshot size. Please upload a clear image."
            }
            val requestId = "pay_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("payment_requests").document(requestId)
            docPath = docRef.path
            val email = auth.currentUser?.email.orEmpty().trim().take(160)
            val safeName = userName.trim().ifBlank { "Creator" }.take(80)
            val safeNote = note.trim().take(200)

            docRef.set(
                mapOf(
                    "requestId" to requestId,
                    "userId" to uid,
                    "userEmail" to email,
                    "userName" to safeName,
                    "planRequested" to cleanPlan,
                    "amount" to expectedAmount,
                    "screenshotBase64" to screenshotBase64,
                    "note" to safeNote,
                    "status" to "PENDING",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyPaymentRequests(userId: String): Flow<List<PaymentRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User session changed." }
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun logSystemEvent(feature: String, severity: String, message: String) {
        try {
            val uid = auth.currentUser?.uid ?: return
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val cleanSeverity = severity.takeIf { it in setOf("INFO", "WARN", "ERROR") } ?: "ERROR"
            db.collection("system_logs").document(logId).set(
                mapOf(
                    "userId" to uid,
                    "feature" to feature.take(60).ifBlank { "GENERAL" },
                    "severity" to cleanSeverity,
                    "message" to message.take(1000).ifBlank { "Unknown event" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    // --- ADMIN OPERATIONS (Guarded by Firestore Security Rules) ---

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSystemLogsForAdmin(): Flow<List<SystemLogEntry>> = flow {
        requireUserId()
        val path = "system_logs"
        emitAll(
            db.collection("system_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SystemLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPaymentRequestsForAdmin(): Flow<List<PaymentRequest>> = flow {
        requireUserId()
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<PaymentRequest> {
                            when (it.status) {
                                "PENDING" -> 0
                                "APPROVED" -> 1
                                else -> 2
                            }
                        }.thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun adminReviewPaymentRequest(
        request: PaymentRequest,
        approve: Boolean
    ): Result<Unit> {
        val docPath = "payment_requests/${request.requestId}"
        return try {
            requireUserId()
            require(isVerifiedAdmin()) { "Only sagartmagar05@gmail.com can approve or reject payments." }
            require(request.requestId.isNotBlank() && request.userId.isNotBlank())
            val reviewer = auth.currentUser?.email ?: ADMIN_EMAIL_ADDRESS
            val nextStatus = if (approve) "APPROVED" else "REJECTED"
            val batch = db.batch()
            val reqRef = db.collection("payment_requests").document(request.requestId)
            batch.update(
                reqRef,
                mapOf(
                    "status" to nextStatus,
                    "reviewedBy" to reviewer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val targetPlan = if (request.planRequested == "PRO") "PRO" else "PLUS"
                val userRef = db.collection("users").document(request.userId)
                batch.update(
                    userRef,
                    mapOf(
                        "plan" to targetPlan,
                        "planExpiresAtMillis" to (System.currentTimeMillis() + THIRTY_DAYS_MILLIS),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserAccess(
        targetUserId: String,
        plan: String,
        banned: Boolean
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(isVerifiedAdmin()) { "Admin privileges required." }
            require(targetUserId.isNotBlank())
            val safePlan = when (plan) {
                "PRO" -> "PRO"
                "PLUS" -> "PLUS"
                else -> "FREE"
            }
            val expiresAt = if (safePlan == "FREE") 0L else System.currentTimeMillis() + THIRTY_DAYS_MILLIS
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "plan" to safePlan,
                    "planExpiresAtMillis" to expiresAt,
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminSaveFeatureConfig(config: FeatureConfig): Result<Unit> {
        val docPath = "app_config/features"
        return try {
            requireUserId()
            require(isVerifiedAdmin()) { "Admin privileges required." }
            db.collection("app_config").document("features").set(
                mapOf(
                    "imageGenEnabled" to config.imageGenEnabled,
                    "videoGenEnabled" to config.videoGenEnabled,
                    "codeHelperEnabled" to config.codeHelperEnabled,
                    "gameCreatorEnabled" to config.gameCreatorEnabled,
                    "docToolsEnabled" to config.docToolsEnabled,
                    "freeDailyLimit" to config.freeDailyLimit.coerceIn(1L, 500L),
                    "plusDailyLimit" to config.plusDailyLimit.coerceIn(10L, 5000L),
                    "proDailyLimit" to config.proDailyLimit.coerceIn(10L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
