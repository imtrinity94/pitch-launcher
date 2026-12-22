package com.imtrinity94.pitch.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min

/** One app opened at one moment. [key] identifies the app and the user profile it belongs to. */
data class Launch(val key: String, val at: Long)

/** What is true right now, and what the owner does not want suggested. */
data class Hints(
    val not: Set<String> = emptySet(),
    val unread: Map<String, Int> = emptyMap(),
    /** audio apps, only when earbuds or headphones are connected */
    val audio: Set<String> = emptySet(),
    /** sensible apps for a phone that has learnt nothing yet, best first */
    val starters: List<String> = emptyList(),
)

data class Ranked(val key: String, val why: String)

/**
 * Suggests the apps most likely to be wanted now. The owner's own picks are never touched by this.
 *
 * Each past launch counts for more when it happened near this time of day, on the same kind of day,
 * and recently. Old habits fade with a half-life of about ten days, so a new job, leave or travel
 * takes over by itself.
 */
object Ranker {
    private const val DAY = 86_400_000.0
    private const val SPREAD_MINUTES = 60.0
    private const val STEADY = 4.0
    const val KEEP_DAYS = 42

    fun scores(launches: List<Launch>, now: Long, zone: ZoneId): Map<String, Double> {
        val t = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
        val minute = t.hour * 60 + t.minute
        val weekend = isWeekend(t)
        val out = HashMap<String, Double>()
        for (l in launches) {
            val age = (now - l.at) / DAY
            if (age < 0 || age > KEEP_DAYS) continue
            val lt = LocalDateTime.ofInstant(Instant.ofEpochMilli(l.at), zone)
            val gap = abs(minute - (lt.hour * 60 + lt.minute)).let { min(it, 1440 - it) }
            val near = exp(-(gap * gap) / (2 * SPREAD_MINUTES * SPREAD_MINUTES))
            val sameDay = if (isWeekend(lt) == weekend) 1.0 else 0.35
            val fresh = exp(-age / 14.4)
            out.merge(l.key, fresh * (near * sameDay + 0.04), Double::plus)
        }
        return out
    }

    fun rank(
        launches: List<Launch>,
        installed: Set<String>,
        hints: Hints,
        now: Long,
        zone: ZoneId,
        count: Int = 5,
        clock: (Int) -> String = { "%d:00".format(it) },
    ): List<Ranked> {
        val base = scores(launches, now, zone)
        val top = base.values.maxOrNull() ?: 0.0

        val score = HashMap<String, Double>()
        for (k in installed) {
            if (k in hints.not) continue
            // STEADY keeps one or two early launches from jumping straight to the top.
            var s = (base[k] ?: 0.0) / (top + STEADY)
            if ((hints.unread[k] ?: 0) > 0) s += 0.25
            if (k in hints.audio) s += 0.5
            val starter = hints.starters.indexOf(k)
            // Starters only fill gaps: their weight vanishes once there is a real history.
            if (starter >= 0) s += (0.2 - starter * 0.01).coerceAtLeast(0.02) / (1 + launches.size / 20.0)
            if (s > 0) score[k] = s
        }
        // "Often" is only said of an app opened near this time on at least three different days.
        val nowAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
        val often = launches.filter { it.at <= now }.map { it.key to LocalDateTime.ofInstant(Instant.ofEpochMilli(it.at), zone) }
            .filter { (_, t) -> abs(t.hour * 60 + t.minute - nowAt.hour * 60 - nowAt.minute).let { min(it, 1440 - it) } <= 75 }
            .groupBy({ it.first }, { it.second.toLocalDate() }).filterValues { it.toSet().size >= 3 }.keys
        val hour = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone).hour
        val chosen = score.entries.sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key }).take(count).map { it.key }
        return chosen.map { k ->
            val unread = hints.unread[k] ?: 0
            Ranked(
                k,
                when {
                    unread > 0 -> "$unread new"
                    k in hints.audio -> "Earbuds connected"
                    k in often -> "Often around ${clock(hour)}"
                    else -> ""
                },
            )
        }
    }

    private fun isWeekend(t: LocalDateTime) = t.dayOfWeek == DayOfWeek.SATURDAY || t.dayOfWeek == DayOfWeek.SUNDAY
}
