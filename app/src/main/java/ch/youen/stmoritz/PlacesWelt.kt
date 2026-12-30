package ch.youen.stmoritz

import kotlin.math.*

/** The white cone over its lake, a red pagoda, cherry blossom in spring and red maples in autumn. */
class Fuji(g: Grid) : Kit(g) {
    override val waterTint get() = "#2A5468"
    override fun scene() {
        val cone = Outline(-1, 73, 7, 70, 14, 66, 20, 61, 25, 56, 29, 51, 32, 47, 34, 45, 36, 44, 38, 45, 40, 44, 41, 45, 44, 49, 48, 54, 53, 59, 59, 64, 65, 68, 70, 70)
        val line = when (month) { in 11..12, in 1..4 -> 59.0; 5 -> 55.0; 10 -> 50.0; else -> 43.0 }; hz = .16f
        for (cc in 0 until hc) for (rr in (cone.at(cc / 2.0) * 2).roundToInt() until hsh) { val c = cc / 2.0; val r = rr / 2.0; val fl = line + 7 * Noise.soft((c - 37) / (1 + (r - 43) * .06) / 1.3, 1.0, 940) + 2.0 * (Noise.soft(c / .8, r / 6.0, 941) - .5); val q = .6 * Noise.soft((c - 37) / (1 + (r - 43) * .07), r / 14.0, 942) + .4 * Noise.soft((c - 37) / (.45 + (r - 43) * .035), r / 7.0, 943); dot(rr, cc, if (r < fl) Px.mul(snowC, .90 + .14 * q) else Px.mul(Px.mix(hx("#5E6E88"), hx("#7E7E86"), q), .86 + .24 * q + .05 * fh(rr, cc, 939)), ((c - 37) / 9.0).coerceIn(-.8, .8) + (q - .5) * 1.4) }
        hz = .18f; land(Outline(0, 76, 16, 74, 34, 77, 52, 75, 70, 73), 0, cols, shore, hx("#5E7E5A"), hx("#4E6E52"), 944); wood(Outline(0, 75, 70, 74), 0, cols, 80, 945, .3, .7); hz = 0f
        street(82, 26, 50, 3, 4, listOf("#EADFC8", "#D8CCB4", "#C8B89C"), listOf("#4E5A64", "#5E6A70"), listOf(2), 946, 4, 6)
        // the hillside in front on the left with the five storeys
        val hill = Outline(0, 88, 10, 92, 20, 99, 28, 109, 34, 122, 38, 145); land(hill, 0, 37, rows, grass, leaf, 948); val red = hx("#C8402E"); val roof = hx("#4E5A5E")
        for (i in 0..4) { val b = 187 - i * 15; val hw = 9 - i; val cx = 25
            for (rr in b - 8..b) for (cc in cx - hw..cx + hw) { val x = cc - cx; val k = b - rr; dot(rr, cc, if (k <= 1 || k == 8 || k == 3 || abs(x) == hw || abs(x) == hw / 2) Px.mul(red, if (k == 3) .8 else 1.0) else if (k in 4..6 && abs(x) < 2) hx("#5A2A22") else hx("#F2E8D4"), x * .08) }
            // the roof: broad, bent up at the ends, red rafters under it
            for (k in 0..5) { val half = hw + 7 - k * (if (k < 2) 1.0 else 1.7); for (cc in (cx - half).roundToInt()..(cx + half).roundToInt()) { val lift = if (abs(cc - cx) > half - 2 && k < 2) 1 else 0; dot(b - 9 - k - lift, cc, if (winter && k > 1) snowC else Px.mul(roof, 1.12 - .06 * k), (cc - cx) * .05) } }
            for (cc in cx - hw - 5..cx + hw + 5) if (cc % 2 == 0) dot(b - 8, cc, Px.mul(red, .82)) }
        for (rr in 92..112) { val w = if (rr > 109) 2 else if (rr in 96..107 && rr % 2 == 0) 1 else 0; for (cc in 25 - w..25 + w) dot(rr, cc, hx("#5E5444"), (cc - 25) * .4) }
        // cherry trees or maples
        val bloom = month == 3 && inp.day > 18 || month == 4; val v = if (bloom) hx("#F4A8BE") else if (month in 10..11) hx("#D0452A") else leaf
        for ((r, c, q) in listOf(Triple(98, 3, 4), Triple(104, 22, 4), Triple(116, 28, 4), Triple(122, 6, 6), Triple(130, 20, 5))) tree(r, c, q, v)
        if (bloom) for (j in 0..60) { val c = (hs(j, 1, 950) * 30).toInt(); val r = (112 + hs(j, 2, 950) * 30).toInt(); if (r > hill.at(c)) put(r, c, hx("#F8C8D4")) }
        // the red gate in the water
        for (r in 88..98) { put(r, 52, red); put(r, 60, red) }; stripe(87, 49, 63, red); stripe(86, 48, 64, Px.mul(red, .7)); stripe(90, 51, 61, red); put(88, 56, red); put(89, 56, red)
        if (bloom || month in 10..11) fx("drift", 60, 138, 26, 14, 12, a = v); posts(96, 24, h = 2, v = amber); boat(110, 120_000, "#8A5A36"); sail(104, 170_000, "#F8F4E8"); birds(48)
    }
}

