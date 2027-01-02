package com.imtrinity94.pitch.ui

import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.Screen
import com.imtrinity94.pitch.core.Day
import com.imtrinity94.pitch.core.Sky
import com.imtrinity94.pitch.core.Tone
import com.imtrinity94.pitch.data.AppItem
import com.imtrinity94.pitch.data.Person
import com.imtrinity94.pitch.data.Player
import com.imtrinity94.pitch.data.WallName
import com.imtrinity94.pitch.data.YearLook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** What the screens ask the phone to do. */
interface Desk {
    fun open(a: AppItem)
    fun alarm(minuteOfDay: Int)
    fun clockApp()
    fun timer(minutes: Int)
    fun shade()
    fun lock()
    fun askLock()
    fun web(q: String)
    fun store(q: String)
    fun go(action: String)
    fun story(id: String, link: String)
    fun askUsage(); fun askNotes(); fun askHome(); fun appInfo()
    fun uninstall(a: AppItem)
    fun say(s: String)
    /** Choose a picture for the wallpaper. */
    fun askPicture()
    fun askContacts(); fun askMessages()
    /** A contact's card, a call ready to be placed, or a message to write. */
    fun card(p: Person)
    fun dial(number: String)
    fun write(address: String)
    fun version(): String
}

@Composable
fun HomeScreen(m: PitchModel, desk: Desk, wide: Boolean) {
    // One of the owner's pictures works with the black page and the white one alike: the text takes its ink from the picture.
    if (m.pic != null) CompositionLocalProvider(LocalLook provides OverPhoto) { Home(m, desk, wide) } else Home(m, desk, wide)
}

@Composable
private fun Home(m: PitchModel, desk: Desk, wide: Boolean) {
    val look = LocalLook.current
    val far = with(LocalDensity.current) { 48.dp.toPx() }
    val touch = LocalHapticFeedback.current
    var room by remember { mutableStateOf(IntSize.Zero) }
    val pic = m.pic
    val photo = rememberPhoto(pic, wide, room)
    val drawn = rememberWall(if (pic == null) m.wall(look.black) else WallName.NONE, wide)
    // Five icons side by side, and up to ten where the unfolded screen has the width.
    val across = if (wide) with(LocalDensity.current) { ((room.width.toDp() - 72.dp) / 60.dp).toInt() }.coerceIn(5, 10) else 5
    val wall: Ground? = if (pic != null) photo else drawn
    Box(
        Modifier.fillMaxSize().then(if (pic != null) Modifier.background(Color.Black) else Modifier).onSizeChanged { room = it }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { desk.lock() }, onLongPress = { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.openSettings() }) }
            .pointerInput(Unit) {
                // Seen before the app names see it, and acted on when the finger lifts, so a swipe that starts on an app never opens it.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    m.swiping = false
                    var mine = false; var by = Offset.Zero
                    try {
                        while (true) {
                            val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                            by = c.position - down.position
                            if (!m.swiping && by.getDistance() > viewConfiguration.touchSlop) {
                                m.swiping = true
                                // On a slow moment the long press can fire before the movement arrives.
                                m.held = null
                            }
                            if (!mine) {
                                if (c.isConsumed || (abs(by.x) > viewConfiguration.touchSlop && abs(by.x) >= abs(by.y))) break
                                mine = abs(by.y) > viewConfiguration.touchSlop
                            }
                            if (mine) c.consume()
                            if (!c.pressed) break
                        }
                        if (mine && by.y < -far) m.startSearch() else if (mine && by.y > far) desk.shade()
                        // Until the finger is up and the app names have seen it.
                        while (awaitPointerEvent(PointerEventPass.Final).changes.any { it.pressed }) Unit
                    } finally {
                        // Or Enter on a keyboard, which has no finger to put down, would open nothing after a swipe.
                        m.swiping = false
                    }
                }
            },
    ) {
        Column(Modifier.fillMaxSize().over(wall).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 28.dp, end = 28.dp, top = 14.dp)) {
            if (wide) BoxWithConstraints(Modifier.weight(1f)) { Row(Modifier.fillMaxSize(), Arrangement.spacedBy(48.dp)) {
                // Recent apps on the right and the usual ones on the left, once there is something recent and the height for it.
                val tall = this@BoxWithConstraints.maxHeight > 560.dp
                val split = tall && m.recent.isNotEmpty()
                Box(Modifier.weight(1f).clipToBounds()) {
                    Column { Top(m, desk, 26.sp); 
                        if (split) TodoAndUsual(m, desk, Modifier.weight(1f)) else Todo(m, if (tall) 4 else 2)
                        if (tall && m.year != YearLook.OFF) { if (!split) Box(Modifier.weight(1f)); YearPicture(m.year, m.now, Modifier.padding(top = 6.dp)) }
                    }
                }
                Lists(m, desk, Modifier.weight(1f), split)
            } } else {
                Top(m, desk); Todo(m, if (m.named.size > 2) 2 else 3); Lists(m, desk, Modifier.weight(1f), pairs = m.pairs)
            }
            if (m.docked.isNotEmpty()) Box(Modifier.height(dockHigh(m.docked.size, across)))
            Box(Modifier.fillMaxWidth().height(44.dp).clickable(role = Role.Button) { m.startSearch() }, Alignment.Center) { Say("Swipe up to search", 14.sp, weight = FontWeight.Medium, color = look.sub) }
        }
        // The icons lie on top of the picture with a panel of their own, so no wallpaper changes or hides them.
        if (m.docked.isNotEmpty()) Box(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 28.dp, end = 28.dp, bottom = 44.dp)) { Dock(m, desk, across) }
    }
}

