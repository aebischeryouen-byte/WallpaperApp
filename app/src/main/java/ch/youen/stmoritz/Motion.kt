package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/** What the moving parts draw with. The wallpaper draws on a Canvas; the test records the calls. */
interface Pen {
    fun dot(x: Float, y: Float, r: Float, color: Int, alpha: Int = 255)
    fun ring(x: Float, y: Float, r: Float, width: Float, color: Int, alpha: Int = 255)
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, alpha: Int = 255)
    fun wash(color: Int, alpha: Int)
}

/**
 * Everything that moves over the finished picture. Things that move are little pixel sprites on the same
 * grid of dots as the scene, so they look like part of it. Plain Kotlin, so a JVM test can draw the same frames.
 * p: dot pitch in px, bw: scene width in px, h: height in px.
 */
class Motion {
    private val flakes = ArrayList<FloatArray>()
    private var flakeKind = -1
    private var lastFrame = 0L
    private var flashUntil = 0L
    private val smoke = ArrayList<FloatArray>()      // x, y, age
    private val bursts = ArrayList<FloatArray>()     // col, row, start, hue, seed
    private var lastSpawn = -1L
    private val places = PlacesMotion(this)
    private val taps = ArrayList<FloatArray>()       // x, y, time, kind (0 water, 1 sky, 2 land)
    var forceFlashAt = -1L                           // for tests: a flash at this time
    var forceRareAt = -1L                            // for tests: rare guests show, this many ms in

    internal lateinit var g: Pen
    internal var pp = 1f; internal var rd = 1f; private var dimF = 1.0; private var dayness = 1.0
    private var gridCols = Scene.COLS; private var u = 1.0; private var tint: DoubleArray? = null       // u: how much finer the dots are than in the pixel places

    /** A colour in the light of the hour. */
    internal fun shaded(v: Int): Int { val t = tint ?: return Px.mul(v, dimF); return Px.rgb(Px.r(v) * t[0], Px.g(v) * t[1], Px.b(v) * t[2]) }

    internal fun c(s: String) = Px.hx(s)
    internal fun cx(col: Number) = col.toFloat() * pp + pp / 2
    internal fun tone(v: Int) = (0.55f + 0.75f * sqrt(Px.lum(v).toFloat())).coerceIn(0.55f, 1.12f)

    private var land: IntArray? = null
    /** The row a boat floats on while it is drawn: land that reaches further down stands in front of it. */
    internal var floats = -1
    private fun behind(col: Int, row: Int): Boolean { if (floats < 0) return false; val i = row * gridCols + col; val l = land ?: return false; return col in 0 until gridCols && i in l.indices && l[i] > floats }
    internal fun isLand(col: Int, row: Int): Boolean { val l = land ?: return false; val i = row * gridCols + col; return col in 0 until gridCols && i in l.indices && l[i] >= 0 }

    /** One dot of the grid: clears the cell, then draws the color the way the scene does (halftone size). */
    internal fun cell(col: Int, row: Int, v: Int, alpha: Int = 255, light: Boolean = false) {
        if (behind(col, row)) return
        if (fine) { for (y in 0..1) for (x in 0..1) small(2 * col + x, 2 * row + y, v, alpha); return }
        val x = cx(col); val y = cx(row)
        if (alpha >= 200) { if (tint == null) g.dot(x, y, rd * 1.28f, 0xFF000000.toInt()) else g.dot(x, y, rd * 1.42f, Px.mul(v, .74)) }      // covers what is behind
        g.dot(x, y, if (light) rd * 1.22f else rd * tone(v), v, alpha)
    }

    private var fine = false
    /** A dot of the fine picture: row and column count half cells. It fills its place, so nothing behind it shows. */
    internal fun small(col: Int, row: Int, v: Int, alpha: Int) = g.dot((col + .5f) * pp / 2, (row + .5f) * pp / 2, pp * .30f, v, alpha)

    /** A soft light around a cell, laid over the dots of the grid so the picture stays made of dots. */
    internal fun glow(col: Int, row: Int, radius: Double, color: Int, alpha: Int) {
        val n = ceil(radius).toInt()
        for (dr in -n..n) for (dc in -n..n) {
            val q = hypot(dr.toDouble(), dc.toDouble()) / radius; if (q >= 1 || col + dc !in 0 until gridCols) continue
            g.dot(cx(col + dc), cx(row + dr), rd * 1.12f, color, (alpha * (1 - q)).toInt())
        }
    }

    /** Draws a sprite: rows of characters, '.' is empty; pal gives each character's color; upper case in lights is lit. */
    internal fun sprite(col: Int, row: Int, art: Array<String>, pal: Map<Char, Int>, flip: Boolean = false, alpha: Int = 255, lights: String = "", shade: Boolean = true, clip: IntRange = -50..500) {
        val w = art.maxOf { it.length }
        if (fine) {
            // every dot of the art becomes four; where two neighbours agree, the corner between them is rounded
            fun at(i: Int, j: Int): Char { val ch = art.getOrNull(i)?.getOrNull(j) ?: '.'; return if (ch in pal) ch else '.' }
            for (i in art.indices) for (j in 0 until w) {
                val p = at(i, j); val up = at(i - 1, j); val dn = at(i + 1, j); val lf = at(i, j - 1); val rt = at(i, j + 1); val x0 = col + if (flip) w - 1 - j else j
                if (x0 !in clip || p == '.' && up == '.' && dn == '.' && lf == '.' && rt == '.' || behind(x0, row + i)) continue
                for (y in 0..1) for (x in 0..1) {
                    val v = if (y == 0) up else dn; val h = if (x == 0) lf else rt; val v2 = if (y == 0) dn else up; val h2 = if (x == 0) rt else lf
                    val ch = if (v == h && v != p && v != h2 && h != v2 && (p == '.' || v == '.' || p !in lights)) v else p; val base = pal[ch] ?: continue
                    small(2 * x0 + if (flip) 1 - x else x, 2 * (row + i) + y, if (ch in lights || !shade) base else shaded(Px.mul(base, if (y == 0) 1.04 else .95)), alpha)
                }
            }
            return
        }
        for ((i, line) in art.withIndex()) for ((j, ch) in line.withIndex()) {
            val base = pal[ch] ?: continue
            if (col + (if (flip) w - 1 - j else j) !in clip) continue
            val lit = ch in lights
            val v = if (lit || !shade) base else shaded(base)
            cell(col + if (flip) w - 1 - j else j, row + i, v, alpha, lit)
        }
    }

    /** A tap on the wallpaper: on water a ripple, in the sky a falling star, a fast double tap a firework. */
    fun tap(x: Float, y: Float, now: Long, shoreY: Float) {
        val kind = if (y > shoreY) 0f else 1f
        val nowM = (now % 10_000_000L).toFloat()
        val recent = taps.count { it[3] >= 1f && nowM - it[2] in 0f..600f }
        taps += floatArrayOf(x, y, (now % 10_000_000L).toFloat(), if (recent >= 1 && kind == 1f) 3f else kind)
        while (taps.size > 12) taps.removeAt(0)
    }

