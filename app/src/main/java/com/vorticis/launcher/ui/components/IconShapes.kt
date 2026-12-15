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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.PI

/**
 * Curva Superelipse autêntica estilo Squircle da Samsung One UI (expoente n = 4.2).
 */
object SamsungSquircleShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val rx = size.width / 2f
        val ry = size.height / 2f
        val cx = rx
        val cy = ry
        val exponent = 2.0 / 4.2
        val steps = 64

        for (i in 0..steps) {
            val angle = (2.0 * PI * i) / steps
            val cosA = cos(angle)
            val sinA = sin(angle)
            val x = cx + rx * signOf(cosA) * abs(cosA).pow(exponent).toFloat()
            val y = cy + ry * signOf(sinA) * abs(sinA).pow(exponent).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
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
