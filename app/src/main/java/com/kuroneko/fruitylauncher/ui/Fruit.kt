package com.kuroneko.fruitylauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * One fruit theme: every color on screen plus the shape used for icon tiles and checkboxes.
 * Text pairs (ink/dim on ground and card, onTile on tile) all reach at least 4.5:1 contrast.
 */
class Fruit(
    val key: String,
    val note: String,
    val light: Boolean,
    val ground: Color,
    val card: Color,
    val ink: Color,
    val dim: Color,
    val accent: Color,
    val tile: Color,
    val onTile: Color,
    val shape: Shape,
)

/** Rounded box whose top and bottom corners have their own width and height, as fractions of the box. */
private class FruitShape(val topX: Float, val topY: Float, val bottomX: Float, val bottomY: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val top = CornerRadius(size.width * topX, size.height * topY)
        val bottom = CornerRadius(size.width * bottomX, size.height * bottomY)
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, top, top, bottom, bottom))
    }
}

val Peachy = Fruit(
    "peachy", "soft, warm, light", light = true,
    ground = Color(0xFFFFB996), card = Color(0xFFFFD6C0), ink = Color(0xFF4A1526), dim = Color(0xFF7A2F3E),
    accent = Color(0xFFB32D33), tile = Color(0xFFFFD479), onTile = Color(0xFF4A1526),
    shape = FruitShape(0.5f, 0.5f, 0.5f, 0.5f),
)

val Strawberry = Fruit(
    "strawberry", "loud, sweet, red", light = false,
    ground = Color(0xFFBF1138), card = Color(0xFF9C0A2B), ink = Color(0xFFFFF3F4), dim = Color(0xFFFFD3DA),
    accent = Color(0xFFFFD84D), tile = Color(0xFFFF9DB0), onTile = Color(0xFF8E0826),
    shape = FruitShape(0.46f, 0.36f, 0.5f, 0.64f),
)

val Papaya = Fruit(
    "papaya", "cool, dark, tropical", light = false,
    ground = Color(0xFF17402F), card = Color(0xFF0F3023), ink = Color(0xFFFFE7C7), dim = Color(0xFFAFCDB0),
    accent = Color(0xFFFF9440), tile = Color(0xFFFF9440), onTile = Color(0xFF14281E),
    shape = FruitShape(0.5f, 0.62f, 0.46f, 0.38f),
)

val Blueberry = Fruit(
    "blueberry", "pastel, calm, airy", light = true,
    ground = Color(0xFFC9DCF6), card = Color(0xFFE1ECFC), ink = Color(0xFF2B2F5E), dim = Color(0xFF4D5587),
    accent = Color(0xFF5F66BF), tile = Color(0xFFA9BAF3), onTile = Color(0xFF2B2F5E),
    shape = FruitShape(0.44f, 0.42f, 0.46f, 0.46f),
)

/** Same order as FRUITS in Logic.kt. */
val AllFruits = listOf(Peachy, Strawberry, Papaya, Blueberry)

fun fruitOf(key: String): Fruit = AllFruits.firstOrNull { it.key == key } ?: Peachy

val LocalFruit = staticCompositionLocalOf { Peachy }

// Short names for the current fruit's colors, used all over the UI.
val Ink: Color @Composable get() = LocalFruit.current.ink
val Ground: Color @Composable get() = LocalFruit.current.ground
val Dim: Color @Composable get() = LocalFruit.current.dim
val Panel: Color @Composable get() = LocalFruit.current.card
val Accent: Color @Composable get() = LocalFruit.current.accent
/** Empty part of meters and progress lines. */
val Track: Color @Composable get() = LocalFruit.current.dim.copy(alpha = 0.35f)