/** A crossing at night: signs over signs in neon, the tower, wet asphalt that mirrors it all, umbrellas in the rain. */
class Tokio(g: Grid) : Kit(g) {
    override val asphalt get() = true
    override fun scene() {
        hz = .42f; for ((c, w, h) in listOf(Triple(0, 8, 34), Triple(10, 6, 40), Triple(46, 7, 38), Triple(56, 8, 33), Triple(18, 6, 28))) high(81, c, w, h, hx("#7A8896")); hz = .12f
        val red = hx("#E8542A"); val pale = hx("#F2EEE4")
        fun leg(r: Double) = 1.4 + 15.5 * ((r - 72) / 92).coerceAtLeast(0.0).pow(2.1)
        for (rr in 46..71) for (cc in (if (rr < 58) 70..70 else 70..71)) dot(rr, cc, if (rr % 12 < 7) red else pale)
        for (rr in 72..163) { val hw = leg(rr.toDouble()); val lw = 1.6 + 5.0 * (rr - 72) / 92.0; val col = if (rr in 86..93 || rr in 106..112 || rr in 128..133) pale else red; for (cc in floor(70.5 - hw).toInt()..ceil(70.5 + hw).toInt()) { val d = abs(cc - 70.5); if (d > hw + .3) continue; val inner = hw - lw; val one = rr < 112
            if (!one && d < inner) { val y = (rr - 140) / 10.0; if (rr in 134..137 || rr in 138..150 && d > inner - 1 - 5 * (1 - y).coerceIn(0.0, 1.0).pow(2)) dot(rr, cc, Px.mul(col, .86)); continue }
            val u = if (one) (cc - 70.5) / hw else (d - inner) / lw; val edge = d > hw - 1.1 || !one && d < inner + 1.1; val cross = abs(((u * 2.4 + rr / 5.0) % 1 + 1) % 1 - .5) < .2 || abs(((u * 2.4 - rr / 5.0) % 1 + 1) % 1 - .5) < .2
            dot(rr, cc, if (edge || cross || rr % 8 == 0) Px.mul(col, if (edge) 1.04 else .88) else Px.mix(col, hx("#7A8290"), .55), if (cc > 70) .8 else -.6) } }
        // the two decks
        for (rr in 118..125) for (cc in 61..80) dot(rr, cc, if (rr in 120..122) (if (lampsOn > .2) hx("#FFE6A8") else hx("#4A565E")) else if (rr == 118 || rr == 125) hx("#C8C8C4") else pale, (cc - 70) * .06, if (lampsOn > .2 && rr in 120..122) LIGHT else LAND); for (rr in 88..91) for (cc in 67..74) dot(rr, cc, if (rr == 89) hx("#4A565E") else pale); if (lampsOn > .1) for (r in 38..78 step 5) lamp(r, 35, amber, .8, 6.0)
        hz = 0f
        fun block(c: Int, w: Int, h: Int, v: String, k: Int) { high(83, c, w, h, hx(v), k) }
        block(0, 9, 36, "#4E5664", 1); block(9, 8, 27, "#6A6A72", 2); block(17, 7, 20, "#565E6A", 3); block(45, 7, 21, "#5A5E6A", 4); block(52, 8, 30, "#70707A", 5); block(60, 10, 39, "#4A5260", 6)
        // the signs, lit in the dark, plain colours by day
        val neon = listOf("#FF3A7A", "#3AE0FF", "#FFD23A", "#7AFF6A", "#FF7A2A", "#C86AFF", "#FF4A3A"); val cells = ArrayList<Int>()
        fun sign(r: Int, c: Int, w: Int, h: Int, i: Int) { val v = hx(neon[i % neon.size]); for (y in 0 until h) for (x in 0 until w) { val edge = x == 0 || y == 0 || x == w - 1 || y == h - 1; val glyph = hs(y, x + c, 960 + i) > .45; val on = if (w >= 3 && h >= 3) (if (edge) v else if (glyph) hx("#FFFFFF") else Px.mul(v, .35)) else v
                if (lampsOn > .15) put(r + y, c + x, Px.mix(Px.mul(on, .7), on, lampsOn), 0.0, LIGHT) else put(r + y, c + x, Px.mix(on, hx("#8A8A90"), .3)) }
            if (w >= 3 && h >= 3) for (yy in 2 until 2 * h - 2) for (xx in 2 until 2 * w - 2) { val ink = xx % 4 != 3 && yy % 5 != 4 && hs(yy, xx, 960 + i) > .42; val o = if (ink) hx("#FFFFFF") else Px.mul(v, .28); if (lampsOn > .15) dot(2 * r + yy, 2 * c + xx, Px.mix(Px.mul(o, .7), o, lampsOn), 0.0, LIGHT) else dot(2 * r + yy, 2 * c + xx, Px.mix(o, hx("#8A8A90"), .3)) }
            if (lampsOn > .1) { lamps += Lamp(r + h / 2.0, c + w / 2.0, 1.0 * lampsOn, v, 7.0); for (x in 0 until w step 2) shine += doubleArrayOf(min(80, r + h).toDouble() - 6, (c + x).toDouble(), .9 * lampsOn, v.toDouble()) }; if (w < 3) { cells += r; cells += c } }
        sign(50, 1, 4, 14, 0); sign(66, 2, 6, 5, 1); sign(59, 7, 2, 12, 2); sign(60, 11, 5, 7, 5); sign(70, 10, 6, 4, 4); sign(66, 18, 3, 9, 3); sign(76, 19, 4, 4, 6); sign(64, 47, 4, 9, 2); sign(75, 46, 5, 4, 0); sign(57, 54, 5, 8, 1); sign(68, 53, 3, 9, 4); sign(48, 62, 6, 10, 5); sign(61, 61, 3, 13, 0); sign(62, 66, 3, 8, 3); sign(74, 65, 4, 5, 2)
        // the elevated line
        for (r in 78..80) stripe(r, 22, 47, Px.mul(hx("#8A8E90"), if (r == 78) 1.1 else .8)); for (c in listOf(24, 34, 45)) for (r in 81..83) put(r, c, hx("#6A6E70"))
        move(Mover(arrayOf("ssssssssss.sssssssss", "soosoosoos.soosoosoo", "gggggggggg.ggggggggH"), P('s' to "#D4D8D8", 'o' to (if (g.night) "#FFF0C0" else "#38444A"), 'g' to "#4AB04A", 'H' to "#FFF2C8"), 77, 17, 51, 5_500, pause = 9_000, lights = "oH"))
        // the crossing: white bars on wet asphalt
        stripe(82, 0, cols, hx("#8E8E8C")); for (r in 90..94) for (c in 0 until cols) if ((c + r / 2) % 6 < 3) put(r, c, hx("#C8CCCC"))
        fx("blink", *cells.toIntArray(), a = hx("#FFD23A"), b = hx("#3AE0FF")); fx("people", 86, 100, 2, 66, 20)
        move(Mover(CAR, P('g' to "#8AA0A8", 'T' to "#C8322A", 'b' to "#F2C83A", 'H' to "#FFF2C8", 'k' to "#22242A"), 107, 0, cols, 9_000, pause = 6_000, lights = "HT")); move(Mover(CAR, P('g' to "#8AA0A8", 'T' to "#C8322A", 'b' to "#2A2E36", 'H' to "#FFF2C8", 'k' to "#22242A"), 116, 0, cols, 11_000, 4_000, 5_000, lights = "HT"))
    }
}

