package com.imtrinity94.pitch.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.animate
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.Screen
import com.imtrinity94.pitch.core.Pic
import com.imtrinity94.pitch.data.AppItem
import com.imtrinity94.pitch.data.AppLook
import com.imtrinity94.pitch.data.YearLook
import com.imtrinity94.pitch.data.Pictures
import com.imtrinity94.pitch.data.Paper
import com.imtrinity94.pitch.data.Story
import com.imtrinity94.pitch.data.Theme
import com.imtrinity94.pitch.data.WallName

/** The page to the left of home: the latest edition of The Hinge Times. */
@Composable
fun FeedPage(m: PitchModel, desk: Desk, wide: Boolean, shown: Boolean) {
    LaunchedEffect(shown) { if (shown) m.openPaper() }
    Feed(m, desk, wide)
}

@Composable
private fun Feed(m: PitchModel, desk: Desk, wide: Boolean) {
    val look = LocalLook.current
    Column(Modifier.fillMaxSize().background(look.page).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 28.dp, end = 28.dp, top = 10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Say("The Hinge Times", 30.sp, Modifier.weight(1f), FontWeight.ExtraBold)
            if (m.paperInstalled) Tap("Open", Modifier.padding(start = 16.dp), look.sub) { m.installed.firstOrNull { it.pkg == Paper.APP }?.let { desk.open(it) } }
        }
        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(2.dp).background(look.ink))
        val list = m.stories.orEmpty()
        val far = with(LocalDensity.current) { 72.dp.toPx() }
        val touch = LocalHapticFeedback.current
        var pulled by remember { mutableFloatStateOf(0f) }
        // Only what the list itself leaves over, so this starts at its top.
        val pull = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (pulled <= 0f || available.y >= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                    val back = maxOf(available.y / 2, -pulled); pulled += back
                    return Offset(0f, back * 2)
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y <= 0f || source != NestedScrollSource.UserInput || m.paperUpdating || !m.paperInstalled) return Offset.Zero
                    val before = pulled; pulled = minOf(pulled + available.y / 2, far * 1.4f)
                    if (before < far && pulled >= far) touch.performHapticFeedback(HapticFeedbackType.LongPress)
                    return Offset(0f, available.y)
                }
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (pulled <= 0f) return Velocity.Zero
                    if (pulled >= far) m.updatePaper()
                    animate(pulled, 0f) { v, _ -> pulled = v }
                    return available
                }
            }
        }
        if (m.paperInstalled) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val note = when {
                m.paperUpdating -> "Updating…"
                pulled >= far -> "Let go to update"
                pulled > 0f -> "Pull down to update"
                m.paperNote.isNotEmpty() -> m.paperNote
                m.paperAt > 0 -> "Updated " + DateUtils.getRelativeTimeSpanString(m.paperAt, maxOf(m.now, m.paperAt), DateUtils.MINUTE_IN_MILLIS).toString().replaceFirstChar { it.lowercase() }
                else -> ""
            }
            Say(note, 14.sp, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, color = look.sub, lines = 2, line = 18.sp)
            Tap("Update", Modifier.padding(start = 16.dp).alpha(if (m.paperUpdating) 0.4f else 1f), size = 15.sp) { m.updatePaper() }
        }
        val grid = rememberLazyStaggeredGridState()
        LaunchedEffect(m.paperFresh) { if (m.paperFresh > 0) grid.scrollToItem(0) }
        val moved = Modifier.fillMaxSize().clipToBounds().nestedScroll(pull).offset { IntOffset(0, pulled.roundToInt()) }
        if (list.isEmpty()) {
            // In something that scrolls, so it can be pulled down too.
            LazyColumn(moved) { if (m.paperRead) item { Say(
                when {
                    !m.paperInstalled -> "Install The Hinge Times and its latest stories appear here."
                    m.stories == null -> "This version of The Hinge Times doesn't share its stories with Pitch yet. Update the app and look again."
                    else -> "No stories yet. Pull down to update, or add sources in The Hinge Times."
                },
                18.sp, Modifier.padding(top = 20.dp), FontWeight.Light, lines = 6, line = 26.sp,
            ) } }
            return@Column
        }
        // A picture now and then: the lead, then at most every fourth story.
        val pictured = remember(list, m.pictures) {
            val out = HashSet<Int>(); var last = -4
            if (m.pictures) list.forEachIndexed { i, s -> if (s.tone != "HIDDEN" && s.picture.startsWith("https://") && (i == 0 || i - last >= 4)) { out += i; last = i } }
            out
        }
        LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(if (wide) 2 else 1), moved, grid, contentPadding = PaddingValues(bottom = 40.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            itemsIndexed(list, key = { i, s -> "$i ${s.id}" }) { i, s -> StoryItem(s, i == 0, i in pictured, m.paperTheme) { desk.story(s.id, s.link) } }
        }
    }
}

