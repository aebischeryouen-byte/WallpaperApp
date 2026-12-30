package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/** Draws the movers and effects that a place of [Spots] has asked for. */
internal class PlacesMotion(private val m: Motion) {
    fun draw(d: SceneDyn, now: Long, live: Boolean) = with(m) {
        if (!live) { for (f in d.effects) if (f.kind == "clock") clock(d, f, now, false) else if (f.kind == "gear" || f.kind == "balance") effect(d, f, now); return@with }
        if (d.lakeState < 1) shimmer(d, now)
        for (f in d.effects) if (f.kind !in FRONT) effect(d, f, now)
        for ((i, v) in d.movers.withIndex()) mover(d, v, i, now)
        for (f in d.effects) if (f.kind in FRONT) effect(d, f, now)
    }

    private fun Motion.mover(d: SceneDyn, v: Mover, n: Int, now: Long) {
        if (d.night && !v.night || !d.night && !v.day || d.temp < v.warm || v.dry && d.precip != 0 || v.floats && !v.night && d.storm) return
        val w = v.art.maxOf { it.length }; val q = now + v.offset + n * 1_237L; val round = v.ms + v.pause; val k = q % round; if (k > v.ms) return
        val right = v.oneWay || (q / round) % 2 == 0L; val f = (k / v.ms.toDouble()).let { if (right) it else 1 - it }
        if (v.floats) floats = v.row
        val x = if (v.fixed) v.c0 else (v.c0 - w + f * (v.c1 - v.c0 + w)).roundToInt(); val y = (v.row + v.climb * f + (if (v.bob > 0) v.bob * sin(now / 1_400.0 + n) else 0.0)).roundToInt()
        val art = if (v.other != null && (now / v.beat) % 2 == 1L) v.other else v.art; val clip = v.c0..v.c1
        if (v.floats && v.c0 <= 0) mirror(x, y, art, v.pal, !right, now)
        val lit = if (d.dayness < .6) v.lights else ""
        sprite(x, y - art.size + 1, art, v.pal, flip = !right, lights = lit, shade = !v.own, clip = clip)
        if (v.floats && x > v.c0 && x + w < v.c1) wake(x + if (right) -1 else w, y, right, 3)
        floats = -1
        if ('H' in lit) { val hx = if (right) x + w else x - 1; if (hx in clip) glow(hx, y - 1, 2.6, c("#FFF2C8"), 90) }
    }

