package com.imtrinity94.pitch

import android.app.Application
import android.content.pm.ShortcutInfo
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.text.format.DateFormat
import android.view.Display
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imtrinity94.pitch.core.Day
import com.imtrinity94.pitch.core.Hints
import com.imtrinity94.pitch.core.Launch
import com.imtrinity94.pitch.core.Pic
import com.imtrinity94.pitch.core.Ranker
import com.imtrinity94.pitch.core.Search
import com.imtrinity94.pitch.data.AppItem
import com.imtrinity94.pitch.data.AppLook
import com.imtrinity94.pitch.data.YearLook
import com.imtrinity94.pitch.data.Apps
import com.imtrinity94.pitch.data.Backdrop
import com.imtrinity94.pitch.data.ClockStyle
import com.imtrinity94.pitch.data.Letters
import com.imtrinity94.pitch.data.IconPack
import com.imtrinity94.pitch.data.LaunchLog
import com.imtrinity94.pitch.data.LockService
import com.imtrinity94.pitch.data.NoteService
import com.imtrinity94.pitch.data.PackInfo
import com.imtrinity94.pitch.data.Letter
import com.imtrinity94.pitch.data.Fetched
import com.imtrinity94.pitch.data.Paper
import com.imtrinity94.pitch.data.People
import com.imtrinity94.pitch.data.Person
import com.imtrinity94.pitch.data.Phone
import com.imtrinity94.pitch.data.Pictures
import com.imtrinity94.pitch.data.Player
import com.imtrinity94.pitch.data.Playing
import com.imtrinity94.pitch.data.Store
import com.imtrinity94.pitch.data.Story
import com.imtrinity94.pitch.data.Theme
import com.imtrinity94.pitch.data.Waiting
import com.imtrinity94.pitch.core.Sky
import com.imtrinity94.pitch.data.Air
import com.imtrinity94.pitch.data.Town
import com.imtrinity94.pitch.data.WallName
import com.imtrinity94.pitch.data.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId

/** As many icons as fit in the row without crowding. */
/** Pinned apps shown as icons. Any more are names, as a third row would take the space of the lists. */
private const val DOCK = 10

enum class Screen { HOME, APPS, TODO, SETTINGS, PINS, WALLS, CLOCK, FONTS, ADJUST, TOWN }

/** A place inside an app, such as one WhatsApp chat. */
data class Place(val name: String, val app: AppItem, val shortcut: ShortcutInfo)

class PitchModel(app: Application) : AndroidViewModel(app) {
    private val context get() = getApplication<Application>()
    val apps = Apps(app)
    private val store = Store(app)
    private val log = LaunchLog(app)
    private val lock = Mutex()

    var screen by mutableStateOf(Screen.HOME)
    var homePresses by mutableStateOf(0); private set
    /** The finger on home has moved, so whatever it started on must not be opened. */
    var swiping = false
    var held by mutableStateOf<AppItem?>(null)

    var now by mutableStateOf(System.currentTimeMillis()); private set
    var installed by mutableStateOf<List<AppItem>>(emptyList()); private set
    /** More than fit; home shows as many as there is room for. */
    var recent by mutableStateOf<List<AppItem>>(emptyList()); private set
    var usual by mutableStateOf<List<Pair<AppItem, String>>>(emptyList()); private set
    var spent by mutableStateOf<Map<String, Long>>(emptyMap()); private set
    var waiting by mutableStateOf<Map<String, Waiting>>(emptyMap()); private set
    /** What is playing, or was a moment ago. */
    var playing by mutableStateOf<Playing?>(null); private set
    /** Icon colours of apps that have had a notification, by owner. */
    var tints by mutableStateOf<Map<String, Int?>>(emptyMap()); private set
    var alarm by mutableStateOf(0L); private set
    var usageAllowed by mutableStateOf(true); private set
    var notesAllowed by mutableStateOf(true); private set
    var isHome by mutableStateOf(true)

