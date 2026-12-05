package com.esik.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EditorialFallbackCover(
    category: String,
    modifier: Modifier = Modifier,
    dataSaverWifiOnly: Boolean = false,
    isCellularNetwork: Boolean = false
) {
    val colors = categoryColors(category)
    val isDataSaverFallback = shouldSkipRemoteImage(dataSaverWifiOnly, isCellularNetwork)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.BottomStart
    ) {
        Canvas(Modifier.matchParentSize()) {
            val width = size.width
            val height = size.height
            drawRect(colors.first.copy(alpha = 0.18f), size = Size(width, height))
            when (category.lowercase()) {
                "dünya", "world" -> {
                    drawCircle(colors.first, radius = width * 0.27f, center = Offset(width * 0.72f, height * 0.42f), style = Stroke(width = 5.dp.toPx()))
                    drawCircle(colors.second.copy(alpha = 0.75f), radius = width * 0.18f, center = Offset(width * 0.72f, height * 0.42f), style = Stroke(width = 2.dp.toPx()))
                    drawLine(colors.second, Offset(width * 0.42f, height * 0.42f), Offset(width * 0.98f, height * 0.42f), 2.dp.toPx())
                }
                "ekonomi", "economy" -> {
                    for (index in 0..4) {
                        val barWidth = width * 0.075f
                        val barHeight = height * (0.18f + index * 0.10f)
                        drawRect(colors.first, Offset(width * (0.48f + index * 0.09f), height * 0.78f - barHeight), Size(barWidth, barHeight))
                    }
                    drawLine(colors.second, Offset(width * 0.45f, height * 0.78f), Offset(width * 0.96f, height * 0.78f), 2.dp.toPx())
                }
                "teknoloji", "technology" -> {
                    drawCircle(colors.first, width * 0.19f, Offset(width * 0.72f, height * 0.42f), style = Stroke(width = 4.dp.toPx()))
                    drawCircle(colors.second, width * 0.07f, Offset(width * 0.72f, height * 0.42f))
                    drawLine(colors.first, Offset(width * 0.72f, height * 0.10f), Offset(width * 0.72f, height * 0.74f), 2.dp.toPx())
                    drawLine(colors.first, Offset(width * 0.40f, height * 0.42f), Offset(width * 0.96f, height * 0.42f), 2.dp.toPx())
                }
                "spor", "sports" -> {
                    drawCircle(colors.first, width * 0.22f, Offset(width * 0.72f, height * 0.42f), style = Stroke(width = 5.dp.toPx()))
                    drawLine(colors.second, Offset(width * 0.52f, height * 0.42f), Offset(width * 0.92f, height * 0.42f), 3.dp.toPx())
                    drawLine(colors.second, Offset(width * 0.72f, height * 0.22f), Offset(width * 0.72f, height * 0.62f), 3.dp.toPx())
                }
                "bilim", "science" -> {
                    drawOval(colors.first, Offset(width * 0.49f, height * 0.19f), Size(width * 0.45f, height * 0.48f), style = Stroke(width = 3.dp.toPx()))
                    drawOval(colors.second, Offset(width * 0.49f, height * 0.19f), Size(width * 0.45f, height * 0.48f), style = Stroke(width = 2.dp.toPx()),)
                    drawCircle(colors.second, width * 0.045f, Offset(width * 0.72f, height * 0.43f))
                }
                "kültür", "culture" -> {
                    drawArc(colors.first, 190f, 160f, false, Offset(width * 0.49f, height * 0.13f), Size(width * 0.45f, height * 0.58f), style = Stroke(width = 5.dp.toPx()))
                    drawArc(colors.second, 10f, 160f, false, Offset(width * 0.49f, height * 0.13f), Size(width * 0.45f, height * 0.58f), style = Stroke(width = 3.dp.toPx()))
                }
                else -> {
                    drawCircle(colors.first, width * 0.22f, Offset(width * 0.72f, height * 0.42f), style = Stroke(width = 4.dp.toPx()))
                    drawCircle(colors.second, width * 0.08f, Offset(width * 0.72f, height * 0.42f))
                }
            }
        }
        Text(
            text = if (isDataSaverFallback) "$category · VERİ TASARRUFU" else category.uppercase(),
            modifier = Modifier.padding(16.dp),
            color = colors.first,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

fun shouldSkipRemoteImage(dataSaverWifiOnly: Boolean, isCellularNetwork: Boolean): Boolean =
    dataSaverWifiOnly && isCellularNetwork

private fun categoryColors(category: String): Pair<Color, Color> = when (category.lowercase()) {
    "dünya", "world" -> Color(0xFF355C7D) to Color(0xFF83B5D1)
    "ekonomi", "economy" -> Color(0xFF4B5D3B) to Color(0xFFC8A45D)
    "teknoloji", "technology" -> Color(0xFF435B76) to Color(0xFF8DB7C7)
    "spor", "sports" -> Color(0xFF8A4B35) to Color(0xFFD6A56D)
    "bilim", "science" -> Color(0xFF554A7A) to Color(0xFFB4A4D5)
    "kültür", "culture" -> Color(0xFF815B36) to Color(0xFFE0BD82)
    else -> Color(0xFF4B5D3B) to Color(0xFFC8A45D)
}