    fun draw(pen: Pen, d: SceneDyn, now: Long, live: Boolean, p: Float, bw: Int, h: Int) {
        g = pen; pp = p; rd = p * 0.4f; dayness = d.dayness; dimF = 0.55 + 0.37 * d.dayness
        gridCols = d.cols; u = d.cols / Scene.COLS.toDouble(); tint = d.tint; land = d.land; floats = -1; fine = d.fine
        val dt = if (lastFrame == 0L) 0f else ((now - lastFrame).coerceIn(0, 200)) / 1000f
        lastFrame = now
        val cols = d.cols
        val shoreY = d.shoreRow * pp
        val e = d.events
        val t = if (live) now else 0L

        // antenna lights blink
        if (d.night && live && (now / 900) % 2 == 1L) for (a in d.antenna) cell(a[1], a[0], Px.rgb(70.0, 22.0, 20.0))
        // windows light up one by one: now and then a dark window glows up, stays a while, goes out
        if (live && d.dayness < 0.6 && d.darkWindows.isNotEmpty()) {
            val step = 2_500L; val life = 40_000L
            for (sl in (now - life) / step + 1..now / step) {
                val wv = d.darkWindows[Random(sl * 7919 + 3).nextInt(d.darkWindows.size)]
                val age = now - sl * step
                val k = when { age < 900 -> age / 900.0; age > life - 900 -> (life - age) / 900.0; else -> 1.0 }.coerceIn(0.0, 1.0)
                cell(wv[1], wv[0], Px.mix(c("#3A3328"), c("#FFD27A"), k), light = k > .5)
                glow(wv[1], wv[0], 2.6, c("#FFD27A"), (k * 60).toInt()); cell(wv[1], wv[0], Px.mix(c("#3A3328"), c("#FFD27A"), k), light = k > .5)
            }
        }
        // tree lights twinkle, one goes dark now and then
        if (live) for ((n, l) in d.treeLights.withIndex()) {
            val k = 0.55 + 0.45 * sin(now / 450.0 + n * 1.7)
            cell(l[1], l[0], if ((now / 1500 + n) % 23 == 0L) c("#14301F") else Px.mix(c("#14301F"), l[2], k), light = true)
        }
        // lanterns and fishing lights flicker
        if (live) for ((n, l) in d.flicker.withIndex()) {
            val k = 0.7 + 0.3 * sin(now / (180.0 + n * 37) + n * 2.3) * sin(now / 530.0 + n)
            cell(l[1], l[0], Px.mix(Px.mul(l[2], .35), l[2], k), light = true)
        }

        // the sun or the moon glitters on open water
        if (live && d.lakeState == 0) (d.sunCell ?: d.moonCell)?.let { s ->
            val day = d.sunCell != null; val slot = now / 260
            for (j in 0 until 30) for (q in 0..1) {
                val r = Random((slot - q) * 7919 + j * 104_729L); r.nextInt()
                val dr = (if (d.place == Place.NYHAVN) 9 else 3) + r.nextInt(if (u < 1) 40 else 52); val hw = 2 + dr / 5; val col = (s[0] + (r.nextDouble() + r.nextDouble() - 1) * hw).roundToInt()
                if (col in 0 until cols && !isLand(col, d.shoreRow + dr)) g.dot(cx(col), cx(d.shoreRow + dr), rd * (if (fine) .62f else 1f) * (if (q == 0) 1.05f else .7f), c(if (day) "#FFF2C8" else "#DCE4EC"), ((if (day) 210 else 130) * (1 - dr / 70.0) * (if (q == 0) 1.0 else .5)).toInt())
            }
        }
        when (d.place) {
            Place.NYHAVN -> nyhavn(d, now, t, live, bw)
            Place.RIVIERA -> riviera(d, now, t, live, bw)
            Place.FRIBOURG -> fribourg(d, now, t, live)
            Place.ST_MORITZ_LAKE -> { lakeView(d, now, live); onTheLake(d, now, t) }
            Place.BERGSEE -> bergsee(d, now, live)
            Place.STARTPLATZ -> pad(d, now, live)
            in Place.PREIKESTOLEN..Place.LOFOTEN -> norway(d, now, live)
            in Place.STARTPLATZ..99 -> places.draw(d, now, live)
            else -> stMoritz(d, now, t, live, bw, dt)
        }

        // shooting stars on clear nights
        if (live && d.dayness < 0.2 && d.cover < 0.6 && !e.contains("inside")) {
            val slotLen = 15_000L; val slot = now / slotLen; val rnd = Random(slot * 31 + 7)
            if (rnd.nextDouble() < 0.45) {
                val start = (rnd.nextDouble() * (slotLen - 1200)).toLong()
                star((0.15 + rnd.nextDouble() * 0.7) * bw, (0.04 + rnd.nextDouble() * 0.22) * h, now % slotLen - start, rnd.nextBoolean(), rnd.nextDouble())
            }
        }
        // chimney smoke on cold days, drifting with the wind
        if (live && d.temp < 4 && d.chimneys.isNotEmpty()) {
            if (smoke.size < d.chimneys.size * 5 && Random(now / 600).nextDouble() < .5) {
                val ch = d.chimneys[Random(now / 600 + 1).nextInt(d.chimneys.size)]
                smoke += floatArrayOf(cx(ch[1]), cx(ch[0]), 0f)
            }
            val it = smoke.iterator()
            while (it.hasNext()) {
                val s = it.next(); s[2] += dt; s[1] -= pp * .6f * dt; s[0] += (d.windX * .03).toFloat() * pp * dt + sin(s[2] * 2) * pp * .1f * dt
                if (s[2] > 6f) { it.remove(); continue }
                g.dot(s[0], s[1], rd * (0.7f + s[2] * .12f), if (d.night) Px.rgb(120.0, 126.0, 132.0) else Px.rgb(205.0, 210.0, 214.0), (110 * (1 - s[2] / 6f)).toInt())
            }
        }
        // aurora on a strong solar storm night: rays that stand on a bright green hem and fade to violet above
        if (e.contains("aurora") && d.dayness < 0.2 && d.cover < .85) {
            val st = if (u > 1.5) 2 else 1; val wide = if (st == 2) 1.7f else 1f         // fewer, larger dots on the fine grid
            for (col in 0 until cols step st) {
                val hem = ((40 + sin(col / u / 9.0 + t / 5200.0) * 5 + sin(col / u / 3.7 - t / 3100.0) * 1.6) * u).roundToInt()
                val ray = .5 + .3 * sin(col / u / 2.3 + t / 900.0) + .2 * sin(col / u / 5.1 - t / 1400.0)
                val len = ((12 + 12 * ray) * u).roundToInt()
                for (k in 0 until len step st) {
                    val q = k / len.toDouble(); val a = (1 - q).pow(1.4) * (.35 + .65 * ray)
                    g.dot(cx(col), cx(hem - k), rd * 1.05f * wide, Px.mix(c("#5CF0A0"), c("#9A5AD8"), q * 1.3), (a.coerceIn(0.0, 1.0) * 215).toInt())
                }
                g.dot(cx(col), cx(hem + 1), rd * .9f, c("#5CF0A0"), (70 * ray).toInt().coerceAtLeast(0))
            }
        }
        // mist drifting along the hills
        if (e.contains("mist") && d.place != Place.ST_MORITZ_LAKE) for (i in 0 until 7) {
            val speed = 60_000.0 + i * 9000; val f = ((t + i * 23_000L) % speed.toLong()) / speed
            val x0 = (f * (bw + 30 * pp) - 15 * pp).toFloat(); val y = shoreY - (34 + i * 3) * pp
            for (k in 0 until 16) g.dot(x0 + k * pp, y + (k % 3) * pp * .3f, rd * 1.2f, if (d.night) Px.rgb(70.0, 82.0, 94.0) else Px.rgb(190.0, 198.0, 200.0), (60 * sin(PI * k / 16)).toInt())
        }
        // rain rings on open water
        if (live && d.precip == 2 && d.lakeState == 0) {
            val rr = Random(now / 250)
            for (i in 0 until 6) { val x = rr.nextFloat() * bw; val y = 4 + rr.nextInt((30 * u).toInt()); if (!isLand((x / pp).toInt(), d.shoreRow + y)) g.ring(x, shoreY + y * pp, rd * (1 + rr.nextFloat() * 1.5f), rd * .3f, Px.rgb(160.0, 200.0, 220.0), 110) }
        }
        eggs(d, now, t, live, bw, h)
        tapped(d, now, bw)
        if (live && (e.contains("fireworks") || bursts.isNotEmpty())) fireworks(d, now, bw, e.contains("fireworks"))

        // snow or rain
        if (d.precip != 0) {
            val n = (25 + d.precipAmount * 70).toInt().coerceAtMost(180)
            if (flakeKind != d.precip || flakes.size != n) {
                val r = Random(9); flakes.clear(); flakeKind = d.precip
                repeat(n) { flakes += floatArrayOf(r.nextFloat() * bw, r.nextFloat() * h * .85f, r.nextFloat()) }
            }
            val snow = d.precip == 1; val big = sqrt(u).toFloat(); val pp = pp * u.toFloat()          // the same speed and length on every grid
            for (fl in flakes) {
                if (live) {
                    fl[1] += (if (snow) pp * (1.6f + fl[2]) else pp * 14f) * dt
                    fl[0] += ((d.windX * (if (snow) 0.08 else 0.25)).toFloat() * pp + if (snow) sin(now / 700.0 + fl[2] * 10).toFloat() * pp * .4f else 0f) * dt
                    if (fl[1] > h * .9f) { fl[1] = -pp; fl[0] = (fl[0] * 7919 % bw + bw) % bw }
                    if (fl[0] < 0) fl[0] += bw; if (fl[0] > bw) fl[0] -= bw
                }
                if (snow) g.dot(fl[0], fl[1], rd * big * (0.5f + fl[2] * 0.45f), Px.rgb(228.0, 236.0, 232.0))
                else g.line(fl[0], fl[1], fl[0] - (d.windX * 0.05).toFloat() * pp, fl[1] + pp * 2.2f, rd * .45f, Px.rgb(92.0, 225.0, 255.0), 170)
            }
        }
        // lightning: the sky flashes and a jagged bolt runs down to the hills
        if (d.storm && live) {
            if (now == forceFlashAt) flashUntil = now + 140
            else if (now > flashUntil + 6000 && Random(now / 3000).nextDouble() < 0.02) flashUntil = now + 140
            if (now < flashUntil) {
                g.wash(Px.rgb(230.0, 236.0, 255.0), 60)
                val br = Random(flashUntil); var x = (cols / 5 + br.nextInt(cols * 3 / 5)); var y = 20
                while (y < d.shoreRow - (if (d.place == Place.ST_MORITZ_LAKE) 84 else (30 * min(1.0, u)).toInt())) { cell(x, y, Px.rgb(236.0, 240.0, 255.0), light = true); y++; x += br.nextInt(3) - 1 }
            }
        }
    }

    private fun star(x0: Double, y0: Double, k: Long, right: Boolean, r: Double) {
        if (k !in 0..900) return
        val ang = Math.toRadians(if (right) 25.0 + r * 20 else 135.0 + r * 20)
        val prog = k / 900.0; val hx = x0 + cos(ang) * 12 * pp * prog; val hy = y0 + sin(ang) * 12 * pp * prog
        val fade = if (prog > .7) (1 - prog) / .3 else 1.0
        for (j in 0 until 7) g.dot((hx - cos(ang) * j * pp * .9).toFloat(), (hy - sin(ang) * j * pp * .9).toFloat(), rd * (1f - j * .1f), Px.hx("#FFF8E8"), (255 * fade * (1 - j / 7.0)).toInt().coerceIn(0, 255))
    }

    // ---------- St. Moritz ----------
    private val carArt = arrayOf(".gg..", "TbbbH", ".w.w.")
    private val horses = arrayOf(
        arrayOf("...J..HH", "..JJ.HH.", "THHHHHH.", ".HHHHH..", ".L...L.."),
        arrayOf("...J..HH", "..JJ.HH.", "THHHHHH.", ".HHHHH..", "..L.L..."),
        arrayOf("...J..HH", "..JJ.HH.", "THHHHHH.", ".HHHHH..", "L.....L."))
    /** What floats on the lake of the realistic view shows upside down in the water, shaken a little. */
    internal fun mirror(col: Int, foot: Int, art: Array<String>, pal: Map<Char, Int>, flip: Boolean, now: Long) {
        if (tint == null) return
        val h = art.size; val w = art.maxOf { it.length }
        for (k in 0 until h) {
            val line = art[h - 1 - k]; val sway = (sin(now / 420.0 + k * 1.3) * (.4 + k * .12)).roundToInt()
            if ((k * 7 + now / 300) % 5 == 0L) continue
            for ((j, ch) in line.withIndex()) { val v = pal[ch] ?: continue; val x = col + sway + if (flip) w - 1 - j else j; if (!isLand(x, foot + 1 + k)) { if (fine) for (y in 0..1) for (q in 0..1) small(2 * x + q + ((k + y + now / 260) % 3 == 0L).compareTo(false), 2 * (foot + 1 + k) + y, Px.mul(shaded(v), .84), (165 - k * 9).coerceAtLeast(40)) else g.dot(cx(x), cx(foot + 1 + k), rd * tone(v), shaded(v), 120 - k * 9) } }
        }
    }

    /** Near boats are larger than far ones. Tall triangular mainsail behind the mast, a jib before it, a gap, a long hull. */
    private val boatFar = arrayOf("..m...", ".sm...", ".smj..", "ssmjj.", "..m...", "hhhhhh", ".hhhh.")
    private val boatNear = arrayOf("....m....", "...sm....", "...smj...", "..ssmj...", "..ssmjj..", ".sssmjj..", ".sssmjjj.", "sssSm....", "....m....", "hhhhhhhhH", ".hhhhhhh.")
    private val surfArt = arrayOf("..r...", "..rr..", "..rrr.", ".prrr.", ".pr...", "bbbbbb")
    private val sledArt = arrayOf(".c.......HH", ".kk.....HH.", "RRRR.HHHHH.", "RRRRlHHHHH.", "GGGG.L...L.")
    private val sledArt2 = arrayOf(".c.......HH", ".kk.....HH.", "RRRR.HHHHH.", "RRRRlHHHHH.", "GGGG..L.L..")

    private fun stMoritz(d: SceneDyn, now: Long, t: Long, live: Boolean, bw: Int, dt: Float) {
        roadAndRail(d, now, live)
        onTheLake(d, now, t)
    }