@Composable
private fun StoryItem(s: Story, lead: Boolean, picture: Boolean, theme: String, open: () -> Unit) {
    val look = LocalLook.current
    var broken by remember(s.picture) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = open).padding(top = 22.dp)) {
        if (picture && !broken) AsyncImage(s.picture, null, Modifier.fillMaxWidth().padding(bottom = 14.dp).aspectRatio(1.6f).background(look.line), contentScale = ContentScale.Crop, colorFilter = remember(s.tone, theme) { toneFilter(s.tone, theme) }, onError = { broken = true })
        // In the letters of the app names on home, not the heavy ones of the clock.
        Say(s.title, if (lead) 25.sp else 20.sp, weight = if (lead) FontWeight.Medium else FontWeight.Normal, lines = 5, line = if (lead) 33.sp else 28.sp)
        if (lead && s.dek.isNotEmpty()) Say(s.dek, 17.sp, Modifier.padding(top = 10.dp), FontWeight.Light, lines = 3, line = 25.sp)
        val ago = DateUtils.getRelativeTimeSpanString(s.at, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
        Say(listOf(s.source, ago).filter { it.isNotEmpty() }.joinToString(", "), 14.sp, Modifier.padding(top = 10.dp, bottom = 22.dp), color = look.sub, italic = true)
        Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
    }
}

@Composable
fun TodoScreen(m: PitchModel) {
    val look = LocalLook.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { focus.requestFocus(); keyboard?.show() }
    val add = { m.addTodo(text); text = "" }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(text, { text = it }, "Add a task", Modifier.weight(1f).focusRequester(focus), ImeAction.Done, sentence = true) { add() }
            Tap(if (text.isBlank()) "Close" else "Add", Modifier.padding(start = 16.dp), look.sub, 15.sp) { if (text.isBlank()) { keyboard?.hide(); m.screen = Screen.HOME } else add() }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
            m.todo.withIndex().sortedBy { it.value.second }.forEach { (i, t) -> Task(t.first, t.second, 21.sp, 50.dp) { m.tickTodo(i) } }
            if (m.todo.any { it.second }) Tap("Clear finished", color = look.sub, size = 16.sp) { m.clearDone() }
        }
    }
}

