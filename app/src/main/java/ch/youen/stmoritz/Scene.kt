package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/** Plain ARGB helpers, free of Android, so the scene can also be drawn in a JVM test. */
object Px {
    fun hx(s: String): Int = (s.removePrefix("#").toLong(16) or 0xFF000000L).toInt()
    fun r(c: Int) = (c shr 16) and 255
    fun g(c: Int) = (c shr 8) and 255
    fun b(c: Int) = c and 255
    private fun cl(v: Double) = v.roundToInt().coerceIn(0, 255)
    fun rgb(r: Double, g: Double, b: Double) = (0xFF shl 24) or (cl(r) shl 16) or (cl(g) shl 8) or cl(b)
    fun mix(a: Int, b: Int, t: Double): Int {
        val k = t.coerceIn(0.0, 1.0)
        return rgb(r(a) + (r(b) - r(a)) * k, g(a) + (g(b) - g(a)) * k, b(a) + (b(b) - b(a)) * k)
    }
    fun mul(a: Int, f: Double) = rgb(r(a) * f, g(a) * f, b(a) * f)
}

/** What the scene depends on. */
data class SceneInput(
    val hour: Double,            // local time of day, 0..24
    val sunriseH: Double, val sunsetH: Double,
    val sun: Astro.Sky, val moon: Astro.Moon,
    val wx: Wx?,
    val month: Int, val day: Int,
    val cloudShift: Double,      // cells the clouds have drifted
    val visRows: Int,
    val cloudSeed: Long,
    val iceCm: Double = -1.0,  // estimated ice on the lake; -1 uses the calendar
    val weekday: Int = 0,      // Calendar.SUNDAY = 1 ... SATURDAY = 7
    val sim: Boolean = false,  // a test date: events show at any time of day
    val stormG: Int = 0,       // NOAA geomagnetic storm level now, for the aurora
)

/** The parts that move: drawn over the finished picture each frame. */
class SceneDyn(
    val night: Boolean, val dayness: Double,
    val treeLights: List<IntArray>,          // row, col, color
    val antenna: List<IntArray>,             // row, col
    val cars: Boolean, val track: DoubleArray, // cx, cy, ax, ay in visible cells
    val precip: Int, val precipAmount: Double, // 0 none, 1 snow, 2 rain
    val windX: Double, val storm: Boolean,
    val iceColor: Int,
    val shoreRow: Int, val cover: Double,
    val darkWindows: List<IntArray> = emptyList(),
    val chimneys: List<IntArray> = emptyList(),      // row, col
    val gondola: DoubleArray? = null,                // x0, y0, x1, y1 of the cable, in cells
    val events: Set<String> = emptySet(),             // fireworks, horses, skaters, skiers, marathon, boats, aurora, mist, rainbow
    val lakeState: Int = 0, val temp: Double = 0.0,
)

class SceneResult(val cols: Int, val rows: Int, val color: IntArray, val size: ByteArray, val dyn: SceneDyn)

object Scene {
    const val VIEW = 96                       // dots across the screen
    const val COLS = 106                      // dots across the scene, 10 more for parallax
    /** Zoom: dots per design unit. The scene was drawn on a 60 wide grid; 1.05 shows it smaller, with land added at the sides. */
    const val K = 1.2
    const val SHORE_ROW = 126                 // the lake shore stays at this row
    fun X(xd: Double) = (53 + (xd - 30) * K).roundToInt()
    fun Y(yd: Double) = (SHORE_ROW + (yd - 84) * K).roundToInt()
    fun X(xd: Int) = X(xd.toDouble()); fun Y(yd: Int) = Y(yd.toDouble())
    fun L(v: Double) = max(1, (v * K).roundToInt()); fun L(v: Int) = L(v.toDouble())
    fun xd(c: Int) = (c - 53) / K + 30
    fun yd(r: Int) = (r - SHORE_ROW) / K + 84

    private const val SKY: Byte = 0; private const val LAND: Byte = 1; private const val LIGHT: Byte = 2; private const val WATER: Byte = 3
    const val SIZE_NORMAL: Byte = 0; const val SIZE_BIG: Byte = 1; const val SIZE_SMALL: Byte = 2

    private val IVORY = Px.hx("#EDE8D5"); private val BRASS = Px.hx("#D9A441")
    private val SNOW = Px.hx("#C9D6D2"); private val ROCK = Px.hx("#34463F"); private val FIR = Px.hx("#163A27")
    private val WARM = Px.hx("#FFD27A"); private val WIN_OFF = Px.hx("#3A3328"); private val LAMP = Px.hx("#FFE2A0")
    private val RED = Px.hx("#FF4A3C"); private val FACADE = Px.hx("#C9B79A"); private val SLATE = Px.hx("#5A6670")
    private val SLATE_D = Px.hx("#46525A"); private val MEADOW = Px.hx("#3F6A3A"); private val ROOF_SUMMER = Px.hx("#6B5B50")
    private val ALPEN = Px.hx("#FF9E9A"); private val LARCH = Px.hx("#C8962E"); private val FLOOD = Px.hx("#F2F7FF")
    private val RAINBOW = intArrayOf(Px.hx("#E0483A"), Px.hx("#F08A2C"), Px.hx("#F2D24A"), Px.hx("#5CC46A"), Px.hx("#4A8FE0"), Px.hx("#7A5AC8"))
    private val PATH_SUMMER = Px.hx("#6E6A5E"); private val SUN = Px.hx("#FFD43B"); private val MOON_DARK = Px.hx("#56627A")

