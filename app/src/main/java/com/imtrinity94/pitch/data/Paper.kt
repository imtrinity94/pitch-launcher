package com.imtrinity94.pitch.data

import android.content.Context
import android.net.Uri

data class Story(val id: String, val title: String, val dek: String, val link: String, val source: String, val at: Long, val picture: String)

/** The latest edition of The Hinge Times, read from that app on this phone. */
object Paper {
    const val APP = "com.imtrinity94.hingetimes"
    private val LATEST: Uri = Uri.parse("content://com.imtrinity94.hingetimes.stories/latest")

    fun installed(c: Context) = runCatching { c.packageManager.getPackageInfo(APP, 0) }.isSuccess

    /** Null when the installed version does not share its stories with Pitch. */
    fun stories(c: Context): List<Story>? = runCatching {
        c.contentResolver.query(LATEST, null, null, null, null)?.use { r ->
            val out = ArrayList<Story>()
            // Columns: id, title, dek, link, source, date, picture.
            while (r.moveToNext()) out += Story(r.getString(0), r.getString(1).orEmpty(), r.getString(2).orEmpty(), r.getString(3).orEmpty(), r.getString(4).orEmpty(), r.getLong(5), if (r.columnCount > 6) r.getString(6).orEmpty() else "")
            out.filter { it.title.isNotBlank() }
        }
    }.getOrNull()
}
