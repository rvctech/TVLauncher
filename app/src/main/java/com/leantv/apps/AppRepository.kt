package com.leantv.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Discovers launchable apps and starts them. No background work, no polling. */
class AppRepository(private val context: Context) {

    fun getLaunchableApps(): List<InstalledApp> {
        val pm = context.packageManager
        // TV apps often declare only LEANBACK_LAUNCHER (e.g. TV Settings,
        // Play Games) — querying LAUNCHER alone silently hides them on a TV.
        // Prefer the leanback component when a package declares both, since
        // that is the TV-shaped entry point.
        val byPackage = LinkedHashMap<String, InstalledApp>()
        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in resolved) {
                val activity = info.activityInfo
                val packageName = activity.packageName
                if (packageName == context.packageName || packageName in byPackage) continue

                val label = try {
                    activity.loadLabel(pm).toString()
                } catch (e: Exception) {
                    Log.w(TAG, "Cannot read label for $packageName", e)
                    packageName
                }
                if (label.isBlank()) continue

                byPackage[packageName] = InstalledApp(
                    packageName = packageName,
                    label = label,
                    className = activity.name,
                )
            }
        }
        return byPackage.values.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun launch(app: InstalledApp): Boolean {
        // Explicit component first: it is the activity discovery actually
        // found (leanback or launcher), and getLaunchIntentForPackage only
        // guarantees the LAUNCHER entry point.
        val intent = app.className?.let { className ->
            Intent(Intent.ACTION_MAIN)
                .setComponent(ComponentName(app.packageName, className))
        } ?: launchIntentFor(app.packageName)
        ?: return false

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Cannot launch ${app.packageName}", e)
            false
        }
    }

    /** Launch by package only (no discovered component known). */
    fun launchPackage(packageName: String): Boolean = launch(InstalledApp(packageName, packageName))

    /** LAUNCHER intent, falling back to LEANBACK_LAUNCHER for TV-only apps. */
    fun launchIntentFor(packageName: String): Intent? {
        val pm = context.packageManager
        pm.getLaunchIntentForPackage(packageName)?.let { return it }
        val leanback = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .setPackage(packageName)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(leanback, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(leanback, 0)
        }
        val activity = resolved.firstOrNull()?.activityInfo ?: return null
        return Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .setComponent(ComponentName(packageName, activity.name))
    }

    /**
     * Loads an icon bitmap, optionally themed: when [tintArgb] is given and
     * the app's adaptive icon provides a monochrome layer (Android 13+),
     * that layer is tinted to [tintArgb] for a uniform look. Apps without
     * a monochrome layer (and all apps pre-Android 13) keep their normal
     * full-colour icon. Results are cached per (package, tint), so a theme
     * change re-renders with the new tint via [loadIconAsync].
     */
    fun loadIcon(packageName: String, tintArgb: Int? = null): ImageBitmap? =
        IconCache.get(cacheKey(packageName, tintArgb)) ?: try {
            renderIcon(packageName, tintArgb)
        } catch (e: Exception) {
            Log.w(TAG, "Cannot load icon for $packageName", e)
            null
        }

    private fun renderIcon(packageName: String, tintArgb: Int?): ImageBitmap {
        val base = loadAppDrawable(packageName)
        return tileBitmap(base, tintArgb)
            .also { IconCache.put(cacheKey(packageName, tintArgb), it) }
    }

    /**
     * Renders [base] (themed when a monochrome layer+tint are available)
     * to a square tile bitmap. Themed glyphs are drawn to the full tile
     * bounds: the monochrome drawable's intrinsic size includes the
     * adaptive-icon safe-zone padding, so intrinsic-based scaling would
     * shrink the glyph to a tiny centre mark (observed on the emulator).
     */
    private fun tileBitmap(base: Drawable, tintArgb: Int?): ImageBitmap {
        val themed = tintArgb?.let { themedMonochrome(base, it) }
        if (themed != null) {
            val bitmap = android.graphics.Bitmap.createBitmap(
                ICON_PX, ICON_PX, android.graphics.Bitmap.Config.ARGB_8888,
            )
            val canvas = android.graphics.Canvas(bitmap)
            // Monochrome layers come back unscaled (no adaptive safe-zone
            // zoom), so draw zoomed ~2.4x and centre-crop: puts the glyph at
            // roughly the size the full adaptive icon would show.
            val zoom = (ICON_PX * 2.4f).toInt()
            val left = (ICON_PX - zoom) / 2
            themed.bounds = android.graphics.Rect(left, left, left + zoom, left + zoom)
            themed.draw(canvas)
            return bitmap.asImageBitmap()
        }
        return base.toSquareBitmap(ICON_PX).asImageBitmap()
    }

    /** Monochrome layer of an adaptive icon, tinted; null when unavailable. */
    private fun themedMonochrome(drawable: Drawable, tintArgb: Int): Drawable? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val adaptive = drawable as? AdaptiveIconDrawable ?: return null
        val mono = try {
            adaptive.monochrome
        } catch (e: Exception) {
            null
        } ?: return null
        return mono.mutate().also { DrawableCompat.setTint(it, tintArgb) }
    }

    private fun cacheKey(packageName: String, tintArgb: Int?): String =
        if (tintArgb == null) packageName else "$packageName#$tintArgb"

    /**
     * The app's square icon, or — for TV apps that ship only a wide
     * Leanback banner (icon resource 0) — that banner, centre-cropped
     * to square by [toSquareBitmap] instead of the generic default icon.
     */
    private fun loadAppDrawable(packageName: String): Drawable {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(packageName, 0)
        if (info.icon != 0) return info.loadIcon(pm)
        if (info.banner != 0) {
            info.loadBanner(pm)?.let { return it }
        }
        return info.loadIcon(pm)
    }

    /** Draws [this] centred-cropped into a square [size]px bitmap (no stretching). */
    private fun Drawable.toSquareBitmap(size: Int): android.graphics.Bitmap = toCropBitmap(size, size)

    /** Draws [this] centred-cropped into a [w]x[h] bitmap (no stretching). */
    private fun Drawable.toCropBitmap(w: Int, h: Int): android.graphics.Bitmap {
        val iw = intrinsicWidth
        val ih = intrinsicHeight
        if (iw <= 0 || ih <= 0) return toBitmap(w, h)
        val scale = maxOf(w.toFloat() / iw, h.toFloat() / ih)
        val dw = iw * scale
        val dh = ih * scale
        val left = ((w - dw) / 2f).toInt()
        val top = ((h - dh) / 2f).toInt()
        val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        setBounds(left, top, left + dw.toInt(), top + dh.toInt())
        draw(canvas)
        return bitmap
    }

    /** Cache-only banner read. Null when the app ships no Leanback banner. */
    fun peekBanner(packageName: String): ImageBitmap? =
        IconCache.get(bannerKey(packageName))

    /**
     * The app's wide Leanback banner (320x180 native size), centre-cropped
     * to [BANNER_W]x[BANNER_H], for rectangular tiles. Null when the app
     * has no banner resource — callers fall back to the square icon.
     */
    suspend fun loadBannerAsync(packageName: String): ImageBitmap? {
        IconCache.get(bannerKey(packageName))?.let { return it }
        val drawable: Drawable = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            if (info.banner == 0) return@withContext null
            info.loadBanner(pm)
        } ?: return null
        return drawable.toCropBitmap(BANNER_W, BANNER_H).asImageBitmap()
            .also { IconCache.put(bannerKey(packageName), it) }
    }

    private fun bannerKey(packageName: String): String = "$packageName#banner"

    /** Cache-only read. Safe to call during composition — never touches PackageManager. */
    fun peekIcon(packageName: String, tintArgb: Int? = null): ImageBitmap? =
        IconCache.get(cacheKey(packageName, tintArgb))

    suspend fun loadIconAsync(packageName: String, tintArgb: Int? = null): ImageBitmap? {
        IconCache.get(cacheKey(packageName, tintArgb))?.let { return it }
        return try {
            // Drawable load on IO; bitmap draw back on caller (Main) —
            // drawing adaptive icons off the main thread returns null
            // on some firmware, leaving grey placeholders.
            val drawable: Drawable = withContext(Dispatchers.IO) {
                loadAppDrawable(packageName)
            }
            tileBitmap(drawable, tintArgb)
                .also { IconCache.put(cacheKey(packageName, tintArgb), it) }
        } catch (e: Exception) {
            Log.w(TAG, "Cannot load icon for $packageName", e)
            null
        }
    }

    private object IconCache {
        // 80 x 144x144 ARGB bitmaps ≈ 6.6 MB worst case — bounded for low-end TVs.
        private const val MAX_SIZE = 80
        private val map = object : LinkedHashMap<String, ImageBitmap>(128, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>): Boolean =
                size > MAX_SIZE
        }

        @Synchronized fun get(key: String): ImageBitmap? = map[key]

        @Synchronized fun put(key: String, value: ImageBitmap) {
            map[key] = value
        }
    }

    private companion object {
        const val TAG = "AppRepository"

        // 144px: sharp at 48dp on 4K/high-density TVs (was 96px, soft there);
        // supersampled on 1080p TVs. Cache is capped to bound the memory.
        const val ICON_PX = 144

        // Leanback banners are natively 320x180; keep that raster size.
        const val BANNER_W = 320
        const val BANNER_H = 180
    }
}
