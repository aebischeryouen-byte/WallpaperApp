package ch.youen.stmoritz

import kotlin.math.*

/** The flat pulpit of rock high over the Lysefjord, people on its edge, the fjord winding away between round mountains. */
class Preikestolen(g: Grid) : Poster(g) {
    private val farL = Outline(0, 64, 10, 61, 22, 65, 32, 70, 40, 75, 46, 80, 50, 82)
    private val farR = Outline(28, 82, 34, 76, 42, 71, 50, 66, 58, 62, 64, 63, 70, 59)
    private val back = Outline(0, 60, 14, 58, 26, 62, 36, 66, 46, 63, 56, 58, 70, 56)
    private fun bank(o: Outline, c0: Int, c1: Int, k: Int, t: Double) {
        for (c in c0..c1) for (r in o.at(c).roundToInt() until shore) {
            val q = Noise.clouds(c / 4.0, r / 2.2, k); val heath = if (month in 9..11) hx("#8A6E40") else if (month in 5..8) hx("#5E7A4A") else hx("#6E7050")
            put(r, c, if (winter && (white && q < .66 || e(r) > .25)) snowC else if (q > .52) hx("#8E9292") else heath, if (q > .6) -t else t)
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
            val q = Noise.clouds(c / 3.0, r / 7.0, 247); val bush = Noise.soft(c / 2.4, r / 2.0, 248) > .80
            put(r, c, if (bush) (if (white) snowC else hx("#56743E")) else Px.mul(if (q > .55) hx("#D2C2A2") else if (q < .4) hx("#857966") else hx("#AFA28A"), .92 + .14 * hs(r, c, 249)), if (q > .5) -.8 else .7)
        }
        // the viaduct
        val stone = hx("#CFC5AC")
        for (c in 0..46) {
            put(deck, c, if (winter) Px.mul(snowC, .95) else hx("#E0D6BC")); put(deck + 1, c, Px.mul(stone, if (c % 2 == 0) .98 else .90))
            val m = Math.floorMod(c - 3, 8); val foot = 104 - (abs(c - 25) * .55).toInt()
            for (r in deck + 2..foot) {
                val open = when (r) { deck + 2 -> m == 5; deck + 3 -> m in 4..6; else -> m in 3..7 }
                if (!open || (m == 3 || m == 7) && r > 88 && m == 3) put(r, c, Px.mul(stone, (if (m == 0) 1.0 else if (m == 2) .70 else .88) * (if (hs(r, c, 250) > .7) .92 else 1.0)), if (m == 2) 1.0 else -.4)
            }
        }
        for (r in 61..66) for (c in 45..49) put(r, c, Px.mul(hx("#BDB094"), .96)); for (r in 62..65) for (c in 46..48) put(r, c, hx("#181A1C"))
        g.rail = intArrayOf(deck - 1, 0, 46)
    }
}

/** Red fishermen's cabins on stilts under steep peaks that rise straight from the sea. */
class Lofoten(g: Grid) : Poster(g) {
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        peak(Outline(40, 78, 48, 66, 55, 54, 60, 47, 63, 43, 66, 48, 70, 55), 63.0, 43.0, -.1, (.42 + .3 * air).toFloat(), 60, shore)
        peak(Outline(20, 78, 27, 66, 33, 54, 38, 45, 42, 38, 44, 36, 47, 42, 51, 49, 56, 60, 62, 72, 66, 78), 44.0, 36.0, .12, (.24 + .3 * air).toFloat(), 80, shore)
        peak(Outline(-1, 52, 3, 46, 8, 41, 12, 33, 15, 38, 18, 45, 23, 54, 28, 65, 34, 75, 38, 79), 12.0, 33.0, .16, (.10 + .25 * air).toFloat(), 90, shore)
        hz = 0f
        for (c in 0 until cols) { val h = 1 + (2.2 * Noise.soft(c / 5.0, 3.0, 251)).toInt(); for (i in 0..h) put(shore - 1 - i, c, if (winter && i > 0) snowC else if (i == 0) hx("#6E675C") else hx("#8A9058"), .2) }
        val pal = mapOf('n' to hx("#5A6266"), 'R' to hx("#B4342A"), 'f' to hx("#F0EADC"), 'Y' to hx("#D8A440"), 'd' to hx("#F0EADC"), 'p' to hx("#4E3E32"))
        val cabin = arrayOf("...nn...", "..nnnn..", ".nnnnnn.", "nnnnnnnn", ".fRoRoRf", ".fRRRRRf", ".pppppp.", ".p..p.p."); val slim = arrayOf("..n...", ".nnn..", "nnnnn.", ".RoR..", ".RRR..", ".ppp..", ".p.p..")
        for ((r, c) in listOf(79 to 9, 78 to 33, 79 to 56)) art(r, c, slim.take(5).toTypedArray(), if (c == 33) pal + ('R' to pal.getValue('Y')) else pal)
        art(84, 0, cabin, pal); art(85, 12, cabin, pal); art(84, 22, slim, pal + ('R' to pal.getValue('Y'))); art(85, 37, cabin, pal); art(84, 47, slim, pal); art(85, 55, cabin, pal)
        // the jetty between them, lamps, a rock in front
        for (c in 28..36) put(shore + 1, c, if (winter) Px.mul(snowC, .95) else hx("#947A58")); for (c in listOf(29, 32, 35)) put(shore + 2, c, pal.getValue('p'))
        for ((r, c) in listOf(80 to 10, 80 to 29, 80 to 46, 80 to 64)) lamp(r, c, warm, .9, 4.5)
        for ((r, c0, w) in listOf(Triple(98, 58, 8), Triple(97, 58, 5), Triple(110, 8, 9), Triple(109, 7, 6))) for (c in c0 - w..c0 + w) put(r, c, if (white && r % 2 == 1) snowC else Px.mul(hx("#7A746A"), .85 + .3 * hs(r, c, 252)))
    }
}

