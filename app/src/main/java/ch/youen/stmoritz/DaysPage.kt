package ch.youen.stmoritz

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

/** The days of one's own and the feast days. */
class DaysPage(private val a: Activity) {
    private val u = Ui(a); private val list = u.column(8)
    val view: View
    init {
        val feasts = u.column(4, u.heading("Feiertage")); val off = Days.off(a)
        for ((key, name, what) in Days.feasts) feasts.addView(u.switchRow(name, what, key !in off) { Days.set(a, key, it); SceneBus.changed() }, u.lp())
        val c = u.column(22, u.column(6, u.title("Meine Tage"), u.text("An diesen Tagen passiert etwas Besonderes auf deinem Hintergrund.", 15, Ui.MILD)), list, feasts).apply { setPadding(u.px(20), u.px(16), u.px(20), u.px(16)) }
        view = ScrollView(a).apply { setBackgroundColor(Ui.GROUND); isClickable = true; isVerticalScrollBarEnabled = false; addView(c, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        refresh()
    }
    fun refresh() {
        list.removeAllViews(); val days = Days.list(a).sortedWith(compareBy({ it.month }, { it.day }))
        for (d in days) { val anim = Days.anim(d.anim)
            list.addView(u.row(14).apply {
                background = u.touch(u.shape(Ui.PANEL, 16), 16); setPadding(u.px(10), u.px(10), u.px(14), u.px(10)); u.role(this, "android.widget.Button")
                addView(ImageView(a).apply { setImageResource(anim.picture); background = u.shape(Ui.PANEL, 10); clipToOutline = true; contentDescription = anim.name }, u.lp(u.px(56), u.px(56)))
                addView(u.column(2, u.text(d.name.ifEmpty { anim.name }, 16, bold = true), u.text(Days.date(d.month, d.day, d.year) + if (d.year == 0) ", jedes Jahr" else ", einmal", 14, Ui.SOFT)), u.share()); addView(u.icon(R.drawable.ic_next, Ui.SOFT, 18))
                setOnClickListener { a.startActivity(Intent(a, DayActivity::class.java).putExtra("id", d.id)) }
            }, u.lp()) }
        if (days.size < Days.MAX) list.addView(u.button("Tag hinzufügen", false) { a.startActivity(Intent(a, DayActivity::class.java)) }, u.lp())
        else list.addView(u.text("Mehr als ${Days.MAX} Tage gehen nicht. Lösche zuerst einen.", 15, Ui.SOFT), u.lp())
    }
}

class DayActivity : SceneScreen() {
    private var month = 0; private var day = 0; private var year = 0; private var yearly = true; private var anim = "fireworks"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); val u = ui; val id = intent.getLongExtra("id", 0); val old = Days.list(this).firstOrNull { it.id == id }; val s = savedInstanceState
        val c = Calendar.getInstance(); month = s?.getInt("m") ?: old?.month ?: (c.get(Calendar.MONTH) + 1); day = s?.getInt("d") ?: old?.day ?: c.get(Calendar.DAY_OF_MONTH); year = s?.getInt("y") ?: old?.year?.takeIf { it > 0 } ?: c.get(Calendar.YEAR); yearly = s?.getBoolean("every") ?: (old == null || old.year == 0); anim = s?.getString("a") ?: old?.anim ?: "fireworks"
        val place = Prefs.place(this).coerceAtLeast(0)
        fun box(v: TextView) = v.apply { setTextColor(Ui.IVORY); textSize = 16f; typeface = u.plain; background = u.touch(u.shape(Ui.RAISED, 12), 12); minHeight = u.px(48); minimumHeight = u.px(48); gravity = Gravity.CENTER_VERTICAL; setPadding(u.px(14), u.px(6), u.px(14), u.px(6)) }
        val name = EditText(this).apply { box(this); setText(old?.name ?: ""); hint = "Geburtstag"; setHintTextColor(Ui.SOFT); this.id = View.generateViewId(); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES; filters = arrayOf(InputFilter.LengthFilter(40)); maxLines = 1 }
        val date = box(TextView(this)); u.role(date, "android.widget.Button")
        fun showDate() { date.text = Days.date(month, day, if (yearly) 0 else year) }; showDate()
        date.setOnClickListener { DatePickerDialog(this, { _, y, m, d -> year = y; month = m + 1; day = d; showDate() }, year, month - 1, day).show() }
        val tiles = u.row(8); val all = ArrayList<Pair<ImageView, TextView>>()
        fun paint() = Days.anims.forEachIndexed { i, x -> val on = x.key == anim; all[i].first.foreground = u.shape(Color.TRANSPARENT, 12, if (on) Ui.BRASS else Ui.RAISED, 3); all[i].second.setTextColor(if (on) Ui.BRASS else Ui.IVORY); (all[i].first.parent as View).isSelected = on }
        for (x in Days.anims) {
            val im = ImageView(this).apply { setImageResource(x.picture); scaleType = ImageView.ScaleType.CENTER_CROP; background = u.shape(Ui.PANEL, 12); clipToOutline = true }; val t = u.text(x.name, 13, bold = true).apply { gravity = Gravity.CENTER; maxLines = 1; setAutoSizeTextTypeUniformWithConfiguration(8, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP) }; all += im to t
            tiles.addView(u.column(6).apply { addView(im, u.lp(MATCH_PARENT, u.px(80))); addView(t, u.lp(MATCH_PARENT, u.px(22))); u.role(this, "android.widget.Button"); setOnClickListener { anim = x.key; paint(); scene.look = Look(place, 2, setOf(x.key)) } }, u.share())
        }
        paint()
        val below = u.column(18,
            u.row(10).apply { gravity = Gravity.BOTTOM; addView(u.column(6, u.text("Name", 14, Ui.SOFT).apply { labelFor = name.id }, name), u.share()); addView(u.column(6, u.text("Datum", 14, Ui.SOFT), date), u.share()) },
            u.switchRow("Jedes Jahr wiederholen", "Aus: nur dieses eine Mal", yearly) { yearly = it; showDate() },
            u.column(10, u.heading("Was soll passieren?"), tiles),
            u.column(10, u.button("Speichern", true) { save(Day(old?.id ?: System.currentTimeMillis(), name.text.toString().trim(), month, day, if (yearly) 0 else year, anim)) },
                if (old == null) null else u.button("Löschen", false, Color.parseColor("#C9705E")) { Days.save(this, Days.list(this).filter { it.id != old.id }); SceneBus.changed(); finish() }))
        lay(Look(place, 2, setOf(anim)), 220, true, null, below)
    }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("m", month); o.putInt("d", day); o.putInt("y", year); o.putBoolean("every", yearly); o.putString("a", anim) }
    private fun save(d: Day) { Days.save(this, Days.list(this).filter { it.id != d.id } + d); SceneBus.changed(); finish() }
}
