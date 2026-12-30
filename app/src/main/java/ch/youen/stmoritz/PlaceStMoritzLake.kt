package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * St. Moritz as it looks from the far shore of the lake, after a photo Youen took: the snow slope of Corviglia with
 * the lit ski run, the wooded hill, the village climbing up the slope, its lights standing long in the water.
 * The little peninsula of the photo is left out; there the railway runs on a stone embankment above the lake.
 *
 * Unlike the other places this one is painted in two steps: first what things are made of (their colour in white
 * light), then the light of the hour, the lamps and the haze on top. So dusk is blue, snow under a lamp is warm.
 * Positions are given in units of the photo (0..1902 across the screen, the shore at 1003) and turned into dots.
 */
class LakeView(private val g: Grid) {
    private val inp = g.inp; private val cols = g.cols; private val rows = g.rows; private val shore = g.shore
    private val haze = FloatArray(rows * cols)
    private val er = FloatArray(rows * cols); private val eg = FloatArray(rows * cols); private val eb = FloatArray(rows * cols)
    private val s = g.view / 1902.0
    private val winter = g.snowAmt > 0
    private val white = g.snowAmt >= 1.0
    private val month = inp.month
    private val alt = g.alt
    // where it snows or rains there is no blue sky
    private val cover = if ((inp.wx?.code ?: 0) >= 51 && (inp.wx?.code ?: 0) !in 80..86) max(g.cover, .98) else g.cover
    private val vis = inp.wx?.vis ?: 30000.0
    private val storm = (inp.wx?.code ?: 0) >= 95
    /** 0 by day, 1 when the street lamps are fully on. */
    private val lampsOn = 1 - Scene.smooth(-4.0, 1.5, alt)

    private fun gx(x: Double) = (cols - g.view) / 2 + x * s
    private fun gy(y: Double) = shore + (y - 1003) * s
    private fun px(c: Int) = (c - (cols - g.view) / 2) / s
    private fun py(r: Int) = (r - shore) / s + 1003
    private fun cx(x: Int) = gx(x.toDouble()).roundToInt()
    private fun ry(y: Int) = gy(y.toDouble()).roundToInt()

    // ---- noise that has no grid: the same place always gives the same value
    private fun hs(x: Int, y: Int, k: Int): Double { var h = x * 374761393 + y * 668265263 + k * 1274126177; h = (h xor (h ushr 13)) * 1274126177; h = h xor (h ushr 16); return (h and 0x7fffffff) / 2147483647.0 }
    private fun vn(x: Double, y: Double, k: Int): Double {
        val x0 = floor(x); val y0 = floor(y); val tx = (x - x0).let { it * it * (3 - 2 * it) }; val ty = (y - y0).let { it * it * (3 - 2 * it) }
        val xi = x0.toInt(); val yi = y0.toInt()
        return (hs(xi, yi, k) * (1 - tx) + hs(xi + 1, yi, k) * tx) * (1 - ty) + (hs(xi, yi + 1, k) * (1 - tx) + hs(xi + 1, yi + 1, k) * tx) * ty
    }
    private fun fbm(x: Double, y: Double, k: Int): Double {
        val x1 = (x * .8 + y * .6) * 2.03 + 17; val y1 = (y * .8 - x * .6) * 2.03; val x2 = (x1 * .8 + y1 * .6) * 2.07; val y2 = (y1 * .8 - x1 * .6) * 2.07 + 5
        return .54 * vn(x * .96 + y * .28, y * .96 - x * .28, k) + .29 * vn(x1, y1, k + 1) + .17 * vn(x2, y2, k + 2)
    }

    /** A line through points of the photo: x, y, x, y ... */
    private class Line(private vararg val p: Int) {
        fun at(x: Double): Double {
            if (x <= p[0]) return p[1].toDouble()
            var i = 2; while (i < p.size) { if (x <= p[i]) { val t = (x - p[i - 2]) / (p[i] - p[i - 2]); return p[i - 1] + (p[i + 1] - p[i - 1]) * t }; i += 2 }
            return p[p.size - 1].toDouble()
        }
    }
    private val farTop = Line(-110, 562, 0, 528, 110, 490, 200, 468, 420, 440, 620, 395, 760, 335, 880, 280, 1000, 228, 1160, 170, 1320, 128, 1500, 92, 1640, 66, 1720, 72, 1800, 94, 1900, 112, 2010, 150)
    private val woodTop = Line(-110, 592, 0, 572, 150, 540, 330, 502, 560, 487, 780, 490, 920, 500, 990, 515, 1100, 492, 1220, 482, 1330, 446, 1420, 440, 1560, 392, 1700, 338, 1900, 262, 2010, 230)
    private val townTop = Line(-110, 852, 0, 850, 230, 800, 330, 764, 480, 752, 560, 792, 700, 790, 742, 650, 770, 616, 960, 606, 1250, 590, 1480, 604, 1600, 640, 1680, 720, 1760, 800, 1850, 850, 2010, 880)
    // the lit ski run, from its top down to where it goes behind the wood
    private val run = arrayOf(1004 to 226, 985 to 262, 955 to 300, 915 to 338, 880 to 372, 845 to 402, 800 to 430, 750 to 452, 700 to 472, 650 to 492)

    // ---- what a dot is made of
    private var hz = 0f
    private fun put(r: Int, c: Int, v: Int, k: Byte = LAND) { if (r in 0 until shore && c in 0 until cols) { g.put(r, c, v, k); haze[r * cols + c] = hz } }

    private class Lamp(val r: Double, val c: Double, val s: Double, val red: Double, val gr: Double, val bl: Double, val radius: Int)
    private val lamps = ArrayList<Lamp>()
    private val shine = ArrayList<DoubleArray>()        // lights that stand in the water: row, col, strength, colour
    private val warm = Px.hx("#FFB45E"); private val amber = Px.hx("#FFA040"); private val pale = Px.hx("#FFE3AE"); private val cool = Px.hx("#F6FFDC"); private val shineC = Px.hx("#D6DCA8")

