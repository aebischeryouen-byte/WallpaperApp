package ch.youen.stmoritz

import kotlin.math.*

/** The Matterhorn over a mountain lake, dark larch barns, the Gornergrat railway along the shore. */
class Zermatt(g: Grid) : Kit(g) {
    override val waterTint get() = "#23465E"
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        range(Outline(0, 58, 8, 54, 14, 57, 22, 60, 48, 60, 55, 54, 61, 51, 66, 55, 70, 53), 0xFF7C8E94.toInt(), .5 + .3 * air, 500)
        // The outline is measured on a photo from the Riffelsee (in fine dots): the steep left edge, the bent head, the shoulder on the right
        // where the Hoernli ridge breaks and the long white flank behind it.
        val top = Outline(-12, 121, 4, 116, 12, 119, 26, 118, 37, 105, 42, 93, 47, 81, 54, 69, 60, 60, 64, 51, 67, 45, 70, 46, 73, 51, 78, 57, 86, 69, 89, 81, 91, 88, 100, 94, 113, 108, 129, 123, 144, 129)
        val hoernli = Outline(46, 70, 57, 80, 69, 88, 81, 92, 90, 93, 108, 97, 125, 105, 140, 116, 162, 128); hz = (.06 + .3 * air).toFloat()
        for (cc in 0 until hc) for (rr in (top.at(cc) + 1.6 * (Noise.soft(cc / 2.2, 1.0, 510) - .5)).roundToInt() until hsh) {
            val d = rr - 45.0; val ridge = hoernli.at(rr) + 2.2 * (Noise.soft(rr / 3.0, 1.0, 511) - .5); val north = cc > ridge && rr > 86
            val ledge = .65 * Noise.soft((cc + rr * .3) / 11.0, (rr - (cc - 68) * .34) / 1.8, 512) + .35 * Noise.soft(cc / 2.6, (rr - (cc - 68) * .34) / 1.2, 513)
            val gully = Noise.soft((cc - 68) / (2.2 + d * .035), rr / 13.0, 514); val edge = Scene.smooth(0.0, 12.0 + d * .16, (rr - top.at(cc)) * .9)
            val foot = 116 + 5 * Noise.soft(cc / 9.0, 1.0, 515); val moraine = 132 + 9 * Noise.soft(cc / 11.0, 2.0, 516) + (if (north) 4 else 0)
            val more = if (white) .16 else if (winter) .10 else if (month in 7..9) -.07 else 0.0
            val rock = Px.mul(Px.mix(hx("#6E6863"), hx("#BDB4AA"), Scene.smooth(.28, .70, .55 * gully + .45 * ledge)), .92 + .14 * fh(rr, cc, 517))
            when {
                rr >= moraine -> { val streak = Noise.soft((cc - rr * 1.3) / 5.0, rr / 2.2, 518); dot(rr, cc, if (streak > .66 - more * 2.2) snowC else Px.mul(Px.mix(rock, hx("#857C70"), .5), .92), (streak - .5) * 1.4) }
                north -> { val r0 = Noise.soft((cc - rr * .8) / 3.0, rr / 6.0, 519); dot(rr, cc, if (r0 > .72 + more && rr < 118) rock else Px.mul(snowC, .93 + .08 * r0), .75) }
                rr >= foot -> { val r0 = Noise.soft(cc / 5.0, (rr + cc * .2) / 2.4, 509); dot(rr, cc, if (r0 > .67 + more) rock else Px.mul(snowC, .93 + .09 * ledge), (r0 - .5)) }
                else -> { val snow = ledge > .52 - more + (if (d < 10) .12 else 0.0) - .06 * Scene.smooth(62.0, 110.0, rr.toDouble()) && gully < .78
                    val v = if (snow) Px.mul(snowC, .90 + .1 * ledge) else if (d < 14) Px.mix(rock, hx("#8A6E66"), .45) else rock
                    // the left edge falls away from the light and stays dark, that gives the pyramid its body
                    dot(rr, cc, Px.mul(v, .58 + .44 * (if (cc < 66) Scene.smooth(1.0, 12.0 + d * .16, cc - (67 - d * .56) + 5.0 * gully) else edge)), if (abs(cc - ridge) < 2.0 && rr > 54) -1.0 else (gully - .52) * 2.0 - .25) }
            }
        }
        val turf = if (month in 7..8) hx("#8A8258") else if (month in 9..11) hx("#94703E") else hx("#8A7E5A"); val stone = hx("#7E766A")
        hz = .05f; land(Outline(0, 77, 26, 80, 44, 79, 54, 73, 62, 67, 70, 63), 20, cols, shore - 1, turf, stone, 520, .56)
        // the flank of the Riffelhorn, steep and dark
        hz = .02f; val horn = Outline(0, 58, 4, 60, 8, 65, 13, 69, 18, 75, 24, 79, 31, 83)
        for (cc in 0..62) for (rr in (horn.at(cc / 2.0) * 2 + 2.4 * Noise.soft(cc / 3.0, 1.0, 521)).roundToInt() until hsh) { val c = cc / 2.0; val r0 = rr / 2.0; val q = .6 * Noise.soft((c - r0 * .5) / 2.2, r0 / 5.0, 522) + .4 * Noise.soft(c / .9, r0 / 1.6, 523); val shelf = Noise.soft(c / 3.0, r0 / 1.2, 524); dot(rr, cc, if (shelf > .76) (if (winter) snowC else turf) else if (white && q > .56) snowC else Px.mul(Px.mix(hx("#4E4A46"), hx("#8A8074"), q), .9 + .2 * fh(rr, cc, 525)), (q - .4) * 2.4) }
        hz = 0f
        // boulders at the shore and in the water, cotton grass at the front
        for (cc in 0 until hc) if (Noise.soft(cc / 3.0, 1.0, 530) > .45) for (k in 0..(3 * Noise.soft(cc / 2.0, 2.0, 531)).toInt()) dot(hsh - 1 - k, cc, if (winter && k > 0) snowC else Px.mul(hx("#8C857A"), .75 + .4 * fh(cc, k, 532)))
        for ((r0, c0, w) in listOf(Triple(112, 57, 6), Triple(122, 7, 11), Triple(128, 60, 12), Triple(97, 26, 3))) for (cc in 2 * (c0 - w)..2 * (c0 + w)) { val u = (cc - 2 * c0) / (2.0 * w + 1); val top = (w * .95 * sqrt(max(0.0, 1 - u * u)) * (.7 + .5 * Noise.soft(cc / 4.0, r0 * 1.0, 533))).toInt(); for (k in 0..top) { val q = Noise.soft(cc / 3.0, k / 2.0, 534 + r0); dot(2 * r0 - k, cc, if (winter && k >= top - 1 - (if (white) 3 else 0)) snowC else Px.mul(hx("#948C80"), .66 + .5 * q + .1 * fh(cc, k, 535)), if (u > .2) .9 else -.6) } }
        if (!winter && month in 6..9) for (i in 0..46) { val cc = (fh(i, 1, 536) * 44).toInt(); val rr = hr - 2 - (fh(i, 2, 536) * 22).toInt(); for (k in 0..3 + i % 3) dot(rr - k, cc, hx("#7E8A48")); if (i % 2 == 0) dot(rr - 4 - i % 3, cc, hx("#F4F0E4")) }
        move(Mover(arrayOf("ggggggg.ggggggg", "wowowow.wowowow", "bbbbbbb.bbbbbbH"), P('g' to "#C8C4B4", 'w' to "#F0E8D0", 'o' to (if (g.night) "#FFDC90" else "#38444A"), 'b' to "#6E4426", 'H' to "#FFF2C8"), 77, 46, cols, 9_000, pause = 34_000, lights = "oH"))
        birds(42, true)
    }
}

