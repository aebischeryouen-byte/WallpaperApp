package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * Copenhagen, Nyhavn: across the canal to the row of coloured gabled houses on the north quay,
 * old wooden ships with tall masts moored in front, copper green domes and spires behind.
 */
private val NY_FACADES = listOf("#E3B23C", "#D2692E", "#A83A2C", "#5B8DB8", "#E8E2D6", "#8DB59A", "#D88A8A", "#D9C49A", "#2F5A8A", "#9FB8C8", "#C8502E", "#E6CF7A")
private val COPPER = Px.hx("#5E9A84"); private val COPPER_D = Px.hx("#3F7A66")
private val TILE = Px.hx("#C0603A"); private val TILE_D = Px.hx("#9A4A2E"); private val BLACKROOF = Px.hx("#2E2E34")
private val FRAME = Px.hx("#F2EEE4"); private val GLASS = Px.hx("#22303C")
private val MAST = Px.hx("#93795A"); private val ROPE = Px.hx("#3A342C")

fun Grid.nyhavn() {
    val quayTop = shore - 6                        // the north quay: rows quayTop..shore-1
    road = shore - 3
    laneTop = shore + 12; laneBottom = shore + 22
    waterFarDay = Px.hx("#2C4A52"); waterNearDay = Px.hx("#1A3238"); waterFarNight = Px.hx("#0A141A"); waterNearNight = Px.hx("#04090C")
    mirrorRows = 44; mirrorA = .60
    val xmas = tree

    // far town behind: a low line of roofs in the haze, a big domed church and a slim spire in copper green
    val haze = Px.mix(skyLow, Px.hx("#2E3A3C"), .55)
    val fr = Random(12); var fx = 0
    while (fx < cols) { val fw = 4 + fr.nextInt(5); val ft = 92 + fr.nextInt(5); for (c in fx until fx + fw) for (r in ft + (if (c == fx || c == fx + fw - 1) 1 else 0) until quayTop) put(r, c, haze); fx += fw }
    fun far(v: Int) = Px.mix(v, skyLow, .22)
    run {   // the Marble Church: a green dome with ribs on a pale drum with columns, a lantern and a gold cross
        val cc = 61; val base = 82; val half = 8
        for (r in base until quayTop) for (c in cc - half - 2..cc + half + 2) put(r, c, far(Px.hx("#A8A294")))
        for (r in base until quayTop) for (c in cc - half - 2..cc + half + 2) { val k = c - cc; if (k % 4 == 0) put(r, c, far(Px.hx("#BEB8A8"))) else if (abs(k) % 4 == 2 && (r - base) % 8 in 2..5) put(r, c, far(Px.hx("#565C5C"))) }
        for (r in intArrayOf(base, base + 8, base + 16)) for (c in cc - half - 2..cc + half + 2) put(r, c, far(Px.hx("#C8C2B2")))
        for (r in base - 6 until base) for (c in cc - half..cc + half) put(r, c, far(if (r == base - 6 || r == base - 1) Px.hx("#C8C2B2") else if ((c - cc) % 2 == 0) Px.hx("#B4AE9E") else Px.hx("#5E625E")))
        for (i in 0..10) {
            val hw = half * sqrt(1 - (i / 10.6).pow(2))
            for (c in ceil(cc - hw).toInt()..floor(cc + hw).toInt()) {
                val u = (c - cc) / hw.coerceAtLeast(1.0)
                put(base - 7 - i, c, far(if ((c - cc) % 4 == 0) COPPER_D else Px.mix(COPPER, if (u < 0) IVORY else COPPER_D, abs(u + .3) * .35)))
            }
        }
        for (r in base - 21 until base - 17) for (c in cc - 1..cc + 1) put(r, c, far(if (c == cc && r > base - 21) Px.hx("#4A5050") else COPPER))
        put(base - 22, cc, BRASS); put(base - 23, cc, BRASS)
    }
    run {   // a brick tower with a stepped copper spire on the left
        val cc = 19
        for (r in 76 until quayTop) for (c in cc - 2..cc + 2) put(r, c, far(if (c == cc + 2) Px.hx("#6A4A3E") else Px.hx("#8A6250")))
        put(80, cc, IVORY); put(84, cc, Px.hx("#2A2A2A")); put(85, cc, Px.hx("#2A2A2A"))
        for (c in cc - 3..cc + 3) put(75, c, far(COPPER_D))
        for (r in 54 until 75) { val w = when { r >= 71 -> 2; r >= 64 -> 1; else -> 0 }; for (c in cc - w..cc + w) put(r, c, far(if (c > cc) COPPER_D else COPPER)) }
        put(67, cc, Px.hx("#2A3A34")); put(52, cc, BRASS); put(53, cc, BRASS)
    }

    // the row of houses on the quay
    val rnd = Random(64)
    var x = -3; var pid = 300; var k = 0
    val order = intArrayOf(0, 3, 2, 4, 1, 5, 8, 6, 0, 9, 10, 7, 3, 11, 2, 5, 1, 4)
    while (x < cols + 2) {
        val w = intArrayOf(7, 7, 9, 5, 7, 9, 7, 5)[k % 8]
        val floors = 4 + rnd.nextInt(3)
        val wall = Px.hx(NY_FACADES[order[k % order.size]])
        val kindRoof = intArrayOf(1, 0, 1, 1, 2, 1, 0, 1)[(k * 5 + 3) % 8]          // 0 front gable, 1 roof with dormers, 2 flat with cornice
        nyHouse(x, quayTop, w, floors, wall, kindRoof, pid, xmas)
        pid += 40; x += w; k++
    }

    // the quay: cobbles, an edge of light stone, bollards; cafe umbrellas in summer
    for (r in quayTop until shore) for (c in 0 until cols) {
        val cob = Px.mix(Px.hx("#5E5A54"), Px.hx("#7A746A"), m(r * 3, c * 2))
        put(r, c, if (r == shore - 1) (if (c % 4 == 0) Px.hx("#4A4038") else Px.hx("#7A6C5A")) else if (r == shore - 2) Px.hx("#A09684") else if (snowAmt > 0 && m(r, c) > .5) Px.mul(SNOW, .9) else if ((r + c) % 2 == 0) Px.mul(cob, .9) else cob)
    }
    for (c in 4 until cols step 11) { put(shore - 2, c, Px.hx("#2A2A2E")); put(shore - 3, c, Px.hx("#3A3A3E")) }
    if (events.contains("cafe")) {
        val canopy = listOf("#EDE8D5", "#F4F1E6", "#EDE8D5", "#E8DCC0")
        for ((i, c0) in intArrayOf(8, 30, 52, 74).withIndex()) {
            val v = Px.hx(canopy[i])
            for (c in c0 - 3..c0 + 3) put(quayTop - 1, c, if (abs(c - c0) == 3) Px.mul(v, .8) else v)
            for (c in c0 - 2..c0 + 2) put(quayTop - 2, c, Px.mul(v, if (c > c0) .85 else 1.0))
            put(quayTop, c0, Px.hx("#3A3A3A")); put(quayTop + 1, c0, Px.hx("#3A3A3A"))
            put(quayTop + 1, c0 - 2, Px.hx("#6A5A48")); put(quayTop + 1, c0 + 2, Px.hx("#6A5A48"))
        }
    }
    // lamp posts with a warm light on the quay
    for (c in 10 until cols step 22) {
        for (r in quayTop - 5 until shore - 1) put(r, c, Px.hx("#2A2A2E"))
        put(quayTop - 6, c, if (night) LAMP else Px.hx("#5A5A5A"), if (night) LIGHT else LAND)
        if (night) lights += doubleArrayOf((quayTop - 6).toDouble(), c.toDouble(), 1.3)
    }
    // a Christmas tree on the quay
    if (xmas) {
        val tcx = 62; val tb = shore - 2; val th = 11; val tr = Random(77)
        val palette = intArrayOf(WARM, IVORY, RED, WARM)
        for (i in 0 until th) {
            val half = 1 + i * 4 / th + (if (i % 4 == 3) 1 else 0)
            for (dc in -half..half) {
                val lit = tr.nextDouble() < .3 && night
                val v = if (lit) palette[Math.floorMod(dc + i, 4)] else if (abs(dc) == half && i % 2 == 0 && snowAmt > 0) Px.mul(SNOW, .95) else if ((dc + i) % 3 != 0) Px.hx("#1E5A34") else Px.hx("#287044")
                put(tb - th + i, tcx + dc, v, if (lit) LIGHT else LAND)
                if (lit) { lights += doubleArrayOf((tb - th + i).toDouble(), (tcx + dc).toDouble(), .5); treeLights += intArrayOf(tb - th + i, tcx + dc, v) }
            }
        }
        put(tb, tcx, Px.hx("#5A3A22"))
        for ((dr, dc) in listOf(-1 to 0, -2 to 0, -1 to -1, -1 to 1)) put(tb - th + dr, tcx + dc, if (night) BRASS else Px.hx("#B08A3A"), LIGHT)
    }
}

