package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.VideoEncoderUtils
import com.example.data.ai.AiRepository
import com.example.data.firestore.DailyLimitExceededException
import com.example.data.firestore.RayanexoRepository
import com.example.data.model.AiModelOption
import com.example.data.model.BillingSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CreationKind
import com.example.data.model.CreditKind
import com.example.data.model.PaymentMethodConfig
import com.example.data.model.PaymentOrder
import com.example.data.model.REQUEST_COOLDOWN_MS
import com.example.data.model.SavedCreation
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.VideoStoryboardPlan
import com.example.data.model.WebsiteProject
import com.example.data.model.defaultPaymentConfigs
import com.example.data.model.isAdminAccount
import com.example.data.model.videoCreditCostFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

private const val TAG = "MainViewModel"

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

sealed interface GenerationUiState<out T> {
    data object Idle : GenerationUiState<Nothing>
    data class Loading(val progressMessage: String = "") : GenerationUiState<Nothing>
    data class Streaming(val partialText: String) : GenerationUiState<Nothing>
    data class Success<T>(val data: T) : GenerationUiState<T>
    data class Error(val message: String) : GenerationUiState<Nothing>
}

data class GeneratedImageItem(
    val id: String,
    val prompt: String,
    val style: String,
    val aspectRatio: String,
    val bitmap: Bitmap
)

data class GeneratedVideoResult(
    val id: String,
    val prompt: String,
    val plan: VideoStoryboardPlan,
    val keyframeBitmap: Bitmap?,
    val keyframes: List<Bitmap> = emptyList(),
    val videoFilePath: String? = null,
    val duration: String,
    val aspectRatio: String,
    val style: String
)

data class WebsiteStudioMessage(
    val id: String,
    val role: String,
    val content: String,
    val usesDatabase: Boolean = false,
    val isEdit: Boolean = false,
    val siteTitle: String = "",
    val rawPrompt: String = ""
)

enum class BuildStepStatus {
    PENDING,
    ACTIVE,
    DONE
}

enum class WebsiteStepKey {
    UNDERSTAND,
    DESIGN,
    BUILD,
    DB,
    READY
}

data class WebsiteBuildStep(
    val key: WebsiteStepKey,
    val status: BuildStepStatus
)

