package com.imtrinity94.pitch.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.R
import com.imtrinity94.pitch.data.ClockFace

val Metropolis = FontFamily(
    Font(R.font.metropolis_300, FontWeight.Light), Font(R.font.metropolis_400, FontWeight.Normal), Font(R.font.metropolis_500, FontWeight.Medium),
    Font(R.font.metropolis_600, FontWeight.SemiBold), Font(R.font.metropolis_700, FontWeight.Bold), Font(R.font.metropolis_800, FontWeight.ExtraBold),
    Font(R.font.metropolis_400_italic, FontWeight.Normal, FontStyle.Italic), Font(R.font.metropolis_500_italic, FontWeight.Medium, FontStyle.Italic),
)
private val Plex = FontFamily(Font(R.font.plex_condensed_700, FontWeight.Bold))

/** The page, its ink, one softer ink and one hairline. */
class Look(val black: Boolean, val page: Color, val ink: Color, val sub: Color, val line: Color) {
    /** Pitch's own: pure black or pure white. */
    constructor(black: Boolean) : this(
        black, if (black) Color.Black else Color.White, if (black) Color.White else Color.Black,
        if (black) Color(0xFF9A9A9A) else Color(0xFF5C5C5C), if (black) Color(0xFF333333) else Color(0xFFD0D0D0),
    )
}

/** The typeface and text size of a page. Only the feed changes them, to match The Hinge Times. */
val LocalType = staticCompositionLocalOf<FontFamily> { Metropolis }
val LocalSize = staticCompositionLocalOf { 1f }

val LocalLook = staticCompositionLocalOf { Look(true) }

@Composable
fun Say(
    text: String, size: TextUnit, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Normal, color: Color = LocalLook.current.ink,
    italic: Boolean = false, lines: Int = 1, line: TextUnit = TextUnit.Unspecified, style: TextStyle = TextStyle.Default,
) = BasicText(
    text, modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = style.merge(TextStyle(color = color, fontSize = size * LocalSize.current, fontWeight = weight, fontFamily = LocalType.current, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, lineHeight = if (line.isSp) line * LocalSize.current else line)),
)

/** A word that does something, with a full-size touch area. */
@Composable
fun Tap(text: String, modifier: Modifier = Modifier, color: Color = LocalLook.current.ink, size: TextUnit = 17.sp, onClick: () -> Unit) =
    Box(modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick), Alignment.CenterStart) { Say(text, size, weight = FontWeight.Medium, color = color) }

@Composable
fun Field(text: String, change: (String) -> Unit, hint: String, modifier: Modifier, action: ImeAction, sentence: Boolean = false, go: () -> Unit) {
    val look = LocalLook.current
    BasicTextField(
        text, change, modifier.semantics { contentDescription = hint }, singleLine = true, cursorBrush = SolidColor(look.ink),
        textStyle = TextStyle(color = look.ink, fontSize = 25.sp, fontFamily = Metropolis, fontWeight = FontWeight.Medium),
        keyboardOptions = KeyboardOptions(capitalization = if (sentence) KeyboardCapitalization.Sentences else KeyboardCapitalization.None, autoCorrectEnabled = sentence, imeAction = action),
        keyboardActions = KeyboardActions(onAny = { go() }),
        decorationBox = { inner -> Box(Modifier.heightIn(min = 54.dp), Alignment.CenterStart) { if (text.isEmpty()) Say(hint, 25.sp, color = look.sub); inner() } },
    )
}

/** The time, as large as the width allows. Drawn by its digits' own height, so no blank space sits above or below. */
@Composable
fun BigClock(time: String, face: ClockFace, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = time }) {
        val room = constraints.maxWidth
        val plex = face == ClockFace.PLEX
        val drawn = remember(time, face, room, look, density) {
            fun at(px: Float) = measurer.measure(
                time, softWrap = false, maxLines = 1,
                style = TextStyle(color = look.ink, fontFamily = if (plex) Plex else Metropolis, fontWeight = if (plex) FontWeight.Bold else FontWeight.ExtraBold, fontSize = with(density) { px.toSp() }, letterSpacing = if (plex) (-0.02).em else (-0.055).em),
            )
            val most = with(density) { (if (plex) 146.dp else 128.dp).toPx() }
            val probe = at(100f)
            val px = minOf(most, 100f * room / probe.size.width * 0.985f)
            at(px) to px * 0.7f
        }
        val (layout, high) = drawn
        val height: Dp = with(density) { high.toDp() }
        Canvas(Modifier.fillMaxWidth().height(height + 4.dp)) { drawText(layout, topLeft = Offset(-high * 0.03f, high + 2.dp.toPx() - layout.firstBaseline)) }
    }
}
