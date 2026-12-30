package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * Fribourg: from the lower town across the Saane up to the old town on its sandstone cliff,
 * the cathedral with its blunt gothic tower, the high arched bridge, the funicular, the covered wooden bridge.
 */
private val STONE = Px.hx("#B4A482"); private val STONE_D = Px.hx("#8C7E62"); private val FR_TILE = Px.hx("#A05A40"); private val FR_TILE_D = Px.hx("#7A4432")
private val FR_WALLS = listOf("#E4DCCA", "#CDBB98", "#EDE8DC", "#C8B89A", "#DED2B8", "#D4B8A0", "#E2DAD0")

fun Grid.fribourg() {
    road = 88                                          // deck of the high bridge
    laneTop = shore + 6; laneBottom = shore + 40
    waterFarDay = Px.hx("#3C6A5E"); waterNearDay = Px.hx("#1E4440"); waterFarNight = Px.hx("#0A1816"); waterNearNight = Px.hx("#050C0C")
    mirrorRows = 22; mirrorA = .26
    val white = snowAmt > 0
    val meadow = Px.hx("#4E7440"); val wood = Px.hx("#2A5034")
    fun ground(r: Int, c: Int, v: Int, f: Double = .92) = if (white && (snowAmt >= 1 || m(r + 5, c) > .5)) Px.mul(SNOW, f - .06 * m(r, c + 3)) else v

    // the Prealps far away with the Moléson, snow on top in the cold half of the year
    val alpSnow = inp.month in 11..12 || inp.month in 1..4
    for (c in 0 until cols) {
        val mol = 70 - 10 * exp(-((c - 84) / 11.0).pow(2)) - 5 * exp(-((c - 97) / 7.0).pow(2)) - 5 * exp(-((c - 20) / 16.0).pow(2)) + 1.2 * sin(c / 2.3)
        for (r in mol.roundToInt() until shore) put(r, c, Px.mix(if (alpSnow && r < 70 + 2 * sin(c / 1.7)) SNOW else Px.hx("#4A5E66"), skyLow, .45))
    }
    // low hills with woods behind the town
    for (c in 0 until cols) for (r in (77 + 2.5 * sin(c / 9.0 + 1) + 1.2 * sin(c / 3.7)).roundToInt() until shore) put(r, c, Px.mix(ground(r, c, if (m(r, c) > .5) meadow else wood, .8), skyLow, .25))

    // the sandstone cliff: pale layers with dark seams, trees on its ledges
    fun top(c: Int) = (if (c < 36) 104 + 3 * sin(c / 5.0) - max(0, 6 - c) * 2.0 else 92 + 1.2 * sin(c / 6.0) + max(0, c - 88) * .9).roundToInt()
    for (c in 0 until cols) for (r in top(c) until shore) {
        val layer = Math.floorMod(r + (1.6 * sin(c / 7.0)).roundToInt(), 6)
        val v = if (m(r, c * 2) > .66) Px.mul(STONE_D, .8) else if (layer == 0) STONE_D else if (m(r / 2, c) < .4) Px.mul(STONE, 1.08) else STONE
        val tree = m(r + 60, c + 11) > (if (r < top(c) + 3) .5 else .68)
        put(r, c, if (tree) ground(r, c, if (m(r, c) > .5) wood else Px.mul(wood, .8), .8) else if (white && layer == 1) Px.mul(SNOW, .85) else Px.mul(v, .88))
    }

    // the high bridge: a light deck on slender piers with round arches
    run {
        val a = 0; val b = 38
        for (c in a..b) { put(road + 1, c, Px.hx("#CFC6B0")); put(road + 2, c, Px.hx("#9A917C")) }
        for (pc in intArrayOf(5, 16, 27)) for (r in road + 3 until min(shore, top(pc) + 6)) { put(r, pc, Px.hx("#B8AE98")); put(r, pc + 1, Px.hx("#8E8672")) }
        for (pc in intArrayOf(-6, 5, 16, 27)) for (dc in 1..11) {         // spandrels leave a round arch open
            val u = (dc - 6) / 5.0; val arch = (road + 3 + 4 * (1 - sqrt(max(0.0, 1 - u * u)))).roundToInt()
            for (r in road + 3..arch) put(r, pc + dc, Px.hx("#A89E88"))
        }
        for (c in a..b step 6) { put(road - 3, c, if (night) LAMP else Px.hx("#5A5A5A"), if (night) LIGHT else LAND); put(road - 2, c, Px.hx("#3A3A3A")); put(road - 1, c, Px.hx("#3A3A3A")); put(road, c, Px.hx("#3A3A3A"))
            if (night) lights += doubleArrayOf(road - 3.0, c.toDouble(), .9) }
    }

    val rnd = Random(17); var pid = 900
    // one old town house: gable to the front or roof along the street, small windows in rows
    fun house(x0: Int, base: Int, w: Int, hgt: Int) {
        val wall = Px.mul(Px.hx(FR_WALLS[rnd.nextInt(FR_WALLS.size)]), .86); val t = base - hgt
        for (r in t until base) for (c in x0 until x0 + w) put(r, c, if (c == x0 + w - 1) Px.mul(wall, .74) else wall)
        if (rnd.nextDouble() < .45) {
            val rh = (w + 1) / 2 + 1; val mid = x0 + (w - 1) / 2.0
            for (i in 0 until rh) { val half = (i + 1) * (w + 1) / (2.0 * rh)
                for (c in ceil(mid - half).toInt()..floor(mid + half).toInt()) put(t - rh + i, c, if (white && i < rh - 1) Px.mul(SNOW, if (c <= mid) 1.08 else .88) else if (c <= mid) FR_TILE else FR_TILE_D) }
        } else for (i in 0..2) for (c in x0 + (if (i == 0) 1 else 0) until x0 + w - (if (i == 0) 1 else 0)) put(t - 3 + i, c, if (white && i < 2) Px.mul(SNOW, 1.05) else if ((c + i) % 3 == 0) FR_TILE_D else FR_TILE)
        for (r in t + 1 until base - 1 step 3) for (c in x0 + 1 until x0 + w - 1 step 2) if (rnd.nextInt(10) < 7) win(r, c, pid++, Px.hx("#2B3038")) else { put(r, c, Px.hx("#2B3038")); if (night) darkWindows += intArrayOf(r, c) }
        put(base - 1, x0 + w / 2, Px.hx("#3A2A1E"))
        if (rnd.nextDouble() < .35) { put(t - 4, x0 + w - 2, Px.hx("#5A4A42")); chimneys += intArrayOf(t - 5, x0 + w - 2) }
    }
    // the old town along the edge of the cliff, two rows deep
    run { var x = 36; while (x < 100) { val w = 5 + rnd.nextInt(3); house(x, 88 + rnd.nextInt(2), w, 7 + rnd.nextInt(4)); x += w } }

    // the cathedral of St. Nicholas: a long nave with a steep roof and a tall square tower with a crown of pinnacles
    run {
        val st = Px.hx("#A39C8A"); val lit = night && h < 23.9 && h > 5
        fun s(v: Int) = if (lit) Px.mix(v, Px.hx("#FFCB7A"), .28) else v
        val nx = 63; val nb = 92
        for (r in 79 until nb) for (c in nx until nx + 21) put(r, c, s(Px.mul(st, if (c % 5 == 3) .7 else .88)))
        for (i in 0 until 8) for (c in nx until nx + 21 - i / 3) put(71 + i, c, if (white) Px.mul(SNOW, .95) else if ((c + i) % 4 == 0) Px.hx("#5A4038") else Px.hx("#6E4C40"))
        for (c in nx + 1 until nx + 20 step 5) for (r in 82 until 88) { put(r, c, if (lit) Px.mix(Px.hx("#E8A84A"), Px.hx("#B05A3A"), (r % 3) / 3.0) else Px.hx("#2E3440"), if (lit) LIGHT else LAND); put(r, c + 1, Px.mul(st, .75)) }
        val tx = 53; val tw = 11; val tt = 45
        for (r in tt until nb + 1) for (c in tx until tx + tw) {
            val edge = c == tx || c == tx + tw - 1 || c == tx + 5
            put(r, c, s(Px.mul(st, (if (c > tx + 7) .76 else if (edge) 1.05 else .92) * (if ((r - tt) % 13 == 12) .74 else 1.0))))
        }
        for ((y0, y1) in listOf(49 to 56, 62 to 69)) for (wc in intArrayOf(tx + 2, tx + 3, tx + 7, tx + 8)) for (r in y0..y1) put(r, wc, if (r == y0 && wc in intArrayOf(tx + 2, tx + 8)) st else Px.hx("#2A2620"))
        // the clock and the great rose window over the portal
        for (dr in -1..1) for (dc in -1..1) put(73 + dr, tx + 5 + dc, if (dr == 0 && dc == 0) Px.hx("#3A3020") else if (night) Px.mix(IVORY, WARM, .4) else IVORY)
        for (dr in -2..2) for (dc in -2..2) if (abs(dr) + abs(dc) <= 3) put(81 + dr, tx + 5 + dc, if ((dr + dc) % 2 == 0) (if (lit) WARM else Px.hx("#3A4656")) else Px.hx("#7A6A50"))
        for (r in 87..nb) for (c in tx + 4..tx + 6) put(r, c, if (r == 87 && c != tx + 5) st else Px.hx("#2E2018"))
        // pinnacles
        for ((i, c) in intArrayOf(tx, tx + 3, tx + 5, tx + 7, tx + 10).withIndex()) for (k in 1..(if (i % 2 == 0) 5 else 3)) put(tt - k, c, s(Px.mul(st, if (k > 3) .8 else 1.0)))
        for (c in tx until tx + tw) put(tt, c, s(Px.mul(st, 1.12)))
        if (lit) for (c in intArrayOf(tx + 2, tx + 8)) lights += doubleArrayOf(58.0, c.toDouble(), 1.2)
        antenna = emptyList()
    }

    // the town hall beside it: a steep roof and a clock turret with a copper spire
    run {
        val tc = 47
        for (r in 72 until 80) for (c in tc - 1..tc + 1) put(r, c, Px.mul(Px.hx("#E4DCCA"), if (c == tc + 1) .7 else .9))
        put(75, tc, IVORY); for (r in 63 until 72) { val w = if (r > 69) 2 else if (r > 66) 1 else 0; for (c in tc - w..tc + w) put(r, c, if (c > tc) Px.hx("#3F7A66") else Px.hx("#5E9A84")) }
        put(62, tc, BRASS)
    }

    // the funicular from the lower town up the cliff: a steep track with sleepers
    val f0 = doubleArrayOf(88.0, 92.0); val f1 = doubleArrayOf(74.0, 117.0)
    run {
        val steps = 40
        for (i in 0..steps) { val f = i / steps.toDouble(); val r = (f0[1] + (f1[1] - f0[1]) * f).roundToInt(); val c = (f0[0] + (f1[0] - f0[0]) * f).roundToInt()
            put(r, c, Px.hx("#4A443A")); put(r, c + 1, if (r % 2 == 0) Px.hx("#8A7A5E") else Px.hx("#4A443A")); put(r, c + 2, Px.hx("#4A443A")) }
        gondola = doubleArrayOf(f0[0], f0[1], f1[0], f1[1])
    }

    // the lower town at the river, and the covered wooden bridge on the right
    run { var x = 2; while (x < 72) { val w = 5 + rnd.nextInt(3); if (x !in 0..1) house(x, shore - 1, w, 7 + rnd.nextInt(5)); x += w + if (rnd.nextDouble() < .2) 2 else 0 } }
    for ((i, cc) in intArrayOf(3, 24, 45, 60, 73).withIndex()) for (dy in 0 until 7) { val hw = intArrayOf(1, 2, 3, 3, 3, 2, 0)[dy]
        for (c in cc - hw..cc + hw) { val g = if (white) Px.hx("#5E5248") else if (inp.month in 9..11) (if (i % 2 == 0) Px.hx("#C8962E") else Px.hx("#8A8A3A")) else Px.hx("#3E7040")
            if (white) { if (c == cc || (abs(c - cc) == hw && dy < 5)) put(shore - 8 + dy, c, if (dy == 0) Px.mul(SNOW, .95) else g) } else put(shore - 8 + dy, c, Px.mul(g, if (c > cc) .75 else if (dy < 2) 1.15 else .95)) } }
    for (c in 0 until 76) put(shore - 1, c, if (white) Px.mul(SNOW, .8) else Px.hx("#7A705E"))
    run {
        for (c in 74 until cols) {
            for (i in 0..3) put(shore - 11 + i, c, if (white && i < 3) Px.mul(SNOW, 1.0) else if ((c + i) % 4 == 0) Px.hx("#5A3A28") else Px.hx("#6E4630"))
            for (i in 0..3) put(shore - 7 + i, c, if (i == 0) Px.hx("#3A281C") else if (c % 5 == 0) Px.hx("#7A5638") else if (i == 1) Px.hx("#1E1610") else Px.hx("#5E4028"))
            put(shore - 3, c, Px.hx("#4A3424"))
        }
        if (night) for (c in 78 until cols step 10) { put(shore - 6, c, WARM, LIGHT); lights += doubleArrayOf(shore - 6.0, c.toDouble(), .9) }
        for (r in shore - 2 until shore + 3) for (c in 90..93) put(r, c, if (c == 93) STONE_D else STONE)
    }
    // lamps at the river
    if (night) for (c in 6 until 72 step 13) { put(shore - 3, c, LAMP, LIGHT); lights += doubleArrayOf(shore - 3.0, c.toDouble(), 1.4) }
    if (tree && night) for (c in 38 until 52) if (c % 2 == 0) { put(90 + (c / 2) % 2, c, WARM, LIGHT); treeLights += intArrayOf(90 + (c / 2) % 2, c, WARM) }
}

