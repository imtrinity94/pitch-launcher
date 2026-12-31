package com.imtrinity94.pitch.core

import kotlin.math.roundToInt

/** How far a year is: [day] counts from 1, on 1 January. */
class Year(val day: Int, leap: Boolean) {
    val days = if (leap) 366 else 365
    val left = days - day

    /** The week of today from 0 to 52. The last one is only a day or two long. */
    val week = (day - 1) / 7

    /** How much is gone, today included. It says 100 only on the last day. */
    val percent = if (left == 0) 100 else (day * 100f / days).roundToInt().coerceAtMost(99)

    /** For each month where it starts and ends in the year, and up to where it is over, all from 0 to 1. Today counts as over. */
    val months: List<Month> = buildList {
        var at = 0
        for (n in intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)) {
            add(Month(at.toFloat() / days, (at + n).toFloat() / days, day.coerceIn(at, at + n).toFloat() / days, day in at + 1..at + n)); at += n
        }
    }

    class Month(val from: Float, val to: Float, val over: Float, val now: Boolean)
}
