package com.leantv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent

/**
 * Built-in wallpaper (see Wallpapers.kt) + readability scrim. No
 * animation — keeps low-end TVs fast. The scrim is light enough that
 * the photo stays visible behind the glass cards.
 */
@Composable
fun AmbientBackground(
    wallpaperId: String = com.leantv.ui.theme.LeanTvWallpapers.Mountains,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
    ) {
        com.leantv.ui.theme.WallpaperScene(id = wallpaperId, modifier = Modifier.fillMaxSize())
        // Readability scrim over the wallpaper.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f),
                            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.34f),
                            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f),
                        ),
                    ),
                ),
        )
        content()
    }
}

/**
 * Counts currently-focused focusable nodes (TvFocusable + tracked text
 * fields). MainScreen's watchdog uses this to detect "no focus anywhere"
 * (D-pad dead / looks frozen) and re-anchor focus to the tab pill.
 */
object FocusTracker {
    var focusedCount by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    fun changed(hasFocus: Boolean) {
        focusedCount = (focusedCount + if (hasFocus) 1 else -1).coerceAtLeast(0)
    }
}

/** Counts this node's focus in [FocusTracker] (for non-TvFocusable fields). */
fun Modifier.trackFocus(): Modifier = onFocusChanged { FocusTracker.changed(it.hasFocus) }

/**
 * Lets D-pad UP/DOWN leave a text field (to the element above/below).
 * Without this, a focused single-line field consumes directional keys
 * for cursor movement and the remote appears stuck in the search box.
 * LEFT/RIGHT are left alone for text cursor movement. (While the soft
 * keyboard is open it owns D-pad focus; BACK closes it, then this applies.)
 */
fun Modifier.textFieldDirectionalExit(
    focusManager: androidx.compose.ui.focus.FocusManager,
): Modifier = onPreviewKeyEvent { event ->
    val native = event.nativeKeyEvent
    if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
    when (native.keyCode) {
        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
            focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down); true
        }
        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
            focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Up); true
        }
        else -> false
    }
}

/**
 * Minimal focusable: flat background, 2dp white border on focus.
 * No shadow, no scale, no gradient — fast on low-end TVs.
 */
@Composable
fun TvFocusable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    focusColor: Color? = null,
    containerColor: Color = LeanTvColors.Surface,
    focusedContainerColor: Color = LeanTvColors.SurfaceRaised,
    contentAlignment: Alignment = Alignment.Center,
    onFocus: ((Boolean) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    // Focus ring follows the selected theme accent (was hard-coded white,
    // which made theme changes invisible outside the Settings screen).
    val accent = LocalLeanTvAccent.current
    // A focused node disposed without a loss event (tile removed, dialog
    // closed) must still decrement the tracker, or the watchdog counts
    // leak upward and never fires.
    val currentFocused by androidx.compose.runtime.rememberUpdatedState(focused)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            if (currentFocused) FocusTracker.changed(false)
        }
    }

    Box(
        modifier = modifier
            .onFocusChanged {
                focused = it.isFocused
                FocusTracker.changed(it.isFocused)
                onFocus?.invoke(it.isFocused)
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                brush = SolidColor(
                    if (focused) (focusColor ?: accent) else LeanTvColors.Border,
                ),
                shape = shape,
            )
            .background(
                color = if (focused) focusedContainerColor else containerColor,
                shape = shape,
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/** Keep explicit translucency (e.g. accent at 16%) instead of forcing it opaque. */
private fun withContainerAlpha(color: Color, alpha: Float): Color =
    if (color.alpha >= 0.999f) color.copy(alpha = alpha) else color

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = LeanTvType.Section,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(LeanTvColors.Border, Color.Transparent))),
        )
    }
}

@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    onHome: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Detail screens replace the main screen, so the previously focused node is
    // gone. Give the remote a real starting point or the D-pad appears dead.
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(3) {
            withFrameNanos { }
            try {
                backFocusRequester.requestFocus()
                return@LaunchedEffect
            } catch (e: Exception) {
                android.util.Log.w("LeanTV", "Could not focus back button", e)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LeanTvColors.Background)
            .padding(horizontal = 28.dp, vertical = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvFocusable(
                onClick = onBack,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .focusRequester(backFocusRequester),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = LeanTvColors.TextPrimary,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(24.dp),
                )
            }
            if (onHome != null) {
                Spacer(modifier = Modifier.width(12.dp))
                TvFocusable(
                    onClick = onHome,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = "Home",
                        tint = LeanTvColors.TextPrimary,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(24.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, style = LeanTvType.Title)
                if (subtitle != null) {
                    Text(text = subtitle, style = LeanTvType.Body)
                }
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            content = content,
        )
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = LeanTvType.Body)
        Text(text = value, style = LeanTvType.TileLabel)
    }
}

@Composable
fun MeterBar(progress: Float, color: Color? = null, contentDescription: String? = null) {    val barColor = color ?: LocalLeanTvAccent.current
    val pct = (progress.coerceIn(0f, 1f) * 100).toInt()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(LeanTvColors.SurfaceRaised)
            .semantics {
                this.contentDescription = contentDescription ?: "$pct percent"
                this.progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(
                    current = progress.coerceIn(0f, 1f),
                    range = 0f..1f,
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                .height(8.dp)
                .background(
                    Brush.horizontalGradient(listOf(barColor, barColor.copy(alpha = 0.65f))),
                    RoundedCornerShape(4.dp),
                ),
        )
    }
}

/**
 * Glassmorphism card: gradient translucent fill + diagonal edge highlight.
 * No backdrop blur (expensive on low-end TVs, and Compose cannot blur
 * behind card content cheaply) — translucency over the wallpaper reads
 * as glass on a 10-foot screen; the brighter top-left border simulates
 * the light-catching edge of real glass.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.38f),
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.1f),
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f),
                    ),
                ),
                RoundedCornerShape(18.dp),
            )
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.13f),
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f),
                    ),
                ),
                RoundedCornerShape(18.dp),
            )
            .padding(16.dp),
        content = content,
    )
}
