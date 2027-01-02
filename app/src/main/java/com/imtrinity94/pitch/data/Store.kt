package com.imtrinity94.pitch.data

import com.imtrinity94.pitch.core.Sky
import android.content.Context
import com.imtrinity94.pitch.core.Pic

enum class Theme(val label: String) { BLACK("Black"), WHITE("White"), PHONE("Follow phone") }
/** Each is made for a black page or, when [light], for a white one. */
enum class WallName(val label: String, val light: Boolean = false) {
    NONE("Plain black"), DUNE("Dune"), GIANT("Giant"), SUMMIT("Summit"), CANYON("Canyon"), TIDE("Tide"), LEAF("Leaf"), LAVA("Lava"), BLOOM("Bloom"), RINGS("Rings"),
    MOON("Moon"), AURORA("Aurora"), JELLY("Jellyfish"), KOI("Koi"), COMET("Comet"), CITRUS("Citrus"),
    SATURN("Saturn"), LIGHTHOUSE("Lighthouse"), LANTERN("Lanterns"), CITY("City"), OWL("Owl"), VOLCANO("Volcano"), TENT("Camp"),
    ROCKET("Rocket"), ASTRONAUT("Astronaut"), FIREWORKS("Fireworks"), LOTUS("Lotus"), FEATHER("Peacock"), VINYL("Vinyl"), ORBITS("Orbits"),
    DANDELION("Dandelion"), MUSHROOM("Mushrooms"), TURTLE("Turtle"), MANTA("Manta"), ANGLER("Deep sea"), KIWI("Kiwi"), MELON("Melon"),
    CRYSTAL("Crystal"), FAN("Fan"), CRANE("Paper crane"), SUNSET("Sunset"), ISLAND("Island"), GALAXY("Galaxy"), CHILLI("Chilli"),
    COFFEE("Coffee"), RAMEN("Ramen"), HONEY("Honey"), DIYA("Diya"), RANGOLI("Rangoli"), CASSETTE("Cassette"), BULB("Bulb"),
    PAPER("Plain white", true), SNOW("Snow", true), ECLIPSE("Eclipse", true), RIDGE("Ridge", true), TERRACE("Terrace", true), CURRENT("Current", true), FERN("Fern", true), CORAL("Coral", true), POPPY("Poppy", true), GRAIN("Grain", true),
    BALLOON("Balloon", true), BAMBOO("Bamboo", true), MORPHO("Butterfly", true), WHALE("Whale", true), CACTUS("Cactus", true), TULIP("Tulips", true),
    FLAMINGO("Flamingo", true), SAIL("Sailboat", true), FUJI("Fuji", true), SAKURA("Blossom", true), MONSTERA("Monstera", true), GIRAFFE("Giraffe", true), ELEPHANT("Elephant", true),
    PENGUIN("Penguins", true), PAGODA("Pagoda", true), BICYCLE("Bicycle", true), TEAPOT("Tea", true), PINES("Pines", true), LAVENDER("Lavender", true), SUNFLOWER("Sunflower", true),
    STRAWBERRY("Strawberry", true), TOUCAN("Toucan", true), FOX("Fox", true), HUMMINGBIRD("Hummingbird", true), LEMON("Lemons", true), UMBRELLA("Umbrella", true), KITE("Kite", true),
    PAPERBOAT("Paper boats", true), WINDMILL("Windmill", true), OLIVE("Olives", true), MAPLE("Maple", true), SWAN("Swan", true), RICKSHAW("Rickshaw", true), MANGO("Mango", true),
    GUITAR("Guitar", true), CAMERA("Camera", true), CAT("Cat", true), HIBISCUS("Hibiscus", true), PINEAPPLE("Pineapple", true), LADYBIRD("Ladybird", true), HILLS("Hills", true),
}
/** How the list of all apps looks. */
enum class YearLook(val label: String) { OFF("Off"), MONTHS("Months"), GAUGE("Gauge") }
enum class AppLook(val label: String) { COLOUR("By colour, no names"), NAMES("A to Z, with names") }
enum class ClockFace(val label: String) {
    METROPOLIS("Metropolis"), PLEX("Plex, narrow"), ANTON("Anton"), LEAGUE("League Gothic"), SOFIA("Sofia"), UNBOUNDED("Unbounded"), FREDOKA("Fredoka"),
    FRAUNCES("Fraunces"), BODONI("Bodoni"), INSTRUMENT("Instrument"), OUTFIT("Outfit, thin"), BARLOW("Barlow, thin"), DOTO("Doto, dots"),
    PLEX_SANS("Plex Sans"), OUTFIT_BOLD("Outfit"), NEWSREADER("Newsreader"), ARCHIVO("Archivo"), WIDE("Wide"), JETBRAINS("JetBrains"),
}
/** The letters on every page: one family in each, from the clock to the smallest word. [face] is the clock that goes with them. */
enum class Letters(val label: String, val made: String, val face: ClockFace) {
    PITCH("Pitch", "Metropolis", ClockFace.METROPOLIS), ENGINEER("Engineer", "IBM Plex Sans", ClockFace.PLEX_SANS), CLEAN("Clean", "Outfit", ClockFace.OUTFIT_BOLD),
    EDITORIAL("Editorial", "Newsreader", ClockFace.NEWSREADER), NOVEL("Novel", "Fraunces", ClockFace.FRAUNCES), FASHION("Fashion", "Bodoni Moda", ClockFace.BODONI),
    ROUND("Round", "Fredoka", ClockFace.FREDOKA), POSTER("Poster", "Archivo, narrow", ClockFace.ARCHIVO), WIDE("Wide", "From Mona Sans", ClockFace.WIDE), TERMINAL("Terminal", "JetBrains Mono", ClockFace.JETBRAINS),
}
enum class ClockLay(val label: String) { LINE("One line"), STACK("Stacked"), WORDS("In words") }
enum class ClockFill(val label: String) { SOLID("Solid"), OUTLINE("Outline"), HALF("Half outline"), TWO("Two tone") }
/** [rgb] is null for the page's own black or white. */
enum class ClockTint(val label: String, val rgb: Int?) {
    INK("Plain", null), SAND("Sand", 0xE9B872), ORANGE("Orange", 0xFF7A2B), RED("Red", 0xFF4D4D), PINK("Pink", 0xFF6FA8),
    VIOLET("Violet", 0xA78BFA), BLUE("Blue", 0x5AA9FF), TEAL("Teal", 0x3FD0C9), GREEN("Green", 0x4ADE80),
}
enum class ClockSize(val label: String) { SMALL("Small"), MEDIUM("Medium"), LARGE("Large") }
/** Everything about the large clock on home. */
data class ClockStyle(
    val face: ClockFace = ClockFace.METROPOLIS, val lay: ClockLay = ClockLay.LINE, val fill: ClockFill = ClockFill.SOLID,
    val tint: ClockTint = ClockTint.INK, val size: ClockSize = ClockSize.MEDIUM,
)

