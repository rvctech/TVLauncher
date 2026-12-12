package com.leantv.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.leantv.R
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Built-in wallpapers: HD photos bundled in drawable-nodpi (hdqwalls.com
 * nature category for the first five, Unsplash CDN photos for the
 * wallpaper_u_* set), with Canvas-drawn scenes as fallback. There is no
 * "system wallpaper" option (removed by request); unknown/legacy ids
 * fall back to Mountains.
 */
object LeanTvWallpapers {
    val Mountains = "mountains"
    val Ocean = "ocean"
    val Sunset = "sunset"
    val Aurora = "aurora"
    val Forest = "forest"
    val UPeaks = "u_peaks"
    val UValley = "u_valley"
    val UForest = "u_forest"
    val UHills = "u_hills"
    val UBeach = "u_beach"
    val UStars = "u_stars"
    val ULake = "u_lake"
    val UCircle = "u_circle"

    val All = listOf(
        Mountains to "Mountains",
        Ocean to "Fjord",
        Sunset to "Sunset",
        Aurora to "Galaxy Lake",
        Forest to "Pine Forest",
        UPeaks to "Cloud Peaks",
        UValley to "Misty Valley",
        UForest to "Forest Path",
        UHills to "Green Hills",
        UBeach to "Beach Sunset",
        UStars to "Starry Peaks",
        ULake to "Lake Reflection",
        UCircle to "Stone Circle",
    )

    /**
     * HD photos bundled in drawable-nodpi (1920x1080). First five from
     * hdqwalls.com nature category; u_* set from Unsplash (images.unsplash.com).
     * Ids without a photo fall back to the Canvas-drawn scenes below.
     */
    val PhotoResById = mapOf(
        Mountains to R.drawable.wallpaper_mountains,
        Ocean to R.drawable.wallpaper_ocean,
        Sunset to R.drawable.wallpaper_sunset,
        Aurora to R.drawable.wallpaper_aurora,
        Forest to R.drawable.wallpaper_forest,
        UPeaks to R.drawable.wallpaper_u_peaks,
        UValley to R.drawable.wallpaper_u_valley,
        UForest to R.drawable.wallpaper_u_forest,
        UHills to R.drawable.wallpaper_u_hills,
        UBeach to R.drawable.wallpaper_u_beach,
        UStars to R.drawable.wallpaper_u_stars,
        ULake to R.drawable.wallpaper_u_lake,
        UCircle to R.drawable.wallpaper_u_circle,
    )

    fun isValid(id: String): Boolean = All.any { it.first == id }
}

@Composable
fun WallpaperScene(id: String, modifier: Modifier = Modifier) {
    val photoRes = LeanTvWallpapers.PhotoResById[id]
        ?: LeanTvWallpapers.PhotoResById[LeanTvWallpapers.Mountains]
    if (photoRes != null) {
        Image(
            painter = painterResource(photoRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize(),
        )
        return
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        when (id) {
            LeanTvWallpapers.Mountains -> drawMountains()
            LeanTvWallpapers.Ocean -> drawOcean()
            LeanTvWallpapers.Sunset -> drawSunset()
            LeanTvWallpapers.Aurora -> drawAurora()
            LeanTvWallpapers.Forest -> drawForest()
            else -> Unit // "system" (or unknown): window wallpaper shows through.
        }
    }
}

private fun DrawScope.fillRect(brush: Brush) {
    drawRect(brush = brush, size = size)
}

private fun DrawScope.glowSun(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0f)),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(color = color.copy(alpha = 0.9f), radius = radius * 0.32f, center = center)
}

/** Jagged ridge polygon from (0, baseY) across the width, closed at the bottom. */
private fun ridgePath(
    width: Float,
    height: Float,
    baseY: Float,
    peaks: List<Float>,
    seed: Int,
): Path {
    val rnd = Random(seed)
    val path = Path()
    path.moveTo(0f, baseY + (rnd.nextFloat() - 0.5f) * height * 0.04f)
    peaks.forEachIndexed { i, peak ->
        val x = width * (i + 1) / (peaks.size + 1)
        path.lineTo(x, baseY - peak * height)
        val midX = width * (i + 1.5f) / (peaks.size + 1)
        path.lineTo(midX, baseY - peak * height * 0.45f + (rnd.nextFloat() - 0.5f) * height * 0.03f)
    }
    path.lineTo(width, baseY)
    path.lineTo(width, height)
    path.lineTo(0f, height)
    path.close()
    return path
}

