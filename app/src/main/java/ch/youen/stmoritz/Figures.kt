package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * People, animals and vehicles of the two St. Moritz pictures, drawn in dots of half the size and with joints: legs
 * gallop, arms swing, poles are planted. All lengths are in half cells, x forward, y down, 0 is the ground.
 */
internal class Figures(private val m: Motion) {
    private val w = 128; private val h = 72; private val ox = 64; private val oy = 64
    private val buf = IntArray(w * h); private val lit = BooleanArray(w * h)
    private var x0 = w; private var x1 = -1; private var y0 = h; private var y1 = -1
    var sc = 1.0

    private fun c(s: String) = Px.hx(s)
    private fun raw(x: Int, y: Int, v: Int, light: Boolean) {
        val a = x + ox; val b = y + oy; if (a !in 0 until w || b !in 0 until h) return
        buf[b * w + a] = v or (0xFF shl 24); lit[b * w + a] = light; if (a < x0) x0 = a; if (a > x1) x1 = a; if (b < y0) y0 = b; if (b > y1) y1 = b
    }
    fun set(x: Double, y: Double, v: Int, light: Boolean = false) = raw((x * sc).roundToInt(), (y * sc).roundToInt(), v, light)
    fun line(ax: Double, ay: Double, bx: Double, by: Double, v: Int, thick: Double = 1.0) {
        val n = ceil(max(abs(bx - ax), abs(by - ay)) * sc * 1.5).toInt().coerceAtLeast(1); val t = max(1, (thick * sc).roundToInt())
        for (i in 0..n) { val x = ((ax + (bx - ax) * i / n) * sc).roundToInt(); val y = ((ay + (by - ay) * i / n) * sc).roundToInt(); for (q in 0 until t) for (p in 0 until t) raw(x + p - t / 2, y + q - t / 2, v, false) }
    }
    fun art(x: Int, y: Int, lines: Array<String>, pal: Map<Char, Int>, lights: String = "") { for ((i, l) in lines.withIndex()) for ((j, ch) in l.withIndex()) raw(x + j, y + i - lines.size + 1, pal[ch] ?: continue, ch in lights) }

    /** Puts the figure into the picture: its origin at half column x, half row y. */
    fun stamp(x: Double, y: Int, right: Boolean, alpha: Int = 255, clip: IntRange = -400..4000, mirrorAt: Long = -1L) {
        val px = x.roundToInt(); val s = if (right) 1 else -1
        for (b in y0..y1) for (a in x0..x1) {
            val v = buf[b * w + a]; if (v == 0) continue; val col = px + s * (a - ox); val row = y + b - oy; if (col !in clip) continue
            m.small(col, row, if (lit[b * w + a]) v else m.shaded(v), alpha)
            if (mirrorAt >= 0) {
                // upside down in the water, broken by the ripples
                val k = oy - b; if (k < 0 || (k * 5 + (mirrorAt / 260).toInt()) % 6 == 0) continue
                val q = col + (sin(mirrorAt / 430.0 + k * .8) * (.5 + k * .07)).roundToInt(); if (!m.isLand(Math.floorDiv(q, 2), Math.floorDiv(y + 1 + k, 2))) m.small(q, y + 1 + k, m.shaded(Px.mul(v, .86)), (150 - k * 4).coerceAtLeast(26))
            }
        }
        clear()
    }
    fun clear() { if (x1 >= x0) for (b in y0..y1) for (a in x0..x1) { buf[b * w + a] = 0; lit[b * w + a] = false }; x0 = w; x1 = -1; y0 = h; y1 = -1; sc = 1.0 }

    /** Snow or spray thrown up behind something that moves: x, y of its source, dir the way it flies. */
    fun spray(x: Double, y: Double, dir: Int, t: Long, n: Int, high: Double, seed: Int, v: Int = Px.hx("#FBFDFF"), alpha: Int = 215) {
        for (j in 0 until n) { val born = t / 70 - j; val r = Random(born * 7919 + seed * 131L); r.nextInt(); val age = j / n.toDouble()
            m.g.dot(((x + dir * (j * .95 + r.nextDouble() * 1.6)) * m.pp / 2).toFloat(), ((y - high * sin(age * PI * .8) * (.35 + .65 * r.nextDouble())) * m.pp / 2).toFloat(), m.pp * (.20f + .16f * age.toFloat()), m.shaded(v), (alpha * (1 - age).pow(.8)).toInt()) }
    }

