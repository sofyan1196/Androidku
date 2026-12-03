package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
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
import com.example.data.local.AppDatabase
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.remote.DriveBackendClient
import com.example.data.repository.AuthFamilyRepository
import com.example.data.repository.BabyJournalRepository
import com.example.data.repository.MediaHomeJournalRepository
import com.example.data.repository.PlannerFinanceRepository
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.screens.AppRoute
import com.example.ui.screens.BabyJournalScreen
import com.example.ui.screens.CloudStorageScreen
import com.example.ui.screens.DashboardScreen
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
import com.example.ui.theme.OurLittleHomeTheme
import com.example.ui.viewmodel.BabyJournalViewModel
import com.example.ui.viewmodel.FamilyShellViewModel
import com.example.ui.viewmodel.MediaHomeJournalViewModel
import com.example.ui.viewmodel.PlannerFinanceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class BottomTabItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OurLittleHomeTheme {
                OurLittleHomeRoot()
            }
        }
    }
}

@Composable
fun OurLittleHomeRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        LoginScreen(onAuthSuccess = { /* AuthStateListener updates automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedFamilyApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Anggota Keluarga",
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedFamilyApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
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
                FamilyShellViewModel(
                    authFamilyRepo = AuthFamilyRepository(db),
                    mediaHomeRepo = MediaHomeJournalRepository(db),
                    pendingUploadDao = dao,
                    driveBackend = DriveBackendClient(),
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
                        shellViewModel = shellViewModel,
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
    shellViewModel: FamilyShellViewModel,
    onSignOut: () -> Unit
) {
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
                BabyJournalViewModel(BabyJournalRepository(db), currentUserId)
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
                MediaHomeJournalViewModel(
                    repository = MediaHomeJournalRepository(db),
                    pendingUploadDao = dao,
                    driveBackend = DriveBackendClient(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val eventsState by plannerFinanceVm.eventsState.collectAsStateWithLifecycle()
    val tasksState by plannerFinanceVm.tasksState.collectAsStateWithLifecycle()
    val transactionsState by plannerFinanceVm.transactionsState.collectAsStateWithLifecycle()
    val budgetsState by plannerFinanceVm.budgetsState.collectAsStateWithLifecycle()

    val babyProfilesState by babyJournalVm.profilesState.collectAsStateWithLifecycle()
    val growthState by babyJournalVm.growthState.collectAsStateWithLifecycle()
    val vaccinationsState by babyJournalVm.vaccinationsState.collectAsStateWithLifecycle()
    val milestonesState by babyJournalVm.milestonesState.collectAsStateWithLifecycle()

    val albumsState by mediaHomeVm.albumsState.collectAsStateWithLifecycle()
    val mediaState by mediaHomeVm.mediaState.collectAsStateWithLifecycle()
    val shoppingListsState by mediaHomeVm.shoppingListsState.collectAsStateWithLifecycle()
    val shoppingItemsState by mediaHomeVm.shoppingItemsState.collectAsStateWithLifecycle()
    val recipesState by mediaHomeVm.recipesState.collectAsStateWithLifecycle()
    val journalState by mediaHomeVm.journalState.collectAsStateWithLifecycle()
    val loveMessagesState by mediaHomeVm.loveMessagesState.collectAsStateWithLifecycle()
    val notificationsState by mediaHomeVm.notificationsState.collectAsStateWithLifecycle()

    val familyMembers by shellViewModel.familyMembers.collectAsStateWithLifecycle()
    val adminInvites by shellViewModel.adminInvites.collectAsStateWithLifecycle()
    val uploadQueue by shellViewModel.uploadQueue.collectAsStateWithLifecycle()
    val driveState by shellViewModel.driveState.collectAsStateWithLifecycle()
    val unreadNotifs by shellViewModel.unreadNotificationsCount.collectAsStateWithLifecycle()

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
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
        NavHost(
            navController = navController,
            startDestination = AppRoute.DASHBOARD.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(AppRoute.DASHBOARD.route) {
                DashboardScreen(
                    member = member,
                    family = family,
                    eventsState = eventsState,
                    tasksState = tasksState,
                    transactionsState = transactionsState,
                    babyProfilesState = babyProfilesState,
                    growthState = growthState,
                    vaccinationsState = vaccinationsState,
                    loveMessagesState = loveMessagesState,
                    uploadQueue = uploadQueue,
                    unreadNotifications = unreadNotifs,
                    onNavigate = navigateTo,
                    onOpenNotifications = { showNotifications = true }
                )
            }
            composable(AppRoute.PLANNER.route) {
                PlannerScreen(
                    family = family,
                    eventsState = eventsState,
                    tasksState = tasksState,
                    viewModel = plannerFinanceVm
                )
            }
            composable(AppRoute.FINANCE.route) {
                FinanceScreen(
                    family = family,
                    currentUserId = currentUserId,
                    transactionsState = transactionsState,
                    budgetsState = budgetsState,
                    viewModel = plannerFinanceVm
                )
            }
            composable(AppRoute.BABY_JOURNAL.route) {
                BabyJournalScreen(
                    family = family,
                    profilesState = babyProfilesState,
                    growthState = growthState,
                    vaccinationsState = vaccinationsState,
                    milestonesState = milestonesState,
                    viewModel = babyJournalVm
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
                    viewModel = mediaHomeVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(AppRoute.LOVE_CORNER.route) {
                LoveCornerScreen(
                    family = family,
                    member = member,
                    loveMessagesState = loveMessagesState,
                    viewModel = mediaHomeVm,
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
                    shellViewModel = shellViewModel,
                    onOpenCloudStorage = { navigateTo(AppRoute.CLOUD_STORAGE) },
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
        }
    }

    if (showNotifications) {
        NotificationsDialog(
            notificationsState = notificationsState,
            onMarkRead = { mediaHomeVm.markNotificationRead(it) },
            onDismiss = { showNotifications = false }
        )
    }
}