    var theme by mutableStateOf(store.theme); private set
    var clock by mutableStateOf(store.clock); private set
    fun choose(v: ClockStyle) { clock = v; store.clock = v }
    var letters by mutableStateOf(store.letters); private set
    /** The clock follows, unless the owner gave it a font of its own. */
    fun choose(v: Letters) { if (clock.face == letters.face) choose(clock.copy(face = v.face)); letters = v; store.letters = v }
    var recents by mutableStateOf(store.recents); private set
    var pairs by mutableStateOf(store.pairs); private set
    var newDays by mutableStateOf(store.newDays); private set
    var town by mutableStateOf(store.town); private set
    var fahrenheit by mutableStateOf(store.fahrenheit); private set
    private var air by mutableStateOf(store.air)
    private var askedAt = 0L
    private var asking: Job? = null
    var year by mutableStateOf(store.year); private set
    var showText by mutableStateOf(store.showText); private set
    var pictures by mutableStateOf(store.pictures); private set
    var skipSetup by mutableStateOf(store.skipSetup); private set
    var wall by mutableStateOf(store.wall); private set
    var wallLight by mutableStateOf(store.wallLight); private set
    fun wall(black: Boolean) = if (black) wall else wallLight
    fun choose(v: WallName) { if (v.light) { wallLight = v; store.wallLight = v } else { wall = v; store.wall = v }; use(null) }

    var pics by mutableStateOf(store.pics); private set
    private var picId by mutableStateOf(store.pic)
    /** The owner's picture on home, or null when one of Pitch's own is there. */
    val pic: Pic? get() = pics.firstOrNull { it.id == picId }
    /** The picture being placed. */
    var placing by mutableStateOf<Pic?>(null); private set
    var adding by mutableStateOf(false); private set
    private fun use(p: Pic?) { picId = p?.id.orEmpty(); store.pic = picId }
    private fun savePics(v: List<Pic>) { pics = v; store.pics = v }
    fun place(p: Pic) { placing = p; screen = Screen.ADJUST }
    /** Copies the picture in and opens it for placing. It is only listed once it is used. */
    fun addPic(from: Uri, failed: () -> Unit) {
        if (adding) return
        adding = true
        viewModelScope.launch {
            val id = withContext(NonCancellable + Dispatchers.IO) { Pictures.add(context, from) }
            adding = false
            if (id == null) failed() else place(Pic(id))
        }
    }
    fun usePic(p: Pic) { savePics(if (pics.any { it.id == p.id }) pics.map { if (it.id == p.id) p else it } else listOf(p) + pics); use(p); placing = null; screen = Screen.HOME }
    fun removePic(p: Pic) {
        if (picId == p.id) use(null)
        savePics(pics.filter { it.id != p.id }); placing = null; screen = Screen.WALLS
        viewModelScope.launch(Dispatchers.IO) { Pictures.file(context, p.id).delete() }
    }
    fun stopPlacing() { val p = placing ?: return; if (pics.none { it.id == p.id }) removePic(p) else { placing = null; screen = Screen.WALLS } }
    var appLook by mutableStateOf(store.appLook); private set
    fun choose(v: AppLook) { appLook = v; store.appLook = v }
    var icons by mutableStateOf(store.icons); private set
    var packs by mutableStateOf<List<PackInfo>>(emptyList()); private set
    /** All apps in the order of their icons' colours. Ready before the list is first opened. */
    var byColour by mutableStateOf<List<AppItem>>(emptyList()); private set
    private var sorting: Job? = null
    fun useIcons(from: String) { store.icons = from; icons = from; dress(true) }
    var iconTint by mutableStateOf(store.iconTint); private set
    fun tintIcons(v: Boolean) { iconTint = v; store.iconTint = v; dress(true) }
    var symbolInk by mutableStateOf(store.symbolInk); private set
    fun inkSymbols(v: Boolean) { symbolInk = v; store.symbolInk = v; dress(true) }
    /** The icon pack in use is drawn in lines of one colour. */
    var linePack by mutableStateOf(false); private set
    var blackPage = store.theme == Theme.BLACK || (store.theme == Theme.PHONE && app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES); private set
    /** The page changed colour, so the icons are drawn again for it. */
    fun page(black: Boolean) { if (black != blackPage) { blackPage = black; dress(true) } }
    fun findPacks() { viewModelScope.launch { packs = withContext(Dispatchers.IO) { IconPack.installed(context) } } }
    private fun dress(change: Boolean) {
        val list = installed
        sorting?.cancel()
        sorting = viewModelScope.launch {
            // On the very first start, let home draw and settle before working through every icon.
            if (!change && !apps.knows(list)) delay(1500)
            byColour = withContext(Dispatchers.IO) {
                if (change) apps.use(store.icons, blackPage, store.iconTint, store.symbolInk, list)
                val new = !apps.knows(list)
                list.map { it to apps.order(it) }.sortedWith(compareBy({ it.second / 12 }, { it.first.label.lowercase() })).map { it.first }.also { if (new) apps.remember() }
            }
            linePack = apps.lines
            if (change) iconsAt++
            // One after another in the background, so the list opens with its symbols already there.
            withContext(Dispatchers.IO) { for (a in byColour) { ensureActive(); apps.icon(a) } }
        }
    }
    /** Goes up when the icons change, so pictures already on screen are drawn again. */
    var iconsAt by mutableStateOf(0); private set
    var off by mutableStateOf(store.off); private set
    var pins by mutableStateOf(store.pins); private set
    var lockAllowed by mutableStateOf(false); private set
    var todo by mutableStateOf(store.todo); private set
    var timerEnd by mutableStateOf(store.timerEnd); private set

