package com.imtrinity94.pitch.core

import kotlin.math.max
import kotlin.math.pow

/** Which part of a picture shows. [x] and [y] run from 0 (left, top) to 1 (right, bottom); [zoom] 1 just fills the screen. */
data class Frame(val x: Float = 0.5f, val y: Float = 0.5f, val zoom: Float = 1f) {
    /** Left, top, width and height of the part shown, in the picture's own pixels. */
    fun part(w: Float, h: Float, screenW: Float, screenH: Float): FloatArray {
        val s = max(screenW / w, screenH / h) * zoom
        val pw = screenW / s; val ph = screenH / s
        return floatArrayOf((w - pw) * x, (h - ph) * y, pw, ph)
    }

    /** After a drag of [dx], [dy] screen pixels and a pinch by [by]. The middle of the screen stays put while zooming. */
    fun moved(w: Float, h: Float, screenW: Float, screenH: Float, dx: Float, dy: Float, by: Float): Frame {
        val p = part(w, h, screenW, screenH)
        val z = (zoom * by).coerceIn(1f, 4f)
        val s = max(screenW / w, screenH / h) * z
        val pw = screenW / s; val ph = screenH / s
        fun at(start: Float, old: Float, new: Float, all: Float, drag: Float): Float {
            val free = all - new
            return if (free < 0.5f) 0.5f else ((start + old / 2 - new / 2 - drag / s) / free).coerceIn(0f, 1f)
        }
        return Frame(at(p[0], p[2], pw, w, dx), at(p[1], p[3], ph, h, dy), z)
    }
}

/** One of the owner's pictures. The cover and the inner screen each keep their own framing. [shade] darkens it: 0, 1 or 2. */
data class Pic(val id: String, val cover: Frame = Frame(), val inner: Frame = Frame(), val shade: Int = 1) {
    fun frame(wide: Boolean) = if (wide) inner else cover
    fun with(wide: Boolean, f: Frame) = if (wide) copy(inner = f) else copy(cover = f)
    fun line() = listOf(id, cover.x, cover.y, cover.zoom, inner.x, inner.y, inner.zoom, shade).joinToString("|")

    companion object {
        val SHADES = floatArrayOf(0f, 0.3f, 0.55f)
        fun of(line: String): Pic? = runCatching {
            val p = line.split('|'); fun f(i: Int) = p[i].toFloat()
            Pic(p[0], Frame(f(1), f(2), f(3)), Frame(f(4), f(5), f(6)), p[7].toInt().coerceIn(0, 2))
        }.getOrNull()
    }
}

/** Finds where a picture is too bright for white text. */
object Light {
    /** Where white and black text are equally easy to read. */
    const val EVEN = 0.18f
    const val FINER = 3

    private val linear = FloatArray(256) { v -> val x = v / 255.0; (if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)).toFloat() }

    /** Brightness of each pixel, smoothed so that a small highlight doesn't change the ink of half a letter. */
    fun smooth(pixels: IntArray, w: Int, h: Int, radius: Int = 4): FloatArray {
        var a = FloatArray(w * h) { i -> val c = pixels[i]; 0.2126f * linear[c shr 16 and 255] + 0.7152f * linear[c shr 8 and 255] + 0.0722f * linear[c and 255] }
        repeat(2) {
            val b = FloatArray(w * h)
            for (y in 0 until h) for (x in 0 until w) { var s = 0f; for (d in -radius..radius) s += a[y * w + (x + d).coerceIn(0, w - 1)]; b[y * w + x] = s / (2 * radius + 1) }
            val c = FloatArray(w * h)
            for (y in 0 until h) for (x in 0 until w) { var s = 0f; for (d in -radius..radius) s += b[(y + d).coerceIn(0, h - 1) * w + x]; c[y * w + x] = s / (2 * radius + 1) }
            a = c
        }
        return a
    }

    /** White pixels where dark ink belongs and clear ones elsewhere, [FINER] times as large each way so the edge is clean. */
    fun mask(light: FloatArray, w: Int, h: Int): IntArray {
        val mw = w * FINER; val mh = h * FINER
        return IntArray(mw * mh) { i ->
            val fx = ((i % mw + 0.5f) / FINER - 0.5f).coerceIn(0f, w - 1f); val fy = ((i / mw + 0.5f) / FINER - 0.5f).coerceIn(0f, h - 1f)
            val x = fx.toInt(); val y = fy.toInt(); val x1 = minOf(x + 1, w - 1); val y1 = minOf(y + 1, h - 1)
            val tx = fx - x; val ty = fy - y
            val v = (light[y * w + x] * (1 - tx) + light[y * w + x1] * tx) * (1 - ty) + (light[y1 * w + x] * (1 - tx) + light[y1 * w + x1] * tx) * ty
            val a = ((v - EVEN) / 0.012f + 0.5f).coerceIn(0f, 1f)
            ((a * 255).toInt() shl 24) or 0xFFFFFF
        }
    }
}

/** The time as people say it, in two lines: "Nine", "forty-one". */
object Spoken {
    private val ONES = listOf("", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
    private val TENS = listOf("", "", "twenty", "thirty", "forty", "fifty")
    fun hour(h: Int) = ONES[(h + 11) % 12 + 1].replaceFirstChar(Char::uppercase)
    fun minute(m: Int) = when {
        m == 0 -> "o\u2019clock"
        m < 10 -> "oh ${ONES[m]}"
        m < 20 -> ONES[m]
        m % 10 == 0 -> TENS[m / 10]
        else -> "${TENS[m / 10]}-${ONES[m % 10]}"
    }
}
