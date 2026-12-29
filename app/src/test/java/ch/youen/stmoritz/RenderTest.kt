package ch.youen.stmoritz

import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/** Draws the scene for a few moments into PNG files, the way the phone draws its dots. */
class RenderTest {
    private val lat = 46.80; private val lon = 7.19   // Tafers

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int): Long = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply {
        clear(); set(y, m - 1, d, h, min)
    }.timeInMillis

    private fun draw(name: String, t: Long, hour: Double, wx: Wx, month: Int, day: Int) {
        val w = 720; val h = 1560; val p = w / Scene.COLS.toDouble()
        val rows = Math.ceil(h / p).toInt()
        val inp = SceneInput(hour, 8.2, 16.8, Astro.sun(t, lat, lon), Astro.moon(t, lat, lon), wx, month, day, 0.0, rows, t / 3_600_000L)
        val res = Scene.build(inp)
        val sb = StringBuilder()
        sb.append("${res.cols} ${res.rows} ${res.dyn.cars} ${res.dyn.track.joinToString(",")} ${res.dyn.precip}\n")
        for (i in res.color.indices) sb.append(Integer.toHexString(res.color[i] and 0xFFFFFF)).append(':').append(res.size[i].toInt()).append(' ')
        File("build/render").mkdirs()
        File("build/render/$name.txt").writeText(sb.toString())
    }

    @Test fun render() {
        val clear = Wx(-6.0, 0, 5, 0.0, 0.0, 4.0, 0.0, 30000.0)
        val snow = Wx(-2.0, 73, 95, 0.6, 0.8, 10.0, 220.0, 4000.0)
        val sunny = Wx(-3.0, 1, 15, 0.0, 0.0, 6.0, 200.0, 40000.0)
        val fog = Wx(-1.0, 45, 100, 0.0, 0.0, 2.0, 0.0, 300.0)
        val summer = Wx(22.0, 2, 40, 0.0, 0.0, 8.0, 250.0, 40000.0)
        draw("1_dez_abend_schnee", at(2026, 12, 20, 18, 0), 18.0, snow, 12, 20)
        draw("2_jan_nacht_autos", at(2027, 1, 28, 21, 30), 21.5, clear, 1, 28)
        draw("3_jan_mittag", at(2027, 1, 28, 12, 0), 12.0, sunny, 1, 28)
        draw("4_nebel_daemmerung", at(2026, 12, 30, 16, 50), 16.8, fog, 12, 30)
        draw("5_sommer_abend", at(2027, 7, 15, 21, 0), 21.0, summer, 7, 15)
        draw("6_jetzt_nacht", at(2026, 12, 30, 0, 55), 0.9, clear, 12, 30)
    }
}
