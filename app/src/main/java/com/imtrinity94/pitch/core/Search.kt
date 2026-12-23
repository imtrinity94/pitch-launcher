package com.imtrinity94.pitch.core

import java.text.Normalizer

/** Finds names from typed text, matching the start of any word. */
object Search {
    private val marks = Regex("\\p{Mn}+")
    private val splitter = Regex("[^\\p{L}\\p{N}]+")

    fun fold(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(marks, "").lowercase()

    /** Words, also split where a capital starts inside a word, so "YouTube" matches "tube". */
    private fun words(name: String): List<String> =
        name.replace(Regex("(\\p{Ll})(\\p{Lu})"), "$1 $2").split(splitter).filter { it.isNotEmpty() }.map(::fold)

    /** Lower is better; null means no match. */
    fun text(name: String, query: String): Int? {
        val q = fold(query).split(splitter).filter { it.isNotEmpty() }.joinToString("")
        if (q.isEmpty()) return 0
        val w = words(name)
        for (i in w.indices) if (w.drop(i).joinToString("").startsWith(q)) return i
        return if (q.length >= 3 && w.joinToString("").contains(q)) 9 else null
    }

    /** The same phone number, with or without a country code, spaces or dashes. Names of senders, such as "HDFCBK", never match. */
    fun sameNumber(a: String, b: String): Boolean {
        if (a.any { it.isLetter() } || b.any { it.isLetter() }) return false
        val x = a.filter { it.isDigit() }; val y = b.filter { it.isDigit() }
        return minOf(x.length, y.length) >= 7 && x.takeLast(9) == y.takeLast(9)
    }

    /** One line of [text] with [q] near its start. */
    fun around(text: String, q: String): String {
        val t = text.replace(Regex("\\s+"), " ").trim()
        val i = t.indexOf(q, ignoreCase = true)
        if (i <= 18) return t.take(160)
        val from = t.lastIndexOf(' ', i - 8).let { if (it < 0 || i - it > 24) i - 8 else it + 1 }
        return "\u2026" + t.substring(from).take(160)
    }

    /** Items under their first letter, A to Z, with everything else under "#" at the end. Accents are ignored. */
    fun <T> byLetter(items: List<T>, name: (T) -> String): List<Pair<String, List<T>>> =
        items.sortedBy { fold(name(it)) }.groupBy { x -> fold(name(x)).trimStart().firstOrNull()?.takeIf { it in 'a'..'z' }?.uppercase() ?: "#" }
            .toList().sortedBy { if (it.first == "#") "~" else it.first }

    /** Matches in order: better match first, then the likelier app, then the shorter name. */
    fun <T> find(items: List<T>, name: (T) -> String, likely: (T) -> Double, match: (String) -> Int?): List<T> =
        items.mapNotNull { x -> match(name(x))?.let { Triple(x, it, likely(x)) } }
            .sortedWith(compareBy<Triple<T, Int, Double>> { it.second }.thenByDescending { it.third }.thenBy { name(it.first).length }.thenBy { name(it.first) })
            .map { it.first }
}
