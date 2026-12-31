package ch.youen.stmoritz

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Opens each screen as on a phone, presses what can be pressed and keeps a picture in build/screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val prefs get() = Prefs.of(app)

    @Before fun weather() {
        runCatching { androidx.work.WorkManager.initialize(app, androidx.work.Configuration.Builder().build()) }
        val t0 = System.currentTimeMillis() / 3_600_000L * 3600; val hours = (-24 until 48).map { t0 + it * 3600 }; fun arr(f: (Int) -> Any) = hours.indices.joinToString(",", "[", "]") { f(it).toString() }
        val json = """{"current":{"time":$t0,"temperature_2m":6.2,"weather_code":2,"cloud_cover":40,"precipitation":0,"snowfall":0,"wind_speed_10m":14,"wind_direction_10m":240,"snow_depth":0},
            "hourly":{"time":${arr { hours[it] }},"temperature_2m":${arr { 6 - it % 9 }},"weather_code":${arr { listOf(2, 3, 61, 0)[it / 2 % 4] }},"cloud_cover":${arr { 40 }},"precipitation":${arr { if (it / 2 % 4 == 2) 1.4 else 0 }},"snowfall":${arr { 0 }},"wind_speed_10m":${arr { 8 + it % 20 }},"wind_direction_10m":${arr { 240 }},"visibility":${arr { 20000 }},"snow_depth":${arr { 0 }}},
            "daily":{"sunrise":[${t0 - 3600 * 5 + 900},${t0 + 3600 * 19 + 900}],"sunset":[${t0 + 3600 * 4 + 1200},${t0 + 3600 * 28 + 1200}]}}"""
        prefs.edit().clear().putString("wx_json", json).putFloat("wx_lat", 46.95f).putFloat("wx_lon", 7.45f).putLong("wx_at", System.currentTimeMillis()).putBoolean("loc_manual", true).putFloat("loc_lat", 46.95f).putFloat("loc_lon", 7.45f).putLong("loc_at", 1).putString("loc_name", "Bern").putInt("place", 12).putString("lang", lang).commit(); L.load(app); L.missed.clear()
    }
    private var lang = "de"
    private fun speak(l: String) { lang = l; tag = "_$l"; weather() }
    private var tag = ""
    private fun shoot(a: Activity, name: String): Activity {
        val v = a.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        repeat(if (lang == "de") 8 else 4) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(60)); Thread.sleep(150); v.draw(Canvas(b)) }
        File("build/screens").mkdirs(); File("build/screens/$name$tag.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        check(v, name)
        if (lang != "de") all(v).filter { it.isShown }.forEach { x -> for (s in listOf((x as? TextView)?.text?.toString(), x.contentDescription?.toString(), (x as? TextView)?.hint?.toString())) if (s != null) assertTrue("$name$tag still German: $s", s !in Texts.all || L.t(s) == s || Texts.all.values.any { r -> r[L.codes.indexOf(lang) - 1] == s }) }
        return a
    }
    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    /** No text is cut, whatever can be pressed is large enough and has a name. */
    private fun check(root: View, name: String) = all(root).filter { it.isShown && it.width > 0 }.forEach { v ->
        val d = v.resources.displayMetrics.density
        if (v is TextView && v.text.isNotEmpty() && v.layout != null) assertTrue("$name$tag cut: ${v.text}", (0 until v.lineCount).all { v.layout.getEllipsisCount(it) == 0 } && v.layout.height + v.paddingTop + v.paddingBottom <= v.height + 3)
        if (v.isClickable && v.hasOnClickListeners()) { assertTrue("$name$tag small: ${v.width / d}x${v.height / d} ${(v as? TextView)?.text ?: v.contentDescription}", v.height >= 43 * d && v.width >= 40 * d); assertTrue("$name$tag nameless", v.contentDescription != null || all(v).any { it is TextView && it.text.isNotEmpty() }) }
    }
    private fun press(a: Activity, german: String) { val text = if (german.length < 2) german else L.t(german); val v = all(a.window.decorView).first { it.isShown && ((it as? TextView)?.text?.toString() == text || it.contentDescription == text) }; generateSequence(v) { it.parent as? View }.first { it.hasOnClickListeners() }.performClick() }
    private inline fun <reified A : Activity> open(i: Intent = Intent()) = Robolectric.buildActivity(A::class.java, i).setup().get()
    private fun main() = open<MainActivity>()

    private fun tour() {
        prefs.edit().remove("intro").putInt("since", 2).commit()
        val first = main(); assertEquals(IntroActivity::class.java.name, shadowOf(first).nextStartedActivity.component!!.className); shoot(open<IntroActivity>(), "1_intro")
        prefs.edit().putBoolean("intro", true).commit(); Days.save(app, listOf(Day(1, "Geburtstag Lea", 3, 14, 0, setOf("birthday")), Day(2, "Jahrestag", 6, 9, 0, setOf("hearts")), Day(3, "Gartenfest", 8, 21, 2027, setOf("fireworks"))))
        val m = shoot(main(), "2_start"); press(m, "Orte"); Thread.sleep(4000); shoot(m, "3_orte")
        press(m, "Erfunden"); val list = all(m.window.decorView).filterIsInstance<android.widget.ScrollView>().first { v -> all(v).any { (it as? TextView)?.text?.toString() == L.t("Ort vorschlagen") } }; list.scrollTo(0, 99999); shoot(m, "3_orte_ende")
        press(m, "Ort vorschlagen"); assertEquals(SuggestActivity::class.java.name, shadowOf(m).nextStartedActivity.component!!.className); press(m, "Alle"); press(m, "Hallstatt")
        val i = shadowOf(m).nextStartedActivity; assertEquals(PreviewActivity::class.java.name, i.component!!.className); assertEquals(24, i.getIntExtra("place", -1))
        val p = shoot(open<PreviewActivity>(i), "4_vorschau"); press(p, "Nacht"); shoot(p, "4_vorschau_nacht"); press(p, "Winter"); shoot(p, "4_vorschau_winter"); press(p, "Gratis öffnen"); assertTrue(p.isFinishing); assertEquals(24, Prefs.place(app)); assertTrue(Opened.has(app, 24))
        prefs.edit().putBoolean("show_support", true).commit(); shoot(open<PreviewActivity>(Intent().putExtra("place", 33)), "4_vorschau_betraege"); shoot(open<ThanksActivity>(Intent().putExtra("place", 24)), "5_danke"); prefs.edit().putBoolean("show_support", false).commit()
        press(m, "Bild"); press(m, "Schliessen"); assertTrue(!Support.asksAtStart(app)); assertTrue(Support.asksAtStart(app, System.currentTimeMillis() + 31 * 86_400_000L))
        press(m, "Tage"); shoot(m, "6_tage"); val d = shoot(open<DayActivity>(Intent().putExtra("id", 3L)), "7_tag"); press(d, "Herzen"); shoot(d, "7_tag_herzen"); press(d, "Speichern"); assertEquals(setOf("fireworks", "hearts"), Days.list(app).first { it.id == 3L }.effects); assertEquals(2027, Days.list(app).first { it.id == 3L }.year)
        val h = shoot(open<DayActivity>(Intent().putExtra("today", true)), "7_heute"); press(h, "Laternen"); press(h, "Konfetti"); press(h, "Banner"); (all(h.window.decorView).first { it.tag == "words" } as TextView).text = "Prosit 2027!"; shoot(h, "7_heute_an"); press(h, "Heute zeigen"); assertEquals(setOf("lanterns", "confetti", "banner"), Days.today(app)); assertEquals("Prosit 2027!", Days.text(app, 2026, 12, 31)); press(m, "Tage"); shoot(m, "6_tage_heute")
        val g = shoot(open<SuggestActivity>(), "8_vorschlag"); press(g, "Mail öffnen"); assertEquals(null, shadowOf(g).nextStartedActivity)          // empty: nothing is sent
        (all(g.window.decorView).first { it.tag == "place" } as TextView).text = "Rom & Forum, 50% Regen?"; (all(g.window.decorView).first { it.tag == "more" } as TextView).text = "Zeile 1\nZeile 2"; press(g, "Mail öffnen")
        val mail = shadowOf(g).nextStartedActivity; assertEquals(android.content.Intent.ACTION_SENDTO, mail.action); assertTrue(mail.data.toString().startsWith("mailto:pixelpanorama.app@pm.me?subject=")); val back = mail.data!!.encodedSchemeSpecificPart.substringAfter("?").split("&").associate { it.substringBefore("=") to android.net.Uri.decode(it.substringAfter("=")) }; assertEquals(setOf("subject", "body"), back.keys); assertEquals("Pixel Panorama: Rom & Forum, 50% Regen?", back["subject"]); assertTrue(back["body"]!!.contains("Zeile 1\nZeile 2"))
        shoot(open<SettingsActivity>(), "8_einstellungen"); shoot(open<SupportActivity>(), "5_unterstuetzen"); shoot(open<LocationActivity>(), "9_ort"); if (lang == "de") shoot(open<DevActivity>(), "9_entwickler")
        val w = shoot(open<WidgetActivity>(), "w1"); press(w, "4"); press(w, "1 Stunde"); press(w, "Nieder\u00ADschlag"); press(w, "Messing"); press(w, "Halb"); press(w, "Gross"); shoot(w, "w2"); press(w, "Durchsichtig"); press(w, "Halb"); press(w, "Zum Startbildschirm hinzufügen"); assertEquals("4,1,1,1,1,1,1", prefs.getString("widget_0", null))
    }
    @Test fun phone() = tour()
    /** Nothing German is left in the other languages: what has no translation is only names, numbers and what the user wrote. */
    private fun abroad(l: String) { speak(l); tour(); val left = L.missed.filter { s -> s.any { it.isLetter() } && s !in setOf("Pixel Panorama", "Gartenfest", "Jahrestag", "Geburtstag Lea", "Prosit 2027!") }; assertTrue("$l without translation: $left", left.isEmpty()) }
    @Test fun english() = abroad("en")
    @Test fun french() = abroad("fr")
    @Test fun italian() = abroad("it")
    @Test @Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi") fun small() { tag = "_klein"; tour() }
    @Test @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi", fontScale = 2f) fun largeLetters() { tag = "_gross"; tour() }
    @Test @Config(sdk = [34], qualifiers = "w891dp-h411dp-land-xhdpi") fun onItsSide() { tag = "_quer"; tour() }

    @Test fun update() {
        prefs.edit().putInt("place", 30).commit(); val m = main(); assertNotNull(m); assertEquals(null, shadowOf(m).nextStartedActivity)          // no introduction for those who have the app
        assertEquals(1, Days.list(app).size); assertEquals(setOf("birthday"), Days.list(app)[0].effects); assertTrue(Opened.has(app, 30)); Days.save(app, emptyList()); main(); assertEquals(0, Days.list(app).size)
    }
    /** Every kind of widget, as the launcher shows it in cells of three heights. */
    @Test fun widgets() {
        val b = Bitmap.createBitmap(1640, 1880, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(0xFF4A6A7A.toInt()); var y = 10; var x = 10
        for (h in listOf(70, 96, 130)) for (l in listOf(WidgetLook(), WidgetLook(extra = 1), WidgetLook(6, 1, false, 2, 2, 1), WidgetLook(4, 2, true, 1, 1, 0, true), WidgetLook(3, 3, false, 0, 3, 2, true), WidgetLook(6, 3, true, 2, 0, 2, true))) {
            val f = android.widget.FrameLayout(app); val v = ForecastWidget.build(app, 7, l, 400, h, true).apply(app, f); f.addView(v, 800, h * 2)
            f.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h * 2, View.MeasureSpec.EXACTLY)); f.layout(0, 0, 800, h * 2)
            c.save(); c.translate(x.toFloat(), y.toFloat()); f.draw(c); c.restore()
            assertEquals(l.count, (v as ViewGroup).childCount)
            all(v).filter { it is TextView && it.visibility == View.VISIBLE }.forEach { t -> t as TextView; val box = t.parent as ViewGroup; assertTrue("$h ${l.pack()} ${t.text} ${t.top}..${t.bottom} in ${box.height}", t.top >= 0 && t.bottom <= box.height && box.bottom <= (box.parent as View).height); assertTrue("$h ${l.pack()} wide ${t.text}", t.layout.getLineWidth(0) <= box.width) }
            if (x == 10) x = 830 else { x = 10; y += h * 2 + 12 }
        }
        File("build/screens").mkdirs(); File("build/screens/widgets.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
