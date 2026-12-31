package ch.youen.stmoritz

import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/** Draws the moving parts over the scene, frame by frame, into PNG files, the way the phone does. */
class MotionTest {
    private val lat = 46.4985; private val lon = 9.8384
    private val W = 720; private val H = 1560
    private var place = 0
    private val p get() = (W / Scene.view(place).toDouble()).toFloat()
    private val bw get() = Math.ceil(Scene.cols(place) * p.toDouble()).toInt()

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int): Long = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply { clear(); set(y, m - 1, d, h, min) }.timeInMillis

    /** Writes each call as a line of text; tools/draw_motion.py paints them. */
    private class TextPen(val sb: StringBuilder) : Pen {
        override fun dot(x: Float, y: Float, r: Float, color: Int, alpha: Int) { sb.append("d $x $y $r ${color and 0xFFFFFF} $alpha\n") }
        override fun ring(x: Float, y: Float, r: Float, width: Float, color: Int, alpha: Int) { sb.append("o $x $y $r $width ${color and 0xFFFFFF} $alpha\n") }
        override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, alpha: Int) { sb.append("l $x0 $y0 $x1 $y1 $width ${color and 0xFFFFFF} $alpha\n") }
        override fun wash(color: Int, alpha: Int) { sb.append("w ${color and 0xFFFFFF} $alpha\n") }
    }
    private object NoPen : Pen {
        override fun dot(x: Float, y: Float, r: Float, color: Int, alpha: Int) {}
        override fun ring(x: Float, y: Float, r: Float, width: Float, color: Int, alpha: Int) {}
        override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, alpha: Int) {}
        override fun wash(color: Int, alpha: Int) {}
    }

    private fun base(inp: SceneInput): Pair<String, SceneDyn> {
        val res = Scene.build(inp)
        val sb = StringBuilder("${res.cols} ${res.rows} ${p * Scene.cols(place) / res.cols}\n")
        for (i in res.color.indices) sb.append(Integer.toHexString(res.color[i] and 0xFFFFFF)).append(':').append(res.size[i].toInt()).append(' ')
        return sb.toString() to res.dyn
    }

    /** Draws frames at the given times; warms up 3 s before the first so smoke and fireworks are under way. */
    private fun frames(name: String, inp: SceneInput, times: List<Long>, flash: Long = -1, rare: List<Long>? = null) {
        place = inp.place
        val (img, d) = base(inp)
        val m = Motion(); m.forceFlashAt = flash
        var t = times.first() - 3000
        File("build/motion").mkdirs(); File("build/motion/$name.base").writeText(img)
        for ((n, ft) in times.withIndex()) {
            while (t < ft) { m.draw(NoPen, d, t, true, p, bw, H); t += 66 }
            m.forceRareAt = rare?.get(n) ?: -1L
            val sb = StringBuilder(); m.draw(TextPen(sb), d, ft, true, p, bw, H)
            File("build/motion/${name}_$n.ops").writeText(sb.toString()); t = ft + 66
        }
    }

    private fun inp(t: Long, wx: Wx, m: Int, d: Int, place: Int = 0, sim: Boolean = true, storm: Int = 0, snowD: Double = -1.0, ice: Double = -1.0): SceneInput {
        this.place = place
        val c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply { timeInMillis = t }
        val hour = c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0
        return SceneInput(hour, 8.0, 16.9, Astro.sun(t, lat, lon), Astro.moon(t, lat, lon), wx, m, d, 0.0, Math.ceil(H / p.toDouble()).toInt(), t / 3_600_000L, ice, 1, sim, storm, place, 2027, snowD, lat)
    }
    /** n frames from offset a, one every step ms, within the cycle that starts after t. */
    private fun span(t: Long, cycle: Long, a: Long, step: Long, n: Int) = List(n) { t / cycle * cycle + cycle + a + it * step }

    private val clear = Wx(-8.0, 0, 5, 0.0, 0.0, 4.0, 0.0, 30000.0)
    private val sunny = Wx(-3.0, 1, 15, 0.0, 0.0, 6.0, 200.0, 40000.0)
    private val summer = Wx(22.0, 2, 30, 0.0, 0.0, 12.0, 250.0, 40000.0)
    private val storm = Wx(14.0, 95, 100, 3.0, 0.0, 20.0, 250.0, 8000.0)
    private val snow = Wx(-2.0, 73, 95, 0.6, 0.8, 10.0, 220.0, 4000.0)
    private val fog = Wx(-1.0, 45, 100, 0.0, 0.0, 2.0, 0.0, 300.0)

    @Test fun stMoritz() {
        val jul = at(2027, 7, 15, 14, 0); val feb = at(2027, 2, 7, 13, 0); val jan = at(2027, 1, 28, 21, 30); val jn = at(2027, 1, 15, 12, 0)
        val mar = at(2027, 3, 14, 10, 0); val nye = at(2026, 12, 31, 23, 59); val ev = at(2026, 12, 20, 18, 10); val ngt = at(2026, 12, 30, 1, 0)
        frames("boats", inp(jul, summer, 7, 15), List(5) { jul + it * 1500L })
        frames("horses", inp(feb, sunny, 2, 7), List(5) { feb / 1_200_000 * 1_200_000 + 100_000 + it * 110L })
        frames("skijor", inp(feb, sunny, 2, 7), List(4) { feb / 1_200_000 * 1_200_000 + 700_000 + it * 110L })
        frames("cars", inp(jan, clear, 1, 28), List(5) { jan + it * 500L })
        frames("marathon", inp(mar, sunny, 3, 14), List(3) { mar + it * 700L })
        frames("skaters", inp(jn, sunny, 1, 15), List(4) { jn + it * 1500L })
        frames("fireworks", inp(nye, clear, 12, 31), List(8) { nye + it * 350L })
        frames("gondola", inp(ev, clear, 12, 20), span(ev, 48_000, 2000, 5000, 4))
        frames("train", inp(ev, clear, 12, 20), span(ev, 104_000, 17000, 1500, 4))
        frames("sledge", inp(jn, sunny, 12, 20), span(jn, 104_000, 67000, 1100, 4))
        frames("roadcar", inp(ev, clear, 12, 20), span(ev, 26_000, 3000, 1500, 4))
        frames("aurora", inp(ngt, clear, 12, 30, storm = 4), List(3) { ngt + it * 800L })
        frames("storm", inp(jul + 7 * 3_600_000L, storm, 7, 15), List(3) { jul + 7 * 3_600_000L + it * 100L }, jul + 7 * 3_600_000L)
        frames("snow", inp(ev, snow, 12, 20), List(3) { ev + it * 500L })
        frames("fog", inp(at(2026, 12, 30, 15, 30), fog, 12, 30), List(2) { at(2026, 12, 30, 15, 30) + it * 4000L })
        // easter eggs
        frames("ufo", inp(ngt, clear, 12, 30), span(ngt, 60_000, 0, 1500, 4), rare = listOf(900L, 4000L, 6000L, 9500L))
        frames("nessie", inp(jul, summer, 7, 15), span(jul, 60_000, 0, 1500, 4), rare = listOf(500L, 1200L, 4000L, 11000L))
        frames("yeti", inp(ngt, clear, 12, 30), span(ngt, 60_000, 0, 1500, 4), rare = listOf(13000L, 13000L, 13000L, 13000L))
        frames("santa", inp(at(2026, 12, 24, 19, 0), clear, 12, 24), span(ev, 45_000, 5000, 1500, 4))
        val ea = at(2027, 3, 28, 11, 0)
        frames("easter", inp(ea, summer, 3, 28, snowD = 0.0), span(ea, 40_000, 6000, 750, 4))
        frames("birthday", inp(at(2027, 1, 24, 12, 0), sunny, 1, 24).copy(own = setOf("birthday")), List(4) { at(2027, 1, 24, 12, 0) + it * 2000L })
        val ny = at(2026, 12, 31, 21, 0)
        for (e in listOf("confetti", "lanterns", "meteors", "aurora", "fireworks")) frames("fx_$e", inp(ny, clear, 12, 31).copy(off = setOf("xmas"), own = setOf(e)), List(5) { ny + it * 700L + 30_000L })
        for ((n, w, q) in listOf(Triple("bn", ny, 12), Triple("bd", at(2027, 6, 10, 13, 0), 27), Triple("bl", ny, 4), Triple("b0", at(2027, 6, 10, 13, 0), 0))) frames("fx_$n", inp(w, if (n.endsWith("d") || n == "b0") Wx(20.0, 1, 20, 0.0, 0.0, 5.0, 200.0, 40000.0) else clear, if (w == ny) 12 else 6, if (w == ny) 31 else 10, q).copy(own = setOf("banner"), text = "Alles Gute, Zoé!"), List(6) { w / 200_000 * 200_000 + 60_000 + it * 2200L })
        frames("fx_mix", inp(ny, clear, 12, 31, 12).copy(own = setOf("confetti", "lanterns", "fireworks", "hearts")), List(6) { ny + it * 900L })
        frames("hearts", inp(at(2027, 2, 14, 12, 0), sunny, 2, 14), span(feb, 30_000, 8000, 2000, 3))
        frames("halloween", inp(at(2026, 10, 31, 20, 0), Wx(6.0, 1, 20, 0.0, 0.0, 3.0, 0.0, 30000.0), 10, 31), List(5) { at(2026, 10, 31, 20, 0) + it * 150L })
    }

    @Test fun nyhavn() {
        val day = at(2027, 6, 15, 14, 0); val nt = at(2026, 12, 20, 18, 0)
        frames("ny_day", inp(day, summer, 6, 15, Place.NYHAVN), span(day, 140_000, 8000, 2500, 5))
        frames("ny_night", inp(nt, clear, 12, 20, Place.NYHAVN), span(nt, 140_000, 9000, 2500, 3))
        frames("ny_viking", inp(day, summer, 6, 15, Place.NYHAVN), span(day, 70_000, 40_000, 1000, 4), rare = listOf(3000L, 5000L, 7000L, 9000L))
        frames("ny_fire", inp(at(2027, 6, 23, 22, 30), summer, 6, 23, Place.NYHAVN), List(4) { at(2027, 6, 23, 22, 30) + it * 200L })
    }

    @Test fun riviera() {
        val day = at(2027, 7, 15, 13, 0); val nt = at(2027, 7, 15, 23, 30)
        frames("it_day", inp(day, summer, 7, 15, Place.RIVIERA), span(day, 180_000, 91_500, 1300, 5))
        frames("it_vespa", inp(day, summer, 7, 15, Place.RIVIERA), span(day, 40_000, 2_000, 1500, 4))
        frames("it_night", inp(nt, summer, 7, 15, Place.RIVIERA, sim = false), span(nt, 9000, 300, 1100, 8))
        frames("it_dolphin", inp(day, summer, 7, 15, Place.RIVIERA), span(day, 150_000, 20_000, 300, 6), rare = listOf(3000L, 3200L, 3500L, 3900L, 4200L, 4600L))
        frames("it_ferry", inp(day, summer, 7, 15, Place.RIVIERA), span(day, 150_000, 50_000, 4000, 3))
    }

    @Test fun taps() {
        val nt = at(2026, 7, 30, 23, 0); val (img, d) = base(inp(nt, summer, 7, 30, Place.RIVIERA, sim = false))
        val m = Motion(); var t = nt - 500; File("build/motion").mkdirs(); File("build/motion/tap.base").writeText(img)
        while (t < nt) { m.draw(NoPen, d, t, true, p, bw, H); t += 66 }
        m.tap(200f, 1200f, nt, 127 * p); m.tap(500f, 260f, nt, 127 * p); m.tap(510f, 262f, nt + 200, 127 * p)
        for (n in 0..5) { val sb = StringBuilder(); m.draw(TextPen(sb), d, nt + 250 + n * 300L, true, p, bw, H); File("build/motion/tap_$n.ops").writeText(sb.toString()) }
    }

    @Test fun fribourg() {
        val day = at(2027, 7, 15, 13, 0); val nt = at(2026, 12, 6, 18, 0)
        frames("fr_day", inp(day, summer, 7, 15, Place.FRIBOURG), span(day, 2_760_000, 1500, 2600, 5))
        frames("fr_night", inp(nt, clear, 12, 20, Place.FRIBOURG), span(nt, 2_760_000, 2500, 2600, 3))
        frames("fr_nick", inp(nt, clear, 12, 6, Place.FRIBOURG), span(nt, 50_000, 14_000, 2500, 4))
    }

    @Test fun realistic() {
        val ev = at(2026, 12, 12, 17, 15); val day = at(2027, 7, 15, 13, 0); val feb = at(2027, 2, 7, 13, 0); val dull = Wx(-2.0, 3, 82, 0.0, 0.0, 8.0, 240.0, 14000.0)
        val L = Place.ST_MORITZ_LAKE
        frames("re_train", inp(ev, dull, 12, 12, L, false, snowD = .4, ice = 0.0), span(ev, 96_000, 3000, 2500, 5))
        frames("re_leave", inp(day, summer, 7, 15, L, snowD = 0.0), span(day, 96_000, 41_000, 2500, 4))
        frames("re_lake", inp(day, summer, 7, 15, L, snowD = 0.0), List(3) { day + it * 2000L })
        frames("re_horses", inp(feb, sunny, 2, 7, L), List(3) { feb + it * 500L })
        frames("re_storm", inp(day, storm, 7, 15, L, false, snowD = 0.0), List(2) { day + it * 100L }, day)
        frames("re_fire", inp(at(2026, 12, 31, 23, 59), clear, 12, 31, L), List(4) { at(2026, 12, 31, 23, 59) + it * 500L })
        val mor = at(2026, 12, 30, 10, 0)
        frames("re_lift", inp(mor, sunny, 12, 30, L, false, snowD = .48, ice = 12.0), List(6) { mor + it * 45_000L })
        val eve = at(2026, 12, 30, 17, 0)
        frames("re_lifteve", inp(eve, clear, 12, 30, L, false, snowD = .48, ice = 12.0), List(6) { eve + it * 45_000L })
        frames("re_piste", inp(mor, sunny, 12, 30, L, false, snowD = .48, ice = 0.0), List(4) { mor + it * 700L })
        frames("re_groom", inp(ev, clear, 12, 30, L, false, snowD = .48, ice = 0.0), List(3) { ev / 180_000 * 180_000 + 30_000 + it * 500L })
        frames("re_plane", inp(ev, clear, 12, 12, L, false, snowD = .4, ice = 0.0), span(ev, 420_000, 9000, 1000, 3))
    }

    @Test fun mountainLake() {
        val L = Place.BERGSEE; val day = at(2027, 7, 15, 14, 0); val nt = at(2027, 6, 18, 23, 30); val win = at(2027, 1, 20, 14, 0); val ev = at(2026, 12, 20, 17, 20); val mild = clear.copy(temp = 15.0)
        frames("be_train", inp(day, summer, 7, 15, L, snowD = 0.0, ice = 0.0), span(day, 160_000, 2_000, 2_000, 6))
        frames("be_train2", inp(ev, sunny, 12, 20, L, false, snowD = .2, ice = 0.0), span(ev, 160_000, 82_000, 2_400, 5))
        frames("be_lake", inp(day, summer, 7, 15, L, snowD = 0.0, ice = 0.0), List(5) { day / 160_000 * 160_000 + 60_000 + it * 7_300L })
        frames("be_sky", inp(day, summer, 7, 15, L, snowD = 0.0, ice = 0.0), List(4) { day / 210_000 * 210_000 + 30_000 + it * 9_000L })
        frames("be_night", inp(nt, mild, 6, 18, L, false, snowD = 0.0, ice = 0.0), List(4) { nt + it * 700L })
        frames("be_ice", inp(win, sunny, 1, 20, L, false, snowD = .2, ice = 20.0), List(4) { win + it * 900L })
        frames("be_dragon", inp(nt, mild, 6, 18, L, false, snowD = 0.0, ice = 0.0), List(5) { nt + it * 300L }, rare = List(5) { 1_500L + it * 2_000L })
        frames("be_nessie", inp(day, summer, 7, 15, L, snowD = 0.0, ice = 0.0), List(2) { day + it * 300L }, rare = List(2) { 1_300L + it * 4_000L })
        frames("be_storm", inp(day, storm, 7, 15, L, false, snowD = 0.0, ice = 0.0), List(2) { day + it * 100L }, day)
        frames("be_fire", inp(at(2027, 8, 1, 22, 0), mild, 8, 1, L, snowD = 0.0, ice = 0.0), List(3) { at(2027, 8, 1, 22, 0) + it * 600L })
        frames("be_hallo", inp(at(2027, 10, 31, 20, 0), clear, 10, 31, L, snowD = 0.0, ice = 0.0), List(2) { at(2027, 10, 31, 20, 0) + it * 600L })
        frames("be_easter", inp(at(2027, 3, 28, 11, 0), summer, 3, 28, L, snowD = 0.0, ice = 0.0), List(2) { at(2027, 3, 28, 11, 0) / 40_000 * 40_000 + 6_000 + it * 300L })
        frames("be_santa", inp(at(2026, 12, 24, 19, 0), clear, 12, 24, L, snowD = .1, ice = 0.0), List(2) { at(2026, 12, 24, 19, 0) / 45_000 * 45_000 + 7_000 + it * 300L })
    }

    @Test fun posters() {
        val day = at(2027, 7, 15, 14, 0); val nt = at(2026, 12, 20, 20, 0)
        for (p in Place.PREIKESTOLEN until Place.names.size) if (p != Place.STARTPLATZ) {
            frames("po_$p", inp(day, summer, 7, 15, p, false, snowD = 0.0, ice = 0.0), List(3) { day / 120_000 * 120_000 + 24_500 + it * 3_300L })
            frames("po_${p}n", inp(nt, clear, 12, 20, p, false, snowD = .1, ice = 0.0), List(2) { nt / 120_000 * 120_000 + 24_500 + it * 3_300L })
        }
        frames("po_zug", inp(day, summer, 7, 15, 32, false, snowD = 0.0, ice = 0.0), listOf(5L, 10L, 14L).map { day / 57_000 * 57_000 + it * 1000 })
        frames("po_start", inp(day, summer, 7, 15, Place.STARTPLATZ, snowD = 0.0, ice = 0.0), listOf(20L, 31L, 36L, 43L, 48L, 60L).map { day / 90_000 * 90_000 + it * 1000 })
        frames("po_startn", inp(nt, clear, 12, 20, Place.STARTPLATZ, snowD = 0.0, ice = 0.0), listOf(20L, 34L, 42L).map { nt / 90_000 * 90_000 + it * 1000 })
    }
    /** The sky is never empty for long: some rocket is up in each ten seconds of an hour, at a pixel place and a poster. */
    @Test fun rocketsKeepComing() {
        for (at in listOf(0, 12)) { place = at; val t0 = at(2026, 12, 31, 21, 0); val with = base(inp(t0, clear, 12, 31, at).copy(own = setOf("fireworks"))).second; val without = base(inp(t0, clear, 12, 31, at).copy(off = setOf("xmas"))).second
            class Count : Pen { var n = 0; override fun dot(x: Float, y: Float, r: Float, color: Int, alpha: Int) { n++ }
                override fun ring(x: Float, y: Float, r: Float, width: Float, color: Int, alpha: Int) {}
                override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, alpha: Int) {}
                override fun wash(color: Int, alpha: Int) {} }
            val a = Motion(); val b = Motion(); var seen = t0; var t = t0
            while (t < t0 + 3_600_000) { val x = Count(); val y = Count(); a.draw(x, with, t, true, p, bw, H); b.draw(y, without, t, true, p, bw, H); if (x.n > y.n + 30) seen = t; org.junit.Assert.assertTrue("no rocket at $at for ${(t - seen) / 1000} s", t - seen < 10_000); t += 200 } }
    }
}
