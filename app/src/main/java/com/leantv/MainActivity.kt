package com.leantv

import android.content.Intent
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leantv.navigation.LeanTvNavigation
import com.leantv.settings.SettingsViewModel
import com.leantv.ui.theme.LeanTvTheme
import com.leantv.ui.theme.LeanTvThemes
import com.leantv.ui.theme.LiveAccent
import kotlinx.coroutines.delay
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {

    /** Incremented on every HOME intent so navigation resets to Home tab. */
    private var homeResetTick by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_HOME)
        ) {
            homeResetTick++
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val activity = this@MainActivity
            val settingsViewModel: SettingsViewModel = viewModel()
            val settingsState by settingsViewModel.ui.collectAsStateWithLifecycle()
            var hour by remember { mutableIntStateOf(LocalDateTime.now().hour) }
            LaunchedEffect(Unit) {
                while (true) {
                    // Wake on the hour boundary so the live accent/greeting
                    // flips on time instead of drifting with a flat delay.
                    val nextHour = LocalDateTime.now().plusHours(1)
                        .withMinute(0).withSecond(0).withNano(0)
                    delay(
                        java.time.Duration.between(LocalDateTime.now(), nextHour)
                            .toMillis().coerceAtLeast(1_000L),
                    )
                    hour = LocalDateTime.now().hour
                }
            }
            val accent = remember(hour, settingsState.themeId) {
                LeanTvThemes.colorFor(settingsState.themeId)
                    ?: LiveAccent.resolve(activity, hour)
            }
            val fontFamily = remember(settingsState.fontId) {
                com.leantv.ui.theme.LeanTvFonts.familyFor(settingsState.fontId)
            }
            LeanTvTheme(accent = accent, fontFamily = fontFamily) {
                LeanTvNavigation(homeResetTick = homeResetTick)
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

    // NOTE: no onWindowFocusChanged -> requestComposeFocus() here. That
    // hook also fires when a dialog (e.g. the app press-menu) dismisses,
    // and re-focusing the root ComposeView at that moment steals/clears
    // the internal Compose focus that the screens have just restored —
    // leaving no focused node, so the D-pad appeared frozen after
    // removing a favourite. Cold start and return-from-app are covered
    // by onCreate/onResume above plus the Compose-side focus effects.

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
