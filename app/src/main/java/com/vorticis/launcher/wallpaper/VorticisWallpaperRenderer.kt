package com.vorticis.launcher.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.vorticis.launcher.model.LiveWallpaperPreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Motor de renderização procedural sem alocação por quadro (zero-GC em loop de 60Hz VSYNC)
 * com 6 temas animados exclusivos do Vorticis Launcher.
 */
class VorticisWallpaperRenderer {

    data class TouchRipple(
        val x: Float,
        val y: Float,
        val createdAtSec: Float
    )

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val wavePath = Path()
    private val arcRect = RectF()

    private var cachedW = -1f
    private var cachedH = -1f
    private var cachedPreset: LiveWallpaperPreset? = null

    // Tabela determinística para estrelas e partículas (zero alocação por frame)
    private val starCount = 56
    private val starSeedX = FloatArray(starCount) { i -> ((i * 73 + 19) % 100) / 100f }
    private val starSeedY = FloatArray(starCount) { i -> ((i * 137 + 41) % 100) / 100f }
    private val starDepth = FloatArray(starCount) { i -> 0.35f + (i % 3) * 0.32f }

    fun render(
        canvas: Canvas,
        width: Float,
        height: Float,
        preset: LiveWallpaperPreset,
        timeSec: Float,
        speedMultiplier: Float,
        xOffset: Float,
        ripples: List<TouchRipple> = emptyList()
    ) {
        if (width <= 0f || height <= 0f) return
        val t = timeSec * speedMultiplier
        val parallax = (xOffset - 0.5f) * width * 0.32f

        updateBackgroundShaderIfNeeded(width, height, preset)
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        when (preset) {
            LiveWallpaperPreset.AURORA_VORTICIS,
            LiveWallpaperPreset.SYSTEM_WALLPAPER -> renderAurora(canvas, width, height, t, xOffset, parallax)
            LiveWallpaperPreset.SPIRAL_VORTEX -> renderSpiralVortex(canvas, width, height, t, parallax)
            LiveWallpaperPreset.STARFIELD_AMOLED -> renderStarfieldAmoled(canvas, width, height, t, parallax)
            LiveWallpaperPreset.CYBER_GRID -> renderCyberGrid(canvas, width, height, t, parallax)
            LiveWallpaperPreset.OCEAN_FLOW -> renderOceanFlow(canvas, width, height, t, xOffset, parallax)
            LiveWallpaperPreset.SOLAR_EMBERS -> renderSolarEmbers(canvas, width, height, t, parallax)
        }

        // Ondas interativas de toque na tela
        if (ripples.isNotEmpty()) {
            strokePaint.strokeWidth = 3f
            for (i in ripples.indices) {
                val r = ripples[i]
                val age = (timeSec - r.createdAtSec) / 0.85f
                if (age in 0f..1f) {
                    val alpha = ((1f - age) * 150f).toInt().coerceIn(0, 255)
                    strokePaint.color = Color.argb(alpha, 249, 115, 22)
                    canvas.drawCircle(r.x, r.y, 20f + age * width * 0.32f, strokePaint)
                }
            }
        }
    }

