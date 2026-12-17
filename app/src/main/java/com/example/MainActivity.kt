package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Podcasts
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.LocalAppSettings
import com.example.data.LocalAppStrings
import com.example.data.TalkStageRepository
import com.example.data.UiState
import com.example.data.hasOwnerClaim
import kotlinx.coroutines.tasks.await
import com.example.data.stringsForLanguage
import com.example.firebase.configureAppCheck
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.DiscoverRoomsScreen
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.NicknameSetupScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.PalsAndMessagesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TalkStageTheme
import com.example.viewmodel.DirectChatViewModel
import com.example.viewmodel.LiveRoomViewModel
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.OwnerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_ROOMS = "rooms"
private const val ROUTE_PALS = "pals"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_OWNER = "owner"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_LIVE_ROOM = "live_room/{roomId}"
private const val ROUTE_DIRECT_CHAT = "direct_chat/{threadId}"

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val baseTopLevelDestinations = listOf(
    TopLevelDestination(
        route = ROUTE_ROOMS,
        labelRes = R.string.nav_rooms,
        selectedIcon = Icons.Rounded.Podcasts,
        unselectedIcon = Icons.Outlined.Podcasts,
        testTag = "nav_rooms"
    ),
    TopLevelDestination(
        route = ROUTE_PALS,
        labelRes = R.string.nav_pals,
        selectedIcon = Icons.Rounded.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_pals"
    ),
    TopLevelDestination(
        route = ROUTE_PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

private val ownerDestination = TopLevelDestination(
    route = ROUTE_OWNER,
    labelRes = R.string.nav_owner,
    selectedIcon = Icons.Rounded.AdminPanelSettings,
    unselectedIcon = Icons.Outlined.AdminPanelSettings,
    testTag = "nav_owner"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color(0xFF1A84C6).toArgb()),
            navigationBarStyle = SystemBarStyle.light(
                Color(0xFFFFFFFF).toArgb(),
                Color(0xFF1A84C6).toArgb()
            )
        )
        setContent {
            TalkStageTheme(darkTheme = false) {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val settingsStore = remember(context) { AppSettingsStore(context) }
    val appSettings by settingsStore.settings.collectAsStateWithLifecycle()
    val appStrings = remember(appSettings.language) { stringsForLanguage(appSettings.language) }

    val auth = Firebase.auth
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var pendingNickname by remember { mutableStateOf<String?>(null) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser == null) {
                pendingNickname = null
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(
        LocalAppSettings provides appSettings,
        LocalAppStrings provides appStrings
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { chosenNick ->
                    pendingNickname = chosenNick
                    currentUser = auth.currentUser
                }
            )
        } else {
            // Owner status comes from the server-issued custom claim. Wait for it before
            // building the app so the owner's profile is never bootstrapped as a member.
            var isOwner by remember(user.uid) { mutableStateOf(false) }
            var ownerChecked by remember(user.uid) { mutableStateOf(false) }
            LaunchedEffect(user.uid) {
                isOwner = try {
                    hasOwnerClaim(user.getIdToken(true).await().claims)
                } catch (_: Exception) {
                    false
                }
                ownerChecked = true
            }
            if (!ownerChecked) {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            } else key(user.uid) {
                AuthenticatedTalkStageApp(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    userPhotoUrl = user.photoUrl?.toString(),
                    isOwner = isOwner,
                    appSettings = appSettings,
                    settingsStore = settingsStore,
                    pendingNickname = pendingNickname,
                    onConsumePendingNickname = { pendingNickname = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedTalkStageApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    isOwner: Boolean,
    appSettings: AppSettings,
    settingsStore: AppSettingsStore,
    pendingNickname: String? = null,
    onConsumePendingNickname: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(
                    repository = TalkStageRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    initialPhotoUrl = userPhotoUrl,
                    isPlatformOwner = isOwner
                )
            }
        }
    )

    val feedback by mainViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val myProfileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val myStaffRoleState by mainViewModel.myStaffRoleState.collectAsStateWithLifecycle()
    val myProfile = (myProfileState as? UiState.Success)?.data
    val myStaffRole = (myStaffRoleState as? UiState.Success)?.data

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearFeedback()
        }
    }

    var autoNickAttempted by remember(currentUserId) { mutableStateOf(false) }
    var autoNickError by remember(currentUserId) { mutableStateOf<String?>(null) }

    LaunchedEffect(myProfileState, pendingNickname, myStaffRole) {
        val profile = (myProfileState as? UiState.Success)?.data
        if (profile != null && !pendingNickname.isNullOrBlank() && !autoNickAttempted) {
            autoNickAttempted = true
            mainViewModel.registerNickname(
                rawNickname = pendingNickname,
                onSuccess = {
                    autoNickError = null
                    onConsumePendingNickname()
                },
                onError = { err ->
                    autoNickError = err
                }
            )
        }
    }

    // Paltalk English Nickname Registration Gate (min 4 English chars for members; 1-3 rare chars for Owner & Management)
    if (myProfileState is UiState.Success && myProfile != null && !myProfile.nicknameRegistered) {
        NicknameSetupScreen(
            isOwner = isOwner,
            isStaff = myStaffRole != null,
            staffTitle = myStaffRole?.jobTitle.orEmpty(),
            initialSuggestion = pendingNickname?.ifBlank { myProfile.displayName } ?: myProfile.displayName,
            initialError = autoNickError,
            onRegisterNickname = { rawNick, onSuccess, onError ->
                mainViewModel.registerNickname(
                    rawNickname = rawNick,
                    onSuccess = {
                        autoNickError = null
                        onConsumePendingNickname()
                        onSuccess()
                    },
                    onError = onError
                )
            }
        )
        return
    }

    val topLevelDestinations = remember(isOwner) {
        if (isOwner) baseTopLevelDestinations + ownerDestination else baseTopLevelDestinations
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute in setOf(ROUTE_ROOMS, ROUTE_PALS, ROUTE_PROFILE, ROUTE_OWNER)

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val appStrings = LocalAppStrings.current
    val navLabelFor: (TopLevelDestination) -> String = { dest ->
        when (dest.route) {
            ROUTE_ROOMS -> appStrings.navRooms
            ROUTE_PALS -> appStrings.navPals
            ROUTE_PROFILE -> appStrings.navProfile
            ROUTE_OWNER -> appStrings.navOwner
            else -> dest.route
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val navLabel = navLabelFor(dest)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = navLabel
                                    )
                                },
                                label = { Text(navLabel) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (showTopLevelChrome && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val navLabel = navLabelFor(dest)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = navLabel
                                    )
                                },
                                label = { Text(navLabel) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (showTopLevelChrome) Modifier.padding(innerPadding)
                            else Modifier
                        )
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_ROOMS,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_ROOMS) {
                            DiscoverRoomsScreen(
                                viewModel = mainViewModel,
                                isOwner = isOwner,
                                onOpenRoom = { roomId ->
                                    navController.navigate("live_room/$roomId")
                                },
                                onOpenDirectThread = { threadId ->
                                    navController.navigate("direct_chat/$threadId")
                                },
                                onOpenPalsTab = {
                                    navigateToTopLevel(ROUTE_PALS)
                                },
                                onOpenSettings = {
                                    navController.navigate(ROUTE_SETTINGS)
                                }
                            )
                        }

                        composable(ROUTE_PALS) {
                            PalsAndMessagesScreen(
                                viewModel = mainViewModel,
                                isOwner = isOwner,
                                onOpenDirectThread = { threadId ->
                                    navController.navigate("direct_chat/$threadId")
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                viewModel = mainViewModel,
                                userEmail = userEmail,
                                isOwner = isOwner,
                                onOpenSettings = {
                                    navController.navigate(ROUTE_SETTINGS)
                                },
                                onSignOutClick = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onBeforeSignOut = {
                                            mainViewModel.markAwayBeforeSignOut()
                                        }
                                    )
                                }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                viewModel = mainViewModel,
                                userEmail = userEmail,
                                settings = appSettings,
                                settingsStore = settingsStore,
                                isOwner = isOwner,
                                onNavigateBack = { navController.popBackStack() },
                                onSignOutClick = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onBeforeSignOut = {
                                            mainViewModel.markAwayBeforeSignOut()
                                        }
                                    )
                                }
                            )
                        }

                        if (isOwner) {
                            composable(ROUTE_OWNER) {
                                val ownerViewModel: OwnerViewModel = viewModel(
                                    key = "${currentUserId}_owner",
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val db = FirebaseFirestore.getInstance(
                                                app.getString(R.string.firestore_database_id)
                                            )
                                            OwnerViewModel(
                                                repository = TalkStageRepository(db),
                                                ownerUserId = currentUserId
                                            )
                                        }
                                    }
                                )
                                OwnerDashboardScreen(
                                    viewModel = ownerViewModel,
                                    ownerEmail = userEmail.orEmpty(),
                                    onOpenRoom = { roomId ->
                                        navController.navigate("live_room/$roomId")
                                    },
                                    onFeedback = { msg ->
                                        mainViewModel.postFeedback(msg)
                                    }
                                )
                            }
                        }

                        composable(
                            route = ROUTE_LIVE_ROOM,
                            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                            val roomViewModel: LiveRoomViewModel = viewModel(
                                key = "${currentUserId}_room_$roomId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(
                                            app.getString(R.string.firestore_database_id)
                                        )
                                        LiveRoomViewModel(
                                            repository = TalkStageRepository(db),
                                            roomId = roomId,
                                            currentUserId = currentUserId,
                                            isPlatformOwner = isOwner
                                        )
                                    }
                                }
                            )
                            LiveRoomScreen(
                                viewModel = roomViewModel,
                                myProfile = myProfile,
                                myStaffRole = myStaffRole,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenDirectThread = { threadId ->
                                    navController.navigate("direct_chat/$threadId")
                                },
                                onOpenSettings = {
                                    navController.navigate(ROUTE_SETTINGS)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_DIRECT_CHAT,
                            arguments = listOf(navArgument("threadId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val threadId = backStackEntry.arguments?.getString("threadId").orEmpty()
                            val dmViewModel: DirectChatViewModel = viewModel(
                                key = "${currentUserId}_dm_$threadId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(
                                            app.getString(R.string.firestore_database_id)
                                        )
                                        DirectChatViewModel(
                                            repository = TalkStageRepository(db),
                                            threadId = threadId,
                                            currentUserId = currentUserId
                                        )
                                    }
                                }
                            )
                            DirectChatScreen(
                                viewModel = dmViewModel,
                                myProfile = myProfile,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
