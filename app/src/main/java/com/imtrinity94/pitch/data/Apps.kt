package com.imtrinity94.pitch.data

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.imtrinity94.pitch.core.Launch
import com.imtrinity94.pitch.core.Move
import com.imtrinity94.pitch.core.Step
import com.imtrinity94.pitch.core.Tone
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class AppItem(val key: String, val pkg: String, val component: ComponentName, val user: UserHandle, val label: String, val audio: Boolean) {
    /** Shared by every launcher icon of one app in one profile, as notifications are. */
    val owner: String get() = key.substringBefore('/')
}

class Apps(private val context: Context) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    private val icons = ConcurrentHashMap<String, ImageBitmap>()

    fun load(): List<AppItem> = launcher.profiles.flatMap { user ->
        // A locked or paused profile (work profile off, private space closed) can refuse.
        runCatching { launcher.getActivityList(null, user) }.getOrDefault(emptyList()).map { a ->
            val pkg = a.applicationInfo.packageName
            val base = a.label?.toString()?.trim().orEmpty().ifEmpty { pkg }
            val label = if (user == Process.myUserHandle()) base else context.packageManager.getUserBadgedLabel(base, user).toString()
            AppItem("${ownerOf(pkg, user)}/${a.componentName.className}", pkg, a.componentName, user, label, a.applicationInfo.category == ApplicationInfo.CATEGORY_AUDIO)
        }
    }.filter { it.pkg != context.packageName }.sortedBy { it.label.lowercase() }

    fun ownerOf(pkg: String, user: UserHandle): String = "$pkg#${users.getSerialNumberForUser(user)}"

    fun iconNow(key: String): ImageBitmap? = icons[key]
    private fun drawable(a: AppItem) = launcher.resolveActivity(Intent().setComponent(a.component), a.user)?.getBadgedIcon(0)
    /** "" for bare symbols, "own" for normal icons, or an icon pack's package name. */
    @Volatile var source = ""; private set
    @Volatile private var pack: IconPack? = null
    /** The page is black. Icons are drawn for the page they stand on. */
    @Volatile var black = true; private set
    /** Line icons from a pack take each app's own colour instead of the page's ink. */
    @Volatile private var coloured = false
    /** The pack in use is made of one-colour lines. */
    @Volatile var lines = false; private set
    fun use(from: String, black: Boolean, coloured: Boolean, sample: List<AppItem>) {
        this.black = black; this.coloured = coloured
        pack = if (from.isEmpty() || from == "own") null else IconPack.open(context, from)
        source = if (from.isNotEmpty() && from != "own" && pack == null) "" else from
        val seen = pack?.let { p -> sample.asSequence().mapNotNull { p.icon(it.component) }.take(9).map { Tone.line(pixels(it.toBitmap(SIZE, SIZE))) }.toList() }.orEmpty()
        lines = seen.count { it } * 2 > seen.size
        icons.clear(); tones.clear()
    }

    fun icon(a: AppItem): ImageBitmap? = icons[a.key] ?: runCatching {
        val from = source
        val b = pack?.icon(a.component)?.toBitmap(SIZE, SIZE)?.let { fit(it, a) } ?: if (from == "own") drawable(a)?.toBitmap(SIZE, SIZE) else symbol(a)
        b?.asImageBitmap()
    }.getOrNull()?.also { icons[a.key] = it }

    private fun pixels(b: Bitmap) = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }

    /** Packs are drawn for one kind of page, often white lines for a dark one. This makes them show on either. */
    private fun fit(b: Bitmap, a: AppItem): Bitmap {
        val p = pixels(b)
        val c = when {
            Tone.line(p) -> if (coloured) tint(a)?.let { Tone.readable(it, black) } ?: ink else if (Tone.lost(p, black)) ink else return b
            // Icons on a plate of their own always show something.
            p.count { it ushr 24 > 100 } < p.size * 0.6 && Tone.lost(p, black) -> null
            else -> return b
        }
        for (i in p.indices) p[i] = if (c == null) Tone.flip(p[i]) else (p[i] and 0xFF000000.toInt()) or c
        return Bitmap.createBitmap(p, b.width, b.height, Bitmap.Config.ARGB_8888)
    }
    private val ink get() = if (black) 0xFFFFFF else 0

    /** The app's own drawing without the plate behind it, in the app's colour. */
    private fun symbol(a: AppItem): Bitmap? {
        val d = launcher.resolveActivity(Intent().setComponent(a.component), a.user)?.getIcon(0) ?: return null
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        // The layers of an icon are 108 units wide with the drawing in the middle, so draw large and keep the middle.
        fun middle(layer: Drawable, units: Int): Bitmap {
            val full = SIZE * 108 / units; val edge = (full - SIZE) / 2
            layer.setBounds(-edge, -edge, SIZE + edge, SIZE + edge); layer.draw(Canvas(out)); return out
        }
        val colour = 0xFF000000.toInt() or Tone.readable(tint(a) ?: ink, black)
        if (d is AdaptiveIconDrawable) {
            if (Build.VERSION.SDK_INT >= 33) d.monochrome?.let { return trim(middle(it.mutate().apply { setTint(colour) }, 72)) }
            val front = d.foreground ?: return d.toBitmap(SIZE, SIZE)
            middle(front, 72)
            val pixels = IntArray(SIZE * SIZE).also { out.getPixels(it, 0, SIZE, 0, 0, SIZE, SIZE) }
            var solid = 0; var low = 1.0; var high = 0.0
            for (p in pixels) if (p ushr 24 > 200) solid++
            // A sample is enough to tell one flat colour from a real picture.
            for (i in pixels.indices step 7) if (pixels[i] ushr 24 > 200) { val v = Tone.light(pixels[i] and 0xFFFFFF); if (v < low) low = v; if (v > high) high = v }
            // A drawing that fills everything has its plate painted in, and an empty one has nothing to show.
            if (solid > pixels.size * 0.86 || solid < pixels.size * 0.02) return d.toBitmap(SIZE, SIZE)
            // One flat colour that could vanish on the page takes the app's own colour.
            if (high - low < 0.12) { for (i in pixels.indices) pixels[i] = (pixels[i] and 0xFF000000.toInt()) or (colour and 0xFFFFFF); out.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE) }
            else if (Tone.lost(pixels, black)) return d.toBitmap(SIZE, SIZE)
            return trim(out)
        }
        return d.toBitmap(SIZE, SIZE)
    }

    /** Cuts away empty margins, so every symbol is about the same size. */
    private fun trim(b: Bitmap): Bitmap {
        val p = IntArray(SIZE * SIZE); b.getPixels(p, 0, SIZE, 0, 0, SIZE, SIZE)
        var l = SIZE; var t = SIZE; var r = -1; var e = -1
        for (y in 0 until SIZE) for (x in 0 until SIZE) if (p[y * SIZE + x] ushr 24 > 40) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > e) e = y }
        if (r < l || e < t) return b
        val side = maxOf(r - l + 1, e - t + 1)
        // Never enlarge more than about one and a half times, or thin drawings turn soft.
        val scale = minOf(SIZE * 0.94f / side, 1.6f)
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            translate(SIZE / 2f, SIZE / 2f); scale(scale, scale); translate(-(l + r + 1) / 2f, -(t + e + 1) / 2f)
            drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return out
    }

    /** Where an app sits when the list is sorted by colour: hue first, then the ones without a colour. */
    private val tones = ConcurrentHashMap<String, Int>()
    private val saved = File(context.filesDir, "tones2.csv")
    /** Colours are worked out once and kept, so the list is in order from the first moment next time. */
    fun remembered() {
        runCatching {
            val l = saved.readLines()
            // An order saved for other icons says nothing about these.
            if (l.firstOrNull() != setup) return
            l.drop(1).forEach { val p = it.split(','); if (p.size == 3) { p[0].toIntOrNull()?.let { v -> tones[p[2]] = v }; p[1].toIntOrNull()?.let { v -> tints[p[2]] = v } } }
        }
    }
    fun remember() { runCatching { saved.writeText(setup + "\n" + tones.entries.joinToString("\n") { "${it.value},${tints[it.key] ?: ""},${it.key}" }) } }
    private val setup get() = "#$source $lines $coloured"
    fun knows(l: List<AppItem>) = l.all { tones.containsKey(it.key) }
    fun order(a: AppItem): Int = tones.getOrPut(a.key) {
        // Lines all in one ink have no colours to sort by, so they go A to Z.
        if (lines && !coloured) return@getOrPut 1000
        val c = ((if (lines) null else pack?.icon(a.component)?.let(::main)) ?: tint(a)) ?: return@getOrPut 1000
        val hsv = FloatArray(3); Color.colorToHSV(0xFF000000.toInt() or c, hsv)
        // Start just before red, so pinkish reds and oranges are not torn apart.
        ((hsv[0] + 15) % 360).toInt()
    }

    /** The icon's own colour as 0xRRGGBB, or null when it has none. */
    fun tint(a: AppItem): Int? = tints.getOrPut(a.key) { drawable(a)?.let(::main) ?: -1 }.takeIf { it >= 0 }
    private val tints = ConcurrentHashMap<String, Int>()
    private fun main(d: Drawable): Int? = runCatching {
        val n = 48
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, n, n); d.draw(Canvas(b))
        val pixels = IntArray(n * n)
        b.getPixels(pixels, 0, n, 0, 0, n, n)
        Tone.main(pixels)
    }.getOrNull()

    /** Drops icons that show the date, so they are drawn again. True when there were any. */
    fun newDay(l: List<AppItem>): Boolean { val p = pack ?: return false; return l.filter { p.dated(it.component) }.onEach { icons.remove(it.key) }.isNotEmpty() }
    fun forget(pkg: String) { for (m in listOf(icons, tones, tints)) m.keys.removeAll { it.startsWith("$pkg#") } }
    private companion object { const val SIZE = 192 }

    fun open(a: AppItem): Boolean = runCatching { launcher.startMainActivity(a.component, a.user, null, null) }.isSuccess
    fun info(a: AppItem) { runCatching { launcher.startAppDetailsActivity(a.component, a.user, null, null) } }

    /** Chats and other places inside apps. Android shows these only to the default home app. */
    fun shortcuts(): List<ShortcutInfo> = runCatching {
        if (!launcher.hasShortcutHostPermission()) return emptyList()
        val q = LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST)
        launcher.getShortcuts(q, Process.myUserHandle()).orEmpty().filter { it.isEnabled }
    }.getOrDefault(emptyList())
    fun open(s: ShortcutInfo): Boolean = runCatching { launcher.startShortcut(s, null, null) }.isSuccess

    fun watch(changed: (String?) -> Unit): LauncherApps.Callback {
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(p: String, u: UserHandle) = changed(p)
            override fun onPackageAdded(p: String, u: UserHandle) = changed(p)
            override fun onPackageChanged(p: String, u: UserHandle) = changed(p)
            override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, replacing: Boolean) = changed(null)
            override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, replacing: Boolean) = changed(null)
        }
        launcher.registerCallback(cb)
        return cb
    }
    fun unwatch(cb: LauncherApps.Callback) = launcher.unregisterCallback(cb)

    /** What was on screen since [since]. Empty without usage access. */
    fun steps(since: Long, now: Long): List<Step> = runCatching {
        val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(since, now) ?: return emptyList()
        val out = ArrayList<Step>()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            // 1 and 2: a screen resumed or paused. 16: display off. 26: phone shut down.
            val move = when (e.eventType) { 1 -> Move.SHOW; 2 -> Move.HIDE; 16, 26 -> Move.OFF; else -> continue }
            out += Step(e.packageName.orEmpty(), e.className.orEmpty(), move, e.timeStamp)
        }
        out
    }.getOrDefault(emptyList())
}

/** Every app opening Pitch knows of, in a small private file. Android itself forgets after a few days. */
class LaunchLog(context: Context) {
    private val file = File(context.filesDir, "launches.csv")

    fun read(since: Long): List<Launch> = runCatching {
        file.readLines().mapNotNull { line ->
            val i = line.indexOf(',')
            val at = if (i > 0) line.substring(0, i).toLongOrNull() else null
            if (at != null && at >= since) Launch(line.substring(i + 1), at) else null
        }
    }.getOrDefault(emptyList())

    fun add(l: List<Launch>) { if (l.isNotEmpty()) runCatching { file.appendText(l.joinToString("") { "${it.at},${it.key}\n" }) } }
    fun replace(l: List<Launch>) { runCatching { file.writeText(l.joinToString("") { "${it.at},${it.key}\n" }) } }
}
