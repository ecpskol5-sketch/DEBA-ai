package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AssistantState
import com.example.ui.theme.*

@Composable
fun DebaHeader(
    state: AssistantState,
    onTranscriptToggle: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Deba Avatar with dynamic status aura
            Box(contentAlignment = Alignment.Center) {
                val auraColor = when (state) {
                    AssistantState.LISTENING -> StatusListening
                    AssistantState.SPEAKING -> StatusSpeaking
                    AssistantState.CONNECTING -> StatusConnecting
                    AssistantState.EXECUTING_TOOL -> NeonPink
                    else -> StatusIdle
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(listOf(auraColor, NeonPurple, NeonCyan)),
                            shape = CircleShape
                        )
                )

                Image(
                    painter = painterResource(id = R.drawable.img_deba_logo),
                    contentDescription = "Deba AI Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )

                // Live status dot badge
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(auraColor)
                        .border(1.5.dp, DarkBackground, CircleShape)
                )
            }

            Column {
                Text(
                    text = "DEBA AI",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    letterSpacing = 1.2.sp
                )

                val statusText = when (state) {
                    AssistantState.LISTENING -> "LISTENING..."
                    AssistantState.SPEAKING -> "DEBA SPEAKING..."
                    AssistantState.CONNECTING -> "THINKING..."
                    AssistantState.EXECUTING_TOOL -> "EXECUTING TOOL..."
                    AssistantState.ERROR -> "AUDIO ERROR"
                    AssistantState.DISCONNECTED -> "VOICE MODE READY"
                }

                val statusColor = when (state) {
                    AssistantState.LISTENING -> StatusListening
                    AssistantState.SPEAKING -> StatusSpeaking
                    AssistantState.CONNECTING -> StatusConnecting
                    AssistantState.EXECUTING_TOOL -> NeonPink
                    AssistantState.ERROR -> Color.Red
                    AssistantState.DISCONNECTED -> TextSecondary
                }

                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                    letterSpacing = 1.sp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = onTranscriptToggle,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceVariant)
                    .testTag("transcript_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Subtitles,
                    contentDescription = "Transcript History",
                    tint = NeonCyan
                )
            }

            IconButton(
                onClick = onInfoClick,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceVariant)
                    .testTag("info_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "App Info",
                    tint = TextSecondary
                )
            }
        }
    }
}
