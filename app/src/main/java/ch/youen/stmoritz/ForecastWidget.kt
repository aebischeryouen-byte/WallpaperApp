package ch.youen.stmoritz

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import kotlin.math.max
import kotlin.math.roundToInt

/** How one widget looks and what it shows. */
data class WidgetLook(val count: Int = 6, val step: Int = 3, val sun: Boolean = true, val extra: Int = 0, val color: Int = 0, val ground: Int = 2, val large: Boolean = false) {
    fun pack() = "$count,$step,${if (sun) 1 else 0},$extra,$color,$ground,${if (large) 1 else 0}"
    fun says() = if (step == 1) L.f("%s Felder, jede Stunde", count) else L.f("%s Felder, alle %s Stunden", count, step)

    companion object {
        /** ground, ground of now, line, small letters */
        val COLORS = listOf("Grün" to listOf("#0C1A12", "#173D27", "#2F6B46", "#7FCB94"), "Messing" to listOf("#1A140A", "#43320F", "#7A5C24", "#E3BC6E"), "Blau" to listOf("#0A1420", "#163551", "#2C5F8A", "#8CC4EE"), "Grau" to listOf("#121413", "#343836", "#5C625F", "#C6CCC9"))
        const val RAIN = 1; const val WIND = 2
        fun parse(s: String?): WidgetLook = runCatching { val v = s!!.split(",").map { it.toInt() }
            WidgetLook(v[0].coerceIn(3, 6), if (v[1] in 1..3) v[1] else 3, v[2] == 1, v[3].coerceIn(0, 2), v[4].coerceIn(0, COLORS.size - 1), v[5].coerceIn(0, 2), v[6] == 1) }.getOrDefault(WidgetLook())
        /** A widget without settings of its own takes those of number 0, which the app keeps for new ones. */
        fun load(ctx: Context, id: Int): WidgetLook { val p = Prefs.of(ctx); return parse(p.getString("widget_$id", null) ?: p.getString("widget_0", null)) }
        fun save(ctx: Context, id: Int, look: WidgetLook) { Prefs.of(ctx).edit().putString("widget_$id", look.pack()).apply() }
    }
}

class ForecastWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        update(ctx, mgr, ids)
        WeatherWorker.schedule(ctx)
        if (WeatherRepo.load(ctx) == null) WeatherWorker.runNow(ctx)
    }
    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, options: Bundle) = update(ctx, mgr, intArrayOf(id))
    override fun onDeleted(ctx: Context, ids: IntArray) { val e = Prefs.of(ctx).edit(); ids.forEach { e.remove("widget_$it") }; e.apply() }

    companion object {
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            update(ctx, mgr, mgr.getAppWidgetIds(ComponentName(ctx, ForecastWidget::class.java)))
        }

        fun update(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            for (id in ids) { val o = mgr.getAppWidgetOptions(id); mgr.updateAppWidget(id, build(ctx, id, WidgetLook.load(ctx, id), o?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0, o?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0, true)) }
        }

        private fun scale(look: WidgetLook) = if (look.large) 1.25f else 1f
        /** The height in dp the lines need. */
        fun need(ctx: Context, look: WidgetLook) = 52 + (if (look.large) 5 else 0) + (28 + (if (look.extra > 0) 13 else 0)) * scale(look) * ctx.resources.configuration.fontScale

        /** width and height in dp, 0 if not known. taps: the hours answer to a touch, not so in the preview of the settings. */
        fun build(ctx: Context, id: Int, look: WidgetLook, width: Int, height: Int, taps: Boolean): RemoteViews {
            L.load(ctx)
            val f = WeatherRepo.load(ctx); val now = System.currentTimeMillis()
            val slots = if (f != null) WeatherRepo.nextSlots(f, now, look.count, look.step, look.sun) else emptyList()
            val preview = taps && SceneBus.previewActive(now); val c = WidgetLook.COLORS[look.color].second.map { Px.hx(it) }
            val k = scale(look) * ctx.resources.configuration.fontScale
            // large letters grow only as far as a slot is wide
            val room = ((if (width > 0) width else 340) - 8f) / look.count - 6
            val big = minOf(14 * k, room / 2.5f); val mid = minOf(11 * k, room / 3.1f); val tiny = minOf(10 * k, room / 4.3f)
            val low = height > 0 && height < need(ctx, look); val small = if (look.ground == 0) Px.mix(c[3], IVORY, .6) else c[3]
            val rv = RemoteViews(ctx.packageName, R.layout.widget_forecast); rv.removeAllViews(R.id.root)
            if (low) { val d = ctx.resources.displayMetrics.density; rv.setViewPadding(R.id.root, (4 * d).toInt(), (2 * d).toInt(), (4 * d).toInt(), (2 * d).toInt()) }
            fun put(s: Slot?, i: Int) {
                val v = RemoteViews(ctx.packageName, if (low) R.layout.widget_slot_low else R.layout.widget_slot)
                val sel = preview && s != null && s.time == SceneBus.previewAt
                v.setTextViewText(R.id.temp, if (s == null) "--" else Prefs.degrees(ctx, s.wx.temp)); v.setTextViewText(R.id.time, s?.label ?: L.t("lädt")); v.setImageViewBitmap(R.id.icon, icon(s?.icon ?: "cloud"))
                v.setTextViewTextSize(R.id.temp, TypedValue.COMPLEX_UNIT_DIP, big); v.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_DIP, mid); v.setTextViewTextSize(R.id.extra, TypedValue.COMPLEX_UNIT_DIP, tiny)
                v.setInt(R.id.fill, "setColorFilter", if (s?.kind == SlotKind.NOW) c[1] else c[0]); v.setInt(R.id.fill, "setImageAlpha", intArrayOf(0, 150, 255)[look.ground])
                v.setImageViewResource(R.id.line, if (sel) R.drawable.slot_line2 else R.drawable.slot_line); v.setInt(R.id.line, "setColorFilter", if (sel) BRASS else c[2])
                v.setTextColor(R.id.temp, if (sel) BRASS else IVORY); v.setTextColor(R.id.time, small); v.setTextColor(R.id.extra, small)
                if (look.large && !low && Build.VERSION.SDK_INT >= 31) { v.setViewLayoutWidth(R.id.icon, 32f, TypedValue.COMPLEX_UNIT_DIP); v.setViewLayoutHeight(R.id.icon, 27f, TypedValue.COMPLEX_UNIT_DIP) }
                if (s != null && look.extra > 0) { v.setViewVisibility(R.id.extra, View.VISIBLE); v.setTextViewText(R.id.extra, extra(s.wx, look.extra)) }
                if (s != null && taps) {
                    val tap = Intent(ctx, PreviewReceiver::class.java).putExtra("at", s.time).putExtra("slot", i)
                    v.setOnClickPendingIntent(R.id.slot, PendingIntent.getBroadcast(ctx, id * 10 + i, tap, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                }
                rv.addView(R.id.root, v)
            }
            if (slots.isEmpty()) put(null, 0) else slots.forEachIndexed { i, s -> put(s, i) }
            return rv
        }

        fun extra(w: Wx, kind: Int) = if (kind == WidgetLook.WIND) "${w.wind.roundToInt()}km/h" else { val mm = max(w.precip, 0.0); if (mm < .05) "0mm" else if (mm < 9.95) "%.1fmm".format(mm) else "${mm.roundToInt()}mm" }

        private val ICON = mapOf(
            "moon" to listOf(".##..", "##...", "##...", "##...", ".##.."),
            "sun" to listOf("..#..", ".###.", "#####", ".###.", "..#.."),
            "pcloud" to listOf("#.#..", ".#...", "#.##.", ".####", "....."),
            "ncloud" to listOf(".#...", "#....", "#.##.", ".####", "....."),
            "cloud" to listOf(".....", ".##..", "####.", "#####", "....."),
            "snow" to listOf("#.#.#", ".#.#.", "#.#.#", ".#.#.", "#.#.#"),
            "rain" to listOf(".##..", "####.", ".....", "#.#.#", ".#.#."),
            "storm" to listOf(".##..", "####.", "..#..", ".#...", "#...."),
            "fog" to listOf("#####", ".....", "#####", ".....", "#####"),
            "rise" to listOf("..#..", ".###.", "#####", ".....", "#####"),
            "set" to listOf(".....", "#####", ".###.", "..#..", "#####"),
        )

        private fun icon(name: String): Bitmap {
            val rows = ICON[name] ?: ICON.getValue("cloud")
            val color = when (name) { "sun", "rise", "set", "storm" -> Px.hx("#FFD43B"); "moon", "snow", "ncloud" -> Px.hx("#EDE8D5"); "rain" -> Px.hx("#5CE1FF"); else -> Px.hx("#9FB3AA") }
            val b = Bitmap.createBitmap(60, 50, Bitmap.Config.ARGB_8888); val c = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
            for ((y, row) in rows.withIndex()) for ((x, ch) in row.withIndex()) if (ch == '#') c.drawCircle(10f + x * 10f, 5f + y * 10f, 3.6f, p)
            return b
        }
    }
}

/** A tap on a slot: show that hour in the wallpaper for a few seconds. */
class PreviewReceiver : BroadcastReceiver() {
    companion object {
        private val main = Handler(Looper.getMainLooper())
        private var end: Runnable? = null
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        val at = intent.getLongExtra("at", 0L)
        val slot = intent.getIntExtra("slot", -1)
        val now = System.currentTimeMillis()
        if (slot == 0 || (SceneBus.previewActive(now) && at == SceneBus.previewAt)) {
            // "Jetzt", or the slot already shown: back to now at once
            SceneBus.previewUntil = 0; SceneBus.previewSlot = -1
            ForecastWidget.updateAll(ctx); SceneBus.changed(); return
        }
        // a new slot replaces the one shown, and the countdown starts again
        SceneBus.previewAt = at
        SceneBus.previewSlot = slot
        SceneBus.previewUntil = now + SceneBus.PREVIEW_MS
        ForecastWidget.updateAll(ctx)
        SceneBus.changed()
        // Return at once: a receiver that stays busy (goAsync) holds back the next tap until it ends.
        val app = ctx.applicationContext
        end?.let { main.removeCallbacks(it) }
        end = Runnable {
            if (!SceneBus.previewActive()) { SceneBus.previewSlot = -1; ForecastWidget.updateAll(app); SceneBus.changed() }
        }.also { main.postDelayed(it, SceneBus.PREVIEW_MS + 150) }
    }
}
