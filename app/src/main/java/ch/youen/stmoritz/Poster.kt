package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/** The way the places in coarse dots are painted: a sky in bands, things in their own colours, then the light of the hour, then the water. */
abstract class Poster(protected val g: Grid) {
    protected val inp = g.inp; protected val cols = g.cols; protected val rows = g.rows; protected val shore = g.shore
    protected val haze = FloatArray(rows * cols); protected val tilt = FloatArray(rows * cols)      // air in front; the side a dot faces: -1 left, 1 right
    protected val er = FloatArray(rows * cols); protected val eg = FloatArray(rows * cols); protected val eb = FloatArray(rows * cols)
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
    protected val top = Px.mix(key(alt, 18.0 to "#2F8290", 6.0 to "#3A8490", 1.0 to "#4C6E88", -3.0 to "#3E4F7C", -7.0 to "#232F58", -12.0 to "#0D1630", -18.0 to "#070C1C"),
        key(alt, 12.0 to "#8FA09C", 0.0 to "#5E6C78", -6.0 to "#2E3850", -12.0 to "#141A28"), grey * .9)
    protected val low = Px.mix(key(alt, 18.0 to "#D6E6C6", 8.0 to "#EFE2B4", 2.0 to "#F8BC72", -1.0 to "#F08E54", -4.0 to "#C2607A", -7.0 to "#5C5488", -12.0 to "#1E2E50", -18.0 to "#13203A"),
        key(alt, 12.0 to "#CBD2C6", 0.0 to "#A08E88", -6.0 to "#46506A", -12.0 to "#1E2636"), grey * .85)
    protected val mid = Px.mix(key(alt, 18.0 to "#86BFB0", 8.0 to "#A9BE9E", 4.0 to "#D6B48A", 1.0 to "#E29A78", -1.5 to "#CE7478", -4.0 to "#8E5688", -7.0 to "#40457C", -12.0 to "#152244", -18.0 to "#0D162C"),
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
    protected fun e(r: Int) = ((shore - r) / 47.0).coerceIn(0.0, 1.0)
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
        g.put(r, c, v, k); val i = r * cols + c; haze[i] = hz; tilt[i] = t.toFloat()
    }
    protected fun lamp(r: Int, c: Int, v: Int, s: Double, radius: Double) {
        if (lampsOn <= .05) return
        put(r, c, Px.mix(hx("#6A665E"), v, lampsOn), 0.0, LIGHT)
        lamps += Lamp(r.toDouble(), c.toDouble(), s * lampsOn, v, radius); shine += doubleArrayOf(r.toDouble(), c.toDouble(), s * lampsOn, v.toDouble())
    }
    protected var pid = 3000
    protected fun window(r: Int, c: Int) {
        val id = pid++
        if (g.windowLit(id)) { val v = when (id % 4) { 0 -> amber; 1 -> pale; else -> warm }; put(r, c, v, 0.0, LIGHT); lamps += Lamp(r.toDouble(), c.toDouble(), .42 * lampsOn, v, 3.2); shine += doubleArrayOf(r.toDouble(), c.toDouble(), .6 * lampsOn, v.toDouble()) }
        else { put(r, c, hx("#38403E")); if (g.night) g.darkWindows += intArrayOf(r, c) }
    }
    /** A picture made of letters, standing on row base. Upper left dots of snow where the art says 'n'. */
    protected fun art(base: Int, c0: Int, lines: Array<String>, pal: Map<Char, Int>, under: Int = 0) {
        for ((i, line) in lines.withIndex()) for ((j, ch) in line.withIndex()) {
            val r = base - lines.size + 1 + i; val c = c0 + j
            when (ch) { '.' -> {}; 'o' -> window(r, c); 'n' -> { val eave = i + 1 < lines.size && lines[i + 1].getOrElse(j) { '.' } != 'n'; put(r, c, if (winter) Px.mul(snowC, if (eave) .78 else 1.0) else Px.mul(pal['n'] ?: under, if (eave) .84 else 1.0), -.3) }; else -> put(r, c, pal[ch] ?: continue, if (j >= line.length - 1) .8 else 0.0) }
        }
    }

    /** What stands in this place, from the back to the front. */
    protected abstract fun scene()
    protected open val rink = false
    /** Wet asphalt in place of water. */
    protected open val asphalt = false

