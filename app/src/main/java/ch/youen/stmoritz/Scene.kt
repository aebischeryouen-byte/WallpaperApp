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
    fun lum(c: Int) = (0.3 * r(c) + 0.59 * g(c) + 0.11 * b(c)) / 255
}

// what a dot is
const val SKY: Byte = 0; const val LAND: Byte = 1; const val LIGHT: Byte = 2; const val WATER: Byte = 3
/** A dot that keeps the colour it is painted in: no light of the hour, no fog. */
const val OWN: Byte = 4

internal val IVORY = Px.hx("#EDE8D5"); internal val BRASS = Px.hx("#D9A441")
internal val SNOW = Px.hx("#D2D9DC"); internal val ROCK = Px.hx("#34463F"); internal val FIR = Px.hx("#163A27")
internal val WARM = Px.hx("#FFD27A"); internal val WIN_OFF = Px.hx("#3A3328"); internal val LAMP = Px.hx("#FFE2A0")
internal val RED = Px.hx("#FF4A3C"); internal val FACADE = Px.hx("#C9B79A"); internal val SLATE = Px.hx("#5A6670")
internal val SLATE_D = Px.hx("#46525A"); internal val MEADOW = Px.hx("#3F6A3A"); internal val ROOF_SUMMER = Px.hx("#6B5B50")
internal val ALPEN = Px.hx("#FF9E9A"); internal val LARCH = Px.hx("#C8962E"); internal val FLOOD = Px.hx("#F2F7FF")
internal val RAINBOW = intArrayOf(Px.hx("#E0483A"), Px.hx("#F08A2C"), Px.hx("#F2D24A"), Px.hx("#5CC46A"), Px.hx("#4A8FE0"), Px.hx("#7A5AC8"))
internal val PATH_SUMMER = Px.hx("#6E6A5E"); internal val SUN = Px.hx("#FFD43B"); internal val MOON_DARK = Px.hx("#56627A")

/** Places the wallpaper can show. */
object Place {
    const val ST_MORITZ = 0; const val NYHAVN = 1; const val RIVIERA = 2; const val FRIBOURG = 3; const val ST_MORITZ_LAKE = 4; const val BERGSEE = 5
    const val PREIKESTOLEN = 6; const val TREGDE = 7; const val LANDWASSER = 8; const val LOFOTEN = 9; const val STARTPLATZ = 10
    /** Painted in coarse dots like a poster. */
    fun isPoster(p: Int) = p >= BERGSEE
    val names = listOf("St. Moritz", "Kopenhagen, Nyhavn", "Italien, Cinque Terre", "Fribourg, Altstadt", "St. Moritz vom See, realistisch", "Bergsee, erfunden") + Spots.list.map { it.name }
    const val SCHWARZSEE = 16; const val ISLAND = 33; const val LEUCHTTURM = 49
    fun south(p: Int) = (Spots.of(p)?.lat ?: 0.0) < -10
    /** The name without its addition, for lists. */
    fun short(p: Int) = L.t(names[p]).substringBefore(",")
    /** The country a place shows, for its national day. */
    fun country(p: Int) = when (p) { 0, 3, 4, 5, 8, in 11..23 -> "CH"; 6, 7, 9 -> "NO"; 1 -> "DK"; 2, 26 -> "IT"; 24 -> "AT"; 25 -> "GR"; 27 -> "FR"; 28, 32 -> "GB"; 29 -> "NL"; 30 -> "CZ"; 31 -> "PT"; 33 -> "IS"; 34 -> "MC"; 35, 36 -> "JP"; 37, 38, 40 -> "US"; 41 -> "MA"; 42 -> "AR"; else -> "" }
    /** National days as month and day; in Britain the fireworks are on Bonfire Night. */
    val nationalDays = mapOf("CH" to 801, "NO" to 517, "DK" to 605, "IT" to 602, "AT" to 1026, "GR" to 325, "FR" to 714, "GB" to 1105, "NL" to 427, "CZ" to 1028, "PT" to 610, "IS" to 617, "MC" to 1119, "JP" to 211, "US" to 704, "MA" to 730, "AR" to 709)
    /** The short name with the seams where a long word may break. */
    fun breakable(p: Int) = listOf("Landwasser|viadukt", "Raketen|startplatz", "Lauter|brunnen", "Aletsch|gletscher", "Zukunfts|stadt", "Unterwasser|stadt", "Preike|stolen", "Schwarz|see").fold(short(p)) { s, w -> s.replace(w.replace("|", ""), w.replace("|", "\u00AD")) }
    /** Where no weather reaches. */
    val sheltered = setOf(43, 44, 45, 47, 48)
    /** Places that open at once; each other one shows its preview the first time. */
    val direct = setOf(ST_MORITZ, NYHAVN, BERGSEE, 11, 12, 27, 35, LEUCHTTURM)
    /** Under which heading the app lists a place. */
    fun group(p: Int) = when (p) { NYHAVN, RIVIERA -> "Europa"; BERGSEE -> "Erfunden"; in 0..4 -> "Schweiz"; else -> Spots.of(p)!!.group }
    fun isStMoritz(p: Int) = p == ST_MORITZ || p == ST_MORITZ_LAKE
    /** The place for where the phone is: St. Moritz at home in Switzerland, abroad the nearest one, else the coast or the harbour. */
    fun near(lat: Double, lon: Double): Int {
        if (lat in 45.8..47.85 && lon in 5.9..10.55) return ST_MORITZ
        fun km(la: Double, lo: Double) = hypot((la - lat) * 111.0, (lo - lon) * 111.0 * cos(Math.toRadians(lat)))
        val near = (listOf(Triple(NYHAVN, 55.68, 12.59), Triple(RIVIERA, 44.11, 9.73)) + Spots.list.mapIndexed { i, s -> Triple(PREIKESTOLEN + i, s.lat, s.lon) }).filter { !it.second.isNaN() }.minByOrNull { km(it.second, it.third) }
        if (near != null && km(near.second, near.third) < 350) return near.first
        return when { lat > 53.5 && lon in 3.0..30.0 -> NYHAVN; lat < 45.4 && lat > 30.0 && lon in -10.0..36.0 -> RIVIERA; else -> ST_MORITZ }
    }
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
    val place: Int = Place.ST_MORITZ,
    val year: Int = 2026,
    val snowDepth: Double = -1.0, // real snow depth at the place in m; -1 uses the calendar
    val lat: Double = 46.5,       // where the phone is
    val launchAt: Long = 0,       // when the next rocket flies, 0 if not known
    val own: Set<String> = emptySet(),  // what the user has chosen for this day, see Days
    val text: String = "",        // what the banner says
    val off: Set<String> = emptySet(),  // groups of feast days that are switched off: xmas, fest, nat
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
    val events: Set<String> = emptySet(),
    val lakeState: Int = 0, val temp: Double = 0.0,
    val place: Int = Place.ST_MORITZ,
    val road: Int = 0,                               // row the cars and trains run on
    val beacon: IntArray? = null,                    // lighthouse lamp: row, col
    val flicker: List<IntArray> = emptyList(),       // lanterns that flicker: row, col, color
    val laneTop: Int = 0, val laneBottom: Int = 0,   // rows where boats may sail
    val moonCell: DoubleArray? = null,               // col, row of the moon when up
    val sunCell: DoubleArray? = null,                // col, row of the sun when up
    val water: Int = 0,                              // a typical water color, for wakes and splashes
    val cols: Int = Scene.COLS,
    val tint: DoubleArray? = null,                   // the light things that move are seen in: red, green, blue
    val streaks: List<IntArray> = emptyList(),       // lamps standing in the water: col, first and last row below the shore, color
    val run: List<IntArray> = emptyList(),           // the ski run from top to bottom: row, col
    val rail: IntArray? = null,                      // the railway: row of the track, first col, last col
    val fall: IntArray? = null,                      // a waterfall: its left col, first and last row
    val launchAt: Long = 0,
    val spots: List<IntArray> = emptyList(),         // where people stand: row, first and last col
    val movers: List<Mover> = emptyList(), val effects: List<Fx> = emptyList(),
    val land: IntArray? = null,                      // for each dot below the shore the last row of the land it belongs to, -1 for water
    val flag: IntArray? = null,                      // the top of a flagpole: row, col
    val lift: DoubleArray? = null,                   // the aerial tramway: row and col below, row and col above
    val liftTimes: DoubleArray? = null,              // its departures today, in hours
    val hour: Double = 0.0,                          // local time of day of this picture
    val lane: IntArray? = null,                      // the lake road: row, last col
    val text: String = "",                           // what the banner says
    val fine: Boolean = false,                       // the picture has dots of half the size
)

