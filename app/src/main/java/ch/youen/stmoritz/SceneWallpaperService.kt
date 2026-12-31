package ch.youen.stmoritz

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat

class SceneWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = SceneEngine()

    inner class SceneEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val renderer = SceneRenderer(this@SceneWallpaperService, SceneBus.wall) { if (!live()) schedule(0) }
        private var visible = false
        private val power by lazy { getSystemService(PowerManager::class.java) }
        private val frame = Runnable { drawFrame() }
        private val onBus: () -> Unit = { handler.post { renderer.reloadForecast(); schedule(0) } }
        private val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { schedule(0) }
        }

        private fun live(): Boolean = when (Prefs.mode(this@SceneWallpaperService)) {
            Prefs.MODE_LIVE -> true
            Prefs.MODE_STATIC -> false
            else -> !(power?.isPowerSaveMode ?: false)
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            L.load(this@SceneWallpaperService)
            setTouchEventsEnabled(false)
            SceneBus.listen(onBus)
            ContextCompat.registerReceiver(this@SceneWallpaperService, powerReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
            WeatherWorker.schedule(this@SceneWallpaperService)
        }

        override fun onDestroy() {
            super.onDestroy()
            handler.removeCallbacks(frame)
            SceneBus.forget(onBus)
            runCatching { unregisterReceiver(powerReceiver) }
            renderer.release()
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) {
                val at = Prefs.of(this@SceneWallpaperService).getLong("wx_at", 0)
                if (System.currentTimeMillis() - at > 30 * 60_000L) WeatherWorker.runNow(this@SceneWallpaperService)
                schedule(0)
            } else handler.removeCallbacks(frame)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            renderer.setSize(width, height)
            schedule(0)
        }

        override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: android.os.Bundle?, resultRequested: Boolean): android.os.Bundle? {
            if (action == android.app.WallpaperManager.COMMAND_TAP && live()) { renderer.tap(x.toFloat(), y.toFloat(), System.currentTimeMillis()); schedule(0) }
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPixels: Int, yPixels: Int) {
            renderer.xOffset = xOffset
            if (!live()) schedule(0)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            visible = false; handler.removeCallbacks(frame)
            super.onSurfaceDestroyed(holder)
        }

        private fun schedule(delay: Long) {
            handler.removeCallbacks(frame)
            if (visible) handler.postDelayed(frame, delay)
        }

        private fun drawFrame() {
            if (!visible) return
            val now = System.currentTimeMillis()
            val isLive = live(); val t0 = System.nanoTime()
            var busy = false
            val holder = surfaceHolder
            val canvas = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: runCatching { holder.lockCanvas() }.getOrNull()
            if (canvas != null) {
                try { busy = renderer.draw(canvas, now, isLive) } finally { runCatching { holder.unlockCanvasAndPost(canvas) } }
            }
            if (isLive) SceneBus.wall.frame(t0)
            val next = when {
                isLive || busy -> (Prefs.frameMs(this@SceneWallpaperService) - (System.currentTimeMillis() - now)).coerceAtLeast(4)
                SceneBus.previewActive(now) -> SceneBus.previewUntil - now + 50
                else -> 60_000L - now % 60_000L + 200
            }
            schedule(next)
        }
    }
}
