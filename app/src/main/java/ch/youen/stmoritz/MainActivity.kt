package ch.youen.stmoritz

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

/** Live preview of the scene, as the wallpaper draws it. */
class SceneView(ctx: Context) : View(ctx) {
    private val renderer = SceneRenderer(ctx, SceneBus.app) { invalidate() }
    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable { invalidate() }
    private val onBus: () -> Unit = { handler.post { renderer.reloadForecast(); invalidate() } }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); SceneBus.listen(onBus) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); SceneBus.forget(onBus); handler.removeCallbacks(tick); renderer.release() }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { renderer.setSize(w, h) }
    fun refresh() { renderer.reloadForecast(); renderer.setSize(width, height); invalidate() }
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: android.view.MotionEvent): Boolean { if (e.action == android.view.MotionEvent.ACTION_DOWN) { renderer.tap(e.x, e.y, System.currentTimeMillis()); return true }; return super.onTouchEvent(e) }
    override fun onDraw(canvas: Canvas) {
        val t0 = System.nanoTime()
        renderer.draw(canvas, System.currentTimeMillis(), true)
        SceneBus.app.frame(t0)
        handler.removeCallbacks(tick); handler.postDelayed(tick, (Prefs.frameMs(context) - 10 - (System.nanoTime() - t0) / 1_000_000).coerceAtLeast(4))
    }
}

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var preview: SceneView
    private lateinit var placeButton: Button; private lateinit var meter: TextView
    private val clock = Handler(Looper.getMainLooper())
    private val measure = object : Runnable { override fun run() { showMeter(); clock.postDelayed(this, 2_000) } }
    private val ivory = Color.parseColor("#EDE8D5"); private val green = Color.parseColor("#7FCB94"); private val brass = Color.parseColor("#D9A441")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); setPadding((20 * dp).toInt(), (12 * dp).toInt(), (20 * dp).toInt(), (20 * dp).toInt()) }
        fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = s; textSize = size; setTextColor(color); typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
            setPadding(0, (6 * dp).toInt(), 0, (6 * dp).toInt())
        }
        fun button(s: String, onClick: () -> Unit) = Button(this).apply {
            text = s; isAllCaps = false; setTextColor(Color.BLACK); typeface = Typeface.MONOSPACE
            background = android.graphics.drawable.GradientDrawable().apply { setColor(green); cornerRadius = 10 * dp }
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (48 * dp).toInt()).apply { topMargin = (8 * dp).toInt() }
        }
        root.addView(text(getString(R.string.app_name).uppercase(), 22f, brass, true))
        preview = SceneView(this)
        val ph = (resources.displayMetrics.heightPixels * 0.42f).toInt()
        val pw = (ph * resources.displayMetrics.widthPixels.toFloat() / resources.displayMetrics.heightPixels).toInt()
        val frame = LinearLayout(this).apply { gravity = Gravity.CENTER_HORIZONTAL; addView(preview, LinearLayout.LayoutParams(pw, ph)) }
        root.addView(frame)
        status = text("", 13f, green)
        root.addView(status)
        placeButton = button("") { startActivity(Intent(this, PlacesActivity::class.java)) }
        root.addView(placeButton)
        root.addView(button("Als Live Hintergrund setzen") {
            val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, SceneWallpaperService::class.java))
            runCatching { startActivity(i) }.onFailure { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
        })
        root.addView(button("Standort erlauben") {
            if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 1)
            else requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 2)
        })
        root.addView(button("Wetter jetzt laden") { WeatherWorker.runNow(this); status.text = "Lade Wetter …" })

        root.addView(text("Animation", 15f, ivory, true))
        val mode = RadioGroup(this)
        listOf("Automatisch (Stromsparmodus: statisch)", "Immer live", "Immer statisch").forEachIndexed { i, s ->
            mode.addView(RadioButton(this).apply { text = s; id = 10 + i; setTextColor(ivory); typeface = Typeface.MONOSPACE; buttonTintList = android.content.res.ColorStateList.valueOf(green) })
        }
        mode.check(10 + Prefs.mode(this))
        mode.setOnCheckedChangeListener { _, id -> Prefs.of(this).edit().putInt("mode", id - 10).apply(); SceneBus.changed() }
        root.addView(mode)

        root.addView(text("Bildrate", 15f, ivory, true))
        val rate = RadioGroup(this)
        listOf("Sparsam (8 Bilder pro Sekunde)", "Normal (15)", "Flüssig (30, braucht mehr Akku)").forEachIndexed { i, s ->
            rate.addView(RadioButton(this).apply { text = s; id = 40 + i; setTextColor(ivory); typeface = Typeface.MONOSPACE; buttonTintList = android.content.res.ColorStateList.valueOf(green) })
        }
        rate.check(40 + Prefs.of(this).getInt("rate", 1))
        rate.setOnCheckedChangeListener { _, id -> Prefs.of(this).edit().putInt("rate", id - 40).apply(); SceneBus.app.reset(); SceneBus.wall.reset() }
        root.addView(rate)
        meter = text("", 12f, green)
        root.addView(meter)

        root.addView(text("Datum testen (Ereignisse zeigen sich zu jeder Tageszeit)", 15f, ivory, true))
        val sim = RadioGroup(this)
        val sims = listOf(0 to "Heute", 1220 to "20. Dezember", 1231 to "31. Dezember (Feuerwerk)", 128 to "28. Januar (Autos)", 207 to "7. Februar (Pferderennen)",
            313 to "13. März (Skimarathon)", 328 to "28. März (Ostern 2027)", 623 to "23. Juni (Sankt Hans in Kopenhagen)", 715 to "15. Juli (Segelboote)", 801 to "1. August (Feuerwerk)", 815 to "15. August (Feuerwerk in Italien)", 1015 to "15. Oktober (Lärchen)", 1031 to "31. Oktober (Halloween)", 1206 to "6. Dezember (St. Nikolaus in Fribourg)", 1224 to "24. Dezember (Heiligabend)")
        sims.forEachIndexed { i, (v, s) -> sim.addView(RadioButton(this).apply { text = s; id = 20 + i; setTextColor(ivory); typeface = Typeface.MONOSPACE; buttonTintList = android.content.res.ColorStateList.valueOf(green) }) }
        sim.check(20 + sims.indexOfFirst { it.first == Prefs.simDate(this) }.coerceAtLeast(0))
        sim.setOnCheckedChangeListener { _, id -> Prefs.of(this).edit().putInt("sim", sims[id - 20].first).apply(); SceneBus.changed(); preview.refresh() }
        root.addView(sim)
        root.addView(text("Widget: lange auf den Startbildschirm drücken, Widgets, ${getString(R.string.app_name)}.", 12f, green))

        setContentView(ScrollView(this).apply { fitsSystemWindows = true; setBackgroundColor(Color.BLACK); addView(root) })
        WeatherWorker.schedule(this)
        if ((WeatherRepo.load(this)?.at(System.currentTimeMillis())?.depth ?: -1.0) < 0) WeatherWorker.runNow(this)       // nothing yet, or from a version without the snow
        SceneBus.listen(onBus)
    }

    private val onBus: () -> Unit = { runOnUiThread { showStatus() } }

    override fun onResume() { super.onResume(); preview.refresh(); showStatus(); clock.post(measure) }
    override fun onPause() { super.onPause(); clock.removeCallbacks(measure) }

    /** How the phone copes: from this preview and, if it is set, from the wallpaper itself. */
    private fun showMeter() {
        fun line(n: String, m: SceneBus.Meter) = if (m.ms == 0.0) "$n: noch nichts gemessen" else "$n: %.1f ms pro Bild, %.0f Bilder/s, neues Bild %.0f ms".format(m.ms, m.fps, m.build)
        meter.text = "Messung auf deinem Handy\n" + line("Vorschau", SceneBus.app) + "\n" + line("Hintergrund", SceneBus.wall)
    }
    override fun onDestroy() { super.onDestroy(); SceneBus.forget(onBus) }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Prefs.of(this).edit().putLong("loc_at", 0).apply()
        WeatherWorker.runNow(this); showStatus()
    }

    private fun showStatus() {
        val f = WeatherRepo.load(this)
        val loc = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val bg = checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        val wx = f?.at(System.currentTimeMillis())
        status.text = buildString {
            append(if (f == null) "Noch kein Wetter" else "Wetter: %.0f°, Code %d, Wolken %d%%  (%s)".format(wx!!.temp, wx.code, wx.cloud,
                DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(f.fetchedAt))))
            append("\nStandort: ").append(if (!loc) "aus (St. Moritz)" else if (bg) "an, auch im Hintergrund" else "an, nur wenn die App offen ist")
            if (f != null) append("  %.2f, %.2f".format(f.lat, f.lon))
            val pl = Prefs.place(this@MainActivity).let { if (it >= 0) it else Place.near(f?.lat ?: 46.5, f?.lon ?: 9.8) }
            val sd = WeatherRepo.snowDepth(this@MainActivity, pl, wx)
            placeButton.text = "Ort: " + (if (Prefs.place(this@MainActivity) < 0) "Automatisch, " else "") + Place.names[pl]
            if (pl == Place.STARTPLATZ) WeatherRepo.launch(this@MainActivity, System.currentTimeMillis())?.let { append("\nNächster Start: ").append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it.first))).append(", ").append(it.second) }
            append("\nBild: Wetter in 15 Minuten, ").append(Place.names[pl]).append(if (sd < 0) "" else ", Schnee %.0f cm".format(sd * 100)).append(if (pl == Place.BERGSEE && sd >= 0) " an deinem Standort" else "")
            val ice = WeatherRepo.iceCm(this@MainActivity, pl)
            if (pl == Place.BERGSEE || Place.isStMoritz(pl)) append(if (pl == Place.BERGSEE) "\nBergsee: " else "\nSt. Moritzersee: ").append(when { ice < 0 -> "noch unbekannt"; ice == 0.0 -> "offen"; ice < 10 -> "dünnes Eis, ca. %.0f cm (geschätzt)".format(ice); else -> "gefroren, ca. %.0f cm (geschätzt)".format(ice) })
        }
    }
}
