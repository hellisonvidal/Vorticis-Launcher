package com.vorticis.launcher.wallpaper

import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.vorticis.launcher.VorticisApp
import com.vorticis.launcher.model.LiveWallpaperPreset
import com.vorticis.launcher.model.WallpaperSpeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Serviço nativo de Live Wallpaper sincronizado diretamente ao pulso de hardware VSYNC (Choreographer)
 * para fluidez perfeita em telas 60Hz (16.67ms exatos por quadro, sem deriva de timer) e 120Hz.
 * Renderiza qualquer um dos 6 temas animados escolhidos pelo usuário no Vorticis Launcher.
 */
class VorticisAuroraWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = VorticisVsyncEngine()

    private inner class VorticisVsyncEngine : Engine(), Choreographer.FrameCallback {
        private val choreographer = Choreographer.getInstance()
        private val renderer = VorticisWallpaperRenderer()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private var visible = false
        private var widthPx = 1080f
        private var heightPx = 2400f
        private var xOffset = 0.5f

        @Volatile
        private var activePreset: LiveWallpaperPreset = LiveWallpaperPreset.AURORA_VORTICIS

        @Volatile
        private var activeSpeed: WallpaperSpeed = WallpaperSpeed.NORMAL

        private val ripples = ArrayList<VorticisWallpaperRenderer.TouchRipple>(6)
        private val ripplesSnapshot = ArrayList<VorticisWallpaperRenderer.TouchRipple>(6)

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)

            val app = applicationContext as? VorticisApp
            if (app != null) {
                scope.launch {
                    app.preferencesRepository.preferencesFlow.collect { prefs ->
                        activePreset = if (prefs.activeWallpaperPreset == LiveWallpaperPreset.SYSTEM_WALLPAPER) {
                            LiveWallpaperPreset.AURORA_VORTICIS
                        } else {
                            prefs.activeWallpaperPreset
                        }
                        activeSpeed = prefs.wallpaperSpeed
                    }
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            choreographer.removeFrameCallback(this)
            if (visible) {
                choreographer.postFrameCallback(this)
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            widthPx = width.toFloat().coerceAtLeast(1f)
            heightPx = height.toFloat().coerceAtLeast(1f)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            choreographer.removeFrameCallback(this)
        }

        override fun onDestroy() {
            visible = false
            choreographer.removeFrameCallback(this)
            scope.cancel()
            super.onDestroy()
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            this.xOffset = xOffset
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                spawnRipple(event.x, event.y)
            }
        }

        override fun onCommand(
            action: String?,
            x: Int,
            y: Int,
            z: Int,
            extras: Bundle?,
            resultRequested: Boolean
        ): Bundle? {
            if (action == "android.wallpaper.tap") {
                spawnRipple(x.toFloat(), y.toFloat())
            }
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        private fun spawnRipple(x: Float, y: Float) {
            val nowSec = SystemClock.uptimeMillis() / 1000f
            synchronized(ripples) {
                if (ripples.size >= 6) ripples.removeAt(0)
                ripples.add(VorticisWallpaperRenderer.TouchRipple(x, y, nowSec))
            }
        }

        override fun doFrame(frameTimeNanos: Long) {
            if (!visible) return
            val timeSec = frameTimeNanos / 1_000_000_000f
            drawVsyncFrame(timeSec)
            if (visible) {
                choreographer.postFrameCallback(this)
            }
        }

        private fun drawVsyncFrame(timeSec: Float) {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockHardwareCanvas() ?: holder.lockCanvas()
                if (canvas != null) {
                    synchronized(ripples) {
                        ripples.removeAll { (timeSec - it.createdAtSec) > 0.9f }
                        ripplesSnapshot.clear()
                        ripplesSnapshot.addAll(ripples)
                    }
                    renderer.render(
                        canvas = canvas,
                        width = widthPx,
                        height = heightPx,
                        preset = activePreset,
                        timeSec = timeSec,
                        speedMultiplier = activeSpeed.multiplier,
                        xOffset = xOffset,
                        ripples = ripplesSnapshot
                    )
                }
            } catch (_: Throwable) {
                // Surface liberada durante transição
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }
}
