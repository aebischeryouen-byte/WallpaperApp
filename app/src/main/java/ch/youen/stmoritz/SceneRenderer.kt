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

/** A place as the app shows it before it is chosen: by day, in the evening, at night, in winter. */
data class Look(val place: Int, val mood: Int, val own: Set<String> = emptySet(), val text: String = "", val wx: Wx? = null) {
    val key get() = "$place/$mood/$own/$text/$wx"
    fun input(shift: Double, rows: Int): SceneInput {
        val hour = doubleArrayOf(13.0, 20.2, 23.0, 14.0)[mood]; val month = intArrayOf(7, 9, 8, 1)[mood]
        val sun = when (mood) { 0 -> Astro.Sky(42.0, 205.0); 1 -> Astro.Sky(1.5, 246.0); 2 -> Astro.Sky(-28.0, 330.0); else -> Astro.Sky(19.0, 200.0) }
        val moon = Astro.Moon(if (mood == 2) 34.0 else -20.0, 168.0, .86, true); val winter = mood == 3
        return SceneInput(hour, 6.5, 20.0, sun, moon, wx ?: Wx(if (winter) -3.0 else 16.0, if (mood == 2) 1 else 2, if (mood == 2) 14 else 32, 0.0, 0.0, 8.0, 270.0, 30000.0), month, 15, shift, rows, 1L,
            iceCm = if (winter) 40.0 else 0.0, weekday = 3, place = place, snowDepth = if (winter && Spots.of(place)?.never != true) .4 else 0.0, own = own, text = text)
    }
}

/** Builds the dotted picture in the background and draws it with the moving parts on top. */
class SceneRenderer(private val ctx: Context, private val meter: SceneBus.Meter, private val onReady: () -> Unit) {
    private var w = 0; private var h = 0
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    /** A finished picture with the measures of its place: the realistic view has finer dots than the pixel places. */
    private class Frame(val bmp: Bitmap, val dyn: SceneDyn, val size: Size)
    @Volatile private var front: Frame? = null
    @Volatile private var back: Frame? = null
    @Volatile private var building = false
    private var builtKey = ""
    private var builtT = 0L
    private var fadeFrom: Bitmap? = null; private var fadeSize: Size? = null
    private var fadeStart = 0L
    private var forecast: Forecast? = null
    private var forecastLoadedAt = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    /** p: dot pitch in px. The scene is a little wider than the screen, the home screen pages pan across it. */
    private inner class Size(val place: Int) {
        val p = w / Scene.view(place).toFloat()
        val bw = ceil(Scene.cols(place) * p).toInt()
        /** Wide or square screens show a window of the scene around the town, so the picture is never cut above the shore. */
        private val need = ceil(h / p).toInt()
        val rows = max(need, Scene.minRows(place))
        val bh = if (need < Scene.minRows(place)) ceil(Scene.minRows(place) * p).toInt() else h
        val yShift = if (bh <= h) 0f else (Scene.shoreRow(place) * p - h * .66f).coerceIn(0f, (bh - h).toFloat())
        val shoreY = (Scene.shoreRow(place) + 1) * p
    }
    @Volatile var xOffset = 0.5f
    /** Shows a place in a mood instead of the chosen one in the weather of now. */
    @Volatile var look: Look? = null
    private var builtLook: Look? = null

    fun setSize(width: Int, height: Int) {
        if (width == w && height == h) return
        w = width; h = height
        synchronized(this) { front = null; back = null; builtKey = "" }
    }

    /** A tap at screen position x, y: a ripple, a falling star, or after a double tap a firework. */
    fun tap(x: Float, y: Float, now: Long) { val z = front?.size ?: return; motion.tap(x + (z.bw - w) * xOffset, y + z.yShift, now, z.shoreY) }

    fun reloadForecast() { forecast = WeatherRepo.load(ctx); forecastLoadedAt = System.currentTimeMillis(); builtKey = "" }

    /** The place chosen in the app, or the nearest to the phone. */
    private fun place(lat: Double, lon: Double): Int = Prefs.place(ctx).let { if (it < 0) Place.near(lat, lon) else it }

    private fun place(): Int { look?.let { return it.place }; val f = forecast; val p = Prefs.of(ctx); return place(f?.lat ?: p.getFloat("loc_lat", 46.4985f).toDouble(), f?.lon ?: p.getFloat("loc_lon", 9.8384f).toDouble()) }

    private fun input(t: Long, cloudShift: Double, rows: Int): SceneInput {
        look?.let { return it.input(cloudShift, rows) }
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
        val at = place(lat, lon); val wx = f?.let { if (SceneBus.previewActive() || abs(t - System.currentTimeMillis()) > 60 * 60_000L) it.at(t) else WeatherRepo.ahead(ctx, it, t) }
        return SceneInput(hour, h(f?.sunriseOn(dayStart), 7.8), h(f?.sunsetOn(dayStart), 17.0),
            Astro.sun(t, lat, lon), Astro.moon(t, lat, lon), wx, month, day, cloudShift, rows, t / 3_600_000L,
            if (sim > 0) -1.0 else WeatherRepo.iceCm(ctx, at), cal.get(Calendar.DAY_OF_WEEK), sim > 0, p.getInt("storm_g", 0),
            at, cal.get(Calendar.YEAR), if (sim > 0) -1.0 else WeatherRepo.snowDepth(ctx, at, wx), lat, launchAt(at, t),
            Days.on(Days.list(ctx), cal.get(Calendar.YEAR), month, day) + Days.today(ctx), Days.text(ctx, cal.get(Calendar.YEAR), month, day), Days.off(ctx))
    }

