package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import kotlin.math.sin

@Composable
fun WaveformVisualizer(
    amplitude: Float,
    isListening: Boolean,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wavePhase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseAnimation"
    )

    val currentAmp by animateFloatAsState(
        targetValue = if (isListening || isSpeaking) amplitude.coerceAtLeast(0.18f) else 0.05f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ampAnimation"
    )

    val baseColor = when {
        isSpeaking -> NeonPink
        isListening -> NeonCyan
        else -> NeonPurple
    }

    Canvas(modifier = modifier.fillMaxWidth().height(120.dp)) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f

        // Draw multiple layered sine waves for 3D futuristic voice glowing effect
        val wavesCount = 3
        val colors = listOf(baseColor, NeonCyan, NeonPurple)

        for (i in 0 until wavesCount) {
            val wavePath = Path()
            val wavePhase = phase + i * 1.2f
            val waveAmp = height * 0.35f * currentAmp * (1f - i * 0.2f)
            val frequency = 0.02f + i * 0.005f

            wavePath.moveTo(0f, centerY)

            var x = 0f
            while (x <= width) {
                val y = centerY + sin(x * frequency + wavePhase).toFloat() * waveAmp
                wavePath.lineTo(x, y)
                x += 10f
            }

            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        colors[i % colors.size].copy(alpha = 0.2f),
                        colors[i % colors.size].copy(alpha = 0.8f),
                        colors[(i + 1) % colors.size].copy(alpha = 0.3f)
                    )
                ),
                style = Stroke(
                    width = (3 - i).dp.toPx(),
                    cap = StrokeCap.Round
                )
            )
        }

        // Central visualizer spectrum bars
        val barCount = 28
        val barWidth = 6.dp.toPx()
        val gap = (width - (barCount * barWidth)) / (barCount + 1)

        for (b in 0 until barCount) {
            val barX = gap + b * (barWidth + gap)
            val barFactor = sin(b * 0.4f + phase) * 0.5f + 0.5f
            val barHeight = (height * 0.6f * currentAmp * barFactor).coerceAtLeast(8.dp.toPx())

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(NeonCyan, baseColor, NeonPink)
                ),
                topLeft = Offset(barX, centerY - barHeight / 2f),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
            )
        }
    }
}