/** One row of pinned icons is 68 high, and each further one adds 58. */
private fun dockHigh(icons: Int, across: Int) = 68.dp + 58.dp * ((icons - 1) / across)

/** Pinned apps as icons, [across] to a row, near the thumb, on a plain see-through panel in the page's colour. A number beside one is what waits there. */
@Composable
private fun Dock(m: PitchModel, desk: Desk, across: Int) {
    val apps = m.docked
    // Icons are drawn for the black or the white page, also when a photo gives the words above them another ink.
    val look = remember(m.blackPage) { Look(m.blackPage) }
    CompositionLocalProvider(LocalLook provides look) { Box(Modifier.fillMaxWidth(), Alignment.Center) {
        val rows = apps.chunked(across)
        Column(Modifier.widthIn(max = if (apps.size > 5 && across > 5) 76.dp * minOf(apps.size, across) else 460.dp).fillMaxWidth().height(dockHigh(apps.size, across)).background(look.page.copy(alpha = if (look.black) 0.65f else 0.7f), RoundedCornerShape(26.dp)).padding(horizontal = 8.dp, vertical = 6.dp), Arrangement.SpaceBetween) {
            rows.forEach { line ->
                Row(Modifier.fillMaxWidth(), if (rows.size > 1 || apps.size > 3) Arrangement.SpaceBetween else Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    line.forEach { a -> DockIcon(m, desk, a) }
                    // A second row that isn't full stays in line with the first.
                    if (rows.size > 1) repeat(across - line.size) { Box(Modifier.size(56.dp)) }
                }
            }
        }
    } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIcon(m: PitchModel, desk: Desk, a: AppItem) {
    val touch = LocalHapticFeedback.current
    val image by produceState(m.apps.iconNow(a.key), a.key, m.iconsAt) { value = m.apps.iconNow(a.key) ?: withContext(Dispatchers.IO) { m.apps.icon(a) } }
    val count = m.waiting[a.owner]?.count ?: 0
    Box(
        Modifier.size(56.dp).combinedClickable(role = Role.Button, onLongClickLabel = "Options", onLongClick = { if (!m.swiping) { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.held = a } }, onClick = { if (!m.swiping) desk.open(a) })
            .semantics { contentDescription = if (count > 0) "${a.label}, $count waiting" else a.label },
        Alignment.Center,
    ) {
        image?.let { Image(it, null, Modifier.size(42.dp)) }
        if (count > 0) Say(if (count > 99) "99" else "$count", 13.sp, Modifier.align(Alignment.TopEnd), FontWeight.Bold)
    }
}

private fun clock(at: Long, is24: Boolean, mark: Boolean) = SimpleDateFormat(if (is24) "HH:mm" else if (mark) "h:mm a" else "h:mm", Locale.getDefault()).format(Date(at)).let { if (mark) it.lowercase() else it }

private enum class Panel { NONE, TIMER, ALARM }

@Composable
private fun Top(m: PitchModel, desk: Desk, date: androidx.compose.ui.unit.TextUnit = 30.sp) {
    val look = LocalLook.current
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    var panel by remember(m.homePresses) { mutableStateOf(Panel.NONE) }
    var pick by remember { mutableStateOf(0) }
    var hours by remember { mutableStateOf(false) }
    val touch = LocalHapticFeedback.current
    HomeClock(m, Modifier.pointerInput(Unit) { detectTapGestures(onDoubleTap = { desk.lock() }, onLongPress = { if (!m.swiping) { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.openClock(true) } }) })
    DateLine(m, date)
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        when (panel) {
            Panel.NONE -> {
                val next = m.alarm
                val soon = next - m.now < 86_400_000L
                Tap(if (next == 0L) "Set alarm" else "Alarm " + (if (soon) "" else SimpleDateFormat("EEE ", Locale.getDefault()).format(Date(next))) + clock(next, is24, true)) {
                    // A new alarm starts at the time it is now, also when another one is already set.
                    Calendar.getInstance().let { pick = it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
                    hours = false; panel = Panel.ALARM
                }
                Tap(if (m.timerEnd > 0) "Timer ${countdown(m)}" else "Start timer", Modifier.padding(start = 20.dp)) { panel = Panel.TIMER }
                Say(Day.spent(m.screenTime), 15.sp, Modifier.weight(1f).padding(start = 12.dp), color = look.sub, italic = true, style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.End))
            }
            Panel.TIMER -> {
                listOf(5, 10, 15, 25, 45).forEach { n -> Choice("$n") { panel = Panel.NONE; desk.timer(n) } }
                Say("min", 15.sp, Modifier.padding(end = 14.dp), color = look.sub)
                Tap(if (m.timerEnd > 0) "Stop" else "Cancel", color = look.sub) { if (m.timerEnd > 0) m.stopTimer(); panel = Panel.NONE }
            }
            Panel.ALARM -> {
                // Plus and minus move the underlined part: single minutes, or whole hours.
                val move = { way: Int, count: Int -> pick = if (hours) Math.floorMod(pick + 60 * way, 1440) else Day.step(pick, if (count < 10) way else 5 * way) }
                val at = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, pick / 60); set(Calendar.MINUTE, pick % 60) }.time
                fun part(form: String) = SimpleDateFormat(form, Locale.getDefault()).format(at)
                Turn("\u2212", if (hours) "One hour earlier" else "One minute earlier") { move(-1, it) }
                Part(part(if (is24) "HH" else "h"), "Change the hour", hours, Alignment.CenterEnd) { hours = true }
                Say(":", 20.sp, Modifier.padding(horizontal = 1.dp), weight = FontWeight.SemiBold)
                Part(part("mm"), "Change the minutes", !hours, Alignment.CenterStart) { hours = false }
                if (!is24) Part(part("a").lowercase(), "Morning or afternoon", false, Alignment.Center) { pick = (pick + 720) % 1440 }
                Turn("+", if (hours) "One hour later" else "One minute later") { move(1, it) }
                Tap("Set", Modifier.padding(end = 14.dp)) { panel = Panel.NONE; desk.alarm(pick) }
                Tap("Clock", Modifier.weight(1f), color = look.sub) { panel = Panel.NONE; desk.clockApp() }
                Tap("Cancel", color = look.sub) { panel = Panel.NONE }
            }
        }
    }
    if (!m.skipSetup && (!m.usageAllowed || !m.notesAllowed || !m.isHome)) Tap("Finish setting up Pitch", color = look.ink) { m.openSettings() }
}

