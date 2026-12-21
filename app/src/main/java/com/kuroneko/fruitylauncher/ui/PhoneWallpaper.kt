package com.kuroneko.fruitylauncher.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.kuroneko.fruitylauncher.lockFruitSpot
import androidx.compose.ui.graphics.Canvas as ComposeCanvas

/**
 * The phone's own wallpaper in the fruit's colors. The lock screen and the recents screen belong to
 * the phone, so this is the only way KN can color them: the lock one with the cut fruit, the home
 * one plain (recents shows it blurred behind the open apps).
 */
object PhoneWallpaper {
    private const val TAG = "PhoneWallpaper"

    /** The fruit color, with the cut fruit at [place] (see lockFruitSpot); "off" or null = plain. */
    fun DrawScope.drawWall(fruit: Fruit, place: String?) {
        drawRect(fruit.ground)
        val spot = place?.let { lockFruitSpot(it, size.width, size.height) } ?: return
        clipRect { translate(spot.left, spot.top) { drawFruit(fruit.key, spot.size) } }
    }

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

    private fun render(ctx: Context, fruit: Fruit, place: String?): Bitmap {
        val (w, h) = screenSize(ctx)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(
            Density(ctx), LayoutDirection.Ltr, ComposeCanvas(android.graphics.Canvas(bitmap)), Size(w.toFloat(), h.toFloat()),
        ) { drawWall(fruit, place) }
        return bitmap
    }

    /**
     * Sets or clears the phone's wallpapers. [lock] / [home] say which ones are KN's; one that was
     * KN's before ([wasLock] / [wasHome]) and isn't any more goes back to the phone's standard one.
     * Slow (a full-screen picture each), so call it off the main thread. Returns false on failure.
     */
    fun apply(ctx: Context, fruit: Fruit, lock: Boolean, home: Boolean, place: String, wasLock: Boolean, wasHome: Boolean): Boolean {
        val wm = WallpaperManager.getInstance(ctx)
        if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return false
        return try {
            if (home) render(ctx, fruit, null).let { wm.setBitmap(it, null, true, WallpaperManager.FLAG_SYSTEM); it.recycle() }
            else if (wasHome) wm.clear(WallpaperManager.FLAG_SYSTEM)
            if (lock) render(ctx, fruit, place).let { wm.setBitmap(it, null, true, WallpaperManager.FLAG_LOCK); it.recycle() }
            else if (wasLock) wm.clear(WallpaperManager.FLAG_LOCK)
            true
        } catch (e: Exception) {
            Log.w(TAG, "couldn't set the wallpaper", e)
            false
        }
    }
}

/** A small picture of the lock screen as it will look, for settings. */
@Composable
fun LockPreview(fruit: Fruit, place: String, modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "preview of the lock screen" }) {
        with(PhoneWallpaper) { drawWall(fruit, place) }
    }
}
