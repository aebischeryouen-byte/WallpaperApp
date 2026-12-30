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

    val p get() = w / Scene.VIEW.toFloat()
    /** The scene is a little wider than the screen; the home screen pages pan across it. */
    private val bw get() = ceil(Scene.COLS * p).toInt()
    /** Wide or square screens show a window of the scene around the town, so the picture is never cut above the shore. */
    private val rows get() = max(ceil(h / p).toInt(), MIN_ROWS)
    private val bh get() = if (ceil(h / p).toInt() < MIN_ROWS) ceil(MIN_ROWS * p).toInt() else h
    private val yShift get() = if (bh <= h) 0f else (Scene.SHORE_ROW * p - h * .66f).coerceIn(0f, (bh - h).toFloat())
    @Volatile var xOffset = 0.5f

    fun setSize(width: Int, height: Int) {
        if (width == w && height == h) return
        w = width; h = height
        synchronized(this) { front = null; back = null; builtKey = "" }
    }

    /** A tap at screen position x, y: a ripple, a falling star, or after a double tap a firework. */
    fun tap(x: Float, y: Float, now: Long) { if (w > 0) motion.tap(x + (bw - w) * xOffset, y + yShift, now, (Scene.SHORE_ROW + 1) * p) }

    fun reloadForecast() { forecast = WeatherRepo.load(ctx); forecastLoadedAt = System.currentTimeMillis(); builtKey = "" }

    /** The place chosen in the app, or the nearest to the phone. */
    private fun place(lat: Double, lon: Double): Int = Prefs.place(ctx).let { if (it < 0) Place.near(lat, lon) else it }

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
            if (sim > 0) -1.0 else WeatherRepo.iceCm(ctx), cal.get(Calendar.DAY_OF_WEEK), sim > 0, p.getInt("storm_g", 0),
            place(lat, lon), cal.get(Calendar.YEAR), if (sim > 0) -1.0 else WeatherRepo.snowDepth(ctx, place(lat, lon)))
    }

    private fun buildBitmap(inp: SceneInput, into: Bitmap?): Pair<Bitmap, SceneDyn> {
        val res = Scene.build(inp)
        val bmp = if (into != null && into.width == bw && into.height == bh) into else Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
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
        val rows = rows
        val wind = forecast?.at(t)?.wind ?: 5.0
        val shift = if (live) now / 1000.0 * (0.02 + wind * 0.004) else now / 60_000.0 * 0.6
        val key = "${t / 60_000}|${shift.toInt()}|${forecast?.fetchedAt}|${Prefs.simDate(ctx)}|${Prefs.place(ctx)}|$preview|$w|$h"
        if (front == null) {
            val (b, d) = buildBitmap(input(t, shift, rows), null); front = b; dyn = d; builtKey = key; builtT = t
        } else if (key != builtKey && !building) {
            building = true
            val jump = abs(t - builtT) > 20 * 60_000L
            builtT = t
            val inp = input(t, shift, rows); val target = back
            builtKey = key
            exec.execute {
                val made = runCatching { buildBitmap(inp, target) }.getOrNull()
                if (made == null) { main.post { building = false }; return@execute }     // keep the last picture
                val (b, d) = made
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
        canvas.translate(-(bw - w) * xOffset.coerceIn(0f, 1f), -yShift)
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

    private val motion = Motion()
    private val pen = object : Pen {
        var c: Canvas? = null
        override fun dot(x: Float, y: Float, r: Float, color: Int, alpha: Int) { paint.style = Paint.Style.FILL; paint.color = color; paint.alpha = alpha.coerceIn(0, 255); c!!.drawCircle(x, y, r, paint); paint.alpha = 255 }
        override fun ring(x: Float, y: Float, r: Float, width: Float, color: Int, alpha: Int) { paint.style = Paint.Style.STROKE; paint.strokeWidth = width; paint.color = color; paint.alpha = alpha.coerceIn(0, 255); c!!.drawCircle(x, y, r, paint); paint.style = Paint.Style.FILL; paint.alpha = 255 }
        override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, alpha: Int) { paint.strokeWidth = width; paint.strokeCap = Paint.Cap.ROUND; paint.color = color; paint.alpha = alpha.coerceIn(0, 255); c!!.drawLine(x0, y0, x1, y1, paint); paint.alpha = 255 }
        override fun wash(color: Int, alpha: Int) { c!!.drawColor((color and 0xFFFFFF) or (alpha shl 24)) }
    }

    private fun drawMoving(c: Canvas, d: SceneDyn, now: Long, live: Boolean) { pen.c = c; motion.draw(pen, d, now, live, p, bw, bh) }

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

    private companion object { const val MIN_ROWS = 176 }
}
