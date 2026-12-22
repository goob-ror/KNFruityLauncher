package com.kuroneko.fruitylauncher.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.WindowManager
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.kuroneko.fruitylauncher.coverCrop
import com.kuroneko.fruitylauncher.lockFruitSpot
import androidx.compose.ui.graphics.Canvas as ComposeCanvas

/**
 * The phone's own wallpapers, following KN's wallpaper setting. The lock screen and the recents
 * screen belong to the phone, so this is the only way KN can color them:
 * fruit: home in the plain fruit color, the lock screen with the cut fruit as on home;
 * image: both show KN's picture, grey and tinted as on home.
 */
object PhoneWallpaper {
    private const val TAG = "PhoneWallpaper"

    private fun screenSize(ctx: Context): Pair<Int, Int> {
        val wm = ctx.getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            return b.width() to b.height()
        }
        val m = android.util.DisplayMetrics()
        @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(m)
        return m.widthPixels to m.heightPixels
    }

    /** One wallpaper: [picture] if given, else the fruit color, with the cut fruit if [withFruit]. */
    private fun render(ctx: Context, w: Int, h: Int, fruit: Fruit, withFruit: Boolean, picture: Bitmap?, dim: Int, gray: Boolean): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(fruit.ground.toArgb())
        if (picture != null) {
            val (l, t, r, b) = coverCrop(picture.width, picture.height, w, h)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            if (gray) paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            canvas.drawBitmap(picture, Rect(l, t, r, b), Rect(0, 0, w, h), paint)
            canvas.drawColor(fruit.ground.copy(alpha = dim.coerceIn(0, 100) / 100f).toArgb())
        } else if (withFruit) {
            val spot = lockFruitSpot("big", w.toFloat(), h.toFloat()) ?: return out
            CanvasDrawScope().draw(Density(ctx), LayoutDirection.Ltr, ComposeCanvas(canvas), Size(w.toFloat(), h.toFloat())) {
                clipRect { translate(spot.left, spot.top) { drawFruit(fruit.key, spot.size) } }
            }
        }
        return out
    }

    /** Paints home and lock screen. [picture] is null for the fruit look. Slow: call it off the main thread. */
    fun apply(ctx: Context, fruit: Fruit, picture: Bitmap?, dim: Int, gray: Boolean): Boolean {
        val wm = WallpaperManager.getInstance(ctx)
        if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return false
        val (w, h) = screenSize(ctx)
        return try {
            render(ctx, w, h, fruit, false, picture, dim, gray).let { wm.setBitmap(it, null, true, WallpaperManager.FLAG_SYSTEM); it.recycle() }
            render(ctx, w, h, fruit, true, picture, dim, gray).let { wm.setBitmap(it, null, true, WallpaperManager.FLAG_LOCK); it.recycle() }
            true
        } catch (e: Exception) {
            Log.w(TAG, "couldn't set the wallpaper", e)
            false
        } catch (e: OutOfMemoryError) {
            false
        }
    }
}
