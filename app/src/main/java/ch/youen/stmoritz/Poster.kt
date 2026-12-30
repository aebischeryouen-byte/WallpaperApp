package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/** The way the places in coarse dots are painted: a sky in bands, things in their own colours, then the light of the hour, then the water. */
abstract class Poster(protected val g: Grid) {
    protected val inp = g.inp; protected val cols = g.cols; protected val rows = g.rows; protected val shore = g.shore
    /** The picture itself has dots of half the size: hi. The scenes think in the coarse grid, what is round, sloping or far away is painted finely. */
    protected val hi = Grid(inp, 2); protected val hr = hi.rows; protected val hc = hi.cols; protected val hsh = hi.shore
    protected val haze = FloatArray(hr * hc); protected val tilt = FloatArray(hr * hc)      // air in front; the side a dot faces: -1 left, 1 right
    protected val er = FloatArray(hr * hc); protected val eg = FloatArray(hr * hc); protected val eb = FloatArray(hr * hc)
    private val block = BooleanArray(hr * hc)            // painted as a coarse dot, its corners are rounded at the end
    protected val hill = BooleanArray(rows * cols)
    protected val winter = g.snowAmt > 0; protected val white = g.snowAmt >= 1.0
    /** South of the equator the year is turned round. */
    protected val month = if (inp.place == Place.BERGSEE && inp.lat < -10 || Place.south(inp.place)) (inp.month + 5) % 12 + 1 else inp.month
    protected val alt = g.alt
    protected val code = inp.wx?.code ?: 0
    protected val cover = if (code >= 51 && code !in 80..86 && inp.place != Place.LEUCHTTURM) max(g.cover, .97) else g.cover
    protected val storm = code >= 95
    protected val vis = inp.wx?.vis ?: 30000.0
    protected val lampsOn = 1 - Scene.smooth(-4.0, 1.5, alt)
    protected fun hs(x: Int, y: Int, k: Int) = Noise.hash(x, y, k)
    protected fun hx(s: String) = Px.hx(s)

    protected fun key(a: Double, vararg keys: Pair<Double, String>): Int {
        if (a >= keys[0].first) return hx(keys[0].second)
        for (i in 1 until keys.size) if (a >= keys[i].first) return Px.mix(hx(keys[i].second), hx(keys[i - 1].second), (a - keys[i].first) / (keys[i - 1].first - keys[i].first))
        return hx(keys.last().second)
    }

    // ---------- the light of the hour ----------
    protected val grey = Scene.smooth(.45, .98, cover)
    protected val top = Px.mix(key(alt, 18.0 to "#2F74A4", 6.0 to "#3C7C9E", 1.0 to "#4C6C8E", -3.0 to "#3E4F7C", -7.0 to "#232F58", -12.0 to "#0D1630", -18.0 to "#070C1C"),
        key(alt, 12.0 to "#8FA09C", 0.0 to "#5E6C78", -6.0 to "#2E3850", -12.0 to "#141A28"), grey * .9)
    protected val low = Px.mix(key(alt, 18.0 to "#DCE8DC", 8.0 to "#EFE4C0", 2.0 to "#F8BC72", -1.0 to "#F08E54", -4.0 to "#C2607A", -7.0 to "#5C5488", -12.0 to "#1E2E50", -18.0 to "#13203A"),
        key(alt, 12.0 to "#CBD2C6", 0.0 to "#A08E88", -6.0 to "#46506A", -12.0 to "#1E2636"), grey * .85)
    protected val mid = Px.mix(key(alt, 18.0 to "#86B9CC", 8.0 to "#A8C0B8", 4.0 to "#D6B48A", 1.0 to "#E29A78", -1.5 to "#CE7478", -4.0 to "#8E5688", -7.0 to "#40457C", -12.0 to "#152244", -18.0 to "#0D162C"),
        key(alt, 12.0 to "#AEBAB2", 0.0 to "#7E7C80", -6.0 to "#3A445E", -12.0 to "#192030"), grey * .85)
    protected fun rgbOf(v: Int, f: Double) = doubleArrayOf(Px.r(v) / 255.0 * f, Px.g(v) / 255.0 * f, Px.b(v) / 255.0 * f)
    protected val amb: DoubleArray = run {
        val a = rgbOf(key(alt, 12.0 to "#94A4B6", 2.0 to "#94929C", -2.0 to "#7C7494", -6.0 to "#565A84", -12.0 to "#343F60", -18.0 to "#2A3450"), 1.0)
        val b = rgbOf(key(alt, 12.0 to "#D4D8D2", 2.0 to "#A2A2A8", -4.0 to "#626C88", -8.0 to "#465170", -12.0 to "#323C54", -18.0 to "#2C3548"), 1.0)
        val moon = if (inp.moon.alt > 0) .20 * inp.moon.fraction * sin(Math.toRadians(inp.moon.alt)).pow(.6) * (1 - .8 * grey) * g.glow else 0.0
        val dim = if (inp.place == Place.LEUCHTTURM) .92 else if (storm) .62 else 1.0
        DoubleArray(3) { dim * (a[it] * (1 - grey) + b[it] * grey) + moon * doubleArrayOf(.8, .95, 1.1)[it] }
    }
    protected val sunCol = rgbOf(key(alt, 20.0 to "#FFF2D2", 8.0 to "#FFE0AC", 3.0 to "#FFB878", 0.0 to "#FF8A62", -3.0 to "#E8707A"), .56 * (1 - Scene.smooth(.4, .95, cover)))
    /** Height of a row: 0 at the lake, 1 at the highest peak. Late and early only the peaks are lit. */
    protected fun e(r: Int) = e(r.toDouble())
    protected fun e(r: Double) = ((shore - r) / 47.0).coerceIn(0.0, 1.0)
    protected fun sunlit(e: Double) = Scene.smooth(0.0, 1.0, (alt + 9 * e - 5) / 3.0)
    /** Where the sun stands: -1 left in the morning, 1 right in the evening. */
    protected val side = ((inp.sun.az - 180) / 70).coerceIn(-1.0, 1.0) * .85 - .2

