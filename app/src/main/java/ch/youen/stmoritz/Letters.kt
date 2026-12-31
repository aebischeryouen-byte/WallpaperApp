package ch.youen.stmoritz

/** Small capitals of five rows for the banner. */
object Letters {
    private val of = HashMap<Char, List<String>>().apply {
        fun row(chars: String, vararg r: String) { val parts = r.map { it.split(" ") }; chars.forEachIndexed { i, c -> put(c, parts.map { it[i] }) } }
        row("ABCDEFGHIJKLM", ".#. ##. .## ##. ### ### .## #.# ### ..# #.# #.. #...#", "#.# #.# #.. #.# #.. #.. #.. #.# .#. ..# #.# #.. ##.##", "### ##. #.. #.# ##. ##. #.# ### .#. ..# ##. #.. #.#.#", "#.# #.# #.. #.# #.. #.. #.# #.# .#. #.# #.# #.. #...#", "#.# ##. .## ##. ### #.. .## #.# ### .#. #.# ### #...#")
        row("NOPQRSTUVWXYZ", "#..# .#. ##. .#. ##. .## ### #.# #.# #...# #.# #.# ###", "##.# #.# #.# #.# #.# #.. .#. #.# #.# #...# #.# #.# ..#", "#.## #.# ##. #.# ##. .#. .#. #.# #.# #.#.# .#. .#. .#.", "#..# #.# #.. ##. #.# ..# .#. #.# #.# ##.## #.# .#. #..", "#..# .#. #.. .## #.# ##. .#. ### .#. #...# #.# .#. ###")
        row("0123456789", "### .#. ##. ##. #.# ### .## ### ### ###", "#.# ##. ..# ..# #.# #.. #.. ..# #.# #.#", "#.# .#. .#. .#. ### ##. ### .#. ### ###", "#.# .#. #.. ..# ..# ..# #.# .#. #.# ..#", "### ### ### ##. ..# ##. ### .#. ### ##.")
        row(".,!?-+&':/♥ÄÖÜ", ". .. # ##. ... ... .#.. # . ..# .#.#. #.# #.# #.#", ". .. # ..# ... .#. #.#. # # ..# ##### ... ... ...", ". .. # .#. ### ### .#.. . . .#. ##### .#. ### #.#", ". .# . ... ... .#. #.## . # #.. .###. ### #.# #.#", "# #. # .#. ... ... .### . . #.. ..#.. #.# ### ###")
        put(' ', List(5) { ".." })
    }
    /** Five rows with # for a dot; signs that do not exist here become a gap. */
    fun rows(text: String): List<String> {
        val t = text.uppercase(java.util.Locale.ROOT).replace("ß", "SS").replace("Æ", "AE").replace("Ø", "O").replace("Œ", "OE").replace('’', '\'').replace("❤", "♥").map { c -> if (c in of) c else java.text.Normalizer.normalize(c.toString(), java.text.Normalizer.Form.NFD).firstOrNull()?.takeIf { it in of } ?: ' ' }
        return (0 until 5).map { r -> t.joinToString(".") { of.getValue(it)[r] } }
    }
}
