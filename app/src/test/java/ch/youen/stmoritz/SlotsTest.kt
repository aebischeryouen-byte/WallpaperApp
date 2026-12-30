package ch.youen.stmoritz

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotsTest {
    /** Two days of forecast: at every quarter of an hour of the first one the widget is full, in order, without doubles. */
    @Test fun alwaysSix() {
        val old = TimeZone.getDefault(); TimeZone.setDefault(TimeZone.getTimeZone("Europe/Zurich"))
        try {
            val day = Calendar.getInstance().apply { set(2026, 11, 30, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis; val hour = 3_600_000L
            val wx = Wx(0.0, 3, 90, 0.0, 0.0, 5.0, 200.0, 20000.0)
            val f = Forecast(46.8, 7.2, day, wx, day, LongArray(48) { day + it * hour }, List(48) { wx }, longArrayOf(day + 8 * hour + 900_000, day + 32 * hour + 900_000), longArrayOf(day + 16 * hour + 2_700_000, day + 40 * hour + 2_700_000))
            for (q in 0 until 96) {
                val s = WeatherRepo.nextSlots(f, day + q * 900_000L)
                assertEquals("slots at quarter $q", 6, s.size); assertEquals("Jetzt", s[0].label)
                assertTrue(s.zipWithNext().all { (a, b) -> a.time < b.time })
            }
            println("19:05 " + WeatherRepo.nextSlots(f, day + 19 * hour + 300_000).map { it.label })
            java.io.File("build/slots.txt").writeText(WeatherRepo.nextSlots(f, day + 19 * hour + 300_000).joinToString { it.label })
        } finally { TimeZone.setDefault(old) }
    }
}
