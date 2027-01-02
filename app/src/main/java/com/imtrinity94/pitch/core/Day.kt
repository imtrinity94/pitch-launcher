package com.imtrinity94.pitch.core

import kotlin.math.max
import kotlin.math.pow

enum class Move { SHOW, HIDE, OFF }

/** One change of what is on screen: a screen of [pkg] appeared or went away, or the display turned off. */
data class Step(val pkg: String, val cls: String, val move: Move, val at: Long)

object Day {
    /** The next full [by] minutes after [at], or before it when [by] is negative, round the clock. */
    fun step(at: Int, by: Int): Int = Math.floorMod(if (by > 0) (at / by + 1) * by else ((at - by - 1) / -by - 1) * -by, 1440)

    /** Time each app was in front between [from] and [now]. [steps] may start earlier, so an app already open at [from] counts. */
    fun screenTime(steps: List<Step>, from: Long, now: Long): Map<String, Long> {
        val out = HashMap<String, Long>()
        var open: Step? = null
        fun close(at: Long) {
            open?.let { o -> val ms = at - max(o.at, from); if (ms > 0) out.merge(o.pkg, ms, Long::plus) }
            open = null
        }
        for (s in steps) when (s.move) {
            Move.SHOW -> { close(s.at); open = s }
            // The old screen of an app can report "hidden" after its next one is already showing.
            Move.HIDE -> if (open?.pkg == s.pkg && open?.cls == s.cls) close(s.at)
            Move.OFF -> close(s.at)
        }
        close(now)
        return out
    }

    /** Package and time of each app opened after [after]. Moving between screens of one app is not a new opening. */
    fun openings(steps: List<Step>, after: Long): List<Pair<String, Long>> {
        var last = ""
        val out = ArrayList<Pair<String, Long>>()
        for (s in steps) if (s.move == Move.SHOW) {
            if (s.pkg != last && s.at > after) out += s.pkg to s.at
            last = s.pkg
        }
        return out
    }

    /** Apps by when they were last opened, newest first. */
    fun recent(launches: List<Launch>, allowed: Set<String>, count: Int): List<String> {
        val last = HashMap<String, Long>()
        for (l in launches) if (l.key in allowed) last.merge(l.key, l.at) { a, b -> max(a, b) }
        return last.entries.sortedByDescending { it.value }.take(count).map { it.key }
    }

    /** How [room] rows are shared: recent apps as asked, but the usual ones keep two when there is space for both. */
    fun share(room: Int, wanted: Int, usualMax: Int = 5): Pair<Int, Int> {
        if (room <= 0) return 0 to 0
        val keep = if (room >= 7) 2 else 0
        val recent = wanted.coerceAtMost(room - keep)
        return recent to (room - recent).coerceIn(0, usualMax)
    }

    /** The same with two apps to a row. Gives how many apps of each kind. The usual ones get one row, if it is left, and with more than ten recent apps only what those don't need. */
    fun pairs(room: Int, wanted: Int): Pair<Int, Int> {
        if (room <= 0) return 0 to 0
        val rows = ((wanted + 1) / 2).coerceAtMost(if (room >= 3 && wanted <= 10) room - 1 else room)
        return minOf(wanted, rows * 2) to if (room > rows) 2 else 0
    }

    /** Whether an app installed at [since] is still new. What was there before Pitch never is, or a new phone would be full of them. */
    fun isNew(since: Long, here: Long, now: Long, days: Int): Boolean = since > here && now - since < days * 86_400_000L

    fun spent(ms: Long): String {
        val min = ms / 60_000
        return when { min < 1 -> ""; min < 60 -> "$min min"; min % 60 == 0L -> "${min / 60} h"; else -> "${min / 60} h ${min % 60} min" }
    }

    fun left(ms: Long): String {
        val s = (max(ms, 0) + 999) / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }
}

