package ch.youen.stmoritz

import kotlin.math.*

/** The village on the lake at the foot of the Dachstein: a slim spire, houses stacked on the slope. */
class Hallstatt(g: Grid) : Kit(g) {
    override val waterTint get() = "#1F4A50"
    override fun scene() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        peak(Outline(-1, 58, 6, 52, 12, 48, 17, 44, 22, 48, 28, 54, 34, 62, 42, 72, 48, 80), 17.0, 44.0, .1, (.40 + .3 * air).toFloat(), 800, shore)
        peak(Outline(20, 80, 28, 68, 36, 57, 43, 46, 49, 38, 54, 34, 60, 36, 65, 32, 70, 34), 54.0, 34.0, -.2, (.16 + .3 * air).toFloat(), 804, shore)
        hz = .06f; val s = Outline(0, 80, 20, 79, 28, 72, 38, 62, 48, 54, 58, 49, 70, 46); land(s, 18, cols, shore, hx("#4E6E48"), hx("#5E7E50"), 808); wood(s, 24, 69, 74, 810, .12, .5); hz = 0f
        val walls = listOf("#F0E6D0", "#E8C890", "#D8A07A", "#C8D0B8", "#E8D0C0", "#A87848"); val roofs = listOf("#6A5A50", "#7A5444", "#5E564E")
        street(71, 44, 66, 5, 6, walls, roofs, listOf(0), 812, 4, 5); street(76, 36, 69, 5, 7, walls, roofs, listOf(0), 813, 4, 5); street(82, 28, 69, 5, 7, walls, roofs, listOf(0), 814, 4, 6)
        tower(82, 40, 4, 16, hx("#E6DCC4"), hx("#5E6A66"), 16, true); tower(69, 58, 4, 9, hx("#F0EADC"), hx("#6A4A3C"), 5)
        for (c in 22..69) put(shore, c, hx("#8A8272")); for (c in listOf(26, 34, 50, 60)) { for (r in 80..83) put(r, c, hx("#6A4A30")); }
        for (c in 20..28) put(shore + 2, c, if (winter) snowRoof else hx("#8E6E48")); posts(81, 30, 47, 64); pine(82, 20, 27, 3, 5, 816)
        move(Mover(arrayOf("....p..", "....j..", "hhhhhhhH", ".hhhhhh."), P('p' to "#E8C49A", 'j' to "#3A6A4A", 'h' to "#6A4428", 'H' to "#8A5A36"), 100, 0, cols, 150_000, floats = true, warm = 2.0)); boat(118, 90_000, "#F0E8D8"); birds(44)
        move(Mover(arrayOf("...wo", "wwww."), P('w' to "#FBFAF4", 'o' to "#F08A2C"), 91, 0, cols, 210_000, floats = true, night = false))
    }
}

/** White cubes and blue domes on the edge of the caldera, a ship far below. */
class Santorini(g: Grid) : Kit(g) {
    override val waterTint get() = "#1C5290"
    override val chop get() = 0.25
    override fun scene() {
        range(Outline(0, 78, 14, 76, 26, 73, 36, 76, 48, 78, 58, 74, 70, 77), hx("#7A7286"), .5, 820, snow = false)
        // the cliff in bands of red, black and ash
        val e = Outline(0, 60, 10, 62, 20, 65, 30, 69, 38, 75, 44, 83, 50, 94, 55, 106, 60, 120, 66, 140, 68, 160)
        for (c in 0 until cols) for (r in e.at(c).roundToInt() until rows) { val b = .7 * Noise.soft(c / 26.0, (r + c * .22) / 2.4, 822) + .3 * Noise.soft(c / 3.0, r / 5.0, 821); put(r, c, Px.mul(if (b > .64) hx("#5E4238") else if (b < .32) hx("#C8A486") else hx("#9A6A50"), .86 + .26 * hs(r, c, 823)), if (hs(c / 2, r / 5, 824) > .5) .8 else -.2) }
        // the village: cubes, vaults, domes, stairs
        val wh = hx("#F6F2E8"); val sh = hx("#D4DCE4"); val blue = hx("#2F6AB4")
        for ((i, p) in listOf(66 to 0, 68 to 7, 70 to 14, 73 to 21, 78 to 28, 74 to 3, 77 to 10, 80 to 17, 85 to 24, 91 to 31, 84 to 1, 88 to 8, 91 to 15, 97 to 22, 104 to 29, 97 to 3, 101 to 10, 108 to 17).withIndex()) {
            val (r, c) = p; val h = 5 + (i * 7) % 3; val w = 6 + i % 2
            for (k in 0 until h) for (j in 0 until w) put(r - k, c + j, if (j == w - 1) sh else wh, if (j == w - 1) .9 else -.4)
            window(r - 2, c + 2); put(r, c + 4, if (i % 2 == 0) blue else hx("#4A5A6A")); put(r - 1, c + 4, if (i % 2 == 0) blue else hx("#4A5A6A"))
            if (i % 4 == 1) { dome(r - h, c + 3, 3, blue); put(r - h - 4, c + 3, wh) } else if (i % 4 == 3) for (j in 1..w - 2) put(r - h, c + j, wh) else put(r - h + 1, c + 1, sh)
            if (i % 5 == 2) for (j in 0..2) put(r + 1, c + w + j - 1, hx("#D84A8A"))
        }
        // the bell wall and a windmill
        for (k in 0..6) for (j in 0..3) if (!(k in 2..4 && j in 1..2)) put(73 - k, 35 + j, wh); put(70, 36, BRASS); put(66, 36, wh)
        posts(70, 30, h = 1); posts(94, 40, h = 1); posts(112, 27, h = 1); for (c in 2..26 step 4) if (lampsOn > .3) lamp(110 + c % 3, c, amber, .5, 3.4)
        sail(100, 150_000); move(Mover(arrayOf("......r.......", "..wwwwwwwwww..", ".wowowowowowo.", "wwwwwwwwwwwwww", "bbbbbbbbbbbbbb", ".bbbbbbbbbbbb."), P('r' to "#2F5AA8", 'w' to "#F6F4EC", 'o' to (if (g.night) "#FFDC90" else "#4A5A6A"), 'b' to "#2A4A7A"), 90, 40, cols, 120_000, floats = true, lights = "o"))
        birds(44); fx("flag", 61, 25, a = hx("#2F6AB4"), b = hx("#F4F4F0")); for (i in 0..6) put(61 + i, 25, hx("#D8D4C8"))
    }
}

