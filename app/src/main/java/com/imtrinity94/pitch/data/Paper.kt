package com.imtrinity94.pitch.data

import android.content.Context
import android.net.Uri

/** [tone] is that source's picture setting in The Hinge Times: SOFT, BW, ORIGINAL or HIDDEN. */
data class Story(val id: String, val title: String, val dek: String, val link: String, val source: String, val at: Long, val picture: String, val tone: String)

/** [theme] is the paper chosen in The Hinge Times, which its picture tones depend on. Older versions don't share it, then it is "". [updated] is 0 when unknown. */
class Edition(val stories: List<Story>, val theme: String, val updated: Long)

/** What an update brought: [fresh] new stories, and how many of the [feeds] sources couldn't be reached. [late]: it takes long, and that app carries on by itself. */
class Fetched(val fresh: Int, val failed: Int, val feeds: Int, val late: Boolean = false)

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
            Edition(out.filter { it.title.isNotBlank() }, r.extras?.getString("theme").orEmpty(), r.extras?.getLong("updated") ?: 0L)
        }
    }.getOrNull()

    /**
     * Asks The Hinge Times to fetch its sources now, without opening it, and waits until the stories are saved. Android starts that app if it isn't running.
     * Null when the installed version can't do this. Through an unstable client, so Pitch doesn't go down with it if that app stops halfway.
     */
    fun update(c: Context): Result<Fetched?> = runCatching {
        val client = c.contentResolver.acquireUnstableContentProviderClient(LATEST) ?: return@runCatching null
        client.use { it.call("update", null, null) }?.let { Fetched(it.getInt("fresh"), it.getInt("failed"), it.getInt("feeds"), it.getBoolean("late")) }
    }
}
