package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * Italy, Cinque Terre: from the sea into the land. A village of tall pastel houses stacked on a rock,
 * a bell tower on top, terraced vineyards on the hills, the coast train between two tunnels,
 * a little harbour ramp with boats, a lighthouse on the headland.
 */
private val IT_FACADES = listOf("#E8B85A", "#D98A5A", "#E6C8A0", "#C96A5A", "#E8D8B0", "#D8A0A0", "#9FB8A0", "#E0A070", "#F0D890", "#D07050", "#E8C0A8")
private val SHUTTER = Px.hx("#3F6A4A"); private val IT_ROOF = Px.hx("#5E5A5C")
private val CLIFF = Px.hx("#8E8068"); private val CLIFF_D = Px.hx("#5A5044")
private val TERRACE = Px.hx("#4E6E3A"); private val WALLSTONE = Px.hx("#7A7060"); private val VINE = Px.hx("#3A5A2A")
private val CYPRESS = Px.hx("#1E3A26"); private val OLIVE = Px.hx("#6A7A4A")

fun Grid.riviera() {
    road = shore - 3
    laneTop = shore + 7; laneBottom = shore + 40
    waterFarDay = Px.hx("#2E6272"); waterNearDay = Px.hx("#173E4E"); waterFarNight = Px.hx("#081622"); waterNearNight = Px.hx("#030A12")
    mirrorRows = 28; mirrorA = .54
    val tunnelA = 4; val tunnelB = 31
    track = doubleArrayOf(tunnelA.toDouble(), tunnelB.toDouble(), 33.0, 47.0)
    val autumn = inp.month in 9..10

    // hills: a far blue ridge, then two ridges with terraces that follow the slope
    fun ridge(r0: Double, amp: Double, f: Double, ph: Double, c: Int) = (r0 + amp * sin(c / f + ph) + amp * .35 * sin(c / (f * .37) + ph * 2)).roundToInt()
    for (c in 0 until cols) for (r in ridge(56.0, 5.0, 13.0, .4, c) until shore) put(r, c, Px.mix(Px.hx("#3E5A58"), skyLow, .6))
    for (c in 0 until cols) for (r in ridge(66.0, 5.0, 10.0, 2.6, c) until shore) put(r, c, Px.mix(Px.mul(TERRACE, if (m(r, c) > .55) .8 else .7), skyLow, .4))
    for (c in 0 until cols) {
        val top = ridge(79.0, 5.0, 14.0, 5.2, c)
        for (r in top until shore) {
            val d = r - top
            val v = if (d % 5 == 4) Px.mix(WALLSTONE, TERRACE, .45) else if (autumn && m(r + 9, c) > .6) Px.mul(LARCH, .8) else if (m(r, c) > .64) OLIVE else if (m(r + 30, c) < .36) VINE else TERRACE
            put(r, c, Px.mix(Px.mul(v, if (d == 0) 1.15 else .92), skyLow, .14))
        }
    }
    // a few farmhouses among the terraces
    for ((hc, hr) in listOf(11 to 88, 31 to 84)) {
        for (r in hr until hr + 3) for (c in hc until hc + 5) put(r, c, Px.mul(Px.hx(IT_FACADES[(hc + hr) % IT_FACADES.size]), if (c == hc + 4) .7 else .85))
        for (c in hc - 1..hc + 5) put(hr - 1, c, IT_ROOF)
        win(hr + 1, hc + 1, 700 + hc); win(hr + 1, hc + 3, 760 + hc)
    }
    // cypresses in small groups on the slopes
    for ((cc, base) in listOf(5 to 97, 8 to 98, 25 to 95, 40 to 99, 43 to 101, 95 to 97, 93 to 99)) {
        for (i in 0 until 9) { val half = if (i in 3..7) 1 else 0; for (c in cc - half..cc + half) put(base - 9 + i, c, if (c > cc) Px.mul(CYPRESS, .75) else CYPRESS) }
    }
    // rock in three calm tones with cracks that run down
    fun rock(r: Int, c: Int): Int {
        val crack = m((r + (3 * sin(c / 4.0)).roundToInt()) / 5, c * 3)                 // long cracks from top to bottom
        val v = .55 * crack + .45 * m(r, c)
        return if (v > .62) CLIFF_D else if (v > .54) Px.mul(CLIFF, .78) else if (v < .42) Px.mul(CLIFF, 1.14) else CLIFF }

    // the left cliff above the railway, steep rock with green on top
    for (c in 0 until 40) {
        val top = 103 + (c * .16 + 2 * sin(c / 4.0)).roundToInt()
        for (r in top until shore) put(r, c, if (r < top + 2 || (r < top + 5 && m(r, c) > .6)) Px.mix(TERRACE, CLIFF, .25) else rock(r, c))
    }
    // the railway: a ledge with a rail, between two tunnel mouths
    for (c in tunnelA - 1..tunnelB + 1) { put(road + 1, c, Px.hx("#5A5650")); put(road, c, CLIFF_D); put(road - 1, c, CLIFF_D) }
    for (c in tunnelA..tunnelB) put(road + 1, c, Px.hx("#8A8478"))
    for (tc in intArrayOf(tunnelA, tunnelB)) {
        for (r in road - 3..road) for (dc in -2..2) put(r, tc + dc, if (abs(dc) == 2 || r == road - 3) WALLSTONE else Px.hx("#0E0C0A"))
        put(road - 4, tc - 1, WALLSTONE); put(road - 4, tc, WALLSTONE); put(road - 4, tc + 1, WALLSTONE)
    }
    // the harbour ramp with boats pulled up on it
    for (r in shore - 8 until shore) for (c in 33 until 48) put(r, c, Px.mix(Px.hx("#8A8478"), Px.hx("#6A665E"), m(r * 2, c * 2)))
    val boatC = listOf("#2B6FC8", "#C8342A", "#2F8A56", "#E8E2D0")
    for ((i, bc) in intArrayOf(34, 40, 36, 42).withIndex()) {
        val br = shore - 2 - (i / 2) * 3
        for (c in bc until bc + 5) put(br, c, Px.hx(boatC[i])); for (c in bc + 1 until bc + 4) put(br + 1, c, Px.mul(Px.hx(boatC[i]), .7))
        put(br - 1, bc + 2, Px.hx("#E8E2D0"))
    }

    // the village: a rock that rises from the harbour to the church, tall houses crowded on it from top to bottom
    fun crown(c: Int) = (80 + abs(c - 69.0).pow(1.25) * .34).roundToInt()          // where the uppermost houses stand
    fun edge(c: Int) = (114 + 2 * sin(c / 5.0) + max(0, 54 - c) * .6).roundToInt()  // where the rock falls to the sea
    for (c in 45 until 94) for (r in crown(c) + 2 until shore) put(r, c, rock(r, c))
    val rnd = Random(39); var pid = 500; var last = -1
    fun house(x0: Int, base: Int, w: Int, hgt: Int) {
        var pick = rnd.nextInt(IT_FACADES.size); if (pick == last || pick == 3 && rnd.nextBoolean()) pick = (pick + 4) % IT_FACADES.size; last = pick
        val wall = Px.mul(Px.hx(IT_FACADES[pick]), .9)
        val top = base - hgt
        for (r in top until base) for (c in x0 until x0 + w) put(r, c, if (c == x0 + w - 1) Px.mul(wall, .72) else if (r == base - 1) Px.mul(wall, .8) else wall)
        val tile = if (pick % 3 == 0) Px.hx("#8A5240") else IT_ROOF
        for (c in x0 until x0 + w) put(top - 1, c, if (c < x0 + w / 2) tile else Px.mul(tile, .8))
        // windows one apart, two rows of wall between the floors, a green shutter beside some
        for (r in top + 1 until base - 1 step 3) for (c in x0 + 1 until x0 + w - 1 step 2) {
            val glass = if (rnd.nextInt(4) == 0) SHUTTER else Px.hx("#33302E")
            if (rnd.nextInt(10) < 6) win(r, c, pid++, glass) else { put(r, c, glass); if (night) darkWindows += intArrayOf(r, c) }
        }
        if (rnd.nextDouble() < .3) chimneys += intArrayOf(top - 2, x0 + 1)
    }
    // the church on top: a gabled front with a rose window, and its square bell tower
    run {
        val bt = 60; val st = Px.hx("#D2C4A4")
        for (r in 68 until 92) for (c in bt until bt + 4) put(r, c, Px.mul(st, if (c == bt + 3) .7 else .9))
        for (r in intArrayOf(71, 72)) { put(r, bt + 1, Px.hx("#1A1612")); put(r, bt + 2, Px.hx("#1A1612")) }
        for (c in bt - 1..bt + 4) { put(69, c, Px.mul(st, .65)); put(75, c, Px.mul(st, .75)) }
        put(78, bt + 1, IVORY)
        for ((i, half) in intArrayOf(2, 1, 0).withIndex()) for (c in bt + 1 - half + (if (i == 2) 0 else 0)..bt + 2 + half - (if (i == 2) 1 else 0)) put(68 - i, c, Px.mul(Px.hx("#8A5240"), if (c > bt + 1) .8 else 1.0))
        val cx = 68
        for (r in 80 until 94) for (c in cx - 4..cx + 4) put(r, c, Px.mul(st, if (c == cx + 4) .72 else 1.0))
        for (i in 0..4) for (c in cx - i..cx + i) put(75 + i, c, if (abs(c - cx) == i) Px.hx("#8A5240") else st)
        for ((dr, dc) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) put(82 + dr, cx + dc, Px.hx("#5A4638")); put(82, cx, if (night) WARM else Px.hx("#C8A050"), if (night) LIGHT else LAND)
        for (r in 86 until 90) for (c in cx - 1..cx) put(r, c, Px.hx("#3A2A1E"))
    }
    for (layer in 0 until 9) {
        var x = 44 + rnd.nextInt(3)
        while (x < 93) {
            val w = intArrayOf(5, 5, 7, 5, 4)[rnd.nextInt(5)]; val mid = x + w / 2
            val base = crown(mid) + 9 + layer * 5 + rnd.nextInt(3)
            val hgt = 7 + 3 * rnd.nextInt(4)
            if (base <= edge(mid) && x + w <= 93 && !(layer == 0 && mid in 58..75) && rnd.nextDouble() < .97) house(x, base, w, hgt)
            x += w
        }
    }

    // the headland on the right with the lighthouse
    for (c in 88 until cols) {
        val top = 104 + ((cols - c) * .35 + sin(c / 2.0)).roundToInt()
        for (r in top until shore) put(r, c, if (r < top + 2) Px.mix(TERRACE, CLIFF, .3) else rock(r, c))
    }
    run {
        val lc = 97; val lb = 107
        for (r in lb - 14 until lb) for (c in lc - 1..lc + 1) { val band = (lb - r) / 4 % 2 == 1; put(r, c, Px.mul(if (band) Px.hx("#C0392B") else IVORY, if (c == lc + 1) .72 else 1.0)) }
        for (c in lc - 2..lc + 2) put(lb - 15, c, Px.hx("#4A4A4A"))
        for (r in lb - 17..lb - 16) for (c in lc - 1..lc + 1) put(r, c, if (night) LAMP else Px.hx("#A8B4B0"), if (night) LIGHT else LAND)
        for (c in lc - 1..lc + 1) put(lb - 18, c, Px.hx("#8A2420")); put(lb - 19, lc, Px.hx("#8A2420"))
        beacon = intArrayOf(lb - 17, lc)
        if (night) lights += doubleArrayOf((lb - 17).toDouble(), lc.toDouble(), 1.6)
    }
    // the nativity of lights on the hill above the village in December: a comet with a long tail
    if (tree && night) {
        val sc = 26; val sr = 84
        for ((dr, dc) in listOf(0 to 0, -1 to 0, 1 to 0, 0 to -1, 0 to 1, -2 to 0, 2 to 0, 0 to -2, 0 to 2, -1 to -1, 1 to 1, -1 to 1, 1 to -1)) { put(sr + dr, sc + dc, WARM, LIGHT); treeLights += intArrayOf(sr + dr, sc + dc, WARM) }
        for (k in 3..16) { val r = sr + k / 3; val c = sc - k; if (k % 2 == 0) { put(r, c, LAMP, LIGHT); treeLights += intArrayOf(r, c, LAMP) } }
        lights += doubleArrayOf(sr.toDouble(), sc.toDouble(), .8)
    }
}