    private fun roadAndRail(d: SceneDyn, now: Long, live: Boolean) {
        val e = d.events; val cols = d.cols
        // a car along the lake road now and then
        if (live) {
            val k = now % 26_000L; val pass = now / 26_000L
            if (k < 11_000) {
                val right = pass % 2 == 0L
                val prog = k / 11_000.0; val x = ((if (right) prog else 1 - prog) * (cols + 8) - 4).roundToInt()
                val body = c(listOf("#C8342A", "#E8E2D0", "#2B5FA8")[(pass % 3).toInt()])
                sprite(x, d.road - 1, arrayOf(".gg.", "TbbH"), mapOf('g' to c("#8FA4AC"), 'b' to body, 'T' to c("#FF3A2C"), 'H' to c("#FFF6D8")), flip = !right, lights = if (d.night) "TH" else "")
                if (d.night) for (j in 1..3) cell(x + if (right) 3 + j else -j, d.road, c("#FFF6D8"), 130 - j * 35, light = true)
            }
        }
        // the red train of the Rhaetian Railway along the lake
        if (live) {
            val k = now % 104_000L
            if (k in 13_000..25_000) {
                val right = (now / 104_000L) % 2 == 1L
                val len = 15; val prog = (k - 13_000) / 12_000.0
                val x0 = ((if (right) prog else 1 - prog) * (cols + len) - len).roundToInt()
                val top = StringBuilder(); val low = StringBuilder()
                for (j in 0 until len) { top.append(if (j % 5 == 4) "g" else if (j == len - 1) "F" else "w"); low.append(if (j == len - 1) "H" else "r") }
                sprite(x0, d.road - 1, arrayOf(top.toString(), low.toString()), mapOf('w' to if (d.night) c("#FFE2A0") else c("#E2DCCB"), 'g' to c("#6A1C18"), 'r' to c("#D0382E"), 'F' to c("#C0302A"), 'H' to c("#FFF6D8")),
                    flip = !right, lights = if (d.night) "wH" else "")
            }
            // a horse sleigh with jingling bells, in the weeks before Christmas
            if (e.contains("sledge") && k in 64_000..77_000) {
                val right = (now / 104_000L) % 2 == 0L; val prog = (k - 64_000) / 13_000.0
                val x0 = ((if (right) prog else 1 - prog) * (cols + 12) - 11).roundToInt()
                val legs = if ((now / 200) % 2 == 0L) sledArt else sledArt2
                sprite(x0, d.road - 4, legs, mapOf('c' to c("#2A2A30"), 'k' to c("#3A6A4A"), 'l' to c("#6A4A2A"), 'R' to c("#C8342A"), 'G' to c("#D9A441"), 'H' to c("#7A4E2C"), 'L' to c("#3A2418")), flip = !right, lights = if (d.night) "G" else "")
            }
        }
        // gondola: now and then a cabin rides the cable up, another down
        d.gondola?.let { gl ->
            val k = now % 48_000L
            if (live && k < 24_000) for ((dir, off) in listOf(1 to 0L, -1 to 7_000L)) {
                val kk = k - off; if (kk !in 0..17_000) continue
                var f = kk / 17_000.0; if (dir < 0) f = 1 - f; f = .27 + .73 * f
                val x = (gl[2] + (gl[0] - gl[2]) * f).roundToInt(); val y = (gl[3] + (gl[1] - gl[3]) * f + 1.2 * sin(PI * f)).roundToInt()
                sprite(x, y + 1, arrayOf("ww", "rr"), mapOf('w' to c(if (d.night) "#FFE2A0" else "#2B3440"), 'r' to c("#E0483A")), lights = if (d.night) "w" else "")
            }
        }
    }

    /** Cars, horses, skaters and skiers on the ice, sails on the water. */
    private fun onTheLake(d: SceneDyn, now: Long, t: Long) {
        val e = d.events; val cols = d.cols
        // race cars on the ice, last week of January
        if (d.cars) {
            val (tx, ty, ax, ay) = d.track.toList()
            val bodies = listOf("#C8342A", "#2B5FA8", "#E8E2D0", "#2F8A56")
            val cars = (0 until 4).map { i -> val a = t / 4000.0 + i * 1.57 + i * 0.2; Triple(a, ty + ay * .9 * sin(a), i) }.sortedBy { it.second }
            for ((a, py, i) in cars) {
                val right = sin(a) <= 0
                sprite((tx - 2 + ax * .9 * cos(a)).roundToInt(), py.roundToInt() - 1, carArt,
                    mapOf('g' to c("#9CB0B8"), 'b' to c(bodies[i]), 'w' to c("#181818"), 'T' to c("#FF3A2C"), 'H' to c("#FFF6D8")), flip = !right, lights = if (d.night) "TH" else "")
                if (d.night) { val fx = (tx - 2 + ax * .9 * cos(a)).roundToInt() + if (right) 5 else -1
                    for (k in 0..3) cell(fx + (if (right) k else -k), py.roundToInt(), c("#FFF6D8"), 150 - k * 35, light = true) }
            }
        }
        // horse race on the ice
        if (e.contains("horses")) {
            val (tx, ty, ax, ay) = d.track.toList()
            val jackets = listOf("#E8B33A", "#E0483A", "#3A7FD8", "#F4F1E6", "#3FAE58", "#B87CF0")
            val field = (0 until 6).map { i -> i to t / 3600.0 + i * 0.42 + .05 * sin(t / 2100.0 + i * 2) }.sortedBy { sin(it.second) }
            for ((i, a) in field) {
                val right = sin(a) <= 0
                sprite((tx - 3.5 + ax * .93 * cos(a)).roundToInt(), (ty + ay * .87 * sin(a)).roundToInt() - 4, horses[((t / 130 + i) % 3).toInt()],
                    mapOf('H' to c(listOf("#7A4E2C", "#4A3020", "#96643A")[i % 3]), 'T' to c("#2A1A10"), 'L' to c("#2A1A10"), 'J' to c(jackets[i])), flip = !right)
            }
        }
        // skaters gliding in slow loops, cross-country skiers, the marathon
        if (e.contains("skaters") && !e.contains("marathon")) for (i in 0 until 5) {
            val a = t / 5000.0 * (1 + i * .15) + i * 1.3
            val x = (cols / 2 + (8 + i * 4) * cos(a) - 20 + i * 9).roundToInt(); val y = (d.shoreRow + 8 + i * 3 + 2 * sin(a)).roundToInt()
            sprite(x, y - 2, arrayOf("k", "j", "l"), mapOf('k' to c("#2A2A2A"), 'j' to c(listOf("#E0483A", "#4A8FE0", "#EDE8D5", "#5CC46A", "#D9A441")[i]), 'l' to c("#30343A")))
        }
        if (e.contains("skiers") || e.contains("marathon")) {
            val n = if (e.contains("marathon")) 40 else 3
            for (i in 0 until n) {
                val speed = 18_000.0 + (i % 5) * 1500; val f = ((t + i * 2600L) % speed.toLong()) / speed
                val x = (f * (cols + 4) - 2).roundToInt(); val y = d.shoreRow + 14 + (i * 5 % 9) * 3 / 2
                sprite(x, y - 2, arrayOf(".k.", ".j.", "lll"), mapOf('k' to c("#2A2A2A"), 'j' to c(listOf("#E0483A", "#4A8FE0", "#D9A441", "#EDE8D5", "#5CC46A")[i % 5]), 'l' to c("#4A3A6A")))
            }
        }
        // sailboats and a windsurfer
        if (e.contains("boats")) for (i in 0 until 4) {
            val surf = i == 3; val speed = if (surf) 34_000.0 else 90_000.0 + i * 20_000
            val f = ((t + i * 37_000L) % speed.toLong()) / speed
            val right = i % 2 == 0
            val x = ((if (right) f else 1 - f) * (cols + 10) - 6).roundToInt(); val y = d.shoreRow + intArrayOf(9, 21, 43, 30)[i]
            val hull = c(listOf("#2F6FC0", "#9A6034", "#B8322A")[i % 3])
            val pal = mapOf('m' to c("#9A8E78"), 's' to c("#F4F1E6"), 'S' to c("#D8D2C0"), 'j' to c("#E2DCCB"), 'h' to hull, 'H' to hull)
            if (!surf) mirror(x, y, if (i == 0) boatFar else boatNear, pal, !right, now)
            if (surf) { sprite(x, y - 5, surfArt, mapOf('r' to c("#F0A030"), 'p' to c("#2A2A2A"), 'b' to c("#EDE8D5")), flip = !right); wake(x + if (right) -1 else 6, y, right, 4) }
            else if (i == 0) { sprite(x, y - 6, boatFar, pal, flip = !right); wake(x + if (right) -1 else 6, y, right, 3) }
            else { sprite(x, y - 10, boatNear, pal, flip = !right); wake(x + if (right) -1 else 9, y, right, 5) }
        }
    }

    companion object {
        /** The rope of the tramway hangs through a little: its column at the share f of the way up. */
        fun ropeCol(from: DoubleArray, to: DoubleArray, f: Double) = from[1] + (to[1] - from[1]) * f + 2.6 * sin(PI * f)
    }
    private fun ropeCol(l: DoubleArray, f: Double) = l[1] + (l[3] - l[1]) * f + 2.6 * sin(PI * f)

    // ---------- St. Moritz from the lake, realistic ----------
    /** The red railcars of the Rhaetian Railway: three dots high, four cars and a cab at the end. */
    private fun trainArt(): Array<String> {
        val roof = StringBuilder(); val glass = StringBuilder(); val body = StringBuilder()
        for (car in 0 until 5) for (j in 0 until 11) {
            val gap = j == 10 && car < 4; val door = j == 2 || j == 7
            roof.append(if (gap) '.' else 'g'); glass.append(if (gap) 'k' else if (j == 0 && car == 0) 'c' else if (door) 'r' else 'w'); body.append(if (gap) 'k' else if (j == 0 && car == 0) 'H' else if (j == 10) 'T' else if (door) 'd' else 'r')
        }
        return arrayOf(roof.toString(), glass.toString(), body.toString())
    }
    private val railArt = trainArt()

    private var clockOf: SceneDyn? = null; private var clockShift = 0L
    /** The time of day of the picture in hours, running on by the second; in a preview it is the hour shown there. */
    private fun clock(d: SceneDyn, now: Long): Double {
        if (clockOf !== d) {
            val s = (d.hour * 3_600_000).roundToInt() - (now - now % 60_000L)
            if (clockOf == null || abs(s - clockShift) > 150_000L) clockShift = s      // the same clock goes on, whichever picture is there
            clockOf = d
        }
        return (now + clockShift) / 3_600_000.0
    }
    private val cabinArt = arrayOf(".h.", "www", "rrr")

