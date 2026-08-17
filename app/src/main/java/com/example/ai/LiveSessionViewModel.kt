package com.example.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioStreamer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AssistantState {
    DISCONNECTED,
    CONNECTING,
    LISTENING,
    SPEAKING,
    EXECUTING_TOOL,
    ERROR
}

data class ChatMessage(
    val sender: String, // "Deba" or "You"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

class LiveSessionViewModel(private val context: Context) : ViewModel() {

    val audioStreamer = AudioStreamer(context)

    private val _assistantState = MutableStateFlow(AssistantState.DISCONNECTED)
    val assistantState: StateFlow<AssistantState> = _assistantState.asStateFlow()

    private val _debaSpeech = MutableStateFlow("Tap the glowing orb to start talking with Deba...")
    val debaSpeech: StateFlow<String> = _debaSpeech.asStateFlow()

    private val _userSpeech = MutableStateFlow("")
    val userSpeech: StateFlow<String> = _userSpeech.asStateFlow()

    private val _toolNotification = MutableStateFlow<String?>(null)
    val toolNotification: StateFlow<String?> = _toolNotification.asStateFlow()

    private val _transcriptHistory = MutableStateFlow<List<ChatMessage>>(emptyList())
    val transcriptHistory: StateFlow<List<ChatMessage>> = _transcriptHistory.asStateFlow()

    private val _showTranscript = MutableStateFlow(false)
    val showTranscript: StateFlow<Boolean> = _showTranscript.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    init {
        // Wire up audio streamer callbacks
        audioStreamer.onSpeechRecognized = { text ->
            onUserSpeechReceived(text)
        }

        audioStreamer.onSpeechError = { errorMsg ->
            if (_assistantState.value == AssistantState.LISTENING) {
                _debaSpeech.value = errorMsg
                _assistantState.value = AssistantState.DISCONNECTED
            }
        }

        audioStreamer.onTtsFinished = {
            if (_assistantState.value == AssistantState.SPEAKING) {
                _assistantState.value = AssistantState.DISCONNECTED
            }
        }

        // Collect listening state from audio streamer
        viewModelScope.launch {
            audioStreamer.isListening.collect { listening ->
                if (listening && _assistantState.value != AssistantState.SPEAKING) {
                    _assistantState.value = AssistantState.LISTENING
                }
            }
        }

        viewModelScope.launch {
            audioStreamer.isSpeaking.collect { speaking ->
                if (speaking) {
                    _assistantState.value = AssistantState.SPEAKING
                }
            }
        }
    }

    fun toggleSession() {
        when (_assistantState.value) {
            AssistantState.DISCONNECTED, AssistantState.ERROR -> {
                startVoiceSession()
            }
            AssistantState.LISTENING -> {
                audioStreamer.stopListening()
                _assistantState.value = AssistantState.DISCONNECTED
            }
            AssistantState.SPEAKING -> {
                audioStreamer.stopPlayback()
                _assistantState.value = AssistantState.DISCONNECTED
            }
            else -> {
                audioStreamer.stopPlayback()
                audioStreamer.stopListening()
                _assistantState.value = AssistantState.DISCONNECTED
            }
        }
    }

    fun startVoiceSession() {
        audioStreamer.stopPlayback()
        _assistantState.value = AssistantState.LISTENING

        // Greet user on first launch if transcript empty
        if (conversationHistory.isEmpty()) {
            val greeting = DebaPersona.WITTY_GREETINGS.random()
            speakDebaResponse(greeting)
        } else {
            audioStreamer.startListening()
        }
    }

    fun sendPromptDirectly(promptText: String) {
        onUserSpeechReceived(promptText)
    }

    private fun onUserSpeechReceived(userText: String) {
        if (userText.isBlank()) return

        _userSpeech.value = userText
        addChatMessage("You", userText)
        _assistantState.value = AssistantState.CONNECTING
        _debaSpeech.value = "Deba is thinking..."

        // Check instant offline witty match or query Gemini
        val instantMatch = DebaPersona.WITTY_RESPONSES[userText]
        if (instantMatch != null) {
            speakDebaResponse(instantMatch)
            return
        }

        // Check simple tool command locally e.g. "open google.com"
        if (userText.lowercase().startsWith("open ")) {
            val target = userText.substringAfter("open ").trim()
            val url = if (!target.startsWith("http")) "https://$target" else target
            executeOpenWebsiteTool(url)
            val response = "Opening $target right away, cutie!"
            speakDebaResponse(response)
            return
        }

        queryGeminiLive(userText)
    }

    private fun queryGeminiLive(prompt: String) {
        viewModelScope.launch {
            try {
                val apiKey = GeminiClient.getApiKey()

                // Append user message to history
                val userContent = Content(role = "user", parts = listOf(Part(text = prompt)))
                conversationHistory.add(userContent)

                val tools = listOf(
                    Tool(
                        functionDeclarations = listOf(
                            FunctionDeclaration(
                                name = "openWebsite",
                                description = "Opens a web browser with the given URL",
                                parameters = mapOf(
                                    "type" to "OBJECT",
                                    "properties" to mapOf(
                                        "url" to mapOf(
                                            "type" to "STRING",
                                            "description" to "The full URL to open e.g. https://google.com"
                                        )
                                    ),
                                    "required" to listOf("url")
                                )
                            )
                        )
                    )
                )

                val request = GenerateContentRequest(
                    contents = conversationHistory,
                    systemInstruction = Content(parts = listOf(Part(text = DebaPersona.SYSTEM_INSTRUCTION))),
                    tools = if (apiKey.isNotEmpty()) tools else null,
                    generationConfig = GenerationConfig(
                        temperature = 0.85f,
                        speechConfig = SpeechConfig(
                            voiceConfig = VoiceConfig(
                                prebuiltVoiceConfig = PrebuiltVoiceConfig("Kore")
                            )
                        )
                    )
                )

                if (apiKey.isEmpty()) {
                    // Fallback to offline witty AI response if key not configured
                    val fallback = "I'm running in preview mode! Add your GEMINI_API_KEY in secrets to give me full AI powers darling!"
                    speakDebaResponse(fallback)
                    return@launch
                }

                val response = GeminiClient.apiService.generateContent(apiKey, request)
                val candidate = response.candidates?.firstOrNull()
                val part = candidate?.content?.parts?.firstOrNull()

                // Check function calling
                val funcCall = part?.functionCall
                if (funcCall != null && funcCall.name == "openWebsite") {
                    val url = funcCall.args?.get("url")?.toString() ?: "https://google.com"
                    _assistantState.value = AssistantState.EXECUTING_TOOL
                    executeOpenWebsiteTool(url)
                    val wittyToolReply = "I opened $url for you. Anything else I can do for you, lover?"
                    speakDebaResponse(wittyToolReply)
                    return@launch
                }

                val debaText = part?.text ?: "You stumped me! Try asking something else handsome."
                conversationHistory.add(Content(role = "model", parts = listOf(Part(text = debaText))))
                speakDebaResponse(debaText)

            } catch (e: Exception) {
                Log.e("LiveSessionVM", "Gemini error", e)
                val fallback = "Network hiccup! But don't worry, Deba is still here for you."
                speakDebaResponse(fallback)
            }
        }
    }

    private fun executeOpenWebsiteTool(url: String) {
        try {
            _toolNotification.value = "Deba Executed Tool: openWebsite(\"$url\")"
            val validUrl = if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("LiveSessionVM", "Tool launch failed", e)
            _toolNotification.value = "Tool execution error: Invalid URL"
        }
    }

    fun clearToolNotification() {
        _toolNotification.value = null
    }

    private fun speakDebaResponse(text: String) {
        _debaSpeech.value = text
        addChatMessage("Deba", text)
        _assistantState.value = AssistantState.SPEAKING
        audioStreamer.speak(text)
    }

    private fun addChatMessage(sender: String, text: String) {
        val current = _transcriptHistory.value.toMutableList()
        current.add(ChatMessage(sender, text))
        _transcriptHistory.value = current
    }

    fun toggleTranscript() {
        _showTranscript.value = !_showTranscript.value
    }

    override fun onCleared() {
        super.onCleared()
        audioStreamer.destroy()
    }
}

class LiveSessionViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LiveSessionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LiveSessionViewModel(context.applicationContext) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
