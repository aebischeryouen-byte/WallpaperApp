package ch.youen.stmoritz

import org.junit.Assert.*
import org.junit.Test

class IceTest {
    @Test fun growsAndMelts() {
        assertEquals(0.0, Ice.grow(List(92) { 5.0 }, 40.0), 1e-9)
        assertEquals(0.0, Ice.grow(List(20) { -1.5 }, 40.0), 1e-9)                       // not yet cold enough
        val small = Ice.grow(List(60) { -5.0 }, 40.0); val big = Ice.grow(List(60) { -5.0 }, 80.0)
        assertTrue("$small $big", small > big && big in 20.0..45.0)
        assertTrue(Ice.grow(List(60) { -5.0 } + List(80) { 6.0 }, 40.0) == 0.0)
        assertTrue(Ice.grow(listOf(null, null), 40.0) == 0.0)
    }
}