    private fun lamp(r: Int, c: Int, v: Int, s: Double, radius: Int, dot: Boolean = true) {
        if (lampsOn <= .05) return
        if (dot) put(r, c, Px.mix(Px.hx("#6A665E"), v, lampsOn), LIGHT)
        val m = max(Px.r(v), 1).toDouble()
        lamps += Lamp(r.toDouble(), c.toDouble(), s * lampsOn, 1.0, Px.g(v) / m, Px.b(v) / m, radius)
        shine += doubleArrayOf(r.toDouble(), c.toDouble(), s * lampsOn, v.toDouble())
    }

    // things that stand on the ground, drawn from the back to the front by the row of their foot
    private val things = ArrayList<Pair<Int, () -> Unit>>()
    private fun thing(foot: Int, draw: () -> Unit) { things.add(Pair(foot, draw)) }

    fun paint() {
        sky()
        slope()
        ground()
        woods(); town(); railway()
        for (t in things.sortedBy { it.first }) t.second()
        signalbahn()
        shoreline()
        light()
        water()
        g.ownLight = true
    }

    // ---------- sky ----------
    private fun key(a: Double, keys: Array<Pair<Double, String>>): Int {
        if (a >= keys[0].first) return Px.hx(keys[0].second)
        for (i in 1 until keys.size) if (a >= keys[i].first) return Px.mix(Px.hx(keys[i].second), Px.hx(keys[i - 1].second), (a - keys[i].first) / (keys[i - 1].first - keys[i].first))
        return Px.hx(keys.last().second)
    }
    private val top = key(alt, arrayOf(18.0 to "#2F6DB4", 6.0 to "#3F76B0", 0.0 to "#5074AE", -4.0 to "#4E69A4", -7.0 to "#33487E", -12.0 to "#101B3C", -18.0 to "#080D1C"))
    private val low = key(alt, arrayOf(18.0 to "#9CC2E0", 6.0 to "#B8CBD8", 1.0 to "#D8B4A0", -1.5 to "#B898A6", -4.0 to "#7C86B0", -7.0 to "#55669A", -12.0 to "#222F56", -18.0 to "#131C33"))
    // light from the open sky and from the sun, as red, green, blue
    private fun rgbOf(v: Int, f: Double) = doubleArrayOf(Px.r(v) / 255.0 * f, Px.g(v) / 255.0 * f, Px.b(v) / 255.0 * f)
    private val amb: DoubleArray = run {
        val clear = rgbOf(key(alt, arrayOf(12.0 to "#8094B0", 0.0 to "#7687B0", -4.0 to "#6474A0", -7.0 to "#4A5886", -12.0 to "#2C3656", -18.0 to "#222B42")), 1.0)
        val grey = rgbOf(key(alt, arrayOf(12.0 to "#DADEE2", 0.0 to "#929CB0", -4.0 to "#7085B2", -7.0 to "#4E6090", -12.0 to "#2C364E", -18.0 to "#252D40")), 1.0)
        val k = Scene.smooth(.35, .95, cover)
        val moon = if (inp.moon.alt > 0) .16 * inp.moon.fraction * sin(Math.toRadians(inp.moon.alt)).pow(.6) * (1 - .8 * k) * g.glow else 0.0
        DoubleArray(3) { (if (storm) .66 else 1.0) * clear[it] * (1 - k) + (if (storm) .66 else 1.0) * grey[it] * k + moon * doubleArrayOf(.8, .92, 1.15)[it] }
    }
    private val sunCol = rgbOf(key(alt, arrayOf(22.0 to "#FFF4E2", 10.0 to "#FFE4C0", 4.0 to "#FFBE88", 0.0 to "#FF9478", -3.0 to "#F07C78")), 1.0)
    private val sunClear = 1 - Scene.smooth(.35, .95, cover)
    /** How much sun reaches a height: in the morning and evening only the upper slope is lit. e is 0 at the lake, 1 on top. */
    private fun sunlit(e: Double) = Scene.smooth(0.0, 1.0, (alt + 11 * e - 7) / 2.6) * sunClear

    private val cloudA = DoubleArray(rows * cols)
    private fun cloudAt(r: Double, c: Double): Double {
        if (cover < .04) return 0.0
        val y = (shore - r).coerceAtLeast(0.0)
        val x = c + inp.cloudShift; val warp = 16 * (vn(x / 34, y / 30, 69) - .5)
        val n = fbm((x + warp) / 44, (260 - y + warp * .6) / 21, 71)
        val th = .74 - .60 * cover - .42 * Scene.smooth(.86, 1.0, cover)
        return Scene.smooth(th, th + .24, n) * Scene.smooth(.03, .2, cover)
    }
    private val floodOn = g.floodOn
    private val runMid = doubleArrayOf(gy(360.0), gx(890.0))
    /** The lit run seen through cloud and haze: a pale green shine around it. */
    private fun runGlow(r: Int, c: Int): Double { if (!floodOn) return 0.0; val d = hypot((r - runMid[0]) * 1.3, (c - runMid[1]) * .7); return (1 - d / 52).coerceAtLeast(0.0).pow(2) }
    private fun cloudCol(r: Double, c: Double): Int {
        val b = (if (storm) .66 else .74) + (if (storm) .42 else .32) * fbm((c + inp.cloudShift) / 36 + 9, (260 - (shore - r)) / 17, 83)
        val sun = .62 * Scene.smooth(-4.0, 6.0, alt) * (1 - .55 * Scene.smooth(.6, 1.0, cover))
        return Px.rgb(255 * b * (amb[0] * .95 + sunCol[0] * sun), 255 * b * (amb[1] * .95 + sunCol[1] * sun), 255 * b * (amb[2] * .95 + sunCol[2] * sun))
    }

    private fun sky() {
        for (r in 0 until shore) {
            val v = Px.mix(top, low, (r / (shore - 60.0)).coerceIn(0.0, 1.0).pow(1.5))
            for (c in 0 until cols) {
                val a = cloudAt(r.toDouble(), c.toDouble()); val i = r * cols + c
                cloudA[i] = a
                var w = if (a > 0) Px.mix(v, cloudCol(r.toDouble(), c.toDouble()), .94 * a) else v
                val gl = runGlow(r, c) * (.14 + .50 * a); if (gl > 0) w = Px.mix(w, shineC, gl)
                g.col[i] = w
            }
        }
        g.cloudA = cloudA
    }

