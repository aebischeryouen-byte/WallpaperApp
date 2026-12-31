package ch.youen.stmoritz

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** The look of the app: night green, sage, brass and ivory, made of plain views. */
class Ui(val ctx: Context) {
    companion object {
        val GROUND = Color.parseColor("#0B1512"); val PANEL = Color.parseColor("#14231C"); val RAISED = Color.parseColor("#1B2F25")
        val SAGE = Color.parseColor("#8FC79F"); val BRASS = Color.parseColor("#E8B85A"); val IVORY = Color.parseColor("#EDE8D5")
        val MILD = Color.parseColor("#C7D3C9"); val SOFT = Color.parseColor("#A9BBAE")
    }
    val dp = ctx.resources.displayMetrics.density
    fun px(v: Number) = (v.toFloat() * dp + .5f).toInt()
    private fun font(id: Int): Typeface = runCatching { ctx.resources.getFont(id) }.getOrDefault(Typeface.DEFAULT)
    val plain by lazy { font(R.font.plex) }; val strong by lazy { font(R.font.plex_strong) }; val pixel by lazy { font(R.font.pixelify) }

    fun shape(color: Int, radius: Int = 14, line: Int = 0, width: Number = 2) = GradientDrawable().apply { setColor(color); cornerRadius = radius * dp; if (line != 0) setStroke(px(width), line) }
    fun touch(d: Drawable, radius: Int = 14): Drawable = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), d, shape(Color.WHITE, radius))

    /** own: a name the user or a map gave, never translated. */
    fun text(s: String, size: Number = 16, color: Int = IVORY, bold: Boolean = false, own: Boolean = false) = TextView(ctx).apply { text = if (own) s else L.t(s); textSize = size.toFloat(); setTextColor(color); typeface = if (bold) strong else plain; includeFontPadding = false; setLineSpacing(0f, 1.18f) }
    fun pixelText(s: String, size: Number, color: Int = BRASS, own: Boolean = false) = text(s, size, color, own = own).apply { typeface = pixel }
    fun title(s: String, own: Boolean = false) = text(s, 26, bold = true, own = own).also { ViewCompat.setAccessibilityHeading(it, true) }
    fun heading(s: String) = text(s, 15, BRASS, true).also { ViewCompat.setAccessibilityHeading(it, true) }

    fun column(gap: Number = 0, vararg v: View?) = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; gaps(this, gap); v.forEach { if (it != null) addView(it, lp()) } }
    fun row(gap: Number = 0, vararg v: View?) = LinearLayout(ctx).apply { gravity = Gravity.CENTER_VERTICAL; gaps(this, gap); v.forEach { if (it != null) addView(it) } }
    private fun gaps(l: LinearLayout, gap: Number) { if (gap.toFloat() > 0) { l.showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE; l.dividerDrawable = GradientDrawable().apply { setSize(px(gap), px(gap)) } } }
    fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
    /** Shares the room in a row. */
    fun share(h: Int = WRAP_CONTENT) = LinearLayout.LayoutParams(0, h, 1f)

    /** main: the filled button of a screen; else outlined. */
    fun button(s: String, main: Boolean, line: Int = SAGE, onClick: () -> Unit) = text(s, 17, if (main) GROUND else IVORY, true).apply {
        gravity = Gravity.CENTER; minHeight = px(56); setPadding(px(16), px(10), px(16), px(10)); role(this, "android.widget.Button")
        background = touch(if (main) shape(SAGE) else shape(GROUND, 14, line)); setOnClickListener { onClick() }
    }
    fun icon(id: Int, color: Int = IVORY, size: Int = 22) = ImageView(ctx).apply { setImageResource(id); imageTintList = ColorStateList.valueOf(color); layoutParams = LinearLayout.LayoutParams(px(size), px(size)); importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
    fun iconButton(id: Int, says: String, ground: Int = GROUND, onClick: () -> Unit) = ImageView(ctx).apply {
        setImageResource(id); imageTintList = ColorStateList.valueOf(IVORY); setPadding(px(13), px(13), px(13), px(13)); contentDescription = L.t(says); role(this, "android.widget.Button")
        background = touch(shape(ground, 12), 12); setOnClickListener { onClick() }; layoutParams = LinearLayout.LayoutParams(px(48), px(48))
    }
    fun role(v: View, cls: String) = ViewCompat.setAccessibilityDelegate(v, object : androidx.core.view.AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: androidx.core.view.accessibility.AccessibilityNodeInfoCompat) { super.onInitializeAccessibilityNodeInfo(host, info); info.className = cls }
    })

    /** Names side by side of which one is chosen. */
    fun segments(names: List<String>, chosen: Int, ground: Int = GROUND, onPick: (Int) -> Unit): LinearLayout {
        val bar = row(4).apply { background = shape(ground); setPadding(px(4), px(4), px(4), px(4)) }; val all = ArrayList<TextView>()
        fun paint(at: Int) = all.forEachIndexed { i, t -> val on = i == at; t.isSelected = on; t.setTextColor(if (on) GROUND else MILD); t.background = touch(shape(if (on) BRASS else Color.TRANSPARENT, 10), 10) }
        names.forEachIndexed { i, n ->
            val t = text(n, 14, MILD, true).apply { gravity = Gravity.CENTER; minHeight = px(44); setPadding(px(2), px(4), px(2), px(4)); maxLines = 2; hyphenationFrequency = android.text.Layout.HYPHENATION_FREQUENCY_FULL; textLocale = L.locale; setOnClickListener { paint(i); onPick(i) }; role(this, "android.widget.Button") }
            all += t; bar.addView(t, share())
        }
        paint(chosen); return bar
    }
    @Suppress("DEPRECATION")
    fun switchRow(name: String, says: String, on: Boolean, onChange: (Boolean) -> Unit): View {
        val s = Switch(ctx).apply { isChecked = on; contentDescription = L.t(name); minHeight = px(48); val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()); thumbTintList = ColorStateList(states, intArrayOf(SAGE, SOFT)); trackTintList = ColorStateList(states, intArrayOf(SAGE, SOFT)); setOnCheckedChangeListener { _, v -> onChange(v) } }
        return row(12).apply { minimumHeight = px(56); addView(column(2, text(name), if (says.isEmpty()) null else text(says, 14, SOFT)), share()); addView(s); setOnClickListener { s.toggle() } }
    }
    /** A line of the settings: a name, its value, an arrow. */
    fun line(name: String, value: String, own: Boolean = false, onClick: () -> Unit): LinearLayout = row(8).apply {
        minimumHeight = px(52); background = touch(shape(Color.TRANSPARENT, 8), 8); setOnClickListener { onClick() }; role(this, "android.widget.Button")
        addView(text(name).apply { setPadding(0, px(8), 0, px(8)) }, share()); addView(text(value, 15, SOFT, own = own).apply { gravity = Gravity.END; maxWidth = px(190); tag = "value" }); addView(icon(R.drawable.ic_next, SOFT, 18))
    }
    fun panel(vararg v: View?, gap: Number = 14) = column(gap, *v).apply { background = shape(PANEL, 16); setPadding(px(18), px(18), px(18), px(18)) }
}

