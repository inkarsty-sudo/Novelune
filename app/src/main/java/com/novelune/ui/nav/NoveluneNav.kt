package com.novelune.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.novelune.di.AppContainer
import com.novelune.ui.components.PressMorphBadge
import com.novelune.ui.components.pressClickable
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.inkShape
import com.novelune.ui.illustration.morphShape
import com.novelune.ui.theme.ExpressiveMotion
import com.novelune.ui.screen.BibleScreen
import com.novelune.ui.screen.BookOnboardingScreen
import com.novelune.ui.screen.ChaptersScreen
import com.novelune.ui.screen.EditorScreen
import com.novelune.ui.screen.HomeScreen
import com.novelune.ui.screen.LibraryScreen
import com.novelune.ui.screen.OnboardingScreen
import com.novelune.ui.screen.SettingsScreen
import com.novelune.ui.screen.StatsScreen
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_HOME = "home"
private const val ROUTE_NEW_BOOK = "newbook"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_STATS = "stats"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_EDITOR_BASE = "editor"
private const val ROUTE_CHAPTERS_BASE = "chapters"
private const val ROUTE_BIBLE_BASE = "bible"

private val TAB_ROUTES = setOf(ROUTE_HOME, ROUTE_LIBRARY, ROUTE_STATS, ROUTE_SETTINGS)