/** The covered wooden bridge with its water tower, the old town, Mount Pilatus, a paddle steamer. */
class Luzern(g: Grid) : Kit(g) {
    override val waterTint get() = "#2C6470"
    override val chop get() = 0.05
    override fun scene() {
        range(Outline(0, 63, 6, 59, 12, 54, 17, 50, 20, 47, 22, 49, 25, 44, 27, 46, 30, 42, 32, 45, 35, 43, 38, 48, 42, 50, 46, 55, 52, 59, 60, 64, 70, 67), hx("#6E8288"), .40, 540)
        hz = .2f; land(Outline(0, 68, 14, 66, 30, 70, 50, 69, 70, 66), 0, cols, shore, hx("#5E7E50"), hx("#4A6A46"), 545); hz = 0f
        street(81, 0, 28, 7, 10, listOf("#E8D8B4", "#D8B890", "#EADFC8", "#C89A78"), listOf("#9A5238", "#8A4A34"), listOf(0, 2, 4), 550)
        street(81, 48, 69, 6, 10, listOf("#EADFC8", "#D9C49A", "#E2B8A0"), listOf("#9A5238", "#7A4A3C"), listOf(0, 2, 4), 551)
        // the Jesuit church with two onion towers
        for (c in listOf(50, 58)) { tower(81, c, 3, 15, hx("#F0EADC"), hx("#5E8A78"), 0, every = 5); dome(66, c + 1, 1, hx("#5E8A78")); put(64, c + 1, hx("#5E8A78")); put(63, c + 1, BRASS) }
        fill(71, 81, 53, 57, hx("#EEE6D6")); roofRow(70, 53, 57, hx("#9A5238"), false); window(75, 55)
        // the bridge in two bends, its roof, flower boxes in summer, piles in the water
        fun at(c: Int) = if (c < 26) 88 - c / 9 else if (c < 46) 86 else 86 - (c - 46) / 8
        val wood = hx("#7A4E32")
        for (c in 0 until cols) { val r = at(c); for (i in 0..2) put(r - 5 + i, c, if (winter) Px.mul(snowC, if (i == 2) .8 else 1.0) else Px.mul(hx("#96543A"), if (i == 2) .78 else if (c % 4 == 0) .92 else 1.04), -.2)
            put(r - 2, c, if (c % 3 == 0) wood else hx("#2E2620")); put(r - 1, c, if (month in 5..10 && hs(c, 1, 552) > .35) (if (hs(c, 2, 552) > .4) hx("#C8342E") else hx("#B8484A")) else wood); put(r, c, Px.mul(wood, .8)); if (c % 5 == 2) for (i in 1..2) put(r + i, c, hx("#4A3626")) }
        // the octagonal tower
        for (r in 66..90) for (c in 33..40) put(r, c, Px.mul(if (r < 69) hx("#8E8472") else hx("#A89C88"), .9 + .16 * hs(r, c, 553)), if (c > 37) .9 else if (c < 35) -.8 else 0.0)
        for (k in 0..9) { val w = (4.6 * (1 - k / 10.0)).roundToInt(); for (c in 36 - w..37 + w) put(65 - k, c, if (white && c < 36) Px.mul(snowC, .95) else hx("#8E4430"), if (c > 37) .8 else -.5) }
        put(55, 36, BRASS); window(71, 35); window(71, 38); window(78, 36)
        for (c in listOf(6, 18, 52, 62)) { put(at(c) - 2, c, amber); lamp(at(c) - 2, c, amber, .8, 4.0) }
        steamer(108); move(Mover(arrayOf("...wo", "wwww."), P('w' to "#FBFAF4", 'o' to "#F08A2C"), 96, 0, cols, 200_000, floats = true, night = false)); birds(50)
    }
}

/** The old town in the bend of the turquoise Aare, the spire of the minster over red roofs, swimmers in summer. */
class Bern(g: Grid) : Kit(g) {
    override val waterTint get() = "#3E9A92"
    override val chop get() = 0.12
    override fun scene() {
        range(Outline(0, 66, 12, 60, 20, 56, 28, 59, 36, 54, 44, 57, 54, 53, 62, 58, 70, 60), hx("#8CA0A4"), .62, 560)
        hz = .16f; land(Outline(0, 66, 20, 64, 44, 65, 70, 62), 0, cols, shore, hx("#5E7E50"), hx("#4C6C46"), 563); hz = 0f
        val sand = listOf("#A8A88A", "#B4AE90", "#9EA088", "#BAB296"); val red = listOf("#9A5038", "#A85A3C", "#8A4632")
        hz = .06f; street(70, 6, 64, 4, 6, sand, red, listOf(0, 2), 565, 4, 5); hz = 0f
        // the minster
        tower(72, 33, 5, 20, hx("#B0A88C"), hx("#8A8A76"), 13, true); for (c in 38..50) { for (r in 62..72) if (c % 3 == 2 && r in 65..69) put(r, c, hx("#3E4648")) else put(r, c, hx("#A8A084")); for (k in 0..3) if (c <= 50 - k) put(61 - k, c, if (winter) snowC else hx("#8E4C36")) }
        for (c in listOf(33, 37)) put(51, c, hx("#8A8A76"))
        street(75, 0, 69, 4, 7, sand, red, listOf(0, 2, 4), 566)
        // the terrace wall and the green slope down to the river
        for (c in 26..46) for (r in 74..79) put(r, c, Px.mul(hx("#9C9880"), if (c % 5 == 0) .82 else .98))
        land(Outline(0, 76, 25, 76, 26, 80, 46, 80, 47, 76, 70, 75), 0, cols, shore + 1, grass, leaf, 568)
        street(83, 2, 22, 4, 5, sand, red, listOf(0), 569, 4, 5); street(83, 52, 68, 4, 5, sand, red, listOf(0), 570, 4, 5)
        for (c in listOf(25, 29, 34, 39, 44, 48)) tree(82, c, 1)
        // the near bank bends round, with trees; the river keeps the middle
        land(Outline(0, 112, 10, 118, 20, 127, 30, 136, 40, 142, 48, 160, 70, 160), 0, 48, rows, grass, Px.mul(grass, .85), 572)
        for ((r, c, q) in listOf(Triple(120, 4, 3), Triple(126, 12, 3), Triple(134, 20, 3), Triple(134, 5, 4))) tree(r, c, q)
        // the old stone bridge
        arches(88, 50, 69, 10, { 94 }, hx("#B4AA8C"), 2); posts(87, 53, 60, 67)
        fx("swim", 94, 112, 26, 66, 9); fx("glint", 90, 124, 30, 60, 14); fx("people", 87, 87, 51, 69, 5); birds(44, true)
    }
}

