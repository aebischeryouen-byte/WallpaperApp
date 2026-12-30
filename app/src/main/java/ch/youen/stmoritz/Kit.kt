package ch.youen.stmoritz

import kotlin.math.*

/** Something that crosses the picture, to and fro or always the same way. row is the row of its foot. */
class Mover(
    val art: Array<String>, val pal: Map<Char, Int>, val row: Int, val c0: Int, val c1: Int, val ms: Long,
    val offset: Long = 0, val pause: Long = 0,                       // how far into its round it is at the start, how long it stays away after a passage
    val floats: Boolean = false,                                     // it mirrors in the water and leaves a wake
    val day: Boolean = true, val night: Boolean = true, val warm: Double = -99.0, val dry: Boolean = false,
    val lights: String = "", val oneWay: Boolean = false, val bob: Double = 0.0, val climb: Int = 0,
    val other: Array<String>? = null, val beat: Long = 350, val own: Boolean = false,
    val fixed: Boolean = false,                                      // it stays in its column and only climbs
)

/** An effect at a fixed place; what v holds depends on the kind, see [Motion.effects]. */
class Fx(val kind: String, vararg val v: Int, val a: Int = 0, val b: Int = 0)

/** What the many places are put together from: walls, towers, trees, slopes. */
abstract class Kit(g: Grid) : Poster(g) {
    protected fun P(vararg p: Pair<Char, String>) = p.associate { it.first to hx(it.second) }
    protected val temp = inp.wx?.temp ?: 10.0
    protected val grass = if (month in 10..11) hx("#A09450") else if (month in 4..9) hx("#7FA254") else hx("#8E8464")
    protected val leaf = if (month in 10..11) hx("#C07A32") else if (month in 4..9) hx("#4E7E44") else hx("#7A6A56")
    protected val snowRoof get() = Px.mul(snowC, .96)

    protected fun move(m: Mover) { g.movers += m }
    protected fun fx(kind: String, vararg v: Int, a: Int = 0, b: Int = 0) { g.effects += Fx(kind, *v, a = a, b = b) }
    /** No water in this picture: no glitter, no rings of rain. */
    protected fun dry() { g.dry = true }

    protected fun fill(r0: Int, r1: Int, c0: Int, c1: Int, v: Int, t: Double = 0.0, grain: Double = .10, k: Byte = LAND) { for (r in r0..r1) for (c in c0..c1) put(r, c, Px.mul(v, 1 - grain / 2 + grain * hs(r, c, 301)), t, k) }
    /** Ground below a line, in two tones, white where snow lies. */
    protected fun land(o: Outline, c0: Int, c1: Int, r1: Int, a: Int, b: Int, k: Int, part: Double = .52, t: Double = 0.0, snowy: Boolean = true, flat: Double = 2.4) {
        for (cc in max(0, c0) * 2..min(cols - 1, c1) * 2 + 1) { val c = cc / 2.0
            for (rr in max(0, ((o.at(c) + .7 * (Noise.soft(c, 1.0, k + 2) - .5)) * 2).roundToInt())..min(hr - 1, r1 * 2 + 1)) {
                val r = rr / 2.0; val q = Noise.clouds(c / 5.0, r / flat, k); val tuft = Noise.soft(c / .9, r / .6, k + 3)
                dot(rr, cc, if (snowy && winter && (white && q < .70 || !white && q < .45)) Px.mul(snowC, .92 + .08 * q + .04 * tuft) else Px.mul(Px.mix(a, b, Scene.smooth(part - .05, part + .05, q)), .84 + .16 * tuft + .14 * Noise.hash(rr, cc, k + 1)), t + .5 * (tuft - .5))
            } }
    }
    /** A far range, pale in the air, white above the snow line. */
    protected fun range(o: Outline, v: Int, air: Double, k: Int, to: Int = shore, snow: Boolean = true) {
        hz = air.toFloat()
        for (cc in 0 until hc) { val c = cc / 2.0; val t0 = o.at(c) + 1.2 * (Noise.soft(c * .9, 3.0, k) - .5) + .8 * (Noise.hash(cc, k, 3) - .5); val fall = (o.at(c - 6) - o.at(c + 6)) * .5; val lean = (fall / 2.5).coerceIn(-1.0, 1.0) * .5
            for (rr in max(0, (t0 * 2).roundToInt()) until to * 2) { val r = rr / 2.0; val rib = .7 * Noise.soft((c - lean * (r - t0)) / 3.4, (r - t0) / 9.0, k + 4) + .3 * Noise.soft((c - lean * (r - t0)) / 1.1, (r - t0) / 4.0, k + 5)
                dot(rr, cc, if (snow && e(r) + .16 * (Noise.soft(c / 1.6, r / 1.4, k) - .5) > snowLine) snowC else Px.mul(v, .92 + .16 * Noise.soft(c / 2.2, r / 2.0, k + 2)), (rib - .5) * 2.8 - fall * .06) } }
        hz = 0f
    }
    protected fun roofRow(r: Int, a: Int, b: Int, v: Int, eave: Boolean) { for (c in a..b) put(r, c, if (winter) Px.mul(snowC, if (eave) .80 else 1.0) else Px.mul(v, if (eave) .84 else 1.0), if (c > (a + b) / 2) .6 else -.4) }

