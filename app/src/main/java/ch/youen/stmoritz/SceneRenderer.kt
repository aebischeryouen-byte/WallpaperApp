package ch.youen.stmoritz

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import java.util.Calendar
import java.util.Random
import java.util.concurrent.Executors
import kotlin.math.*

/** Builds the dotted picture in the background and draws it with the moving parts on top. */
class SceneRenderer(private val ctx: Context, private val onReady: () -> Unit) {
    private var w = 0; private var h = 0
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var front: Bitmap? = null
    @Volatile private var back: Bitmap? = null
    @Volatile private var dyn: SceneDyn? = null
    @Volatile private var building = false
    private var builtKey = ""
    private var builtT = 0L
    private var fadeFrom: Bitmap? = null
    private var fadeStart = 0L
    private var forecast: Forecast? = null
    private var forecastLoadedAt = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flakes = ArrayList<FloatArray>()
    private var flakeKind = -1
    private var lastFrame = 0L
    private var flashUntil = 0L

    val p get() = w / Scene.VIEW.toFloat()
    /** The scene is a little wider than the screen; the home screen pages pan across it. */
    private val bw get() = ceil(Scene.COLS * p).toInt()
    @Volatile var xOffset = 0.5f

    fun setSize(width: Int, height: Int) {
        if (width == w && height == h) return
        w = width; h = height
        synchronized(this) { front = null; back = null; builtKey = "" }
    }

    fun reloadForecast() { forecast = WeatherRepo.load(ctx); forecastLoadedAt = System.currentTimeMillis(); builtKey = "" }

