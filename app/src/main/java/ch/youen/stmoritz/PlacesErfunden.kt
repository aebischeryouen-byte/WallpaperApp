package ch.youen.stmoritz

import kotlin.math.*

/** A base on the moon, the earth over the horizon. Its day and night follow the phone's. */
class Mondbasis(g: Grid) : Kit(g) {
    override fun sky() {
        g.airless = true; dry(); g.cloudA = cloudA
        stars(shore, .03) { hx("#05070C") }
        // the earth, lit from the left
        val r0 = 23.0; for (rr in 50..106) for (cc in 72..128) { val y = (rr - 78) / r0; val x = (cc - 100) / r0; val d = hypot(x, y); if (d > 1.14) continue
            if (d > 1) { val i = rr * hc + cc; dot(rr, cc, Px.mix(hi.col[i], hx("#5AA0E8"), (1.14 - d) * 4.2 * (.45 - x * .5).coerceIn(.05, 1.0)), 0.0, OWN); continue }
            val z = sqrt(1 - d * d); val lon = atan2(x, z) * 3.2 + inp.cloudShift / 14; val sea = Noise.clouds(lon * .9 + 9, y * 2.4, 1060); val cl = Noise.clouds(lon * 1.5 + 30 + y * 1.4, y * 5.0, 1061); val shore0 = Scene.smooth(.50, .535, sea)
            var v = Px.mix(hx("#1F5CB4"), if (abs(y) < .3) hx("#4E8A4A") else hx("#A08C5A"), shore0); if (abs(y) > .84) v = hx("#EEF4F6"); v = Px.mix(v, hx("#F8FBFC"), Scene.smooth(.50, .66, cl) * .92)
            dot(rr, cc, Px.mul(v, (z * .5 - x * .80 - y * .22 + .18).coerceIn(.05, 1.08)), 0.0, OWN) }
    }
    override fun scene() {
        fun ground(o: Outline, v: Int, k: Int, to: Int = rows - 1) { for (c in 0 until cols) for (r in o.at(c).roundToInt()..to) { val q = Noise.clouds(c / 6.0, r / 3.0, k); put(r, c, Px.mul(v, .82 + .3 * q + .06 * hs(r, c, k + 1)), 0.0) } }
        ground(Outline(0, 72, 10, 66, 18, 70, 28, 74, 44, 72, 54, 65, 62, 68, 70, 70), hx("#8A8C94"), 1064); ground(Outline(0, 80, 16, 78, 40, 81, 58, 79, 70, 80), hx("#B4B6BC"), 1066)
        fun crater(r0: Int, c0: Int, w: Int) { val h = max(2.0, w * .70); for (rr in (2 * r0 - h * 1.5).toInt()..(2 * r0 + h * 1.5).toInt()) for (cc in 2 * c0 - 3 * w..2 * c0 + 3 * w) { val x = (cc - 2 * c0) / (2.0 * w); val y = (rr - 2 * r0) / h; val d = hypot(x, y) + .10 * (Noise.soft(cc / 3.0, rr / 2.0, 1068) - .5); val face = (x * .7 + y * .7)
            if (d < 1.0) dot(rr, cc, Px.mul(hx("#8A8C94"), (.62 + .42 * face * d + .10 * d).coerceIn(.34, 1.1))) else if (d < 1.28) dot(rr, cc, Px.mul(hx("#C8CAD0"), (1.02 - .22 * face) * (1 - (d - 1) * .4))) } }
        for ((r, c, w) in listOf(Triple(92, 10, 5), Triple(97, 58, 6), Triple(112, 24, 8), Triple(122, 60, 7), Triple(134, 10, 9), Triple(104, 42, 3), Triple(130, 42, 5))) crater(r, c, w)
        // domes, tubes between them, a greenhouse, dish, landing craft
        val sh = hx("#E4E6E8"); for (c in 12..44) { put(87, c, hx("#C8CCD0")); put(86, c, hx("#E8EAEC")) }
        dome(88, 14, 7, sh); dome(88, 40, 6, sh); for (k in 0..8) { val w = sqrt(81.0 - k * k).toInt(); for (x in -w..w) put(88 - k, 27 + x, if (x % 4 == 0 || k % 4 == 0) hx("#C8D4D8") else if (k < 4) hx("#4E9A54") else hx("#8AC4C0"), 0.0) }
        for ((r, c) in listOf(84 to 11, 84 to 14, 84 to 17, 81 to 13, 84 to 38, 84 to 41, 81 to 40)) window(r, c); if (lampsOn > .1) for (c in 20..34 step 3) lamp(85, c, hx("#FF9AE8"), .7 * lampsOn, 5.0)
        for (k in 0..3) for (x in -k..k) put(77 + k - 3, 5 + x + (3 - k), hx("#D8DCDE")); for (r in 78..86) put(r, 6, hx("#9AA0A4")); lamp(66, 40, RED, .5, 3.0); for (r in 67..81) put(r, 40, hx("#9AA0A4"))
        art(90, 53, arrayOf("....s....", "...sss...", "..sosos..", "..sssss..", ".ggggggg.", ".gGgGgGg.", ".l.ggg.l.", "l...k...l", "l.......l", "f.......f"), P('s' to "#E8EAEC", 'g' to "#D8A040", 'G' to "#A87420", 'l' to "#B8BCC0", 'k' to "#4A4C50", 'f' to "#8A8E94"))
        flag(94, 26, "#D8322A", "#F4F1E6", 7); for ((i, c) in listOf(36, 40, 44).withIndex()) for (x in 0..2) for (k in 0..1) put(94 + i - k, c + x, if (k == 0) hx("#2F4A8A") else hx("#4A6AB4"))
        for (r in 100 until rows) { val m = 36 + 10 * sin(r / 14.0); for (d in listOf(-2, 2)) put(r, (m + d).roundToInt(), hx("#8E9098")) }
        move(Mover(arrayOf("..a......", "..awww...", ".wwbbww..", "ggggggggH", ".k.k..k.."), P('a' to "#C8CCD0", 'w' to "#F0F2F4", 'b' to "#6AB4D8", 'g' to "#D8A040", 'k' to "#4A4C50", 'H' to "#FFF6D8"), 108, 0, cols, 60_000, pause = 9_000, lights = "H")); move(Mover(arrayOf(".www.", ".wbb.", "wwwww", "wwwwb", ".w.w.", ".w.w."), P('w' to "#F4F6F8", 'b' to "#E8A83A"), 118, 6, 64, 70_000, bob = 1.8)); move(Mover(arrayOf("..s", "sss", "f.f"), P('s' to "#E8EAEC", 'f' to "#FFB04A"), 30, 0, cols, 34_000, 0, 50_000, lights = "f", climb = 24, oneWay = true))
        fx("blink", 88, 22, 88, 33, 90, 48, 90, 64, a = hx("#7AFF9A"), b = hx("#FFC04A"))
    }
}

