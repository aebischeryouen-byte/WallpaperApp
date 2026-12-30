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
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import kotlin.math.roundToInt

class ForecastWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        update(ctx, mgr, ids)
        WeatherWorker.schedule(ctx)
        if (WeatherRepo.load(ctx) == null) WeatherWorker.runNow(ctx)
    }

    companion object {
        private val SLOTS = intArrayOf(R.id.slot0, R.id.slot1, R.id.slot2, R.id.slot3, R.id.slot4, R.id.slot5)
        private val TEMPS = intArrayOf(R.id.temp0, R.id.temp1, R.id.temp2, R.id.temp3, R.id.temp4, R.id.temp5)
        private val ICONS = intArrayOf(R.id.icon0, R.id.icon1, R.id.icon2, R.id.icon3, R.id.icon4, R.id.icon5)
        private val TIMES = intArrayOf(R.id.time0, R.id.time1, R.id.time2, R.id.time3, R.id.time4, R.id.time5)

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            update(ctx, mgr, mgr.getAppWidgetIds(ComponentName(ctx, ForecastWidget::class.java)))
        }

        fun update(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val f = WeatherRepo.load(ctx)
            val now = System.currentTimeMillis()
            val slots = if (f != null) WeatherRepo.todaySlots(f, now) else emptyList()
            val sel = if (SceneBus.previewActive(now)) SceneBus.previewSlot else -1
            val rv = RemoteViews(ctx.packageName, R.layout.widget_forecast)
            for (i in 0 until 6) {
                val s = slots.getOrNull(i)
                if (s == null && !(i == 0 && slots.isEmpty())) { rv.setViewVisibility(SLOTS[i], View.GONE); continue }
                rv.setViewVisibility(SLOTS[i], View.VISIBLE)
                if (s == null) {   // no weather yet
                    rv.setTextViewText(TEMPS[i], "--"); rv.setTextViewText(TIMES[i], "lädt"); rv.setImageViewBitmap(ICONS[i], icon("cloud"))
                    continue
                }
                rv.setTextViewText(TEMPS[i], "${s.wx.temp.roundToInt()}°")
                rv.setTextViewText(TIMES[i], s.label)
                rv.setImageViewBitmap(ICONS[i], icon(s.icon))
                rv.setInt(SLOTS[i], "setBackgroundResource", when { i == sel -> R.drawable.slot_sel; s.kind == SlotKind.NOW -> R.drawable.slot_now; else -> R.drawable.slot_bg })
                rv.setTextColor(TEMPS[i], if (i == sel) Px.hx("#D9A441") else Px.hx("#EDE8D5"))
                val tap = Intent(ctx, PreviewReceiver::class.java).putExtra("at", s.time).putExtra("slot", i)
                rv.setOnClickPendingIntent(SLOTS[i], PendingIntent.getBroadcast(ctx, 100 + i, tap, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
            mgr.updateAppWidget(ids, rv)
        }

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
        if (slot == 0 || (SceneBus.previewActive(now) && slot == SceneBus.previewSlot)) {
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
