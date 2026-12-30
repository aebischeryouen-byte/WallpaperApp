package ch.youen.stmoritz

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Calendar
import java.util.concurrent.Executors

/** All places as cards with a small picture, by region. A tap chooses one and goes back. */
class PlacesActivity : Activity() {
    private val exec = Executors.newSingleThreadExecutor()
    private val ivory = Color.parseColor("#EDE8D5"); private val brass = Color.parseColor("#D9A441"); private val card = Color.parseColor("#12241A")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density; fun px(v: Int) = (v * dp).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(px(14), px(8), px(14), px(24)) }
        fun title(s: String, size: Float) = TextView(this).apply { text = s; textSize = size; setTextColor(brass); typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); setPadding(px(4), px(16), 0, px(6)) }
        val now = Prefs.place(this)
        fun choose(p: Int) { Prefs.of(this).edit().putInt("place", p).apply(); SceneBus.changed(); WeatherWorker.runNow(this); finish() }
        fun back(p: Int) = GradientDrawable().apply { setColor(card); cornerRadius = 10 * dp; if (p == now) setStroke(px(3), brass) }

        root.addView(title("ORT WÄHLEN", 20f))
        root.addView(TextView(this).apply {
            text = "Automatisch, nach Standort"; textSize = 14f; setTextColor(ivory); typeface = Typeface.MONOSPACE; background = back(-1); setPadding(px(14), px(16), px(14), px(16)); setOnClickListener { choose(-1) }
        })
        val pictures = ArrayList<Pair<Int, ImageView>>()
        fun locked() { AlertDialog.Builder(this).setTitle("Nur in Pro").setMessage("Dieser Ort gehört zu Pixel Panorama Pro. Dort sind alle ${Place.names.size} Orte offen.").setPositiveButton("OK", null).show() }
        val groups = listOf("Schweiz", "Europa", "Welt", "Erfunden").map { g -> g to Place.names.indices.filter { Place.group(it) == g } }
        // the free app lists its open places first, then what Pro adds
        val shown = if (!BuildConfig.FREE) groups else listOf("Gratis" to Place.free) + groups.map { (g, l) -> "$g, Pro" to l.filter { !Place.open(it) } }
        for ((group, places) in shown) {
            root.addView(title("$group (${places.size})", 15f))
            for (three in places.chunked(3)) {
                val row = LinearLayout(this)
                for (k in 0 until 3) {
                    val p = three.getOrNull(k)
                    val cell = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
                    if (p != null) {
                        val image = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_XY; clipToOutline = true }
                        cell.background = back(p); cell.setPadding(px(5), px(5), px(5), px(7)); val open = Place.open(p); cell.contentDescription = Place.names[p] + if (open) "" else ", nur in Pro"; cell.setOnClickListener { if (open) choose(p) else locked() }; if (!open) image.alpha = .45f
                        cell.addView(image, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(118)))
                        cell.addView(TextView(this).apply { text = if (open) Place.names[p] else "\uD83D\uDD12 " + Place.names[p]; textSize = 11f; setTextColor(ivory); gravity = Gravity.CENTER; minLines = 2; maxLines = 3; setPadding(0, px(5), 0, 0) })
                        pictures += p to image
                    }
                    row.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(px(3), px(3), px(3), px(3)) })
                }
                root.addView(row)
            }
        }
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; setBackgroundColor(Color.BLACK); addView(root) })
        // painted once a month and kept, one after the other in the background
        for ((p, image) in pictures) exec.execute {
            val b = runCatching { picture(p) }.getOrNull() ?: return@execute
            runOnUiThread { if (!isDestroyed) image.setImageDrawable(BitmapDrawable(resources, b).apply { isFilterBitmap = false }) }
        }
    }

    private fun picture(p: Int): Bitmap {
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 30) }; val month = cal.get(Calendar.MONTH) + 1
        val version = packageManager.getPackageInfo(packageName, 0).longVersionCode
        val file = File(cacheDir, "place_${version}_${month}_$p.png"); BitmapFactory.decodeFile(file.path)?.let { return it }
        val rows = Scene.minRows(p); val t = cal.timeInMillis
        val res = Scene.build(SceneInput(12.5, 7.0, 18.0, Astro.sun(t, 40.0, 9.0), Astro.moon(t, 46.5, 9.8).copy(alt = -20.0), Wx(8.0, 1, 26, 0.0, 0.0, 6.0, 270.0, 30000.0), month, 15, 40.0, rows, 1L, place = p, snowDepth = WeatherRepo.snowDepth(this, p, null)))
        val s = res.cols / Scene.cols(p); val shore = Scene.shoreRow(p) * s; val w = Scene.view(p) * s; val h = w * 118 / 100; val top = (shore - h * 62 / 100).coerceIn(0, res.rows - h); val left = (res.cols - w) / 2
        val b = Bitmap.createBitmap(IntArray(w * h) { res.color[(top + it / w) * res.cols + left + it % w] or (0xFF shl 24) }, w, h, Bitmap.Config.ARGB_8888)
        file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return b
    }

    override fun onDestroy() { super.onDestroy(); exec.shutdownNow() }
}
