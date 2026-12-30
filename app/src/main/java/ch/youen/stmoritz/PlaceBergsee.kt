package ch.youen.stmoritz

import java.util.Random
import kotlin.math.*

/**
 * An invented mountain lake in coarse dots, with the bands and warm colours of a poster of the seventies: a sharp peak
 * with its snow cap, a hamlet with a chapel on the shore, a stone viaduct in front of a waterfall, a tower on an island.
 * Snow lies in the valley when it lies where the phone is; the peaks keep theirs by the season.
 *
 * It is painted in two steps like the view of St. Moritz: first what things are made of, then the light of the hour.
 */
class Bergsee(private val g: Grid) {
    private val inp = g.inp; private val cols = g.cols; private val rows = g.rows; private val shore = g.shore
    private val haze = FloatArray(rows * cols); private val tilt = FloatArray(rows * cols)      // air in front; the side a dot faces: -1 left, 1 right
    private val er = FloatArray(rows * cols); private val eg = FloatArray(rows * cols); private val eb = FloatArray(rows * cols)
    private val hill = BooleanArray(rows * cols)
    private val winter = g.snowAmt > 0; private val white = g.snowAmt >= 1.0
    /** South of the equator the year is turned round. */
    private val month = if (inp.lat < -10) (inp.month + 5) % 12 + 1 else inp.month
    private val alt = g.alt
    private val code = inp.wx?.code ?: 0
    private val cover = if (code >= 51 && code !in 80..86) max(g.cover, .97) else g.cover
    private val storm = code >= 95
    private val vis = inp.wx?.vis ?: 30000.0
    private val lampsOn = 1 - Scene.smooth(-4.0, 1.5, alt)
    private fun hs(x: Int, y: Int, k: Int) = Noise.hash(x, y, k)
    private fun hx(s: String) = Px.hx(s)

    private fun key(a: Double, vararg keys: Pair<Double, String>): Int {
        if (a >= keys[0].first) return hx(keys[0].second)
        for (i in 1 until keys.size) if (a >= keys[i].first) return Px.mix(hx(keys[i].second), hx(keys[i - 1].second), (a - keys[i].first) / (keys[i - 1].first - keys[i].first))
        return hx(keys.last().second)
    }

    // ---------- the light of the hour ----------
    private val grey = Scene.smooth(.45, .98, cover)
    private val top = Px.mix(key(alt, 18.0 to "#2F8290", 6.0 to "#3A8490", 1.0 to "#4C6E88", -3.0 to "#3E4F7C", -7.0 to "#232F58", -12.0 to "#0D1630", -18.0 to "#070C1C"),
        key(alt, 12.0 to "#8FA09C", 0.0 to "#5E6C78", -6.0 to "#2E3850", -12.0 to "#141A28"), grey * .9)
    private val low = Px.mix(key(alt, 18.0 to "#D6E6C6", 8.0 to "#EFE2B4", 2.0 to "#F8BC72", -1.0 to "#F08E54", -4.0 to "#C2607A", -7.0 to "#5C5488", -12.0 to "#1E2E50", -18.0 to "#13203A"),
        key(alt, 12.0 to "#CBD2C6", 0.0 to "#A08E88", -6.0 to "#46506A", -12.0 to "#1E2636"), grey * .85)
    private val mid = Px.mix(key(alt, 18.0 to "#86BFB0", 8.0 to "#A9BE9E", 4.0 to "#D6B48A", 1.0 to "#E29A78", -1.5 to "#CE7478", -4.0 to "#8E5688", -7.0 to "#40457C", -12.0 to "#152244", -18.0 to "#0D162C"),
        key(alt, 12.0 to "#AEBAB2", 0.0 to "#7E7C80", -6.0 to "#3A445E", -12.0 to "#192030"), grey * .85)
    private fun rgbOf(v: Int, f: Double) = doubleArrayOf(Px.r(v) / 255.0 * f, Px.g(v) / 255.0 * f, Px.b(v) / 255.0 * f)
    private val amb: DoubleArray = run {
        val a = rgbOf(key(alt, 12.0 to "#94A4B6", 2.0 to "#94929C", -2.0 to "#7C7494", -6.0 to "#565A84", -12.0 to "#343F60", -18.0 to "#2A3450"), 1.0)
        val b = rgbOf(key(alt, 12.0 to "#D4D8D2", 2.0 to "#A2A2A8", -4.0 to "#626C88", -8.0 to "#465170", -12.0 to "#323C54", -18.0 to "#2C3548"), 1.0)
        val moon = if (inp.moon.alt > 0) .20 * inp.moon.fraction * sin(Math.toRadians(inp.moon.alt)).pow(.6) * (1 - .8 * grey) * g.glow else 0.0
        val dim = if (storm) .62 else 1.0
        DoubleArray(3) { dim * (a[it] * (1 - grey) + b[it] * grey) + moon * doubleArrayOf(.8, .95, 1.1)[it] }
    }
    private val sunCol = rgbOf(key(alt, 20.0 to "#FFF2D2", 8.0 to "#FFE0AC", 3.0 to "#FFB878", 0.0 to "#FF8A62", -3.0 to "#E8707A"), .56 * (1 - Scene.smooth(.4, .95, cover)))
    /** Height of a row: 0 at the lake, 1 at the highest peak. Late and early only the peaks are lit. */
    private fun e(r: Int) = ((shore - r) / 47.0).coerceIn(0.0, 1.0)
    private fun sunlit(e: Double) = Scene.smooth(0.0, 1.0, (alt + 9 * e - 5) / 3.0)
    /** Where the sun stands: -1 left in the morning, 1 right in the evening. */
    private val side = ((inp.sun.az - 180) / 70).coerceIn(-1.0, 1.0) * .85 - .2