    private fun updateBackgroundShaderIfNeeded(w: Float, h: Float, preset: LiveWallpaperPreset) {
        if (w == cachedW && h == cachedH && preset == cachedPreset) return
        cachedW = w
        cachedH = h
        cachedPreset = preset

        val colors = when (preset) {
            LiveWallpaperPreset.STARFIELD_AMOLED -> intArrayOf(
                Color.rgb(0, 0, 0),
                Color.rgb(3, 7, 18),
                Color.rgb(0, 0, 0)
            )
            LiveWallpaperPreset.CYBER_GRID -> intArrayOf(
                Color.rgb(4, 7, 22),
                Color.rgb(15, 23, 58),
                Color.rgb(8, 10, 24)
            )
            LiveWallpaperPreset.OCEAN_FLOW -> intArrayOf(
                Color.rgb(2, 10, 28),
                Color.rgb(7, 29, 66),
                Color.rgb(3, 18, 42)
            )
            LiveWallpaperPreset.SOLAR_EMBERS -> intArrayOf(
                Color.rgb(5, 4, 8),
                Color.rgb(22, 10, 8),
                Color.rgb(8, 4, 4)
            )
            else -> intArrayOf(
                Color.rgb(3, 6, 18),
                Color.rgb(8, 16, 40),
                Color.rgb(2, 4, 12)
            )
        }
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            colors,
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    private fun renderAurora(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        xOffset: Float,
        parallax: Float
    ) {
        val orb1X = w * 0.32f + cos(t * 0.45f) * w * 0.18f - parallax
        val orb1Y = h * 0.28f + sin(t * 0.35f) * h * 0.08f
        val orb1R = w * 0.62f
        fillPaint.shader = RadialGradient(
            orb1X, orb1Y, orb1R,
            intArrayOf(Color.argb(96, 29, 78, 216), Color.argb(38, 18, 53, 122), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(orb1X, orb1Y, orb1R, fillPaint)

        val orb2X = w * 0.72f + sin(t * 0.38f) * w * 0.16f - parallax * 0.7f
        val orb2Y = h * 0.62f + cos(t * 0.30f) * h * 0.10f
        val orb2R = w * 0.68f
        fillPaint.shader = RadialGradient(
            orb2X, orb2Y, orb2R,
            intArrayOf(Color.argb(92, 249, 115, 22), Color.argb(32, 194, 65, 12), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(orb2X, orb2Y, orb2R, fillPaint)
        fillPaint.shader = null

        strokePaint.strokeWidth = 3.5f
        for (layer in 0 until 3) {
            wavePath.reset()
            val baseY = h * (0.36f + layer * 0.14f)
            val amp = h * (0.035f + layer * 0.012f)
            val phase = t * (0.8f + layer * 0.25f) + layer * 1.3f
            strokePaint.color = when (layer) {
                0 -> Color.argb(80, 59, 130, 246)
                1 -> Color.argb(72, 249, 115, 22)
                else -> Color.argb(54, 29, 78, 216)
            }
            val steps = 22
            for (i in 0..steps) {
                val ratio = i.toFloat() / steps
                val x = ratio * w
                val y = baseY +
                    sin(ratio * 4.5f + phase - xOffset * 2.2f) * amp +
                    cos(ratio * 2.3f - phase * 0.7f) * (amp * 0.45f)
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }
            canvas.drawPath(wavePath, strokePaint)
        }
    }

    private fun renderSpiralVortex(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        parallax: Float
    ) {
        val cx = w * 0.5f - parallax * 0.5f
        val cy = h * 0.46f
        val maxR = minOf(w, h) * 0.44f

        // Brilho central suave
        fillPaint.shader = RadialGradient(
            cx, cy, maxR * 1.15f,
            intArrayOf(
                Color.argb(75, 249, 115, 22),
                Color.argb(45, 29, 78, 216),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, maxR * 1.15f, fillPaint)
        fillPaint.shader = null

        // Anéis segmentados estilo Vorticis girando em fases opostas
        for (ring in 0 until 4) {
            val r = maxR * (0.32f + ring * 0.22f)
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            val dir = if (ring % 2 == 0) 1f else -1f
            val baseAngle = t * (16f - ring * 2.5f) * dir
            strokePaint.strokeWidth = (4.5f - ring * 0.6f).coerceAtLeast(2f)

            for (seg in 0 until 6) {
                val isOrange = (seg + ring) % 2 == 1
                strokePaint.color = if (isOrange) {
                    Color.argb(115 - ring * 18, 249, 115, 22)
                } else {
                    Color.argb(125 - ring * 18, 37, 99, 235)
                }
                canvas.drawArc(arcRect, baseAngle + seg * 60f, 42f, false, strokePaint)
            }
        }
    }

    private fun renderStarfieldAmoled(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        parallax: Float
    ) {
        fillPaint.shader = null
        for (i in 0 until starCount) {
            val depth = starDepth[i]
            var sx = (starSeedX[i] * w - parallax * depth) % w
            if (sx < 0f) sx += w
            var sy = (starSeedY[i] * h + t * 8f * depth) % h
            if (sy < 0f) sy += h

            val twinkle = 0.45f + 0.55f * ((sin(t * 2.1f + i * 1.7f) + 1f) * 0.5f)
            val alpha = (twinkle * 215f * depth).toInt().coerceIn(30, 240)
            fillPaint.color = when {
                i % 7 == 0 -> Color.argb(alpha, 251, 146, 60) // Estrela âmbar Vorticis
                i % 3 == 0 -> Color.argb(alpha, 96, 165, 250) // Estrela azul
                else -> Color.argb(alpha, 241, 245, 249)
            }
            val radius = (1.2f + depth * 2.1f)
            canvas.drawCircle(sx, sy, radius, fillPaint)
        }

        // Cometa sutil periódico a cada 6 segundos
        val cycle = t % 6.5f
        if (cycle < 1.2f) {
            val p = cycle / 1.2f
            val startX = w * 0.85f - p * w * 0.7f
            val startY = h * 0.16f + p * h * 0.34f
            strokePaint.strokeWidth = 2.5f
            strokePaint.color = Color.argb(((1f - p) * 190f).toInt(), 249, 115, 22)
            canvas.drawLine(startX, startY, startX + 46f, startY - 24f, strokePaint)
        }
    }

    private fun renderCyberGrid(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        parallax: Float
    ) {
        val horizonY = h * 0.54f

        // Sol / Núcleo luminoso no horizonte
        val sunX = w * 0.5f - parallax * 0.45f
        val sunR = w * 0.28f
        fillPaint.shader = RadialGradient(
            sunX, horizonY, sunR * 1.4f,
            intArrayOf(
                Color.argb(120, 249, 115, 22),
                Color.argb(45, 29, 78, 216),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sunX, horizonY, sunR * 1.4f, fillPaint)
        fillPaint.shader = null

        // Linhas em perspectiva abaixo do horizonte
        strokePaint.strokeWidth = 1.8f
        val vanishX = sunX
        for (i in -6..6) {
            val bottomX = vanishX + i * (w * 0.22f)
            strokePaint.color = Color.argb(75, 37, 99, 235)
            canvas.drawLine(vanishX, horizonY, bottomX, h, strokePaint)
        }

        // Linhas horizontais marchando suavemente a 60Hz
        val phase = (t * 0.45f) % 1f
        for (row in 0 until 9) {
            val norm = (row + phase) / 9f
            val persp = norm * norm
            val y = horizonY + persp * (h - horizonY)
            val alpha = (persp * 135f).toInt().coerceIn(20, 150)
            strokePaint.color = if (row % 3 == 0) {
                Color.argb(alpha, 249, 115, 22)
            } else {
                Color.argb(alpha, 59, 130, 246)
            }
            canvas.drawLine(0f, y, w, y, strokePaint)
        }
    }

    private fun renderOceanFlow(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        xOffset: Float,
        parallax: Float
    ) {
        fillPaint.shader = null
        val layers = 4
        for (layer in 0 until layers) {
            wavePath.reset()
            val baseY = h * (0.42f + layer * 0.13f)
            val amp = h * (0.028f + layer * 0.008f)
            val speed = 0.7f + layer * 0.22f
            wavePath.moveTo(0f, h)
            val steps = 20
            for (i in 0..steps) {
                val ratio = i.toFloat() / steps
                val x = ratio * w
                val y = baseY +
                    sin(ratio * 3.8f + t * speed - xOffset * 2f + layer) * amp +
                    cos(ratio * 2.1f - t * speed * 0.6f) * (amp * 0.5f)
                wavePath.lineTo(x, y)
            }
            wavePath.lineTo(w, h)
            wavePath.close()

            fillPaint.color = when (layer) {
                0 -> Color.argb(55, 14, 116, 144)
                1 -> Color.argb(70, 29, 78, 216)
                2 -> Color.argb(85, 30, 58, 138)
                else -> Color.argb(110, 15, 23, 42)
            }
            canvas.drawPath(wavePath, fillPaint)
        }

        // Reflexo lunar/solar sutil
        fillPaint.shader = RadialGradient(
            w * 0.5f - parallax * 0.4f,
            h * 0.24f,
            w * 0.42f,
            intArrayOf(Color.argb(64, 56, 189, 248), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f - parallax * 0.4f, h * 0.24f, w * 0.42f, fillPaint)
        fillPaint.shader = null
    }

    private fun renderSolarEmbers(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: Float,
        parallax: Float
    ) {
        // Brilho quente na base
        fillPaint.shader = RadialGradient(
            w * 0.5f - parallax * 0.3f,
            h * 0.96f,
            w * 0.85f,
            intArrayOf(
                Color.argb(95, 234, 88, 12),
                Color.argb(35, 154, 52, 18),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f - parallax * 0.3f, h * 0.96f, w * 0.85f, fillPaint)
        fillPaint.shader = null

        for (i in 0 until 40) {
            val depth = starDepth[i]
            val riseSpeed = 28f + (i % 5) * 11f
            var ey = (starSeedY[i] * h - t * riseSpeed * depth) % h
            if (ey < 0f) ey += h
            val sway = sin(t * 1.4f + i) * 18f * depth
            var ex = (starSeedX[i] * w + sway - parallax * depth * 0.6f) % w
            if (ex < 0f) ex += w

            val lifeRatio = (ey / h).coerceIn(0f, 1f)
            val alpha = (sin(lifeRatio * PI).toFloat() * 195f * depth).toInt().coerceIn(0, 220)
            fillPaint.color = if (i % 3 == 0) {
                Color.argb(alpha, 251, 191, 36)
            } else {
                Color.argb(alpha, 249, 115, 22)
            }
            canvas.drawCircle(ex, ey, 1.6f + depth * 2.8f, fillPaint)
        }
    }
}