/** A colony on Mars under a butterscotch sky with a blue sunset, greenhouses, rockets that wait. Bad weather at home is a dust storm here. */
class Marskolonie(g: Grid) : Kit(g) {
    private val dust = (cover * .5 + (if (storm) .4 else 0.0) + ((inp.wx?.wind ?: 0.0) / 120)).coerceIn(0.0, .8)
    override fun sky() {
        g.airless = true; dry(); g.cloudA = cloudA
        val t = key(alt, 18.0 to "#A8704A", 6.0 to "#9A6A50", 0.0 to "#5E4A50", -6.0 to "#1E1A24", -12.0 to "#0A080E"); val l = key(alt, 18.0 to "#E8B888", 6.0 to "#E0B090", 1.0 to "#A8B0C0", -2.0 to "#6A90B8", -7.0 to "#2A3044", -12.0 to "#140F16")
        for (r in 0 until shore) { val band = floor((r / 80.0).coerceIn(0.0, .999).pow(1.3) * 9) / 8; for (c in 0 until cols) skyDot(r, c, Px.mix(t, l, band)) }
        for ((r, c, n) in listOf(Triple(20, 50, 1), Triple(33, 14, 0))) for (y in 0..n) for (x in 0..n + 1) own(r + y, c + x, Px.mix(hx("#D8CCC0"), l, .3 * g.dayness))
    }
    override fun scene() {
        val a = hx("#B8583A"); val b = hx("#9A4630"); val base = (.12 + dust * .6).toFloat()
        hz = min(.9f, base + .3f); val olymp = Outline(0, 70, 8, 64, 16, 58, 24, 53, 32, 51, 42, 52, 50, 57, 60, 64, 70, 68); for (cc in 0 until hc) for (rr in (olymp.at(cc / 2.0) * 2 + Noise.soft(cc / 5.0, 1.0, 1079) * 2).roundToInt() until 180) { val q = Noise.soft((cc - 72) / (1 + (rr - 100) * .02) / 5.0, rr / 16.0, 1080); dot(rr, cc, Px.mul(a, .74 + .3 * q), ((cc - 72) / 30.0).coerceIn(-.7, .7) + (q - .5) * 1.2) }
        hz = min(.8f, base + .1f); for (c in 0 until cols) { val o = if (c in 46..64) 66.0 + 2 * hs(c, 1, 1081) else 77.0; for (r in o.roundToInt() until 92) put(r, c, Px.mul(if ((r / 3) % 2 == 0) a else b, .9 + .16 * hs(r, c, 1082)), if (c > 58) .8 else -.4) }
        hz = base * .4f; land(Outline(0, 82, 24, 80, 46, 82, 70, 80), 0, cols, rows, a, hx("#C8704A"), 1084, .5, flat = 2.0)
        for (j in 0..44) { val r = 90 + (hs(j, 1, 1086) * 52).toInt(); val c = (hs(j, 2, 1086) * 70).toInt(); val w = 1 + (r - 90) / 22; for (k in 0..w) for (x in -w + k..w - k) put(r - k, c + x, Px.mul(hx("#7A3A2A"), .9 + .3 * k / (w + 1)), if (x > 0) .8 else -.5) }
        hz = 0f
        // two tall ships of steel
        for ((c, s) in listOf(52 to 32, 61 to 28)) { for (r in 88 - s..88) for (x in 0..4) put(r, c + x, Px.mul(hx("#D4D8DA"), if (x == 4) .7 else if (x == 1) 1.1 else .95), if (x > 2) .9 else -.6); for (k in 1..5) for (x in -(5 - k) / 2..(5 - k) / 2) put(88 - s - k, c + 2 + x, hx("#C8CCCE")); for ((r, x) in listOf(88 to -1, 87 to -1, 86 to -1, 88 to 5, 87 to 5, 86 to 5, 92 - s to -1, 93 - s to -1, 92 - s to 5, 93 - s to 5)) put(r, c + x, hx("#5A5E62")); window(98 - s, c + 2); window(100 - s, c + 1); window(100 - s, c + 3); lamp(82 - s, c + 2, RED, .5, 3.0) }
        // domes with green, tunnels, solar field
        for ((c, q, r0) in listOf(Triple(12, 9, 92), Triple(31, 8, 91), Triple(22, 5, 97))) for (k in 0..q) { val w = sqrt(((q + .4) * (q + .4) - k * k)).toInt(); for (x in -w..w) { val rib = x % 4 == 0 || k == 0 || k == q; put(r0 - k, c + x, if (rib) hx("#E4DCD0") else if (k < q / 2) Px.mul(hx("#4E9A4E"), .8 + .4 * hs(k, x + c, 1088)) else hx("#A8C8BC"), x / (q + 1.0)) } }
        if (lampsOn > .1) for ((r, c) in listOf(89 to 7, 89 to 12, 89 to 17, 88 to 28, 88 to 34, 95 to 22)) lamp(r, c, hx("#FFD890"), .9, 7.0); for (i in 0..3) for (k in 0..3) for (x in 0..5) put(104 + i * 5 - k / 2, 50 + x + k + i, if (x % 2 == 0) hx("#2A4478") else hx("#3E62A8"))
        posts(94, 42, 47, h = 4); flag(80, 3, "#C8452E", "#F4F1E6", 8)
        move(Mover(arrayOf("...ww......", "..wbbww.a..", ".wwbbwwwa..", "ooooooooooH", "k.k.kk.k.k."), P('w' to "#F0ECE4", 'b' to "#6AB4D8", 'a' to "#8A8E94", 'o' to "#E8862E", 'k' to "#3A3634", 'H' to "#FFF6D8"), 114, 0, cols, 70_000, pause = 8_000, lights = "H"))
        move(Mover(arrayOf("rrr.rrr", "...w...", "..www..", "..l.l.."), P('r' to "#C8CCD0", 'w' to "#F0ECE4", 'l' to "#8A8E94"), 66, 0, 50, 40_000, pause = 20_000, night = false, bob = 2.0, other = arrayOf(".rrrrr.", "...w...", "..www..", "..l.l.."), beat = 90))
        fx("people", 100, 101, 8, 46, 3); fx("drift", 70, 138, 16 + (dust * 80).toInt(), 60 + (dust * 200).toInt(), 2, a = hx("#E0986A"))
    }
}