    protected class Lamp(val r: Double, val c: Double, val s: Double, val v: Int, val radius: Double)
    protected val lamps = ArrayList<Lamp>()
    protected val shine = ArrayList<DoubleArray>()
    protected val warm = hx("#FFBE68"); protected val amber = hx("#FF9E40"); protected val pale = hx("#FFE6B0")

    // ---------- what a dot is made of ----------
    protected var hz = 0f
    protected val snowC = hx("#E8ECEC")
    protected fun put(r: Int, c: Int, v: Int, t: Double = 0.0, k: Byte = LAND) {
        if (r !in 0 until rows || c !in 0 until cols) return
        g.put(r, c, v, k)
        for (y in 0..1) for (x in 0..1) { val i = (2 * r + y) * hc + 2 * c + x; hi.col[i] = v; hi.kind[i] = k; haze[i] = hz; tilt[i] = t.toFloat(); block[i] = true }
    }
    /** A fine dot: row and column of the grid with half the size. */
    protected fun dot(r: Int, c: Int, v: Int, t: Double = 0.0, k: Byte = LAND) {
        if (r !in 0 until hr || c !in 0 until hc) return
        g.put(r / 2, c / 2, v, k); val i = r * hc + c; hi.col[i] = v; hi.kind[i] = k; haze[i] = hz; tilt[i] = t.toFloat(); block[i] = false
    }
    protected fun fh(x: Int, y: Int, k: Int) = Noise.hash(x, y, k)
    protected fun lamp(r: Int, c: Int, v: Int, s: Double, radius: Double) {
        if (lampsOn <= .05) return
        put(r, c, Px.mix(hx("#6A665E"), v, lampsOn), 0.0, LIGHT)
        lamps += Lamp(r.toDouble(), c.toDouble(), s * lampsOn, v, radius); shine += doubleArrayOf(r.toDouble(), c.toDouble(), s * lampsOn, v.toDouble())
    }
    protected var pid = 3000
    protected fun window(r: Int, c: Int, whole: Boolean = false) {
        val id = pid++; if (r !in 0 until rows || c !in 0 until cols) return
        // a pane is narrower than a coarse dot: beside it stands the wall
        val at = 2 * r * hc + 2 * c; val wall = hi.col[at]; val framed = !whole && hi.kind[at] == LAND; val wz = haze[at]; val wt = tilt[at]
        fun frame() { if (framed) for (y in 0..1) { val i = at + y * hc + 1; hi.col[i] = Px.mul(wall, if (y == 0) 1.03 else .96); hi.kind[i] = LAND; haze[i] = wz; tilt[i] = wt; block[i] = false; block[i - 1] = false } }
        if (g.windowLit(id)) { val v = when (id % 4) { 0 -> amber; 1 -> pale; else -> warm }; put(r, c, v, 0.0, LIGHT); lamps += Lamp(r.toDouble(), c.toDouble(), .42 * lampsOn, v, 3.2); shine += doubleArrayOf(r.toDouble(), c.toDouble(), .6 * lampsOn, v.toDouble()); frame() }
        else { put(r, c, if (id % 3 == 0) hx("#4A5A60") else hx("#38403E")); if (g.night) g.darkWindows += intArrayOf(r, c); frame() }
    }
    /** A picture made of letters, standing on row base. Upper left dots of snow where the art says 'n'. */
    protected fun art(base: Int, c0: Int, lines: Array<String>, pal: Map<Char, Int>, under: Int = 0) {
        for ((i, line) in lines.withIndex()) for ((j, ch) in line.withIndex()) {
            val r = base - lines.size + 1 + i; val c = c0 + j
            when (ch) { '.' -> {}; 'o' -> window(r, c, true); 'n' -> { val eave = i + 1 < lines.size && lines[i + 1].getOrElse(j) { '.' } != 'n'; put(r, c, if (winter) Px.mul(snowC, if (eave) .78 else 1.0) else Px.mul(pal['n'] ?: under, if (eave) .84 else 1.0), -.3) }; else -> put(r, c, pal[ch] ?: continue, if (j >= line.length - 1) .8 else 0.0) }
        }
    }