    private fun lakeView(d: SceneDyn, now: Long, live: Boolean) {
        val cols = d.cols; if (!live) return
        // the Signalbahn: one cabin up, one down, by its timetable
        val lf = d.lift; val times = d.liftTimes
        if (lf != null && times != null && times.isNotEmpty()) {
            val h = clock(d, now); val lit = d.dayness < .6
            if (h > times.first() - .3 && h < times.last() + .4) for ((n, f) in Signalbahn.at(times, h).withIndex()) {
                if (f > .985) continue                                                  // inside the station
                val row = (lf[0] + (lf[2] - lf[0]) * f).roundToInt(); val x = ropeCol(lf, f).roundToInt() + (if (n == 0) -3 else 1)
                sprite(x, row, cabinArt, mapOf('h' to c("#3A3E44"), 'w' to c(if (lit) "#FFE2A8" else "#E4E9EE"), 'r' to c("#D23A2E")), lights = if (lit) "w" else "", clip = 0 until cols)
                if (lit) glow(x + 1, row + 1, 3.5, c("#FFE2A8"), 80)
            }
        }
        // the train comes in from the right on its embankment, waits at the station, and leaves again the way it came
        d.rail?.let { rl ->
            val k = now % 96_000L; val len = railArt[0].length; val stop = rl[1] + 6; val away = cols + 3 - stop
            val at = when {
                k < 13_000 -> { val f = 1 - k / 13_000.0; away * f * (.35 + .65 * f) }                    // slows down into the station
                k < 40_000 -> 0.0
                k < 54_000 -> { val f = (k - 40_000) / 14_000.0; away * f * (.35 + .65 * f) }
                else -> -1.0
            }
            if (at >= 0) {
                val x = stop + at.roundToInt(); val leaving = k >= 40_000; val lit = d.dayness < .6
                sprite(x, rl[0] - 2, railArt, mapOf('g' to c("#8C9094"), 'w' to if (lit) c("#FFDFA0") else c("#2C343C"), 'c' to c("#2C343C"), 'k' to c("#26282A"), 'r' to c(if (lit) "#FF6450" else "#D4362B"), 'd' to c(if (lit) "#FF6450" else "#B02A22"),
                    'H' to c(if (leaving) "#FF3A2C" else "#FFF8E4"), 'T' to c(if (leaving) "#FFF8E4" else "#FF3A2C")), lights = if (lit) "wHT" else "HT", clip = rl[1] until cols)
                if (lit) {
                    glow(if (leaving) x + len else x - 1, rl[0], 4.0, c("#FFF2C8"), 90)
                    // its windows light the track and the top of the wall
                    for (j in 0 until len step 2) for (q in 1..3) for (i in 0..1) { val col = x + j + i; if (col in rl[1] until cols) g.dot(cx(col), cx(rl[0] + q), rd * 1.1f, c("#FFC070"), 110 - q * 30) }
                    // and shimmer in the lake
                    if (d.lakeState < 2) for (j in 0 until len step 2) { val rr = Random(now / 170 * 31 + j); rr.nextInt(); val col = x + j; val row = d.shoreRow + 6 + rr.nextInt(9); if (col in 0 until cols && rr.nextInt(3) > 0) g.dot(cx(col), cx(row), rd, c("#FFCB80"), 130 - (row - d.shoreRow) * 6) }
                }
            }
        }
        // cars on the lake road, small as they are from here
        d.lane?.let { ln ->
            for (i in 0 until 4) {
                val speed = 17_000L + i * 4_300L; val kk = (now + i * 9_100L) % (speed * 2 + i * 5_000L); if (kk > speed) continue
                val right = i % 2 == 0; val f = kk / speed.toDouble(); val x = ((if (right) f else 1 - f) * (ln[1] + 5) - 3).roundToInt()
                sprite(x, ln[0] - if (right) 0 else 1, arrayOf("TbH"), mapOf('b' to c(listOf("#B8342A", "#E8E4DA", "#3A5A8A", "#4A4E54")[i]), 'T' to c("#E03428"), 'H' to c("#FFF6D8")), flip = !right, lights = if (d.night) "TH" else "", clip = 0..ln[1])
            }
        }
        // a snow groomer creeps up and down the lit run
        if (d.run.size > 1 && d.night && d.temp < 6) {
            val k = now % 180_000L / 180_000.0; val f = (if (k < .5) k * 2 else 2 - k * 2) * (d.run.size - 1); val i = f.toInt().coerceAtMost(d.run.size - 2); val q = f - i
            run {
                val r = (d.run[i][0] + (d.run[i + 1][0] - d.run[i][0]) * q).roundToInt(); val x = (d.run[i][1] + (d.run[i + 1][1] - d.run[i][1]) * q).roundToInt()
                cell(x, r, c("#C8342A")); cell(x + 1, r, c("#FFFFF0"), light = true)
                if ((now / 450) % 2 == 0L) { cell(x, r - 1, c("#FFA020"), light = true); glow(x, r - 1, 3.0, c("#FFA020"), 90) }
            }
        }
        shimmer(d, now)
        // a jet on its way to the airfield of Samedan: strobes by night, a thin trail by day
        if (d.cover < .7) {
            val k = now % 420_000L
            if (k < 26_000) {
                val f = k / 26_000.0; val x = (f * (cols + 30) - 14).roundToInt(); val row = 46 + (f * 26).roundToInt()
                if (d.night) { if ((now / 90) % 11 < 2) { cell(x, row, IVORY, light = true); glow(x, row, 2.5, IVORY, 110) } else cell(x, row, c("#C8403A")); cell(x - 2, row, c("#3FAE68")) }
                else { for (j in 1..16) g.dot(cx(x - j), cx(row - j / 4), rd * (.8f + j * .02f), c("#F4F8FC"), 150 - j * 9); cell(x, row, c("#F4F6F8")); cell(x - 1, row, c("#D8DEE4")) }
            }
        }
    }

    /** The lamps in the water never stand still: dots of the columns flare up and go out. */
    internal fun shimmer(d: SceneDyn, now: Long) {
        if (d.lakeState < 2 && d.streaks.isNotEmpty()) {
            val slot = now / 190
            for ((n, st) in d.streaks.withIndex()) for (w in 0..1) {
                val r = Random((slot - w) * 7919 + n * 104_729L); r.nextInt(); if (r.nextInt(5) > 2) continue
                val q = r.nextDouble(); val row = d.shoreRow + st[1] + (q * (st[2] - st[1])).toInt(); val x = st[0] + r.nextInt(3) - 1
                if (x in 0 until d.cols && !isLand(x, row)) g.dot(cx(x), cx(row), rd * (if (fine) .66f else 1f) * (if (w == 0) 1.15f else .95f), st[3], ((if (w == 0) 170 else 85) * (1 - q)).toInt())
            }
        }
    }

    // ---------- the invented mountain lake ----------
    // a small steam engine in front (facing right), two coaches behind it
    private val steamArt = arrayOf("ccccc.ccccc.cc.d.k", "owowo.owowo.oogggg", "mmmmmqmmmmmqrrrrrH")
    private val rowA = arrayOf("...p....", "...j....", "hhhhhhhh", ".hhhhhh."); private val rowB = arrayOf("...p....", "..jj....", "hhhhhhhh", ".hhhhhh.")
    private val swan = arrayOf("...wo", "wwww.")
    private val hotAir = arrayOf("..aba..", ".aabaa.", "babbbab", "babbbab", "babbbab", ".aabaa.", "..aba..", "..s.s..", "...k...")
    private val dragonA = arrayOf("...v......", "...vv...hh", "t..vvv.hhe", ".tbbbbbb..", "..tbbbb...", "...l..l...")
    private val dragonB = arrayOf("..........", "........hh", "t......hhe", ".tbbbbbb..", "..tbvvb...", "...vv.....", "...v......")

    private fun bergsee(d: SceneDyn, now: Long, live: Boolean) {
        val cols = d.cols; if (!live) return
        val still = d.windX * d.windX < 900 && !d.storm
        // the waterfall: bright drops run down the rock, spray stands at its foot
        d.fall?.let { f ->
            for (w in 0..1) for (row in f[1]..f[2]) {
                if (d.rail != null && row in d.rail[0] + 1..d.rail[0] + 3) continue          // the bridge stands in front of it
                val r = Random((row - now / 85 + w * 3) * 7919L + w * 101); r.nextInt(); val q = r.nextInt(5)
                if (q < 3) g.dot(cx(f[0] + w), cx(row), rd * 1.1f, shaded(if (q == 0) c("#FFFFFF") else if (q == 1) c("#DCEEF0") else c("#9CC0C6")), 215)
            }
            val r = Random(now / 160); for (j in 0 until 4) g.dot(cx(f[0] - 1 + r.nextInt(4)), cx(f[2] - 1 + r.nextInt(3)), rd * 1.1f, shaded(IVORY), 130)
        }
        // the steam train crosses the viaduct from tunnel to tunnel
        d.rail?.let { rl ->
            val cycle = 80_000L; val ride = 11_000.0; val k = now % cycle; val right = (now / cycle) % 2 == 0L; val len = steamArt[0].length; val way = rl[2] - rl[1] + len + 1
            fun nose(at: Double) = if (right) rl[1] - 1 + way * at else rl[2] + 1 - way * at                       // where the engine's lamp is
            if (k < ride + 5_000) {
                // steam stays behind over the bridge and thins out
                for (j in 0 until 26) {
                    val born = (k / 260 - j) * 260L; if (born < 0 || born > ride) continue
                    val age = (k - born) / 1000f; if (age > 5f) continue
                    val at = nose(born / ride) + if (right) -1 else 1; if (at < rl[1] - 1 || at > rl[2] + 1) continue
                    val rr = Random(born * 31 + now / cycle)
                    val x = at + d.windX * .02 * age + (rr.nextDouble() - .5) * age * .7; val y = rl[0] - 3.2 - age * 1.5
                    g.dot((x * pp + pp / 2).toFloat(), (y * pp + pp / 2).toFloat(), rd * (1.0f + age * .30f), shaded(c("#F4F0E6")), (190 * (1 - age / 5f)).toInt())
                }
            }
            if (k < ride) {
                val n = nose(k / ride).roundToInt(); val lit = d.dayness < .6
                sprite(if (right) n - len + 1 else n, rl[0] - 2, steamArt, mapOf('c' to c("#F0E4C4"), 'o' to c("#D9662E"), 'w' to c(if (lit) "#FFDC90" else "#3A4644"), 'm' to c("#A83E22"), 'q' to c("#2A2624"), 'd' to c("#D9A441"), 'k' to c("#241F1C"),
                    'g' to c("#2F7A58"), 'r' to c("#B8322A"), 'H' to c("#FFF2C8")), flip = !right, lights = if (lit) "wH" else "", clip = rl[1]..rl[2])
                if (lit && n in rl[1]..rl[2]) glow(n, rl[0], 3.2, c("#FFF2C8"), 100)
                if (lit && d.lakeState < 2) for (j in 0 until len step 3) { val x = n + (if (right) -j else j); val rr = Random(now / 170 * 31 + j); rr.nextInt(); if (x in rl[1]..rl[2] && rr.nextInt(3) > 0) g.dot(cx(x), cx(d.shoreRow + 12 + rr.nextInt(5)), rd, c("#FFCB80"), 100) }
            }
        }
        if (d.lakeState < 2) shimmer(d, now)
        // a pennant on the old tower
        d.flag?.let { f -> val s = if (d.windX < 0) -1 else 1; val w = (now / 260) % 3; for (j in 1..3) cell(f[1] + j * s, f[0] + (if (w == 1L && j == 3) 1 else if (w == 2L && j >= 2) 1 else 0), shaded(c("#D8452E"))); for (j in 1..2) cell(f[1] + j * s, f[0] + 1 + (if (w == 2L && j == 2) 1 else 0), shaded(c("#B8361F"))) }
        if (d.lakeState == 0 && !d.storm) {
            // two swans, close to the shore
            if (!d.night) for (i in 0..1) {
                val f = now % 240_000L / 240_000.0; val go = f < .5; val x = 6 + ((if (go) f * 2 else 2 - f * 2) * 25).roundToInt() + i * 6; val y = d.shoreRow + 9 + i * 2
                val pal = mapOf('w' to c("#FBFAF4"), 'o' to c("#F08A2C")); mirror(x, y, swan, pal, !go, now); sprite(x, y - 1, swan, pal, flip = !go)
            }
            // somebody rows across the lake, slowly, on days that are not too cold
            if (d.temp > 6 && d.precip == 0) {
                val f = now % 160_000L / 160_000.0; val right = (now / 160_000L) % 2 == 0L; val x = ((if (right) f else 1 - f) * (cols + 12) - 9).roundToInt(); val y = d.laneBottom
                val pal = mapOf('p' to c("#E8C49A"), 'j' to c("#D8452E"), 'h' to c("#8A5A36")); mirror(x, y, rowA, pal, !right, now); sprite(x, y - 3, if ((now / 900) % 2 == 0L) rowA else rowB, pal, flip = !right)
                val o = (now / 450) % 4; if (o < 2) { cell(x + (if (right) 1 else 6), y + 1, shaded(c("#C8A070"))); g.ring(cx(x + (if (right) 0 else 7)), cx(y + 1), rd * (1.2f + o * .8f), rd * .3f, shaded(IVORY), 120) }
                wake(x + if (right) -1 else 8, y, right, 3)
                if (d.night) { cell(x + (if (right) 7 else 0), y - 3, c("#FFC46A"), light = true); glow(x + (if (right) 7 else 0), y - 3, 2.8, c("#FFC46A"), 90) }
            }
            // a fish jumps
            val k = now % 23_000L; val rr = Random(now / 23_000L * 17 + 3); rr.nextInt()
            if (k < 1_800 && rr.nextInt(3) > 0) {
                val x = 8 + rr.nextInt(cols - 40); val y = d.shoreRow + 24 + rr.nextInt(18)
                if (k < 600) { val up = (3.2 * sin(k / 600.0 * PI)).roundToInt(); cell(x + (k / 200).toInt(), y - up, shaded(c("#C8D4D4"))); if (up > 0) cell(x + (k / 200).toInt() - 1, y - up + (if (k < 300) 1 else -1), shaded(c("#8AA0A4"))) }
                g.ring(cx(x + 1), cx(y), rd * (1 + k / 1800f * 7), rd * .3f, shaded(c("#D8ECEC")), (170 * (1 - k / 1800f)).toInt())
            }
        }
        // skaters on the ice
        if (d.lakeState == 2 && !d.night && d.precip != 2 && d.temp < 3) for (i in 0 until 4) {
            val a = now / 5200.0 * (1 + i * .15) + i * 1.5; val x = (cols * .42 + (7 + i * 2.6) * cos(a)).roundToInt(); val y = (d.shoreRow + 26 + (2.4 + i * .6) * sin(a)).roundToInt()
            sprite(x, y - 2, arrayOf("k", "j", "l"), mapOf('k' to c("#3A2A22"), 'j' to c(listOf("#E0483A", "#2F8A8A", "#E8A83A", "#F4EEDC")[i]), 'l' to c("#30343A")))
        }
        // a balloon drifts over the valley on calm days, its burner glows in the dusk
        if (still && d.windX * d.windX < 330 && d.precip == 0 && d.cover < .75 && d.dayness > .25) {
            val k = now % 210_000L
            if (k < 110_000) {
                val f = k / 110_000.0; val x = ((if (d.windX >= 0) f else 1 - f) * (cols + 10) - 8).roundToInt(); val y = (19 + 3 * sin(now / 9_000.0)).roundToInt()
                sprite(x, y, hotAir, mapOf('a' to c("#E2702E"), 'b' to c("#F6E7BE"), 's' to c("#6A5A48"), 'k' to c("#7A4E30")))
                if ((now / 1_000) % 6 < 2) { cell(x + 3, y + 7, c("#FFC24A"), light = true); if (d.dayness < .7) glow(x + 3, y + 5, 4.0, c("#FFB04A"), 110) }
            }
        }
        // birds
        if (!d.night && d.precip == 0 && still) {
            val k = now % 70_000L
            if (k < 24_000) { val f = k / 24_000.0; for (i in 0 until 5) {
                val x = (f * (cols + 24) - 6 - abs(i - 2) * 3).roundToInt(); val y = (36 - 8 * f + (i - 2) * 2 + sin(now / 800.0)).roundToInt()
                sprite(x, y, if ((now / 240 + i) % 2 == 0L) arrayOf("b.b", ".b.") else arrayOf("...", "bbb"), mapOf('b' to c("#3E4A4C")))
            } }
        }
        // fireflies over the meadows in warm nights
        if (d.night && d.temp > 11 && d.precip == 0) for (i in 0 until 12) {
            val r = Random(i * 977L + now / 4_200L * 31 + i); r.nextInt(); val k = (now % 4_200L) / 4_200.0; val a = sin(k * PI).pow(2) * (.55 + .45 * sin(now / 210.0 + i))
            val x = if (i < 9) 2 + r.nextInt(34) else 45 + r.nextInt(13); val y = if (i < 9) 72 + r.nextInt(8) else d.shoreRow + 8 + r.nextInt(4)
            val px = x + (1.4 * sin(now / 900.0 + i)).roundToInt()
            if (a > .1) { g.dot(cx(px), cx(y), rd * 1.1f, c("#D8F070"), (a * 235).toInt()); glow(px, y, 2.0, c("#C8E860"), (a * 60).toInt()) }
        }
    }

