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
    private val u = Ui(a); private val list = u.column(8); private val now = u.column(0)
    val view: View
    init {
        val feasts = u.column(4, u.heading("Feiertage")); val off = Days.off(a)
        for ((key, name, what) in Days.feasts) feasts.addView(u.switchRow(name, what, key !in off) { Days.set(a, key, it); SceneBus.changed() }, u.lp())
        val c = u.column(22, u.column(6, u.title("Meine Tage"), u.text("An diesen Tagen passiert etwas Besonderes auf deinem Hintergrund.", 15, Ui.MILD)), u.column(8, u.heading("Nur heute"), now), list, feasts).apply { setPadding(u.px(20), u.px(16), u.px(20), u.px(16)) }
        view = ScrollView(a).apply { setBackgroundColor(Ui.GROUND); isClickable = true; isVerticalScrollBarEnabled = false; addView(c, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        refresh()
    }
    fun refresh() {
        val on = Days.today(a); now.removeAllViews()
        now.addView(entry(on, if (on.isEmpty()) "Effekte für heute" else Days.names(on), if (on.isEmpty()) "Sofort zeigen, bis Mitternacht" else "Läuft bis Mitternacht", Intent(a, DayActivity::class.java).putExtra("today", true), on.isNotEmpty()), u.lp())
        list.removeAllViews(); list.addView(u.heading("Eigene Tage"), u.lp()); val days = Days.list(a).sortedWith(compareBy({ it.month }, { it.day }))
        for (d in days) list.addView(entry(d.effects, d.name.ifEmpty { Days.names(d.effects) }, L.f(if (d.year == 0) "%s, jedes Jahr" else "%s, einmal", Days.date(d.month, d.day, d.year)) + (if (d.name.isEmpty()) "" else "\n" + Days.names(d.effects)), Intent(a, DayActivity::class.java).putExtra("id", d.id), true, true), u.lp())
        if (days.size < Days.MAX) list.addView(u.button("Tag hinzufügen", false) { a.startActivity(Intent(a, DayActivity::class.java)) }, u.lp())
        else list.addView(u.text(L.f("Mehr als %s Tage gehen nicht. Lösche zuerst einen.", Days.MAX), 15, Ui.SOFT, own = true), u.lp())
    }

    private fun entry(e: Set<String>, name: String, says: String, open: Intent, own: Boolean = false, ownSays: Boolean = false) = u.row(14).apply {
        background = u.touch(u.shape(Ui.PANEL, 16), 16); setPadding(u.px(10), u.px(10), u.px(14), u.px(10)); minimumHeight = u.px(76); u.role(this, "android.widget.Button")
        addView(ImageView(a).apply { setImageResource(Days.anims.firstOrNull { it.key in e }?.picture ?: R.drawable.a_sternschnuppen); background = u.shape(Ui.PANEL, 10); clipToOutline = true; if (e.isEmpty()) alpha = .45f; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, u.lp(u.px(56), u.px(56)))
        addView(u.column(2, u.text(name, 16, bold = true, own = own), u.text(says, 14, Ui.SOFT, own = ownSays)), u.share()); addView(u.icon(R.drawable.ic_next, Ui.SOFT, 18)); setOnClickListener { a.startActivity(open) }
    }
}

/** A day with its date and effects, or only the effects for today. */
class DayActivity : SceneScreen() {
    private var month = 0; private var day = 0; private var year = 0; private var yearly = true; private var chosen = LinkedHashSet<String>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); val u = ui; val id = intent.getLongExtra("id", 0); val old = Days.list(this).firstOrNull { it.id == id }; val s = savedInstanceState
        val c = Calendar.getInstance(); month = s?.getInt("m") ?: old?.month ?: (c.get(Calendar.MONTH) + 1); day = s?.getInt("d") ?: old?.day ?: c.get(Calendar.DAY_OF_MONTH); year = s?.getInt("y") ?: old?.year?.takeIf { it > 0 } ?: c.get(Calendar.YEAR); yearly = s?.getBoolean("every") ?: (old == null || old.year == 0); val today = intent.getBooleanExtra("today", false); chosen += s?.getStringArray("a")?.toList() ?: if (today) Days.today(this) else old?.effects ?: setOf("fireworks")
        val place = Prefs.place(this).coerceAtLeast(0)
        fun box(v: TextView) = v.apply { setTextColor(Ui.IVORY); textSize = 16f; typeface = u.plain; background = u.touch(u.shape(Ui.RAISED, 12), 12); minHeight = u.px(48); minimumHeight = u.px(48); gravity = Gravity.CENTER_VERTICAL; setPadding(u.px(14), u.px(6), u.px(14), u.px(6)) }
        val name = EditText(this).apply { box(this); setText(old?.name ?: ""); hint = L.t("Geburtstag"); setHintTextColor(Ui.SOFT); this.id = View.generateViewId(); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES; filters = arrayOf(InputFilter.LengthFilter(40)); maxLines = 1 }
        val date = box(TextView(this)); u.role(date, "android.widget.Button")
        val words = EditText(this).apply { box(this); setText(s?.getString("w") ?: if (today) Prefs.of(this@DayActivity).getString("now_text", "") else old?.text ?: ""); hint = L.t("Alles Gute!"); setHintTextColor(Ui.SOFT); this.id = View.generateViewId(); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES; filters = arrayOf(InputFilter.LengthFilter(Days.LETTERS)); maxLines = 1; tag = "words" }
        fun said() = words.text.toString().trim()
        fun look() = Look(place, 2, chosen.toSet(), said().ifEmpty { L.t("Alles Gute!") })
        val banner = u.column(6, u.text("Text auf dem Banner", 14, Ui.SOFT).apply { labelFor = words.id }, words, u.text("Höchstens 24 Zeichen", 13, Ui.SOFT))
        words.addTextChangedListener(object : android.text.TextWatcher { override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}; override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun afterTextChanged(e: android.text.Editable?) { if ("banner" in chosen) scene.look = look() } })
        fun showDate() { date.text = Days.date(month, day, if (yearly) 0 else year) }; showDate()
        date.setOnClickListener { DatePickerDialog(this, { _, y, m, d -> year = y; month = m + 1; day = d; showDate() }, year, month - 1, day).show() }
        val tiles = u.column(12); val all = ArrayList<Pair<ImageView, TextView>>()
        fun paint() = Days.anims.forEachIndexed { i, x -> val on = x.key in chosen; val (im, t) = all[i]; im.foreground = u.shape(Color.TRANSPARENT, 12, if (on) Ui.BRASS else Ui.RAISED, 3); t.setTextColor(if (on) Ui.BRASS else Ui.IVORY)
            (im.parent as View).apply { isSelected = on; findViewWithTag<View>("tick").visibility = if (on) View.VISIBLE else View.GONE } }
        for (four in Days.anims.chunked(4)) { val line = u.row(8); tiles.addView(line, u.lp()); for (k in 0 until 4) { val x = four.getOrNull(k); if (x == null) { line.addView(View(this), u.share(1)); continue }
            val im = ImageView(this).apply { setImageResource(x.picture); scaleType = ImageView.ScaleType.CENTER_CROP; background = u.shape(Ui.PANEL, 12); clipToOutline = true }; val t = u.text(x.name, 13, bold = true).apply { gravity = Gravity.CENTER; maxLines = 1; setAutoSizeTextTypeUniformWithConfiguration(7, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP) }; all += im to t
            val tick = FrameLayout(this).apply { tag = "tick"; background = u.shape(Ui.BRASS, 8); addView(u.icon(R.drawable.ic_check, Ui.GROUND), FrameLayout.LayoutParams(u.px(13), u.px(13), Gravity.CENTER)) }
            line.addView(FrameLayout(this).apply { addView(im, FrameLayout.LayoutParams(MATCH_PARENT, u.px(80))); addView(t, FrameLayout.LayoutParams(MATCH_PARENT, u.px(22)).apply { topMargin = u.px(86) }); addView(tick, FrameLayout.LayoutParams(u.px(22), u.px(22), Gravity.END or Gravity.TOP).apply { setMargins(0, u.px(6), u.px(6), 0) })
                u.role(this, "android.widget.CheckBox"); setOnClickListener { if (!chosen.remove(x.key)) chosen += x.key; paint(); banner.visibility = if ("banner" in chosen) View.VISIBLE else View.GONE; scene.look = look() } }, u.share()) } }
        paint()
        banner.visibility = if ("banner" in chosen) View.VISIBLE else View.GONE
        val effects = u.column(10, u.heading("Was soll passieren?"), u.text("Du kannst mehrere wählen. Nordlicht und Sterne siehst du nur nachts.", 14, Ui.SOFT), tiles, banner)
        val below = if (today) u.column(18, u.column(6, u.title("Heute"), u.text("Läuft sofort und bis Mitternacht.", 15, Ui.MILD)), effects,
            u.column(10, u.button("Heute zeigen", true) { Days.setToday(this, chosen, said()); SceneBus.changed(); finish() }, if (Days.today(this).isEmpty()) null else u.button("Alles ausschalten", false) { Days.setToday(this, emptySet()); SceneBus.changed(); finish() }))
        else u.column(18,
            u.row(10).apply { gravity = Gravity.BOTTOM; addView(u.column(6, u.text("Name", 14, Ui.SOFT).apply { labelFor = name.id }, name), u.share()); addView(u.column(6, u.text("Datum", 14, Ui.SOFT), date), u.share()) },
            u.switchRow("Jedes Jahr wiederholen", "Aus: nur dieses eine Mal", yearly) { yearly = it; showDate() }, effects,
            u.column(10, u.button("Speichern", true) { if (chosen.isEmpty()) say("Noch kein Effekt", "Wähle mindestens einen Effekt für diesen Tag.") else save(Day(old?.id ?: System.currentTimeMillis(), name.text.toString().trim(), month, day, if (yearly) 0 else year, chosen.toSet(), said())) },
                if (old == null) null else u.button("Löschen", false, Color.parseColor("#C9705E")) { Days.save(this, Days.list(this).filter { it.id != old.id }); SceneBus.changed(); finish() }))
        lay(look(), 220, true, null, below)
    }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("m", month); o.putInt("d", day); o.putInt("y", year); o.putBoolean("every", yearly); o.putStringArray("a", chosen.toTypedArray()); o.putString("w", window.decorView.findViewWithTag<TextView>("words")?.text?.toString()) }
    private fun save(d: Day) { Days.save(this, Days.list(this).filter { it.id != d.id } + d); SceneBus.changed(); finish() }
}
