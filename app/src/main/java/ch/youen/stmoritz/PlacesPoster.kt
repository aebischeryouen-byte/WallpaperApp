package ch.youen.stmoritz

import kotlin.math.*

/** The flat pulpit of rock high over the Lysefjord, people on its edge, the fjord winding away between round mountains. */
class Preikestolen(g: Grid) : Poster(g) {
    override val waterTint get() = "#1E4A5C"
    private val farL = Outline(0, 64, 10, 61, 22, 65, 32, 70, 40, 75, 46, 80, 50, 82)
    private val farR = Outline(28, 82, 34, 76, 42, 71, 50, 66, 58, 62, 64, 63, 70, 59)
    private val back = Outline(0, 60, 14, 58, 26, 62, 36, 66, 46, 63, 56, 58, 70, 56)
    private fun bank(o: Outline, c0: Int, c1: Int, k: Int, t: Double) {
        val heath = if (month in 9..11) hx("#8A6E40") else if (month in 5..8) hx("#5E7A4A") else hx("#6E7050")
        for (cc in 2 * c0..2 * c1 + 1) for (rr in (o.at(cc / 2.0) * 2 + 2 * Noise.soft(cc / 3.0, 1.0, k + 2)).roundToInt() until hsh) {
            val c = cc / 2.0; val r = rr / 2.0; val fall = c + (if (t > 0) -.45 else .45) * (r - 60); val q = .6 * Noise.soft(fall / 3.2, r / 9.0, k) + .4 * Noise.soft(fall / 1.2, r / 4.0, k + 1); val low0 = Scene.smooth(64.0, 80.0, r) * .10
            dot(rr, cc, if (winter && (white && q < .60 || e(r.toInt()) > .25)) snowC else Px.mix(heath, hx("#8E9292"), Scene.smooth(.38, .70, q + low0)), t + (q - .5) * 1.6)
        }
    }
    override fun scene() {
        hz = .62f; for (c in 0 until cols) for (r in back.at(c).roundToInt() until shore) put(r, c, if (winter) snowC else hx("#74888E"))
        hz = .40f; bank(farL, 0, 50, 211, .6)
        hz = .24f; bank(farR, 28, cols - 1, 215, -.6)
        // the mountain side the path comes along
        hz = .04f
        val side = Outline(0, 60, 6, 62, 12, 66, 17, 70, 20, 75)
        for (c in 0..20) for (r in side.at(c).roundToInt()..80) { val q = Noise.clouds(c / 3.0, r / 2.0, 221); put(r, c, if (white && q < .6) snowC else if (q > .54) hx("#A8A08E") else if (month in 9..11) hx("#94743E") else hx("#6C8048"), if (q > .5) .7 else -.4) }
        // the pulpit: a flat top seen from a little above, then the wall, six hundred metres straight down
        for (r in 76..81) { val a = 20 - (r - 76) * 4; for (c in max(0, a)..34 + (r - 76) / 3) put(r, c, if (white) Px.mul(snowC, .94 + .06 * hs(r, c, 222)) else Px.mul(hx("#C9BEA4"), .90 + .16 * hs(r, c, 222))) }
        for (r in 82 until rows) {
            val edge = 35 - (r - 82) / 9 + (if (hs(r / 3, 1, 223) > .6) 1 else 0)
            for (c in 0..edge) {
                val crack = Noise.soft(c / 1.5, r / 13.0, 224); val ledge = hs(r / 7, c / 6, 225) > .84 && r % 7 == 0
                val v = Px.mul(if (crack > .66) hx("#5E574C") else if (crack < .3) hx("#B2A68E") else hx("#8F8570"), .92 + .14 * hs(r, c, 226))
                put(r, c, if (ledge) (if (white) snowC else hx("#6C7E46")) else v, if (c > edge - 3) 1.0 else if (crack > .5) -.6 else .1)
            }
        }
        g.spots = listOf(intArrayOf(78, 14, 33))
    }
}

