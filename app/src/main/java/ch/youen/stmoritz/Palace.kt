package ch.youen.stmoritz

/**
 * Badrutt's Palace as it stands above the lake: on the left the broad tower with its steep green roof and two
 * overhanging storeys of red brown timber, to the right the long stone front with rows of dark balconies, red dormers
 * in the green roof and flags on the middle, below it the pale terrace building.
 */
object Palace {
    /** For the realistic view. The tower stands on column 4. */
    val fine = arrayOf(
        "....f.................",
        "....G.................",
        "...GGg................",
        "...GGg................",
        "..GGwgg...............",
        ".GGGGggg.....|F.|W....",
        "eeeeeeeee....|..|.....",
        "TTTTTTTTT.....SS......",
        "TwTwTwTwT....SSSS.....",
        "tttttttttnDnDnSwnDnDnn",
        ".RSwSwSssSwSwSwSwSwSws",
        ".RSSSSSssbbbbbSbbbbbbs",
        ".RSwSwSssSwSwSwSwSwSws",
        ".RSSSSSssbbbbbSbbbbbbs",
        ".RSwSwSssSwSwSwSwSwSws",
        ".sSSSSSssbbbbbSbbbbbbs",
        "..NNNNNNNNNNNNNNNNNNNN",
        "..PwPwPwPwPwPPwPwPwPwP",
        "..pppppppppppppppppppp")
    /** For the pixel view. The tower stands on column 3. */
    val coarse = arrayOf(
        "...f............",
        "...G............",
        "..GGg...........",
        "..GGg....|F.....",
        ".GGwgg...|......",
        "eeeeeee..|......",
        "twtwtwt.........",
        "TTTTTTTnDnDnDnDn",
        ".RSwSsSwSwSwSwSs",
        ".RSSSsbbbbbbbbbs",
        ".RSwSsSwSwSwSwSs",
        ".RSSSsbbbbbbbbbs",
        ".sSwSsSwSwSwSwSs",
        "..NNNNNNNNNNNNNN",
        "..PwPwPwPwPwPwPw",
        "..pppppppppppppp")

    private val colors = mapOf('f' to "#C8A24A", 'G' to "#3F7F62", 'g' to "#2B5C47", 'e' to "#234A3A", 't' to "#8E4A36", 'T' to "#A65A40", 'S' to "#CDBFA6", 's' to "#A0937C",
        'R' to "#A03A2C", 'D' to "#A8422F", 'b' to "#4E2A22", 'P' to "#DAD3C2", 'p' to "#B8B09E", '|' to "#8A8C90", 'F' to "#D8322A", 'W' to "#F0EDE4").mapValues { Px.hx(it.value) }

    private fun strong(v: Int, k: Double): Int {
        if (k == 0.0) return v
        val m = (Px.r(v) + Px.g(v) + Px.b(v)) / 3.0
        fun up(x: Int) = (m + (x - m) * (1 + k)) * (1 + k * .6)
        return Px.rgb(up(Px.r(v)), up(Px.g(v)), up(Px.b(v)))
    }

    /** Draws it with its top left dot at row r0, column c0. Roof and terrace carry snow when there is some. */
    fun draw(art: Array<String>, r0: Int, c0: Int, snow: Int?, tone: Double, lift: Double = 0.0, put: (Int, Int, Int) -> Unit, window: (Int, Int, Int) -> Unit) {
        // lift: brighter, stronger colours for the pixel view, which is painted darker as a whole
        val colors = colors.mapValues { strong(it.value, lift) }
        for ((i, line) in art.withIndex()) for ((j, ch) in line.withIndex()) when (ch) {
            '.' -> {}
            'w' -> window(r0 + i, c0 + j, i * 40 + j)
            'n' -> put(r0 + i, c0 + j, snow ?: Px.mul(colors.getValue('g'), tone))
            'N' -> put(r0 + i, c0 + j, snow ?: Px.mul(colors.getValue('P'), tone * .92))
            // the steep roof holds a little snow on its lower edge only
            'e' -> put(r0 + i, c0 + j, if (snow != null && j % 3 != 1) Px.mix(snow, colors.getValue('e'), .25) else Px.mul(colors.getValue('e'), tone))
            else -> put(r0 + i, c0 + j, Px.mul(colors.getValue(ch), if (lift > 0 && ch in "Gg") tone * 1.3 else tone))     // the roof stands off the wood behind
        }
    }
}
