package com.novelune

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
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
    NoveluneTheme {
        NoveluneNav(container = container)
    }
}