/** The skyline over the East River with the stone bridge, the lady with the torch, a yellow taxi boat. */
class NewYork(g: Grid) : Kit(g) {
    override val waterTint get() = "#34545A"
    override val chop get() = 0.3
    override fun scene() {
        val far = listOf("#8494A0", "#7A8A98", "#8E98A0"); hz = .38f; var c = 0; var i = 0; while (c < cols) { val w = 4 + (hs(i, 1, 970) * 4).toInt(); high(81, c, w, 14 + (hs(i, 2, 970) * 16).toInt(), hx(far[i % 3]), i); c += w; i++ }; hz = .08f
        val near = listOf("#A08A74", "#7E7A78", "#B09A80", "#8A7468", "#6E7A86"); c = 0; i = 0; while (c < cols) { val w = 5 + (hs(i, 3, 970) * 3).toInt(); high(82, c, w, 8 + (hs(i, 4, 970) * 14).toInt(), hx(if (c < 22) "#74889A" else near[i % 5]), i + 20); if (hs(i, 5, 970) > .6) { val h = 8 + (hs(i, 4, 970) * 14).toInt(); for (r in 0..1) for (x in 1..2) put(80 - h - r, c + x, hx("#6A4A34")) }; c += w; i++ }
        // lower Manhattan as one sees it behind this bridge: the tall glass prism with its mast, two towers with green pyramids, a wavy steel one
        high(82, 25, 5, 24, hx("#B8A88E"), 31); for (k in 0..9) for (x in -(9 - k) / 2..(9 - k) / 2) dot(115 - k, 55 + x, hx("#6E9A86"), x * .2); for (k in 0..4) dot(105 - k, 55, hx("#8AB09E"))
        for (rr in 72..163) { val y = (rr - 72) / 91.0; for (cc in 74..90) { val u = (cc - 82.0) / 8; if (abs(u) > .62 + .38 * y) continue; val fold = abs(u) < .62 * (1 - y); dot(rr, cc, Px.mul(if (fold) hx("#A8C4D2") else if (u < 0) hx("#8AACC0") else hx("#5E8298"), .94 + .08 * (rr % 3 / 2.0) + .05 * fh(rr, cc, 973)), u * .8) } }
        for (rr in 50..71) dot(rr, 82, hx("#D4DADC")); for (cc in 78..86) dot(71, cc, hx("#D4DADC")); lamp(24, 41, RED, .6, 3.0)
        for (rr in 94..163) for (cc in 102..115) { val w = sin(rr / 6.0 + (cc / 3) * 1.7); dot(rr, cc, Px.mul(hx("#B8BEC0"), .82 + .16 * w + (if (rr % 4 == 0) -.12 else 0.0)), w * .5 + (cc - 108) * .08) }
        high(82, 60, 6, 27, hx("#A8987E"), 35); for (k in 0..7) for (x in -(7 - k) / 2..(7 - k) / 2) dot(109 - k, 125 + x, hx("#5E8A7A"))
        street(82, 40, 69, 8, 10, listOf("#8E5240", "#9A5E48", "#7E4A3A"), listOf("#5E3E34"), listOf(1), 974, 6, 8)
        if (lampsOn > .3) { val col = if (inp.month == 12) hx("#6AFF8A") else pale; for (r in 26..34 step 2) lamp(r, 41, col, .7, 4.0) }
        hz = 0f; stripe(shore, 0, cols, hx("#6A665E"))
        // the bridge: a stone tower with two pointed gates, cables like a harp
        val br = hx("#A8927A"); for (r in 62..104) for (x in 8..20) { val gate = r > 70 && (x in 10..12 || x in 16..18) && !(r < 73 && (x == 10 || x == 12 || x == 16 || x == 18)) && r < 92; if (!gate) put(r, x, Px.mul(br, .88 + .18 * hs(r, x, 972)), if (x > 17) .9 else -.3) }; stripe(61, 7, 21, Px.mul(br, 1.1)); stripe(62, 7, 21, br)
        for (x in 0 until cols) { put(90, x, hx("#7A6A5A")); put(91, x, hx("#5E5248")); if (x % 2 == 0) put(89, x, hx("#8A8070")) }
        val cab = hx("#B8B4AA"); fun rope(x: Double) = if (x < 14) 62 + (14 - x) * 1.6 else 62 + 27 * (1 - ((69 - x).coerceAtLeast(0.0) / 55.0).pow(2))
        for (cc in 0 until hc - 1) { val x = cc / 2.0; val y = rope(x); if (y >= 88 || x in 8.0..20.5) continue; line(y * 2, cc.toDouble(), rope(x + .5) * 2, cc + 1.0, cab); if (cc % 5 == 0) for (rr in (y * 2).roundToInt()..176) dot(rr, cc, Px.mix(cab, hx("#5E6468"), .35)) }
        for (x in 24..68 step 6) { val y = 62 + 27 * (1 - ((69 - x) / 55.0).pow(2)); if (lampsOn > .3 && y < 88) lamp(y.roundToInt(), x, pale, .6, 3.4) }
        for ((k, v) in listOf("#F2B81E", "#C8CCD0", "#B8322A").withIndex()) move(Mover(arrayOf(".vv.", "Tvvh"), P('v' to v, 'T' to "#E0483A", 'h' to "#FFF2C8"), 89, 0, cols, 13_000L + k * 3_000, k * 4_000L, 5_000, lights = "hT"))
        // the statue on its island
        for (k in 0..2) for (x in 48 + k..64 - k) put(108 - k, x, if (k == 0) hx("#6A665E") else if (winter) snowC else grass); fill(101, 106, 54, 58, hx("#C8BCA4")); val gr = hx("#7EB09A"); art(100, 53, arrayOf(".Y.....", ".g.....", ".g.g...", "..ggg..", "...g...", "..gggg.", "..gggg.", "..ggg..", "..ggg..", "..ggg..", ".ggggg."), mapOf('Y' to hx("#FFD24A"), 'g' to gr)); if (lampsOn > .3) { lamp(90, 54, amber, 1.0, 5.0); lamps += Lamp(97.0, 56.0, 1.0, pale, 8.0) }
        move(Mover(arrayOf("....oo......", ".oooooooooo.", ".owowowowowo", "oooooooooooo", ".kkkkkkkkkk."), P('o' to "#E8762A", 'w' to (if (g.night) "#FFDC90" else "#3A4650"), 'k' to "#3A2A22"), 122, 0, cols, 90_000, floats = true, lights = "w")); move(Mover(arrayOf("kkkkkkk.", "...k...k", "bbbbbbkk", ".bbb...."), P('k' to "#3A4048", 'b' to "#2A4A7A"), 34, 0, cols, 24_000, pause = 50_000, dry = true)); birds(54)
    }
}