    fun smooth(a: Double, b: Double, x: Double): Double { val t = ((x - a) / (b - a)).coerceIn(0.0, 1.0); return t * t * (3 - 2 * t) }

    fun season(month: Int, day: Int): Triple<Double, Boolean, Int> {    // snow amount, tree, lake (0 open, 1 floes, 2 frozen)
        val snow = when {
            (month == 11 && day >= 15) || month == 12 || month in 1..3 || (month == 4 && day <= 15) -> 1.0
            month == 11 || month == 4 -> 0.5
            else -> 0.0
        }
        val tree = (month == 11 && day >= 15) || month == 12 || month == 1 || month == 2
        val lake = when {
            month in 1..3 -> 2
            month == 12 || (month == 4 && day <= 20) -> 1
            else -> 0
        }
        return Triple(snow, tree, lake)
    }

    fun build(inp: SceneInput): SceneResult {
        val cols = COLS; val rows = inp.visRows
        val shore = SHORE_ROW
        val col = IntArray(rows * cols); val kind = ByteArray(rows * cols)
        val nz = Random(4).let { r -> DoubleArray(rows * cols) { r.nextDouble() } }
        fun n(r: Int, c: Int) = nz[r.coerceIn(0, rows - 1) * cols + c.coerceIn(0, cols - 1)]
        // clustered noise: soft blobs of about 4 dots, with a little grain, so snow lies in patches and not as salt
        val cw = cols / 4 + 2; val coarse = Random(5).let { r -> DoubleArray((rows / 4 + 2) * cw) { r.nextDouble() } }
        fun m(r: Int, c: Int): Double {
            val fy = r.coerceIn(0, rows - 1) / 4.0; val fx = c.coerceIn(0, cols - 1) / 4.0; val y0 = fy.toInt(); val x0 = fx.toInt(); val ty = fy - y0; val tx = fx - x0
            fun g(y: Int, x: Int) = coarse[y * cw + x]
            val sm = (g(y0, x0) * (1 - tx) + g(y0, x0 + 1) * tx) * (1 - ty) + (g(y0 + 1, x0) * (1 - tx) + g(y0 + 1, x0 + 1) * tx) * ty
            return .75 * sm + .25 * n(r, c)
        }
        // cells of the ski run; anything drawn over them later (a house) is no longer run
        val onRun = BooleanArray(rows * cols)
        fun put(r: Int, c: Int, v: Int, k: Byte = LAND) { if (r in 0 until rows && c in 0 until cols) { col[r * cols + c] = v; kind[r * cols + c] = k; onRun[r * cols + c] = false } }
        val lights = ArrayList<DoubleArray>()   // r, c, strength

        // light of the day
        val alt = inp.sun.alt
        val dayness = smooth(-8.0, 5.0, alt)
        val dusk = max(0.0, 1 - abs(alt + 1.5) / 6.5)
        val cover = (inp.wx?.cloud ?: 20) / 100.0
        val night = alt < -2
        val (snowAmt, tree, lakeState0) = season(inp.month, inp.day)
        val ice = inp.iceCm
        val lakeState = when {
            ice >= 10 -> 2
            ice > 0 -> 1
            ice == 0.0 -> 0
            snowAmt == 0.0 -> 0
            else -> lakeState0
        }
        val cars = inp.month == 1 && inp.day >= 25 && lakeState == 2 && (ice < 0 || ice >= 27)
        val h = inp.hour; val weekend = inp.sim || inp.weekday == 1 || inp.weekday == 7
        val daytime = inp.sim || (h in 9.5..16.5)
        val horses = inp.month == 2 && weekend && lakeState == 2 && daytime && (ice < 0 || ice >= 27)
        val marathon = inp.month == 3 && inp.day in 8..14 && (inp.sim || inp.weekday == 1) && lakeState == 2 && (inp.sim || h in 8.0..14.0)
        val events = HashSet<String>()
        if (horses) events += "horses"
        if (marathon) events += "marathon"
        if (lakeState == 2 && !cars && !horses && daytime) { events += "skaters"; events += "skiers" }
        if (lakeState == 0 && inp.month in 6..9 && (inp.sim || (h in 11.0..18.5 && (inp.wx?.wind ?: 0.0) >= 8))) events += "boats"
        if ((inp.month == 12 && inp.day == 31 && h >= 23.9) || (inp.month == 1 && inp.day == 1 && h < 0.7) ||
            (inp.month == 8 && inp.day == 1 && h in 21.5..23.5) || (inp.sim && (inp.month * 100 + inp.day == 1231 || inp.month * 100 + inp.day == 801))) events += "fireworks"
        if (inp.stormG >= 3) events += "aurora"
        val track = cars || horses
        var skyTop = Px.mix(Px.hx("#01040A"), Px.hx("#143426"), dayness)
        var skyLow = Px.mix(Px.hx("#0D1C26"), Px.hx("#4C7B68"), dayness)
        skyLow = Px.mix(skyLow, Px.hx("#8A5A34"), dusk * 0.75)
        skyTop = Px.mix(skyTop, Px.hx("#0E1E2A"), dusk * 0.5)
        val grey = Px.mix(Px.hx("#0A0F12"), Px.hx("#56625E"), dayness)
        skyTop = Px.mix(skyTop, grey, cover * 0.55); skyLow = Px.mix(skyLow, grey, cover * 0.55)
        val dim = 0.55 + 0.37 * dayness - 0.1 * cover * dayness
        val glow = 1 - dayness
        fun snowy(r: Int, c: Int) = snowAmt >= 1.0 || n(r, c) < snowAmt * 0.9
        fun snowOr(r: Int, c: Int, winter: Int, summer: Int) = if (snowy(r, c)) winter else summer

        for (r in 0 until rows) { val v = Px.mix(skyTop, skyLow, (r.toDouble() / shore).pow(1.3)); for (c in 0 until cols) col[r * cols + c] = v }

        // like the view across the lake: one far snowy peak, then low, round, wooded hills with clearings
        val walk = Random(8); var drift = 0.0
        val jag = DoubleArray(cols) { drift = (drift + (walk.nextDouble() - .5) * 1.2).coerceIn(-1.5, 1.5); drift }
        fun bump(x: Double, at: Double, wd: Double) = exp(-((x - at) / wd).pow(2))
        run {
            val peak = IntArray(cols) { c -> val x = xd(c); Y(min(44 + abs(x - 68) * 1.25, 49 + abs(x - 44) * 1.1) + jag[c] * .6) }
            for (c in 0 until cols) for (r in peak[c] until shore) {
                val d = r - peak[c]
                val cap = if (snowAmt > 0) d < L(7) || n(r, c) > .8 else d < 2
                val alpen = if (cap && alt > -2 && alt < 5 && cover < .7) .55 * (1 - abs(alt - 1.5) / 3.5).coerceIn(0.0, 1.0) else 0.0
                put(r, c, Px.mix(Px.mix(if (cap) Px.mul(SNOW, .8) else Px.mul(ROCK, .8), ALPEN, alpen), skyLow, .5 * (1 - alpen)))
            }
        }
        val back = IntArray(cols) { c -> val x = xd(c)
            Y(57 - 6 * bump(x, 58.0, 13.0) - 4 * bump(x, 34.0, 10.0) - 3 * bump(x, 74.0, 8.0) + .8 * sin(x / 3.1) + jag[c] * .4) }
        for (c in 0 until cols) for (r in back[c] until shore) {
            val clearing = snowAmt > 0 && (m(r, c) > .78 || (yd(r) in 60.0..64.0 && xd(c) in 46.0..54.0) || (yd(r) in 58.0..61.0 && xd(c) in 64.0..69.0))
            val larch = inp.month == 10 && n(r, c) < .3
            put(r, c, Px.mix(if (clearing) Px.mul(SNOW, .8) else if (larch) Px.mul(LARCH, .85) else Px.mul(FIR, if ((r + c) % 3 != 0) .95 else .75), skyLow, .25))
        }
        val far = IntArray(cols) { c -> val x = xd(c); Y(66 - 4 * bump(x, 62.0, 9.0) - 2.5 * bump(x, 44.0, 7.0) + .6 * sin(x / 2.2)) }
        for (c in 0 until cols) for (r in far[c] until shore) {
            val clearing = snowAmt > 0 && m(r, c) > .8
            put(r, c, if (clearing) Px.mul(SNOW, .85) else Px.mul(FIR, if ((r + c) % 4 != 0) 1.0 else .8))
            if (r == far[c] && c % 2 == 0 && snowAmt > 0) put(r, c, Px.mul(SNOW, .75))
        }
        // low cloud on the hills when it is overcast
        val hillFog = cover > .85
        if (hillFog || (inp.wx != null && (inp.wx.code == 45 || inp.wx.code == 48))) events += "mist"
        // forested hill with a ski run down from the top
        fun pisteX(y: Double) = 9.0 + (y - 45) * 0.62 + 1.2 * sin(y / 3.0)
        fun pisteHalf(y: Double): Double = if (y > 61) 1.4 + (y - 61) * .8 else 1.4
        fun onPiste(x: Double, y: Double): Boolean = y in 45.0..63.0 && abs(x - pisteX(y)) < pisteHalf(y)
        val hill = IntArray(cols) { c -> val x = xd(c); Y(40 + max(0.0, x - 4) * .55 + 1.2 * sin(x / 2.3)) - (if (c % 3 == 1) 1 else 0) }
        for (c in 0 until cols) {
            for (r in hill[c] until shore) {
                val slope = onPiste(xd(c), yd(r))
                val larch = inp.month == 10 && n(r, c) < .3
                val v = if ((slope || m(r, c) > .77) && snowy(r, c)) Px.mul(SNOW, if (slope) .9 else .8)
                    else if (slope) Px.mix(MEADOW, FIR, .45) else if (larch) LARCH else Px.mul(FIR, if ((r + c) % 3 != 0) 1.0 else .78)
                put(r, c, v)
                if (slope) onRun[r * cols + c] = true
            }
            put(hill[c], c, if (c % 2 == 0 && snowAmt > 0) Px.mul(SNOW, .8) else Px.mul(FIR, .9))
        }
        // antenna on the hill
        val ac = X(7)
        for (r in Y(31) until Y(40)) put(r, ac, Px.hx("#5A5A5A"))
        for (r in Y(31) until Y(40) step 3) { put(r, ac - 1, Px.hx("#444444")); put(r, ac + 1, Px.hx("#444444")) }
        val antenna = listOf(intArrayOf(Y(30), ac), intArrayOf(Y(35), ac))
        for (a in antenna) put(a[0], a[1], if (night) RED else Px.hx("#6A3A36"), if (night) LIGHT else LAND)
        // floodlights along the ski run: on in the evening in winter, from dusk to 22:00
        val floodOn = snowAmt > 0 && alt < -1 && (h >= 12 && h < 22.0)
        val flood = ArrayList<IntArray>()
        run {
            var y = 46.0
            while (y < 62.0) {
                val r = Y(y); val c = X(pisteX(y) - 1.9)
                put(r + 1, c, Px.hx("#3A3A3A")); put(r, c, if (floodOn) FLOOD else Px.hx("#6A6A66"), if (floodOn) LIGHT else LAND)
                if (floodOn) flood += intArrayOf(r, c)
                y += 4.0
            }
        }
        // a gondola line from the village up the hill, with a small station at the top
        val gTop = doubleArrayOf(X(3.0).toDouble(), Y(42.0).toDouble()); val gLow = doubleArrayOf(X(25.0).toDouble(), Y(71.0).toDouble())
        run {
            val steps = (hypot(gLow[0] - gTop[0], gLow[1] - gTop[1]) * 1.5).toInt()
            for (i in 0..steps) {
                val f = i.toDouble() / steps; val c = (gTop[0] + (gLow[0] - gTop[0]) * f).roundToInt(); val r = (gTop[1] + (gLow[1] - gTop[1]) * f + 1.2 * sin(PI * f)).roundToInt()
                if (i % 2 == 0) { val k = r * cols + c; if (k in col.indices && kind[k] != LIGHT) col[k] = Px.mix(col[k], Px.hx("#1A1A1A"), .55) }
            }
            val tc = gTop[0].toInt(); val tr = gTop[1].toInt()
            for (dc in -1..1) { put(tr, tc + dc, Px.hx("#4A4440")); put(tr - 1, tc + dc, snowOr(tr, tc, Px.mul(SNOW, .9), Px.hx("#5A5450"))) }
            put(tr, tc, if (night) WARM else WIN_OFF, if (night) LIGHT else LAND); if (night) lights += doubleArrayOf(tr.toDouble(), tc.toDouble(), .8)
        }

        fun windowLit(pid: Int): Boolean {
            if (dayness > 0.85) return false
            val r = Random(pid * 7919L + 17)
            val present = r.nextDouble() < 0.95
            val on = inp.sunsetH + r.nextDouble() * 1.5 - 0.4
            val off = 22 + r.nextDouble() * 5.0
            val morning = r.nextDouble() < 0.4
            val mOn = 6 + r.nextDouble(); val mOff = inp.sunriseH + 0.3 + r.nextDouble() * 0.5
            val h = inp.hour; val hh = if (h < 12) h + 24 else h
            return present && ((hh >= on && hh < off) || (morning && h >= mOn && h < mOff))
        }
        val darkWindows = ArrayList<IntArray>()
        val chimneys = ArrayList<IntArray>()
        fun win(r: Int, c: Int, pid: Int) {
            if (c !in 0 until cols) return
            val on = windowLit(pid)
            if (!on && r in 0 until rows) darkWindows += intArrayOf(r, c)
            put(r, c, if (on) WARM else WIN_OFF, if (on) LIGHT else LAND)
            if (on) lights += doubleArrayOf(r.toDouble(), c.toDouble(), 1.0)
        }
        // Engadin houses: light plaster in a few tones, a shaded side, eaves that cast a line,
        // low gable roofs under snow, a chimney now and then; hotels with a cornice, an attic floor and floor bands.
        val plaster = intArrayOf(Px.hx("#E2D9C6"), Px.hx("#D8C7A6"), Px.hx("#E6DFD2"), Px.hx("#CDB08C"), Px.hx("#D6C2B4"), Px.hx("#C9BFA9"))
        val glass = Px.hx("#2B3440")
        fun block(c0: Int, base: Int, w: Int, h: Int, pid: Int, pitch: Boolean) {
            val wall = Px.mul(plaster[Math.floorMod(pid * 7 + 3, plaster.size)], .72)
            val hotel = !pitch && h >= 5
            for (r in base - h until base) for (c in c0 until c0 + w) {
                var v = if (c == c0 + w - 1 && w > 2) Px.mul(wall, .78) else wall          // shaded right side
                if (hotel && (base - r) % 2 == 0 && r < base - 1) v = Px.mul(v, .9)       // floor bands
                put(r, c, v)
            }
            for (c in c0 until c0 + w) put(base - h, c, Px.mul(wall, .62))                // shadow under the eaves
            if (!pitch) {
                val top = base - h - 1
                for (c in c0 - 1..c0 + w) put(top, c, Px.hx("#4A4440"))                  // cornice
                if (hotel && w >= 5) {                                                     // attic floor, set back
                    for (c in c0 + 1 until c0 + w - 1) put(top - 1, c, Px.mul(wall, .85))
                    for (c in c0 + 2 until c0 + w - 2 step 2) win(top - 1, c, pid * 50 + 40 + c)
                    for (c in c0..c0 + w - 1) put(top - 2, c, snowOr(base, c, Px.mul(SNOW, .95), Px.hx("#5A5450")))
                } else for (c in c0 - 1..c0 + w) put(top - 1, c, snowOr(base, c, Px.mul(SNOW, .95), Px.hx("#5A5450")))
            } else {
                // low gable with an overhang of one dot on each side
                val mid = c0 + (w - 1) / 2.0
                val rh = (w + 3) / 4 + 1
                for (i in 0 until rh) {
                    val half = (i + 1) * (w + 2) / (2.0 * rh)
                    val r = base - h - rh + i
                    for (c in ceil(mid - half).toInt()..floor(mid + half).toInt()) if (c in c0 - 1..c0 + w) {
                        val v = if (i == rh - 1) Px.hx("#3E3A36")                               // roof edge
                            else Px.mul(snowOr(base, c, SNOW, ROOF_SUMMER), if (c <= mid) 1.0 else .82)
                        put(r, c, v)
                    }
                }
                if (pid % 3 == 0 && w >= 4) {                                              // chimney
                    val cc = (mid + w / 4.0).toInt(); val rr = base - h - rh + rh / 2
                    put(rr - 1, cc, Px.hx("#5A504A")); put(rr - 2, cc, Px.hx("#5A504A")); chimneys += intArrayOf(rr - 3, cc)
                }
            }
            var k = 0
            val small = h <= 4
            val rStart = base - h + (if (small) 1 else 2)
            for (r in rStart until base - (if (small) 0 else 1) step 2) for (c in c0 + 1 until c0 + w - 1 step 2) {
                val i = r * cols + c
                win(r, c, pid * 50 + k); k++
                if (i in kind.indices && kind[i] == LAND) col[i] = glass                        // dark window glass
            }
            put(base - 1, c0 + w / 2, Px.hx("#3A2A1E"))                                    // door
        }
        val rt = Random(21); var pid = 1
        // grand hotels on the slope, rising to the left
        block(X(-10), Y(77), 4, 4, pid++, false); block(X(-5), Y(76), 5, 5, pid++, true)
        var cd = 0
        while (cd < 40) {
            val w = rt.nextInt(3) + 3; val base = 76 - (max(0, 30 - cd) * .18).toInt(); val h = rt.nextInt(4) + 4
            block(X(cd), Y(base), L(w) or 1, L(h), pid++, rt.nextDouble() < .45)
            if (rt.nextDouble() < .6) block(X(cd + 1), Y(base - h - 3), 3, 3, pid++, true)
            cd += w + rt.nextInt(2)
        }
        // the palace hotel: mansard roof and a broad square tower with a wide pointed roof
        val gx = X(18); val gw = L(8) or 1; val gb = Y(74); val gh = L(7)
        block(gx, gb, gw, gh, pid++, false)
        val gt = gb - gh
        for (c in gx - 1..gx + gw) { put(gt - 1, c, SLATE_D); put(gt - 2, c, SLATE); put(gt - 3, c, snowOr(gt, c, Px.mul(SNOW, .9), SLATE)) }
        for (c in gx + 1 until gx + gw - 1 step 3) win(gt - 1, c, 990 + c)
        val tw = 4; val tx0 = gx + gw - tw - 1; val tTop = gt - 7
        for (r in tTop until gt) for (c in tx0 until tx0 + tw) put(r, c, Px.mul(FACADE, if (c < tx0 + tw / 2) .7 else .58))
        win(tTop + 2, tx0 + 1, 981); win(tTop + 2, tx0 + 2, 982); win(tTop + 4, tx0 + 1, 983)
        val roofH = 5
        for (i in 0 until roofH) {                                   // wide pyramid roof, from 7 dots down to 1
            val half = (roofH - 1 - i) * 2 / (roofH - 1) + (if (i == 0) 1 else 0)
            val mid = tx0 + tw / 2
            for (c in mid - half..mid + half) put(tTop - 1 - i, c, if (i == 0 && snowAmt > 0) Px.mul(SNOW, .85) else if (c <= mid) SLATE else SLATE_D)
        }
        put(tTop - 1 - roofH, tx0 + tw / 2, Px.hx("#6A6A6A"))
        // village church: slim tower with a needle spire, in scale with the houses
        val ch = X(11)
        val chTop = Y(62); val chBase = Y(73)
        for (r in chTop until chBase) for (c in ch - 1..ch) put(r, c, Px.mul(plaster[2], if (c == ch) .62 else .74))
        val spireTop = Y(53)
        for (r in spireTop until chTop) { put(r, ch, SLATE_D); if (r >= chTop - 3) put(r, ch - 1, SLATE) }
        put(spireTop - 1, ch, if (night) BRASS else Px.hx("#B08A3A"))
        put(chTop + 1, ch - 1, if (night) Px.mix(IVORY, WARM, .3) else IVORY)                    // clock face
        put(chTop + 3, ch, Px.hx("#1A1612"))                                                     // belfry opening
        win(chTop + 6, ch - 1, 996)
        // leaning tower: short and square, leaning a little to the right, low pyramid cap
        val lt = X(34); val ltBase = Y(74); val ltTop = ltBase - 8
        for (r in ltTop until ltBase) {
            val off = if (r < ltTop + 4) 1 else 0
            for (c in lt + off until lt + off + 3) put(r, c, Px.mul(Px.hx("#9A9080"), if (c == lt + off + 2) .5 else .64))
        }
        put(ltTop + 1, lt + 2, Px.hx("#1A1612")); put(ltTop + 1, lt + 1, Px.hx("#2A241E"))          // belfry openings
        for (c in lt..lt + 4) put(ltTop - 1, c, if (c == lt || c == lt + 4) Px.hx("#5A4236") else Px.hx("#6E5040"))
        for (c in lt + 1..lt + 3) put(ltTop - 2, c, Px.hx("#6E5040"))
        put(ltTop - 3, lt + 2, Px.hx("#6E5040"))
        if (snowAmt > 0) { put(ltTop - 2, lt + 1, Px.mul(SNOW, .9)); put(ltTop - 3, lt + 2, Px.mul(SNOW, .9)) }
        // the village continues along the right shore
        val rb = Random(5)
        var dx = 42
        while (dx < 76) {
            val w = 3 + rb.nextInt(2); val h = 2 + rb.nextInt(3); val base = Y(80) + rb.nextInt(3)
            block(X(dx), base, w, h, pid++, rb.nextDouble() < .6)
            dx += w + 1 + rb.nextInt(2)
        }
        block(X(47), Y(79), 5, 4, pid++, false); block(X(66), Y(79), 5, 4, pid++, false)
        // lakeside: houses, a hotel on the right, small firs
        for (d in intArrayOf(-6, 1, 7, 30, 50)) block(X(d), shore - 2, 4, 3, pid++, true)
        block(X(56), shore - 2, 6, 5, pid++, false)
        block(X(65), shore - 2, 4, 3, pid++, true)
        for (d in intArrayOf(-9, 5, 13, 27, 38, 47, 61, 70)) {
            val c0 = X(d)
            for (i in 0 until 7) for (dc in -(i / 2)..(i / 2)) {
                val edge = abs(dc) == i / 2 && i % 2 == 0
                put(shore - 9 + i, c0 + dc, if (edge && snowAmt > 0) Px.mul(SNOW, .85) else Px.mul(FIR, .9))
            }
            put(shore - 2, c0, Px.hx("#3A2A1E"))
        }
        // promenade with lamps
        for (c in 0 until cols) {
            put(shore - 1, c, if (snowAmt > 0) Px.mul(SNOW, .75) else PATH_SUMMER)
            if (c % 8 == 3) {
                put(shore - 2, c, Px.hx("#333333"))
                if (night) { put(shore - 1, c, LAMP, LIGHT); lights += doubleArrayOf((shore - 1).toDouble(), c.toDouble(), 1.4) }
            }
        }
        // Christmas tree, 15 November to end of February
        val treeLights = ArrayList<IntArray>()
        if (tree) {
            val tcx = X(43); val tb = shore - 1; val th = L(12); val tr = Random(77)
            val palette = intArrayOf(WARM, IVORY, RED, WARM)
            for (i in 0 until th) {
                val half = 1 + i * 4 / th + (if (i % 4 == 3) 1 else 0)
                for (dc in -half..half) {
                    val lit = tr.nextDouble() < .3 && night
                    val edge = abs(dc) == half && i % 2 == 0
                    val v = if (lit) palette[Math.floorMod(dc + i, 4)] else if (edge && snowAmt > 0) Px.mul(SNOW, .95)
                        else if ((dc + i) % 3 != 0) Px.hx("#1E5A34") else Px.hx("#287044")
                    put(tb - th + i, tcx + dc, v, if (lit) LIGHT else LAND)
                    if (lit) { lights += doubleArrayOf((tb - th + i).toDouble(), (tcx + dc).toDouble(), .5); treeLights += intArrayOf(tb - th + i, tcx + dc, v) }
                }
            }
            put(tb, tcx, Px.hx("#5A3A22"))
            for ((dr, dc) in listOf(-1 to 0, -2 to 0, -1 to -1, -1 to 1)) put(tb - th + dr, tcx + dc, if (night) BRASS else Px.hx("#B08A3A"), LIGHT)
            if (night) lights += doubleArrayOf((tb - th - 1).toDouble(), tcx.toDouble(), 1.2)
        }
        // lake: open, with floes, or frozen
        val lakeFar = Px.mix(Px.hx("#0A1418"), Px.hx("#24443E"), dayness); val lakeNear = Px.mix(Px.hx("#05090B"), Px.hx("#14302B"), dayness)
        val iceFar = Px.mix(Px.hx("#3A4650"), Px.hx("#AFC0BB"), dayness); val iceNear = Px.mix(Px.hx("#56626A"), Px.hx("#DDE6E2"), dayness)
        val floes = Y(98)
        for (r in shore until rows) {
            val t = (r - shore).toDouble() / max(1, rows - shore)
            for (c in 0 until cols) {
                if (lakeState == 2) put(r, c, Px.mul(Px.mix(iceFar, iceNear, t), .9 + .1 * m(r, c)), WATER)
                else {
                    var v = Px.mix(lakeFar, lakeNear, t)
                    if (lakeState == 1 && r > floes && m(r, c) > .66 - (r - floes) * .005) v = Px.mix(v, SNOW, .22 + .18 * n(r - 1, c))
                    put(r, c, v, WATER)
                }
            }
        }
        // the village mirrored in still water, faint and broken by ripples
        if (lakeState < 2) for (k in 1..L(14)) {
            val rs = shore - 1 - k; val rw = shore + k; if (rs < 0 || rw >= rows) break
            val a = .22 * (1 - k / L(14).toDouble())
            for (c in 0 until cols) {
                val cc = (c + (if ((rw * 3 + c) % 7 == 0) 1 else 0)).coerceAtMost(cols - 1)
                if (kind[rw * cols + c] == WATER && (rw + c) % 4 != 0) col[rw * cols + c] = Px.mix(col[rw * cols + c], col[rs * cols + cc], a)
            }
        }
        // reflections of the lights, shimmering streaks
        val rr = Random(3)
        for (l in lights) {
            val r0 = l[0].toInt(); val c0 = l[1].toInt(); val st = l[2]
            if (r0 > shore - L(22) && (rr.nextDouble() < .45 || st > 1.2)) {
                val len = (4 + L(16) * st * rr.nextDouble().pow(2)).toInt()
                for (r in shore until min(rows, shore + len)) if ((r * 5 + c0 * 3) % 3 != 0) {
                    val i = r * cols + c0
                    col[i] = Px.mix(col[i], WARM, (if (lakeState == 2) .2 else .45) * st * (1 - (r - shore) / L(30).toDouble()) * glow)
                }
            }
        }
        // ice race track, last week of January
        val trackC = doubleArrayOf(X(30).toDouble(), Y(98).toDouble(), L(25).toDouble(), L(7.5).toDouble())
        if (track) {
            val cx = trackC[0]; val cy = trackC[1]; val ax = trackC[2]; val ay = trackC[3]
            for (r in shore + 2 until rows) for (c in 0 until cols) {
                val e = ((c - cx) / ax).pow(2) + ((r - cy) / ay).pow(2)
                val i = r * cols + c
                if (e > .8 && e < 1.0) col[i] = Px.mul(col[i], .72)
                else if ((e >= 1.0 && e < 1.1) || (e > .7 && e <= .8)) col[i] = Px.mix(col[i], Px.mul(SNOW, 1.1), .5)
            }
        }
        // warm glow around lights
        for (l in lights) {
            val r = l[0].toInt(); val c = l[1].toInt()
            for (dr in -3..3) for (dc in -3..3) {
                val y = r + dr; val x = c + dc
                if (y in 0 until rows && x in 0 until cols && kind[y * cols + x] == LAND) {
                    val i = y * cols + x
                    col[i] = Px.mix(col[i], WARM, .28 * glow * max(0.0, 1 - hypot(dr.toDouble(), dc.toDouble()) / 4))
                }
            }
        }
        // the lit ski run glows cool white, the snow under it shines
        if (floodOn) {
            for (i in col.indices) if (onRun[i]) col[i] = Px.mix(col[i], FLOOD, .55)
            for (f in flood) for (dr in -3..3) for (dc in -3..3) {
                val y = f[0] + dr; val x = f[1] + dc
                if (y in 0 until rows && x in 0 until cols && kind[y * cols + x] != LIGHT) {
                    val i = y * cols + x; col[i] = Px.mix(col[i], FLOOD, .35 * max(0.0, 1 - hypot(dr.toDouble(), dc.toDouble()) / 4))
                }
            }
        }
        // light of the hour on land and water
        for (i in col.indices) if (kind[i] == LAND || kind[i] == WATER) col[i] = Px.mul(col[i], dim)
        if (floodOn) for (i in col.indices) if (onRun[i]) col[i] = Px.mix(col[i], FLOOD, .45)
        // the moon's path on open water
        if (night && inp.moon.alt > 0 && lakeState < 2) {
            val mc = ((inp.moon.az - 100) / 160 * VIEW + (COLS - VIEW) / 2).roundToInt()
            for (r in shore + 1 until min(rows, shore + 40)) for (dc in -1..1) {
                val c = mc + dc + ((r * 7) % 3 - 1); if (c !in 0 until cols || (r + c) % 2 == 0) continue
                val i = r * cols + c; col[i] = Px.mix(col[i], IVORY, .35 * (1 - (r - shore) / 40.0) * (if (dc == 0) 1.0 else .5))
            }
        }

        // the sky: clouds, stars, sun, moon, fog
        val vc = IntArray(rows * cols); val vsz = ByteArray(rows * cols)
        val wx = inp.wx
        val rainy = wx != null && (wx.precip > 0.1 || wx.code >= 51)
        val cloudCol = Px.mix(Px.mix(Px.hx("#1E2A24"), if (rainy) Px.hx("#7C8780") else Px.hx("#E4E8E2"), dayness), Px.hx("#8A6A54"), dusk * .5)
        val field = DoubleArray(rows * cols)
        val cr = Random(inp.cloudSeed); val puffs = (1 + cover * 22).toInt()
        val span = cols + 30
        val cloudBottom = Y(56)
        repeat(puffs) {
            val px0 = cr.nextDouble() * span; val py = 4 + cr.nextDouble() * (cloudBottom - 4); val w = L(5) + cr.nextDouble() * L(9); val h = L(1.5) + cr.nextDouble() * L(2.5)
            repeat(5) {
                val ox = ((px0 + (cr.nextDouble() - .5) * w * 1.4 + inp.cloudShift) % span + span) % span - 15
                val oy = py + (cr.nextDouble() - .5) * h
                val r0 = max(0, (oy - h).toInt()); val r1 = min(rows - 1, (oy + h).toInt() + 1)
                val c0 = max(0, (ox - w).toInt()); val c1 = min(cols - 1, (ox + w).toInt() + 1)
                for (r in r0..r1) for (c in c0..c1) {
                    val v = 1 - ((c - ox) / w).pow(2) - ((r - oy) / h).pow(2)
                    val i = r * cols + c; if (v > field[i]) field[i] = v
                }
            }
        }
        val fog = wx != null && (wx.code == 45 || wx.code == 48 || wx.vis < 1000)
        val fogCol = Px.mix(Px.hx("#2A3238"), Px.hx("#8A9692"), dayness)
        val fogMid = Y(48); val fogHalf = L(18).toDouble()
        val sr = Random(2)
        val starP = if (dayness < 0.3 && cover < 0.85) .018 * (1 - dayness / 0.3) else 0.0
        val horizonRow = Y(58); val topRow = 6
        fun skyPos(az: Double, a: Double) = doubleArrayOf((az - 100) / 160 * VIEW + (COLS - VIEW) / 2, horizonRow - a / 55 * (horizonRow - topRow))
        val sp = skyPos(inp.sun.az, alt); val mp = skyPos(inp.moon.az, inp.moon.alt)
        val r0d = 3.9
        // a rainbow opposite the sun, when it rains while the sun shines
        val rainbow = wx != null && alt in 4.0..40.0 && cover < .8 && (wx.precip > 0.1 || wx.code in 51..67 || wx.code in 80..82) && wx.temp > 1
        if (rainbow) events += "rainbow"
        val rbX = COLS - sp[0]; val rbY = horizonRow + 6.0; val rbR = 30.0
        for (r in 0 until rows) for (c in 0 until cols) {
            val i = r * cols + c
            var v = col[i]; var sz = SIZE_NORMAL
            if (kind[i] == LIGHT) sz = SIZE_BIG
            if (kind[i] == SKY) {
                val twinkle = sr.nextDouble(); val tw2 = sr.nextDouble()
                v = Px.mul(v, 1 - .22 * (1 - r.toDouble() / shore).coerceIn(0.0, 1.0).pow(2))     // the sky darkens toward the top
                if (twinkle < starP) { v = Px.mix(v, IVORY, .3 + tw2 * .6); sz = SIZE_SMALL }
                if (alt > -2) {
                    val ds = hypot(c - sp[0], r - sp[1])
                    if (ds < r0d) { v = SUN; sz = SIZE_BIG } else if (ds < 9.0) v = Px.mix(v, BRASS, (9.0 - ds) / 9.0 * .5 * (1 - cover * .7))
                }
                if (inp.moon.alt > -2) {
                    val dm = hypot(c - mp[0], r - mp[1])
                    if (dm < r0d) {
                        var u = (c - mp[0]) / r0d; val w = (r - mp[1]) / r0d
                        if (!inp.moon.waxing) u = -u
                        v = if (u >= (1 - 2 * inp.moon.fraction) * sqrt(max(0.0, 1 - w * w))) IVORY else MOON_DARK; sz = SIZE_BIG
                    } else if (dm < 8.0 && dayness < .5) v = Px.mix(v, IVORY, (8.0 - dm) / 8.0 * .15)
                }
                val f = field[i]
                if (f > .3) { v = Px.mix(v, cloudCol, .4 + .5 * min(1.0, f)); if (sz == SIZE_SMALL) sz = SIZE_NORMAL }
                if (rainbow) {
                    val d = hypot((c - rbX) / 1.0, (r - rbY) / 1.0)
                    val band = ((d - rbR) / 1.0).toInt()
                    if (band in 0 until RAINBOW.size) v = Px.mix(v, RAINBOW[band], .45)
                }
            }
            if (fog && kind[i] != LIGHT && abs(r - fogMid) < fogHalf) v = Px.mix(v, fogCol, .85 * max(0.0, 1 - abs(r - fogMid) / fogHalf))
            else if (hillFog && kind[i] != LIGHT && abs(r - Y(58)) < L(7)) v = Px.mix(v, fogCol, .6 * max(0.0, 1 - abs(r - Y(58)) / L(7).toDouble()))
            vc[i] = v; vsz[i] = sz
        }

        val precip = when {
            wx == null -> 0
            wx.snow > 0.0 || (wx.code in 71..77 || wx.code == 85 || wx.code == 86) -> 1
            wx.precip > 0.05 || wx.code in 51..67 || wx.code in 80..82 || wx.code >= 95 -> if (wx.temp <= 0.5) 1 else 2
            else -> 0
        }
        val amount = if (wx == null) 0.0 else max(wx.precip, wx.snow * 0.7).coerceAtLeast(if (precip > 0) 0.3 else 0.0)
        val windX = if (wx == null) 0.0 else -sin(Math.toRadians(wx.windDir)) * wx.wind
        return SceneResult(cols, rows, vc, vsz, SceneDyn(night, dayness, treeLights, antenna.filter { it[0] in 0 until rows }, cars, trackC, precip, amount, windX,
            wx != null && wx.code >= 95, Px.mix(iceFar, iceNear, .5), shore, cover, darkWindows,
            chimneys, doubleArrayOf(gTop[0], gTop[1], gLow[0], gLow[1]), events, lakeState, wx?.temp ?: 0.0))
    }
}
