package com.imtrinity94.pitch.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.imtrinity94.pitch.core.Light
import com.imtrinity94.pitch.core.Pic
import java.io.File

/** The owner's own wallpapers. Pitch keeps a copy, so the original can be moved or deleted. */
object Pictures {
    /** Enough for the Fold's inner screen. */
    private const val LONGEST = 2600

    fun file(c: Context, id: String) = File(File(c.filesDir, "walls").apply { mkdirs() }, "$id.jpg")

    /** Copies a chosen picture the right way up, and returns its name here, or null if it can't be read. */
    suspend fun add(c: Context, from: Uri): String? = runCatching {
        val ask = ImageRequest.Builder(c).data(from).size(LONGEST).precision(Precision.INEXACT).allowHardware(false).memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.DISABLED).build()
        val b = (c.imageLoader.execute(ask).drawable as BitmapDrawable).bitmap
        val id = System.currentTimeMillis().toString(36)
        val to = file(c, id)
        val ok = to.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        if (ok) id else { to.delete(); null }
    }.getOrNull()

    fun read(c: Context, id: String): Bitmap? = runCatching { BitmapFactory.decodeFile(file(c, id).path) }.getOrNull()

    /** The part of [b] that shows on a screen of [w] by [h], already darkened. */
    fun cut(b: Bitmap, p: Pic, wide: Boolean, w: Int, h: Int): Bitmap {
        val f = p.frame(wide).part(b.width.toFloat(), b.height.toFloat(), w.toFloat(), h.toFloat())
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            drawColor(Color.BLACK)
            // Placed by scaling the whole picture, so framing is exact to less than a pixel.
            save(); scale(w / f[2], h / f[3]); translate(-f[0], -f[1]); drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG)); restore()
            drawColor(Color.argb((Pic.SHADES[p.shade] * 255).toInt(), 0, 0, 0))
        }
        return out
    }

    /** Where text over [shown] has to be dark, and whether the status icons do. */
    fun ink(shown: Bitmap): Pair<Bitmap, Boolean> {
        val w = 96; val h = (96f * shown.height / shown.width).toInt().coerceIn(24, 400)
        // In two steps, so thin bright lines are averaged and not skipped.
        val half = Bitmap.createScaledBitmap(shown, w * 4, h * 4, true)
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(small).drawBitmap(Bitmap.createScaledBitmap(half, w * 2, h * 2, true), Rect(0, 0, w * 2, h * 2), RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        val px = IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
        val light = Light.smooth(px, w, h)
        val mask = Light.mask(light, w, h)
        val top = light.take(w * (h / 28).coerceAtLeast(1)).average()
        return Bitmap.createBitmap(mask, w * Light.FINER, h * Light.FINER, Bitmap.Config.ARGB_8888) to (top > Light.EVEN)
    }
}