@Composable
fun SettingsScreen(m: PitchModel, desk: Desk) {
    val look = LocalLook.current
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Say("Settings", 30.sp, weight = FontWeight.ExtraBold); Tap("Done") { m.back() } }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        Column(Modifier.weight(1f).verticalScroll(m.settingsAt).padding(bottom = 24.dp)) {
            Switch("Default launcher", if (m.isHome) "Pitch opens when you go home. Tap to choose another launcher" else "Make Pitch your home screen", if (m.isHome) "On" else "Set") { desk.askHome() }
            Switch("Recent apps and screen time", "Needs usage access. It stays on this phone.", if (m.usageAllowed) "On" else "Allow") { desk.askUsage() }
            Switch("Notifications", "Needs notification access. They are shown, never saved or sent.", if (m.notesAllowed) "On" else "Allow") { desk.askNotes() }
            if (!m.usageAllowed || !m.notesAllowed) {
                Say("If Android says a setting is restricted: open App info, tap the three dots, choose Allow restricted settings, then come back.", 14.sp, Modifier.padding(top = 10.dp), color = look.sub, lines = 5, line = 20.sp)
                Tap("App info") { desk.appInfo() }
            }
            Switch("Contacts in search", "Find people by name or number, then call or message them", if (m.contactsAllowed) "On" else "Allow") { desk.askContacts() }
            Switch("Text messages in search", "Finds SMS by their words. Other apps keep their chats private, so those are found only while waiting in your notifications.", if (m.messagesAllowed) "On" else "Allow") { desk.askMessages() }
            Switch("Setup reminder on home", "", if (m.skipSetup) "Off" else "On") { m.toggleSetup() }
            Switch("Double tap to lock", "Double tap an empty part of home. Android asks for this under Accessibility, Installed apps.", if (m.lockAllowed) "On" else "Allow") { desk.askLock() }
            Switch("Pinned apps", if (m.pinIcons) "Always on home. The first ten are icons at the bottom, any others are names" else "Always on home, above the recent ones", if (m.pins.isEmpty()) "Add" else "${m.pinned.size}") { m.screen = Screen.PINS }
            Options("Pinned apps as", listOf(true, false), m.pinIcons, { if (it) "Icons" else "Names" }) { m.iconPins(it) }
            Switch("Wallpaper", "Black and white pages each have fifteen of their own, or use your pictures. Text changes ink to stay readable", if (m.pic != null) "Yours" else m.wall(look.black).label) { m.screen = Screen.WALLS }
            Switch("Font", "The letters on every page, the news too", m.letters.label) { m.screen = Screen.FONTS }
            Switch("Clock", "Font, layout, style, size and colour. You can also hold the clock on home", m.clock.face.label) { m.openClock(false) }
            Options("Colour", Theme.entries, m.theme, { it.label }) { m.choose(it) }
            WholePhone(m)
            if (!m.whole) Switch("Plain wallpaper", "Sets the phone's home wallpaper to the colour above, so no picture flashes past when apps open and close. Turning this off does not bring the old picture back.", if (m.plain) "On" else "Off") { m.togglePlain() }
            Options("All apps", AppLook.entries, m.appLook, { it.label }) { m.choose(it) }
            Steps("New pill in all apps", "On apps you installed lately. Updates don't count", if (m.newDays == 0) "Off" else if (m.newDays == 1) "1 day" else "${m.newDays} days", "days") { m.markNew(m.newDays + it) }
            LaunchedEffect(Unit) { m.findPacks() }
            Say("Icons", 14.sp, Modifier.padding(top = 22.dp), color = look.sub)
            (listOf("" to "Pitch symbols", "own" to "Each app's own icon") + m.packs.map { it.pkg to it.label }).forEach { (id, name) ->
                Switch(name, if (id == "") "Every app as one flat shape, without a box" else "", if (m.icons == id) "On" else "Use") { m.useIcons(id) }
            }
            if (m.icons == "") Options("Symbols in", listOf(false, true), m.symbolInk, { if (it) "One ink" else "Each app's colour" }) { m.inkSymbols(it) }
            if (m.linePack) Options("Line icons in", listOf(false, true), m.iconTint, { if (it) "Each app's colour" else "One ink" }) { m.tintIcons(it) }
            Say(if (m.packs.isEmpty()) "Install any Android icon pack and it appears here. Pitch works best with Arcticons, free on the Play Store." else "Apps that a pack doesn't cover keep their Pitch symbol.", 14.sp, Modifier.padding(top = 10.dp), color = look.sub, lines = 3, line = 20.sp)
            Switch("Temperature on home", "Beside the date, for a town you choose", m.town?.name ?: "Set") { m.screen = Screen.TOWN }
            Options("Year on home, unfolded", YearLook.entries, m.year, { it.label }) { m.choose(it) }
            if (m.year != YearLook.OFF) Say(if (m.year == YearLook.MONTHS) "Twelve months that fill up, with the days left." else "One line for each week, with how much of the year is gone.", 14.sp, color = look.sub, lines = 2, line = 20.sp)
            Steps("Recent apps on home", "From 5 to 15, as many as fit", "${m.recents}", "apps") { m.recents(m.recents + it) }
            Options("Apps on home, folded", listOf(false, true), m.pairs, { if (it) "Two to a row" else "One list" }) { m.inPairs(it) }
            Say(if (m.pairs) "Leaves an empty space for a double tap or a long press. A new message shows only its number." else "When space runs short, two rows are kept for your usual apps.", 14.sp, color = look.sub, lines = 3, line = 20.sp)
            Switch("Message text on home", "Off shows only the number", if (m.showText) "On" else "Off") { m.toggleText() }
            Switch("Pictures in the feed", "Fetched from each story's own site, in the tones set in The Hinge Times", if (m.pictures) "On" else "Off") { m.togglePictures() }
            val kept = m.installed.filter { it.key in m.off }
            if (kept.isNotEmpty()) { Say("Kept off home", 14.sp, Modifier.padding(top = 22.dp), color = look.sub); kept.forEach { a -> Switch(a.label, "", "Show") { m.keepOff(a) } } }
            Say("Pitch ${desk.version()}", 14.sp, Modifier.padding(top = 24.dp), color = look.sub, italic = true)
        }
    }
}

