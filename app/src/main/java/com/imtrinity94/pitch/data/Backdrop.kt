package com.imtrinity94.pitch.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color

/**
 * Android shows the home wallpaper for a moment while apps open and close, even behind a home screen that covers it.
 * A plain wallpaper in the page's own colour makes that moment invisible. The lock screen keeps its picture.
 */
object Backdrop {
    fun paint(c: Context, black: Boolean): Boolean = runCatching {
        val w = WallpaperManager.getInstance(c)
        if (!w.isWallpaperSupported || !w.isSetWallpaperAllowed) return false
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(if (black) Color.BLACK else Color.WHITE) }
        w.setBitmap(b, null, false, WallpaperManager.FLAG_SYSTEM) != 0
    }.getOrDefault(false)
}