    // ---------- the poster places: fjord, skerries, Landwasser, Lofoten ----------
    private val redTrain = arrayOf("ggggggg.ggggggg.ggggggg.gggggg", "wwrwwrw.wwrwwrw.wwrwwrw.wwrwrc", "rrrrrrrkrrrrrrrkrrrrrrrkrrrrrH")
    private val snekke = arrayOf("...ww..", "..www..", "hhhhhhh", ".hhhhh."); private val smack = arrayOf("...m....", ".m.m....", ".m.mcc..", ".mmmcc..", "bbbbbbbb", ".bbbbbb.")
    private val fjordFerry = arrayOf("....r....", "...www...", ".wowowow.", "bbbbbbbbb", ".bbbbbbb.")

    private fun crossing(now: Long, time: Long, offset: Long, c0: Int, c1: Int, w: Int): Pair<Int, Boolean> {
        val q = now + offset; val right = (q / time) % 2 == 0L; val f = q % time / time.toDouble()
        return (c0 - w + (if (right) f else 1 - f) * (c1 - c0 + 2 * w)).roundToInt() to right
    }
    private fun vessel(x: Int, row: Int, art: Array<String>, pal: Map<Char, Int>, right: Boolean, d: SceneDyn, now: Long, clip: IntRange = 0..200) {
        floats = row; mirror(x, row, art, pal, !right, now); sprite(x, row - art.size + 1, art, pal, flip = !right, lights = if (d.night) "ow" else "", clip = clip)
        val w = art.maxOf { it.length }; if (x + w / 2 in clip) wake(x + if (right) -1 else w, row, right, 4); floats = -1
    }
    private fun gulls(d: SceneDyn, now: Long, top: Int, v: Int) {
        if (d.night || d.precip != 0) return
        for (i in 0 until 4) { val a = now / (2600.0 + i * 420) + i * 1.7; val x = (d.cols * (.3 + .15 * i) + 11 * cos(a)).roundToInt(); val y = (top + i * 4 + 3 * sin(a * 1.3)).roundToInt()
            sprite(x, y, if ((now / 260 + i) % 3 == 0L) arrayOf("b.b", ".b.") else arrayOf("...", "bbb"), mapOf('b' to v)) }
    }
    private fun norway(d: SceneDyn, now: Long, live: Boolean) {
        val cols = d.cols; if (!live) return
        shimmer(d, now)
        d.flag?.let { f -> val s = if (d.windX < 0) -1 else 1; val w = (now / 260) % 3
            for (i in 0..2) for (j in 1..5) cell(f[1] + j * s, f[0] + i + (if (w > 0 && j > 6 - w) 1 else 0), shaded(c(if (i == 1 || j == 2) "#28407A" else "#C8322A"))) }
        when (d.place) {
            Place.PREIKESTOLEN -> {
                // people on the edge by day, most in summer
                if (!d.night && d.precip == 0 && !d.storm) d.spots.forEach { s -> for (i in 0 until if (d.temp > 12) 13 else if (d.temp > 3) 6 else 2) {
                    val r = Random(i * 733L + now / 45_000 * 17); r.nextInt(); val x = s[1] + r.nextInt(s[2] - s[1]); val y = s[0] - 1 + r.nextInt(3)
                    cell(x, y, shaded(c(listOf("#E0483A", "#2F6FA8", "#E8A83A", "#3E8A62", "#E8E2D4")[r.nextInt(5)]))); cell(x, y - 1, shaded(c("#5A3E2E"))) } }
                val (x, right) = crossing(now, 95_000, 0, 36, cols, 9)
                vessel(x, d.shoreRow + 17, fjordFerry, mapOf('r' to c("#C8322A"), 'w' to c("#F4F1E6"), 'o' to c(if (d.night) "#FFDC90" else "#38444C"), 'b' to c("#2E4A6A")), right, d, now, 37..cols)
                gulls(d, now, 44, c("#3E4A4C"))
            }
            Place.TREGDE -> {
                val pal = mapOf('w' to c("#F4F1E6"), 'h' to c("#A8683A")); if (!d.storm) for (i in 0..1) { val (x, right) = crossing(now, 52_000L + i * 21_000, i * 30_000L, 0, cols, 8); vessel(x, d.shoreRow + 10 + i * 24 - (if (i == 0) 0 else 1), snekke, if (i == 0) pal else pal + ('h' to c("#2F6A8A")), right, d, now) }
                if (d.temp > 8 && !d.storm && !d.night) { val (x, right) = crossing(now, 140_000, 50_000, 0, cols, 8); vessel(x, d.shoreRow + 47, boatNear, mapOf('m' to c("#9A8E78"), 's' to c("#F8F4E8"), 'S' to c("#DCD4C0"), 'j' to c("#D9662E"), 'h' to c("#F4F1E6"), 'H' to c("#C8322A")), right, d, now) }
                // the lighthouse turns its beam
                if (d.night) d.beacon?.let { b -> val a = now / 1_900.0; val s = cos(a); if (abs(s) > .3) for (j in 2..(22 * abs(s)).toInt()) { val x = b[1] + (if (s > 0) j else -j); for (q in -(j / 9)..j / 9) if (x in 0 until cols) g.dot(cx(x), cx(b[0] + q), rd * 1.1f, c("#FFF0B8"), (120 * abs(s) * (1 - j / 23.0)).toInt()) } }
                gulls(d, now, 50, c("#F8F6EE"))
            }
            Place.LOFOTEN -> {
                val (x, right) = crossing(now, 110_000, 0, 0, cols, 9); val pal = mapOf('m' to c("#8A8478"), 'c' to c("#F4F1E6"), 'b' to c("#2E5A7A"))
                if (!d.storm) { vessel(x, d.shoreRow + 25, smack, pal, right, d, now); if (d.night) { cell(x + 3, d.shoreRow + 19, IVORY, light = true); glow(x + 3, d.shoreRow + 19, 3.0, IVORY, 90) } }
                gulls(d, now, 56, c("#F8F6EE"))
            }
            Place.LANDWASSER -> d.rail?.let { rl ->
                val k = now % 60_000L; val right = (now / 60_000L) % 2 == 0L; val len = redTrain[0].length; val lit = d.dayness < .6
                if (k < 17_000) { val x = (if (right) -len + (rl[2] + len + 2) * (k / 17_000.0) else rl[2] + 1 - (rl[2] + len + 2) * (k / 17_000.0)).roundToInt()
                    sprite(x, rl[0] - 2, redTrain, mapOf('g' to c("#B8BCBC"), 'w' to c(if (lit) "#FFDC90" else "#2E383E"), 'r' to c(if (lit) "#F05A44" else "#D0342A"), 'k' to c("#26282A"), 'c' to c("#2E383E"), 'H' to c("#FFF6D8")), flip = !right, lights = if (lit) "wH" else "", clip = rl[1]..rl[2] - 1)
                    val n = if (right) x + len else x - 1; if (lit && n in rl[1]..rl[2]) glow(n, rl[0], 3.2, c("#FFF2C8"), 100) }
                // the river runs
                for (j in 0 until 14) { val r = Random((now / 240 - j % 2) * 7919 + j * 313L); r.nextInt(); val row = 104 + r.nextInt(32); g.dot(cx(25 + 3.5 * sin((row - 100) / 9.0) + (r.nextDouble() - .5) * (row - 101) * .6), cx(row), rd, shaded(IVORY), 120) }
            }
        }
    }