/** Low rocks in the sea off Norway's south coast: white houses, red boathouses, a lighthouse on the outer skerry. */
class Tregde(g: Grid) : Poster(g) {
    override val waterTint get() = "#2A5A72"
    override val chop get() = 0.08
    private fun rock(base: Int, c0: Int, w: Int, h: Int, k: Int, green: Boolean) {
        for (c in c0 - w..c0 + w) {
            val u = (c - c0) / (w + .5); val top = (h * sqrt(max(0.0, 1 - u * u)) * (.75 + .4 * Noise.soft(c / 2.6, k * 1.0, 231))).roundToInt()
            for (i in 0..top) {
                val r = base - i; val q = Noise.soft(c / 2.0, r / 1.3, 232 + k)
                val v = if (i == 0) hx("#4E4840") else if (white && i > 0 && q < .72) snowC else if (green && i >= top - 1 && q > .42) (if (month in 9..11) hx("#A07A48") else hx("#6F8A4C")) else if (q > .55) hx("#C4A890") else hx("#A58E7C")
                put(r, c, v, if (u > .3) .8 else -.3)
            }
        }
    }
    override fun scene() {
        // the wooded shore behind
        hz = .44f; val back = Outline(0, 73, 12, 70, 26, 74, 38, 77, 50, 78, 60, 76, 70, 77)
        for (c in 0 until cols) { val t = (back.at(c) + hs(c, 1, 233) * 1.6).roundToInt(); for (r in t until shore) put(r, c, if (winter && hs(r, c, 234) < .4) snowC else if (r < shore - 2) hx("#3E5E48") else hx("#94867A")) }
        // the village on its rock
        hz = 0f; rock(85, 13, 17, 8, 1, true)
        val pal = mapOf('n' to hx("#A2523A"), 'W' to hx("#F2EEE2"), 'R' to hx("#A83028"), 'f' to hx("#F4F0E4"), 'd' to hx("#4A3A30"), 'p' to hx("#7A6248"))
        val white0 = arrayOf("..nnn..", ".nnnnn.", "nnnnnnn", ".WoWoW.", ".WWWWW.", ".WoWdW."); val red = arrayOf("..n..", ".nnn.", "nnnnn", "fRoRf", "fRRRf", "fRdRf")
        fir(77, 1, 5, false, .4); fir(78, 11, 6, false, .7); fir(79, 24, 5, false, .3)
        art(80, 2, white0, pal); art(81, 14, white0, pal); art(84, 9, red, pal); art(85, 21, red, pal)
        for (c in 20..31) put(86, c, if (winter) Px.mul(snowC, .95) else hx("#A5865E")); for (c in listOf(21, 25, 29)) put(87, c, hx("#5E4630"))
        put(85, 31, hx("#5E4630")); lamp(84, 31, amber, 1.0, 5.0); lamp(83, 19, warm, .7, 4.0)
        for (r in 71..79) put(r, 22, hx("#E8E4DA")); g.flag = intArrayOf(71, 22)
        // skerries, the outer one with the lighthouse
        rock(88, 53, 11, 5, 2, true); fir(84, 47, 4, false, .5)
        art(84, 53, arrayOf(".k.", "kLk", "RRR", ".R.", ".W.", ".W.", "RRR", "RRR", "RRR"), mapOf('k' to hx("#2C2E30"), 'L' to hx("#E8E0B8"), 'R' to hx("#B4342A"), 'W' to hx("#F2EEE2")))
        art(84, 57, arrayOf(".nnn", "nnnn", ".WoW"), pal)
        g.beacon = intArrayOf(77, 54); if (lampsOn > .3) lamp(77, 54, pale, 1.2, 6.0)
        rock(97, 37, 7, 2, 3, false); rock(105, 10, 11, 4, 4, true); rock(109, 57, 13, 5, 5, true); fir(105, 60, 4, false, .8); rock(122, 30, 9, 3, 6, false)
    }
}

