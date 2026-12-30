package ch.youen.stmoritz

import kotlin.math.*

/**
 * The Signalbahn, the aerial tramway from St. Moritz Bad up to Signal: two cabins on one rope, one goes up while the
 * other comes down. A cabin leaves by the timetable at the latest (winter: every 10 minutes until one o'clock, then
 * every 15; summer: every 20), or earlier when its 100 places are taken.
 */
object Signalbahn {
    /** Hours a ride takes: about four minutes. */
    const val RIDE = 4.0 / 60
    private const val BOARDING = 1.5 / 60
    private const val PLACES = 100.0

    private fun md(month: Int, day: Int) = month * 100 + day
    fun winter(month: Int, day: Int) = md(month, day).let { it >= 1128 || it <= 406 }
    fun summer(month: Int, day: Int) = md(month, day) in 606..1018

    /** People who come to the lower or the upper station in a minute, whichever is more. */
    private fun crowd(h: Double, month: Int, day: Int, weekday: Int): Double {
        val m = md(month, day)
        if (!winter(month, day)) return if (m in 710..820) 3.0 else 1.5
        val season = when { m >= 1226 || m <= 105 -> 1.0; m in 206..307 -> .9; m >= 1219 -> .7; else -> .4 }
        val weekend = if (weekday == 1 || weekday == 7) 1.35 else 1.0
        // up to the slopes in the morning, back down at the end of the day
        val rush = 14 * exp(-((h - 9.6) / 1.0).pow(2)) + 11 * exp(-((h - 16.3) / .7).pow(2)) + 3
        return rush * season * weekend
    }

    /** The departures of a day in hours, always the same for the same day. Empty between the seasons. */
    fun departures(month: Int, day: Int, weekday: Int): DoubleArray {
        val win = winter(month, day)
        if (!win && !summer(month, day)) return DoubleArray(0)
        val out = ArrayList<Double>(); var t = if (win) 7 + 50 / 60.0 else 8.5; val last = if (win) 17.25 else 17 + 10 / 60.0
        while (t <= last + 1e-6) {
            out += t
            val table = (if (!win) 20 else if (t < 13 - 1e-6) 10 else 15) / 60.0
            val full = PLACES / crowd(t, month, day, weekday) / 60
            t += min(table, max(full, RIDE + BOARDING))
        }
        return out.toDoubleArray()
    }

    /** Where the two cabins are at hour h: 0 at the bottom, 1 at the top. It starts and stops gently. */
    fun at(dep: DoubleArray, h: Double): DoubleArray {
        val i = dep.indexOfLast { it <= h }
        if (i < 0) return doubleArrayOf(0.0, 1.0)
        val q = ((h - dep[i]) / RIDE).coerceIn(0.0, 1.0); val e = .06
        val f = when { q < e -> q * q / (2 * e); q > 1 - e -> 1 - e - (1 - q).pow(2) / (2 * e); else -> q - e / 2 } / (1 - e)
        return if (i % 2 == 0) doubleArrayOf(f, 1 - f) else doubleArrayOf(1 - f, f)
    }
}