/** The lagoon city: the great dome at the mouth of the canal, palaces, striped poles, gondolas. */
class Venedig(g: Grid) : Kit(g) {
    override val waterTint get() = "#4E8478"
    override val chop get() = 0.18
    override fun scene() {
        hz = .3f; street(81, 0, 69, 4, 7, listOf("#D8B898", "#C89A80", "#E2CCA8"), listOf("#A0583E"), listOf(2), 830, 5, 7); hz = .05f
        // the campanile and the domes of St. Mark's
        tower(81, 12, 5, 29, hx("#B0603E"), hx("#6E9A86"), 9, true, 9); for (c in 11..17) put(53, c, hx("#E8E0CC")); for (c in 12..16) for (r in 54..56) put(r, c, if (c % 2 == 0) hx("#E8E0CC") else hx("#4A4238"))
        for (c in listOf(21, 26, 31)) dome(71, c, 2, hx("#8E9A98")); fill(72, 81, 19, 33, hx("#E6D8BE")); for (c in 20..32 step 3) { window(77, c); put(78, c, hx("#38403E")) }
        hz = 0f
        // Santa Maria della Salute
        val st = hx("#EEE9DC"); val sh = hx("#C4BEB0"); val lead = hx("#8A9CA0")
        dome(60, 62, 3, lead); fill(61, 72, 59, 65, st); for (c in listOf(58, 66)) { tower(74, c, 2, 16, st, lead, 3, every = 20) }
        // the octagon with columns, pediments and the scrolls that carry the drum
        fill(70, 82, 43, 62, st); for (cc in 86..125) { val m = (cc - 86) % 10; if (m in 0..1) for (rr in 142..165) dot(rr, cc, if (m == 0) hx("#FFFFFF") else sh); dot(140, cc, sh); dot(141, cc, hx("#FFFFFF")); dot(152, cc, sh) }
        for (c0 in listOf(92, 102, 112)) { for (k in 0..4) for (cc in c0 - 5 + k..c0 + 5 - k) dot(139 - k, cc, if (k == 0) sh else st); for (rr in 144..149) for (cc in c0..c0 + 1) dot(rr, cc, hx("#4A5254")) }
        for (rr in 150..165) for (cc in 101..107) { val u = abs(cc - 104) / 3.6; if (rr > 150 + 4 * u * u) dot(rr, cc, if (abs(cc - 104) == 3) sh else hx("#3E3A34")) }
        for (c0 in listOf(89, 97, 111, 119)) for (y in -4..4) for (x in -4..4) { val d = hypot(y.toDouble(), x.toDouble()); if (d < 4.4) dot(134 + y, c0 + x, if (d < 1.2 || d > 3.4) sh else st, x * .2) }
        fill(58, 66, 47, 57, st); for (cc in 94..115) { if ((cc - 94) % 5 == 2) for (rr in 120..127) dot(rr, cc, hx("#4E5A5E")); dot(116, cc, sh); dot(131, cc, sh) }
        dome(57, 52, 6, lead); for (y in 0..7) for (x in -2..2) dot(100 - y, 104 + x, if (y in 2..5 && abs(x) % 2 == 1) hx("#4E5A5E") else st, x * .3); for (k in 0..4) for (x in -(4 - k) / 2..(4 - k) / 2) dot(92 - k, 104 + x, lead); dot(87, 104, BRASS); dot(86, 104, BRASS)
        for (cc in 84..127) { dot(166, cc, sh); dot(167, cc, hx("#A8A294")) }
        // palaces in front on the left
        val pal = listOf("#C86A4A", "#E0B078", "#D89A80", "#E8D0A8")
        for ((i, c) in listOf(0, 9, 34).withIndex()) { val w = 8; val h = 13 - i; fill(83 - h, 82, c, c + w - 1, hx(pal[i])); for (r in listOf(82 - h + 3, 82 - h + 7)) for (j in 1 until w - 1 step 2) { window(r, c + j); put(r - 1, c + j, hx("#F0E8D8")) }; roofRow(82 - h, c - 1, c + w, hx("#9A5038"), true); put(82, c + 3, hx("#3A3028")); put(81, c + 3, hx("#3A3028")) }
        // striped mooring poles, moored gondolas
        for (c in listOf(5, 19, 24, 41, 65)) for (r in 80..88) put(r, c, if (r % 2 == 0) hx("#C8322A") else hx("#F4F0E4"))
        val gon = arrayOf("s..........s", ".s........s.", ".bbbbbrrbbb.", "..bbbbbbbb.."); val gp = P('s' to "#C8CCCC", 'b' to "#1E1E22", 'r' to "#B8322A"); art(89, 7, gon, gp); art(90, 21, gon, gp)
        posts(82, 18, 33, 43, 63, h = 3, v = hx("#FFC0A0"))
        val g1 = arrayOf("...p........", "...j........", "s..j.......s", ".s.l..pp..s.", ".bbbbbrrbbb.", "..bbbbbbbb.."); val gpal = gp + P('p' to "#E8C49A", 'j' to "#F4F1E6", 'l' to "#22242A")
        move(Mover(g1, gpal, 104, 0, cols, 90_000, floats = true)); move(Mover(g1, gpal, 122, 0, cols, 120_000, 50_000, floats = true))
        move(Mover(arrayOf("..wwwwwwwwww..", ".wowowowowowo.", "wwwwwwwwwwwwww", ".kkkkkkkkkkkk."), P('w' to "#F4F1E6", 'o' to (if (g.night) "#FFDC90" else "#3E4A54"), 'k' to "#22282E"), 95, 0, cols, 70_000, 20_000, floats = true, lights = "o")); birds(44)
    }
}

