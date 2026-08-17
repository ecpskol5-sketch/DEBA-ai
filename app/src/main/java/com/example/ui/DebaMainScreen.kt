package com.example.ui

import android.Manifest
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AssistantState
import com.example.ai.GeminiClient
import com.example.ai.LiveSessionViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun DebaMainScreen(
    viewModel: LiveSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val micPermissionState = rememberPermissionState(permission = Manifest.permission.RECORD_AUDIO)

    val assistantState by viewModel.assistantState.collectAsState()
    val debaSpeech by viewModel.debaSpeech.collectAsState()
    val userSpeech by viewModel.userSpeech.collectAsState()
    val toolNotification by viewModel.toolNotification.collectAsState()
    val transcriptHistory by viewModel.transcriptHistory.collectAsState()
    val showTranscript by viewModel.showTranscript.collectAsState()
    val amplitude by viewModel.audioStreamer.amplitude.collectAsState()

    var showInfoDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .testTag("deba_main_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            DebaHeader(
                state = assistantState,
                onTranscriptToggle = { viewModel.toggleTranscript() },
                onInfoClick = { showInfoDialog = true }
            )

            // Tool execution notification banner
            ToolAlertBanner(
                toolMessage = toolNotification,
                onDismiss = { viewModel.clearToolNotification() }
            )

            // Central Voice Stage
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Live Spoken Subtitle Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(DarkSurface)
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(listOf(NeonPurple.copy(alpha = 0.5f), NeonCyan.copy(alpha = 0.5f))),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (assistantState == AssistantState.SPEAKING) "DEBA IS SAYING:" else "LATEST RESPONSE:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (assistantState == AssistantState.SPEAKING) NeonPink else NeonCyan,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        Text(
                            text = "\"$debaSpeech\"",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        if (userSpeech.isNotEmpty() && assistantState == AssistantState.CONNECTING) {
                            Text(
                                text = "You asked: \"$userSpeech\"",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                // Waveform Visualizer
                WaveformVisualizer(
                    amplitude = amplitude,
                    isListening = assistantState == AssistantState.LISTENING,
                    isSpeaking = assistantState == AssistantState.SPEAKING,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                // Large Glowing Mic / Deba Logo Button that moves when speaking
                GlowingMicButton(
                    state = assistantState,
                    amplitude = amplitude,
                    onClick = {
                        if (!micPermissionState.status.isGranted) {
                            micPermissionState.launchPermissionRequest()
                        } else {
                            viewModel.toggleSession()
                        }
                    },
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Action helper subtitle
                Text(
                    text = when (assistantState) {
                        AssistantState.LISTENING -> "Listening to you... speak now!"
                        AssistantState.SPEAKING -> "Tap logo to interrupt Deba"
                        AssistantState.CONNECTING -> "Connecting to Gemini Live..."
                        AssistantState.EXECUTING_TOOL -> "Executing browser tool..."
                        else -> if (!micPermissionState.status.isGranted) "Tap to grant mic permission" else "Tap logo to start voice session"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Quick Prompt Chips
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "QUICK PROMPTS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 20.dp, bottom = 4.dp)
                )

                QuickPromptChips(
                    onPromptSelected = { prompt ->
                        if (!micPermissionState.status.isGranted) {
                            micPermissionState.launchPermissionRequest()
                        } else {
                            viewModel.sendPromptDirectly(prompt)
                        }
                    }
                )
            }
        }

        // Bottom Transcript Drawer
        TranscriptDrawer(
            visible = showTranscript,
            history = transcriptHistory,
            onClose = { viewModel.toggleTranscript() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // App Information / API Key Dialog
        if (showInfoDialog) {
            AlertDialog(
                onDismissRequest = { showInfoDialog = false },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text("Got It", color = NeonCyan, fontWeight = FontWeight.Bold)
                    }
                },
                icon = {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = NeonCyan)
                },
                title = {
                    Text(text = "About Deba AI", fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Deba is a witty, sassy female AI persona powered by real-time voice-to-voice models and Gemini API.",
                            fontSize = 14.sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = NeonPink, modifier = Modifier.size(18.dp))
                            val hasKey = GeminiClient.getApiKey().isNotEmpty()
                            Text(
                                text = if (hasKey) "GEMINI_API_KEY Configured" else "GEMINI_API_KEY Missing (Using Preview Mode)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasKey) StatusListening else StatusConnecting
                            )
                        }

                        Text(
                            text = "Security Warning: Keep your API keys secure in the AI Studio Secrets panel. Do not share APKs publicly if they contain private credentials.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                },
                containerColor = DarkSurface,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary
            )
        }
    }
}