/** The red bridge at the Golden Gate, fog rolling in from the ocean, sails in the bay. */
class SanFrancisco(g: Grid) : Kit(g) {
    override val waterTint get() = "#2E6068"
    override val chop get() = 0.28
    override fun scene() {
        range(Outline(0, 74, 14, 70, 30, 74, 46, 76, 58, 70, 70, 66), hx("#8A9684"), .5, 980, snow = false)
        hz = .36f; for (k in 0..12) high(81, 26 + k * 2, 2, 3 + (hs(k, 1, 981) * 9).toInt(), hx("#A8B0B4"), k); hz = .1f
        val gold = if (month in 5..11) hx("#C8A45A") else hx("#8EA254"); land(Outline(44, 82, 50, 76, 56, 68, 62, 61, 70, 55), 45, cols, shore + 2, gold, hx("#7A7A50"), 982); hz = 0f
        // from the headland: the near tower large on the left, the road and the cables run away to the far one
        val red = hx("#C8462E"); val dk = hx("#963424")
        fun road(x: Double) = 176.0 - 46 * (1 - exp(-x / 62)) / (1 - exp(-140.0 / 62))
        fun cable(x: Double): Double { val far = 108.0; return if (x < 26) 66 + (26 - x) * 2.3 else if (x < far) { val u = (x - 26) / (far - 26); val a = 66 + (104 - 66) * u; a + (road(x) - a - 3) * 4 * u.pow(.85) * (1 - u) * .97 } else 104 + (x - far) * .85 }
        for (cc in 0 until hc) { val x = cc.toDouble(); val d = road(x); val y = cable(x); val gap = max(2, (7 - x / 24).toInt())
            if (y < d) { if (cc % gap == 0) for (rr in y.roundToInt()..d.roundToInt()) dot(rr, cc, Px.mix(red, hx("#D8B8A8"), .40)); for (w in 0..(if (x < 40) 1 else 0)) dot(y.roundToInt() + w, cc, red) }
            val h = (7 * exp(-x / 60)).toInt() + 2; for (k in 0..h) dot(d.roundToInt() + k, cc, if (k == 0) hx("#E0705A") else if (k == h || k == 1) red else if ((cc + k) % 3 == 0) red else dk, .3) }
        fun pylon(c0: Int, t: Int, b: Int, w: Int, leg: Int) { for (rr in t..b) { val s = (rr - t) / (b - t).toDouble(); val l = leg + (if (s > .55) 1 else 0); val bar = listOf(0.0, .17, .36, .56).any { s in it..it + .045 } || s > .72 && ((rr % 14) - 7).let { false }; for (cc in c0 - w..c0 + w) { val e = min(cc - (c0 - w), c0 + w - cc); if (e < l || bar) dot(rr, cc, if (e == 0 && cc < c0) hx("#E0705A") else if (cc > c0) dk else red, if (cc > c0) .9 else -.5) else if (s > .74) { val m = (rr - t) % 20 / 20.0; val u = (cc - (c0 - w + l)) / (2.0 * (w - l)); if (abs(u - m) < .16 || abs(1 - u - m) < .16) dot(rr, cc, dk) } } }; for (rr in b + 1..b + (w / 2 + 2)) for (cc in c0 - w - 2..c0 + w + 2) dot(rr, cc, Px.mul(hx("#B0A898"), .9 + .1 * fh(rr, cc, 985))) }
        pylon(108, 104, 164, 4, 2); pylon(26, 66, 196, 7, 4)
        lamp(32, 13, RED, .7, 3.0); lamp(51, 54, RED, .5, 2.6); for (x in listOf(4, 38, 56, 74, 92, 124)) lamp((road(x.toDouble()) / 2).toInt() - 1, x / 2, amber, .7, 3.6)
        // the cliff on the left with cypresses, the island with its prison
        land(Outline(0, 112, 8, 116, 14, 124, 20, 134, 24, 146), 0, 23, rows, gold, hx("#8A7A54"), 984); for ((r, c) in listOf(113 to 3, 117 to 9, 129 to 15)) { tree(r, c, 2, hx("#3E5E44")); }
        for (k in 0..3) for (c in 34 + k..50 - k) put(102 - k, c, if (k == 0) hx("#6E675C") else hx("#9A8E70")); fill(95, 98, 38, 46, hx("#E0D8C4")); for (c in 39..45 step 2) window(96, c); for (r in 90..97) put(r, 36, hx("#F0ECE0")); g.beacon = null; fx("beam", 89, 36, 12)
        for ((k, v) in listOf("#F4F1E6", "#3A6A9A", "#F2C83A").withIndex()) move(Mover(arrayOf("vv", "Th"), P('v' to v, 'T' to "#E0483A", 'h' to "#FFF2C8"), 83, 0, 34, 9_000L + k * 2_500, k * 4_000L, 4_000, lights = "hT", climb = -12))
        move(Mover(SHIP, P('w' to "#F4F1E6", 'o' to "#3A4650", 'r' to "#C8452E", 'g' to "#3E8A62", 'b' to "#2F6AA8", 'y' to "#E8B83A", 'h' to "#22365A"), 91, 0, cols, 120_000, floats = true)); sail(112, 90_000, off = 10_000); sail(126, 130_000, "#2F6A9A")
        if (cover < .8) fx("fog", 66, 14, if (cover > .4) 6 else 4); birds(48); art(134, 34, arrayOf("..kk.", "kkkke"), P('k' to "#4A3E36", 'e' to "#6A5A4E"))
    }
}