/** Six arches of limestone and, straight behind the last one, the hole in the rock face where the red train goes. */
class Landwasser(g: Grid) : Kit(g) {
    override val waterTint get() = "#6E9A92"
    override val chop get() = 0.5
    private val deck = 66
    override fun scene() {
        range(Outline(0, 44, 9, 38, 16, 43, 24, 36, 31, 42, 40, 47, 50, 40, 70, 44), hx("#7E8A84"), .5, 240)
        // wood on both sides of the valley, the river below
        val slope = Outline(0, 56, 10, 59, 22, 64, 34, 62, 48, 57, 70, 54)
        fun river(r: Int) = if (r < 101) -1.0 else 2.5 + (r - 101) * .36
        fun mid(r: Int) = 25 + 3.5 * sin((r - 100) / 9.0)
        hz = .10f
        for (c in 0 until cols) for (r in slope.at(c).roundToInt() until rows) {
            if (r >= shore && abs(c - mid(r)) < river(r)) continue
            val gravel = r > 98 && abs(c - mid(r)) < river(r) + 3
            put(r, c, if (winter && (white || hs(r, c, 6) < .5)) Px.mul(snowC, if (gravel) .9 else .72) else if (gravel) hx("#B6AE9C") else if (month in 10..11) hx("#74683E") else hx("#46643E"), if (c < 25) .3 else -.3)
        }
        for (b in 60 until rows + 3 step 2) for (j in 0..cols / 3) {
            val c = j * 3 + b / 2 % 3; if (b < slope.at(c) + 2 || b > 96 && abs(c - mid(min(b, rows - 1))) < river(b) + 5 || hs(b, j, 243) > .84) continue
            hz = if (b < 84) .14f else .02f
            fir(b, c, 4 + (hs(b, j, 244) * 3).toInt(), Noise.soft(c / 7.0, b / 6.0, 245) > .55, hs(b, j, 246))
        }
        // the rock face on the right
        hz = 0f; val face = Outline(43, 60, 45, 52, 48, 46, 53, 41, 60, 38, 70, 35)
        for (c in 43 until cols) for (r in face.at(c).roundToInt()..112 - (c - 43) / 2) {
            for (y in 0..1) for (x in 0..1) { val cc = 2 * c + x; val rr = 2 * r + y; val q = .55 * Noise.soft(cc / 5.0, rr / 26.0, 247) + .45 * Noise.soft(cc / 1.8, rr / 7.0, 246); val shelf = Noise.soft(cc / 7.0, rr / 2.2, 248)
                dot(rr, cc, if (shelf > .87) (if (white) snowC else hx("#5E7848")) else Px.mul(Px.mix(hx("#84786A"), hx("#D0C2A6"), Scene.smooth(.30, .62, q)), .93 + .12 * fh(rr, cc, 249)), (.5 - q) * 2.4) }
        }
        // the viaduct: slender piers that widen towards the foot, half round arches, a cornice under the rails
        val stone = hx("#CFC5AC"); val top = 2 * deck
        for (cc in 0..93) {
            for (rr in top..top + 4) dot(rr, cc, if (rr == top) (if (winter) Px.mul(snowC, .95) else hx("#E4DCC4")) else if (rr == top + 2) Px.mul(stone, .66) else Px.mul(stone, .92 + .08 * fh(rr, cc / 3, 250)), .1)
            val m = Math.floorMod(cc - 6, 19); val d = min(m, 19 - m); val side = if (m <= 9) 1 else -1; val foot = 209 - (abs(cc / 2 - 25) * 1.1).toInt()
            for (rr in top + 5..foot) { val pier = 2.3 + (rr - top) * .022; val y = top + 14.0 - rr; val open = if (y > 0) { val x = 9.5 - d; x * x + y * y < 7.4 * 7.4 } else d > pier
                if (!open) dot(rr, cc, Px.mul(stone, (.90 + .10 * fh(rr / 2, cc / 3 + rr / 2 % 2, 251)) * (if (rr % 4 == 0) .92 else 1.0) * (if (side > 0 && d > pier - 1.6 || y > 0 && side > 0 && d > 3) .74 else 1.0)), if (side > 0) .9 else -.6) }
        }
        for (r in 61..66) for (c in 45..49) put(r, c, Px.mul(hx("#BDB094"), .96)); for (r in 62..65) for (c in 46..48) put(r, c, hx("#181A1C"))
        g.rail = intArrayOf(deck - 1, 0, 46)
    }
}

