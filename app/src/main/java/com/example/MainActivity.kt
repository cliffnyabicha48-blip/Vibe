package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.UiState
import com.example.data.VibeRepository
import com.example.ui.VibeViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.CallRoomOverlay
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.StoryViewerOverlay
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ReelsRoute
@Serializable data object CreateRoute
@Serializable data object ConnectRoute
@Serializable data object ProfileRoute

private data class VibeNavItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            VibeTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            VibeMainShell(
                currentUserId = user.uid,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun VibeMainShell(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val viewModel: VibeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VibeViewModel(VibeRepository(db), currentUserId)
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val storiesState by viewModel.stories.collectAsStateWithLifecycle()
    val selectedStoryId by viewModel.selectedStoryId.collectAsStateWithLifecycle()
    val storyInteraction by viewModel.activeStoryInteraction.collectAsStateWithLifecycle()
    val callsState by viewModel.calls.collectAsStateWithLifecycle()
    val activeCallId by viewModel.activeCallId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var pendingCreateMode by remember { mutableIntStateOf(1) }
    var pendingRemixTitle by remember { mutableStateOf<String?>(null) }
    var pendingRemixSoundtrack by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navItems = remember {
        listOf(
            VibeNavItem(HomeRoute, R.string.tab_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            VibeNavItem(ReelsRoute, R.string.tab_reels, Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircleOutline, "nav_reels"),
            VibeNavItem(CreateRoute, R.string.tab_create, Icons.Rounded.AddBox, Icons.Outlined.AddBox, "nav_create"),
            VibeNavItem(ConnectRoute, R.string.tab_connect, Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_connect"),
            VibeNavItem(ProfileRoute, R.string.tab_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
        )
    }

    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isReelsTab = currentDestination?.hasRoute(ReelsRoute::class) == true

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = if (isReelsTab) Color.Black else ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = Color(0xFF0A0A0F),
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                val label = stringResource(item.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color.White,
                                        indicatorColor = CoralPrimary.copy(alpha = 0.25f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(item.tag)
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
                    if (useRail) {
                        NavigationRail(
                            containerColor = SurfaceCard,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                val label = stringResource(item.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color.White,
                                        indicatorColor = CoralPrimary.copy(alpha = 0.25f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    ) {
                        composable<HomeRoute> {
                            HomeFeedScreen(
                                viewModel = viewModel,
                                onOpenReels = { navigateToTab(ReelsRoute) },
                                onOpenCreate = { mode ->
                                    pendingCreateMode = mode
                                    navigateToTab(CreateRoute)
                                },
                                onOpenInbox = { navigateToTab(ConnectRoute) },
                                onRemixReel = { reel ->
                                    pendingRemixTitle = reel.title
                                    pendingRemixSoundtrack = reel.soundtrackMood
                                    navigateToTab(CreateRoute)
                                }
                            )
                        }
                        composable<ReelsRoute> {
                            ReelsScreen(
                                viewModel = viewModel,
                                onNavigateCreate = {
                                    pendingCreateMode = 1
                                    navigateToTab(CreateRoute)
                                },
                                onRemixReel = { reel ->
                                    pendingRemixTitle = reel.title
                                    pendingRemixSoundtrack = reel.soundtrackMood
                                    navigateToTab(CreateRoute)
                                },
                                onOpenChatAfterShare = { navigateToTab(ConnectRoute) }
                            )
                        }
                        composable<ConnectRoute> {
                            ConnectScreen(viewModel = viewModel)
                        }
                        composable<CreateRoute> {
                            CreateStudioScreen(
                                isBusy = isBusy,
                                initialMode = pendingCreateMode,
                                remixTitle = pendingRemixTitle,
                                remixSoundtrack = pendingRemixSoundtrack,
                                onConsumeRemix = {
                                    pendingRemixTitle = null
                                    pendingRemixSoundtrack = null
                                },
                                onPublishStory = { caption, backdrop, tag, media, q, a, b ->
                                    viewModel.publishStory(caption, backdrop, tag, media, q, a, b) {
                                        navigateToTab(HomeRoute)
                                    }
                                },
                                onPublishReel = { title, caption, backdrop, mood, tags, url, media ->
                                    viewModel.publishReel(title, caption, backdrop, mood, tags, url, media) {
                                        navigateToTab(ReelsRoute)
                                    }
                                }
                            )
                        }
                        composable<ProfileRoute> {
                            ProfileScreen(
                                viewModel = viewModel,
                                onOpenReels = { navigateToTab(ReelsRoute) },
                                onSignedOut = onSignedOut
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Story Viewer Overlay
        val stories = (storiesState as? UiState.Success)?.data.orEmpty()
        val activeStoryId = selectedStoryId
        if (activeStoryId != null && stories.any { it.id == activeStoryId }) {
            StoryViewerOverlay(
                stories = stories,
                initialStoryId = activeStoryId,
                currentUserId = currentUserId,
                interaction = storyInteraction,
                onSelectStory = { viewModel.openStory(it) },
                onReact = { story, emoji -> viewModel.reactToStory(story, emoji) },
                onVotePoll = { story, choice -> viewModel.voteStoryPoll(story, choice) },
                onReply = { story, reply ->
                    viewModel.replyToStoryInChat(story, reply) {
                        navigateToTab(ConnectRoute)
                    }
                },
                onDelete = { viewModel.deleteStory(it) },
                onClose = { viewModel.closeStory() }
            )
        }

        // Full-Screen In-App Live Call Room Overlay
        val calls = (callsState as? UiState.Success)?.data.orEmpty()
        val activeCall = calls.firstOrNull { it.id == activeCallId && it.status !in listOf("ENDED", "DECLINED") }
        if (activeCall != null) {
            CallRoomOverlay(
                call = activeCall,
                currentUserId = currentUserId,
                onToggleMute = { viewModel.toggleCallMute(activeCall) },
                onToggleCamera = { viewModel.toggleCallCamera(activeCall) },
                onSendPulse = { emoji -> viewModel.sendCallPulse(activeCall.id, emoji) },
                onEndCall = { elapsed -> viewModel.endCall(activeCall, elapsed) },
                onDismiss = { viewModel.dismissCallOverlay() }
            )
        }
    }
}
