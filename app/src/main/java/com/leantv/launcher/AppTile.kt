package com.leantv.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.leantv.apps.AppRepository
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leantv.apps.InstalledApp
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType

/**
 * Mockup-style colourful tile backgrounds, assigned deterministically per
 * package so a given app always gets the same colour. The real app icon
 * sits on top (icons with opaque backgrounds simply cover most of it).
 */
private val TilePalette = listOf(
    Color(0xFFE5534B), // red
    Color(0xFFF2994A), // orange
    Color(0xFFF2C94C), // yellow
    Color(0xFF6BCB77), // green
    Color(0xFF2D9CDB), // blue
    Color(0xFF9B51E0), // purple
    Color(0xFFEB5757), // coral
    Color(0xFF56CCF2), // sky
)

fun tileColorFor(packageName: String): Color =
    TilePalette[(packageName.hashCode() and 0x7fffffff) % TilePalette.size]

/**
 * App tile: single focus stop. Click launches, long-press pins favourite.
 * Rectangular (112x64dp, ~16:9): shows the app's Leanback banner cropped
 * to fill when [banner] is available, otherwise the square icon centred
 * on the app's tile colour.
 */
@Composable
fun AppTile(
    app: InstalledApp,
    icon: ImageBitmap?,
    isFavorite: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    iconFocusRequester: FocusRequester? = null,
    onFocused: () -> Unit = {},
    banner: ImageBitmap? = null,
    /** Show the corner favourite-star badge (hidden on Home's Favourites row, where it's redundant). */
    showFavouriteBadge: Boolean = true,
) {
    var suppressNextClick by remember { mutableStateOf(false) }
    val tileColor = remember(app.packageName) { tileColorFor(app.packageName) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(112.dp),
    ) {
        Box(modifier = Modifier.width(112.dp).height(64.dp)) {
            TvFocusable(
                onClick = {
                    if (suppressNextClick) {
                        suppressNextClick = false
                        return@TvFocusable
                    }
                    onLaunch()
                },
                onLongClick = {
                    suppressNextClick = true
                    onToggleFavorite()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (iconFocusRequester != null) Modifier.focusRequester(iconFocusRequester) else Modifier),
                containerColor = tileColor.copy(alpha = 0.9f),
                focusedContainerColor = androidx.compose.ui.graphics.lerp(
                    tileColor, Color.White, 0.18f,
                ),
                onFocus = { if (it) onFocused() },
            ) {
                if (banner != null) {
                    Image(
                        bitmap = banner,
                        contentDescription = app.label,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Apps,
                        contentDescription = app.label,
                        tint = LeanTvColors.TextPrimary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp),
                    )
                }
            }

            // Favourite badge is an indicator only — not focusable.
            // This halves D-pad stops: long-press the tile to pin/unpin.
            if (showFavouriteBadge && isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFC63A).copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFF1A1A1A),
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else if (showFavouriteBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(LeanTvColors.SurfaceRaised.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = LeanTvColors.TextSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp),
                    )
                }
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

/**
 * Loads icons off the main thread with an LRU cache. Avoids D-pad jank.
 * Icons are requested tinted with the current theme accent, so apps that
 * provide a monochrome layer (Android 13+) render as themed glyphs and
 * re-render automatically when the theme changes.
 */
@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val repository = remember(context) { AppRepository(context) }
    val tintArgb = com.leantv.ui.theme.LocalLeanTvAccent.current.toArgb()
    // NEVER decode on the main thread: peek cache only during composition,
    // then load async. The old version called loadIcon() here and ANR'd
    // the TV when favourites re-sorted every tile at once.
    var icon by remember(packageName, tintArgb) {
        mutableStateOf(repository.peekIcon(packageName, tintArgb))
    }
    LaunchedEffect(packageName, tintArgb) {
        icon = repository.loadIconAsync(packageName, tintArgb)
    }
    return icon
}

/** Loads the app's wide Leanback banner for rectangular tiles, or null. */
@Composable
fun rememberAppBanner(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    val repository = remember(context) { AppRepository(context) }
    var banner by remember(packageName) {
        mutableStateOf(repository.peekBanner(packageName))
    }
    LaunchedEffect(packageName) {
        if (banner == null) {
            banner = repository.loadBannerAsync(packageName)
        }
    }
    return banner
}