    /** Null until read, or when the installed Hinge Times does not share. */
    var stories by mutableStateOf<List<Story>?>(null); private set
    var paperTheme by mutableStateOf(""); private set
    var paperInstalled by mutableStateOf(true); private set
    var paperRead by mutableStateOf(false); private set
    /** When The Hinge Times last fetched its sources, 0 if it doesn't say. */
    var paperAt by mutableStateOf(0L); private set
    var paperUpdating by mutableStateOf(false); private set
    /** How the last update went, until the page is opened again. */
    var paperNote by mutableStateOf(""); private set
    /** Goes up when an update brought new stories. */
    var paperFresh by mutableStateOf(0); private set

    private var launches: List<Launch> = emptyList()
    private var likely: Map<String, Double> = emptyMap()
    private var places: List<Place> = emptyList()
    private var loading: Job? = null
    private var first = true
    private var day = LocalDate.now()
    private var ranking: Job? = null

    init {
        viewModelScope.launch { NoteService.waiting.collect { waiting = it; colour() } }
        viewModelScope.launch { Player.now.collect { playing = it } }
        reload()
        // Read once now, so the page already has its own paper when it is first swiped to.
        openPaper()
    }
    private val watcher = apps.watch { pkg -> pkg?.let(apps::forget); reload() }
    override fun onCleared() { apps.unwatch(watcher); displays.unregisterDisplayListener(folds) }

    /** Kept while a page of Settings is open, so Back returns to the same row. */
    var settingsAt = ScrollState(0); private set
    private var clockFromHome = false

    fun openSettings() { settingsAt = ScrollState(0); screen = Screen.SETTINGS }
    fun openClock(fromHome: Boolean) { clockFromHome = fromHome; screen = Screen.CLOCK }

    /** One step out: a page of Settings goes back to Settings, everything else to home. */
    fun back() {
        when (screen) {
            Screen.ADJUST -> stopPlacing()
            Screen.WALLS, Screen.FONTS, Screen.PINS, Screen.TOWN -> screen = Screen.SETTINGS
            Screen.CLOCK -> screen = if (clockFromHome) Screen.HOME else Screen.SETTINGS
            else -> screen = Screen.HOME
        }
    }

    fun homePressed() { if (screen == Screen.ADJUST) stopPlacing(); screen = Screen.HOME; held = null; homePresses++ }

    /** Home came into view. The order changes only here, so apps never move under a finger. */
    fun appear() {
        usageAllowed = Phone.usageAllowed(context)
        notesAllowed = NoteService.allowed(context)
        lockAllowed = LockService.allowed(context)
        findable()
        NoteService.nudge(context)
        timerEnd = store.timerEnd
        // Android forgets timers when the phone restarts, so set a running one again.
        if (timerEnd > System.currentTimeMillis()) Phone.startTimer(context, timerEnd)
        tick()
        rank()
    }

    /** Runs when the minute changes while home is showing. */
    fun tick() {
        now = System.currentTimeMillis()
        alarm = Phone.nextAlarm(context)
        Player.refresh()
        weather()
        if (timerEnd in 1..now) { timerEnd = 0 }
        LocalDate.now().let { if (it != day) { day = it; if (apps.newDay(installed)) iconsAt++ } }
    }

