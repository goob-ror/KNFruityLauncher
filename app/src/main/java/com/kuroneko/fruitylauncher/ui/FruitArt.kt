package com.kuroneko.fruitylauncher.ui

import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/*
 * The cut fruits from the design canvas, drawn in code on a 260 x 260 grid so they stay sharp at any
 * size and cost no image memory. Paths are parsed once and shared.
 */
private const val GRID = 260f

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()
private fun stroke(width: Float) = Stroke(width, cap = StrokeCap.Round)

private val SEED by lazy { path("M0 -7C4 -2 5 1 5 3A5 5 0 0 1 -5 3C-5 1 -4 -2 0 -7Z") }

private object PeachPaths {
    val leaf = path("M134 40C136 18 160 -2 198 4C192 32 162 46 134 40Z")
    val vein = path("M138 37C154 30 172 20 188 10")
    val body = path("M130 42C158 8 246 28 246 128C246 202 186 246 130 246C74 246 14 202 14 128C14 28 102 8 130 42Z")
    val pit = path("M130 86C164 100 172 130 168 152C164 180 144 194 130 202C116 194 96 180 92 152C88 130 96 100 130 86Z")
    val ridges = path("M130 100C122 130 122 160 130 188M112 116C104 136 106 156 114 172M148 116C156 136 154 156 146 172")
}

private object StrawberryPaths {
    val body = path("M130 52C172 26 246 44 240 114C235 176 176 236 130 254C84 236 25 176 20 114C14 44 88 26 130 52Z")
    val heart = path("M130 92C150 84 166 98 162 124C158 150 142 172 130 182C118 172 102 150 98 124C94 98 110 84 130 92Z")
    val leaves = path("M130 58C112 66 84 66 62 44C84 42 98 36 106 26C98 18 94 12 94 4C110 8 122 14 130 24C138 14 150 8 166 4C166 12 162 18 154 26C162 36 176 42 198 44C176 66 148 66 130 58Z")
    val veins = path("M130 50V28M118 46L94 44M142 46L166 44")
    val seeds = listOf(
        44f to 76f, 33f to 112f, 42f to 148f, 64f to 182f, 93f to 213f, 130f to 232f,
        167f to 213f, 196f to 182f, 218f to 148f, 227f to 112f, 216f to 76f,
    )
}

private class PipAt(val x: Float, val y: Float, val angle: Float)

private object PapayaPaths {
    val body = path("M130 4C166 4 170 58 190 100C216 154 204 254 130 254C56 254 44 154 70 100C90 58 94 4 130 4Z")
    val hollow = path("M130 78C148 88 158 118 172 148C188 190 168 232 130 232C92 232 72 190 88 148C102 118 112 88 130 78Z")
}

private object BlueberryPaths {
    val leaf = path("M150 42C156 16 188 2 224 12C214 40 182 54 150 42Z")
    val vein = path("M156 38C174 32 194 24 210 17")
    val crown = path("M90 64C82 50 82 38 90 29C100 32 108 37 113 44C117 33 123 26 130 21C137 26 143 33 147 44C152 37 160 32 170 29C178 38 178 50 170 64C148 74 112 74 90 64Z")
    val lobe = path("M0 -14C13 -26 17 -44 11 -57C6 -66 -6 -66 -11 -57C-17 -44 -13 -26 0 -14Z")
}

private val PIPS = listOf(
    PipAt(130f, 112f, 0f), PipAt(118f, 130f, -20f), PipAt(141f, 131f, 15f),
    PipAt(108f, 151f, 30f), PipAt(129f, 150f, -10f), PipAt(151f, 152f, 25f),
    PipAt(101f, 173f, -15f), PipAt(122f, 171f, 12f), PipAt(143f, 173f, -22f),
    PipAt(160f, 176f, 8f), PipAt(109f, 194f, 20f), PipAt(131f, 193f, -8f),
    PipAt(152f, 196f, 16f), PipAt(120f, 213f, -18f), PipAt(142f, 214f, 10f),
)

/** Short lines fanning out from a center, alternating long and short. */
private fun DrawScope.rays(
    cx: Float, cy: Float, inner: Float, outerX: Float, outerY: Float, count: Int, color: Color, width: Float,
) {
    for (i in 0 until count) {
        val a = 2 * PI.toFloat() * i / count
        val k = if (i % 2 == 1) 1f else 0.84f
        drawLine(
            color, Offset(cx + inner * 0.8f * cos(a), cy + inner * sin(a)),
            Offset(cx + outerX * k * cos(a), cy + outerY * k * sin(a)), width, StrokeCap.Round,
        )
    }
}

private fun DrawScope.seed(x: Float, y: Float, degrees: Float, size: Float, color: Color, outline: Stroke? = null) {
    translate(x, y) {
        rotate(degrees, Offset.Zero) {
            scale(size, Offset.Zero) {
                if (outline == null) drawPath(SEED, color) else drawPath(SEED, color, style = outline)
            }
        }
    }
}

private fun DrawScope.peach() {
    drawPath(PeachPaths.leaf, Color(0xFF587A2B))
    drawPath(PeachPaths.vein, Color(0xFF3E5A1B), style = stroke(3f))
    drawPath(PeachPaths.body, Color(0xFFE8503F))
    scale(0.9f, Offset(130f, 136f)) { drawPath(PeachPaths.body, Color(0xFFFFD479)) }
    rays(130f, 142f, 40f, 74f, 82f, 30, Color(0xFFF0674A), 5f)
    drawPath(PeachPaths.pit, Color(0xFF7A2A28))
    drawPath(PeachPaths.ridges, Color(0xFF4F1519), style = stroke(5f))
}

