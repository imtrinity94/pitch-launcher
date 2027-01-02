package com.imtrinity94.pitch.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.core.Year
import com.imtrinity94.pitch.data.YearLook
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val YEAR_SIZE = 158.dp

@Composable
fun YearPicture(kind: YearLook, now: Long, modifier: Modifier = Modifier) {
    val today = remember(now) { GregorianCalendar().apply { timeInMillis = now } }
    val day = today.get(Calendar.DAY_OF_YEAR)
    val minute = today.get(Calendar.HOUR_OF_DAY) * 60 + today.get(Calendar.MINUTE)
    val year = remember(day, today.get(Calendar.YEAR), minute) { Year(day, today.isLeapYear(today.get(Calendar.YEAR)), minute) }
    if (kind == YearLook.GAUGE) Gauge(year, modifier) else Months(year, modifier)
}

/** The year as a clock face: twelve months from the top, each filled as it passes, and the days that are left in the middle. */
@Composable
private fun Months(year: Year, modifier: Modifier) {
    val look = LocalLook.current
    val type = LocalType.current
    val names = remember(Locale.getDefault()) { val f = SimpleDateFormat("LLLLL", Locale.getDefault()); (0..11).map { f.format(GregorianCalendar(2027, it, 1).time) } }
    val measure = rememberTextMeasurer()
    // The letters fit the ring, so they do not grow with the phone's text size.
    val small = with(LocalDensity.current) { 9.5.dp.toSp() }
    val words = "${year.left} ${if (year.left == 1) "day" else "days"} left"
    Box(modifier.size(YEAR_SIZE).clearAndSetSemantics { contentDescription = "Day ${year.day} of ${year.days}, $words" }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = 60.dp.toPx(); val wide = Stroke(10.5.dp.toPx()); val gap = 0.0075f
            val at = Offset(center.x - r, center.y - r); val box = Size(r * 2, r * 2)
            fun arc(from: Float, to: Float, alpha: Float) = drawArc(look.ink, from * 360 - 90, (to - from) * 360, false, at, box, alpha, wide)
            year.months.forEachIndexed { i, m ->
                val from = m.from + gap; val to = m.to - gap
                arc(from, to, 0.22f)
                // The first day of a month shows too, although the gap is about as wide.
                if (m.over > m.from) arc(from, m.over.coerceIn(minOf(from + 0.004f, to), to), 1f)
                val turn = (m.from + m.to) * PI.toFloat()
                val t = measure.measure(names[i], TextStyle(fontSize = small, fontFamily = type.text, fontWeight = if (m.now) FontWeight.Bold else FontWeight.Medium))
                val far = 73.5.dp.toPx()
                drawText(t, look.ink, Offset(center.x + far * sin(turn) - t.size.width / 2f, center.y - far * cos(turn) - t.size.height / 2f), if (m.now) 1f else 0.62f)
            }
        }
        val k = LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Say("${year.left}", (34 / k).sp, weight = FontWeight.ExtraBold)
            Say(if (year.left == 1) "day left" else "days left", (12.5f / k).sp, weight = FontWeight.Medium, color = look.sub)
        }
    }
}

/** This week's line, the one colour in the gauge. */
private val ThisWeek = Color(0xFFFF8F5C)

/** The year as a gauge, open at the bottom: one line for each week from January to December, and how much is gone in the middle. */
@Composable
private fun Gauge(year: Year, modifier: Modifier) {
    val look = LocalLook.current
    val type = LocalType.current
    val ends = remember(Locale.getDefault()) { val f = SimpleDateFormat("LLL", Locale.getDefault()); listOf(0, 11).map { f.format(GregorianCalendar(2027, it, 1).time) } }
    val measure = rememberTextMeasurer()
    val small = with(LocalDensity.current) { 11.dp.toSp() }
    val whole = "${year.gone / 100}"
    val part = "${DecimalFormatSymbols.getInstance().decimalSeparator}${"%02d".format(Locale.ROOT, year.gone % 100)}"
    Box(modifier.offset(x = (-3).dp).size(GAUGE_SIZE).clearAndSetSemantics { contentDescription = "$whole$part% of the year gone, ${year.left} ${if (year.left == 1) "day" else "days"} left" }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = 80.dp.toPx(); val last = 52
            for (i in 0..last) {
                val turn = (-135 + 270f * i / last) * PI.toFloat() / 180
                val now = i == year.week
                fun at(far: Float) = Offset(center.x + far * sin(turn), center.y - far * cos(turn))
                drawLine(if (now) ThisWeek else look.ink, at(r - (if (now) 21 else 12).dp.toPx()), at(r + (if (now) 2 else 0).dp.toPx()), (if (now) 4.6f else 2.7f).dp.toPx(), StrokeCap.Round, alpha = if (i <= year.week) 1f else 0.26f)
            }
            ends.forEachIndexed { i, name ->
                val t = measure.measure(name, TextStyle(fontSize = small, fontFamily = type.text, fontWeight = FontWeight.Medium))
                drawText(t, look.ink, Offset(center.x + (if (i == 0) -50 else 50).dp.toPx() - t.size.width / 2f, center.y + 61.dp.toPx()), 0.7f)
            }
        }
        val k = LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // The part that moves through the day is smaller. Wide fonts shrink a little, to stay inside the lines.
            val big = 35 / k; val less = 21 / k
            fun wide(s: String, size: Float): Int = measure.measure(s, TextStyle(fontSize = size.sp * type.headSize, fontFamily = type.head, fontWeight = FontWeight.ExtraBold)).size.width
            val room = with(LocalDensity.current) { 102.dp.toPx() }
            val fit = (room / (wide(whole, big) + wide("$part%", less))).coerceAtMost(1f)
            Row {
                Say(whole, (big * fit).sp, Modifier.alignByBaseline(), weight = FontWeight.ExtraBold)
                Say("$part%", (less * fit).sp, Modifier.alignByBaseline(), weight = FontWeight.ExtraBold)
            }
            Say("of the year gone", (11.5f / k).sp, weight = FontWeight.Medium, color = look.sub)
        }
    }
}

private val GAUGE_SIZE = 166.dp