/** cols may be a multiple of the columns of dyn: then the picture has finer dots than the grid things move on. */
class SceneResult(val cols: Int, val rows: Int, val color: IntArray, val size: ByteArray, val dyn: SceneDyn)

/** The canvas of dots a place is painted on, with the light of the hour. */
class Grid(val inp: SceneInput, val scale: Int = 1) {
    val view = Scene.view(inp.place) * scale; val cols = Scene.cols(inp.place) * scale; val rows = inp.visRows * scale; val shore = Scene.shoreRow(inp.place) * scale
    /** How much finer the dots are than in the pixel places. */
    val fine = view / Scene.VIEW.toDouble()
    private val k = Scene.K * fine
    val col = IntArray(rows * cols); val kind = ByteArray(rows * cols)
    val onRun = BooleanArray(rows * cols)
    private val nz = Random(4).let { r -> DoubleArray(rows * cols) { r.nextDouble() } }
    fun n(r: Int, c: Int) = nz[r.coerceIn(0, rows - 1) * cols + c.coerceIn(0, cols - 1)]
    // clustered noise: soft blobs of about 4 dots, with a little grain, so snow lies in patches and not as salt
    private val cw = cols / 4 + 2
    private val coarse = Random(5).let { r -> DoubleArray((rows / 4 + 2) * cw) { r.nextDouble() } }
    fun m(r: Int, c: Int): Double {
        val fy = Math.floorMod(r, rows) / 4.0; val fx = Math.floorMod(c, cols) / 4.0; val y0 = fy.toInt(); val x0 = fx.toInt(); val ty = fy - y0; val tx = fx - x0
        fun g(y: Int, x: Int) = coarse[y * cw + x]
        val sm = (g(y0, x0) * (1 - tx) + g(y0, x0 + 1) * tx) * (1 - ty) + (g(y0 + 1, x0) * (1 - tx) + g(y0 + 1, x0 + 1) * tx) * ty
        return .75 * sm + .25 * n(r, c)
    }
    fun put(r: Int, c: Int, v: Int, k: Byte = LAND) { if (r in 0 until rows && c in 0 until cols) { col[r * cols + c] = v; kind[r * cols + c] = k; onRun[r * cols + c] = false } }
    fun get(r: Int, c: Int) = if (r in 0 until rows && c in 0 until cols) col[r * cols + c] else 0
    fun X(xd: Double) = (cols / 2 + (xd - 30) * k).roundToInt(); fun Y(yd: Double) = (shore + (yd - 84) * k).roundToInt()
    fun X(xd: Int) = X(xd.toDouble()); fun Y(yd: Int) = Y(yd.toDouble())
    fun L(v: Double) = max(1, (v * k).roundToInt()); fun L(v: Int) = L(v.toDouble())
    fun xd(c: Int) = (c - cols / 2) / k + 30; fun yd(r: Int) = (r - shore) / k + 84