    // ---------- the snow slope behind ----------
    private val snowC = Px.hx("#EEF2F7")
    private fun slope() {
        val grass = if (month in 9..11) Px.hx("#94865A") else if (month in 6..8) Px.hx("#84915A") else Px.hx("#96906C")
        val rock = Px.hx("#6E6A68")
        val top = IntArray(cols) { ry0(farTop.at(px(it)) + 14 * (fbm(it / 7.0, 0.0, 5) - .5) * 2) }
        for (c in 0 until cols) for (r in top[c] until shore) {
            val d = r - top[c]; val x = px(c)
            hz = (.20 + .55 * (1 - vis / 24000).coerceIn(0.0, 1.0) - d * .0012).toFloat().coerceIn(.08f, .85f)
            // folds of the ground, lit from the left
            val h0 = fbm(c / 13.0 + r / 30.0, r / 8.0, 11); val h1 = fbm((c - 1.6) / 13.0 + (r - .8) / 30.0, (r - .8) / 8.0, 11)
            val shade = (.94 + (h0 - h1) * 3.4).coerceIn(.70, 1.06)
            // rock shows near the crest on the right and in the steep right flank
            val rocky = fbm(c / 5.0, r / 2.6, 23) + .16 * (1 - d / 14.0).coerceAtLeast(0.0) * Scene.smooth(1150.0, 1500.0, x) + .13 * Scene.smooth(1500.0, 1750.0, x) * Scene.smooth(40.0, 10.0, d.toDouble()) - .02
            val bare = if (white) rocky > .70 else rocky > .66
            var v = if (bare) Px.mul(rock, shade * (.85 + .3 * hs(r, c, 3)))
                else if (winter && (white || fbm(c / 4.0, r / 3.0, 31) < g.snowAmt * .6 + .25 * (1 - d / 60.0))) Px.mul(snowC, shade)
                else Px.mul(grass, shade * (.92 + .12 * hs(r, c, 4)))
            if (!winter && month in 10..11 && !bare) { val dust = Scene.smooth(.42, .62, fbm(c / 6.0, r / 3.0, 37) + .5 - d / 26.0); if (dust > 0) v = Px.mix(v, Px.mul(snowC, shade), .85 * dust) }
            put(r, c, v)
        }
        // the ski run: groomed and smooth by day, floodlit in the evening
        hz = .10f
        for (i in 1 until run.size) {
            val (x0, y0) = run[i - 1]; val (x1, y1) = run[i]
            for (q in 0..14) {
                val t = q / 14.0; val f = (i - 1 + t) / (run.size - 1)
                val rr = gy(y0 + (y1 - y0) * t); val cc = gx(x0 + (x1 - x0) * t)
                val hw = 1.2 + 2.1 * sin(PI * f.coerceIn(0.0, 1.0)) + (if (f > .7) (f - .7) * 9 else 0.0)
                for (c in floor(cc - hw).toInt()..ceil(cc + hw).toInt()) if (abs(c - cc) <= hw * (.62 + .5 * hs(rr.roundToInt(), c, 33))) {
                    val r = rr.roundToInt()
                    if (r in 0 until shore && c in 0 until cols) { if (winter) put(r, c, Px.hx("#F8FAFC")); g.onRun[r * cols + c] = true }
                }
            }
            path += doubleArrayOf(gy(y0.toDouble()), gx(x0.toDouble()))
        }
        path += doubleArrayOf(gy(run.last().second.toDouble()), gx(run.last().first.toDouble()))
    }

    /** Signal, the upper station of the Signalbahn on the left, and its rope down to St. Moritz Bad, which lies beyond the left edge. */
    private fun signalbahn() {
        val sr = ry(486); val sc = cx(170)
        val from = doubleArrayOf(shore - 9.0, sc - 36.0); val to = doubleArrayOf(sr - 3.0, sc - 2.0)
        hz = .08f
        for (r in to[0].toInt()..from[0].toInt()) {
            val f = (from[0] - r) / (from[0] - to[0]); val c = Motion.ropeCol(from, to, f).roundToInt()
            if (c in 0 until cols && r in 0 until shore) { val i = r * cols + c; if (g.kind[i] == SKY) g.kind[i] = LAND; val v = g.col[i]; put(r, c, if (.3 * Px.r(v) + .59 * Px.g(v) + .11 * Px.b(v) > 115) Px.mix(v, Px.hx("#23272C"), .72) else Px.mix(v, Px.hx("#C4CCD4"), .42)) }
        }
        // the building: open to the left where the cabins come in, a snowy roof, windows to the lake
        for (r in sr - 3..sr) for (c in sc - 2..sc + 4) put(r, c, when { r == sr - 3 -> if (winter) snowC else Px.hx("#6A6E72"); c < sc -> Px.hx("#2C3034"); r == sr -> Px.hx("#7A6E60"); else -> Px.hx("#94836C") })
        for (c in intArrayOf(sc + 1, sc + 3)) put(sr - 1, c, glass)
        if (lampsOn > .3 && g.h in 5.0..23.9 && winter) { lamp(sr - 1, sc + 1, pale, .5, 5); lamp(sr - 1, sc + 3, pale, .4, 5); lamp(sr - 1, sc - 1, WARM, .45, 5) }
        g.lift = doubleArrayOf(from[0], from[1], to[0], to[1])
        // a thunderstorm or a gale stops the cabins
        g.liftTimes = if (storm || (inp.wx?.wind ?: 0.0) > 65) null else Signalbahn.departures(inp.month, inp.day, inp.weekday)
    }
    private val path = ArrayList<DoubleArray>()
    private fun ry0(y: Double) = gy(y).roundToInt()