    private fun reload() {
        loading?.cancel()
        loading = viewModelScope.launch { installed = withContext(Dispatchers.IO) { apps.load().also { l -> if (first) { first = false; apps.use(store.icons, blackPage, store.iconTint, store.symbolInk, l); apps.remembered() } } }; colour(); dress(false); rank() }
    }

    private fun colour() {
        val need = waiting.keys.filter { it !in tints }
        if (need.isEmpty() || installed.isEmpty()) return
        viewModelScope.launch {
            val got = withContext(Dispatchers.IO) { need.mapNotNull { k -> installed.firstOrNull { it.owner == k }?.let { k to apps.tint(it) } }.toMap() }
            tints = tints + got
        }
    }

    private class Read(val launches: List<Launch>, val spent: Map<String, Long>)

    /** Copies new phone usage into the log and works out today's screen time. */
    private suspend fun read(list: List<AppItem>, time: Long): Read = withContext(NonCancellable + Dispatchers.IO) {
        lock.withLock {
            val oldest = time - Ranker.KEEP_DAYS * 86_400_000L
            val midnight = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (!Phone.usageAllowed(context)) return@withLock Read(log.read(oldest), emptyMap())
            val first = list.filter { it.user == Process.myUserHandle() }.groupBy { it.pkg }.mapValues { it.value.first().key }
            val seen = store.usageAt
            val from = if (seen == 0L) time - 10 * 86_400_000L else minOf(seen, midnight - 3 * 3_600_000L)
            val steps = apps.steps(from, time)
            val new = Day.openings(steps, seen).mapNotNull { (p, at) -> first[p]?.let { Launch(it, at) } }
            // The phone's record replaces what Pitch had noted for the same apps before it was allowed to read it.
            if (seen == 0L) { val own = first.values.toSet(); log.replace(log.read(oldest).filter { it.key !in own }) }
            log.add(new)
            if (steps.isNotEmpty()) store.usageAt = maxOf(seen, steps.last().at)
            Read(log.read(oldest), Day.screenTime(steps, midnight, time).filterKeys { it in first })
        }
    }

    private fun rank() {
        val list = installed
        if (list.isEmpty()) return
        val time = System.currentTimeMillis()
        ranking?.cancel()
        ranking = viewModelScope.launch {
            val got = read(list, time)
            launches = got.launches; spent = got.spent
            arrange(list, time)
        }
    }

    private suspend fun arrange(list: List<AppItem>, time: Long) {
        val byKey = list.associateBy { it.key }
        val shown = byKey.keys - off - pins.toSet()
        val zone = ZoneId.systemDefault()
        val unread = list.mapNotNull { a -> waiting[a.owner]?.let { a.key to it.count } }.toMap()
        val is24 = DateFormat.is24HourFormat(context)
        val audio = if (Phone.earbuds(context)) list.filter { it.audio }.map { it.key }.toSet() else emptySet()
        val starters = STARTERS.mapNotNull { s -> list.firstOrNull { it.pkg in s }?.key }
        val l = launches
        val (a, b) = withContext(Dispatchers.Default) {
            likely = Ranker.scores(l, time, zone)
            val r = Day.recent(l, shown, 15)
            // Enough to fill the page whatever share the recent apps take; home drops the ones already shown.
            r to Ranker.rank(l, shown, Hints(unread = unread, audio = audio, starters = starters), time, zone, 18) { h -> if (is24) "$h:00" else "${(h + 11) % 12 + 1} ${if (h < 12) "am" else "pm"}" }
        }
        recent = a.mapNotNull { byKey[it] }
        usual = b.mapNotNull { r -> byKey[r.key]?.let { it to if (r.why.startsWith("Often") || r.why.startsWith("Ear")) r.why.replaceFirstChar(Char::lowercase) else "" } }
    }
    private fun arrange() { viewModelScope.launch { arrange(installed, System.currentTimeMillis()) } }

    val screenTime: Long get() = spent.values.sum()
    fun spentOn(a: AppItem): String = if (a.user == Process.myUserHandle()) Day.spent(spent[a.pkg] ?: 0) else ""

