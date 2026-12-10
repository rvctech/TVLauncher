package com.leantv

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.leantv.navigation.LeanTvNavigation
import com.leantv.ui.theme.LeanTvTheme
import com.leantv.ui.theme.LiveAccent
import kotlinx.coroutines.delay
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val activity = this@MainActivity
            var hour by remember { mutableIntStateOf(LocalDateTime.now().hour) }
            LaunchedEffect(Unit) {
                while (true) {
                    // Tick just after each minute boundary instead of a drifting
                    // fixed 60s sleep; the accent only re-resolves on hour change.
                    val now = LocalDateTime.now()
                    val msToNextMinute = (60L - now.second) * 1000L - now.nano / 1_000_000L + 50L
                    delay(msToNextMinute.coerceIn(200L, 60_000L))
                    hour = LocalDateTime.now().hour
                }
            }
            val accent = remember(hour) { LiveAccent.resolve(activity, hour) }
            LeanTvTheme(accent = accent) {
                LeanTvNavigation()
            }
        }

        requestComposeFocus()
    }

    override fun onResume() {
        super.onResume()
        // Coming back from a launched app can leave the window without focus,
        // which makes the remote appear unresponsive until a key is pressed.
        requestComposeFocus()
    }

    // TVs route DPAD keys to the focused view. Make sure the Compose view
    // actually has focus when the launcher opens, otherwise no highlight
    // ever appears and navigation looks dead.
    private fun requestComposeFocus() {
        window.decorView.post {
            val content = findViewById<View>(android.R.id.content)
            val composeView = (content as? ViewGroup)?.getChildAt(0) ?: content
            composeView?.isFocusable = true
            composeView?.isFocusableInTouchMode = true
            composeView?.requestFocus()
        }
    }
}
