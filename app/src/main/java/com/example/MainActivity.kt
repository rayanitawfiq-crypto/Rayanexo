package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.LocalStrings
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.ui.MainViewModel
import com.example.ui.StreamState
import com.example.ui.auth.authStateFlow
import com.example.ui.components.RayanexoDrawerContent
import com.example.ui.components.RayanexoSplashOverlay
import com.example.ui.components.SettingsModalSheet
import com.example.ui.components.SignInPromptSheet
import com.example.ui.components.WorkspaceSection
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AskAnythingScreen
import com.example.ui.screens.BuildWebsiteScreen
import com.example.ui.screens.ImageCreateScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.UpgradeAndCheckoutScreen
import com.example.ui.screens.VideoAiScreen
import com.example.ui.theme.RayanexoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            RayanexoRoot()
        }
    }
}

@Composable
fun RayanexoRoot() {
    val context = LocalContext.current
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("rayanexo_session", Context.MODE_PRIVATE)
    }

    var localLanguage by rememberSaveable {
        mutableStateOf(AppLanguage.fromCode(prefs.getString("pref_lang", null)))
    }
    var localTheme by rememberSaveable {
        mutableStateOf(AppThemeMode.fromCode(prefs.getString("pref_theme", null)))
    }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (showSplash) {
            delay(700)
            showSplash = false
        }
    }

    val layoutDirection = if (localLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val activeStrings = remember(localLanguage) { stringsFor(localLanguage) }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalStrings provides activeStrings
    ) {
        RayanexoTheme(
            themeMode = localTheme,
            isRtl = localLanguage.isRtl
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RayanexoWorkspace(
                        currentUser = currentUser,
                        language = localLanguage,
                        themeMode = localTheme,
                        onLanguageChanged = { lang ->
                            localLanguage = lang
                            prefs.edit().putString("pref_lang", lang.code).apply()
                        },
                        onThemeChanged = { mode ->
                            localTheme = mode
                            prefs.edit().putString("pref_theme", mode.code).apply()
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showSplash,
                    exit = fadeOut(animationSpec = tween(320))
                ) {
                    RayanexoSplashOverlay()
                }
            }
        }
    }
}