    private fun Motion.effect(d: SceneDyn, f: Fx, now: Long) {
        val v = f.v; val cols = d.cols
        when (f.kind) {
            // falling water: col, first and last row, width
            "fall" -> { for (w in 0 until v[3]) for (row in v[1]..v[2]) { val r = Random((row - now / 85 + w * 5) * 7919L + (v[0] + w) * 101L); r.nextInt(); val q = r.nextInt(5); if (q < 2) g.dot(cx(v[0] + w), cx(row), rd * 1.1f, shaded(if (q == 0) c("#FFFFFF") else c("#A8CCD2")), 200) }
                val r = Random(now / 160); for (j in 0 until 3 + v[3]) g.dot(cx(v[0] - 1 + r.nextInt(v[3] + 2)), cx(v[2] - r.nextInt(3)), rd * 1.1f, shaded(IVORY), 130) }
            // gulls or dark birds: top row
            "birds" -> if (!d.night && d.precip != 2) for (i in 0 until 4) { val a = now / (2600.0 + i * 420) + i * 1.7; val x = (cols * (.3 + .15 * i) + 11 * cos(a)).roundToInt(); val y = (v[0] + i * 3 + 3 * sin(a * 1.3)).roundToInt()
                sprite(x, y, if ((now / 260 + i) % 3 == 0L) arrayOf("b.b", ".b.") else arrayOf("...", "bbb"), mapOf('b' to f.a)) }
            // a flag: row, col of the top of its pole
            "flag" -> { val s = if (d.windX < 0) -1 else 1; val w = (now / 260) % 3; for (i in 0..2) for (j in 1..4) cell(v[1] + j * s, v[0] + i + (if (w > 0 && j > 5 - w) 1 else 0), shaded(if (i == 1) f.b else f.a)) }
            // people strolling: first and last row, first and last col, how many
            "people" -> if (!d.storm) { val n = if (d.night) v[4] / 3 else if (d.precip != 0) v[4] / 2 else v[4]
                for (i in 0 until n) { val r = Random(i * 733L + v[2]); r.nextInt(); val y = v[0] + r.nextInt(v[1] - v[0] + 1); val span = v[3] - v[2]; val sp = (.35 + r.nextDouble() * .5) * (if (r.nextBoolean()) 1 else -1); val x = v[2] + Math.floorMod((r.nextInt(span) + now / 1000.0 * sp).roundToInt(), span)
                    cell(x, y, shaded(c(SHIRTS[r.nextInt(SHIRTS.size)]))); cell(x, y - 1, shaded(if (d.precip != 0) c(SHIRTS[r.nextInt(SHIRTS.size)]) else c("#7A5440"))); if (d.precip != 0) { g.dot(cx(x - 1), cx(y - 1), rd * .8f, shaded(c("#3A4048"))); g.dot(cx(x + 1), cx(y - 1), rd * .8f, shaded(c("#3A4048"))) } } }
            // steam or smoke from a hole: row, col, height, round ms, active ms
            "steam" -> { val k = if (v[3] == 0) 0L else now % v[3]; if (v[3] == 0 || k < v[4]) { val h = v[2] * (if (v[3] == 0) 1.0 else sin(PI * k / v[4]).pow(.5)); for (j in 0 until min(60, v[2] * 3)) { val q = ((now / 1500.0 + j * .618) % 1.0); val r = Random(j * 131L); r.nextInt()
                g.dot(cx(v[1] + (r.nextDouble() - .5) * (1 + q * h * .35) + d.windX * .03 * q * 3), cx(v[0] - q * h), rd * (1f + q.toFloat() * 1.1f), shaded(f.a), (190 * (1 - q)).toInt()) } } }
            // glowing sparks from a volcano or a fire: row, col, height
            "sparks" -> { glow(v[1], v[0], v[2] * .6, c("#FF7A2A"), if (d.night) 120 else 50); for (j in 0 until 16) { val q = (now / 1300.0 + j * .618) % 1.0; val r = Random(j * 131L + now / 1300); r.nextInt(); val dx = (r.nextDouble() - .5) * v[2]; g.dot(cx(v[1] + dx * q), cx(v[0] - v[2] * 4 * q * (1 - q) * (.5 + r.nextDouble() * .6)), rd * 1.1f, c(if (q < .5) "#FFD060" else "#FF6A2A"), (230 * (1 - q)).toInt()) } }
            // petals, leaves, sand or bubbles: first and last row, count, how fast they go sideways and down (tenths of a cell a second)
            "drift" -> for (j in 0 until v[2]) { val r = Random(j * 977L + 3); r.nextInt(); val h = v[1] - v[0]; val s = .6 + r.nextDouble() * .8; val y = v[0] + Math.floorMod((r.nextInt(h * 10) + now / 1000.0 * v[4] * s).roundToInt(), h * 10) / 10.0; val x = Math.floorMod((r.nextInt(cols * 10) + now / 1000.0 * v[3] * s).roundToInt(), cols * 10) / 10.0 + sin(now / 700.0 + j) * .8
                g.dot(cx(x), cx(y), rd * (.8f + r.nextFloat() * .4f), if (f.b == 1) f.a else shaded(f.a), 210) }
            // smoke of a steam engine that stays over the bridge: row, first and last col, ms of the ride, ms of the round, length of the train
            "trail" -> { val k = now % v[4]; for (j in 0 until 30) { val born = (k / 260 - j) * 260; if (born < 0 || born > v[3]) continue; val age = (k - born) / 1000f; if (age > 6) continue; val x0 = v[1] - 2 + (v[2] - v[1] + v[5]) * born / v[3].toDouble(); if (x0 > v[2]) continue; val r = Random(born * 31L)
                g.dot(cx(x0 + d.windX * .02 * age + (r.nextDouble() - .5) * age * .7), cx(v[0] - age * 1.5), rd * (1f + age * .3f), shaded(c("#F4F0E6")), (190 * (1 - age / 6f)).toInt()) } }
            // the turning beam of a lighthouse: row, col, length
            "beam" -> if (d.dayness < .6 || d.storm) { val s = cos(now / 1_900.0); if (abs(s) > .25) for (j in 2..(v[2] * abs(s)).toInt()) { val x = v[1] + (if (s > 0) j else -j); for (q in -(j / 5)..j / 5) if (x in 0 until cols) g.dot(cx(x), cx(v[0] + q), rd * 1.15f, c("#FFF0B8"), (185 * abs(s) * (1 - j / (v[2] + 1.0))).toInt()) }; glow(v[1], v[0], 4.0, c("#FFF0B8"), 130) }
            // lights that blink one by one: row, col ...
            "blink" -> for (i in v.indices step 2) if ((now / 420 + i * 7) % 5 != 0L) cell(v[i + 1], v[i], if ((i / 2) % 2 == 0) f.a else f.b, light = true) else cell(v[i + 1], v[i], Px.mul(f.a, .3))
            // sparkles on a tower, five minutes at each full hour of the night: rows, col, half width at the foot
            "sparkle" -> if (d.night && (d.hour * 60 % 60 < 5 || d.events.contains("demo"))) for (j in 0 until 26) { val q = (now / 130 % 100_000).toInt(); val row = v[0] + (Noise.hash(q, j, 501) * (v[1] - v[0])).toInt(); val hw = 1 + v[3] * ((row - v[0]) / (v[1] - v[0]).toDouble()).pow(2.2); g.dot(cx(v[2] + (Noise.hash(q, j, 502) * 2 - 1) * hw), cx(row), rd * 1.3f, c("#FFFFFF"), 240) }
            // glints on a river or a sea of clouds: first and last row, first and last col, count
            "glint" -> for (j in 0 until v[4]) { val r = Random((now / 240 - j % 2) * 7919 + j * 313L); r.nextInt(); val x = v[2] + r.nextInt(v[3] - v[2] + 1); val y = v[0] + r.nextInt(v[1] - v[0] + 1); if (!isLand(x, y)) g.dot(cx(x), cx(y), rd, shaded(if (f.a != 0) f.a else IVORY), 120) }
            // fog that rolls in: row, height, count
            "fog" -> for (i in 0 until v[2]) { val sp = 70_000.0 + i * 11_000; val x = ((now + i * 23_000L) % sp.toLong()) / sp * (cols + 46) - 30; val y = v[0] + (i * 5) % v[1]; for (k in 0 until 26) for (q in 0..2) { val a = (150 * sin(PI * k / 26) * (1 - abs(q - 1) * .35)); if (a > 8) g.dot(cx(x + k), cx(y + q + sin(k / 3.0 + i)), rd * 1.35f, shaded(c("#F2F2EA")), a.toInt()) } }
            // waves breaking on a rock: row, first and last col, height, round ms
            "splash" -> { val k = (now % v[4]) / v[4].toDouble(); if (k < .45) { val h = v[3] * sin(PI * k / .45); for (j in 0 until 46) { val q = (now / v[4] % 100_000).toInt(); val u = Noise.hash(q, j, 503); g.dot(cx(v[1] + (v[2] - v[1]) * Noise.hash(q, j, 504) + (k - .2) * 12 * u), cx(v[0] - h * u), rd * (1.4f - .5f * u.toFloat()), shaded(c("#F4F8F6")), (230 * (1 - u * .6)).toInt()) } } }
            // rolling swell: first and last row, how strong
            "swell" -> for (i in 0 until 7) { val y0 = v[0] + (v[1] - v[0]) * i / 6; for (x in 0 until cols) { val h = sin(x / (5.0 + i * .8) - now / (620.0 + i * 60) + i * 2.1) * v[2] * (.4 + i * .1); val y = y0 - h; if (!isLand(x, y.roundToInt())) g.dot(cx(x), cx(y), rd * 1.15f, shaded(c(if (h > v[2] * .30) "#EAF2EE" else "#54767A")), if (h > v[2] * .30) 210 else 90) } }
            // swimmers: first and last row, first and last col, count
            "swim" -> if (!d.night && d.temp >= 20 && d.precip == 0) for (i in 0 until v[4]) { val r = Random(i * 431L); r.nextInt(); val y = v[0] + r.nextInt(v[1] - v[0] + 1); val x = v[2] + Math.floorMod((r.nextInt(100) + now / 1000.0 * 1.6).roundToInt(), v[3] - v[2]); cell(x, y, shaded(c("#D89A70"))); if (i % 2 == 0) cell(x - 1, y, shaded(c("#F07A2C"))); g.dot(cx(x - 2), cx(y), rd, shaded(IVORY), 90) }
            // searchlights over a city: row, first col, last col
            "laser" -> if (d.night && (d.hour in 20.0..20.35 || d.events.contains("demo"))) for (i in 0 until 6) { val x0 = v[1] + (v[2] - v[1]) * i / 5; val a = -PI / 2 + .7 * sin(now / 1400.0 + i * 1.3); val col = c(listOf("#5CF0A0", "#FF5CC8", "#5CC8FF")[i % 3]); for (j in 0 until 40) g.dot(cx(x0 + cos(a) * j), cx(v[0] + sin(a) * j), rd * .9f, col, 150 - j * 3) }
            // clouds passing over the earth: centre row, centre col, radius
            "earth" -> { val s = now / 900.0; for (row in max(0, v[0] - v[2])..d.shoreRow + 75) { val w = sqrt(max(0.0, (v[2] * v[2] - (row - v[0]) * (row - v[0])).toDouble())); for (x in max(0, (v[1] - w).toInt())..min(cols - 1, (v[1] + w).toInt())) { val q = Noise.clouds((x - s) / 9.0, row / 3.2, 411); if (q > .60) g.dot(cx(x), cx(row), rd * 1.25f, c("#F4F8FA"), ((q - .56) * 1100).toInt().coerceIn(0, if (d.night) 110 else 220)) } } }
            // a wheel: row, col, radius, teeth, ms a turn (negative: the other way), spokes
            "gear" -> gear(v[0], v[1], v[2], v[3], now / v[4].toDouble() * 2 * PI, v[5], f.a)
            "balance" -> { val a = sin(now / 250.0 * PI * .5) * 2.4; val r = v[2]; for (k in 0 until r * 7) { val q = k * 2 * PI / (r * 7); cell((v[1] + r * cos(q)).roundToInt(), (v[0] + r * sin(q)).roundToInt(), f.a) }; for (j in -r..r) cell((v[1] + j * cos(a)).roundToInt(), (v[0] + j * sin(a)).roundToInt(), f.a)
                for (k in 0 until 60) { val q = k / 60.0 * 5 * PI + a * .4; val rr = 1 + k / 60.0 * (r - 3) * (1 + .1 * sin(now / 250.0 * PI * .5)); g.dot(cx(v[1] + rr * cos(q)), cx(v[0] + rr * sin(q)), rd * .8f, c("#8AB0E0"), 230) }; cell(v[1], v[0], c("#E0305A"), light = true) }
            "clock" -> clock(d, f, now, true)
            // a shoal: row, count, ms for a crossing, the colour
            "shoal" -> { val k = (now % v[2]) / v[2].toDouble(); val right = (now / v[2]) % 2 == 0L; val x0 = (if (right) k else 1 - k) * (cols + 30) - 15; for (i in 0 until v[1]) { val r = Random(i * 71L + v[0]); r.nextInt(); val x = x0 + r.nextInt(14) - 7 + sin(now / 500.0 + i); val y = v[0] + r.nextInt(8) - 4 + 2 * sin(now / 1700.0 + i * .3); cell(x.roundToInt(), y.roundToInt(), f.a); g.dot(cx(x.roundToInt() + if (right) -1 else 1), cx(y.roundToInt()), rd * .8f, Px.mul(f.a, .7)) } }
            // a column of bubbles: row, col, height
            "bubbles" -> for (j in 0 until 6) { val q = (now / 5200.0 + j / 6.0) % 1.0; g.ring(cx(v[1] + sin(now / 400.0 + j * 2) * .8), cx(v[0] - q * v[2]), rd * (.6f + q.toFloat() * .7f), rd * .35f, c("#BCE8EC"), (200 * (1 - q * .6)).toInt()) }
            // weed that sways: row of the foot, col, height
            "weed" -> for (k in 0 until v[2]) cell((v[1] + sin(now / 900.0 + k * .45 + v[1]) * k * .16).roundToInt(), v[0] - k, Px.mul(f.a, .75 + .3 * k / v[2]))
        }
    }

