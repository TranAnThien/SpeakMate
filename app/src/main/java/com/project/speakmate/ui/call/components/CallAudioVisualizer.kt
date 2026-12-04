package com.project.speakmate.ui.call.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.project.speakmate.ui.theme.DesignColor
import kotlin.math.abs

@Composable
fun CallAudioVisualizer(readLevel: () -> Float, modifier: Modifier = Modifier, isActive: Boolean = true) {
    Canvas(modifier.size(width = 52.dp, height = 32.dp)) {
        val barWidth = 4.dp.toPx()
        val barSpacing = 4.dp.toPx()
        val step = barWidth + barSpacing
        val radius = barWidth / 2f
        val maxHalfHeight = (size.height / 2f - radius).coerceAtLeast(0f)
        val strength = if (isActive) readLevel().coerceIn(0f, 1f) else 0f
        val barColor = if (isActive) DesignColor.Primary else DesignColor.Outline
        for (bar in -3..3) {
            val x = center.x + bar * step
            val scale = (1f - abs(bar) * 0.25f).coerceAtLeast(0.2f)
            val halfHeight = if (isActive) maxHalfHeight * strength * scale else 0f
            drawLine(
                color = barColor,
                start = Offset(x, center.y - halfHeight),
                end = Offset(x, center.y + halfHeight),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
