package com.novelune

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.novelune.di.AppContainer
import com.novelune.ui.nav.NoveluneNav
import com.novelune.ui.theme.NoveluneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            NoveluneAppEntry()
        }
    }
}

@Composable
private fun NoveluneAppEntry() {
    val context = LocalContext.current
    val container: AppContainer = (context.applicationContext as NoveluneApp).container
    val themeMode by container.prefs.themeMode.collectAsState(initial = "system")
    val amoled by container.prefs.amoled.collectAsState(initial = false)
    val keepScreenOn by container.prefs.keepScreenOn.collectAsState(initial = false)
    val privacyMode by container.prefs.privacyMode.collectAsState(initial = false)

    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val activity = context as? Activity
    SideEffect {
        val window = activity?.window ?: return@SideEffect
        if (keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (privacyMode) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        // Transparent system bars so app backgrounds extend behind them, with icon contrast matched to theme.
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    NoveluneTheme(themeMode = themeMode, amoled = amoled) {
        NoveluneNav(container = container)
    }
}