    val lights = ArrayList<DoubleArray>()   // r, c, strength
    val darkWindows = ArrayList<IntArray>()
    val chimneys = ArrayList<IntArray>()
    val treeLights = ArrayList<IntArray>()
    val flicker = ArrayList<IntArray>()
    val events = HashSet<String>()
    // only for places that bring their own light and clouds
    var ownLight = false; var cloudA: DoubleArray? = null; var tint: DoubleArray? = null
    val streaks = ArrayList<IntArray>(); var run: List<IntArray> = emptyList(); var rail: IntArray? = null; var lane: IntArray? = null
    var lift: DoubleArray? = null; var liftTimes: DoubleArray? = null
    var spots: List<IntArray> = emptyList()
    val movers = ArrayList<Mover>(); val effects = ArrayList<Fx>()
    var land: IntArray? = null
    var dry = false; var airless = false            // no water; no weather at all
    var fall: IntArray? = null; var flag: IntArray? = null

    // light of the day
    val alt = inp.sun.alt
    val dayness = Scene.smooth(-8.0, 5.0, alt)
    val dusk = max(0.0, 1 - abs(alt + 1.5) / 6.5)
    val cover = (inp.wx?.cloud ?: 20) / 100.0
    val night = alt < -2
    val h = inp.hour
    val glow = 1 - dayness
    var skyTop = 0; var skyLow = 0
    var snowAmt = 0.0; var tree = false
    var laden = false                       // deep snow: forests white, no green
    var lakeState = 0                       // 0 open, 1 floes, 2 frozen and white
    var solid = false                       // ice that carries people
    var cars = false
    var track = doubleArrayOf(0.0, 0.0, 1.0, 1.0)
    var antenna: List<IntArray> = emptyList()
    var gondola: DoubleArray? = null
    var floodOn = false; val flood = ArrayList<IntArray>()
    var road = shore - 1
    var beacon: IntArray? = null
    var laneTop = shore + 4; var laneBottom = shore + 30
    // water: colors far and near by day and by night, how strongly it mirrors, how far down
    var waterFarDay = Px.hx("#24443E"); var waterNearDay = Px.hx("#14302B")
    var waterFarNight = Px.hx("#0A1418"); var waterNearNight = Px.hx("#05090B")
    var mirrorRows = 32; var mirrorA = .60

    /**
     * A dot of forest: green in summer; under snow as the webcam shows it, white ground with dark firs and
     * bare brown larches standing in it, no green. density 0 open snow .. 1 dense wood.
     */
    fun wood(r: Int, c: Int, density: Double, f: Double): Int {
        val v = m(r + 17, c + 5)
        val d = (density + (v - .5) * 1.1).coerceIn(0.0, 1.0)
        // little trees in staggered rows, each 3 dots high: a tip, a body, a wider foot
        val band = r / 3; val ty = r % 3; val cx = c + (band % 2) * 2; val tx = Math.floorMod(cx, 4); val id = Math.floorDiv(cx, 4)
        val stands = Random(band * 131L + id * 7907L + 5).let { it.nextInt(); it.nextDouble() }
        val shape = if (ty == 0) tx == 1 else if (ty == 1) tx == 1 || (tx == 2 && stands > .5) else tx <= 2
        val trunk = if (d > .74) ty != 0 || tx in 1..2 else d > .22 && shape && stands < (d - .16) * 1.7
        if (!trunk) return Px.mul(Px.mix(SNOW, Px.hx("#8494A4"), .10 + .28 * d), .9 + .12 * f)
        val kindOf = m(r + 60, c * 2 + 9)
        val col = if (kindOf > .52) Px.hx("#6E5848") else if (kindOf > .4) Px.hx("#54463C") else Px.hx("#343C40")
        return Px.mul(col, .8 + .3 * f * n(r, c))
    }
    fun fir(r: Int, c: Int, f: Double, density: Double = .55): Int = if (laden && snowAmt > 0) wood(r, c, density, f)
    else { val v = m(r + 17, c + 5); Px.mul(if (v > .58) Px.hx("#35683F") else if (v < .4) Px.hx("#1C4630") else Px.hx("#28573A"), f) }
    fun snowy(r: Int, c: Int) = snowAmt >= 1.0 || n(r, c) < snowAmt * 0.9
    fun snowOr(r: Int, c: Int, winter: Int, summer: Int) = if (snowy(r, c)) winter else summer

    fun windowLit(pid: Int): Boolean {
        if (dayness > 0.85) return false
        val r = Random(pid * 7919L + 17)
        val present = r.nextDouble() < 0.95
        val on = inp.sunsetH + r.nextDouble() * 1.5 - 0.4
        val off = 22 + r.nextDouble() * 5.0
        val morning = r.nextDouble() < 0.4
        val mOn = 6 + r.nextDouble(); val mOff = inp.sunriseH + 0.3 + r.nextDouble() * 0.5
        val hh = if (h < 12) h + 24 else h
        return present && ((hh >= on && hh < off) || (morning && h >= mOn && h < mOff))
    }
    fun win(r: Int, c: Int, pid: Int, glass: Int = WIN_OFF) {
        if (c !in 0 until cols) return
        val on = windowLit(pid)
        if (!on && r in 0 until rows) darkWindows += intArrayOf(r, c)
        put(r, c, if (on) WARM else glass, if (on) LIGHT else LAND)
        if (on) lights += doubleArrayOf(r.toDouble(), c.toDouble(), 1.0)
    }
}