    /** What stands in this place, from the back to the front. */
    protected abstract fun scene()
    protected open val rink = false
    /** Wet asphalt in place of water. */
    protected open val asphalt = false

    /** The colour of the water itself by day, where one looks down into it. */
    protected open val waterTint = "#24606A"
    /** How restless the water is by itself, without wind: a river or the open sea. */
    protected open val chop = 0.0

    fun paint(): Grid {
        sky()
        val above = hi.col.copyOf()
        scene()
        round(above)
        light()
        water()
        g.ownLight = true; hi.ownLight = true; hi.cloudA = cloudA
        return hi
    }

    // ---------- sky: the colours run into each other, clouds are lit from above ----------
    protected val cloudA = DoubleArray(hr * hc)
    protected open fun sky() {
        val lit = key(alt, 12.0 to "#FDFBF6", 4.0 to "#FFE8C0", 0.0 to "#FFBE8C", -4.0 to "#C88A9A", -8.0 to "#4E5880", -12.0 to "#26324E", -18.0 to "#1C263C")
        val shade = key(alt, 12.0 to "#AEBCC8", 4.0 to "#BCA99C", 0.0 to "#9A6C80", -4.0 to "#625780", -8.0 to "#2E385A", -12.0 to "#172038", -18.0 to "#12192C")
        val dull = if (storm && inp.place != Place.LEUCHTTURM) .55 else 1 - .16 * grey
        val th = .74 - .56 * cover - .34 * Scene.smooth(.84, 1.0, cover)
        val shift = inp.cloudShift * .66
        // towards the horizon clouds lie flatter and closer
        fun dens(y: Double, x: Double) = Noise.clouds((x + shift) / 15, (200 - (shore - y)) / 5.5, 71) + .05 * (Noise.soft((x + shift) / 1.6, y / 1.1, 75) - .5)
        for (r in 0 until hsh) {
            val y = r / 2.0; val band = (y / 64.0).coerceIn(0.0, 1.0).pow(1.1)
            val v = if (band < .5) Px.mix(top, mid, band * 2) else Px.mix(mid, low, band * 2 - 1)
            for (c in 0 until hc) {
                val i = r * hc + c; var w = v; val x = c / 2.0
                if (cover >= .04) {
                    val n = dens(y, x); val a = Scene.smooth(th - .02, th + .045, n)
                    if (a > 0) {
                        // bright where the cloud thins out above, dark below and where it is thick
                        val up = dens(y - 1.8, x); val body = Scene.smooth(0.0, .22, n - th); val face = ((n - up) * 7).coerceIn(-1.0, 1.0)
                        val q = (.16 + .62 * body - .55 * face).coerceIn(0.0, 1.0)
                        w = Px.mix(v, Px.mul(Px.mix(lit, shade, q), dull), a * (.80 + .20 * body)); cloudA[i] = a
                    }
                }
                hi.col[i] = w; if (r % 2 == 0 && c % 2 == 0) g.col[r / 2 * cols + c / 2] = w
            }
        }
    }
    /** For skies of another world: one coarse dot of sky. */
    protected fun skyDot(r: Int, c: Int, v: Int) { g.col[r * cols + c] = v; for (y in 0..1) for (x in 0..1) hi.col[(2 * r + y) * hc + 2 * c + x] = v }

