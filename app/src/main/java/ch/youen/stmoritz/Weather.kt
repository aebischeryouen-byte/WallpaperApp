package ch.youen.stmoritz

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume

/** Weather at one hour. */
data class Wx(
    val temp: Double, val code: Int, val cloud: Int, val precip: Double, val snow: Double,
    val wind: Double, val windDir: Double, val vis: Double,
    val depth: Double = -1.0,      // snow on the ground in m where the phone is; -1 if not known
)

class Forecast(
    val lat: Double, val lon: Double, val fetchedAt: Long,
    private val current: Wx, private val currentAt: Long,
    private val times: LongArray, private val hours: List<Wx>,
    private val sunrises: LongArray, private val sunsets: LongArray,
) {
    /** The last hour the forecast knows. */
    val until: Long get() = times.lastOrNull() ?: 0L

    /** The weather at time t: the current block near now, else the hour that t falls in. */
    fun at(t: Long): Wx {
        if (kotlin.math.abs(t - currentAt) < 45 * 60_000L && kotlin.math.abs(t - System.currentTimeMillis()) < 45 * 60_000L) return current
        var i = 0
        while (i + 1 < times.size && times[i + 1] <= t) i++
        return hours.getOrNull(i) ?: current
    }

    /** The hours alone, the ends of the hour blended: for a moment that lies between two of them. */
    fun hourly(t: Long): Wx {
        var i = 0; while (i + 1 < times.size && times[i + 1] <= t) i++
        val a = hours.getOrNull(i) ?: return current; val b = hours.getOrNull(i + 1) ?: return a
        val k = ((t - times[i]) / 3_600_000.0).coerceIn(0.0, 1.0); val n = if (k < .5) a else b
        fun mix(x: Double, y: Double) = x + (y - x) * k
        return Wx(mix(a.temp, b.temp), n.code, mix(a.cloud.toDouble(), b.cloud.toDouble()).toInt(), n.precip, n.snow, mix(a.wind, b.wind), n.windDir, mix(a.vis, b.vis), a.depth)
    }

    fun sunriseOn(dayStart: Long) = sunrises.firstOrNull { it in dayStart until dayStart + DAY }
    fun sunsetOn(dayStart: Long) = sunsets.firstOrNull { it in dayStart until dayStart + DAY }

    companion object {
        const val DAY = 86_400_000L

        fun parse(json: String, lat: Double, lon: Double, fetchedAt: Long): Forecast? = try {
            val o = JSONObject(json)
            val h = o.getJSONObject("hourly")
            val t = h.getJSONArray("time")
            fun arr(k: String) = h.optJSONArray(k)
            val temp = arr("temperature_2m"); val code = arr("weather_code"); val cloud = arr("cloud_cover")
            val pr = arr("precipitation"); val sn = arr("snowfall"); val ws = arr("wind_speed_10m")
            val wd = arr("wind_direction_10m"); val vis = arr("visibility"); val dep = arr("snow_depth")
            val times = LongArray(t.length()) { t.getLong(it) * 1000 }
            val hours = List(t.length()) { i ->
                Wx(temp?.optDouble(i, 0.0) ?: 0.0, code?.optInt(i, 0) ?: 0, cloud?.optInt(i, 0) ?: 0,
                    pr?.optDouble(i, 0.0) ?: 0.0, sn?.optDouble(i, 0.0) ?: 0.0, ws?.optDouble(i, 0.0) ?: 0.0,
                    wd?.optDouble(i, 0.0) ?: 0.0, vis?.optDouble(i, 20000.0) ?: 20000.0, if (dep == null || dep.isNull(i)) -1.0 else dep.optDouble(i, -1.0))
            }
            val c = o.getJSONObject("current")
            val cAt = c.getLong("time") * 1000
            var near = 0
            while (near + 1 < times.size && times[near + 1] <= cAt) near++
            val current = Wx(c.optDouble("temperature_2m", 0.0), c.optInt("weather_code", 0), c.optInt("cloud_cover", 0),
                c.optDouble("precipitation", 0.0), c.optDouble("snowfall", 0.0), c.optDouble("wind_speed_10m", 0.0),
                c.optDouble("wind_direction_10m", 0.0), hours.getOrNull(near)?.vis ?: 20000.0, if (c.isNull("snow_depth")) hours.getOrNull(near)?.depth ?: -1.0 else c.optDouble("snow_depth", -1.0))
            val d = o.getJSONObject("daily")
            val sr = d.getJSONArray("sunrise"); val ss = d.getJSONArray("sunset")
            Forecast(lat, lon, fetchedAt, current, cAt, times, hours,
                LongArray(sr.length()) { sr.getLong(it) * 1000 }, LongArray(ss.length()) { ss.getLong(it) * 1000 })
        } catch (e: Exception) { null }
    }
}