    /** A house: 0 pointed roof, 1 flat, 2 low hipped roof, 3 stepped gable, 4 mansard, 5 dome. */
    protected fun house(base: Int, c: Int, w: Int, h: Int, wall: Int, roof: Int, style: Int = 0, every: Int = 3) {
        for (i in 0 until h) for (j in 0 until w) if (i % every == every - 2 + (if (every == 2) 1 else 0) && j % 2 == 1 && j < w - (if (w > 3) 1 else 0) && i < h) window(base - i, c + j)
            else put(base - i, c + j, Px.mul(wall, (if (j == w - 1 && w > 2) .84 else 1.0) * (.95 + .08 * hs(base - i, c + j, 303))), if (j >= w - 2) .7 else -.3)
        val top = base - h
        when (style) {
            0 -> gable(top, c, w, roof)
            1 -> for (j in 0 until w) put(top, c + j, if (winter) snowRoof else Px.mul(roof, .95))
            2 -> { roofRow(top, c - 1, c + w, roof, true); roofRow(top - 1, c, c + w - 1, roof, false) }
            3 -> { for (k in 0..(w - 1) / 2) for (j in k until w - k) put(top - k, c + j, if (j == k || j == w - 1 - k) (if (winter) snowC else hx("#EDE4D0")) else if (k == 0 && j == w / 2) hx("#38403E") else wall, -.2) }
            4 -> { for (j in 0 until w) if (j % 3 == 1 && w > 4) window(top, c + j) else put(top, c + j, roof, -.2); roofRow(top - 1, c, c + w - 1, roof, true); roofRow(top - 2, c + 1, c + w - 2, roof, false) }
            5 -> dome(top, c + w / 2, w / 2, roof)
        }
    }
    /** A chain of houses along a base line. */
    protected fun street(base: Int, c0: Int, c1: Int, h0: Int, h1: Int, walls: List<String>, roofs: List<String>, styles: List<Int>, seed: Int, w0: Int = 4, w1: Int = 6, every: Int = 3) {
        var c = c0; var i = 0
        while (c < c1) { val w = min(w0 + (hs(i, seed, 305) * (w1 - w0 + 1)).toInt(), c1 - c + 1); if (w < 3) break
            house(base, c, w, h0 + (hs(i, seed, 306) * (h1 - h0 + 1)).toInt(), hx(walls[(hs(i, seed, 307) * walls.size).toInt().coerceAtMost(walls.size - 1)]), hx(roofs[(hs(i, seed, 308) * roofs.size).toInt().coerceAtMost(roofs.size - 1)]), styles[(hs(i, seed, 309) * styles.size).toInt().coerceAtMost(styles.size - 1)], every); c += w; i++ }
    }
    /** A pointed roof in rows of tiles, its gable to the front. */
    protected fun gable(top: Int, c: Int, w: Int, roof: Int) {
        val a = 2 * c - 2; val b = 2 * (c + w) + 1; val n = (b - a) / 2 + 1; val steep = if (w <= 4) 1.0 else .86
        for (k in 0 until ceil(n / steep * .99).toInt()) { val x = (k * steep).roundToInt(); val r = 2 * top + 1 - k
            for (cc in a + x..b - x) { val rim = cc <= a + x + 1 || cc >= b - x - 1; dot(r, cc, if (winter) Px.mul(snowC, if (k == 0) .78 else .95 + .05 * Noise.hash(r, cc, 330)) else Px.mul(roof, (if (k == 0) .70 else if (rim) 1.10 else if (k % 2 == 0) .94 else 1.02) * (.94 + .12 * Noise.hash(r, cc / 2, 331))), if (cc > (a + b) / 2) .7 else -.5) } }
    }
    protected fun dome(base: Int, c: Int, rad: Int, v: Int) {
        val q = rad * 2 + 1.2; val m = 2 * c + .5
        for (k in 0..q.toInt()) { val w = sqrt(max(0.0, q * q - k * k)); for (cc in ceil(m - w).toInt()..floor(m + w).toInt()) { val u = (cc - m) / (w + .6); dot(2 * base + 1 - k, cc, if (winter && k > q * .45 && u < .5) snowC else Px.mul(v, if (u in -.55.. -.25 && k > 1) 1.16 else if (abs(u * 4 - (u * 4).roundToInt()) < .16 && rad > 2) .90 else 1.0), u * 1.1) } }
    }
    /** A tower with a pointed roof. */
    protected fun tower(base: Int, c: Int, w: Int, h: Int, wall: Int, roof: Int, roofH: Int, cross: Boolean = false, every: Int = 4) {
        for (i in 0 until h) for (j in 0 until w) if (i % every == every - 1 && j == w / 2 && w > 1 && i < h - 1) window(base - i, c + j) else put(base - i, c + j, Px.mul(wall, .94 + .1 * hs(base - i, c + j, 304)), if (j > w / 2) .8 else -.4)
        for (k in 0 until roofH * 2) { val hw = (w + .6) * (1 - k / (roofH * 2.0)); val m = 2 * c + w - .5; for (cc in 2 * c - 1..2 * (c + w)) if (abs(cc - m) <= hw) dot(2 * (base - h) + 1 - k, cc, if (white && (cc - m) / (hw + .5) < -.05 + .9 * (Noise.soft(cc / 2.0, k / 2.5, 311) - .5) && k < roofH * 2 - 2) snowC else Px.mul(roof, (if (k == 0) .74 else if (k % 2 == 0) .95 else 1.04)), if (cc > m) .9 else -.6) }
        if (cross) put(base - h - roofH, c + w / 2, BRASS)
    }
    /** A high building with rows of windows. */
    protected fun high(base: Int, c: Int, w: Int, h: Int, v: Int, seed: Int = c) {
        for (i in 0 until h) for (j in 0 until w) if (i % 2 == 1 && i < h - 1 && j < w && (j + seed) % 2 == 0 && hs(i, j, seed + 311) < .72) window(base - i, c + j) else put(base - i, c + j, Px.mul(v, if (i % 2 == 0) .96 else .88), if (j >= w - 1) .9 else -.4)
        if (winter) for (j in 0 until w) put(base - h, c + j, snowC)
    }
    protected fun tree(base: Int, c: Int, rad: Int, v: Int = leaf) {
        for (i in 0..3) dot(2 * base + 1 - i, 2 * c, hx("#5E4630"))
        val bare = month in listOf(12, 1, 2) && v == leaf; val q = rad * 2 + .9; val my = 2 * (base - 1 - rad) + .5; val mx = 2 * c + .5
        for (y in -q.toInt() - 1..q.toInt() + 1) for (x in -q.toInt() - 1..q.toInt() + 1) {
            val d = hypot(y.toDouble(), x.toDouble()); val rr = (my + y).roundToInt(); val cc = (mx + x).roundToInt(); if (d > q * (.80 + .34 * Noise.soft(cc / 1.7, rr / 1.7, 312))) continue
            if (bare && Noise.hash(rr, cc, 313) > .50) continue
            val clump = Noise.soft(cc / 1.5, rr / 1.3, 315)
            dot(rr, cc, if (white && y < 0 && Noise.hash(rr, cc, 314) < .6) snowC else Px.mul(v, .66 + .46 * clump + .10 * Noise.hash(rr, cc, 316) - .16 * y / q), (x / q) * .8 + (clump - .5) * .6)
        }
    }
    protected fun palm(base: Int, c: Int, h: Int) {
        val n = h * 2; for (i in 0 until n) dot(2 * base + 1 - i, 2 * c + (i * i * 2 / (n * n)), Px.mul(hx("#8A6C4A"), if (i % 2 == 0) 1.0 else .84), .2)
        val y0 = 2 * base + 1 - n; val x0 = 2 * c + 1.6; val v = hx("#4F8248")
        for ((k, a) in listOf(-2.9, -2.35, -1.75, -1.2, -.65, -.15, .35, 2.8).withIndex()) { val len = 5.4 + (k % 3) * .7; for (i in 0..7) { val q = i / 7.0; val x = x0 + cos(a) * len * q; val y = y0 + sin(a) * len * q * .8 + q * q * 3.4; dot(y.roundToInt(), x.roundToInt(), Px.mul(v, 1.15 - .4 * q - .05 * (k % 3)), if (x > x0) .7 else -.6); if (i in 2..6) dot(y.roundToInt() + 1, x.roundToInt(), Px.mul(v, .74), .5) } }
    }
    /** A bridge of arches: its deck, one pillar every so many columns. */
    protected fun arches(deck: Int, c0: Int, c1: Int, pitch: Int, foot: (Int) -> Int, v: Int, thick: Int = 1) {
        for (c in c0..c1) {
            put(deck, c, if (winter) snowRoof else Px.mul(v, 1.08)); val m = Math.floorMod(c - c0, pitch); val d = min(m, pitch - m)          // distance to the pillar
            val f = foot(c); val half = pitch / 2.0
            for (r in deck + 1..f) { val y = (r - deck - 1.0) / half; val open = if (y >= 1) d > (thick - 1) else d > (thick - 1) + (half - (thick - 1)) * (1 - sqrt((1 - (1 - y) * (1 - y)).coerceIn(0.0, 1.0))) && r > deck + 1
                if (!open) put(r, c, Px.mul(v, (if (d == 0) .98 else .84) * (.95 + .1 * hs(r, c, 317))), if (m in 1..pitch / 2) .8 else -.4) }
        }
    }
    /** Lamps on posts. */
    protected fun posts(r: Int, vararg cs: Int, h: Int = 2, v: Int = warm, s: Double = .9) { for (c in cs) { for (i in 0 until h * 2) dot(2 * r + 1 - i, 2 * c, hx("#4A4844")); if (lampsOn > .05) lamp(r - h, c, v, s, 4.5) else { val y = 2 * (r - h); dot(y, 2 * c, hx("#3E3E3C")); dot(y + 1, 2 * c, hx("#E8E4D4")); dot(y + 1, 2 * c - 1, hx("#C8C4B4")); dot(y + 1, 2 * c + 1, hx("#C8C4B4")) } } }
    /** Art in fine dots: base and column of the coarse grid. */
    protected fun small(base: Int, c0: Int, lines: Array<String>, pal: Map<Char, Int>, flip: Boolean = false) { val w = lines.maxOf { it.length }; for ((i, l) in lines.withIndex()) for ((j, ch) in l.withIndex()) dot(2 * base + 2 - lines.size + i, 2 * c0 + (if (flip) w - 1 - j else j), pal[ch] ?: continue, if (i > lines.size / 2) .4 else -.4) }
    /** A thin line between two fine dots. */
    protected fun line(r0: Double, c0: Double, r1: Double, c1: Double, v: Int, k: Byte = LAND) { val n = ceil(max(abs(r1 - r0), abs(c1 - c0))).toInt().coerceAtLeast(1); for (i in 0..n) dot((r0 + (r1 - r0) * i / n).roundToInt(), (c0 + (c1 - c0) * i / n).roundToInt(), v, 0.0, k) }
    /** A clock with twelve marks; radius in fine dots. */
    protected fun dial(r: Double, c: Double, q: Double, face: Int, rim: Int, lit: Boolean) {
        for (y in floor(-q - 1).toInt()..ceil(q + 1).toInt()) for (x in floor(-q - 1).toInt()..ceil(q + 1).toInt()) { val d = hypot(y.toDouble(), x.toDouble()); if (d > q + .9) continue
            val a = (atan2(x.toDouble(), -y.toDouble()) / (PI / 6)); val mark = d > q * .72 && d < q && abs(a - a.roundToInt()) * PI / 6 * d < .55
            dot((r + y).roundToInt(), (c + x).roundToInt(), if (d > q) rim else if (mark) Px.mix(face, hx("#3A3A3A"), .7) else face, 0.0, if (lit && d <= q) OWN else LAND) }
    }
    protected fun pine(base: Int, c0: Int, c1: Int, step: Int, h: Int, k: Int, gap: Double = .2) { var c = c0; while (c <= c1) { if (hs(c, base, k) > gap) fir(base + (hs(c, k, 319) * 2).toInt(), c, h + (hs(c, base, k + 1) * 3).toInt(), false, hs(c, base, k + 2)); c += step } }
    protected fun wood(o: Outline, c0: Int, c1: Int, r1: Int, k: Int, thin: Double = .18, larch: Double = .55, h: Int = 3) {
        for (b in 40..r1 step 2) for (j in 0..cols / 2) { val c = j * 2 + b / 2 % 2; if (c !in c0..c1 || b < o.at(c) + 1 || hs(b, j, k) < thin) continue; fir(b, c, h + (hs(b, j, k + 1) * 2.4).toInt(), Noise.soft(c / 6.0, b / 5.0, k + 2) > larch, hs(b, j, k + 3)) }
    }
    protected fun stripe(r: Int, c0: Int, c1: Int, v: Int, t: Double = 0.0) { for (c in c0..c1) put(r, c, v, t) }