/** The iron tower on the Seine, glittering on the hour at night, a boat under the bridge. */
class Paris(g: Grid) : Kit(g) {
    override val waterTint get() = "#56684E"
    override val chop get() = 0.12
    override fun scene() {
        hz = .34f; street(81, 0, 69, 6, 9, listOf("#D8CCB4", "#CFC4AE"), listOf("#7A8690"), listOf(4), 840, 5, 7, 2); hz = 0f
        // the tower
        val iron = hx("#8A6A4C")
        fun half(r: Double) = 1.0 + 27.0 * ((r - 58) / 105.0).coerceAtLeast(0.0).pow(2.35)
        for (rr in 58..163) { val hw = half(rr.toDouble()); val leg = 2.0 + 7.4 * (rr - 58) / 105.0; for (cc in floor(70.5 - hw).toInt()..ceil(70.5 + hw).toInt()) { val d = abs(cc - 70.5); if (d > hw + .3) continue
            val one = rr < 96; val inner = hw - leg; if (!one && d < inner && rr !in 121..124 && rr !in 143..146) { val y = (rr - 146) / 14.0; if (rr in 147..157 && d > inner - 1.6 - 5 * (1 - y).coerceIn(0.0, 1.0).pow(3)) dot(rr, cc, Px.mul(iron, .92)); continue }
            // crossed bars between the edges of each leg
            val u = if (one) (cc - 70.5) / hw else (d - inner) / leg; val edge = d > hw - 1.1 || !one && d < inner + 1.1; val cross = abs(((u * 3 + rr / 5.0) % 1 + 1) % 1 - .5) < .17 || abs(((u * 3 - rr / 5.0) % 1 + 1) % 1 - .5) < .17
            if (edge || cross || rr % 9 == 0) dot(rr, cc, Px.mul(iron, if (edge) 1.08 else .86), if (cc > 70) .9 else -.6) else if ((rr + cc) % 3 != 0) dot(rr, cc, Px.mix(iron, hx("#B8C8CC"), .55)) } }
        for (rr in 48..57) dot(rr, 70, iron); for ((rr, w) in listOf(121 to 13, 122 to 13, 123 to 11, 143 to 21, 144 to 21, 145 to 19, 94 to 4, 95 to 4)) for (cc in 70 - w..71 + w) dot(rr, cc, Px.mul(hx("#A88460"), if (rr % 2 == 1) 1.0 else .8))
        if (lampsOn > .1) { for (r in 34..80 step 3) { val hw = .6 + 13.5 * ((r - 30) / 51.0).pow(2.5); lamp(r, (35 - hw * .8).roundToInt(), amber, .5, 4.0); lamp(r, (35 + hw * .8).roundToInt(), amber, .5, 4.0) }; lamp(26, 35, pale, 1.0, 5.0) }
        fx("sparkle", 32, 80, 35, 13); if (lampsOn > .5) fx("beam", 27, 35, 24)
        // houses with zinc roofs, trees on the quay
        street(82, 0, 17, 8, 10, listOf("#E6DAC0", "#DCCFB4", "#EAE0CA"), listOf("#6E7C88", "#7A8892"), listOf(4), 842, 6, 7, 2); street(82, 53, 69, 8, 10, listOf("#E6DAC0", "#DCCFB4"), listOf("#6E7C88"), listOf(4), 843, 6, 7, 2)
        for (c in 1..69 step 4) if (c !in 20..50 || c % 8 == 1) tree(82, c, if (c in 20..50) 1 else 2); for (r in 83..85) stripe(r, 0, cols, Px.mul(hx("#B8AE98"), if (r == 83) 1.0 else .84)); posts(82, 12, 22, 48, 58)
        // the bridge
        arches(98, 0, cols, 16, { 103 }, hx("#C2B69C"), 2); stripe(97, 0, cols, if (winter) snowRoof else hx("#A89E8A")); posts(97, 7, 23, 39, 55, h = 3); fx("people", 96, 96, 0, 69, 9)
        move(Mover(arrayOf("..rr..", ".rrrrr", "ooooow", "rrrrrH", ".k..k."), P('r' to "#3A7A5A", 'o' to (if (g.night) "#FFDC90" else "#3A4650"), 'w' to "#F4F1E6", 'k' to "#22242A", 'H' to "#FFF2C8"), 96, 0, cols, 26_000, pause = 12_000, lights = "oH"))
        move(Mover(TOUR, P('g' to "#C8DCE4", 'p' to "#F4F1E6", 'o' to (if (g.night) "#FFDC90" else "#4A5A60"), 'w' to "#F4F1E6", 'h' to "#F0ECE0"), 118, 0, cols, 80_000, floats = true, lights = "og")); birds(52, true)
    }
}

