package com.leantv.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent

/** Soft gradient lighting that drifts slowly. Only two boxes are animated. */
@Composable
fun AmbientBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LeanTvColors.Background),
    ) {
        AmbientGlows()
        content()
    }
}

@Composable
private fun BoxScope.AmbientGlows() {
    val accent = LocalLeanTvAccent.current
    val transition = rememberInfiniteTransition(label = "ambient")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(26_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientShift",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambientPulse",
    )

    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = (-130 + shift * 60).dp, y = (-150 + shift * 40).dp)
            .size(560.dp)
            .background(
                Brush.radialGradient(listOf(accent.copy(alpha = 0.16f * pulse), Color.Transparent)),
            ),
    )
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = (130 - shift * 70).dp, y = (150 - shift * 50).dp)
            .size(600.dp)
            .background(
                Brush.radialGradient(listOf(accent.copy(alpha = 0.10f * pulse), Color.Transparent)),
            ),
    )
}

/**
 * Remote-friendly clickable surface: glass background, gradient border,
 * accent glow and a subtle scale on focus. No ripple, no heavy motion.
 */
@Composable
fun TvFocusable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    focusColor: Color? = null,
    containerColor: Color = LeanTvColors.Surface,
    focusedContainerColor: Color = LeanTvColors.SurfaceRaised,
    contentAlignment: Alignment = Alignment.Center,
    onFocus: ((Boolean) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val accent = focusColor ?: LocalLeanTvAccent.current
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.04f else 1f,
        label = "focusScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // Focus observers must be applied BEFORE the focus target. clickable()
            // creates the focus target internally, so putting onFocusChanged after
            // it means the observer is never notified and the ring never appears.
            .onFocusChanged {
                focused = it.isFocused
                onFocus?.invoke(it.isFocused)
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .shadow(
                elevation = if (focused) 22.dp else 0.dp,
                shape = shape,
                ambientColor = accent,
                spotColor = accent,
            )
            // White focus ring: the accent itself is invisible on the blue-tinted TV UI.
            .border(
                width = if (focused) 3.dp else 1.dp,
                brush = SolidColor(if (focused) Color.White else LeanTvColors.Border),
                shape = shape,
            )
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        withContainerAlpha(
                            color = if (focused) focusedContainerColor else containerColor,
                            alpha = if (focused) 0.95f else 0.78f,
                        ),
                        LeanTvColors.Background.copy(alpha = 0.6f),
                    ),
                ),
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
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = LeanTvColors.TextPrimary,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(24.dp),
                )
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
fun MeterBar(progress: Float, color: Color? = null) {
    val barColor = color ?: LocalLeanTvAccent.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(LeanTvColors.SurfaceRaised),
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
