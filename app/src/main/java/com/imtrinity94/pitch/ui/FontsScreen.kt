package com.imtrinity94.pitch.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.Screen
import com.imtrinity94.pitch.data.ClockLay
import com.imtrinity94.pitch.data.Letters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Each style is shown as a small piece of home in its own letters. The page itself changes with the choice. */
@Composable
fun FontsScreen(m: PitchModel, wide: Boolean) {
    val look = LocalLook.current
    val own = m.clock.face != m.letters.face
    val now = Calendar.getInstance().apply { timeInMillis = m.now }
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Say("Font", 30.sp, weight = FontWeight.ExtraBold); Tap("Done") { m.screen = Screen.HOME } }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        Say(if (own) "Your clock keeps the font you gave it." else "The clock changes too. Hold it on home to give it a font of its own.", 14.sp, Modifier.padding(top = 14.dp), color = look.sub, lines = 2, line = 20.sp)
        LazyVerticalGrid(GridCells.Fixed(if (wide) 2 else 1), Modifier.weight(1f), contentPadding = PaddingValues(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(Letters.entries, key = { it.name }) { l ->
                val on = l == m.letters
                CompositionLocalProvider(LocalType provides l.type) {
                    Column(Modifier.fillMaxWidth().border(if (on) 2.dp else 1.dp, if (on) look.ink else look.line).clickable(role = Role.RadioButton) { m.choose(l) }.semantics { selected = on }.padding(18.dp)) {
                        BigClock(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), is24, m.clock.copy(face = if (own) m.clock.face else l.face, lay = ClockLay.LINE), most = 44.dp)
                        Say(SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(m.now)), 24.sp, Modifier.padding(top = 8.dp), FontWeight.Light, head = true)
                        Say("Messages, Camera, Maps", 19.sp, Modifier.padding(top = 6.dp), FontWeight.Light)
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.SpaceBetween) {
                            Say(l.label, 15.sp, weight = FontWeight.Bold)
                            Say(l.made, 14.sp, Modifier.padding(start = 12.dp), color = look.sub)
                        }
                    }
                }
            }
        }
    }
}
