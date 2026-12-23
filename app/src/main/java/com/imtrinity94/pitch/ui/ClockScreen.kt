package com.imtrinity94.pitch.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.Screen
import com.imtrinity94.pitch.core.Tone
import com.imtrinity94.pitch.data.ClockFace
import com.imtrinity94.pitch.data.ClockFill
import com.imtrinity94.pitch.data.ClockLay
import com.imtrinity94.pitch.data.ClockSize
import com.imtrinity94.pitch.data.ClockTint
import java.util.Calendar

private fun PitchModel.time(): Pair<Int, Int> = Calendar.getInstance().apply { timeInMillis = now }.let { it.get(Calendar.HOUR_OF_DAY) to it.get(Calendar.MINUTE) }

/** The clock as it is set, at the time now. */
@Composable
fun HomeClock(m: PitchModel, modifier: Modifier = Modifier) {
    val (h, min) = m.time()
    BigClock(h, min, DateFormat.is24HourFormat(LocalContext.current), m.clock, modifier)
}

/** Every choice shows at once in the clock at the top. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockScreen(m: PitchModel, wide: Boolean) {
    val look = LocalLook.current
    val s = m.clock
    val (h, min) = m.time()
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Say("Clock", 30.sp, weight = FontWeight.ExtraBold); Tap("Done") { m.screen = Screen.HOME } }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        Box(Modifier.fillMaxWidth(if (wide) 0.5f else 1f).heightIn(max = 310.dp).clipToBounds().padding(vertical = 18.dp)) { HomeClock(m) }
        Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Words("Layout", ClockLay.entries, s.lay, { it.label }) { m.choose(s.copy(lay = it)) }
            Words("Style", ClockFill.entries, s.fill, { it.label }) { m.choose(s.copy(fill = it)) }
            Words("Size", ClockSize.entries, s.size, { it.label }) { m.choose(s.copy(size = it)) }
            Say(if (s.fill == ClockFill.TWO) "Colour of the minutes" else "Colour", 14.sp, Modifier.padding(top = 18.dp, bottom = 4.dp), color = look.sub)
            Row(Modifier.fillMaxWidth(if (wide) 0.6f else 1f)) {
                ClockTint.entries.forEach { t ->
                    val c = t.rgb?.let { Color(0xFF000000.toInt() or Tone.readable(it, look.black)) } ?: look.ink
                    Box(Modifier.weight(1f).height(48.dp).clickable(role = Role.RadioButton) { m.choose(s.copy(tint = t)) }.semantics { contentDescription = t.label }, Alignment.CenterStart) {
                        Box(Modifier.size(36.dp).border(2.dp, if (t == s.tint) look.ink else Color.Transparent, CircleShape), Alignment.Center) { Box(Modifier.size(26.dp).background(c, CircleShape)) }
                    }
                }
            }
            Say("Font", 14.sp, Modifier.padding(top = 18.dp, bottom = 10.dp), color = look.sub)
            ClockFace.entries.chunked(if (wide) 4 else 2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    row.forEach { f ->
                        val on = f == s.face
                        Column(Modifier.weight(1f).border(if (on) 2.dp else 1.dp, if (on) look.ink else look.line).clickable(role = Role.RadioButton) { m.choose(s.copy(face = f)) }.padding(14.dp)) {
                            Box(Modifier.fillMaxWidth().height(58.dp), Alignment.CenterStart) { BigClock(h, min, is24, s.copy(face = f, lay = ClockLay.LINE), most = 52.dp) }
                            Say(f.label, 14.sp, Modifier.padding(top = 10.dp), if (on) FontWeight.Bold else FontWeight.Normal, if (on) look.ink else look.sub)
                        }
                    }
                    repeat((if (wide) 4 else 2) - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Words(name: String, all: List<T>, now: T, label: (T) -> String, pick: (T) -> Unit) {
    val look = LocalLook.current
    Say(name, 14.sp, Modifier.padding(top = 18.dp), color = look.sub)
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(22.dp)) {
        all.forEach { v -> Box(Modifier.heightIn(min = 46.dp).clickable(role = Role.RadioButton) { pick(v) }, Alignment.Center) { Say(label(v), 18.sp, weight = if (v == now) FontWeight.Bold else FontWeight.Light, color = if (v == now) look.ink else look.sub) } }
    }
}
