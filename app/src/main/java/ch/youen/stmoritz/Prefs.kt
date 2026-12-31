package ch.youen.stmoritz

import android.content.Context
import android.content.SharedPreferences
import java.util.concurrent.CopyOnWriteArrayList

object Prefs {
    fun of(ctx: Context): SharedPreferences = ctx.applicationContext.getSharedPreferences("scene", Context.MODE_PRIVATE)

    const val MODE_AUTO = 0; const val MODE_LIVE = 1; const val MODE_STATIC = 2
    fun mode(ctx: Context) = of(ctx).getInt("mode", MODE_AUTO)

    /** Milliseconds between two pictures: sparing, normal, smooth. */
    fun frameMs(ctx: Context) = longArrayOf(125, 66, 33)[of(ctx).getInt("rate", 1).coerceIn(0, 2)]

    /** A test date for the seasons: 0 off, else month*100 + day. */
    fun simDate(ctx: Context) = of(ctx).getInt("sim", 0)

    /** A temperature in the unit chosen, as "12°". */
    fun degrees(ctx: Context, c: Double) = "${Math.round(if (of(ctx).getBoolean("fahrenheit", false)) c * 1.8 + 32 else c)}°"

    /** What one update after another has to carry over. */
    fun upgrade(ctx: Context) {
        val p = of(ctx); if (p.getInt("since", 0) >= 2) return
        val e = p.edit().putInt("since", 2)
        if (p.contains("wx_json")) {                 // the app was in use before
            e.putBoolean("intro", true)
            p.getInt("place", -1).let { if (it >= 0) Opened.add(ctx, it) }
            if (Days.list(ctx).isEmpty()) Days.save(ctx, listOf(Day(1, L.t("Geburtstag"), 1, 24, 0, setOf("birthday"))))   // was built in until now
        }
        else e.putLong("ask_at", System.currentTimeMillis() + 2 * 86_400_000L)          // nobody is asked on the first days
        e.apply()
    }

    /** The place shown: -1 the nearest to the phone, else one of Place. */
    fun place(ctx: Context) = of(ctx).getInt("place", -1).let { if (it < 0 || it >= Place.names.size) -1 else it }
}

/** Which places have been opened, and whether the app asks for support. */
object Opened {
    fun has(ctx: Context, p: Int) = p in Place.direct || p == Prefs.place(ctx) || p.toString() in (Prefs.of(ctx).getStringSet("opened", null) ?: emptySet())
    fun add(ctx: Context, p: Int) { val s = Prefs.of(ctx); s.edit().putStringSet("opened", (s.getStringSet("opened", null) ?: emptySet()) + p.toString()).apply() }
}

/** Messages inside the app process: a tap on the widget, new weather. */
object SceneBus {
    /** The time the app shows; the pictures for the store set another one. */
    @Volatile var clock: () -> Long = { System.currentTimeMillis() }
    @Volatile var previewAt = 0L          // time shown in the preview
    @Volatile var previewUntil = 0L       // when the preview ends
    @Volatile var previewSlot = -1
    const val PREVIEW_MS = 6_000L

    /** Measured on this phone: how long a picture takes to draw, how many a second, how long a new background takes to paint. */
    class Meter { var ms = 0.0; var build = 0.0; private var last = 0L; private var gap = 0.0
        /** From the mean time between pictures: the mean of the rates would count a single early picture far too much. */
        val fps get() = if (gap == 0.0) 0.0 else 1000 / gap
        fun reset() { gap = 0.0; last = 0L }
        fun frame(startNs: Long) { val now = System.nanoTime(); val d = (now - startNs) / 1e6; ms = if (ms == 0.0) d else ms * .95 + d * .05; if (last != 0L && now - last < 1_000_000_000L) { val g = (now - last) / 1e6; gap = if (gap == 0.0) g else gap * .95 + g * .05 }; last = now } }
    val wall = Meter(); val app = Meter()

    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    fun listen(l: () -> Unit) { listeners += l }
    fun forget(l: () -> Unit) { listeners -= l }
    fun changed() { listeners.forEach { it() } }

    fun previewActive(now: Long = System.currentTimeMillis()) = now < previewUntil
}
