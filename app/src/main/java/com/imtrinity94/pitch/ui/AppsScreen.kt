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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.imtrinity94.pitch.data.Letter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Parts of the phone's settings, by the words people type. */
private val PLACES = listOf(
    "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS, "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS, "Mobile network" to Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
    "Airplane mode" to Settings.ACTION_AIRPLANE_MODE_SETTINGS, "Battery saver" to Settings.ACTION_BATTERY_SAVER_SETTINGS, "Display brightness" to Settings.ACTION_DISPLAY_SETTINGS,
    "Sound volume" to Settings.ACTION_SOUND_SETTINGS, "Storage" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "Location" to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
    "Security" to Settings.ACTION_SECURITY_SETTINGS, "Date and time" to Settings.ACTION_DATE_SETTINGS, "Language" to Settings.ACTION_LOCALE_SETTINGS,
    "Keyboard" to Settings.ACTION_INPUT_METHOD_SETTINGS, "Accessibility" to Settings.ACTION_ACCESSIBILITY_SETTINGS, "NFC" to Settings.ACTION_NFC_SETTINGS,
    "VPN" to Settings.ACTION_VPN_SETTINGS, "Apps" to Settings.ACTION_APPLICATION_SETTINGS, "Accounts" to Settings.ACTION_SYNC_SETTINGS, "About phone" to Settings.ACTION_DEVICE_INFO_SETTINGS,
)

/** [text] is a second line, such as a message. [also] are other things to do with it. */
private class Found(val name: String, val where: String, val text: String = "", val also: List<Pair<String, () -> Unit>> = emptyList(), val open: () -> Unit)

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
    var cleared by remember { mutableStateOf(false) }
    val columns = if (wide) 8 else 4
    val all = remember(m.installed) { Search.byLetter(m.installed) { it.label } }
    // Names come back while typing, when they help.
    val bare = m.appLook == AppLook.COLOUR && q.isEmpty()
    val apps = remember(q, all, bare, m.byColour) { if (q.isNotEmpty()) m.find(q) else if (bare && m.byColour.isNotEmpty()) m.byColour else all.flatMap { it.second } }
    // Messages are looked up a moment after the last letter, and never hold up the apps.
    val letters by produceState(emptyList<Letter>(), q) { value = if (q.length < 3) emptyList() else { delay(180); m.findMessages(q) } }
    val rest = remember(q, m.installed, letters) {
        if (q.isEmpty()) emptyList() else m.findPeople(q).map { p ->
            Found(p.name, if (p.number.isEmpty()) "Contact" else "", also = if (p.number.isEmpty()) emptyList() else listOf("Call" to { desk.dial(p.number) }, "Message" to { desk.write(p.number) })) { desk.card(p) }
        } + m.findWaiting(q).map { (a, t) -> Found(a.label, "Waiting", t) { desk.open(a) } } + letters.map { l -> Found(l.from, "Message", l.text) { desk.write(l.address) } } + m.findPlaces(q).map { p -> Found(p.name, p.app.label) { if (m.open(p)) m.screen = Screen.HOME else desk.say("${p.app.label} could not open that") } } +
            PLACES.filter { Search.text(it.first, q) != null }.take(3).map { (n, action) -> Found(n, "Settings") { desk.go(action) } } +
            Found(q, "Search the web") { desk.web(q) } + Found(q, "Play Store") { desk.store(q) }
    }

    // An app opened by typing is offered first the next time. The row stays as it was while the page closes.
    val last = remember(m.installed, m.screen, cleared) { m.searched }
    val open = { a: AppItem -> if (q.isNotEmpty()) m.openFound(a); desk.open(a) }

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
                if (q.isNotEmpty()) apps.firstOrNull()?.let { open(it) } ?: rest.firstOrNull()?.open?.invoke()
            }
            Tap(if (text.isEmpty()) "Close" else "Clear", Modifier.padding(start = 16.dp), look.sub, 15.sp) { if (text.isEmpty()) { keyboard?.hide(); m.screen = Screen.HOME } else text = "" }
        }
        Box(Modifier.padding(horizontal = 24.dp).fillMaxWidth().height(2.dp).background(look.ink))
        Box(Modifier.weight(1f)) {
            val lead = if (q.isEmpty() && last.isNotEmpty()) 1 else 0
            val first = if (q.isEmpty()) apps else apps.take(columns * 3)
            LazyVerticalGrid(
                GridCells.Fixed(columns), Modifier.fillMaxSize().nestedScroll(pull), grid,
                contentPadding = PaddingValues(start = 16.dp, end = if (q.isEmpty() && !bare) 44.dp else 16.dp, top = 14.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (lead == 1) item("last", span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Say("Last searched", 14.sp, Modifier.weight(1f), color = look.sub)
                            Tap("Clear", color = look.sub, size = 14.sp) { m.clearSearched(); cleared = !cleared }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            last.forEach { a -> Box(Modifier.weight(1f)) { Cell(m, a, bare, { open(a) }) { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.held = a } } }
                            if (last.size < columns) Box(Modifier.weight((columns - last.size).toFloat()))
                        }
                        Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp).fillMaxWidth().height(1.dp).background(look.line))
                    }
                }
                items(first, key = { it.key }) { a -> Cell(m, a, bare, { open(a) }) { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.held = a } }
                if (rest.isNotEmpty()) item("rest", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(horizontal = 8.dp)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                        rest.forEach { r ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = r.open), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(vertical = if (r.text.isEmpty()) 0.dp else 8.dp)) {
                                    Say(r.name, 17.sp)
                                    if (r.text.isNotEmpty()) Say(r.text, 15.sp, Modifier.padding(top = 3.dp), color = look.sub, italic = true)
                                }
                                r.also.forEach { (n, act) -> Tap(n, Modifier.padding(start = 20.dp), look.sub, 15.sp, act) }
                                if (r.where.isNotEmpty()) Say(r.where, 14.sp, Modifier.padding(start = 12.dp), color = look.sub)
                            }
                        }
                    }
                }
                // Nothing is lost when more apps match than three rows hold.
                if (first.size < apps.size) items(apps.drop(first.size), key = { it.key }) { a -> Cell(m, a, false, { open(a) }) { m.held = a } }
            }
            if (q.isEmpty() && !bare && all.isNotEmpty()) {
                val starts = remember(all, lead) { var i = lead; all.map { g -> i.also { i += g.second.size } } }
                // Where the finger is, counted in letters: 3.5 is the middle of the fourth. Null when it is not on the rail.
                var finger by remember(all) { mutableStateOf<Float?>(null) }
                var held by remember(all) { mutableStateOf(-1) }
                val showing by remember(starts) { derivedStateOf { starts.indexOfLast { it <= grid.firstVisibleItemIndex }.coerceAtLeast(0) } }
                val on = if (finger != null) held else showing
                val go = { i: Int -> if (i != held) { held = i; dragging = true; touch.performHapticFeedback(HapticFeedbackType.TextHandleMove); scope.launch { grid.scrollToItem(if (i == 0) 0 else starts[i]) } } }
                BoxWithConstraints(Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp)) {
                    val tall = maxHeight
                    Column(
                        Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(40.dp).pointerInput(all) {
                            awaitEachGesture {
                                fun move(y: Float) { val f = (y / size.height * all.size).coerceIn(0f, all.size - 0.01f); finger = f; go(f.toInt()) }
                                val down = awaitFirstDown(); down.consume(); move(down.position.y)
                                while (true) {
                                    val c = awaitPointerEvent().changes.firstOrNull() ?: break
                                    if (!c.pressed) break
                                    c.consume(); move(c.position.y)
                                }
                                finger = null; held = -1
                            }
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        all.forEachIndexed { i, g ->
                            Box(
                                Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                                    // Letters swell towards the finger and lean out from under it.
                                    val near = finger?.let { (1f - abs(it - i - 0.5f) / 3.5f).coerceAtLeast(0f) } ?: 0f
                                    val grow = 1f + 1.5f * near * near
                                    scaleX = grow; scaleY = grow; translationX = -34.dp.toPx() * near * near
                                },
                                Alignment.Center,
                            ) { Say(g.first, 12.sp, weight = if (i == on) FontWeight.Bold else FontWeight.Normal, color = if (i == on) look.ink else look.sub) }
                        }
                    }
                    // The letter itself, large, beside the thumb and level with it.
                    finger?.let { f ->
                        val side = 104.dp
                        Box(
                            Modifier.align(Alignment.TopEnd).offset(x = (-104).dp, y = (tall * (f / all.size) - side / 2).coerceIn(0.dp, (tall - side).coerceAtLeast(0.dp))).size(side).background(look.ink),
                            Alignment.Center,
                        ) { Say(all.getOrNull(held)?.first.orEmpty(), 68.sp, weight = FontWeight.ExtraBold, color = look.page) }
                    }
                }
            }
        }
    }
}