    private class Lamp(val r: Double, val c: Double, val s: Double, val v: Int, val radius: Double)
    private val lamps = ArrayList<Lamp>()
    private val shine = ArrayList<DoubleArray>()
    private val warm = hx("#FFBE68"); private val amber = hx("#FF9E40"); private val pale = hx("#FFE6B0")

    // ---------- what a dot is made of ----------
    private var hz = 0f
    private val snowC = hx("#E8ECEC")
    private fun put(r: Int, c: Int, v: Int, t: Double = 0.0, k: Byte = LAND) {
        if (r !in 0 until rows || c !in 0 until cols) return
        g.put(r, c, v, k); val i = r * cols + c; haze[i] = hz; tilt[i] = t.toFloat()
    }
    private fun lamp(r: Int, c: Int, v: Int, s: Double, radius: Double) {
        if (lampsOn <= .05) return
        put(r, c, Px.mix(hx("#6A665E"), v, lampsOn), 0.0, LIGHT)
        lamps += Lamp(r.toDouble(), c.toDouble(), s * lampsOn, v, radius); shine += doubleArrayOf(r.toDouble(), c.toDouble(), s * lampsOn, v.toDouble())
    }
    private var pid = 3000
    private fun window(r: Int, c: Int) {
        val id = pid++
        if (g.windowLit(id)) { val v = when (id % 4) { 0 -> amber; 1 -> pale; else -> warm }; put(r, c, v, 0.0, LIGHT); lamps += Lamp(r.toDouble(), c.toDouble(), .42 * lampsOn, v, 3.2); shine += doubleArrayOf(r.toDouble(), c.toDouble(), .6 * lampsOn, v.toDouble()) }
        else { put(r, c, hx("#38403E")); if (g.night) g.darkWindows += intArrayOf(r, c) }
    }
    /** A picture made of letters, standing on row base. Upper left dots of snow where the art says 'n'. */
    private fun art(base: Int, c0: Int, lines: Array<String>, pal: Map<Char, Int>, under: Int = 0) {
        for ((i, line) in lines.withIndex()) for ((j, ch) in line.withIndex()) {
            val r = base - lines.size + 1 + i; val c = c0 + j
            when (ch) { '.' -> {}; 'o' -> window(r, c); 'n' -> { val eave = i + 1 < lines.size && lines[i + 1].getOrElse(j) { '.' } != 'n'; put(r, c, if (winter) Px.mul(snowC, if (eave) .78 else 1.0) else Px.mul(pal['n'] ?: under, if (eave) .84 else 1.0), -.3) }; else -> put(r, c, pal[ch] ?: continue, if (j >= line.length - 1) .8 else 0.0) }
        }
    }