/** Red fishermen's cabins on stilts under steep peaks that rise straight from the sea. */
class Lofoten(g: Grid) : Poster(g) {
    override val waterTint get() = "#1E5262"
    override val chop get() = 0.05
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        peak(Outline(-1, 50, 2, 46, 5, 49, 8, 45, 11, 51, 14, 49, 18, 58, 23, 67, 29, 78), 8.0, 45.0, -.1, (.38 + .3 * air).toFloat(), 60, shore, min(snowLine, .62), .10)
        peak(Outline(36, 78, 40, 68, 44, 60, 47, 53, 49, 54, 52, 47, 54, 49, 57, 43, 59, 46, 62, 41, 65, 45, 67, 43, 70, 48), 57.0, 43.0, .1, (.24 + .3 * air).toFloat(), 80, shore, min(snowLine, .60), .10)
        peak(Outline(6, 79, 13, 73, 18, 66, 22, 57, 25, 48, 27, 40, 29, 34, 31, 31, 33, 34, 35, 41, 37, 46, 40, 48, 43, 53, 47, 62, 53, 71, 60, 79), 31.0, 31.0, .10, (.08 + .25 * air).toFloat(), 90, shore, min(snowLine, .66), .16)
        hz = 0f
        for (c in 0 until cols) { val h = 1 + (2.2 * Noise.soft(c / 5.0, 3.0, 251)).toInt(); for (i in 0..h) put(shore - 1 - i, c, if (winter && i > 0) snowC else if (i == 0) hx("#6E675C") else hx("#8A9058"), .2) }
        val pal = mapOf('n' to hx("#5A6266"), 'N' to hx("#535B60"), 'R' to hx("#B4342A"), 'f' to hx("#F0EADC"), 'Y' to hx("#D8A440"), 'd' to hx("#F0EADC"), 'p' to hx("#4E3E32"))
        val cabin = arrayOf("...nn...", "..nnnn..", ".NNNNNN.", "NNNNNNNN", ".fRoRoRf", ".fRRRRRf", ".pppppp.", ".p..p.p."); val slim = arrayOf("..n...", ".nnn..", "NNNNN.", ".RoR..", ".RRR..", ".ppp..", ".p.p..")
        for ((r, c) in listOf(79 to 9, 78 to 32, 79 to 65)) art(r, c, arrayOf("..nn..", ".nnnn.", "NNNNNN", ".RoRo.", ".RRRR."), if (c == 32) pal + ('R' to pal.getValue('Y')) else pal)
        art(84, 0, cabin, pal); art(85, 12, cabin, pal); art(84, 22, slim, pal + ('R' to pal.getValue('Y'))); art(85, 37, cabin, pal); art(84, 47, slim, pal); art(85, 55, cabin, pal)
        // the jetty between them, lamps, a rock in front
        for (c in 28..36) put(shore + 1, c, if (winter) Px.mul(snowC, .95) else hx("#947A58")); for (c in listOf(29, 32, 35)) put(shore + 2, c, pal.getValue('p'))
        for ((r, c) in listOf(80 to 10, 80 to 29, 80 to 46, 80 to 64)) lamp(r, c, warm, .9, 4.5)
        for ((r0, c0, w) in listOf(Triple(98, 58, 9), Triple(111, 8, 10))) for (cc in 2 * (c0 - w)..2 * (c0 + w)) { val u = (cc - 2 * c0) / (2.0 * w + 1); val top = (w * .8 * sqrt(max(0.0, 1 - u * u)) * (.5 + .7 * Noise.soft(cc / 4.0, r0 * 1.0, 253))).toInt(); for (k in 0..top) dot(2 * r0 - k, cc, if (white && k >= top - 3) snowC else Px.mul(if (k < 2) hx("#4A4640") else hx("#857E72"), .7 + .5 * Noise.soft(cc / 3.0, k / 2.0, 254)), if (u > .2) .8 else -.5) }
    }
}

