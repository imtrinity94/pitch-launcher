package com.imtrinity94.pitch

import android.os.SystemClock
import android.os.Looper
import android.os.Handler
import android.database.ContentObserver
import android.app.WallpaperManager
import android.Manifest
import android.annotation.SuppressLint
import android.app.SearchManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.imtrinity94.pitch.data.AppItem
import com.imtrinity94.pitch.data.LockService
import com.imtrinity94.pitch.data.NoteService
import com.imtrinity94.pitch.data.Paper
import com.imtrinity94.pitch.data.Person
import com.imtrinity94.pitch.data.Phone
import com.imtrinity94.pitch.data.Theme
import com.imtrinity94.pitch.ui.AdjustScreen
import com.imtrinity94.pitch.ui.AppMenu
import com.imtrinity94.pitch.ui.AppsScreen
import com.imtrinity94.pitch.ui.ClockScreen
import com.imtrinity94.pitch.ui.Desk
import com.imtrinity94.pitch.ui.FeedPage
import com.imtrinity94.pitch.ui.HomeScreen
import com.imtrinity94.pitch.ui.FontsScreen
import com.imtrinity94.pitch.ui.LocalLook
import com.imtrinity94.pitch.ui.LocalType
import com.imtrinity94.pitch.ui.Look
import com.imtrinity94.pitch.ui.PinsScreen
import com.imtrinity94.pitch.ui.Press
import com.imtrinity94.pitch.ui.SettingsScreen
import com.imtrinity94.pitch.ui.TodoScreen
import com.imtrinity94.pitch.ui.TownScreen
import com.imtrinity94.pitch.ui.WallsScreen
import com.imtrinity94.pitch.ui.type
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), Desk {
    private val m: PitchModel by viewModels()
    private var wanted = 0
    private val back = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { appear() }
    private val notify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) say("Without notifications the timer runs but can't ring")
        if (wanted > 0) m.startTimer(wanted)
        wanted = 0
    }

    private val picture = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { from ->
        if (from != null) m.addPic(from) { say("That picture could not be read") }
    }
    private var wants = ""
    private val read = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        // Android stops asking after two refusals, and holds this back for apps from outside a store.
        if (!ok && !shouldShowRequestPermissionRationale(wants)) { say("Allow it under Permissions"); appInfo() }
        appear()
    }
    private fun ask(p: String) { if (checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) appInfo() else { wants = p; read.launch(p) } }
    override fun askContacts() = ask(Manifest.permission.READ_CONTACTS)
    override fun askMessages() = ask(Manifest.permission.READ_SMS)
    override fun card(p: Person) { if (!start(Intent(Intent.ACTION_VIEW, p.card))) say("${p.name} could not be opened") }
    override fun dial(number: String) { if (!start(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))) say("No phone app found") }
    override fun write(address: String) {
        if (start(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", address, null)))) return
        val app = Telephony.Sms.getDefaultSmsPackage(this)?.let { packageManager.getLaunchIntentForPackage(it) }
        if (app == null || !start(app)) say("No messages app found")
    }
    override fun askPicture() { if (runCatching { picture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.isFailure) say("No picture chooser found") }

    override fun onCreate(savedInstanceState: Bundle?) {
        // As in The Hinge Times: a light theme for both pages, and the right colour asked for before the window exists. Pitch used
        // to begin with white icons and make its window anew on a switch, and some Samsung phones then stayed white on white.
        setTheme(if (m.blackPage) R.style.Theme_Pitch else R.style.Theme_Pitch_White)
        darkIcons = !m.blackPage && !(m.pic != null && m.screen == Screen.HOME)
        icons()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        setContent {
            val dark = isSystemInDarkTheme()
            val look = remember(m.theme, dark) { Look(m.theme == Theme.BLACK || (m.theme == Theme.PHONE && dark)) }
            LaunchedEffect(look.black) { m.page(look.black) }
            LaunchedEffect(look) { window.setBackgroundDrawable(ColorDrawable(if (look.black) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())) }
            LaunchedEffect(Unit) {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    appear()
                    while (true) { delay(60_000 - System.currentTimeMillis() % 60_000 + 50); m.tick() }
                }
            }
            BoxWithConstraints(Modifier.fillMaxSize().background(look.page)) {
                val wide = maxWidth >= 600.dp
                LaunchedEffect(look.black, wide, m.isHome, m.plain, m.whole, m.pic, m.wall(look.black)) { m.backdrop(look.black, wide) }
                // Left to right: The Hinge Times, home.
                val pager = rememberPagerState(1) { 2 }
                val scope = rememberCoroutineScope()
                // Over the owner's picture the top bar is black, whatever the colour of the page.
                val onPicture = m.screen == Screen.ADJUST || (m.screen == Screen.HOME && pager.currentPage == 1 && m.pic != null)
                SideEffect { val was = darkIcons; darkIcons = !onPicture && !look.black; if (darkIcons != was) askAgain() else if (again?.isActive != true) icons() }
                LaunchedEffect(m.papered) { if (m.papered > 0) askAgain() }
                LaunchedEffect(m.homePresses) { if (pager.currentPage != 1) pager.animateScrollToPage(1) }
                // Nothing lies behind a home screen, so Back only closes what is open.
                BackHandler { if (m.screen != Screen.HOME) m.back() else scope.launch { pager.animateScrollToPage(1) } }
                CompositionLocalProvider(LocalLook provides look, LocalType provides m.letters.type, LocalIndication provides Press) {
                    when (m.screen) {
                        Screen.APPS -> AppsScreen(m, this@MainActivity, wide)
                        Screen.WALLS -> WallsScreen(m, this@MainActivity, wide)
                        Screen.CLOCK -> ClockScreen(m, wide)
                        Screen.FONTS -> FontsScreen(m, wide)
                        Screen.ADJUST -> AdjustScreen(m, wide)
                        Screen.PINS -> PinsScreen(m)
                        Screen.TOWN -> TownScreen(m, this@MainActivity)
                        Screen.TODO -> TodoScreen(m)
                        Screen.SETTINGS -> SettingsScreen(m, this@MainActivity)
                        Screen.HOME -> HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                            if (page == 0) FeedPage(m, this@MainActivity, wide, pager.settledPage == 0) else HomeScreen(m, this@MainActivity, wide)
                        }
                    }
                    m.held?.let { AppMenu(m, this@MainActivity, it) }
                }
            }
        }
    }

    /** White icons on black, black icons on white. Set again on every return, as some phones forget it behind other apps. */
    private var darkIcons = false
    @Suppress("DEPRECATION")
    private fun icons() {
        // Android 15 and newer ignore this colour, but some phones still pick their icons by it.
        val top = if (darkIcons) android.graphics.Color.WHITE else android.graphics.Color.BLACK
        val none = android.graphics.Color.TRANSPARENT
        if (darkIcons) enableEdgeToEdge(SystemBarStyle.light(top, top), SystemBarStyle.light(none, none)) else enableEdgeToEdge(SystemBarStyle.dark(top), SystemBarStyle.dark(none))
    }
    private var again: Job? = null

    /**
     * Asking for dark icons when they were already asked for sends nothing, so a phone that lost them behind another app never
     * hears of it. Asking for white ones for a moment first makes the second ask count. White on white, that moment is not seen.
     */
    private fun askAgain() {
        icons()
        again?.cancel()
        if (!darkIcons) return
        again = lifecycleScope.launch {
            for (wait in longArrayOf(250, 2500)) {
                delay(wait)
                if (!darkIcons) return@launch
                try {
                    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
                    delay(60)
                } finally { icons() }
            }
        }
    }
    /**
     * Some phones judge the top bar's colour by the phone's wallpaper as well, and do so some seconds after it changed. A switch
     * between black and white changes that wallpaper, so the page's colour is asked for again whenever they have judged.
     */
    private fun judged() {
        val now = SystemClock.elapsedRealtime()
        judgements.removeAll { now - it > 60_000 }
        // Should a phone judge again because it was asked, this ends it.
        if (judgements.size >= 6) return
        judgements.add(now); askAgain()
    }
    private val judgements = mutableListOf<Long>()
    private val colours by lazy { WallpaperManager.OnColorsChangedListener { _, _ -> judged() } }
    private val samsung = object : ContentObserver(Handler(Looper.getMainLooper())) { override fun onChange(selfChange: Boolean) = judged() }
    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= 27) runCatching { WallpaperManager.getInstance(this).addOnColorsChangedListener(colours, Handler(Looper.getMainLooper())) }
        for (name in listOf("need_dark_statusbar", "need_dark_font")) runCatching { contentResolver.registerContentObserver(Settings.System.getUriFor(name), false, samsung) }
    }
    override fun onStop() {
        if (Build.VERSION.SDK_INT >= 27) runCatching { WallpaperManager.getInstance(this).removeOnColorsChangedListener(colours) }
        runCatching { contentResolver.unregisterContentObserver(samsung) }
        super.onStop()
    }
    override fun onResume() { super.onResume(); askAgain() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) askAgain() }

    private fun appear() { m.isHome = isDefaultHome(); m.appear() }

    /** The Home button while already home. */
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); m.homePressed() }

    private fun start(i: Intent): Boolean = runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    override fun open(a: AppItem) { if (m.open(a)) m.screen = Screen.HOME else say("${a.label} could not be opened") }

    override fun alarm(minuteOfDay: Int) {
        // The phone's own clock app keeps and rings the alarm.
        val i = Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, minuteOfDay / 60).putExtra(AlarmClock.EXTRA_MINUTES, minuteOfDay % 60).putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        if (!start(i)) { say("No clock app took the alarm"); return }
        // The clock app needs a moment before the phone knows of the alarm.
        lifecycleScope.launch { repeat(5) { delay(600); m.tick() } }
    }
    override fun clockApp() { if (!start(Intent(AlarmClock.ACTION_SHOW_ALARMS))) say("No clock app found") }

    override fun timer(minutes: Int) { if (Phone.mayNotify(this)) m.startTimer(minutes) else { wanted = minutes; notify.launch(Manifest.permission.POST_NOTIFICATIONS) } }

    /** There is no public call for this. If a phone refuses, nothing happens. */
    @SuppressLint("WrongConstant", "PrivateApi")
    override fun shade() { runCatching { Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(getSystemService("statusbar")) } }

    override fun lock() {
        // Quiet when it was never set up: a stray double tap should not open settings.
        if (m.lockAllowed && !LockService.lock()) say("Double tap to lock is restarting. Try again in a moment")
    }
    override fun askLock() { if (LockService.supported) runCatching { back.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } else say("This needs Android 9 or later") }

    override fun web(q: String) { if (!start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)) && !start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))) say("No browser found") }
    override fun store(q: String) { if (!start(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?c=apps&q=" + Uri.encode(q))))) say("No app store found") }
    override fun go(action: String) { if (!start(Intent(action))) start(Intent(Settings.ACTION_SETTINGS)) }

    override fun story(id: String, link: String) {
        val paper = packageManager.getLaunchIntentForPackage(Paper.APP)?.putExtra("open_story", id)
        if (paper != null && start(paper)) return
        if (!link.startsWith("http") || !start(Intent(Intent.ACTION_VIEW, Uri.parse(link)))) say("That story could not be opened")
    }

    override fun askUsage() {
        val mine = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.fromParts("package", packageName, null))
        if (runCatching { back.launch(mine) }.isFailure) runCatching { back.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
    }
    override fun askNotes() {
        val mine = Intent("android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS").putExtra("android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME", ComponentName(this, NoteService::class.java).flattenToString())
        if (Build.VERSION.SDK_INT < 30 || runCatching { back.launch(mine) }.isFailure) runCatching { back.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }
    override fun askHome() {
        if (!m.isHome && Build.VERSION.SDK_INT >= 29) {
            val roles = getSystemService(RoleManager::class.java)
            if (roles.isRoleAvailable(RoleManager.ROLE_HOME) && runCatching { back.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)) }.isSuccess) return
        }
        runCatching { back.launch(Intent(Settings.ACTION_HOME_SETTINGS)) }
    }
    override fun appInfo() { runCatching { back.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) } }
    private fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= 29) return getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
        return packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
    }

    override fun uninstall(a: AppItem) { if (!start(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.pkg, null)).putExtra(Intent.EXTRA_USER, a.user))) say("${a.label} could not be uninstalled") }
    override fun version(): String = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()
    override fun say(s: String) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show() }
}
