package com.imtrinity94.pitch.data

import android.content.Context
import android.net.Uri

/** [tone] is that source's picture setting in The Hinge Times: SOFT, BW, ORIGINAL or HIDDEN. */
data class Story(val id: String, val title: String, val dek: String, val link: String, val source: String, val at: Long, val picture: String, val tone: String)

/** How the owner's paper is set in The Hinge Times. */
data class Print(val theme: String, val font: String, val scale: Float)

/** [print] is null when the installed version shares stories but not its settings. */
class Edition(val stories: List<Story>, val print: Print?)

/** The latest edition of The Hinge Times, read from that app on this phone. */
object Paper {
    const val APP = "com.imtrinity94.hingetimes"
    private val LATEST: Uri = Uri.parse("content://com.imtrinity94.hingetimes.stories/latest")

    fun installed(c: Context) = runCatching { c.packageManager.getPackageInfo(APP, 0) }.isSuccess

    /** Null when the installed version does not share its stories with Pitch. */
    fun read(c: Context): Edition? = runCatching {
        c.contentResolver.query(LATEST, null, null, null, null)?.use { r ->
            val out = ArrayList<Story>()
            // Columns: id, title, dek, link, source, date, picture, tone. Older versions stop earlier.
            fun more(i: Int, otherwise: String) = if (r.columnCount > i) r.getString(i) ?: otherwise else otherwise
            while (r.moveToNext()) out += Story(r.getString(0), r.getString(1).orEmpty(), r.getString(2).orEmpty(), r.getString(3).orEmpty(), r.getString(4).orEmpty(), r.getLong(5), more(6, ""), more(7, "ORIGINAL"))
            val x = r.extras
            val theme = x?.getString("theme")
            Edition(out.filter { it.title.isNotBlank() }, theme?.let { Print(it, x.getString("font") ?: "TIMES", x.getFloat("textScale", 1f).coerceIn(0.8f, 1.5f)) })
        }
    }.getOrNull()
}