/** A station in orbit, the earth passing below, its cities lit at night. */
class Raumstation(g: Grid) : Kit(g) {
    override fun sky() { g.airless = true; dry(); g.cloudA = cloudA; stars(rows, .028) { hx("#04060C") } }
    override fun scene() {
        // the earth: a great round with a thin blue air
        val r0 = 142; val c0 = 35; val rad = 60; val lit = .22 + .85 * g.dayness; val s = inp.cloudShift * .55
        for (r in 76 until rows) for (c in 0 until cols) { val d = hypot((r - r0).toDouble(), (c - c0) * .82); if (d > rad + 5) continue
            if (d > rad) { own(r, c, Px.mix(g.get(r, c), Px.mix(hx("#2A5AB8"), hx("#8AC8F0"), g.dayness), (1 - (d - rad) / 5).pow(1.6) * (.4 + .5 * g.dayness))); continue }
            val q = Noise.clouds((c + s) / 15.0, r / 9.0, 1090); val dry = Noise.soft((c + s) / 12.0, r / 7.0, 1091); val coast = q > .50; var v = if (coast) Px.mix(hx("#4E8A4A"), hx("#C2A468"), Scene.smooth(.4, .7, dry)) else if (q > .47) hx("#3E9AB0") else hx("#1F5CA8")
            v = Px.mul(v, lit * (.80 + .3 * (rad - d) / rad)); if (d > rad - 4) v = Px.mix(v, hx("#8AC8F0"), .5 * g.dayness * (1 - (rad - d) / 4)); own(r, c, v)
            if (coast && g.dayness < .5 && hs(floor(c + s).toInt(), r, 1092) > .86) own(r, c, Px.mix(v, hx("#FFC870"), 1 - g.dayness)) }
        fx("earth", r0, c0, rad)
        // the truss with four pairs of wings
        val me = hx("#C8CED4"); fun steel(r: Int, c: Int, v: Int) = own(r, c, Px.mul(v, .55 + .5 * g.dayness))
        for (c in 0 until cols) { steel(56, c, me); steel(57, c, if (c % 2 == 0) me else Px.mul(me, .6)) }
        for (c in listOf(2, 10, 53, 61)) for (dir in listOf(-1, 1)) for (k in 2..19) for (x in 0..5) { val r = if (dir < 0) 56 - k else 57 + k; if (r > 77 + 3) continue; steel(r, c + x, if (x == 2 || x == 3 && k % 2 == 0) hx("#8A7A50") else if (k % 3 == 0) hx("#D8A048") else if ((x + k) % 2 == 0) hx("#C07A2E") else hx("#A8641E")) }
        // modules
        fun can(r1: Int, r2: Int, a: Int, b: Int) { for (r in r1..r2) for (c in a..b) { val y = (r - r1) / max(1, r2 - r1).toDouble(); steel(r, c, Px.mul(if (c % 6 == 0) hx("#A8AEB4") else hx("#E8ECEE"), 1.05 - .45 * y)) } }
        can(59, 64, 21, 48); can(65, 73, 32, 37); can(49, 54, 31, 38); can(60, 63, 17, 20); can(60, 63, 49, 51); for ((r, c) in listOf(61 to 25, 61 to 29, 61 to 40, 61 to 44, 69 to 34, 51 to 34)) { own(r, c, hx("#FFE2A0")); own(r, c + 1, hx("#FFD078")) }
        for (k in 0..3) for (x in -k..k) steel(74 + k, 34 + x + (if (x > 0) 1 else 0), if (k == 3) hx("#6A7076") else hx("#8AC0D8")); for (k in 0..7) steel(48 - k, 34, me); for (x in -2..2) steel(41, 34 + x, me)
        for (k in 0..9) steel(58 - k, 24 - k / 2, hx("#E8ECEE")); for (k in 0..6) steel(49 + k / 3, 19 - k, hx("#E8ECEE"))
        fx("blink", 40, 34, 55, 1, 55, 68, a = hx("#FF4A3C"), b = hx("#7AFF9A"))
        move(Mover(arrayOf("...ww....", "kk.wwwwn.", "kkwwwwwnn", "kk.wwwwn.", "...ww...."), P('w' to "#F0F2F4", 'n' to "#8A8E94", 'k' to "#2F4A8A"), 34, 0, cols, 90_000, pause = 30_000, bob = 1.0, own = true, oneWay = true, climb = 8)); move(Mover(arrayOf(".ww.", "wwbb", "wwww", ".wrw", ".w.w"), P('w' to "#F4F6F8", 'b' to "#E8A83A", 'r' to "#D8322A"), 88, 14, 56, 100_000, bob = 3.0, own = true))
    }
}