/** The twin towers of the Grossmünster over the Limmat, guild houses, a blue tram on the bridge. */
class Zuerich(g: Grid) : Kit(g) {
    override val waterTint get() = "#2E6E7C"
    override val chop get() = 0.08
    override fun scene() {
        range(Outline(0, 64, 14, 60, 30, 64, 50, 58, 70, 62), hx("#6E8A78"), .4, 580, snow = false)
        val walls = listOf("#EADFC8", "#E2C48E", "#D8A888", "#C8D0C0", "#F0E8D8", "#D8B4A0"); val roofs = listOf("#8A4A36", "#9A5640", "#7A4436")
        hz = .1f; street(76, 0, 69, 8, 12, walls, roofs, listOf(0, 2), 582, 4, 6); hz = 0f
        // Grossmünster
        for (c in listOf(40, 48)) { tower(80, c, 5, 24, hx("#C8BEA2"), hx("#C8BEA2"), 0, every = 5); for (j in 0..4) { put(56, c + j, if (j % 2 == 0) hx("#C8BEA2") else hx("#6E6C62")); put(55, c + j, hx("#C8BEA2")) }; dome(54, c + 2, 2, hx("#8A8E88")); for (i in 0..2) put(51 - i, c + 2, if (i == 2) BRASS else hx("#8A8E88")) }
        fill(64, 80, 45, 47, hx("#BEB498")); window(70, 46); roofRow(63, 45, 47, hx("#8A4A36"), false)
        // St. Peter with the great clock, Fraumünster with the green spire
        tower(80, 10, 5, 20, hx("#E8E0CC"), hx("#7A4A3A"), 9, true); dial(129.0, 24.5, 4.6, hx("#F6F2E2"), BRASS, lampsOn > .3); fx("clock", 64, 12, 2)
        tower(80, 22, 4, 17, hx("#DCD2BC"), hx("#5E9A84"), 15, true)
        street(81, 0, 69, 6, 9, walls, roofs, listOf(0, 2, 4), 584, 5, 6)
        // the quay with trees and lamps, the bridge in front with the tram
        stripe(shore, 0, cols, hx("#A8A494")); posts(81, 4, 18, 32, 46, 60)
        arches(96, 0, cols, 18, { 101 }, hx("#B0A894"), 2); stripe(95, 0, cols, if (winter) snowRoof else hx("#8E8A80")); for (c in 0 until cols step 3) put(94, c, hx("#5E6A6A")); posts(95, 10, 28, 46, 64, h = 4)
        move(Mover(arrayOf("...p.......p....", "wwwwwwww.wwwwwww", "woowoowo.oowoowo", "bbbbbbbb.bbbbbbb", "bbbbbbbb.bbbbbbH", ".k...k....k...k."), P('p' to "#4A4A4A", 'w' to "#F2F2EC", 'o' to (if (g.night) "#FFDC90" else "#3E4A54"), 'b' to "#2A62A8", 'k' to "#2A2A2A", 'H' to "#FFF2C8"), 94, 0, cols, 13_000, pause = 14_000, lights = "oH"))
        fx("people", 93, 94, 0, 69, 6); boat(114, 60_000, "#8A5A36"); birds(46)
        // the bonfire of the spring festival, on the evening of a Monday in April
        if (month == 4 && inp.day in 14..24 && inp.weekday == 2 && g.h in 17.0..23.0) { for (i in 0..5) for (j in -(5 - i) / 2..(5 - i) / 2) put(81 - i, 35 + j, hx("#6A4A2E")); fx("sparks", 76, 35, 8) }
    }
}