    // ---------- animals ----------
    /** A horse; ph is its stride. gallop: both hind legs, then both fore legs; else the diagonal pairs of a trot. */
    fun horse(ph: Double, coat: Int, gallop: Boolean, saddle: Int? = null, antlers: Boolean = false, bells: Boolean = false) {
        val dark = Px.mul(coat, .62); val lite = Px.mul(coat, 1.16); val bob = if (gallop) .9 * sin(ph + .6) else .4 * sin(ph * 2); val amp = if (gallop) .95 else .52; val top = -9.2 + bob
        val off = if (gallop) doubleArrayOf(.55, 3.25, 0.0, 2.65) else doubleArrayOf(PI, 0.0, 0.0, PI); val hips = doubleArrayOf(-4.2, 4.0, -4.6, 3.6)
        fun leg(i: Int, v: Int) {
            val a = amp * sin(ph + off[i]); val lift = max(0.0, cos(ph + off[i])) * (if (gallop) 1.25 else .9); val hx = hips[i]; val hy = top + 2.0
            val kx = hx + 3.7 * sin(a); val ky = hy + 3.7 * cos(a); val fx = kx + 4.0 * sin(a - lift); val fy = min(0.0, ky + 4.0 * cos(a - lift))
            line(hx, hy, kx, ky, v, 1.7); line(kx, ky, fx, fy, v); set(fx + .6, fy, c("#1E1814"))
        }
        leg(0, dark); leg(1, dark)
        val wag = sin(ph) * .9; if (!antlers) { line(-5.6, top - .8, -8.4, top + .2 + wag, dark, 1.6); line(-8.4, top + .2 + wag, -10.6, top + 2.2 + wag, dark) } else line(-5.4, top - 1.0, -6.6, top - 1.6, c("#F0E8DC"))
        for (yy in -3..3) for (xx in -7..7) { val q = (xx / 6.4).pow(2) + ((yy + (if (xx < -2) .3 else 0.0)) / 2.9).pow(2); if (q < 1) set(xx.toDouble(), top + yy, if (yy <= -2) lite else if (yy >= 2) dark else coat) }
        // neck and head stretch forward in the gallop
        val nx = if (gallop) 9.0 else 7.6; val ny = top - (if (gallop) 4.2 else 5.6) + .5 * sin(ph + 1.5)
        line(4.6, top - .6, nx, ny, coat, 2.8); line(4.2, top - 2.6, nx - 1.2, ny - 1.0, dark); line(nx, ny, nx + 3.0, ny + 1.9, coat, 1.9); set(nx + 3.4, ny + 2.2, dark); set(nx - .4, ny - 1.6, dark)
        if (antlers) { line(nx - .6, ny - 1.4, nx - 2.4, ny - 5.0, c("#D8BC90")); line(nx - 1.6, ny - 3.2, nx + .8, ny - 4.8, c("#D8BC90")) }
        if (saddle != null) for (xx in -3..0) for (yy in -2..0) set(xx.toDouble(), top + yy, if (yy == 0) Px.mul(saddle, .82) else saddle)
        if (bells) for (k in 0..2) set(4.4 + k * .7, top - .4 + k, c("#E8B94A"))
        leg(2, coat); leg(3, coat)
    }
    private fun jockey(ph: Double, silk: Int, cap: Int) {
        val y = -9.2 + .9 * sin(ph + .6) - 2.6; val d = .5 * sin(ph + 2.0)
        line(-.2, y - 1.2, 2.6, y + .6, c("#F4F2EA"), 1.4); line(2.4, y + .6, 1.2, y + 2.8, c("#1C1A1A"), 1.3)
        line(-.6, y - 2.0, 3.6, y - 4.0 + d, silk, 2.4); line(3.4, y - 3.4 + d, 6.6, y - 1.6, Px.mul(silk, .86)); for (p in 0..1) for (q in 0..1) set(5.2 + p, y - 5.4 + q + d, cap); set(6.4, y - 4.0 + d, c("#E2B48E"))
    }
    private val coats = listOf("#8A5630", "#4A3022", "#A8703C", "#6A4028", "#3A2A24", "#B8B0A6"); private val silks = listOf("#F2B92E", "#E0382E", "#2F72D8", "#F6F3EA", "#2FA452", "#9A54DC")

    private var lap: DoubleArray? = null; private var lapOf = 0.0
    /** The angle on the oval after the share f of a lap, at an even pace: a plain angle would bunch the field in the bends. */
    private fun angle(f: Double, ax: Double, ay: Double): Double {
        val n = 360; val key = ax * 1000 + ay
        val l = lap?.takeIf { lapOf == key } ?: DoubleArray(n + 1).also { q -> for (k in 1..n) { val a = (k - .5) * 2 * PI / n; q[k] = q[k - 1] + hypot(ax * sin(a), ay * 1.7 * cos(a)) }; lap = q; lapOf = key }
        val want = (f - floor(f)) * l[n]; var lo = 0; var hi = n; while (hi - lo > 1) { val mid = (lo + hi) / 2; if (l[mid] <= want) lo = mid else hi = mid }
        return (lo + (want - l[lo]) / (l[hi] - l[lo])) * 2 * PI / n
    }

