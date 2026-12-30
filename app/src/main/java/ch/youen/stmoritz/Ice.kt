package ch.youen.stmoritz

import kotlin.math.max
import kotlin.math.sqrt

/** How thick the ice on a lake is after a row of days, from their mean temperatures. */
object Ice {
    /** heat: how many degree days of frost the lake takes before the first ice. */
    fun grow(temps: List<Double?>, heat: Double): Double {
        var cold = 0.0; var ice = 0.0
        for (t in temps) {
            if (t == null) continue
            if (ice <= 0) {
                cold = if (t < 0) cold - t else max(0.0, cold - t * 0.5)
                if (cold > heat && t < 0) ice = 0.5
            } else {
                ice = if (t < 0) sqrt(ice * ice + 2.2 * 2.2 * -t) else max(0.0, ice - 0.6 * t)
                if (ice <= 0) cold = heat / 2
            }
        }
        return ice
    }
}
