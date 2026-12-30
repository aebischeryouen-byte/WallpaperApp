package ch.youen.stmoritz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeTest {
    @Test fun onlyFreePlaces() {
        assertTrue(BuildConfig.FREE); assertEquals(8, Place.names.indices.count { Place.open(it) })
        assertEquals(listOf("St. Moritz", "Kopenhagen, Nyhavn", "Bergsee, erfunden", "Zermatt, Matterhorn", "Luzern, Kapellbrücke", "Paris", "Fuji, Japan", "Leuchtturm im Sturm"), Place.free.map { Place.names[it] })
        // the automatic choice never ends at a locked place, anywhere on earth, and Pro still finds them
        for (la in -85..85 step 2) for (lo in -180..180 step 2) assertTrue(Place.open(Place.near(la.toDouble(), lo.toDouble())))
        assertEquals(37, Place.near(40.7, -74.0, false)); assertEquals(27, Place.near(48.8, 2.3))
    }
}