    // ---------- the wooded hill, its clearings, the ground of the village ----------
    private fun inPoly(x: Double, y: Double, vararg p: Int): Boolean {
        var inside = false; var j = p.size - 2; var i = 0
        while (i < p.size) { if ((p[i + 1] > y) != (p[j + 1] > y) && x < (p[j] - p[i]).toDouble() * (y - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) inside = !inside; j = i; i += 2 }
        return inside
    }
    private fun ell(x: Double, y: Double, cx: Int, cy: Int, rx: Int, ry: Int, slant: Double = 0.0): Boolean { val dy = y - cy; return ((x - cx - dy * slant) / rx).pow(2) + (dy / ry).pow(2) < 1 }
    /** Open places in the wood: a ski meadow on the right, a cut in the middle, small glades on the left. */
    private fun open(x: Double, y: Double) = inPoly(x, y, 1300, 565, 1420, 540, 1560, 520, 1760, 486, 1838, 536, 1770, 580, 1650, 640, 1490, 632, 1370, 590) ||
        ell(x, y, 1012, 566, 38, 52, .45) || ell(x, y, 1130, 580, 70, 22) || ell(x, y, 252, 588, 44, 26) || ell(x, y, 124, 736, 28, 17) || ell(x, y, 532, 738, 44, 34) || ell(x, y, 628, 800, 20, 40) || ell(x, y, 762, 590, 18, 22)

    private fun ground() {
        val floor = if (month in 9..11) Px.hx("#6A5A3A") else Px.hx("#44502E"); val lawn = if (month in 10..11) Px.hx("#96905A") else Px.hx("#82A056")
        for (c in 0 until cols) {
            val x = px(c)
            for (r in ry0(woodTop.at(x)) until shore) {
                val y = py(r); val town = y > townTop.at(x); val clear = open(x, y)
                hz = if (town) .02f else .06f
                val sh = .90 + .16 * fbm(c / 6.0, r / 3.5, 41)
                put(r, c, if (winter && (white || hs(r, c, 6) < .5)) Px.mul(snowC, sh * (if (town) .84 else if (clear) .98 else .70)) else Px.mul(if (clear) lawn else if (town) Px.hx("#808A60") else floor, sh))
            }
        }
        // the path across the ski meadow
        hz = .04f
        for (q in 0..60) { val t = q / 60.0; put(ry0(612 - 104 * t), gx(1500 + 230 * t).roundToInt(), Px.mul(if (winter) Px.hx("#A8B0BC") else Px.hx("#9A8E70"), 1.0)) }
        for (q in 0..40) { val t = q / 40.0; put(ry0(582 - 30 * t), gx(1350 + 190 * t).roundToInt(), Px.mul(if (winter) Px.hx("#B4BCC8") else Px.hx("#9A8E70"), 1.0)) }
    }

    // kinds of tree: 0 spruce, 1 larch
    private fun tree(base: Int, c: Int, h: Int, kind: Int, rnd: Double, z: Float) {
        hz = z
        val gold = month == 10 || (month == 9 && inp.day > 20); val bare = kind == 1 && (winter || month == 11)
        val v = Px.mul(when {
            kind == 1 && winter -> if (rnd > .5) Px.hx("#62544A") else Px.hx("#504640")
            kind == 1 && month == 11 -> Px.hx("#7A6242")
            kind == 1 && gold -> if (rnd > .5) Px.hx("#D29A34") else Px.hx("#B8842C")
            kind == 1 -> if (rnd > .5) Px.hx("#6A8646") else Px.hx("#5C7A40")
            winter -> if (rnd > .5) Px.hx("#343C40") else Px.hx("#2B3236")
            else -> if (rnd > .5) Px.hx("#36502E") else Px.hx("#2B4329")
        }, .86 + .3 * rnd)
        for (i in 0 until h) {
            val half = min(((i + .7) * .44).toInt(), if (bare) 1 else 3); val r = base - h + 1 + i
            for (dc in -half..half) {
                if (bare && dc != 0 && (r + c + dc) % 2 == 0) continue
                val snowy = white && kind == 0 && dc < 0 && i % 2 == 1 && rnd < .42
                put(r, c + dc, if (snowy) Px.mul(snowC, .82) else Px.mul(v, if (dc < 0) 1.2 else if (dc > 0) .74 else 1.0))
            }
        }
    }

    private fun woods() {
        for (b in ry(225)..shore - 10 step 2) for (k in 0..cols / 3 + 1) {
            val c = k * 3 + (if (b % 4 == 0) 1 else -1) + (hs(b, k, 51) * 2.4 - 1.2).roundToInt()
            val x = px(c); val y = py(b)
            if (y < woodTop.at(x) || y > townTop.at(x) + 10 || open(x, y) || open(x, y - 12)) continue
            // thinner toward the crest on the right and around the glades
            val thick = .93 - .35 * Scene.smooth(.55, .72, fbm(c / 9.0, b / 6.0, 57)) - (if (x > 930 && x < 1280 && y > 545) .5 else 0.0) - .3 * Scene.smooth(1350.0, 1700.0, x) * Scene.smooth(60.0, 0.0, y - woodTop.at(x))
            val q = hs(b, k, 53); if (q > thick) continue
            val h = 3 + (hs(b, k, 54) * 2.2).toInt() + (if (y > 640) 1 else 0) + (if (y > 740) 1 else 0)
            val kind = if (fbm(c / 11.0, b / 9.0, 59) > .47) 1 else 0
            thing(b) { tree(b, c, h, kind, hs(b, k, 55), .07f) }
        }
    }

    // ---------- the village ----------
    private var pid = 1200
    private val glass = Px.hx("#3A4048")
    private fun window(r: Int, c: Int, id: Int) {
        if (c !in 0 until cols || r !in 0 until shore) return
        if (g.windowLit(id)) {
            val v = when (id % 5) { 0, 1 -> warm; 2 -> amber; 3 -> WARM; else -> pale }
            put(r, c, v, LIGHT)
            lamps += Lamp(r.toDouble(), c.toDouble(), .30 * lampsOn, 1.0, .68, .36, 3)
            if (id % 3 != 0) shine += doubleArrayOf(r.toDouble(), c.toDouble(), .34 * lampsOn, v.toDouble())
        } else { put(r, c, glass); if (g.night) g.darkWindows += intArrayOf(r, c) }
    }

    private fun house(x: Int, base: Int, w: Int, h: Int, wall: Int, gable: Boolean, id: Int, every: Double = .62) {
        hz = .02f
        val t = base - h
        for (r in t until base) for (c in x until x + w) put(r, c, Px.mul(wall, (if (c == x + w - 1) .66 else 1.0) * (if (r == t) .70 else 1.0)))
        for (r in t + 1 until base) if (free0(r, x + w)) put(r, x + w, Px.mul(g.col[r * cols + x + w], .72))
        val roof = if (id % 3 == 0) Px.hx("#6A4A3C") else Px.hx("#565A60")
        fun rc(c: Int) = Px.mul(if (winter && (white || hs(c, base, 8) < .5)) snowC else roof, if (c < x + w * .55) 1.0 else .80)
        if (gable) { val rh = max(1, (w + 2) / 5); for (i in 0 until rh) { val cut = (rh - 1 - i) * 2; for (c in x - 1 + cut..x + w - cut) put(t - rh + i, c, rc(c)) } }
        else for (c in x until x + w) put(t - 1, c, rc(c))
        var n = 0
        for (r in t + 1 until base step 2) for (c in x + 1 until x + w - 1 step 2) { val q = hs(id, n, 61); n++; if (q < every) window(r, c, id * 40 + n) else put(r, c, glass) }
        if (id % 9 == 0) g.chimneys += intArrayOf(t - 3, x + w / 3)
    }

    private fun free0(r: Int, c: Int) = r in 0 until shore && c in 0 until cols && g.kind[r * cols + c] == LAND

    private val walls = listOf("#CDBC9C", "#D8CCB6", "#C4A878", "#CCA48A", "#E0D6C4", "#B4946C", "#D0B48C", "#A88664", "#C6AC98").map { Px.hx(it) }

    private fun town() {
        // the big ones, with the place they need: left, right, top, base
        val big = arrayListOf(
            intArrayOf(806, 1012, 716, 862), intArrayOf(1014, 1136, 744, 822), intArrayOf(1446, 1612, 664, 742), intArrayOf(1262, 1306, 584, 712),
            intArrayOf(738, 800, 764, 842), intArrayOf(462, 512, 742, 806), intArrayOf(716, 880, 896, 948), intArrayOf(984, 1096, 846, 902))
        fun free(x: Int, base: Int, w: Int, h: Int) = big.none { val a = cx(it[0]); val b = cx(it[1]); x < b && x + w > a && base > ry(it[2]) && base - h - 1 < ry(it[3]) }

        // behind the tower of the palace stand trees, so its roof is seen well
        fun behindPalace(x: Int, b: Int, w: Int) = b < ry(860) && b > ry(860) - Palace.fine.size - 2 && x <= cx(866) + 6 && x + w > cx(866) - 6
        for ((dc, b, th) in listOf(Triple(-10, 716, 8), Triple(-7, 738, 10), Triple(-4, 716, 9), Triple(-2, 700, 8), Triple(2, 706, 8), Triple(5, 722, 9), Triple(8, 736, 9), Triple(11, 716, 7), Triple(-6, 694, 7), Triple(5, 692, 6)))
            thing(ry(b)) { tree(ry(b), cx(866) + dc, th, if (dc == -4 || dc == 8) 1 else 0, .3 + .1 * (dc and 3), .03f) }

        val rnd = Random(21)
        var base = ry(612)
        while (base < shore - 5) {
            var c = -4 + rnd.nextInt(5)
            while (c < cols + 2) {
                val x = px(c); val y = py(base)
                val w = 5 + rnd.nextInt(5); val h = 3 + rnd.nextInt(3) + (if (w > 7) 1 else 0); val wall = walls[rnd.nextInt(walls.size)]; val gable = rnd.nextDouble() < .55
                val inside = y > townTop.at(x) + 8 && y > townTop.at(x + w / s) + 8
                val dens = when { x > 1640 -> .22; x in 1240.0..1640.0 && y > 850 -> .40; x in 760.0..1640.0 -> .80; x < 720 && y < 880 -> .62; else -> .72 }
                val go = rnd.nextDouble(); val id = pid++; val b = base + rnd.nextInt(2)
                if (inside && go < dens && free(c, b, w, h) && !(x > 1110 && b > shore - 9)) { val cc = c; if (!behindPalace(c, b, w)) thing(b) { house(cc, b, w, h, wall, gable, id) } }
                else if (inside && rnd.nextDouble() < .75 && !(x > 1110 && b > shore - 8)) { val cc = c + 2; val th = 4 + rnd.nextInt(4); val q = rnd.nextDouble(); if (free(cc - 1, b, 3, th)) thing(b) { tree(b, cc, th, if (q > .55) 1 else 0, q, .02f) } }
                c += w + rnd.nextInt(4)
            }
            base += 3
        }
        // street lamps up the slope
        for (k in 0 until 46) {
            val x = 20 + rnd.nextInt(1600); val y = townTop.at(x.toDouble()) + 20 + rnd.nextInt(330); val q = rnd.nextInt(4)
            if (y < 940) { val r = ry0(y); val c = cx(x); thing(r + 1) { hz = .02f; lamp(r, c, if (q == 0) amber else if (q == 1) pale else warm, .55 + .15 * q, 6) } }
        }

        // Badrutt's Palace. In the evening gold runs along the edges of the tower roof, white light stands on its foot, the right end is lit amber
        thing(ry(862)) {
            hz = .02f; val r0 = ry(860) - Palace.fine.size; val c0 = cx(866) - 4
            Palace.draw(Palace.fine, r0, c0, if (winter) snowC else null, 1.0, 0.0, { r, c, v -> put(r, c, v) }) { r, c, id -> window(r, c, 7001 * 40 + id) }
            if (lampsOn > .3) for ((r, c) in listOf(1 to 4, 2 to 3, 3 to 3, 4 to 2, 5 to 1, 6 to 0, 2 to 5, 3 to 5, 4 to 6, 5 to 7, 6 to 8)) lamp(r0 + r, c0 + c, WARM, .30, 3)
            lamp(r0 + 6, c0 + 4, cool, .75, 5); lamp(r0 + 16, c0 + 19, amber, 1.5, 9); lamp(r0 + 16, c0 + 4, pale, .8, 7)
            for (r in r0 + 11 until r0 + Palace.fine.size) if (free0(r, c0 + 22)) put(r, c0 + 22, Px.mul(g.col[r * cols + c0 + 22], .72))
        }
        // the white hotel beside it with the bright square
        thing(ry(822)) { house(cx(1058), ry(820), cx(1158) - cx(1058), 7, Px.hx("#E4D8C2"), true, 7002, .7); lamp(ry(776), cx(1152), WARM, 1.8, 9); lamp(ry(822), cx(1100), warm, 1.0, 7) }
        // the Kulm on the right, its long front lit from below
        thing(ry(742)) { val a = cx(1456); val b = cx(1602); house(a, ry(738), b - a, 7, Px.hx("#E8D2A4"), false, 7003, .75); hz = .02f; for (c in a + 1 until b step 4) if (lampsOn > .3) lamps += Lamp(ry(738) - 1.0, c.toDouble(), .55 * lampsOn, 1.0, .72, .38, 6); lamp(ry(742), cx(1548), amber, 1.1, 8) }
        // the leaning tower: it stands a little askew
        thing(ry(712)) {
            hz = .02f; val c0 = cx(1284); val b = ry(710); val tp = ry(622)
            for (r in tp until b) { val lean = ((b - r) / 5.0).toInt(); for (c in c0..c0 + 1) put(r, c + lean, Px.mul(Px.hx("#CFC4AE"), if (c > c0) .74 else 1.0)) }
            val l = ((b - tp) / 5.0).toInt(); put(tp + 1, c0 + l, Px.hx("#2A2622")); for (i in 1..3) put(tp - i, c0 + l + (if (i > 1) 0 else 0), Px.hx("#5A5650")); put(tp - 1, c0 + l + 1, Px.hx("#4A4640"))
            lamp(b - 1, c0 - 1, WARM, .8, 6)
        }
        thing(ry(842)) { house(cx(744), ry(840), 6, 7, Px.hx("#E2CFA2"), true, 7004, .8); lamp(ry(842), cx(794), warm, .9, 7) }
        thing(ry(806)) { house(cx(468), ry(804), 5, 6, Px.hx("#D8B878"), true, 7005, .8); lamp(ry(764), cx(490), amber, .7, 6) }
        thing(ry(902)) { house(cx(990), ry(900), cx(1090) - cx(990), 4, Px.hx("#8E8276"), false, 7006, .5) }
        // the bright entrance hall by the lake: the strongest light in the water
        thing(ry(948)) {
            hz = .02f; val a = cx(724); val b = cx(872); val r1 = ry(936)
            for (c in a..b) { put(r1 - 3, c, if (winter) snowC else Px.hx("#8A8A86")); for (r in r1 - 2..r1) put(r, c, if (c % 5 == 0) Px.hx("#8A8274") else Px.hx("#B8C0C0")) }
            for (c in a + 1 until b) if (c % 5 != 0) lamp(r1 - 1, c, if (c in a + 1..a + 8) cool else pale, if (c in a + 1..a + 8) 1.1 else .45, 6)
        }
        // a lit Christmas tree on the square
        if (g.tree) thing(shore - 6) {
            hz = 0f; val tc = cx(610); val b = shore - 6; val th = 10; val tr = Random(5)
            for (i in 0 until th) { val half = ((i + .8) * .42).toInt(); for (dc in -half..half) {
                val lit = lampsOn > .3 && tr.nextDouble() < .34; val r = b - th + 1 + i
                if (lit) { val v = intArrayOf(WARM, IVORY, RED, WARM)[tr.nextInt(4)]; put(r, tc + dc, v, LIGHT); lamps += Lamp(r.toDouble(), tc + dc.toDouble(), .22, 1.0, .75, .45, 3); g.treeLights += intArrayOf(r, tc + dc, v) }
                else put(r, tc + dc, Px.mul(Px.hx("#1F5A34"), if (dc > 0) .75 else 1.05)) } }
            lamp(b - th, tc, BRASS, .5, 4)
        }
    }
    // ---------- the railway: a stone block two train heights above the lake ----------
    private val wallL = cx(1128); private val rail = shore - WALL - 1
    private fun railway() {
        // tall trees and a few villas behind the tracks
        for (k in 0 until 40) {
            val c = cx(1330) + (k * 2.9 + hs(k, 1, 91) * 3).toInt(); if (c > cols + 2) break
            val b = rail - 1 - (hs(k, 2, 92) * 9).toInt(); val q = hs(k, 3, 93)
            if (c < cx(1470) && q < .45) continue
            thing(b) { tree(b, c, 7 + (hs(k, 4, 94) * 5).toInt(), if (q > .74) 1 else 0, q, .01f) }
        }
        // the station: a long cream house, a roof over the platform, lamps under it
        thing(rail) {
            val a = cx(1196); val b = cx(1404)
            house(a + 3, rail, b - a - 6, 6, Px.hx("#E4D6B4"), true, 7010, .72)
            hz = 0f
            for (c in a - 4..b + 5) put(rail - 4, c, if (winter) snowC else Px.hx("#6A6E72"))
            for (c in a - 3..b + 4 step 6) { for (r in rail - 3 until rail) put(r, c, Px.hx("#4A4A4E")); lamp(rail - 3, c + 2, pale, .55, 5) }
        }
        thing(shore + 1) {
            hz = 0f
            val stone = Px.hx("#A09A8E")
            for (c in wallL until cols) {
                put(rail, c, if (winter) Px.mul(snowC, .8) else Px.hx("#6A6258"))                    // the track
                if (c % 2 == 0) put(rail, c, Px.hx("#4A443E"))
                for (r in rail + 1 until shore) {
                    val k = r - rail - 1
                    val joint = (k % 2 == 1 && (c + (k / 2) * 2) % 5 == 0)
                    val pier = (c - wallL) % 13 in 0..1
                    val v = if (k == 0) (if (winter) snowC else Px.hx("#A8A296")) else Px.mul(stone, (.86 + .18 * hs(r, c, 95)) * (if (joint) .82 else 1.0) * (if (pier) 1.14 else 1.0) * (1 - .05 * k))
                    put(r, c, v)
                }
            }
            // the end of the block, and a slope of snow or grass leaning on it
            for (r in rail + 1 until shore) { put(r, wallL, Px.mul(stone, .6)); val w = (r - rail) * 2; for (c in wallL - w until wallL) put(r, c, Px.mul(if (winter) snowC else Px.hx("#808A60"), .80 + .12 * hs(r, c, 96))) }
            // masts of the overhead line
            for (c in wallL + 5 until cols step 14) { for (r in rail - 7 until rail) put(r, c, Px.hx("#55585C")); put(rail - 7, c + 1, Px.hx("#55585C")); put(rail - 7, c + 2, Px.hx("#55585C")) }
            for (c in wallL + 40 until cols step 28) lamp(rail - 5, c, warm, .95, 12)
        }
        g.road = shore - 1
        if (g.h !in 1.0..4.9) g.rail = intArrayOf(rail, wallL + 2)            // no trains in the small hours
    }

    /** The lake road with its lamps, the bank, a line of stones at the water. */
    private fun shoreline() {
        hz = 0f
        for (c in 0 until wallL - 12) {
            put(shore - 4, c, if (winter) Px.mul(snowC, .80) else Px.hx("#7A7A78")); put(shore - 3, c, if (winter) Px.mul(snowC, .72) else Px.hx("#6E6E70"))
            put(shore - 2, c, if (winter) Px.mul(snowC, .95) else Px.hx("#7A8A56")); put(shore - 1, c, if (hs(c, 7, 97) > .45) Px.hx("#5A564E") else if (winter) Px.mul(snowC, .85) else Px.hx("#7A7466"))
        }
        for (c in wallL - 12 until cols) put(shore - 1, c, if (hs(c, 7, 97) > .5) Px.hx("#5A564E") else Px.hx("#726C62"))
        var c = 5; var n = 0
        while (c < wallL - 10) { val r = shore - 6 - n % 2; for (q in r + 1 until shore - 3) put(q, c, Px.hx("#4A4A4C")); lamp(r, c, when (n % 4) { 0 -> pale; 1 -> warm; 2 -> WARM; else -> amber }, .85, 7); c += 7 + (hs(n, 1, 98) * 5).toInt(); n++ }
        g.lane = intArrayOf(shore - 4, wallL - 13)
    }

    // ---------- light ----------
    private fun light() {
        for (r in 0 until shore) {
            val sun = SUN_F * sunlit(((shore - r) / 90.0).coerceIn(0.0, 1.0)); val a = 1 - .3 * sun
            for (c in 0 until cols) { val i = r * cols + c
                er[i] = (amb[0] * a + sunCol[0] * sun).toFloat(); eg[i] = (amb[1] * a + sunCol[1] * sun).toFloat(); eb[i] = (amb[2] * a + sunCol[2] * sun).toFloat() }
        }
        fun add(l: Lamp) {
            for (r in max(0, (l.r - l.radius).toInt())..min(shore - 1, (l.r + l.radius).toInt())) for (c in max(0, (l.c - l.radius).toInt())..min(cols - 1, (l.c + l.radius).toInt())) {
                val d = hypot((r - l.r) * 1.2, c - l.c); if (d >= l.radius) continue
                val f = (l.s * (1 - d / l.radius) / (1 + d * d * .16)).toFloat(); val i = r * cols + c
                er[i] += f * l.red.toFloat(); eg[i] += f * l.gr.toFloat(); eb[i] += f * l.bl.toFloat()
            }
        }
        for (l in lamps) add(l)
        if (floodOn) {
            for (p in path) add(Lamp(p[0], p[1], .80, .96, 1.0, .72, 17))
            for (i in 0 until shore * cols) if (g.onRun[i]) { er[i] += .85f; eg[i] += .92f; eb[i] += .70f }
            for (k in 1 until path.size step 2) { val p = path[k]; val r = p[0].roundToInt(); val c = p[1].roundToInt() + 2; hz = 0f; g.put(r, c, Px.hx("#FFFFF0"), LIGHT); shine += doubleArrayOf(p[0], p[1], 1.0, cool.toDouble()) }
            for ((x, y) in listOf(570 to 435, 275 to 487, 1202 to 195)) { val r = ry(y); val c = cx(x); add(Lamp(r.toDouble(), c.toDouble(), 1.1, .96, 1.0, .85, 9)); g.put(r, c, Px.hx("#FFFFF4"), LIGHT); shine += doubleArrayOf(r.toDouble(), c.toDouble(), .9, cool.toDouble()) }
            for (k in 1..8) { val r = ry(195 - k * 4); val c = cx(1202) + k; if (r in 0 until shore) { val i = r * cols + c; er[i] += .5f - k * .05f; eg[i] += .55f - k * .05f; eb[i] += .4f - k * .04f } }
        }
        // put the light on things, then the air between
        val air = Px.mix(low, cloudCol(shore - 110.0, cols / 2.0), Scene.smooth(.4, 1.0, cover))
        val stratus = Scene.smooth(.62, .95, cover)
        for (r in 0 until shore) for (c in 0 until cols) {
            val i = r * cols + c; val k = g.kind[i]
            if (k == SKY) continue
            var v = g.col[i]
            if (k == LAND) v = Px.rgb(Px.r(v) * er[i].toDouble(), Px.g(v) * eg[i].toDouble(), Px.b(v) * eb[i].toDouble())
            v = Px.mix(v, air, haze[i].toDouble() * (if (k == LIGHT) .3 else if (g.onRun[i] && floodOn) .4 else 1.0))
            // low cloud lies over the upper slope on grey days
            if (stratus > 0 && k != LIGHT) {
                val e = (shore - r) / 90.0
                val a = stratus * Scene.smooth(.42, .95, e + .5 * (fbm((c + inp.cloudShift) / 28, r / 10.0, 77) - .5)) * .95
                if (a > 0) { v = Px.mix(v, cloudCol(r.toDouble(), c.toDouble()), a * (if (g.onRun[i] && floodOn) .45 else 1.0)); val gl = runGlow(r, c) * .5 * a; if (gl > 0) v = Px.mix(v, shineC, gl) }
            }
            g.col[i] = v
        }
        g.tint = doubleArrayOf(er0(0), er0(1), er0(2))
        if (floodOn) g.run = path.map { intArrayOf(it[0].roundToInt(), it[1].roundToInt()) }
    }
    /** The light at the lake, without lamps. */
    private fun er0(k: Int): Double { val sun = SUN_F * sunlit(0.0); return amb[k] * (1 - .3 * sun) + sunCol[k] * sun }

    // ---------- the lake ----------
    private fun water() {
        val n = rows - shore
        val frozen = g.lakeState == 2
        val deep = key(alt, arrayOf(12.0 to "#1C4650", 0.0 to "#22364A", -4.0 to "#171E2B", -8.0 to "#0D131F", -14.0 to "#060A12"))
        val e = doubleArrayOf(er0(0), er0(1), er0(2)); val thin = inp.iceCm in 0.01..6.0
        fun lit(v: Int, f: Double) = Px.rgb(Px.r(v) * e[0] * f, Px.g(v) * e[1] * f, Px.b(v) * e[2] * f)
        for (r in shore until rows) {
            val k = r - shore; val t = k / n.toDouble()
            val mirror = .78 - (.60 + .08 * lampsOn) * Scene.smooth(0.0, .80, t)
            for (c in 0 until cols) {
                // what the water shows: the land upside down, shaken by the ripples, further out the sky
                val dr = ((vn(c / 8.0, r / 1.35, 101) - .5) * (1.6 + k * .13)).roundToInt(); val dc = ((vn(c / 5.0 + 40, r / 1.1, 103) - .5) * (1 + k * .07)).roundToInt()
                val sr = (shore - 2 - k + dr).coerceIn(0, shore - 1); val sc = (c + dc).coerceIn(0, cols - 1)
                val src = Px.mix(Px.mix(g.col[sr * cols + sc], g.col[max(0, sr - 1) * cols + sc], .4), g.col[max(0, sr - 2) * cols + min(cols - 1, sc + 1)], .25)
                val wave = 1 + .16 * (vn(c / 13.0, r / 1.25, 107) - .5) + .10 * (vn(c / 4.0, r / 1.0, 109) - .5)
                val open = Px.mul(Px.mix(deep, src, mirror), wave)
                var ice = 0.0
                if (frozen) ice = 1.0
                else if (g.lakeState == 1) ice = max(Scene.smooth(.60, .66, fbm(c / 13.0, r / 4.5, 113) + .06 * (1 - t)), Scene.smooth(3.0, 1.0, k + 2.0 * vn(c / 6.0, 0.0, 115))) * .9
                var v = open
                if (ice > 0) {
                    val drift = .94 + .10 * fbm(c / 16.0 + r / 9.0, r / 3.4, 117)
                    var w = lit(snowC, drift * (.86 + .14 * t))
                    if (thin || g.lakeState == 1) { val bare = Scene.smooth(.52, .68, fbm(c / 24.0 + r / 11.0, r / 5.0, 119)); w = Px.mix(w, Px.mix(lit(Px.hx("#7E909C"), 1.0), open, .35), (if (white) .30 else .55) * bare) }
                    // the lamps of the village lie warm on the snow near the shore
                    val spill = lampsOn * .46 * exp(-k / 17.0) * (1 - .55 * Scene.smooth(wallL - 14.0, wallL + 22.0, c.toDouble())) * (.7 + .6 * vn(c / 9.0, 3.0, 121))
                    w = Px.mix(w, Px.hx("#C08A50"), spill)
                    v = Px.mix(open, w, ice)
                }
                g.put(r, c, v, WATER)
            }
        }
        // the cross country track over the snow: two fine lines from shore to shore, once the ice carries
        if (frozen && white && inp.iceCm > 12) for (c in 0 until cols) {
            val r = (shore + 13 + 9 * c / cols.toDouble() + 3.2 * sin(c / 31.0) + 1.2 * sin(c / 12.0 + 1)).roundToInt()
            for (q in intArrayOf(r, r + 2)) if (q < rows) g.col[q * cols + c] = Px.mul(g.col[q * cols + c], .87)
        }
        // lamps stand in the water as long columns, broken by the ripples: as deep below the shore as they are high above it
        val gain = if (frozen && white) .03 else if (frozen) .16 else if (g.lakeState == 1) .6 else 1.0
        val rnd = Random(8)
        for (l in shine) {
            val depth = shore - 1 - l[0]; val c0 = l[1].toInt(); val st = l[2]; val v = l[3].toInt()
            if (st < .5 && rnd.nextDouble() < .35) continue
            val a = max(1.0, depth * .72 - 5 - 5 * st); val b = depth * 1.25 + 7 + 11 * st
            val half = if (st > 1.0) 1 else 0
            for (r in shore + a.toInt() until min(rows, shore + b.toInt())) {
                val k = r - shore; val q = (k - a) / (b - a); val fade = Scene.smooth(0.0, .12, q) * (1 - q).pow(1.1)
                val sway = ((vn(r / 2.2, c0 * .7, 127) - .5) * (1 + k * .035)).roundToInt()
                for (dc in -half..half) {
                    val c = c0 + dc + sway; if (c !in 0 until cols) continue
                    val crest = vn(c / 1.6, r / .95, 131); if (crest < .26) continue
                    val i = r * cols + c; g.col[i] = Px.mix(g.col[i], v, (gain * min(1.0, .30 + .55 * st) * fade * (.45 + .75 * crest) * (if (dc == 0) 1.0 else .55)).coerceAtMost(.92))
                }
            }
            if (!frozen && (st >= .5 || rnd.nextDouble() < .25)) g.streaks += intArrayOf(c0, a.toInt(), b.toInt(), v)
        }
    }

    companion object {
        /** Height of a train in dots, and of the block it runs on: two trains. */
        const val TRAIN = 3; const val WALL = 2 * TRAIN
        private const val SUN_F = .60
    }
}
