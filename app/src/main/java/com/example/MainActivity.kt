package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.core.FirestoreProvider
import com.example.core.UiState
import com.example.data.local.ActiveChatScreenState
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.FamilyNotificationTracker
import com.example.data.local.NotificationCategory
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette
import com.example.data.local.UserAppPreferences
import com.example.data.model.ChatMessageType
import com.example.data.model.EventCategory
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.remote.DriveBackendClient
import com.example.data.repository.AuthFamilyRepository
import com.example.data.repository.BabyJournalRepository
import com.example.data.repository.MediaHomeJournalRepository
import com.example.data.repository.PlannerFinanceRepository
import com.example.data.repository.TimeCapsuleAndVoiceRepository
import com.example.notifications.FamilyAlarmManager
import com.example.notifications.FamilyChatNotificationManager
import com.example.worker.FamilySyncNotificationWorker
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.screens.AlshamiraRecapScreen
import com.example.ui.screens.AppRoute
import com.example.ui.screens.BabyJournalScreen
import com.example.ui.screens.CloudStorageScreen
import com.example.ui.screens.CoupleChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EmergencyContactsScreen
import com.example.ui.screens.FamilyMemoriesScreen
import com.example.ui.screens.FamilyOnboardingGateScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.LoveCornerScreen
import com.example.ui.screens.MyHomeScreen
import com.example.ui.screens.MyJournalScreen
import com.example.ui.screens.NotificationsDialog
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashDedicationScreen
import com.example.ui.screens.TimeCapsuleScreen
import com.example.ui.theme.OurLittleHomeTheme
import com.example.ui.viewmodel.BabyJournalViewModel
import com.example.ui.viewmodel.FamilyShellViewModel
import com.example.ui.viewmodel.MediaHomeJournalViewModel
import com.example.ui.viewmodel.PlannerFinanceViewModel
import com.example.ui.viewmodel.TimeCapsuleAndVoiceViewModel
import com.example.widget.FamilyHomeWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class BottomTabItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    private var pendingTargetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FamilyAlarmManager.ensureNotificationChannels(this)
        extractTargetRoute(intent)
        setContent {
            val prefsRepo = remember { AppPreferencesRepository(applicationContext) }
            val preferences by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserAppPreferences()
            )
            val systemDark = isSystemInDarkTheme()
            val isNightMode = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            OurLittleHomeTheme(
                themeMode = preferences.themeMode,
                themePalette = preferences.themePalette
            ) {
                var showSplash by remember { mutableStateOf(pendingTargetRoute.isNullOrBlank()) }
                var autoContinueSplash by remember { mutableStateOf(true) }

                LaunchedEffect(pendingTargetRoute) {
                    if (!pendingTargetRoute.isNullOrBlank()) {
                        showSplash = false
                    }
                }

                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 500),
                    label = "root_splash_crossfade"
                ) { isSplash ->
                    if (isSplash) {
                        SplashDedicationScreen(
                            autoContinue = autoContinueSplash,
                            onContinue = { showSplash = false }
                        )
                    } else {
                        OurLittleHomeRoot(
                            preferences = preferences,
                            prefsRepo = prefsRepo,
                            isNightMode = isNightMode,
                            pendingTargetRoute = pendingTargetRoute,
                            onConsumeTargetRoute = { pendingTargetRoute = null },
                            onReplayDedication = {
                                autoContinueSplash = false
                                showSplash = true
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTargetRoute(intent)
    }

    private fun extractTargetRoute(intent: Intent?) {
        val route = intent?.getStringExtra(FamilyAlarmManager.EXTRA_TARGET_ROUTE)
            ?.takeIf { it.isNotBlank() }
        if (route != null) {
            pendingTargetRoute = route
        }
    }
}

@Composable
fun OurLittleHomeRoot(
    auth: FirebaseAuth = Firebase.auth,
    preferences: UserAppPreferences = UserAppPreferences(),
    prefsRepo: AppPreferencesRepository? = null,
    isNightMode: Boolean = isSystemInDarkTheme(),
    pendingTargetRoute: String? = null,
    onConsumeTargetRoute: () -> Unit = {},
    onReplayDedication: () -> Unit = {}
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        LoginScreen(onAuthSuccess = { /* AuthStateListener updates automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedFamilyApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Anggota Keluarga",
                userEmail = user.email ?: "",
                preferences = preferences,
                prefsRepo = prefsRepo,
                isNightMode = isNightMode,
                pendingTargetRoute = pendingTargetRoute,
                onConsumeTargetRoute = onConsumeTargetRoute,
                onReplayDedication = onReplayDedication
            )
        }
    }
}

@Composable
private fun AuthenticatedFamilyApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    preferences: UserAppPreferences,
    prefsRepo: AppPreferencesRepository?,
    isNightMode: Boolean,
    pendingTargetRoute: String?,
    onConsumeTargetRoute: () -> Unit,
    onReplayDedication: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val shellViewModel: FamilyShellViewModel = viewModel(
        key = "shell_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                val dao = AppDatabase.getInstance(app).pendingUploadDao()
                val driveClient = DriveBackendClient()
                FamilyShellViewModel(
                    authFamilyRepo = AuthFamilyRepository(db),
                    mediaHomeRepo = MediaHomeJournalRepository(db, driveBackend = driveClient),
                    pendingUploadDao = dao,
                    driveBackend = driveClient,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val membershipState by shellViewModel.membershipState.collectAsStateWithLifecycle()
    val activeFamily by shellViewModel.activeFamily.collectAsStateWithLifecycle()
    val driveState by shellViewModel.driveState.collectAsStateWithLifecycle()
    val feedback by shellViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isBusy by shellViewModel.isBusy.collectAsStateWithLifecycle()

    val onSignOutClick: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    when (val state = membershipState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingStateBox("Memeriksa keanggotaan keluarga...")
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                ErrorStateCard(state.message)
            }
        }
        is UiState.Success -> {
            val member = state.data
            if (member == null) {
                FamilyOnboardingGateScreen(
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    isBusy = isBusy,
                    backendConfigured = driveState.backendConfigured,
                    feedbackMessage = feedback,
                    onRedeemInvite = { code, relation ->
                        shellViewModel.redeemInviteCode(code, relation)
                    },
                    onBootstrapAdminBackend = { familyName ->
                        shellViewModel.bootstrapFamilyViaBackend(familyName)
                    },
                    onSignOut = onSignOutClick
                )
            } else {
                val resolvedFamily = activeFamily ?: Family(
                    id = member.familyId,
                    name = "Our Little Home",
                    createdBy = member.uid,
                    memberUids = member.memberUids.ifEmpty { listOf(member.uid) }
                )
                key("${member.uid}_${resolvedFamily.id}") {
                    MainFamilyNavigationHost(
                        currentUserId = currentUserId,
                        member = member,
                        family = resolvedFamily,
                        preferences = preferences,
                        prefsRepo = prefsRepo,
                        isNightMode = isNightMode,
                        shellViewModel = shellViewModel,
                        pendingTargetRoute = pendingTargetRoute,
                        onConsumeTargetRoute = onConsumeTargetRoute,
                        onReplayDedication = onReplayDedication,
                        onSignOut = onSignOutClick
                    )
                }
            }
        }
    }
}

@Composable
private fun MainFamilyNavigationHost(
    currentUserId: String,
    member: FamilyMember,
    family: Family,
    preferences: UserAppPreferences,
    prefsRepo: AppPreferencesRepository?,
    isNightMode: Boolean,
    shellViewModel: FamilyShellViewModel,
    pendingTargetRoute: String?,
    onConsumeTargetRoute: () -> Unit,
    onReplayDedication: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val plannerFinanceVm: PlannerFinanceViewModel = viewModel(
        key = "pf_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                PlannerFinanceViewModel(PlannerFinanceRepository(db), currentUserId)
            }
        }
    )

    val babyJournalVm: BabyJournalViewModel = viewModel(
        key = "baby_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                val mediaNotifRepo = MediaHomeJournalRepository(db, driveBackend = DriveBackendClient())
                BabyJournalViewModel(
                    repository = BabyJournalRepository(db),
                    currentUserId = currentUserId,
                    notificationRepo = mediaNotifRepo
                )
            }
        }
    )

    val mediaHomeVm: MediaHomeJournalViewModel = viewModel(
        key = "media_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                val dao = AppDatabase.getInstance(app).pendingUploadDao()
                val driveClient = DriveBackendClient()
                MediaHomeJournalViewModel(
                    repository = MediaHomeJournalRepository(db, driveBackend = driveClient),
                    pendingUploadDao = dao,
                    driveBackend = driveClient,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val capsuleVoiceVm: TimeCapsuleAndVoiceViewModel = viewModel(
        key = "capsule_voice_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                val driveClient = DriveBackendClient()
                TimeCapsuleAndVoiceViewModel(
                    repository = TimeCapsuleAndVoiceRepository(db),
                    driveBackend = driveClient,
                    currentUserId = currentUserId,
                    notificationRepo = MediaHomeJournalRepository(db, driveBackend = driveClient)
                )
            }
        }
    )

    val eventsState by plannerFinanceVm.eventsState.collectAsStateWithLifecycle()
    val tasksState by plannerFinanceVm.tasksState.collectAsStateWithLifecycle()
    val transactionsState by plannerFinanceVm.transactionsState.collectAsStateWithLifecycle()
    val budgetsState by plannerFinanceVm.budgetsState.collectAsStateWithLifecycle()
    val savingsGoalsState by plannerFinanceVm.savingsGoalsState.collectAsStateWithLifecycle()

    val babyProfilesState by babyJournalVm.profilesState.collectAsStateWithLifecycle()
    val growthState by babyJournalVm.growthState.collectAsStateWithLifecycle()
    val vaccinationsState by babyJournalVm.vaccinationsState.collectAsStateWithLifecycle()
    val milestonesState by babyJournalVm.milestonesState.collectAsStateWithLifecycle()
    val healthLogsState by babyJournalVm.healthLogsState.collectAsStateWithLifecycle()
    val emergencyContactsState by babyJournalVm.emergencyContactsState.collectAsStateWithLifecycle()

    val timeCapsulesState by capsuleVoiceVm.timeCapsulesState.collectAsStateWithLifecycle()
    val capsuleSlidesState by capsuleVoiceVm.capsuleSlidesState.collectAsStateWithLifecycle()
    val voiceMemoriesState by capsuleVoiceVm.voiceMemoriesState.collectAsStateWithLifecycle()
    val capsuleBusy by capsuleVoiceVm.isBusy.collectAsStateWithLifecycle()
    val capsuleProgress by capsuleVoiceVm.progressLabel.collectAsStateWithLifecycle()
    val capsuleMsg by capsuleVoiceVm.message.collectAsStateWithLifecycle()

    val albumsState by mediaHomeVm.albumsState.collectAsStateWithLifecycle()
    val mediaState by mediaHomeVm.mediaState.collectAsStateWithLifecycle()
    val shoppingListsState by mediaHomeVm.shoppingListsState.collectAsStateWithLifecycle()
    val shoppingItemsState by mediaHomeVm.shoppingItemsState.collectAsStateWithLifecycle()
    val recipesState by mediaHomeVm.recipesState.collectAsStateWithLifecycle()
    val mealPlansState by mediaHomeVm.weeklyMealPlansState.collectAsStateWithLifecycle()
    val journalState by mediaHomeVm.journalState.collectAsStateWithLifecycle()
    val loveMessagesState by mediaHomeVm.loveMessagesState.collectAsStateWithLifecycle()
    val coupleChatsState by mediaHomeVm.coupleChatsState.collectAsStateWithLifecycle()
    val couplePresenceState by mediaHomeVm.couplePresenceState.collectAsStateWithLifecycle()
    val notificationsState by mediaHomeVm.notificationsState.collectAsStateWithLifecycle()

    val familyMembers by shellViewModel.familyMembers.collectAsStateWithLifecycle()
    val adminInvites by shellViewModel.adminInvites.collectAsStateWithLifecycle()
    val uploadQueue by shellViewModel.uploadQueue.collectAsStateWithLifecycle()
    val driveState by shellViewModel.driveState.collectAsStateWithLifecycle()
    val unreadNotifs by shellViewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val fcmTokenReady by shellViewModel.fcmTokenReady.collectAsStateWithLifecycle()

    val shellMsg by shellViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val pfMsg by plannerFinanceVm.message.collectAsStateWithLifecycle()
    val babyMsg by babyJournalVm.message.collectAsStateWithLifecycle()
    val mediaMsg by mediaHomeVm.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(shellMsg) {
        shellMsg?.let { snackbarHostState.showSnackbar(it); shellViewModel.clearFeedback() }
    }
    LaunchedEffect(pfMsg) {
        pfMsg?.let { snackbarHostState.showSnackbar(it); plannerFinanceVm.clearMessage() }
    }
    LaunchedEffect(babyMsg) {
        babyMsg?.let { snackbarHostState.showSnackbar(it); babyJournalVm.clearMessage() }
    }
    LaunchedEffect(mediaMsg) {
        mediaMsg?.let { snackbarHostState.showSnackbar(it); mediaHomeVm.clearMessage() }
    }
    LaunchedEffect(capsuleMsg) {
        capsuleMsg?.let { snackbarHostState.showSnackbar(it); capsuleVoiceVm.clearMessage() }
    }

    var babyJournalInitialTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(mealPlansState, loveMessagesState) {
        val plans = (mealPlansState as? UiState.Success)?.data ?: emptyList()
        val loves = (loveMessagesState as? UiState.Success)?.data ?: emptyList()
        if (mealPlansState is UiState.Success || loveMessagesState is UiState.Success) {
            FamilyHomeWidgetProvider.syncFromFamilyData(context, plans, loves)
        }
    }

    var showNotifications by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomTabs = remember {
        listOf(
            BottomTabItem(AppRoute.DASHBOARD, "Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
            BottomTabItem(AppRoute.PLANNER, "Planner", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_planner"),
            BottomTabItem(AppRoute.FINANCE, "Keuangan", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
            BottomTabItem(AppRoute.BABY_JOURNAL, "Alshamira", Icons.Filled.ChildCare, Icons.Outlined.ChildCare, "nav_baby"),
            BottomTabItem(AppRoute.MEMORIES, "Memori", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_memories")
        )
    }

    val showBottomBar = bottomTabs.any { it.route.route == currentRoute }

    val navigateTo: (AppRoute) -> Unit = { target ->
        if (bottomTabs.any { it.route == target }) {
            navController.navigate(target.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(target.route) { launchSingleTop = true }
        }
    }

    // Periodic hybrid sync + foreground/background & active-route notification suppression
    LaunchedEffect(currentUserId) {
        FamilySyncNotificationWorker.enqueuePeriodic(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    ActiveChatScreenState.isAppInForeground = true
                    mediaHomeVm.touchMyPresence(family, member)
                }
                Lifecycle.Event.ON_STOP -> {
                    ActiveChatScreenState.isAppInForeground = false
                    FamilySyncNotificationWorker.enqueueImmediate(context)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ActiveChatScreenState.isAppInForeground = false
        }
    }

    DisposableEffect(currentRoute) {
        ActiveChatScreenState.currentRoute = currentRoute
        if (currentRoute == AppRoute.COUPLE_CHAT.route) {
            FamilyChatNotificationManager.clearChatNotifications(context)
        }
        onDispose { }
    }

    LaunchedEffect(currentRoute, notificationsState) {
        if (currentRoute == AppRoute.COUPLE_CHAT.route) {
            val unreadChatNotifs = (notificationsState as? UiState.Success)?.data.orEmpty()
                .filter {
                    it.readStatus == "UNREAD" &&
                        (it.moduleKey.equals("couple_chat", ignoreCase = true) ||
                            it.moduleKey.equals("miss_you", ignoreCase = true) ||
                            it.moduleKey.equals("date_invite", ignoreCase = true))
                }
            unreadChatNotifs.forEach { n -> mediaHomeVm.markNotificationRead(n.id) }
        }
    }

    LaunchedEffect(pendingTargetRoute) {
        val requested = pendingTargetRoute?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val mappedRoute = FamilyChatNotificationManager.resolveTargetRoute(requested)
        val target = AppRoute.entries.firstOrNull { it.route.equals(requested, ignoreCase = true) }
            ?: AppRoute.entries.firstOrNull { it.route.equals(mappedRoute, ignoreCase = true) }
            ?: AppRoute.COUPLE_CHAT
        navigateTo(target)
        onConsumeTargetRoute()
    }

    // Live App Tray Bridge: emit WhatsApp-style tray banners immediately when app is open on another screen or backgrounded
    val notifTracker = remember(context) { FamilyNotificationTracker(context) }
    var chatBridgeSeeded by remember(currentUserId) { mutableStateOf(false) }
    var knownChatIds by remember(currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(coupleChatsState, preferences) {
        val list = (coupleChatsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!chatBridgeSeeded) {
            knownChatIds = list.map { it.id }.toSet()
            list.lastOrNull()?.let { notifTracker.updateLastChatSeenMillis(currentUserId, it.sentAtMillis) }
            chatBridgeSeeded = true
            return@LaunchedEffect
        }
        val incoming = list.filter {
            it.id.isNotBlank() &&
                it.id !in knownChatIds &&
                it.createdBy != currentUserId &&
                !it.readByPartner
        }
        knownChatIds = knownChatIds + list.map { it.id }
        for (chat in incoming) {
            val key = "chat_${chat.id}"
            val enabled = FamilyChatNotificationManager.isCategoryEnabled(
                prefs = preferences,
                moduleKey = "couple_chat",
                messageType = chat.messageType
            )
            notifTracker.markNotified(key)
            notifTracker.updateLastChatSeenMillis(currentUserId, chat.sentAtMillis)
            if (enabled && !ActiveChatScreenState.isViewingCoupleChat()) {
                val preview = when (chat.messageType) {
                    ChatMessageType.PHOTO.name -> "📷 Mengirim foto: ${chat.message}"
                    ChatMessageType.VOICE.name -> "🎙️ ${chat.message}"
                    ChatMessageType.DATE_INVITE.name -> "💌 Ajakan Kencan: ${chat.inviteTitle ?: chat.message}"
                    ChatMessageType.DAILY_QUESTION.name -> "💬 Tanya Harian: ${chat.message}"
                    ChatMessageType.STICKER.name -> "✨ Stiker: ${chat.message}"
                    else -> chat.message
                }
                FamilyChatNotificationManager.showCoupleChatMessageNotification(
                    context = context,
                    senderName = chat.senderName.ifBlank { "Pasangan" },
                    body = preview,
                    timestampMillis = chat.sentAtMillis,
                    isMissYou = false
                )
            }
        }
    }

    var missYouSeeded by remember(currentUserId) { mutableStateOf(false) }
    var lastBridgeMissYouMs by remember(currentUserId) { mutableLongStateOf(0L) }
    LaunchedEffect(couplePresenceState, preferences) {
        val presences = (couplePresenceState as? UiState.Success)?.data ?: return@LaunchedEffect
        val partner = presences.firstOrNull { it.uid != currentUserId } ?: return@LaunchedEffect
        val pulseTs = partner.missYouPulseAtMillis
        if (!missYouSeeded) {
            lastBridgeMissYouMs = pulseTs
            if (pulseTs > 0L) notifTracker.updateLastMissYouMillis(currentUserId, pulseTs)
            missYouSeeded = true
            return@LaunchedEffect
        }
        if (pulseTs > lastBridgeMissYouMs) {
            lastBridgeMissYouMs = pulseTs
            val key = "miss_${partner.uid}_$pulseTs"
            if (!notifTracker.hasNotified(key)) {
                notifTracker.markNotified(key)
                notifTracker.updateLastMissYouMillis(currentUserId, pulseTs)
                if (preferences.notifMissYouAndDateEnabled && !ActiveChatScreenState.isViewingCoupleChat()) {
                    val sender = partner.missYouSenderName?.takeIf { it.isNotBlank() }
                        ?: partner.displayName.ifBlank { "Pasangan" }
                    FamilyChatNotificationManager.showCoupleChatMessageNotification(
                        context = context,
                        senderName = sender,
                        body = "Mengirim peluk hangat & sinyal kangen untukmu. Ketuk untuk balas!",
                        timestampMillis = pulseTs,
                        isMissYou = true
                    )
                }
            }
        }
    }

    LaunchedEffect(timeCapsulesState, preferences) {
        val capsules = (timeCapsulesState as? UiState.Success)?.data ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        for (capsule in capsules) {
            if (capsule.openedByParents || capsule.unlockAtMillis > now) continue
            val key = "capsule_unlock_${capsule.id}"
            if (notifTracker.hasNotified(key)) continue
            notifTracker.markNotified(key)
            if (preferences.notifLoveAndCapsuleEnabled && !ActiveChatScreenState.isViewingRoute(AppRoute.TIME_CAPSULE.route)) {
                FamilyChatNotificationManager.showFamilyEventNotification(
                    context = context,
                    eventKey = key,
                    moduleKey = "time_capsule",
                    title = "Kapsul Waktu Alshamira Terbuka ✨",
                    body = "Surat \"${capsule.title}\" sudah waktunya dibuka bersama!"
                )
            }
        }
    }

    var notifsSeeded by remember(currentUserId) { mutableStateOf(false) }
    var knownNotifIds by remember(currentUserId) { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(notificationsState, preferences) {
        val list = (notificationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!notifsSeeded) {
            knownNotifIds = list.map { it.id }.toSet()
            notifsSeeded = true
            return@LaunchedEffect
        }
        val incoming = list.filter {
            it.id.isNotBlank() &&
                it.id !in knownNotifIds &&
                it.createdBy != currentUserId &&
                it.readStatus == "UNREAD"
        }
        knownNotifIds = knownNotifIds + list.map { it.id }
        for (item in incoming) {
            // couple_chat & miss_you already trigger MessagingStyle/MissYou banners via chat & presence bridges
            if (item.moduleKey.equals("couple_chat", ignoreCase = true) ||
                item.moduleKey.equals("miss_you", ignoreCase = true)
            ) {
                continue
            }
            val key = "notif_${item.id}"
            if (notifTracker.hasNotified(key)) continue
            notifTracker.markNotified(key)
            if (FamilyChatNotificationManager.isCategoryEnabled(preferences, item.moduleKey)) {
                FamilyChatNotificationManager.showFamilyEventNotification(
                    context = context,
                    eventKey = key,
                    moduleKey = item.moduleKey,
                    title = item.title,
                    body = item.body
                )
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route.route
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.16f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "tab_icon_scale"
                            )
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == AppRoute.BABY_JOURNAL) babyJournalInitialTab = 0
                                    navigateTo(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.scale(iconScale)
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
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
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showBottomBar && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.safeDrawing
                    ) {
                        Spacer(Modifier.height(12.dp))
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route.route
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.16f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "rail_icon_scale"
                            )
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == AppRoute.BABY_JOURNAL) babyJournalInitialTab = 0
                                    navigateTo(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.scale(iconScale)
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoute.DASHBOARD.route,
                    enterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 14 } },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(260)) { -it / 14 } },
                    popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 14 } },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
            composable(AppRoute.DASHBOARD.route) {
                DashboardScreen(
                    member = member,
                    family = family,
                    eventsState = eventsState,
                    tasksState = tasksState,
                    transactionsState = transactionsState,
                    savingsGoalsState = savingsGoalsState,
                    babyProfilesState = babyProfilesState,
                    growthState = growthState,
                    vaccinationsState = vaccinationsState,
                    loveMessagesState = loveMessagesState,
                    coupleChatsState = coupleChatsState,
                    couplePresenceState = couplePresenceState,
                    familyMembers = familyMembers,
                    timeCapsulesState = timeCapsulesState,
                    voiceMemoriesState = voiceMemoriesState,
                    uploadQueue = uploadQueue,
                    unreadNotifications = unreadNotifs,
                    isNightMode = isNightMode,
                    customHeroPhotoPaths = preferences.customHeroPhotoPaths,
                    onToggleNightMode = {
                        scope.launch { prefsRepo?.toggleQuickNightMode(isNightMode) }
                    },
                    onAddHeroPhoto = { uri ->
                        scope.launch {
                            val savedPath = withContext(Dispatchers.IO) {
                                runCatching {
                                    val dir = File(context.filesDir, "hero_photos").apply { mkdirs() }
                                    val target = File(dir, "hero_${System.currentTimeMillis()}.jpg")
                                    context.contentResolver.openInputStream(uri)?.use { input ->
                                        target.outputStream().use { output -> input.copyTo(output) }
                                    }
                                    if (target.exists() && target.length() > 0L) target.absolutePath else null
                                }.getOrNull()
                            }
                            if (savedPath != null) {
                                prefsRepo?.addCustomHeroPhoto(savedPath)
                                snackbarHostState.showSnackbar("Foto beranda keluarga berhasil ditambahkan")
                            }
                        }
                    },
                    onAddSpecialMoment = { title, targetMillis, withAlarm ->
                        plannerFinanceVm.addEvent(
                            familyId = family.id,
                            memberUids = family.memberUids,
                            title = title,
                            eventDateMillis = targetMillis,
                            category = EventCategory.SPESIAL,
                            location = "Rumah Kecil Kita",
                            description = "Hitung mundur momen spesial keluarga",
                            reminderEnabled = withAlarm && preferences.alarmEnabled,
                            context = context,
                            toneMode = preferences.alarmToneMode
                        )
                    },
                    onQuickMoodSelect = { emoji, label ->
                        mediaHomeVm.updateMyMood(family, member, emoji, label)
                    },
                    onSendMissYouPulse = {
                        mediaHomeVm.sendMissYouPulse(family, member)
                    },
                    onResolveVoiceFile = { voice ->
                        capsuleVoiceVm.resolveVoiceMemoryFile(context, family.id, voice)
                    },
                    onOpenVoiceTab = {
                        babyJournalInitialTab = 4
                        navigateTo(AppRoute.BABY_JOURNAL)
                    },
                    onNavigate = { target ->
                        if (target == AppRoute.BABY_JOURNAL) babyJournalInitialTab = 0
                        navigateTo(target)
                    },
                    onOpenNotifications = { showNotifications = true }
                )
            }
            composable(AppRoute.PLANNER.route) {
                PlannerScreen(
                    family = family,
                    eventsState = eventsState,
                    tasksState = tasksState,
                    alarmToneMode = preferences.alarmToneMode,
                    viewModel = plannerFinanceVm
                )
            }
            composable(AppRoute.FINANCE.route) {
                FinanceScreen(
                    family = family,
                    currentUserId = currentUserId,
                    transactionsState = transactionsState,
                    budgetsState = budgetsState,
                    savingsGoalsState = savingsGoalsState,
                    viewModel = plannerFinanceVm
                )
            }
            composable(AppRoute.BABY_JOURNAL.route) {
                BabyJournalScreen(
                    family = family,
                    member = member,
                    profilesState = babyProfilesState,
                    growthState = growthState,
                    vaccinationsState = vaccinationsState,
                    milestonesState = milestonesState,
                    healthLogsState = healthLogsState,
                    alarmToneMode = preferences.alarmToneMode,
                    initialTab = babyJournalInitialTab,
                    viewModel = babyJournalVm,
                    capsuleVoiceVm = capsuleVoiceVm,
                    onOpenRecapPdf = { navigateTo(AppRoute.ALSHAMIRA_RECAP) },
                    onOpenEmergencyContacts = { navigateTo(AppRoute.EMERGENCY_CONTACTS) },
                    onOpenTimeCapsule = { navigateTo(AppRoute.TIME_CAPSULE) }
                )
            }
            composable(AppRoute.MEMORIES.route) {
                FamilyMemoriesScreen(
                    family = family,
                    albumsState = albumsState,
                    mediaState = mediaState,
                    uploadQueue = uploadQueue,
                    shellViewModel = shellViewModel,
                    viewModel = mediaHomeVm
                )
            }
            composable(AppRoute.MY_HOME.route) {
                MyHomeScreen(
                    family = family,
                    listsState = shoppingListsState,
                    itemsState = shoppingItemsState,
                    recipesState = recipesState,
                    mealPlansState = mealPlansState,
                    viewModel = mediaHomeVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.COUPLE_CHAT.route) {
                CoupleChatScreen(
                    family = family,
                    member = member,
                    familyMembers = familyMembers,
                    coupleChatsState = coupleChatsState,
                    couplePresenceState = couplePresenceState,
                    viewModel = mediaHomeVm,
                    onOpenLoveCorner = { navigateTo(AppRoute.LOVE_CORNER) },
                    onBack = { navController.popBackStack() },
                    chatWallpaperStyle = preferences.chatWallpaperStyle,
                    onChangeWallpaperStyle = { style ->
                        scope.launch { prefsRepo?.setChatWallpaperStyle(style) }
                    }
                )
            }
            composable(AppRoute.LOVE_CORNER.route) {
                LoveCornerScreen(
                    family = family,
                    member = member,
                    loveMessagesState = loveMessagesState,
                    viewModel = mediaHomeVm,
                    onOpenCoupleChat = { navigateTo(AppRoute.COUPLE_CHAT) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.MY_JOURNAL.route) {
                MyJournalScreen(
                    family = family,
                    currentUserId = currentUserId,
                    journalState = journalState,
                    viewModel = mediaHomeVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.SETTINGS.route) {
                SettingsScreen(
                    member = member,
                    family = family,
                    familyMembers = familyMembers,
                    adminInvites = adminInvites,
                    uploadQueue = uploadQueue,
                    preferences = preferences,
                    shellViewModel = shellViewModel,
                    fcmTokenReady = fcmTokenReady,
                    onUpdateThemeMode = { mode ->
                        scope.launch { prefsRepo?.setThemeMode(mode) }
                    },
                    onUpdateThemePalette = { palette ->
                        scope.launch { prefsRepo?.setThemePalette(palette) }
                    },
                    onUpdateAlarmSettings = { enabled, tone ->
                        scope.launch {
                            prefsRepo?.setAlarmSettings(enabled, tone)
                            if (preferences.dailyRoutineAlarmEnabled) {
                                if (enabled) {
                                    FamilyAlarmManager.scheduleDailyRoutineAlarm(
                                        context = context,
                                        hour = preferences.dailyRoutineHour,
                                        minute = preferences.dailyRoutineMinute,
                                        toneMode = tone
                                    )
                                } else {
                                    FamilyAlarmManager.cancelDailyRoutineAlarm(context)
                                }
                            }
                        }
                    },
                    onToggleDailyRoutineAlarm = { enabled, hour, minute ->
                        scope.launch {
                            prefsRepo?.setDailyRoutineAlarm(enabled, hour, minute)
                            if (enabled && preferences.alarmEnabled) {
                                FamilyAlarmManager.scheduleDailyRoutineAlarm(
                                    context = context,
                                    hour = hour,
                                    minute = minute,
                                    toneMode = preferences.alarmToneMode
                                )
                                snackbarHostState.showSnackbar(
                                    "Alarm harian disetel pukul ${String.format("%02d:%02d", hour, minute)} WIB"
                                )
                            } else {
                                FamilyAlarmManager.cancelDailyRoutineAlarm(context)
                            }
                        }
                    },
                    onUpdateNotificationCategory = { category, enabled ->
                        scope.launch { prefsRepo?.setNotificationCategory(category, enabled) }
                    },
                    onRemoveHeroPhoto = { path ->
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
                            prefsRepo?.removeCustomHeroPhoto(path)
                        }
                    },
                    onOpenCloudStorage = { navigateTo(AppRoute.CLOUD_STORAGE) },
                    onReplayDedication = onReplayDedication,
                    onSignOut = onSignOut,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.CLOUD_STORAGE.route) {
                CloudStorageScreen(
                    member = member,
                    family = family,
                    driveState = driveState,
                    shellViewModel = shellViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.EMERGENCY_CONTACTS.route) {
                EmergencyContactsScreen(
                    family = family,
                    profilesState = babyProfilesState,
                    contactsState = emergencyContactsState,
                    viewModel = babyJournalVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.ALSHAMIRA_RECAP.route) {
                AlshamiraRecapScreen(
                    profilesState = babyProfilesState,
                    growthState = growthState,
                    vaccinationsState = vaccinationsState,
                    milestonesState = milestonesState,
                    healthLogsState = healthLogsState,
                    loveMessagesState = loveMessagesState,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.TIME_CAPSULE.route) {
                TimeCapsuleScreen(
                    family = family,
                    member = member,
                    capsulesState = timeCapsulesState,
                    slidesState = capsuleSlidesState,
                    isBusy = capsuleBusy,
                    progressLabel = capsuleProgress,
                    viewModel = capsuleVoiceVm,
                    onOpenCloudStorage = { navigateTo(AppRoute.CLOUD_STORAGE) },
                    onBack = { navController.popBackStack() }
                )
            }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsDialog(
            notificationsState = notificationsState,
            onMarkRead = { mediaHomeVm.markNotificationRead(it) },
            onOpenModule = { moduleKey ->
                val resolved = FamilyChatNotificationManager.resolveTargetRoute(moduleKey)
                val target = AppRoute.entries.firstOrNull { it.route.equals(resolved, ignoreCase = true) }
                    ?: AppRoute.DASHBOARD
                navigateTo(target)
                showNotifications = false
            },
            onDismiss = { showNotifications = false }
        )
    }
}
