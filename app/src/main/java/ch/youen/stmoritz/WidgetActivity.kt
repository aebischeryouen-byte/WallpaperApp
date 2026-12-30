package ch.youen.stmoritz

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** Changes a widget: opened by a long press on it (edit), when it is added, or from the settings of the app. */
class WidgetActivity : Screen() {
    private var widget = 0; private var look = WidgetLook(); private lateinit var stage: FrameLayout; private var fromLauncher = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val asked = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0); val mgr = AppWidgetManager.getInstance(this)
        fromLauncher = asked != 0; widget = if (fromLauncher) asked else intent.getIntExtra("edit", 0)
        if (widget != 0 && mgr.getAppWidgetInfo(widget)?.provider?.packageName != packageName) { finish(); return }                 // not a widget of this app
        if (fromLauncher) setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget))
        look = savedInstanceState?.getString("look")?.let { WidgetLook.parse(it) } ?: WidgetLook.load(this, widget)
        val u = ui; stage = FrameLayout(this)
        val scene = SceneView(this).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        val top = FrameLayout(this).apply {
            background = u.shape(Ui.PANEL, 20); clipToOutline = true; addView(scene, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(stage, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER).apply { setMargins(u.px(6), 0, u.px(6), 0) })
        }
        fun part(name: String, names: List<String>, at: Int, change: (Int) -> WidgetLook) = u.column(8, u.heading(name), u.segments(names, at, Ui.RAISED) { look = change(it); show() })
        val c = u.column(20,
            part("Felder", listOf("3", "4", "5", "6"), look.count - 3) { look.copy(count = it + 3) },
            part("Abstand", listOf("1 Stunde", "2 Stunden", "3 Stunden"), look.step - 1) { look.copy(step = it + 1) },
            u.switchRow("Sonnenaufgang und Untergang", "Als eigene Felder", look.sun) { look = look.copy(sun = it); show() },
            part("Zusatzzeile", listOf("Keine", "Regen", "Wind"), look.extra) { look.copy(extra = it) },
            part("Farbe", WidgetLook.COLORS.map { it.first }, look.color) { look.copy(color = it) },
            part("Hintergrund", listOf("Durchsichtig", "Halb", "Voll"), look.ground) { look.copy(ground = it) },
            part("Schrift", listOf("Normal", "Gross"), if (look.large) 1 else 0) { look.copy(large = it == 1) }).apply { setPadding(u.px(20), u.px(18), u.px(20), u.px(12)) }
        // the preview stays in sight while the choices scroll below it
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Ui.GROUND) }
        root.addView(u.column(14).apply { setPadding(u.px(20), u.px(12), u.px(20), 0); addView(header("Widget"), u.lp()); addView(top, u.lp(MATCH_PARENT, u.px(if (resources.configuration.screenHeightDp < 500) 130 else maxOf(200, (ForecastWidget.need(this@WidgetActivity, WidgetLook(extra = 1, large = true)) + 24).toInt())))) }, u.lp())
        root.addView(ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(c, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }, u.lp(MATCH_PARENT, 0, 1f))
        root.addView(FrameLayout(this).apply { setPadding(u.px(20), u.px(8), u.px(20), u.px(14)); addView(u.button(if (widget == 0) "Zum Startbildschirm hinzufügen" else "Speichern", true) { save() }, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }, u.lp())
        inset(root, true, true); setContentView(root); show()
    }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putString("look", look.pack()) }

    /** The same views as on the home screen. */
    private fun show() { stage.removeAllViews(); val h = maxOf(96, ForecastWidget.need(this, look).toInt() + 6); stage.addView(ForecastWidget.build(this, widget, look, resources.configuration.screenWidthDp - 52, h, false).apply(this, stage), FrameLayout.LayoutParams(MATCH_PARENT, ui.px(h))) }

    private fun save() {
        WidgetLook.save(this, widget, look); val mgr = AppWidgetManager.getInstance(this)
        if (widget != 0) { ForecastWidget.update(this, mgr, intArrayOf(widget)); if (fromLauncher) setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget)); finish(); return }
        val asked = mgr.isRequestPinAppWidgetSupported && runCatching { mgr.requestPinAppWidget(ComponentName(this, ForecastWidget::class.java), null, null) }.getOrDefault(false)
        if (asked) finish() else say("Widget hinzufügen", "Drücke lange auf den Startbildschirm, tippe auf Widgets und wähle ${getString(R.string.app_name)}. Dein Aussehen ist gespeichert.")
    }
}