/** Towers crowded under the Peak, a junk with red sails, at eight in the evening the lasers. */
class Hongkong(g: Grid) : Kit(g) {
    override val waterTint get() = "#2E6464"
    override val chop get() = 0.25
    override fun scene() {
        range(Outline(0, 58, 12, 50, 22, 45, 32, 41, 40, 44, 50, 50, 60, 48, 70, 55), hx("#5E8266"), .42, 990, snow = false); hz = .2f; for (k in 0..9) high(58 + (k * 5) % 7, 8 + k * 6, 3, 7 + k % 4, hx("#B8BCB8"), k); hz = .06f
        val v = listOf("#8A9AA6", "#A8B0AC", "#6E8494", "#B8AE9A", "#7A8E9A", "#94A4A8"); var c = 0; var i = 0; while (c < cols) { val w = 4 + (hs(i, 1, 992) * 3).toInt(); high(82, c, w, 18 + (hs(i, 2, 992) * 14).toInt(), hx(v[i % 6]), i); c += w; i++ }
        // three towers one knows: the blades, the zigzag of glass, the tall one by the harbour
        high(82, 14, 7, 42, hx("#9AAEB8"), 41); for (k in 0..3) for (x in 15 + k..19 - k / 2) put(39 - k, x, hx("#C8D4D8")); for (rr in 82..163) for (cc in 76..91) { val m = (rr - 82) % 20; val x = cc - 76; val cut = rr < 98 && cc > 84 && rr - 82 < (cc - 84) * 2; if (cut) continue; val bar = abs(x - m * .78) < .9 || abs(15 - x - m * .78) < .9 || x == 0 || x == 15 || m == 0; dot(rr, cc, if (bar) hx("#E4ECEE") else Px.mul(if ((x < 8) == (m < 10)) hx("#5E8298") else hx("#4A6A80"), .92 + .12 * fh(rr, cc, 993)), if (x > 9) .7 else -.4) }; for (r in 34..40) { put(r, 40, hx("#E4ECEE")); if (r > 36) put(r, 43, hx("#E4ECEE")) }
        high(82, 56, 8, 46, hx("#8494A0"), 42); for (x in 57..62 step 2) put(35, x, hx("#C8D0D4")); hz = 0f
        if (lampsOn > .2) for ((k, p) in listOf(66 to 2, 60 to 25, 64 to 31, 58 to 49, 62 to 66, 44 to 17, 42 to 59).withIndex()) { val n = hx(listOf("#FF4A8A", "#4AD8FF", "#FFC83A", "#8AFF7A", "#FF6A3A", "#B88AFF", "#4AD8FF")[k]); for (y in 0..3) for (x in 0..1) put(p.first + y, p.second + x, n, 0.0, LIGHT); lamps += Lamp(p.first + 1.0, p.second + .5, .9 * lampsOn, n, 6.0); shine += doubleArrayOf(76.0, p.second.toDouble(), lampsOn, n.toDouble()) }
        stripe(82, 0, cols, hx("#8E8A80")); posts(82, 10, 24, 36, 52, 66)
        fx("laser", 50, 8, 62)
        val junk = arrayOf(".......m........", "..r....rrr......", ".rrr...rrrrr..r.", ".rrrr..rrrrr..rr", ".rRRR..RRRRR..Rr", ".rrrr..rrrrrr.rr", ".rRRR..RRRRRR.RR", "..rrr..rrrrrr.rr", "...m...m......m.", "bb.m...m.....mb.", ".bbbbbbbbbbbbbbb", "..bbbbbbbbbbbb..")
        move(Mover(junk, P('m' to "#6A4A30", 'r' to "#C8322A", 'R' to "#9A2420", 'b' to "#6A4428"), 116, 0, cols, 130_000, 20_000, floats = true)); move(Mover(arrayOf("....k.......", "..wwwwwwww..", ".wowowowowo.", "gggggggggggg", ".gggggggggg."), P('k' to "#2A2A2A", 'w' to "#F4F1E6", 'o' to (if (g.night) "#FFDC90" else "#3A4650"), 'g' to "#2F6A4A"), 96, 0, cols, 60_000, floats = true, lights = "o")); boat(130, 70_000, "#E8E0D0"); birds(52, true)
    }
}

