package com.imtrinity94.pitch.core

/** How far a year is: [day] counts from 1, on 1 January. */
class Year(val day: Int, leap: Boolean) {
    val days = if (leap) 366 else 365
    val left = days - day

    /** For each month where it starts and ends in the year, and up to where it is over, all from 0 to 1. Today counts as over. */
    val months: List<Month> = buildList {
        var at = 0
        for (n in intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)) {
            add(Month(at.toFloat() / days, (at + n).toFloat() / days, day.coerceIn(at, at + n).toFloat() / days, day in at + 1..at + n)); at += n
        }
    }

    class Month(val from: Float, val to: Float, val over: Float, val now: Boolean)
}
