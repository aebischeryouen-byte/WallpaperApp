package ch.youen.stmoritz

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Random
import java.util.TimeZone

/** Every place on random days, hours, weathers and screen shapes: nothing may throw, and no dot may be left unpainted. */
class FuzzTest {
    private class Count : Pen {
        var n = 0; var bad = 0
        private fun ok(vararg v: Float) { n++; if (v.any { it.isNaN() || it.isInfinite() }) bad++ }
        override fun dot(x: Float, y: Float, r: Float, color: Int, alpha: Int) { ok(x, y, r); if (r <= 0 || alpha !in 0..255) bad++ }
        override fun ring(x: Float, y: Float, r: Float, width: Float, color: Int, alpha: Int) = ok(x, y, r, width)
        override fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Int, alpha: Int) = ok(x0, y0, x1, y1, width)
        override fun wash(color: Int, alpha: Int) = ok(1f)
    }

    @Test fun nothingBreaks() {
        val r = Random(42); val codes = intArrayOf(0, 1, 2, 3, 45, 48, 51, 61, 65, 71, 75, 80, 85, 95, 99)
        val special = intArrayOf(1231, 101, 128, 207, 313, 328, 801, 815, 1031, 1206, 1224, 124, 214, 623)
        var most = 0; var slowest = 0L; var where = ""
        for (i in 0 until 1600) {
            val c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Zurich")).apply { clear(); set(2027, r.nextInt(12), 1 + r.nextInt(28), r.nextInt(24), r.nextInt(60)) }
            if (i % 4 == 0) { val s = special[r.nextInt(special.size)]; c.set(Calendar.MONTH, s / 100 - 1); c.set(Calendar.DAY_OF_MONTH, s % 100) }
            val t = c.timeInMillis; val code = codes[r.nextInt(codes.size)]; val temp = -15.0 + r.nextInt(45)
            val wx = if (i % 30 == 0) null else Wx(temp, code, r.nextInt(101), if (code >= 51) r.nextDouble() * 5 else 0.0, if (code in 71..86) r.nextDouble() * 2 else 0.0, r.nextDouble() * 60, r.nextDouble() * 360, 100.0 + r.nextInt(30000))
            val place = i % Place.names.size; val rows = Scene.minRows(place) + r.nextInt(90)
            val inp = SceneInput(c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0, 5.0 + r.nextInt(4), 16.0 + r.nextInt(6), Astro.sun(t, 46.5, 9.8), Astro.moon(t, 46.5, 9.8), wx,
                c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), r.nextDouble() * 900, rows, t / 3_600_000L, if (r.nextBoolean()) -1.0 else r.nextInt(60).toDouble(), c.get(Calendar.DAY_OF_WEEK),
                r.nextInt(3) == 0, r.nextInt(6), place, 2027, if (r.nextBoolean()) -1.0 else r.nextInt(80) / 100.0,
                own = if (i % 3 == 0) listOf("fireworks", "birthday", "hearts", "snow", "confetti", "lanterns", "meteors", "aurora", "santa", "easter", "halloween", "banner").filterTo(HashSet()) { i % 9 == 0 || r.nextInt(3) == 0 } else emptySet(), text = listOf("Alles Gute zum 20. Tag!", "Hoi", "")[i % 3], off = if (i % 7 == 0) setOf("xmas", "fest", "nat") else emptySet())
            val t0 = System.nanoTime(); val res = Scene.build(inp); val ms = (System.nanoTime() - t0) / 1_000_000
            if (i > 40 && ms > slowest) slowest = ms
            assertTrue("empty dots in place $place", res.color.all { it ushr 24 == 0xFF })
            val m = Motion(); val pen = Count(); var now = t + r.nextInt(3_600_000)
            for (f in 0 until 60) {
                pen.n = 0; if (f == 20) m.tap(300f, 200f, now, 950f); if (f == 22) m.tap(310f, 210f, now, 950f); if (f == 30) m.tap(300f, 1200f, now, 950f)
                m.forceRareAt = if (f in 40..50) (f - 40) * 1200L else -1L
                m.draw(pen, res.dyn, now, f % 11 != 0, 11.25f, 1193, rows * 11)
                if (pen.n > most) { most = pen.n; where = "place $place ${res.dyn.events}" }
                now += if (f % 7 == 0) 4_000 else 66
            }
            assertTrue("bad drawing values in place $place ${res.dyn.events}", pen.bad == 0)
        }
        java.io.File("build/fuzz.txt").writeText("most draw calls in a frame: $most ($where); slowest build: $slowest ms\n")
    }
}