    private fun launchAt(place: Int, t: Long) = if (place == Place.STARTPLATZ) WeatherRepo.launch(ctx, t)?.first ?: 0L else 0L

    private fun buildBitmap(inp: SceneInput, z: Size, into: Bitmap?): Frame {
        val t0 = System.nanoTime(); val res = Scene.build(inp)
        val bmp = if (into != null && into.width == z.bw && into.height == z.bh) into else Bitmap.createBitmap(z.bw, z.bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(Color.BLACK)
        val pp = z.p * Scene.cols(z.place) / res.cols; val rd = pp * 0.4f
        val pt = Paint(Paint.ANTI_ALIAS_FLAG)
        if (z.place == Place.ST_MORITZ_LAKE || Place.isPoster(z.place)) {
            // between the fine dots the picture shines through softly, so it looks almost like a photo
            val small = Bitmap.createBitmap(IntArray(res.cols * res.rows) { Px.mul(res.color[it], .74) or (0xFF shl 24) }, res.cols, res.rows, Bitmap.Config.ARGB_8888)
            c.drawBitmap(small, null, android.graphics.RectF(0f, 0f, res.cols * pp, res.rows * pp), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        for (r in 0 until res.rows) for (col in 0 until res.cols) {
            val i = r * res.cols + col
            pt.color = res.color[i]
            // halftone: brighter dots are larger, dark ones shrink toward black
            val v = res.color[i]; val lum = (0.3f * Px.r(v) + 0.59f * Px.g(v) + 0.11f * Px.b(v)) / 255f
            val tone = (0.55f + 0.75f * sqrt(lum)).coerceIn(0.55f, 1.12f)
            val rad = when (res.size[i]) { Scene.SIZE_BIG -> rd * 1.22f; Scene.SIZE_SMALL -> rd * 0.7f; else -> rd * tone }
            c.drawCircle(col * pp + pp / 2, r * pp + pp / 2, rad, pt)
        }
        meter.build = (System.nanoTime() - t0) / 1e6
        return Frame(bmp, res.dyn, z)
    }

    /** Draws one frame. Returns true while a fade is running. */
    fun draw(canvas: Canvas, now: Long, live: Boolean): Boolean {
        if (w == 0 || h == 0) return false
        if (forecast == null || now - forecastLoadedAt > 5 * 60_000L) reloadForecast()
        val preview = look == null && SceneBus.previewActive(now)
        val t = if (preview) SceneBus.previewAt else now
        val z = Size(place())
        val wind = forecast?.at(t)?.wind ?: 5.0
        val at = if (z.place == Place.ST_MORITZ_LAKE || Place.isPoster(z.place)) now - now % 12_000 else now          // the fine pictures take longer to build: at most every 12 seconds
        val shift = if (live) at / 1000.0 * (0.02 + wind * 0.004) else now / 60_000.0 * 0.6
        val step = if (z.place == Place.ST_MORITZ_LAKE) 2 else 1
        val key = "${t / 60_000}|${z.place}|${(shift / step).toInt()}|${forecast?.fetchedAt}|${Prefs.simDate(ctx)}|${Prefs.place(ctx)}|${launchAt(z.place, now)}|$preview|$w|$h|${look?.key}|${Prefs.of(ctx).getInt("days_rev", 0)}"
        if (front == null) {
            front = buildBitmap(input(t, shift, z.rows), z, null); builtKey = key; builtT = t; builtLook = look
        } else if (key != builtKey && !building) {
            building = true
            val jump = abs(t - builtT) > 20 * 60_000L || front?.size?.place != z.place || builtLook != look
            builtT = t; builtLook = look
            val inp = input(t, shift, z.rows); val target = back?.bmp
            builtKey = key
            exec.execute {
                val made = runCatching { buildBitmap(inp, z, target) }.getOrNull()
                if (made == null) { main.post { building = false }; return@execute }     // keep the last picture
                main.post {
                    synchronized(this) {
                        if (live && jump) { fadeFrom = front?.bmp?.copy(Bitmap.Config.ARGB_8888, false); fadeSize = front?.size; fadeStart = System.currentTimeMillis() }
                        back = front; front = made
                    }
                    building = false
                    onReady()
                }
            }
        }
        val f = front ?: return false
        val off = xOffset.coerceIn(0f, 1f)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(f.bmp, -(f.size.bw - w) * off, -f.size.yShift, null)
        var fading = false
        val old = fadeFrom; val oz = fadeSize
        if (old != null && oz != null) {
            val k = (now - fadeStart) / 700f
            if (k >= 1f || !live) { fadeFrom = null } else {
                paint.alpha = ((1 - k) * 255).toInt().coerceIn(0, 255); canvas.drawBitmap(old, -(oz.bw - w) * off, -oz.yShift, paint); paint.alpha = 255; fading = true
            }
        }
        canvas.save()
        canvas.translate(-(f.size.bw - w) * off, -f.size.yShift)
        pen.c = canvas; motion.draw(pen, f.dyn, now, live, f.size.p, f.size.bw, f.size.bh)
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

    private fun drawPreviewTag(c: Canvas, now: Long) {
        val pp = w / Scene.VIEW.toFloat()
        val left = pp * 3; val top = pp * 13; val textSize = pp * 2.6f
        val label = L.t("VORSCHAU") + " " + timeLabel(SceneBus.previewAt)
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
