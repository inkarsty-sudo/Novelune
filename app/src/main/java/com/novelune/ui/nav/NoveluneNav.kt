package com.novelune.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.novelune.di.AppContainer
import com.novelune.ui.screen.BibleScreen
import com.novelune.ui.screen.ChaptersScreen
import com.novelune.ui.screen.EditorScreen
import com.novelune.ui.screen.HomeScreen
import com.novelune.ui.screen.LibraryScreen
import com.novelune.ui.screen.NewBookScreen
import com.novelune.ui.screen.OnboardingScreen
import com.novelune.ui.screen.SettingsScreen
import com.novelune.ui.screen.StatsScreen
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.weight

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_HOME = "home"
private const val ROUTE_NEW_BOOK = "newbook"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_STATS = "stats"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_EDITOR_BASE = "editor"
private const val ROUTE_CHAPTERS_BASE = "chapters"
private const val ROUTE_BIBLE_BASE = "bible"

@Composable
fun NoveluneNav(container: AppContainer) {
    val navController = rememberNavController()
    val repository = container.repository

    // First-run seeding (best-effort; never blocks the UI)
    LaunchedEffect(container) {
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            try {
                repository.seedIfEmpty("Novelist")
            } catch (_: Throwable) {
                // never crash on seeding failure
            }
        }
    }

    // Read first-run flag reactively instead of blocking the main thread.
    val onboardingDone by container.prefs.onboardingDone.collectAsState(initial = null)

    if (onboardingDone == null) {
        // prefs still loading — render a blank background rather than race the route
        Column(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background))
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
                modifier = Modifier.weight(1f)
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
                        onCreateBook = { navController.navigate(ROUTE_NEW_BOOK) }
                    )
                }
                composable(ROUTE_NEW_BOOK) {
                    NewBookScreen(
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
                        onOpenBook = { bookId -> navController.navigate("$ROUTE_EDITOR_BASE/$bookId") }
                    )
                }
                composable(ROUTE_STATS) {
                    StatsScreen(repository = repository)
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(repository = repository)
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
    val tabs = listOf(
        Triple(ROUTE_HOME, "Home", Icons.Rounded.Home),
        Triple(ROUTE_LIBRARY, "Library", Icons.Rounded.AutoStories),
        Triple(ROUTE_STATS, "Stats", Icons.Rounded.BarChart),
        Triple(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NoveluneColors.Surface)
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (route, label, icon) ->
                TabItem(
                    route = route,
                    label = label,
                    icon = icon,
                    active = currentRoute == route,
                    onClick = { navController.navigate(route) { launchSingleTop = true } }
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    route: String,
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        if (active) 1.06f else 0.97f,
        spring(dampingRatio = 0.55f, stiffness = 400f),
        "tab-scale"
    )
    val bgColor = if (active) NoveluneColors.PrimaryContainer else Color.Transparent
    val tint = if (active) NoveluneColors.OnPrimaryContainer else NoveluneColors.TextSecondary

    Box(
        modifier = Modifier
            .size(52.dp, 46.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(bgColor)
            .clickable(onClickLabel = label) { onClick() }
            .scale(scale),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    }
}