/** A launch pad by a lagoon. The rocket itself moves, so it is drawn with the moving parts. */
class Startplatz(g: Grid) : Poster(g) {
    override fun scene() {
        hz = .34f; for (c in 0 until cols) for (r in 79 - (1.8 * Noise.soft(c / 4.0, 1.0, 261)).toInt() until shore) put(r, c, hx("#5E7A56"))
        hz = .10f
        // the assembly building with its tall doors
        for (r in 58..80) for (c in 2..15) put(r, c, if (c in 7..10 && r > 61) Px.mul(hx("#6E767C"), if (r % 4 == 0) .8 else 1.0) else if (c >= 13) hx("#A9AEB0") else hx("#D6D8D4"), if (c >= 13) 1.0 else -.4)
        for (r in 63..67) for (c in 3..5) put(r, c, if (r % 2 == 1) hx("#C04A38") else hx("#ECE8DC")); lamp(57, 3, RED, .4, 2.5); lamp(57, 14, RED, .4, 2.5)
        // the mound, the tower, masts against lightning
        hz = 0f
        for (r in 76..81) for (c in 25 - (r - 76)..52 + (r - 76)) put(r, c, if (r == 76) hx("#C9C5B8") else Px.mul(hx("#A29C8C"), .9 + .16 * hs(r, c, 262)))
        for (c in 36..42) for (r in 77..79) put(r, c, hx("#3E3C3A"))
        for (r in 42..75) for (c in 28..32) if (c == 28 || c == 32 || (r + c) % 4 == 0 || r % 6 == 0) put(r, c, if (r % 12 < 6) hx("#B8472F") else hx("#C9CCC8"), if (c == 32) .8 else -.3)
        for (r in listOf(50, 58, 66)) for (c in 33..35) put(r, c, hx("#8C9294"))
        for (c0 in listOf(23, 55)) for (r in 38..76) put(r, c0, if (r < 41) hx("#F0EEE6") else hx("#9AA0A2"))
        // tank and water tower
        for ((r, a, b) in listOf(Triple(64, 60, 64), Triple(65, 59, 65), Triple(66, 59, 65), Triple(67, 60, 64))) for (c in a..b) put(r, c, hx("#E4E4DC"), if (c > 62) .8 else -.3); for (r in 68..80) { put(r, 60, hx("#9AA0A2")); put(r, 64, hx("#9AA0A2")) }
        for (k in 0..6) lamp(44 + k * 5, 30, pale, .55, 3.6)
        for (c in listOf(25, 48, 52)) lamp(75, c, hx("#F4FFF0"), 1.5, 8.0)
        for (c in listOf(18, 21, 58, 67)) { for (i in 1..4) put(80 - i, c, hx("#7A6248")); for (d in -2..2) put(if (abs(d) == 2) 77 else 76, c + d, hx("#4E7A44")) }
        g.antenna = listOf(intArrayOf(37, 23), intArrayOf(37, 55), intArrayOf(41, 30)); put(41, 30, hx("#8A2A22"))
        g.rail = null; g.road = shore - 1
    }
}
