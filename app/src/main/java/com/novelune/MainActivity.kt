package com.novelune

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import com.novelune.ui.nav.NoveluneNav
import com.novelune.ui.theme.NoveluneTheme
import com.novelune.di.AppContainer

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
    val context = androidx.compose.ui.platform.LocalContext.current
    val container: AppContainer = (context.applicationContext as NoveluneApp).container
    val themeMode by container.prefs.themeMode.collectAsState(initial = "system")
    val amoled by container.prefs.amoled.collectAsState(initial = false)
    val keepScreenOn by container.prefs.keepScreenOn.collectAsState(initial = false)
    val privacyMode by container.prefs.privacyMode.collectAsState(initial = false)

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
    }

    NoveluneTheme(themeMode = themeMode, amoled = amoled) {
        NoveluneNav(container = container)
    }
}
