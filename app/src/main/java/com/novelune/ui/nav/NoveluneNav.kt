package com.novelune.ui.nav

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.novelune.di.AppContainer
import com.novelune.ui.screen.BibleScreen
import com.novelune.ui.screen.BookOnboardingScreen
import com.novelune.ui.screen.ChaptersScreen
import com.novelune.ui.screen.EditorScreen
import com.novelune.ui.screen.GlobalSearchScreen
import com.novelune.ui.screen.HomeScreen
import com.novelune.ui.screen.LibraryScreen
import com.novelune.ui.screen.OnboardingScreen
import com.novelune.ui.screen.SettingsScreen
import com.novelune.ui.screen.StatsScreen
import com.novelune.ui.components.PulseHalo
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
private const val ROUTE_SEARCH = "search"

@Composable
fun NoveluneNav(container: AppContainer) {
    val navController = rememberNavController()
    val repository = container.repository

    // Read first-run flag reactively instead of blocking the main thread.
    val onboardingDone by container.prefs.onboardingDone.collectAsState(initial = null)

    if (onboardingDone == null) {
        // prefs still loading — render a blank background rather than race the route
        Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) { }
        return
    }

    val initialRoute = if (onboardingDone == true) ROUTE_HOME else ROUTE_ONBOARDING

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(ROUTE_HOME, ROUTE_LIBRARY, ROUTE_STATS, ROUTE_SETTINGS)

    Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        NavHost(
                navController = navController,
                startDestination = initialRoute,
                modifier = Modifier.weight(1f),
                // Screen motion: content rises + scales into place on push and
                // eases away on pop; the old screen fades without going anywhere.
                enterTransition = {
                    fadeIn(MotionTokens.enter()) +
                        scaleIn(initialScale = 0.94f, animationSpec = MotionTokens.enter()) +
                        slideInVertically(
                            animationSpec = MotionTokens.enter(),
                            initialOffsetY = { fullHeight -> fullHeight / 24 }
                        )
                },
                exitTransition = {
                    fadeOut(MotionTokens.exit()) +
                        scaleOut(targetScale = 0.97f, animationSpec = MotionTokens.exit())
                },
                popEnterTransition = {
                    fadeIn(MotionTokens.enter(MotionTokens.SHORT)) +
                        scaleIn(initialScale = 0.97f, animationSpec = MotionTokens.enter(MotionTokens.SHORT))
                },
                popExitTransition = {
                    fadeOut(MotionTokens.exit()) +
                        scaleOut(targetScale = 0.94f, animationSpec = MotionTokens.exit()) +
                        slideOutVertically(
                            animationSpec = MotionTokens.exit(),
                            targetOffsetY = { fullHeight -> fullHeight / 24 }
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
                        onOpenBook = { bookId ->
                            navController.navigate("$ROUTE_EDITOR_BASE/$bookId")
                        },
                        onOpenLibrary = { navController.navigate(ROUTE_LIBRARY) { launchSingleTop = true } },
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true } },
                        onOpenSearch = { navController.navigate(ROUTE_SEARCH) { launchSingleTop = true } },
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
                        onOpenBook = { bookId -> navController.navigate("$ROUTE_EDITOR_BASE/$bookId") },
                        onOpenSearch = { navController.navigate(ROUTE_SEARCH) { launchSingleTop = true } }
                    )
                }
                composable(ROUTE_SEARCH) {
                    GlobalSearchScreen(
                        repository = repository,
                        onBack = { navController.popBackStack() },
                        onOpenChapter = { bookId, chapterId ->
                            navController.navigate("$ROUTE_EDITOR_BASE/$bookId?chapterId=$chapterId")
                        },
                        onOpenBook = { bookId ->
                            navController.navigate("$ROUTE_EDITOR_BASE/$bookId")
                        }
                    )
                }
                composable(ROUTE_STATS) {
                    StatsScreen(repository = repository)
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        repository = repository,
                        onOpenBook = { bookId -> navController.navigate("$ROUTE_EDITOR_BASE/$bookId") }
                    )
                }
                composable(
                    route = "$ROUTE_EDITOR_BASE/{bookId}?chapterId={chapterId}",
                    arguments = listOf(
                        navArgument("chapterId") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { entry ->
                    val bookId = entry.arguments?.getString("bookId")?.toLongOrNull() ?: 0L
                    val chapterId = entry.arguments?.getString("chapterId")?.toLongOrNull() ?: -1L
                    EditorScreen(
                        repository = repository,
                        bookId = bookId,
                        initialChapterId = chapterId,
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
                        onOpenEditor = {
                            navController.navigate("$ROUTE_EDITOR_BASE/$bookId")
                        }
                    )
                }
                composable("$ROUTE_BIBLE_BASE/{bookId}") { entry ->
                    val bookId = entry.arguments?.getString("bookId")?.toLongOrNull() ?: 0L
                    BibleScreen(
                        repository = repository,
                        bookId = bookId,
                        onBack = { navController.popBackStack() },
                        onOpenEditor = { navController.navigate("$ROUTE_EDITOR_BASE/$bookId") }
                    )
                }
            }
        if (showBottomBar) {
            BottomNavigationBar(navController = navController, currentRoute = currentRoute)
        }
    }
}

