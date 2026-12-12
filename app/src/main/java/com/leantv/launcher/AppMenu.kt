package com.leantv.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.leantv.apps.InstalledApp
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent

/**
 * Press-menu for an app tile: glass panel with an app header (icon, label,
 * package, favourite star) and icon rows — Open, App info (optional),
 * Pin/Unpin, Cancel. D-pad friendly; first row takes focus on open.
 */
@Composable
fun AppMenuDialog(
    app: InstalledApp,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAppInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(app.packageName) {
        repeat(3) {
            androidx.compose.runtime.withFrameNanos { }
            try {
                firstFocus.requestFocus()
                return@LaunchedEffect
            } catch (_: Exception) {
            }
        }
    }
    val accent = LocalLeanTvAccent.current
    val icon = rememberAppIcon(app.packageName)
    val tileColor = remember(app.packageName) { tileColorFor(app.packageName) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .width(440.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.1f),
                            Color.White.copy(alpha = 0.2f),
                        ),
                    ),
                    RoundedCornerShape(20.dp),
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.06f),
                        ),
                    ),
                )
                .padding(20.dp),
        ) {
            // Header: app icon on its tile colour, label + package, star.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tileColor.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = app.label,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = LeanTvType.CardTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = LeanTvType.Caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Favourite",
                        tint = Color(0xFFFFC63A),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.14f)),
            )
            Spacer(modifier = Modifier.height(14.dp))

            MenuRow(
                icon = Icons.Outlined.PlayArrow,
                iconTint = accent,
                label = "Open app",
                onClick = onOpen,
                modifier = Modifier.focusRequester(firstFocus),
            )
            if (onOpenAppInfo != null) {
                Spacer(modifier = Modifier.height(8.dp))
                MenuRow(
                    icon = Icons.Outlined.Info,
                    iconTint = LeanTvColors.TextSecondary,
                    label = "App info",
                    onClick = onOpenAppInfo,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            MenuRow(
                icon = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                iconTint = if (isFavorite) Color(0xFFFFC63A) else LeanTvColors.TextSecondary,
                label = if (isFavorite) "Remove from Favourites" else "Add to Favourites",
                onClick = onToggleFavorite,
            )
            Spacer(modifier = Modifier.height(8.dp))
            MenuRow(
                icon = Icons.Outlined.Close,
                iconTint = LeanTvColors.TextSecondary,
                label = "Cancel",
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TvFocusable(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = LeanTvType.TileLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
