package ch.youen.stmoritz

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/** A voluntary contribution through Google Play. Nothing in the app depends on it. */
object Support {
    val products = listOf("support_tiny", "support_small", "support_medium", "support_large"); private val names = listOf("Kaugummi", "Espresso", "Gipfeli dazu", "Fondue"); private val samples = listOf("CHF 1", "CHF 2", "CHF 5", "CHF 15")
    private var client: BillingClient? = null; private val found = HashMap<String, ProductDetails>(); private val main = android.os.Handler(android.os.Looper.getMainLooper())
    /** Called on the main thread after a payment has arrived. */
    var thanked: (() -> Unit)? = null; var changed: (() -> Unit)? = null

    fun ready() = found.size == products.size
    private fun shown(ctx: Context) = Prefs.of(ctx).getBoolean("show_support", false)          // the developer menu shows the amounts without Google Play
    fun trial(ctx: Context) = !ready() && shown(ctx)
    private fun open(ctx: Context) = Prefs.of(ctx).let { !it.getBoolean("supported", false) && !it.getBoolean("ask_off", false) }
    /** Whether a new place shows the amounts. */
    fun asks(ctx: Context) = shown(ctx) || open(ctx) && ready()

    /** The line on the start screen: from the third day on, after "close" not for 30 days, after the third time never again. */
    fun asksAtStart(ctx: Context, now: Long = System.currentTimeMillis()) = open(ctx) && now >= Prefs.of(ctx).getLong("ask_at", 0)
    fun later(ctx: Context) { val p = Prefs.of(ctx); val n = p.getInt("ask_closed", 0) + 1; p.edit().putInt("ask_closed", n).putLong("ask_at", System.currentTimeMillis() + 30 * 86_400_000L).putBoolean("ask_off", n >= 3).apply() }
    fun never(ctx: Context) { Prefs.of(ctx).edit().putBoolean("ask_off", true).apply() }

    fun connect(context: Context) {
        val ctx = context.applicationContext; if (client != null) return
        val c = runCatching { BillingClient.newBuilder(ctx).setListener { r, list -> if (r.responseCode == BillingClient.BillingResponseCode.OK) list?.forEach { take(ctx, it) } }.enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build() }.getOrNull() ?: return
        client = c
        runCatching { c.startConnection(object : BillingClientStateListener {
            override fun onBillingServiceDisconnected() {}
            override fun onBillingSetupFinished(r: BillingResult) {
                if (r.responseCode != BillingClient.BillingResponseCode.OK) { client = null; return }           // no Play Store, or not installed from it: tried again at the next start
                val ask = QueryProductDetailsParams.newBuilder().setProductList(products.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(BillingClient.ProductType.INAPP).build() }).build()
                c.queryProductDetailsAsync(ask) { _, got -> main.post { got.productDetailsList.forEach { found[it.productId] = it }; changed?.invoke() } }
                // a payment that was not finished, say because the phone went off
                c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()) { _, list -> list.forEach { take(ctx, it) } }
            }
        }) }.onFailure { client = null }
    }
    /** Used up at once, so that one can support again; without this Google pays the money back after three days. */
    private fun take(ctx: Context, p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return
        client?.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { r, _ -> if (r.responseCode == BillingClient.BillingResponseCode.OK) main.post { Prefs.of(ctx).edit().putBoolean("supported", true).apply(); thanked?.invoke(); changed?.invoke() } }
    }
    fun buy(a: Activity, product: String) { val d = found[product] ?: return; client?.launchBillingFlow(a, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build())).build()) }

    /** The amounts, two in a row, in the money of the country if Google Play knows them. */
    fun amounts(a: Activity, onTrial: () -> Unit): View { val u = Ui(a)
        fun one(i: Int) = u.column(2, u.text(found[products[i]]?.oneTimePurchaseOfferDetails?.formattedPrice ?: samples[i], 18, bold = true, own = true).apply { gravity = Gravity.CENTER }, u.text(names[i], 13, Ui.MILD).apply { gravity = Gravity.CENTER }).apply {
            gravity = Gravity.CENTER; minimumHeight = u.px(60); setPadding(u.px(6), u.px(6), u.px(6), u.px(6)); background = u.touch(u.shape(Ui.GROUND, 14, Ui.BRASS)); u.role(this, "android.widget.Button"); setOnClickListener { if (ready()) buy(a, products[i]) else onTrial() } }
        return u.column(8).apply { for (two in products.indices.chunked(2)) addView(u.row(8).apply { two.forEach { addView(one(it), u.share()) } }, u.lp()) }
    }
}

/** What support means, and the amounts. */
class SupportActivity : SceneScreen() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); build() }
    private fun build() {
        val u = ui; val can = Support.ready() || Support.trial(this)
        val c = u.column(20, u.column(8, u.title("Pixel Panorama unterstützen"), u.text("Die App ist gratis und ohne Werbung, und alle Orte bleiben offen. Wenn sie dir Freude macht, freue ich mich über einen Kaugummi oder einen Espresso.", 16, Ui.MILD)))
        if (can) c.addView(u.column(10, Support.amounts(this) { thanks(true) }, u.text(if (Support.ready()) "Zahlung einmalig über Google Play, kein Abo" else "Nur zum Ansehen. Es wird nichts bezahlt.", 13, Ui.SOFT).apply { gravity = Gravity.CENTER }), u.lp())
        else c.addView(u.text("Bezahlen geht erst, wenn die App im Play Store ist. Danke für den Gedanken!", 15, Ui.BRASS), u.lp())
        c.addView(u.button("Schliessen", !can) { finish() }, u.lp())
        lay(Look(Prefs.place(this).coerceAtLeast(0), 1), 240, true, null, c)
    }
    private fun thanks(trial: Boolean) { startActivity(Intent(this, ThanksActivity::class.java).putExtra("trial", trial)); finish() }
    override fun onResume() { super.onResume(); Support.thanked = { thanks(false) }; Support.changed = { if (!isFinishing) build() } }
    override fun onPause() { super.onPause(); Support.thanked = null; Support.changed = null }
}

class ThanksActivity : SceneScreen() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); val u = ui; val trial = intent.getBooleanExtra("trial", false)
        lay(Look(Prefs.place(this).coerceAtLeast(0), 1, setOf("hearts", "confetti")), 260, false, null, u.column(24, u.column(10, u.pixelText("Merci!", 40), u.text(if (trial) "Das ist ein Testlauf, es wurde nichts bezahlt." else "Deine Unterstützung ist angekommen. Die App fragt dich ab jetzt nicht mehr.", 17)), u.button("Weiter", true) { finish() }))
    }
}