/** The Saane: gravel at the near bank, a line of ripples below the pier of the wooden bridge. */
fun Grid.fribourgWater() {
    for (r in shore until shore + 4) for (c in 90..93) put(r, c, if (c == 93) STONE_D else STONE)
    for (k in 0 until 14) { val r = shore + 4 + k / 5; val c = 88 - k; val i = r * cols + c; if (i in kind.indices && kind[i] == WATER) col[i] = Px.mix(col[i], IVORY, .3 - k * .018) }
    for (r in shore + 5 until rows step 3) for (c in 0 until cols) { val i = r * cols + c; if (kind[i] == WATER && m(r * 2 + 5, c / 2) > .62 && (c + r) % 2 == 0) col[i] = Px.mix(col[i], Px.hx("#A8C8B4"), .16 * dayness + .04) }
    val bank = max(rows - 26, shore + 44)
    for (r in bank until rows) for (c in 0 until cols) {
        val e = bank + (6 + 4 * sin(c / 9.0) + 3 * m(3, c)).roundToInt() - (c / 14)
        if (r < e) continue
        val g = m(r * 2, c * 2)
        put(r, c, if (snowAmt > 0 && m(r, c) > .4) Px.mul(SNOW, .85) else if (g > .62) Px.hx("#A89C84") else if (g < .4) Px.hx("#6A6252") else Px.hx("#8A7F6A"))
    }
}