/** Three red buttes in the desert, the road, riders, dust. */
class MonumentValley(g: Grid) : Kit(g) {
    override fun scene() {
        dry(); range(Outline(0, 77, 16, 74, 30, 77, 48, 75, 70, 77), hx("#A87A72"), .5, 1000, 90, false)
        val sand = hx("#C8683E"); val dark = hx("#A04E30")
        fun butte(c0: Int, w: Int, t: Int, foot: Int, spread: Int, k: Int, thumb: Int = 0) {
            for (cc in 2 * (c0 - w) - 1..2 * (c0 + w) + 2) { val u = (cc - 2 * c0 - .5) / (2.0 * w + 1); val top = 2 * t + (3.2 * Noise.soft(cc / 3.4, k * 1.0, 1002)).toInt() + (if (abs(u) > .72) ((abs(u) - .72) * 26).toInt() else 0)
                for (rr in top..2 * foot + 1) { val y = (rr - 2 * t) / (2.0 * (foot - t)); if (abs(u) > .84 + .16 * y + .10 * (Noise.soft(rr / 7.0, k + u.sign, 1001) - .5)) continue; val crack = .6 * Noise.soft(cc / 2.2, rr / 40.0, 1003 + k) + .4 * Noise.soft(cc / 1.1, rr / 14.0, 1005); val bed = Noise.soft(1.0, rr / 3.0, 1008 + k)
                    dot(rr, cc, Px.mul(if (rr < top + 2) hx("#DA8E6C") else Px.mix(hx("#7E3826"), hx("#CE7048"), Scene.smooth(.28, .62, crack)), .90 + .12 * bed + .06 * fh(rr, cc, 1004)), u * .9 + (.5 - crack) * 1.2) } }
            if (thumb != 0) { val x0 = if (thumb > 0) 2 * (c0 + w) + 4 else 2 * (c0 - w) - 6; for (rr in 2 * t + 5..2 * foot + 1) for (cc in x0 - (if (rr > 2 * t + 16 && thumb < 0) 0 else 0)..x0 + 2 + (if (rr > 2 * t + 14) 1 else 0)) dot(rr, cc, Px.mul(hx("#BE6240"), .8 + .3 * Noise.soft(cc / 1.4, rr / 9.0, 1009)), (cc - x0 - 1) * .5) }
            for (rr in 2 * foot + 2..2 * foot + 32) { val q = (rr - 2 * foot) / 26.0; val half = 2 * w + 3 + spread * 2 * q.pow(1.25); for (cc in (2 * c0 - half).toInt()..(2 * c0 + half).toInt()) { val n = Noise.soft(cc / 5.0, (rr + abs(cc - 2 * c0) * .25) / 2.0, 1006); val gul = Noise.soft((cc - 2 * c0) / (1.5 + 3 * q), 1.0 + k, 1013); dot(rr, cc, Px.mul(if (n > .64) dark else sand, .84 + .24 * gul + .06 * fh(rr, cc, 1007)), (cc - 2 * c0) / half * .9 + (gul - .5)) } }
        }
        hz = .16f; butte(40, 3, 65, 73, 7, 1, -1); hz = .05f; butte(14, 5, 57, 71, 13, 2, 1); butte(60, 6, 60, 72, 11, 3); hz = 0f
        land(Outline(0, 86, 20, 85, 44, 86, 70, 85), 0, cols, rows, sand, hx("#D88A58"), 1010, .5, flat = 1.6)
        // sage and a dead tree
        for (j in 0..70) { val r = 88 + (hs(j, 1, 1011) * 52).toInt(); val c = (hs(j, 2, 1011) * 70).toInt(); val w = 1 + (r - 88) / 26; for (x in -w..w) put(r, c + x, if (winter && hs(j, x, 5) > .5) snowC else hx("#8A9068")); if (r > 104) put(r - 1, c, hx("#9AA078")) }
        art(128, 6, arrayOf("b...b...", ".b.b..b.", "..bb.b..", "...bb...", "...b....", "...b....", "...bb..."), P('b' to "#5A3E30"))
        // the road to the horizon
        for (r in 87 until rows) { val u = (r - 87) / 55.0; val m = 40 - 4 * u + 3 * sin(u * 4); val hw = .7 + 9 * u; for (c in (m - hw).roundToInt()..(m + hw).roundToInt()) put(r, c, if (abs(c - m) < .5 + u * .4 && r % 6 < 3) hx("#E8C860") else Px.mul(hx("#6E6664"), .94 + .1 * hs(r, c, 1012))) }
        val rider = arrayOf("..h....", "..j..bb", "bbbbbb.", "bbbbb..", "b...b.."); for ((k, v) in listOf("#3A6A9A", "#E8D8B8", "#B8322A").withIndex()) move(Mover(rider, P('h' to "#4A3022", 'j' to v, 'b' to listOf("#6A3E26", "#2E2620", "#A8744A")[k]), 98, 0, cols, 70_000, k * 7_000L, 20_000, night = false, other = arrayOf("..h....", "..j..bb", "bbbbbb.", "bbbbb..", ".b.b...")))
        fx("drift", 84, 138, 18, 40, 2, a = hx("#E8B08A")); if (lampsOn > .3) fx("sparks", 112, 60, 5).also { lamps += Lamp(112.0, 60.0, 1.4, amber, 10.0); for (x in 58..62) put(113, x, hx("#5A3A28")) }
        move(Mover(arrayOf("b.......b", ".bbb.bbb.", "...bbb..."), P('b' to "#2E2622"), 40, 0, cols, 46_000, pause = 20_000, night = false, dry = true, bob = 4.0))
    }
}

