package ch.youen.stmoritz

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText

/** Ideas for new places: fills in a mail, which the user sends with the mail app. */
class SuggestActivity : Screen() {
    companion object {
        const val MAIL = "pixelpanorama.app@pm.me"
        fun mail(place: String, more: String, version: String): Intent {
            val subject = "Pixel Panorama: " + place.replace('\n', ' '); val body = place + (if (more.isBlank()) "" else "\n\n$more") + "\n\n(Pixel Panorama $version, ${L.lang})"
            return Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$MAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")).putExtra(Intent.EXTRA_EMAIL, arrayOf(MAIL)).putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, body)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); val u = ui
        fun field(name: String, example: String, most: Int, lines: Int) = EditText(this).apply {
            tag = name; id = if (lines == 1) R.id.suggest_place else R.id.suggest_more; hint = L.t(example); setHintTextColor(Ui.SOFT); setTextColor(Ui.IVORY); textSize = 16f; typeface = u.plain; background = u.shape(Ui.RAISED, 12)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or if (lines > 1) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
            minimumHeight = u.px(if (lines > 1) 132 else 52); setPadding(u.px(14), u.px(12), u.px(14), u.px(12)); gravity = if (lines > 1) Gravity.TOP else Gravity.CENTER_VERTICAL; filters = arrayOf(InputFilter.LengthFilter(most))
        }
        val place = field("place", "z.B. Rom, Kolosseum", 80, 1); val more = field("more", "z.B. bei Regen, mit Laternen und einer Katze", 1000, 4)
        fun part(name: String, v: View) = u.column(8, u.heading(name).apply { labelFor = v.id }, v)
        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        val c = u.column(20, header("Ort vorschlagen"), u.text("Welcher Ort fehlt dir? Echte und erfundene sind willkommen. Ob und wann er kommt, kann ich nicht versprechen.", 16, Ui.MILD),
            part("Ort oder Idee", place), part("Was soll man sehen?", more), u.text("Deine Mail App öffnet sich mit dem fertigen Text. Erst dort schickst du ihn ab.", 14, Ui.SOFT))
        page(c, u.button("Mail öffnen", true) {
            val p = place.text.toString().trim()
            if (p.length < 2) { say("Noch leer", "Schreib zuerst, welchen Ort du dir wünschst."); return@button }
            val i = mail(p, more.text.toString().trim(), version)
            try { startActivity(i) } catch (e: ActivityNotFoundException) {
                getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Pixel Panorama", "$MAIL\n\n" + i.getStringExtra(Intent.EXTRA_TEXT)))
                say("Keine Mail App gefunden", "Adresse und Text sind kopiert. Füge sie in dein Mailprogramm ein.")
            }
        })
    }
}
