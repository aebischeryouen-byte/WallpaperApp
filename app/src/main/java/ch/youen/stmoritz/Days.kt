package ch.youen.stmoritz

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A day of one's own. year 0: each year. anim: one of Days.anims. */
data class Day(val id: Long, val name: String, val month: Int, val day: Int, val year: Int, val anim: String)

object Days {
    class Anim(val key: String, val name: String, val picture: Int)
    val anims = listOf(Anim("fireworks", "Feuerwerk", R.drawable.a_feuerwerk), Anim("birthday", "Ballone", R.drawable.a_ballone), Anim("hearts", "Herzen", R.drawable.a_herzen), Anim("snow", "Schneefall", R.drawable.a_schnee))
    fun anim(key: String) = anims.firstOrNull { it.key == key } ?: anims[0]
    const val MAX = 30
    private val MONTHS = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
    fun date(month: Int, day: Int, year: Int) = "$day. ${MONTHS[month - 1]}" + if (year > 0) " $year" else ""

    fun parse(json: String?): List<Day> = runCatching {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map { a.getJSONObject(it) }.map { Day(it.getLong("id"), it.getString("n"), it.getInt("m"), it.getInt("d"), it.getInt("y"), it.getString("a")) }
    }.getOrDefault(emptyList())

    private var read: Pair<String?, List<Day>>? = null
    /** Read for each new picture, so the parsed list is kept. */
    @Synchronized fun list(ctx: Context): List<Day> { val s = Prefs.of(ctx).getString("days", null); read?.let { if (it.first == s) return it.second }; return parse(s).also { read = s to it } }

    fun save(ctx: Context, days: List<Day>) {
        val a = JSONArray(); days.forEach { a.put(JSONObject().put("id", it.id).put("n", it.name).put("m", it.month).put("d", it.day).put("y", it.year).put("a", it.anim)) }
        val p = Prefs.of(ctx); p.edit().putString("days", a.toString()).putInt("days_rev", p.getInt("days_rev", 0) + 1).apply()
    }

    /** What happens on a date. 29 February counts on the 28th in other years. */
    fun on(days: List<Day>, year: Int, month: Int, day: Int): Set<String> {
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        return days.filter { (it.year == 0 || it.year == year) && it.month == month && (it.day == day || !leap && month == 2 && it.day == 29 && day == 28) }.mapTo(HashSet()) { it.anim }
    }

    /** Groups of feast days: key, name, what happens. */
    val feasts = listOf(Triple("xmas", "Weihnachten und Neujahr", "Christbaum, Schlitten, Feuerwerk"), Triple("fest", "Ostern, Valentin, Halloween", "Hase, Herzen, Fledermäuse"), Triple("nat", "Nationalfeiertage", "1. August in der Schweiz, 15. August in Italien"))
    fun off(ctx: Context): Set<String> { val p = Prefs.of(ctx); return feasts.map { it.first }.filterTo(HashSet()) { !p.getBoolean("feast_$it", true) } }
    fun set(ctx: Context, feast: String, on: Boolean) { val p = Prefs.of(ctx); p.edit().putBoolean("feast_$feast", on).putInt("days_rev", p.getInt("days_rev", 0) + 1).apply() }
}