/** A number, with a minus and a plus beside it. */
@Composable
private fun Steps(name: String, note: String, state: String, unit: String, by: (Int) -> Unit) {
    val look = LocalLook.current
    @Composable fun step(sign: String, label: String, n: Int) = Box(Modifier.size(44.dp, 60.dp).clickable(role = Role.Button, onClickLabel = label) { by(n) }.semantics { contentDescription = "$label, $name" }, Alignment.Center) { Say(sign, 26.sp) }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Say(name, 19.sp, lines = 2)
            Say(note, 14.sp, Modifier.padding(top = 3.dp), color = look.sub, lines = 5, line = 19.sp)
        }
        step("\u2212", "Fewer $unit", -1)
        Box(Modifier.widthIn(min = 58.dp), Alignment.Center) { Say(state, 17.sp, weight = FontWeight.SemiBold) }
        step("+", "More $unit", 1)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
}

@Composable
private fun Switch(name: String, note: String, state: String, onClick: () -> Unit) {
    val look = LocalLook.current
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Say(name, 19.sp, lines = 2)
            if (note.isNotEmpty()) Say(note, 14.sp, Modifier.padding(top = 3.dp), color = look.sub, lines = 5, line = 19.sp)
        }
        Say(state, 17.sp, Modifier.padding(start = 16.dp), FontWeight.SemiBold)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
}

@Composable
fun <T> Options(name: String, all: List<T>, now: T, label: (T) -> String, pick: (T) -> Unit) {
    val look = LocalLook.current
    Say(name, 14.sp, Modifier.padding(top = 22.dp), color = look.sub)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(22.dp)) {
        all.forEach { v -> Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.RadioButton) { pick(v) }, Alignment.Center) { Say(label(v), 18.sp, weight = if (v == now) FontWeight.Bold else FontWeight.Light, color = if (v == now) look.ink else look.sub) } }
    }
}

@Composable
private fun WholePhone(m: PitchModel) = Switch("Whole phone", if (m.whole) "Your home and lock screens follow Pitch's wallpaper" else "Puts Pitch's wallpaper on your home and lock screens too, in place of the ones there now", if (m.whole) "On" else "Off") { m.toggleWhole() }