    fun paint() {
        sky()
        ranges()
        hills()
        viaduct()
        hamlet()
        island()
        light()
        water()
        g.ownLight = true
    }

    // ---------- sky: bands like on a poster, clouds of three tones ----------
    private val cloudA = DoubleArray(rows * cols)
    private fun sky() {
        val lit = key(alt, 12.0 to "#FBF6E6", 4.0 to "#FFE8C0", 0.0 to "#FFBE8C", -4.0 to "#C88A9A", -8.0 to "#4E5880", -12.0 to "#26324E", -18.0 to "#1C263C")
        val shade = key(alt, 12.0 to "#C6D2C6", 4.0 to "#D2BCA4", 0.0 to "#B07A86", -4.0 to "#6E6088", -8.0 to "#343E62", -12.0 to "#1A243C", -18.0 to "#141C30")
        val dull = if (storm) .55 else 1 - .16 * grey
        val th = .74 - .56 * cover - .34 * Scene.smooth(.84, 1.0, cover)
        val shift = inp.cloudShift * .66
        fun dens(r: Double, c: Int) = Noise.clouds((c + shift) / 15, (200 - (shore - r)) / 5.5, 71)
        for (r in 0 until shore) {
            val band = floor((r / 64.0).coerceIn(0.0, .999).pow(1.1) * 9) / 8
            val v = if (band < .5) Px.mix(top, mid, band * 2) else Px.mix(mid, low, band * 2 - 1)
            for (c in 0 until cols) {
                val i = r * cols + c; var w = v
                if (cover >= .04) {
                    val n = dens(r.toDouble(), c)
                    if (n > th) {
                        val rim = dens(r - 1.6, c) < th + .015                       // the upper edge of a cloud is bright
                        val deep = n > th + .13 && dens(r + 1.5, c) < n
                        w = Px.mul(if (rim) lit else if (deep) shade else Px.mix(lit, shade, .45), dull); cloudA[i] = 1.0
                    } else if (n > th - .025) { w = Px.mix(v, shade, .4); cloudA[i] = .5 }
                }
                g.col[i] = w
            }
        }
        g.cloudA = cloudA
    }

    // ---------- mountains ----------
    private val far = Outline(0, 57, 5, 53, 9, 58, 30, 58, 34, 54, 39, 50, 43, 54, 47, 51, 62, 54, 66, 50, 70, 52)
    private val main = Outline(-1, 66, 4, 61, 8, 56, 12, 54, 15, 49, 18, 45, 20, 43, 24, 35, 26, 38, 28, 41, 31, 43, 34, 49, 39, 54, 44, 61, 49, 66, 54, 72)
    private val right = Outline(36, 72, 42, 64, 46, 58, 49, 54, 52, 52, 56, 46, 58, 49, 61, 50, 64, 56, 70, 60)
    /** Down to which height the peaks are white, by the month; 0 is the valley, 1 the summit. */
    private val snowLine = if (white) -.2 else max(doubleArrayOf(.42, .42, .46, .54, .64, .76, .86, .88, .82, .72, .56, .46)[month - 1] - (if (winter) .2 else 0.0), if (abs(inp.lat) < 24) .84 else 0.0)

    private fun peak(line: Outline, apexC: Double, apexR: Double, lean: Double, air: Float, k: Int, stop: Int) {
        val rockL = hx("#8C8A80"); val rockD = hx("#6A6A66")
        val alp = if (month in 9..11) hx("#A08A4C") else if (month in 5..8) hx("#7E9A54") else hx("#8E8C62")
        hz = air
        for (c in 0 until cols) {
            val t0 = line.at(c); val top = (t0 + 1.1 * (hs(c, k, 5) - .5)).roundToInt()
            for (r in top until stop) {
                val d = r - apexR; val ridge = apexC + d * lean + 1.9 * sin(d * .55 + k)
                var t = if (c < ridge) -1.0 else 1.0
                // ribs run down from the ridge, each with a lit and a shaded side
                val rib = Noise.soft((c - (if (t < 0) -1 else 1) * d * .55) / 2.7, d / 8.0, k + 7)
                if (rib > .56) t *= -.35 else if (rib < .30) t *= 1.25
                val h = e(r); val rough = Noise.soft(c / 2.4, r / 1.9, k + 9)
                val snow = h + .20 * (rough - .5) + (if (rib < .4) .05 else -.03) > snowLine
                val bare = if (white) rough > .74 && h > .28 else rough > .80
                val stone = Px.mul(if (rib > .5) rockD else rockL, .92 + .16 * hs(r, c, k + 11))
                val green = h + .16 * (rough - .5) < .44
                val v = if (snow && !bare) snowC else if (green) Px.mul(if (winter && hs(r, c, 8) < .5) snowC else alp, .9 + .14 * rough) else stone
                put(r, c, v, t)
            }
        }
    }

