package com.imtrinity94.pitch.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Turns any app icon into one flat shape, the way a rubber stamp would, so a page of icons from
 * a hundred designers looks like one set. Drawings are square ARGB arrays, [n] wide. The answer holds
 * how much ink each point takes, 0 to 255, or is null when nothing recognisable is left.
 */
object Stamp {
    /** [front] is the drawing without its plate, when the icon has such a layer. [whole] is all of it. */
    fun of(front: IntArray?, whole: IntArray, n: Int): IntArray? {
        val cover = front?.let { f -> f.count { it ushr 24 > 100 } / f.size.toDouble() } ?: 0.0
        val made = if (front != null && cover > 0.02 && cover < 0.86) shape(front, n, false)?.takeIf { ok(it, n) } ?: plate(whole, n, 0.0) else shape(whole, n, true) ?: plate(whole, n, 0.0)
        return made?.takeIf { ok(it, n) }
    }

    /** False for a shape that says nothing: empty, or a solid block or disc without any opening. */
    fun ok(ink: IntArray, n: Int): Boolean {
        val b = box(ink, n) ?: return false
        val full = ink.count { it > 100 }
        if (full < n * n * 0.008) return false
        if (full < b.area * 0.74 || b.long > 1.3) return true
        var gaps = 0
        for (y in b.t..b.b) { var a = -1; var z = -1; var c = 0; for (x in b.l..b.r) if (ink[y * n + x] > 100) { if (a < 0) a = x; z = x; c++ }; if (a >= 0) gaps += z - a + 1 - c }
        for (x in b.l..b.r) { var a = -1; var z = -1; var c = 0; for (y in b.t..b.b) if (ink[y * n + x] > 100) { if (a < 0) a = y; z = y; c++ }; if (a >= 0) gaps += z - a + 1 - c }
        if (gaps > b.area * 0.03) return true
        // Tiles and discs are the same turned over either way. A folder or a bag is not.
        var over = 0; var side = 0
        for (y in b.t..b.b) for (x in b.l..b.r) { val on = ink[y * n + x] > 100; if (on != ink[y * n + b.l + b.r - x] > 100) side++; if (on != ink[(b.t + b.b - y) * n + x] > 100) over++ }
        return max(over, side) > b.area * 0.03
    }