@Composable
fun WallsScreen(m: PitchModel, desk: Desk, wide: Boolean) {
    val look = LocalLook.current
    val c = LocalContext.current
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Say("Wallpaper", 30.sp, weight = FontWeight.ExtraBold); Tap("Done") { m.back() } }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        WholePhone(m)
        LazyVerticalGrid(GridCells.Fixed(if (wide) 5 else 3), Modifier.weight(1f), contentPadding = PaddingValues(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item("add") {
                Column(Modifier.clickable(role = Role.Button) { if (!m.adding) desk.askPicture() }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(411f / 960f).border(1.dp, look.line), Alignment.Center) { Say(if (m.adding) "Adding" else "+", if (m.adding) 17.sp else 44.sp, weight = FontWeight.Light) }
                    Say("Your picture", 15.sp, Modifier.padding(top = 8.dp))
                }
            }
            // Opens the placing page, where it can be moved, shaded, used or removed.
            items(m.pics, key = { it.id }) { p ->
                val on = p.id == m.pic?.id
                Column(Modifier.clickable(role = Role.Button) { m.place(p) }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(411f / 960f).border(if (on) 3.dp else 1.dp, if (on) look.ink else look.line)) {
                        AsyncImage(Pictures.file(c, p.id), null, Modifier.fillMaxSize().padding(if (on) 3.dp else 1.dp), contentScale = ContentScale.Crop)
                        Box(Modifier.fillMaxSize().padding(if (on) 3.dp else 1.dp).background(Color.Black.copy(alpha = Pic.SHADES[p.shade])))
                    }
                    Say("Yours", 15.sp, Modifier.padding(top = 8.dp), if (on) FontWeight.Bold else FontWeight.Normal)
                }
            }
            items(WallName.entries.filter { it.light != look.black }, key = { it.name }) { w ->
                val on = w == m.wall(look.black) && m.pic == null
                Column(Modifier.clickable(role = Role.RadioButton) { m.choose(w); m.screen = Screen.HOME }) {
                    WallPicture(w, Modifier.fillMaxWidth().aspectRatio(411f / 960f).border(if (on) 3.dp else 1.dp, if (on) look.ink else look.line))
                    Say(w.label, 15.sp, Modifier.padding(top = 8.dp), if (on) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

/** Pick the apps that always stay on home. Pinned ones come first, in their order. */
@Composable
fun PinsScreen(m: PitchModel) {
    val look = LocalLook.current
    // The order is fixed while the page is open, so a name never moves under the finger that tapped it.
    val list = remember(m.installed) { m.pinned + m.installed.filter { it.key !in m.pins } }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Say("Pinned apps", 30.sp, weight = FontWeight.ExtraBold); Tap("Done") { m.back() } }
        Box(Modifier.fillMaxWidth().height(2.dp).background(look.ink))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list, key = { it.key }) { a ->
                val on = a.key in m.pins
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Checkbox) { m.pin(a) }, verticalAlignment = Alignment.CenterVertically) {
                    Say(a.label, 21.sp, Modifier.weight(1f), if (on) FontWeight.Bold else FontWeight.Light)
                    Say(if (on) "Pinned" else "Add", 15.sp, Modifier.padding(start = 16.dp), color = if (on) look.ink else look.sub)
                }
            }
        }
    }
}

/** Long press on any app. */
@Composable
fun AppMenu(m: PitchModel, desk: Desk, a: AppItem) {
    val look = LocalLook.current
    val close = { m.held = null }
    Dialog(close) {
        Column(Modifier.fillMaxWidth().background(look.line).padding(1.dp).background(look.page).padding(horizontal = 24.dp, vertical = 16.dp)) {
            Say(a.label, 25.sp, Modifier.padding(bottom = 8.dp), FontWeight.Bold, head = true)
            Tap(if (a.key in m.pins) "Unpin" else "Pin to home", Modifier.fillMaxWidth()) { close(); m.pin(a) }
            if (m.pins.indexOf(a.key) > 0) Tap("Move pin earlier", Modifier.fillMaxWidth()) { close(); m.pinEarlier(a) }
            Tap("App info", Modifier.fillMaxWidth()) { close(); m.apps.info(a) }
            Tap(if (a.key in m.off) "Show on home" else "Keep off home", Modifier.fillMaxWidth()) { close(); m.keepOff(a) }
            Tap("Uninstall", Modifier.fillMaxWidth()) { close(); desk.uninstall(a) }
            Tap("Cancel", Modifier.fillMaxWidth(), look.sub) { close() }
        }
    }
}