    // ---------- the launch pad ----------
    private val rocket = arrayOf("...n...", "..nnn..", "..www..", "..wws..", "..kkk..", "..wws..", "..wws..", "..rrr..", "..wws..", "..wws..", "..wws..", "..kkk..", "n.wws.n", "wwwwsws", "wwwwsws", "wwwwsws", "wwrwsrs", "wwrwsrs", "wwwwsws", "wwwwsws", "wwwwsws", "kkwwskk", "wwkkkws", "o.ooo.o")
    private fun pad(d: SceneDyn, now: Long, live: Boolean) {
        // seconds since the launch: the real one, or a rehearsal every 90 seconds on a test date
        val t = if (d.events.contains("demo")) now % 90_000L / 1000.0 - 30 else if (d.launchAt > 0) (now - d.launchAt) / 1000.0 else -1e6
        val pal = mapOf('n' to c("#D9662E"), 'w' to c("#F4F1E8"), 's' to c("#C2C6C6"), 'k' to c("#2C3034"), 'r' to c("#C8382C"), 'o' to c("#4A4C50"))
        val foot = 75; val up = if (t < 0) 0.0 else .16 * t * t
        if (live && d.lakeState < 2) shimmer(d, now)
        if (live && t > 0 && t < 150) {
            // smoke rolls out over the pad and hangs in the air where it flew
            for (j in 0 until 90) { val r = Random(j * 977L); r.nextInt(); val born = j * .10; val age = t - born; if (age < 0) continue
                val x = 39 + (r.nextDouble() - .5) * (6 + min(age, 25.0) * 2.2) + d.windX * .006 * age; val y = 78 - r.nextDouble() * (3 + min(age, 20.0) * .5)
                g.dot((x * pp).toFloat(), (y * pp).toFloat(), rd * (1.4f + min(age, 14.0).toFloat() * .13f), shaded(c(if (j % 3 == 0) "#D8D2C6" else "#F4F0E8")), (190 * (1 - age / 60).coerceIn(0.0, 1.0)).toInt()) }
            for (j in 0 until 46) { val born = 3 + j * .5; val age = t - born; if (age < 0) continue; val r = Random(j * 131L); r.nextInt()
                g.dot(((39 + (r.nextDouble() - .5) * (1.5 + age * .12) + d.windX * .008 * age) * pp).toFloat(), ((foot + 2 - .16 * born * born) * pp).toFloat(), rd * (1.3f + min(age, 20.0).toFloat() * .08f), shaded(IVORY), (170 * (1 - age / 80).coerceIn(0.0, 1.0)).toInt()) }
        }
        if (t > 26 && t < 1_800) return                                                     // it has flown, the pad stands empty
        val row = (foot - rocket.size + 1 - up).roundToInt(); val lit = d.night
        if (live && t > -3 && t < 26) {
            val len = if (t < 0) 2 else 9
            for (j in 0 until len) { val r = Random(now / 60 * 31 + j); val w = if (j < 5) 1 else 0; for (q in -w..w) if (r.nextInt(5) > 0) cell(39 + q, row + rocket.size + j, c(if (j < 2) "#FFFBE0" else if (j < 5) "#FFC84A" else "#FF7A2A"), 255 - j * 14, light = true) }
            glow(39, row + rocket.size + 2, if (d.night) 15.0 else 7.0, c("#FFB850"), if (d.night) 150 else 80)
            if (t > 0) for (j in 0 until 16) { val r = Random(now / 110 * 17 + j); g.dot(cx(36 + r.nextInt(7)), cx(d.shoreRow + 3 + r.nextInt(38)), rd * 1.1f, c("#FFB850"), if (d.night) 170 else 80) }
        }
        sprite(36, row, rocket, if (lit) pal.mapValues { Px.mul(it.value, .82) } else pal, shade = !lit)
        if (t < 0) for (k in 0 until rocket.size) if ((k + (if (live) now / 400 else 0)) % 5 != 0L) for ((j, ch) in rocket[rocket.size - 1 - k].withIndex()) pal[ch]?.let { g.dot(cx(36 + j), cx(d.shoreRow + 6 + k), rd, shaded(it), 80 - k * 2) }
        // cold vapour while it is being fuelled
        if (live && (t > -3_600 && t < 0 || t < -90_000)) for (j in 0 until 7) { val k = (now + j * 520) % 3_600 / 3_600.0; g.dot(cx(40 + k * (3 + d.windX * .06) + j % 3), cx(foot - 9 - (j % 3) * 5 - k * 2), rd * (1 + k.toFloat()), shaded(IVORY), (120 * (1 - k)).toInt()) }
    }

    internal fun wake(col: Int, row: Int, right: Boolean, len: Int) {
        for (k in 0 until len) cell(col + if (right) -k else k, row, shaded(IVORY), (110 - k * 25).coerceAtLeast(10))
    }

    // ---------- Kopenhagen, Nyhavn ----------
    private val tourArt = arrayOf("..gggggggggggg..", ".pwpwpwpwpwpwpw.", "bbbbbbbbbbbbbbbb", ".kkkkkkkkkkkkkk.")
    /** In summer the boat is open: rows of people with bright shirts under a brown rail. */
    private val tourOpen = arrayOf("..h.hh.h.hh.h...", "S1h2h31h2h13h2..", "bbbbbbbbbbbbbbbb", "yyyyyyyyyyyyyyy.", ".kkkkkkkkkkkkk..")
    private val bikeArt = arrayOf(".h.", ".jj", "o.o")
    private val walkA = arrayOf("h", "j", "l"); private val walkB = arrayOf("h", "j", "L")

    private fun nyhavn(d: SceneDyn, now: Long, t: Long, live: Boolean, bw: Int) {
        val e = d.events; val cols = d.cols
        // the canal tour boat with its flat glass roof glides along the canal and back
        if (e.contains("canalboat") && live) {
            val k = now % 70_000L
            if (k < 30_000) {
                val right = (now / 70_000L) % 2 == 0L; val prog = k / 30_000.0
                val x = ((if (right) prog else 1 - prog) * (cols + 18) - 17).roundToInt()
                val y = d.laneBottom - 3
                if (d.temp > 12 && d.precip == 0) sprite(x, y - 1, tourOpen, mapOf('h' to c("#D8B090"), '1' to c("#E0483A"), '2' to c("#EDE8D5"), '3' to c("#4A8FE0"), 'S' to c("#B8322A"), 'b' to c("#9A5A34"), 'y' to c("#E8B33A"), 'k' to c("#24242A")), flip = !right)
                else sprite(x, y, tourArt, mapOf('g' to c("#B8C8D0"), 'p' to c(if (d.night) "#FFE2A0" else "#3A4A5A"), 'w' to c("#E8E2D0"), 'b' to c("#9A5A34"), 'k' to c("#24242A")), flip = !right, lights = if (d.night) "p" else "")
                wake(x + if (right) -1 else 16, y + 3, right, 6)
            }
        }
        // cyclists and people along the quay
        if (live) {
            for (i in 0 until 4) {
                val speed = 14_000L + i * 3_000L; val k = (now + i * 5_100L) % (speed * 2)
                if (k >= speed) continue
                val right = i % 2 == 0; val f = k.toDouble() / speed
                val x = ((if (right) f else 1 - f) * (cols + 4) - 3).roundToInt()
                sprite(x, d.road - 2, bikeArt, mapOf('h' to c("#2A2A2A"), 'j' to c(listOf("#E0483A", "#2B5FA8", "#E8B33A", "#2F8A56")[i]), 'o' to c("#1A1A1A")), flip = !right)
            }
            for (i in 0 until 6) {
                val speed = 60_000L + i * 7_000L; val f = ((now + i * 13_000L) % speed).toDouble() / speed
                val right = i % 2 == 1
                val x = ((if (right) f else 1 - f) * (cols + 2) - 1).roundToInt()
                val art = if ((now / 400 + i) % 2 == 0L) walkA else walkB
                sprite(x, d.road - 2, art, mapOf('h' to c("#C8A080"), 'j' to c(listOf("#2B5FA8", "#B8322A", "#EDE8D5", "#3A3A3A", "#E8B33A", "#5A8A6A")[i]), 'l' to c("#2A2A30"), 'L' to c("#2A2A30")))
            }
        }
        // Sankt Hans: a bonfire on a raft in the harbour, flames that dance
        if (e.contains("bonfire") && live) {
            val x0 = cols / 2; val y0 = d.shoreRow + 34; val tick = now / 110
            glow(x0, y0 - 3, 15 + 1.5 * sin(now / 170.0), c("#FF9A3C"), 95)
            for (dx in -4..4) {
                val lick = Random(tick * 7919 + dx * 104_729L).let { it.nextInt(); it.nextInt(4) }
                val top = 9 - abs(dx) * 2 + lick - 1
                for (dy in 0 until top) cell(x0 + dx, y0 - dy, if (dy < top / 3) c("#FFF0B0") else if (dy < top * 2 / 3) c("#FFB43C") else c("#E8542A"), light = true)
            }
            sprite(x0 - 6, y0 + 1, arrayOf("L.LLL.LLL.LLL", ".rrrrrrrrrrr."), mapOf('L' to c("#8A5A34"), 'r' to c("#4A3424")))
            for (j in 0 until 7) { val sp = Random(j * 7919L + 5); val f = ((now + j * 370L) % 2600) / 2600.0       // sparks rise
                g.dot(cx(x0 + sp.nextInt(7) - 3 + 2 * sin(f * 5 + j)), cx(y0 - 9 - f * 16), rd * .6f, c("#FFC060"), (220 * (1 - f)).toInt()) }
            for (k in 4..16) if ((k + tick) % 3 != 0L) g.dot(cx(x0 + (k + tick).toInt() % 3 - 1), cx(y0 + k), rd * 1.1f, c("#FF9A3C"), 150 - k * 8)
            
        }
    }

    // ---------- Italy, Cinque Terre ----------
    private val gozzoArt = arrayOf("...k..", "...p..", ".ww...", "hhhhhhh", ".hhhhh.")
    private val ferryArt = arrayOf("....r.r....", "..rrrrrrr..", ".wgwgwgwgw.", "wwwwwwwwwww", ".bbbbbbbbb.")
    private val trainArt = arrayOf("wwww.wwww.wwww.wwwF", "ssssssssssssssssssH")
    private val vespaArt = arrayOf(".h.", "vvj", "o.o")