object Scene {
    const val VIEW = 96                       // dots across the screen
    const val COLS = 106                      // dots across the scene, 10 more for parallax
    /** Zoom: dots per design unit. The scene was drawn on a 60 wide grid. */
    const val K = 1.2
    const val SHORE_ROW = 126                 // the water's edge stays at this row
    /** The realistic view has finer dots, the invented lake coarser ones. */
    fun view(place: Int) = when (place) { Place.ST_MORITZ_LAKE -> 180; in Place.BERGSEE..99 -> 64; else -> VIEW }
    fun cols(place: Int) = when (place) { Place.ST_MORITZ_LAKE -> 200; in Place.BERGSEE..99 -> 70; else -> COLS }
    fun shoreRow(place: Int) = when (place) { Place.ST_MORITZ_LAKE -> 248; in Place.BERGSEE..99 -> 82; else -> SHORE_ROW }
    /** At least so many rows are painted, also on wide screens. */
    fun minRows(place: Int) = when (place) { Place.ST_MORITZ_LAKE -> 330; in Place.BERGSEE..99 -> 118; else -> 176 }

    const val SIZE_NORMAL: Byte = 0; const val SIZE_BIG: Byte = 1; const val SIZE_SMALL: Byte = 2

    fun smooth(a: Double, b: Double, x: Double): Double { val t = ((x - a) / (b - a)).coerceIn(0.0, 1.0); return t * t * (3 - 2 * t) }

    fun season(month: Int, day: Int): Triple<Double, Boolean, Int> {    // snow amount, tree, lake (0 open, 1 floes, 2 frozen)
        val snow = when {
            (month == 11 && day >= 15) || month == 12 || month in 1..3 || (month == 4 && day <= 15) -> 1.0
            month == 11 || month == 4 -> 0.5
            else -> 0.0
        }
        val tree = (month == 11 && day >= 15) || month == 12 || month == 1 || month == 2
        val lake = when {
            month in 1..3 || (month == 12 && day >= 20) -> 2
            month == 12 || (month == 4 && day <= 20) -> 1
            else -> 0
        }
        return Triple(snow, tree, lake)
    }

    /** Easter Sunday of a year (Gregorian), as month*100+day. */
    fun easter(y: Int): Int {
        val a = y % 19; val b = y / 100; val c = y % 100; val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30; val i = c / 4; val k = c % 4; val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451; val month = (h + l - 7 * m + 114) / 31; val day = (h + l - 7 * m + 114) % 31 + 1
        return month * 100 + day
    }