/** The future as they drew it in the seventies: round towers, a monorail, flying cars, orange and olive. */
class RetroStadt(g: Grid) : Kit(g) {
    override val waterTint get() = "#3E7E78"
    override val chop get() = 0.05
    override fun scene() {
        val cream = hx("#F0E2C0"); val or = hx("#E07A2E"); val ol = hx("#8A9A4A"); val br = hx("#8A4A2A"); val te = hx("#4E9A8A")
        // a huge ringed sun behind the city
        hz = .30f; for (r in 34..81) for (c in 10..60) { val d = hypot(r - 60.0, c - 35.0); if (d < 24 && d.toInt() % 6 < 4) put(r, c, listOf(hx("#F2B23A"), hx("#E88A34"), hx("#D8602E"), hx("#B8442A"))[(d / 6).toInt().coerceAtMost(3)]) }
        hz = .36f; for (k in 0..14) { val c = k * 5; val h = 10 + (hs(k, 1, 1100) * 18).toInt(); for (r in 82 - h..81) for (x in 0..3) put(r, c + x, if ((r + x) % 3 == 0) hx("#C8B890") else hx("#A89A78")); dome(81 - h, c + 1, 1, hx("#C8B890")) }; hz = .04f
        // towers with discs
        fun saucer(c: Int, base: Int, h: Int, w: Int, v: Int, n: Int) { for (r in base - h..base) for (x in -1..1) put(r, c + x, if (x == 1) Px.mul(cream, .78) else cream, if (x > 0) .8 else -.4); for (i in 0 until n) { val r = base - h + i * 7; for (x in -w + i..w - i) { put(r, c + x, v, x / (w + 1.0)); put(r + 1, c + x, Px.mul(v, .8), x / (w + 1.0)); if (abs(x) < w - i - 1) { put(r - 1, c + x, cream); put(r + 2, c + x, Px.mul(v, .6)) } }; for (x in -w + i + 1..w - i - 1 step 2) window(r, c + x) }; for (k in 0..3) for (x in -(3 - k)..3 - k) put(base - h - 2 - k, c + x, te); for (k in 0..6) put(base - h - 6 - k, c, hx("#D8D0BC")); lamp(base - h - 13, c, RED, .6, 3.0) }
        saucer(12, 84, 34, 8, or, 3); saucer(56, 84, 40, 8, ol, 3); saucer(35, 84, 26, 9, br, 2)
        // round houses in steps
        for ((c, w, v) in listOf(Triple(23, 6, ol), Triple(46, 6, or), Triple(3, 5, te), Triple(66, 5, br))) for (k in 0..3) { for (x in -w + k..w - k) for (y in 0..2) put(84 - k * 3 - y, c + x, if (y == 2) v else cream, x / (w + 1.0)); for (x in -w + k + 1..w - k - 1 step 2) window(84 - k * 3 - 1, c + x) }
        hz = 0f
        // the monorail on its pylons, palms on the promenade
        stripe(92, 0, cols, cream); stripe(93, 0, cols, Px.mul(cream, .7)); for (c in 5..69 step 15) for (r in 94..101) for (x in 0..1) put(r, c + x + (if (r < 96) 0 else 0), Px.mul(cream, .8)); stripe(85, 0, cols, hx("#C8B48A")); stripe(86, 0, cols, hx("#A8946A")); for (c in 8..64 step 14) palm(85, c, 5)
        move(Mover(arrayOf("..oooooo.oooooooo.oooooo..", ".owwowwo.owwowwoo.owwowwo.", "ccccccccccccccccccccccccc.", "ooooooooooooooooooooooooH."), P('o' to "#E07A2E", 'w' to (if (g.night) "#FFE090" else "#3E4A44"), 'c' to "#F0E2C0", 'H' to "#FFF2C8"), 91, 0, cols, 9_000, pause = 8_000, lights = "wH"))
        for ((k, v) in listOf("#E07A2E", "#4E9A8A", "#D8B03A", "#B8442A").withIndex()) move(Mover(arrayOf("...ggg....", "Tvvvvvvvv.", ".vvvvvvvvH", "..f....f.."), P('g' to "#A8D0C8", 'v' to v, 'T' to "#FF5A3C", 'H' to "#FFF2C8", 'f' to "#8AE0FF"), 30 + k * 9, 0, cols, 14_000L + k * 5_000, k * 6_000L, 5_000L + k * 3_000, lights = "THf", bob = .8))
        move(Mover(arrayOf("....oooooooo....", "..oooooooooooo..", "occccccccccccccf", "..oooooooooooo.f", "......gwgwg....."), P('o' to "#D8602E", 'c' to "#F0E2C0", 'f' to "#8A4A2A", 'g' to "#6A5A44", 'w' to "#FFE090"), 28, 0, cols, 110_000, pause = 30_000, lights = "w"))
        move(Mover(arrayOf("....cc......", "..owwwwoo...", "oooooooooooo", ".cccccccccc."), P('o' to "#E07A2E", 'c' to "#F0E2C0", 'w' to "#4E9A8A"), 116, 0, cols, 60_000, floats = true)); fx("people", 85, 85, 0, 69, 8)
    }
}

