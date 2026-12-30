package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * An invented mountain lake in coarse dots, with the bands and warm colours of a poster of the seventies: a sharp peak
 * with its snow cap, a hamlet with a chapel on the shore, a stone viaduct in front of a waterfall, a tower on an island.
 * Snow lies in the valley when it lies where the phone is; the peaks keep theirs by the season.
 *
 * It is painted in two steps like the view of St. Moritz: first what things are made of, then the light of the hour.
 */
class Bergsee(g: Grid) : Poster(g) {
    override val rink get() = true
    override fun scene() { ranges(); hills(); viaduct(); hamlet(); island() }

    private val far = Outline(0, 57, 5, 53, 9, 58, 30, 58, 34, 54, 39, 50, 43, 54, 47, 51, 62, 54, 66, 50, 70, 52)
    private val main = Outline(-1, 66, 4, 61, 8, 56, 12, 54, 15, 49, 18, 45, 20, 43, 24, 35, 26, 38, 28, 41, 31, 43, 34, 49, 39, 54, 44, 61, 49, 66, 54, 72)
    private val right = Outline(36, 72, 42, 64, 46, 58, 49, 54, 52, 52, 56, 46, 58, 49, 61, 50, 64, 56, 70, 60)
    private fun ranges() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        // the far range stands pale in the air
        hz = (.58 + .3 * air).toFloat()
        for (cc in 0 until hc) { val c = cc / 2.0; val t = ((far.at(c) + 1.2 * (Noise.soft(c, 1.0, 3) - .5)) * 2).roundToInt(); for (rr in t until hsh) dot(rr, cc, if (e(rr / 2.0) + .1 * Noise.hash(rr, cc, 4) > snowLine - .08) snowC else Px.mul(hx("#7C8E90"), .95 + .1 * Noise.hash(rr, cc, 5)), (Noise.soft(c / 2.6, rr / 9.0, 6) - .5) * 2.4 - (far.at(c - 1) - far.at(c + 1)) * .3) }
        peak(right, 56.0, 46.0, -.12, (.26 + .36 * air).toFloat(), 40, shore)
        peak(main, 24.0, 35.0, .20, (.12 + .28 * air).toFloat(), 20, shore)
        // the hut on the shoulder of the mountain keeps a light on at night
        hz = .06f
        val ridge = if (winter || snowLine < .55) snowC else hx("#B0583A"); put(51, 12, ridge); for (c in 11..13) put(52, c, ridge, 0.0); for (c in 11..13) put(53, c, hx("#6E4E38"), 0.0)
        if (g.h !in 1.0..4.5) { lamp(53, 12, pale, .8, 4.5); if (shine.isNotEmpty()) shine.removeAt(shine.size - 1) } else put(53, 12, hx("#38403E"))
    }

    // ---------- wooded hills, the gorge with the waterfall ----------
    private val hillL = Outline(0, 63, 5, 62, 12, 66, 20, 67, 27, 65, 32, 62, 36, 63, 38, 69, 41, 75, 44, 80)
    private val hillR = Outline(49, 80, 53, 76, 56, 71, 58, 63, 61, 61, 66, 62, 70, 59)
    private val cliff = Outline(34, 66, 38, 62, 42, 60, 45, 59, 49, 59, 53, 61, 58, 66)

    private fun hills() {
        val lawn = if (month in 10..11) hx("#A49A58") else if (month in 4..9) hx("#86A858") else hx("#94945E")
        val floor = if (month in 10..11) hx("#7A6A40") else hx("#4C6A42")
        // the gorge: bare rock, the water falls through it
        hz = .10f
        for (c in 34..58) for (r in cliff.at(c).roundToInt() until shore) { val q = Noise.soft(c / 1.7, r / 3.4, 61); put(r, c, if (white && q > .62) snowC else Px.mul(hx("#6E6A62"), (.70 + .40 * q) * (if (r > 70) .80 else 1.0)), if (c < 46) .8 else -.8) }
        val icy = (inp.wx?.temp ?: 5.0) < -6
        for (r in 59..80) for (c in 45..46) put(r, c, if (icy) hx("#D4E6EC") else if (hs(r, c, 62) > .4) hx("#E6F2F0") else hx("#B4D2D4"), 0.0)
        g.fall = if (icy) null else intArrayOf(45, 59, 80)
        for (r in 80 until shore) for (c in 44 - (r - 80)..48 + (r - 80)) put(r, c, hx("#9CC4C4"))
        hz = .05f
        for (c in 0 until cols) for (o in listOf(hillL, hillR)) {
            if (o === hillL && c > 44 || o === hillR && c < 49) continue
            for (r in o.at(c).roundToInt() until shore) {
                val open = if (o === hillL) r > 72 && c < 38 else r > 78
                put(r, c, if (winter && (white || hs(r, c, 6) < .5)) Px.mul(snowC, if (open) .90 else .70) else Px.mul(if (open) lawn else floor, .92 + .16 * hs(r, c, 7)), if (o === hillL) .2 else -.2); hill[r * cols + c] = true
            }
        }
        // flowers in the meadow in early summer, cows until the autumn
        if (!winter && month in 5..7) for (c in 1..36) for (r in 74..80) if (hs(r, c, 21) > .90) put(r, c, listOf(hx("#F2C84A"), hx("#E8693C"), hx("#F4EEDC"))[(hs(c, r, 22) * 3).toInt().coerceAtMost(2)])
        // the wood, from the back to the front
        for (b in 64..82) for (j in 0..cols / 2) {
            val c = j * 2 + b % 2; val o = if (c < 46) hillL else hillR; val t = o.at(c)
            if (b < t + 1 || b % 2 == 1 && hs(b, j, 24) < .3) continue
            val open = if (c < 46) b > 73 && c < 38 else b > 80
            if (open || (c in 38..57 && b > 70) && hs(b, j, 25) < .62 || c in 42..50) continue
            if (c in 34..38 && b in 65..73 || c in 58..60 && b in 65..73) continue            // the tunnels stay free
            if (hs(b, j, 26) > (if (white) .9 else .80)) continue
            fir(b, c, 3 + (hs(b, j, 27) * 2.6).toInt(), Noise.soft(c / 6.0, b / 5.0, 28) > .56, hs(b, j, 29))
        }
        if (!winter && month in 6..9) for ((r, c) in listOf(74 to 17, 75 to 36, 74 to 34)) { put(r, c, hx("#F2EADA")); put(r, c + 1, hx("#8A5A3A")) }
    }

    /** The railway crosses the gorge on a viaduct between two tunnels. */
    private fun viaduct() {
        hz = .03f
        val stone = hx("#DCCBA6"); val deck = 69
        for (c in 38..58) {
            put(deck, c, if (winter) Px.mul(snowC, .92) else hx("#EADBB8")); put(deck + 1, c, Px.mul(stone, if (c % 2 == 0) .96 else .86), 0.0)
            val m = Math.floorMod(c - 39, 4)
            if (m != 2) put(deck + 2, c, Px.mul(stone, if (m == 0) .95 else .80), if (m == 1) 1.0 else -.3)
            if (m == 0) for (r in deck + 3 until shore) { if (hill[r * cols + c]) break; put(r, c, Px.mul(stone, .94 - .012 * (r - deck)), .1) }
        }
        for ((c0, dir) in listOf(37 to -1, 59 to 1)) {
            for (r in 65..70) for (k in 0..2) put(r, c0 + dir * k, Px.mul(hx("#B8A888"), if (k == 2) .8 else .95))
            for (r in 66..68) for (k in 0..1) put(r, c0 + dir * k, hx("#1C1E1E"))
            if (winter) for (k in 0..2) put(64, c0 + dir * k, snowC)
        }
        g.rail = intArrayOf(deck - 1, 38, 58)
    }

    // ---------- the hamlet ----------
    private fun hamlet() {
        hz = 0f
        val roof = hx("#8A4A34"); val slate = hx("#5E6A6C"); val wood = hx("#A06A3E"); val dark = hx("#7C4E30"); val lime = hx("#E6DAC0"); val base = hx("#CFC2A8")
        val house = arrayOf("..nnnn..", ".nnnnnn.", "nnnnnnnn", ".tototo.", ".tttttt.", ".sosdso.")
        val small = arrayOf("..nn..", ".nnnn.", "nnnnnn", ".toto.", ".sdss.")
        art(78, 27, small, mapOf('n' to slate, 't' to dark, 's' to base, 'd' to hx("#4A3222")))
        art(79, 2, small, mapOf('n' to roof, 't' to wood, 's' to base, 'd' to hx("#4A3222")))
        // the chapel: a white tower with a pointed roof
        art(80, 9, arrayOf(".f......", ".R......", ".R......", "RRR.....", "WbW.....", "WWW.nnn.", "WoWnnnnn", "WWWWoWoW", "WWWWWWWW", "WdWWoWoW", "WWWWWWWW"),
            mapOf('f' to hx("#D9A441"), 'R' to (if (white) Px.mix(hx("#B4502E"), snowC, .35) else hx("#B4502E")), 'W' to lime, 'b' to hx("#5A4636"), 'n' to slate, 'd' to hx("#5A3A26")))
        art(81, 20, house, mapOf('n' to roof, 't' to wood, 's' to base, 'd' to hx("#4A3222")))
        g.chimneys += intArrayOf(74, 24); g.chimneys += intArrayOf(73, 5); g.chimneys += intArrayOf(73, 31)
        for ((r, c) in listOf(75 to 24, 74 to 5, 74 to 31)) put(r, c, hx("#8E8272"))
        fir(80, 18, 5, false, .8); fir(81, 33, 4, false, .4); fir(81, 1, 5, false, .3)
        // a lit tree on the square in December
        if (g.tree) {
            val rr = Random(5)
            for (i in 0 until 6) { val half = intArrayOf(0, 1, 1, 2, 2, 0)[i]; for (dc in -half..half) {
                val lit = i in 1..4 && lampsOn > .3 && rr.nextDouble() < .45; val v = listOf(WARM, IVORY, RED, WARM)[rr.nextInt(4)]; val r = 76 + i; val c = 36 + dc
                if (lit) { put(r, c, v, 0.0, LIGHT); lamps += Lamp(r.toDouble(), c.toDouble(), .22, v, 2.6); g.treeLights += intArrayOf(r, c, v) } else put(r, c, if (i == 5) hx("#5A4030") else hx("#2F6A40"), dc * .5) } }
            if (lampsOn > .3) lamp(75, 36, BRASS, .5, 3.0) else put(75, 36, BRASS)
        }
        // the shore, lamps on the path, the jetty with its lantern
        for (c in 0 until cols) {
            if (g.kind[(shore - 1) * cols + c] == LIGHT) continue
            if (c !in 43..49 && hs(c, 3, 31) > .3) put(shore - 1, c, if (hs(c, 1, 31) > .6) hx("#7E7666") else if (winter) Px.mul(snowC, .86) else hx("#A0936F"))
        }
        for (c in listOf(8, 19, 29)) { put(shore - 2, c, hx("#4A443C")); lamp(shore - 3, c, warm, .9, 4.5) }
        for (c in 24..32) put(shore + 1, c, if (winter) Px.mul(snowC, .96) else Px.mul(hx("#A07A50"), if (c % 2 == 0) 1.0 else .88)); for (c in listOf(25, 28, 31)) put(shore + 2, c, hx("#5E4630"))
        put(shore, 32, hx("#5E4630")); lamp(shore - 1, 32, amber, 1.1, 5.5)
        g.road = shore - 1
    }

    // ---------- the island with the old tower ----------
    private val islandRow = shore + 13
    private fun island() {
        hz = 0f
        val lawn = if (month in 10..11) hx("#A0904E") else if (month in 4..9) hx("#7E9E52") else hx("#8C8C5A")
        for ((k, w) in listOf(0 to 9, 1 to 7, 2 to 4)) for (c in 51 - w..51 + w) put(islandRow - k, c, if (k == 0) (if (hs(c, 2, 41) > .45) hx("#8A8272") else hx("#6E685C")) else if (winter && (white || hs(c, k, 42) < .5)) snowC else lawn, if (c > 55) .7 else 0.0)
        val stone = hx("#B0A48E")
        art(islandRow - 2, 49, arrayOf("s.s.s....", "sssss....", ".sss.....", ".sos.....", ".sss.....", ".sss.nnn.", ".sosnnnnn", ".ssssosos", ".sssssdss"), mapOf('s' to stone, 'n' to hx("#8A4A34"), 'd' to hx("#4A3222")))
        if (white) for (c in listOf(49, 51, 53)) put(islandRow - 10, c, snowC)
        fir(islandRow - 1, 44, 6, false, .5); fir(islandRow, 46, 4, false, .9); fir(islandRow - 1, 59, 5, true, .6)
        if (g.night) { g.flicker += intArrayOf(islandRow - 1, 48, hx("#FF9A3C")); lamps += Lamp(islandRow - 1.0, 48.0, 1.0, amber, 4.0); shine += doubleArrayOf(shore - 4.0, 48.0, .9, amber.toDouble()) }
        g.flag = intArrayOf(islandRow - 13, 51)
        put(islandRow - 11, 51, hx("#5A5048")); put(islandRow - 12, 51, hx("#5A5048")); put(islandRow - 13, 51, hx("#5A5048"))
    }

}