class MainViewModel(
    private val repository: RayanexoRepository,
    private val aiRepository: AiRepository,
    initialUserId: String?,
    private val prefs: SharedPreferences? = null,
    private val cacheDir: File? = null
) : ViewModel() {

    private var lastAiRequestTimestampMs = 0L
    private var ensureProfileJob: Job? = null

    private val _currentUserId = MutableStateFlow(initialUserId)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _currentUserEmail = MutableStateFlow(Firebase.auth.currentUser?.email)

    private fun lastChatPrefKey(uid: String) = "last_chat_id_$uid"
    private fun lastWebsitePrefKey(uid: String) = "last_web_project_$uid"

    @OptIn(ExperimentalCoroutinesApi::class)
    val userProfile: StateFlow<UserProfile?> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(null)
            } else {
                repository.observeUserProfile(uid)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing profile", firestoreError ?: error)
                        emit(null)
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val isAdmin: StateFlow<Boolean> = combine(_currentUserEmail, userProfile) { email, profile ->
        isAdminAccount(email = email ?: profile?.email, role = profile?.role)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val paymentConfigs: StateFlow<List<PaymentMethodConfig>> = repository.observePaymentConfigs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), defaultPaymentConfigs())

    val billingSettings: StateFlow<BillingSettings> = repository.observeBillingSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), BillingSettings())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userPaymentOrders: StateFlow<List<PaymentOrder>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeUserPaymentOrders(uid)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing user orders", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminPaymentOrders: StateFlow<List<PaymentOrder>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf(emptyList())
            } else {
                repository.observeAllPaymentOrders()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing admin orders", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatsState: StateFlow<StreamState<List<ChatSession>>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(StreamState.Success(emptyList()))
            } else {
                repository.observeChats(uid)
                    .map<List<ChatSession>, StreamState<List<ChatSession>>> { StreamState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing chats", root)
                        emit(StreamState.Error(root.message ?: "Failed to load chats"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Success(emptyList()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val creationsState: StateFlow<StreamState<List<SavedCreation>>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(StreamState.Success(emptyList()))
            } else {
                repository.observeCreations(uid)
                    .map<List<SavedCreation>, StreamState<List<SavedCreation>>> { StreamState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing creations", root)
                        emit(StreamState.Error(root.message ?: "Failed to load library"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Success(emptyList()))

    @OptIn(ExperimentalCoroutinesApi::class)
    val websiteProjectsState: StateFlow<StreamState<List<WebsiteProject>>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(StreamState.Success(emptyList()))
            } else {
                repository.observeWebsiteProjects(uid)
                    .map<List<WebsiteProject>, StreamState<List<WebsiteProject>>> { StreamState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing website projects", root)
                        emit(StreamState.Error(root.message ?: "Failed to load saved sites"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Success(emptyList()))

    private val _selectedChatId = MutableStateFlow(
        initialUserId?.let { prefs?.getString(lastChatPrefKey(it), null) }
    )
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<StreamState<List<ChatMessage>>> =
        combine(_currentUserId, _selectedChatId) { uid, chatId -> uid to chatId }
            .flatMapLatest { (uid, chatId) ->
                if (uid.isNullOrBlank() || chatId.isNullOrBlank()) {
                    flowOf(StreamState.Success(emptyList()))
                } else {
                    repository.observeMessages(uid, chatId)
                        .map<List<ChatMessage>, StreamState<List<ChatMessage>>> { StreamState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Error observing messages", root)
                            emit(StreamState.Error(root.message ?: "Failed to load messages"))
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Success(emptyList()))

    private val _selectedModel = MutableStateFlow(AiModelOption.GEMINI_4_HYDROGEN)
    val selectedModel: StateFlow<AiModelOption> = _selectedModel.asStateFlow()

    private val _chatStreamingText = MutableStateFlow<String?>(null)
    val chatStreamingText: StateFlow<String?> = _chatStreamingText.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // Website Builder state
    private val _websiteState = MutableStateFlow<GenerationUiState<String>>(GenerationUiState.Idle)
    val websiteState: StateFlow<GenerationUiState<String>> = _websiteState.asStateFlow()
    private val _websitePrompt = MutableStateFlow("")
    val websitePrompt: StateFlow<String> = _websitePrompt.asStateFlow()
    private val _websiteMessages = MutableStateFlow<List<WebsiteStudioMessage>>(emptyList())
    val websiteMessages: StateFlow<List<WebsiteStudioMessage>> = _websiteMessages.asStateFlow()
    private val _websiteBuildSteps = MutableStateFlow<List<WebsiteBuildStep>>(emptyList())
    val websiteBuildSteps: StateFlow<List<WebsiteBuildStep>> = _websiteBuildSteps.asStateFlow()
    private val _websiteUseDatabase = MutableStateFlow(false)
    val websiteUseDatabase: StateFlow<Boolean> = _websiteUseDatabase.asStateFlow()
    private val _currentWebsiteProjectId = MutableStateFlow(
        initialUserId?.let { prefs?.getString(lastWebsitePrefKey(it), null) }
    )
    val currentWebsiteProjectId: StateFlow<String?> = _currentWebsiteProjectId.asStateFlow()
    private var userStartedNewWebsite = false
    private val _publishedSiteId = MutableStateFlow<String?>(null)
    val publishedSiteId: StateFlow<String?> = _publishedSiteId.asStateFlow()
    private val _publishedSiteUrl = MutableStateFlow("")
    val publishedSiteUrl: StateFlow<String> = _publishedSiteUrl.asStateFlow()
    private val _isPublishingWebsite = MutableStateFlow(false)
    val isPublishingWebsite: StateFlow<Boolean> = _isPublishingWebsite.asStateFlow()

    // Image Create state
    private val _imageState = MutableStateFlow<GenerationUiState<GeneratedImageItem>>(GenerationUiState.Idle)
    val imageState: StateFlow<GenerationUiState<GeneratedImageItem>> = _imageState.asStateFlow()
    private val _sessionImages = MutableStateFlow<List<GeneratedImageItem>>(emptyList())
    val sessionImages: StateFlow<List<GeneratedImageItem>> = _sessionImages.asStateFlow()
    private val _pendingImagePrompt = MutableStateFlow<String?>(null)
    val pendingImagePrompt: StateFlow<String?> = _pendingImagePrompt.asStateFlow()

    // Video AI state
    private val _videoState = MutableStateFlow<GenerationUiState<GeneratedVideoResult>>(GenerationUiState.Idle)
    val videoState: StateFlow<GenerationUiState<GeneratedVideoResult>> = _videoState.asStateFlow()
    private val _sessionVideos = MutableStateFlow<List<GeneratedVideoResult>>(emptyList())
    val sessionVideos: StateFlow<List<GeneratedVideoResult>> = _sessionVideos.asStateFlow()
    private val _pendingVideoPrompt = MutableStateFlow<String?>(null)
    val pendingVideoPrompt: StateFlow<String?> = _pendingVideoPrompt.asStateFlow()

    // Billing / Order submission state
    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    // Global banner feedback
    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        Firebase.auth.currentUser?.let { user ->
            _currentUserEmail.value = user.email
            ensureProfileJob = viewModelScope.launch {
                repository.ensureUserProfile(user)
            }
        }
        viewModelScope.launch {
            websiteProjectsState.collect { st ->
                val projects = (st as? StreamState.Success)?.data ?: return@collect
                val uid = _currentUserId.value ?: return@collect
                if (projects.isNotEmpty() &&
                    !userStartedNewWebsite &&
                    _websiteState.value is GenerationUiState.Idle &&
                    _websiteMessages.value.isEmpty()
                ) {
                    val savedLastId = prefs?.getString(lastWebsitePrefKey(uid), null)
                    val target = projects.firstOrNull { it.id == savedLastId } ?: projects.firstOrNull()
                    if (target != null) {
                        loadWebsiteProject(target)
                    }
                }
            }
        }
    }

    fun onAuthStateChanged(user: FirebaseUser?) {
        val newUid = user?.uid
        val previousUid = _currentUserId.value
        _currentUserId.value = newUid
        _currentUserEmail.value = user?.email

        if (user != null) {
            if (previousUid != newUid) {
                userStartedNewWebsite = false
                _selectedChatId.value = prefs?.getString(lastChatPrefKey(user.uid), null)
                _currentWebsiteProjectId.value = prefs?.getString(lastWebsitePrefKey(user.uid), null)
                ensureProfileJob = viewModelScope.launch {
                    repository.ensureUserProfile(user)
                }
            }
        } else {
            ensureProfileJob = null
            userStartedNewWebsite = false
            _selectedChatId.value = null
            _currentWebsiteProjectId.value = null
            _chatStreamingText.value = null
            _isChatSending.value = false
            _chatError.value = null
            _sessionImages.value = emptyList()
            _sessionVideos.value = emptyList()
            _imageState.value = GenerationUiState.Idle
            _videoState.value = GenerationUiState.Idle
            _websiteState.value = GenerationUiState.Idle
            _websitePrompt.value = ""
            _websiteMessages.value = emptyList()
            _websiteBuildSteps.value = emptyList()
            _publishedSiteId.value = null
            _publishedSiteUrl.value = ""
            _isPublishingWebsite.value = false
        }
    }

    private suspend fun awaitUserReady(): String? {
        val uid = Firebase.auth.currentUser?.uid ?: _currentUserId.value ?: return null
        if (_currentUserId.value != uid) {
            _currentUserId.value = uid
        }
        val activeJob = ensureProfileJob
        if (activeJob != null && activeJob.isActive) {
            activeJob.join()
        } else {
            Firebase.auth.currentUser?.let { user ->
                repository.ensureUserProfile(user)
            }
        }
        return uid
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun selectModel(option: AiModelOption) {
        _selectedModel.value = option
    }

    fun selectChat(chatId: String?) {
        val uid = _currentUserId.value
        _selectedChatId.value = chatId
        _chatError.value = null
        if (!uid.isNullOrBlank()) {
            prefs?.edit()?.putString(lastChatPrefKey(uid), chatId)?.apply()
        }
    }

    fun startNewChat() {
        val uid = _currentUserId.value
        _selectedChatId.value = null
        _chatStreamingText.value = null
        _chatError.value = null
        if (!uid.isNullOrBlank()) {
            prefs?.edit()?.remove(lastChatPrefKey(uid))?.apply()
        }
    }

    fun updatePreferences(language: AppLanguage, themeMode: AppThemeMode) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.updatePreferences(uid, language.code, themeMode.code)
        }
    }

    private fun checkCooldown(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastAiRequestTimestampMs < REQUEST_COOLDOWN_MS) {
            return false
        }
        lastAiRequestTimestampMs = now
        return true
    }

    fun sendChatMessage(
        prompt: String,
        attachedBitmap: Bitmap? = null,
        attachedFileText: String? = null,
        attachmentLabel: String? = null,
        rateLimitMsg: String,
        dailyLimitMsg: String
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() && attachedBitmap == null && attachedFileText.isNullOrBlank()) return
        if (_isChatSending.value) return
        if (!checkCooldown()) {
            _chatError.value = rateLimitMsg
            return
        }

        val effectivePrompt = cleanPrompt.ifEmpty { "Please analyze this attachment." }
        val modelOption = _selectedModel.value
        val existingHistory = (messagesState.value as? StreamState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            val uid = awaitUserReady() ?: return@launch
            _isChatSending.value = true
            _chatError.value = null
            _chatStreamingText.value = ""

            try {
                val creditRes = repository.consumeCredit(uid, CreditKind.CHAT)
                if (creditRes.isFailure) {
                    val err = creditRes.exceptionOrNull()
                    _chatError.value = if (err is DailyLimitExceededException) dailyLimitMsg else (err?.message ?: "Credit check failed")
                    _chatStreamingText.value = null
                    _isChatSending.value = false
                    return@launch
                }

                var activeChatId = _selectedChatId.value
                var isFirstTurn = false
                if (activeChatId == null) {
                    isFirstTurn = true
                    val title = effectivePrompt.replace("\n", " ").take(48)
                    val created = repository.createChat(uid, title, modelOption.modelId)
                    if (created.isFailure) {
                        _chatError.value = created.exceptionOrNull()?.message ?: "Failed to create chat"
                        _chatStreamingText.value = null
                        _isChatSending.value = false
                        return@launch
                    }
                    activeChatId = created.getOrThrow()
                    _selectedChatId.value = activeChatId
                    prefs?.edit()?.putString(lastChatPrefKey(uid), activeChatId)?.apply()
                }

                val hasAttach = attachedBitmap != null || !attachedFileText.isNullOrBlank()
                repository.addMessageAndUpdateChat(
                    userId = uid,
                    chatId = activeChatId,
                    role = "user",
                    content = effectivePrompt,
                    hasAttachment = hasAttach,
                    attachmentLabel = attachmentLabel,
                    modelName = modelOption.modelId,
                    updatedTitle = if (isFirstTurn) effectivePrompt.take(48) else null
                )

                var finalReply = ""
                val userContext = buildAskUserContext()
                aiRepository.streamChatReply(
                    modelOption = modelOption,
                    historyMessages = existingHistory,
                    userPrompt = effectivePrompt,
                    attachedBitmap = attachedBitmap,
                    attachedFileText = attachedFileText,
                    userContextInstruction = userContext
                ).collect { accumulated ->
                    finalReply = accumulated
                    _chatStreamingText.value = accumulated
                }

                if (finalReply.isNotBlank()) {
                    repository.addMessageAndUpdateChat(
                        userId = uid,
                        chatId = activeChatId,
                        role = "model",
                        content = finalReply,
                        modelName = modelOption.modelId
                    )
                    if (isFirstTurn) {
                        val chatToTitle = activeChatId
                        launch {
                            val aiTitle = aiRepository.generateChatTopicTitle(effectivePrompt, finalReply)
                            if (!aiTitle.isNullOrBlank()) {
                                repository.renameChat(uid, chatToTitle, aiTitle)
                            }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatError.value = "Request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatError.value = e.localizedMessage ?: "Failed to generate response."
            } finally {
                _chatStreamingText.value = null
                _isChatSending.value = false
            }
        }
    }

    fun renameChat(chatId: String, newTitle: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.renameChat(uid, chatId, newTitle)
        }
    }

    fun deleteChat(chatId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            if (_selectedChatId.value == chatId) {
                _selectedChatId.value = null
                prefs?.edit()?.remove(lastChatPrefKey(uid))?.apply()
            }
            repository.deleteChat(uid, chatId)
        }
    }

    private fun buildAskUserContext(): String {
        val profile = userProfile.value
        val firebaseUser = Firebase.auth.currentUser
        val effBilling = billingSettings.value.effective()
        val activeLang = AppLanguage.fromCode(
            profile?.preferredLanguage ?: prefs?.getString("pref_lang", "en")
        )
        val plan = SubscriptionPlan.fromWire(profile?.plan)
        val today = repository.currentUtcDateString()
        val sameDay = profile?.dailyDate == today
        val chatUsed = if (sameDay) (profile?.chatUsedToday ?: 0L) else 0L
        val imgUsed = if (sameDay) (profile?.imageUsedToday ?: 0L) else 0L
        val vidUsed = if (sameDay) (profile?.videoUsedToday ?: 0L) else 0L

        val chatRem = (plan.chatLimit - chatUsed).coerceAtLeast(0L)
        val imgRem = (plan.imageLimit - imgUsed).coerceAtLeast(0L)
        val vidRem = (plan.videoLimit - vidUsed).coerceAtLeast(0L)

        val userName = profile?.name?.ifBlank { firebaseUser?.displayName.orEmpty() }
            ?.ifBlank { "Creator" } ?: firebaseUser?.displayName?.ifBlank { "Creator" } ?: "Guest"
        val userEmail = profile?.email?.ifBlank { firebaseUser?.email.orEmpty() }
            ?: firebaseUser?.email.orEmpty().ifBlank { "Not signed in" }

        return buildString {
            appendLine("CURRENT USER CONTEXT (answer accurately when asked about their account, name, plan, or credits):")
            appendLine("- User Name: $userName")
            appendLine("- User Email: $userEmail")
            appendLine("- Active App Language: ${activeLang.nativeLabel} (${activeLang.code})")
            appendLine("- Active Subscription Plan: ${plan.wireValue.uppercase()}")
            appendLine("- Remaining Daily Credits Today: Chat Prompts = $chatRem/${plan.chatLimit}, Images = $imgRem/${plan.imageLimit}, Video Credits = $vidRem/${plan.videoLimit}")
            appendLine()
            appendLine("RAYANEXO APP FEATURES & PLANS:")
            appendLine("- Sections: Ask Anything (AI Chat with file & image attachments), Images (AI image generation), Videos (720p HD multi-scene AI video rendering & MP4 download with 50 free daily credits), Website Studio (step-by-step interactive website builder with fullscreen zoom preview, optional Firebase Database support, and live public Safari/browser Publish link), Library, and Plans & Upgrade.")
            appendLine("- Daily Credits per Plan: Free ($0: 30 chat, 5 images, 50 video), Starter ($${effBilling.starterPriceUsd ?: 20}: 500 chat, 80 images, 1000 video), Pro ($${effBilling.proPriceUsd}: 1500 chat, 250 images, 3000 video), Ultra ($${effBilling.ultraPriceUsd}: 4000 chat, 600 images, 7500 video), Business ($${effBilling.businessPriceUsd ?: 200}: 10000 chat, 1500 images, 20000 video), and Custom (custom pricing & limits via Telegram support: ${effBilling.telegramUrl}).")
        }
    }

    fun toggleWebsiteDatabase() {
        _websiteUseDatabase.value = !_websiteUseDatabase.value
    }

    fun startNewWebsite() {
        val uid = _currentUserId.value
        userStartedNewWebsite = true
        _currentWebsiteProjectId.value = null
        if (!uid.isNullOrBlank()) {
            prefs?.edit()?.remove(lastWebsitePrefKey(uid))?.apply()
        }
        _websiteState.value = GenerationUiState.Idle
        _websitePrompt.value = ""
        _websiteMessages.value = emptyList()
        _websiteBuildSteps.value = emptyList()
        _publishedSiteId.value = null
        _publishedSiteUrl.value = ""
        _isPublishingWebsite.value = false
    }

    private fun serializeWebsiteMessages(messages: List<WebsiteStudioMessage>): String {
        val arr = JSONArray()
        messages.takeLast(36).forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("role", if (m.role == "model") "model" else "user")
                put("content", m.content.take(2000))
                put("usesDatabase", m.usesDatabase)
                put("isEdit", m.isEdit)
                put("siteTitle", m.siteTitle.take(100))
                put("rawPrompt", m.rawPrompt.take(1200))
            })
        }
        return arr.toString().take(100000)
    }

    private fun parseWebsiteMessages(
        json: String,
        fallbackPrompt: String,
        fallbackTitle: String,
        usesDb: Boolean
    ): List<WebsiteStudioMessage> {
        val parsed = mutableListOf<WebsiteStudioMessage>()
        try {
            val arr = JSONArray(json.ifBlank { "[]" })
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parsed.add(
                    WebsiteStudioMessage(
                        id = obj.optString("id", "wmsg_$i"),
                        role = if (obj.optString("role") == "model") "model" else "user",
                        content = obj.optString("content", ""),
                        usesDatabase = obj.optBoolean("usesDatabase", false) || obj.optBoolean("useDb", false),
                        isEdit = obj.optBoolean("isEdit", false),
                        siteTitle = obj.optString("siteTitle", ""),
                        rawPrompt = obj.optString("rawPrompt", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        if (parsed.isEmpty()) {
            parsed.add(
                WebsiteStudioMessage(
                    id = "wrest_u_${System.currentTimeMillis()}",
                    role = "user",
                    content = fallbackPrompt.ifBlank { fallbackTitle },
                    usesDatabase = usesDb
                )
            )
            parsed.add(
                WebsiteStudioMessage(
                    id = "wrest_m_${System.currentTimeMillis()}",
                    role = "model",
                    content = fallbackTitle.ifBlank { "Website" },
                    usesDatabase = usesDb,
                    isEdit = false,
                    siteTitle = fallbackTitle.ifBlank { "Website" },
                    rawPrompt = ""
                )
            )
        }
        return parsed
    }

    private suspend fun persistCurrentWebsiteProject(
        uid: String,
        siteTitleOverride: String? = null
    ) {
        val html = (_websiteState.value as? GenerationUiState.Success)?.data
            ?: (_websiteState.value as? GenerationUiState.Streaming)?.partialText
            ?: return
        if (html.isBlank()) return
        val messages = _websiteMessages.value
        val lastUserPrompt = messages.lastOrNull { it.role == "user" }?.content
            ?: _websitePrompt.value
        val title = (siteTitleOverride?.takeIf { it.isNotBlank() }
            ?: messages.lastOrNull { it.siteTitle.isNotBlank() }?.siteTitle
            ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?: lastUserPrompt.ifBlank { "Rayanexo Site" })
            .take(140)
        val res = repository.saveWebsiteProject(
            userId = uid,
            existingProjectId = _currentWebsiteProjectId.value,
            title = title,
            prompt = lastUserPrompt.ifBlank { title },
            html = html,
            messagesJson = serializeWebsiteMessages(messages),
            usesDatabase = _websiteUseDatabase.value,
            publishedSiteId = _publishedSiteId.value,
            publishedUrl = _publishedSiteUrl.value.takeIf { it.isNotBlank() }
        )
        res.getOrNull()?.let { savedId ->
            _currentWebsiteProjectId.value = savedId
            prefs?.edit()?.putString(lastWebsitePrefKey(uid), savedId)?.apply()
        }
    }

    fun loadWebsiteProject(project: WebsiteProject) {
        val uid = _currentUserId.value
        userStartedNewWebsite = false
        _currentWebsiteProjectId.value = project.id
        if (!uid.isNullOrBlank() && project.id.isNotBlank()) {
            prefs?.edit()?.putString(lastWebsitePrefKey(uid), project.id)?.apply()
        }
        _websiteUseDatabase.value = project.usesDatabase
        _websitePrompt.value = project.prompt
        _websiteMessages.value = parseWebsiteMessages(
            json = project.messagesJson,
            fallbackPrompt = project.prompt,
            fallbackTitle = project.title,
            usesDb = project.usesDatabase
        )
        _websiteBuildSteps.value = emptyList()
        val pubId = project.publishedSiteId?.takeIf { it.isNotBlank() }
        val portalBase = billingSettings.value.effective().webPortalUrl
            .substringBefore("?")
            .trimEnd('/')
        _publishedSiteId.value = pubId
        _publishedSiteUrl.value = project.publishedUrl?.takeIf { it.isNotBlank() }
            ?: pubId?.let { "$portalBase/?site=$it" }.orEmpty()
        _websiteState.value = if (project.html.isNotBlank()) {
            GenerationUiState.Success(project.html)
        } else {
            GenerationUiState.Idle
        }
    }

    fun deleteWebsiteProject(projectId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            if (_currentWebsiteProjectId.value == projectId) {
                _currentWebsiteProjectId.value = null
                prefs?.edit()?.remove(lastWebsitePrefKey(uid))?.apply()
            }
            repository.deleteWebsiteProject(uid, projectId)
        }
    }

    private fun initialBuildSteps(useDb: Boolean): List<WebsiteBuildStep> = buildList {
        add(WebsiteBuildStep(WebsiteStepKey.UNDERSTAND, BuildStepStatus.ACTIVE))
        add(WebsiteBuildStep(WebsiteStepKey.DESIGN, BuildStepStatus.PENDING))
        add(WebsiteBuildStep(WebsiteStepKey.BUILD, BuildStepStatus.PENDING))
        if (useDb) add(WebsiteBuildStep(WebsiteStepKey.DB, BuildStepStatus.PENDING))
        add(WebsiteBuildStep(WebsiteStepKey.READY, BuildStepStatus.PENDING))
    }

    private fun advanceStepsByLength(steps: List<WebsiteBuildStep>, charCount: Int): List<WebsiteBuildStep> {
        val hasDb = steps.any { it.key == WebsiteStepKey.DB }
        val activeIdx = when {
            charCount < 250 -> 0
            charCount < 1400 -> 1
            charCount < 4200 -> 2
            hasDb -> 3
            else -> 2
        }
        return steps.mapIndexed { idx, step ->
            val st = when {
                idx < activeIdx -> BuildStepStatus.DONE
                idx == activeIdx -> BuildStepStatus.ACTIVE
                else -> BuildStepStatus.PENDING
            }
            step.copy(status = st)
        }
    }

    fun generateOrUpdateWebsite(
        prompt: String,
        isFollowUpEdit: Boolean,
        rateLimitMsg: String,
        dailyLimitMsg: String,
        changesLabel: String = "Updated website",
        readyLabel: String = "Ready"
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        if (!checkCooldown()) {
            _websiteState.value = GenerationUiState.Error(rateLimitMsg)
            return
        }

        val currentHtml = if (isFollowUpEdit) {
            (_websiteState.value as? GenerationUiState.Success)?.data
        } else null
        val useDb = _websiteUseDatabase.value
        val historyText = _websiteMessages.value
            .takeLast(6)
            .joinToString("\n") { m ->
                "${if (m.role == "user") "User request" else "Changes made"}: ${m.content}"
            }

        viewModelScope.launch {
            val uid = awaitUserReady() ?: return@launch
            userStartedNewWebsite = false
            _websitePrompt.value = cleanPrompt
            _websiteMessages.value = _websiteMessages.value + WebsiteStudioMessage(
                id = "wuser_${System.currentTimeMillis()}",
                role = "user",
                content = cleanPrompt,
                usesDatabase = useDb
            )
            _websiteBuildSteps.value = initialBuildSteps(useDb)
            _websiteState.value = GenerationUiState.Loading("Building website...")

            try {
                val creditRes = repository.consumeCredit(uid, CreditKind.CHAT)
                if (creditRes.isFailure) {
                    val err = creditRes.exceptionOrNull()
                    _websiteBuildSteps.value = emptyList()
                    _websiteState.value = GenerationUiState.Error(
                        if (err is DailyLimitExceededException) dailyLimitMsg else (err?.message ?: "Credit check failed")
                    )
                    return@launch
                }

                var finalHtml = ""
                aiRepository.streamWebsiteHtml(
                    prompt = cleanPrompt,
                    existingHtml = currentHtml,
                    usesDatabase = useDb,
                    studioHistoryContext = historyText
                ).collect { partial ->
                    finalHtml = partial
                    _websiteState.value = GenerationUiState.Streaming(partial)
                    _websiteBuildSteps.value = advanceStepsByLength(_websiteBuildSteps.value, partial.length)
                }
                if (finalHtml.isNotBlank()) {
                    _websiteBuildSteps.value = _websiteBuildSteps.value.map { it.copy(status = BuildStepStatus.DONE) }
                    val extractedTitle = Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
                        .find(finalHtml)?.groupValues?.getOrNull(1)?.trim()?.take(60)
                    val summaryText = if (isFollowUpEdit) {
                        "$changesLabel: $cleanPrompt"
                    } else {
                        "${extractedTitle ?: "Website"} — $readyLabel"
                    }
                    _websiteMessages.value = _websiteMessages.value + WebsiteStudioMessage(
                        id = "wmodel_${System.currentTimeMillis()}",
                        role = "model",
                        content = summaryText,
                        usesDatabase = useDb,
                        isEdit = isFollowUpEdit,
                        siteTitle = extractedTitle ?: "Website",
                        rawPrompt = cleanPrompt
                    )
                    _websiteState.value = GenerationUiState.Success(finalHtml)
                    persistCurrentWebsiteProject(uid, siteTitleOverride = extractedTitle)
                } else {
                    _websiteBuildSteps.value = emptyList()
                    _websiteState.value = GenerationUiState.Error("Generated website was empty.")
                }
            } catch (e: TimeoutCancellationException) {
                _websiteBuildSteps.value = emptyList()
                _websiteState.value = GenerationUiState.Error("Website generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Website generation error", e)
                _websiteBuildSteps.value = emptyList()
                _websiteState.value = GenerationUiState.Error(e.localizedMessage ?: "Failed to build website.")
            }
        }
    }

    fun loadWebsiteFromLibrary(creation: SavedCreation) {
        val projects = (websiteProjectsState.value as? StreamState.Success)?.data.orEmpty()
        val matched = projects.firstOrNull {
            (creation.title.isNotBlank() && it.title == creation.title) ||
                (creation.content.isNotBlank() && it.html == creation.content)
        }
        if (matched != null) {
            loadWebsiteProject(matched)
            return
        }
        userStartedNewWebsite = false
        _currentWebsiteProjectId.value = null
        _websitePrompt.value = creation.prompt
        _websiteMessages.value = listOf(
            WebsiteStudioMessage(
                id = "wlib_u_${System.currentTimeMillis()}",
                role = "user",
                content = creation.prompt.ifBlank { creation.title }
            ),
            WebsiteStudioMessage(
                id = "wlib_m_${System.currentTimeMillis()}",
                role = "model",
                content = creation.title.ifBlank { "Website" },
                isEdit = false,
                siteTitle = creation.title.ifBlank { "Website" },
                rawPrompt = ""
            )
        )
        _websiteBuildSteps.value = emptyList()
        _publishedSiteId.value = null
        _publishedSiteUrl.value = ""
        _websiteState.value = GenerationUiState.Success(creation.content)
    }

    fun saveWebsiteToLibrary(savedMsg: String) {
        val uid = _currentUserId.value ?: return
        val html = (_websiteState.value as? GenerationUiState.Success)?.data ?: return
        val prompt = _websitePrompt.value.ifBlank { "Custom Website" }
        viewModelScope.launch {
            val res = repository.saveCreation(
                userId = uid,
                kind = CreationKind.WEBSITE,
                title = prompt.take(80),
                prompt = prompt,
                content = html
            )
            if (res.isSuccess) {
                _bannerMessage.value = savedMsg
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun publishCurrentWebsite(readyMsg: String) {
        val html = (_websiteState.value as? GenerationUiState.Success)?.data
            ?: (_websiteState.value as? GenerationUiState.Streaming)?.partialText
            ?: return
        if (_isPublishingWebsite.value) return
        viewModelScope.launch {
            val uid = awaitUserReady() ?: return@launch
            _isPublishingWebsite.value = true
            try {
                val promptText = _websitePrompt.value.ifBlank {
                    _websiteMessages.value.lastOrNull { it.role == "user" }?.content ?: "Rayanexo Site"
                }
                val titleText = Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)?.trim()?.take(120)
                    ?: promptText.take(80)
                val existingId = _publishedSiteId.value
                val res = repository.publishWebsite(
                    userId = uid,
                    existingSiteId = existingId,
                    title = titleText,
                    prompt = promptText,
                    html = html,
                    usesDatabase = _websiteUseDatabase.value
                )
                if (res.isSuccess) {
                    val siteId = res.getOrThrow()
                    val portalBase = billingSettings.value.effective().webPortalUrl
                        .substringBefore("?")
                        .trimEnd('/')
                    _publishedSiteId.value = siteId
                    _publishedSiteUrl.value = "$portalBase/?site=$siteId"
                    if (existingId == null) {
                        repository.saveCreation(
                            userId = uid,
                            kind = CreationKind.WEBSITE,
                            title = titleText.take(80),
                            prompt = promptText.take(200),
                            content = html
                        )
                    }
                    persistCurrentWebsiteProject(uid, siteTitleOverride = titleText)
                    _bannerMessage.value = readyMsg
                } else {
                    _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Publish failed"
                }
            } finally {
                _isPublishingWebsite.value = false
            }
        }
    }

    suspend fun executeSiteDbOperation(
        siteId: String,
        op: String,
        col: String,
        docId: String,
        jsonPayload: String
    ): String {
        return try {
            val safeCol = col.trim().ifBlank { "items" }.take(64)
            val resolvedId = _publishedSiteId.value ?: siteId
            if (resolvedId.isBlank() || resolvedId == "__draft__") {
                val lsKey = "draft_site_db_$safeCol"
                val arr = try {
                    JSONArray(prefs?.getString(lsKey, "[]") ?: "[]")
                } catch (_: Exception) {
                    JSONArray()
                }
                when (op) {
                    "getAll" -> JSONObject().put("ok", true).put("result", arr).toString()
                    "add" -> {
                        val obj = try { JSONObject(jsonPayload) } catch (_: Exception) { JSONObject() }
                        val newId = "d_${System.currentTimeMillis().toString(36)}"
                        obj.put("id", newId)
                        val updated = JSONArray().apply {
                            put(obj)
                            for (i in 0 until arr.length()) put(arr.get(i))
                        }
                        prefs?.edit()?.putString(lsKey, updated.toString())?.apply()
                        JSONObject().put("ok", true).put("result", obj).toString()
                    }
                    "update" -> {
                        val patch = try { JSONObject(jsonPayload) } catch (_: Exception) { JSONObject() }
                        val updated = JSONArray()
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            if (item.optString("id") == docId) {
                                patch.keys().forEach { k -> item.put(k, patch.get(k)) }
                            }
                            updated.put(item)
                        }
                        prefs?.edit()?.putString(lsKey, updated.toString())?.apply()
                        JSONObject().put("ok", true).put("result", true).toString()
                    }
                    "remove" -> {
                        val updated = JSONArray()
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            if (item.optString("id") != docId) updated.put(item)
                        }
                        prefs?.edit()?.putString(lsKey, updated.toString())?.apply()
                        JSONObject().put("ok", true).put("result", true).toString()
                    }
                    else -> JSONObject().put("ok", true).put("result", JSONObject.NULL).toString()
                }
            } else {
                when (op) {
                    "getAll" -> {
                        val rows = repository.querySiteData(resolvedId, safeCol)
                        val arr = JSONArray()
                        rows.forEach { (id, payload) ->
                            val obj = try { JSONObject(payload) } catch (_: Exception) { JSONObject() }
                            obj.put("id", id)
                            arr.put(obj)
                        }
                        JSONObject().put("ok", true).put("result", arr).toString()
                    }
                    "add" -> {
                        val obj = try { JSONObject(jsonPayload) } catch (_: Exception) { JSONObject() }
                        val newId = repository.addSiteData(resolvedId, safeCol, obj.toString())
                        obj.put("id", newId)
                        JSONObject().put("ok", true).put("result", obj).toString()
                    }
                    "update" -> {
                        repository.updateSiteData(resolvedId, docId, safeCol, jsonPayload)
                        JSONObject().put("ok", true).put("result", true).toString()
                    }
                    "remove" -> {
                        repository.deleteSiteData(resolvedId, docId)
                        JSONObject().put("ok", true).put("result", true).toString()
                    }
                    else -> JSONObject().put("ok", true).put("result", JSONObject.NULL).toString()
                }
            }
        } catch (e: Exception) {
            JSONObject().put("ok", false).put("error", e.message ?: "Database error").toString()
        }
    }

    fun generateImage(
        prompt: String,
        style: String,
        aspectRatio: String,
        loadingMsg: String,
        rateLimitMsg: String,
        dailyLimitMsg: String,
        savedMsg: String
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        if (!checkCooldown()) {
            _imageState.value = GenerationUiState.Error(rateLimitMsg)
            return
        }

        viewModelScope.launch {
            val uid = awaitUserReady() ?: return@launch
            _pendingImagePrompt.value = cleanPrompt
            _imageState.value = GenerationUiState.Loading(loadingMsg)
            try {
                val creditRes = repository.consumeCredit(uid, CreditKind.IMAGE)
                if (creditRes.isFailure) {
                    val err = creditRes.exceptionOrNull()
                    _imageState.value = GenerationUiState.Error(
                        if (err is DailyLimitExceededException) dailyLimitMsg else (err?.message ?: "Credit check failed")
                    )
                    return@launch
                }

                val bitmap = aiRepository.generateImage(
                    prompt = cleanPrompt,
                    style = style,
                    aspectRatio = aspectRatio
                )
                val item = GeneratedImageItem(
                    id = "img_${System.currentTimeMillis()}",
                    prompt = cleanPrompt,
                    style = style,
                    aspectRatio = aspectRatio,
                    bitmap = bitmap
                )
                _sessionImages.value = _sessionImages.value + item
                _imageState.value = GenerationUiState.Success(item)

                val thumbB64 = encodeThumbnailBase64(bitmap)
                repository.saveCreation(
                    userId = uid,
                    kind = CreationKind.IMAGE,
                    title = cleanPrompt.take(80),
                    prompt = cleanPrompt,
                    content = "$style • $aspectRatio",
                    thumbnailBase64 = thumbB64,
                    aspectRatio = aspectRatio,
                    style = style
                )
                _bannerMessage.value = savedMsg
            } catch (e: TimeoutCancellationException) {
                _imageState.value = GenerationUiState.Error("Image generation timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation error", e)
                _imageState.value = GenerationUiState.Error(e.localizedMessage ?: "Image generation failed.")
            } finally {
                _pendingImagePrompt.value = null
            }
        }
    }

    fun generateVideoConcept(
        prompt: String,
        duration: String,
        aspectRatio: String,
        style: String,
        rateLimitMsg: String,
        dailyLimitMsg: String,
        savedMsg: String,
        stagePlanMsg: String = "1/3 Directing scenes & camera motion...",
        stageFramesMsg: String = "2/3 Generating 720p AI scene frames...",
        stageRenderMsg: String = "3/3 Encoding playable 720p MP4 video..."
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        if (!checkCooldown()) {
            _videoState.value = GenerationUiState.Error(rateLimitMsg)
            return
        }

        viewModelScope.launch {
            val uid = awaitUserReady() ?: return@launch
            _pendingVideoPrompt.value = cleanPrompt
            _videoState.value = GenerationUiState.Loading(stagePlanMsg)
            try {
                val creditCost = videoCreditCostFor(duration)
                val creditRes = repository.consumeCredit(uid, CreditKind.VIDEO, amount = creditCost)
                if (creditRes.isFailure) {
                    val err = creditRes.exceptionOrNull()
                    _videoState.value = GenerationUiState.Error(
                        if (err is DailyLimitExceededException) dailyLimitMsg else (err?.message ?: "Credit check failed")
                    )
                    return@launch
                }

                val plan = aiRepository.generateVideoStoryboard(
                    prompt = cleanPrompt,
                    duration = duration,
                    aspectRatio = aspectRatio,
                    style = style
                )

                _videoState.value = GenerationUiState.Loading(stageFramesMsg)
                val keyframes = aiRepository.generateVideoKeyframes(
                    plan = plan,
                    aspectRatio = aspectRatio,
                    style = style
                )
                if (keyframes.isEmpty()) {
                    throw IllegalStateException("Could not render video frames. Please try again.")
                }
                val leadKeyframe = keyframes.firstOrNull()

                val videoId = "vid_${System.currentTimeMillis()}"
                _videoState.value = GenerationUiState.Loading(stageRenderMsg)
                val mp4File = if (cacheDir != null) {
                    VideoEncoderUtils.encodeAnimatedVideoMp4(
                        cacheDir = cacheDir,
                        videoId = videoId,
                        frames = keyframes,
                        durationLabel = duration,
                        aspectRatio = aspectRatio
                    )
                } else {
                    null
                }

                val result = GeneratedVideoResult(
                    id = videoId,
                    prompt = cleanPrompt,
                    plan = plan,
                    keyframeBitmap = leadKeyframe,
                    keyframes = keyframes,
                    videoFilePath = mp4File?.absolutePath,
                    duration = duration,
                    aspectRatio = aspectRatio,
                    style = style
                )
                _sessionVideos.value = _sessionVideos.value + result
                _videoState.value = GenerationUiState.Success(result)

                val thumbB64 = leadKeyframe?.let { encodeThumbnailBase64(it) }
                val serializedPlan = JSONObject().apply {
                    put("title", plan.title)
                    put("veoPrompt", plan.veoPrompt)
                    put("visualMood", plan.visualMood)
                    put("scenes", JSONArray().apply {
                        plan.scenes.forEach { scene ->
                            put(JSONObject().apply {
                                put("timeRange", scene.timeRange)
                                put("visualDescription", scene.visualDescription)
                                put("cameraMovement", scene.cameraMovement)
                                put("audioCue", scene.audioCue)
                            })
                        }
                    })
                }.toString()

                repository.saveCreation(
                    userId = uid,
                    kind = CreationKind.VIDEO,
                    title = plan.title.take(100),
                    prompt = cleanPrompt,
                    content = serializedPlan,
                    thumbnailBase64 = thumbB64,
                    aspectRatio = aspectRatio,
                    style = style,
                    duration = duration
                )
                _bannerMessage.value = savedMsg
            } catch (e: TimeoutCancellationException) {
                _videoState.value = GenerationUiState.Error("Video concept generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video concept generation failed", e)
                _videoState.value = GenerationUiState.Error(e.localizedMessage ?: "Failed to generate video concept.")
            } finally {
                _pendingVideoPrompt.value = null
            }
        }
    }

    fun deleteCreation(creationId: String) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            repository.deleteCreation(uid, creationId)
        }
    }

    fun submitPaymentOrder(
        planId: String,
        amountUsd: Long,
        amountIqd: Long,
        method: PaymentMethodConfig,
        screenshotBase64: String,
        transferNote: String,
        successMsg: String,
        onSuccess: () -> Unit
    ) {
        if (_isSubmittingOrder.value) return
        viewModelScope.launch {
            val uid = awaitUserReady() ?: return@launch
            _isSubmittingOrder.value = true
            try {
                val user = Firebase.auth.currentUser
                val profile = userProfile.value
                val name = profile?.name?.ifBlank { user?.displayName.orEmpty() }
                    ?: user?.displayName?.ifBlank { "Creator" }
                    ?: "Creator"
                val email = profile?.email?.ifBlank { user?.email.orEmpty() }
                    ?: user?.email.orEmpty()

                val res = repository.submitPaymentOrder(
                    userId = uid,
                    userName = name,
                    userEmail = email,
                    planId = planId,
                    amountUsd = amountUsd,
                    amountIqd = amountIqd,
                    paymentMethodId = method.methodId.ifBlank { method.id },
                    paymentMethodName = method.displayName,
                    screenshotBase64 = screenshotBase64,
                    transferNote = transferNote
                )
                if (res.isSuccess) {
                    _bannerMessage.value = successMsg
                    onSuccess()
                } else {
                    _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Order submission failed"
                }
            } finally {
                _isSubmittingOrder.value = false
            }
        }
    }

    fun approvePaymentOrder(order: PaymentOrder, adminNote: String = "", successMsg: String) {
        viewModelScope.launch {
            val res = repository.approvePaymentOrder(order, adminNote)
            _bannerMessage.value = if (res.isSuccess) successMsg else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun rejectPaymentOrder(orderId: String, adminNote: String = "", successMsg: String) {
        viewModelScope.launch {
            val res = repository.rejectPaymentOrder(orderId, adminNote)
            _bannerMessage.value = if (res.isSuccess) successMsg else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun savePaymentMethodConfig(config: PaymentMethodConfig, successMsg: String) {
        viewModelScope.launch {
            val res = repository.savePaymentMethodConfig(config)
            _bannerMessage.value = if (res.isSuccess) successMsg else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveBillingSettings(settings: BillingSettings, successMsg: String) {
        viewModelScope.launch {
            val res = repository.saveBillingSettings(settings)
            _bannerMessage.value = if (res.isSuccess) successMsg else res.exceptionOrNull()?.localizedMessage
        }
    }

    private fun encodeThumbnailBase64(bitmap: Bitmap): String {
        val maxDim = 640
        val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val stream = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.JPEG, 70, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        fun provideFactory(
            context: Context,
            databaseId: String,
            initialUserId: String?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = FirebaseFirestore.getInstance(databaseId)
                val prefs = appContext.getSharedPreferences("rayanexo_session", Context.MODE_PRIVATE)
                MainViewModel(
                    repository = RayanexoRepository(db),
                    aiRepository = AiRepository(),
                    initialUserId = initialUserId,
                    prefs = prefs,
                    cacheDir = appContext.cacheDir
                )
            }
        }
    }
}