/** Big Ben with the real time in spirit, the Houses of Parliament, the wheel, red buses on the bridge. */
class London(g: Grid) : Kit(g) {
    override val waterTint get() = "#6A6A50"
    override val chop get() = 0.25
    override fun scene() {
        hz = .4f; for ((c, w, h) in listOf(Triple(0, 6, 18), Triple(7, 5, 24), Triple(60, 7, 20), Triple(53, 5, 16))) high(81, c, w, h, hx("#8E9AA0")); tower(81, 13, 5, 26, hx("#9AAAB2"), hx("#9AAAB2"), 14, every = 3); hz = 0f
        // the wheel
        val cx = 30.5; val cy = 128.5; val steel = hx("#E4E8EA")
        for (k in 0 until 32) { val a = k * PI / 16; line(cy, cx, cy + 25 * sin(a), cx + 25 * cos(a), hx("#B4BEC4")) }
        for (k in 0 until 360) { val a = k * PI / 180; dot((cy + 26 * sin(a)).roundToInt(), (cx + 26 * cos(a)).roundToInt(), steel); if (k % 2 == 0) dot((cy + 24.4 * sin(a)).roundToInt(), (cx + 24.4 * cos(a)).roundToInt(), hx("#C4CCD0")) }
        for (k in 0 until 32) { val a = k * PI / 16 + .1; val r = cy + 28 * sin(a); val c = cx + 28 * cos(a); if (lampsOn > .3 && k % 2 == 0) lamp((r / 2).toInt(), (c / 2).toInt(), hx("#FF7AB0"), .5, 3.0) else dot(r.roundToInt(), c.roundToInt(), hx("#4E6E84")) }
        for (d in listOf(-11.0, 11.0)) for (w in 0..1) line(cy, cx + w, 164.0, cx + d + w, steel)
        // Parliament
        val st = hx("#CBB280"); val dk = hx("#8E7C5A"); val slate = hx("#5E6A70")
        for (c in 30..69) for (r in 70..82) put(r, c, if (c % 3 == 0) dk else st, if (c % 3 == 0) .5 else -.2); for (c in 31..68 step 3) { window(74, c); window(79, c); put(69, c, st); put(68, c, dk) }
        for (c in 33..69) if (c % 9 < 7) put(69, c, slate); tower(82, 58, 7, 28, st, slate, 0); for (c in 58..64 step 2) for (i in 1..3) put(54 - i, c, st); flag(45, 61, "#28407A", "#C8322A", 8)
        // the clock tower
        for (r in 44..82) for (c in 38..44) put(r, c, if (c % 2 == 0) st else Px.mul(st, .88), if (c > 42) .9 else -.4); for (c in 37..45) { put(43, c, dk); put(54, c, dk) }
        for (r in 45..53) for (c in 37..45) put(r, c, dk); dial(98.5, 82.5, 7.2, if (lampsOn > .3) hx("#FFF6D0") else hx("#F6F2E4"), BRASS, lampsOn > .3)
        fx("clock", 49, 41, 4); for (k in 0..9) { val w = (4.4 * (1 - k / 10.0)).roundToInt(); for (c in 41 - w..41 + w) put(42 - k, c, if (k in 3..4) st else if (white && c < 41) snowC else slate, if (c > 41) .8 else -.5) }; put(32, 41, BRASS); put(31, 41, BRASS)
        if (lampsOn > .3) { lamps += Lamp(49.0, 41.0, 1.0, pale, 8.0); for (c in 32..68 step 6) lamps += Lamp(80.0, c.toDouble(), .6, amber, 6.0) }
        // the bridge with the bus
        arches(94, 0, cols, 14, { 100 }, hx("#7E9A80"), 2); stripe(93, 0, cols, if (winter) snowRoof else hx("#6A8A70")); posts(93, 6, 20, 34, 48, 62, h = 3)
        move(Mover(arrayOf("rrrrrrrr", "rorororo", "rrrrrrrr", "rorooror", "rrrrrrrH", ".k....k."), P('r' to "#D0261E", 'o' to (if (g.night) "#FFDC90" else "#3A4650"), 'k' to "#22242A", 'H' to "#FFF2C8"), 92, 0, cols, 15_000, pause = 5_000, lights = "oH"))
        move(Mover(arrayOf("..kk..", ".kookk", "kkkkkH", ".g..g."), P('k' to "#22242A", 'o' to "#8AA0A8", 'g' to "#5A5A5A", 'H' to "#FFF2C8"), 92, 0, cols, 11_000, 6_000, 9_000, lights = "H")); fx("people", 92, 92, 0, 69, 7)
        move(Mover(TOUR, P('g' to "#C8322A", 'p' to "#F4F1E6", 'o' to (if (g.night) "#FFDC90" else "#4A5A60"), 'w' to "#F4F1E6", 'h' to "#2A4A7A"), 114, 0, cols, 85_000, floats = true, lights = "o")); birds(40)
    }
}