/** Finds an icon's own colour and makes it readable as text. Colours are 0xRRGGBB. */
object Tone {
    /** The strongest colour among ARGB [pixels], or null for a black, white or grey icon. */
    fun main(pixels: IntArray): Int? {
        val weight = DoubleArray(24); val r = DoubleArray(24); val g = DoubleArray(24); val b = DoubleArray(24)
        for (p in pixels) {
            if (p ushr 24 < 128) continue
            val cr = p shr 16 and 255; val cg = p shr 8 and 255; val cb = p and 255
            val hi = maxOf(cr, cg, cb); val lo = minOf(cr, cg, cb); val d = (hi - lo).toDouble()
            if (hi < 50 || d / hi < 0.25) continue
            val h = when (hi) { cr -> ((cg - cb) / d + 6) % 6; cg -> (cb - cr) / d + 2; else -> (cr - cg) / d + 4 }
            val i = (h * 4).toInt().coerceIn(0, 23)
            val w = d / 255
            weight[i] += w; r[i] += cr * w; g[i] += cg * w; b[i] += cb * w
        }
        val i = weight.indices.maxBy { weight[it] }
        if (weight[i] <= 0.0 || weight[i] < pixels.size * 0.01) return null
        return rgb(r[i] / weight[i], g[i] / weight[i], b[i] / weight[i])
    }

    fun light(c: Int): Double {
        fun part(v: Int): Double { val x = v / 255.0; return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * part(c shr 16 and 255) + 0.7152 * part(c shr 8 and 255) + 0.0722 * part(c and 255)
    }

    /** [c] moved towards white (on black) or black (on white) just far enough to read easily. */
    fun readable(c: Int, onBlack: Boolean, least: Double = 5.5): Int {
        var x = c
        repeat(40) {
            val contrast = if (onBlack) (light(x) + 0.05) / 0.05 else 1.05 / (light(x) + 0.05)
            if (contrast >= least) return x
            val to = if (onBlack) 255 else 0
            fun mix(v: Int) = v + (to - v) * 0.07
            x = rgb(mix(x shr 16 and 255), mix(x shr 8 and 255), mix(x and 255))
        }
        return x
    }

    /** [c] at much the same strength as every other icon colour. Shapes need less contrast than text: clear to see, and on white never so dark that it passes for black. */
    fun even(c: Int, onBlack: Boolean): Int {
        var x = readable(c, onBlack, if (onBlack) 5.5 else 3.7)
        if (onBlack) return x
        // Brighten by scaling, which keeps the colour full, and add white only once a part is at its limit.
        repeat(60) {
            if (1.05 / (light(x) + 0.05) <= 6.5) return x
            val r = x shr 16 and 255; val g = x shr 8 and 255; val b = x and 255
            x = if (maxOf(r, g, b) < 235) rgb(r * 1.06 + 1, g * 1.06 + 1, b * 1.06 + 1) else rgb(r + (255 - r) * 0.05, g + (255 - g) * 0.05, b + (255 - b) * 0.05)
        }
        return x
    }

    /** How far two brightnesses are apart, from 1 (the same) to 21 (black and white). */
    private fun contrast(a: Double, b: Double) = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)

    /** True when hardly any of this ARGB drawing would show on the page, such as white lines on white paper. */
    fun lost(pixels: IntArray, onBlack: Boolean): Boolean {
        val page = if (onBlack) 0.0 else 1.0
        var all = 0; var clear = 0
        for (p in pixels) if (p ushr 24 > 100) { all++; if (contrast(light(p and 0xFFFFFF), page) >= 1.9) clear++ }
        return all > 0 && clear < all * 0.12
    }

    /** True when a drawing is made in one colour on nothing, as line icons are. */
    fun line(pixels: IntArray): Boolean {
        var n = 0; val lo = intArrayOf(255, 255, 255); val hi = intArrayOf(0, 0, 0)
        for (p in pixels) if (p ushr 24 > 200) { n++; for (i in 0..2) { val v = p shr (16 - 8 * i) and 255; if (v < lo[i]) lo[i] = v; if (v > hi[i]) hi[i] = v } }
        return n > 0 && n < pixels.size * 0.6 && (0..2).all { hi[it] - lo[it] <= 28 }
    }

    /** The same drawing with light and dark exchanged. Colours keep their hue. */
    fun flip(p: Int): Int {
        val r = p shr 16 and 255; val g = p shr 8 and 255; val b = p and 255
        val move = 255 - maxOf(r, g, b) - minOf(r, g, b)
        return (p and 0xFF000000.toInt()) or (r + move shl 16) or (g + move shl 8) or (b + move)
    }

    private fun rgb(r: Double, g: Double, b: Double) =
        (Math.round(r).toInt().coerceIn(0, 255) shl 16) or (Math.round(g).toInt().coerceIn(0, 255) shl 8) or Math.round(b).toInt().coerceIn(0, 255)
}