    private fun riviera(d: SceneDyn, now: Long, t: Long, live: Boolean, bw: Int) {
        val e = d.events; val cols = d.cols
        // the ferry along the far sea
        if (e.contains("ferry") && live) {
            val k = now % 150_000L
            if (k < 110_000) {
                val right = (now / 150_000L) % 2 == 0L; val f = k / 110_000.0
                sprite(((if (right) f else 1 - f) * (cols + 12) - 11).roundToInt(), d.laneTop + 6, ferryArt,
                    mapOf('r' to c("#C8443A"), 'g' to c(if (d.night) "#FFE2A0" else "#3A4A5A"), 'w' to c("#F0EDE4"), 'b' to c("#2B4A7A")), flip = !right, lights = if (d.night) "g" else "")
            }
        }
        // small wooden fishing boats putter across the bay
        if (e.contains("gozzi") && live) for (i in 0 until 3) {
            val speed = 50_000L + i * 17_000L; val f = ((now + i * 21_000L) % speed).toDouble() / speed
            val right = i % 2 == 0
            val x = ((if (right) f else 1 - f) * (cols + 10) - 8).roundToInt(); val y = d.laneTop + 22 + i * 10
            sprite(x, y - 4, gozzoArt, mapOf('k' to c("#C8A080"), 'p' to c("#F0A030"), 'w' to c("#F4F1E6"), 'h' to c(listOf("#2B6FC8", "#C8342A", "#2F8A56")[i])), flip = !right)
            wake(x + if (right) -1 else 7, y, right, 4)
        }
        // the coast train runs out of one tunnel and into the next
        if (live) {
            val k = now % 90_000L
            if (k < 9_000) {
                val right = (now / 90_000L) % 2 == 0L; val f = k / 9_000.0
                val a = d.track[0].toInt(); val b = d.track[1].toInt()       // tunnel mouths
                val len = trainArt[0].length
                val x0 = (if (right) a - len + f * (b - a + len) else b - f * (b - a + len)).roundToInt()
                // draw only the part between the tunnel mouths
                val vis = trainArt.map { line -> String(CharArray(line.length) { j -> val cc = x0 + if (right) j else len - 1 - j; if (cc in a until b) line[j] else '.' }) }.toTypedArray()
                sprite(x0, d.road - 1, vis, mapOf('w' to if (d.night) c("#FFE2A0") else c("#3A4A5A"), 's' to c("#D8D4C6"), 'F' to c("#2B6FC8"), 'H' to c("#FFF6D8")), flip = !right, lights = if (d.night) "wH" else "")
            }
            // a Vespa on the harbour front
            val kv = now % 40_000L
            if (kv < 9_000) {
                val right = (now / 40_000L) % 2 == 1L; val f = kv / 9_000.0
                val a = d.track[2].toInt(); val b = d.track[3].toInt()
                sprite((a - 3 + (if (right) f else 1 - f) * (b - a + 3)).roundToInt(), d.shoreRow - 10, vespaArt,
                    mapOf('h' to c("#2A2A2A"), 'v' to c("#7FC8B4"), 'j' to c("#EDE8D5"), 'o' to c("#1A1A1A")), flip = !right, clip = a..b)
            }
        }
        // the lighthouse sweeps its beam over the sea at night
        val bc = d.beacon
        if (bc != null && d.dayness < 0.35) {
            val a = (if (live) (now % 9000) / 9000.0 else .3) * 2 * PI
            val dirX = sin(a); val front = cos(a)       // sideways the beam is long, toward the viewer it flares
            val reach = 46 * abs(dirX)
            for (k in 2..reach.toInt()) {
                val x = bc[1] + (if (dirX > 0) k else -k); if (x !in 0 until cols) continue
                val hw = k / 6
                for (w in -hw..hw) g.dot(cx(x), cx(bc[0] + w - k / 16), rd * 1.12f, c("#FFF2C8"), ((150 + 30 * front) * (1 - k / 47.0) * (1 - abs(w) / (hw + 1.5))).toInt().coerceIn(0, 255))
            }
            if (front > .7) glow(bc[1], bc[0], 2 + 9 * (front - .7) / .3, c("#FFF6D8"), (190 * (front - .7) / .3).toInt())
            cell(bc[1], bc[0], c("#FFF6D8"), light = true)
        }
    }

    // ---------- Fribourg ----------
    private val busArt = arrayOf("wwwwwwwH", "bbbbbbbb")
    private val swanArt = arrayOf(".ww....", "k.w....", "..w...w", "..wwwww", "...www.")
    private val kayakArt = arrayOf("p..k...", ".p.j...", "..pj...", "hhhhhhh")
    private val kayakArt2 = arrayOf("...k..p", "...j.p.", "...jp..", "hhhhhhh")
    private val nickArt = arrayOf(".......Y.G.", "e.e....R..G", "dd....RRR.G", "ddddddRRR.G", ".dddd.RRR.G", ".d..d.RRR.G")
    private val nickArt2 = arrayOf(".......Y.G.", "e.e....R..G", "dd....RRR.G", "ddddddRRR.G", ".dddd.RRR.G", "..dd..RRR.G")

    private fun fribourg(d: SceneDyn, now: Long, t: Long, live: Boolean) {
        val cols = d.cols; val e = d.events
        if (!live) return
        // buses and cars on the high bridge
        val k = now % 23_000L; val pass = now / 23_000L; val right = pass % 2 == 0L
        if (k < 9_000 && !e.contains("nicholas")) {
            val f = k / 9_000.0; val bus = pass % 3 == 0L; val len = if (bus) 8 else 4
            val x = (-len + (if (right) f else 1 - f) * (39 + len)).roundToInt()
            sprite(x, d.road - 1, if (bus) busArt else arrayOf(".gg.", "TbbH"), mapOf('w' to c(if (d.night) "#FFE2A0" else "#2B3440"), 'b' to c(if (bus) "#D0382E" else listOf("#E8E2D0", "#2B5FA8", "#3A8A5A")[(pass % 3).toInt()]),
                'g' to c("#8FA4AC"), 'T' to c("#FF3A2C"), 'H' to c("#FFF6D8")), flip = !right, lights = if (d.night) "wTH" else "", clip = 0..38)
        }
        // the green funicular: one car up while the other comes down
        d.gondola?.let { q ->
            val kk = now % 40_000L; val f0 = (kk / 16_000.0).coerceAtMost(1.0); val up = (now / 40_000L) % 2 == 0L
            val f = Scene.smooth(0.0, 1.0, f0).let { if (up) 1 - it else it }
            val x = (q[0] + (q[2] - q[0]) * f).roundToInt(); val y = (q[1] + (q[3] - q[1]) * f).roundToInt()
            sprite(x - 1, y - 3, arrayOf("gggg", "wgwg", "gggg", "ssss"), mapOf('g' to c("#2F8A4E"), 'w' to c(if (d.night) "#FFE2A0" else "#DCE4E0"), 's' to c("#2A2A2A")), lights = if (d.night) "w" else "")
        }
        // two swans on the river; a kayak in summer
        for (i in 0..1) { val x = (30 + i * 13 + 14 * sin(now / 19_000.0 + i * .5)).roundToInt(); val left = cos(now / 19_000.0 + i * .5) < 0
            sprite(x, d.shoreRow + 14 + i * 5, swanArt, mapOf('k' to c("#E07A20"), 'w' to c("#F0EFE8")), flip = !left) }
        if (d.temp > 14 && d.dayness > .6) { val kk = now % 60_000L; if (kk < 26_000) { val x = (kk / 26_000.0 * (cols + 10) - 8).roundToInt()
            sprite(x, d.shoreRow + 30, if ((now / 500) % 2 == 0L) kayakArt else kayakArt2, mapOf('p' to c("#E8C040"), 'k' to c("#C8A080"), 'j' to c("#E0483A"), 'h' to c("#F0A030"))); wake(x - 1, d.shoreRow + 33, true, 5) } }
        // 6 December: St. Nicholas crosses the bridge with his donkey
        if (e.contains("nicholas")) { val kk = now % 50_000L; val x = (40 - kk / 50_000.0 * 54).roundToInt()
            sprite(x, d.road - 5, if ((now / 350) % 2 == 0L) nickArt else nickArt2, mapOf('Y' to c("#F4F1E6"), 'G' to c("#E8B33A"), 'R' to c("#C8342A"), 'd' to c("#8A8078"), 'e' to c("#A89C90")), shade = false, clip = 0..38) }
    }

    // ---------- fireworks ----------
    private fun fireworks(d: SceneDyn, now: Long, bw: Int, spawn: Boolean) {
        val cols = d.cols
        if (spawn && now / 400 != lastSpawn && bursts.size < 7 && Random(now / 400 * 31 + 11).nextDouble() < .55) {
            lastSpawn = now / 400
            val r = Random(now / 400 * 7 + 1)
            bursts += floatArrayOf((6 + r.nextInt(cols - 12)).toFloat(), ((14 + r.nextInt(34)) * u).toFloat(), (now % 1_000_000L).toFloat(), r.nextInt(5).toFloat(), r.nextFloat() * 6.28f)
        }
        val hues = intArrayOf(c("#FFD27A"), c("#E0483A"), c("#5CE1FF"), c("#7FCB94"), c("#F4F1E6"))
        val it = bursts.iterator(); val tNow = (now % 1_000_000L).toFloat()
        while (it.hasNext()) {
            val b = it.next(); var age = (tNow - b[2]) / 1000f; if (age < 0) age += 1000f
            if (age > 3f) { it.remove(); continue }
            val bc = b[0].toInt(); val br = b[1].toInt()
            if (age < 0.8f) {
                val y = (d.shoreRow + (br - d.shoreRow) * (age / .8f)).roundToInt()
                cell(bc, y, hues[4], light = true); for (j in 1..3) cell(bc, y + j, hues[0], 160 - j * 45)
            } else {
                val k = age - .8f; val r = (2 + k * 6) * u.toFloat(); val fade = (1 - k / 2.2f).coerceIn(0f, 1f)
                val hue = hues[b[3].toInt()]
                if (k < .25f) for (dr in -1..1) for (dc in -1..1) cell(bc + dc, br + dr, IVORY, (200 * (1 - k / .25f)).toInt(), light = true)
                for (j in 0 until 16) {
                    val a = j * PI / 8 + b[4]
                    val sc = (bc + cos(a) * r).roundToInt(); val sr = (br + sin(a) * r + k * k * 2).roundToInt()
                    cell(sc, sr, hue, (255 * fade).toInt(), light = true)
                    cell((bc + cos(a) * r * .6).roundToInt(), (br + sin(a) * r * .6 + k * k * 1.5).roundToInt(), hue, (130 * fade).toInt())
                }
                if (d.lakeState < 2) g.dot(cx(bc), cx(d.shoreRow + (d.shoreRow - br) / 6 + 4), rd * 1.8f, hue, (70 * fade).toInt())
            }
        }
    }

    // ---------- easter eggs ----------
    private val bunnyA = arrayOf("...e.", "...ee", "..bbb", "bbbb.", "w.bb."); private val bunnyB = arrayOf("...e.", "..ee.", "..bbb", "bbbbb", "w...b")
    private val balloonArt = arrayOf(".bb.", "bwbb", "bbbb", ".bb.", "..s.", ".s..")
    private val ufoArt = arrayOf("...ggg...", "..ggggg..", "sssssssss", ".L..L..L.")
    private val santaArt = arrayOf(".WR.......a.a...a.a.", ".RRR.......DD....DDN", "RRRRllllDDDDllDDDD..", "RRRR....D..D..D..D..", "GGGGG...............")
    private val santaArt2 = arrayOf(".WR.......a.a...a.a.", ".RRR.......DD....DDN", "RRRRllllDDDDllDDDD..", "RRRR.....DD....DD...", "GGGGG...............")
    private val batA = arrayOf("bb.bb", ".bbb.", "..b.."); private val batB = arrayOf(".....", ".bbb.", "bb.bb")
    private val heartArt = arrayOf(".hh.hh.", "hwhhhhh", "hhhhhhh", ".hhhhh.", "..hhh..", "...h...")
    private val pumpkinArt = arrayOf("..g..", ".ooo.", "oYoYo", "ooooo", ".YYY.")
    private val dolphinUp = arrayOf("....dd", "..ddd.", ".ddd..", "dd....", "d.....")
    private val dolphinTop = arrayOf("..ddd..", "ddddddd", "d.....d")
    private val dolphinDown = arrayOf("dd....", ".ddd..", "..ddd.", "....dd", ".....d")
    private val yetiA = arrayOf(".www.", ".kwk.", "wwwww", "wwwww", ".www.", ".w.w."); private val yetiB = arrayOf(".www.", ".kwk.", "wwwww", "wwwww", ".www.", "w...w")
    private val nessieArt = arrayOf("..nnk", "..nnn", "..n..", "..n..", ".nn...n...n.", ".nnnnnnn.nnnn")

