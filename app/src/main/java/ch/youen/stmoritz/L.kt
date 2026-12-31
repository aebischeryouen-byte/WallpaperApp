package ch.youen.stmoritz

import android.content.Context
import java.util.Locale

/** The languages of the app. The German text is the key; what has no translation stays as it is. */
object L {
    val codes = listOf("de", "en", "fr", "it"); val names = listOf("Deutsch", "English", "Français", "Italiano")
    @Volatile var lang = "de"; private set
    val locale: Locale get() = Locale(lang)
    /** For the test: what was shown without a translation. */
    val missed: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** The language chosen, or that of the phone, else English. */
    fun load(ctx: Context) { val c = Prefs.of(ctx).getString("lang", "") ?: ""; lang = if (c in codes) c else Locale.getDefault().language.let { if (it in codes) it else "en" } }
    fun t(de: String): String { val i = codes.indexOf(lang) - 1; if (i < 0 || de.isEmpty()) return de; val r = Texts.all[de]; if (r == null) { missed += de; return de }; return r[i] }
    /** With gaps written %s. */
    fun f(de: String, vararg v: Any): String { val parts = t(de).split("%s"); return buildString { parts.forEachIndexed { i, p -> append(p); if (i < parts.size - 1) append(v.getOrNull(i) ?: "") } } }
}
