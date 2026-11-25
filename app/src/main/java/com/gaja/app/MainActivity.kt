package com.gaja.app

import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.gaja.app.ui.GajaNavHost
import androidx.compose.material3.Surface
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.DesignScale
import com.gaja.app.ui.theme.GajaTheme
import com.gaja.app.ui.theme.TextPrimary

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val container = (application as GajaApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                DesignScale {
                    GajaTheme {
                        // Sets the default text/icon colour for every screen.
                        Surface(color = Background, contentColor = TextPrimary) { GajaNavHost(container) }
                    }
                }
            }
        }
    }
}
