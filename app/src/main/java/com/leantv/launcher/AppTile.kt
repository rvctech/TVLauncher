package com.leantv.launcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.leantv.apps.AppRepository
import com.leantv.apps.InstalledApp
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent

/**
 * Loads an app icon off the main thread (cached process-wide).
 * Safe to call from lazy lists — composition never blocks on PackageManager.
 */
@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) { AppRepository(context.applicationContext) }
    val state by produceState(initialValue = null as ImageBitmap?, key1 = packageName) {
        value = repository.icon(packageName)
    }
    return state
}

/** App tile with a focusable star for pinning favourites from the home screen. */
@Composable
fun AppTile(
    app: InstalledApp,
    isFavorite: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    iconFocusRequester: FocusRequester? = null,
) {
    val accent = LocalLeanTvAccent.current
    val icon = rememberAppIcon(app.packageName)
    var iconFocused by remember { mutableStateOf(false) }
    var starFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (iconFocused || starFocused) 1.05f else 1f,
        label = "appTileScale",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(112.dp)
            .padding(top = 10.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Box(modifier = Modifier.size(70.dp)) {
            TvFocusable(
                onClick = onLaunch,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (iconFocusRequester != null) Modifier.focusRequester(iconFocusRequester) else Modifier),
                containerColor = LeanTvColors.Surface.copy(alpha = 0.65f),
                onFocus = { iconFocused = it },
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(42.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = app.label,
                        tint = LeanTvColors.TextPrimary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp),
                    )
                }
            }

            TvFocusable(
                onClick = onToggleFavorite,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(28.dp)
                    .zIndex(1f),
                containerColor = Color.Transparent,
                focusedContainerColor = accent.copy(alpha = 0.22f),
                onFocus = { starFocused = it },
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Remove from favourites" else "Add to favourites",
                    tint = if (isFavorite) Color(0xFFFFC63A) else LeanTvColors.TextSecondary,
                    modifier = Modifier.padding(5.dp).size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.label,
            style = LeanTvType.TileLabel,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.heightIn(min = 34.dp),
        )
    }
}
