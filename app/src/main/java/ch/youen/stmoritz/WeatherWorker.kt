package ch.youen.stmoritz

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Fetches the weather every 30 minutes, then updates the widget and the wallpaper. */
class WeatherWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        L.load(applicationContext); Prefs.upgrade(applicationContext)                  // also when the app itself is not opened after an update
        val f = runCatching { WeatherRepo.refresh(applicationContext) }.getOrNull()
        runCatching { WeatherRepo.refreshQuarters(applicationContext) }
        runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { WeatherRepo.refreshName(applicationContext) } }
        SceneBus.changed()
        runCatching { WeatherRepo.refreshLaunch(applicationContext) }
        runCatching { WeatherRepo.refreshIce(applicationContext) }
        runCatching { WeatherRepo.refreshStorm(applicationContext) }
        runCatching { WeatherRepo.refreshSnow(applicationContext) }
        ForecastWidget.updateAll(applicationContext)
        SceneBus.changed()
        return if (f != null) Result.success() else Result.retry()
    }

    companion object {
        private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<WeatherWorker>(30, TimeUnit.MINUTES).setConstraints(net).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("weather", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun runNow(ctx: Context) {
            val req = OneTimeWorkRequestBuilder<WeatherWorker>().setConstraints(net).build()
            WorkManager.getInstance(ctx).enqueueUniqueWork("weather-now", ExistingWorkPolicy.REPLACE, req)
        }
    }
}
