package ch.youen.stmoritz

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

/** Live preview of the scene, as the wallpaper draws it. */
class SceneView(ctx: Context) : View(ctx) {
    private val renderer = SceneRenderer(ctx, SceneBus.app) { invalidate() }
    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable { invalidate() }
    private val onBus: () -> Unit = { handler.post { renderer.reloadForecast(); invalidate() } }
    var look: Look?
        get() = renderer.look
        set(v) { renderer.look = v; invalidate() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); SceneBus.listen(onBus) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); SceneBus.forget(onBus); handler.removeCallbacks(tick); renderer.release() }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { renderer.setSize(w, h) }
    fun refresh() { renderer.reloadForecast(); invalidate() }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_DOWN) { renderer.tap(e.x, e.y, System.currentTimeMillis()); return true }; return super.onTouchEvent(e) }
    override fun onDraw(canvas: Canvas) {
        val t0 = System.nanoTime()
        renderer.draw(canvas, System.currentTimeMillis(), true)
        SceneBus.app.frame(t0)
        handler.removeCallbacks(tick); handler.postDelayed(tick, (Prefs.frameMs(context) - 10 - (System.nanoTime() - t0) / 1_000_000).coerceAtLeast(4))
    }
}

/** The three parts of the app: the picture, the places, the days. */
class MainActivity : Screen() {
    private lateinit var scene: SceneView; private lateinit var places: PlacesPage; private lateinit var days: DaysPage
    private lateinit var name: TextView; private lateinit var weather: TextView; private lateinit var temp: TextView; private lateinit var set: TextView; private lateinit var ask: View; private var spoken = ""
    private val back: Any? = if (android.os.Build.VERSION.SDK_INT >= 33) android.window.OnBackInvokedCallback { show(0) } else null; private var listens = false
    private val pages = ArrayList<View>(); private val tabs = ArrayList<LinearLayout>()
    var tab = 0; private set
    private val onBus: () -> Unit = { runOnUiThread { showStatus() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Prefs.of(this).getBoolean("intro", false)) { startActivity(Intent(this, IntroActivity::class.java)); finish(); return }
        val u = ui; spoken = L.lang; scene = SceneView(this)
        name = u.text("", 24, bold = true); weather = u.text("", 15, Ui.SOFT); temp = u.pixelText("", 34)
        set = u.button("Als Hintergrund setzen", true) { setWallpaper() }
        ask = u.row(4).apply {
            background = u.touch(u.shape(Ui.RAISED, 14)); setPadding(u.px(14), u.px(6), u.px(4), u.px(6)); setOnClickListener { startActivity(Intent(this@MainActivity, SupportActivity::class.java)) }; u.role(this, "android.widget.Button")
            addView(u.icon(R.drawable.ic_heart, Ui.BRASS, 20)); addView(u.column(2, u.text("Gefällt dir die App?", 15, bold = true), u.text("Sie ist gratis und ohne Werbung. Spendier einen Espresso.", 13, Ui.MILD)).apply { setPadding(u.px(10), u.px(4), 0, u.px(4)) }, u.share())
            addView(u.iconButton(R.drawable.ic_close, "Schliessen", Ui.RAISED) { Support.later(this@MainActivity); visibility = View.GONE })
        }
        val sheet = u.column(16, ask, u.row(12).apply { addView(u.column(4, name, weather), u.share()); addView(temp) }, set).apply { background = u.shape(Ui.GROUND, 24); setPadding(u.px(20), u.px(20), u.px(20), u.px(36)); isClickable = true }
        val topBar = u.row(0).apply {
            setPadding(u.px(20), u.px(12), u.px(20), 0)
            addView(u.pixelText(getString(R.string.app_name), 21, own = true).apply { background = u.shape(Ui.GROUND, 12); setPadding(u.px(14), u.px(10), u.px(14), u.px(10)) }); addView(View(this@MainActivity), u.share(1))
            addView(u.iconButton(R.drawable.ic_settings, "Einstellungen") { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) })
        }
        inset(topBar, true, false)
        val picture = FrameLayout(this).apply {
            addView(topBar, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
            addView(sheet, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM).apply { bottomMargin = -u.px(24) })      // its lower corners hide behind the bar
        }
        places = PlacesPage(this) { pick(it) }; inset(places.view, true, false)
        days = DaysPage(this); inset(days.view, true, false)
        pages += listOf(picture, places.view, days.view)
        val stack = FrameLayout(this); pages.forEach { stack.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) }
        val nav = u.row(8).apply { setBackgroundColor(Ui.GROUND); setPadding(u.px(20), u.px(8), u.px(20), u.px(12)); isClickable = true }
        listOf(R.drawable.ic_image to "Bild", R.drawable.ic_place to "Orte", R.drawable.ic_day to "Tage").forEachIndexed { i, (id, label) ->
            val t = u.column(4).apply { gravity = Gravity.CENTER; minimumHeight = u.px(56); addView(u.icon(id, Ui.MILD, 20)); addView(u.text(label, 13, Ui.MILD, true).apply { gravity = Gravity.CENTER }, u.lp()); setOnClickListener { show(i) }; u.role(this, "android.widget.Button") }
            tabs += t; nav.addView(t, u.share())
        }
        inset(nav, false, true)
        val over = u.column(0).apply { addView(stack, u.lp(MATCH_PARENT, 0, 1f)); addView(nav, u.lp()) }
        setContentView(FrameLayout(this).apply { setBackgroundColor(Ui.GROUND); addView(scene, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); addView(over, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) })
        show(savedInstanceState?.getInt("tab") ?: 0)
        WeatherWorker.schedule(this); Support.connect(this)
        if ((WeatherRepo.load(this)?.at(System.currentTimeMillis())?.depth ?: -1.0) < 0) WeatherWorker.runNow(this)       // nothing yet, or from a version without the snow
        SceneBus.listen(onBus)
    }

    fun show(i: Int) {
        tab = i; pages.forEachIndexed { k, v -> v.visibility = if (k == i) View.VISIBLE else View.GONE }
        scene.visibility = if (i == 0) View.VISIBLE else View.GONE          // draws only while it is seen
        tabs.forEachIndexed { k, t -> val c = if (k == i) Ui.BRASS else Ui.MILD; t.isSelected = k == i; t.background = ui.touch(ui.shape(if (k == i) Ui.RAISED else Ui.GROUND, 12), 12)
            (t.getChildAt(0) as ImageView).imageTintList = android.content.res.ColorStateList.valueOf(c); (t.getChildAt(1) as TextView).setTextColor(c) }
        if (android.os.Build.VERSION.SDK_INT >= 33 && listens != (i != 0)) { listens = i != 0; val b = back as android.window.OnBackInvokedCallback; if (listens) onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, b) else onBackInvokedDispatcher.unregisterOnBackInvokedCallback(b) }
        if (i == 0) { ask.visibility = if (Support.asksAtStart(this)) View.VISIBLE else View.GONE; scene.refresh(); showStatus() }; if (i == 1) places.refresh(); if (i == 2) days.refresh()
    }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("tab", tab) }
    @Deprecated("Deprecated in Java") override fun onBackPressed() { if (::scene.isInitialized && tab != 0) show(0) else @Suppress("DEPRECATION") super.onBackPressed() }

    private fun pick(p: Int) {
        if (p >= 0 && !Opened.has(this, p)) { startActivityForResult(Intent(this, PreviewActivity::class.java).putExtra("place", p), 1); return }
        Prefs.of(this).edit().putInt("place", p).apply(); SceneBus.changed(); WeatherWorker.runNow(this); show(0)
    }
    @Deprecated("Deprecated in Java") override fun onActivityResult(request: Int, result: Int, data: Intent?) { @Suppress("DEPRECATION") super.onActivityResult(request, result, data); if (request == 1 && result == RESULT_OK) show(0) }

    private fun setWallpaper() {
        val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, SceneWallpaperService::class.java))
        runCatching { startActivity(i) }.onFailure { runCatching { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }.onFailure { say("Das geht hier nicht", "Dieses Handy kann keine Live Hintergründe zeigen.") } }
    }

    override fun onResume() { super.onResume(); if (!::scene.isInitialized) return; if (spoken != L.lang) { recreate(); return }; show(tab) }
    override fun onDestroy() { super.onDestroy(); SceneBus.forget(onBus); if (::places.isInitialized) places.close() }

    private fun showStatus() {
        val now = System.currentTimeMillis(); val f = WeatherRepo.load(this); val wx = f?.at(now); val chosen = Prefs.place(this)
        name.text = L.t(Place.names[if (chosen >= 0) chosen else Place.near(f?.lat ?: WeatherRepo.ST_MORITZ_LAT, f?.lon ?: WeatherRepo.ST_MORITZ_LON)])
        temp.text = if (wx == null) "" else Prefs.degrees(this, wx.temp)
        weather.text = if (wx == null) L.t("Wetter wird geladen") else L.f("Wetter für %s: %s", WeatherRepo.townName(this), WeatherRepo.words(wx.code)) + if (now - f.fetchedAt > 2 * 3_600_000L) L.f(", Stand %s", DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, L.locale).format(Date(f.fetchedAt))) else ""
        val mine = runCatching { WallpaperManager.getInstance(this).wallpaperInfo?.packageName == packageName }.getOrDefault(false)
        set.text = L.t(if (mine) "Läuft als Hintergrund" else "Als Hintergrund setzen")
        set.setTextColor(if (mine) Ui.IVORY else Ui.GROUND); set.background = ui.touch(if (mine) ui.shape(Ui.GROUND, 14, Ui.SAGE) else ui.shape(Ui.SAGE))
    }
}