    fun open(a: AppItem): Boolean {
        val ok = apps.open(a)
        if (ok) learn(a) else reload()
        return ok
    }
    /** The last four apps found by typing. An app that is gone gives up its place. */
    private var searchedKeys by mutableStateOf(store.searched)
    val searched: List<AppItem> get() = searchedKeys.mapNotNull { k -> installed.firstOrNull { it.key == k } }.take(4)
    fun openFound(a: AppItem) { searchedKeys = (listOf(a.key) + (searchedKeys - a.key)).take(8); store.searched = searchedKeys }
    fun clearSearched() { searchedKeys = emptyList(); store.searched = searchedKeys }

    fun open(p: Place): Boolean = apps.open(p.shortcut).also { if (it) learn(p.app) }

    /** The phone's own record covers this already when Pitch may read it, except for other profiles. */
    private fun learn(a: AppItem) {
        if (usageAllowed && a.user == Process.myUserHandle()) return
        val l = Launch(a.key, System.currentTimeMillis())
        viewModelScope.launch(NonCancellable + Dispatchers.IO) { lock.withLock { log.add(listOf(l)) } }
    }

    fun startSearch() {
        screen = Screen.APPS
        viewModelScope.launch { people = withContext(Dispatchers.IO) { People.contacts(context) } }
        viewModelScope.launch {
            places = withContext(Dispatchers.IO) {
                val mine = installed.filter { it.user == Process.myUserHandle() }.associateBy { it.pkg }
                apps.shortcuts().mapNotNull { s ->
                    val name = (s.longLabel ?: s.shortLabel)?.toString()?.trim().orEmpty()
                    mine[s.`package`]?.let { if (name.isEmpty()) null else Place(name, it, s) }
                }
            }
        }
    }
    private var people by mutableStateOf<List<Person>>(emptyList())
    var contactsAllowed by mutableStateOf(false); private set
    var messagesAllowed by mutableStateOf(false); private set
    private fun findable() { contactsAllowed = People.mayContacts(context); messagesAllowed = People.mayMessages(context) }
    fun findPeople(q: String): List<Person> {
        val digits = q.filter { it.isDigit() }
        return if (digits.length >= 4 && q.none { it.isLetter() }) people.filter { p -> p.number.filter { it.isDigit() }.contains(digits) }.take(3)
        else Search.find(people, { it.name }, { if (it.number.isEmpty()) 0.0 else 1.0 }) { Search.text(it, q) }.take(3)
    }
    private val smsApp by lazy { android.provider.Telephony.Sms.getDefaultSmsPackage(context) }
    suspend fun findMessages(q: String): List<Letter> = withContext(Dispatchers.IO) { People.messages(context, q, people) }
    /** Notifications still waiting, in any app, whose text holds what is typed. */
    fun findWaiting(q: String): List<Pair<AppItem, String>> = if (q.length < 3) emptyList() else waiting.filterValues { Search.fold(it.text).contains(Search.fold(q)) }
        // An SMS is found among the messages already.
        .mapNotNull { (k, w) -> installed.firstOrNull { it.owner == k && !(messagesAllowed && it.pkg == smsApp) }?.let { it to Search.around(w.text, q) } }.take(3)

    fun find(q: String): List<AppItem> = Search.find(installed, { it.label }, { likely[it.key] ?: 0.0 }) { Search.text(it, q) }
    fun findPlaces(q: String): List<Place> = Search.find(places, { it.name }, { likely[it.app.key] ?: 0.0 }) { Search.text(it, q) }.take(4)

    fun choose(v: Theme) { theme = v; store.theme = v }
    fun recents(n: Int) { recents = n.coerceIn(5, 15); store.recents = recents; pairs = store.pairs }
    fun markNew(days: Int) { newDays = days.coerceIn(0, 99); store.newDays = newDays }
    fun isNew(a: AppItem) = Day.isNew(a.since, apps.here, now, newDays)
    fun inPairs(on: Boolean) { pairs = on; store.pairs = on }
    fun inFahrenheit(on: Boolean) { fahrenheit = on; store.fahrenheit = on }
    fun choose(t: Town?) { town = t; store.town = t; air = null; store.air = null; askedAt = 0; asking?.cancel(); weather() }