    private fun ranges() {
        val air = 1 - Scene.smooth(1500.0, 24000.0, vis)
        // the far range stands pale in the air
        hz = (.58 + .3 * air).toFloat()
        for (c in 0 until cols) { val t = (far.at(c) + 1.2 * (hs(c, 1, 3) - .5)).roundToInt(); for (r in t until shore) put(r, c, if (e(r) + .1 * hs(r, c, 4) > snowLine - .08) snowC else hx("#7C8E90"), if (far.at(c - 1) > far.at(c + 1)) -1.0 else 1.0) }
        peak(right, 56.0, 46.0, -.12, (.26 + .36 * air).toFloat(), 40, shore)
        peak(main, 24.0, 35.0, .20, (.12 + .28 * air).toFloat(), 20, shore)
        // the hut on the shoulder of the mountain keeps a light on at night
        hz = .06f
        val ridge = if (winter || snowLine < .55) snowC else hx("#B0583A"); put(51, 12, ridge); for (c in 11..13) put(52, c, ridge, 0.0); for (c in 11..13) put(53, c, hx("#6E4E38"), 0.0)
        if (g.h !in 1.0..4.5) { lamp(53, 12, pale, .8, 4.5); if (shine.isNotEmpty()) shine.removeAt(shine.size - 1) } else put(53, 12, hx("#38403E"))
    }

    // ---------- wooded hills, the gorge with the waterfall ----------
    private val hillL = Outline(0, 63, 5, 62, 12, 66, 20, 67, 27, 65, 32, 62, 36, 63, 38, 69, 41, 75, 44, 80)
    private val hillR = Outline(49, 80, 53, 76, 56, 71, 58, 63, 61, 61, 66, 62, 70, 59)
    private val cliff = Outline(34, 66, 38, 62, 42, 60, 45, 59, 49, 59, 53, 61, 58, 66)

    private fun fir(base: Int, c: Int, h: Int, larch: Boolean, q: Double) {
        val v = Px.mul(when {
            larch && month == 10 -> if (q > .5) hx("#E0A238") else hx("#C98A2C")
            larch && (winter || month in 11..12 || month in 1..3) -> if (q > .5) hx("#7A6452") else hx("#665446")
            larch && month == 9 -> hx("#8E9A48")
            larch -> if (q > .5) hx("#7E9C4C") else hx("#6C8C46")
            winter -> if (q > .5) hx("#46524F") else hx("#3A4644")
            else -> if (q > .5) hx("#3F6A48") else hx("#325A3E")
        }, .9 + .22 * q)
        for (i in 0 until h) {
            val r = base - h + 1 + i; val half = if (i == 0) 0 else if (i < h - 2) i % 2 else 1
            for (dc in -half..half) put(r, c + dc, if (white && (i == 0 && q > .3 || dc < 0 && i == h - 2 && q > .35)) Px.mul(snowC, .90) else v, if (dc == 0) -.2 else dc.toDouble())
        }
    }