    fun build(wished: SceneInput): SceneResult {
        // a day with snowfall of one's own: it snows, whatever the real weather does
        val asked = if ("snow" in wished.own) wished.copy(wx = (wished.wx ?: Wx(0.0, 3, 80, 0.0, 0.0, 6.0, 270.0, 9000.0)).let { it.copy(snow = max(1.0, it.snow), cloud = max(70, it.cloud), precip = 1.0, vis = max(4000.0, it.vis)) }) else wished
        // the lighthouse always stands in a storm
        val inp = if (asked.place == Place.LEUCHTTURM) asked.copy(wx = (asked.wx ?: Wx(8.0, 95, 90, 2.0, 0.0, 60.0, 270.0, 9000.0)).let { it.copy(temp = max(3.0, it.temp), code = 95, cloud = 84, precip = 1.6, snow = if ("snow" in asked.own) 1.0 else 0.0, wind = 62.0, windDir = 270.0, vis = 12000.0) }) else asked
        val g = Grid(inp)
        with(g) {
            val md = inp.month * 100 + inp.day
            // the season of the place
            when (inp.place) {
                Place.ST_MORITZ, Place.ST_MORITZ_LAKE -> {
                    val (s, t, lake0) = season(inp.month, inp.day)
                    tree = t
                    // real snow depth wins; without it the meteorological winter (December to February) is white
                    val sd = inp.snowDepth
                    snowAmt = if (sd >= 0) (if (sd >= .05) 1.0 else if (sd >= .01) .5 else 0.0) else s
                    laden = snowAmt >= 1.0
                    val ice = inp.iceCm
                    // ice of any thickness carries snow and looks white; only thick ice carries people
                    lakeState = when { ice > 0 -> 2; ice == 0.0 -> 0; snowAmt == 0.0 -> 0; else -> lake0 }
                    solid = if (ice < 0) lakeState == 2 && inp.month in 1..3 else ice >= 10
                    cars = inp.month == 1 && inp.day >= 25 && solid && (ice < 0 || ice >= 27)
                }
                Place.BERGSEE -> {
                    // the snow and the ice of the place where the phone is
                    val m = if (inp.lat < -10) (inp.month + 5) % 12 + 1 else inp.month; val sd = inp.snowDepth; val wx = inp.wx; val falls = wx != null && (wx.snow > 0 || wx.code in 71..77 || wx.code in 85..86)
                    snowAmt = if (sd >= 0) (if (sd >= .02) 1.0 else if (sd >= .005 || falls) .5 else 0.0) else season(m, inp.day).first
                    laden = snowAmt >= 1.0
                    tree = inp.month == 12 || (inp.month == 1 && inp.day <= 6)
                    lakeState = when { inp.iceCm > 4 -> 2; inp.iceCm > 0 -> 1; inp.iceCm == 0.0 -> 0; else -> if (snowAmt >= 1.0) season(m, inp.day).third else 0 }
                    solid = if (inp.iceCm < 0) lakeState == 2 && m in 1..2 else inp.iceCm >= 12
                }
                in Place.PREIKESTOLEN..99 -> {
                    val sd = inp.snowDepth; val wx = inp.wx; val falls = wx != null && (wx.snow > 0 || wx.code in 71..77 || wx.code in 85..86)
                    val spot = Spots.of(inp.place)!!; val cold = spot.cold; val bare = spot.lat.isNaN() || spot.never
                    snowAmt = when { bare -> 0.0; sd >= .02 -> 1.0; sd >= .005 || sd >= 0 && falls -> .5; sd >= 0 -> 0.0; cold -> season(if (Place.south(inp.place)) (inp.month + 5) % 12 + 1 else inp.month, inp.day).first; falls -> 1.0; else -> 0.0 }
                    laden = snowAmt >= 1.0; lakeState = if (inp.place == Place.SCHWARZSEE && snowAmt >= 1.0 && inp.month in 1..2) 2 else 0          // the Schwarzsee freezes in most winters
                    if ((inp.place == Place.LOFOTEN || inp.place == Place.ISLAND) && night && cover < .7 && (inp.month >= 9 || inp.month <= 3)) events += "aurora"
                    if (inp.sim) events += "demo"
                }
                Place.FRIBOURG -> {
                    val sd = inp.snowDepth; val wx = inp.wx
                    snowAmt = if (sd >= 0) (if (sd >= .03) 1.0 else if (sd >= .01) .5 else 0.0) else if (wx != null && (wx.snow > 0 || wx.code in 71..77 || wx.code in 85..86)) 1.0 else 0.0
                    tree = (inp.month == 11 && inp.day >= 25) || inp.month == 12 || (inp.month == 1 && inp.day <= 6)
                }
                Place.NYHAVN -> {
                    val wx = inp.wx
                    val sd = inp.snowDepth
                    snowAmt = if (sd >= 0) (if (sd >= .02) 1.0 else if (sd > 0) .5 else 0.0)
                        else if (wx != null && (wx.snow > 0 || wx.code in 71..77 || wx.code in 85..86)) 1.0 else 0.0
                    tree = (inp.month == 11 && inp.day >= 20) || inp.month == 12 || (inp.month == 1 && inp.day <= 6)
                    lakeState = 0
                }
                else -> {
                    snowAmt = 0.0
                    tree = inp.month == 12 || (inp.month == 1 && inp.day <= 6)
                    lakeState = 0
                }
            }
            val weekend = inp.sim || inp.weekday == 1 || inp.weekday == 7
            val daytime = inp.sim || (h in 9.5..16.5)
            // rockets on the whole of New Year's Eve while it is dark, by day a minute now and then; around midnight the big ones
            val nowAndThen = (h * 60).toInt() % 5 == 0
            val newYear = (md == 1231 && (night || nowAndThen)) || (md == 101 && night && h < 4)
            if ((md == 1231 && h >= 23.8) || (md == 101 && h < 0.75)) events += "finale"
            if (Place.isStMoritz(inp.place)) {
                val ice = inp.iceCm
                val horses = inp.month == 2 && weekend && solid && daytime && (ice < 0 || ice >= 27)
                val marathon = inp.month == 3 && inp.day in 8..14 && (inp.sim || inp.weekday == 1) && solid && (inp.sim || h in 8.0..14.0)
                if (horses) events += "horses"
                if (marathon) events += "marathon"
                if (solid && !cars && !horses && daytime) { events += "skaters"; events += "skiers" }
                if (lakeState == 0 && inp.month in 6..9 && (inp.wx?.code ?: 0) < 95 && (inp.sim || (h in 11.0..18.5 && (inp.wx?.wind ?: 0.0) >= 8))) events += "boats"
                if (newYear || (inp.sim && md == 1231)) events += "fireworks"
                if (inp.month == 12 && inp.day in 6..23 && inp.place == Place.ST_MORITZ) events += "sledge"
            } else {
                if (newYear || (inp.sim && md == 1231)) events += "fireworks"
            }
            if (inp.place == Place.NYHAVN) {
                if (h in 9.5..21.0 || inp.sim) events += "canalboat"
                if (inp.month in 5..9 && (h in 10.0..22.0 || inp.sim)) events += "cafe"
                if ((md in 623..623 && h >= 21) || (inp.sim && md == 623)) events += "bonfire"   // Sankt Hans aften
            }
            if (inp.place == Place.RIVIERA) {
                events += "sea"
                if (inp.month in 4..10 && (h in 9.0..19.0 || inp.sim)) events += "gozzi"
                if (h in 7.0..20.0 || inp.sim) events += "ferry"
                if ((md == 815 && h >= 21.5) || (inp.sim && md == 815)) events += "fireworks"
                if (night) events += "lampara"
            }
            if (inp.place == Place.FRIBOURG && ((md == 1206 && h >= 16) || (inp.sim && md == 1206))) events += "nicholas"
            val national = md == Place.nationalDays[Place.country(inp.place)]
            if (national && (inp.sim || h > 12 && (night || h >= 21.75))) events += "fireworks"       // in the north it does not get dark in June
            // easter eggs, by date
            val ea = easter(inp.year)
            if (md == ea || md == ea + 1 || (inp.sim && md == 328)) events += "easter"
            if (md == 1031 && (night || inp.sim)) events += "halloween"
            if (md == 1224 && (h >= 17 || inp.sim)) events += "santa"
            if (md == 214) events += "hearts"
            if (inp.stormG >= 3) events += "aurora"
            if (inp.place == Place.ST_MORITZ && night && inp.month in 11..12 || inp.place == Place.ST_MORITZ && night && inp.month in 1..3) events += "yeti"
            if ("xmas" in inp.off) { events -= setOf("santa", "sledge", "nicholas"); if (md == 1231 || md == 101) events -= setOf("fireworks", "finale"); tree = false }
            if ("fest" in inp.off) events -= setOf("easter", "halloween", "hearts")
            if ("nat" in inp.off && (national || md == 815)) events -= "fireworks"
            // the day of one's own: fireworks all night, by day for a minute now and then
            if ("fireworks" in inp.own && (night || nowAndThen)) events += "fireworks"
            events += inp.own - "fireworks" - "snow"
            events += "rare"                                // the UFO, dolphins and other rare guests decide by the clock

            skyTop = Px.mix(Px.hx("#01040A"), Px.hx("#12363C"), dayness)
            skyLow = Px.mix(Px.hx("#0D1C26"), Px.hx("#4E8488"), dayness)
            skyLow = Px.mix(skyLow, Px.hx("#8A5A34"), dusk * 0.75)
            skyTop = Px.mix(skyTop, Px.hx("#0E1E2A"), dusk * 0.5)
            if (inp.place == Place.RIVIERA) { skyLow = Px.mix(skyLow, Px.hx("#5E8A86"), .35 * dayness); skyLow = Px.mix(skyLow, Px.hx("#B0663A"), dusk * .35) }
            val grey = Px.mix(Px.hx("#0A0F12"), Px.hx("#56625E"), dayness)
            skyTop = Px.mix(skyTop, grey, cover * 0.55); skyLow = Px.mix(skyLow, grey, cover * 0.55)
            for (r in 0 until rows) { val v = Px.mix(skyTop, skyLow, (r.toDouble() / shore).pow(1.3)); for (c in 0 until cols) col[r * cols + c] = v }

            var fineGrid: Grid? = null
            when (inp.place) {
                Place.NYHAVN -> nyhavn()
                Place.FRIBOURG -> fribourg()
                Place.RIVIERA -> riviera()
                Place.ST_MORITZ_LAKE -> {
                    floodOn = snowAmt > 0 && alt < -1 && h >= 12 && h < 22.5
                    track = doubleArrayOf(cols / 2.0, shore + 34.0, 60.0, 15.0)
                    LakeView(this).paint()
                }
                in Place.PREIKESTOLEN..99 -> fineGrid = Spots.of(inp.place)!!.make(this).paint()
                Place.BERGSEE -> { track = doubleArrayOf(cols / 2.0, shore + 28.0, 22.0, 6.0); fineGrid = Bergsee(this).paint() }
                else -> stMoritz()
            }
            val hillFog = cover > .85 && !ownLight
            if (hillFog || (inp.wx != null && (inp.wx.code == 45 || inp.wx.code == 48))) events += "mist"
            if (!ownLight) water()
            when (inp.place) {
                Place.NYHAVN -> nyhavnWater()
                Place.FRIBOURG -> fribourgWater()
                Place.RIVIERA -> rivieraWater()
                in Place.BERGSEE..99 -> {}
                else -> stMoritzWater()
            }
            return fineGrid?.finish(false, g) ?: finish(hillFog, g)
        }
    }