    /** What it is like outside, or null when that is not known or older than three hours. */
    private val fresh: Air? get() = air?.takeIf { town != null && now - it.at in -60_000L..3 * 3_600_000L }
    val sky: Sky? get() = fresh?.sky
    /** The temperature in the owner's degrees. */
    val degrees: String? get() = fresh?.let { "${Math.round(if (fahrenheit) it.celsius * 1.8f + 32 else it.celsius)}\u00B0" }
    /** Asks again half an hour after the last answer, or five minutes after a failure. Only while Pitch is on screen. */
    private fun weather() {
        val t = town ?: return
        val time = System.currentTimeMillis()
        if (asking?.isActive == true || time - askedAt < 300_000 || time - (air?.at ?: 0L) < 1_800_000) return
        askedAt = time
        asking = viewModelScope.launch { withContext(Dispatchers.IO) { Weather.now(t) }?.let { a -> if (town == t) { now = a.at; air = a; store.air = a } } }
    }
    fun choose(v: YearLook) { year = v; store.year = v }
    fun toggleText() { showText = !showText; store.showText = showText }
    fun togglePictures() { pictures = !pictures; store.pictures = pictures }
    fun toggleSetup() { skipSetup = !skipSetup; store.skipSetup = skipSetup }
    fun keepOff(a: AppItem) { off = if (a.key in off) off - a.key else off + a.key; store.off = off; arrange() }

    /** An uninstalled app is skipped but keeps its place in case it returns. */
    val pinned: List<AppItem> get() = pins.mapNotNull { k -> installed.firstOrNull { it.key == k } }
    var pinIcons by mutableStateOf(store.pinIcons); private set
    fun iconPins(v: Boolean) { pinIcons = v; store.pinIcons = v }
    /** Pinned apps in the row of icons, and those listed by name. */
    val docked: List<AppItem> get() = if (pinIcons) pinned.take(DOCK) else emptyList()
    val named: List<AppItem> get() = if (pinIcons) pinned.drop(DOCK) else pinned
    private fun savePins(v: List<String>) { pins = v; store.pins = v; arrange() }
    fun pin(a: AppItem) = savePins(if (a.key in pins) pins - a.key else pins + a.key)
    fun pinEarlier(a: AppItem) { val i = pins.indexOf(a.key); if (i > 0) savePins(pins.toMutableList().apply { add(i - 1, removeAt(i)) }) }

    var plain by mutableStateOf(store.plain); private set
    fun togglePlain() { plain = !plain; store.plain = plain; store.painted = emptySet() }

    var whole by mutableStateOf(store.whole); private set
    fun toggleWhole() { whole = !whole; store.whole = whole; store.painted = emptySet(); store.hung = "" }

    /** One at a time and in order, so the last choice is the one that stays. */
    private val painter = Dispatchers.IO.limitedParallelism(1)
    /** Runs once for each look and screen, so a wallpaper the owner picks later is left alone. */
    fun backdrop(black: Boolean, wide: Boolean) {
        if (whole) { everywhere(black); return }
        if (!plain || !isHome) return
        val colour = if (black) "black" else "white"
        val key = "$colour ${if (wide) "inner" else "cover"}"
        viewModelScope.launch(painter) {
            val done = store.painted.filter { it.startsWith("$colour ") }.toSet()
            if (key !in done && Backdrop.plain(context, black)) store.painted = done + key
        }
    }

    /**
     * A foldable has two screens of different shapes but one wallpaper, and the one for the big screen is zoomed in on the small one.
     * So each fold puts the right one back, unless the owner has picked another wallpaper since.
     */
    private fun everywhere(black: Boolean) {
        val shown = pic; val drawn = wall(black)
        val look = "whole " + (shown?.line() ?: "$drawn ${if (black) "black" else "white"}")
        viewModelScope.launch(painter) {
            val at = Backdrop.screen(context)
            val key = "$look ${if (at.third) "inner" else "cover"}"
            if (!whole || key == store.hung) return@launch
            val again = store.painted.any { it.startsWith("$look ") }
            val ours = store.hungIds
            if (again && ours.isNotEmpty() && !ours.containsAll(Backdrop.ids(context))) return@launch
            if (Backdrop.whole(context, shown, drawn, black, at)) {
                store.painted = setOf(key); store.hung = key
                store.hungIds = (ours + Backdrop.ids(context)).sortedBy { it.toIntOrNull() ?: 0 }.takeLast(12).toSet()
            }
        }
    }