enum class SlotKind { NOW, HOUR, RISE, SET }
data class Slot(val time: Long, val kind: SlotKind, val wx: Wx, val label: String, val icon: String)

object WeatherRepo {
    const val ST_MORITZ_LAT = 46.4985
    const val ST_MORITZ_LON = 9.8384

    fun load(ctx: Context): Forecast? {
        val p = Prefs.of(ctx)
        val json = p.getString("wx_json", null) ?: return null
        return Forecast.parse(json, p.getFloat("wx_lat", 0f).toDouble(), p.getFloat("wx_lon", 0f).toDouble(), p.getLong("wx_at", 0))
    }

    /** Where the weather is taken: the phone's place, refreshed about once an hour. */
    suspend fun location(ctx: Context): Pair<Double, Double> {
        val p = Prefs.of(ctx)
        if (p.getBoolean("loc_manual", false)) return p.getFloat("loc_lat", 0f).toDouble() to p.getFloat("loc_lon", 0f).toDouble()
        val savedAt = p.getLong("loc_at", 0)
        val saved = if (savedAt > 0) p.getFloat("loc_lat", 0f).toDouble() to p.getFloat("loc_lon", 0f).toDouble() else null
        if (saved != null && System.currentTimeMillis() - savedAt < 55 * 60_000L) return saved
        val fix = findLocation(ctx)
        if (fix != null) {
            p.edit().putFloat("loc_lat", fix.latitude.toFloat()).putFloat("loc_lon", fix.longitude.toFloat())
                .putLong("loc_at", System.currentTimeMillis()).apply()
            return fix.latitude to fix.longitude
        }
        return saved ?: (ST_MORITZ_LAT to ST_MORITZ_LON)
    }

