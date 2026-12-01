package com.masterofpuppets.roadmate.ui.overlay

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masterofpuppets.roadmate.domain.model.OverlayShape

@Composable
fun FloatingOverlayFatigueWidget(
    fatiguePercentage: Float, // 0f to 1f (1f = full stamina/100%, 0f = exhausted/0%)
    isSnoozed: Boolean,
    shape: OverlayShape,
    modifier: Modifier = Modifier
) {
    val clampedPercentage = fatiguePercentage.coerceIn(0f, 1f)

    // Pulse animation at 1Hz (500ms fade in, 500ms fade out)
    val infiniteTransition = rememberInfiniteTransition(label = "SnoozePulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    // Color transitions: Green > 50%, Orange/Amber 15% - 50%, Red < 15%
    val statusColor = when {
        isSnoozed -> Color(0xFFFF1744).copy(alpha = pulseAlpha)
        clampedPercentage > 0.50f -> Color(0xFF00E676) // Green
        clampedPercentage >= 0.15f -> Color(0xFFFF9100) // Orange/Amber
        else -> Color(0xFFFF1744) // Red
    }

    val displayPercent = (clampedPercentage * 100).toInt()

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(if (shape == OverlayShape.CIRCLE) CircleShape else RoundedCornerShape(12.dp))
            .background(Color(0xE6121820)), // Dark sleek semi-transparent background
        contentAlignment = Alignment.Center
    ) {
        when (shape) {
            OverlayShape.CIRCLE -> {
                CircleFatigueOverlay(
                    percentage = clampedPercentage,
                    color = statusColor,
                    displayPercent = displayPercent,
                    isSnoozed = isSnoozed
                )
            }
            OverlayShape.BAR -> {
                BarFatigueOverlay(
                    percentage = clampedPercentage,
                    color = statusColor,
                    displayPercent = displayPercent,
                    isSnoozed = isSnoozed
                )
            }
        }
    }
}

@Composable
private fun CircleFatigueOverlay(
    percentage: Float,
    color: Color,
    displayPercent: Int,
    isSnoozed: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val strokeWidth = size.minDimension * 0.12f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            // Background track
            drawArc(
                color = Color.White.copy(alpha = 0.15f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Progress arc
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * percentage,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Text(
            text = if (isSnoozed) "Zzz" else "$displayPercent%",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun BarFatigueOverlay(
    percentage: Float,
    color: Color,
    displayPercent: Int,
    isSnoozed: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cornerRadius = CornerRadius(size.width / 4f, size.width / 4f)

            // Background bar track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.15f),
                size = size,
                cornerRadius = cornerRadius
            )

            // Filled progress from bottom to top (VU-meter)
            val fillHeight = size.height * percentage
            val topOffset = size.height - fillHeight

            drawRoundRect(
                color = color,
                topLeft = Offset(0f, topOffset),
                size = Size(size.width, fillHeight),
                cornerRadius = cornerRadius
            )
        }

        Text(
            text = if (isSnoozed) "Z" else "$displayPercent%",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
    }
}