    /** Where two neighbours of a coarse dot agree and the dot does not, its corner between them is rounded off; plain faces get a little grain. */
    private fun round(above: IntArray) {
        val col = hi.col.copyOf(); val kind = hi.kind.copyOf(); val hz0 = haze.copyOf(); val t0 = tilt.copyOf()
        fun like(a: Int, b: Int): Boolean { val x = kind[a]; val y = kind[b]; if (x == SKY || y == SKY) return x == y; if (x == LIGHT || y == LIGHT) return x == y
            val p = col[a]; val q = col[b]; return abs(Px.r(p) - Px.r(q)) + abs(Px.g(p) - Px.g(q)) + abs(Px.b(p) - Px.b(q)) < 58 }
        for (r in 1 until rows - 1) for (c in 1 until cols - 1) {
            val o = 2 * r * hc + 2 * c; if (!block[o] || kind[o] == LIGHT) continue
            for (y in 0..1) for (x in 0..1) {
                val i = o + y * hc + x; if (!block[i]) continue
                val v = i + (if (y == 0) -hc else hc); val h = i + (if (x == 0) -1 else 1); val v2 = i + (if (y == 0) 2 * hc else -2 * hc); val h2 = i + (if (x == 0) 2 else -2)
                if (kind[v] != LIGHT && like(v, h) && !like(v, i) && !like(h, i) && !like(v, h2) && !like(h, v2)) { hi.kind[i] = kind[v]; hi.col[i] = if (kind[v] == SKY) above[i] else col[v]; haze[i] = hz0[v]; tilt[i] = t0[v] }
                else if (kind[i] == LAND) { val under = i - hc; val eave = under >= 0 && y == 0 && kind[under] == LAND && !like(under, i); hi.col[i] = Px.mul(col[i], (.965 + .07 * Noise.hash(2 * r + y, 2 * c + x, 91)) * (if (eave) .88 else 1.0)) }
            }
        }
    }

    // ---------- mountains ----------
    /** Down to which height the peaks are white, by the month; 0 is the valley, 1 the summit. */
    protected val snowLine = if (white) -.2 else max(doubleArrayOf(.42, .42, .46, .54, .64, .76, .86, .88, .82, .72, .56, .46)[month - 1] - (if (winter) .2 else 0.0), if (inp.place == Place.BERGSEE && abs(inp.lat) < 24) .84 else 0.0)

    protected fun peak(line: Outline, apexC: Double, apexR: Double, lean: Double, air: Float, k: Int, stop: Int, snowLine: Double = this.snowLine, grassTo: Double = .44) {
        val rockL = hx("#8C8A80"); val rockD = hx("#6A6A66")
        val alp = if (month in 9..11) hx("#A08A4C") else if (month in 5..8) hx("#7E9A54") else hx("#8E8C62")
        hz = air
        for (cc in 0 until hc) {
            val c = cc / 2.0; val t0 = line.at(c) + 1.3 * (Noise.soft(c * 1.1, 1.0, k + 5) - .5) + .9 * (Noise.hash(cc, k, 5) - .5)
            for (rr in max(0, (t0 * 2).roundToInt()) until stop * 2) {
                val r = rr / 2.0; val d = r - apexR; val ridge = apexC + d * lean + 1.9 * sin(d * .55 + k) + 1.2 * (Noise.soft(r / 1.4, 2.0, k + 6) - .5)
                var t = if (c < ridge) -1.0 else 1.0
                // ribs run down from the ridge, each with a lit and a shaded side, smaller gullies between them
                val run = c - (if (t < 0) -1 else 1) * d * .55
                val rib = .72 * Noise.soft(run / 2.7, d / 8.0, k + 7) + .28 * Noise.soft(run / .9, d / 3.2, k + 8)
                if (rib > .56) t *= -.35 else if (rib < .30) t *= 1.25
                val h = e(r); val rough = .7 * Noise.soft(c / 2.4, r / 1.9, k + 9) + .3 * Noise.soft(c / .8, r / .7, k + 10)
                val snow = h + .24 * (rough - .5) + (if (rib < .4) .05 else -.03) > snowLine
                val bare = if (white) rough > .70 && h > .28 else rough > .74
                val stone = Px.mul(Px.mix(rockL, rockD, Scene.smooth(.36, .62, rib)), .90 + .20 * Noise.hash(rr, cc, k + 11))
                val green = h + .20 * (rough - .5) < grassTo
                val v = if (snow && !bare) Px.mul(snowC, .95 + .07 * rough) else if (green) Px.mul(if (winter && Noise.hash(rr, cc, 8) < .5) snowC else alp, .84 + .26 * rough) else stone
                dot(rr, cc, v, t)
            }
        }
    }