/** Inside a watch: wheels that turn, the balance swinging, and hands that show the real time. */
class Uhrwerk(g: Grid) : Kit(g) {
    override fun sky() {
        g.airless = true; dry(); g.cloudA = cloudA; val lit = .50 + .55 * g.dayness
        // the plate, brushed in broad waves, darker towards the edges
        for (r in 0 until rows) for (c in 0 until cols) { val y = (r + c * .9) / 11.0; val w = y - floor(y); val v = Px.mix(hx("#2E4A40"), hx("#4A7060"), .5 + .5 * sin(w * PI) - .15 + .10 * hs(r, c, 1110)); own(r, c, Px.mul(v, lit * (1 - .35 * (hypot((r - 66) / 80.0, (c - 35) / 60.0)).pow(2)))) }
    }
    override fun scene() {
        val lit = .62 + .45 * g.dayness; val br = Px.mul(hx("#D9A441"), lit); val br2 = Px.mul(hx("#B8803A"), lit); val st = Px.mul(hx("#B8C0C4"), lit); val cu = Px.mul(hx("#C8704A"), lit)
        fun ruby(r: Int, c: Int) { own(r, c, hx("#E0305A")); for ((y, x) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) own(r + y, c + x, br) }
        fun screw(r: Int, c: Int) { for (y in -1..1) for (x in -1..1) own(r + y, c + x, if (y == 0) Px.mul(hx("#2A4A9A"), .6) else Px.mul(hx("#4A7AE0"), lit)) }
        for ((r, c) in listOf(38 to 6, 36 to 62, 88 to 4, 90 to 66, 128 to 6, 132 to 62)) screw(r, c)
        // the wheels behind the dial
        fx("gear", 98, 14, 13, 26, 60_000, 5, a = br); fx("gear", 112, 34, 9, 18, -41_500, 4, a = cu); fx("gear", 100, 53, 12, 24, 55_000, 6, a = br2); fx("gear", 128, 18, 8, 16, 37_000, 4, a = st); fx("gear", 22, 14, 8, 16, -37_000, 4, a = br2); fx("gear", 20, 52, 10, 20, 46_000, 5, a = st)
        fx("balance", 124, 52, 12, a = br); for ((r, c) in listOf(98 to 14, 112 to 34, 100 to 53, 128 to 18)) ruby(r, c)
        // the open ring of the dial, twelve marks, twelve on top
        for (rr in 72..186) for (cc in 12..130) { val d = hypot(rr - 128.5, cc - 70.5); if (d !in 43.5..55.0) continue; val rim = d > 53.4 || d < 45.1; val k = (atan2(cc - 70.5, 128.5 - rr) / (2 * PI) * 60 + 60) % 60; val n = k.roundToInt(); val near = abs(k - n) * 2 * PI / 60 * d; val big = n % 5 == 0
            dot(rr, cc, if (rim) Px.mul(br, 1.05 - .25 * (rr + cc - 199) / 110.0) else if (if (n % 15 == 0) near < 2.6 && d < 53 else if (big) near < 1.3 else near < .5 && d > 51) Px.mul(hx("#F6EFD8"), min(1.0, lit + .15)) else Px.mul(hx("#1E2C28"), .7 + .5 * g.dayness), 0.0, OWN) }
        fx("clock", 64, 35, 23)
    }
}