/** The trough valley between sheer walls, the Staubbach falling as a veil, gliders in the air. */
class Lauterbrunnen(g: Grid) : Kit(g) {
    override fun scene() {
        dry()
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        peak(Outline(18, 72, 24, 58, 30, 48, 34, 42, 37, 37, 40, 41, 44, 43, 48, 50, 54, 60, 58, 70), 37.0, 37.0, .1, (.34 + .3 * air).toFloat(), 590, 82, min(snowLine, .50))
        fun wall(o: Outline, a: Int, b: Int, k: Int, t: Double) { for (c in a..b) for (r in o.at(c).roundToInt()..92) { val q = Noise.clouds(c / 2.6, r / 9.0, k); val shelf = Noise.soft(c / 5.0, r / 1.6, k + 4) > .76; put(r, c, if (shelf) (if (winter) snowC else hx("#6E8E4C")) else Px.mul(if (q > .54) hx("#A39A8A") else if (q < .4) hx("#6A665E") else hx("#88827A"), .92 + .14 * hs(r, c, k + 2)), if (q > .5) -t else t) } }
        hz = .10f; wall(Outline(46, 74, 49, 58, 52, 50, 57, 46, 63, 43, 70, 41), 46, 69, 592, .8); wood(Outline(48, 48, 70, 38), 50, 69, 44, 594, .2)
        hz = .04f; wall(Outline(0, 38, 8, 40, 15, 44, 20, 50, 23, 58, 25, 74), 0, 25, 596, -.8); wood(Outline(0, 34, 12, 38, 18, 60), 0, 16, 42, 598, .2)
        // the veil of water, thin and long
        for (r in 45..86) for (c in 17..18) put(r, c, if (hs(r, c, 599) > .35) hx("#E8F2F0") else hx("#B8D0D0")); fx("fall", 17, 45, 86, 2)
        hz = 0f
        land(Outline(0, 88, 14, 86, 30, 83, 46, 84, 70, 88), 0, cols, rows, grass, Px.mul(grass, .88), 600)
        pine(90, 0, 14, 3, 5, 604); pine(91, 52, 69, 3, 5, 606)
        tower(92, 34, 4, 9, hx("#F0EADC"), hx("#7A4632"), 7, true); house(92, 38, 8, 5, hx("#F0EADC"), hx("#8A5038"))
        val ch = P('n' to "#8A5A40", 't' to "#9A6438", 's' to "#E2D8C4", 'd' to "#4A3222"); val chalet = arrayOf("...nnn...", "..nnnnn..", ".nnnnnnn.", "nnnnnnnnn", ".totttot.", ".ttttttt.", ".sosdsos.")
        for ((r, c) in listOf(94 to 22, 96 to 47, 104 to 8, 107 to 54)) art(r, c, chalet, ch)
        // the brook and the path
        for (r in 96 until rows) { val m = 34 + 7 * sin((r - 96) / 13.0); val w = 1 + (r - 96) / 14; for (c in (m - w).roundToInt()..(m + w).roundToInt()) put(r, c, if (hs(r, c, 608) > .8) hx("#DCEAE6") else hx("#6E9EA0")) }
        pine(124, 0, 16, 4, 7, 610); pine(130, 54, 69, 4, 7, 612); for ((r, c) in listOf(113 to 18, 116 to 22, 118 to 50)) if (!winter && month in 5..10) small(r, c, COW, P('h' to "#6A4028", 'b' to "#8A5A38", 'w' to "#F2EADA", 'l' to "#5A3A24"))
        for ((i, p) in listOf("#E0483A", "#F2B23A", "#3E8AC8").withIndex()) move(Mover(GLIDER, P('a' to p, 'b' to p, 's' to "#8A8478", 'p' to "#2C3038"), 40 + i * 9, 4, 62, 48_000L + i * 13_000, i * 17_000L, 8_000, night = false, dry = true, climb = 10, bob = 1.5))
        posts(97, 30, 44)
    }
}

/** The lake in the Fribourg foothills under the Kaiseregg, dark firs, the inn, pedal boats. */
class Schwarzsee(g: Grid) : Kit(g) {
    override val waterTint get() = "#26483E"
    override val rink get() = false
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        peak(Outline(14, 79, 22, 66, 28, 58, 33, 52, 36, 48, 39, 46, 42, 47, 45, 50, 49, 51, 53, 50, 57, 52, 61, 51, 65, 53, 70, 52), 39.0, 46.0, .16, (.28 + .3 * air).toFloat(), 620, shore)
        hz = .14f; land(Outline(0, 52, 5, 50, 10, 53, 15, 58, 20, 63, 26, 69, 34, 77, 38, 82), 0, 38, shore, grass, hx("#5E7446"), 624); wood(Outline(0, 52, 5, 50, 10, 53, 15, 58, 20, 63, 26, 69, 34, 77, 38, 99), 0, 36, 78, 625, .26, .8)
        hz = .07f; val h = Outline(0, 68, 12, 70, 24, 75, 34, 79, 44, 77, 56, 71, 70, 66); land(h, 0, cols, shore, grass, Px.mul(grass, .84), 628)
        wood(Outline(0, 66, 14, 68, 22, 76, 24, 90, 42, 90, 46, 74, 58, 69, 70, 64), 0, cols, 79, 632, .14, .75); hz = 0f
        art(81, 27, arrayOf("....nnnnn....", "..nnnnnnnnn..", ".nnnnnnnnnnn.", "nnnnnnnnnnnnn", ".tototototot.", ".ttttttttttt.", ".sosossdosos."), P('n' to "#7A4434", 't' to "#A8703E", 's' to "#EADFC8", 'd' to "#4A3222"))
        art(81, 43, arrayOf("..nn..", ".nnnn.", "nnnnnn", ".tott.", ".sdos."), P('n' to "#6A5A50", 't' to "#8A5432", 's' to "#D8CCB4", 'd' to "#4A3222"))
        for (c in 0 until cols) if (hs(c, 3, 636) > .4) put(shore - 1, c, if (winter) snowRoof else hx("#9A906E")); posts(81, 24, 41, 50)
        for (c in 28..38) put(shore + 1, c, if (winter) snowRoof else hx("#9A744A")); for (c in listOf(29, 33, 37)) put(shore + 2, c, hx("#5E4630"))
        // reeds and firs close by
        pine(130, 0, 14, 3, 9, 638); land(Outline(0, 128, 10, 131, 18, 137, 22, 145), 0, 20, rows, hx("#5E7A48"), grass, 640)
        if (month in 4..10) for ((r, off, v) in listOf(Triple(98, 0L, "#E8C83A"), Triple(110, 60_000L, "#D8452E"))) move(Mover(arrayOf(".p.p..", "bbbbbb", "wbbbbw"), P('p' to "#3A5A7A", 'b' to v, 'w' to "#F4F1E6"), r, 20, 66, 120_000, off, floats = true, night = false, warm = 12.0, dry = true))
        birds(40, true)
    }
}