@Composable
private fun BottomNavigationBar(navController: NavController, currentRoute: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NoveluneColors.Surface)
            .safeDrawingPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabItem(
                icon = Icons.Rounded.Home,
                label = "Home",
                active = currentRoute == ROUTE_HOME,
                onClick = { navController.navigate(ROUTE_HOME) { launchSingleTop = true } }
            )
            TabItem(
                icon = Icons.Rounded.AutoStories,
                label = "Library",
                active = currentRoute == ROUTE_LIBRARY,
                onClick = { navController.navigate(ROUTE_LIBRARY) { launchSingleTop = true } }
            )
            Spacer(Modifier.size(6.dp))
            WriteFab(onClick = { navController.navigate(ROUTE_NEW_BOOK) })
            Spacer(Modifier.size(6.dp))
            TabItem(
                icon = Icons.Rounded.Settings,
                label = "Settings",
                active = currentRoute == ROUTE_SETTINGS,
                onClick = { navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true } }
            )
            TabItem(
                icon = Icons.Rounded.BarChart,
                label = "Stats",
                active = currentRoute == ROUTE_STATS,
                onClick = { navController.navigate(ROUTE_STATS) { launchSingleTop = true } }
            )
        }
    }
}

@Composable
private fun WriteFab(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = MotionTokens.Bouncy,
        label = "fab-scale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (pressed) -12f else 0f,
        animationSpec = MotionTokens.Expressive,
        label = "fab-tilt"
    )
    // the halo breathes out from behind the button — the app's "live" heartbeat
    Box(contentAlignment = Alignment.Center) {
        PulseHalo(size = 58.dp)
        Box(
            modifier = Modifier
                .size(58.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = tilt
                }
                .clip(CircleShape)
                .background(NoveluneColors.Primary)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClickLabel = "Write"
                ) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Edit,
                contentDescription = "Write",
                tint = NoveluneColors.OnPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun TabItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        if (active) 1.10f else 0.96f,
        MotionTokens.Bouncy,
        label = "tab-scale"
    )
    val dotScale by animateFloatAsState(
        if (active) 1f else 0f,
        MotionTokens.Bouncy,
        label = "tab-dot"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) NoveluneColors.PrimaryContainer else Color.Transparent,
        animationSpec = MotionTokens.ease(),
        label = "tab-bg"
    )
    val tint = if (active) NoveluneColors.Primary else NoveluneColors.TextSecondary

    Column(
        modifier = Modifier
            .width(56.dp)
            .scale(scale)
            .clickable(onClickLabel = label) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(4.dp)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                        alpha = dotScale
                    }
                    .clip(RoundedCornerShape(100.dp))
                    .background(NoveluneColors.Primary)
            )
        }
        Text(
            label,
            style = NoveluneTypography.labelSmall,
            color = if (active) NoveluneColors.Primary else NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}
