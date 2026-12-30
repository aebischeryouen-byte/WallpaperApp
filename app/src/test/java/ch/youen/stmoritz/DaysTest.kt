package ch.youen.stmoritz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DaysTest {
    private val days = listOf(Day(1, "A", 3, 14, 0, "birthday"), Day(2, "B", 8, 21, 2027, "fireworks"), Day(3, "C", 2, 29, 0, "hearts"), Day(4, "D", 3, 14, 0, "snow"))
    @Test fun dates() {
        assertEquals(setOf("birthday", "snow"), Days.on(days, 2030, 3, 14)); assertEquals(setOf("fireworks"), Days.on(days, 2027, 8, 21)); assertEquals(emptySet<String>(), Days.on(days, 2028, 8, 21))
        assertEquals(setOf("hearts"), Days.on(days, 2027, 2, 28)); assertEquals(emptySet<String>(), Days.on(days, 2028, 2, 28)); assertEquals(setOf("hearts"), Days.on(days, 2028, 2, 29))
    }
    private fun events(m: Int, d: Int, h: Double, place: Int, own: Set<String> = emptySet(), off: Set<String> = emptySet()) =
        Scene.build(SceneInput(h, 7.5, 18.0, Astro.Sky(if (h in 8.0..18.0) 30.0 else -30.0, 180.0), Astro.Moon(20.0, 180.0, .5, true), Wx(10.0, 1, 10, 0.0, 0.0, 5.0, 0.0, 30000.0), m, d, 0.0, Scene.minRows(place), 1, place = place, own = own, off = off)).dyn
    /** What is chosen for a day comes at each place, and what is switched off stays away. */
    @Test fun everywhere() {
        for (p in Place.names.indices) {
            for (a in listOf("fireworks", "birthday", "hearts")) assertTrue("$a at $p", a in events(6, 10, 22.0, p, setOf(a)).events)
            if (p != 43 && p != 44 && p != 45 && p != 47 && p != 48) assertEquals("snow at $p", 1, events(6, 10, 22.0, p, setOf("snow")).precip)
        }
        assertTrue("fireworks" in events(6, 10, 12.0, 12, setOf("fireworks")).events); assertFalse("fireworks" in events(6, 10, 12.05, 12, setOf("fireworks")).events)
        assertFalse("birthday" in events(1, 24, 12.0, 0).events)
        assertTrue("santa" in events(12, 24, 20.0, 0).events); assertFalse("santa" in events(12, 24, 20.0, 0, off = setOf("xmas")).events)
        assertTrue("fireworks" in events(8, 1, 22.0, 0).events); assertFalse("fireworks" in events(8, 1, 22.0, 0, off = setOf("nat")).events)
    }
}