/** The walled little town above its lake: towers, castle, arcades, boats in the harbour, lights in January. */
class Murten(g: Grid) : Kit(g) {
    override val waterTint get() = "#3A6A6E"
    override val chop get() = 0.05
    override fun scene() {
        range(Outline(0, 70, 20, 66, 44, 69, 70, 64), hx("#7E968A"), .5, 650, snow = false)
        val hill = Outline(0, 76, 10, 71, 22, 67, 48, 67, 60, 72, 70, 77); land(hill, 0, cols, shore, grass, leaf, 652)
        val walls = listOf("#E8DCC0", "#D8C49A", "#C8B890", "#EADFC8"); val roofs = listOf("#A0563A", "#8E4A34", "#B0644A")
        street(69, 14, 56, 5, 7, walls, roofs, listOf(0, 2), 654, 4, 5)
        // the wall with its roofed walk and towers
        for (c in 10..60) { val t = 70 + abs(c - 35) / 9; put(t - 1, c, if (winter) snowRoof else hx("#9A5238")); for (r in t..t + 5) put(r, c, if (r == t && c % 2 == 0) hx("#4A3A2C") else Px.mul(hx("#B0A68E"), .88 + .18 * hs(r, c, 656))) }
        for ((c, h) in listOf(11 to 9, 44 to 13, 57 to 10)) tower(75 + abs(c - 35) / 9, c, 4, h, hx("#B8AE96"), hx("#8E4632"), 6)
        // the castle on the left, church on the right
        tower(73, 15, 9, 17, hx("#C4BAA0"), hx("#8A4632"), 5); tower(74, 25, 4, 13, hx("#BEB49A"), hx("#8A4632"), 6); tower(70, 37, 3, 15, hx("#EDE6D4"), hx("#7A8A84"), 8, true)
        // vines and gardens, houses at the harbour
        for (c in 0 until cols) for (r in 77..80) if ((c + r) % 3 == 0) put(r, c, if (winter) hx("#8A7A68") else leaf)
        street(82, 28, 50, 4, 5, walls, roofs, listOf(0), 658, 4, 6); posts(82, 8, 24, 54, 64)
        for (c in 34..46) put(shore + 4, c, hx("#8E6E48")); for ((c, v) in listOf(35 to "#F4F1E6", 39 to "#C8452E", 43 to "#F4F1E6")) { for (i in 1..7) put(shore + 4 - i, c + 1, hx("#D8D4C8")); for (j in 0..2) put(shore + 5, c + j, hx(v)) }
        for (c in 0..16) for (i in 0..3 + (hs(c, 1, 660) * 6).toInt()) put(rows - 1 - i, c, if (winter) hx("#B8A070") else hx("#7E9048"))
        sail(100, 90_000); sail(122, 130_000, "#2F6A9A", off = 40_000); birds(48)
        // the festival of lights in the middle of January
        if (month == 1 && inp.day in 14..28 && lampsOn > .3) { val v = listOf("#FF5CA8", "#5CC8FF", "#8AFF8A", "#C88AFF", "#FFB84A"); for (i in 0..13) lamp(74 + (i % 3) * 2, 11 + i * 4, hx(v[i % 5]), 1.2, 6.0); for (i in 0..11) { val r = 90 + (i * 7) % 30; put(r, 4 + i * 5, hx("#FFD080"), 0.0, LIGHT) } }
    }
}

/** The castle town on its hill in front of the Moléson, pastures with cows below. */
class Gruyeres(g: Grid) : Kit(g) {
    override fun scene() {
        dry(); val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        range(Outline(0, 60, 10, 55, 18, 57, 26, 62, 70, 62), hx("#7C8E90"), .55, 670)
        peak(Outline(20, 80, 30, 66, 38, 56, 44, 49, 49, 43, 53, 41, 57, 45, 62, 48, 66, 54, 70, 57), 52.0, 41.0, .12, (.24 + .3 * air).toFloat(), 674, 90)
        val hill = Outline(0, 78, 6, 73, 12, 68, 18, 66, 34, 67, 42, 71, 50, 78, 58, 84, 70, 86)
        land(hill, 0, cols, 100, grass, leaf, 678); hz = .05f; wood(Outline(0, 76, 6, 74, 12, 71, 34, 71, 44, 77, 50, 84, 52, 200), 0, 50, 84, 680, .3, .45); hz = 0f
        val wall = hx("#CFC2A4"); val roof = listOf("#8E5440", "#9A5E46")
        // the castle: keep, wings, round tower
        fill(58, 68, 13, 24, wall); for (c in listOf(15, 18, 21)) { window(61, c); window(65, c) }; for (k in 0..3) roofRow(57 - k, 12 + k, 25 - k, hx(roof[0]), k == 0)
        tower(68, 9, 5, 16, hx("#D8CCB0"), hx("#7E4A3A"), 7); tower(68, 23, 4, 15, hx("#C4B698"), hx("#7E4A3A"), 6)
        for (c in 7..40) for (r in 67..70) put(r, c, if (r == 67 && c % 2 == 0) hx("#8E846E") else Px.mul(hx("#B4A88C"), .9 + .16 * hs(r, c, 682)))
        street(68, 28, 41, 4, 6, listOf("#EADFC8", "#E0CCA0", "#F0E8D8"), roof, listOf(0, 2), 684, 4, 5)
        // pastures down to the front, hedges, farms, cows
        land(Outline(0, 94, 20, 90, 44, 88, 70, 86), 0, cols, rows, grass, Px.mul(grass, 1.10), 686, flat = 3.4)
        for ((r, a, b) in listOf(Triple(97, 0, 30), Triple(105, 34, 69), Triple(116, 0, 24))) for (c in a..b step 2) if (hs(c, r, 688) > .25) { put(r, c, leaf); put(r - 1, c, Px.mul(leaf, 1.1)); put(r, c + 1, Px.mul(leaf, .85)) }
        art(100, 46, arrayOf("..nnnnnnn..", ".nnnnnnnnn.", "nnnnnnnnnnn", ".tttttotot.", ".tddttsoso."), P('n' to "#8A5440", 't' to "#8E6240", 'd' to "#4A3222", 's' to "#EADFC8"))
        for ((r, c, q) in listOf(Triple(103, 6, 2), Triple(112, 60, 3), Triple(132, 4, 4), Triple(136, 64, 3))) tree(r, c, q)
        if (!winter && month in 4..10) for ((i, p) in listOf(108 to 12, 111 to 20, 110 to 42, 118 to 34, 121 to 48, 127 to 24, 124 to 14).withIndex()) small(p.first, p.second, COW, if (i % 2 == 0) P('h' to "#2C2A28", 'b' to "#2C2A28", 'w' to "#F4F0E6", 'l' to "#3A3634") else P('h' to "#8A4A2E", 'b' to "#9A5434", 'w' to "#F4F0E6", 'l' to "#6A3A26"))
        if (!winter) move(Mover(arrayOf("...h", "bwbw", "wbb.", "l.l."), P('h' to "#2C2A28", 'b' to "#2C2A28", 'w' to "#F4F0E6", 'l' to "#3A3634"), 131, 0, cols, 220_000, night = false, other = arrayOf("...h", "bwbw", "wbb.", ".ll.")))
        move(Mover(arrayOf("..aba..", ".aabaa.", "babbbab", "babbbab", ".aabaa.", "..aba..", "..s.s..", "...k..."), P('a' to "#C8342A", 'b' to "#F6E7BE", 's' to "#6A5A48", 'k' to "#7A4E30"), 46, 0, cols, 130_000, pause = 60_000, night = false, dry = true, bob = 2.0)); posts(71, 6, 43); birds(50, true)
    }
}