    private fun input(t: Long, cloudShift: Double, rows: Int): SceneInput {
        val f = forecast
        val p = Prefs.of(ctx)
        val lat = f?.lat ?: p.getFloat("loc_lat", 46.4985f).toDouble()
        val lon = f?.lon ?: p.getFloat("loc_lon", 9.8384f).toDouble()
        val cal = Calendar.getInstance().apply { timeInMillis = t }
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
        val dayStart = (cal.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        fun h(x: Long?, d: Double) = if (x == null) d else (x - dayStart) / 3_600_000.0
        val sim = Prefs.simDate(ctx)
        val month = if (sim > 0) sim / 100 else cal.get(Calendar.MONTH) + 1
        val day = if (sim > 0) sim % 100 else cal.get(Calendar.DAY_OF_MONTH)
        return SceneInput(hour, h(f?.sunriseOn(dayStart), 7.8), h(f?.sunsetOn(dayStart), 17.0),
            Astro.sun(t, lat, lon), Astro.moon(t, lat, lon), f?.at(t), month, day, cloudShift, rows, t / 3_600_000L,
            if (sim > 0) -1.0 else WeatherRepo.iceCm(ctx), cal.get(Calendar.DAY_OF_WEEK), sim > 0, p.getInt("storm_g", 0))
    }

    private fun buildBitmap(inp: SceneInput, into: Bitmap?): Pair<Bitmap, SceneDyn> {
        val res = Scene.build(inp)
        val bmp = if (into != null && into.width == bw && into.height == h) into else Bitmap.createBitmap(bw, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(Color.BLACK)
        val pp = p; val rd = pp * 0.4f
        val pt = Paint(Paint.ANTI_ALIAS_FLAG)
        for (r in 0 until res.rows) for (col in 0 until res.cols) {
            val i = r * res.cols + col
            pt.color = res.color[i]
            // halftone: brighter dots are larger, dark ones shrink toward black
            val v = res.color[i]; val lum = (0.3f * Px.r(v) + 0.59f * Px.g(v) + 0.11f * Px.b(v)) / 255f
            val tone = (0.55f + 0.75f * sqrt(lum)).coerceIn(0.55f, 1.12f)
            val rad = when (res.size[i]) { Scene.SIZE_BIG -> rd * 1.22f; Scene.SIZE_SMALL -> rd * 0.7f; else -> rd * tone }
            c.drawCircle(col * pp + pp / 2, r * pp + pp / 2, rad, pt)
        }
        return bmp to res.dyn
    }

    /** Draws one frame. Returns true while a fade is running. */
    fun draw(canvas: Canvas, now: Long, live: Boolean): Boolean {
        if (w == 0 || h == 0) return false
        if (forecast == null || now - forecastLoadedAt > 5 * 60_000L) reloadForecast()
        val preview = SceneBus.previewActive(now)
        val t = if (preview) SceneBus.previewAt else now
        val rows = ceil(h / p).toInt()
        val wind = forecast?.at(t)?.wind ?: 5.0
        val shift = if (live) now / 1000.0 * (0.02 + wind * 0.004) else now / 60_000.0 * 0.6
        val key = "${t / 60_000}|${shift.toInt()}|${forecast?.fetchedAt}|${Prefs.simDate(ctx)}|$preview|$w|$h"
        if (front == null) {
            val (b, d) = buildBitmap(input(t, shift, rows), null); front = b; dyn = d; builtKey = key; builtT = t
        } else if (key != builtKey && !building) {
            building = true
            val jump = abs(t - builtT) > 20 * 60_000L
            builtT = t
            val inp = input(t, shift, rows); val target = back
            builtKey = key
            exec.execute {
                val (b, d) = buildBitmap(inp, target)
                main.post {
                    synchronized(this) {
                        if (live && jump) { fadeFrom = front?.copy(Bitmap.Config.ARGB_8888, false); fadeStart = System.currentTimeMillis() }
                        back = front; front = b; dyn = d
                    }
                    building = false
                    onReady()
                }
            }
        }
        val f = front ?: return false
        canvas.drawColor(Color.BLACK)
        canvas.save()
        canvas.translate(-(bw - w) * xOffset.coerceIn(0f, 1f), 0f)
        canvas.drawBitmap(f, 0f, 0f, null)
        var fading = false
        fadeFrom?.let { old ->
            val k = (now - fadeStart) / 700f
            if (k >= 1f || !live) { fadeFrom = null } else {
                paint.alpha = ((1 - k) * 255).toInt(); canvas.drawBitmap(old, 0f, 0f, paint); paint.alpha = 255; fading = true
            }
        }
        dyn?.let { drawMoving(canvas, it, now, live) }
        canvas.restore()
        if (preview) drawPreviewTag(canvas, now)
        return fading || building
    }

    private fun dot(c: Canvas, x: Float, y: Float, r: Float, color: Int) { paint.color = color; c.drawCircle(x, y, r, paint) }

    private fun drawMoving(c: Canvas, d: SceneDyn, now: Long, live: Boolean) {
        val pp = p; val rd = pp * 0.36f
        val dt = if (lastFrame == 0L) 0f else ((now - lastFrame).coerceIn(0, 200)) / 1000f
        lastFrame = now
        // antenna lights blink
        if (d.night && live && (now / 900) % 2 == 1L) for (a in d.antenna) dot(c, a[1] * pp + pp / 2, a[0] * pp + pp / 2, rd * 1.2f, Color.rgb(70, 22, 20))
        // windows light up one by one: now and then a dark window glows up, stays a while, goes out
        if (live && d.dayness < 0.6 && d.darkWindows.isNotEmpty()) {
            val step = 2_500L; val life = 40_000L
            val first = (now - life) / step + 1
            for (sl in first..now / step) {
                val rnd = Random(sl * 7919 + 3); val wv = d.darkWindows[rnd.nextInt(d.darkWindows.size)]
                val age = now - sl * step
                val k = when { age < 900 -> age / 900.0; age > life - 900 -> (life - age) / 900.0; else -> 1.0 }.coerceIn(0.0, 1.0)
                val x = wv[1] * pp + pp / 2; val y = wv[0] * pp + pp / 2
                paint.color = Px.hx("#FFD27A"); paint.alpha = (k * 70).toInt(); c.drawCircle(x, y, rd * 2.4f, paint)
                paint.alpha = 255; dot(c, x, y, rd * 1.15f, Px.mix(Px.hx("#3A3328"), Px.hx("#FFD27A"), k))
            }
        }
        // tree lights twinkle
        if (live) for ((n, l) in d.treeLights.withIndex()) {
            val k = 0.55 + 0.45 * sin(now / 450.0 + n * 1.7)
            if ((now / 1500 + n) % 23 == 0L) dot(c, l[1] * pp + pp / 2, l[0] * pp + pp / 2, rd * 1.15f, Color.rgb(20, 40, 28))
            else dot(c, l[1] * pp + pp / 2, l[0] * pp + pp / 2, rd * 1.15f, Px.mix(Px.hx("#14301F"), l[2], k))
        }
        // cars on the ice
        if (d.cars) {
            val (cx, cy, ax, ay) = d.track.toList()
            val base = if (live) now / 4000.0 else 0.0
            val bodies = intArrayOf(Px.hx("#B8322A"), Px.hx("#2B5FA8"), Px.hx("#E8E2D0"), Px.hx("#2F6B46"))
            val cars = (0 until 4).map { i -> val a = base + i * 1.57 + i * 0.2; Triple(a, cy + ay * .9 * sin(a), i) }.sortedBy { it.second }
            for ((a, py, i) in cars) {
                val px = cx - 2.5 + ax * .9 * cos(a)
                val dirx = if (sin(a) > 0) -1 else 1
                val x = (px * pp).toFloat(); val y = (py * pp + pp / 2).toFloat()
                val body = if (d.night) Px.mul(bodies[i], .55) else bodies[i]
                val r = rd * 1.1f
                for (k in 0 until 6) dot(c, x + k * pp, y, r, body)
                for (k in 1 until 5) dot(c, x + k * pp, y - pp, r, if (k == 1 || k == 4) Px.mul(body, .8) else Px.mul(Px.hx("#9CB0B8"), if (d.night) .5 else 1.0))
                for (k in intArrayOf(1, 4)) dot(c, x + k * pp, y + pp, r, Color.rgb(20, 20, 20))
                val front = x + if (dirx > 0) 5 * pp else 0f; val back = x + if (dirx > 0) 0f else 5 * pp
                dot(c, back, y, r, Px.hx("#FF4A3C")); dot(c, front, y, r, Px.hx("#FFF6D8"))
                if (d.night) for (k in 1 until 7) {
                    paint.alpha = ((0.55 - k * 0.07) * 255).toInt().coerceAtLeast(0)
                    for (dy in -(k / 3)..(k / 3)) { paint.color = Px.hx("#FFF6D8"); paint.alpha = ((0.5 - k * 0.06) * 255).toInt().coerceAtLeast(0); c.drawCircle(front + dirx * k * pp, y + dy * pp, rd, paint) }
                    paint.alpha = 255
                }
            }
        }
        // a car driving along the lake road now and then
        if (live) {
            val cycle = 26_000L; val k = now % cycle; val pass = now / cycle
            if (k < 11_000) {
                val dir = if (pass % 2 == 0L) 1 else -1
                val prog = k / 11_000.0
                val x = ((if (dir > 0) prog else 1 - prog) * (bw + 8 * pp) - 4 * pp).toFloat()
                val y = (d.shoreRow - 1) * pp + pp / 2
                val body = if (d.night) Color.rgb(40, 44, 48) else Px.hx(if (pass % 3 == 0L) "#B8322A" else if (pass % 3 == 1L) "#E8E2D0" else "#2B5FA8")
                val r = rd * .8f
                for (j in 0 until 3) dot(c, x + j * pp * .8f, y, r, body)
                dot(c, x + pp * .8f, y - pp * .7f, r * .9f, Px.mul(body, .8))
                val head = if (dir > 0) x + 2 * pp * .8f + pp * .6f else x - pp * .6f
                val tail = if (dir > 0) x - pp * .5f else x + 2 * pp * .8f + pp * .5f
                dot(c, tail, y, r * .8f, Px.hx("#FF3A2C"))
                dot(c, head, y, r * .9f, Px.hx("#FFF6D8"))
                if (d.night) {
                    paint.color = Px.hx("#FFF6D8")
                    for (j in 1..4) { paint.alpha = (150 - j * 32); c.drawCircle(head + dir * j * pp * .9f, y, rd * .7f, paint) }
                    paint.alpha = 90; c.drawCircle(head, y + pp * 2.2f, rd * .6f, paint); c.drawCircle(head, y + pp * 3.4f, rd * .5f, paint)
                    paint.color = Px.hx("#FF3A2C"); paint.alpha = 90; c.drawCircle(tail, y + pp * 2.2f, rd * .5f, paint)
                    paint.alpha = 255
                }
            }
        }
        // shooting stars on clear nights
        if (live && d.dayness < 0.2 && d.cover < 0.6) {
            val slotLen = 15_000L; val slot = now / slotLen; val rnd = Random(slot * 31 + 7)
            if (rnd.nextDouble() < 0.45) {
                val start = (rnd.nextDouble() * (slotLen - 1200)).toLong(); val k = now % slotLen - start
                if (k in 0..900) {
                    val x0 = (0.15 + rnd.nextDouble() * 0.7) * w; val y0 = (0.04 + rnd.nextDouble() * 0.22) * h
                    val ang = Math.toRadians(if (rnd.nextBoolean()) 25.0 + rnd.nextDouble() * 20 else 135.0 + rnd.nextDouble() * 20)
                    val len = 12 * pp; val prog = k / 900.0
                    val hx = x0 + cos(ang) * len * prog; val hy = y0 + sin(ang) * len * prog
                    val fade = if (prog > .7) (1 - prog) / .3 else 1.0
                    paint.color = Px.hx("#FFF8E8")
                    for (j in 0 until 7) {
                        paint.alpha = (255 * fade * (1 - j / 7.0)).toInt().coerceIn(0, 255)
                        c.drawCircle((hx - cos(ang) * j * pp * .9).toFloat(), (hy - sin(ang) * j * pp * .9).toFloat(), rd * (1f - j * .1f), paint)
                    }
                    paint.alpha = 255
                }
            }
        }
        drawExtras(c, d, now, live, dt)
        // snow or rain
        if (d.precip != 0) {
            val n = (25 + d.precipAmount * 70).toInt().coerceAtMost(180)
            if (flakeKind != d.precip || flakes.size != n) {
                val r = Random(9); flakes.clear(); flakeKind = d.precip
                repeat(n) { flakes += floatArrayOf(r.nextFloat() * bw, r.nextFloat() * h * .85f, r.nextFloat()) }
            }
            val snow = d.precip == 1
            for (fl in flakes) {
                if (live) {
                    val vy = if (snow) pp * (1.6f + fl[2]) else pp * 14f
                    fl[1] += vy * dt
                    fl[0] += ((d.windX * (if (snow) 0.08 else 0.25)).toFloat() * pp + if (snow) sin(now / 700.0 + fl[2] * 10).toFloat() * pp * .4f else 0f) * dt
                    if (fl[1] > h * .9f) { fl[1] = -pp; fl[0] = (fl[0] * 7919 % bw + bw) % bw }
                    if (fl[0] < 0) fl[0] += bw; if (fl[0] > bw) fl[0] -= bw
                }
                if (snow) dot(c, fl[0], fl[1], rd * (0.6f + fl[2] * 0.5f), Color.rgb(228, 236, 232))
                else { paint.color = Color.argb(170, 92, 225, 255); paint.strokeWidth = rd * .6f
                    c.drawLine(fl[0], fl[1], fl[0] - (d.windX * 0.05).toFloat() * pp, fl[1] + pp * 2.2f, paint) }
            }
        }
        // lightning
        if (d.storm && live) {
            if (now > flashUntil + 6000 && Random(now / 3000).nextDouble() < 0.02) flashUntil = now + 140
            if (now < flashUntil) {
                c.drawColor(Color.argb(60, 230, 236, 255))
                val br = Random(flashUntil); var x = (0.2f + br.nextFloat() * 0.6f) * bw; var y = pp * 20
                paint.color = Color.rgb(236, 240, 255)
                while (y < (d.shoreRow - 30) * pp) { dot(c, x, y, rd * .8f, paint.color); y += pp; x += (br.nextInt(3) - 1) * pp }
            }
        }
    }

    private val smoke = ArrayList<FloatArray>()      // x, y, age
    private val bursts = ArrayList<FloatArray>()     // x, y, start, hue index, seed

    /** Gondola, train, smoke, fireworks, people on the ice, boats, aurora, drifting mist, rain rings. */
    private fun drawExtras(c: Canvas, d: SceneDyn, now: Long, live: Boolean, dt: Float) {
        val pp = p; val rd = pp * 0.36f
        val shoreY = d.shoreRow * pp
        // gondola: now and then a cabin rides the cable up, another one down
        d.gondola?.let { g ->
            val cycle = 48_000L; val k = now % cycle
            if (live && k < 24_000) {
                for ((dir, off) in listOf(1 to 0L, -1 to 7_000L)) {
                    val kk = k - off; if (kk !in 0..17_000) continue
                    var f = kk / 17_000.0; if (dir < 0) f = 1 - f
                    val x = (g[2] + (g[0] - g[2]) * f) * pp + pp / 2; val y = (g[3] + (g[1] - g[3]) * f + 1.2 * sin(PI * f)) * pp + pp / 2
                    dot(c, x.toFloat(), (y + pp * .9).toFloat(), rd * .9f, Px.hx(if (d.night) "#7A2A22" else "#B8322A"))
                    if (d.night) dot(c, x.toFloat(), (y + pp * .9).toFloat(), rd * .45f, Px.hx("#FFD27A"))
                }
            }
        }
        // a red train of the Rhaetian Railway along the lake, when the road is free of the car
        if (live) {
            val k = now % 104_000L
            if (k in 13_000..25_000) {
                val prog = (k - 13_000) / 12_000.0; val dir = if ((now / 104_000L) % 2 == 0L) -1 else 1
                val len = 14; val x0 = ((if (dir > 0) prog else 1 - prog) * (bw + len * pp * .8) - len * pp * .8).toFloat()
                val y = (d.shoreRow - 1) * pp + pp / 2
                for (j in 0 until len) {
                    val x = x0 + j * pp * .8f
                    dot(c, x, y, rd * .85f, Px.hx(if (d.night) "#5A1A16" else "#C0302A"))
                    if (j % 5 != 4) dot(c, x, y - pp * .7f, rd * .7f, if (d.night) Px.hx("#FFE2A0") else Px.hx("#8A2420"))
                }
                val head = if (dir > 0) x0 + len * pp * .8f else x0 - pp * .5f
                dot(c, head, y, rd * .7f, Px.hx("#FFF6D8"))
            }
        }
        // chimney smoke on cold days
        if (live && d.temp < 4 && d.chimneys.isNotEmpty()) {
            if (smoke.size < d.chimneys.size * 5 && Random(now / 600).nextDouble() < .5) {
                val ch = d.chimneys[Random(now / 600 + 1).nextInt(d.chimneys.size)]
                smoke += floatArrayOf(ch[1] * pp + pp / 2, ch[0] * pp + pp / 2, 0f)
            }
            val it = smoke.iterator()
            while (it.hasNext()) {
                val s = it.next(); s[2] += dt; s[1] -= pp * .6f * dt; s[0] += (d.windX * .03).toFloat() * pp * dt + sin(s[2] * 2) * pp * .1f * dt
                if (s[2] > 6f) { it.remove(); continue }
                paint.color = if (d.night) Color.rgb(120, 126, 132) else Color.rgb(205, 210, 214); paint.alpha = (110 * (1 - s[2] / 6f)).toInt()
                c.drawCircle(s[0], s[1], rd * (0.7f + s[2] * .12f), paint); paint.alpha = 255
            }
        }
        // the lake in use: horses racing, skaters, cross-country skiers, the ski marathon, sailboats
        val e = d.events
        if (e.contains("horses")) {
            val (cx, cy, ax, ay) = d.track.toList()
            val base = if (live) now / 3000.0 else 0.0
            for (i in 0 until 6) {
                val a = base + i * 0.32
                val x = ((cx + ax * .9 * cos(a)) * pp).toFloat(); val y = ((cy + ay * .9 * sin(a)) * pp + pp / 2).toFloat()
                val gallop = if (live && (now / 150 + i) % 2 == 0L) pp * .25f else 0f
                dot(c, x, y - gallop, rd, Px.hx(listOf("#5A3A22", "#3A2418", "#7A5232")[i % 3]))
                dot(c, x + pp * (if (sin(a) > 0) -.8f else .8f), y - gallop, rd * .9f, Px.hx("#5A3A22"))
                dot(c, x, y - pp - gallop, rd * .8f, Px.hx(listOf("#D9A441", "#E0483A", "#4A8FE0", "#EDE8D5", "#5CC46A", "#C38CFF")[i]))
            }
        }
        if (e.contains("skaters")) for (i in 0 until 5) {
            val a = (if (live) now / 5000.0 else 0.0) * (1 + i * .15) + i * 1.3
            val x = ((Scene.COLS / 2 + (8 + i * 4) * cos(a) - 20 + i * 9) * pp).toFloat(); val y = ((d.shoreRow + 8 + i * 3 + 2 * sin(a)) * pp).toFloat()
            dot(c, x, y, rd * .7f, Px.hx(listOf("#E0483A", "#4A8FE0", "#EDE8D5", "#5CC46A", "#D9A441")[i])); dot(c, x, y - pp * .8f, rd * .55f, Px.hx("#2A2A2A"))
        }
        if (e.contains("skiers") || e.contains("marathon")) {
            val n = if (e.contains("marathon")) 40 else 3
            for (i in 0 until n) {
                val speed = 18_000.0 + (i % 5) * 1500; val f = (((if (live) now else 0L) + i * 2600L) % speed.toLong()) / speed
                val x = (f * (bw + 4 * pp) - 2 * pp).toFloat(); val y = (d.shoreRow + 14 + (i % 3)) * pp
                dot(c, x, y, rd * .6f, Px.hx(listOf("#E0483A", "#4A8FE0", "#D9A441", "#EDE8D5", "#5CC46A")[i % 5])); dot(c, x, y - pp * .7f, rd * .5f, Px.hx("#2A2A2A"))
            }
        }
        if (e.contains("boats")) for (i in 0 until 4) {
            val surf = i == 3; val speed = if (surf) 30_000.0 else 90_000.0 + i * 20_000
            val f = (((if (live) now else 0L) + i * 37_000L) % speed.toLong()) / speed
            val x = (f * (bw + 6 * pp) - 3 * pp).toFloat(); val y = (d.shoreRow + 6 + i * 5) * pp
            dot(c, x, y, rd * .8f, Px.hx("#EDE8D5")); dot(c, x + pp * .8f, y, rd * .8f, Px.hx("#EDE8D5"))
            val sail = if (surf) Px.hx("#E0483A") else Px.hx("#F4F1E6")
            for (k in 1..(if (surf) 2 else 3)) dot(c, x + pp * .4f, y - k * pp * .8f, rd * (if (k == 1) .8f else .6f), sail)
        }
        // aurora on a strong solar storm night: a green curtain that waves
        if (e.contains("aurora") && d.dayness < 0.2) {
            for (col in 0 until Scene.COLS) for (k in 0 until 10) {
                val wave = sin(col / 6.0 + (if (live) now / 2500.0 else 0.0)) * 3 + sin(col / 2.7 + (if (live) now / 1700.0 else 0.0))
                val y = (16 + wave + k) * pp; val a = (1 - k / 10.0) * (.35 + .25 * sin(col / 3.0 + now / 900.0))
                paint.color = if (k < 2) Color.rgb(200, 90, 160) else Color.rgb(90, 230, 150); paint.alpha = (a.coerceIn(0.0, 1.0) * 200).toInt()
                c.drawCircle(col * pp + pp / 2, y.toFloat(), rd, paint)
            }
            paint.alpha = 255
        }
        // mist drifting along the hills
        if (e.contains("mist")) for (i in 0 until 7) {
            val speed = 60_000.0 + i * 9000; val f = (((if (live) now else 0L) + i * 23_000L) % speed.toLong()) / speed
            val x0 = (f * (bw + 30 * pp) - 15 * pp).toFloat(); val y = shoreY - (34 + i * 3) * pp
            paint.color = if (d.night) Color.rgb(70, 82, 94) else Color.rgb(190, 198, 200)
            for (k in 0 until 16) { paint.alpha = (60 * sin(PI * k / 16)).toInt(); c.drawCircle(x0 + k * pp, y + (k % 3) * pp * .3f, rd * 1.2f, paint) }
            paint.alpha = 255
        }
        // rain rings on open water
        if (live && d.precip == 2 && d.lakeState == 0) {
            val rr = Random(now / 250)
            for (i in 0 until 6) { val x = rr.nextFloat() * bw; val y = shoreY + (4 + rr.nextInt(30)) * pp
                paint.style = Paint.Style.STROKE; paint.strokeWidth = rd * .3f; paint.color = Color.argb(110, 160, 200, 220); c.drawCircle(x, y, rd * (1 + rr.nextFloat() * 1.5f), paint); paint.style = Paint.Style.FILL }
        }
        // fireworks over the lake: rockets rise from the shore and burst into falling rings
        if (e.contains("fireworks") && live) {
            if (bursts.size < 6 && Random(now / 400).nextDouble() < .35) bursts += floatArrayOf((0.1f + Random(now).nextFloat() * .8f) * bw, (18 + Random(now + 1).nextInt(30)) * pp, (now % 1_000_000L).toFloat(), Random(now + 2).nextInt(5).toFloat(), Random(now + 3).nextFloat() * 1000)
            val hues = intArrayOf(Px.hx("#FFD27A"), Px.hx("#E0483A"), Px.hx("#5CE1FF"), Px.hx("#7FCB94"), Px.hx("#F4F1E6"))
            val it = bursts.iterator(); val tNow = (now % 1_000_000L).toFloat()
            while (it.hasNext()) {
                val b = it.next(); var age = (tNow - b[2]) / 1000f; if (age < 0) age += 1000f
                if (age > 3f) { it.remove(); continue }
                if (age < 0.8f) { val y = shoreY + (b[1] - shoreY) * (age / .8f); dot(c, b[0], y, rd * .7f, hues[4]) }
                else {
                    val k = age - .8f; val r = pp * (2 + k * 7); val fade = (1 - k / 2.2f).coerceIn(0f, 1f)
                    paint.color = hues[b[3].toInt()]
                    for (j in 0 until 16) { val a = j * PI / 8; paint.alpha = (255 * fade).toInt(); c.drawCircle((b[0] + cos(a) * r).toFloat(), (b[1] + sin(a) * r + k * k * pp * 2).toFloat(), rd * .8f, paint) }
                    paint.alpha = (90 * fade).toInt(); c.drawCircle(b[0], shoreY + (shoreY - b[1]) * .2f + pp * 6, rd * 1.5f, paint)
                    paint.alpha = 255
                }
            }
        }
    }

    private fun drawPreviewTag(c: Canvas, now: Long) {
        val pp = p
        val left = pp * 3; val top = pp * 13; val textSize = pp * 2.6f
        val label = "VORSCHAU " + timeLabel(SceneBus.previewAt)
        paint.textSize = textSize; paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        val tw = paint.measureText(label)
        paint.color = Px.hx("#0C1A12"); c.drawRoundRect(left, top, left + tw + pp * 2, top + textSize * 1.7f, pp, pp, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = pp * .3f; paint.color = Px.hx("#D9A441")
        c.drawRoundRect(left, top, left + tw + pp * 2, top + textSize * 1.7f, pp, pp, paint); paint.style = Paint.Style.FILL
        c.drawText(label, left + pp, top + textSize * 1.2f, paint)
        val k = ((SceneBus.previewUntil - now).toFloat() / SceneBus.PREVIEW_MS).coerceIn(0f, 1f)
        val by = top + textSize * 1.7f + pp * .6f
        paint.color = Px.hx("#0C1A12"); c.drawRect(left, by, left + tw + pp * 2, by + pp * .5f, paint)
        paint.color = Px.hx("#D9A441"); c.drawRect(left, by, left + (tw + pp * 2) * k, by + pp * .5f, paint)
    }

    private fun timeLabel(t: Long): String { val c = Calendar.getInstance().apply { timeInMillis = t }; return "%d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) }

    fun release() { exec.shutdownNow() }
}