private fun DrawScope.drawMountains() {
    val w = size.width
    val h = size.height
    fillRect(
        Brush.verticalGradient(
            listOf(Color(0xFF4FA8DC), Color(0xFF9FD8EF), Color(0xFFDFF3E4)),
            endY = h * 0.75f,
        ),
    )
    drawRect(
        color = Color(0xFFDFF3E4),
        topLeft = Offset(0f, h * 0.72f),
        size = Size(w, h * 0.28f),
    )
    glowSun(Offset(w * 0.8f, h * 0.16f), h * 0.28f, Color(0xFFFFF3C4))

    // Far ridge with snow-ish light tone, then nearer darker ridges.
    drawPath(
        ridgePath(w, h, h * 0.62f, listOf(0.16f, 0.08f, 0.22f, 0.1f, 0.18f), seed = 11),
        color = Color(0xFF8FB4D6),
    )
    drawPath(
        ridgePath(w, h, h * 0.78f, listOf(0.1f, 0.24f, 0.12f, 0.2f, 0.08f), seed = 23),
        color = Color(0xFF3E6B8A),
    )
    // Near green slope, like the reference photo's left mountainside.
    val near = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.42f)
        quadraticBezierTo(w * 0.22f, h * 0.55f, w * 0.38f, h * 0.72f)
        quadraticBezierTo(w * 0.52f, h * 0.86f, w * 0.66f, h)
        close()
    }
    drawPath(near, color = Color(0xFF1E4D38))
    val near2 = Path().apply {
        moveTo(w, h)
        lineTo(w, h * 0.66f)
        quadraticBezierTo(w * 0.82f, h * 0.78f, w * 0.74f, h)
        close()
    }
    drawPath(near2, color = Color(0xFF14382A))
}

private fun sinePath(width: Float, baseY: Float, amp: Float, wavelength: Float, phase: Float): Path {
    val path = Path()
    path.moveTo(0f, baseY)
    var x = 0f
    var y = baseY
    val step = wavelength / 6f
    while (x < width) {
        val nextX = minOf(x + step, width)
        val midX = (x + nextX) / 2f
        val midY = baseY + amp * kotlin.math.sin((midX / wavelength) * 2f * Math.PI.toFloat() + phase)
        path.quadraticBezierTo(midX, midY, nextX, baseY + amp * kotlin.math.sin((nextX / wavelength) * 2f * Math.PI.toFloat() + phase))
        x = nextX
        y = midY
    }
    return path
}