    private fun eggs(d: SceneDyn, now: Long, t: Long, live: Boolean, bw: Int, h: Int) {
        val e = d.events; val cols = d.cols
        if (!live) return
        // Easter: a hare hops along the shore past hidden coloured eggs
        if (e.contains("easter")) {
            val eggsAt = intArrayOf(9, 23, 41, 58, 77, 92)
            val eggC = listOf("#E0483A", "#4A8FE0", "#F2D24A", "#5CC46A", "#C38CFF", "#FF9E9A")
            for ((i, x) in eggsAt.withIndex()) cell((x * min(1.0, u)).roundToInt(), d.road - 1, shaded(c(eggC[i])))
            val k = now % 40_000L
            if (k < 20_000) {
                val f = k / 20_000.0; val x = (f * (cols + 6) - 4).roundToInt(); val hop = (now / 250) % 2 == 0L
                sprite(x, d.road - 4 - (if (hop) 1 else 0), if (hop) bunnyB else bunnyA, mapOf('e' to c("#E0C8BC"), 'b' to c("#B89C84"), 'w' to c("#F4F1E6")))
            }
        }
        // 24 January: balloons rise from the shore
        if (e.contains("birthday")) for (i in 0 until 7) {
            val speed = 26_000L + i * 4_000L; val f = ((now + i * 6_000L) % speed).toDouble() / speed
            val x = ((8 + i * 14) * u + 2 * sin(now / 1500.0 + i)).roundToInt(); val y = (d.shoreRow - f * (d.shoreRow + 6)).roundToInt()
            val col = c(listOf("#E0483A", "#F2D24A", "#4A8FE0", "#5CC46A", "#C38CFF", "#FF9E9A", "#F08A2C")[i])
            sprite(x, y, balloonArt, mapOf('b' to col, 'w' to Px.mix(col, IVORY, .7), 's' to c("#8A8478")), shade = false)
        }
        // Valentine's day: a heart balloon drifts up now and then
        if (e.contains("hearts")) {
            val k = now % 30_000L; val f = k / 30_000.0
            sprite((cols * .3 + 30 * f).roundToInt(), (d.shoreRow - f * (d.shoreRow + 4)).roundToInt(), heartArt, mapOf('h' to c("#E04A7A"), 'w' to c("#F8B0C8")), shade = false)
        }
        // Halloween night: bats flutter across, a pumpkin grins on the shore
        if (e.contains("halloween")) {
            for (i in 0 until 5) {
                val speed = 9_000L + i * 1_700L; val f = ((now + i * 2_300L) % speed).toDouble() / speed
                val x = (f * (cols + 6) - 3).roundToInt(); val y = ((30 + i * 7) * u + 3 * sin(now / 300.0 + i)).roundToInt()
                sprite(x, y, if ((now / 150 + i) % 2 == 0L) batA else batB, mapOf('b' to c("#6A6078")), shade = false)
            }
            val px = (70 * min(1.0, u)).roundToInt() - (if (u < 1) 8 else 0); val fl = 0.75 + 0.25 * sin(now / 140.0) * sin(now / 410.0)
            glow(px + 2, d.road - 2, 6.0, c("#FF9A3C"), (110 * fl).toInt())
            sprite(px, d.road - 4, pumpkinArt, mapOf('g' to c("#3F8A56"), 'o' to c("#E07A20"), 'Y' to Px.mix(c("#A84A10"), c("#FFE08A"), fl)), lights = "Y", shade = false)
            
        }
        // Christmas Eve: Santa's sleigh crosses the sky, the reindeer's nose glows
        if (e.contains("santa")) {
            val k = now % 45_000L
            if (k < 16_000) {
                val f = k / 16_000.0; val x = (f * (cols + 22) - 21).roundToInt()
                val y = (22 * u + 4 * sin(f * PI * 2)).roundToInt()
                sprite(x, y, if ((now / 220) % 2 == 0L) santaArt else santaArt2, mapOf('a' to c("#C8AA80"), 'W' to c("#F4F1E6"), 'R' to c("#C8342A"), 'l' to c("#8A6A4A"), 'D' to c("#96683E"), 'N' to c("#FF3A2C"), 'G' to c("#D9A441")),
                    lights = "NG", shade = false)
                for (j in 1..12) { val rr = Random(now / 120 + j * 7L); g.dot(cx(x - j), cx(y + 3 + rr.nextInt(3) - j / 5), rd * (.75f - j * .04f), c("#FFE8A8"), 190 - j * 14) }       // glitter trail
            }
        }
        // rare guests: a few seconds now and then, decided by the clock so every phone sees the same
        val slot = now / 1_800_000L; val rnd = Random(slot * 977 + d.place)
        val at = (rnd.nextDouble() * 1_700_000).toLong(); val k = if (forceRareAt >= 0) forceRareAt else now % 1_800_000L - at
        val lucky = forceRareAt >= 0 || rnd.nextDouble() < .55
        if (lucky && k in 0..12_000) when (d.place) {
            Place.ST_MORITZ -> if (d.night) {
                // a UFO hovers over the hill, beams down, and zips off
                val x = if (k < 9_000) 34 + (3 * sin(k / 900.0)).roundToInt() else 34 + ((k - 9_000) / 40).toInt()
                val y = if (k < 1_500) 58 - ((1_500 - k) / 30).toInt() else if (k < 9_000) 58 + (sin(k / 600.0)).roundToInt() else 58 - ((k - 9_000) / 60).toInt()
                if (k in 3_000..8_000) for (j in 4..28) for (w in -(1 + j / 5)..(1 + j / 5)) g.dot(cx(x + 4 + w), cx(y + j), rd * 1.15f, c("#9AF2C0"), 120 - j * 3)
                sprite(x, y, ufoArt, mapOf('g' to c("#9AF2C0"), 's' to c("#8A9AA6"), 'L' to if ((now / 200) % 2 == 0L) c("#FF4A3C") else c("#FFD27A")), lights = "gL", shade = false)
            } else if (d.lakeState == 0) {
                // something long-necked surfaces in the lake for a moment
                val up = (if (k < 2_000) k / 330 else if (k > 10_000) (12_000 - k) / 330 else 6).toInt().coerceIn(0, 6)
                val art = nessieArt.take(up).toTypedArray()                        // the head comes up first
                if (art.isNotEmpty()) sprite(66 - (k / 900).toInt(), d.shoreRow + 58 - art.size, art, mapOf('n' to c("#6FA07C"), 'k' to c("#F4F1E6")))
            }
            Place.RIVIERA -> {
                // dolphins leap out of the bay
                for (i in 0 until 3) {
                    val kk = k - i * 600L; if (kk < 0) continue
                    val hop = kk / 2_600; val f = (kk % 2_600) / 1_500.0; if (f > 1) continue
                    val x = 18 + i * 12 + (hop * 16).toInt() + (f * 10).roundToInt(); val y = d.laneTop + 22 + i * 3 - (9 * sin(f * PI)).roundToInt()
                    val art = if (f < .36) dolphinUp else if (f < .64) dolphinTop else dolphinDown
                    // only what is above the water shows
                    val line = d.laneTop + 22 + i * 3
                    val vis = art.take((line - y + 1).coerceIn(0, art.size)).toTypedArray()
                    if (vis.isNotEmpty()) sprite(x, y, vis, mapOf('d' to c("#8AA0AE")))
                    if (f < .2 || f > .8) for (sx in -1..5) if ((sx + (now / 90).toInt()) % 2 == 0) cell(x + sx, line - (sx and 1), IVORY, 150)
                }
            }
            Place.BERGSEE -> if (d.night) {
                // a dragon flies past the peak and spits fire
                val f = k / 12_000.0; val x = (f * (cols + 16) - 12).roundToInt(); val y = (28 + 5 * sin(f * 9)).roundToInt()
                sprite(x, y, if ((now / 260) % 2 == 0L) dragonA else dragonB, mapOf('b' to c("#3E8A62"), 'v' to c("#C8643A"), 'h' to c("#4E9E70"), 'e' to c("#FFD24A"), 't' to c("#2F6A4A"), 'l' to c("#2F6A4A")), lights = "e", shade = false)
                if (k in 4_500..7_000) for (j in 1..9) { val rr = Random(now / 70 * 13 + j); val w = j / 3; for (q in -w..w) if (rr.nextInt(4) > 0) cell(x + 9 + j, y + 2 + q + j / 4, c(listOf("#FFE08A", "#FFA63A", "#FF6A2A")[min(2, j / 3)]), 250 - j * 14, light = true) }
            } else if (d.lakeState == 0) {
                val up = (if (k < 2_000) k / 330 else if (k > 10_000) (12_000 - k) / 330 else 6).toInt().coerceIn(0, 6); val art = nessieArt.take(up).toTypedArray()
                if (art.isNotEmpty()) sprite(28 - (k / 900).toInt(), d.shoreRow + 34 - art.size, art, mapOf('n' to c("#4E8E6A"), 'k' to c("#F4F1E6")))
            }
            Place.NYHAVN -> {
                // a Viking ship with a striped sail rows through the harbour
                val f = k / 12_000.0; val x = (f * (cols + 18) - 16).roundToInt(); val y = d.laneBottom + 6
                sprite(x, y, arrayOf(".......m........", "...rwrwrwrwr....", "...rwrwrwrwr....", "...rwrwrwrwr..DD", "...rwrwrwrwr..D.", "....wrwrwrw...D.", "D......m.....DD.", ".D.....m.....D..", ".DsosososososD..", "..ooooooooooo...", if ((now / 400) % 2 == 0L) "..q..q..q..q...." else ".q..q..q..q....."),
                    mapOf('q' to c("#A8875A"), 'm' to c("#8A7050"), 'r' to c("#B8322A"), 'w' to c("#EDE8D5"), 'D' to c("#6A4428"), 's' to c("#D9A441"), 'o' to c("#5A3A22")))
            }
        }
        // a yeti strolls across the snowy hill on winter nights, very rarely
        if (e.contains("yeti") && d.place == Place.ST_MORITZ) {
            val ys = now / 2_700_000L; val yr = Random(ys * 31 + 5); val ya = (yr.nextDouble() * 2_600_000).toLong(); val yk = if (forceRareAt >= 0) forceRareAt else now % 2_700_000L - ya
            if ((forceRareAt >= 0 || yr.nextDouble() < .5) && yk in 0..14_000) {
                val x = 4 + (yk / 700).toInt(); val y = 90 - (yk / 1_100).toInt()
                sprite(x, y, if ((now / 300) % 2 == 0L) yetiA else yetiB, mapOf('w' to c("#A8C4DC"), 'k' to c("#101820")), shade = false)
            }
        }
    }

    /** What a tap leaves: a ripple on the water, a falling star from the sky, a firework after a double tap. */
    private fun tapped(d: SceneDyn, now: Long, bw: Int) {
        val tNow = (now % 10_000_000L).toFloat()
        val it = taps.iterator()
        while (it.hasNext()) {
            val tp = it.next(); var age = (tNow - tp[2]); if (age < 0) age += 10_000_000f
            if (age > 2_500f) { it.remove(); continue }
            when (tp[3].toInt()) {
                0 -> for (k in 0..2) { val a = age - k * 350; if (a < 0 || a > 1_500) continue
                    g.ring(tp[0], tp[1], rd * (1 + a / 1500f * 8), rd * .3f, if (d.lakeState == 2) Px.mul(IVORY, dimF) else c("#B8D8E0"), (160 * (1 - a / 1500f)).toInt()) }
                1 -> star(tp[0].toDouble(), tp[1].toDouble(), age.toLong(), tp[0] < bw / 2, .5)
                3 -> { bursts += floatArrayOf((tp[0] / pp).coerceIn(4f, gridCols - 4f), (tp[1] / pp).coerceIn(8f, d.shoreRow - 20f), ((now - 800) % 1_000_000L).toFloat(), (now % 5).toFloat(), (now % 628) / 100f)
                    tp[3] = 4f }
            }
        }
    }
}
