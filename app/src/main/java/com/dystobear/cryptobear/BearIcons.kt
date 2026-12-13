package com.dystobear.cryptobear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// Icono vectorial: Huella de Oso con almohadilla amplia y candado interior
@Composable
fun BearPawIcon(tint: Color, modifier: Modifier = Modifier.size(26.dp)) {
    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val w = size.width
        val h = size.height

        // Almohadilla plantar principal más grande y ancha
        val mainPad = Path().apply {
            moveTo(w * 0.14f, h * 0.84f)
            cubicTo(w * 0.10f, h * 0.50f, w * 0.30f, h * 0.40f, w * 0.50f, h * 0.40f)
            cubicTo(w * 0.70f, h * 0.40f, w * 0.90f, h * 0.50f, w * 0.86f, h * 0.84f)
            cubicTo(w * 0.80f, h * 0.96f, w * 0.62f, h * 0.92f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.38f, h * 0.92f, w * 0.20f, h * 0.96f, w * 0.14f, h * 0.84f)
            close()
        }
        drawPath(mainPad, color = tint)

        // 5 dedos superiores con garras
        val toes = listOf(
            Offset(w * 0.14f, h * 0.38f),
            Offset(w * 0.30f, h * 0.24f),
            Offset(w * 0.50f, h * 0.19f),
            Offset(w * 0.70f, h * 0.24f),
            Offset(w * 0.86f, h * 0.38f)
        )
        toes.forEach { center ->
            drawOval(
                color = tint,
                topLeft = Offset(center.x - w * 0.062f, center.y - h * 0.075f),
                size = Size(w * 0.124f, h * 0.15f)
            )
            drawLine(
                color = tint,
                start = Offset(center.x, center.y - h * 0.085f),
                end = Offset(center.x, center.y - h * 0.155f),
                strokeWidth = w * 0.034f,
                cap = StrokeCap.Round
            )
        }

        // Candado recortado en el centro de la almohadilla plantar
        val lockW = w * 0.24f
        val lockH = h * 0.19f
        val lockLeft = (w - lockW) / 2f
        val lockTop = h * 0.66f

        // Cuerpo del candado (transparente recortado sobre la almohadilla)
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(lockLeft, lockTop),
            size = Size(lockW, lockH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            blendMode = BlendMode.Clear
        )
        // Arco superior del candado
        drawArc(
            color = Color.Transparent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(lockLeft + lockW * 0.18f, lockTop - lockH * 0.55f),
            size = Size(lockW * 0.64f, lockH * 0.90f),
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Round),
            blendMode = BlendMode.Clear
        )
    }
}