/** Narrow gabled houses on the canal, a brick bridge with lights in its arch, bicycles, house boats. */
class Amsterdam(g: Grid) : Kit(g) {
    override val waterTint get() = "#46523C"
    override val chop get() = 0.03
    override fun scene() {
        hz = .3f; street(80, 0, 69, 14, 17, listOf("#8A5A4A", "#7A6A5A"), listOf("#5A5048"), listOf(0), 850, 6, 7); tower(80, 33, 5, 30, hx("#B0785A"), hx("#5E7A74"), 12, true); hz = 0f
        // tall fronts, each with another gable and white frames
        val walls = listOf("#8E3E30", "#3E3A3A", "#B0603E", "#E0D4BC", "#6A4434", "#2F4A4A", "#A84C38", "#C8A070", "#54453E"); var c = 0; var i = 0
        while (c < cols) { val w = 6 + (hs(i, 1, 852) * 2).toInt(); val h = 17 + (hs(i, 2, 852) * 6).toInt(); val v = hx(walls[i % walls.size])
            for (k in 0 until h) for (j in 0 until w) put(81 - k, c + j, Px.mul(v, if (j == w - 1) .74 else .95 + .08 * hs(k, c + j, 853)), if (j == w - 1) .8 else -.2)
            for (k in 3 until h - 1 step 4) for (j in 1 until w - 1 step 2) { window(81 - k, c + j); put(81 - k - 1, c + j, hx("#F0EADC")) }; put(81, c + 1, hx("#2A4A3A")); put(80, c + 1, hx("#2A4A3A"))
            when (i % 3) { 0 -> for (k in 0..(w - 1) / 2) for (j in k until w - k) put(81 - h - k, c + j, if (j == k || j == w - 1 - k) (if (winter) snowC else hx("#F0EADC")) else v)
                1 -> { for (j in 1 until w - 1) for (k in 0..2) put(81 - h - k, c + j, if (j == 1 || j == w - 2) hx("#F0EADC") else v); for (j in 2 until w - 2) put(78 - h, c + j, if (winter) snowC else hx("#F0EADC")) }
                else -> for (j in -1 + 1 until w) { put(81 - h, c + j, hx("#F0EADC")); put(80 - h, c + j, if (winter) snowC else hx("#D8CCB4")) } }
            put(79 - h, c + w / 2, hx("#4A3A2E")); c += w; i++ }
        stripe(82, 0, cols, if (winter) snowRoof else hx("#8E8072")); for (r in 83..84) stripe(r, 0, cols, Px.mul(hx("#7A5A48"), if (r == 83) 1.0 else .8)); for (x in listOf(4, 16, 54, 66)) tree(82, x, 3); posts(82, 10, 28, 44, 60, h = 3)
        // house boats
        for ((x, v) in listOf(2 to "#3A6A5A", 48 to "#A8482E")) { art(88, x, arrayOf("..wwwwwwwww...", "..wowowowow...", "hhhhhhhhhhhhhh", ".hhhhhhhhhhhh."), mapOf('w' to hx("#E8DCC0"), 'h' to hx(v))); for (k in 3..9 step 2) put(84, x + k, if (month in 4..9) hx("#E0483A") else leaf) }
        // the bridge with a string of lights
        for (x in 0 until cols) { val d = (100 - 5 * cos((x - 35) / 35.0 * PI / 2)).roundToInt(); put(d - 2, x, if (x % 2 == 0) hx("#3A3E3E") else 0xFF2A2E2E.toInt()); put(d, x, if (winter) snowRoof else hx("#C8B89C")); val a = abs(x - 35) / 15.0; for (r in d + 1..110) if (a >= 1 || r < 108 - 9 * sqrt(1 - a * a)) put(r, x, Px.mul(hx("#96523E"), (if ((r + x / 3) % 2 == 0) 1.0 else .88)), .1) else if (r < 109 - 9 * sqrt(1 - a * a)) { if (lampsOn > .3 && x % 2 == 0) lamp(r, x, pale, .5, 3.0) else put(r, x, hx("#E8DCC4")) } }
        for (x in listOf(24, 28, 42, 46)) art(95, x, BIKE.takeLast(1).toTypedArray(), P('o' to "#3A3A3A")).also { put(94, x + 1, hx("#C8452E")) }
        for ((k, v) in listOf("#E0483A", "#2F8A8A", "#F2C83A").withIndex()) move(Mover(BIKE, P('h' to "#E8C49A", 'j' to v, 'o' to "#2A2A2A"), 82, 0, cols, 17_000L + k * 5_000, k * 9_000L, 6_000, dry = true))
        move(Mover(TOUR, P('g' to "#D8E4E4", 'p' to "#F4F1E6", 'o' to (if (g.night) "#FFDC90" else "#4A5A60"), 'w' to "#F4F1E6", 'h' to "#2F6A8A"), 122, 0, cols, 75_000, floats = true, lights = "og"))
        move(Mover(arrayOf("....w", "wwwwo", ".bbb."), P('w' to "#6A8A6A", 'o' to "#E8C83A", 'b' to "#A8906A"), 116, 0, cols, 160_000, floats = true, night = false)); birds(46)
    }
}

/** The stone bridge with its statues and towers over the Vltava, the castle and the cathedral above. */
class Prag(g: Grid) : Kit(g) {
    override val waterTint get() = "#48584C"
    override val chop get() = 0.1
    override fun scene() {
        hz = .2f; land(Outline(0, 68, 14, 62, 26, 59, 46, 59, 58, 64, 70, 70), 0, cols, shore, leaf, hx("#5E7E50"), 860)
        // the castle
        fill(54, 60, 14, 56, hx("#E2D2AC")); for (c in 16..54 step 3) window(57, c); roofRow(53, 13, 57, hx("#96523C"), true); roofRow(52, 14, 56, hx("#96523C"), false)
        val go = hx("#6E6A62"); for (c in listOf(30, 34)) tower(53, c, 3, 9, go, go, 9); tower(53, 40, 4, 12, go, hx("#5E8A7A"), 10, true); fill(46, 53, 33, 42, go); for (c in 34..41 step 2) put(49, c, hx("#38403E")); hz = .04f
        val walls = listOf("#E8D0A0", "#E0B890", "#D8C8A8", "#C89A80", "#EADFC8"); val roofs = listOf("#A0523A", "#B05E42", "#8E4632")
        street(72, 0, 69, 4, 6, walls, roofs, listOf(0, 2), 864, 4, 6); dome(65, 18, 3, hx("#5E9A84")); fill(66, 71, 15, 21, hx("#E8DCC0")); put(61, 18, BRASS); put(60, 18, BRASS); tower(71, 23, 3, 9, hx("#E8DCC0"), hx("#5E9A84"), 4)
        street(80, 0, 69, 5, 7, walls, roofs, listOf(0, 2), 866, 4, 6); hz = 0f
        // the bridge with towers at both ends and statues
        val st = hx("#A89A7E"); arches(86, 0, cols, 12, { 96 }, st, 2); stripe(85, 0, cols, if (winter) snowRoof else Px.mul(st, .9))
        for (c in 3..66 step 6) { put(84, c, Px.mul(st, .8)); put(83, c, hx("#4A463E")); put(82, c, hx("#4A463E")) }; for (c in 0..69 step 12) for (r in 95..98) for (j in -2..2) if (abs(j) <= 98 - r + 1) put(r, c + j, Px.mul(st, .86))
        for ((c, h) in listOf(1 to 22, 60 to 26)) { tower(85, c, 7, h, hx("#7E7462"), hx("#4E5456"), 11); for (j in listOf(0, 6)) for (k in 0..3) put(85 - h - k, c + j, hx("#4E5456")); for (r in 80..85) for (j in 2..4) put(r, c + j, hx("#2C2824")) }
        posts(84, 12, 24, 36, 48, h = 3); fx("people", 84, 85, 8, 60, 12)
        for (i in 0..2) move(Mover(arrayOf("...wo", "wwww."), P('w' to "#FBFAF4", 'o' to "#F08A2C"), 106 + i * 4, 0, cols, 180_000, i * 12_000L, floats = true, night = false)); boat(122, 90_000, "#8A5A36"); birds(42, true)
    }
}

