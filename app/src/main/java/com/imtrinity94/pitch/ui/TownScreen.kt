package com.imtrinity94.pitch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.data.Town
import com.imtrinity94.pitch.data.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

private class Answer(val towns: List<Town>?)

/** Where the temperature on home is from, and in which degrees. */
@Composable
fun TownScreen(m: PitchModel, desk: Desk) {
    val look = LocalLook.current
    val keyboard = LocalSoftwareKeyboardController.current
    var text by remember { mutableStateOf("") }
    val q = text.trim()
    // Asked for a moment after the last letter, not for each one.
    val answer by produceState<Answer?>(null, q) { value = null; if (q.length >= 2) { delay(400); value = Answer(withContext(Dispatchers.IO) { Weather.towns(q, Locale.getDefault().language) }) } }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Say("Temperature", 30.sp, weight = FontWeight.ExtraBold); Tap("Done") { m.back() } }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            m.town?.let { t ->
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Say(t.name, 21.sp, weight = FontWeight.Bold)
                        Say(listOfNotNull(m.degrees, m.sky?.label).joinToString(", ").ifEmpty { "Not known yet" }, 15.sp, Modifier.padding(top = 3.dp), color = look.sub)
                    }
                    Tap("Turn off", Modifier.padding(start = 16.dp), look.sub) { m.choose(null as Town?) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
            }
            Options("Degrees", listOf(false, true), m.fahrenheit, { if (it) "Fahrenheit" else "Celsius" }) { m.inFahrenheit(it) }
            Field(text, { text = it }, if (m.town == null) "Your town" else "Another town", Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), ImeAction.Search) { keyboard?.hide() }
            Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
            answer?.let { a ->
                if (a.towns == null) Say("Towns could not be looked up. Check the connection and type again.", 15.sp, Modifier.padding(top = 14.dp), color = look.sub, lines = 3, line = 21.sp)
                else if (a.towns.isEmpty()) Say("No town with that name", 15.sp, Modifier.padding(top = 14.dp), color = look.sub)
                else a.towns.forEach { t ->
                    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { keyboard?.hide(); text = ""; m.choose(t) }.padding(vertical = 11.dp)) {
                        Say(t.name, 19.sp)
                        if (t.region.isNotEmpty()) Say(t.region, 14.sp, Modifier.padding(top = 3.dp), color = look.sub)
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                }
            }
            Say("Shown beside the date and updated every half hour while you use Pitch. Only the town is sent. Pitch does not ask where your phone is.", 14.sp, Modifier.padding(top = 18.dp), color = look.sub, lines = 6, line = 20.sp)
            Tap("Weather data by Open-Meteo.com", color = look.sub, size = 14.sp) { desk.story("", "https://open-meteo.com/") }
        }
    }
}
