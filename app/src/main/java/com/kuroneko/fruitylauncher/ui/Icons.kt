package com.kuroneko.fruitylauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** KN's own small line icons, on a 24 x 24 grid. */
class Glyph(d: String, val filled: Boolean = false) {
    val path: Path by lazy { PathParser().parsePathString(d).toPath() }
}

object Glyphs {
    val Left = Glyph("M15 5L8 12L15 19")
    val Right = Glyph("M9 5L16 12L9 19")
    val Search = Glyph("M18 11A7 7 0 1 1 4 11A7 7 0 1 1 18 11ZM16.5 16.5L21 21")
    val Mic = Glyph("M12 3A3 3 0 0 1 15 6V11A3 3 0 0 1 9 11V6A3 3 0 0 1 12 3ZM5 11A7 7 0 0 0 19 11M12 18V21")
    val Lens = Glyph(
        "M4 9V6A2 2 0 0 1 6 4H9M15 4H18A2 2 0 0 1 20 6V9M20 15V18A2 2 0 0 1 18 20H15" +
            "M9 20H6A2 2 0 0 1 4 18V15M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12Z",
    )
    val Play = Glyph("M8 5.5V18.5L18.5 12Z", filled = true)
    val Pause = Glyph("M7 5H10.5V19H7ZM13.5 5H17V19H13.5Z", filled = true)
    val Previous = Glyph("M19 5.5V18.5L9 12ZM7 5.5H4.5V18.5H7Z", filled = true)
    val Next = Glyph("M5 5.5V18.5L15 12ZM17 5.5H19.5V18.5H17Z", filled = true)
    val Check = Glyph("M5 13L10 18L19 6")
    val Handle = Glyph("M4 8H20M4 16H20")
    val Close = Glyph("M6 6L18 18M18 6L6 18")
    val Plus = Glyph("M12 5V19M5 12H19")
}

@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp = 22.dp, weight: Float = 2f, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension / 24f, Offset.Zero) {
            drawPath(
                glyph.path, color,
                style = if (glyph.filled) Fill else Stroke(weight, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/** Icon button with a full 48 dp touch area. [filled] puts it on a fruit-shaped tile. */
@Composable
fun GlyphButton(
    glyph: Glyph, description: String, size: Dp = 22.dp, filled: Boolean = false, onClick: () -> Unit,
) {
    val shape = LocalFruit.current.shape
    Box(
        Modifier.size(48.dp).clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(44.dp).then(if (filled) Modifier.background(Ink, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(glyph, if (filled) Ground else Ink, size) }
    }
}
