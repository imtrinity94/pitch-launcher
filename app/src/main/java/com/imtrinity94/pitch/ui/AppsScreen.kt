package com.imtrinity94.pitch.ui

import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.Screen
import com.imtrinity94.pitch.core.Search
import com.imtrinity94.pitch.data.AppItem
import com.imtrinity94.pitch.data.AppLook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Parts of the phone's settings, by the words people type. */
private val PLACES = listOf(
    "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS, "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS, "Mobile network" to Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
    "Airplane mode" to Settings.ACTION_AIRPLANE_MODE_SETTINGS, "Battery saver" to Settings.ACTION_BATTERY_SAVER_SETTINGS, "Display brightness" to Settings.ACTION_DISPLAY_SETTINGS,
    "Sound volume" to Settings.ACTION_SOUND_SETTINGS, "Storage" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "Location" to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
    "Security" to Settings.ACTION_SECURITY_SETTINGS, "Date and time" to Settings.ACTION_DATE_SETTINGS, "Language" to Settings.ACTION_LOCALE_SETTINGS,
    "Keyboard" to Settings.ACTION_INPUT_METHOD_SETTINGS, "Accessibility" to Settings.ACTION_ACCESSIBILITY_SETTINGS, "NFC" to Settings.ACTION_NFC_SETTINGS,
    "VPN" to Settings.ACTION_VPN_SETTINGS, "Apps" to Settings.ACTION_APPLICATION_SETTINGS, "Accounts" to Settings.ACTION_SYNC_SETTINGS, "About phone" to Settings.ACTION_DEVICE_INFO_SETTINGS,
)

private class Found(val name: String, val where: String, val open: () -> Unit)

/** Every app, with the keyboard already up. While typing: up to three rows of apps, then the rest of the phone. */
@Composable
fun AppsScreen(m: PitchModel, desk: Desk, wide: Boolean) {
    val look = LocalLook.current
    val touch = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val q = text.trim()
    var dragging by remember { mutableStateOf(false) }
    val columns = if (wide) 8 else 4
    val all = remember(m.installed) { Search.byLetter(m.installed) { it.label } }
    // Names come back while typing, when they help.
    val bare = m.appLook == AppLook.COLOUR && q.isEmpty()
    val apps = remember(q, all, bare, m.byColour) { if (q.isNotEmpty()) m.find(q) else if (bare && m.byColour.isNotEmpty()) m.byColour else all.flatMap { it.second } }
    val rest = remember(q, m.installed) {
        if (q.isEmpty()) emptyList() else m.findPlaces(q).map { p -> Found(p.name, p.app.label) { if (m.open(p)) m.screen = Screen.HOME else desk.say("${p.app.label} could not open that") } } +
            PLACES.filter { Search.text(it.first, q) != null }.take(3).map { (n, action) -> Found(n, "Settings") { desk.go(action) } } +
            Found(q, "Search the web") { desk.web(q) } + Found(q, "Play Store") { desk.store(q) }
    }

    val view = LocalView.current
    LaunchedEffect(Unit) {
        // Android ignores a request made before the field is connected, so ask until the keyboard is really up.
        repeat(15) {
            if (dragging || ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true) return@LaunchedEffect
            focus.requestFocus(); keyboard?.show()
            delay(100)
        }
    }
    LaunchedEffect(q) { grid.scrollToItem(0) }
    // Browsing the list puts the keyboard away. Tapping the field brings it back.
    LaunchedEffect(Unit) { snapshotFlow { dragging }.collect { if (it) keyboard?.hide() } }
    val far = with(LocalDensity.current) { 80.dp.toPx() }
    val pull = remember {
        object : NestedScrollConnection {
            var sum = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < -4f) dragging = true
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                sum = if (available.y > 0) sum + available.y else 0f
                if (sum > far) { sum = 0f; keyboard?.hide(); m.screen = Screen.HOME }
                return Offset.Zero
            }
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(text, { text = it; dragging = false }, "Search", Modifier.weight(1f).focusRequester(focus), ImeAction.Go) {
                if (q.isNotEmpty()) apps.firstOrNull()?.let { desk.open(it) } ?: rest.firstOrNull()?.open?.invoke()
            }
            Tap(if (text.isEmpty()) "Close" else "Clear", Modifier.padding(start = 16.dp), look.sub, 15.sp) { if (text.isEmpty()) { keyboard?.hide(); m.screen = Screen.HOME } else text = "" }
        }
        Box(Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(2.dp).background(look.ink))
        Box(Modifier.weight(1f)) {
            val first = if (q.isEmpty()) apps else apps.take(columns * 3)
            LazyVerticalGrid(
                GridCells.Fixed(columns), Modifier.fillMaxSize().nestedScroll(pull), grid,
                contentPadding = PaddingValues(start = 16.dp, end = if (q.isEmpty() && !bare) 44.dp else 16.dp, top = 14.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(first, key = { it.key }) { a -> Cell(m, a, bare, { desk.open(a) }) { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.held = a } }
                if (rest.isNotEmpty()) item("rest", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(horizontal = 8.dp)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                        rest.forEach { r ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = r.open), verticalAlignment = Alignment.CenterVertically) {
                                Say(r.name, 17.sp, Modifier.weight(1f)); Say(r.where, 14.sp, Modifier.padding(start = 12.dp), color = look.sub)
                            }
                        }
                    }
                }
                // Nothing is lost when more apps match than three rows hold.
                if (first.size < apps.size) items(apps.drop(first.size), key = { it.key }) { a -> Cell(m, a, false, { desk.open(a) }) { m.held = a } }
            }
            if (q.isEmpty() && !bare && all.isNotEmpty()) {
                val starts = remember(all) { var i = 0; all.map { g -> i.also { i += g.second.size } } }
                var on by remember { mutableStateOf(-1) }
                val go = { i: Int -> if (i != on) { on = i; dragging = true; touch.performHapticFeedback(HapticFeedbackType.TextHandleMove); scope.launch { grid.scrollToItem(starts[i]) } } }
                Column(
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(40.dp).padding(vertical = 8.dp).pointerInput(all) {
                        awaitEachGesture {
                            fun at(y: Float) = (y / size.height * all.size).toInt().coerceIn(0, all.size - 1)
                            val down = awaitFirstDown(); down.consume(); go(at(down.position.y))
                            while (true) {
                                val c = awaitPointerEvent().changes.firstOrNull() ?: break
                                if (!c.pressed) break
                                c.consume(); go(at(c.position.y))
                            }
                            on = -1
                        }
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { all.forEachIndexed { i, g -> Box(Modifier.weight(1f), Alignment.Center) { Say(g.first, 12.sp, weight = if (i == on) FontWeight.Bold else FontWeight.Normal, color = if (i == on) look.ink else look.sub) } } }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Cell(m: PitchModel, a: AppItem, bare: Boolean, open: () -> Unit, hold: () -> Unit) {
    val image by produceState(m.apps.iconNow(a.key), a.key, m.iconsAt) { value = m.apps.iconNow(a.key) ?: withContext(Dispatchers.IO) { m.apps.icon(a) } }
    Column(Modifier.fillMaxWidth().combinedClickable(role = Role.Button, onLongClickLabel = "Options", onLongClick = hold, onClick = open).semantics { contentDescription = a.label }.padding(vertical = if (bare) 14.dp else 4.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(if (bare) 58.dp else 50.dp)) { image?.let { Image(it, null, Modifier.fillMaxSize()) } }
        if (!bare) Say(a.label, 12.sp, Modifier.padding(top = 7.dp), lines = 1, style = TextStyle(textAlign = TextAlign.Center))
    }
}
