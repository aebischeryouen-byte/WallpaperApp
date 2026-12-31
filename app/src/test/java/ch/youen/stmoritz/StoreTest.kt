package ch.youen.stmoritz

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Calendar

/** The raw pictures for the Play Store, all drawn by the app itself: STORE=1 gradle testDebugUnitTest --tests '*StoreTest*'. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h680dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreTest {
    private val app get() = RuntimeEnvironment.getApplication(); private val prefs get() = Prefs.of(app); private var t = 0L
    private fun at(m: Int, d: Int, h: Int, min: Int) { t = Calendar.getInstance().apply { clear(); set(2027, m - 1, d, h, min) }.timeInMillis; SceneBus.clock = { t } }
    private fun weather(l: String) {
        val t0 = t / 3_600_000L * 3600; val day = Calendar.getInstance().apply { timeInMillis = t; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }.timeInMillis / 1000; val hours = (0 until 48).map { day / 3600 * 3600 + it * 3600 }; fun arr(f: (Int) -> Any) = hours.indices.joinToString(",", "[", "]") { f(it).toString() }
        val json = """{"current":{"time":$t0,"temperature_2m":21,"weather_code":2,"cloud_cover":36,"precipitation":0,"snowfall":0,"wind_speed_10m":7,"wind_direction_10m":240,"snow_depth":0},
            "hourly":{"time":${arr { hours[it] }},"temperature_2m":${arr { listOf(14, 13, 12, 12, 12, 13, 14, 16, 18, 20, 22, 23, 24, 25, 25, 25, 24, 23, 22, 22, 21, 19, 17, 16)[it % 24] - it / 24 * 3 }},"weather_code":${arr { if (it in 27..32) 61 else if (it > 32) 3 else if (it > 22) 1 else 2 }},"cloud_cover":${arr { 36 }},"precipitation":${arr { if (it in 27..32) 1.2 else 0 }},"snowfall":${arr { 0 }},"wind_speed_10m":${arr { 7 }},"wind_direction_10m":${arr { 240 }},"visibility":${arr { 30000 }},"snow_depth":${arr { 0 }}},
            "daily":{"sunrise":[${day + 5 * 3600 + 34 * 60},${day + 29 * 3600 + 34 * 60}],"sunset":[${day + 21 * 3600 + 24 * 60},${day + 45 * 3600 + 24 * 60}]}}"""
        prefs.edit().clear().putString("wx_json", json).putFloat("wx_lat", 46.95f).putFloat("wx_lon", 7.45f).putLong("wx_at", t).putBoolean("loc_manual", true).putFloat("loc_lat", 46.95f).putFloat("loc_lon", 7.45f).putLong("loc_at", 1).putString("loc_name", mapOf("fr" to "Berne", "it" to "Berna")[l] ?: "Bern").putInt("place", 12).putString("lang", l)
            .putBoolean("intro", true).putInt("since", 2).putBoolean("ask_off", true).putLong("ice_at", 1).putFloat("ice_cm", 0f).putStringSet("opened", setOf("24", "26", "33", "36")).commit()
        for (p in Place.names.indices) prefs.edit().putFloat("snow_$p", 0f).commit(); L.load(app)
    }
    private fun keep(b: Bitmap, name: String) { File("build/store").mkdirs(); File("build/store/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    private fun run(v: View, frames: Int): Bitmap { val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); repeat(frames) { t += 100; shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)); if (it < 25) Thread.sleep(40); v.draw(Canvas(b)) }; return b }
    private fun shoot(a: Activity, name: String, frames: Int = 40) = keep(run(a.window.decorView, frames), name)
    private inline fun <reified A : Activity> open(i: Intent = Intent()) = Robolectric.buildActivity(A::class.java, i).setup().get()

    private fun scene(look: Look, name: String, frames: Int = 60, w: Int = 1080, h: Int = 2040, over: View? = null) {
        val a = open<Plain>(); val f = FrameLayout(a); val s = SceneView(a); s.look = look; f.addView(s, FrameLayout.LayoutParams(w, h)); if (over != null) f.addView(over, FrameLayout.LayoutParams(w - 60, 330).apply { leftMargin = 30; topMargin = 250 })
        a.setContentView(f, android.view.ViewGroup.LayoutParams(w, h)); f.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); f.layout(0, 0, w, h); keep(run(f, frames), name)
    }
    /** Google wants no word about the price in the pictures. */
    private fun hidePrice(v: View) { if (v is android.widget.TextView && v.text.startsWith("51 ")) v.text = v.text.split(" ", ",").take(2).joinToString(" "); if (v is android.view.ViewGroup) for (i in 0 until v.childCount) hidePrice(v.getChildAt(i)) }
    class Plain : Activity()

    @Test fun pictures() {
        assumeTrue(System.getenv("STORE") != null); runCatching { androidx.work.WorkManager.initialize(app, androidx.work.Configuration.Builder().build()) }
        for (l in L.codes) {
            at(6, 15, 20, 52); weather(l)
            val widget = ForecastWidget.build(app, 7, WidgetLook(), 340, 110, false).apply(app, FrameLayout(app)); scene(Look(12, 1), "1_$l", over = widget)
            val m = open<MainActivity>(); m.show(1); hidePrice(m.window.decorView); Thread.sleep(if (l == "de") 9000 else 5000); shoot(m, "3_$l")
            val words = mapOf("de" to "Alles Gute!", "en" to "Party time!", "fr" to "Bonne fête!", "it" to "Tanti auguri")[l]!!; val keepT = t
            val round = ((70 + Letters.rows(words)[0].length + 24) / 8.5 * 1000 + 9000).toLong(); t = t / round * round + round + 8_200 - 7_400; scene(Look(26, 2, setOf("fireworks", "lanterns", "banner"), words), "4_$l", 74); t = keepT          // the plane and all the words are in the picture
            Days.save(app, listOf(Day(1, mapOf("de" to "Geburtstag Lea", "en" to "Lea’s birthday", "fr" to "Anniversaire de Lea", "it" to "Compleanno di Lea")[l]!!, 3, 14, 0, setOf("birthday", "confetti", "banner"), words), Day(2, mapOf("de" to "Jahrestag", "en" to "Anniversary", "fr" to "Notre jour", "it" to "Anniversario")[l]!!, 6, 9, 0, setOf("hearts", "lanterns")), Day(3, mapOf("de" to "Sommerfest", "en" to "Summer party", "fr" to "Fête d’été", "it" to "Festa d’estate")[l]!!, 8, 21, 0, setOf("fireworks", "meteors"))))
            m.show(2); shoot(m, "5_$l", 6)
            prefs.edit().putString("widget_0", WidgetLook(5, 2, true, 1, 1, 1).pack()).commit(); shoot(open<WidgetActivity>(), "6_$l")
        }
        at(6, 15, 14, 0); weather("de")
        for (k in 0..3) scene(Look(24, k), "2_$k", 40)
        scene(Look(20, 0, wx = Wx(12.0, 65, 96, 5.0, 0.0, 26.0, 250.0, 9000.0)), "7_0", 60); scene(Look(11, 3, wx = Wx(-4.0, 75, 88, 1.4, 1.8, 9.0, 250.0, 12000.0)), "7_1", 60); scene(Look(49, 2), "7_2", 90)
        scene(Look(46, 1), "8_0", 60); scene(Look(43, 2), "8_1", 40); scene(Look(48, 0), "8_2", 60); scene(Look(50, 0), "8_3", 60)
        SceneBus.clock = { System.currentTimeMillis() }
    }
}
