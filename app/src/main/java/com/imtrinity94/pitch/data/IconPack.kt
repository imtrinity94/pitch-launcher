package com.imtrinity94.pitch.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.Calendar

data class PackInfo(val pkg: String, val label: String)

/** An icon pack made for Android launchers. Packs list their drawings in a file called appfilter. */
class IconPack private constructor(private val pkg: String, private val res: Resources, private val byActivity: Map<String, String>, private val byApp: Map<String, String>, private val calendars: Map<String, String>) {

    /** The drawing changes with the day of the month. */
    fun dated(c: ComponentName) = calendars.containsKey("${c.packageName}/${c.className}")

    /** The pack's drawing for this app, or null when the pack has none. */
    fun icon(c: ComponentName): Drawable? {
        val key = "${c.packageName}/${c.className}"
        calendars[key]?.let { find("$it${Calendar.getInstance().get(Calendar.DAY_OF_MONTH)}")?.let { d -> return d } }
        return find(byActivity[key] ?: byApp[c.packageName] ?: return null)
    }

    @Suppress("DiscouragedApi")
    private fun find(name: String): Drawable? = runCatching {
        val id = res.getIdentifier(name, "drawable", pkg)
        if (id == 0) null else res.getDrawable(id, null)
    }.getOrNull()

    companion object {
        private val KINDS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme", "org.adw.launcher.icons.ACTION_PICK_ICON")

        fun installed(c: Context): List<PackInfo> = KINDS.flatMap { k ->
            @Suppress("DEPRECATION")
            runCatching { c.packageManager.queryIntentActivities(Intent(k), 0) }.getOrDefault(emptyList())
        }.map { PackInfo(it.activityInfo.packageName, it.activityInfo.applicationInfo.loadLabel(c.packageManager).toString()) }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }

        /** Null when the pack was removed or has no list this can read. */
        fun open(c: Context, pkg: String): IconPack? = runCatching {
            val res = c.packageManager.getResourcesForApplication(pkg)
            val activities = HashMap<String, String>(); val apps = HashMap<String, String>(); val calendars = HashMap<String, String>()
            fun read(x: XmlPullParser) {
                while (x.next() != XmlPullParser.END_DOCUMENT) {
                    if (x.eventType != XmlPullParser.START_TAG) continue
                    val who = x.getAttributeValue(null, "component")?.substringAfter('{', "")?.substringBefore('}')?.let(ComponentName::unflattenFromString) ?: continue
                    val key = "${who.packageName}/${who.className}"
                    if (x.name == "item") x.getAttributeValue(null, "drawable")?.let { activities[key] = it; apps.putIfAbsent(who.packageName, it) }
                    if (x.name == "calendar") x.getAttributeValue(null, "prefix")?.let { calendars[key] = it }
                }
            }
            @Suppress("DiscouragedApi")
            val id = res.getIdentifier("appfilter", "xml", pkg)
            if (id != 0) res.getXml(id).use { read(it) }
            else res.assets.open("appfilter.xml").use { s -> read(XmlPullParserFactory.newInstance().newPullParser().apply { setInput(s, null) }) }
            if (activities.isEmpty()) null else IconPack(pkg, res, activities, apps, calendars)
        }.getOrNull()
    }
}