    /** White Turf: a race on the snow of the lake, by turns with jockeys and as skikjöring, where the horse pulls a rider on skis. */
    fun race(d: SceneDyn, now: Long, t: Long, view: Double) {
        val (tx, ty, ax, ay) = d.track.toList(); val kjoring = (now / 600_000) % 2 == 1L; val rail = c("#8E5A48")
        // the railing around the course, spectators and tents on the side of the town
        fun fence(out: Double, front: Boolean) { val n = ((ax + out) * 6).toInt(); for (k in 0 until n) { val a = k * 2 * PI / n; if ((sin(a) > 0) != front) continue; val x = ((tx + (ax + out) * cos(a)) * 2).roundToInt(); val y = ((ty + (ay + out * .8) * sin(a)) * 2).roundToInt(); m.small(x, y - 2, m.shaded(rail), 235); if (k % 7 == 0) { m.small(x, y - 1, m.shaded(rail), 235); m.small(x, y, m.shaded(rail), 235) } } }
        val back = ((ty - ay - 4.6) * 2).roundToInt()
        for (k in 0 until 4) { val x = ((tx - ax * .82 + k * ax * .24) * 2).roundToInt(); for (q in 0..5) for (p in -q..q) m.small(x + p, back - 9 + q, m.shaded(if (p == q || p == -q) c("#C6D0D8") else if ((p + 40) / 3 % 2 == 0) c("#FFFFFF") else c("#E8ECF0")), 255); for (q in 0..2) for (p in -5..5) m.small(x + p, back - 3 + q, m.shaded(if (abs(p) < 2) c("#8496A4") else c("#EEF1F4")), 255); m.small(x, back - 10, m.shaded(c("#D83A2E")), 255); m.small(x + 1, back - 10, m.shaded(c("#D83A2E")), 255) }
        val crowd = (ax * .92).toInt(); for (k in 0 until crowd) { val r = Random(k * 379L); r.nextInt(); val x = ((tx - ax * .9 + k * 1.95 + r.nextDouble()) * 2).roundToInt(); val y = back + 1 + r.nextInt(3) - (if (((now / 260 + k * 5) % 9) < 2) 1 else 0); val v = m.shaded(c(listOf("#C8382E", "#2A2E38", "#3A62A8", "#E8E2D2", "#4A3A2E", "#D89A34", "#1E1E24")[r.nextInt(7)]))
            m.small(x, y - 3, m.shaded(c("#DDAE8A")), 255); m.small(x, y - 2, v, 255); m.small(x, y - 1, v, 255); if (r.nextInt(3) > 0) { m.small(x + 1, y - 2, v, 255); m.small(x + 1, y - 1, v, 255) }; m.small(x, y, m.shaded(c("#24242A")), 255) }
        fence(3.4, false); fence(-3.4, false)
        val n = if (kjoring) 4 else 6; val size0 = view * (if (ax < 40) .78 else 1.0); val gap = (if (kjoring) 25.0 else 13.0) * size0 / (ax * 4.4)
        val field = (0 until n).map { i -> i to angle(t / (if (kjoring) 25_000.0 else 21_000.0) * 40 / (30 + ax * .35) - i * gap * (1 + .12 * sin(t / 3900.0 + i * 1.7)) - (if (i % 2 == 1) .012 else 0.0), ax, ay) }.sortedBy { sin(it.second) + (it.first % 2) * .04 }
        for ((i, a) in field) {
            val s = sin(a); val right = s <= 0; val dir = if (right) -1 else 1; val size = size0 * (1 + .10 * s); val ph = t * 2 * PI / 430.0 + i * 1.3
            val wide = if (i % 2 == 0) .99 else .94; val x = (tx + ax * wide * cos(a)) * 2; val y = ((ty + ay * wide * s) * 2).roundToInt() + 1
            spray(x + dir * 7 * size, y.toDouble(), dir, t + i * 37L, 11, 6.5 * size, i)
            sc = size; horse(ph, c(coats[i]), true, if (kjoring) null else c("#F6F4EE")); if (!kjoring) jockey(ph, c(silks[i]), c(silks[(i + 2) % 6]))
            else {
                // long reins to the rider, who leans back on his skis
                val sway = 1.0 * sin(t / 700.0 + i); val sx = -19.0; val v = c(silks[i]); line(-5.0, -9.5, sx + 3.4, -7.6, c("#3A2A20")); line(-5.0, -8.0, sx + 3.4, -6.6, c("#3A2A20"))
                line(sx - 4.0, 0.0, sx + 6.0, 0.0, c("#2A5AB8")); set(sx + 6.8, -.9, c("#2A5AB8")); line(sx + .8, -.6, sx + 1.4, -3.0, c("#22242C"), 1.5); line(sx + 1.4, -3.0, sx - 1.2 + sway * .3, -5.4, c("#22242C"), 1.7)
                line(sx - 1.2 + sway * .3, -5.6, sx - .4 + sway * .4, -9.0, v, 2.2); line(sx - .2, -8.6, sx + 3.4, -7.4, Px.mul(v, .84)); for (p in 0..1) for (q in 0..1) set(sx - .4 + p + sway * .4, -11.6 + q, c(silks[(i + 3) % 6])); set(sx + 1.0, -10.4, c("#E2B48E"))
            }
            stamp(x, y, right)
            if (kjoring) spray(x + dir * 23 * size, y.toDouble(), dir, t + i * 91L, 7, 3.5, i + 9)
        }
        fence(-3.4, true); fence(3.4, true)
    }

