package ch.youen.stmoritz

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.TextView
import java.text.DateFormat
import java.util.Date

class SettingsActivity : Screen() {
    private var taps = 0
    override fun onResume() { super.onResume(); build() }
    private fun group(name: String, vararg v: android.view.View?) = ui.column(2, ui.heading(name), *v)
    private fun build() {
        val u = ui; val p = Prefs.of(this)
        val modes = listOf("Automatisch", "Immer bewegt", "Immer still"); val rates = listOf("Sparsam", "Normal", "Flüssig")
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        val c = u.column(22, header("Einstellungen"),
            group("Wetter", u.line("Ort", WeatherRepo.townName(this), true) { startActivity(Intent(this, LocationActivity::class.java)) },
                u.line("Temperatur", if (p.getBoolean("fahrenheit", false)) "Fahrenheit" else "Celsius") { choose("Temperatur", listOf("Celsius", "Fahrenheit"), if (p.getBoolean("fahrenheit", false)) 1 else 0) { p.edit().putBoolean("fahrenheit", it == 1).apply(); ForecastWidget.updateAll(this); build() } }),
            group("Bewegung", u.line("Animation", modes[Prefs.mode(this)]) { choose("Animation. Automatisch heisst: still, solange das Handy Strom spart.", modes, Prefs.mode(this)) { p.edit().putInt("mode", it).apply(); SceneBus.changed(); build() } },
                u.line("Bildrate", rates[p.getInt("rate", 1)]) { choose("Bildrate. Flüssig braucht mehr Akku.", rates, p.getInt("rate", 1)) { p.edit().putInt("rate", it).apply(); SceneBus.app.reset(); SceneBus.wall.reset(); build() } }),
            group("App", u.line("Sprache", if ((p.getString("lang", "") ?: "") == "") "Wie das Handy" else L.names[L.codes.indexOf(L.lang)], (p.getString("lang", "") ?: "") != "") {
                    choose("Sprache", listOf(L.t("Wie das Handy")) + L.names, L.codes.indexOf(p.getString("lang", "")) + 1, true) { p.edit().putString("lang", if (it == 0) "" else L.codes[it - 1]).apply(); L.load(this); ForecastWidget.updateAll(this); SceneBus.changed(); build() } },
                u.line("Widget bearbeiten", "") { widget() },
                u.line("Ort vorschlagen", "") { startActivity(Intent(this, SuggestActivity::class.java)) },
                u.line("Datenschutz", "") { say("Datenschutz", "Kein Konto, keine Werbung, keine Statistik.\n\nFür das Wetter schickt die App die Koordinaten deines Ortes an Open-Meteo, gerundet auf rund einen Kilometer. Suchst du einen Ort, geht der Suchtext auch dorthin. Den Ortsnamen schlägt der Kartendienst deines Handys nach.\n\nDeine Tage, Orte und Einstellungen bleiben auf dem Handy. Schlägst du einen Ort vor, schickst du eine gewöhnliche Mail aus deiner Mail App.\n\nUnterstützt du die App, läuft die Zahlung ganz über Google Play.") },
                u.line("Quellen und Lizenzen", "") { say("Quellen und Lizenzen", "Wetter und Ortssuche: Open-Meteo.com, Lizenz CC BY 4.0\nSonnensturm: NOAA SWPC\nRaketenstarts: Launch Library 2, The Space Devs\n\nSchriften: Pixelify Sans, © The Pixelify Sans Project Authors, und IBM Plex Sans, © IBM Corp., beide SIL Open Font License 1.1\n\nLizenztexte: github.com/aebischeryouen-byte/WallpaperApp") },
                u.line("Version", version ?: "", true) { if (++taps >= 7) p.edit().putBoolean("dev", true).apply().also { taps = 0; build() } },
                if (p.getBoolean("dev", false)) u.line("Entwicklermenü", "") { startActivity(Intent(this, DevActivity::class.java)) } else null),
            u.panel(u.text("Pixel Panorama ist gratis und ohne Werbung."), u.button("Unterstützen", false, Ui.BRASS) { startActivity(Intent(this, SupportActivity::class.java)) }))
        page(c)
    }
    private fun widget() {
        val ids = AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, ForecastWidget::class.java))
        fun open(id: Int) = startActivity(Intent(this, WidgetActivity::class.java).putExtra("edit", id))
        if (ids.size < 2) open(ids.firstOrNull() ?: 0) else choose("Welches Widget?", ids.mapIndexed { i, id -> "Widget ${i + 1}, ${WidgetLook.load(this, id).says()}" }, -1, true) { open(ids[it]) }
    }
}