/** The yellow tram on its steep street, tiled houses, the red bridge over the Tejo behind. */
class Lissabon(g: Grid) : Kit(g) {
    override fun scene() {
        dry()
        range(Outline(0, 72, 20, 70, 50, 71, 70, 69), hx("#7E908A"), .5, 870, 90, false)
        hz = .16f; for (r in 73..90) for (c in 0 until cols) put(r, c, Px.mul(hx("#6EA0A8"), .92 + .16 * Noise.soft(c / 5.0, r / .8, 872))); val red = hx("#B8503A")
        for (c in 0 until cols) { put(68, c, red); if (c % 3 == 0) put(69, c, red) }; for (c0 in listOf(22, 50)) { for (r in 48..76) { put(r, c0, red); put(r, c0 + 2, red); if (r % 6 == 0) put(r, c0 + 1, red) } }
        for (c in 0 until cols) { val y = if (c in 23..50) 49 + (17 * (1 - ((c - 36.5) / 13.5).pow(2))) else 49 + abs(if (c < 23) c - 23 else c - 50) * .9; if (y < 68) { put(y.roundToInt(), c, red); if (c % 3 == 0) for (r in y.roundToInt()..67 step 2) put(r, c, Px.mix(red, hx("#B8B8B0"), .5)) } }
        hz = 0f
        // both sides of the street
        for (r in 86 until rows) for (c in 0 until cols) if (r > 88 + abs(c - 35) / 3) put(r, c, Px.mul(hx("#D8CCB4"), .9 + .16 * hs(r, c, 877)))
        val walls = listOf("#F0D890", "#E8A088", "#8AB4C4", "#F4ECDC", "#D86A54", "#A8C8A8"); val roof = hx("#B0623E")
        fun side(cs: List<Int>, w: Int, base: (Int) -> Int, dir: Int, k: Int) { for ((i, c) in cs.withIndex()) { val b = base(i); val h = 17 + (hs(i, k, 874) * 5).toInt(); val v = hx(walls[(i * 2 + k) % walls.size])
            for (y in 0 until h) for (j in 0 until w) put(b - y, c + j, Px.mul(v, .93 + .1 * hs(b - y, c + j, 875)), dir * .6); for (y in listOf(3, 8, 13)) for (j in 1 until w - 1 step 3) { window(b - y, c + j); window(b - y - 1, c + j); for (x in -1..3) { dot(2 * (b - y) + 2, 2 * (c + j) + x, hx("#2E3234")); if (x % 2 != 0) dot(2 * (b - y) + 1, 2 * (c + j) + x, hx("#3A3E40")) } }
            roofRow(b - h, c - 1, c + w, roof, true); roofRow(b - h - 1, c, c + w - 1, roof, false); for (y in 0..2) put(b - y, c + w - 2, hx(listOf("#2F6A5A", "#7A3A2A", "#2F4A7A")[i % 3])) } }
        side(listOf(14, 7, 0), 8, { 92 + it * 9 }, 1, 1); side(listOf(47, 54, 62), 8, { 92 + it * 9 }, -1, 2)
        // the street runs down towards the viewer, cobbles and rails
        for (r in 88 until rows) { val hw = 12 + (r - 88) * .50; for (c in 0 until cols) { val d = abs(c - 35.0); if (d <= hw + 40 && (d <= hw || r > 110)) put(r, c, if (d > hw) Px.mul(hx("#D8CCB4"), .9 + .16 * hs(r, c, 877)) else if (abs(d - hw * .22) < .55) hx("#6A7074") else Px.mul(hx("#9A9184"), if ((r + c) % 2 == 0) .92 else 1.04)) } }
        posts(100, 20, 50, h = 6); posts(120, 9, 61, h = 7)
        // the wires, paper garlands in June
        for (c in 22..48) put((66 + 5 * (1 - ((c - 35) / 13.0).pow(2))).roundToInt() + 10, c, hx("#4A4A48")); if (month == 6) for (c in 22..48 step 2) put((77 + 5 * (1 - ((c - 35) / 13.0).pow(2))).roundToInt() + 1, c, hx(listOf("#E0483A", "#F2C83A", "#3E8A62", "#3A7AC8")[c / 2 % 4]))
        val tram = arrayOf(".......p.......", "....wwwwwww....", "..wwwwwwwwwww..", "..yyyyy28yyyy..".replace("28", "bb"), "..yooyoooyooy..", "..yooyoooyooy..", "..yooyoooyooy..", "..wwwwwwwwwww..", "..yyyyyyyyyyy..", "..yHyyyyyyyHy..", "..yyyyyyyyyyy..", "..kkkkkkkkkkk..", "...k.......k...")
        fx("people", 112, 128, 4, 66, 7)
        move(Mover(tram, P('p' to "#3A3A3A", 'w' to "#F4F0E0", 'y' to "#F2B81E", 'b' to "#2A2A2A", 'o' to (if (g.night) "#FFDC90" else "#3E4C54"), 'k' to "#3A3634", 'H' to "#FFF6D8"), 102, 28, 45, 26_000, 0, 6_000, lights = "oH", climb = 44, fixed = true))
        birds(40)
    }
}