/** The vineyard terraces above Lake Geneva, a train on the shore line, the Savoy Alps across the water. */
class Lavaux(g: Grid) : Kit(g) {
    override val waterTint get() = "#2A6286"
    override val chop get() = 0.08
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        range(Outline(0, 66, 10, 60, 18, 55, 24, 58, 32, 50, 38, 46, 43, 51, 50, 48, 56, 55, 64, 52, 70, 57), hx("#75898E"), .40 + .3 * air, 700)
        hz = .3f; land(Outline(0, 78, 30, 77, 70, 75), 0, cols, shore, hx("#5E7A5A"), hx("#6E8A62"), 702); hz = 0f
        // terraces: stone walls and rows of vines, falling from the left down to the lake
        val edge = Outline(0, 58, 8, 63, 16, 70, 24, 78, 32, 87, 40, 97, 48, 108, 56, 119, 64, 130, 70, 138)
        val vine = when { winter || month in listOf(11, 12, 1, 2, 3) -> hx("#8A7A62"); month in 9..10 -> hx("#D0A238"); else -> hx("#6E9A44") }
        for (c in 0 until cols) for (r in edge.at(c).roundToInt() until rows) {
            val y = r + c * .22 + 2.2 * sin(c / 9.0); val b = Math.floorMod(y.roundToInt(), 8)
            put(r, c, if (b == 0) (if (white) snowC else hx("#D0C4A4")) else if (b == 1) Px.mul(hx("#A89C80"), .9 + .14 * hs(r, c, 704)) else if ((c + b / 2) % 3 != 0) Px.mul(vine, .86 + .24 * hs(r, c, 705)) else if (white) Px.mul(snowC, .94) else hx("#A08A62"), if (b == 1) .8 else -.3)
        }
        val walls = listOf("#EADFC8", "#E6CC98", "#DCC0A0", "#F0E8D8"); val roofs = listOf("#A85E42", "#9A5238")
        street(83, 9, 22, 5, 7, walls, roofs, listOf(0, 2), 707, 4, 5); tower(84, 15, 3, 13, hx("#E8DEC8"), hx("#7A4A3C"), 6, true); street(110, 22, 38, 5, 6, walls, roofs, listOf(0, 2), 709, 4, 6); street(134, 4, 16, 6, 7, walls, roofs, listOf(0), 710, 5, 6)
        // the line along the shore: a red and white train
        for (c in 26 until cols) put((edge.at(c) + 0).roundToInt(), c, hx("#B8AE98"))
        steamer(96); sail(90, 120_000, off = 30_000); sail(106, 150_000, "#2F6A9A"); birds(52)
        posts(86, 24); posts(111, 40)
        for (r in listOf(90)) stripe(r + 1, 0, 34, hx("#8E8676")); move(Mover(arrayOf("ggggggg.ggggggg", "wowowow.wowowow", "rrrrrrr.rrrrrrH"), P('g' to "#C8CCCC", 'w' to "#F4F2EA", 'o' to (if (g.night) "#FFDC90" else "#38444A"), 'r' to "#D0302A", 'H' to "#FFF2C8"), 90, 0, 34, 9_000, pause = 26_000, lights = "oH"))
    }
}

/** The water castle on its rock at the edge of Lake Geneva, the Dents du Midi behind. */
class Chillon(g: Grid) : Kit(g) {
    override val waterTint get() = "#28607E"
    override val chop get() = 0.05
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        // the Dents du Midi, white and saw-toothed, on the right; the wooded slope comes down on the left
        val dents = Outline(16, 72, 24, 66, 30, 59, 34, 54, 37, 50, 39, 52, 41, 47, 43, 49, 45, 45, 47, 48, 50, 44, 52, 47, 55, 45, 57, 49, 60, 47, 62, 52, 66, 57, 70, 60); hz = (.20 + .4 * air).toFloat()
        for (cc in 32 until hc) for (rr in (dents.at(cc / 2.0) * 2 + 1.6 * Noise.soft(cc / 2.0, 1.0, 720)).roundToInt() until hsh) { val c = cc / 2.0; val r = rr / 2.0; val q = .6 * Noise.soft((c - (r - 44) * .2) / 2.0, r / 5.0, 719) + .4 * Noise.soft(c / 1.1, r / 1.4, 718); val low = Scene.smooth(56.0, 68.0, r + 5 * (q - .5)); dot(rr, cc, Px.mix(if (q > .60 - (if (winter) .0 else .06)) hx("#7E8896") else Px.mul(hx("#F4F6FA"), .92 + .1 * q), hx("#5E7688"), low), (q - .45) * 2.4) }
        hz = .30f; land(Outline(28, 82, 40, 76, 52, 71, 62, 66, 70, 62), 28, cols, shore, hx("#4E6E60"), hx("#5E7E6A"), 716)
        hz = .16f; val slope = Outline(0, 40, 6, 44, 12, 48, 18, 55, 24, 62, 31, 69, 38, 75, 46, 80, 52, 83); land(slope, 0, 50, shore, hx("#4E6E48"), hx("#6E7A62"), 722); wood(slope, 0, 48, 80, 724, .10, .3); hz = 0f
        wood(Outline(0, 76, 8, 77, 16, 79, 22, 82), 0, 20, 82, 725, .05, .8)
        // the rock, then walls and towers out of the water
        for (c in 20..62) { for (r in 84..87) if (abs(c - 41) < 21 - (87 - r) / 2) put(r, c, Px.mul(hx("#8A8272"), .8 + .3 * hs(r, c, 726))) }
        val w = hx("#D2C6AA"); val roof = hx("#8A5240")
        fill(71, 85, 24, 58, w, 0.0, .12); for (c in 26..56 step 4) { put(76, c, hx("#38403E")); window(76, c); put(77, c, hx("#38403E")) }
        for ((a, b) in listOf(24 to 34, 36 to 47, 49 to 58)) for (k in 0..3) roofRow(70 - k, a - 1 + k, b + 1 - k, roof, k == 0)
        // the keep: square, broad, under a low pyramid; round towers towards the land, stepped gables towards the lake
        tower(82, 33, 11, 27, hx("#D0C4A6"), hx("#74483A"), 6); for (c in 35..41 step 3) { put(60, c, hx("#38403E")); put(61, c, hx("#38403E")) }
        for ((c, h) in listOf(21 to 14, 28 to 16, 57 to 15)) tower(86, c, 5, h, hx("#C6BA9C"), hx("#7E4A3A"), 6)
        for (c0 in listOf(46, 52)) for (cc in 2 * c0 - 1..2 * c0 + 10) { val u = abs(cc - 2 * c0 - 4.5); val t = 130 + (u / 1.5).toInt() * 3; for (rr in t..146) dot(rr, cc, Px.mul(hx("#D8CCB0"), if (rr == t) 1.06 else .97), .2); if (u < 1 ) { dot(140, cc, hx("#38403E")); dot(141, cc, hx("#38403E")) } }
        // the covered wooden bridge to the shore
        for (c in 11..20) { put(80, c, if (winter) snowRoof else hx("#8A5240")); put(81, c, hx("#5A3E2A")); put(82, c, hx("#6A4A32")); if (c % 3 == 0) for (r in 83..85) put(r, c, hx("#8A8272")) }
        lamp(84, 30, amber, .9, 6.0); lamp(84, 48, amber, .9, 6.0)
        flag(43, 38, "#C8322A", "#F4F1E6")
        steamer(104, 130_000); sail(122, 140_000, "#E8B83A"); move(Mover(arrayOf("...wo", "wwww."), P('w' to "#FBFAF4", 'o' to "#F08A2C"), 95, 0, cols, 230_000, floats = true, night = false)); birds(50)
        for (c in 0..12) for (i in 0..(5 - c / 3)) put(rows - 1 - i, c, if (winter) snowC else if (i > 3 && month in 4..10) hx(listOf("#D84A6A", "#F2C84A", "#E87A3A")[c % 3]) else hx("#5E8448"))
    }
}

