package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ADMIN_EMAIL_ADDRESS
import com.example.data.model.StudioMode
import com.example.security.configureAppCheck
import com.example.ui.DarkGptViewModel
import com.example.ui.StreamState
import com.example.ui.components.DarkGptDrawerContent
import com.example.ui.components.DrawerDestination
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.CodeHelperScreen
import com.example.ui.screens.DocumentToolsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GameCreatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageGeneratorScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.UpgradeScreen
import com.example.ui.screens.VideoGeneratorScreen
import com.example.ui.screens.VoiceStudioScreen
import com.example.ui.screens.attemptAutoSignIn
import com.example.ui.screens.signOutUser
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkGptTheme
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SilverText
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class DarkGptTab(val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, Icons.Rounded.Home),
    IMAGE(R.string.nav_image, Icons.Rounded.Image),
    TOOLS(R.string.nav_tools, Icons.Rounded.Apps),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person)
}

enum class StudioSubScreen {
    NONE,
    VIDEO_STUDIO,
    CODE_HELPER,
    GAME_CREATOR,
    DOCUMENT_TOOLS,
    VOICE_STUDIO,
    CHAT_HISTORY,
    FAVORITES,
    UPGRADE,
    ADMIN_DASHBOARD
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase and App Check before any AI/Firestore calls
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            configureAppCheck(this, intent)
        }

        enableEdgeToEdge()
        setContent {
            DarkGptTheme {
                DarkGptAppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { configureAppCheck(this, intent) }
    }
}

@Composable
fun DarkGptAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth: FirebaseAuth? = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                Firebase.auth
            } else {
                null
            }
        }.getOrNull()
    }

    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
    var splashDone by rememberSaveable { mutableStateOf(false) }
    var targetProgress by remember { mutableFloatStateOf(0.25f) }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 700),
        label = "splash_progress"
    )

    DisposableEffect(auth) {
        if (auth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(auth) {
        targetProgress = 0.65f
        if (auth != null && auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = auth.currentUser
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
        delay(950L)
        targetProgress = 1.0f
        delay(350L)
        splashDone = true
    }

    if (!splashDone) {
        SplashScreen(
            statusText = "Initializing AI...",
            progress = animatedProgress
        )
    } else {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = auth?.currentUser ?: runCatching { Firebase.auth.currentUser }.getOrNull()
                }
            )
        } else {
            key(user.uid) {
                DarkGptStudioShell(user = user)
            }
        }
    }
}