    @SuppressLint("MissingPermission")
    private suspend fun findLocation(ctx: Context): Location? {
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
        val last = lm.allProviders.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 60 * 60_000L) return last
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.allProviders.contains(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider != null) {
                val fresh = withTimeoutOrNull(15_000) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val cancel = CancellationSignal()
                        cont.invokeOnCancellation { cancel.cancel() }
                        runCatching { lm.getCurrentLocation(provider, cancel, ctx.mainExecutor) { cont.resume(it) } }
                            .onFailure { cont.resume(null) }
                    }
                }
                if (fresh != null) return fresh
            }
        }
        return last
    }

    suspend fun refresh(ctx: Context): Forecast? = withContext(Dispatchers.IO) {
        val (lat, lon) = location(ctx)
        val url = String.format(Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f" +
                "&current=temperature_2m,weather_code,cloud_cover,precipitation,snowfall,wind_speed_10m,wind_direction_10m,snow_depth" +
                "&hourly=temperature_2m,weather_code,cloud_cover,precipitation,snowfall,wind_speed_10m,wind_direction_10m,visibility,snow_depth" +
                "&daily=sunrise,sunset&timezone=auto&timeformat=unixtime&forecast_days=2", lat, lon)
        val con = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "StMoritzWallpaper/1.0 (Android)")
        }
        try {
            if (con.responseCode != 200) return@withContext null
            val body = con.inputStream.bufferedReader().readText()
            val now = System.currentTimeMillis()
            val f = Forecast.parse(body, lat, lon, now) ?: return@withContext null
            Prefs.of(ctx).edit().putString("wx_json", body).putFloat("wx_lat", lat.toFloat())
                .putFloat("wx_lon", lon.toFloat()).putLong("wx_at", now).apply()
            f
        } finally { con.disconnect() }
    }

    /** How far the picture is ahead of the weather. */
    const val AHEAD = 15 * 60_000L

    /** The forecast in quarters of an hour, on its own so that the rest goes on without it. */
    suspend fun refreshQuarters(ctx: Context) = withContext(Dispatchers.IO) {
        val p = Prefs.of(ctx); val lat = p.getFloat("wx_lat", ST_MORITZ_LAT.toFloat()); val lon = p.getFloat("wx_lon", ST_MORITZ_LON.toFloat())
        val body = get(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f", lat, lon) +
            "&minutely_15=temperature_2m,precipitation,snowfall,weather_code,wind_speed_10m,wind_direction_10m,visibility&timezone=auto&timeformat=unixtime&forecast_days=2") ?: return@withContext
        if (JSONObject(body).has("minutely_15")) p.edit().putString("q_json", body).putLong("q_at", System.currentTimeMillis()).apply()
    }

    private fun get(url: String): String? {
        val con = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 15_000; setRequestProperty("User-Agent", "PixelPanorama/1.0 (Android)") }
        return try { if (con.responseCode == 200) con.inputStream.bufferedReader().readText() else null } finally { con.disconnect() }
    }

    private var quarters: Pair<Long, JSONObject>? = null
    /** The weather a quarter of an hour from now, for the picture. */
    @Synchronized fun ahead(ctx: Context, f: Forecast, now: Long): Wx {
        val t = now + AHEAD; val h = f.hourly(t); val p = Prefs.of(ctx); val at = p.getLong("q_at", 0)
        if (now - at > 3 * 3_600_000L) return h
        return runCatching {
            if (quarters?.first != at) quarters = at to JSONObject(p.getString("q_json", "")!!).getJSONObject("minutely_15")
            val q = quarters!!.second; val times = q.getJSONArray("time"); val i = (0 until times.length()).minByOrNull { kotlin.math.abs(times.getLong(it) * 1000 - t) }!!
            if (kotlin.math.abs(times.getLong(i) * 1000 - t) > 20 * 60_000L) return h
            fun v(k: String, d: Double) = q.optJSONArray(k)?.let { if (it.isNull(i)) d else it.optDouble(i, d) } ?: d
            // the amounts are sums of a quarter of an hour, the picture reckons in hours
            Wx(v("temperature_2m", h.temp), v("weather_code", h.code.toDouble()).toInt(), h.cloud, v("precipitation", h.precip / 4) * 4, v("snowfall", h.snow / 4) * 4, v("wind_speed_10m", h.wind), v("wind_direction_10m", h.windDir), v("visibility", h.vis), h.depth)
        }.getOrDefault(h)
    }

    /** The next rocket launches of the world from Launch Library 2, only while the launch pad is shown. */
    suspend fun refreshLaunch(ctx: Context) = withContext(Dispatchers.IO) {
        if (Prefs.place(ctx) != Place.STARTPLATZ) return@withContext
        val p = Prefs.of(ctx); val now = System.currentTimeMillis(); val age = now - p.getLong("launch_asked", 0)
        val soon = launch(ctx, now)?.let { it.first - now < 100 * 60_000L } ?: false
        if (age < (if (soon) 20 * 60_000L else 3 * 3_600_000L)) return@withContext
        p.edit().putLong("launch_asked", now).apply()
        val list = JSONObject(get("https://ll.thespacedevs.com/2.2.0/launch/upcoming/?limit=12&mode=list") ?: return@withContext).getJSONArray("results"); val out = org.json.JSONArray()
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i); val status = o.optJSONObject("status")?.optInt("id") ?: 0
            if (status == 2 || status == 5) continue                                  // no fixed time yet, or on hold
            val t = runCatching { java.time.Instant.parse(o.getString("net")).toEpochMilli() }.getOrNull() ?: continue
            out.put(JSONObject().put("t", t).put("n", o.optString("name")))
        }
        p.edit().putString("launches", out.toString()).apply()
    }

    /** The launch the picture is about: the next one, or one that flew less than half an hour ago. */
    fun launch(ctx: Context, now: Long): Pair<Long, String>? = runCatching {
        val a = org.json.JSONArray(Prefs.of(ctx).getString("launches", "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> o.getLong("t") to o.getString("n") } }.filter { it.first > now - 30 * 60_000L }.minByOrNull { it.first }
    }.getOrNull()

    class Town(val name: String, val region: String, val lat: Double, val lon: Double)
    /** Towns by name, from the geocoder of Open-Meteo. Null without a connection. Not on the main thread. */
    fun search(text: String): List<Town>? = runCatching {
        val a = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=${L.lang}&name=" + java.net.URLEncoder.encode(text.trim(), "UTF-8")) ?: return null).optJSONArray("results") ?: return emptyList()
        (0 until a.length()).map { a.getJSONObject(it) }.map { Town(it.getString("name"), listOf(it.optString("admin1"), it.optString("country")).filter { s -> s.isNotEmpty() }.joinToString(", "), it.getDouble("latitude"), it.getDouble("longitude")) }
    }.getOrNull()

    /** The name of the town the weather is for, looked up by the phone itself when it has moved. */
    @Suppress("DEPRECATION")
    fun refreshName(ctx: Context) {
        val p = Prefs.of(ctx); if (p.getBoolean("loc_manual", false) || p.getLong("loc_at", 0) == 0L) return
        val lat = p.getFloat("loc_lat", 0f).toDouble(); val lon = p.getFloat("loc_lon", 0f).toDouble(); val key = String.format(Locale.US, "%.2f,%.2f", lat, lon)
        if (p.getString("loc_named", "") == key) return
        val a = android.location.Geocoder(ctx, L.locale).getFromLocation(lat, lon, 1)?.firstOrNull() ?: return
        p.edit().putString("loc_name", a.locality ?: a.subAdminArea ?: a.adminArea ?: return).putString("loc_named", key).apply()
    }
    fun townName(ctx: Context): String { val p = Prefs.of(ctx); return if (p.getLong("loc_at", 0) == 0L) "St. Moritz" else p.getString("loc_name", null) ?: L.t("deinen Standort") }

    fun words(code: Int) = L.t(when (code) {
        0 -> "klar"; 1 -> "fast klar"; 2 -> "leicht bewölkt"; 3 -> "bedeckt"; 45, 48 -> "Nebel"
        in 51..57 -> "Nieselregen"; in 61..67 -> "Regen"; in 71..77 -> "Schneefall"; in 80..82 -> "Regenschauer"; 85, 86 -> "Schneeschauer"
        in 95..99 -> "Gewitter"; else -> "bewölkt"
    })

    fun iconFor(wx: Wx, day: Boolean) = when (wx.code) {
        0, 1 -> if (day) "sun" else "moon"
        2 -> if (day) "pcloud" else "ncloud"
        3 -> "cloud"
        45, 48 -> "fog"
        in 51..67, in 80..82 -> "rain"
        in 71..77, 85, 86 -> "snow"
        in 95..99 -> "storm"
        else -> "cloud"
    }

    /** The next slots: now, every 3 hours, sunrise and sunset, on into tomorrow, so that there are always 6 while the forecast reaches. */
    fun nextSlots(f: Forecast, now: Long, count: Int = 6, step: Int = 3, sun: Boolean = true): List<Slot> {
        fun midnight(day: Int) = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, day); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val list = mutableListOf<Slot>()
        fun label(t: Long): String { val c = Calendar.getInstance().apply { timeInMillis = t }; return "%d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) }
        fun day(t: Long) = Astro.sun(t, f.lat, f.lon).alt > -0.8
        list += Slot(now, SlotKind.NOW, f.at(now), L.t("Jetzt"), iconFor(f.at(now), day(now)))
        for (d in 0..1) {
            for (h in 0..23 step step) {
                val t = midnight(d).apply { set(Calendar.HOUR_OF_DAY, h) }.timeInMillis
                if (t > now + 20 * 60_000L && t <= f.until) list += Slot(t, SlotKind.HOUR, f.at(t), label(t), iconFor(f.at(t), day(t)))
            }
            val start = midnight(d).timeInMillis
            if (sun) f.sunriseOn(start)?.let { if (it > now) list += Slot(it, SlotKind.RISE, f.at(it), label(it), "rise") }
            if (sun) f.sunsetOn(start)?.let { if (it > now) list += Slot(it, SlotKind.SET, f.at(it), label(it), "set") }
        }
        return list.sortedBy { it.time }.take(count)
    }

    /**
     * Ice on Lake St. Moritz and on the invented lake where the phone is, estimated twice a day from the real daily mean
     * temperatures there (last 92 days, Open-Meteo). A lake first has to give off heat, then ice grows by Stefan's law
     * and melts on warm days. No official source publishes the ice state as data.
     */
    suspend fun refreshIce(ctx: Context) = withContext(Dispatchers.IO) {
        val p = Prefs.of(ctx)
        val lat = p.getFloat("wx_lat", ST_MORITZ_LAT.toFloat()); val lon = p.getFloat("wx_lon", ST_MORITZ_LON.toFloat())
        val moved = !p.contains("ice_here_cm") || kotlin.math.abs(lat - p.getFloat("ice_lat", 0f)) > .15f || kotlin.math.abs(lon - p.getFloat("ice_lon", 0f)) > .2f
        if (!moved && System.currentTimeMillis() - p.getLong("ice_at", 0) < 12 * 3_600_000L) return@withContext
        fun means(la: Double, lo: Double): List<Double?>? {
            val url = String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f", la, lo) + "&daily=temperature_2m_mean&past_days=92&forecast_days=1&timezone=auto"
            val con = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 15_000 }
            try {
                if (con.responseCode != 200) return null
                val t = JSONObject(con.inputStream.bufferedReader().readText()).getJSONObject("daily").getJSONArray("temperature_2m_mean")
                return List(t.length()) { if (t.isNull(it)) null else t.getDouble(it) }
            } finally { con.disconnect() }
        }
        // the big lake needs more cold days before it freezes than the small one
        val big = means(ST_MORITZ_LAT, ST_MORITZ_LON) ?: return@withContext
        val small = means(lat.toDouble(), lon.toDouble()) ?: return@withContext
        p.edit().putFloat("ice_cm", Ice.grow(big, 80.0).toFloat()).putFloat("ice_here_cm", Ice.grow(small, 40.0).toFloat())
            .putFloat("ice_lat", lat).putFloat("ice_lon", lon).putLong("ice_at", System.currentTimeMillis()).apply()
    }

    /** The NOAA geomagnetic storm level now (G0 to G5), for the aurora. */
    suspend fun refreshStorm(ctx: Context) = withContext(Dispatchers.IO) {
        val con = (URL("https://services.swpc.noaa.gov/products/noaa-scales.json").openConnection() as HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 15_000 }
        try {
            if (con.responseCode != 200) return@withContext
            val g = JSONObject(con.inputStream.bufferedReader().readText()).optJSONObject("0")?.optJSONObject("G")?.optString("Scale")?.toIntOrNull() ?: 0
            Prefs.of(ctx).edit().putInt("storm_g", g).apply()
        } finally { con.disconnect() }
    }

    /** Where snow can lie: the number of the place, its latitude and longitude. */
    private val SNOWY = listOf(Triple(0, 46.4985, 9.8384), Triple(1, 55.6798, 12.5907), Triple(2, 44.1067, 9.7290), Triple(3, 46.8065, 7.1630)) +
        Spots.list.mapIndexed { i, s -> Triple(Place.PREIKESTOLEN + i, s.lat, s.lon) }.filter { !it.second.isNaN() }

    /** Real snow depth (m) at each place of the wallpaper, from Open-Meteo, every 3 hours. */
    suspend fun refreshSnow(ctx: Context) = withContext(Dispatchers.IO) {
        val p = Prefs.of(ctx)
        if (System.currentTimeMillis() - p.getLong("snow_at", 0) < 3 * 3_600_000L && p.getInt("snow_n", 0) == SNOWY.size) return@withContext
        val e = p.edit(); var n = 0
        for (part in SNOWY.chunked(20)) {
            val arr = org.json.JSONArray(get("https://api.open-meteo.com/v1/forecast?latitude=" + part.joinToString(",") { it.second.toString() } + "&longitude=" + part.joinToString(",") { it.third.toString() } + "&current=snow_depth") ?: continue)
            for (i in 0 until arr.length()) { val cur = arr.getJSONObject(i).optJSONObject("current") ?: continue; if (!cur.isNull("snow_depth")) e.putFloat("snow_${part[i].first}", cur.getDouble("snow_depth").toFloat()) }
            n += part.size
        }
        if (n == SNOWY.size) e.putLong("snow_at", System.currentTimeMillis()).putInt("snow_n", n)
        e.apply()
    }

    /** Snow depth in m at a place, or -1 if not known yet. The invented lake has the snow of the place where the phone is. */
    fun snowDepth(ctx: Context, at: Int, here: Wx?): Double {
        if (at == Place.BERGSEE) return here?.depth ?: -1.0
        val p = Prefs.of(ctx); val place = if (at == Place.ST_MORITZ_LAKE) Place.ST_MORITZ else at
        return if (!p.contains("snow_$place")) -1.0 else p.getFloat("snow_$place", 0f).toDouble()
    }

    /** Estimated ice in cm on the lake of a place, or -1 if not known yet. */
    fun iceCm(ctx: Context, at: Int): Double { val k = if (at == Place.BERGSEE) "ice_here_cm" else "ice_cm"; val p = Prefs.of(ctx); return if (p.getLong("ice_at", 0) == 0L || !p.contains(k)) -1.0 else p.getFloat(k, 0f).toDouble() }
}