    private fun Motion.gear(row: Int, col: Int, r: Int, teeth: Int, a: Double, spokes: Int, v: Int) {
        // in fine dots: only what is teeth, rim, spokes and hub
        val q2 = r * 2
        for (y in -q2 - 2..q2 + 2) for (x in -q2 - 2..q2 + 2) {
            val q = hypot(y.toDouble(), x.toDouble()) / 2; if (q > r + 1.1) continue; val w = atan2(y.toDouble(), x.toDouble()) - a
            val rim = q > r - 1.8; val hub = q < 1.6
            val on = if (q > r - .1) cos(w * teeth) > .05 else rim || hub || run { val s = w * spokes / (2 * PI); abs(s - s.roundToInt()) * 2 * PI / spokes * q < .52 }
            if (on) small(2 * col + x, 2 * row + y, Px.mul(v, (1.04 - .14 * (y + x) / q2) * (if (hub) (if (q < .8) .45 else .8) else if (q > r - .3) .84 else if (rim && q < r - 1.3) .78 else 1.0)), 255)
        }
    }

    /** The hands show the real time: row, col, length. */
    private fun Motion.clock(d: SceneDyn, f: Fx, now: Long, live: Boolean) {
        val v = f.v; val sec = if (live) now % 60_000 / 1000.0 else 0.0; val min = d.hour * 60 % 60; val hour = d.hour % 12
        fun hand(part: Double, len: Double, back: Double, wide: Double, col: Int) { val a = part * 2 * PI - PI / 2; var s = -back; while (s <= len) { var w = -wide; while (w <= wide) { cell((v[1] + cos(a) * s - sin(a) * w).roundToInt(), (v[0] + sin(a) * s + cos(a) * w).roundToInt(), col); w += .8 }; s += .7 } }
        if (v[2] < 8) { for ((part, len) in listOf(hour / 12 to .50, min / 60 to .84)) { val a = part * 2 * PI - PI / 2; val n = (v[2] * 2 * len).toInt(); for (i in 0..n) small((v[1] * 2 + .5 + cos(a) * i).roundToInt(), (v[0] * 2 + .5 + sin(a) * i).roundToInt(), c("#1E2226"), 255) }; return }
        hand(hour / 12, v[2] * .56, 3.0, .8, c("#F6F2E2")); hand(min / 60, v[2] * .86, 4.0, .4, c("#F6F2E2"))
        if (live) hand(floor(sec) / 60, v[2] * .92, 5.0, 0.0, c("#E8482E")); cell(v[1], v[0], c("#E8482E"))
    }

    private companion object {
        val FRONT = setOf("birds", "fog", "drift", "splash", "clock", "bubbles")
        val SHIRTS = listOf("#E0483A", "#2F6FA8", "#E8A83A", "#3E8A62", "#E8E2D4", "#6A4A7A", "#2C3A48")
    }
}
