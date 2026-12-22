package com.kuroneko.fruitylauncher

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.net.Uri
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A picture chosen as the home wallpaper, copied into app storage and scaled to the screen. */
object Wallpaper {
    private const val FILE = "wallpaper.jpg"

    fun hasImage(ctx: Context) = File(ctx.filesDir, FILE).exists()
    /** Changes whenever a new picture is saved. */
    fun stamp(ctx: Context) = File(ctx.filesDir, FILE).lastModified()

    /** Decodes [uri] at about screen size (so a 50 MP photo doesn't use 200 MB) and saves it. */
    suspend fun save(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val dm = ctx.resources.displayMetrics
            val maxSide = maxOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(720)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext false
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@withContext false
            File(ctx.filesDir, FILE).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            bmp.recycle()
            true
        } catch (e: Exception) {
            false
        } catch (e: OutOfMemoryError) {
            false
        }
    }

    suspend fun load(ctx: Context): Bitmap? = withContext(Dispatchers.IO) {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) null else try { BitmapFactory.decodeFile(f.path) } catch (e: Throwable) { null }
    }
}

/** How an icon bitmap should be painted. */
enum class IconKind {
    /** A symbol on its own (the app's themed icon, or cut out by KN): tint it and put it on the fruit tile. */
    GLYPH,
    /** Full-bleed artwork recolored in two tones; fills the tile. */
    ART,
    /** An old-style icon with its own outline, recolored; sits smaller on the tile. */
    LEGACY,
    /** The original icon, untouched. */
    COLOR,
}

class IconImage(val bitmap: Bitmap, val kind: IconKind)

/**
 * App icons for the app list and pinned apps, loaded off the main thread and kept in a size-limited
 * cache (about 6 MB) so scrolling stays smooth on a low-end phone.
 */
object AppIcons {
    private val cache = object : LruCache<String, IconImage>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: IconImage) = value.bitmap.byteCount
    }

    private fun id(app: AppEntry, mode: String) = "${app.key}|${if (mode == "color") "color" else "fruit"}"

    fun cached(app: AppEntry, mode: String): IconImage? = cache.get(id(app, mode))

    suspend fun load(ctx: Context, app: AppEntry, mode: String, sizePx: Int): IconImage? {
        cached(app, mode)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val d = ctx.packageManager.getActivityIcon(ComponentName(app.packageName, app.activityName))
                val image = if (mode == "color") IconImage(d.toBitmap(sizePx, sizePx), IconKind.COLOR) else fruity(d, sizePx)
                cache.put(id(app, mode), image)
                image
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun fruity(d: Drawable, size: Int): IconImage {
        if (d !is AdaptiveIconDrawable) return symbolOf(d.toBitmap(size, size), IconKind.LEGACY)
        val glyph = if (Build.VERSION.SDK_INT >= 33) d.monochrome else null
        if (glyph != null) {
            val plain = layers(size, 1f, glyph)
            val px = IntArray(size * size)
            plain.getPixels(px, 0, size, 0, 0, size, size)
            val zoom = glyphZoom({ px[it] ushr 24 }, size) // some apps ship a tiny symbol
            return IconImage(if (zoom == 1f) plain else layers(size, zoom, glyph), IconKind.GLYPH)
        }
        return symbolOf(layers(size, 1f, d.background, d.foreground), IconKind.ART)
    }

    /** The icon's symbol on its own if one can be told apart, else the whole picture as [otherwise]. */
    private fun symbolOf(bmp: Bitmap, otherwise: IconKind): IconImage {
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        val glyph = iconGlyph(px) ?: return IconImage(bmp, otherwise)
        return IconImage(Bitmap.createBitmap(glyph, bmp.width, bmp.height, Bitmap.Config.ARGB_8888), IconKind.GLYPH)
    }

    /** Adaptive icon layers are 1.5x the visible icon, so draw them past the edges like Android does. */
    private fun layers(size: Int, zoom: Float, vararg parts: Drawable?): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(zoom, zoom, size / 2f, size / 2f)
        val over = size / 4
        parts.filterNotNull().forEach {
            it.setBounds(-over, -over, size + over, size + over)
            it.draw(canvas)
        }
        return bmp
    }
}