    protected fun fir(base: Int, c: Int, h: Int, larch: Boolean, q: Double) {
        val v = Px.mul(when {
            larch && month == 10 -> if (q > .5) hx("#E0A238") else hx("#C98A2C")
            larch && (winter || month in 11..12 || month in 1..3) -> if (q > .5) hx("#7A6452") else hx("#665446")
            larch && month == 9 -> hx("#8E9A48")
            larch -> if (q > .5) hx("#7E9C4C") else hx("#6C8C46")
            winter -> if (q > .5) hx("#46524F") else hx("#3A4644")
            else -> if (q > .5) hx("#3F6A48") else hx("#325A3E")
        }, .9 + .22 * q)
        val n = h * 2; val mid = 2 * c + (if (q > .5) 1 else 0); val reach = min(3.6, .9 + h * .52)
        for (i in 0 until n) {
            val r = 2 * base + 2 - n + i; val step = i % 3; val half = (reach * (i + 1.0) / n * (.62 + .19 * step) + .2).toInt()
            if (i == n - 1) { dot(r, mid, hx("#4A3A2C")); continue }
            for (x in -half..half) { if (abs(x) == half && half > 1 && Noise.hash(r, mid + x, 9) < .28) continue
                val snowy = white && (step == 0 && Noise.hash(r, mid + x, 10) < .75 || i < 2)
                dot(r, mid + x, if (snowy) Px.mul(snowC, .92) else Px.mul(v, .80 + .34 * Noise.hash(r, mid + x, 11) - .06 * step), if (half == 0) -.2 else x / (half + .5)) }
        }
    }

    // ---------- light on things, then the air between ----------
    protected fun light() {
        for (r in 0 until hr) {
            val s = sunlit(e(r / 2.0)); val lower = 1 - .25 * s * (sunCol[0] / .56)
            for (c in 0 until hc) {
                val i = r * hc + c; val f = s * (.86 + .40 * tilt[i] * side).coerceIn(.3, 1.28); val a = lower * (1 - .14 * tilt[i])
                er[i] = (amb[0] * a + sunCol[0] * f).toFloat(); eg[i] = (amb[1] * a + sunCol[1] * f).toFloat(); eb[i] = (amb[2] * a + sunCol[2] * f).toFloat()
            }
        }
        for (l in lamps) {
            val m = max(Px.r(l.v), 1).toDouble(); val n = ceil(l.radius * 2).toInt(); val y = l.r * 2 + .5; val x = l.c * 2 + .5
            for (r in max(0, y.toInt() - n)..min(hr - 1, y.toInt() + n)) for (c in max(0, x.toInt() - n)..min(hc - 1, x.toInt() + n)) {
                val d = hypot((r - y) * 1.1, c - x) / 2; if (d >= l.radius) continue
                val f = (l.s * (1 - d / l.radius) / (1 + d * d * .22)).toFloat(); val i = r * hc + c
                er[i] += f; eg[i] += (f * Px.g(l.v) / m).toFloat(); eb[i] += (f * Px.b(l.v) / m).toFloat()
            }
        }
        val air = Px.mul(Px.mix(low, top, .22), if (storm && inp.place != Place.LEUCHTTURM) .66 else 1.0)
        for (i in 0 until hr * hc) {
            val k = hi.kind[i]; if (k == SKY || k == OWN || i >= hsh * hc && k == WATER) continue
            var v = hi.col[i]
            if (k == LAND) v = Px.rgb(Px.r(v) * er[i].toDouble(), Px.g(v) * eg[i].toDouble(), Px.b(v) * eb[i].toDouble())
            // valleys hold more air than summits
            val low0 = 1 + .22 * (1 - e(i / hc / 2.0)) - .11
            hi.col[i] = Px.mix(v, air, (haze[i] * low0).coerceIn(0.0, .95) * (if (k == LIGHT) .2 else 1.0))
        }
        val s = sunlit(0.0); g.tint = DoubleArray(3) { amb[it] * (1 - .25 * s) + sunCol[it] * s }
    }

