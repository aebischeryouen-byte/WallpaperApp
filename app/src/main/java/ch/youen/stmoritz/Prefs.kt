package ch.youen.stmoritz

import android.content.Context
import android.content.SharedPreferences
import java.util.concurrent.CopyOnWriteArrayList

object Prefs {
    fun of(ctx: Context): SharedPreferences = ctx.applicationContext.getSharedPreferences("scene", Context.MODE_PRIVATE)

    const val MODE_AUTO = 0; const val MODE_LIVE = 1; const val MODE_STATIC = 2
    fun mode(ctx: Context) = of(ctx).getInt("mode", MODE_AUTO)

    /** A test date for the seasons: 0 off, else month*100 + day. */
    fun simDate(ctx: Context) = of(ctx).getInt("sim", 0)

    /** The place shown: -1 the nearest to the phone, else one of Place. */
    fun place(ctx: Context) = of(ctx).getInt("place", -1)
}

/** Messages inside the app process: a tap on the widget, new weather. */
object SceneBus {
    @Volatile var previewAt = 0L          // time shown in the preview
    @Volatile var previewUntil = 0L       // when the preview ends
    @Volatile var previewSlot = -1
    const val PREVIEW_MS = 6_000L

    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    fun listen(l: () -> Unit) { listeners += l }
    fun forget(l: () -> Unit) { listeners -= l }
    fun changed() { listeners.forEach { it() } }

    fun previewActive(now: Long = System.currentTimeMillis()) = now < previewUntil
}
