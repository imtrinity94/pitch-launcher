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

    @Test fun pairsAreShared() {
        assertEquals(15 to 0, Day.pairs(8, 15)); assertEquals(15 to 2, Day.pairs(9, 15)); assertEquals(14 to 0, Day.pairs(7, 15))
        assertEquals(10 to 2, Day.pairs(8, 10)); assertEquals(10 to 2, Day.pairs(6, 10)); assertEquals(8 to 2, Day.pairs(5, 10)); assertEquals(5 to 2, Day.pairs(9, 5)); assertEquals(4 to 0, Day.pairs(2, 10)); assertEquals(0 to 0, Day.pairs(-1, 6))
    }

    @Test fun skies() {
        assertEquals(Sky.SUN, Sky.of(0, true)); assertEquals(Sky.MOON, Sky.of(0, false)); assertEquals(Sky.SOME_MOON, Sky.of(2, false)); assertEquals(Sky.CLOUD, Sky.of(3, true)); assertEquals(Sky.FOG, Sky.of(45, true))
        assertEquals(Sky.RAIN, Sky.of(61, true)); assertEquals(Sky.RAIN, Sky.of(82, false)); assertEquals(Sky.SNOW, Sky.of(86, true)); assertEquals(Sky.STORM, Sky.of(95, true)); assertEquals(Sky.HAIL, Sky.of(99, true)); assertEquals(null, Sky.of(-1, true))
    }

    @Test fun newApps() {
        val day = 86_400_000L
        assertEquals(true, Day.isNew(5 * day, day, 6 * day - 1, 1)); assertEquals(false, Day.isNew(5 * day, day, 6 * day, 1)); assertEquals(true, Day.isNew(5 * day, day, 11 * day, 7))
        assertEquals(false, Day.isNew(5 * day, day, 5 * day, 0)); assertEquals(false, Day.isNew(day, 5 * day, 5 * day, 30))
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

    @Test fun picturesFillTheScreenAndStayInside() {
        val wide = com.imtrinity94.pitch.core.Frame()
        val p = wide.part(4000f, 3000f, 1080f, 2520f)
        assertEquals(3000f, p[3], 1f); assertEquals(3000f * 1080 / 2520, p[2], 1f); assertEquals((4000 - p[2]) / 2, p[0], 1f)
        // Dragging right shows what lies to the left, and never leaves the picture.
        val left = wide.moved(4000f, 3000f, 1080f, 2520f, 300f, 0f, 1f)
        assertEquals(p[0] - 300f * 3000 / 2520, left.part(4000f, 3000f, 1080f, 2520f)[0], 1f)
        assertEquals(0f, wide.moved(4000f, 3000f, 1080f, 2520f, 99999f, 0f, 1f).x, 0f)
        // Zooming keeps the middle.
        val z = wide.copy(x = 0.3f).moved(4000f, 3000f, 1080f, 2520f, 0f, 0f, 2f)
        val a = wide.copy(x = 0.3f).part(4000f, 3000f, 1080f, 2520f); val b = z.part(4000f, 3000f, 1080f, 2520f)
        assertEquals(a[0] + a[2] / 2, b[0] + b[2] / 2, 1f); assertEquals(a[1] + a[3] / 2, b[1] + b[3] / 2, 1f)
        val pic = com.imtrinity94.pitch.core.Pic("7", z, left, 2)
        assertEquals(pic, com.imtrinity94.pitch.core.Pic.of(pic.line())); assertEquals(null, com.imtrinity94.pitch.core.Pic.of("broken|1"))
    }

    @Test fun darkInkOnlyOverBrightParts() {
        val light = com.imtrinity94.pitch.core.Light; val w = 192; val h = 60; val fine = light.FINER
        val px = IntArray(w * h) { if (it % w < 80) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        // A small bright spot is not worth a change of ink.
        px[w * 30 + 20] = 0xFFFFFFFF.toInt()
        val m = light.mask(light.votes(px, w, h), w, h); val row = w * fine * 90
        assertEquals(0, m[row + 20 * fine] ushr 24)
        // The ink changes on the edge itself, not before it.
        assertEquals(0, m[row + 79 * fine] ushr 24); assertEquals(255, m[row + 81 * fine] ushr 24)
    }

    @Test fun timeInWords() {
        val s = com.imtrinity94.pitch.core.Spoken
        assertEquals("Twelve", s.hour(0)); assertEquals("Nine", s.hour(21)); assertEquals("o\u2019clock", s.minute(0))
        assertEquals("oh five", s.minute(5)); assertEquals("thirteen", s.minute(13)); assertEquals("forty", s.minute(40)); assertEquals("forty-one", s.minute(41))
    }

    @Test fun lineIconsAreFoundAndMadeToShow() {
        val W = 0xFFFFFFFF.toInt(); val K = 0xFF000000.toInt(); val none = 0x00FFFFFF
        val white = IntArray(100) { if (it % 7 == 0) W else none }
        assertTrue(Tone.line(white)); assertTrue(Tone.lost(white, false)); assertFalse(Tone.lost(white, true))
        val dark = IntArray(100) { if (it % 7 == 0) K else none }
        assertTrue(Tone.lost(dark, true)); assertFalse(Tone.lost(dark, false))
        // Yellow is pale on white, and two colours are not a line drawing.
        assertTrue(Tone.lost(IntArray(100) { if (it % 5 == 0) 0xFFFFF27A.toInt() else none }, false))
        val two = IntArray(100) { if (it % 5 == 0) (if (it % 2 == 0) 0xFFE53935.toInt() else W) else none }
        assertFalse(Tone.line(two)); assertFalse(Tone.lost(two, false))
        assertFalse(Tone.line(IntArray(100) { W }))
        assertEquals(K, Tone.flip(W)); assertEquals(W, Tone.flip(K)); assertEquals(0xFF800000.toInt(), Tone.flip(0xFFFF7F7F.toInt()))
    }

    @Test fun numbersAndMessages() {
        assertTrue(Search.sameNumber("+91 98765 43210", "098765-43210")); assertFalse(Search.sameNumber("9876543210", "9876543211"))
        assertFalse(Search.sameNumber("VM-HDFCBK", "HDFCBK")); assertFalse(Search.sameNumber("", "")); assertFalse(Search.sameNumber("121", "121"))
        assertEquals("Your code is 1234", Search.around("Your code\n is  1234", "code"))
        val cut = Search.around("Dear customer, we are happy to say that your parcel arrives today", "parcel")
        assertTrue(cut.startsWith("\u2026")); assertTrue(cut.indexOf("parcel") in 1..26)
        assertEquals(cut, Search.around("Dear customer, we are happy to say that your parcel arrives today", "PARCEL"))
    }

    @Test fun stampsMakeOneFlatShape() {
        val n = 96; val white = -1; val blue = 0xFF2A5CC8.toInt()
        fun draw(f: (Int, Int) -> Int) = IntArray(n * n) { f(it % n, it / n) }
        fun bar(x: Int, y: Int) = x in 40..56 && y in 24..72
        // A white bar on a blue tile: the bar is kept and the tile is not.
        val a = Stamp.of(null, draw { x, y -> if (bar(x, y)) white else blue }, n)!!
        assertEquals(255, a[48 * n + 48]); assertEquals(0, a[48 * n + 10])
        // The same on a tile that fades from one colour to another.
        val b = Stamp.of(null, draw { x, y -> if (bar(x, y)) white else 0xFF000000.toInt() or (240 - y * 2 shl 16) or (y shl 8) or 90 + y }, n)!!
        assertEquals(255, b[48 * n + 48]); assertEquals(0, b[90 * n + 10])
        // A free-standing blue block with a white bar in it stays a block with an opening.
        val front = draw { x, y -> if (x !in 20..76 || y !in 20..76) 0 else if (bar(x, y)) white else blue }
        val c = Stamp.of(front, front, n)!!
        assertEquals(255, c[48 * n + 25]); assertEquals(0, c[48 * n + 48]); assertEquals(0, c[5])
        // A folder is solid too, but its tab makes it a drawing.
        assertTrue(Stamp.ok(IntArray(n * n) { val x = it % n; val y = it / n; if (x in 10..85 && y in 20..80 && (x < 45 || y > 30)) 255 else 0 }, n))
        // A plain square has nothing to show.
        assertNull(Stamp.of(null, draw { _, _ -> blue }, n))
    }

    @Test fun iconColoursAreEven() {
        for (c in listOf(0x36314F, 0xFAB530, 0x157537, 0x0AAAF3)) { val x = 1.05 / (Tone.light(Tone.even(c, false)) + 0.05); assertTrue("$x", x in 3.6..6.8) }
    }

    @Test fun yearFills() {
        val y = Year(200, false)
        assertEquals(165, y.left); assertEquals(6, y.months.indexOfFirst { it.now }); assertEquals(200f / 365, y.months[6].over, 1e-6f)
        assertEquals(y.months[5].to, y.months[5].over, 1e-6f); assertEquals(y.months[7].from, y.months[7].over, 1e-6f)
        assertEquals(1, Year(60, true).months.indexOfFirst { it.now }); assertEquals(2, Year(60, false).months.indexOfFirst { it.now })
        assertEquals(listOf(0L, 0L, 1L, 52L, 5463L, 9999L), listOf(1 to 0, 1 to 52, 1 to 53, 2 to 1300, 200 to 582, 365 to 1439).map { Year(it.first, false, it.second).gone }); assertEquals(listOf(0, 0, 1, 28, 52), listOf(1, 7, 8, 200, 365).map { Year(it, false).week }); assertEquals(52, Year(366, true).week)
        assertEquals(0, Year(366, true).left); assertEquals(1f, Year(365, false).months[11].over, 1e-6f); assertEquals(0, Year(1, false).months.indexOfFirst { it.now })
    }

    @Test fun alarmSteps() {
        assertEquals(listOf(465, 460, 465, 480, 450), listOf(Day.step(463, 5), Day.step(463, -5), Day.step(460, 5), Day.step(463, 30), Day.step(463, -30)))
        assertEquals(464, Day.step(463, 1)); assertEquals(1439, Day.step(0, -1)); assertEquals(455, Day.step(460, -5)); assertEquals(0, Day.step(1438, 5)); assertEquals(1435, Day.step(0, -5)); assertEquals(1410, Day.step(0, -30))
    }

    @Test fun everyWallpaperHasBothDrawings() {
        val plain = setOf(com.imtrinity94.pitch.data.WallName.NONE, com.imtrinity94.pitch.data.WallName.PAPER)
        val drawn = com.imtrinity94.pitch.data.WallName.entries - plain
        assertEquals(50, drawn.count { it.light }); assertEquals(50, drawn.count { !it.light })
        for (w in drawn) for (s in listOf("cover", "inner")) {
            val lines = java.io.File("src/main/assets/walls/${w.name.lowercase()}_$s.txt").readLines()
            assertEquals(w.name, 'S', lines[0][0]); assertEquals(w.name, lines.count { it[0] == 'C' }, lines.count { it == "E" })
        }
    }
}
