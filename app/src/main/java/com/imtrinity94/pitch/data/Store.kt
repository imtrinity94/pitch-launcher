package com.imtrinity94.pitch.data

import android.content.Context

enum class Theme(val label: String) { BLACK("Black"), WHITE("White"), PHONE("Follow phone") }
enum class WallName(val label: String) { NONE("Plain black"), DUNE("Dune"), GIANT("Giant"), SUMMIT("Summit"), CANYON("Canyon"), TIDE("Tide"), LEAF("Leaf"), LAVA("Lava"), BLOOM("Bloom"), RINGS("Rings") }
/** How the list of all apps looks. */
enum class AppLook(val label: String) { COLOUR("By colour, no names"), NAMES("A to Z, with names") }
enum class ClockFace(val label: String) { METROPOLIS("Metropolis"), PLEX("Plex, taller") }

/** The owner's choices and tasks, in this app's private storage. */
class Store(context: Context) {
    private val p = context.getSharedPreferences("pitch", Context.MODE_PRIVATE)
    private fun flag(n: String, d: Boolean) = p.getBoolean(n, d)
    private fun flag(n: String, d: Boolean, v: Boolean) = p.edit().putBoolean(n, v).apply()

    var theme: Theme get() = Theme.entries.firstOrNull { it.name == p.getString("theme", null) } ?: Theme.BLACK; set(v) = p.edit().putString("theme", v.name).apply()
    var face: ClockFace get() = ClockFace.entries.firstOrNull { it.name == p.getString("face", null) } ?: ClockFace.METROPOLIS; set(v) = p.edit().putString("face", v.name).apply()
    var wall: WallName get() = WallName.entries.firstOrNull { it.name == p.getString("wall", null) } ?: WallName.DUNE; set(v) = p.edit().putString("wall", v.name).apply()
    var appLook: AppLook get() = AppLook.entries.firstOrNull { it.name == p.getString("appLook", null) } ?: AppLook.COLOUR; set(v) = p.edit().putString("appLook", v.name).apply()
    /** "" for Pitch's bare symbols, "own" for each app's normal icon, or an icon pack's package name. */
    var icons: String get() = p.getString("icons", "").orEmpty(); set(v) = p.edit().putString("icons", v).apply()
    var recents: Int get() = p.getInt("recents", 6); set(v) = p.edit().putInt("recents", v).apply()
    var showText: Boolean get() = flag("showText", true); set(v) = flag("showText", true, v)
    var pictures: Boolean get() = flag("pictures", true); set(v) = flag("pictures", true, v)
    /** Whether the feed page is set like The Hinge Times, or like the rest of Pitch. */
    var feedPrint: Boolean get() = flag("feedPrint", true); set(v) = flag("feedPrint", true, v)
    var skipSetup: Boolean get() = flag("skipSetup", false); set(v) = flag("skipSetup", false, v)
    /** Apps kept off home. They stay in search and the full list. */
    var off: Set<String> get() = p.getStringSet("off", emptySet()).orEmpty().toSet(); set(v) = p.edit().putStringSet("off", v).apply()
    /** Keep the phone's home wallpaper plain, in the page's colour. */
    var plain: Boolean get() = flag("plain", true); set(v) = flag("plain", true, v)
    /** The colour and screens already done, such as "black cover". A foldable can keep one wallpaper for each screen. */
    var painted: Set<String> get() = p.getStringSet("painted", emptySet()).orEmpty().toSet(); set(v) = p.edit().putStringSet("painted", v).apply()
    /** Pinned apps, in the owner's order. */
    var pins: List<String> get() = p.getString("pins", "").orEmpty().split('\n').filter { it.isNotEmpty() }; set(v) = p.edit().putString("pins", v.joinToString("\n")).apply()
    var timerEnd: Long get() = p.getLong("timerEnd", 0); set(v) = p.edit().putLong("timerEnd", v).apply()
    /** Phone usage has been copied into the launch log up to this moment. */
    var usageAt: Long get() = p.getLong("usageAt", 0); set(v) = p.edit().putLong("usageAt", v).apply()

    var todo: List<Pair<String, Boolean>>
        get() = p.getString("todo", "").orEmpty().split('\n').filter { it.length > 1 }.map { it.drop(1) to (it[0] == '1') }
        set(v) = p.edit().putString("todo", v.joinToString("\n") { (if (it.second) "1" else "0") + it.first.replace('\n', ' ') }).apply()
}