    private fun Grid.scale0() = max(1.0, L(100) / 100.0)
    /** Water from the shore down: open, with floes, or frozen; the land mirrored; reflections of the lights. */
    private fun Grid.water() {
        val lakeFar = Px.mix(waterFarNight, waterFarDay, dayness); val lakeNear = Px.mix(waterNearNight, waterNearDay, dayness)
        val iceFar = Px.mix(Px.hx("#5E6E7C"), Px.hx("#B6C0C6"), dayness); val iceNear = Px.mix(Px.hx("#7C8C99"), Px.hx("#E4E9EC"), dayness)
        val floes = Y(98)
        val thin = inp.iceCm in 0.01..6.0
        for (r in shore until rows) {
            val t = (r - shore).toDouble() / max(1, rows - shore)
            for (c in 0 until cols) {
                if (lakeState == 2) {
                    var v = Px.mul(Px.mix(iceFar, iceNear, t), .9 + .1 * m(r, c))
                    if (thin) {                                    // young ice: snow blown into long sweeps, grey ice between them
                        val sweep = sin((c * .55 + (r - shore) * 1.7) / 9.0 + 2.2 * sin((r - shore) / 17.0)) + 1.1 * (m(r + 40, c / 3) - .5)
                        if (sweep > .45) v = Px.mix(v, Px.hx("#7E909C"), .34 * smooth(.45, .9, sweep))
                    }       // thin ice: grey, glassy patches
                    put(r, c, v, WATER)
                } else {
                    var v = Px.mix(lakeFar, lakeNear, t)
                    if (lakeState == 1 && r > floes && m(r, c) > .66 - (r - floes) * .005) v = Px.mix(v, SNOW, .22 + .18 * n(r - 1, c))
                    put(r, c, v, WATER)
                }
            }
        }
        // the land and the sky mirrored in still water, bent by low waves that grow towards the viewer
        if (lakeState < 2) { val n0 = L(mirrorRows); val seen = col.copyOf(); val kinds = kind.copyOf()
            for (k in 1..n0) {
                val rw = shore + k - 1; if (rw >= rows) break
                val a = mirrorA * (1 - (k / n0.toDouble()).pow(1.7)); val s = scale0()
                for (c in 0 until cols) { val i = rw * cols + c; if (kind[i] != WATER) continue
                    val wave = (Noise.soft(c / (7.0 * s), rw / (1.8 * s), 131) - .5) * 1.4 + (Noise.soft(c / (2.4 * s), rw / 1.1, 132) - .5)
                    val rs = (shore - k + (wave * (.6 + k * .11 / s) * s).roundToInt()).coerceIn(0, shore - 1); val cc = (c + ((Noise.soft(c / (3.0 * s) + 40, rw / 1.3, 133) - .5) * (1 + k * .08)).roundToInt()).coerceIn(0, cols - 1)
                    val j = rs * cols + cc; val lane = 1 - .55 * smooth(.56, .76, Noise.soft(c / (12.0 * s), rw / (3.0 * s), 134))
                    col[i] = Px.mix(col[i], Px.mul(seen[j], .9), if (kinds[j] == LIGHT) min(.8, a * 1.5) else a * lane)
                }
            } }
        // reflections of the lights, shimmering streaks
        val rr = Random(3)
        for (l in lights) {
            val r0 = l[0].toInt(); val c0 = l[1].toInt(); val st = l[2]
            if (r0 > shore - L(22) && r0 < shore && (rr.nextDouble() < .45 || st > 1.2)) {
                val len = (4 + L(16) * st * rr.nextDouble().pow(2)).toInt()
                for (r in shore until min(rows, shore + len)) if ((r * 5 + c0 * 3) % 3 != 0) {
                    val i = r * cols + c0
                    if (kind[i] == WATER) col[i] = Px.mix(col[i], WARM, (if (lakeState == 2) .2 else .45) * st * (1 - (r - shore) / L(30).toDouble()) * glow)
                }
            }
        }
    }