    // ---------- the lake ----------
    protected fun water() {
        val frozen = g.lakeState == 2; val t3 = g.tint!!; val wind = inp.wx?.wind ?: 6.0
        fun lit(v: Int, f: Double) = Px.rgb(Px.r(v) * t3[0] * f, Px.g(v) * t3[1] * f, Px.b(v) * t3[2] * f)
        val rough = (Scene.smooth(5.0, 38.0, wind) + chop).coerceAtMost(1.0)                           // wind breaks the mirror
        val deep = if (asphalt) key(alt, 12.0 to "#5E6266", 0.0 to "#3E4248", -8.0 to "#1A1C22", -14.0 to "#0E1016")
            else Px.mix(Px.mix(key(alt, 12.0 to "#1E5C58", 2.0 to "#2A5460", -3.0 to "#263A56", -8.0 to "#121C34", -14.0 to "#080E1C"), key(alt, 12.0 to "#4A6460", 0.0 to "#34424C", -8.0 to "#121A28", -14.0 to "#0A101A"), grey * .7), lit(hx(waterTint), .92), .80)
        val glint = Px.mix(mid, low, .35); val overhead = Px.mul(Px.mix(top, mid, .4), .92)
        fun solid(i: Int) = hi.kind[i].let { it == LAND || it == LIGHT || it == OWN }
        // for what moves: which dots in the water are land, and down to which row that land goes
        g.land = IntArray(rows * cols) { -1 }.also { l -> for (c in 0 until cols) { var f = -1; for (r in rows - 1 downTo shore) { val i = r * cols + c; if (g.kind[i] != LAND && g.kind[i] != LIGHT && g.kind[i] != OWN) f = -1 else { if (f < 0) f = r; l[i] = f } } } }
        val held = BooleanArray(hr * hc) { it >= hsh * hc && solid(it) }
        val foot = IntArray(hc) { -1 }; val head = IntArray(hc) { -1 }        // the last land above the row in each column: where it ends and begins
        val total = (hr - hsh).toDouble()
        for (r in hsh until hr) {
            val k = (r - hsh) / 2.0; val t = (r - hsh) / total
            // flat waves: long and low far away, larger towards the viewer
            val tall = (.35 + k * .055) * (.55 + 2.2 * rough); val wide = (.25 + k * .035) * (.6 + 1.6 * rough); val shine0 = (.92 - .40 * Scene.smooth(0.0, 1.0, t)) * (1 - .34 * rough) * (if (asphalt) .56 else 1.0)
            for (c in 0 until hc) if (held[r * hc + c]) { if (foot[c] != r - 1) head[c] = r; foot[c] = r }
            for (c in 0 until hc) {
                val i = r * hc + c; if (held[i]) continue
                val x = c / 2.0
                val wave = (Noise.soft(x / 7.0, r / 2.3, 101) - .5) * 1.5 + (Noise.soft(x / 2.2, r / 1.05, 102) - .5)
                val dr = (wave * tall * 2).roundToInt(); val dc = ((Noise.soft(x / 3.0 + 40, r / 1.4, 103) - .5) * wide * 4).roundToInt()
                val sc = (c + dc).coerceIn(0, hc - 1); val f = foot[sc]
                var src = hi.col[(hsh - 1 - (r - hsh) + dr).coerceIn(0, hsh - 1) * hc + sc]
                // what stands in the water shows upside down below its own foot, also the part of it that rises over the shore
                if (f >= 0) { val q = (2 * f - r + 1 + dr.coerceIn(-3, 3)).coerceAtMost(f); if (q >= head[sc]) src = hi.col[q * hc + sc] else if (head[sc] == hsh && q in 0 until hsh && solid(q * hc + sc) && haze[q * hc + sc] < .12f) src = hi.col[q * hc + sc] }
                src = Px.mul(src, .84 + .06 * Scene.smooth(2.0, 40.0, k))
                val dash = Noise.soft(x / 5.0, r / 1.3, 107); val lane = Scene.smooth(.52, .74, Noise.soft(x / 16.0 + 3, r / 5.0, 109)) * (.10 + .55 * rough)
                var open = Px.mix(deep, Px.mix(src, overhead, if (asphalt) 0.0 else lane), shine0)
                open = Px.mul(open, .93 + .13 * dash)
                val crest = Noise.soft(x / 3.4, r / 1.0, 111); if (crest > .86 - .10 * rough && k > 1.5) open = Px.mix(open, glint, (.10 + .22 * rough) * (if (asphalt) .4 else 1.0))
                // the dark line where land and water meet
                val edge = if (r == hsh && solid(i - hc) || f == r - 1) .70 else if (r == hsh + 1 || f == r - 2) .88 else 1.0
                open = Px.mul(open, edge)
                var ice = 0.0
                if (frozen) ice = 1.0 else if (g.lakeState == 1) ice = if (Noise.clouds(x / 6.0, r / 4.8, 113) > .56 || k < 2) .85 else 0.0
                var v = open
                if (ice > 0) {
                    val drift = .84 + .22 * Noise.clouds(x / 8.0 + r / 10.0, r / 4.0, 117) + .03 * Noise.hash(r, c, 118)
                    // snow on the ice, or bare grey ice where no snow lies: it mirrors a little
                    val w = if (white) lit(snowC, drift) else Px.mix(lit(hx("#B4CCD0"), drift), open, .38)
                    // a rink is swept free where the skaters are, footprints lead there from the jetty
                    val rink0 = ((x - cols * .42) / 17).pow(2) + ((k - 25) / 6.0).pow(2)
                    val ground = if (!white || !frozen || !rink) w else if (rink0 < 1) Px.mix(lit(hx("#A8C6D0"), .96 + .1 * dash), open, .34) else if (rink0 < 1.32) lit(snowC, 1.04) else if (k in 3.0..18.0 && (c / 2) == 30 - (k / 6).toInt() + k.toInt() % 2) lit(snowC, .80) else w
                    v = Px.mix(open, Px.mix(ground, amber, lampsOn * .26 * exp(-k / 8.0) * (if (x < 38) 1.0 else .5)), ice)
                }
                hi.put(r, c, v, WATER)
            }
        }
        // lamps stand in the water as broken columns
        val gain = if (frozen && white) .04 else if (frozen) .2 else if (g.lakeState == 1) .5 else 1.0
        for (l in shine) {
            val depth = shore - 1 - l[0]; val c0 = l[1].toInt(); val st = l[2]; val v = l[3].toInt()
            val a = max(1.0, depth * .75 - 1); val b = depth * 1.2 + 4 + 5 * st
            for (r in hsh + (a * 2).toInt() until min(hr, hsh + (b * 2).toInt())) for (w in 0..1) {
                val k = (r - hsh) / 2.0; val q = (k - a) / (b - a); val c = 2 * c0 + w + ((Noise.soft(r / 3.0, c0 * .7, 127) - .5) * (1.4 + k * .11) * (1 + rough)).roundToInt()
                if (c !in 0 until hc || hi.kind[r * hc + c] != WATER || Noise.hash(r, c0 * 2 + w, 131) < .26) continue
                hi.col[r * hc + c] = Px.mix(hi.col[r * hc + c], v, gain * min(1.0, .3 + .6 * st) * (1 - q).coerceIn(0.0, 1.0).pow(1.1) * .86)
            }
            if (!frozen && st > .3 && b > a + 1 && g.streaks.size < 70 && c0 in 0 until cols && g.land!![min(rows - 1, shore + ((a + b) / 2).toInt()) * cols + c0] < 0) g.streaks += intArrayOf(c0, a.toInt(), b.toInt(), v)
        }
        g.laneTop = shore + 17; g.laneBottom = shore + 34
    }
}