/** A launch pad by a lagoon. The rocket itself moves, so it is drawn with the moving parts. */
class Startplatz(g: Grid) : Kit(g) {
    override val waterTint get() = "#3A6468"
    override fun scene() {
        hz = .34f; for (c in 0 until cols) for (r in 79 - (1.8 * Noise.soft(c / 4.0, 1.0, 261)).toInt() until shore) put(r, c, hx("#5E7A56"))
        hz = .10f
        // the assembly building with its tall doors
        for (r in 58..80) for (c in 2..15) put(r, c, if (c in 7..10 && r > 61) Px.mul(hx("#6E767C"), if (r % 4 == 0) .8 else 1.0) else if (c >= 13) hx("#A9AEB0") else hx("#D6D8D4"), if (c >= 13) 1.0 else -.4)
        for (r in 63..67) for (c in 3..5) put(r, c, if (r % 2 == 1) hx("#C04A38") else hx("#ECE8DC")); lamp(57, 3, RED, .4, 2.5); lamp(57, 14, RED, .4, 2.5)
        // the mound, the tower, masts against lightning
        hz = 0f
        for (cc in 0 until hc) for (rr in hsh - 5 - (3 * Noise.soft(cc / 7.0, 1.0, 263)).toInt() until hsh) dot(rr, cc, if (rr >= hsh - 2) Px.mul(hx("#C2B48E"), .9 + .14 * fh(rr, cc, 264)) else Px.mul(hx("#66844E"), .8 + .4 * Noise.soft(cc / 2.0, rr / 1.5, 265)))
        for (rr in 151 until hsh - 3) { val k = rr - 151; for (cc in 50 - k * 2..105 + k * 2) dot(rr, cc, if (k < 2) hx("#D0CCBE") else Px.mul(hx("#A8A292"), .88 + .12 * Noise.soft(cc / 6.0, rr / 2.0, 262) + .05 * fh(rr, cc, 266) - (if (cc % 14 == 0) .10 else 0.0)), (cc - 78) / 60.0) }
        for (rr in 154 until hsh - 3) for (cc in 72..85) dot(rr, cc, Px.mul(hx("#3A3836"), 1.2 - .05 * (rr - 154)))
        for (rr in 84..151) for (cc in 56..65) { val m = rr % 12; val on = cc in 56..57 || cc in 64..65 || m < 2 || abs(cc - 56 - m * .8) < .8 || abs(65 - cc - m * .8) < .8; if (on) dot(rr, cc, if (rr % 24 < 12) hx("#B8472F") else hx("#D4D6D2"), if (cc > 62) .8 else -.3) else if ((rr + cc) % 2 == 0) dot(rr, cc, hx("#8A9496")) }
        for (r in listOf(50, 58, 66)) for (c in 33..35) put(r, c, hx("#8C9294"))
        for (c0 in listOf(23, 55)) for (rr in 76..153) for (x in 0..(if (rr > 100) 1 else 0)) dot(rr, 2 * c0 + x, if (rr < 83) hx("#F0EEE6") else hx("#9AA0A2"))
        // tank and water tower
        for ((r, a, b) in listOf(Triple(64, 60, 64), Triple(65, 59, 65), Triple(66, 59, 65), Triple(67, 60, 64))) for (c in a..b) put(r, c, hx("#E4E4DC"), if (c > 62) .8 else -.3); for (r in 68..80) { put(r, 60, hx("#9AA0A2")); put(r, 64, hx("#9AA0A2")) }
        for (k in 0..6) lamp(44 + k * 5, 30, pale, .55, 3.6)
        for (c in listOf(25, 48, 52)) lamp(75, c, hx("#F4FFF0"), 1.5, 8.0)
        for ((c, h) in listOf(17 to 6, 20 to 5, 57 to 5, 67 to 7)) palm(shore - 2, c, h)
        g.antenna = listOf(intArrayOf(37, 23), intArrayOf(37, 55), intArrayOf(41, 30)); put(41, 30, hx("#8A2A22"))
        g.rail = null; g.road = shore - 1
    }
}