    /** For the places without weather: colours that stay as they are painted. */
    protected fun own(r: Int, c: Int, v: Int) = put(r, c, v, 0.0, OWN)
    protected fun stars(r1: Int, dens: Double, bg: (Int) -> Int) { for (r in 0..min(rows - 1, r1)) for (c in 0 until cols) own(r, c, if (hs(r, c, 321) > 1 - dens) Px.mix(bg(r), if (hs(c, r, 322) > .7) hx("#FFE2B0") else hx("#E8F0FF"), .35 + .65 * hs(r + 9, c, 323)) else bg(r)) }

    // ---------- things that move, drawn once for all places ----------
    protected companion object {
        val STEAMER = arrayOf("......kk......", "...f..rr......", "...wwwwwwww...", "..wowowowowow.", "wwwwwwwwwwwwww", "hhhhhHHHHhhhhh", ".hhhhHHHHhhhh.")
        val SAIL = arrayOf("....m....", "...sm....", "...smj...", "..ssmj...", "..ssmjj..", ".sssmjj..", ".sssmjjj.", "sssSm....", "....m....", "hhhhhhhhH", ".hhhhhhh.")
        val SMALLSAIL = arrayOf("..m...", ".sm...", ".smj..", "ssmjj.", "..m...", "hhhhhh", ".hhhh.")
        val TOUR = arrayOf(".gggggggggg.", "powowowowowp", "hhhhhhhhhhhh", ".hhhhhhhhhh.")
        val MOTORBOAT = arrayOf("...ww..", "..www..", "hhhhhhh", ".hhhhh.")
        val YACHT = arrayOf(".....m......", "....www.....", "...wowow....", ".wwwwwwwww..", "wowowowowoww", ".hhhhhhhhhh.")
        val CAR = arrayOf(".gg..", "TbbbH", ".k.k."); val BIKE = arrayOf(".h.", ".jj", "o.o")
        val GLIDER = arrayOf(".aaa.", "abaab", "b...b", ".s.s.", "..p.."); val COW = arrayOf("........hh", "......bbhh", "bbwwbbbbh.", "bbbwwbbb..", "wbbbwwbb..", "wbbbbbbb..", ".l.l..l.l.", ".l.l..l.l.")
        val PLANE = arrayOf(".w.....", ".ww....", "wwwwwwb", "..gww..", "...g...")
        val SHIP = arrayOf("ww...........", "ow.rgbrygrb..", "wwbgryrbgyrb.", "hhhhhhhhhhhhh", ".hhhhhhhhhhh.")
        val GULL = "#F4F2E8"; val DARKBIRD = "#3E4A4C"
    }
    protected fun P2(vararg p: Pair<Char, Int>) = mapOf(*p)
    protected val steamerPal = P('k' to "#2C2A28", 'r' to "#C8382C", 'f' to "#D8332A", 'w' to "#F6F2E6", 'o' to (if (g.night) "#FFDC90" else "#4A5A60"), 'h' to "#F0ECE0", 'H' to "#B8923E")
    protected fun steamer(row: Int, ms: Long = 110_000) = move(Mover(STEAMER, steamerPal, row, 0, cols, ms, floats = true, lights = "o"))
    protected fun sail(row: Int, ms: Long, jib: String = "#E0592E", hull: String = "#F4F1E6", off: Long = 0) = move(Mover(if (row < shore + 26) SMALLSAIL else SAIL, P('m' to "#9A8E78", 's' to "#F8F4E8", 'S' to "#DCD4C0", 'j' to jib, 'h' to hull, 'H' to "#C8322A"), row, 0, cols, ms, off, floats = true, night = false, warm = 6.0))
    protected fun boat(row: Int, ms: Long, hull: String = "#A8683A", off: Long = 0) = move(Mover(MOTORBOAT, P('w' to "#F4F1E6", 'h' to hull), row, 0, cols, ms, off, floats = true))
    protected fun birds(top: Int, dark: Boolean = false) = fx("birds", top, a = hx(if (dark) DARKBIRD else GULL))
    protected fun flag(r: Int, c: Int, a: String, b: String = a, h: Int = 5) { for (i in 0 until h) put(r + i, c, hx("#D8D4C8")); fx("flag", r, c, a = hx(a), b = hx(b)) }
}