private fun DrawScope.drawOcean() {
    val w = size.width
    val h = size.height
    fillRect(
        Brush.verticalGradient(
            listOf(Color(0xFF0A3D66), Color(0xFF0F7E8C), Color(0xFF2FA8A0)),
            endY = h,
        ),
    )
    glowSun(Offset(w * 0.76f, h * 0.18f), h * 0.24f, Color(0xFFEAF6FF))
    // Layered waves in the lower third.
    val waves = listOf(
        Triple(0.68f, 0.035f, Color.White.copy(alpha = 0.35f)),
        Triple(0.76f, 0.045f, Color(0xFF0B5E7A).copy(alpha = 0.55f)),
        Triple(0.85f, 0.05f, Color(0xFF083F5C).copy(alpha = 0.75f)),
        Triple(0.94f, 0.04f, Color(0xFF062F47)),
    )
    waves.forEachIndexed { i, (yFrac, amp, color) ->
        val wave = sinePath(w, h * yFrac, h * amp, w / 2.2f, phase = i * 1.7f)
        wave.lineTo(w, h)
        wave.lineTo(0f, h)
        wave.close()
        drawPath(wave, color = color)
    }
    // Sunlight sparkle strokes on the water.
    val rnd = Random(7)
    repeat(26) {
        val x = rnd.nextFloat() * w
        val y = h * (0.62f + rnd.nextFloat() * 0.3f)
        val len = w * (0.012f + rnd.nextFloat() * 0.03f)
        drawLine(
            color = Color.White.copy(alpha = 0.25f + rnd.nextFloat() * 0.4f),
            start = Offset(x, y),
            end = Offset(x + len, y),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSunset() {
    val w = size.width
    val h = size.height
    fillRect(
        Brush.verticalGradient(
            listOf(Color(0xFF2B1055), Color(0xFF7597DE).copy(alpha = 0.9f), Color(0xFFD76D77), Color(0xFFFFAF7B)),
            endY = h * 0.8f,
        ),
    )
    drawRect(color = Color(0xFFFFAF7B), topLeft = Offset(0f, h * 0.78f), size = Size(w, h * 0.22f))
    glowSun(Offset(w * 0.5f, h * 0.66f), h * 0.42f, Color(0xFFFFD29D))
    // Dark silhouette ground.
    val ground = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.86f)
        quadraticBezierTo(w * 0.3f, h * 0.8f, w * 0.55f, h * 0.87f)
        quadraticBezierTo(w * 0.8f, h * 0.93f, w, h * 0.85f)
        lineTo(w, h)
        close()
    }
    drawPath(ground, color = Color(0xFF1A1025))
}

private fun DrawScope.drawAurora() {
    val w = size.width
    val h = size.height
    fillRect(
        Brush.verticalGradient(
            listOf(Color(0xFF020617), Color(0xFF07202B), Color(0xFF0B2E2A)),
            endY = h,
        ),
    )
    val rnd = Random(42)
    repeat(90) {
        val alpha = 0.25f + rnd.nextFloat() * 0.75f
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = (1f + rnd.nextFloat() * 1.8f).dp.toPx(),
            center = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.65f),
        )
    }
    // Glowing ribbons: wide soft stroke plus a brighter thin core.
    val ribbons = listOf(
        Triple(0.22f, Color(0xFF3DDC97), 26f),
        Triple(0.3f, Color(0xFF56CCF2), 20f),
        Triple(0.38f, Color(0xFF9B51E0), 16f),
    )
    ribbons.forEachIndexed { i, (yFrac, color, widthDp) ->
        val path = sinePath(w, h * yFrac, h * 0.055f, w / 1.6f, phase = i * 1.3f)
        drawPath(path, color = color.copy(alpha = 0.16f), style = Stroke(width = widthDp.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, color = color.copy(alpha = 0.3f), style = Stroke(width = (widthDp * 0.4f).dp.toPx(), cap = StrokeCap.Round))
    }
    // Dark ground silhouette.
    val ground = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.9f)
        quadraticBezierTo(w * 0.4f, h * 0.84f, w * 0.7f, h * 0.9f)
        quadraticBezierTo(w * 0.9f, h * 0.94f, w, h * 0.9f)
        lineTo(w, h)
        close()
    }
    drawPath(ground, color = Color(0xFF010409))
}

private fun DrawScope.pineRow(baseY: Float, treeHeight: Float, color: Color, seed: Int) {
    val rnd = Random(seed)
    val w = size.width
    var x = -treeHeight * 0.3f
    while (x < w + treeHeight) {
        val th = treeHeight * (0.75f + rnd.nextFloat() * 0.5f)
        val tw = th * 0.42f
        val top = Offset(x + tw / 2f, baseY - th)
        val path = Path().apply {
            moveTo(top.x, top.y)
            lineTo(x + tw, baseY)
            lineTo(x, baseY)
            close()
        }
        drawPath(path, color = color)
        x += tw * (0.55f + rnd.nextFloat() * 0.3f)
    }
}

private fun DrawScope.drawForest() {
    val w = size.width
    val h = size.height
    fillRect(
        Brush.verticalGradient(
            listOf(Color(0xFF7FB2AC), Color(0xFFB7D3B0), Color(0xFF9DBE8F)),
            endY = h * 0.62f,
        ),
    )
    drawRect(color = Color(0xFF9DBE8F), topLeft = Offset(0f, h * 0.6f), size = Size(w, h * 0.4f))
    glowSun(Offset(w * 0.16f, h * 0.14f), h * 0.2f, Color(0xFFF4F1DE))
    pineRow(baseY = h * 0.68f, treeHeight = h * 0.16f, color = Color(0xFF2D6A4F).copy(alpha = 0.75f), seed = 5)
    pineRow(baseY = h * 0.82f, treeHeight = h * 0.24f, color = Color(0xFF1B4332), seed = 9)
    drawRect(color = Color(0xFF081C15), topLeft = Offset(0f, h * 0.94f), size = Size(w, h * 0.06f))
    pineRow(baseY = h * 1.02f, treeHeight = h * 0.3f, color = Color(0xFF081C15), seed = 13)
}