/** One townhouse: floors of tall white framed windows, a shop or cafe below, and its roof. */
private fun Grid.nyHouse(x0: Int, base: Int, w: Int, floors: Int, wall: Int, roofKind: Int, pid: Int, xmas: Boolean) {
    val groundH = 4; val floorH = 3
    val top = base - groundH - floors * floorH
    val shade = Px.mul(wall, .8)
    for (r in top until base) for (c in x0 until x0 + w) put(r, c, if (c == x0 + w - 1) shade else wall)
    for (c in x0 until x0 + w) put(base - groundH, c, Px.mul(wall, .7))                 // a band over the ground floor
    // windows: two dots tall with a pale frame above, one dot apart
    var n = 0
    for (f in 0 until floors) {
        val r0 = base - groundH - (f + 1) * floorH
        for (c in x0 + 1 until x0 + w - 1 step 2) {
            put(r0, c, Px.mix(wall, FRAME, .55))
            val lit = windowLit(pid + n) && (pid * 31 + n * 17) % 10 < 6
            for (dr in 1..2) {
                put(r0 + dr, c, if (lit) WARM else GLASS, if (lit) LIGHT else LAND)
                if (!lit) darkWindows += intArrayOf(r0 + dr, c)
            }
            if (lit) lights += doubleArrayOf(r0 + 1.5, c.toDouble(), .9)
            n++
        }
    }
    // ground floor: a door in the middle, shop windows that glow in the evening, a striped awning in summer
    val shopLit = dayness < .7 && h in 15.0..23.5
    val mid = x0 + w / 2
    for (c in x0 + 1 until x0 + w - 1) for (r in base - 3 until base) {
        if (c == mid) put(r, c, if (r == base - 3) Px.mul(wall, .7) else Px.hx("#3A2A1E"))
        else if (r > base - 3) {
            put(r, c, if (shopLit) Px.mix(WARM, Px.hx("#FFB060"), (c % 2) * .3) else GLASS, if (shopLit) LIGHT else LAND)
            if (shopLit && r == base - 2) lights += doubleArrayOf(r.toDouble(), c.toDouble(), .8)
        }
    }
    if (events.contains("cafe")) for (c in x0..x0 + w - 1) put(base - 3, c, if ((c + pid) % 7 == 0) Px.hx("#B8322A") else Px.mul(Px.hx("#EDE8D5"), if (c % 2 == 0) 1.0 else .86))
    // garlands of lights along the first floor in December
    if (xmas && night) for (c in x0 until x0 + w) if ((c + pid) % 2 == 0) {
        val r = base - groundH - 1 + (if (c % 4 == 0) 1 else 0)
        put(r, c, WARM, LIGHT); treeLights += intArrayOf(r, c, WARM)
    }
    // the roof
    val snowOn = snowAmt > 0
    when (roofKind) {
        0 -> {                                     // a front gable, stepped at the sides, with a round window in the gable
            val gh = (w + 1) / 2
            for (i in 0 until gh) {
                val half = (i * (w - 1)) / (2 * max(1, gh - 1)) + (if (i % 2 == 1) 0 else 0)
                val r = top - gh + i
                for (c in mid - half..mid + half) if (c in x0 until x0 + w) put(r, c, if (c == x0 + w - 1) shade else wall)
                if (snowOn && i % 2 == 0) { put(r, mid - half, Px.mul(SNOW, .95)); put(r, mid + half, Px.mul(SNOW, .95)) }
            }
            put(top - gh + gh / 2 + 1, mid, Px.mix(wall, FRAME, .6))
            put(top - gh - 1, mid, Px.hx("#3A3A3E"))
            for (c in x0 until x0 + w) put(top, c, Px.mix(wall, FRAME, .4))           // a white cornice under the gable
        }
        1 -> {                                     // a steep tiled roof seen from the side, with dormers and a chimney
            val rh = 5; val dark = (pid / 40) % 5 == 2; val tile = if (dark) BLACKROOF else TILE; val tileD = if (dark) Px.mul(BLACKROOF, .8) else TILE_D
            for (i in 0 until rh) {
                val inset = if (i == 0) 2 else 0
                val r = top - rh + i
                for (c in x0 + inset / 2 until x0 + w - inset / 2) put(r, c, if (snowOn && i < 3) Px.mul(SNOW, 1.0 - .05 * i) else if (i == rh - 1 || (c + i * 2) % 4 == 0) tileD else tile)
            }
            for (c in x0 + 2 until x0 + w - 2 step 3) { put(top - 2, c, if (windowLit(pid + 70 + c)) WARM else GLASS, if (windowLit(pid + 70 + c)) LIGHT else LAND); put(top - 3, c, if (snowOn) SNOW else FRAME) }
            val cc = x0 + w - 2; put(top - rh - 1, cc, Px.hx("#5A4A42")); put(top - rh - 2, cc, Px.hx("#5A4A42")); chimneys += intArrayOf(top - rh - 3, cc)
            for (c in x0 until x0 + w) put(top, c, Px.mix(wall, FRAME, .4))
        }
        else -> {                                  // flat, with a heavy cornice and a low attic
            for (c in x0 until x0 + w) { put(top, c, Px.mix(wall, FRAME, .5)); put(top - 1, c, Px.mul(wall, .75)) }
            for (c in x0 + 1 until x0 + w - 1) put(top - 2, c, if (snowOn) Px.mul(SNOW, .9) else TILE_D)
        }
    }
}

