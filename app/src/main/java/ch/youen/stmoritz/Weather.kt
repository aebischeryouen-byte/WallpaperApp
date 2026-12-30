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
)

class Forecast(
    val lat: Double, val lon: Double, val fetchedAt: Long,
    private val current: Wx, private val currentAt: Long,
    private val times: LongArray, private val hours: List<Wx>,
    private val sunrises: LongArray, private val sunsets: LongArray,
) {
    /** The weather at time t: the current block near now, else the hour that t falls in. */
    fun at(t: Long): Wx {
        if (kotlin.math.abs(t - currentAt) < 45 * 60_000L && kotlin.math.abs(t - System.currentTimeMillis()) < 45 * 60_000L) return current
        var i = 0
        while (i + 1 < times.size && times[i + 1] <= t) i++
        return hours.getOrNull(i) ?: current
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
            val wd = arr("wind_direction_10m"); val vis = arr("visibility")
            val times = LongArray(t.length()) { t.getLong(it) * 1000 }
            val hours = List(t.length()) { i ->
                Wx(temp?.optDouble(i, 0.0) ?: 0.0, code?.optInt(i, 0) ?: 0, cloud?.optInt(i, 0) ?: 0,
                    pr?.optDouble(i, 0.0) ?: 0.0, sn?.optDouble(i, 0.0) ?: 0.0, ws?.optDouble(i, 0.0) ?: 0.0,
                    wd?.optDouble(i, 0.0) ?: 0.0, vis?.optDouble(i, 20000.0) ?: 20000.0)
            }
            val c = o.getJSONObject("current")
            val cAt = c.getLong("time") * 1000
            var near = 0
            while (near + 1 < times.size && times[near + 1] <= cAt) near++
            val current = Wx(c.optDouble("temperature_2m", 0.0), c.optInt("weather_code", 0), c.optInt("cloud_cover", 0),
                c.optDouble("precipitation", 0.0), c.optDouble("snowfall", 0.0), c.optDouble("wind_speed_10m", 0.0),
                c.optDouble("wind_direction_10m", 0.0), hours.getOrNull(near)?.vis ?: 20000.0)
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
            "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f" +
                "&current=temperature_2m,weather_code,cloud_cover,precipitation,snowfall,wind_speed_10m,wind_direction_10m" +
                "&hourly=temperature_2m,weather_code,cloud_cover,precipitation,snowfall,wind_speed_10m,wind_direction_10m,visibility" +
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

    /** Today's slots: now, every 3 hours, sunrise and sunset; at most 6. */
    fun todaySlots(f: Forecast, now: Long): List<Slot> {
        val cal = Calendar.getInstance().apply { timeInMillis = now; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val dayStart = cal.timeInMillis
        val list = mutableListOf<Slot>()
        fun label(t: Long): String { val c = Calendar.getInstance().apply { timeInMillis = t }; return "%d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) }
        fun day(t: Long) = Astro.sun(t, f.lat, f.lon).alt > -0.8
        list += Slot(now, SlotKind.NOW, f.at(now), "Jetzt", iconFor(f.at(now), day(now)))
        for (h in 0..21 step 3) {
            val t = dayStart + h * 3_600_000L
            if (t > now + 20 * 60_000L) list += Slot(t, SlotKind.HOUR, f.at(t), label(t), iconFor(f.at(t), day(t)))
        }
        f.sunriseOn(dayStart)?.let { if (it > now) list += Slot(it, SlotKind.RISE, f.at(it), label(it), "rise") }
        f.sunsetOn(dayStart)?.let { if (it > now) list += Slot(it, SlotKind.SET, f.at(it), label(it), "set") }
        return list.sortedBy { it.time }.take(6)
    }

    /**
     * Ice on Lake St. Moritz, estimated once a day from the real daily mean temperatures there
     * (last 92 days, Open-Meteo). The lake first has to give off heat, then ice grows by Stefan's law
     * and melts on warm days. No official source publishes the ice state as data.
     */
    suspend fun refreshIce(ctx: Context) = withContext(Dispatchers.IO) {
        val p = Prefs.of(ctx)
        if (System.currentTimeMillis() - p.getLong("ice_at", 0) < 12 * 3_600_000L) return@withContext
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$ST_MORITZ_LAT&longitude=$ST_MORITZ_LON" +
            "&daily=temperature_2m_mean&past_days=92&forecast_days=1&timezone=Europe%2FZurich"
        val con = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 15_000 }
        try {
            if (con.responseCode != 200) return@withContext
            val temps = JSONObject(con.inputStream.bufferedReader().readText()).getJSONObject("daily").getJSONArray("temperature_2m_mean")
            var cold = 0.0; var ice = 0.0
            for (i in 0 until temps.length()) {
                if (temps.isNull(i)) continue
                val t = temps.getDouble(i)
                if (ice <= 0) {
                    cold = if (t < 0) cold - t else maxOf(0.0, cold - t * 0.5)
                    if (cold > 80 && t < 0) ice = 0.5
                } else {
                    ice = if (t < 0) kotlin.math.sqrt(ice * ice + 2.2 * 2.2 * -t) else maxOf(0.0, ice - 0.6 * t)
                    if (ice <= 0) cold = 40.0
                }
            }
            p.edit().putFloat("ice_cm", ice.toFloat()).putLong("ice_at", System.currentTimeMillis()).apply()
        } finally { con.disconnect() }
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

    /** Real snow depth (m) at each place of the wallpaper, from Open-Meteo, every 3 hours. */
    val PLACE_LAT = doubleArrayOf(46.4985, 55.6798, 44.1067, 46.8065); val PLACE_LON = doubleArrayOf(9.8384, 12.5907, 9.7290, 7.1630)
    suspend fun refreshSnow(ctx: Context) = withContext(Dispatchers.IO) {
        val p = Prefs.of(ctx)
        if (System.currentTimeMillis() - p.getLong("snow_at", 0) < 3 * 3_600_000L) return@withContext
        val url = "https://api.open-meteo.com/v1/forecast?latitude=" + PLACE_LAT.joinToString(",") + "&longitude=" + PLACE_LON.joinToString(",") + "&current=snow_depth"
        val con = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 15_000 }
        try {
            if (con.responseCode != 200) return@withContext
            val arr = org.json.JSONArray(con.inputStream.bufferedReader().readText())
            val e = p.edit()
            for (i in 0 until arr.length()) {
                val cur = arr.getJSONObject(i).optJSONObject("current") ?: continue
                if (!cur.isNull("snow_depth")) e.putFloat("snow_$i", cur.getDouble("snow_depth").toFloat())
            }
            e.putLong("snow_at", System.currentTimeMillis()).apply()
        } finally { con.disconnect() }
    }

    /** Snow depth in m at a place, or -1 if not known yet. */
    fun snowDepth(ctx: Context, at: Int): Double = Prefs.of(ctx).let { val place = if (at == Place.ST_MORITZ_LAKE) Place.ST_MORITZ else at; if (it.getLong("snow_at", 0) == 0L || !it.contains("snow_$place")) -1.0 else it.getFloat("snow_$place", 0f).toDouble() }

    /** Estimated ice in cm, or -1 if not known yet. */
    fun iceCm(ctx: Context): Double = Prefs.of(ctx).let { if (it.getLong("ice_at", 0) == 0L) -1.0 else it.getFloat("ice_cm", 0f).toDouble() }
}