    private fun hills() {
        val lawn = if (month in 10..11) hx("#A49A58") else if (month in 4..9) hx("#86A858") else hx("#94945E")
        val floor = if (month in 10..11) hx("#7A6A40") else hx("#4C6A42")
        // the gorge: bare rock, the water falls through it
        hz = .10f
        for (c in 34..58) for (r in cliff.at(c).roundToInt() until shore) { val q = Noise.soft(c / 1.7, r / 3.4, 61); put(r, c, if (white && q > .62) snowC else Px.mul(hx("#6E6A62"), (.70 + .40 * q) * (if (r > 70) .80 else 1.0)), if (c < 46) .8 else -.8) }
        val icy = (inp.wx?.temp ?: 5.0) < -6
        for (r in 59..80) for (c in 45..46) put(r, c, if (icy) hx("#D4E6EC") else if (hs(r, c, 62) > .4) hx("#E6F2F0") else hx("#B4D2D4"), 0.0)
        g.fall = if (icy) null else intArrayOf(45, 59, 80)
        for (r in 80 until shore) for (c in 44 - (r - 80)..48 + (r - 80)) put(r, c, hx("#9CC4C4"))
        hz = .05f
        for (c in 0 until cols) for (o in listOf(hillL, hillR)) {
            if (o === hillL && c > 44 || o === hillR && c < 49) continue
            for (r in o.at(c).roundToInt() until shore) {
                val open = if (o === hillL) r > 72 && c < 38 else r > 78
                put(r, c, if (winter && (white || hs(r, c, 6) < .5)) Px.mul(snowC, if (open) .90 else .70) else Px.mul(if (open) lawn else floor, .92 + .16 * hs(r, c, 7)), if (o === hillL) .2 else -.2); hill[r * cols + c] = true
            }
        }
        // flowers in the meadow in early summer, cows until the autumn
        if (!winter && month in 5..7) for (c in 1..36) for (r in 74..80) if (hs(r, c, 21) > .90) put(r, c, listOf(hx("#F2C84A"), hx("#E8693C"), hx("#F4EEDC"))[(hs(c, r, 22) * 3).toInt().coerceAtMost(2)])
        // the wood, from the back to the front
        for (b in 64..82) for (j in 0..cols / 2) {
            val c = j * 2 + b % 2; val o = if (c < 46) hillL else hillR; val t = o.at(c)
            if (b < t + 1 || b % 2 == 1 && hs(b, j, 24) < .3) continue
            val open = if (c < 46) b > 73 && c < 38 else b > 80
            if (open || (c in 38..57 && b > 70) && hs(b, j, 25) < .62 || c in 42..50) continue
            if (c in 34..38 && b in 65..73 || c in 58..60 && b in 65..73) continue            // the tunnels stay free
            if (hs(b, j, 26) > (if (white) .9 else .80)) continue
            fir(b, c, 3 + (hs(b, j, 27) * 2.6).toInt(), Noise.soft(c / 6.0, b / 5.0, 28) > .56, hs(b, j, 29))
        }
        if (!winter && month in 6..9) for ((r, c) in listOf(74 to 17, 75 to 36, 74 to 34)) { put(r, c, hx("#F2EADA")); put(r, c + 1, hx("#8A5A3A")) }
    }

    /** The railway crosses the gorge on a viaduct between two tunnels. */
    private fun viaduct() {
        hz = .03f
        val stone = hx("#DCCBA6"); val deck = 69
        for (c in 38..58) {
            put(deck, c, if (winter) Px.mul(snowC, .92) else hx("#EADBB8")); put(deck + 1, c, Px.mul(stone, if (c % 2 == 0) .96 else .86), 0.0)
            val m = Math.floorMod(c - 39, 4)
            if (m != 2) put(deck + 2, c, Px.mul(stone, if (m == 0) .95 else .80), if (m == 1) 1.0 else -.3)
            if (m == 0) for (r in deck + 3 until shore) { if (hill[r * cols + c]) break; put(r, c, Px.mul(stone, .94 - .012 * (r - deck)), .1) }
        }
        for ((c0, dir) in listOf(37 to -1, 59 to 1)) {
            for (r in 65..70) for (k in 0..2) put(r, c0 + dir * k, Px.mul(hx("#B8A888"), if (k == 2) .8 else .95))
            for (r in 66..68) for (k in 0..1) put(r, c0 + dir * k, hx("#1C1E1E"))
            if (winter) for (k in 0..2) put(64, c0 + dir * k, snowC)
        }
        g.rail = intArrayOf(deck - 1, 38, 58)
    }