/** Domes of light on the sea floor, shoals, a submarine, a whale; by day the sun falls down in shafts. */
class Unterwasser(g: Grid) : Kit(g) {
    override fun sky() {
        g.airless = true; dry(); g.cloudA = cloudA; val d = g.dayness
        for (r in 0 until rows) { val y = (r / 120.0).coerceIn(0.0, 1.0); val v = Px.mix(Px.mix(hx("#0E3A54"), hx("#4EB4B8"), d), Px.mix(hx("#04101E"), hx("#12455E"), d), floor(y.pow(.8) * 10) / 10)
            for (c in 0 until cols) { val ray = Noise.soft((c + r * .35) / 6.0, inp.cloudShift / 40, 1120); own(r, c, Px.mix(v, hx("#C8F0E0"), if (ray > .55) (ray - .55) * 1.5 * d * (1 - y) else 0.0)) } }
    }
    override fun scene() {
        val d = g.dayness; val dim = .42 + .5 * d; fun o(r: Int, c: Int, v: Int, f: Double = 1.0) = own(r, c, Px.mix(Px.mul(v, dim * f), Px.mix(hx("#0A2436"), hx("#2A7A8A"), d), .22))
        for (c in 0 until cols) for (r in Outline(0, 76, 10, 70, 20, 78, 34, 82, 48, 78, 58, 68, 70, 72).at(c).roundToInt() until rows) own(r, c, Px.mul(Px.mix(hx("#0A2234"), hx("#1E5E70"), d), .9 + .2 * Noise.soft(c / 3.0, r / 3.0, 1122)))
        for (c in 0 until cols) for (r in Outline(0, 98, 20, 95, 40, 97, 70, 94).at(c).roundToInt() until rows) { val q = Noise.soft(c / 6.0, (r + sin(c / 4.0)) / 1.2, 1123); o(r, c, hx("#C2B088"), .74 + .4 * q) }
        // the city: domes of glass with houses inside, joined by tubes
        fun bubble(c0: Int, base: Int, q: Int, k: Int) { for (y in 0..q) { val w = sqrt((q + .4) * (q + .4) - y * y).toInt(); for (x in -w..w) { val edge = abs(x) >= w - (if (y > q - 2) 9 else 0) || y == q; own(base - y, c0 + x, if (edge) Px.mix(hx("#4E8A9A"), hx("#BCECEC"), .5 + .4 * d) else Px.mix(hx("#1A4458"), hx("#5EB0B4"), d)) } }
            var x = -q + 2; var i = 0; while (x < q - 2) { val h = (sqrt((q * q - (x + 1) * (x + 1)).toDouble()) * (.45 + .4 * hs(i, k, 1125))).toInt(); for (y in 1..h) for (j in 0..1) own(base - y, c0 + x + j, if (y % 2 == 0 && hs(y, x + j, k) > .3) listOf(hx("#FFD078"), hx("#FFE8B0"), hx("#8AF0E0"))[(hs(x, y, k + 1) * 2.9).toInt()] else Px.mul(hx("#6A8A94"), dim + .1)); x += 3; i++ }
            for (j in -q - 1..q + 1) { own(base, c0 + j, Px.mul(hx("#A8B4B4"), dim)); own(base + 1, c0 + j, Px.mul(hx("#6E7A7C"), dim)) } }
        for (c in 14..56) { own(97, c, Px.mix(hx("#4E8A9A"), hx("#A8DCDC"), d)); own(98, c, if (c % 4 == 0) hx("#FFD890") else Px.mul(hx("#8AA4A8"), dim)) }
        bubble(35, 97, 18, 1); bubble(12, 100, 11, 2); bubble(58, 99, 10, 3)
        for (r in 66..79) own(r, 35, Px.mul(hx("#A8B4B4"), dim)); fx("blink", 65, 35, 88, 12, 88, 58, a = hx("#FF6A5A"), b = hx("#8AF0E0"))
        // coral and weed in front, treasure
        for ((r, c, v) in listOf(Triple(118, 8, "#F07A6A"), Triple(124, 14, "#E8A03A"), Triple(114, 60, "#D85A9A"), Triple(130, 64, "#F07A6A"), Triple(134, 34, "#B87AD8"))) for (b in -2..2) for (k in 0..6 - abs(b)) o(r - k, c + b * (1 + k / 3), hx(v), .9 + .05 * k)
        for (c in listOf(2, 5, 20, 46, 50, 67)) fx("weed", 126 + c % 9, c, 12 + c % 6, a = Px.mul(hx("#4EA05A"), dim + .1)); art(136, 22, arrayOf(".yYy.", "bbbbb", "bybyb", "bbbbb"), mapOf('y' to hx("#F2C84A"), 'Y' to hx("#FFF0A0"), 'b' to hx("#7A4E2E")))
        fx("shoal", 50, 16, 26_000, a = hx("#F2C04A")); fx("shoal", 84, 12, 33_000, a = hx("#F0784A")); fx("shoal", 112, 14, 21_000, a = hx("#A8E0F0")); fx("bubbles", 108, 26, 60); fx("bubbles", 102, 50, 66); fx("bubbles", 126, 66, 70)
        move(Mover(arrayOf(".....yy.......", ".....yy..a....", "p.yyyyyyyyyy..", "pyyooyyooyyoyH", "p.yyyyyyyyyy..", "...yyyyyyyy..."), P('y' to "#F2B83A", 'a' to "#8A8E94", 'p' to "#C8CCD0", 'o' to "#BCECEC", 'H' to "#FFF6D8"), 62, 0, cols, 55_000, pause = 12_000, lights = "oH", bob = 1.5, own = true))
        move(Mover(arrayOf("bb...............", ".bb....bbbbbbbb..", "..bbbbbbbbbbbbbb.", ".bbbbbbbbbbbbbkbb", "bb..wwwwwwwwwwwww", ".......bbwwwwww..", "........bb......."), P('b' to "#4A6E8A", 'w' to "#A8C4D0", 'k' to "#101820"), 34, 0, cols, 95_000, 30_000, 70_000, own = true, bob = 2.0))
        move(Mover(arrayOf(".mmm.", "mmmmm", "m.m.m", ".m.m.", "m...m"), P('m' to "#E8A8E0"), 74, 0, cols, 160_000, own = true, bob = 5.0, other = arrayOf("..m..", "mmmmm", ".mmm.", ".m.m.", ".m.m.")))
    }
}

