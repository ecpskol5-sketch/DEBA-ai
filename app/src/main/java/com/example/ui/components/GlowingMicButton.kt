package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AssistantState
import com.example.ui.theme.*
import kotlin.math.sin

@Composable
fun GlowingMicButton(
    state: AssistantState,
    amplitude: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "debaAnimation")

    // Continuous smooth pulse animation
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAnimation"
    )

    // Rotating neon light ring when speaking or listening
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state == AssistantState.SPEAKING) 3000 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAnimation"
    )

    // Speaking vertical bobbing / floating movement
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state == AssistantState.SPEAKING) 400 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatingOffset"
    )

    val activeColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.LISTENING -> StatusListening
            AssistantState.SPEAKING -> StatusSpeaking
            AssistantState.CONNECTING -> StatusConnecting
            AssistantState.EXECUTING_TOOL -> NeonPink
            AssistantState.ERROR -> Color.Red
            AssistantState.DISCONNECTED -> StatusIdle
        },
        animationSpec = tween(350),
        label = "colorAnimation"
    )

    // Dynamic amplitude scaling when voice is active
    val isVoiceActive = state == AssistantState.SPEAKING || state == AssistantState.LISTENING
    val dynamicAmpScale by animateFloatAsState(
        targetValue = if (isVoiceActive) 1.0f + (amplitude.coerceIn(0f, 1f) * 0.22f) else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dynamicAmpScale"
    )

    val currentFloatY = if (state == AssistantState.SPEAKING) floatOffset * (1f + amplitude) else floatOffset * 0.4f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(200.dp)
            .offset(y = currentFloatY.dp)
            .testTag("glowing_mic_button_container")
    ) {
        // Outer ambient glow halo
        if (state == AssistantState.LISTENING || state == AssistantState.SPEAKING || state == AssistantState.CONNECTING) {
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .scale(pulseScale * dynamicAmpScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                activeColor.copy(alpha = 0.5f),
                                NeonPurple.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Rotating colorful neon sweep border
        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(dynamicAmpScale)
                .rotate(rotationAngle)
                .clip(CircleShape)
                .border(
                    width = if (state == AssistantState.SPEAKING) 4.dp else 2.5.dp,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            activeColor,
                            NeonCyan,
                            NeonPurple,
                            NeonPink,
                            activeColor
                        )
                    ),
                    shape = CircleShape
                )
                .shadow(
                    elevation = if (state == AssistantState.SPEAKING) 28.dp else 14.dp,
                    shape = CircleShape,
                    spotColor = activeColor,
                    ambientColor = activeColor
                )
        )

        // Core Round Deba Logo
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(152.dp)
                .scale(dynamicAmpScale)
                .clip(CircleShape)
                .background(DarkBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .testTag("glowing_mic_button")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_deba_logo),
                contentDescription = "Deba AI Assistant Round Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            // Dynamic voice pulse overlay tint when active
            if (isVoiceActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    activeColor.copy(alpha = 0.2f * (amplitude + 0.3f))
                                )
                            )
                        )
                )
            }

            // Bottom Floating Indicator Badge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .clip(CircleShape)
                    .background(DarkSurfaceVariant.copy(alpha = 0.9f))
                    .border(1.dp, activeColor, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val icon = when (state) {
                    AssistantState.LISTENING -> Icons.Default.Mic
                    AssistantState.SPEAKING -> Icons.Default.GraphicEq
                    AssistantState.CONNECTING -> Icons.Default.PowerSettingsNew
                    AssistantState.EXECUTING_TOOL -> Icons.Default.GraphicEq
                    AssistantState.ERROR -> Icons.Default.MicOff
                    AssistantState.DISCONNECTED -> Icons.Default.Mic
                }

                Icon(
                    imageVector = icon,
                    contentDescription = "Voice State Icon",
                    tint = activeColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
