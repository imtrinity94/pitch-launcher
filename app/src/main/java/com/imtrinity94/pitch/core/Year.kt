package com.imtrinity94.pitch.core

/** How far a year is: [day] counts from 1, on 1 January, and [minute] from midnight. */
class Year(val day: Int, leap: Boolean, minute: Int = 0) {
    val days = if (leap) 366 else 365
    val left = days - day

    /** The week of today from 0 to 52. The last one is only a day or two long. */
    val week = (day - 1) / 7

    /** How much is gone, to the minute, in hundredths of a percent. It grows by one about every 53 minutes, and is never rounded up. */
    val gone = ((day - 1) * 1440L + minute) * 10_000 / (days * 1440L)

    /** For each month where it starts and ends in the year, and up to where it is over, all from 0 to 1. Today counts as over. */
    val months: List<Month> = buildList {
        var at = 0
        for (n in intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)) {
            add(Month(at.toFloat() / days, (at + n).toFloat() / days, day.coerceIn(at, at + n).toFloat() / days, day in at + 1..at + n)); at += n
        }
    }

    class Month(val from: Float, val to: Float, val over: Float, val now: Boolean)
}
