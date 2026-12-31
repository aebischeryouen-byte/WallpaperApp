package ch.youen.stmoritz

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Calendar
import java.util.concurrent.Executors

/** All places as pictures, by region. */
class PlacesPage(private val a: Activity, private val onPick: (Int) -> Unit) {
    private val u = Ui(a); private val exec = Executors.newSingleThreadExecutor()
    private class Cell(val view: LinearLayout, val frame: FrameLayout, val tick: View)
    private val cells = ArrayList<Cell>(); private val grid = u.column(14); private val chips = ArrayList<TextView>()
    private val groups = listOf("Alle", "Schweiz", "Europa", "Welt", "Erfunden"); private var group = 0
    private val scroll = ScrollView(a).apply { isVerticalScrollBarEnabled = false }
    private val auto = u.row(12)
    private val suggest = u.button("Ort vorschlagen", false) { a.startActivity(android.content.Intent(a, SuggestActivity::class.java)) }
    val view: View

    init {
        val bar = u.row(6); groups.forEachIndexed { i, n -> bar.addView(u.text(n, 14, Ui.IVORY, true).apply { gravity = Gravity.CENTER; minHeight = u.px(44); setPadding(u.px(13), 0, u.px(13), 0); u.role(this, "android.widget.Button"); setOnClickListener { group = i; lay(); scroll.scrollTo(0, 0) }; chips += this }) }
        val head = u.column(14, u.row(12).apply { addView(u.title("Orte"), u.share()); addView(u.text(L.f("%s Bilder, alle gratis", Place.names.size), 14, Ui.SOFT, own = true)) }, HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false; addView(bar) }).apply { setPadding(u.px(20), u.px(16), u.px(20), u.px(12)) }
        auto.apply { setPadding(u.px(14), u.px(12), u.px(14), u.px(12)); minimumHeight = u.px(64); addView(u.icon(R.drawable.ic_place, Ui.BRASS)); addView(u.column(2, u.text("Automatisch", 16, bold = true), u.text("In der Schweiz St. Moritz, sonst der nächste Ort", 14, Ui.SOFT)), u.share()); setOnClickListener { onPick(-1) }; u.role(this, "android.widget.Button") }
        for (p in Place.names.indices) {
            val image = ImageView(a).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
            val tick = FrameLayout(a).apply { background = u.shape(Ui.GROUND, 8); addView(u.icon(R.drawable.ic_check, Ui.SAGE), FrameLayout.LayoutParams(u.px(14), u.px(14), Gravity.CENTER)) }
            val frame = FrameLayout(a).apply { clipToOutline = true; addView(image, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); addView(tick, FrameLayout.LayoutParams(u.px(24), u.px(24), Gravity.END or Gravity.TOP).apply { setMargins(0, u.px(6), u.px(6), 0) }) }
            val cell = u.column(6).apply { addView(frame, u.lp(MATCH_PARENT, u.px(132))); addView(u.text(Place.breakable(p), 14, own = true).apply { hyphenationFrequency = android.text.Layout.HYPHENATION_FREQUENCY_FULL }, u.lp()); contentDescription = L.t(Place.names[p]); u.role(this, "android.widget.Button"); setOnClickListener { onPick(p) } }
            cells += Cell(cell, frame, tick)
            // painted once a month and kept, one after the other in the background
            exec.execute { val b = runCatching { picture(p) }.getOrNull() ?: return@execute; a.runOnUiThread { if (!a.isDestroyed) image.setImageDrawable(BitmapDrawable(a.resources, b).apply { isFilterBitmap = false }) } }
        }
        scroll.addView(grid.apply { setPadding(u.px(20), u.px(4), u.px(20), u.px(16)) }, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        view = u.column(0).apply { setBackgroundColor(Ui.GROUND); isClickable = true; addView(head, u.lp()); addView(scroll, u.lp(MATCH_PARENT, 0, 1f)) }
        lay(); refresh()
    }

    private fun lay() {
        for (i in 0 until grid.childCount) (grid.getChildAt(i) as? LinearLayout)?.takeIf { it !== auto }?.removeAllViews()
        grid.removeAllViews(); if (group == 0) grid.addView(auto, u.lp())
        val shown = Place.names.indices.filter { group == 0 || Place.group(it) == groups[group] }.sortedBy { groups.indexOf(Place.group(it)) }
        for (three in shown.chunked(3)) grid.addView(u.row(10).apply { gravity = Gravity.TOP; for (k in 0 until 3) addView(three.getOrNull(k)?.let { cells[it].view } ?: View(a), u.share()) }, u.lp())
        grid.addView(suggest, u.lp())
        chips.forEachIndexed { i, t -> val on = i == group; t.isSelected = on; t.setTextColor(if (on) Ui.GROUND else Ui.IVORY); t.background = u.touch(u.shape(if (on) Ui.BRASS else Ui.RAISED, 12), 12) }
    }

    /** Ticks and the frame of the chosen place. */
    fun refresh() {
        val now = Prefs.place(a)
        cells.forEachIndexed { p, c -> c.tick.visibility = if (Opened.has(a, p)) View.VISIBLE else View.GONE; c.frame.background = u.shape(Ui.PANEL, 12); c.frame.foreground = if (p == now) u.shape(Color.TRANSPARENT, 12, Ui.BRASS, 3) else null; c.view.isSelected = p == now }
        auto.background = u.touch(u.shape(Ui.PANEL, 14, if (now < 0) Ui.BRASS else 0, 3))
        auto.isSelected = now < 0
    }

    private fun picture(p: Int): Bitmap {
        val cal = Calendar.getInstance().apply { timeInMillis = SceneBus.clock(); set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 30) }; val month = cal.get(Calendar.MONTH) + 1
        val version = a.packageManager.getPackageInfo(a.packageName, 0).longVersionCode; val mine = "place_${version}_${month}_"
        if (p == 0) a.cacheDir.listFiles()?.filter { it.name.startsWith("place_") && !it.name.startsWith(mine) }?.forEach { it.delete() }
        val file = File(a.cacheDir, "$mine$p.png"); BitmapFactory.decodeFile(file.path)?.let { return it }
        val rows = Scene.minRows(p); val t = cal.timeInMillis
        val res = Scene.build(SceneInput(12.5, 7.0, 18.0, Astro.sun(t, 40.0, 9.0), Astro.moon(t, 46.5, 9.8).copy(alt = -20.0), Wx(8.0, 1, 26, 0.0, 0.0, 6.0, 270.0, 30000.0), month, 15, 40.0, rows, 1L, place = p, snowDepth = WeatherRepo.snowDepth(a, p, null)))
        val s = res.cols / Scene.cols(p); val shore = Scene.shoreRow(p) * s; val w = Scene.view(p) * s; val h = w * 118 / 100; val top = (shore - h * 62 / 100).coerceIn(0, res.rows - h); val left = (res.cols - w) / 2
        val b = Bitmap.createBitmap(IntArray(w * h) { res.color[(top + it / w) * res.cols + left + it % w] or (0xFF shl 24) }, w, h, Bitmap.Config.ARGB_8888)
        file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return b
    }
    fun close() { exec.shutdownNow() }
}
