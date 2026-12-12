package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.assistant.CameraConfigProfile
import com.example.assistant.CameraConfigProfileManager
import com.example.assistant.GeminiAssistantClient
import com.example.assistant.MediaGenerationClient
import com.example.assistant.StudioAspectRatio
import com.example.assistant.VideoStoryboard
import com.example.assistant.friendlyAiErrorMessage
import com.example.data.local.AssistantPreferences
import com.example.data.local.AssistantSettings
import com.example.data.local.ChatFontSizeOption
import com.example.data.local.MediaStorage
import com.example.data.local.ValidatedUploadFile
import com.example.data.local.VoiceGenderOption
import com.example.data.local.VoiceLocaleOption
import com.example.data.model.AiCreation
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPersonality
import com.example.data.model.ConversationSession
import com.example.data.model.FeatureConfig
import com.example.data.model.ImageStylePreset
import com.example.data.model.PaymentRequest
import com.example.data.model.StudioMode
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SystemLogEntry
import com.example.data.model.UserProfile
import com.example.data.remote.DarkGptRepository
import com.example.system.NetworkMonitor
import com.example.voice.VoiceEngine
import com.example.voice.VoiceState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data class Loading(val label: String = "Synthesizing AI image (30–60s)…") : ImageGenUiState
    data class Success(
        val creationId: String,
        val prompt: String,
        val aspectRatio: String,
        val bitmap: Bitmap
    ) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface VideoGenUiState {
    data object Idle : VideoGenUiState
    data class Generating(val stageLabel: String, val progress: Float) : VideoGenUiState
    data class Success(
        val creationId: String,
        val title: String,
        val summary: String,
        val aspectRatio: String,
        val frames: List<Bitmap>,
        val captions: List<String>,
        val narrations: List<String>
    ) : VideoGenUiState
    data class Error(val message: String) : VideoGenUiState
}

sealed interface TextToolUiState {
    data object Idle : TextToolUiState
    data object Loading : TextToolUiState
    data class Success(val title: String, val content: String) : TextToolUiState
    data class Error(val message: String) : TextToolUiState
}

sealed interface GameCreatorUiState {
    data object Idle : GameCreatorUiState
    data object Loading : GameCreatorUiState
    data class PlayableHtml(val title: String, val htmlCode: String) : GameCreatorUiState
    data class DesignBlueprint(val title: String, val content: String) : GameCreatorUiState
    data class Error(val message: String) : GameCreatorUiState
}

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

