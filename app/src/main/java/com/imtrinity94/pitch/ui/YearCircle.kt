package com.imtrinity94.pitch.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val YEAR_SIZE = 158.dp

/** The year as a clock face: twelve months from the top, each filled as it passes, and the days that are left in the middle. */
@Composable
fun YearCircle(now: Long, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val type = LocalType.current
    val today = remember(now) { GregorianCalendar().apply { timeInMillis = now } }
    val day = today.get(Calendar.DAY_OF_YEAR)
    val year = remember(day, today.get(Calendar.YEAR)) { Year(day, today.isLeapYear(today.get(Calendar.YEAR))) }
    val names = remember(Locale.getDefault()) { val f = SimpleDateFormat("LLLLL", Locale.getDefault()); (0..11).map { f.format(GregorianCalendar(2027, it, 1).time) } }
    val measure = rememberTextMeasurer()
    // The letters fit the ring, so they do not grow with the phone's text size.
    val small = with(LocalDensity.current) { 9.5.dp.toSp() }
    val words = "${year.left} ${if (year.left == 1) "day" else "days"} left"
    Box(modifier.size(YEAR_SIZE).clearAndSetSemantics { contentDescription = "Day $day of ${year.days}, $words" }, Alignment.Center) {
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