    // ---------- the hamlet ----------
    private fun hamlet() {
        hz = 0f
        val roof = hx("#8A4A34"); val slate = hx("#5E6A6C"); val wood = hx("#A06A3E"); val dark = hx("#7C4E30"); val lime = hx("#E6DAC0"); val base = hx("#CFC2A8")
        val house = arrayOf("..nnnn..", ".nnnnnn.", "nnnnnnnn", ".tototo.", ".tttttt.", ".sosdso.")
        val small = arrayOf("..nn..", ".nnnn.", "nnnnnn", ".toto.", ".sdss.")
        art(78, 27, small, mapOf('n' to slate, 't' to dark, 's' to base, 'd' to hx("#4A3222")))
        art(79, 2, small, mapOf('n' to roof, 't' to wood, 's' to base, 'd' to hx("#4A3222")))
        // the chapel: a white tower with a pointed roof
        art(80, 9, arrayOf(".f......", ".R......", ".R......", "RRR.....", "WbW.....", "WWW.nnn.", "WoWnnnnn", "WWWWoWoW", "WWWWWWWW", "WdWWoWoW", "WWWWWWWW"),
            mapOf('f' to hx("#D9A441"), 'R' to (if (white) Px.mix(hx("#B4502E"), snowC, .35) else hx("#B4502E")), 'W' to lime, 'b' to hx("#5A4636"), 'n' to slate, 'd' to hx("#5A3A26")))
        art(81, 20, house, mapOf('n' to roof, 't' to wood, 's' to base, 'd' to hx("#4A3222")))
        g.chimneys += intArrayOf(74, 24); g.chimneys += intArrayOf(73, 5); g.chimneys += intArrayOf(73, 31)
        for ((r, c) in listOf(75 to 24, 74 to 5, 74 to 31)) put(r, c, hx("#8E8272"))
        fir(80, 18, 5, false, .8); fir(81, 33, 4, false, .4); fir(81, 1, 5, false, .3)
        // a lit tree on the square in December
        if (g.tree) {
            val rr = Random(5)
            for (i in 0 until 6) { val half = intArrayOf(0, 1, 1, 2, 2, 0)[i]; for (dc in -half..half) {
                val lit = i in 1..4 && lampsOn > .3 && rr.nextDouble() < .45; val v = listOf(WARM, IVORY, RED, WARM)[rr.nextInt(4)]; val r = 76 + i; val c = 36 + dc
                if (lit) { put(r, c, v, 0.0, LIGHT); lamps += Lamp(r.toDouble(), c.toDouble(), .22, v, 2.6); g.treeLights += intArrayOf(r, c, v) } else put(r, c, if (i == 5) hx("#5A4030") else hx("#2F6A40"), dc * .5) } }
            if (lampsOn > .3) lamp(75, 36, BRASS, .5, 3.0) else put(75, 36, BRASS)
        }
        // the shore, lamps on the path, the jetty with its lantern
        for (c in 0 until cols) {
            if (g.kind[(shore - 1) * cols + c] == LIGHT) continue
            if (c !in 43..49 && hs(c, 3, 31) > .3) put(shore - 1, c, if (hs(c, 1, 31) > .6) hx("#7E7666") else if (winter) Px.mul(snowC, .86) else hx("#A0936F"))
        }
        for (c in listOf(8, 19, 29)) { put(shore - 2, c, hx("#4A443C")); lamp(shore - 3, c, warm, .9, 4.5) }
        for (c in 24..32) put(shore + 1, c, if (winter) Px.mul(snowC, .96) else Px.mul(hx("#A07A50"), if (c % 2 == 0) 1.0 else .88)); for (c in listOf(25, 28, 31)) put(shore + 2, c, hx("#5E4630"))
        put(shore, 32, hx("#5E4630")); lamp(shore - 1, 32, amber, 1.1, 5.5)
        g.road = shore - 1
    }

