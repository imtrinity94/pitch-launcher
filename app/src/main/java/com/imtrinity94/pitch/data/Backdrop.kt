package com.imtrinity94.pitch.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface
import com.imtrinity94.pitch.core.Pic
import com.imtrinity94.pitch.ui.wallBitmap

/**
 * Android shows the home wallpaper for a moment while apps open and close, even behind a home screen that covers it.
 * A plain wallpaper in the page's own colour makes that moment invisible, and the lock screen keeps its picture.
 * If the owner asks for it, both show the same wallpaper as Pitch instead.
 */
object Backdrop {
    fun plain(c: Context, black: Boolean): Boolean = put(c, Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(if (black) Color.BLACK else Color.WHITE) }, WallpaperManager.FLAG_SYSTEM)

    /** The screen in use: its size held upright, and whether it is the big one. Turning the phone or splitting the screen changes neither. */
    @Suppress("DEPRECATION")
    fun screen(c: Context): Triple<Int, Int, Boolean> {
        val m = DisplayMetrics()
        val d = c.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).apply { getRealMetrics(m) }
        val turned = d.rotation == Surface.ROTATION_90 || d.rotation == Surface.ROTATION_270
        return Triple(if (turned) m.heightPixels else m.widthPixels, if (turned) m.widthPixels else m.heightPixels, minOf(m.widthPixels, m.heightPixels) / m.density >= 600)
    }

    /** Pitch's own wallpaper on the home and lock screens, in the size [at]. [pic] is one of the owner's pictures, or null for [wall]. */
    fun whole(c: Context, pic: Pic?, wall: WallName, black: Boolean, at: Triple<Int, Int, Boolean>): Boolean = runCatching {
        val (w, h, wide) = at
        val b = if (pic != null) Pictures.cut(Pictures.read(c, pic.id) ?: return false, pic, wide, w, h) else wallBitmap(c, wall, black, wide, w, h)
        put(c, b, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
    }.getOrDefault(false)

    /** The numbers Android gives the wallpapers now on the home and lock screens. A new wallpaper gets a new number. */
    fun ids(c: Context): Set<String> = runCatching {
        val w = WallpaperManager.getInstance(c)
        listOf(WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK).map { w.getWallpaperId(it) }.filter { it > 0 }.map { "$it" }.toSet()
    }.getOrDefault(emptySet())

    private fun put(c: Context, b: Bitmap, where: Int): Boolean = runCatching {
        val w = WallpaperManager.getInstance(c)
        if (!w.isWallpaperSupported || !w.isSetWallpaperAllowed) return false
        w.setBitmap(b, null, false, where) != 0
    }.getOrDefault(false)
}
