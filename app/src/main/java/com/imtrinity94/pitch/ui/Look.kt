package com.imtrinity94.pitch.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.R
import com.imtrinity94.pitch.data.Letters

val Metropolis = FontFamily(
    Font(R.font.metropolis_300, FontWeight.Light), Font(R.font.metropolis_400, FontWeight.Normal), Font(R.font.metropolis_500, FontWeight.Medium),
    Font(R.font.metropolis_600, FontWeight.SemiBold), Font(R.font.metropolis_700, FontWeight.Bold), Font(R.font.metropolis_800, FontWeight.ExtraBold),
    Font(R.font.metropolis_400_italic, FontWeight.Normal, FontStyle.Italic), Font(R.font.metropolis_500_italic, FontWeight.Medium, FontStyle.Italic),
)

/**
 * One set of letters. [head] is for titles, the date and headlines, and [text] for everything else. The sizes even out
 * typefaces that run large or small, so no line grows out of its place.
 */
class Type(val text: FontFamily, val head: FontFamily = text, val textSize: Float = 1f, val headSize: Float = 1f)

@OptIn(ExperimentalTextApi::class)
private fun weights(id: Int, vararg all: Int) = all.map { Font(id, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) }
private fun family(id: Int, vararg all: Int) = FontFamily(weights(id, *all))

/** A family whose letters are drawn for a text size: [size] is that size, and each weight asked for gets the one that looks right beside it. */
@OptIn(ExperimentalTextApi::class)
private fun drawnFor(id: Int, size: Float, vararg all: Pair<Int, Int>) =
    FontFamily(all.map { (asked, own) -> Font(id, FontWeight(asked), variationSettings = FontVariation.Settings(FontVariation.weight(own), FontVariation.Setting("opsz", size))) })

private val types = HashMap<Letters, Type>()
val Letters.type: Type get() = types.getOrPut(this) {
    when (this) {
        Letters.PITCH -> Type(Metropolis)
        Letters.ENGINEER -> Type(family(R.font.text_plex, 300, 400, 500, 600, 700))
        Letters.CLEAN -> Type(family(R.font.text_outfit, 300, 400, 500, 600, 700, 800))
        Letters.EDITORIAL -> Type(
            drawnFor(R.font.text_newsreader, 16f, 300 to 400, 400 to 400, 500 to 500, 600 to 600, 700 to 700),
            drawnFor(R.font.text_newsreader, 40f, 300 to 300, 500 to 500, 700 to 600, 800 to 700), 1.08f, 1.1f,
        )
        Letters.NOVEL -> Type(
            drawnFor(R.font.text_fraunces, 14f, 300 to 350, 400 to 400, 500 to 500, 600 to 600, 700 to 700),
            drawnFor(R.font.text_fraunces, 60f, 300 to 300, 500 to 500, 700 to 600, 800 to 700), 0.96f, 0.98f,
        )
        Letters.FASHION -> Type(
            drawnFor(R.font.text_bodoni, 9f, 300 to 450, 400 to 500, 500 to 600, 600 to 700, 700 to 800),
            drawnFor(R.font.text_bodoni, 28f, 300 to 400, 500 to 500, 700 to 700, 800 to 800), 0.98f, 1.02f,
        )
        Letters.ROUND -> Type(family(R.font.text_fredoka, 300, 400, 500, 600, 700), textSize = 1.02f, headSize = 1.02f)
        Letters.POSTER -> Type(family(R.font.text_archivo, 300, 400, 500, 600, 700, 800), textSize = 1.06f, headSize = 1.14f)
        Letters.WIDE -> Type(family(R.font.text_wide, 300, 400, 500, 600, 700, 800), textSize = 0.86f, headSize = 0.86f)
        Letters.TERMINAL -> Type(family(R.font.text_jetbrains, 300, 400, 500, 600, 700, 800), textSize = 0.86f, headSize = 0.86f)
    }
}

val LocalType = staticCompositionLocalOf { Type(Metropolis) }

private operator fun TextUnit.times(by: Float) = if (isUnspecified) this else (value * by).sp

/** The page, its ink, one softer ink and one hairline. */
class Look(val black: Boolean, val page: Color, val ink: Color, val sub: Color, val line: Color) {
    /** Pitch's own: pure black or pure white. */
    constructor(black: Boolean) : this(
        black, if (black) Color.Black else Color.White, if (black) Color.White else Color.Black,
        if (black) Color(0xFF9A9A9A) else Color(0xFF5C5C5C), if (black) Color(0xFF333333) else Color(0xFFD0D0D0),
    )
}

val LocalLook = staticCompositionLocalOf { Look(true) }

/** Every word in Pitch. Titles are printed in the head letters: the heaviest weight is always a title, others say so with [head]. */
@Composable
fun Say(
    text: String, size: TextUnit, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Normal, color: Color = LocalLook.current.ink,
    italic: Boolean = false, lines: Int = 1, line: TextUnit = TextUnit.Unspecified, style: TextStyle = TextStyle.Default,
    head: Boolean = weight == FontWeight.ExtraBold,
) {
    val type = LocalType.current
    val by = if (head) type.headSize else type.textSize
    BasicText(
        text, modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
        // A typeface without heavy letters keeps its own shape instead of being smeared bold. Slanting is fine.
        style = style.merge(TextStyle(color = color, fontSize = size * by, fontWeight = weight, fontFamily = if (head) type.head else type.text, fontSynthesis = FontSynthesis.Style, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, lineHeight = line)),
    )
}

/** A word that does something, with a full-size touch area. */
@Composable
fun Tap(text: String, modifier: Modifier = Modifier, color: Color = LocalLook.current.ink, size: TextUnit = 17.sp, onClick: () -> Unit) =
    Box(modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick), Alignment.CenterStart) { Say(text, size, weight = FontWeight.Medium, color = color) }

@Composable
fun Field(text: String, change: (String) -> Unit, hint: String, modifier: Modifier, action: ImeAction, sentence: Boolean = false, go: () -> Unit) {
    val look = LocalLook.current
    val type = LocalType.current
    BasicTextField(
        text, change, modifier.semantics { contentDescription = hint }, singleLine = true, cursorBrush = SolidColor(look.ink),
        textStyle = TextStyle(color = look.ink, fontSize = 25.sp * type.textSize, fontFamily = type.text, fontWeight = FontWeight.Medium),
        keyboardOptions = KeyboardOptions(capitalization = if (sentence) KeyboardCapitalization.Sentences else KeyboardCapitalization.None, autoCorrectEnabled = sentence, imeAction = action),
        keyboardActions = KeyboardActions(onAny = { go() }),
        decorationBox = { inner -> Box(Modifier.heightIn(min = 54.dp), Alignment.CenterStart) { if (text.isEmpty()) Say(hint, 25.sp, color = look.sub); inner() } },
    )
}