    // ---------- people ----------
    /** An ice skater: glides on one leg, the other pushes away behind, the arms swing against it. */
    fun skater(ph: Double, jacket: Int, trousers: Int, scarf: Int, style: Int) {
        val s = sin(ph); val push = abs(s).pow(.7); val lean = 1.0 + .5 * push; val dip = .5 * push
        if (style == 1) {          // a pirouette: the arms open and close, a leg is drawn up
            val o = cos(ph * 5.0) * (1.2 + 2.0 * (.5 + .5 * sin(ph * .8))); line(0.0, -.4, 0.0, -4.8, trousers, 1.4); line(0.0, -4.4, o * .5, -2.4, trousers); line(0.0, -5.2, 0.0, -8.2, jacket, 2.0); line(-o, -8.0, o, -8.0, jacket); set(0.0, -10.2, c("#E2B48E")); set(0.0, -11.0, scarf); set(1.0, -11.0, scarf); set(0.0, 0.0, c("#C8D4DC")); return
        }
        val back = -2.6 - 2.4 * push; line(0.2, -4.8 + dip, .5, -.8, trousers, 1.3); line(0.0, -4.8 + dip, back * .55, -2.6, trousers, 1.2); line(back * .55, -2.6, back, -1.0 - .8 * push, trousers)
        line(-.4, 0.0, 1.8, 0.0, c("#5A6A78")); line(back - .8, -.4 - .9 * push, back + .6, -.3 - .9 * push, c("#5A6A78"))
        line(.2, -5.2 + dip, lean, -8.4 + dip, jacket, 2.1)
        if (style == 2) { line(lean - .2, -7.8 + dip, -1.4, -6.0 + dip, Px.mul(jacket, .84)) } else { line(lean, -7.8 + dip, lean + 2.6 * s, -6.0 + dip, Px.mul(jacket, .82)); line(lean, -7.8 + dip, lean - 2.8 * s, -6.2 + dip, jacket) }
        set(lean + .6, -9.9 + dip, c("#E2B48E")); set(lean + .1, -10.8 + dip, scarf); set(lean + 1.0, -10.8 + dip, scarf); set(lean, -8.9 + dip, scarf); line(lean - .8, -8.8 + dip, lean - 2.6, -8.4 + dip + .6 * sin(ph * 3), scarf)
    }
    /** A cross country skier in the skating step: the body falls over the gliding ski while both poles push. */
    fun skier(ph: Double, suit: Int, hat: Int, bib: Boolean) {
        val k = .5 + .5 * cos(ph * 2); val bend = 1.4 + 1.6 * (1 - k); val dip = .8 * (1 - k); val dark = c("#23242C"); val ski = Px.mul(hat, .9)
        line(-3.6, 0.0, 4.2, 0.0, ski); set(4.9, -.6, ski); val up = .7 + 1.2 * k; line(-5.4, -up, 1.0, -up * .3, Px.mul(ski, .72))
        line(0.0, -4.8 + dip, .8, -2.6, dark, 1.4); line(.8, -2.6, .4, -.8, dark); line(-.2, -4.8 + dip, -2.0, -2.8, dark, 1.2); line(-2.0, -2.8, -2.6, -up - .4, dark)
        val sx = bend; val sy = -8.4 + dip * 1.3; line(0.0, -5.2 + dip, sx, sy, suit, 2.1); if (bib) { set(sx * .5, -6.8 + dip, c("#FAFAF6")); set(sx * .5 + 1, -6.8 + dip, c("#FAFAF6")) }
        // the hands: high in front, then pressed down and back
        val hx = sx + 3.0 * k - 3.2 * (1 - k); val hy = sy + 1.0 + 2.6 * (1 - k); line(sx, sy + .4, hx, hy, Px.mul(suit, .82)); line(hx, hy, hx - 2.2 - 2.4 * (1 - k), if (k > .75) -1.6 else 0.0, c("#4A4E58"))
        set(sx + 1.0, sy - 1.3, c("#E2B48E")); set(sx + .4, sy - 2.2, hat); set(sx + 1.3, sy - 2.2, hat)
    }
    private val bright = listOf("#E23A30", "#2F78DA", "#F0AE2C", "#2FA35A", "#8E4CD0", "#F07AA8", "#18A0B0")

