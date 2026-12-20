package com.kuroneko.fruitylauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuroneko.fruitylauncher.R

/** A font choice: [head] is the weight for headings, [clock] for the big clock on home. */
class FruitFont(val family: FontFamily, val head: FontWeight, val clock: FontWeight)

/** The font files hold every weight; this picks the ones KN uses. */
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, vararg weights: Int) = FontFamily(
    weights.map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

private val Chunky = FruitFont(
    variable(R.font.gabarito, 400, 500, 600, 700, 800), FontWeight(800), FontWeight(800),
)
private val Soft = FruitFont(variable(R.font.fredoka, 400, 500, 600, 700), FontWeight(600), FontWeight(600))
private val Airy = FruitFont(
    variable(R.font.outfit, 200, 300, 400, 500, 600, 700), FontWeight(300), FontWeight(200),
)

/** [name] is one of FONTS. */
fun fruitFont(name: String): FruitFont = when (name) {
    "soft" -> Soft
    "light" -> Airy
    else -> Chunky
}

val LocalFruitFont = staticCompositionLocalOf { Chunky }
val HeadWeight: FontWeight @Composable get() = LocalFruitFont.current.head

private fun textScale(size: String) = when (size) {
    "small" -> 0.9f
    "large" -> 1.15f
    else -> 1f
}

private fun Typography.withFamily(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f),
    bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)

/** KN Fruity theme. [fruit] is one of FRUITS, [font] one of FONTS, [size] one of TEXT_SIZES. */
@Composable
fun FruityTheme(
    fruit: String = "peachy", font: String = "chunky", size: String = "normal", content: @Composable () -> Unit,
) {
    val f = fruitOf(fruit)
    val type = fruitFont(font)
    val typography = remember(type) { Typography().withFamily(type.family) }
    // Every role KN uses is set here, so the dark scheme is only a starting point.
    val scheme = remember(f) {
        darkColorScheme(
            primary = f.ink, onPrimary = f.ground, secondary = f.ink, onSecondary = f.ground,
            background = f.ground, onBackground = f.ink, surface = f.ground, onSurface = f.ink,
            surfaceVariant = f.card, onSurfaceVariant = f.dim,
            surfaceContainer = f.card, surfaceContainerHigh = f.card, surfaceContainerHighest = f.card,
            outline = f.dim, outlineVariant = f.dim,
        )
    }
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(d.density, d.fontScale * textScale(size)),
        LocalFruit provides f,
        LocalFruitFont provides type,
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography) {
            ProvideTextStyle(
                TextStyle(color = f.ink, fontFamily = type.family, fontWeight = FontWeight.Medium, letterSpacing = 0.sp), content,
            )
        }
    }
}

/** Small caption above a widget or a group of settings. */
@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
}

/** Rounded button. [selected] (the default) is filled with ink; otherwise it sits on the card color. */
@Composable
fun Pill(text: String, selected: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(50))
            .background(if (selected) Ink else Panel)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Ground else Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Soft rounded card that most home widgets sit on. */
@Composable
fun FruitCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Panel)
            .padding(horizontal = if (LocalSmall.current) 16.dp else 18.dp, vertical = if (LocalSmall.current) 10.dp else 14.dp),
        content = content,
    )
}

/** One choice out of a few, side by side. [item] draws a single option. */
@Composable
fun Segments(
    options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier,
    item: @Composable (String) -> Unit = {
        Text(it, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
    },
) {
    val round = RoundedCornerShape(24.dp)
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(round).background(Panel)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 46.dp).clip(round)
                    .background(if (on) Ink else Panel)
                    .clickable { onSelect(o) }
                    .semantics { this.selected = on; role = Role.RadioButton }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                ProvideTextStyle(TextStyle(color = if (on) Ground else Ink)) { item(o) }
            }
        }
    }
}

/** Title row for the full-screen pages. */
@Composable
fun PageHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Ink, fontSize = 34.sp, fontWeight = HeadWeight, letterSpacing = (-0.5).sp)
        Spacer(Modifier.weight(1f))
        BackText(onBack)
    }
}

@Composable
fun BackText(onBack: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onBack).padding(start = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text("back", color = Dim, fontSize = 16.sp) }
}

/** Full-width main action at the bottom of a page. */
@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp)).background(Ink)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Ground, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
}
