package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/** St. Moritz: the view across the lake to the village, the hill with the ski run, the far peak. */
fun Grid.stMoritz() {
        val hazeCol = if (laden) Px.mix(skyLow, Px.hx("#8A97A0"), .8 * dayness) else skyLow
        track = doubleArrayOf(X(30).toDouble(), Y(98).toDouble(), L(25).toDouble(), L(7.5).toDouble())
        road = shore - 1
        waterFarDay = Px.hx("#2C6064"); waterNearDay = Px.hx("#173C46")
        // like the view across the lake: one far snowy peak, then low, round, wooded hills with clearings
        val walk = Random(8); var drift = 0.0
        val jag = DoubleArray(cols) { drift = (drift + (walk.nextDouble() - .5) * 1.2).coerceIn(-1.5, 1.5); drift }
        fun bump(x: Double, at: Double, wd: Double) = exp(-((x - at) / wd).pow(2))
        run {
            val peak = IntArray(cols) { c -> val x = xd(c); Y(min(44 + abs(x - 68) * 1.25, 49 + abs(x - 44) * 1.1) + jag[c] * .6) }
            for (c in 0 until cols) for (r in peak[c] until shore) {
                val d = r - peak[c]
                val cap = if (snowAmt > 0) d < L(7) || n(r, c) > .8 else d < 2
                val alpen = if (cap && alt > -2 && alt < 5 && cover < .7) .55 * (1 - abs(alt - 1.5) / 3.5).coerceIn(0.0, 1.0) else 0.0
                put(r, c, Px.mix(Px.mix(if (cap) Px.mul(SNOW, .8) else Px.mul(ROCK, .8), ALPEN, alpen), hazeCol, .5 * (1 - alpen)))
            }
        }
        val back = IntArray(cols) { c -> val x = xd(c)
            Y(57 - 6 * bump(x, 58.0, 13.0) - 4 * bump(x, 34.0, 10.0) - 3 * bump(x, 74.0, 8.0) + .8 * sin(x / 3.1) + jag[c] * .4) }
        for (c in 0 until cols) for (r in back[c] until shore) {
            val clearing = snowAmt > 0 && (m(r, c) > .78 || (yd(r) in 60.0..64.0 && xd(c) in 46.0..54.0) || (yd(r) in 58.0..61.0 && xd(c) in 64.0..69.0))
            val larch = inp.month == 10 && m(r + 9, c + 3) > .55
            put(r, c, Px.mix(if (clearing) Px.mul(SNOW, .8) else if (larch) Px.mul(LARCH, .85) else fir(r, c, if ((r + c) % 3 != 0) .95 else .75, .62 * Scene.smooth(0.0, 5.0, (r - back[c]).toDouble())), hazeCol, .25))
        }
        val far = IntArray(cols) { c -> val x = xd(c); Y(66 - 4 * bump(x, 62.0, 9.0) - 2.5 * bump(x, 44.0, 7.0) + .6 * sin(x / 2.2)) }
        for (c in 0 until cols) for (r in far[c] until shore) {
            val clearing = snowAmt > 0 && m(r, c) > .8
            put(r, c, if (clearing) Px.mul(SNOW, .85) else if (!laden && snowAmt == 0.0 && yd(r) > 72) Px.mul(Px.hx("#4C7A42"), .85 + .2 * m(r * 2, c)) else fir(r, c, if ((r + c) % 4 != 0) 1.0 else .8, .66 * (1 - Scene.smooth(70.0, 76.0, yd(r)))))
            if (r == far[c] && (laden || c % 2 == 0) && snowAmt > 0) put(r, c, Px.mul(SNOW, if (laden) .98 else .75))
        }
        // low cloud on the hills when it is overcast
        // forested hill with a ski run down from the top
        fun pisteX(y: Double) = 9.0 + (y - 45) * 0.62 + 1.2 * sin(y / 3.0)
        fun pisteHalf(y: Double): Double = if (y > 61) 1.4 + (y - 61) * .8 else 1.4
        fun onPiste(x: Double, y: Double): Boolean = y in 45.0..63.0 && abs(x - pisteX(y)) < pisteHalf(y)
        val hill = IntArray(cols) { c -> val x = xd(c); Y(40 + max(0.0, x - 4) * .55 + 1.2 * sin(x / 2.3)) - (if (c % 3 == 1) 1 else 0) }
        // the wood starts below an open white top, stands thick beside the run and thins out toward the village
        fun dens(r: Int, c: Int): Double {
            val y = yd(r); val near = y in 46.0..63.0 && abs(xd(c) - pisteX(y)) < 6
            return max(if (near) .92 else 0.0, .74 * Scene.smooth(3.0, 9.0, (r - hill[c]).toDouble())) * (1 - Scene.smooth(62.0, 68.0, y))
        }
        for (c in 0 until cols) {
            for (r in hill[c] until shore) {
                val slope = onPiste(xd(c), yd(r))
                val larch = inp.month == 10 && m(r + 9, c + 3) > .55
                val v = if ((slope || (m(r, c) > .77 && !laden)) && snowy(r, c)) Px.mul(SNOW, if (slope) 1.06 else .86)
                    else if (slope) Px.hx("#5C8A4C") else if (larch) LARCH else if (!laden && yd(r) > 64 + 3 * m(r, c)) Px.mul(Px.hx("#4C7A42"), .85 + .25 * m(r * 2, c)) else fir(r, c, if ((r + c) % 3 != 0) 1.0 else .78, dens(r, c))
                put(r, c, v)
                if (slope) onRun[r * cols + c] = true
            }
            put(hill[c], c, if ((laden || c % 2 == 0) && snowAmt > 0) Px.mul(SNOW, if (laden) 1.05 else .8) else fir(hill[c], c, .9))
        }
        // antenna on the hill
        val ac = X(7)
        for (r in Y(31) until Y(40)) put(r, ac, Px.hx("#5A5A5A"))
        for (r in Y(31) until Y(40) step 3) { put(r, ac - 1, Px.hx("#444444")); put(r, ac + 1, Px.hx("#444444")) }
        antenna = listOf(intArrayOf(Y(30), ac), intArrayOf(Y(35), ac))
        for (a in antenna) put(a[0], a[1], if (night) RED else Px.hx("#6A3A36"), if (night) LIGHT else LAND)
        // floodlights along the ski run: on in the evening in winter, from dusk to 22:00
        floodOn = snowAmt > 0 && alt < -1 && (h >= 12 && h < 22.0)
        run {
            var y = 46.0
            while (y < 62.0) {
                val r = Y(y); val c = X(pisteX(y) - 1.9)
                put(r + 1, c, Px.hx("#3A3A3A")); put(r, c, if (floodOn) FLOOD else Px.hx("#6A6A66"), if (floodOn) LIGHT else LAND)
                if (floodOn) flood += intArrayOf(r, c)
                y += 4.0
            }
        }
        // a gondola line from the village up the hill, with a small station at the top
        val gTop = doubleArrayOf(X(3.0).toDouble(), Y(42.0).toDouble()); val gLow = doubleArrayOf(X(25.0).toDouble(), Y(71.0).toDouble())
        run {
            val steps = (hypot(gLow[0] - gTop[0], gLow[1] - gTop[1]) * 1.5).toInt()
            for (i in 0..steps) {
                val f = i.toDouble() / steps; val c = (gTop[0] + (gLow[0] - gTop[0]) * f).roundToInt(); val r = (gTop[1] + (gLow[1] - gTop[1]) * f + 1.2 * sin(PI * f)).roundToInt()
                if (i % 2 == 0) { val k = r * cols + c; if (k in col.indices && kind[k] != LIGHT) col[k] = Px.mix(col[k], Px.hx("#1A1A1A"), .55) }
            }
            val tc = gTop[0].toInt(); val tr = gTop[1].toInt()
            for (dc in -1..1) { put(tr, tc + dc, Px.hx("#4A4440")); put(tr - 1, tc + dc, snowOr(tr, tc, Px.mul(SNOW, .9), Px.hx("#5A5450"))) }
            put(tr, tc, if (night) WARM else WIN_OFF, if (night) LIGHT else LAND); if (night) lights += doubleArrayOf(tr.toDouble(), tc.toDouble(), .8)
        }

        // Engadin houses: light plaster in a few tones, a shaded side, eaves that cast a line,
        // low gable roofs under snow, a chimney now and then; hotels with a cornice, an attic floor and floor bands.
        val plaster = intArrayOf(Px.hx("#E2D9C6"), Px.hx("#D8C7A6"), Px.hx("#E6DFD2"), Px.hx("#CDB08C"), Px.hx("#D6C2B4"), Px.hx("#C9BFA9"))
        val glass = Px.hx("#2B3440")
        val palR = Y(74) - Palace.coarse.size + 1; val palC = X(14.4)                          // Badrutt's Palace stands here, nothing hides behind it
        fun block(c0: Int, base: Int, w: Int, h: Int, pid: Int, pitch: Boolean) {
            if (base < Y(76) + 1 && base > palR && c0 <= palC + 15 && c0 + w > palC - 1) return
            val wall = Px.mul(plaster[Math.floorMod(pid * 7 + 3, plaster.size)], .72)
            val hotel = !pitch && h >= 5
            for (r in base - h until base) for (c in c0 until c0 + w) {
                var v = if (c == c0 + w - 1 && w > 2) Px.mul(wall, .78) else wall          // shaded right side
                if (hotel && (base - r) % 2 == 0 && r < base - 1) v = Px.mul(v, .9)       // floor bands
                put(r, c, v)
            }
            for (c in c0 until c0 + w) put(base - h, c, Px.mul(wall, .62))                // shadow under the eaves
            if (!pitch) {
                val top = base - h - 1
                for (c in c0 - 1..c0 + w) put(top, c, if (snowAmt > 0) Px.hx("#6A6664") else Px.hx("#4A4440"))   // cornice
                if (hotel && w >= 5) {                                                     // attic floor, set back
                    for (c in c0 + 1 until c0 + w - 1) put(top - 1, c, Px.mul(wall, .85))
                    for (c in c0 + 2 until c0 + w - 2 step 2) win(top - 1, c, pid * 50 + 40 + c)
                    for (c in c0..c0 + w - 1) put(top - 2, c, snowOr(base, c, Px.mul(SNOW, 1.12), Px.hx("#5A5450")))
                } else for (c in c0 - 1..c0 + w) put(top - 1, c, snowOr(base, c, Px.mul(SNOW, 1.12), Px.hx("#5A5450")))
            } else {
                // low gable with an overhang of one dot on each side
                val mid = c0 + (w - 1) / 2.0
                val rh = (w + 3) / 4 + 1
                for (i in 0 until rh) {
                    val half = (i + 1) * (w + 2) / (2.0 * rh)
                    val r = base - h - rh + i
                    for (c in ceil(mid - half).toInt()..floor(mid + half).toInt()) if (c in c0 - 1..c0 + w) {
                        val v = if (i == rh - 1) (if (snowAmt > 0) Px.mix(SNOW, Px.hx("#4A4A4E"), .55) else Px.hx("#3E3A36"))   // roof edge
                            else Px.mul(snowOr(base, c, SNOW, ROOF_SUMMER), if (snowAmt > 0) (if (c <= mid) 1.12 else .9) else if (c <= mid) 1.0 else .82)
                        put(r, c, v)
                    }
                }
                if (pid % 3 == 0 && w >= 4) {                                              // chimney
                    val cc = (mid + w / 4.0).toInt(); val rr = base - h - rh + rh / 2
                    put(rr - 1, cc, Px.hx("#5A504A")); put(rr - 2, cc, Px.hx("#5A504A")); chimneys += intArrayOf(rr - 3, cc)
                }
            }
            var k = 0
            val small = h <= 4
            val rStart = base - h + (if (small) 1 else 2)
            for (r in rStart until base - (if (small) 0 else 1) step 2) for (c in c0 + 1 until c0 + w - 1 step 2) {
                val i = r * cols + c
                win(r, c, pid * 50 + k); k++
                if (i in kind.indices && kind[i] == LAND) col[i] = glass                        // dark window glass
            }
            put(base - 1, c0 + w / 2, Px.hx("#3A2A1E"))                                    // door
        }
        val rt = Random(21); var pid = 1
        // grand hotels on the slope, rising to the left
        block(X(-10), Y(77), 4, 4, pid++, false); block(X(-5), Y(76), 5, 5, pid++, true)
        var cd = 0
        while (cd < 40) {
            val w = rt.nextInt(3) + 3; val base = 76 - (max(0, 30 - cd) * .18).toInt(); val h = rt.nextInt(4) + 4
            val front = pid++; val pitched = rt.nextDouble() < .45
            if (rt.nextDouble() < .6) block(X(cd + 1), Y(base - h) - 1, 3, 3, pid++, true)       // peeks out from behind
            block(X(cd), Y(base), L(w) or 1, L(h), front, pitched)
            cd += w + rt.nextInt(2)
        }
        // Badrutt's Palace, between the church and the leaning tower
        pid++
        Palace.draw(Palace.coarse, palR, palC, if (snowAmt > 0) Px.mul(SNOW, 1.05) else null, .94, .24, { r, c, v -> put(r, c, v) }) { r, c, id ->
            win(r, c, 980 + id); val i = r * cols + c; if (i in kind.indices && kind[i] == LAND) col[i] = glass
        }
        // in the evening the tower roof is lit: green with golden edges, white at its foot
        if (night) {
            for (i in 1..5) for ((j, ch) in Palace.coarse[i].withIndex()) if (ch in "GgewR" && j < 7) {
                val row = Palace.coarse[i]; val edge = j == 0 || row[j - 1] == '.' || row[j + 1] == '.' || j == 6
                put(palR + i, palC + j, if (edge) Px.hx("#D8B24E") else if (i == 5) Px.hx("#CFE0B4") else Px.hx("#3E8A62"), LIGHT)
                if (edge) lights += doubleArrayOf((palR + i).toDouble(), (palC + j).toDouble(), .5)
            }
            lights += doubleArrayOf(palR + 13.0, palC + 13.0, .9)
        }
        // village church: slim tower with a needle spire, in scale with the houses
        val ch = X(11)
        val chTop = Y(62); val chBase = Y(73)
        for (r in chTop until chBase) for (c in ch - 1..ch) put(r, c, Px.mul(plaster[2], if (c == ch) .62 else .74))
        val spireTop = Y(53)
        for (r in spireTop until chTop) { put(r, ch, SLATE_D); if (r >= chTop - 3) put(r, ch - 1, SLATE) }
        put(spireTop - 1, ch, if (night) BRASS else Px.hx("#B08A3A"))
        put(chTop + 1, ch - 1, if (night) Px.mix(IVORY, WARM, .3) else IVORY)                    // clock face
        put(chTop + 3, ch, Px.hx("#1A1612"))                                                     // belfry opening
        win(chTop + 6, ch - 1, 996)
        // leaning tower: short and square, leaning a little to the right, low pyramid cap
        val lt = X(34); val ltBase = Y(74); val ltTop = ltBase - 8
        for (r in ltTop until ltBase) {
            val off = if (r < ltTop + 4) 1 else 0
            for (c in lt + off until lt + off + 3) put(r, c, Px.mul(Px.hx("#9A9080"), if (c == lt + off + 2) .5 else .64))
        }
        put(ltTop + 1, lt + 2, Px.hx("#1A1612")); put(ltTop + 1, lt + 1, Px.hx("#2A241E"))          // belfry openings
        for (c in lt..lt + 4) put(ltTop - 1, c, if (c == lt || c == lt + 4) Px.hx("#5A4236") else Px.hx("#6E5040"))
        for (c in lt + 1..lt + 3) put(ltTop - 2, c, Px.hx("#6E5040"))
        put(ltTop - 3, lt + 2, Px.hx("#6E5040"))
        if (snowAmt > 0) { put(ltTop - 2, lt + 1, Px.mul(SNOW, .9)); put(ltTop - 3, lt + 2, Px.mul(SNOW, .9)) }
        // the village continues along the right shore: a row on the slope, a row at the lake set into its gaps
        for ((i, cc) in intArrayOf(77, 85, 93, 101).withIndex()) block(cc, Y(78) + i % 2, if (i == 1) 7 else 5, if (i == 1) 5 else 4, pid++, i != 1)
        for (cc in intArrayOf(10, 19, 26, 54)) block(cc, shore - 2, 5, 3, pid++, true)
        for ((i, cc) in intArrayOf(73, 82, 90, 98).withIndex()) block(cc, shore - 2, 5, if (i == 2) 5 else 3, pid++, i != 2)
        for (cc in intArrayOf(5, 15, 33, 49, 62, 79, 96, 104)) {
            val c0 = cc
            for (i in 0 until 7) for (dc in -(i / 2)..(i / 2)) {
                val edge = abs(dc) == i / 2 && i % 2 == 0
                val snowTop = snowAmt > 0 && (i == 0 || (edge && dc <= 0) || (laden && i % 2 == 0 && dc < 0))
                put(shore - 9 + i, c0 + dc, if (snowTop) Px.mul(SNOW, 1.05) else Px.mul(if (laden) Px.hx("#3E4C52") else Px.hx("#1E4A30"), if (dc > 0) .75 else 1.0))
            }
            put(shore - 2, c0, Px.hx("#3A2A1E"))
        }
        // promenade with lamps
        for (c in 0 until cols) {
            put(shore - 1, c, if (snowAmt > 0) Px.mul(SNOW, .75) else PATH_SUMMER)
            if (c % 8 == 3) {
                put(shore - 2, c, Px.hx("#333333"))
                if (night) { put(shore - 1, c, LAMP, LIGHT); lights += doubleArrayOf((shore - 1).toDouble(), c.toDouble(), 1.4) }
            }
        }
        // Christmas tree, 15 November to end of February
        if (tree) {
            val tcx = X(43); val tb = shore - 1; val th = L(12); val tr = Random(77)
            val palette = intArrayOf(WARM, IVORY, RED, WARM)
            for (i in 0 until th) {
                val half = 1 + i * 4 / th + (if (i % 4 == 3) 1 else 0)
                for (dc in -half..half) {
                    val lit = tr.nextDouble() < .3 && night
                    val edge = abs(dc) == half && i % 2 == 0
                    val v = if (lit) palette[Math.floorMod(dc + i, 4)] else if (edge && snowAmt > 0) Px.mul(SNOW, .95)
                        else if ((dc + i) % 3 != 0) Px.hx("#1E5A34") else Px.hx("#287044")
                    put(tb - th + i, tcx + dc, v, if (lit) LIGHT else LAND)
                    if (lit) { lights += doubleArrayOf((tb - th + i).toDouble(), (tcx + dc).toDouble(), .5); treeLights += intArrayOf(tb - th + i, tcx + dc, v) }
                }
            }
            put(tb, tcx, Px.hx("#5A3A22"))
            for ((dr, dc) in listOf(-1 to 0, -2 to 0, -1 to -1, -1 to 1)) put(tb - th + dr, tcx + dc, if (night) BRASS else Px.hx("#B08A3A"), LIGHT)
            if (night) lights += doubleArrayOf((tb - th - 1).toDouble(), tcx.toDouble(), 1.2)
        }
        gondola = doubleArrayOf(gTop[0], gTop[1], gLow[0], gLow[1])
}