    fun skaters(d: SceneDyn, t: Long, view: Double) {
        val cols = d.cols; val trousers = listOf("#24262E", "#3A4A6A", "#4A3A34")
        for (i in listOf(0, 1, 2, 3, 4, 5)) {
            val sz = view * (.80 + .05 * i); sc = sz
            if (i == 5) { val x = cols * .60; skater(t / 420.0, c("#D8408A"), c("#2A2A38"), c("#F4EEE2"), 1); stamp(x * 2, ((d.shoreRow + 24) * 2), true); continue }
            val a = t / (5200.0 + i * 500) * (if (i % 2 == 0) 1 else -1) + i * 1.3; val x = cols * (.18 + .16 * i) + (cols * .11 + i) * cos(a); val y = d.shoreRow + 10 + i * 4.2 + 2.8 * sin(a); val right = sin(a) * (if (i % 2 == 0) 1 else -1) < 0
            skater(t / 330.0 + i, c(bright[i]), c(trousers[i % 3]), c(bright[(i + 3) % 7]), if (i == 3) 2 else 0); stamp(x * 2, (y * 2).roundToInt(), right)
        }
    }
    fun skiers(d: SceneDyn, t: Long, marathon: Boolean, view: Double) {
        val cols = d.cols; val n = if (marathon) 34 else 3
        val pack = (0 until n).map { i -> val q = Random(i * 7331L); q.nextInt(); Triple(i, d.shoreRow + (if (marathon) 12 + q.nextInt(26) else 17 + i * 5).toDouble(), 15_000.0 * (cols / 100.0).pow(.7) + q.nextInt(6_000)) }.sortedBy { it.second }
        for ((i, y, speed) in pack) { val f = ((t + i * i * 1_370L + i * 2_650L) % speed.toLong()) / speed; val x = f * (cols + 12) - 6; sc = view * (.78 + (y - d.shoreRow) * .006); skier(t / 210.0 + i * 1.7, c(bright[(i * i + i / 3) % 7]), c(bright[(i * 3 + 2) % 7]), marathon); stamp(x * 2, (y * 2).roundToInt(), true) }
    }
    /** Alpine skiers carve down the run in the daytime. */
    fun piste(d: SceneDyn, now: Long) {
        val run = d.run; if (run.size < 2) return
        for (i in 0 until 6) {
            val time = 24_000L + i * 3_100L; val k = (now + i * 9_700L) % (time + 7_000L + i * 1_300L); if (k > time) continue
            val f = k / time.toDouble() * (run.size - 1); val j = f.toInt().coerceAtMost(run.size - 2); val q = f - j; val turn = sin(now / 620.0 + i * 1.9)
            val y = ((run[j][0] + (run[j + 1][0] - run[j][0]) * q) * 2).roundToInt(); val x = ((run[j][1] + (run[j + 1][1] - run[j][1]) * q) * 2 + 2.6 * turn).roundToInt(); val lean = cos(now / 620.0 + i * 1.9); val s = if (lean > 0) 1 else -1
            for (p in -1..1) m.small(x + p, y, m.shaded(c("#2A2C34")), 230); m.small(x, y - 1, m.shaded(c("#2A2C34")), 255); m.small(x + (if (abs(lean) > .6) s else 0), y - 2, m.shaded(c(bright[i])), 255); m.small(x + (if (abs(lean) > .6) s else 0), y - 3, m.shaded(c(bright[(i + 2) % 7])), 255)
            if (abs(turn) > .7) { val r = Random(now / 80 + i); r.nextInt(); for (p in 0..2) m.g.dot((x + (if (turn > 0) 1 else -1) * (1 + p) + .5f) * m.pp / 2, (y - r.nextInt(2) + .5f) * m.pp / 2, m.pp * .22f, m.shaded(c("#FFFFFF")), 190 - p * 50) }
        }
    }

    // ---------- boats ----------
    /** A sloop: mainsail with seams and a full leech, jib, crew in the cockpit; rock is its slow roll. */
    private fun sloop(hull: Int, jib: Int, rock: Double, flutter: Double) {
        val sail = c("#F8F5EC")
        for (y in -23..-6) { val q = (y + 23) / 17.0; val wide = 9.2 * q + 1.5 * sin(q * PI) + .35 * sin(flutter + y * .5); for (x in 0..wide.roundToInt()) set(-x - .6 - y * rock * .0 + y * -rock, y.toDouble(), Px.mul(sail, (if ((y + 40) % 5 == 0) .88 else 1.0) * (1.0 - .16 * (x / 10.0).pow(2)))) }
        for (y in -19..-4) { val q = (y + 19) / 15.0; for (x in 1..(1 + 7.4 * q).roundToInt()) set(x + .6 + y * -rock, y.toDouble(), Px.mul(jib, .98 - .16 * (1 - x / 9.0))) }
        line(24 * rock, -24.0, 0.0, -2.0, c("#8E8472")); line(-9.4, -4.8, 0.0, -5.0, c("#8E8472")); set(24 * rock - 1, -24.0, c("#E03A2E"))
        for ((x, v) in listOf(-7.0 to "#E0453A", -4.6 to "#2F6CC8")) { line(x, -3.0, x, -3.8, c(v), 1.6); set(x, -5.6, c("#D8A880")) }
        for (x in -9..11) set(x.toDouble(), -2.2 - (if (x > 8) .8 else 0.0), c("#FAF8F0")); for (x in -9..10) set(x.toDouble(), -1.0, hull); for (x in -8..8) set(x.toDouble(), 0.0, Px.mul(hull, .72))
    }
    private fun wake(x: Double, y: Int, right: Boolean, now: Long, len: Int, power: Double) {
        val dir = if (right) -1 else 1
        for (k in 0 until len) for (s in 0..1) { val q = k / len.toDouble(); val yy = y + 1 + s * (k * .14).roundToInt(); val xx = (x + dir * k).roundToInt(); if ((k + now / 130 * 1 + s * 2) % 4 == 0L || m.isLand(Math.floorDiv(xx, 2), Math.floorDiv(yy, 2))) continue; m.small(xx, yy, m.shaded(c("#F2F8F8")), (165 * power * (1 - q)).toInt()) }
    }
    fun boats(d: SceneDyn, now: Long, t: Long, view: Double) {
        val cols = d.cols; val rows = intArrayOf(9, 21, 43, 30); val size = doubleArrayOf(.58, .80, 1.05, .86)
        for (i in listOf(0, 1, 3, 2)) {
            val surf = i == 3; val speed = (if (surf) 26_000.0 else 90_000.0 + i * 20_000) * (cols / 100.0).pow(.4); val f = ((t + i * 37_000L) % speed.toLong()) / speed; val right = i % 2 == 0; val x = ((if (right) f else 1 - f) * (cols + 16) - 8) * 2; val z = view * size[i]
            val y = (d.shoreRow + rows[i]) * 2 + (if (sin(now / 900.0 + i * 2) > .55) 1 else 0); val dir = if (right) -1 else 1
            sc = z
            if (surf) {
                // the surfer hangs in the harness, the clear sail is stretched on its boom
                val g = .7 * sin(now / 760.0); line(-7.0, 0.0, 6.4, 0.0, c("#F2EEE2")); set(7.2, -.8, c("#E8502E")); line(1.0, -1.0, -1.6 + g, -17.0, c("#3A3E44"))
                for (yy in -17..-3) { val q = (yy + 17) / 14.0; val m0 = 1.0 + (-2.6 + g) * (1 - q); val wide = 7.6 * sin(min(1.0, q * 1.15) * PI * .62) * (1 - .35 * max(0.0, q - .8) * 5); for (xx in 0..wide.roundToInt()) set(m0 - xx, yy.toDouble(), Px.mul(c(if (yy < -13) "#F26A28" else if ((yy + 40) % 4 == 0) "#2A3A48" else if (xx > wide - 2) "#F2B02E" else "#BFE4E8"), 1.0)) }
                line(1.6, -7.6, -6.6, -7.2, c("#2A2E34")); val rx = -4.6 - .5 * g; line(-1.2, -.8, rx, -4.0, c("#1C2026"), 1.6); line(-4.4, -.8, rx, -4.0, c("#1C2026"), 1.4); line(rx, -4.2, rx - 1.4, -8.0, c("#2A62B8"), 2.0); line(rx - 1.0, -7.6, -2.0, -7.6, c("#D8A880")); set(rx - 1.2, -9.8, c("#D8A880")); set(rx - 1.8, -10.4, c("#4A3020"))
                stamp(x, y, right, mirrorAt = now); wake(x + dir * 8 * z, y, right, now, 26, 1.1); spray(x + dir * 7 * z, y + .5, dir, now, 8, 3.2 * z, 3, c("#F4FAFC"), 190)
            } else {
                sloop(c(listOf("#2F6FC0", "#9A5A30", "#B8322A")[i]), c(listOf("#F0E8D8", "#D8E4EA", "#E8573A")[i]), .02 * sin(now / 1700.0 + i), now / 420.0 + i); stamp(x, y, right, mirrorAt = now)
                wake(x + dir * 10 * z, y, right, now, (22 * z).toInt(), .8); for (k in 0..1) m.small((x - dir * (10.5 * z + k)).roundToInt(), y + 1, m.shaded(c("#F6FAFA")), 190 - k * 60)
            }
        }
    }

