package ch.youen.stmoritz

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A day of one's own. year 0: each year. effects: keys of Days.anims. */
data class Day(val id: Long, val name: String, val month: Int, val day: Int, val year: Int, val effects: Set<String>, val text: String = "")

object Days {
    class Anim(val key: String, val name: String, val picture: Int)
    val anims = listOf(Anim("fireworks", "Feuerwerk", R.drawable.a_feuerwerk), Anim("birthday", "Ballone", R.drawable.a_ballone), Anim("hearts", "Herzen", R.drawable.a_herzen), Anim("snow", "Schnee", R.drawable.a_schnee),
        Anim("confetti", "Konfetti", R.drawable.a_konfetti), Anim("lanterns", "Laternen", R.drawable.a_laternen), Anim("meteors", "Sterne", R.drawable.a_sternschnuppen), Anim("aurora", "Nordlicht", R.drawable.a_nordlicht),
        Anim("santa", "Schlitten", R.drawable.a_schlitten), Anim("easter", "Osterhase", R.drawable.a_hase), Anim("halloween", "Halloween", R.drawable.a_fledermaus), Anim("banner", "Banner", R.drawable.a_banner))
    fun anim(key: String) = anims.firstOrNull { it.key == key } ?: anims[0]
    /** The names of effects in the order of the list. */
    fun names(e: Set<String>) = anims.filter { it.key in e }.joinToString(", ") { L.t(it.name) }
    private fun effects(s: String) = s.split(",").filterTo(LinkedHashSet()) { k -> anims.any { it.key == k } }

    /** Effects switched on for today only; gone at midnight. */
    fun today(ctx: Context): Set<String> { val p = Prefs.of(ctx); return if (p.getInt("now_day", 0) != stamp()) emptySet() else effects(p.getString("now_fx", "") ?: "") }
    fun setToday(ctx: Context, e: Set<String>, text: String = "") { val p = Prefs.of(ctx); p.edit().putInt("now_day", stamp()).putString("now_fx", e.joinToString(",")).putString("now_text", text).putInt("days_rev", p.getInt("days_rev", 0) + 1).apply() }
    private fun stamp() = java.util.Calendar.getInstance().let { it.get(java.util.Calendar.YEAR) * 1000 + it.get(java.util.Calendar.DAY_OF_YEAR) }
    const val MAX = 30
    const val LETTERS = 24
    /** The words for the banner of a date: of today if set, else of the first day that has some. */
    fun text(ctx: Context, year: Int, month: Int, day: Int): String { val p = Prefs.of(ctx); val now = if ("banner" in today(ctx)) p.getString("now_text", "") ?: "" else ""; return now.ifBlank { falls(list(ctx), year, month, day).firstOrNull { "banner" in it.effects && it.text.isNotBlank() }?.text ?: L.t("Alles Gute!") } }
    fun date(month: Int, day: Int, year: Int): String = java.text.SimpleDateFormat((if (L.lang == "de") "d. MMMM" else "d MMMM") + (if (year > 0) " yyyy" else ""), L.locale).format(java.util.GregorianCalendar(if (year > 0) year else 2028, month - 1, day).time)

    fun parse(json: String?): List<Day> = runCatching {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map { a.getJSONObject(it) }.map { Day(it.getLong("id"), it.getString("n"), it.getInt("m"), it.getInt("d"), it.getInt("y"), effects(it.getString("a")), it.optString("t")) }
    }.getOrDefault(emptyList())

    private var read: Pair<String?, List<Day>>? = null
    /** Read for each new picture, so the parsed list is kept. */
    @Synchronized fun list(ctx: Context): List<Day> { val s = Prefs.of(ctx).getString("days", null); read?.let { if (it.first == s) return it.second }; return parse(s).also { read = s to it } }

    fun save(ctx: Context, days: List<Day>) {
        val a = JSONArray(); days.forEach { a.put(JSONObject().put("id", it.id).put("n", it.name).put("m", it.month).put("d", it.day).put("y", it.year).put("a", it.effects.joinToString(",")).put("t", it.text)) }
        val p = Prefs.of(ctx); p.edit().putString("days", a.toString()).putInt("days_rev", p.getInt("days_rev", 0) + 1).apply()
    }

    /** What happens on a date. 29 February counts on the 28th in other years. */
    fun on(days: List<Day>, year: Int, month: Int, day: Int): Set<String> = falls(days, year, month, day).flatMapTo(HashSet()) { it.effects }
    private fun falls(days: List<Day>, year: Int, month: Int, day: Int): List<Day> {
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        return days.filter { (it.year == 0 || it.year == year) && it.month == month && (it.day == day || !leap && month == 2 && it.day == 29 && day == 28) }
    }

    /** Groups of feast days: key, name, what happens. */
    val feasts = listOf(Triple("xmas", "Weihnachten und Neujahr", "Christbaum, Schlitten, Feuerwerk"), Triple("fest", "Ostern, Valentin, Halloween", "Hase, Herzen, Fledermäuse"), Triple("nat", "Nationalfeiertage", "Feuerwerk am Feiertag des Landes auf dem Bild"))
    fun off(ctx: Context): Set<String> { val p = Prefs.of(ctx); return feasts.map { it.first }.filterTo(HashSet()) { !p.getBoolean("feast_$it", true) } }
    fun set(ctx: Context, feast: String, on: Boolean) { val p = Prefs.of(ctx); p.edit().putBoolean("feast_$feast", on).putInt("days_rev", p.getInt("days_rev", 0) + 1).apply() }
}
