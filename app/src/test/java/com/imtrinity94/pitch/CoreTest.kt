package com.imtrinity94.pitch

import com.imtrinity94.pitch.core.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CoreTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(day: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, day, h, m).atZone(zone).toInstant().toEpochMilli()
    private val min = 60_000L

    @Test fun screenTimeCountsOnlyToday() {
        val s = listOf(Step("a", "1", Move.SHOW, -5 * min), Step("a", "1", Move.HIDE, 10 * min), Step("b", "1", Move.SHOW, 12 * min), Step("", "", Move.OFF, 15 * min))
        assertEquals(mapOf("a" to 10 * min, "b" to 3 * min), Day.screenTime(s, 0, 60 * min))
    }

    @Test fun lateHideDoesNotStopTheNextScreen() {
        val s = listOf(Step("a", "1", Move.SHOW, 0), Step("a", "2", Move.SHOW, 5 * min), Step("a", "1", Move.HIDE, 5 * min + 9), Step("a", "2", Move.HIDE, 20 * min))
        assertEquals(20 * min, Day.screenTime(s, 0, 60 * min)["a"])
        assertEquals(listOf("a" to 0L), Day.openings(s, -1))
    }

    @Test fun recentIsNewestFirstWithoutRepeats() {
        val l = listOf(Launch("a", 1), Launch("b", 2), Launch("a", 3), Launch("gone", 9))
        assertEquals(listOf("a", "b"), Day.recent(l, setOf("a", "b", "c"), 5))
    }

    @Test fun rowsAreShared() {
        assertEquals(6 to 4, Day.share(10, 6)); assertEquals(8 to 2, Day.share(10, 10)); assertEquals(5 to 0, Day.share(5, 6)); assertEquals(0 to 0, Day.share(-1, 6)); assertEquals(6 to 5, Day.share(20, 6))
    }

    @Test fun times() {
        assertEquals("", Day.spent(59_000)); assertEquals("52 min", Day.spent(52 * min)); assertEquals("2 h 48 min", Day.spent(168 * min)); assertEquals("1 h", Day.spent(60 * min))
        assertEquals("10:00", Day.left(10 * min)); assertEquals("0:01", Day.left(1)); assertEquals("1:05:00", Day.left(65 * min))
    }

    @Test fun iconColours() {
        val green = IntArray(100) { if (it < 60) 0xFF25D366.toInt() else 0xFFFFFFFF.toInt() }
        assertEquals(0x25D366, Tone.main(green)); assertNull(Tone.main(IntArray(100) { 0xFF202020.toInt() })); assertNull(Tone.main(IntArray(0)))
        for (c in listOf(0x0A66C2, 0x611F69, 0x25D366, 0xFFFF00, 0x000000, 0xFFFFFF)) {
            assertTrue((Tone.light(Tone.readable(c, true)) + 0.05) / 0.05 >= 5.4)
            assertTrue(1.05 / (Tone.light(Tone.readable(c, false)) + 0.05) >= 5.4)
        }
    }

    @Test fun habitsRiseAtTheirHour() {
        val l = (14..18).flatMap { listOf(Launch("maps", at(it, 8)), Launch("video", at(it, 21))) }
        val all = setOf("maps", "video")
        assertEquals("maps", Ranker.rank(l, all, Hints(), at(21, 8, 10), zone, 1)[0].key)
        assertEquals("video", Ranker.rank(l, all, Hints(), at(21, 20, 45), zone, 1)[0].key)
        assertEquals("maps", Ranker.rank(l, all, Hints(not = setOf("video")), at(21, 21), zone, 1)[0].key)
    }

    @Test fun typedSearch() {
        assertNotNull(Search.text("YouTube", "tube")); assertNotNull(Search.text("Google Pay", "google p")); assertNull(Search.text("Maps", "ps"))
    }
}