    private class Box(val l: Int, val t: Int, val r: Int, val b: Int) {
        val w get() = r - l + 1; val h get() = b - t + 1
        val area get() = w * h; val long get() = max(w, h) / min(w, h).toDouble()
    }
    private fun box(ink: IntArray, n: Int): Box? {
        var l = n; var t = n; var r = -1; var b = -1
        for (y in 0 until n) for (x in 0 until n) if (ink[y * n + x] > 60) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y }
        return if (r < l) null else Box(l, t, r, b)
    }

    /** A free-standing drawing keeps its outline. White parts inside a coloured one become openings. */
    private fun shape(p: IntArray, n: Int, all: Boolean): IntArray? {
        // Soft shadows are not part of the drawing.
        val ink = IntArray(p.size) { ramp((p[it] ushr 24) / 255.0, 0.3, 0.75) }
        val b = box(ink, n) ?: return null
        val full = ink.count { it > 128 }
        // A tile that takes all the room is a box, not a logo: what is printed on it is the symbol.
        val tile = full > b.area * 0.74 && b.long < 1.3 && b.w > n * 0.4
        if (tile && (all || b.w > n * 0.82)) plate(p, n, 0.8)?.takeIf { ok(it, n) }?.let { return it }
        val main = common(p) ?: return ink
        val bright = Tone.light(main); val pale = pale(main) && bright > 0.6
        val cut = IntArray(p.size) { i ->
            if (ink[i] == 0) 0 else {
                val c = p[i] and 0xFFFFFF; val l = Tone.light(c)
                val away = if (pale) ramp(bright - l, 0.2, 0.45) else if (pale(c)) ramp(l - bright, 0.25, 0.45) else 0
                ink[i] * (255 - away) / 255
            }
        }
        // A pale drawing with a lot of dark in it would fall apart, so then the outline is enough.
        return (if (cut.count { it > 128 } > full * 0.25) cut else ink).let { if (tile && !ok(it, n)) plate(p, n, 0.8) else it }
    }

    /** The symbol printed on a tile: everything that differs from the colour along the tile's edge. */
    private fun plate(p: IntArray, n: Int, sure: Double): IntArray? {
        val solid = IntArray(p.size) { p[it] ushr 24 }
        val b = box(solid, n) ?: return null
        val edge = max(2, min(b.w, b.h) / 14)
        val rim = ArrayList<Int>(); val at = ArrayList<Int>()
        fun near(x: Int, y: Int, by: Int): Boolean {
            fun out(u: Int, v: Int) = u < b.l || u > b.r || v < b.t || v > b.b || solid[v * n + u] < 200
            return out(x + by, y) || out(x - by, y) || out(x, y + by) || out(x, y - by)
        }
        for (y in b.t..b.b) for (x in b.l..b.r) {
            val i = y * n + x; if (solid[i] < 200) continue
            if (near(x, y, edge) && !near(x, y, 3)) { rim += p[i]; at += i }
        }
        if (rim.isEmpty()) return null
        val base = common(rim.toIntArray()) ?: return null
        // An even slope from one colour to another is still one background.
        val slope = if (rim.count { apart(it, base) < 40 } < rim.size * 0.7) Slope(rim, at, n) else null
        // The soft outer edge of the tile is no part of what is printed on it.
        val far = IntArray(p.size) { if (solid[it] < 200 || near(it % n, it / n, 3)) -1 else apart(p[it], slope?.at(it) ?: base) }
        // The step between near and far colours, placed where it separates the two best.
        val count = IntArray(442); var all = 0; var sum = 0.0
        for (d in far) if (d >= 0) { count[d]++; all++; sum += d }
        val mean = sum / all; var spread = 0.0; for (d in count.indices) spread += count[d] * (d - mean) * (d - mean)
        if (spread / all < 60) return null
        var under = 0; var part = 0.0; var best = 0.0; var low = 0.0; var high = 0.0
        for (d in count.indices) {
            under += count[d]; part += d.toDouble() * count[d]
            if (under == 0 || under == all) continue
            val a = part / under; val z = (sum - part) / (all - under); val v = under.toDouble() * (all - under) / all * (z - a) * (z - a)
            if (v > best) { best = v; low = a; high = z }
        }
        if (best / spread < sure || high - low < 45) return null
        val mid = (low + high) / 2; val soft = (high - low) * 0.18
        val ink = IntArray(p.size) { if (far[it] < 0) 0 else ramp(far[it].toDouble(), mid - soft, mid + soft) }
        val area = ink.count { it > 128 }
        if (area < all * 0.015 || area > all * 0.8) return null
        // Sparkles and glows on the tile are left out.
        val seen = BooleanArray(p.size); val stack = IntArray(p.size)
        for (s in ink.indices) if (ink[s] > 0 && !seen[s]) {
            var top = 0; var end = 0; stack[end++] = s; seen[s] = true
            while (top < end) { val i = stack[top++]; val x = i % n
                fun go(j: Int) { if (ink[j] > 0 && !seen[j]) { seen[j] = true; stack[end++] = j } }
                if (x > 0) go(i - 1); if (x < n - 1) go(i + 1); if (i >= n) go(i - n); if (i < p.size - n) go(i + n) }
            if (end < area * 0.02) for (k in 0 until end) ink[stack[k]] = 0
        }
        return ink
    }

    /** The flat slope of colour that fits these points best. */
    private class Slope(c: List<Int>, at: List<Int>, private val n: Int) {
        private val fit = Array(3) { k ->
            val m = c.size.toDouble(); var x = 0.0; var y = 0.0; var v = 0.0
            for (i in c.indices) { x += at[i] % n; y += at[i] / n; v += c[i] shr (16 - 8 * k) and 255 }
            x /= m; y /= m; v /= m
            var xx = 1e-6; var yy = 1e-6; var xy = 0.0; var xv = 0.0; var yv = 0.0
            for (i in c.indices) { val dx = at[i] % n - x; val dy = at[i] / n - y; val dv = (c[i] shr (16 - 8 * k) and 255) - v; xx += dx * dx; yy += dy * dy; xy += dx * dy; xv += dx * dv; yv += dy * dv }
            val d = xx * yy - xy * xy
            if (d < 1e-3) doubleArrayOf(0.0, 0.0, v) else { val a = (xv * yy - yv * xy) / d; val e = (yv * xx - xv * xy) / d; doubleArrayOf(a, e, v - a * x - e * y) }
        }
        fun at(i: Int): Int { var o = 0; for (f in fit) o = (o shl 8) or (f[0] * (i % n) + f[1] * (i / n) + f[2]).toInt().coerceIn(0, 255); return o }
    }

    /** The most common colour, or null when nothing is solid. */
    private fun common(p: IntArray): Int? {
        val bin = IntArray(4096); val r = IntArray(4096); val g = IntArray(4096); val b = IntArray(4096)
        for (c in p) if (c ushr 24 > 200) { val i = (c shr 12 and 0xF00) or (c shr 8 and 0xF0) or (c shr 4 and 0xF); bin[i]++; r[i] += c shr 16 and 255; g[i] += c shr 8 and 255; b[i] += c and 255 }
        val i = bin.indices.maxBy { bin[it] }
        return if (bin[i] == 0) null else (r[i] / bin[i] shl 16) or (g[i] / bin[i] shl 8) or (b[i] / bin[i])
    }
    private fun pale(c: Int): Boolean { val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val hi = maxOf(r, g, b); return hi == 0 || (hi - minOf(r, g, b)) < hi * 0.3 }
    private fun apart(a: Int, b: Int): Int { val r = (a shr 16 and 255) - (b shr 16 and 255); val g = (a shr 8 and 255) - (b shr 8 and 255); val c = (a and 255) - (b and 255); return sqrt((r * r + g * g + c * c).toDouble()).toInt() }
    private fun ramp(v: Double, from: Double, to: Double) = ((v - from) / (to - from) * 255).toInt().coerceIn(0, 255)
}
