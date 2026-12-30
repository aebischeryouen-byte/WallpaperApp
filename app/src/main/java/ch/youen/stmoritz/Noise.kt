package ch.youen.stmoritz

import kotlin.math.floor

/** Noise without a grid: the same place always gives the same value, 0..1. */
object Noise {
    fun hash(x: Int, y: Int, k: Int): Double { var h = x * 374761393 + y * 668265263 + k * 1274126177; h = (h xor (h ushr 13)) * 1274126177; h = h xor (h ushr 16); return (h and 0x7fffffff) / 2147483647.0 }
    fun soft(x: Double, y: Double, k: Int): Double {
        val x0 = floor(x); val y0 = floor(y); val tx = (x - x0).let { it * it * (3 - 2 * it) }; val ty = (y - y0).let { it * it * (3 - 2 * it) }
        val xi = x0.toInt(); val yi = y0.toInt()
        return (hash(xi, yi, k) * (1 - tx) + hash(xi + 1, yi, k) * tx) * (1 - ty) + (hash(xi, yi + 1, k) * (1 - tx) + hash(xi + 1, yi + 1, k) * tx) * ty
    }
    /** Three octaves, each turned a little, so no grid shows. */
    fun clouds(x: Double, y: Double, k: Int): Double {
        val x1 = (x * .8 + y * .6) * 2.03 + 17; val y1 = (y * .8 - x * .6) * 2.03; val x2 = (x1 * .8 + y1 * .6) * 2.07; val y2 = (y1 * .8 - x1 * .6) * 2.07 + 5
        return .54 * soft(x * .96 + y * .28, y * .96 - x * .28, k) + .29 * soft(x1, y1, k + 1) + .17 * soft(x2, y2, k + 2)
    }
}

/** A line through given points: x, y, x, y ... */
class Outline(private vararg val p: Int) {
    fun at(x: Double): Double {
        if (x <= p[0]) return p[1].toDouble()
        var i = 2; while (i < p.size) { if (x <= p[i]) { val t = (x - p[i - 2]) / (p[i] - p[i - 2]); return p[i - 1] + (p[i + 1] - p[i - 1]) * t }; i += 2 }
        return p[p.size - 1].toDouble()
    }
    fun at(x: Int) = at(x.toDouble())
}