    /** Folding while the phone is locked doesn't bring Pitch to the screen, so it listens for the change itself. */
    private val displays = context.getSystemService(DisplayManager::class.java)
    private var folding: Job? = null
    private val folds = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {}
        override fun onDisplayRemoved(id: Int) {}
        override fun onDisplayChanged(id: Int) {
            if (!whole || id != Display.DEFAULT_DISPLAY) return
            folding?.cancel(); folding = viewModelScope.launch { delay(400); everywhere(blackPage) }
        }
    }
    init { displays.registerDisplayListener(folds, Handler(Looper.getMainLooper())) }

    fun startTimer(minutes: Int) { timerEnd = System.currentTimeMillis() + minutes * 60_000L; store.timerEnd = timerEnd; Phone.startTimer(context, timerEnd) }
    fun stopTimer() { timerEnd = 0; store.timerEnd = 0; Phone.stopTimer(context) }
    fun timerPassed() { timerEnd = 0 }

    private fun save(v: List<Pair<String, Boolean>>) { todo = v; store.todo = v }
    fun addTodo(s: String) { if (s.isNotBlank()) save(listOf(s.trim() to false) + todo) }
    fun tickTodo(i: Int) = save(todo.mapIndexed { j, t -> if (i == j) t.first to !t.second else t })
    fun clearDone() = save(todo.filter { !it.second })

    fun openPaper() {
        if (!paperUpdating) paperNote = ""
        viewModelScope.launch { readPaper() }
    }

    private suspend fun readPaper() {
        val (there, edition) = withContext(Dispatchers.IO) { Paper.installed(context) to Paper.read(context) }
        paperInstalled = there; stories = edition?.stories; paperTheme = edition?.theme.orEmpty(); paperAt = edition?.updated ?: 0L
        paperRead = true
    }

    /** Pulling the headlines down, or the Update button. The Hinge Times does the fetching and doesn't open. */
    fun updatePaper() {
        if (paperUpdating || !paperInstalled) return
        paperUpdating = true; paperNote = ""
        viewModelScope.launch {
            // The question to the other app can't be called off, so it is left behind when it takes too long.
            val asked = viewModelScope.async(Dispatchers.IO) { Paper.update(context) }
            val answer = withTimeoutOrNull(60_000) { asked.await() }
            val before = paperAt; val had = stories.orEmpty().map { it.id }.toSet()
            readPaper()
            var got = answer?.getOrNull()
            if (got?.late == true) {
                // Slow sources: look again for a minute while that app finishes.
                for (i in 1..12) { if (paperAt > before) break; delay(5_000); readPaper() }
                if (paperAt > before) got = Fetched(stories.orEmpty().count { it.id !in had }, 0, got.feeds)
            }
            paperNote = when {
                answer == null || answer.isFailure -> "Couldn't update. Try again in a moment"
                got == null -> "To update from here, get the newest Hinge Times"
                got.feeds == 0 -> "No sources yet. Add some in The Hinge Times"
                got.failed >= got.feeds -> "Couldn't update. Are you online?"
                else -> (if (got.fresh == 0) "No new stories" else if (got.fresh == 1) "1 new story" else "${got.fresh} new stories") + if (got.failed > 0) ", ${got.failed} of ${got.feeds} sources not reached" else ""
            }
            if ((got?.fresh ?: 0) > 0) paperFresh++
            paperUpdating = false
        }
    }

    private companion object {
        /** Sensible apps for the first day, before anything is learnt. */
        val STARTERS = listOf(
            setOf("com.whatsapp"), setOf("com.samsung.android.dialer", "com.google.android.dialer"), setOf("com.sec.android.app.camera", "com.google.android.GoogleCamera"),
            setOf("com.google.android.gm"), setOf("com.android.chrome", "com.sec.android.app.sbrowser"), setOf("com.google.android.youtube"), setOf("com.google.android.apps.maps"),
            setOf("com.sec.android.gallery3d", "com.google.android.apps.photos"), setOf("com.samsung.android.messaging", "com.google.android.apps.messaging"), setOf("com.android.settings"),
        )
    }
}