/** The owner's choices and tasks, in this app's private storage. */
class Store(context: Context) {
    private val p = context.getSharedPreferences("pitch", Context.MODE_PRIVATE)
    private fun flag(n: String, d: Boolean) = p.getBoolean(n, d)
    private fun flag(n: String, d: Boolean, v: Boolean) = p.edit().putBoolean(n, v).apply()

    var theme: Theme get() = Theme.entries.firstOrNull { it.name == p.getString("theme", null) } ?: Theme.BLACK; set(v) = p.edit().putString("theme", v.name).apply()
    private inline fun <reified T : Enum<T>> pick(n: String, d: T): T = enumValues<T>().firstOrNull { it.name == p.getString(n, null) } ?: d
    var clock: ClockStyle
        get() = ClockStyle(pick("face", ClockFace.METROPOLIS), pick("clockLay", ClockLay.LINE), pick("clockFill", ClockFill.SOLID), pick("clockTint", ClockTint.INK), pick("clockSize", ClockSize.MEDIUM))
        set(v) = p.edit().putString("face", v.face.name).putString("clockLay", v.lay.name).putString("clockFill", v.fill.name).putString("clockTint", v.tint.name).putString("clockSize", v.size.name).apply()
    init {
        // Until 0.8.12 most font styles had a clock from another family. A clock that came with its style moves on with it.
        if (!flag("matched", false)) {
            val old = mapOf(Letters.ENGINEER to ClockFace.PLEX, Letters.CLEAN to ClockFace.OUTFIT, Letters.EDITORIAL to ClockFace.INSTRUMENT, Letters.POSTER to ClockFace.ANTON, Letters.WIDE to ClockFace.UNBOUNDED, Letters.TERMINAL to ClockFace.DOTO)
            val l = pick("letters", Letters.PITCH)
            p.edit().putBoolean("matched", true).apply { if (old[l] == pick("face", ClockFace.METROPOLIS)) putString("face", l.face.name) }.apply()
        }
    }
    var letters: Letters get() = pick("letters", Letters.PITCH); set(v) = p.edit().putString("letters", v.name).apply()
    /** The owner's pictures, newest first, and which one is the wallpaper. "" means one of Pitch's own is. */
    var pics: List<Pic> get() = p.getString("pics", "").orEmpty().split('\n').mapNotNull(Pic::of); set(v) = p.edit().putString("pics", v.joinToString("\n") { it.line() }).apply()
    var pic: String get() = p.getString("pic", "").orEmpty(); set(v) = p.edit().putString("pic", v).apply()
    var wall: WallName get() = WallName.entries.firstOrNull { it.name == p.getString("wall", null) } ?: WallName.DUNE; set(v) = p.edit().putString("wall", v.name).apply()
    /** The one for the white page. */
    var wallLight: WallName get() = WallName.entries.firstOrNull { it.light && it.name == p.getString("wallLight", null) } ?: WallName.SNOW; set(v) = p.edit().putString("wallLight", v.name).apply()
    var appLook: AppLook get() = AppLook.entries.firstOrNull { it.name == p.getString("appLook", null) } ?: AppLook.COLOUR; set(v) = p.edit().putString("appLook", v.name).apply()
    /** "" for Pitch's bare symbols, "own" for each app's normal icon, or an icon pack's package name. */
    var icons: String get() = p.getString("icons", "").orEmpty(); set(v) = p.edit().putString("icons", v).apply()
    /** Line icons from a pack take each app's colour. */
    var iconTint: Boolean get() = flag("iconTint", false); set(v) = flag("iconTint", false, v)
    /** Pitch's symbols all in the page's ink, instead of each app's colour. */
    var symbolInk: Boolean get() = flag("symbolInk", false); set(v) = flag("symbolInk", false, v)
    var recents: Int get() = p.getInt("recents", 6); set(v) = p.edit().putInt("recents", v).apply()
    /** Recent and usual apps two to a row. With many recent apps that is the start, as one list would fill the page. */
    var pairs: Boolean get() = flag("pairs", recents >= 8); set(v) = flag("pairs", true, v)
    /** Where the temperature is from, or null for none. The last one is kept with its time, in Celsius. */
    var town: Town? get() = Town.of(p.getString("town", "").orEmpty()); set(v) = p.edit().putString("town", v?.line().orEmpty()).apply()
    var air: Air? get() = p.getLong("warmthAt", 0).let { t -> if (t == 0L) null else Air(p.getFloat("warmth", 0f), Sky.entries.firstOrNull { it.name == p.getString("sky", null) }, t) }
        set(v) = p.edit().putFloat("warmth", v?.celsius ?: 0f).putString("sky", v?.sky?.name).putLong("warmthAt", v?.at ?: 0L).apply()
    var fahrenheit: Boolean get() = flag("fahrenheit", java.util.Locale.getDefault().country in setOf("US", "LR", "BS", "BZ", "KY", "PW")); set(v) = flag("fahrenheit", true, v)
    /** How many days a new app is marked. 0 for never. */
    var newDays: Int get() = p.getInt("newDays", 1); set(v) = p.edit().putInt("newDays", v).apply()
    // 0.8.17 had only the months, as a switch.
    var year: YearLook get() = YearLook.entries.firstOrNull { it.name == p.getString("yearLook", null) } ?: if (flag("year", false)) YearLook.MONTHS else YearLook.OFF; set(v) = p.edit().putString("yearLook", v.name).apply()
    var showText: Boolean get() = flag("showText", true); set(v) = flag("showText", true, v)
    var pictures: Boolean get() = flag("pictures", true); set(v) = flag("pictures", true, v)
    var skipSetup: Boolean get() = flag("skipSetup", false); set(v) = flag("skipSetup", false, v)
    /** Apps kept off home. They stay in search and the full list. */
    var off: Set<String> get() = p.getStringSet("off", emptySet()).orEmpty().toSet(); set(v) = p.edit().putStringSet("off", v).apply()
    /** Keep the phone's home wallpaper plain, in the page's colour. */
    var plain: Boolean get() = flag("plain", true); set(v) = flag("plain", true, v)
    /** Pitch's wallpaper on the phone's home and lock screens too. */
    var whole: Boolean get() = flag("whole", false); set(v) = flag("whole", false, v)
    /** The colour and screens already done, such as "black cover". A foldable can keep one wallpaper for each screen. */
    var painted: Set<String> get() = p.getStringSet("painted", emptySet()).orEmpty().toSet(); set(v) = p.edit().putStringSet("painted", v).apply()
    /** What hangs on the phone's home and lock screens now, and the numbers Android gave it. */
    var hung: String get() = p.getString("hung", "").orEmpty(); set(v) = p.edit().putString("hung", v).apply()
    var hungIds: Set<String> get() = p.getStringSet("hungIds", emptySet()).orEmpty().toSet(); set(v) = p.edit().putStringSet("hungIds", v).apply()
    /** Pinned apps, in the owner's order. */
    /** The first ten pinned apps are icons at the bottom of home, instead of names. */
    var pinIcons: Boolean get() = flag("pinIcons", true); set(v) = flag("pinIcons", true, v)
    var pins: List<String> get() = p.getString("pins", "").orEmpty().split('\n').filter { it.isNotEmpty() }; set(v) = p.edit().putString("pins", v.joinToString("\n")).apply()
    /** Apps last opened by typing in search, newest first. */
    var searched: List<String> get() = p.getString("searched", "").orEmpty().split('\n').filter { it.isNotEmpty() }; set(v) = p.edit().putString("searched", v.joinToString("\n")).apply()
    var timerEnd: Long get() = p.getLong("timerEnd", 0); set(v) = p.edit().putLong("timerEnd", v).apply()
    /** Phone usage has been copied into the launch log up to this moment. */
    var usageAt: Long get() = p.getLong("usageAt", 0); set(v) = p.edit().putLong("usageAt", v).apply()

    var todo: List<Pair<String, Boolean>>
        get() = p.getString("todo", "").orEmpty().split('\n').filter { it.length > 1 }.map { it.drop(1) to (it[0] == '1') }
        set(v) = p.edit().putString("todo", v.joinToString("\n") { (if (it.second) "1" else "0") + it.first.replace('\n', ' ') }).apply()
}