    /** Glow around lights, the hour's light, the moon on the water. */
    private fun Grid.bakeLight() {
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
        if (floodOn) {
            for (i in col.indices) if (onRun[i]) col[i] = Px.mix(col[i], FLOOD, .55)
            for (f in flood) for (dr in -3..3) for (dc in -3..3) {
                val y = f[0] + dr; val x = f[1] + dc
                if (y in 0 until rows && x in 0 until cols && kind[y * cols + x] != LIGHT) {
                    val i = y * cols + x; col[i] = Px.mix(col[i], FLOOD, .35 * max(0.0, 1 - hypot(dr.toDouble(), dc.toDouble()) / 4))
                }
            }
        }
        val dim = 0.55 + 0.37 * dayness - 0.1 * cover * dayness
        for (i in col.indices) if (kind[i] == LAND || kind[i] == WATER) col[i] = Px.mul(col[i], dim)
        if (floodOn) for (i in col.indices) if (onRun[i]) col[i] = Px.mix(col[i], FLOOD, .45)
        if (night && inp.moon.alt > 0 && lakeState < 2) {
            val mc = ((inp.moon.az - 100) / 160 * view + (cols - view) / 2).roundToInt()
            for (r in shore + 1 until min(rows, shore + 40)) for (dc in -1..1) {
                val c = mc + dc + ((r * 7) % 3 - 1); if (c !in 0 until cols || (r + c) % 2 == 0) continue
                val i = r * cols + c; if (kind[i] != WATER) continue
                col[i] = Px.mix(col[i], IVORY, .35 * (1 - (r - shore) / 40.0) * (if (dc == 0) 1.0 else .5))
            }
        }
    }

