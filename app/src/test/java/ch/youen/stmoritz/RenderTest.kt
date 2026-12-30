package ch.youen.stmoritz

import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/** Draws the scene for a few moments into text grids; tools/draw_grid.py paints them. */
class RenderTest {
    private val lat = 46.80; private val lon = 7.19

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int): Long = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply {
        clear(); set(y, m - 1, d, h, min)
    }.timeInMillis

    private fun draw(dir: String, name: String, t: Long, hour: Double, wx: Wx, month: Int, day: Int, place: Int = Place.ST_MORITZ, ice: Double = -1.0, snowD: Double = -1.0) {
        val w = 720; val h = 1560; val p = w / Scene.view(place).toDouble()
        val rows = Math.ceil(h / p).toInt()
        val inp = SceneInput(hour, 8.2, 16.8, Astro.sun(t, lat, lon), Astro.moon(t, lat, lon), wx, month, day, 0.0, rows, t / 3_600_000L, ice, 1, false, 0, place, 2027, snowD, lat)
        val res = Scene.build(inp)
        val sb = StringBuilder()
        sb.append("${res.cols} ${res.rows} ${res.dyn.cars} ${res.dyn.track.joinToString(",")} ${res.dyn.precip}\n")
        for (i in res.color.indices) sb.append(Integer.toHexString(res.color[i] and 0xFFFFFF)).append(':').append(res.size[i].toInt()).append(' ')
        File("build/$dir").mkdirs()
        File("build/$dir/$name.txt").writeText(sb.toString())
    }

    private val clear = Wx(-6.0, 0, 5, 0.0, 0.0, 4.0, 0.0, 30000.0)
    private val snow = Wx(-2.0, 73, 95, 0.6, 0.8, 10.0, 220.0, 4000.0)
    private val sunny = Wx(-3.0, 1, 15, 0.0, 0.0, 6.0, 200.0, 40000.0)
    private val fog = Wx(-1.0, 45, 100, 0.0, 0.0, 2.0, 0.0, 300.0)
    private val summer = Wx(22.0, 2, 40, 0.0, 0.0, 8.0, 250.0, 40000.0)
    private val warm = Wx(26.0, 1, 10, 0.0, 0.0, 6.0, 200.0, 40000.0)

    @Test fun render() {
        draw("render", "1_dez_abend_schnee", at(2026, 12, 20, 18, 0), 18.0, snow, 12, 20)
        draw("render", "2_jan_nacht_autos", at(2027, 1, 28, 21, 30), 21.5, clear, 1, 28)
        draw("render", "3_jan_mittag", at(2027, 1, 28, 12, 0), 12.0, sunny, 1, 28)
        draw("render", "4_nebel_daemmerung", at(2026, 12, 30, 16, 50), 16.8, fog, 12, 30)
        draw("render", "5_sommer_abend", at(2027, 7, 15, 21, 0), 21.0, summer, 7, 15)
        draw("render", "6_jetzt_duennes_eis", at(2026, 12, 30, 11, 0), 11.0, sunny, 12, 30, ice = 3.0, snowD = 0.48)
        draw("render", "7_jetzt_echt_nacht", at(2026, 12, 30, 3, 10), 3.2, clear, 12, 30, ice = 0.5, snowD = 0.48)
        draw("render", "8_maerz_abendrot", at(2027, 3, 20, 18, 40), 18.7, sunny, 3, 20)
        draw("render", "9_oktober", at(2027, 10, 12, 15, 0), 15.0, summer, 10, 12, snowD = 0.0)
    }

    @Test fun places() {
        draw("places", "1_nyhavn_tag", at(2027, 6, 15, 14, 0), 14.0, summer, 6, 15, Place.NYHAVN)
        draw("places", "2_nyhavn_abend", at(2027, 6, 15, 22, 30), 22.5, summer, 6, 15, Place.NYHAVN)
        draw("places", "3_nyhavn_dez_nacht", at(2026, 12, 20, 18, 0), 18.0, clear, 12, 20, Place.NYHAVN)
        draw("places", "4_nyhavn_schnee", at(2027, 1, 20, 12, 0), 12.0, snow, 1, 20, Place.NYHAVN)
        draw("places", "5_italien_tag", at(2027, 7, 15, 13, 0), 13.0, warm, 7, 15, Place.RIVIERA)
        draw("places", "6_italien_abend", at(2027, 7, 15, 20, 40), 20.7, warm, 7, 15, Place.RIVIERA)
        draw("places", "7_italien_nacht", at(2027, 7, 15, 23, 30), 23.5, warm, 7, 15, Place.RIVIERA)
        draw("places", "91_fribourg_tag", at(2027, 6, 15, 14, 0), 14.0, summer, 6, 15, Place.FRIBOURG)
        draw("places", "92_fribourg_schnee", at(2027, 1, 20, 12, 0), 12.0, sunny, 1, 20, Place.FRIBOURG, snowD = 0.1)
        draw("places", "93_fribourg_nacht", at(2026, 12, 20, 18, 30), 18.5, clear, 12, 20, Place.FRIBOURG)
        draw("places", "8_italien_dez_nacht", at(2026, 12, 20, 21, 0), 21.0, clear, 12, 20, Place.RIVIERA)
    }

    private fun real(name: String, t: Long, hour: Double, wx: Wx, ice: Double, snowD: Double) {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply { timeInMillis = t }
        draw("real", name, t, hour, wx, c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), Place.ST_MORITZ_LAKE, ice, snowD)
    }
    @Test fun realistic() {
        File("build/real").deleteRecursively()
        val dull = Wx(-2.0, 3, 82, 0.0, 0.0, 8.0, 240.0, 14000.0)
        real("1_foto_blaue_stunde", at(2026, 12, 12, 17, 12), 17.2, dull, 0.0, .4)
        real("2_heute_mittag", at(2026, 12, 30, 12, 0), 12.0, sunny, 3.0, .48)
        real("3_nacht_klar", at(2026, 12, 12, 21, 0), 21.0, clear, 0.0, .4)
        real("4_morgen_alpengluehen", at(2027, 1, 20, 8, 25), 8.4, sunny, 20.0, .6)
        real("5_sommer", at(2027, 7, 15, 11, 0), 11.0, summer, 0.0, 0.0)
        real("6_oktober", at(2027, 10, 14, 16, 0), 16.0, warm, 0.0, 0.0)
        real("8_heute_abend", at(2026, 12, 30, 17, 25), 17.4, clear, 12.0, .48)
        real("9_abendrot_august", at(2027, 8, 10, 20, 35), 20.6, warm, 0.0, 0.0)
        real("7_schneefall", at(2027, 1, 20, 14, 0), 14.0, snow, 20.0, .6)
    }

    private fun berg(name: String, t: Long, wx: Wx, ice: Double, snowD: Double) {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply { timeInMillis = t }
        draw("berg", name, t, c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0, wx, c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), Place.BERGSEE, ice, snowD)
    }
    @Test fun mountainLake() {
        File("build/berg").deleteRecursively()
        val cloudy = Wx(4.0, 3, 70, 0.0, 0.0, 8.0, 240.0, 20000.0); val storm = Wx(16.0, 95, 100, 3.0, 0.0, 20.0, 250.0, 8000.0)
        berg("1_sommer_mittag", at(2027, 7, 15, 13, 0), summer, 0.0, 0.0)
        berg("2_abendrot", at(2027, 8, 10, 20, 25), summer, 0.0, 0.0)
        berg("3_nacht_mond", at(2027, 6, 18, 23, 30), clear.copy(temp = 14.0), 0.0, 0.0)
        berg("4_heute_ohne_schnee", at(2026, 12, 30, 14, 30), cloudy, 0.0, 0.0)
        berg("5_winter_schnee", at(2027, 1, 20, 11, 0), sunny, 0.0, .2)
        berg("6_winter_abend", at(2026, 12, 20, 17, 10), sunny, 14.0, .2)
        berg("7_oktober", at(2027, 10, 14, 10, 0), summer, 0.0, 0.0)
        berg("8_gewitter", at(2027, 7, 15, 16, 0), storm, 0.0, 0.0)
        berg("a_eis_ohne_schnee", at(2027, 1, 12, 13, 0), sunny, 8.0, 0.0)
        berg("b_wenig_schnee_schollen", at(2026, 12, 14, 12, 0), cloudy.copy(temp = -1.0), 2.0, .01)
        berg("c_mai", at(2027, 5, 12, 9, 30), summer, 0.0, 0.0)
        berg("d_nebel", at(2026, 11, 12, 11, 0), fog, 0.0, 0.0)
        berg("9_schneefall_nacht", at(2027, 1, 20, 21, 0), snow, 14.0, .2)
    }

    @Test fun posters() {
        File("build/poster").deleteRecursively()
        for (p in Place.PREIKESTOLEN until Place.names.size) {
            draw("poster", "${p}_1", at(2027, 7, 15, 13, 0), 13.0, summer, 7, 15, p, 0.0, 0.0)
            draw("poster", "${p}_2", at(2027, 4, 5, 20, 0), 20.0, summer, 4, 5, p, 0.0, 0.0)
            draw("poster", "${p}_3", at(2026, 12, 20, 20, 0), 20.0, clear, 12, 20, p, 0.0, .1)
            draw("poster", "${p}_4", at(2027, 1, 20, 12, 0), 12.0, sunny, 1, 20, p, 0.0, .1)
        }
    }
}