/** Over the corner of a new app's icon, with an edge in the page's colour to part the two. It takes no room. */
@Composable
private fun NewPill(modifier: Modifier) {
    val look = LocalLook.current
    val round = RoundedCornerShape(50)
    Box(modifier.wrapContentSize(Alignment.TopEnd, unbounded = true).offset(20.dp, (-10).dp).background(look.page, round).padding(3.dp).background(look.ink, round).padding(horizontal = 7.dp, vertical = 2.dp)) { Say("New", 10.5.sp, weight = FontWeight.Bold, color = look.page) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Cell(m: PitchModel, a: AppItem, bare: Boolean, open: () -> Unit, hold: () -> Unit) {
    val fresh = m.isNew(a)
    val image by produceState(m.apps.iconNow(a.key), a.key, m.iconsAt) { value = m.apps.iconNow(a.key) ?: withContext(Dispatchers.IO) { m.apps.icon(a) } }
    Column(Modifier.fillMaxWidth().combinedClickable(role = Role.Button, onLongClickLabel = "Options", onLongClick = hold, onClick = open).semantics { contentDescription = if (fresh) "${a.label}, new" else a.label }.padding(vertical = if (bare) 14.dp else 4.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(if (bare) 58.dp else 50.dp)) { image?.let { Image(it, null, Modifier.fillMaxSize()) }; if (fresh) NewPill(Modifier.align(Alignment.TopEnd)) }
        if (!bare) Say(a.label, 12.sp, Modifier.padding(top = 7.dp), lines = 1, style = TextStyle(textAlign = TextAlign.Center))
    }
}