@Composable
fun DarkGptStudioShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val isAdminUser = user.email == ADMIN_EMAIL_ADDRESS && user.isEmailVerified

    val vm: DarkGptViewModel = viewModel(
        key = user.uid,
        factory = DarkGptViewModel.provideFactory(
            currentUserId = user.uid,
            displayName = user.displayName ?: "Creator",
            photoUrl = user.photoUrl?.toString(),
            isAdminUser = isAdminUser
        )
    )

    var currentTab by rememberSaveable { mutableStateOf(DarkGptTab.HOME) }
    var activeSubScreen by rememberSaveable { mutableStateOf(StudioSubScreen.NONE) }
    var initialCodeLang by rememberSaveable { mutableStateOf<String?>(null) }
    var initialCodeAction by rememberSaveable { mutableStateOf<String?>(null) }
    var initialDocTool by rememberSaveable { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val chatsState by vm.chatsState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val activeConversationId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by vm.activeConversationMessages.collectAsStateWithLifecycle()
    val creationsState by vm.creationsState.collectAsStateWithLifecycle()
    val featureConfig by vm.featureConfig.collectAsStateWithLifecycle()
    val myPaymentsState by vm.myPaymentRequestsState.collectAsStateWithLifecycle()
    val isSubmittingPayment by vm.isSubmittingPayment.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()
    val adminPaymentsState by vm.adminPaymentRequestsState.collectAsStateWithLifecycle()
    val adminLogsState by vm.adminLogsState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingReply.collectAsStateWithLifecycle()
    val activeMode by vm.activeMode.collectAsStateWithLifecycle()
    val isSendingChat by vm.isSendingChat.collectAsStateWithLifecycle()
    val chatError by vm.chatError.collectAsStateWithLifecycle()
    val imageGenState by vm.imageGenState.collectAsStateWithLifecycle()
    val videoGenState by vm.videoGenState.collectAsStateWithLifecycle()
    val videoAssistState by vm.videoAssistState.collectAsStateWithLifecycle()
    val codeStudioState by vm.codeStudioState.collectAsStateWithLifecycle()
    val gameCreatorState by vm.gameCreatorState.collectAsStateWithLifecycle()
    val docToolsState by vm.docToolsState.collectAsStateWithLifecycle()
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by vm.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by vm.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by vm.voiceError.collectAsStateWithLifecycle()
    val cachedThumbnails by vm.cachedThumbnails.collectAsStateWithLifecycle()
    val cameraProfiles by vm.cameraProfiles.collectAsStateWithLifecycle()
    val selectedCameraProfile by vm.selectedCameraProfile.collectAsStateWithLifecycle()
    val statusToast by vm.statusToast.collectAsStateWithLifecycle()

    var pendingVoiceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val cb = pendingVoiceCallback
        pendingVoiceCallback = null
        if (granted && cb != null) {
            vm.startVoiceDictation(cb)
        } else if (!granted) {
            vm.showToast("Microphone permission is needed for voice input.")
        }
    }

    val startVoiceWithPermission: ((String) -> Unit) -> Unit = { callback ->
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.startVoiceDictation(callback)
        } else {
            pendingVoiceCallback = callback
            try {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } catch (_: Exception) {
                pendingVoiceCallback = null
                vm.showToast("Unable to request microphone permission on this device.")
            }
        }
    }

    LaunchedEffect(statusToast) {
        statusToast?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusToast()
        }
    }

    BackHandler(
        enabled = drawerState.isOpen ||
            activeSubScreen != StudioSubScreen.NONE ||
            currentTab != DarkGptTab.HOME ||
            activeConversationId != null
    ) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            activeSubScreen != StudioSubScreen.NONE -> activeSubScreen = StudioSubScreen.NONE
            currentTab != DarkGptTab.HOME -> currentTab = DarkGptTab.HOME
            activeConversationId != null -> vm.startNewChat()
        }
    }

    val loadedProfile = (profileState as? StreamState.Success)?.data
    val effectiveName = loadedProfile?.displayName ?: user.displayName ?: "Creator"
    val effectivePhoto = loadedProfile?.photoUrl ?: user.photoUrl?.toString()
    val todayUtc = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }
    val planLabel = when {
        isAdminUser -> "ADMIN (PLUS+PRO)"
        else -> loadedProfile?.effectivePlan(false) ?: "FREE"
    }
    val dailyLimit = when {
        isAdminUser || planLabel == "PRO" -> featureConfig.proDailyLimit
        planLabel == "PLUS" -> featureConfig.plusDailyLimit
        else -> featureConfig.freeDailyLimit
    }
    val usedToday = if (loadedProfile?.lastUsageDate == todayUtc) loadedProfile.dailyRequestsUsed else 0L
    val quotaLabel = if (isAdminUser) "Unlimited" else "$usedToday/$dailyLimit today"

    val drawerSelected = when {
        activeSubScreen == StudioSubScreen.VIDEO_STUDIO -> DrawerDestination.VIDEO_GENERATOR
        activeSubScreen == StudioSubScreen.CODE_HELPER -> DrawerDestination.CODE_HELPER
        activeSubScreen == StudioSubScreen.GAME_CREATOR -> DrawerDestination.GAME_CREATOR
        activeSubScreen == StudioSubScreen.DOCUMENT_TOOLS -> DrawerDestination.DOCUMENT_TOOLS
        activeSubScreen == StudioSubScreen.VOICE_STUDIO -> DrawerDestination.VOICE_STUDIO
        activeSubScreen == StudioSubScreen.CHAT_HISTORY -> DrawerDestination.CHAT_HISTORY
        activeSubScreen == StudioSubScreen.FAVORITES -> DrawerDestination.FAVORITES
        activeSubScreen == StudioSubScreen.UPGRADE -> DrawerDestination.UPGRADE
        activeSubScreen == StudioSubScreen.ADMIN_DASHBOARD -> DrawerDestination.ADMIN_DASHBOARD
        currentTab == DarkGptTab.IMAGE -> DrawerDestination.IMAGE_GENERATOR
        currentTab == DarkGptTab.PROFILE -> DrawerDestination.SETTINGS
        else -> DrawerDestination.NEW_CHAT
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DarkGptDrawerContent(
                selectedDestination = drawerSelected,
                isAdminUser = isAdminUser,
                onClose = { scope.launch { drawerState.close() } },
                onSelect = { dest ->
                    scope.launch { drawerState.close() }
                    when (dest) {
                        DrawerDestination.NEW_CHAT -> {
                            activeSubScreen = StudioSubScreen.NONE
                            currentTab = DarkGptTab.HOME
                            vm.startNewChat()
                        }
                        DrawerDestination.IMAGE_GENERATOR -> {
                            activeSubScreen = StudioSubScreen.NONE
                            currentTab = DarkGptTab.IMAGE
                        }
                        DrawerDestination.VIDEO_GENERATOR -> activeSubScreen = StudioSubScreen.VIDEO_STUDIO
                        DrawerDestination.CODE_HELPER -> activeSubScreen = StudioSubScreen.CODE_HELPER
                        DrawerDestination.GAME_CREATOR -> activeSubScreen = StudioSubScreen.GAME_CREATOR
                        DrawerDestination.DOCUMENT_TOOLS -> activeSubScreen = StudioSubScreen.DOCUMENT_TOOLS
                        DrawerDestination.VOICE_STUDIO -> activeSubScreen = StudioSubScreen.VOICE_STUDIO
                        DrawerDestination.CHAT_HISTORY -> activeSubScreen = StudioSubScreen.CHAT_HISTORY
                        DrawerDestination.FAVORITES -> activeSubScreen = StudioSubScreen.FAVORITES
                        DrawerDestination.UPGRADE -> activeSubScreen = StudioSubScreen.UPGRADE
                        DrawerDestination.ADMIN_DASHBOARD -> {
                            if (isAdminUser) activeSubScreen = StudioSubScreen.ADMIN_DASHBOARD
                        }
                        DrawerDestination.SETTINGS -> {
                            activeSubScreen = StudioSubScreen.NONE
                            currentTab = DarkGptTab.PROFILE
                        }
                        DrawerDestination.ABOUT -> showAboutDialog = true
                        DrawerDestination.SHARE -> shareAppInvite(context, vm::showToast)
                    }
                }
            )
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp
            val showBottomOrRail = activeSubScreen == StudioSubScreen.NONE

            Scaffold(
                containerColor = DarkObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showBottomOrRail && !useNavRail) {
                        NavigationBar(containerColor = DarkSurface) {
                            DarkGptTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonViolet,
                                        selectedTextColor = NeonViolet,
                                        indicatorColor = DarkSurfaceBright,
                                        unselectedIconColor = MutedSilver,
                                        unselectedTextColor = MutedSilver
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showBottomOrRail && useNavRail) {
                        NavigationRail(containerColor = DarkSurface) {
                            DarkGptTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyberTeal,
                                        selectedTextColor = CyberTeal,
                                        indicatorColor = DarkSurfaceBright,
                                        unselectedIconColor = MutedSilver,
                                        unselectedTextColor = MutedSilver
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (activeSubScreen) {
                        StudioSubScreen.VIDEO_STUDIO -> VideoGeneratorScreen(
                            videoGenState = videoGenState,
                            videoAssistState = videoAssistState,
                            creationsState = creationsState,
                            cachedThumbnails = cachedThumbnails,
                            cameraProfiles = cameraProfiles,
                            selectedCameraProfile = selectedCameraProfile,
                            onSelectCameraProfile = vm::selectCameraProfile,
                            onImportCameraXml = vm::importCameraXmlProfile,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onGenerateVideo = vm::generateVideo,
                            onGenerateVideoAssist = vm::generateVideoDirectorAssist,
                            onOpenSavedVideo = vm::openSavedVideo,
                            onToggleFavorite = vm::toggleCreationFavorite,
                            onDeleteCreation = vm::deleteCreation,
                            onSpeakNarration = vm::speakText,
                            onEnsureThumbnailLoaded = vm::ensureThumbnailLoaded,
                            onDecodePickedPhoto = vm::decodePickedPhoto,
                            onShowToast = vm::showToast
                        )

                        StudioSubScreen.CODE_HELPER -> CodeHelperScreen(
                            codeState = codeStudioState,
                            initialLanguage = initialCodeLang,
                            initialAction = initialCodeAction,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onRunCodeAssistant = vm::runCodeAssistant,
                            onSpeakText = vm::speakText,
                            onShowToast = vm::showToast
                        )

                        StudioSubScreen.GAME_CREATOR -> GameCreatorScreen(
                            gameState = gameCreatorState,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onRunGameCreator = vm::runGameCreator,
                            onSpeakText = vm::speakText,
                            onShowToast = vm::showToast
                        )

                        StudioSubScreen.DOCUMENT_TOOLS -> DocumentToolsScreen(
                            docToolsState = docToolsState,
                            initialTool = initialDocTool,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onRunTool = vm::runDocumentTool,
                            onValidateDoc = vm::validateAndReadDocument,
                            onSpeakText = vm::speakText,
                            onShowToast = vm::showToast
                        )

                        StudioSubScreen.VOICE_STUDIO -> VoiceStudioScreen(
                            voiceState = voiceState,
                            rmsLevel = rmsLevel,
                            partialTranscript = partialTranscript,
                            voiceError = voiceError,
                            streamingReply = streamingReply,
                            chatsState = chatsState,
                            settings = settings,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onStartListening = {
                                startVoiceWithPermission { spoken ->
                                    vm.sendChatMessage(spoken, overrideMode = StudioMode.VOICE)
                                }
                            },
                            onStopListening = vm::stopVoiceListening,
                            onSpeakText = vm::speakText,
                            onStopSpeaking = vm::stopSpeaking,
                            onLocaleChange = vm::setVoiceLocale,
                            onGenderChange = vm::setVoiceGender,
                            onTtsChange = vm::setTtsEnabled
                        )

                        StudioSubScreen.CHAT_HISTORY -> ChatHistoryScreen(
                            conversationsState = conversationsState,
                            chatsState = chatsState,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onNewChat = {
                                activeSubScreen = StudioSubScreen.NONE
                                currentTab = DarkGptTab.HOME
                                vm.startNewChat()
                            },
                            onOpenConversation = { convId ->
                                vm.selectConversation(convId)
                                activeSubScreen = StudioSubScreen.NONE
                                currentTab = DarkGptTab.HOME
                            },
                            onRenameConversation = vm::renameConversation,
                            onTogglePin = vm::toggleConversationPin,
                            onToggleFavorite = vm::toggleConversationFavorite,
                            onDeleteConversation = vm::deleteConversation
                        )

                        StudioSubScreen.FAVORITES -> FavoritesScreen(
                            conversationsState = conversationsState,
                            chatsState = chatsState,
                            creationsState = creationsState,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onOpenImage = { creation ->
                                vm.openSavedImage(creation)
                                activeSubScreen = StudioSubScreen.NONE
                                currentTab = DarkGptTab.IMAGE
                            },
                            onOpenVideo = { creation ->
                                vm.openSavedVideo(creation)
                                activeSubScreen = StudioSubScreen.VIDEO_STUDIO
                            },
                            onOpenConversation = { convId ->
                                vm.selectConversation(convId)
                                activeSubScreen = StudioSubScreen.NONE
                                currentTab = DarkGptTab.HOME
                            },
                            onOpenChat = {
                                activeSubScreen = StudioSubScreen.NONE
                                currentTab = DarkGptTab.HOME
                                vm.openChatView()
                            }
                        )

                        StudioSubScreen.UPGRADE -> UpgradeScreen(
                            userProfile = loadedProfile,
                            featureConfig = featureConfig,
                            isAdminUser = isAdminUser,
                            myPaymentsState = myPaymentsState,
                            isSubmittingPayment = isSubmittingPayment,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onRefreshStatus = vm::refreshSubscriptionStatus,
                            onSubmitPayment = vm::submitUpgradePayment,
                            onShowToast = vm::showToast
                        )

                        StudioSubScreen.ADMIN_DASHBOARD -> AdminDashboardScreen(
                            adminUsersState = adminUsersState,
                            adminPaymentsState = adminPaymentsState,
                            adminLogsState = adminLogsState,
                            featureConfig = featureConfig,
                            currentUserId = user.uid,
                            onBack = { activeSubScreen = StudioSubScreen.NONE },
                            onReviewPayment = vm::adminReviewPayment,
                            onSetUserPlan = vm::adminSetUserPlan,
                            onToggleBan = vm::adminToggleBan,
                            onSaveFeatureConfig = vm::adminSaveConfig
                        )

                        StudioSubScreen.NONE -> when (currentTab) {
                            DarkGptTab.HOME -> HomeScreen(
                                activeConversationId = activeConversationId,
                                activeMessages = activeMessages,
                                activeMode = activeMode,
                                personality = settings.personality,
                                chatFontSizeSp = settings.fontSize.bodySp,
                                planLabel = planLabel,
                                quotaLabel = quotaLabel,
                                streamingReply = streamingReply,
                                isSendingChat = isSendingChat,
                                chatError = chatError,
                                voiceState = voiceState,
                                partialTranscript = partialTranscript,
                                voiceError = voiceError,
                                isOnline = isOnline,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenVoiceStudio = { activeSubScreen = StudioSubScreen.VOICE_STUDIO },
                                onOpenVideoStudio = { activeSubScreen = StudioSubScreen.VIDEO_STUDIO },
                                onOpenImageStudio = { currentTab = DarkGptTab.IMAGE },
                                onOpenGameCreator = { activeSubScreen = StudioSubScreen.GAME_CREATOR },
                                onOpenCodeHelper = { lang, action ->
                                    initialCodeLang = lang
                                    initialCodeAction = action
                                    activeSubScreen = StudioSubScreen.CODE_HELPER
                                },
                                onOpenDocumentTool = { toolTitle ->
                                    initialDocTool = toolTitle
                                    activeSubScreen = StudioSubScreen.DOCUMENT_TOOLS
                                },
                                onOpenSettings = { currentTab = DarkGptTab.PROFILE },
                                onOpenUpgrade = { activeSubScreen = StudioSubScreen.UPGRADE },
                                onOpenHistory = { activeSubScreen = StudioSubScreen.CHAT_HISTORY },
                                onSelectPersonality = vm::setPersonality,
                                onNewChat = vm::startNewChat,
                                onClearConversation = vm::clearCurrentConversation,
                                onDeleteConversation = vm::deleteConversation,
                                onBuildExportText = vm::exportActiveConversationText,
                                onSendPrompt = { prompt, bmp, doc ->
                                    vm.sendChatMessage(prompt, bmp, doc)
                                },
                                onEditAndResend = vm::editUserMessageAndAsk,
                                onRegenerateLast = vm::regenerateLastReply,
                                onDeleteMessage = vm::deleteChatMessage,
                                onToggleChatFavorite = vm::toggleChatFavorite,
                                onSpeakText = vm::speakText,
                                onStopSpeaking = vm::stopSpeaking,
                                onStartVoiceInput = startVoiceWithPermission,
                                onStopVoiceInput = vm::stopVoiceListening,
                                onDecodePickedPhoto = vm::decodePickedPhoto,
                                onValidateDoc = vm::validateAndReadDocument,
                                onShowToast = vm::showToast,
                                onDismissErrors = {
                                    vm.clearChatError()
                                    vm.clearVoiceError()
                                }
                            )

                            DarkGptTab.IMAGE -> ImageGeneratorScreen(
                                imageGenState = imageGenState,
                                creationsState = creationsState,
                                cachedThumbnails = cachedThumbnails,
                                cameraProfiles = cameraProfiles,
                                selectedCameraProfile = selectedCameraProfile,
                                onSelectCameraProfile = vm::selectCameraProfile,
                                onImportCameraXml = vm::importCameraXmlProfile,
                                onBack = { currentTab = DarkGptTab.HOME },
                                onGenerateImage = vm::generateImage,
                                onEditImage = vm::editImage,
                                onRemoveBackground = vm::removeBackground,
                                onEnhanceImage = vm::enhanceImage,
                                onSaveToGallery = vm::saveImageToDeviceGallery,
                                onOpenSavedImage = vm::openSavedImage,
                                onToggleFavorite = vm::toggleCreationFavorite,
                                onDeleteCreation = vm::deleteCreation,
                                onShareImage = { bmp, prompt ->
                                    shareGeneratedBitmap(context, bmp, prompt, vm::showToast)
                                },
                                onEnsureThumbnailLoaded = vm::ensureThumbnailLoaded,
                                onDecodePickedPhoto = vm::decodePickedPhoto,
                                onShowToast = vm::showToast
                            )

                            DarkGptTab.TOOLS -> ToolsScreen(
                                onBack = { currentTab = DarkGptTab.HOME },
                                onOpenChatMode = { mode, starter ->
                                    currentTab = DarkGptTab.HOME
                                    vm.setStudioMode(mode, starter)
                                    if (starter == null) vm.openChatView()
                                },
                                onOpenImageStudio = { currentTab = DarkGptTab.IMAGE },
                                onOpenVideoStudio = { activeSubScreen = StudioSubScreen.VIDEO_STUDIO },
                                onOpenCodeHelper = {
                                    initialCodeLang = null
                                    initialCodeAction = null
                                    activeSubScreen = StudioSubScreen.CODE_HELPER
                                },
                                onOpenGameCreator = { activeSubScreen = StudioSubScreen.GAME_CREATOR },
                                onOpenDocumentTools = {
                                    initialDocTool = null
                                    activeSubScreen = StudioSubScreen.DOCUMENT_TOOLS
                                },
                                onOpenVoiceStudio = { activeSubScreen = StudioSubScreen.VOICE_STUDIO },
                                onOpenFavorites = { activeSubScreen = StudioSubScreen.FAVORITES },
                                onOpenUpgrade = { activeSubScreen = StudioSubScreen.UPGRADE },
                                onSpeakTtsSample = vm::speakText
                            )

                            DarkGptTab.PROFILE -> ProfileSettingsScreen(
                                displayName = effectiveName,
                                userId = user.uid,
                                photoUrl = effectivePhoto,
                                userProfile = loadedProfile,
                                featureConfig = featureConfig,
                                settings = settings,
                                isAdminUser = isAdminUser,
                                activeHasMessages = activeMessages.isNotEmpty(),
                                onBack = { currentTab = DarkGptTab.HOME },
                                onTtsChange = vm::setTtsEnabled,
                                onNotificationsChange = vm::setNotificationsEnabled,
                                onFontSizeChange = vm::setFontSize,
                                onLocaleChange = vm::setVoiceLocale,
                                onGenderChange = vm::setVoiceGender,
                                onPersonalityChange = vm::setPersonality,
                                onBuildExportText = vm::exportActiveConversationText,
                                onShowToast = vm::showToast,
                                onOpenUpgrade = { activeSubScreen = StudioSubScreen.UPGRADE },
                                onOpenAdminDashboard = {
                                    if (isAdminUser) activeSubScreen = StudioSubScreen.ADMIN_DASHBOARD
                                },
                                onClearHistory = vm::clearChatHistory,
                                onDeleteAccount = {
                                    vm.deleteAccount {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = {}
                                        )
                                    }
                                },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onBeforeSignOut = vm::prepareForSignOut
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("About Dark GPT") },
            text = {
                Text(
                    "Dark GPT v2.0\n\nAdvanced AI suite featuring multilingual chat (English, Nepali, Hindi, Japanese), photo & PDF understanding, AI Image Studio (with BG cut & enhance), AI Video Studio, Coding Assistant, playable HTML5 Game Creator, Document Tools, and Voice Assistant."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = NeonViolet)
                }
            }
        )
    }
}

private fun shareAppInvite(context: Context, onShowToast: (String) -> Unit) {
    try {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Check out Dark GPT — AI Chat, Image & Video Studio, Code Helper, and Playable Game Creator!"
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Dark GPT"))
    } catch (_: Exception) {
        onShowToast("No app available to share.")
    }
}

private fun shareGeneratedBitmap(
    context: Context,
    bitmap: Bitmap,
    prompt: String,
    onShowToast: (String) -> Unit
) {
    if (bitmap.isRecycled) {
        onShowToast("Image is no longer in memory. Re-open it from gallery first.")
        return
    }
    try {
        val dir = File(context.cacheDir, "shared_images").apply { if (!exists()) mkdirs() }
        val outFile = File(dir, "dark_gpt_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Created with Dark GPT: $prompt")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share AI Image"))
    } catch (_: Exception) {
        onShowToast("Unable to share image on this device.")
    }
}