/** A lighthouse on its rock in a storm that never ends: swell, spray, the beam, a ship on its way home. */
class Leuchtturm(g: Grid) : Kit(g) {
    override val waterTint get() = "#2A4A4E"
    override val chop get() = 0.6
    override fun scene() {
        hz = .4f; for (c in 0 until cols) for (r in Outline(0, 77, 10, 75, 22, 79, 30, 82, 70, 82).at(c).roundToInt() until shore) put(r, c, hx("#4E5E60")); hz = 0f
        // the rock
        val o = Outline(26, 98, 30, 90, 34, 84, 38, 80, 58, 79, 62, 83, 66, 88, 70, 92); for (cc in 52 until hc) for (rr in (o.at(cc / 2.0) * 2 + 2.4 * Noise.soft(cc / 3.0, 1.0, 1139)).roundToInt()..212 + (7 * Noise.soft(cc / 9.0, 2.0, 1138)).roundToInt()) { val c = cc / 2.0; val r = rr / 2.0; val q = .6 * Noise.soft((c - r * .4) / 2.4, (r + c * .4) / 4.0, 1140) + .4 * Noise.soft(c / 1.0, r / 1.8, 1142); val wet = Scene.smooth(92.0, 102.0, r + 6 * (Noise.soft(c / 3.0, 1.0, 1143) - .5)); val turf = r < o.at(c) + 2.4 && Noise.soft(c / 3.0, 2.0, 1144) > .4; dot(rr, cc, Px.mix(if (turf) hx("#6E8450") else Px.mix(hx("#544E48"), hx("#968C7C"), Scene.smooth(.34, .64, q)), hx("#33383A"), wet * .78), (c - 48) / 26 + (.5 - q) * 1.6) }
        // the tower in red and white, the lantern, the keeper's house
        for (r in 38..79) { val w = 3 + (r - 38) / 14; for (x in -w..w) put(r, 48 + x, if ((r - 38) / 8 % 2 == 0) hx("#C8342A") else hx("#F2EEE2"), if (x > w / 3) .9 else if (x < -w / 2) -.7 else 0.0) }; for ((r, x) in listOf(46 to 0, 56 to -1, 66 to 1, 74 to 0)) window(r, 48 + x)
        for (x in -5..5) { put(37, 48 + x, hx("#2E3234")); if (x % 2 == 0) put(36, 48 + x, hx("#2E3234")) }; for (r in 32..36) for (x in -2..2) put(r, 48 + x, if (abs(x) == 2) hx("#2E3234") else hx("#FFF0B0"), 0.0, if (abs(x) == 2) LAND else LIGHT); for (k in 0..3) for (x in -(3 - k)..3 - k) put(31 - k, 48 + x, hx("#A82A22")); put(27, 48, hx("#2E3234")); lamps += Lamp(34.0, 48.0, 1.2, pale, 9.0); shine += doubleArrayOf(70.0, 48.0, 1.0, pale.toDouble())
        house(80, 55, 9, 5, hx("#EDE6D6"), hx("#7A4636")); house(81, 37, 5, 4, hx("#D8CEB8"), hx("#5E5650")); g.chimneys += intArrayOf(71, 60); for (x in 36..66 step 2) put(80, x, hx("#E8E0CC"))
        lamps += Lamp(77.0, 58.0, .8, amber, 6.0)
        // teeth of rock in the surf
        for ((r, c, w) in listOf(Triple(104, 16, 4), Triple(112, 22, 3), Triple(120, 60, 5))) for (k in 0..w) for (x in -(w - k)..(w - k) / 2 + 1) put(r - k, c + x, Px.mul(hx("#4A4A48"), .85 + .3 * hs(k, x, 1142)), if (x > 0) .8 else -.4)
        fx("beam", 34, 48, 46); fx("swell", shore + 3, rows - 4, 3); fx("splash", 100, 27, 40, 24, 5_200); fx("splash", 104, 50, 68, 14, 6_700); fx("splash", 104, 12, 20, 12, 4_300); fx("splash", 120, 55, 65, 12, 5_900)
        move(Mover(arrayOf(".....m.....", "..k..m.....", "..rwwwww...", "..wowowow..", "bbbbbbbbbbb", ".bbbbbbbbb."), P('m' to "#8A8E90", 'k' to "#2A2A2A", 'r' to "#C8342A", 'w' to "#E8E4D8", 'o' to "#FFDC90", 'b' to "#2A3E54"), 94, 0, cols, 110_000, 30_000, floats = true, bob = 2.0, lights = "o"))
    }
}