/** The curved viaduct in the Highlands with a steam train, Loch Shiel, heather in late summer. */
class Glenfinnan(g: Grid) : Kit(g) {
    override val waterTint get() = "#2A3E44"
    override fun scene() {
        val heath = if (month in 8..9) hx("#9A6A86") else if (month in 10..12 || month <= 3) hx("#8E7448") else hx("#7A9250")
        range(Outline(0, 56, 10, 50, 18, 46, 26, 52, 34, 58, 44, 52, 52, 44, 58, 42, 64, 48, 70, 53), hx("#7A8A86"), .42, 880)
        hz = .18f; land(Outline(0, 60, 12, 57, 24, 62, 36, 68, 50, 62, 60, 56, 70, 58), 0, cols, shore, hx("#7A8250"), heath, 884); hz = .05f
        land(Outline(0, 68, 14, 70, 30, 76, 46, 77, 60, 71, 70, 66), 0, cols, shore, hx("#7E8E50"), heath, 886); pine(80, 0, 16, 4, 5, 888); pine(81, 56, 69, 4, 5, 889); hz = 0f
        // the viaduct in a bend, the near arches larger
        fun deck(x: Double) = 134 - 9 * sin(x / 134 * PI / 2)
        val conc = hx("#BDB5A4"); var x0 = 6.0; var n = 0
        for (cc in 6..135) { val d = deck(cc.toDouble()).roundToInt(); for (k in 0..3 + cc / 60) dot(d + k, cc, if (k == 0) (if (winter) snowRoof else hx("#D8D2C2")) else if (k == 2) Px.mul(conc, .74) else conc) }
        while (n < 21 && x0 < 134) { val w = 6.0 + 7.0 * (x0 / 134); val pier = .9 + .9 * x0 / 134
            for (cc in x0.roundToInt()..min(135, (x0 + w).roundToInt())) { val d = deck(cc.toDouble()) + 4 + cc / 60; val foot = 152 + 9 * (cc / 134.0) - 5 * exp(-((cc - 128) / 9.0).pow(2)) - 5 * exp(-((cc - 6) / 10.0).pow(2)); val u = min(cc - x0, x0 + w - cc); val rad = w / 2 - pier
                for (rr in d.toInt()..foot.toInt()) { val y = d + rad + 1 - rr; val open = if (y > 0) { val x = w / 2 - u; x * x + y * y < rad * rad } else u > pier; if (!open) dot(rr, cc, Px.mul(conc, (.88 + .14 * fh(rr, cc, 891)) * (if (cc - x0 in .6..w / 2) .74 else 1.0)), if (cc - x0 in .6..w / 2) .9 else -.3) } }
            x0 += w; n++ }
        // the monument at the loch, the islet
        tower(83, 34, 2, 9, hx("#C8C0AE"), hx("#C8C0AE"), 0, every = 20); put(74, 34, hx("#8A8272")); put(73, 34, hx("#8A8272")); for (c in 28..42) put(83, c, grass)
        for ((r, c0, w) in listOf(Triple(98, 52, 9), Triple(114, 12, 10))) { for (k in 0..2) for (c in c0 - w + k * 3..c0 + w - k * 3) put(r - k, c, if (k == 0) hx("#6E685C") else if (winter) snowC else heath); pine(r - 2, c0 - 5, c0 + 5, 3, 6, 893) }
        // the steam train
        val tr = arrayOf("ccccc.ccccc.ccccc.cc.d.k", "owowo.owowo.owowo.oogggg", "mmmmm.mmmmm.mmmmm.rrrrrH")
        move(Mover(tr, P('c' to "#D8CCB0", 'o' to "#5E2A2A", 'w' to (if (g.night) "#FFDC90" else "#3A4644"), 'm' to "#6A2A2C", 'd' to "#D9A441", 'k' to "#241F1C", 'g' to "#22262A", 'r' to "#8A2A24", 'H' to "#FFF2C8"), 65, 4, 66, 17_000, pause = 40_000, lights = "wH", oneWay = true, own = false, climb = -4))
        fx("trail", 60, 4, 66, 17_000, 57_000, tr[0].length)
        art(94, 20, arrayOf("h..h...", ".hh....", "..bb...", "..bbbbb", "...bbbb", "...b..b"), P('h' to "#6A4A30", 'b' to "#9A6238")); for (k in 0..1) for (c in 14 + k * 2..30 - k * 2) put(95 + 1 - k, c, if (winter) snowC else grass)
        boat(124, 110_000, "#3A5A4A"); birds(44, true)
    }
}

/** Black sand, a wide waterfall, a geyser, a glowing volcano, northern lights on clear winter nights. */
class Island(g: Grid) : Kit(g) {
    override val waterTint get() = "#2A4A58"
    override val chop get() = 0.3
    override fun scene() {
        // the volcano far behind
        hz = .34f; for (c in 0 until cols) for (r in Outline(0, 74, 14, 70, 26, 58, 32, 51, 38, 51, 44, 57, 56, 68, 70, 72).at(c).roundToInt() until shore) { val q = Noise.soft(c / 2.4, r / 2.4, 900); put(r, c, if (r < 60 + q * 8 && !(c in 33..37)) snowC else Px.mul(hx("#5A5658"), .85 + .3 * q), if (c < 35) -.8 else .8) }
        hz = .1f; for ((r, c) in listOf(51 to 33, 51 to 34, 51 to 36, 52 to 35, 53 to 35, 54 to 35, 55 to 36, 56 to 36, 57 to 37, 58 to 37, 59 to 38, 60 to 38)) put(r, c, if (hs(r, c, 902) > .5) hx("#FF9A3A") else hx("#FF5A26"), 0.0, LIGHT); if (lampsOn > .1) lamps += Lamp(52.0, 35.0, 1.2 * lampsOn, hx("#FF6A2A"), 12.0)
        fx("sparks", 50, 35, 6); fx("steam", 49, 35, 18, 0, 0, a = hx("#8A8484"))
        // the cliff with moss and the fall
        val moss = if (month in 5..9) hx("#7FA444") else hx("#8E8A4E"); hz = .03f
        for (c in 0 until cols) { val t = Outline(0, 58, 8, 56, 16, 58, 24, 60, 28, 66, 32, 78, 36, 84, 52, 84, 58, 76, 64, 70, 70, 66).at(c).roundToInt(); for (r in t..84) { val q = Noise.soft(c / 1.6, r / 6.0, 904); put(r, c, if (r < t + 3 + q * 4) (if (winter) snowC else moss) else Px.mul(if (q > .55) hx("#5E5650") else hx("#474240"), .9 + .2 * hs(r, c, 905)), if (q > .5) .7 else -.4) } }
        for (r in 59..85) for (c in 10..18) put(r, c, if (Noise.soft(c / .9, r / 6.0, 906) > .7) hx("#A8C4C8") else hx("#ECF4F2")); fx("fall", 10, 59, 85, 9); fx("steam", 86, 14, 10, 0, 0, a = hx("#F0F4F2")); hz = 0f
        // the black beach held in front of the water on the right with a geyser, sheep and a red church
        for (c in 0 until cols) for (r in Outline(0, 160, 30, 160, 34, 104, 42, 98, 54, 94, 70, 92).at(c).roundToInt()..min(rows - 1, Outline(0, 90, 34, 105, 44, 112, 56, 116, 70, 118).at(c).roundToInt())) put(r, c, if (winter && hs(r, c, 908) < .8) snowC else if (Noise.clouds(c / 4.0, r / 2.0, 909) > .56) moss else Px.mul(hx("#4A4646"), .85 + .3 * hs(r, c, 910)))
        for (c in 48..56) put(104, c, hx("#9AC4C8")); fx("steam", 103, 52, 26, 24_000, 7_000, a = hx("#F6FAFA"))
        art(97, 60, arrayOf("...f..", "..RR..", "..WW..", "..WWnn", "WWWWnn".replace("nn", "WW"), "WoWWoW"), P('f' to "#D8D4C8", 'R' to "#C8322A", 'W' to "#F2EEE2", 'n' to "#C8322A")); for ((r, c) in listOf(108 to 60, 110 to 64, 109 to 44)) { put(r, c, hx("#F4F0E6")); put(r, c + 1, hx("#F4F0E6")); put(r, c + 2, hx("#2A2A2A")) }
        // basalt stacks in the sea
        for ((c0, h) in listOf(6 to 13, 12 to 9, 17 to 5)) for (k in 0..h) for (c in c0 - (h - k) / 5..c0 + (h - k) / 4) put(122 - k, c, Px.mul(hx("#3E3A3C"), .85 + .3 * hs(k, c, 911)), if (c > c0) .8 else -.3)
        for ((i, r) in listOf(124, 130).withIndex()) move(Mover(arrayOf("....w....", ".bbbbbb..", "bbbbbbbbb"), P('w' to "#E8F0F0", 'b' to "#3A4A56"), r, 20, 66, 60_000, i * 30_000L, 50_000, night = false)); birds(52)
    }
}