private fun DrawScope.strawberry() {
    drawPath(StrawberryPaths.body, Color(0xFFFF4C66))
    translate(0f, 4f) { scale(0.74f, Offset(130f, 132f)) { drawPath(StrawberryPaths.body, Color(0xFFFFA9B8)) } }
    rays(130f, 134f, 26f, 62f, 66f, 22, Color(0xFFFF7C92), 4f)
    drawPath(StrawberryPaths.heart, Color(0xFFFFF3F4))
    StrawberryPaths.seeds.forEach { (x, y) ->
        seed(x, y, atan2(y - 130f, x - 130f) * 180f / PI.toFloat() - 90f, 1.05f, Color(0xFFFFD84D))
    }
    drawPath(StrawberryPaths.leaves, Color(0xFF4FA03C))
    drawPath(StrawberryPaths.veins, Color(0xFF2F6E25), style = stroke(3.5f))
}

private fun DrawScope.papaya() = rotate(14f, Offset(130f, 130f)) {
    drawPath(PapayaPaths.body, Color(0xFFA9C23F))
    scale(0.9f, Offset(130f, 134f)) { drawPath(PapayaPaths.body, Color(0xFFFF9440)) }
    drawPath(PapayaPaths.hollow, Color(0xFFE4521B))
    PIPS.forEach { p ->
        rotate(p.angle, Offset(p.x, p.y)) {
            drawOval(Color(0xFF1C1512), Offset(p.x - 9f, p.y - 11f), Size(18f, 22f))
        }
        drawOval(Color(0xFF8A7467), Offset(p.x - 5.2f, p.y - 7f), Size(4.4f, 6f))
    }
}

/** Cut across: pale flesh with five seed pockets, under the little crown blueberries have. */
private fun DrawScope.blueberry() {
    val center = Offset(130f, 148f)
    drawPath(BlueberryPaths.leaf, Color(0xFF8DB59A))
    drawPath(BlueberryPaths.vein, Color(0xFF6A957A), style = stroke(3f))
    drawPath(BlueberryPaths.crown, Color(0xFF7488D2))
    drawPath(BlueberryPaths.crown, Color(0xFF7488D2), style = Stroke(9f, join = StrokeJoin.Round))
    drawCircle(Color(0xFF90A4E6), 104f, center)
    drawCircle(Color(0xFFC6D1F8), 93f, center)
    drawCircle(Color(0xFFF3F1FD), 84f, center)
    rays(center.x, center.y, 30f, 78f, 78f, 30, Color(0xFFD9DDF9), 4f)
    for (i in 0 until 5) rotate(72f * i, center) {
        translate(center.x, center.y) {
            drawPath(BlueberryPaths.lobe, Color(0xFFA9B5EE))
            seed(0f, -31f, 180f, 0.8f, Color(0xFF4B4C8C))
            seed(-5f, -49f, 160f, 0.8f, Color(0xFF4B4C8C))
            seed(6f, -48f, 200f, 0.8f, Color(0xFF4B4C8C))
        }
    }
    drawCircle(Color(0xFFD9DDF9), 10f, center)
}

/** The cut fruit for theme [key]. Purely decorative, so screen readers skip it. */
@Composable
fun FruitArt(key: String, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawFruit(key, size.minDimension) }
}

/** Draws the cut fruit for theme [key] into a square of [side] px at the top left. */
fun DrawScope.drawFruit(key: String, side: Float) {
    scale(side / GRID, Offset.Zero) {
        when (key) {
            Strawberry.key -> strawberry()
            Papaya.key -> papaya()
            Blueberry.key -> blueberry()
            else -> peach()
        }
    }
}

/** One seed per minute in a row; the first [total] - [left] are eaten (outlines only). */
@Composable
fun SeedRow(total: Int, left: Int, modifier: Modifier = Modifier) {
    val full = Accent
    val empty = Dim
    Canvas(modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = "$left of $total seeds left" }) {
        val step = size.width / total
        val s = minOf(step / 12.5f, size.height / 15f)
        for (i in 0 until total) {
            val gone = i < total - left
            seed(step * (i + 0.5f), size.height * 0.56f, 0f, s, if (gone) empty else full, if (gone) Stroke(1.2f) else null)
        }
    }
}

/** The same seeds as a ring around the fruit, emptying clockwise from the top. */
@Composable
fun SeedRing(total: Int, left: Int, modifier: Modifier = Modifier) {
    val full = Accent
    val empty = Dim
    Canvas(modifier.semantics { contentDescription = "$left of $total seeds left" }) {
        val u = size.minDimension / 340f
        val c = size.minDimension / 2
        val s = u * if (total > 30) 1.05f else 1.5f
        for (i in 0 until total) {
            val a = 2 * PI.toFloat() * i / total - PI.toFloat() / 2
            val gone = i < total - left
            seed(
                c + 152f * u * cos(a), c + 152f * u * sin(a), a * 180f / PI.toFloat() + 90f, s,
                if (gone) empty else full, if (gone) Stroke(1.2f) else null,
            )
        }
    }
}

/** A single seed lying on its side: the handle on the song progress line. */
fun DrawScope.progressSeed(x: Float, y: Float, color: Color) = seed(x, y, 90f, 0.95f * density, color)