/** Dunes with sharp crests, a caravan on the ridge, an oasis with palms and tents. */
class Sahara(g: Grid) : Kit(g) {
    override fun scene() {
        dry(); val a = hx("#E8B06A"); val b = hx("#C8844A")
        fun dune(o: Outline, apex: Int, lean: Double, air: Float, k: Int, to: Int) { hz = air; for (c in 0 until cols) { val t = o.at(c).roundToInt(); for (r in t..min(to, rows - 1)) { val lee = c > apex + (r - o.at(apex)) * lean + 1.5 * sin(r / 5.0 + k); val rip = Noise.soft(c / 6.0, (r + sin(c / 5.0 + k) * 2) / 1.1, k); put(r, c, Px.mul(if (lee) b else a, .92 + .14 * rip), if (lee) 1.0 else -.6) } } }
        dune(Outline(0, 72, 14, 68, 24, 65, 34, 69, 50, 73, 60, 70, 70, 72), 24, .6, .42f, 1020, 90)
        dune(Outline(0, 82, 14, 78, 28, 73, 40, 68, 48, 64, 53, 67, 60, 73, 70, 78), 48, .5, .24f, 1022, 104)
        dune(Outline(0, 80, 8, 76, 16, 74, 22, 78, 32, 85, 44, 90, 58, 92, 70, 90), 16, .8, .10f, 1024, 122)
        // the oasis in the hollow
        hz = .02f; for (r in 98..102) for (c in 38 - (r - 98)..60 + (r - 98) / 2) put(r, c, if (hs(r, c, 1026) > .75) hx("#A8D0D0") else hx("#4E9A9A")); for (c in 34..63) { if (hs(c, 1, 1027) > .3) put(97, c, hx("#6E8E48")); if (hs(c, 2, 1027) > .5) put(103, c, hx("#7E9A50")) }
        for ((r, c, h) in listOf(Triple(98, 38, 9), Triple(97, 44, 11), Triple(98, 55, 10), Triple(97, 60, 8), Triple(103, 34, 8))) palm(r, c, h)
        for ((c, v) in listOf(48 to "#8A3A2E", 63 to "#3E2E28")) for (k in 0..3) for (x in -k - 1..k + 1) put(93 + k, c + x, if (x % 3 == 0) hx("#E8D0A0") else hx(v), if (x > 0) .7 else -.4)
        hz = 0f; dune(Outline(0, 112, 12, 107, 24, 104, 34, 108, 48, 116, 60, 121, 70, 124), 24, .7, 0f, 1028, rows); dune(Outline(0, 134, 20, 131, 40, 127, 52, 124, 60, 127, 70, 131), 52, .9, 0f, 1030, rows)
        lamp(97, 51, amber, 1.3, 8.0); if (lampsOn > .3) fx("sparks", 96, 51, 4)
        // the caravan walks along the ridge
        val camel = arrayOf("...h.....", "..rjr..hh", ".brrrb.b.", "bbbbbbbb.", "bbbbbb...", "b.b.b.b.."); val c2 = arrayOf("...h.....", "..rjr..hh", ".brrrb.b.", "bbbbbbbb.", "bbbbbb...", ".b.b.b.b.")
        for (k in 0..4) move(Mover(camel, P('h' to "#F0E8D8", 'j' to listOf("#2F4A8A", "#F0E8D8", "#8A2E2A", "#F0E8D8", "#2F6A5A")[k], 'r' to listOf("#B8322A", "#D8A02E", "#3A6A8A", "#B8322A", "#D8A02E")[k], 'b' to "#6E4426"), 114, 0, cols, 110_000, k * 15_500L, own = false, other = c2, beat = 500, climb = 5, oneWay = true))
        fx("drift", 66, 130, 22, 50, 3, a = hx("#F0C890"))
    }
}

