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
    private var fadeFrom: Bitmap? = null
    private var fadeStart = 0L
    private var forecast: Forecast? = null
    private var forecastLoadedAt = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flakes = ArrayList<FloatArray>()
    private var flakeKind = -1
    private var lastFrame = 0L
    private var flashUntil = 0L

    val p get() = w / Scene.COLS.toFloat()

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
            Astro.sun(t, lat, lon), Astro.moon(t, lat, lon), f?.at(t), month, day, cloudShift, rows, t / 3_600_000L)
    }

    private fun buildBitmap(inp: SceneInput, into: Bitmap?): Pair<Bitmap, SceneDyn> {
        val res = Scene.build(inp)
        val bmp = if (into != null && into.width == w && into.height == h) into else Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(Color.BLACK)
        val pp = p; val rd = pp * 0.36f
        val pt = Paint(Paint.ANTI_ALIAS_FLAG)
        for (r in 0 until res.rows) for (col in 0 until res.cols) {
            val i = r * res.cols + col
            pt.color = res.color[i]
            val rad = when (res.size[i]) { Scene.SIZE_BIG -> rd * 1.15f; Scene.SIZE_SMALL -> rd * 0.7f; else -> rd }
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
            val (b, d) = buildBitmap(input(t, shift, rows), null); front = b; dyn = d; builtKey = key
        } else if (key != builtKey && !building) {
            building = true
            val wasPreview = builtKey.contains("|true|") != preview
            val inp = input(t, shift, rows); val target = back
            builtKey = key
            exec.execute {
                val (b, d) = buildBitmap(inp, target)
                main.post {
                    synchronized(this) {
                        if (live && wasPreview) { fadeFrom = front?.copy(Bitmap.Config.ARGB_8888, false); fadeStart = System.currentTimeMillis() }
                        back = front; front = b; dyn = d
                    }
                    building = false
                    onReady()
                }
            }
        }
        val f = front ?: return false
        canvas.drawBitmap(f, 0f, 0f, null)
        var fading = false
        fadeFrom?.let { old ->
            val k = (now - fadeStart) / 700f
            if (k >= 1f || !live) { fadeFrom = null } else {
                paint.alpha = ((1 - k) * 255).toInt(); canvas.drawBitmap(old, 0f, 0f, paint); paint.alpha = 255; fading = true
            }
        }
        dyn?.let { drawMoving(canvas, it, now, live) }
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
                val px = cx - 3.5 + ax * .9 * cos(a)
                val dirx = if (sin(a) > 0) -1 else 1
                val x = (px * pp).toFloat(); val y = (py * pp + pp / 2).toFloat()
                val body = if (d.night) Px.mul(bodies[i], .55) else bodies[i]
                val r = rd * 1.1f
                for (k in 0 until 8) dot(c, x + k * pp, y, r, body)
                for (k in 2 until 6) dot(c, x + k * pp, y - pp, r, if (k == 2 || k == 5) Px.mul(body, .8) else Px.mul(Px.hx("#9CB0B8"), if (d.night) .5 else 1.0))
                for (k in intArrayOf(1, 6)) dot(c, x + k * pp, y + pp, r, Color.rgb(20, 20, 20))
                val front = x + if (dirx > 0) 7 * pp else 0f; val back = x + if (dirx > 0) 0f else 7 * pp
                dot(c, back, y, r, Px.hx("#FF4A3C")); dot(c, front, y, r, Px.hx("#FFF6D8"))
                if (d.night) for (k in 1 until 8) {
                    paint.alpha = ((0.55 - k * 0.07) * 255).toInt().coerceAtLeast(0)
                    for (dy in -(k / 3)..(k / 3)) { paint.color = Px.hx("#FFF6D8"); paint.alpha = ((0.5 - k * 0.06) * 255).toInt().coerceAtLeast(0); c.drawCircle(front + dirx * k * pp, y + dy * pp, rd, paint) }
                    paint.alpha = 255
                }
            }
        }
        // snow or rain
        if (d.precip != 0) {
            val n = (25 + d.precipAmount * 70).toInt().coerceAtMost(180)
            if (flakeKind != d.precip || flakes.size != n) {
                val r = Random(9); flakes.clear(); flakeKind = d.precip
                repeat(n) { flakes += floatArrayOf(r.nextFloat() * w, r.nextFloat() * h * .85f, r.nextFloat()) }
            }
            val snow = d.precip == 1
            for (fl in flakes) {
                if (live) {
                    val vy = if (snow) pp * (1.6f + fl[2]) else pp * 14f
                    fl[1] += vy * dt
                    fl[0] += ((d.windX * (if (snow) 0.08 else 0.25)).toFloat() * pp + if (snow) sin(now / 700.0 + fl[2] * 10).toFloat() * pp * .4f else 0f) * dt
                    if (fl[1] > h * .9f) { fl[1] = -pp; fl[0] = (fl[0] * 7919 % w + w) % w }
                    if (fl[0] < 0) fl[0] += w; if (fl[0] > w) fl[0] -= w
                }
                if (snow) dot(c, fl[0], fl[1], rd * (0.6f + fl[2] * 0.5f), Color.rgb(228, 236, 232))
                else { paint.color = Color.argb(170, 92, 225, 255); paint.strokeWidth = rd * .6f
                    c.drawLine(fl[0], fl[1], fl[0] - (d.windX * 0.05).toFloat() * pp, fl[1] + pp * 2.2f, paint) }
            }
        }
        // lightning
        if (d.storm && live) {
            if (now > flashUntil + 6000 && Random(now / 3000).nextDouble() < 0.02) flashUntil = now + 140
            if (now < flashUntil) c.drawColor(Color.argb(60, 230, 236, 255))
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
