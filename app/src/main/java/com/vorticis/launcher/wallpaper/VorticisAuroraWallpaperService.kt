package com.vorticis.launcher.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Papel de parede animado nativo (Live Wallpaper) integrado ao Vorticis Launcher:
 * - Fundo escuro AMOLED profundo para economizar bateria em telas Samsung Dynamic AMOLED 2X
 * - Ondas Aurora/Vórtice fluidas com suporte a taxa de atualização de até 120Hz
 * - Pausa 100% da renderização quando não está visível (consumo zero em segundo plano)
 * - Responde a paralaxe de páginas e toques na tela inicial
 */
class VorticisAuroraWallpaperService : WallpaperService() {

    private data class TouchRipple(
        val x: Float,
        val y: Float,
        val createdAtMs: Long
    )

    override fun onCreateEngine(): Engine = AuroraEngine()

    private inner class AuroraEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var widthPx = 1080f
        private var heightPx = 2400f
        private var xOffset = 0.5f
        private var frameIntervalMs = 8L // ~120fps em telas 120Hz

        private val ripples = ArrayList<TouchRipple>(8)

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val wavePath = Path()

        private val drawRunner = Runnable { drawFrame() }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)
            val refreshRate = runCatching {
                @Suppress("DEPRECATION")
                val wm = getSystemService(WINDOW_SERVICE) as android.view.WindowManager
                @Suppress("DEPRECATION")
                wm.defaultDisplay.refreshRate
            }.getOrDefault(60f).coerceIn(60f, 120f)
            frameIntervalMs = (1000f / refreshRate).toLong().coerceIn(8L, 16L)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                handler.removeCallbacks(drawRunner)
                handler.post(drawRunner)
            } else {
                handler.removeCallbacks(drawRunner)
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
            bgPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                heightPx,
                intArrayOf(
                    Color.rgb(3, 6, 18),
                    Color.rgb(8, 15, 38),
                    Color.rgb(2, 4, 10)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunner)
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
            synchronized(ripples) {
                if (ripples.size >= 6) {
                    ripples.removeAt(0)
                }
                ripples.add(TouchRipple(x, y, SystemClock.uptimeMillis()))
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockHardwareCanvas() ?: holder.lockCanvas()
                if (canvas != null) {
                    renderAurora(canvas)
                }
            } catch (_: Throwable) {
                // Evita crash caso a surface seja liberada durante transição
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }

            handler.removeCallbacks(drawRunner)
            if (visible) {
                handler.postDelayed(drawRunner, frameIntervalMs)
            }
        }

        private fun renderAurora(canvas: Canvas) {
            val nowMs = SystemClock.uptimeMillis()
            val t = nowMs / 1000f
            val parallaxShift = (xOffset - 0.5f) * widthPx * 0.35f

            // Fundo AMOLED escuro
            canvas.drawRect(0f, 0f, widthPx, heightPx, bgPaint)

            // Orbe luminoso Azul Royal Vorticis
            val orb1X = widthPx * 0.32f + cos(t * 0.45f) * widthPx * 0.18f - parallaxShift
            val orb1Y = heightPx * 0.28f + sin(t * 0.35f) * heightPx * 0.08f
            val orb1Radius = widthPx * 0.62f
            orbPaint.shader = RadialGradient(
                orb1X,
                orb1Y,
                orb1Radius,
                intArrayOf(
                    Color.argb(96, 29, 78, 216),
                    Color.argb(38, 18, 53, 122),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(orb1X, orb1Y, orb1Radius, orbPaint)

            // Orbe luminoso Laranja Vorticis
            val orb2X = widthPx * 0.72f + sin(t * 0.38f) * widthPx * 0.16f - parallaxShift * 0.7f
            val orb2Y = heightPx * 0.62f + cos(t * 0.30f) * heightPx * 0.10f
            val orb2Radius = widthPx * 0.68f
            orbPaint.shader = RadialGradient(
                orb2X,
                orb2Y,
                orb2Radius,
                intArrayOf(
                    Color.argb(90, 249, 115, 22),
                    Color.argb(32, 194, 65, 12),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(orb2X, orb2Y, orb2Radius, orbPaint)

            // Ondas fluidas harmônicas em Azul & Laranja
            for (layer in 0 until 3) {
                wavePath.reset()
                val baseY = heightPx * (0.36f + layer * 0.14f)
                val amp = heightPx * (0.035f + layer * 0.012f)
                val phase = t * (0.8f + layer * 0.25f) + layer * 1.3f
                wavePaint.color = when (layer) {
                    0 -> Color.argb(78, 59, 130, 246)
                    1 -> Color.argb(70, 249, 115, 22)
                    else -> Color.argb(52, 29, 78, 216)
                }

                val steps = 24
                for (i in 0..steps) {
                    val ratio = i.toFloat() / steps
                    val x = ratio * widthPx
                    val y = baseY +
                        sin(ratio * 4.5f + phase - xOffset * 2.2f) * amp +
                        cos(ratio * 2.3f - phase * 0.7f) * (amp * 0.45f)
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }
                canvas.drawPath(wavePath, wavePaint)
            }

            // Ondas de toque interativas em Laranja & Azul
            synchronized(ripples) {
                val iterator = ripples.iterator()
                while (iterator.hasNext()) {
                    val ripple = iterator.next()
                    val age = (nowMs - ripple.createdAtMs) / 900f
                    if (age >= 1f) {
                        iterator.remove()
                    } else {
                        val alpha = ((1f - age) * 160f).toInt().coerceIn(0, 255)
                        val radius = 24f + age * (widthPx * 0.35f)
                        ripplePaint.color = Color.argb(alpha, 249, 115, 22)
                        canvas.drawCircle(ripple.x, ripple.y, radius, ripplePaint)
                    }
                }
            }
        }
    }
}