/** The weather as one small drawing, as tall as the capitals beside it and a little more. */
@Composable
private fun SkySign(sky: Sky, beside: androidx.compose.ui.unit.TextUnit) {
    val ink = LocalLook.current.ink
    val path = remember(sky) { PathParser().parsePathString(sky.drawing).toPath() }
    val side = with(androidx.compose.ui.platform.LocalDensity.current) { (beside * LocalType.current.headSize).toDp() } * 0.92f
    Canvas(Modifier.padding(end = 7.dp).size(side).semantics { contentDescription = sky.label }) {
        scale(size.width / 24f, Offset.Zero) { drawPath(path, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(1.9f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
    }
}

/** The date, with the weather beside it. The month is cut short when it would not fit. */
@Composable
private fun DateLine(m: PitchModel, size: androidx.compose.ui.unit.TextUnit) {
    val warm = m.degrees
    val at = Date(m.now)
    fun date(form: String) = SimpleDateFormat(form, Locale.getDefault()).format(at)
    androidx.compose.ui.layout.Layout({
        listOf("EEEE d MMMM", "EEEE d MMM", "EEE d MMM").forEach { Say(date(it), size, weight = FontWeight.Light, head = true) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (warm != null) m.sky?.let { SkySign(it, size) }
            if (warm != null) Say(warm, size, weight = FontWeight.Medium, head = true)
        }
    }, Modifier.fillMaxWidth().padding(top = 10.dp)) { parts, room ->
        val loose = room.copy(minWidth = 0)
        val w = parts[3].measure(loose)
        val gap = if (w.width == 0) 0 else 14.dp.roundToPx()
        val left = (room.maxWidth - gap - w.width).coerceAtLeast(0)
        val pick = parts.take(3).firstOrNull { it.maxIntrinsicWidth(room.maxHeight) <= left } ?: parts[2]
        val d = pick.measure(loose.copy(maxWidth = left))
        layout(room.maxWidth, maxOf(d.height, w.height)) { d.placeRelative(0, 0); w.placeRelative(d.width + gap, 0) }
    }
}

@Composable
private fun Choice(text: String, onClick: () -> Unit) = Box(Modifier.size(46.dp).clickable(role = Role.Button, onClick = onClick), Alignment.Center) { Say(text, 18.sp, weight = FontWeight.SemiBold) }

/** One part of the alarm's time. The line under it says that plus and minus move this part. */
@Composable
private fun Part(text: String, label: String, on: Boolean, side: Alignment, choose: () -> Unit) =
    Box(Modifier.fillMaxHeight().widthIn(min = 32.dp).clickable(role = Role.Button, onClickLabel = label, onClick = choose), side) {
        Say(text, 20.sp, weight = FontWeight.SemiBold, style = androidx.compose.ui.text.TextStyle(textDecoration = if (on) androidx.compose.ui.text.style.TextDecoration.Underline else null))
    }

/** A tap is one step. Held down it keeps going, and [step] is told how many steps came before. */
@Composable
private fun Turn(text: String, label: String, step: (Int) -> Unit) {
    val touched = remember { MutableInteractionSource() }
    val down by touched.collectIsPressedAsState()
    val go by rememberUpdatedState(step)
    var ran by remember { mutableStateOf(false) }
    LaunchedEffect(down) {
        if (!down) return@LaunchedEffect
        ran = false
        delay(450)
        ran = true
        var count = 0
        while (true) { go(count++); delay(150) }
    }
    Box(Modifier.size(40.dp, 46.dp).clickable(touched, LocalIndication.current, role = Role.Button, onClickLabel = label) { if (!ran) go(0); ran = false }, Alignment.Center) { Say(text, 18.sp, weight = FontWeight.SemiBold) }
}

/** Counts down by the second, and only while a timer runs. */
@Composable
private fun countdown(m: PitchModel): String {
    var t by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(m.timerEnd) {
        while (m.timerEnd > 0) {
            t = System.currentTimeMillis()
            val rest = m.timerEnd - t
            if (rest <= 0) { m.timerPassed(); break }
            delay((rest - 1) % 1000 + 2)
        }
    }
    return Day.left(m.timerEnd - t)
}

@Composable
private fun Todo(m: PitchModel, most: Int) {
    val look = LocalLook.current
    val open = m.todo.withIndex().filter { !it.value.second }
    val go = Modifier.fillMaxHeight().widthIn(min = 72.dp).clickable(role = Role.Button) { m.screen = Screen.TODO }
    Row(Modifier.fillMaxWidth().height(40.dp), Arrangement.SpaceBetween) {
        Box(go, Alignment.CenterStart) { Say("To do", 14.sp, color = look.sub) }
        Box(go, Alignment.CenterEnd) { Say(if (open.size > most) "${open.size - most} more" else "Add", 14.sp, color = look.sub) }
    }
    open.take(most).forEach { (i, t) -> Task(t.first, false, 18.sp, 40.dp) { if (!m.swiping) m.tickTodo(i) } }
}

@Composable
fun Task(text: String, done: Boolean, size: androidx.compose.ui.unit.TextUnit, height: androidx.compose.ui.unit.Dp, tick: () -> Unit) {
    val look = LocalLook.current
    val c = if (done) look.sub else look.ink
    Row(Modifier.fillMaxWidth().height(height).clickable(role = Role.Checkbox, onClickLabel = if (done) "Not finished" else "Finished", onClick = tick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(18.dp).border(if (done) 9.dp else 2.dp, c, CircleShape))
        Say(text, size, Modifier.padding(start = 12.dp), FontWeight.Medium, c, style = androidx.compose.ui.text.TextStyle(textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null))
    }
}

/** The left half of an unfolded page, below the clock: tasks, then the apps usually opened at this hour. Many tasks never push the apps out. */
@Composable
private fun TodoAndUsual(m: PitchModel, desk: Desk, modifier: Modifier) {
    val row = rowHeight()
    BoxWithConstraints(modifier.fillMaxWidth().clipToBounds()) {
        val usual = m.usual.filter { it.first !in m.recent.take(m.recents) }
        val least = if (usual.isEmpty()) 0.dp else 36.dp + row * minOf(3, usual.size)
        val most = ((maxHeight - 40.dp - least) / 40.dp).toInt().coerceIn(2, 6)
        val tasks = minOf(most, m.todo.count { !it.second })
        val apps = ((maxHeight - 40.dp - 40.dp * tasks - 36.dp) / row).toInt().coerceIn(0, 6)
        Column { Todo(m, most); Usual(m, desk, usual.take(apps), row) }
    }
}

@Composable
private fun rowHeight() = 44.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.4f)

@Composable
private fun Usual(m: PitchModel, desk: Desk, apps: List<Pair<AppItem, String>>, row: androidx.compose.ui.unit.Dp) {
    if (apps.isEmpty()) return
    UsualHeading(m)
    apps.forEach { (a, why) -> Line(m, desk, a, why, row) }
}

@Composable
private fun UsualHeading(m: PitchModel) {
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val hour = Calendar.getInstance().apply { timeInMillis = m.now }.get(Calendar.HOUR_OF_DAY)
    Heading("Usually around " + if (is24) "$hour:00" else "${(hour + 11) % 12 + 1} ${if (hour < 12) "am" else "pm"}")
}

/** The least that stays empty under the apps when they stand two to a row, for a double tap or a long press. */
private val FREE = 132.dp
private val FREE_LEAST = 88.dp

@Composable
private fun TwoByTwo(m: PitchModel, desk: Desk, apps: List<AppItem>, row: androidx.compose.ui.unit.Dp) = apps.chunked(2).forEach { pair ->
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
        pair.forEach { a -> Line(m, desk, a, "", row, Modifier.weight(1f), brief = true) }
        if (pair.size == 1) Box(Modifier.weight(1f))
    }
}

/** Pinned, recent and usual apps, two to a row, in [room] rows. What plays has a row of its own, as its buttons need the width. */
@Composable
private fun Pairs(m: PitchModel, desk: Desk, pinned: List<AppItem>, room: Int, row: androidx.compose.ui.unit.Dp) {
    val player = m.playing?.let { p -> m.installed.firstOrNull { it.owner == p.owner } }?.takeIf { it !in pinned }
    val (r, u) = Day.pairs(if (player == null) room else room - 1, m.recents)
    val recent = m.recent.filter { it != player }.take(r)
    val usual = m.usual.filter { it.first != player && it.first !in recent }.take(if (recent.isEmpty()) r + u else u)
    Column {
        if (pinned.isNotEmpty()) { Heading("Pinned"); TwoByTwo(m, desk, pinned, row) }
        if (player != null || recent.isNotEmpty()) Heading("Recent")
        if (player != null) Line(m, desk, player, "", row)
        TwoByTwo(m, desk, recent, row)
        if (usual.isNotEmpty()) { UsualHeading(m); TwoByTwo(m, desk, usual.map { it.first }, row) }
    }
}

@Composable
private fun Lists(m: PitchModel, desk: Desk, modifier: Modifier, split: Boolean = false, pairs: Boolean = false) {
    val row = rowHeight()
    BoxWithConstraints(modifier.fillMaxWidth().clipToBounds()) {
        val pinned = m.named
        if (pairs) {
            val left = maxHeight - (if (pinned.isEmpty()) 0.dp else 36.dp + row * ((pinned.size + 1) / 2))
            val rows = (m.recents + 1) / 2
            val room = ((left - 72.dp - FREE) / row).toInt()
            // Whoever asks for more than ten gets them before the usual apps, with a little less empty space.
            Pairs(m, desk, pinned, if (m.recents > 10 && room <= rows) ((left - 36.dp - FREE_LEAST) / row).toInt().coerceAtMost(rows) else room, row)
            return@BoxWithConstraints
        }
        // Two to a row, so they leave space for the lists below.
        val pinRows = (pinned.size + 1) / 2
        val taken = if (pinRows == 0) 0.dp else 36.dp + row * pinRows
        val space = ((maxHeight - 72.dp - taken) / row).toInt()
        val (r, u) = if (split) space.coerceIn(0, m.recents) to 0 else Day.share(space, m.recents)
        // Whatever plays is always on home, so it can be paused. If it is there already, nothing moves.
        val player = m.playing?.let { p -> m.installed.firstOrNull { it.owner == p.owner } }?.takeIf { p ->
            p !in pinned && p !in m.recent.take(r) && m.usual.filter { x -> x.first !in m.recent.take(r) }.take(u).none { it.first == p }
        }
        val recent = (listOfNotNull(player) + m.recent).take(r)
        val shown = recent.map { it.key }.toSet()
        // Rows the recent list leaves empty go to the usual apps.
        val usual = m.usual.filter { it.first.key !in shown }.take(if (recent.isEmpty()) u + r else u)
        Column {
            if (pinned.isNotEmpty()) {
                Heading("Pinned")
                TwoByTwo(m, desk, pinned, row)
            }
            // More than one list can hold go two to a row, without their time today.
            val all = m.recent.take(m.recents)
            if (split && all.size > space) {
                val plays = m.playing?.let { p -> m.installed.firstOrNull { it.owner == p.owner } }?.takeIf { it !in pinned }
                Heading("Recent")
                // What plays keeps a row of its own for its buttons.
                if (plays != null) Line(m, desk, plays, "", row)
                TwoByTwo(m, desk, (all - listOfNotNull(plays).toSet()).take((if (plays == null) space else space - 1).coerceAtLeast(0) * 2), row)
            }
            else if (recent.isNotEmpty()) { Heading("Recent"); recent.forEach { a -> Line(m, desk, a, m.spentOn(a).let { if (it.isEmpty()) "" else "$it today" }, row) } }
            Usual(m, desk, usual, row)
        }
    }
}

private const val PLAY = "M7 4l13 8-13 8z"
private const val PAUSE = "M6 4h4v16H6zM14 4h4v16h-4z"
private const val NEXT = "M4 4l11 8-11 8zM16 4h4v16h-4z"

@Composable
private fun Control(drawing: String, name: String, height: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val look = LocalLook.current
    val path = remember(drawing) { PathParser().parsePathString(drawing).toPath() }
    Box(Modifier.size(46.dp, height).clickable(role = Role.Button, onClickLabel = name, onClick = onClick).semantics { contentDescription = name }, Alignment.Center) {
        Canvas(Modifier.size(22.dp)) { scale(size.width / 24f, Offset.Zero) { drawPath(path, look.ink) } }
    }
}

@Composable
private fun Heading(text: String) = Box(Modifier.height(36.dp), Alignment.BottomStart) { Say(text, 14.sp, Modifier.padding(bottom = 5.dp), color = LocalLook.current.sub) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Line(m: PitchModel, desk: Desk, a: AppItem, info: String, height: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier.fillMaxWidth(), brief: Boolean = false) {
    val look = LocalLook.current
    val touch = LocalHapticFeedback.current
    val news = m.waiting[a.owner]
    val tint = m.tints[a.owner]
    val c = if (news != null && tint != null) Color(0xFF000000.toInt() or Tone.readable(tint, look.black)) else look.ink
    // Only the words belong to the app. The space beside them is the page's own, for a double tap or a long press.
    val press = Modifier.fillMaxHeight().combinedClickable(role = Role.Button, onLongClickLabel = "Options", onLongClick = { if (!m.swiping) { touch.performHapticFeedback(HapticFeedbackType.LongPress); m.held = a } }, onClick = { if (!m.swiping) desk.open(a) })
    Row(modifier.height(height), if (brief) Arrangement.Start else Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(Modifier.weight(1f, fill = false).then(press).widthIn(min = if (brief && news != null) 0.dp else 88.dp).padding(end = if (brief) 8.dp else 16.dp).wrapContentHeight()) {
            Say(a.label, if (brief) 21.sp else 24.sp, Modifier.alignByBaseline().weight(1f, fill = false), if (news != null) FontWeight.Bold else FontWeight.Light, c)
            val text = if (brief) "" else if (m.playing?.owner == a.owner && m.playing?.title?.isNotEmpty() == true) m.playing?.title.orEmpty() else if (news != null) (if (m.showText) news.text else "") else info
            if (text.isNotEmpty()) Say(text, 15.sp, Modifier.alignByBaseline().padding(start = 12.dp).weight(1f, fill = false), color = if (news != null) look.ink else look.sub, italic = true)
        }
        val playing = m.playing?.takeIf { it.owner == a.owner }
        if (playing != null) {
            Control(if (playing.on) PAUSE else PLAY, if (playing.on) "Pause" else "Play", height) { if (!m.swiping) Player.toggle() }
            Control(NEXT, "Next", height) { if (!m.swiping) Player.next() }
        } else if (news != null) Box(press.widthIn(min = if (brief) 28.dp else 40.dp), if (brief) Alignment.CenterStart else Alignment.CenterEnd) { Say("${news.count}\u202F", 18.sp, weight = FontWeight.Medium, color = c, italic = true) }
    }
}
