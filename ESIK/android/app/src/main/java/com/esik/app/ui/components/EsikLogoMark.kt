package com.esik.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.esik.app.ui.theme.EsikColors

@Composable
fun EsikLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    symbolColor: Color = EsikColors.LogoSage,
    focalColor: Color = EsikColors.LogoGold,
    showRadarPulse: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.075f
        val left = w * 0.22f
        val right = w * 0.78f
        val baseline = h * 0.82f
        val apex = Offset(w * 0.5f, h * 0.18f)

        val arch = Path().apply {
            moveTo(left, baseline)
            cubicTo(left, h * 0.48f, w * 0.31f, h * 0.20f, apex.x, apex.y)
            cubicTo(w * 0.69f, h * 0.20f, right, h * 0.48f, right, baseline)
        }
        drawPath(
            path = arch,
            color = symbolColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        drawLine(
            color = symbolColor,
            start = Offset(w * 0.17f, baseline),
            end = Offset(w * 0.83f, baseline),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        if (showRadarPulse) {
            drawArc(
                color = symbolColor.copy(alpha = 0.72f),
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.04f),
                size = Size(w * 0.84f, h * 0.84f),
                style = Stroke(width = strokeWidth * 0.42f, cap = StrokeCap.Round)
            )
            drawArc(
                color = focalColor.copy(alpha = 0.9f),
                startAngle = 250f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = Offset(w * 0.12f, h * 0.08f),
                size = Size(w * 0.76f, h * 0.76f),
                style = Stroke(width = strokeWidth * 0.28f, cap = StrokeCap.Round)
            )
        }

        drawCircle(
            color = focalColor,
            radius = w * 0.065f,
            center = Offset(apex.x, apex.y + h * 0.035f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.88f),
            radius = w * 0.018f,
            center = Offset(apex.x - w * 0.018f, apex.y + h * 0.018f)
        )
    }
}