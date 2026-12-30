package com.imtrinity94.pitch.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.imtrinity94.pitch.R
import com.imtrinity94.pitch.core.Spoken
import com.imtrinity94.pitch.core.Tone
import com.imtrinity94.pitch.data.ClockFace
import com.imtrinity94.pitch.data.ClockFill
import com.imtrinity94.pitch.data.ClockLay
import com.imtrinity94.pitch.data.ClockSize
import com.imtrinity94.pitch.data.ClockStyle

private val ClockFace.font: Int get() = when (this) {
    ClockFace.METROPOLIS -> R.font.metropolis_800
    ClockFace.PLEX -> R.font.plex_condensed_700
    ClockFace.ANTON -> R.font.clock_anton
    ClockFace.LEAGUE -> R.font.clock_league
    ClockFace.SOFIA -> R.font.clock_sofia
    ClockFace.UNBOUNDED -> R.font.clock_unbounded
    ClockFace.FREDOKA -> R.font.clock_fredoka
    ClockFace.FRAUNCES -> R.font.clock_fraunces
    ClockFace.BODONI -> R.font.clock_bodoni
    ClockFace.INSTRUMENT -> R.font.clock_instrument
    ClockFace.OUTFIT -> R.font.clock_outfit
    ClockFace.BARLOW -> R.font.clock_barlow
    ClockFace.DOTO -> R.font.clock_doto
    ClockFace.PLEX_SANS -> R.font.clock_plex_sans
    ClockFace.OUTFIT_BOLD -> R.font.clock_outfit_bold
    ClockFace.NEWSREADER -> R.font.clock_newsreader
    ClockFace.ARCHIVO -> R.font.clock_archivo
    ClockFace.WIDE -> R.font.clock_wide
    ClockFace.JETBRAINS -> R.font.clock_jetbrains
}

/** Space between letters, as a part of the text size. */
private val ClockFace.gap: Float get() = when (this) {
    ClockFace.METROPOLIS -> -0.055f
    ClockFace.PLEX, ClockFace.UNBOUNDED, ClockFace.INSTRUMENT, ClockFace.ARCHIVO, ClockFace.BODONI -> -0.02f
    ClockFace.OUTFIT, ClockFace.OUTFIT_BOLD, ClockFace.FREDOKA, ClockFace.FRAUNCES, ClockFace.NEWSREADER -> -0.03f
    ClockFace.PLEX_SANS, ClockFace.WIDE -> -0.045f
    ClockFace.JETBRAINS -> -0.07f
    else -> 0f
}

/** A typeface with the measures the clock needs, all at a text size of 1000. */
private class Cut(type: Typeface?, gap: Float) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = type; textSize = 1000f; letterSpacing = gap; fontFeatureSettings = "'liga' 0, 'clig' 0" }
    fun path(s: String) = Path().also { paint.getTextPath(s, 0, s.length, 0f, 0f, it) }
    fun wide(s: String) = paint.measureText(s)
    fun box(s: String) = RectF().also { path(s).computeBounds(it, true) }
    val digit = box("0").height()
    val widest = ('0'..'9').maxOf { wide("$it") }
    val colon = wide(":")
    val capital = box("H").height()
    val above = -box("Tdfhk").top
    val below = box("gy").bottom
    /** The longest time in words, so the clock keeps its size all day. */
    val longest by lazy { maxOf((0..11).maxOf { wide(Spoken.hour(it)) }, (0..59).maxOf { wide(Spoken.minute(it)) }) }
}
private val cuts = HashMap<ClockFace, Cut>()
private fun cut(c: Context, f: ClockFace) = cuts.getOrPut(f) { Cut(runCatching { ResourcesCompat.getFont(c, f.font) }.getOrNull(), f.gap) }

private class Drawn(val hour: Path, val minute: Path, val high: Float)

/** Hours and minutes as shapes, starting exactly at the left and top edge. [room] and [most] are in pixels. */
private fun shape(k: Cut, lay: ClockLay, hour: Int, minute: Int, is24: Boolean, room: Float, most: Float): Drawn {
    val h = if (is24) "%02d".format(java.util.Locale.ROOT, hour) else "${(hour + 11) % 12 + 1}"
    val min = "%02d".format(java.util.Locale.ROOT, minute)
    fun Path.flush(y: Float) = apply { val b = RectF(); computeBounds(b, true); offset(-b.left, y) }
    val first: Path; val second: Path; val scale: Float; val high: Float
    when (lay) {
        ClockLay.LINE -> {
            scale = minOf(most / k.digit, room / (k.widest * (h.length + 2) + k.colon))
            val left = RectF().also { k.path("$h:").computeBounds(it, true) }.left
            first = k.path("$h:").apply { offset(-left, k.digit) }
            second = k.path(min).apply { offset(k.wide("$h:") - left, k.digit) }
            high = k.digit
        }
        ClockLay.STACK -> {
            scale = minOf(most / k.digit, room / (k.widest * 2))
            first = k.path(h).flush(k.digit); second = k.path(min).flush(k.digit * 2.13f)
            high = k.digit * 2.13f
        }
        ClockLay.WORDS -> {
            scale = minOf(most * 0.62f / k.capital, room / k.longest)
            val step = (k.above + k.below) * 0.97f
            first = k.path(Spoken.hour(hour)).flush(k.above); second = k.path(Spoken.minute(minute)).flush(k.above + step)
            high = k.above + step + k.below
        }
    }
    val m = Matrix().apply { setScale(scale, scale) }
    first.transform(m); second.transform(m)
    return Drawn(first, second, high * scale)
}

/** The large clock. Its size depends on the style and the width, never on which digits show. */
@Composable
fun BigClock(hour: Int, minute: Int, is24: Boolean, style: ClockStyle, modifier: Modifier = Modifier, most: Dp? = null) {
    val look = LocalLook.current
    val c = LocalContext.current
    val density = LocalDensity.current
    val said = "${if (is24) hour else (hour + 11) % 12 + 1}:${"%02d".format(java.util.Locale.ROOT, minute)}"
    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = said }) {
        val room = constraints.maxWidth.toFloat()
        val drawn = remember(hour, minute, is24, style, room, most, density) {
            val (part, tall) = when (style.size) { ClockSize.SMALL -> 0.68f to 62.dp; ClockSize.MEDIUM -> 0.94f to 92.dp; ClockSize.LARGE -> 1f to 134.dp }
            shape(cut(c, style.face), style.lay, hour, minute, is24, room * if (most == null) part else 1f, with(density) { (most ?: tall).toPx() })
        }
        val tint = style.tint.rgb?.let { Color(0xFF000000.toInt() or Tone.readable(it, look.black)) }
        val line = Stroke(with(density) { (if (most == null) 2.dp else 1.2.dp).toPx() }, join = StrokeJoin.Round)
        val a: DrawStyle = if (style.fill == ClockFill.OUTLINE) line else Fill
        val b: DrawStyle = if (style.fill == ClockFill.OUTLINE || style.fill == ClockFill.HALF) line else Fill
        val two = style.fill == ClockFill.TWO
        val inkA = if (two) look.ink else tint ?: look.ink
        val inkB = if (two) tint ?: look.sub else tint ?: look.ink
        val one = remember(drawn) { drawn.hour.asComposePath() }; val other = remember(drawn) { drawn.minute.asComposePath() }
        Canvas(Modifier.fillMaxWidth().height(with(density) { drawn.high.toDp() } + 4.dp)) {
            translate(1.dp.toPx(), 2.dp.toPx()) { drawPath(one, inkA, style = a); drawPath(other, inkB, style = b) }
        }
    }
}
