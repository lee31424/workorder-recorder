package com.heating.repair

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.heating.repair.ui.nav.AppNavHost
import com.heating.repair.ui.splash.SplashScreen
import com.heating.repair.ui.theme.HeatingRepairTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    /** 从微信分享进来的文本；null 表示普通启动 */
    private var sharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedText = extractSharedText(intent)
        val app = applicationContext as HeatingApp
        setContent {
            val themeMode by app.graph.theme.mode.collectAsState()
            HeatingRepairTheme(mode = themeMode) {
                var showSplash by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(true)
                }
                LaunchedEffect(Unit) {
                    delay(1_500)
                    showSplash = false
                }
                if (showSplash) {
                    SplashScreen()
                } else {
                    AppNavHost(sharedText = sharedText)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedText = extractSharedText(intent)
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null
        return intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
    }
}