    fun paint() {
        sky()
        scene()
        light()
        water()
        g.ownLight = true
    }

    // ---------- sky: bands like on a poster, clouds of three tones ----------
    protected val cloudA = DoubleArray(rows * cols)
    protected open fun sky() {
        val lit = key(alt, 12.0 to "#FBF6E6", 4.0 to "#FFE8C0", 0.0 to "#FFBE8C", -4.0 to "#C88A9A", -8.0 to "#4E5880", -12.0 to "#26324E", -18.0 to "#1C263C")
        val shade = key(alt, 12.0 to "#C6D2C6", 4.0 to "#D2BCA4", 0.0 to "#B07A86", -4.0 to "#6E6088", -8.0 to "#343E62", -12.0 to "#1A243C", -18.0 to "#141C30")
        val dull = if (storm && inp.place != Place.LEUCHTTURM) .55 else 1 - .16 * grey
        val th = .74 - .56 * cover - .34 * Scene.smooth(.84, 1.0, cover)
        val shift = inp.cloudShift * .66
        fun dens(r: Double, c: Int) = Noise.clouds((c + shift) / 15, (200 - (shore - r)) / 5.5, 71)
        for (r in 0 until shore) {
            val band = floor((r / 64.0).coerceIn(0.0, .999).pow(1.1) * 9) / 8
            val v = if (band < .5) Px.mix(top, mid, band * 2) else Px.mix(mid, low, band * 2 - 1)
            for (c in 0 until cols) {
                val i = r * cols + c; var w = v
                if (cover >= .04) {
                    val n = dens(r.toDouble(), c)
                    if (n > th) {
                        val rim = dens(r - 1.6, c) < th + .015                       // the upper edge of a cloud is bright
                        val deep = n > th + .13 && dens(r + 1.5, c) < n
                        w = Px.mul(if (rim) lit else if (deep) shade else Px.mix(lit, shade, .45), dull); cloudA[i] = 1.0
                    } else if (n > th - .025) { w = Px.mix(v, shade, .4); cloudA[i] = .5 }
                }
                g.col[i] = w
            }
        }
        g.cloudA = cloudA
    }

    // ---------- mountains ----------
    /** Down to which height the peaks are white, by the month; 0 is the valley, 1 the summit. */
    protected val snowLine = if (white) -.2 else max(doubleArrayOf(.42, .42, .46, .54, .64, .76, .86, .88, .82, .72, .56, .46)[month - 1] - (if (winter) .2 else 0.0), if (inp.place == Place.BERGSEE && abs(inp.lat) < 24) .84 else 0.0)