@Composable
fun NoveluneNav(container: AppContainer) {
    val navController = rememberNavController()
    val repository = container.repository

    val onboardingDone by container.prefs.onboardingDone.collectAsState(initial = null)
    if (onboardingDone == null) {
        Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {}
        return
    }

    val initialRoute = if (onboardingDone == true) ROUTE_HOME else ROUTE_ONBOARDING
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TAB_ROUTES

    val openEditor: (Long) -> Unit = { bookId ->
        navController.navigate("$ROUTE_EDITOR_BASE/$bookId")
    }

    Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        NavHost(
            navController = navController,
            startDestination = initialRoute,
            modifier = Modifier.weight(1f),
            enterTransition = {
                fadeIn(androidx.compose.animation.core.tween(320, easing = ExpressiveMotion.EmphasizedDecelerate)) +
                    slideInHorizontally(
                        animationSpec = MotionTokens.spatialIntOffset(damping = 0.95f, stiffness = 560f),
                        initialOffsetX = { it / 6 }
                    )
            },
            exitTransition = {
                fadeOut(MotionTokens.exit(180))
            },
            popEnterTransition = {
                fadeIn(androidx.compose.animation.core.tween(280, easing = ExpressiveMotion.EmphasizedDecelerate))
            },
            popExitTransition = {
                fadeOut(androidx.compose.animation.core.tween(200, easing = ExpressiveMotion.EmphasizedAccelerate)) +
                    slideOutHorizontally(
                        animationSpec = MotionTokens.spatialIntOffset(damping = 0.95f, stiffness = 560f),
                        targetOffsetX = { it / 6 }
                    )
            }
        ) {
            composable(ROUTE_ONBOARDING) {
                OnboardingScreen(
                    repository = repository,
                    onFinish = {
                        navController.navigate(ROUTE_HOME) {
                            popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(ROUTE_HOME) {
                HomeScreen(
                    repository = repository,
                    onOpenBook = openEditor,
                    onOpenLibrary = {
                        navController.navigate(ROUTE_LIBRARY) { launchSingleTop = true }
                    },
                    onOpenSettings = {
                        navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                    },
                    onCreateBook = { navController.navigate(ROUTE_NEW_BOOK) }
                )
            }
            composable(ROUTE_NEW_BOOK) {
                BookOnboardingScreen(
                    repository = repository,
                    onCreated = { bookId ->
                        navController.navigate("$ROUTE_EDITOR_BASE/$bookId") {
                            popUpTo(ROUTE_HOME) { inclusive = false }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(ROUTE_LIBRARY) {
                LibraryScreen(
                    repository = repository,
                    onOpenBook = openEditor,
                    onCreateBook = { navController.navigate(ROUTE_NEW_BOOK) }
                )
            }
            composable(ROUTE_STATS) {
                StatsScreen(repository = repository)
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    repository = repository,
                    onOpenBook = openEditor
                )
            }
            composable("$ROUTE_EDITOR_BASE/{bookId}") { entry ->
                val bookId = entry.arguments?.getString("bookId")?.toLongOrNull() ?: 0L
                EditorScreen(
                    repository = repository,
                    bookId = bookId,
                    onBack = { navController.popBackStack() },
                    onOpenChapters = { navController.navigate("$ROUTE_CHAPTERS_BASE/$bookId") },
                    onOpenBible = { navController.navigate("$ROUTE_BIBLE_BASE/$bookId") }
                )
            }
            composable("$ROUTE_CHAPTERS_BASE/{bookId}") { entry ->
                val bookId = entry.arguments?.getString("bookId")?.toLongOrNull() ?: 0L
                ChaptersScreen(
                    repository = repository,
                    bookId = bookId,
                    onBack = { navController.popBackStack() },
                    onOpenEditor = { if (!navController.popBackStack("$ROUTE_EDITOR_BASE/$bookId", inclusive = false)) navController.navigate("$ROUTE_EDITOR_BASE/$bookId") }
                )
            }
            composable("$ROUTE_BIBLE_BASE/{bookId}") { entry ->
                val bookId = entry.arguments?.getString("bookId")?.toLongOrNull() ?: 0L
                BibleScreen(
                    repository = repository,
                    bookId = bookId,
                    onBack = { navController.popBackStack() },
                    onOpenEditor = { if (!navController.popBackStack("$ROUTE_EDITOR_BASE/$bookId", inclusive = false)) navController.navigate("$ROUTE_EDITOR_BASE/$bookId") }
                )
            }
        }

        if (showBottomBar) {
            BottomNavigationBar(navController = navController, currentRoute = currentRoute)
        }
    }
}

private data class NavTab(val route: String, val icon: ImageVector, val label: String, val kind: ExpressiveKind)

/** Tab order: Home, Library, [center Write FAB], Stats, Settings. */
private val NAV_TABS = listOf(
    NavTab(ROUTE_HOME, Icons.Rounded.Home, "Home", ExpressiveKind.Squircle),
    NavTab(ROUTE_LIBRARY, Icons.Rounded.AutoStories, "Library", ExpressiveKind.Cookie7),
    NavTab(ROUTE_STATS, Icons.Rounded.BarChart, "Stats", ExpressiveKind.Clover4),
    NavTab(ROUTE_SETTINGS, Icons.Rounded.Settings, "Settings", ExpressiveKind.Cookie4)
)

private fun switchTab(navController: NavController, route: String) {
    navController.navigate(route) {
        popUpTo(ROUTE_HOME) { inclusive = false }
        launchSingleTop = true
    }
}

@Composable
private fun BottomNavigationBar(navController: NavController, currentRoute: String?) {
    Surface(
        color = NoveluneColors.Surface,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            // 5 equal columns: 0=Home, 1=Library, 2=center Write FAB, 3=Stats, 4=Settings
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(68.dp)) {
                val slotW = maxWidth / 5
                val activeIdx = when (currentRoute) {
                    ROUTE_HOME -> 0
                    ROUTE_LIBRARY -> 1
                    ROUTE_STATS -> 3
                    ROUTE_SETTINGS -> 4
                    else -> 0
                }
                val pillWidth = if (slotW < 56.dp) (slotW - 4.dp).coerceAtLeast(24.dp) else 52.dp
                val targetX = slotW * (activeIdx + 0.5f) - pillWidth / 2f
                val pillX by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = MotionTokens.spatial(damping = 0.92f, stiffness = 560f),
                    label = "nav-pill-x"
                )
                val targetKind = when (activeIdx) {
                    0 -> NAV_TABS[0].kind
                    1 -> NAV_TABS[1].kind
                    3 -> NAV_TABS[2].kind
                    else -> NAV_TABS[3].kind
                }
                var fromKind by remember { mutableStateOf(targetKind) }
                var toKind by remember { mutableStateOf(targetKind) }
                val morph = remember { Animatable(1f) }
                LaunchedEffect(targetKind) {
                    if (toKind != targetKind) {
                        fromKind = toKind
                        toKind = targetKind
                        morph.snapTo(0f)
                        morph.animateTo(1f, ExpressiveMotion.spatial(damping = 0.92f, stiffness = 520f))
                    }
                }
                val navShape = if (morph.value >= 1f) {
                    inkShape(toKind)
                } else {
                    morphShape(fromKind, toKind, morph.value)
                }

                // ONE shared sliding pill behind the active tab icon — morphs shape per tab
                Box(
                    modifier = Modifier
                        .offset(x = pillX, y = 4.dp)
                        .width(pillWidth)
                        .height(34.dp)
                        .clip(navShape)
                        .background(NoveluneColors.PrimaryContainer)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    TabSlot(
                        tab = NAV_TABS[0],
                        active = currentRoute == ROUTE_HOME,
                        modifier = Modifier.weight(1f),
                        onClick = { switchTab(navController, ROUTE_HOME) }
                    )
                    TabSlot(
                        tab = NAV_TABS[1],
                        active = currentRoute == ROUTE_LIBRARY,
                        modifier = Modifier.weight(1f),
                        onClick = { switchTab(navController, ROUTE_LIBRARY) }
                    )
                    Box(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        WriteFab(onClick = { navController.navigate(ROUTE_NEW_BOOK) })
                    }
                    TabSlot(
                        tab = NAV_TABS[2],
                        active = currentRoute == ROUTE_STATS,
                        modifier = Modifier.weight(1f),
                        onClick = { switchTab(navController, ROUTE_STATS) }
                    )
                    TabSlot(
                        tab = NAV_TABS[3],
                        active = currentRoute == ROUTE_SETTINGS,
                        modifier = Modifier.weight(1f),
                        onClick = { switchTab(navController, ROUTE_SETTINGS) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabSlot(tab: NavTab, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) NoveluneColors.Primary else NoveluneColors.TextSecondary,
        animationSpec = MotionTokens.ease(180),
        label = "tab-tint"
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .pressClickable(onClickLabel = tab.label, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier.height(36.dp).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(
            text = tab.label,
            style = NoveluneTypography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun WriteFab(onClick: () -> Unit) {
    PressMorphBadge(
        restKind = ExpressiveKind.Cookie7,
        pressedKind = ExpressiveKind.Clover4,
        size = 54.dp,
        container = NoveluneColors.Primary,
        contentColor = NoveluneColors.OnPrimary,
        onClickLabel = "New book",
        onClick = onClick
    ) {
        Icon(
            Icons.Rounded.Edit,
            contentDescription = "New book",
            tint = NoveluneColors.OnPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}