    // ---------- the island with the old tower ----------
    private val islandRow = shore + 13
    private fun island() {
        hz = 0f
        val lawn = if (month in 10..11) hx("#A0904E") else if (month in 4..9) hx("#7E9E52") else hx("#8C8C5A")
        for ((k, w) in listOf(0 to 9, 1 to 7, 2 to 4)) for (c in 51 - w..51 + w) put(islandRow - k, c, if (k == 0) (if (hs(c, 2, 41) > .45) hx("#8A8272") else hx("#6E685C")) else if (winter && (white || hs(c, k, 42) < .5)) snowC else lawn, if (c > 55) .7 else 0.0)
        val stone = hx("#B0A48E")
        art(islandRow - 2, 49, arrayOf("s.s.s....", "sssss....", ".sss.....", ".sos.....", ".sss.....", ".sss.nnn.", ".sosnnnnn", ".ssssosos", ".sssssdss"), mapOf('s' to stone, 'n' to hx("#8A4A34"), 'd' to hx("#4A3222")))
        if (white) for (c in listOf(49, 51, 53)) put(islandRow - 10, c, snowC)
        fir(islandRow - 1, 44, 6, false, .5); fir(islandRow, 46, 4, false, .9); fir(islandRow - 1, 59, 5, true, .6)
        if (g.night) { g.flicker += intArrayOf(islandRow - 1, 48, hx("#FF9A3C")); lamps += Lamp(islandRow - 1.0, 48.0, 1.0, amber, 4.0); shine += doubleArrayOf(shore - 4.0, 48.0, .9, amber.toDouble()) }
        g.flag = intArrayOf(islandRow - 13, 51)
        put(islandRow - 11, 51, hx("#5A5048")); put(islandRow - 12, 51, hx("#5A5048")); put(islandRow - 13, 51, hx("#5A5048"))
    }

    // ---------- light on things, then the air between ----------
    private fun light() {
        for (r in 0 until rows) {
            val s = sunlit(e(r)); val lower = 1 - .25 * s * (sunCol[0] / .56)
            for (c in 0 until cols) {
                val i = r * cols + c; val f = s * (.86 + .36 * tilt[i] * side).coerceIn(.3, 1.25); val a = lower * (1 - .13 * tilt[i])
                er[i] = (amb[0] * a + sunCol[0] * f).toFloat(); eg[i] = (amb[1] * a + sunCol[1] * f).toFloat(); eb[i] = (amb[2] * a + sunCol[2] * f).toFloat()
            }
        }
        for (l in lamps) {
            val m = max(Px.r(l.v), 1).toDouble(); val n = ceil(l.radius).toInt()
            for (r in max(0, l.r.toInt() - n)..min(rows - 1, l.r.toInt() + n)) for (c in max(0, l.c.toInt() - n)..min(cols - 1, l.c.toInt() + n)) {
                val d = hypot((r - l.r) * 1.1, c - l.c); if (d >= l.radius) continue
                val f = (l.s * (1 - d / l.radius) / (1 + d * d * .22)).toFloat(); val i = r * cols + c
                er[i] += f; eg[i] += (f * Px.g(l.v) / m).toFloat(); eb[i] += (f * Px.b(l.v) / m).toFloat()
            }
        }
        val air = Px.mul(Px.mix(low, top, .22), if (storm) .66 else 1.0)
        for (r in 0 until rows) for (c in 0 until cols) {
            val i = r * cols + c; val k = g.kind[i]; if (k == SKY || r >= shore && k == WATER) continue
            var v = g.col[i]
            if (k == LAND) v = Px.rgb(Px.r(v) * er[i].toDouble(), Px.g(v) * eg[i].toDouble(), Px.b(v) * eb[i].toDouble())
            g.col[i] = Px.mix(v, air, haze[i].toDouble() * (if (k == LIGHT) .2 else 1.0))
        }
        val s = sunlit(0.0); g.tint = DoubleArray(3) { amb[it] * (1 - .25 * s) + sunCol[it] * s }
    }

