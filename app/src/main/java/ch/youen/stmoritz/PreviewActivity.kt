package ch.youen.stmoritz

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ScrollView

/** A scene above, words and buttons below; scrolls when the letters are large. */
abstract class SceneScreen : Screen() {
    lateinit var scene: SceneView
    fun lay(look: Look, minHeight: Int, back: Boolean, over: View?, below: View) {
        val u = ui; scene = SceneView(this).apply { this.look = look; minimumHeight = u.px(minHeight); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        val top = FrameLayout(this).apply { minimumHeight = u.px(minHeight); addView(scene, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) }
        if (back) { val b = u.row(0, u.iconButton(R.drawable.ic_back, "Zurück") { finish() }).apply { setPadding(u.px(20), u.px(12), u.px(20), 0) }; inset(b, true, false); top.addView(b, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)) }
        if (over != null) top.addView(over, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM).apply { setMargins(u.px(20), 0, u.px(20), u.px(16)) })
        below.setPadding(u.px(20), u.px(20), u.px(20), u.px(20))
        val root = u.column(0).apply { addView(top, u.lp(MATCH_PARENT, 0, 1f)); addView(below, u.lp()) }
        inset(root, false, true)
        setContentView(ScrollView(this).apply { setBackgroundColor(Ui.GROUND); isFillViewport = true; isVerticalScrollBarEnabled = false; addView(root, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)) })
    }
}

/** A place nobody has opened yet: four moods, then in. */
class PreviewActivity : SceneScreen() {
    private var place = 0; private var mood = 0
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); place = intent.getIntExtra("place", 0).coerceIn(0, Place.names.size - 1); mood = savedInstanceState?.getInt("mood") ?: 0; build() }
    private fun build() {
        val u = ui; val asks = Support.asks(this); val p = Prefs.of(this)
        val moods = u.segments(listOf("Tag", "Abend", "Nacht", "Winter"), mood) { mood = it; scene.look = Look(place, it) }
        val below = u.column(18, u.column(6, u.title(Place.names[place]), u.text(if (asks) "Dieser Ort ist gratis, wie alle anderen. Wenn dir die App gefällt, kannst du sie unterstützen." else if (place in Place.sheltered) "Dieser Ort ist gratis, wie alle anderen." else "Dieser Ort ist gratis, wie alle anderen. Er zeigt das Wetter, das bei dir gerade ist.", 15, Ui.MILD)))
        if (asks) below.addView(u.column(10, u.heading("Unterstützen und öffnen"), Support.amounts(this) { startActivity(Intent(this, ThanksActivity::class.java).putExtra("trial", true)); open() }), u.lp())
        val foot = u.column(10, u.button("Gratis öffnen", true) { if (asks) p.edit().putInt("opened_free", p.getInt("opened_free", 0) + 1).apply(); open() }.apply { minHeight = u.px(if (asks) 68 else 56) })
        if (asks) foot.addView(u.text(if (Support.trial(this)) "Nur zum Ansehen. Es wird nichts bezahlt." else "Zahlung einmalig über Google Play, kein Abo", 13, Ui.SOFT).apply { gravity = Gravity.CENTER }, u.lp())
        if (asks && p.getInt("opened_free", 0) >= 3) foot.addView(u.text("Nicht mehr fragen", 15, Ui.SAGE, true).apply { gravity = Gravity.CENTER; minHeight = u.px(48); u.role(this, "android.widget.Button"); setOnClickListener { Support.never(this@PreviewActivity); open() } }, u.lp())
        below.addView(foot, u.lp()); lay(Look(place, mood), 260, true, moods, below)
    }
    override fun onResume() { super.onResume(); Support.thanked = { startActivity(Intent(this, ThanksActivity::class.java)); open() }; Support.changed = { if (!isFinishing) build() } }
    override fun onPause() { super.onPause(); Support.thanked = null; Support.changed = null }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("mood", mood) }
    private fun open() { Opened.add(this, place); Prefs.of(this).edit().putInt("place", place).apply(); SceneBus.changed(); WeatherWorker.runNow(this); setResult(RESULT_OK); finish() }
}

class IntroActivity : SceneScreen() {
    private var asked = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); val u = ui; asked = savedInstanceState?.getBoolean("asked") ?: false
        lay(Look(11, 0), 260, false, null, u.column(20,
            u.column(8, u.pixelText(getString(R.string.app_name), 34, own = true), u.text("Dein Hintergrund zeigt das Wetter, das bei dir gerade ist. Dafür braucht die App einen Ort.", 17)),
            u.column(10, u.button("Ungefähren Standort erlauben", true) { asked = true; requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION), 1) }, u.button("Ort selbst eingeben", false) { startActivityForResult(Intent(this, LocationActivity::class.java).putExtra("search", true), 2) }),
            u.text("Kein Konto, keine Werbung. Der Ort geht nur an den Wetterdienst Open-Meteo.", 14, Ui.SOFT)))
    }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putBoolean("asked", asked) }
    private fun done() { Prefs.of(this).edit().putBoolean("intro", true).apply(); WeatherWorker.runNow(this); startActivity(Intent(this, MainActivity::class.java)); finish() }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) { Prefs.of(this).edit().putLong("loc_at", 0).putBoolean("loc_manual", false).apply(); done() }
        else if (grantResults.isNotEmpty()) startActivityForResult(Intent(this, LocationActivity::class.java).putExtra("search", true), 2)            // no second question: the town by hand
    }
    @Deprecated("Deprecated in Java") override fun onActivityResult(request: Int, result: Int, data: Intent?) { @Suppress("DEPRECATION") super.onActivityResult(request, result, data); if (request == 2 && result == RESULT_OK) done() }
}