/** The St. Moritz lake in use: race track on the ice. Drawn after the water. */
fun Grid.stMoritzWater() {
        if (cars || events.contains("horses")) {
            val cx = track[0]; val cy = track[1]; val ax = track[2]; val ay = track[3]
            // an even band of 3 dots, with a bank of cleared snow on both sides
            fun inside(r: Int, c: Int, d: Double) = ((c - cx) / (ax + d)).pow(2) + ((r - cy) / (ay + d)).pow(2) < 1
            for (r in shore + 2 until rows) for (c in 0 until cols) {
                val i = r * cols + c
                if (inside(r, c, 1.0) && !inside(r, c, -2.0)) col[i] = Px.mix(Px.mul(col[i], if (night) .5 else .72), Px.hx("#8FA2B0"), if (night) .12 else .25)
                else if (inside(r, c, 2.0) && !inside(r, c, -3.0)) col[i] = Px.mix(col[i], Px.hx("#F4F8FA"), .6 * max(.55, dayness))
            }
            // lamps around the course at night, each with a pool of light on the snow
            if (night) for (k in 0 until 14) {
                val a = k * PI / 7; val lr = (cy + (ay + 4) * sin(a)).roundToInt(); val lc = (cx + (ax + 4) * cos(a)).roundToInt()
                for (dr in -4..4) for (dc in -6..6) { val r = lr + dr; val c = lc + dc; if (r in shore until rows && c in 0 until cols) { val i = r * cols + c
                    col[i] = Px.mix(col[i], FLOOD, .34 * max(0.0, 1 - hypot(dr / 4.5, dc / 6.5))) } }
                put(lr, lc, FLOOD, LIGHT)
            }
        }
}