/** The granite needles of Fitz Roy over a turquoise lagoon, wind, a condor; the seasons are turned round. */
class Patagonien(g: Grid) : Kit(g) {
    override val waterTint get() = "#4AA0A2"
    override val chop get() = 0.05
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        range(Outline(0, 60, 8, 55, 14, 59, 24, 62, 48, 60, 56, 54, 62, 57, 70, 52), hx("#8494A0"), .46 + .2 * air, 1040)
        // needles: steep, warm granite
        hz = (.12 + .3 * air).toFloat(); val o = Outline(0, 74, 5, 66, 8, 59, 9, 55, 10, 60, 12, 54, 13, 52, 14, 58, 17, 60, 19, 54, 21, 48, 23, 42, 24, 41, 25, 46, 27, 53, 29, 55, 31, 49, 32, 42, 33, 35, 35, 31, 37, 29, 39, 30, 41, 33, 42, 39, 44, 46, 45, 52, 47, 53, 49, 49, 51, 47, 53, 52, 55, 51, 57, 50, 59, 55, 62, 60, 66, 64, 70, 69)
        for (cc in 0 until hc) for (rr in (o.at(cc / 2.0) * 2 + 1.8 * Noise.soft(cc / 1.8, 1.0, 1041)).roundToInt() until hsh) { val c = cc / 2.0; val r = rr / 2.0; val rib = .6 * Noise.soft(cc / 3.4, rr / 34.0, 1042) + .4 * Noise.soft(cc / 1.5, rr / 13.0, 1043); val ledge = Noise.soft(cc / 6.0, (rr + cc * .4) / 2.6, 1046); val ice = Scene.smooth(53.0, 64.0, r + 6 * (Noise.soft(c / 4.0, 2.0, 1044) - .5) + (if (winter) 4 else 0))
            dot(rr, cc, if (ledge > .84 - .62 * ice) Px.mul(snowC, .92 + .1 * rib) else Px.mul(Px.mix(hx("#83726A"), hx("#CDB49C"), Scene.smooth(.30, .64, rib)), .93 + .12 * fh(rr, cc, 1045)), (.48 - rib) * 2.6 + (if (c > 38 && c < 46) .4 else 0.0)) }
        // the glacier tongue, moraine, woods of lenga
        for (rr in 130..161) for (cc in 56 - (rr - 130) / 3..84 + (rr - 130) / 3) { val m = 2.5 * Noise.soft(rr / 4.0, if (cc < 70) 1.0 else 2.0, 1047); if (cc < 56 - (rr - 130) / 3 + m || cc > 84 + (rr - 130) / 3 - m) continue; val crev = Noise.soft(cc / 5.0, rr / 1.3 + abs(cc - 70) * .12, 1046); dot(rr, cc, if (crev > .66) hx("#8EBED2") else Px.mul(hx("#E8F1F4"), .92 + .1 * crev)) }
        hz = .04f; val m = Outline(0, 71, 12, 74, 24, 79, 34, 81, 46, 80, 58, 75, 70, 70); land(m, 0, cols, shore, hx("#9A9284"), hx("#847C70"), 1048); hz = 0f
        val lenga = if (month in 9..11) hx("#C8482A") else if (month in 12..12 || month <= 3) hx("#7A5A4A") else hx("#5E8448"); for (j in 0..26) { val c = (j * 2.7).toInt(); if (c !in 26..46) tree(80 - (hs(j, 1, 1050) * 3).toInt(), c, 1, Px.mul(lenga, .85 + .3 * hs(j, 2, 1050))) }
        for (c in 0 until cols) if (hs(c, 4, 1051) > .35) put(shore - 1, c, hx("#A8A294"))
        // the near shore: stones and a guanaco
        land(Outline(0, 118, 14, 121, 26, 128, 36, 137, 42, 146), 0, 41, rows, hx("#A09684"), hx("#B8A878"), 1052); for (j in 0..14) tree(126 + (hs(j, 1, 1053) * 14).toInt(), (hs(j, 2, 1053) * 16).toInt(), 1, lenga)
        art(121, 15, arrayOf("...bb", "....b", "....b", "bbbbb", "bbbbb", "b...b", "b...b"), P('b' to "#B87A48")); art(125, 23, arrayOf("bb...", "b....", "b....", "bbbbb", "bbbbb", "b...b"), P('b' to "#A86A3E"))
        for ((r, c, w) in listOf(Triple(94, 50, 3), Triple(103, 58, 4), Triple(99, 12, 2))) for (k in 0..1) for (x in c - w + k..c + w - k) put(r - k, x, if (k == 1) hx("#F0F6F8") else hx("#A8D0DC"))
        move(Mover(arrayOf("w.........w", ".bb.....bb.", "..bbbbbbb..", "....bbw...."), P('b' to "#22242A", 'w' to "#F0ECE0"), 46, 0, cols, 38_000, pause = 24_000, night = false, dry = true, bob = 3.0)); fx("drift", 84, 116, 14, 60, 1, a = hx("#E8F0F0")); fx("glint", 84, 112, 0, 69, 18)
    }
}