@Composable
private fun RayanexoWorkspace(
    currentUser: FirebaseUser?,
    language: AppLanguage,
    themeMode: AppThemeMode,
    onLanguageChanged: (AppLanguage) -> Unit,
    onThemeChanged: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val viewModel: MainViewModel = viewModel(
        factory = MainViewModel.provideFactory(
            context = context,
            databaseId = databaseId,
            initialUserId = currentUser?.uid
        )
    )

    LaunchedEffect(currentUser?.uid) {
        viewModel.onAuthStateChanged(currentUser)
    }

    val isSignedIn = currentUser != null
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userProfile?.preferredLanguage, userProfile?.preferredTheme) {
        userProfile?.let { profile ->
            val remoteLang = AppLanguage.fromCode(profile.preferredLanguage)
            val remoteTheme = AppThemeMode.fromCode(profile.preferredTheme)
            if (remoteLang != language) onLanguageChanged(remoteLang)
            if (remoteTheme != themeMode) onThemeChanged(remoteTheme)
        }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    var currentSection by rememberSaveable { mutableStateOf(WorkspaceSection.ASK) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var settingsInitialSection by rememberSaveable { mutableStateOf<String?>(null) }
    var showSignInSheet by rememberSaveable { mutableStateOf(false) }
    var pendingPostSignInAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val chats = (chatsState as? StreamState.Success)?.data ?: emptyList()

    val requestSignInForAction: (() -> Unit) -> Unit = { action ->
        if (Firebase.auth.currentUser != null) {
            action()
        } else {
            pendingPostSignInAction = action
            showSignInSheet = true
        }
    }

    val openSettingsAt: (String?) -> Unit = { section ->
        scope.launch { drawerState.close() }
        settingsInitialSection = section
        showSettingsSheet = true
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && currentSection != WorkspaceSection.ASK) {
        currentSection = WorkspaceSection.ASK
    }

    val drawerContent: @Composable () -> Unit = {
        RayanexoDrawerContent(
            currentSection = currentSection,
            selectedChatId = selectedChatId,
            chats = chats,
            userProfile = userProfile,
            isSignedIn = isSignedIn,
            isAdmin = isAdmin,
            onCloseDrawer = { scope.launch { drawerState.close() } },
            onNewChat = {
                viewModel.startNewChat()
                currentSection = WorkspaceSection.ASK
            },
            onSelectSection = { section -> currentSection = section },
            onSelectChat = { chatId ->
                viewModel.selectChat(chatId)
                currentSection = WorkspaceSection.ASK
            },
            onRenameChat = { id, newTitle -> viewModel.renameChat(id, newTitle) },
            onDeleteChat = { id -> viewModel.deleteChat(id) },
            onOpenSettings = openSettingsAt,
            onRequestSignIn = {
                pendingPostSignInAction = null
                showSignInSheet = true
            }
        )
    }

    val workspaceScaffold: @Composable (openDrawerAction: () -> Unit) -> Unit = { openDrawerAction ->
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                AnimatedContent(
                    targetState = currentSection,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "workspace_transition"
                ) { section ->
                    when (section) {
                        WorkspaceSection.ASK -> AskAnythingScreen(
                            viewModel = viewModel,
                            isSignedIn = isSignedIn,
                            onOpenDrawer = openDrawerAction,
                            onOpenUpgrade = { currentSection = WorkspaceSection.UPGRADE },
                            onAvatarClicked = {
                                if (isSignedIn) {
                                    openSettingsAt("account")
                                } else {
                                    pendingPostSignInAction = null
                                    showSignInSheet = true
                                }
                            },
                            onRequireSignIn = requestSignInForAction
                        )
                        WorkspaceSection.IMAGES -> ImageCreateScreen(
                            viewModel = viewModel,
                            isSignedIn = isSignedIn,
                            onOpenDrawer = openDrawerAction,
                            onRequireSignIn = requestSignInForAction
                        )
                        WorkspaceSection.VIDEOS -> VideoAiScreen(
                            viewModel = viewModel,
                            isSignedIn = isSignedIn,
                            onOpenDrawer = openDrawerAction,
                            onRequireSignIn = requestSignInForAction
                        )
                        WorkspaceSection.WEBSITE -> BuildWebsiteScreen(
                            viewModel = viewModel,
                            isSignedIn = isSignedIn,
                            onOpenDrawer = openDrawerAction,
                            onRequireSignIn = requestSignInForAction
                        )
                        WorkspaceSection.LIBRARY -> LibraryScreen(
                            viewModel = viewModel,
                            isSignedIn = isSignedIn,
                            onOpenDrawer = openDrawerAction,
                            onOpenSettings = { openSettingsAt(null) },
                            onRequestSignIn = {
                                pendingPostSignInAction = null
                                showSignInSheet = true
                            },
                            onOpenWebsite = { creation ->
                                viewModel.loadWebsiteFromLibrary(creation)
                                currentSection = WorkspaceSection.WEBSITE
                            },
                            onOpenChat = { chatId ->
                                viewModel.selectChat(chatId)
                                currentSection = WorkspaceSection.ASK
                            }
                        )
                        WorkspaceSection.UPGRADE -> UpgradeAndCheckoutScreen(
                            viewModel = viewModel,
                            isSignedIn = isSignedIn,
                            onBack = { currentSection = WorkspaceSection.ASK },
                            onRequireSignIn = requestSignInForAction
                        )
                        WorkspaceSection.ADMIN -> {
                            if (isAdmin) {
                                AdminPanelScreen(
                                    viewModel = viewModel,
                                    onBack = { currentSection = WorkspaceSection.ASK }
                                )
                            } else {
                                currentSection = WorkspaceSection.ASK
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp
        if (isWideScreen) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(310.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.background
                    ) {
                        drawerContent()
                    }
                }
            ) {
                workspaceScaffold {}
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(320.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.background
                    ) {
                        drawerContent()
                    }
                }
            ) {
                workspaceScaffold { scope.launch { drawerState.open() } }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsModalSheet(
            userProfile = userProfile,
            isSignedIn = isSignedIn,
            isAdmin = isAdmin,
            language = language,
            themeMode = themeMode,
            selectedModel = selectedModel,
            initialExpandedSection = settingsInitialSection,
            onDismiss = { showSettingsSheet = false },
            onRequestSignIn = {
                pendingPostSignInAction = null
                showSignInSheet = true
            },
            onOpenUpgradePage = { currentSection = WorkspaceSection.UPGRADE },
            onOpenAdminPanel = { if (isAdmin) currentSection = WorkspaceSection.ADMIN },
            onLanguageChange = { lang ->
                onLanguageChanged(lang)
                if (isSignedIn) viewModel.updatePreferences(lang, themeMode)
            },
            onThemeChange = { mode ->
                onThemeChanged(mode)
                if (isSignedIn) viewModel.updatePreferences(language, mode)
            },
            onModelChange = { opt ->
                viewModel.selectModel(opt)
            }
        )
    }

    if (showSignInSheet) {
        SignInPromptSheet(
            onDismiss = {
                showSignInSheet = false
                pendingPostSignInAction = null
            },
            onSignedIn = {
                val signedInUser = Firebase.auth.currentUser
                viewModel.onAuthStateChanged(signedInUser)
                showSignInSheet = false
                val actionToRun = pendingPostSignInAction
                pendingPostSignInAction = null
                actionToRun?.invoke()
            }
        )
    }
}