/** The great cirque of limestone in the Jura, an ibex on its rim, woods deep inside. */
class CreuxDuVan(g: Grid) : Kit(g) {
    override fun scene() {
        dry()
        for ((i, o) in listOf(Outline(0, 60, 20, 57, 45, 60, 70, 56), Outline(0, 64, 25, 62, 50, 63, 70, 61), Outline(0, 68, 30, 66, 70, 67)).withIndex()) range(o, hx(listOf("#8CA2A8", "#76908E", "#648070")[i]), .62 - i * .16, 730 + i * 4, 100, false)
        // the rim runs round in a horseshoe: high at both sides, low at the back
        val rim = Outline(0, 66, 8, 69, 16, 73, 26, 76, 38, 77, 48, 75, 56, 71, 63, 67, 70, 63); val foot = Outline(0, 118, 8, 112, 18, 102, 30, 95, 40, 95, 50, 100, 60, 110, 70, 119)
        for (c in 0 until cols) for (r in rim.at(c).roundToInt() until rows) {
            val f = foot.at(c); val top = rim.at(c); val y = (r - top) / (f - top)
            if (y < 1) { val band = Noise.soft(c / 9.0, r / 1.5 + abs(c - 35) * .05, 742); val crack = Noise.soft(c / 1.3, r / 12.0, 743)
                put(r, c, if (y < .07) (if (winter) snowC else grass) else Px.mul(if (band > .66) hx("#8E8878") else if (band < .3) (if (white) snowC else hx("#D8D0BA")) else hx("#BEB6A2"), (if (crack > .68) .74 else 1.0) * (.94 + .1 * hs(r, c, 744))), if (c < 34) .9 else -.9)
            } else { val q = Noise.clouds(c / 4.0, r / 4.0, 745); put(r, c, if (winter && q < .55) snowC else if (y < 1.12) hx("#A89E88") else Px.mul(hx("#5A7446"), .8 + .4 * q), 0.0) }
        }
        wood(Outline(0, 121, 10, 114, 20, 105, 30, 99, 40, 99, 50, 104, 60, 113, 70, 122), 0, cols, rows + 4, 747, .1, .52, 4)
        // grass on the near edge with the wall of stones and the ibex
        land(Outline(0, 118, 6, 121, 12, 126, 18, 133, 22, 146), 0, 21, rows, grass, Px.mul(grass, .85), 749); for (c in 0..12) put((122 + c * .6).roundToInt(), c, Px.mul(hx("#B8B0A0"), .8 + .3 * hs(c, 1, 750)))
        art(119, 4, arrayOf(".....h..", "....h...", "....hbb.", ".bbbbb..", "bbbbbb..", ".b..b...", ".b..b..."), P('h' to "#4A3A2C", 'b' to "#8A6A4A"))
        move(Mover(arrayOf("....h.", "...hbb", ".bbbb.", ".b..b."), P('h' to "#4A3A2C", 'b' to "#8A6A4A"), 76, 22, 52, 90_000, other = arrayOf("....h.", "...hbb", ".bbbb.", "..bb.."), night = false))
        move(Mover(arrayOf("b.......b", ".bbb.bbb.", "...bbb...", "....b...."), P('b' to "#3A342E"), 52, 0, cols, 40_000, pause = 30_000, night = false, dry = true, bob = 3.0)); birds(84, true)
        for (c in listOf(24, 27, 44)) fx("people", (rim.at(c)).roundToInt(), rim.at(c).roundToInt(), c, c + 5, 2)
    }
}

/** The longest glacier of the Alps: a broad river of ice with dark lines, curving down between the peaks. */
class Aletsch(g: Grid) : Kit(g) {
    override fun scene() {
        dry(); val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        range(Outline(0, 62, 14, 58, 22, 52, 27, 55, 33, 48, 38, 52, 44, 47, 50, 54, 58, 52, 70, 58), hx("#7E9096"), .5 + .2 * air, 760, 120)
        peak(Outline(-1, 44, 4, 41, 8, 46, 14, 54, 20, 64, 26, 72, 32, 80), 4.0, 41.0, .3, (.22 + .3 * air).toFloat(), 764, 122, min(snowLine, .52), .03)
        peak(Outline(38, 80, 44, 70, 50, 60, 55, 52, 60, 45, 63, 43, 67, 48, 70, 50), 63.0, 43.0, -.3, (.20 + .3 * air).toFloat(), 768, 122, min(snowLine, .48), .03)
        // its middle line and half width grow towards the front
        fun mid(r: Double) = 34 + 15 * sin((r - 74) / 34.0) - (r - 74).pow(1.5) * .072
        fun half(r: Double) = 3.2 + (r - 74).pow(1.16) * .20
        hz = .05f; val scree = hx("#94897C"); val dusk = hx("#6E665E")
        for (rr in 148 until hr) for (cc in 0 until hc) {
            val r = rr / 2.0; val c = cc / 2.0; val u = (c - mid(r)) / half(r); val a = abs(u)
            if (a < 1) {
                // two dark bands of rubble follow the bend, cracks lie across it
                val lane = listOf(-.18, .36).minOf { abs(u - it - .03 * Noise.soft(r / 4.0, it * 9, 770)) }; val crack = Noise.soft(u * 9, r / .8 + u * u * 6, 771); val fold = Noise.soft(u * 22, r / 9.0, 772)
                dot(rr, cc, if (lane < .035) Px.mul(hx("#6E6862"), .9 + .2 * fh(rr, cc, 779)) else if (lane < .07) hx("#A6A6A2") else if (crack > .76 && !white) hx("#9EBECC") else Px.mul(Px.mix(hx("#E6EEF0"), hx("#C4D2D8"), fold), .97 + .05 * fh(rr, cc, 780)), u * .5 + (fold - .5))
            } else { val out = (a - 1) * half(r); val q = .6 * Noise.soft((c + (if (u < 0) r else -r) * .5) / 2.4, r / 5.0, 774) + .4 * Noise.soft(c / 1.0, r / 1.2, 775); val wall = (r - 74) * 1.2
                if (out < 2 + (r - 74) * .05) dot(rr, cc, if (white && q < .60) snowC else Px.mul(hx("#7E766C"), .8 + .4 * q))
                else if (out < wall || r > 104) dot(rr, cc, if (white && q < .64 || winter && q < .46) snowC else if (!winter && out > wall * .9 && q > .52) Px.mix(grass, scree, .45) else Px.mul(Px.mix(dusk, scree, Scene.smooth(.3, .66, q)), .94 + .1 * fh(rr, cc, 776)), (if (u < 0) .3 else -.3) + (q - .5) * 1.6) }
        }
        hz = 0f; pine(130, 58, 69, 4, 6, 777); pine(124, 0, 8, 4, 6, 778)
        // climbers on a rope
        for (i in 0..3) move(Mover(arrayOf("k", "j", "l"), P('k' to "#3A2A22", 'j' to listOf("#E0483A", "#F2B23A", "#2F8AC8", "#E0483A")[i], 'l' to "#30343A"), 112, 22, 50, 160_000, i * 6_000L, night = false, climb = 3))
        move(Mover(PLANE, P('w' to "#F6F6F0", 'b' to "#D8342A", 'g' to "#C8CCCC"), 44, 0, cols, 34_000, pause = 60_000, night = false, dry = true)); birds(56, true)
    }
}