    // ---------- vehicles ----------
    private val coupe = arrayOf("......bbbbbb.....", "....bbwwbwwwb....", "...bbwwwbwwwwb...", "Tbbbbbbnnbbbbbbb.", "TbbbbbbnnbbbbbbbH", "bbbbbbbbbbbbbbbbb", ".bkkkbbbbbbbkkkb.", "..kck.......kck..")
    private val roadster = arrayOf(".......yy........", "......yys.w......", "......jjj.w......", "Tbbbbbbbbbbbbbb..", "TbbbbnnbbbbbbbbbH", "bbbbbnnbbbbbbbbbb", ".kkkkbbbbbbbkkkk.", ".kkck.......kkck.")
    /** The race of the classic cars on the ice: they drift through the bends and throw up snow. */
    fun iceRace(d: SceneDyn, t: Long, view: Double) {
        val (tx, ty, ax, ay) = d.track.toList(); val bodies = listOf("#C8302A", "#2C5CA8", "#E8E2D0", "#2A7A4E"); val clean = t / 50
        for ((a, i) in (0 until 4).map { angle(t / 23_000.0 - it * .25 + .02 * sin(t / 3100.0 + it), ax, ay) to it }.sortedBy { sin(it.first) }) {
            val right = sin(a) <= 0; val dir = if (right) -1 else 1; val x = (tx + ax * .93 * cos(a)) * 2; val y = ((ty + ay * .93 * sin(a)) * 2).roundToInt() + 2; val spin = if ((clean + i) % 2 == 0L) c("#B8BCC0") else c("#54585C"); val drift = abs(cos(a)) > .72
            spray(x + dir * 9, y.toDouble(), dir, t + i * 53L, if (drift) 17 else 10, if (drift) 10.0 else 5.0, i + 20)
            art(-8, 0, if (i % 2 == 0) roadster else coupe, mapOf('b' to c(bodies[i]), 'w' to c("#A8C4D0"), 'k' to c("#17181A"), 'c' to spin, 'n' to c("#FBFBF6"), 'y' to c("#6A4A2E"), 's' to c("#E2B48E"), 'j' to c("#8A6A3E"), 'T' to c("#FF3A2C"), 'H' to c("#FFF6D8")), if (d.night) "TH" else "")
            stamp(x, y, right)
            if (d.night) beam(x - dir * 9, y - 3, -dir, 15, 170)
        }
    }
    /** The cone of a headlamp, half cells. */
    fun beam(x: Double, y: Int, dir: Int, len: Int, alpha: Int) { for (k in 0 until len step 2) for (q in -(k / 7)..(k / 7 + 1)) m.g.dot(((x + dir * k + .5) * m.pp / 2).toFloat(), ((y + q + k * .12 + .5) * m.pp / 2).toFloat(), m.pp * .38f, c("#FFF2C4"), (alpha * (1 - k / len.toDouble()) * .55).toInt()) }