/** Islands that float over a sea of clouds, water falling from their edges, an airship between them. */
class Inseln(g: Grid) : Kit(g) {
    override fun scene() {
        dry()
        // the sea of clouds below everything
        for (r in 78 until rows) for (c in 0 until cols) { val y = (r - 78) / 64.0; val q = Noise.clouds((c + inp.cloudShift * .7) / (9.0 + 8 * y), r / (2.6 + 3 * y), 1150); val top = r < 82 + 3 * Noise.soft(c / 6.0, 1.0, 1151); if (r < 80 + 4 * Noise.soft((c + inp.cloudShift * .7) / 5.0, 3.0, 1152)) continue; hz = (.45 * (1 - y)).toFloat(); put(r, c, if (top || q > .56) hx("#F6F2EA") else if (q > .44) hx("#DCE0E2") else hx("#B4C0CC"), if (q > .5) -.3 else .5) }
        hz = 0f; val gr = if (month in 10..11) hx("#B89A48") else if (month in 4..9) hx("#7FB050") else hx("#9A9A5A")
        fun isle(c0: Int, r0: Int, w: Int, h: Int, k: Int, air: Float) { hz = air; for (x in -w..w) { val t = r0 - (1.6 * Noise.soft((c0 + x) / 4.0, k * 1.0, 1153) * (1 - (x / (w + 1.0)).pow(2))).roundToInt(); val b = r0 + (h * (1 - (abs(x) / (w + 1.0)).pow(1.5)) * (.7 + .5 * Noise.soft(x / 1.8, k * 1.0, 1154))).roundToInt(); for (r in t..max(b, r0 + 1)) { val q = Noise.soft((c0 + x) / 1.6, r / 4.0, 1155 + k); put(r, c0 + x, if (r <= t + 1) gr else if (r == t + 2) Px.mul(gr, .75) else Px.mul(if (q > .55) hx("#8E7256") else hx("#6E5844"), 1.05 - .3 * (r - r0) / h), x / (w + 1.0)) } } }
        isle(12, 54, 7, 9, 1, .36f); tree(52, 10, 1); tower(52, 14, 2, 5, hx("#D8CCB0"), hx("#8A4A3A"), 3); isle(60, 48, 6, 8, 2, .40f); tree(46, 59, 2); tree(46, 63, 1)
        isle(40, 72, 20, 24, 3, .04f); isle(10, 92, 9, 14, 4, 0f); isle(62, 104, 8, 13, 5, 0f); isle(26, 122, 12, 16, 6, 0f)
        // the big island: a castle, houses, a wood, a pond that runs over
        hz = 0f; tower(70, 38, 5, 18, hx("#E2D8C0"), hx("#4E7A9A"), 9, true); tower(70, 34, 3, 11, hx("#D8CCB0"), hx("#4E7A9A"), 6); tower(70, 44, 3, 13, hx("#D8CCB0"), hx("#4E7A9A"), 7); fill(62, 70, 36, 45, hx("#E2D8C0")); for (c in 37..44 step 3) window(66, c)
        house(70, 49, 5, 4, hx("#EADFC8"), hx("#A8523A")); house(70, 25, 5, 4, hx("#EADFC8"), hx("#8A5A3A")); for ((c, q) in listOf(22 to 2, 31 to 1, 56 to 2, 58 to 1)) tree(70, c, q); for (c in 47..48) for (r in 71..112) put(r, c, if (hs(r, c, 1160) > .4) hx("#E6F2F0") else hx("#A8CCD4")); fx("fall", 47, 71, 112, 2)
        house(90, 6, 5, 5, hx("#D8A888"), hx("#5E6A6C")); tree(90, 14, 2); for ((r, c) in listOf(102 to 58, 101 to 65)) tree(r, c, 2); for (r in 94..118) put(r, 5, if (r % 3 == 0) hx("#A8CCD4") else hx("#E6F2F0")); fx("fall", 5, 94, 120, 1)
        // a windmill on the front island, a bridge of ropes
        tower(119, 24, 4, 9, hx("#EADFC8"), hx("#8A4A34"), 3); for (k in 1..6) for ((y, x) in listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)) put(110 + y * k, 25 + x * k, hx("#C8BCA0")); tree(119, 32, 2); tree(119, 18, 1); for (x in 19..22) put(118, x, hx("#D8B83A"))
        for (c in 18..24) put((89 - 1.2 * (c - 18) * 2.2 + 2.5 * sin((c - 18) / 6.0 * PI)).roundToInt(), c, hx("#8A6A48"))
        lamp(88, 12, amber, .8, 4.0); lamp(68, 52, amber, .8, 4.0); lamp(117, 29, amber, .8, 4.0)
        move(Mover(arrayOf("....rrrrrrrr....", "..rrrrrrrrrrrr..", ".cccccccccccccff", "..rrrrrrrrrrrr.f", "....rrrrrrrr....", ".....s....s.....", ".....kwkwkk....."), P('r' to "#C8452E", 'c' to "#F2E2BC", 'f' to "#8A3A2A", 's' to "#8A7A60", 'k' to "#6A4428", 'w' to "#FFDC90"), 92, 0, cols, 90_000, pause = 10_000, bob = 2.0, lights = "w"))
        move(Mover(arrayOf("..aba..", ".aabaa.", "babbbab", "babbbab", ".aabaa.", "..aba..", "..s.s..", "...k..."), P('a' to "#4E8AB4", 'b' to "#F6E7BE", 's' to "#6A5A48", 'k' to "#7A4E30"), 52, 14, 62, 120_000, 40_000, bob = 3.0)); birds(38); fx("birds", 84, a = hx("#F4F2E8")); fx("drift", 40, 136, 12, 25, 1, a = hx("#FFFFFF"))
    }
}