/** A screen of the app, drawn from edge to edge. */
abstract class Screen : Activity() {
    val ui by lazy { Ui(this) }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); WindowCompat.setDecorFitsSystemWindows(window, false); Prefs.upgrade(this); L.load(this) }

    /** Keeps v clear of the system bars, a cutout and the keyboard on the sides asked for. */
    fun inset(v: View, top: Boolean, bottom: Boolean) {
        val l = v.paddingLeft; val t = v.paddingTop; val r = v.paddingRight; val b = v.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(v) { _, i ->
            val s = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(l + s.left, if (top) t + s.top else t, r + s.right, if (bottom) b + s.bottom else b); i
        }
    }
    fun header(title: String) = ui.row(12, ui.iconButton(R.drawable.ic_back, "Zurück", Ui.RAISED) { finish() }, ui.title(title))

    /** A page that scrolls, with a button that stays at the bottom. */
    fun page(content: LinearLayout, foot: View? = null) {
        val u = ui; content.setPadding(u.px(20), u.px(12), u.px(20), u.px(24))
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Ui.GROUND) }
        root.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(content, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }, u.lp(MATCH_PARENT, 0, 1f))
        if (foot != null) root.addView(FrameLayout(this).apply { setPadding(u.px(20), u.px(10), u.px(20), u.px(16)); addView(foot, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }, u.lp())
        inset(root, true, true); setContentView(root)
    }
    /** A list to choose from. */
    fun choose(title: String, names: List<String>, at: Int, own: Boolean = false, onPick: (Int) -> Unit) {
        android.app.AlertDialog.Builder(this).setTitle(L.t(title)).setSingleChoiceItems(names.map { if (own) it else L.t(it) }.toTypedArray(), at) { d, i -> onPick(i); d.dismiss() }.setNegativeButton(L.t("Abbrechen"), null).show()
    }
    fun say(title: String, message: String) { android.app.AlertDialog.Builder(this).setTitle(L.t(title)).setMessage(L.t(message)).setPositiveButton("OK", null).show() }
}