    private val car = arrayOf("...bbbb...", "..bwwbwwb.", "TbbbbbbbbH", "bbbbbbbbbb", ".kk....kk."); private val van = arrayOf("yyyyyyyyyyyyyyyy", "ywwywwywwywwywwx", "ywwywwywwywwywwx", "Tyyyyrryyyyyyyyy", "yyyyyyyyyyyyyyyH", ".kkk.......kkk..")
    private val tiny = arrayOf("..www..", "TbbbbbH", ".k...k.")
    fun roadCar(x: Double, y: Int, right: Boolean, kind: Int, body: Int, night: Boolean, clip: IntRange = -400..4000) {
        val a = when (kind) { 0 -> tiny; 1 -> car; else -> van }; val pal = mapOf('b' to body, 'w' to if (night && kind == 2) c("#FFE6A8") else c("#8FAAB4"), 'x' to c("#5A707A"), 'k' to c("#1A1B1E"), 'y' to c("#F2C21E"), 'r' to c("#C8302A"), 'T' to c("#FF3A2C"), 'H' to c("#FFF6D8"))
        art(-a[0].length / 2, 0, a, pal, if (night) (if (kind == 2) "THw" else "TH") else ""); stamp(x, y, right, clip = clip); val s = if (right) 1 else -1; val nose = x + s * (a[0].length / 2 + 1)
        if (night && nose.roundToInt() + s * 6 in clip) beam(nose, y - 1, s, if (kind == 0) 7 else 13, 120)
    }

    /** The red Allegra railcars of the Rhaetian Railway: grey roof with its gear, a dark band of windows, white lettering. */
    private fun allegra(cars: Int, len: Int): Array<String> {
        val out = Array(6) { StringBuilder() }
        for (n in 0 until cars) for (j in 0 until len) {
            val gap = j == len - 1 && n < cars - 1; val end = n == 0 && j < 2 || n == cars - 1 && j > len - 3; val tip = n == 0 && j == 0 || n == cars - 1 && j == len - 1; val door = j == 4 || j == len - 6; val post = j % 4 == 2
            out[0].append(if (gap || end) '.' else if (j % 7 in 2..4) 'a' else 's'); out[1].append(if (gap || tip) '.' else 's')
            out[2].append(if (gap) 'k' else if (tip) 'f' else if (end) 'f' else if (door) 'd' else if (post) 'p' else 'w'); out[3].append(if (gap) 'k' else if (end) 'f' else if (door) 'd' else if (post) 'p' else 'w')
            out[4].append(if (gap) 'k' else if (tip) (if (n == 0) 'B' else 'A') else if (door) 'd' else if (n == 1 && j in len / 2 - 2..len / 2 + 2 && j % 2 == 0) 'l' else 'r'); out[5].append(if (gap || tip) '.' else if (j % 9 in 2..4) 'k' else 'u')
        }
        return Array(6) { out[it].toString() }
    }
    private val long = allegra(5, 22); private val short = allegra(3, 18); val longLen get() = long[0].length; val shortLen get() = short[0].length
    /** x: its left end in half cells, y: the rail. */
    fun train(x: Double, y: Int, right: Boolean, five: Boolean, night: Boolean, clip: IntRange, snow: Boolean, now: Long, moving: Boolean) {
        val a = if (five) long else short; val lit = if (night) "wAB" else "AB"
        val pal = mapOf('s' to c("#9CA2A6"), 'a' to c("#6E757A"), 'f' to c("#20272C"), 'w' to if (night) c("#FFE2A6") else c("#34434C"), 'p' to c("#252C32"), 'd' to c("#A81E1C"), 'r' to c("#D92C24"), 'l' to c("#FFFFFF"), 'u' to c("#4A4E52"), 'k' to c("#1C1E20"), 'A' to c(if (right) "#FFF8E0" else "#FF3A2C"), 'B' to c(if (right) "#FF3A2C" else "#FFF8E0"))
        val px = x.roundToInt()
        for ((i, l) in a.withIndex()) for ((j, ch) in l.withIndex()) { val v = pal[ch] ?: continue; val col = px + j; if (col !in clip) continue; m.small(col, y - 5 + i, if (ch in lit) v else m.shaded(v), 255) }
        // the pantograph on the motor car that leads
        val p = px + (if (right) a[0].length - 24 else 20); if (p - 2 in clip && p + 3 in clip) for ((dx, dy) in listOf(0 to 0, 1 to 1, 2 to 2, 1 to 3, 0 to 3, 2 to 3, 3 to 3, -1 to 3)) m.small(p + dx, y - 6 - dy, m.shaded(c("#5A6066")), 255)
        if (snow && moving) { val tail = if (right) px else px + a[0].length; if (tail in clip) spray(tail.toDouble(), y.toDouble(), if (right) -1 else 1, now, 16, 5.0, 71) }
        val nose = if (right) px + a[0].length else px - 1; if (night && nose in clip) beam(nose.toDouble(), y - 1, if (right) 1 else -1, 18, 190)
    }

