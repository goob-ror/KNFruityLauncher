package com.kuroneko.fruitylauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.kuroneko.fruitylauncher.AppEntry
import com.kuroneko.fruitylauncher.AppIcons
import com.kuroneko.fruitylauncher.IconKind

/** Black & white filter for the "black & white picture" wallpaper option. */
val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Turns any picture into two tones: dark parts become [dark], light parts [light]. */
private fun duotone(dark: Color, light: Color): ColorFilter {
    fun row(d: Float, l: Float) = floatArrayOf(0.2126f * (l - d), 0.7152f * (l - d), 0.0722f * (l - d), 0f, d * 255f)
    return ColorFilter.colorMatrix(
        ColorMatrix(
            row(dark.red, light.red) + row(dark.green, light.green) + row(dark.blue, light.blue) +
                floatArrayOf(0f, 0f, 0f, 1f, 0f),
        ),
    )
}

/**
 * An app's icon at [size]; the space stays reserved while it loads. [mode] is fruit or color.
 * Fruit icons use the app's own themed icon when it has one, otherwise its artwork in two tones.
 */
@Composable
fun AppIcon(app: AppEntry, mode: String, size: Dp) {
    val ctx = LocalContext.current
    val fruit = LocalFruit.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val icon by produceState(AppIcons.cached(app, mode), app.key, mode) {
        value = AppIcons.load(ctx, app, mode, px)
    }
    val image = remember(icon) { icon?.bitmap?.asImageBitmap() }
    val twoTone = remember(fruit) { duotone(fruit.onTile, fruit.tile) }
    if (mode == "color") {
        Box(Modifier.size(size)) { image?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) } }
        return
    }
    Box(Modifier.size(size).clip(fruit.shape).background(fruit.tile), contentAlignment = Alignment.Center) {
        image?.let {
            val kind = icon?.kind
            Image(
                it, contentDescription = null,
                modifier = if (kind == IconKind.LEGACY) Modifier.size(size * 0.66f) else Modifier.fillMaxSize(),
                colorFilter = if (kind == IconKind.GLYPH) ColorFilter.tint(fruit.onTile) else twoTone,
            )
        }
    }
}
