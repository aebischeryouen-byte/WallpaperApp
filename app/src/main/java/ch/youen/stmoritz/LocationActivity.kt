package ch.youen.stmoritz

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import java.util.concurrent.Executors

/** Where the weather is for: the phone's place, or a town typed in. */
class LocationActivity : Screen() {
    private val exec = Executors.newSingleThreadExecutor(); private var turn = 0
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); build() }
    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun build() {
        val u = ui; val p = Prefs.of(this); val manual = p.getBoolean("loc_manual", false); val gps = !manual && has(Manifest.permission.ACCESS_COARSE_LOCATION)
        val found = u.column(8)
        val field = EditText(this).apply {
            hint = L.t("Ort suchen, z.B. Bern"); setHintTextColor(Ui.SOFT); setTextColor(Ui.IVORY); textSize = 16f; typeface = u.plain; background = u.shape(Ui.RAISED, 12); minHeight = u.px(52); minimumHeight = u.px(52); setPadding(u.px(14), 0, u.px(14), 0)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS; imeOptions = EditorInfo.IME_ACTION_SEARCH
        }
        fun note(s: String) { found.removeAllViews(); found.addView(u.text(s, 15, Ui.SOFT), u.lp()) }
        fun go() {
            val q = field.text.toString().trim(); if (q.length < 2) { note("Gib mindestens zwei Buchstaben ein."); return }
            getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(field.windowToken, 0); note("Suche läuft."); val mine = ++turn
            exec.execute { val r = WeatherRepo.search(q); runOnUiThread { if (mine == turn && !isDestroyed) when {
                r == null -> note("Keine Verbindung. Prüfe das Internet und versuche es nochmals.")
                r.isEmpty() -> note("Nichts gefunden. Prüfe die Schreibweise.")
                else -> { found.removeAllViews(); for (t in r) found.addView(u.column(2, u.text(t.name, 16, bold = true, own = true), u.text(t.region, 14, Ui.SOFT, own = true)).apply { background = u.touch(u.shape(Ui.PANEL)); setPadding(u.px(14), u.px(12), u.px(14), u.px(12)); u.role(this, "android.widget.Button"); setOnClickListener { take(t) } }, u.lp()) }
            } } }
        }
        field.setOnEditorActionListener { _, a, _ -> if (a == EditorInfo.IME_ACTION_SEARCH || a == EditorInfo.IME_NULL) { go(); true } else false }
        val c = u.column(20, header("Ort"), u.text(L.f("Das Wetter auf dem Hintergrund und im Widget gilt für %s.", WeatherRepo.townName(this)), 16, Ui.MILD, own = true))
        c.addView(u.column(10, u.heading("Von Hand"), field, u.button("Suchen", true) { go() }, found), u.lp())
        val auto = u.column(10, u.heading("Mit dem Handy"), u.button(if (gps) "Standort neu bestimmen" else "Standort des Handys nehmen", false) { if (has(Manifest.permission.ACCESS_COARSE_LOCATION)) phone() else requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 1) })
        if (gps && asksAlways() && !has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) auto.addView(u.column(10, u.text("Unterwegs folgt das Wetter dir nur, wenn du den Standort immer erlaubst.", 15, Ui.SOFT), u.button("Immer erlauben", false) { requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 2) }), u.lp())
        c.addView(auto, u.lp()); page(c)
        if (intent.getBooleanExtra("search", false)) field.requestFocus()
    }
    /** The version for the Play Store does without the location in the background. */
    private fun asksAlways() = packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == true
    private fun take(t: WeatherRepo.Town) {
        Prefs.of(this).edit().putBoolean("loc_manual", true).putFloat("loc_lat", t.lat.toFloat()).putFloat("loc_lon", t.lon.toFloat()).putLong("loc_at", System.currentTimeMillis()).putString("loc_name", t.name).remove("loc_named").apply(); end()
    }
    private fun phone() { Prefs.of(this).edit().putBoolean("loc_manual", false).putLong("loc_at", 0).remove("loc_name").remove("loc_named").apply(); end() }
    private fun end() { WeatherWorker.runNow(this); setResult(RESULT_OK); finish() }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults); if (grantResults.isEmpty()) return
        if (requestCode == 1 && grantResults[0] == PackageManager.PERMISSION_GRANTED) phone()
        else if (requestCode == 1) say("Kein Standort", "Du kannst den Ort oben von Hand suchen, oder den Standort in den Android Einstellungen der App erlauben.") else build()
    }
    override fun onDestroy() { super.onDestroy(); exec.shutdownNow() }
}