    // ---------- the lake ----------
    private fun water() {
        val n = rows - shore; val frozen = g.lakeState == 2; val t3 = g.tint!!
        val deep = Px.mix(key(alt, 12.0 to "#1E5C58", 2.0 to "#2A5460", -3.0 to "#263A56", -8.0 to "#121C34", -14.0 to "#080E1C"), key(alt, 12.0 to "#4A6460", 0.0 to "#34424C", -8.0 to "#121A28", -14.0 to "#0A101A"), grey * .7)
        fun lit(v: Int, f: Double) = Px.rgb(Px.r(v) * t3[0] * f, Px.g(v) * t3[1] * f, Px.b(v) * t3[2] * f)
        fun land(r: Int, c: Int) = g.kind[r * cols + c].let { it == LAND || it == LIGHT }
        val held = BooleanArray(rows * cols) { it >= shore * cols && (g.kind[it] == LAND || g.kind[it] == LIGHT) }          // the island and the jetty
        val foot = IntArray(cols) { c -> var f = -1; for (r in shore until rows) if (held[r * cols + c]) f = r; f }
        for (r in shore until rows) {
            val k = r - shore; val t = k / n.toDouble(); val mirror = .70 - .46 * Scene.smooth(0.0, .85, t)
            for (c in 0 until cols) {
                val i = r * cols + c; if (held[i]) continue
                val dr = ((Noise.soft(c / 4.5, r / .9, 101) - .5) * (1.4 + k * .10)).roundToInt(); val dc = ((Noise.soft(c / 3.0 + 40, r / .9, 103) - .5) * (1 + k * .05)).roundToInt()
                val sc = (c + dc).coerceIn(0, cols - 1)
                var src = g.col[(shore - 2 - k + dr).coerceIn(0, shore - 1) * cols + sc]
                // the island shows upside down below its own foot
                if (foot[sc] >= 0) { val q = 2 * foot[sc] - r + 1 + dr.coerceIn(-1, 1); if (r > foot[sc] && q in shore until rows && held[q * cols + sc]) src = g.col[q * cols + sc] }
                val dash = Noise.soft(c / 5.0, r / .8, 107)
                src = Px.mul(src, .74 + .18 * Scene.smooth(4.0, 40.0, k.toDouble()))
                val open = Px.mul(Px.mix(deep, src, mirror), .90 + .20 * dash)
                var ice = 0.0
                if (frozen) ice = 1.0 else if (g.lakeState == 1) ice = if (Noise.clouds(c / 6.0, r / 2.4, 113) > .56 || k < 2) .85 else 0.0
                var v = open
                if (ice > 0) {
                    val drift = .84 + .22 * Noise.clouds(c / 8.0 + r / 5.0, r / 2.0, 117)
                    // snow on the ice, or bare grey ice where no snow lies
                    val w = if (white) lit(snowC, drift) else Px.mix(lit(hx("#B4CCD0"), drift), open, .30)
                    // a rink is swept free where the skaters are, footprints lead there from the jetty
                    val rink = ((c - cols * .42) / 17).pow(2) + ((k - 25) / 6.0).pow(2)
                    val ground = if (!white || !frozen) w else if (rink < 1) Px.mix(lit(hx("#A8C6D0"), .96 + .1 * dash), open, .22) else if (rink < 1.32) lit(snowC, 1.04) else if (k in 3..18 && c == 30 - k / 6 + k % 2) lit(snowC, .80) else w
                    v = Px.mix(open, Px.mix(ground, amber, lampsOn * .26 * exp(-k / 8.0) * (if (c < 38) 1.0 else .5)), ice)
                }
                g.put(r, c, v, WATER)
            }
        }
        // lamps stand in the water as broken columns
        val gain = if (frozen && white) .04 else if (frozen) .2 else if (g.lakeState == 1) .5 else 1.0
        for (l in shine) {
            val depth = shore - 1 - l[0]; val c0 = l[1].toInt(); val st = l[2]; val v = l[3].toInt()
            val a = max(1.0, depth * .75 - 1); val b = depth * 1.2 + 4 + 5 * st
            for (r in shore + a.toInt() until min(rows, shore + b.toInt())) {
                val q = (r - shore - a) / (b - a); val c = c0 + ((Noise.soft(r / 1.7, c0 * .7, 127) - .5) * (1 + (r - shore) * .05)).roundToInt()
                if (c !in 0 until cols || g.kind[r * cols + c] != WATER || hs(r, c0, 131) < .24) continue
                g.col[r * cols + c] = Px.mix(g.col[r * cols + c], v, gain * min(1.0, .3 + .6 * st) * (1 - q).pow(1.1) * .9)
            }
            if (!frozen && st > .3) g.streaks += intArrayOf(c0, a.toInt(), b.toInt(), v)
        }
        g.laneTop = shore + 17; g.laneBottom = shore + 34
    }
}