/** Old wooden ships moored along the quay, their masts and rigging over the houses; the near quay at the bottom. */
fun Grid.nyhavnWater() {
    val xmas = tree
    fun ship(x0: Int, len: Int, hull: Int, stripe: Int, masts: IntArray, tops: IntArray, bowLeft: Boolean) {
        val r0 = shore + 1
        for (i in 0 until 5) {                     // hull: a curved sheer, narrower at the bottom
            val inset = if (i < 2) 0 else i - 1
            for (c in x0 + inset until x0 + len - inset) put(r0 + i, c, if (i == 1) stripe else Px.mul(hull, if (i > 2) .8 else 1.0))
        }
        for (c in x0 - 1..x0 + len) put(r0 - 1, c, Px.hx("#5A4A3A"))     // the rail
        val dh = x0 + len / 2 - 3
        for (c in dh until dh + 5) { put(r0 - 2, c, Px.hx("#8A6A4A")); put(r0 - 3, c, Px.hx("#6A4A32")) }
        if (night) { put(r0 - 2, dh + 1, WARM, LIGHT); put(r0 - 2, dh + 3, WARM, LIGHT); flicker += intArrayOf(r0 - 2, dh + 1, WARM); flicker += intArrayOf(r0 - 2, dh + 3, WARM) }
        // bowsprit
        val bx = if (bowLeft) x0 - 1 else x0 + len
        for (k in 0 until 5) put(r0 - 1 - k / 2, bx + if (bowLeft) -k else k, MAST)
        val tip = intArrayOf(r0 - 3, bx + if (bowLeft) -4 else 4)
        for ((mi, mx) in masts.withIndex()) {
            val mt = tops[mi]
            for (r in mt until r0 - 1) put(r, mx, MAST)
            // one short yard high up, below it a boom with the sail furled on it, and a slanting gaff
            for (c in mx - 2..mx + 2) if (c != mx) put(mt + 5, c, MAST)
            val dir = if (bowLeft) 1 else -1; val by = r0 - 6
            for (k2 in 1..8) { put(by, mx + dir * k2, MAST); if (k2 < 8) put(by - 1, mx + dir * k2, Px.mul(Px.hx("#D8CDB4"), if (k2 % 3 == 0) .8 else 1.0)) }
            for (k2 in 1..6) put(mt + 16 - k2, mx + dir * k2, MAST)
            put(mt - 1, mx, if (night) RED else Px.hx("#B8322A"), if (night) LIGHT else LAND)
            // stays to the bow and the stern, faint so the houses show through
            fun stay(r1: Int, c1: Int) {
                val steps = max(abs(r1 - mt), abs(c1 - mx))
                for (s in 1 until steps) if (s % 2 == 0) {
                    val r = mt + (r1 - mt) * s / steps; val c = mx + (c1 - mx) * s / steps
                    val i = r * cols + c; if (i in col.indices && kind[i] != LIGHT) col[i] = Px.mix(col[i], ROPE, .6)
                    if (xmas && night && s % 4 == 0 && r in 0 until rows) { put(r, c, WARM, LIGHT); treeLights += intArrayOf(r, c, WARM) }
                }
            }
            stay(r0 - 1, x0 + if (bowLeft) len else 0)
            if (mi == 0) stay(tip[0], tip[1])
        }
    }
    ship(8, 22, Px.hx("#1E1E22"), Px.hx("#E8E2D0"), intArrayOf(13, 23), intArrayOf(84, 88), true)
    ship(40, 14, Px.hx("#234A3A"), Px.hx("#B8322A"), intArrayOf(46), intArrayOf(90), false)
    ship(66, 26, Px.hx("#6A2E22"), Px.hx("#E6CF7A"), intArrayOf(76, 88), intArrayOf(86, 81), false)
    // their reflections, broken
    for (r in shore + 6 until shore + 12) for (c in 0 until cols) {
        val src = get(shore + 6 - (r - shore - 6) - 1, c)
        val i = r * cols + c; if (kind[i] == WATER && (r + c) % 3 != 0) col[i] = Px.mix(col[i], src, .25)
    }
    // the near quay at the bottom of the screen
    val nearTop = shore + 58
    if (nearTop < rows) {
        for (r in nearTop until rows) for (c in 0 until cols) {
            val cob = Px.mix(Px.hx("#4A4640"), Px.hx("#666058"), m(r * 3, c * 2))
            put(r, c, if (r == nearTop) Px.hx("#8A8478") else if (snowAmt > 0 && m(r, c) > .45) Px.mul(SNOW, .85 + .1 * n(r, c)) else if ((r + c) % 2 == 0) Px.mul(cob, .9) else cob)
        }
        for (c in 7 until cols step 19) { put(nearTop - 1, c, Px.hx("#2A2A2E")); put(nearTop - 2, c, Px.hx("#2A2A2E")); put(nearTop - 3, c, Px.hx("#3A3A3E")) }
    }
}