/** The sea: rocks and foam at the foot of the cliffs, sun glitter by day, fishing lights at night. */
fun Grid.rivieraWater() {
    // rocks and foam
    for (c in 0 until cols) {
        if (c in 33..47) continue
        val depth = (1 + 5 * m(shore, c * 2)).roundToInt()
        for (r in shore until shore + depth) put(r, c, if (m(r * 2, c * 2) > .55) CLIFF_D else Px.mul(CLIFF, .7))
        if (n(shore + depth, c) < .55) put(shore + depth, c, Px.mix(waterFarDay, IVORY, .35 + .4 * n(shore, c)), WATER)
    }
    for ((rc, rr, rw) in listOf(Triple(29, 7, 4), Triple(52, 6, 5), Triple(56, 9, 3), Triple(92, 8, 4))) for (i in 0..2) {
        val half = rw / 2 + i
        for (c in rc - half..rc + half) put(shore + rr + i, c, if (i == 0) Px.mul(CLIFF, 1.05) else if (c > rc) CLIFF_D else Px.mul(CLIFF, .8))
        if (i == 2) for (c in rc - half - 1..rc + half + 1) if (n(rr, c) < .7) put(shore + rr + 3, c, Px.mix(waterFarDay, IVORY, .55), WATER)
    }
    // gentle swell: lighter crests in broken lines
    for (r in shore + 6 until rows step 3) for (c in 0 until cols) {
        val i = r * cols + c
        if (kind[i] == WATER && m(r * 2 + 5, c) > .62 && (c + r) % 2 == 0) col[i] = Px.mix(col[i], Px.hx("#8AC0C8"), .18 * dayness + .05)
    }
    // the sun's glitter on the water
    if (!night && inp.sun.alt > 2) {
        val sc = ((inp.sun.az - 100) / 160 * Scene.VIEW + (Scene.COLS - Scene.VIEW) / 2).roundToInt()
        for (r in shore + 4 until min(rows, shore + 60)) { val hw = 1 + (r - shore) / 12
            for (dc in -hw..hw) { val c = sc + dc; if (c !in 0 until cols) continue
                val i = r * cols + c; if (kind[i] == WATER && (r + c) % 2 == 0) col[i] = Px.mix(col[i], Px.hx("#FFF2C8"), .16 * (1 - abs(dc) / (hw + 1.0)) * (1 - (r - shore) / 60.0)) } }
    }
    // fishing boats with lamps far out at night (lampara)
    if (events.contains("lampara")) for ((c, r) in listOf(17 to shore + 20, 61 to shore + 13, 84 to shore + 31)) {
        put(r, c, WARM, LIGHT); flicker += intArrayOf(r, c, WARM)
        for (dc in -5..1) put(r + 3, c + dc, Px.hx("#A08A6A")); for (dc in -4..0) put(r + 4, c + dc, Px.hx("#7A6448")); put(r + 1, c, Px.hx("#8A7A60")); put(r + 2, c, Px.hx("#8A7A60")); put(r + 2, c - 3, Px.hx("#C8A080")); lights += doubleArrayOf(r.toDouble(), c.toDouble(), 1.6)
        for (k in 6..18) if (k % 2 == 0) { val i = (r + k) * cols + c; if (i < col.size) col[i] = Px.mix(col[i], WARM, .6 * (1 - k / 17.0)) }
    }
    // lights of the village in the water
    for (l in lights) {
        val r0 = l[0].toInt(); val c0 = l[1].toInt()
        if (r0 in 60 until shore && glow > .3) for (k in 6 until 6 + (shore - r0) / 3) {
            val r = shore + k; val i = r * cols + c0
            if (r < rows && kind[i] == WATER && (r + c0) % 2 == 0) col[i] = Px.mix(col[i], WARM, .3 * glow * (1 - k / 40.0).coerceAtLeast(0.0))
        }
    }
}