class DarkGptViewModel(
    val currentUserId: String,
    val initialDisplayName: String,
    val initialPhotoUrl: String?,
    val isAdminUser: Boolean,
    private val repository: DarkGptRepository,
    private val mediaStorage: MediaStorage,
    private val preferences: AssistantPreferences,
    private val voiceEngine: VoiceEngine,
    private val networkMonitor: NetworkMonitor,
    private val geminiClient: GeminiAssistantClient = GeminiAssistantClient(),
    private val mediaClient: MediaGenerationClient = MediaGenerationClient(),
    private val cameraProfileManager: CameraConfigProfileManager? = null
) : ViewModel() {

    val settings: StateFlow<AssistantSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AssistantSettings())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val featureConfig: StateFlow<FeatureConfig> = repository.observeFeatureConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FeatureConfig())

    val profileState: StateFlow<StreamState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, StreamState<UserProfile?>> { StreamState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(StreamState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val chatsState: StateFlow<StreamState<List<ChatMessage>>> = repository.observeChats(currentUserId)
        .map<List<ChatMessage>, StreamState<List<ChatMessage>>> { StreamState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chats", rootError)
            emit(StreamState.Error(rootError.message ?: "Failed to load chats"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val conversationsState: StateFlow<StreamState<List<ConversationSession>>> =
        repository.observeConversations(currentUserId)
            .map<List<ConversationSession>, StreamState<List<ConversationSession>>> { list ->
                val sorted = list.sortedWith(
                    compareByDescending<ConversationSession> { it.pinned }
                        .thenByDescending { it.updatedAt?.seconds ?: 0L }
                )
                StreamState.Success(sorted)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing conversations", rootError)
                emit(StreamState.Error(rootError.message ?: "Failed to load conversations"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val creationsState: StateFlow<StreamState<List<AiCreation>>> = repository.observeCreations(currentUserId)
        .map<List<AiCreation>, StreamState<List<AiCreation>>> { StreamState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing creations", rootError)
            emit(StreamState.Error(rootError.message ?: "Failed to load creations"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val myPaymentRequestsState: StateFlow<StreamState<List<PaymentRequest>>> =
        repository.observeMyPaymentRequests(currentUserId)
            .map<List<PaymentRequest>, StreamState<List<PaymentRequest>>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(StreamState.Error((firestoreError ?: error).message ?: "Failed to load payments"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val adminUsersState: StateFlow<StreamState<List<UserProfile>>> =
        (if (isAdminUser) repository.observeAllUsersForAdmin() else flowOf(emptyList()))
            .map<List<UserProfile>, StreamState<List<UserProfile>>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(StreamState.Error((firestoreError ?: error).message ?: "Failed to load users"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val adminPaymentRequestsState: StateFlow<StreamState<List<PaymentRequest>>> =
        (if (isAdminUser) repository.observeAllPaymentRequestsForAdmin() else flowOf(emptyList()))
            .map<List<PaymentRequest>, StreamState<List<PaymentRequest>>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(StreamState.Error((firestoreError ?: error).message ?: "Failed to load payment requests"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    val adminLogsState: StateFlow<StreamState<List<SystemLogEntry>>> =
        (if (isAdminUser) repository.observeSystemLogsForAdmin() else flowOf(emptyList()))
            .map<List<SystemLogEntry>, StreamState<List<SystemLogEntry>>> { StreamState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(StreamState.Error((firestoreError ?: error).message ?: "Failed to load logs"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamState.Loading)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeConversationMessages: StateFlow<List<ChatMessage>> = combine(
        chatsState,
        _activeConversationId
    ) { state, convId ->
        if (convId.isNullOrBlank()) {
            emptyList()
        } else {
            val all = (state as? StreamState.Success)?.data.orEmpty()
            all.filter { msg ->
                if (convId == LEGACY_CONV_ID) msg.conversationId.isBlank() else msg.conversationId == convId
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _activeMode = MutableStateFlow(StudioMode.CHAT)
    val activeMode: StateFlow<StudioMode> = _activeMode.asStateFlow()

    private val _showHeroGreeting = MutableStateFlow(true)
    val showHeroGreeting: StateFlow<Boolean> = _showHeroGreeting.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _videoGenState = MutableStateFlow<VideoGenUiState>(VideoGenUiState.Idle)
    val videoGenState: StateFlow<VideoGenUiState> = _videoGenState.asStateFlow()

    private val _videoAssistState = MutableStateFlow<TextToolUiState>(TextToolUiState.Idle)
    val videoAssistState: StateFlow<TextToolUiState> = _videoAssistState.asStateFlow()

    private val _codeStudioState = MutableStateFlow<TextToolUiState>(TextToolUiState.Idle)
    val codeStudioState: StateFlow<TextToolUiState> = _codeStudioState.asStateFlow()

    private val _gameCreatorState = MutableStateFlow<GameCreatorUiState>(GameCreatorUiState.Idle)
    val gameCreatorState: StateFlow<GameCreatorUiState> = _gameCreatorState.asStateFlow()

    private val _docToolsState = MutableStateFlow<TextToolUiState>(TextToolUiState.Idle)
    val docToolsState: StateFlow<TextToolUiState> = _docToolsState.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    val voiceState: StateFlow<VoiceState> = voiceEngine.voiceState
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val voiceError: StateFlow<String?> = voiceEngine.voiceError

    private val _cachedThumbnails = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val cachedThumbnails: StateFlow<Map<String, Bitmap>> = _cachedThumbnails.asStateFlow()

    private val _cameraProfiles = MutableStateFlow<List<CameraConfigProfile>>(emptyList())
    val cameraProfiles: StateFlow<List<CameraConfigProfile>> = _cameraProfiles.asStateFlow()

    private val _selectedCameraProfile = MutableStateFlow<CameraConfigProfile?>(null)
    val selectedCameraProfile: StateFlow<CameraConfigProfile?> = _selectedCameraProfile.asStateFlow()

    private var chatJob: Job? = null
    private var imageJob: Job? = null
    private var videoJob: Job? = null
    private var auxJob: Job? = null

    init {
        viewModelScope.launch {
            cameraProfileManager?.let { manager ->
                val loaded = manager.loadAllProfiles()
                _cameraProfiles.value = loaded
                if (_selectedCameraProfile.value == null) {
                    _selectedCameraProfile.value = loaded.firstOrNull()
                }
            }
        }

        viewModelScope.launch {
            val s = settings.value
            repository.ensureUserProfile(
                displayName = initialDisplayName,
                photoUrl = initialPhotoUrl,
                preferredLanguage = s.voiceLocale.firestoreKey,
                voiceGender = if (s.voiceGender == VoiceGenderOption.NEUTRAL) "NEUTRAL" else "FEMALE",
                personality = s.personality.name,
                ttsEnabled = s.ttsEnabled
            )
        }

        viewModelScope.launch {
            settings.collect { s ->
                voiceEngine.setLocale(s.voiceLocale)
                voiceEngine.setVoiceGender(s.voiceGender)
            }
        }

        // Automatically deactivate expired PLUS/PRO packages after 1 month (30 days)
        viewModelScope.launch {
            profileState.collect { state ->
                val profile = (state as? StreamState.Success)?.data ?: return@collect
                if (!isAdminUser && profile.isPlanExpired()) {
                    repository.expirePlanIfNeeded(profile)
                }
            }
        }
    }

    fun selectCameraProfile(profile: CameraConfigProfile?) {
        _selectedCameraProfile.value = profile
    }

    fun importCameraXmlProfile(uri: Uri) {
        val manager = cameraProfileManager ?: run {
            _statusToast.value = "Camera profile manager unavailable."
            return
        }
        viewModelScope.launch {
            val result = manager.importCustomXml(uri)
            result.onSuccess { imported ->
                val updated = manager.loadAllProfiles()
                _cameraProfiles.value = updated
                _selectedCameraProfile.value = updated.firstOrNull { it.id == imported.id } ?: imported
                _statusToast.value = "Added ${imported.displayName} XML tuning profile!"
            }.onFailure { err ->
                _statusToast.value = err.localizedMessage ?: "Invalid GCam/LMC XML file."
            }
        }
    }

    private fun cacheThumbnailLowRam(key: String, bitmap: Bitmap) {
        val current = _cachedThumbnails.value.toMutableMap()
        if (current.size >= 8 && !current.containsKey(key)) {
            val oldest = current.keys.firstOrNull()
            if (oldest != null) current.remove(oldest)
        }
        current[key] = bitmap
        _cachedThumbnails.value = current
    }

    private suspend fun guardFeatureAndQuota(enabledFlag: Boolean, featureName: String): Result<Unit> {
        if (!enabledFlag) {
            return Result.failure(IllegalStateException("$featureName is currently disabled by Administrator."))
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            return Result.failure(IllegalStateException("Internet connection required for $featureName."))
        }
        return repository.checkAndConsumeQuota(featureConfig.value)
    }

    suspend fun decodePickedPhoto(uri: Uri): Result<Bitmap> =
        try {
            Result.success(mediaStorage.decodePickedImageLowRam(uri))
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun validateAndReadDocument(uri: Uri): Result<ValidatedUploadFile> =
        try {
            Result.success(mediaStorage.readAndValidateDocument(uri))
        } catch (e: Exception) {
            Result.failure(e)
        }

    fun setStudioMode(mode: StudioMode, startPromptIfReady: String? = null) {
        _activeMode.value = mode
        if (!startPromptIfReady.isNullOrBlank()) {
            _showHeroGreeting.value = false
            sendChatMessage(startPromptIfReady)
        }
    }

    fun startNewChat() {
        chatJob?.cancel()
        _activeConversationId.value = null
        _streamingReply.value = null
        _isSendingChat.value = false
        _chatError.value = null
        _activeMode.value = StudioMode.CHAT
        _showHeroGreeting.value = true
    }

    fun selectConversation(conversationId: String) {
        chatJob?.cancel()
        _activeConversationId.value = conversationId
        _streamingReply.value = null
        _isSendingChat.value = false
        _chatError.value = null
        _activeMode.value = StudioMode.CHAT
        _showHeroGreeting.value = false
    }

    fun openChatView() {
        _showHeroGreeting.value = false
    }

    fun sendChatMessage(
        rawPrompt: String,
        attachedImage: Bitmap? = null,
        attachedDoc: ValidatedUploadFile? = null,
        overrideMode: StudioMode? = null
    ) {
        val text = rawPrompt.trim()
        if (text.isBlank() && attachedImage == null && attachedDoc == null) return
        val effectivePrompt = text.ifBlank {
            when {
                attachedImage != null -> "Explain this image in detail."
                attachedDoc != null -> "Summarize and explain this uploaded document."
                else -> ""
            }
        }
        val mode = overrideMode ?: _activeMode.value
        _activeMode.value = mode
        _chatError.value = null
        _showHeroGreeting.value = false

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isSendingChat.value = true
            voiceEngine.setProcessing()

            val quotaCheck = guardFeatureAndQuota(true, "AI Chat")
            if (quotaCheck.isFailure) {
                _chatError.value = quotaCheck.exceptionOrNull()?.localizedMessage
                _isSendingChat.value = false
                voiceEngine.setIdle()
                return@launch
            }

            var targetConvId = _activeConversationId.value
            val isNewConv = targetConvId.isNullOrBlank()
            if (isNewConv) {
                targetConvId = "conv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                _activeConversationId.value = targetConvId
                repository.createConversation(
                    conversationId = targetConvId,
                    title = effectivePrompt.take(48).ifBlank { "New Chat" },
                    preview = effectivePrompt.take(160)
                )
            } else if (targetConvId != LEGACY_CONV_ID) {
                repository.updateConversationMeta(
                    conversationId = targetConvId!!,
                    lastMessagePreview = effectivePrompt.take(160)
                )
            }

            val displayMsg = buildString {
                if (attachedImage != null) append("[Attached Photo] ")
                if (attachedDoc != null) append("[Document: ${attachedDoc.displayName}] ")
                append(effectivePrompt)
            }

            val saveUserResult = repository.addChatMessage(
                role = "USER",
                text = displayMsg,
                mode = mode.name,
                conversationId = targetConvId?.takeIf { it != LEGACY_CONV_ID }
            )
            if (saveUserResult.isFailure) {
                _chatError.value = saveUserResult.exceptionOrNull()?.localizedMessage
                    ?: "Could not save message."
                _isSendingChat.value = false
                voiceEngine.setIdle()
                return@launch
            }

            val existingChats = activeConversationMessages.value
            val historyPairs = existingChats.takeLast(8).map { it.isFromUser to it.text }

            val buffer = StringBuilder()
            try {
                geminiClient.streamAssistantReply(
                    userPrompt = effectivePrompt,
                    mode = mode,
                    personality = settings.value.personality,
                    preferredLanguageLabel = settings.value.voiceLocale.label,
                    historyPairs = historyPairs,
                    attachedImage = attachedImage,
                    attachedDocName = attachedDoc?.displayName,
                    attachedDocMime = attachedDoc?.mimeType,
                    attachedDocBytes = attachedDoc?.bytes
                ).collect { accumulated ->
                    buffer.clear()
                    buffer.append(accumulated)
                    _streamingReply.value = accumulated
                }

                val finalReply = buffer.toString().trim()
                _streamingReply.value = null
                if (finalReply.isNotBlank()) {
                    repository.addChatMessage(
                        role = "MODEL",
                        text = finalReply,
                        mode = mode.name,
                        conversationId = targetConvId?.takeIf { it != LEGACY_CONV_ID }
                    )
                    if (!targetConvId.isNullOrBlank() && targetConvId != LEGACY_CONV_ID) {
                        repository.updateConversationMeta(
                            conversationId = targetConvId,
                            lastMessagePreview = finalReply.take(160)
                        )
                    }
                    if (settings.value.ttsEnabled && mode != StudioMode.CODE) {
                        voiceEngine.speak(finalReply)
                    } else {
                        voiceEngine.setIdle()
                    }
                } else {
                    voiceEngine.setIdle()
                }
            } catch (e: CancellationException) {
                _streamingReply.value = null
                voiceEngine.setIdle()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat reply failed", e)
                repository.logSystemEvent("AI_CHAT", "ERROR", e.localizedMessage ?: "Chat error")
                _streamingReply.value = null
                _chatError.value = friendlyAiErrorMessage(e, "AI request failed. Please try again.")
                voiceEngine.setIdle()
            } finally {
                _isSendingChat.value = false
            }
        }
    }

    fun editUserMessageAndAsk(message: ChatMessage, updatedText: String) {
        val clean = updatedText.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            if (message.id.isNotBlank()) {
                repository.updateChatMessageText(message.id, clean)
            }
            sendChatMessage(clean)
        }
    }

    fun regenerateLastReply() {
        val lastUserPrompt = activeConversationMessages.value.lastOrNull { it.isFromUser }?.text ?: return
        sendChatMessage(lastUserPrompt)
    }

    fun toggleChatFavorite(message: ChatMessage) {
        if (message.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.toggleChatFavorite(message.id, !message.favorite)
            if (res.isFailure) _statusToast.value = "Could not update favorite."
        }
    }

    fun deleteChatMessage(message: ChatMessage) {
        if (message.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteChatMessage(message.id)
            if (res.isSuccess) {
                _statusToast.value = "Message deleted."
            } else {
                _statusToast.value = res.exceptionOrNull()?.localizedMessage ?: "Could not delete message."
            }
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val res = repository.updateConversationMeta(conversationId = conversationId, title = clean)
            _statusToast.value = if (res.isSuccess) "Renamed conversation." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleConversationPin(conv: ConversationSession) {
        if (conv.id.isBlank()) return
        viewModelScope.launch {
            repository.updateConversationMeta(conversationId = conv.id, pinned = !conv.pinned)
        }
    }

    fun toggleConversationFavorite(conv: ConversationSession) {
        if (conv.id.isBlank()) return
        viewModelScope.launch {
            repository.updateConversationMeta(conversationId = conv.id, favorite = !conv.favorite)
        }
    }

    fun clearCurrentConversation() {
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            val res = repository.clearConversationMessages(convId)
            if (res.isSuccess) {
                _streamingReply.value = null
                _showHeroGreeting.value = true
                _statusToast.value = "Conversation messages cleared."
            } else {
                _statusToast.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to clear conversation."
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val res = repository.deleteConversationAndMessages(conversationId)
            if (res.isSuccess) {
                if (_activeConversationId.value == conversationId) {
                    startNewChat()
                }
                _statusToast.value = "Conversation deleted."
            } else {
                _statusToast.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed."
            }
        }
    }

    fun exportActiveConversationText(): String {
        val msgs = activeConversationMessages.value
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return buildString {
            appendLine("# DARK GPT Conversation Export")
            appendLine()
            msgs.forEach { msg ->
                val who = if (msg.isFromUser) "You" else "DARK GPT"
                val time = msg.createdAt?.toDate()?.let { fmt.format(it) } ?: ""
                appendLine("## $who ($time)")
                appendLine(msg.text)
                appendLine()
            }
        }.trim()
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            val res = repository.clearAllChats()
            if (res.isSuccess) {
                _activeConversationId.value = null
                _showHeroGreeting.value = true
                _statusToast.value = "Chat history cleared."
            } else {
                _statusToast.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to clear chat history."
            }
        }
    }

    fun startVoiceDictation(onResult: (String) -> Unit) {
        voiceEngine.startListening(preferOffline = false) { spokenText ->
            voiceEngine.setIdle()
            onResult(spokenText)
        }
    }

    fun stopVoiceListening() = voiceEngine.stopListening()
    fun speakText(text: String) = voiceEngine.speak(text)
    fun stopSpeaking() = voiceEngine.stopSpeaking()
    fun clearVoiceError() = voiceEngine.clearError()
    fun clearChatError() { _chatError.value = null }

    // --- IMAGE STUDIO ---

    fun generateImage(prompt: String, style: ImageStylePreset, aspectRatio: StudioAspectRatio) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            _imageGenState.value = ImageGenUiState.Error("Please enter a prompt to generate an image.")
            return
        }
        imageJob?.cancel()
        imageJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.imageGenEnabled, "Image Generator")
            if (gate.isFailure) {
                _imageGenState.value = ImageGenUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            val camProfile = _selectedCameraProfile.value
            val stageTitle = if (camProfile != null) {
                "Synthesizing ${style.label} (${camProfile.displayName})…"
            } else {
                "Synthesizing ${style.label} image (30–60s)…"
            }
            _imageGenState.value = ImageGenUiState.Loading(stageTitle)
            try {
                val bitmap = mediaClient.generateImage(cleanPrompt, style, aspectRatio.ratioKey, camProfile)
                persistAndShowImage(bitmap, cleanPrompt, aspectRatio.ratioKey, cleanPrompt.take(48))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("IMAGE_GEN", "ERROR", e.localizedMessage ?: "Image failure")
                _imageGenState.value = ImageGenUiState.Error(friendlyAiErrorMessage(e, "Failed to generate image."))
            }
        }
    }

    fun editImage(inputBitmap: Bitmap, editInstruction: String, aspectRatio: StudioAspectRatio) {
        if (inputBitmap.isRecycled) {
            _imageGenState.value = ImageGenUiState.Error("Selected photo is no longer in memory. Please pick it again.")
            return
        }
        val cleanInstruction = editInstruction.trim()
        if (cleanInstruction.isBlank()) {
            _imageGenState.value = ImageGenUiState.Error("Please describe how to transform this photo.")
            return
        }
        imageJob?.cancel()
        imageJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.imageGenEnabled, "Image Editor")
            if (gate.isFailure) {
                _imageGenState.value = ImageGenUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            val camProfile = _selectedCameraProfile.value
            _imageGenState.value = ImageGenUiState.Loading(
                if (camProfile != null) "Applying edits + ${camProfile.displayName} optics…" else "Applying AI photo edits…"
            )
            try {
                val bitmap = mediaClient.editImage(inputBitmap, cleanInstruction, aspectRatio.ratioKey, camProfile)
                persistAndShowImage(bitmap, cleanInstruction, aspectRatio.ratioKey, "Edit: ${cleanInstruction.take(40)}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("IMAGE_EDIT", "ERROR", e.localizedMessage ?: "Edit failure")
                _imageGenState.value = ImageGenUiState.Error(friendlyAiErrorMessage(e, "Failed to edit image."))
            }
        }
    }

    fun removeBackground(inputBitmap: Bitmap, aspectRatio: StudioAspectRatio) {
        if (inputBitmap.isRecycled) {
            _imageGenState.value = ImageGenUiState.Error("Selected photo is no longer in memory. Please pick it again.")
            return
        }
        imageJob?.cancel()
        imageJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.imageGenEnabled, "Background Removal")
            if (gate.isFailure) {
                _imageGenState.value = ImageGenUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            _imageGenState.value = ImageGenUiState.Loading("Removing background…")
            try {
                val bitmap = mediaClient.removeBackground(inputBitmap, aspectRatio.ratioKey)
                persistAndShowImage(bitmap, "Background removed", aspectRatio.ratioKey, "Cutout Subject")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("BG_REMOVE", "ERROR", e.localizedMessage ?: "BG removal failure")
                _imageGenState.value = ImageGenUiState.Error(friendlyAiErrorMessage(e, "Background removal failed."))
            }
        }
    }

    fun enhanceImage(inputBitmap: Bitmap, aspectRatio: StudioAspectRatio) {
        if (inputBitmap.isRecycled) {
            _imageGenState.value = ImageGenUiState.Error("Selected photo is no longer in memory. Please pick it again.")
            return
        }
        imageJob?.cancel()
        imageJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.imageGenEnabled, "Image Enhancement")
            if (gate.isFailure) {
                _imageGenState.value = ImageGenUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            val camProfile = _selectedCameraProfile.value
            _imageGenState.value = ImageGenUiState.Loading(
                if (camProfile != null) "Enhancing with ${camProfile.displayName} (${camProfile.summaryBadge})…"
                else "Enhancing clarity & lighting…"
            )
            try {
                val bitmap = mediaClient.enhanceImage(inputBitmap, aspectRatio.ratioKey, camProfile)
                val title = if (camProfile != null) "Enhanced (${camProfile.displayName})" else "Enhanced Photo"
                persistAndShowImage(bitmap, "AI enhanced clarity", aspectRatio.ratioKey, title)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("IMAGE_ENHANCE", "ERROR", e.localizedMessage ?: "Enhance failure")
                _imageGenState.value = ImageGenUiState.Error(friendlyAiErrorMessage(e, "Image enhancement failed."))
            }
        }
    }

    private suspend fun persistAndShowImage(
        bitmap: Bitmap,
        prompt: String,
        ratioKey: String,
        title: String
    ) {
        val creationId = "img_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val fileName = "$creationId.png"
        mediaStorage.saveBitmap(fileName, bitmap)
        cacheThumbnailLowRam(fileName, bitmap)
        repository.addCreation(
            creationId = creationId,
            mediaType = "IMAGE",
            prompt = prompt,
            title = title,
            aspectRatio = ratioKey,
            localFileName = fileName,
            sceneCount = 1L
        )
        _imageGenState.value = ImageGenUiState.Success(
            creationId = creationId,
            prompt = prompt,
            aspectRatio = ratioKey,
            bitmap = bitmap
        )
    }

    fun saveImageToDeviceGallery(bitmap: Bitmap, title: String) {
        if (bitmap.isRecycled) {
            _statusToast.value = "Image is no longer available to save."
            return
        }
        viewModelScope.launch {
            val res = mediaStorage.saveBitmapToDeviceGallery(bitmap, title)
            _statusToast.value = res.getOrElse { it.localizedMessage ?: "Failed to save to gallery." }
        }
    }

    fun openSavedImage(creation: AiCreation) {
        viewModelScope.launch {
            val bmp = _cachedThumbnails.value[creation.localFileName]
                ?: mediaStorage.loadBitmap(creation.localFileName, 1024)
            if (bmp != null) {
                cacheThumbnailLowRam(creation.localFileName, bmp)
                _imageGenState.value = ImageGenUiState.Success(
                    creationId = creation.id.ifBlank { creation.localFileName.removeSuffix(".png") },
                    prompt = creation.prompt,
                    aspectRatio = creation.aspectRatio,
                    bitmap = bmp
                )
            } else {
                _statusToast.value = "Local image file not found."
            }
        }
    }

    // --- VIDEO STUDIO ---

    fun generateVideo(
        prompt: String,
        sceneCount: Int,
        aspectRatio: StudioAspectRatio,
        referenceBitmap: Bitmap? = null
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            _videoGenState.value = VideoGenUiState.Error("Please enter a prompt to create an AI video.")
            return
        }
        videoJob?.cancel()
        videoJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.videoGenEnabled, "Video Generator")
            if (gate.isFailure) {
                _videoGenState.value = VideoGenUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            try {
                _videoGenState.value = VideoGenUiState.Generating("Writing cinematic storyboard…", 0.12f)
                val storyboard: VideoStoryboard = geminiClient.generateVideoStoryboard(cleanPrompt, sceneCount)
                _videoGenState.value = VideoGenUiState.Generating(
                    if (referenceBitmap != null) "Animating photo into scene 1 of ${storyboard.scenes.size}…"
                    else "Rendering scene 1 of ${storyboard.scenes.size}…",
                    0.25f
                )

                val camProfile = _selectedCameraProfile.value
                val frames = mediaClient.generateVideoSceneFrames(
                    scenes = storyboard.scenes,
                    aspectRatioKey = aspectRatio.ratioKey,
                    referenceBitmap = referenceBitmap,
                    cameraProfile = camProfile,
                    onSceneCompleted = { done, total ->
                        val pct = 0.25f + (0.7f * done.toFloat() / total.toFloat())
                        val nextLabel = if (done < total) "Rendering scene ${done + 1} of $total…" else "Assembling AI reel…"
                        _videoGenState.value = VideoGenUiState.Generating(nextLabel, pct)
                    }
                )

                val creationId = "vid_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                mediaStorage.saveVideoFrames(creationId, frames)
                frames.firstOrNull()?.let { cacheThumbnailLowRam("$creationId/scene_1.png", it) }

                val summaryText = buildString {
                    appendLine(storyboard.summary)
                    storyboard.scenes.forEach { s ->
                        appendLine("${s.sceneNumber}. ${s.caption} — ${s.narrationLine}")
                    }
                }.trim()

                repository.addCreation(
                    creationId = creationId,
                    mediaType = "VIDEO",
                    prompt = cleanPrompt,
                    title = storyboard.title,
                    aspectRatio = aspectRatio.ratioKey,
                    localFileName = creationId,
                    sceneCount = frames.size.toLong(),
                    scriptSummary = summaryText
                )

                _videoGenState.value = VideoGenUiState.Success(
                    creationId = creationId,
                    title = storyboard.title,
                    summary = storyboard.summary,
                    aspectRatio = aspectRatio.ratioKey,
                    frames = frames,
                    captions = storyboard.scenes.map { it.caption },
                    narrations = storyboard.scenes.map { it.narrationLine }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("VIDEO_GEN", "ERROR", e.localizedMessage ?: "Video failed")
                _videoGenState.value = VideoGenUiState.Error(friendlyAiErrorMessage(e, "AI video synthesis failed."))
            }
        }
    }

    fun generateVideoDirectorAssist(helperType: String, prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            _videoAssistState.value = TextToolUiState.Error("Enter a topic or video idea first.")
            return
        }
        auxJob?.cancel()
        auxJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.videoGenEnabled, "Video Studio Helper")
            if (gate.isFailure) {
                _videoAssistState.value = TextToolUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            _videoAssistState.value = TextToolUiState.Loading
            try {
                val out = geminiClient.generateVideoDirectorHelper(helperType, clean)
                _videoAssistState.value = TextToolUiState.Success(helperType, out)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("VIDEO_ASSIST", "ERROR", e.localizedMessage ?: "Error")
                _videoAssistState.value = TextToolUiState.Error(friendlyAiErrorMessage(e, "Video assistant failed."))
            }
        }
    }

    fun openSavedVideo(creation: AiCreation) {
        viewModelScope.launch {
            val frames = mediaStorage.loadVideoFrames(creation.localFileName)
            if (frames.isNotEmpty()) {
                val lines = creation.scriptSummary.orEmpty().lines().drop(1).map { it.substringAfter(". ").trim() }
                val captions = frames.indices.map { idx ->
                    lines.getOrNull(idx)?.substringBefore(" — ")?.ifBlank { "Scene ${idx + 1}" } ?: "Scene ${idx + 1}"
                }
                val narrations = frames.indices.map { idx ->
                    lines.getOrNull(idx)?.substringAfter(" — ", "") ?: ""
                }
                _videoGenState.value = VideoGenUiState.Success(
                    creationId = creation.id.ifBlank { creation.localFileName },
                    title = creation.title,
                    summary = creation.scriptSummary?.lines()?.firstOrNull().orEmpty(),
                    aspectRatio = creation.aspectRatio,
                    frames = frames,
                    captions = captions,
                    narrations = narrations
                )
            } else {
                _statusToast.value = "Video frames not found locally."
            }
        }
    }

    // --- CODE HELPER ---

    fun runCodeAssistant(language: String, actionLabel: String, prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            _codeStudioState.value = TextToolUiState.Error("Enter what you want to code, explain, or debug.")
            return
        }
        auxJob?.cancel()
        auxJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.codeHelperEnabled, "Code Helper")
            if (gate.isFailure) {
                _codeStudioState.value = TextToolUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            _codeStudioState.value = TextToolUiState.Loading
            try {
                val out = geminiClient.generateCodeAssistantOutput(language, actionLabel, clean)
                val creationId = "code_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                val fileName = "$creationId.txt"
                mediaStorage.saveTextArtifact(fileName, out)
                repository.addCreation(
                    creationId = creationId,
                    mediaType = "CODE",
                    prompt = clean,
                    title = "$language • ${clean.take(40)}",
                    aspectRatio = "16:9",
                    localFileName = fileName,
                    sceneCount = 1L,
                    scriptSummary = out.take(3500)
                )
                _codeStudioState.value = TextToolUiState.Success("$language • $actionLabel", out)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("CODE_HELPER", "ERROR", e.localizedMessage ?: "Code helper failed")
                _codeStudioState.value = TextToolUiState.Error(friendlyAiErrorMessage(e, "Code generation failed."))
            }
        }
    }

    // --- GAME CREATOR ---

    fun runGameCreator(category: String, prompt: String, buildPlayableHtml: Boolean) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            _gameCreatorState.value = GameCreatorUiState.Error("Describe your game concept first.")
            return
        }
        auxJob?.cancel()
        auxJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.gameCreatorEnabled, "Game Creator")
            if (gate.isFailure) {
                _gameCreatorState.value = GameCreatorUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            _gameCreatorState.value = GameCreatorUiState.Loading
            try {
                val creationId = "game_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                if (buildPlayableHtml) {
                    val html = geminiClient.generatePlayableHtmlGame(clean)
                    val fileName = "$creationId.html"
                    mediaStorage.saveTextArtifact(fileName, html)
                    repository.addCreation(
                        creationId = creationId,
                        mediaType = "GAME",
                        prompt = clean,
                        title = "Playable: ${clean.take(40)}",
                        aspectRatio = "16:9",
                        localFileName = fileName,
                        sceneCount = 1L,
                        scriptSummary = "HTML5 Playable Prototype"
                    )
                    _gameCreatorState.value = GameCreatorUiState.PlayableHtml(clean.take(44), html)
                } else {
                    val blueprint = geminiClient.generateGameDesignOutput(category, clean)
                    val fileName = "$creationId.txt"
                    mediaStorage.saveTextArtifact(fileName, blueprint)
                    repository.addCreation(
                        creationId = creationId,
                        mediaType = "GAME",
                        prompt = clean,
                        title = "$category: ${clean.take(36)}",
                        aspectRatio = "16:9",
                        localFileName = fileName,
                        sceneCount = 1L,
                        scriptSummary = blueprint.take(3500)
                    )
                    _gameCreatorState.value = GameCreatorUiState.DesignBlueprint(category, blueprint)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("GAME_CREATOR", "ERROR", e.localizedMessage ?: "Game creator failed")
                _gameCreatorState.value = GameCreatorUiState.Error(friendlyAiErrorMessage(e, "Game creation failed."))
            }
        }
    }

    // --- DOCUMENT TOOLS ---

    fun runDocumentTool(
        toolTitle: String,
        targetLanguage: String,
        prompt: String,
        docFile: ValidatedUploadFile?
    ) {
        val clean = prompt.trim()
        if (clean.isBlank() && docFile == null) {
            _docToolsState.value = TextToolUiState.Error("Enter text or attach a PDF/text document first.")
            return
        }
        auxJob?.cancel()
        auxJob = viewModelScope.launch {
            val gate = guardFeatureAndQuota(featureConfig.value.docToolsEnabled, "Document Tools")
            if (gate.isFailure) {
                _docToolsState.value = TextToolUiState.Error(gate.exceptionOrNull()?.localizedMessage ?: "Unavailable")
                return@launch
            }
            _docToolsState.value = TextToolUiState.Loading
            try {
                val effectivePrompt = clean.ifBlank { "Summarize and extract key notes from this document." }
                val out = geminiClient.runDocumentTool(
                    toolTitle = toolTitle,
                    targetLanguage = targetLanguage,
                    userPrompt = effectivePrompt,
                    docBytes = docFile?.bytes,
                    docMime = docFile?.mimeType,
                    docName = docFile?.displayName
                )
                val creationId = "doc_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                val fileName = "$creationId.txt"
                mediaStorage.saveTextArtifact(fileName, out)
                repository.addCreation(
                    creationId = creationId,
                    mediaType = "DOC",
                    prompt = effectivePrompt,
                    title = "$toolTitle • ${docFile?.displayName ?: effectivePrompt.take(30)}",
                    aspectRatio = "4:3",
                    localFileName = fileName,
                    sceneCount = 1L,
                    scriptSummary = out.take(3500)
                )
                _docToolsState.value = TextToolUiState.Success(toolTitle, out)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logSystemEvent("DOC_TOOLS", "ERROR", e.localizedMessage ?: "Doc tool failed")
                _docToolsState.value = TextToolUiState.Error(friendlyAiErrorMessage(e, "Document processing failed."))
            }
        }
    }

    fun ensureThumbnailLoaded(creation: AiCreation) {
        if (creation.mediaType !in setOf("IMAGE", "VIDEO")) return
        val key = if (creation.mediaType == "VIDEO") "${creation.localFileName}/scene_1.png" else creation.localFileName
        if (_cachedThumbnails.value.containsKey(key)) return
        viewModelScope.launch {
            val bmp = mediaStorage.loadBitmap(key, 360)
            if (bmp != null) cacheThumbnailLowRam(key, bmp)
        }
    }

    fun toggleCreationFavorite(creation: AiCreation) {
        if (creation.id.isBlank()) return
        viewModelScope.launch { repository.toggleCreationFavorite(creation.id, !creation.favorite) }
    }

    fun deleteCreation(creation: AiCreation) {
        if (creation.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteCreation(creation.id)
            if (res.isSuccess) {
                mediaStorage.deleteCreationFiles(creation.localFileName)
                _statusToast.value = "Deleted."
            } else {
                _statusToast.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed."
            }
        }
    }

    // --- SETTINGS & ACCOUNT ---

    fun setTtsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setTtsEnabled(enabled)
            if (!enabled) voiceEngine.stopSpeaking()
            syncProfilePrefs(ttsEnabled = enabled)
        }
    }

    fun setVoiceLocale(option: VoiceLocaleOption) {
        viewModelScope.launch {
            preferences.setVoiceLocale(option)
            syncProfilePrefs(locale = option)
        }
    }

    fun setVoiceGender(option: VoiceGenderOption) {
        viewModelScope.launch {
            preferences.setVoiceGender(option)
            syncProfilePrefs(gender = option)
        }
    }

    fun setPersonality(personality: ChatPersonality) {
        viewModelScope.launch {
            preferences.setPersonality(personality)
            syncProfilePrefs(personality = personality)
        }
    }

    fun setFontSize(fontSize: ChatFontSizeOption) {
        viewModelScope.launch {
            preferences.setFontSize(fontSize)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
        }
    }

    private suspend fun syncProfilePrefs(
        locale: VoiceLocaleOption = settings.value.voiceLocale,
        gender: VoiceGenderOption = settings.value.voiceGender,
        personality: ChatPersonality = settings.value.personality,
        ttsEnabled: Boolean = settings.value.ttsEnabled
    ) {
        repository.updateProfilePreferences(
            preferredLanguage = locale.firestoreKey,
            voiceGender = if (gender == VoiceGenderOption.NEUTRAL) "NEUTRAL" else "FEMALE",
            personality = personality.name,
            ttsEnabled = ttsEnabled
        )
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            prepareForSignOut()
            val dataRes = repository.deleteUserFirestoreData()
            if (dataRes.isFailure) {
                _statusToast.value = dataRes.exceptionOrNull()?.localizedMessage ?: "Could not delete cloud data."
                return@launch
            }
            mediaStorage.clearAllLocalMedia()
            try {
                Firebase.auth.currentUser?.delete()?.await()
                onComplete()
            } catch (e: Exception) {
                // If Firebase requires recent sign-in, inform user cleanly & sign out
                _statusToast.value = e.localizedMessage ?: "Cloud data wiped. Please sign in again if needed to finalize Auth deletion."
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }

    // --- SUBSCRIPTION & QR PAYMENTS ---

    private val _isSubmittingPayment = MutableStateFlow(false)
    val isSubmittingPayment: StateFlow<Boolean> = _isSubmittingPayment.asStateFlow()

    fun submitUpgradePayment(
        plan: SubscriptionPlan,
        screenshotUri: Uri,
        note: String,
        onSubmitted: () -> Unit
    ) {
        if (plan == SubscriptionPlan.FREE) return
        viewModelScope.launch {
            _isSubmittingPayment.value = true
            try {
                val base64 = mediaStorage.compressPaymentScreenshotToBase64(screenshotUri)
                val profileName = (profileState.value as? StreamState.Success)?.data?.displayName
                    ?: initialDisplayName
                val res = repository.submitPaymentRequest(
                    planRequested = plan.key,
                    amount = plan.priceNpr,
                    screenshotBase64 = base64,
                    note = note,
                    userName = profileName
                )
                if (res.isSuccess) {
                    _statusToast.value = "Screenshot sent! Admin will activate ${plan.title} for 1 month shortly."
                    onSubmitted()
                } else {
                    _statusToast.value = res.exceptionOrNull()?.localizedMessage ?: "Payment upload failed."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusToast.value = e.localizedMessage ?: "Could not process screenshot."
            } finally {
                _isSubmittingPayment.value = false
            }
        }
    }

    fun refreshSubscriptionStatus() {
        viewModelScope.launch {
            val s = settings.value
            repository.ensureUserProfile(
                displayName = initialDisplayName,
                photoUrl = initialPhotoUrl,
                preferredLanguage = s.voiceLocale.firestoreKey,
                voiceGender = if (s.voiceGender == VoiceGenderOption.NEUTRAL) "NEUTRAL" else "FEMALE",
                personality = s.personality.name,
                ttsEnabled = s.ttsEnabled
            )
            _statusToast.value = "Subscription status refreshed."
        }
    }

    // --- ADMIN CONTROLS ---

    fun adminSetUserPlan(user: UserProfile, planKey: String) {
        if (!isAdminUser) return
        viewModelScope.launch {
            val res = repository.adminUpdateUserAccess(user.userId, planKey, user.banned)
            val label = if (planKey == "FREE") "FREE" else "$planKey (30 days active)"
            _statusToast.value = if (res.isSuccess) "${user.displayName} set to $label" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminReviewPayment(request: PaymentRequest, approve: Boolean) {
        if (!isAdminUser) return
        viewModelScope.launch {
            val res = repository.adminReviewPaymentRequest(request, approve)
            _statusToast.value = if (res.isSuccess) {
                if (approve) "Approved! ${request.userName}'s ${request.planRequested} is active for 1 month."
                else "Payment request rejected."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update payment."
            }
        }
    }

    fun adminToggleBan(user: UserProfile) {
        if (!isAdminUser || user.userId == currentUserId) return
        viewModelScope.launch {
            val res = repository.adminUpdateUserAccess(user.userId, user.plan, !user.banned)
            _statusToast.value = if (res.isSuccess) "Updated access for ${user.displayName}" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminSaveConfig(config: FeatureConfig) {
        if (!isAdminUser) return
        viewModelScope.launch {
            val res = repository.adminSaveFeatureConfig(config)
            _statusToast.value = if (res.isSuccess) "Feature settings saved." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun showToast(msg: String) { _statusToast.value = msg }
    fun clearStatusToast() { _statusToast.value = null }

    fun prepareForSignOut() {
        chatJob?.cancel()
        imageJob?.cancel()
        videoJob?.cancel()
        auxJob?.cancel()
        voiceEngine.stopSpeaking()
        voiceEngine.stopListening()
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
        networkMonitor.unregister()
    }

    companion object {
        private const val TAG = "DarkGptVM"
        private const val STOP_TIMEOUT_MS = 5000L
        const val LEGACY_CONV_ID = "__legacy__"

        fun provideFactory(
            currentUserId: String,
            displayName: String,
            photoUrl: String?,
            isAdminUser: Boolean
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
                DarkGptViewModel(
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialPhotoUrl = photoUrl,
                    isAdminUser = isAdminUser,
                    repository = DarkGptRepository(db),
                    mediaStorage = MediaStorage(app),
                    preferences = AssistantPreferences(app),
                    voiceEngine = VoiceEngine(app),
                    networkMonitor = NetworkMonitor(app),
                    cameraProfileManager = CameraConfigProfileManager(app)
                )
            }
        }
    }
}
