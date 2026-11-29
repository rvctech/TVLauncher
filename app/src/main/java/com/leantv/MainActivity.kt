package com.leantv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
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
                    delay(60_000L)
                    hour = LocalDateTime.now().hour
                }
            }
            val accent = remember(hour) { LiveAccent.resolve(activity, hour) }
            LeanTvTheme(accent = accent) {
                LeanTvNavigation()
            }
        }
    }
}
