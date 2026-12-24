package com.imtrinity94.pitch.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.view.WindowManager
import com.imtrinity94.pitch.core.Pic
import com.imtrinity94.pitch.ui.wallBitmap

/**
 * Android shows the home wallpaper for a moment while apps open and close, even behind a home screen that covers it.
 * A plain wallpaper in the page's own colour makes that moment invisible, and the lock screen keeps its picture.
 * If the owner asks for it, both show the same wallpaper as Pitch instead.
 */
object Backdrop {
    fun plain(c: Context, black: Boolean): Boolean = put(c, Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(if (black) Color.BLACK else Color.WHITE) }, WallpaperManager.FLAG_SYSTEM)

    /** Pitch's own wallpaper on the home and lock screens. [pic] is one of the owner's pictures, or null for [wall]. */
    fun whole(c: Context, pic: Pic?, wall: WallName, black: Boolean, wide: Boolean): Boolean = runCatching {
        val (w, h) = if (Build.VERSION.SDK_INT >= 30) c.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds.let { it.width() to it.height() } else c.resources.displayMetrics.let { it.widthPixels to it.heightPixels }
        val b = if (pic != null) Pictures.cut(Pictures.read(c, pic.id) ?: return false, pic, wide, w, h) else wallBitmap(c, wall, black, wide, w, h)
        put(c, b, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
    }.getOrDefault(false)

    private fun put(c: Context, b: Bitmap, where: Int): Boolean = runCatching {
        val w = WallpaperManager.getInstance(c)
        if (!w.isWallpaperSupported || !w.isSetWallpaperAllowed) return false
        w.setBitmap(b, null, false, where) != 0
    }.getOrDefault(false)
}