/** The largest waterfall of Europe: white water round the rock with its flag, the castle above. */
class Rheinfall(g: Grid) : Kit(g) {
    override val waterTint get() = "#4E9A92"
    override val chop get() = 0.75
    override fun scene() {
        range(Outline(0, 62, 20, 59, 44, 62, 70, 58), hx("#70887C"), .45, 780, snow = false)
        hz = .08f; land(Outline(0, 60, 10, 62, 18, 65, 46, 65, 54, 58, 62, 54, 70, 52), 0, cols, 68, leaf, grass, 782); for (i in 0..15) tree(65 - (hs(i, 1, 783) * 2).toInt(), i * 3, 2)
        // the bridge of the railway above the fall
        arches(62, 0, 44, 6, { 66 }, hx("#B8AC94")); hz = 0f
        // the fall: three steps of white water between rocks
        for (cc in 0..109) for (rr in 134..185) { val c = cc / 2.0; val r = rr / 2.0; val step = Noise.soft(c / 4.0, 1.0, 785) * 4; val near = min(abs(r - (73 + step)), abs(r - (82 + step * .7)))
            val thread = .6 * Noise.soft(c / .8, r / 6.0 + step, 786) + .4 * Noise.soft(c / .45, r / 2.5, 787); val v = Px.mix(hx("#7EB0AC"), hx("#F6FBFA"), Scene.smooth(.22, .62, thread + (if (near < 1.4) -.24 + near * .15 else .06)))
            dot(rr, cc, if (near in 1.4..3.0 && thread > .4) hx("#FFFFFF") else v, (thread - .5) * .8) }
        for (rr in 184 until min(hr, 236)) for (cc in 0..126) { val k = (rr - 184) / 52.0; if (Noise.clouds(cc / 9.0, rr / 4.0, 788) > .44 + .34 * k + (if (cc > 100) .1 else 0.0)) dot(rr, cc, Px.mul(hx("#EAF4F2"), .9 + .1 * fh(rr, cc, 789))) }
        fun rock(c0: Int, w: Int, t: Int, b: Int, k: Int) { for (r in t..b) { val hw = w * (.55 + .45 * (r - t) / (b - t).toDouble()) + Noise.soft(r / 1.5, k * 1.0, 787) * 1.6; for (c in (c0 - hw).roundToInt()..(c0 + hw).roundToInt()) put(r, c, if (r < t + 3) (if (winter) snowC else leaf) else Px.mul(hx("#7E7262"), .8 + .34 * hs(r, c, 788)), if (c > c0) .8 else -.6) } }
        rock(24, 4, 60, 91, 1); rock(38, 3, 66, 91, 2); flag(53, 24, "#D8322A", "#F4F1E6", 7); for (r in 72..90 step 2) put(r, 26, hx("#B8AE9A"))
        // the cliff with Laufen castle
        for (c in 50 until cols) for (r in Outline(50, 70, 53, 62, 57, 58, 70, 56).at(c).roundToInt()..96) { val q = Noise.clouds(c / 3.0, r / 4.0, 789); put(r, c, if (q > .55) (if (white) snowC else leaf) else Px.mul(hx("#8A7E6A"), .8 + .3 * q), .5) }
        fill(48, 57, 55, 67, hx("#E6DCC6")); for (c in 57..65 step 3) { window(50, c); window(54, c) }; for (k in 0..3) roofRow(47 - k, 54 + k, 68 - k, hx("#8E4E3A"), k == 0); tower(58, 53, 4, 14, hx("#D8CEB6"), hx("#7E4A3A"), 6)
        for (r in 88..91) for (c in 46..56) put(r, c, hx("#A89C88")); fx("people", 88, 90, 47, 56, 6); fx("people", 70, 71, 22, 27, 3)
        if (lampsOn > .1) for ((r, c, v) in listOf(Triple(80, 12, "#9AD8FF"), Triple(80, 32, "#FFD8A0"), Triple(80, 45, "#9AD8FF"))) lamps += Lamp(r.toDouble(), c.toDouble(), .9 * lampsOn, hx(v), 13.0)
        fx("fall", 1, 68, 91, 18); fx("fall", 30, 68, 91, 5); fx("fall", 43, 68, 91, 8); fx("steam", 92, 14, 14, 0, 0, a = hx("#F4F8F6")); fx("steam", 92, 44, 12, 0, 0, a = hx("#F4F8F6"))
        move(Mover(arrayOf("..yyyyyy..", ".powowowp.", "rrrrrrrrrr", ".rrrrrrrr."), P('y' to "#F2C83A", 'p' to "#E8E4D8", 'o' to "#3A5A7A", 'w' to "#D8A078", 'r' to "#2F6AA8"), 122, 0, cols, 70_000, floats = true, night = false)); fx("glint", 94, 112, 0, 69, 22); birds(44)
    }
}