    private val cabin = arrayOf("...h...", "...h...", "..hhh..", ".rrrrr.", "rwwrwwr", "rwwrwwr", "rRRRRRr", ".rrrrr."); private val cabinSmall = arrayOf("..h..", "..h..", "rrrrr", "wwrww", "wwrww", "rrrrr")
    /** A cabin on its rope: x, y is the point of the rope it hangs from. */
    fun cabin(x: Double, y: Double, big: Boolean, night: Boolean, now: Long, n: Int, clip: IntRange = -400..4000) {
        val a = if (big) cabin else cabinSmall; val sway = .7 * sin(now / 1150.0 + n * 2)
        for ((i, l) in a.withIndex()) for ((j, ch) in l.withIndex()) { val v = when (ch) { 'h' -> c("#4A4E54"); 'w' -> if (night) c("#FFE4AC") else c("#CFE2EA"); 'r' -> c("#D6342A"); 'R' -> c("#F4F2EA"); else -> continue }; val col = (x + j - a[0].length / 2 + sway * i / a.size).roundToInt(); if (col in clip) m.small(col, (y + i).roundToInt(), if (night && ch == 'w') v else m.shaded(v), 255) }
        if (night) m.glow(Math.floorDiv(x.roundToInt(), 2), Math.floorDiv(y.roundToInt(), 2) + 2, 3.2, c("#FFE2A8"), 70)
    }
    private val groomer = arrayOf("...ry....", "..rrww...", "rrrrwwrr.", "gkkkkkkkb", "gkokokokb")
    /** The snow groomer: tracks turn, the beacon flashes, its lamps light the slope, behind it lies the fresh corduroy. */
    fun groomer(x: Double, y: Double, right: Boolean, now: Long) {
        art(-4, 0, groomer, mapOf('r' to c("#D8342A"), 'y' to c("#FFA020"), 'w' to c("#CFE6EE"), 'k' to c("#22252A"), 'o' to if ((now / 160) % 2 == 0L) c("#6A7076") else c("#33383C"), 'b' to c("#E8B93A"), 'g' to c("#5A6066")), "w"); stamp(x, y.roundToInt(), right)
        val s = if (right) 1 else -1; beam(x + s * 5, y.roundToInt() - 3, s, 12, 220); if ((now / 420) % 2 == 0L) m.glow(Math.floorDiv(x.roundToInt(), 2), Math.floorDiv(y.roundToInt(), 2) - 2, 3.0, c("#FFA020"), 100)
    }

    private val sleigh = arrayOf("...h..h..........", "..ccc.eee........", "..ccc.eee........", "RpppppppppR.....R", "RRqqqqqqqRR....RR", "RRRRRRRRRRRRRRRR.", ".RRRRRRRRRRRRR...", "..G....G....G....", "GGGGGGGGGGGGGGGG.", "...............G.")
    fun sleighRide(x: Double, y: Int, right: Boolean, now: Long, night: Boolean) {
        val s = if (right) 1 else -1; val b = if (sin(now / 210.0) > .4) 1 else 0
        art(-8, -b, sleigh, mapOf('h' to c("#E2B48E"), 'c' to c("#2A3A5A"), 'e' to c("#7A3A5A"), 'p' to c("#5A7A4E"), 'q' to c("#4A6840"), 'R' to c("#B82A24"), 'G' to c("#E0AE3E"))); stamp(x, y, right)
        for (k in 8..14) m.small((x + s * k).roundToInt(), y - 4, m.shaded(c("#5A3A24")), 255)
        sc = .82; horse(now * 2 * PI / 640.0, c("#7A4C2C"), false, bells = true); stamp(x + s * 19, y, right)
        spray(x - s * 8, y.toDouble(), -s, now, 6, 2.0, 5); if (night) { m.small((x + s * 9).roundToInt(), y - 7, c("#FFD88A"), 255); m.glow(Math.floorDiv((x + s * 9).roundToInt(), 2), Math.floorDiv(y - 7, 2), 3.4, c("#FFC46A"), 100) }
    }
    private val santa = arrayOf(".....R...........", "....RRW..........", "....WWs..........", "...RRRWW.........", "bbRRRRRWs........", "bbbRRRRR.......G.", "RRRRRRRRRRR...RG.", "RRRRRRRRRRRRRRRR.", ".RRRRRRRRRRRRRR..", "..G....G....G....", "GGGGGGGGGGGGGGGGG")
    /** Santa: a full sleigh and three reindeer at the gallop, the first with the red nose. */
    fun santaRide(x: Double, y: Double, now: Long) {
        for (n in 0 until 3) { val px = x + 22 + n * 15; val py = (y - n * 2.0 + 1.6 * sin(now / 420.0 + n)).roundToInt(); for (k in 0..14) m.small((px - 14 + k).roundToInt(), py - 5, c("#B8894A"), 210); sc = .72; horse(now * 2 * PI / 520.0 + n * .9, c("#F0B880"), true, antlers = true); stamp(px, py, true, 255); if (n == 2) { m.small((px + 9).roundToInt(), py - 8, c("#FF3A2C"), 255); m.glow(Math.floorDiv((px + 9).roundToInt(), 2), Math.floorDiv(py - 8, 2), 2.8, c("#FF4A3A"), 130) } }
        art(-8, 0, santa, mapOf('R' to c("#D0342A"), 'W' to c("#FAF8F2"), 's' to c("#E2B48E"), 'b' to c("#8A5A34"), 'G' to c("#E8B94A")), "RWsbG"); stamp(x, y.roundToInt() + 2, true)
    }
}