/** Yachts under stacked houses, the palace on its rock, racing cars along the quay in May. */
class Monaco(g: Grid) : Kit(g) {
    override val waterTint get() = "#1E5E88"
    override val chop get() = 0.1
    override fun scene() {
        hz = .34f; land(Outline(0, 50, 12, 46, 24, 42, 34, 45, 46, 40, 56, 44, 70, 48), 0, cols, shore, hx("#8E9280"), hx("#6E8060"), 920); hz = .08f
        val w = listOf("#F0E2C4", "#E8C8A0", "#F4ECDC", "#E0B090", "#D8D4C8"); val f = listOf("#B86A4C", "#D8D0C0"); 
        for ((i, b) in listOf(56, 63, 70, 77).withIndex()) { hz = .22f - i * .05f; street(b, 14 - i * 3, 69, 4, 8, w, f, listOf(1, 2, 2), 922 + i, 5, 8); for (c in 14..69 step 3) if (hs(c, i, 929) > .45) tree(b + 1, c, 1, hx("#5E8450")) }
        for ((c, h) in listOf(30 to 24, 57 to 27)) high(77, c, 6, h, hx("#E2DED2")); hz = 0f
        street(82, 18, 69, 5, 8, w, f, listOf(1, 2), 928, 5, 8, 2); for (c in 20..66 step 5) palm(82, c, 5)
        // the palace on its rock at the left
        for (c in 0..18) for (r in Outline(0, 64, 12, 65, 16, 70, 19, 82).at(c).roundToInt()..86) { val q = Noise.clouds(c / 2.0, r / 5.0, 930); put(r, c, if (q > .58) leaf else Px.mul(hx("#B8A888"), .8 + .34 * q), .5) }
        fill(57, 64, 0, 12, hx("#EAD2B0")); for (c in 1..11 step 3) window(60, c); for (c in 0..12 step 2) put(56, c, hx("#EAD2B0")); tower(64, 10, 4, 14, hx("#E2C8A4"), hx("#E2C8A4"), 0); for (c in 10..13 step 2) put(50, c, hx("#E2C8A4")); flag(44, 4, "#D8322A", "#F4F1E6", 13)
        // quay, moored yachts
        stripe(83, 0, cols, hx("#C8C0B0")); stripe(84, 0, cols, hx("#9A9486")); posts(83, 24, 38, 52, 66, h = 3)
        for ((r, c) in listOf(90 to 20, 90 to 36, 90 to 53, 100 to 0, 101 to 56)) art(r, c, YACHT, mapOf('m' to hx("#D8D4C8"), 'w' to hx("#F8F6EE"), 'h' to (if (c % 3 == 0) hx("#22365A") else hx("#F0ECE0"))))
        for ((r, c) in listOf(90 to 16, 90 to 50, 101 to 15)) { for (i in 1..10) put(r - i, c + 1, hx("#E4E0D4")); for (j in 0..2) put(r, c + j, hx("#F4F1E6")) }
        move(Mover(YACHT, P('m' to "#D8D4C8", 'w' to "#F8F6EE", 'o' to (if (g.night) "#FFDC90" else "#3A4A54"), 'h' to "#F0ECE0"), 118, 0, cols, 90_000, floats = true, lights = "o")); sail(130, 160_000)
        if (month == 5) for ((i, v) in listOf("#D8261E", "#F2B81E", "#2FA0A8", "#2A4A9A").withIndex()) move(Mover(arrayOf("w..h...", "vvvvvvv", "kk..kk."), P('w' to "#2A2A2A", 'h' to "#F4F1E6", 'v' to v, 'k' to "#22242A"), 83, 18, 69, 2_600, i * 900L, 7_000, night = false, oneWay = true)) else move(Mover(CAR, P('g' to "#8AA0A8", 'T' to "#B8322A", 'b' to "#C8322A", 'H' to "#FFF2C8", 'k' to "#22242A"), 83, 18, 69, 9_000, pause = 8_000, lights = "H")); birds(44)
    }
}