    /** Glow around lights, the hour's light, the moon on the water, then the sky with clouds, stars, sun and moon. */
    private fun Grid.finish(hillFog: Boolean, d: Grid): SceneResult {
        val s = scale; val airless = d.airless; val events = d.events          // d: the grid things move on
        if (!ownLight) bakeLight()

        val real = inp.place == Place.ST_MORITZ_LAKE        // a view as in nature: the sky over a real horizon
        val vc = IntArray(rows * cols); val vsz = ByteArray(rows * cols)
        val wx = inp.wx
        val rainy = wx != null && (wx.precip > 0.1 || wx.code >= 51)
        val cloudCol = Px.mix(Px.mix(Px.hx("#1E2A24"), if (rainy) Px.hx("#7C8780") else Px.hx("#E4E8E2"), dayness), Px.hx("#8A6A54"), dusk * .5)
        val field = DoubleArray(rows * cols)
        val cr = Random(inp.cloudSeed); val puffs = if (cloudA != null) 0 else (1 + cover * 22).toInt()
        val span = cols + 30
        val cloudBottom = Y(56)
        repeat(puffs) {
            val px0 = cr.nextDouble() * span; val py = 4 + cr.nextDouble() * (cloudBottom - 4); val w = L(5) + cr.nextDouble() * L(9); val hh = L(1.5) + cr.nextDouble() * L(2.5)
            repeat(5) {
                val ox = ((px0 + (cr.nextDouble() - .5) * w * 1.4 + inp.cloudShift) % span + span) % span - 15
                val oy = py + (cr.nextDouble() - .5) * hh
                val r0 = max(0, (oy - hh).toInt()); val r1 = min(rows - 1, (oy + hh).toInt() + 1)
                val c0 = max(0, (ox - w).toInt()); val c1 = min(cols - 1, (ox + w).toInt() + 1)
                for (r in r0..r1) for (c in c0..c1) {
                    val v = 1 - ((c - ox) / w).pow(2) - ((r - oy) / hh).pow(2)
                    val i = r * cols + c; if (v > field[i]) field[i] = v
                }
            }
        }
        val fog = !airless && wx != null && (wx.code == 45 || wx.code == 48 || wx.vis < 1000)
        val fogCol = Px.mix(Px.hx("#2A3238"), Px.hx("#8A9692"), dayness)
        val fogMid = if (real) shore - 62 else Y(48); val fogHalf = if (real) 82.0 else L(18).toDouble()
        val sr = Random(2); val sd = s.toDouble()
        val starP = if (dayness < 0.3 && cover < 0.85) (if (real) .006 * smooth(-7.0, -13.0, alt) else .018 / (if (s > 1) 2.6 else 1.0)) * (1 - dayness / 0.3) else 0.0
        val horizonRow = Y(58); val topRow = 6 * s
        // the realistic view looks to the north north west over 46 degrees, as in nature: the sun and the moon are behind you
        fun skyPos(az: Double, a: Double) = if (real) doubleArrayOf((az - 336) / 46 * view + cols / 2.0, shore - a / 46 * view) else doubleArrayOf((az - 100) / 160 * view + (cols - view) / 2, horizonRow - a / (if (Place.isPoster(inp.place)) 68 else 55) * (horizonRow - topRow))
        val sp = skyPos(inp.sun.az, alt); val mp = skyPos(inp.moon.az, inp.moon.alt)
        val r0d = if (real) 3.0 else if (Place.isPoster(inp.place)) 3.4 * s else 3.9; val sunC = if (Place.isPoster(inp.place)) Px.mix(Px.hx("#FFF6D8"), Px.hx("#FF7A3C"), smooth(14.0, 0.0, alt)) else SUN
        val veil = .92 * smooth(.75, 1.0, cover)          // an overcast sky hides the sun and the moon
        val rainbow = !airless && wx != null && alt in 4.0..40.0 && cover < .8 && (wx.precip > 0.1 || wx.code in 51..67 || wx.code in 80..82) && wx.temp > 1
        if (rainbow) events += "rainbow"
        val far = view / 46.0                                 // dots per degree in the realistic view
        val rbX = if (real) skyPos((inp.sun.az + 180) % 360, 0.0)[0] else cols - sp[0]; val rbY = if (real) shore + alt * far else horizonRow + 6.0 * s; val rbR = if (real) 40 * far else 30.0 * min(1.0, fine / s) * s
        val clouds = cloudA
        for (r in 0 until rows) for (c in 0 until cols) {
            val i = r * cols + c
            var v = col[i]; var sz = SIZE_NORMAL
            if (kind[i] == LIGHT) sz = SIZE_BIG
            if (kind[i] == SKY) {
                val twinkle = sr.nextDouble(); val tw2 = sr.nextDouble()
                v = Px.mul(v, 1 - .22 * (1 - r.toDouble() / shore).coerceIn(0.0, 1.0).pow(2))
                if (twinkle < starP * (1 - (clouds?.get(i) ?: 0.0))) { v = Px.mix(v, IVORY, .3 + tw2 * .6); sz = SIZE_SMALL }
                if (alt > -2) {
                    val ds = hypot(c - sp[0], r - sp[1])
                    if (ds < r0d) { v = Px.mix(sunC, v, veil); if (veil < .5) sz = SIZE_BIG } else if (s > 1 && ds < 34.0) v = Px.mix(v, Px.mix(Px.hx("#FFF4D4"), Px.hx("#FFB468"), smooth(14.0, 0.0, alt)), (1 - ds / 34.0).pow(2.2) * .95 * (1 - veil)) else if (s == 1 && ds < 9.0 * s) v = Px.mix(v, BRASS, (9.0 - ds / sd) / 9.0 * .5 * (1 - cover * .7))
                }
                if (inp.moon.alt > -2 && !airless) {
                    val dm = hypot(c - mp[0], r - mp[1])
                    if (dm < r0d) {
                        var u = (c - mp[0]) / r0d; val w = (r - mp[1]) / r0d
                        if (!inp.moon.waxing) u = -u
                        v = if (u >= (1 - 2 * inp.moon.fraction) * sqrt(max(0.0, 1 - w * w))) IVORY else if (Place.isPoster(inp.place)) Px.mix(MOON_DARK, col[i], smooth(.1, .6, dayness)) else MOON_DARK; v = Px.mix(v, col[i], veil); if (veil < .5) sz = SIZE_BIG
                    } else if (dm < 8.0 * s && dayness < .5) v = Px.mix(v, IVORY, (8.0 - dm / sd) / 8.0 * .15)
                }
                val f = field[i]
                if (f > .3) { v = Px.mix(v, cloudCol, .4 + .5 * min(1.0, f)); if (sz == SIZE_SMALL) sz = SIZE_NORMAL }
                if (rainbow) {
                    val band = floor((hypot(c - rbX, r - rbY) - rbR) / sd).toInt()
                    if (band in 0 until RAINBOW.size) v = Px.mix(v, RAINBOW[band], .45)
                }
            }
            if (fog && kind[i] != LIGHT && abs(r - fogMid) < fogHalf) v = Px.mix(v, fogCol, .85 * max(0.0, 1 - abs(r - fogMid) / fogHalf))
            else if (hillFog && kind[i] != LIGHT && abs(r - Y(58)) < L(7)) v = Px.mix(v, fogCol, .6 * max(0.0, 1 - abs(r - Y(58)) / L(7).toDouble()))
            vc[i] = v; vsz[i] = sz
        }

        if (airless) { val own = events.filter { it in inp.own }; events.clear(); events += "inside"; events += own }
        val precip = when {
            wx == null || airless -> 0
            wx.snow > 0.0 || (wx.code in 71..77 || wx.code == 85 || wx.code == 86) -> 1
            wx.precip > 0.05 || wx.code in 51..67 || wx.code in 80..82 || wx.code >= 95 -> if (wx.temp <= 0.5) 1 else 2
            else -> 0
        }
        val amount = if (wx == null) 0.0 else max(wx.precip, wx.snow * 0.7).coerceAtLeast(if (precip > 0) 0.3 else 0.0)
        val windX = if (wx == null) 0.0 else -sin(Math.toRadians(wx.windDir)) * wx.wind
        val iceMid = Px.mix(Px.mix(Px.hx("#5E6E7C"), Px.hx("#B6C0C6"), dayness), Px.mix(Px.hx("#7C8C99"), Px.hx("#E4E9EC"), dayness), .5)
        val waterMid = vc[min(rows - 1, shore + 20 * s) * cols + cols / 2]
        fun low(p: DoubleArray) = doubleArrayOf(p[0] / sd, p[1] / sd)
        return SceneResult(cols, rows, vc, vsz, SceneDyn(night, dayness, d.treeLights, d.antenna.filter { it[0] in 0 until d.rows }, d.cars, d.track, precip, amount, windX,
            wx != null && wx.code >= 95 && !airless, iceMid, d.shore, cover, d.darkWindows,
            d.chimneys, d.gondola, events, if (d.dry) 1 else d.lakeState, wx?.temp ?: 0.0, inp.place, d.road, d.beacon, d.flicker, d.laneTop, d.laneBottom,
            if (inp.moon.alt > 0 && cover < .8 && !real && !airless) low(mp) else null, if (alt > 1 && cover < .7 && !real && !airless) low(sp) else null, waterMid,
            d.cols, d.tint, d.streaks, d.run, d.rail, d.fall, inp.launchAt, d.spots, d.movers, d.effects, d.land, d.flag, d.lift, d.liftTimes, inp.hour, d.lane, inp.text, s > 1))
    }
}