/** For trying things out: opens after seven taps on the version. */
class DevActivity : Screen() {
    private lateinit var meter: TextView; private val clock = Handler(Looper.getMainLooper())
    private val measure = object : Runnable { override fun run() { showMeter(); clock.postDelayed(this, 2_000) } }
    private val sims = listOf(0 to "Heute", 1220 to "20. Dezember", 1231 to "31. Dezember (Feuerwerk)", 128 to "28. Januar (Autos)", 207 to "7. Februar (Pferderennen)", 214 to "14. Februar (Herzen)",
        313 to "13. März (Skimarathon)", 328 to "28. März (Ostern 2027)", 623 to "23. Juni (Sankt Hans in Kopenhagen)", 715 to "15. Juli (Segelboote)", 801 to "1. August (Feuerwerk)", 815 to "15. August (Feuerwerk in Italien)", 1015 to "15. Oktober (Lärchen)", 1031 to "31. Oktober (Halloween)", 1206 to "6. Dezember (St. Nikolaus in Fribourg)", 1224 to "24. Dezember (Heiligabend)")
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); build() }
    private fun build() {
        val u = ui; meter = u.text("", 14, Ui.MILD)
        val c: LinearLayout = u.column(22, header("Entwicklermenü"), u.column(8, u.heading("Messung auf diesem Handy"), meter), u.column(8, u.heading("Stand"), u.text(status(), 14, Ui.MILD)),
            u.column(2, u.heading("Testen"), u.line("Datum", sims.first { it.first == Prefs.simDate(this) || it.first == 0 && sims.none { s -> s.first == Prefs.simDate(this) } }.second) { choose("Datum testen", sims.map { it.second }, sims.indexOfFirst { it.first == Prefs.simDate(this) }) { Prefs.of(this).edit().putInt("sim", sims[it].first).apply(); SceneBus.changed(); build() } },
                u.line("Wetter jetzt laden", "") { WeatherWorker.runNow(this) },
                u.line("Alle neuen Orte wieder schliessen", "") { Prefs.of(this).edit().remove("opened").apply() },
                u.line("Anfrage auf der Startseite wieder zeigen", "") { Prefs.of(this).edit().remove("ask_at").remove("ask_closed").remove("ask_off").remove("supported").apply() },
                u.line("Ersten Start zeigen", "") { startActivity(Intent(this, IntroActivity::class.java)) }),
            u.switchRow("Unterstützen anzeigen", "Beträge ohne Google Play, es wird nichts bezahlt", Prefs.of(this).getBoolean("show_support", false)) { Prefs.of(this).edit().putBoolean("show_support", it).apply() },
            u.button("Entwicklermenü ausblenden", false) { Prefs.of(this).edit().putBoolean("dev", false).putBoolean("show_support", false).putInt("sim", 0).apply(); SceneBus.changed(); finish() })
        page(c); showMeter()
    }
    override fun onResume() { super.onResume(); clock.post(measure) }
    override fun onPause() { super.onPause(); clock.removeCallbacks(measure) }
    /** How the phone copes: from the previews in the app and, if it is set, from the wallpaper itself. */
    private fun showMeter() {
        fun line(n: String, m: SceneBus.Meter) = if (m.ms == 0.0) "$n: noch nichts gemessen" else "$n: %.1f ms pro Bild, %.0f Bilder/s, neues Bild %.0f ms".format(m.ms, m.fps, m.build)
        meter.text = line("App", SceneBus.app) + "\n" + line("Hintergrund", SceneBus.wall)
    }
    private fun status(): String {
        val now = System.currentTimeMillis(); val f = WeatherRepo.load(this) ?: return "Noch kein Wetter"; val wx = f.at(now); val pl = Prefs.place(this).let { if (it >= 0) it else Place.near(f.lat, f.lon) }; val sd = WeatherRepo.snowDepth(this, pl, wx); val ice = WeatherRepo.iceCm(this, pl)
        return buildString {
            append("Wetter %.0f°, Code %d, Wolken %d%%, geladen %s".format(wx.temp, wx.code, wx.cloud, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(f.fetchedAt)))); append("\nBei %.2f, %.2f".format(f.lat, f.lon))
            append("\nBild: Wetter in 15 Minuten, ${Place.names[pl]}"); if (sd >= 0) append(", Schnee %.0f cm".format(sd * 100))
            if (pl == Place.STARTPLATZ) WeatherRepo.launch(this@DevActivity, now)?.let { append("\nNächster Start ").append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it.first))).append(", ").append(it.second) }
            if (pl == Place.BERGSEE || Place.isStMoritz(pl)) append("\nEis: ").append(when { ice < 0 -> "noch unbekannt"; ice == 0.0 -> "offen"; else -> "ca. %.0f cm (geschätzt)".format(ice) })
        }
    }
}
