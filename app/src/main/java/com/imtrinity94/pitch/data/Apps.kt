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
    fun icon(a: AppItem): ImageBitmap? = icons[a.key] ?: runCatching { drawable(a)?.toBitmap(168, 168)?.asImageBitmap() }.getOrNull()?.also { icons[a.key] = it }

    /** The icon's own colour as 0xRRGGBB, or null when it has none. */
    fun tint(a: AppItem): Int? = runCatching {
        val n = 48
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        drawable(a)?.apply { setBounds(0, 0, n, n) }?.draw(Canvas(b)) ?: return null
        val pixels = IntArray(n * n)
        b.getPixels(pixels, 0, n, 0, 0, n, n)
        Tone.main(pixels)
    }.getOrNull()

    fun forget(pkg: String) { icons.keys.removeAll { it.startsWith("$pkg#") } }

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
