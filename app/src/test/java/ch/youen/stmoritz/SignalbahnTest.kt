package ch.youen.stmoritz

import org.junit.Assert.*
import org.junit.Test

class SignalbahnTest {
    private fun gaps(d: DoubleArray) = (1 until d.size).map { Math.round((d[it] - d[it - 1]) * 600) / 10.0 }
    @Test fun timetable() {
        val out = StringBuilder()
        for ((m, d, w) in listOf(Triple(12, 30, 4), Triple(1, 20, 4), Triple(2, 13, 7), Triple(7, 15, 5), Triple(10, 25, 1), Triple(5, 10, 2))) {
            val t = Signalbahn.departures(m, d, w)
            out.append("$d.$m.: ${t.size} rides ${t.joinToString(" ") { "%d:%02d".format(it.toInt(), ((it % 1) * 60).toInt()) }}\n   gaps ${gaps(t)}\n")
            for (g in gaps(t)) assertTrue("never later than 20 minutes, never before the cabin is back", g in 5.4..20.0)
            if (Signalbahn.winter(m, d)) assertTrue(gaps(t).max() <= 15.0)
        }
        assertEquals(0, Signalbahn.departures(5, 10, 2).size); assertEquals(0, Signalbahn.departures(10, 25, 1).size)
        // the cabins never jump
        val t = Signalbahn.departures(12, 30, 4); var last = Signalbahn.at(t, 7.0)
        for (s in 0 until 11 * 3600) { val p = Signalbahn.at(t, 7 + s / 3600.0); assertTrue(Math.abs(p[0] - last[0]) < .006); assertEquals(1.0, p[0] + p[1], 1e-9); last = p }
        java.io.File("build/signalbahn.txt").writeText(out.toString())
    }
}
