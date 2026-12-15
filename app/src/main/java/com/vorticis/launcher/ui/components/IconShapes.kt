package com.vorticis.launcher.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.vorticis.launcher.model.IconShapeStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Curva Superelipse autêntica estilo Squircle da Samsung One UI (expoente n = 4.2),
 * pré-calculada em tabela estática para custo zero de trigonometria durante rolagem a 60Hz.
 */
object SamsungSquircleShape : Shape {
    private const val STEPS = 44
    private val unitX = FloatArray(STEPS + 1)
    private val unitY = FloatArray(STEPS + 1)

    init {
        val exponent = 2.0 / 4.2
        for (i in 0..STEPS) {
            val angle = (2.0 * PI * i) / STEPS
            val cosA = cos(angle)
            val sinA = sin(angle)
            unitX[i] = signOf(cosA) * abs(cosA).pow(exponent).toFloat()
            unitY[i] = signOf(sinA) * abs(sinA).pow(exponent).toFloat()
        }
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val rx = size.width * 0.5f
        val ry = size.height * 0.5f
        path.moveTo(rx + rx * unitX[0], ry + ry * unitY[0])
        for (i in 1..STEPS) {
            path.lineTo(rx + rx * unitX[i], ry + ry * unitY[i])
        }
        path.close()
        return Outline.Generic(path)
    }

    private fun signOf(v: Double): Float = when {
        v > 0.0 -> 1f
        v < 0.0 -> -1f
        else -> 0f
    }
}

fun IconShapeStyle.toComposeShape(): Shape = when (this) {
    IconShapeStyle.SAMSUNG_SQUIRCLE -> SamsungSquircleShape
    IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(percent = 24)
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 14
    )
    IconShapeStyle.ORIGINAL -> RectangleShape
}