    protected fun peak(line: Outline, apexC: Double, apexR: Double, lean: Double, air: Float, k: Int, stop: Int, snowLine: Double = this.snowLine) {
        val rockL = hx("#8C8A80"); val rockD = hx("#6A6A66")
        val alp = if (month in 9..11) hx("#A08A4C") else if (month in 5..8) hx("#7E9A54") else hx("#8E8C62")
        hz = air
        for (c in 0 until cols) {
            val t0 = line.at(c); val top = (t0 + 1.1 * (hs(c, k, 5) - .5)).roundToInt()
            for (r in top until stop) {
                val d = r - apexR; val ridge = apexC + d * lean + 1.9 * sin(d * .55 + k)
                var t = if (c < ridge) -1.0 else 1.0
                // ribs run down from the ridge, each with a lit and a shaded side
                val rib = Noise.soft((c - (if (t < 0) -1 else 1) * d * .55) / 2.7, d / 8.0, k + 7)
                if (rib > .56) t *= -.35 else if (rib < .30) t *= 1.25
                val h = e(r); val rough = Noise.soft(c / 2.4, r / 1.9, k + 9)
                val snow = h + .20 * (rough - .5) + (if (rib < .4) .05 else -.03) > snowLine
                val bare = if (white) rough > .74 && h > .28 else rough > .80
                val stone = Px.mul(if (rib > .5) rockD else rockL, .92 + .16 * hs(r, c, k + 11))
                val green = h + .16 * (rough - .5) < .44
                val v = if (snow && !bare) snowC else if (green) Px.mul(if (winter && hs(r, c, 8) < .5) snowC else alp, .9 + .14 * rough) else stone
                put(r, c, v, t)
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
        for (i in 0 until h) {
            val r = base - h + 1 + i; val half = if (i == 0) 0 else if (i < h - 2) i % 2 else 1
            for (dc in -half..half) put(r, c + dc, if (white && (i == 0 && q > .3 || dc < 0 && i == h - 2 && q > .35)) Px.mul(snowC, .90) else v, if (dc == 0) -.2 else dc.toDouble())
        }
    }

    // ---------- light on things, then the air between ----------
    protected fun light() {
        for (r in 0 until rows) {
            val s = sunlit(e(r)); val lower = 1 - .25 * s * (sunCol[0] / .56)
            for (c in 0 until cols) {
                val i = r * cols + c; val f = s * (.86 + .36 * tilt[i] * side).coerceIn(.3, 1.25); val a = lower * (1 - .13 * tilt[i])
                er[i] = (amb[0] * a + sunCol[0] * f).toFloat(); eg[i] = (amb[1] * a + sunCol[1] * f).toFloat(); eb[i] = (amb[2] * a + sunCol[2] * f).toFloat()
            }
        }
        for (l in lamps) {
            val m = max(Px.r(l.v), 1).toDouble(); val n = ceil(l.radius).toInt()
            for (r in max(0, l.r.toInt() - n)..min(rows - 1, l.r.toInt() + n)) for (c in max(0, l.c.toInt() - n)..min(cols - 1, l.c.toInt() + n)) {
                val d = hypot((r - l.r) * 1.1, c - l.c); if (d >= l.radius) continue
                val f = (l.s * (1 - d / l.radius) / (1 + d * d * .22)).toFloat(); val i = r * cols + c
                er[i] += f; eg[i] += (f * Px.g(l.v) / m).toFloat(); eb[i] += (f * Px.b(l.v) / m).toFloat()
            }
        }
        val air = Px.mul(Px.mix(low, top, .22), if (storm && inp.place != Place.LEUCHTTURM) .66 else 1.0)
        for (r in 0 until rows) for (c in 0 until cols) {
            val i = r * cols + c; val k = g.kind[i]; if (k == SKY || k == OWN || r >= shore && k == WATER) continue
            var v = g.col[i]
            if (k == LAND) v = Px.rgb(Px.r(v) * er[i].toDouble(), Px.g(v) * eg[i].toDouble(), Px.b(v) * eb[i].toDouble())
            g.col[i] = Px.mix(v, air, haze[i].toDouble() * (if (k == LIGHT) .2 else 1.0))
        }
        val s = sunlit(0.0); g.tint = DoubleArray(3) { amb[it] * (1 - .25 * s) + sunCol[it] * s }
    }

    // ---------- the lake ----------
    protected fun water() {
        val n = rows - shore; val frozen = g.lakeState == 2; val t3 = g.tint!!
        val deep = Px.mix(key(alt, 12.0 to "#1E5C58", 2.0 to "#2A5460", -3.0 to "#263A56", -8.0 to "#121C34", -14.0 to "#080E1C"), key(alt, 12.0 to "#4A6460", 0.0 to "#34424C", -8.0 to "#121A28", -14.0 to "#0A101A"), grey * .7).let { if (asphalt) Px.mix(it, key(alt, 12.0 to "#5E6266", 0.0 to "#3E4248", -8.0 to "#1A1C22", -14.0 to "#0E1016"), .92) else it }
        fun lit(v: Int, f: Double) = Px.rgb(Px.r(v) * t3[0] * f, Px.g(v) * t3[1] * f, Px.b(v) * t3[2] * f)
        fun land(r: Int, c: Int) = g.kind[r * cols + c].let { it == LAND || it == LIGHT }
        val held = BooleanArray(rows * cols) { it >= shore * cols && (g.kind[it] == LAND || g.kind[it] == LIGHT || g.kind[it] == OWN) }          // the island and the jetty
        val foot = IntArray(cols) { c -> var f = -1; for (r in shore until rows) if (held[r * cols + c]) f = r; f }
        // for what moves: which dots in the water are land, and down to which row that land goes
        g.land = IntArray(rows * cols) { -1 }.also { l -> for (c in 0 until cols) { var f = -1; for (r in rows - 1 downTo shore) { if (!held[r * cols + c]) f = -1 else { if (f < 0) f = r; l[r * cols + c] = f } } } }
        for (r in shore until rows) {
            val k = r - shore; val t = k / n.toDouble(); val mirror = (if (asphalt) .5 else .70) - (if (asphalt) .30 else .46) * Scene.smooth(0.0, .85, t)
            for (c in 0 until cols) {
                val i = r * cols + c; if (held[i]) continue
                val dr = ((Noise.soft(c / 4.5, r / .9, 101) - .5) * (1.4 + k * .10)).roundToInt(); val dc = ((Noise.soft(c / 3.0 + 40, r / .9, 103) - .5) * (1 + k * .05)).roundToInt()
                val sc = (c + dc).coerceIn(0, cols - 1)
                var src = g.col[(shore - 2 - k + dr).coerceIn(0, shore - 1) * cols + sc]
                // the island shows upside down below its own foot
                if (foot[sc] >= 0) { val q = 2 * foot[sc] - r + 1 + dr.coerceIn(-1, 1); if (r > foot[sc] && q in shore until rows && held[q * cols + sc]) src = g.col[q * cols + sc] }
                val dash = Noise.soft(c / 5.0, r / .8, 107)
                src = Px.mul(src, .74 + .18 * Scene.smooth(4.0, 40.0, k.toDouble()))
                val open = Px.mul(Px.mix(deep, src, mirror), .90 + .20 * dash)
                var ice = 0.0
                if (frozen) ice = 1.0 else if (g.lakeState == 1) ice = if (Noise.clouds(c / 6.0, r / 2.4, 113) > .56 || k < 2) .85 else 0.0
                var v = open
                if (ice > 0) {
                    val drift = .84 + .22 * Noise.clouds(c / 8.0 + r / 5.0, r / 2.0, 117)
                    // snow on the ice, or bare grey ice where no snow lies
                    val w = if (white) lit(snowC, drift) else Px.mix(lit(hx("#B4CCD0"), drift), open, .30)
                    // a rink is swept free where the skaters are, footprints lead there from the jetty
                    val rink0 = ((c - cols * .42) / 17).pow(2) + ((k - 25) / 6.0).pow(2)
                    val ground = if (!white || !frozen || !rink) w else if (rink0 < 1) Px.mix(lit(hx("#A8C6D0"), .96 + .1 * dash), open, .22) else if (rink0 < 1.32) lit(snowC, 1.04) else if (k in 3..18 && c == 30 - k / 6 + k % 2) lit(snowC, .80) else w
                    v = Px.mix(open, Px.mix(ground, amber, lampsOn * .26 * exp(-k / 8.0) * (if (c < 38) 1.0 else .5)), ice)
                }
                g.put(r, c, v, WATER)
            }
        }
        // lamps stand in the water as broken columns
        val gain = if (frozen && white) .04 else if (frozen) .2 else if (g.lakeState == 1) .5 else 1.0
        for (l in shine) {
            val depth = shore - 1 - l[0]; val c0 = l[1].toInt(); val st = l[2]; val v = l[3].toInt()
            val a = max(1.0, depth * .75 - 1); val b = depth * 1.2 + 4 + 5 * st
            for (r in shore + a.toInt() until min(rows, shore + b.toInt())) {
                val q = (r - shore - a) / (b - a); val c = c0 + ((Noise.soft(r / 1.7, c0 * .7, 127) - .5) * (1 + (r - shore) * .05)).roundToInt()
                if (c !in 0 until cols || g.kind[r * cols + c] != WATER || hs(r, c0, 131) < .24) continue
                g.col[r * cols + c] = Px.mix(g.col[r * cols + c], v, gain * min(1.0, .3 + .6 * st) * (1 - q).pow(1.1) * .9)
            }
            if (!frozen && st > .3 && b > a + 1 && g.streaks.size < 70 && c0 in 0 until cols && g.kind[min(rows - 1, shore + ((a + b) / 2).toInt()) * cols + c0] == WATER) g.streaks += intArrayOf(c0, a.toInt(), b.toInt(), v)
        }
        g.laneTop = shore + 17; g.laneBottom = shore + 34
    }
}
