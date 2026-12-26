package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.TelemetrySnapshot
import com.example.data.ChatMessageEntity
import com.example.data.LilithSettings
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ModuleHeader
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonButton
import com.example.ui.theme.NeonChip
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonTextField
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SectionLabel
import com.example.ui.theme.StatusBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    settings: LilithSettings,
    isBusy: Boolean,
    onSend: (String) -> Unit,
    onClear: () -> Unit,
    onReasoningChange: (String) -> Unit,
    onOpenVault: () -> Unit,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "CHAT",
            badge = "ONLINE",
            accentColor = NeonGreen,
            onBack = onBack,
            trailing = {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear conversation",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${settings.activeProviderId.uppercase()} · ${settings.activeVaultAlias}",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("OFF", "LOW", "HIGH").forEach { level ->
                    NeonChip(
                        label = level,
                        selected = settings.reasoningEffort == level,
                        accentColor = NeonGreen,
                        onClick = { onReasoningChange(level) }
                    )
                }
            }
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(accentColor = NeonGreen, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "LILITH CHANNEL READY",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonGreen
                        )
                        Text(
                            text = "Active route dispatches through the encrypted Android Keystore VAULT alias without exposing raw API keys to context.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        NeonButton(
                            text = "OPEN KEY VAULT",
                            accentColor = NeonRed,
                            onClick = onOpenVault
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    val accent = when (msg.role) {
                        "user" -> NeonCyan
                        "assistant" -> NeonGreen
                        else -> NeonAmber
                    }
                    GlassCard(
                        accentColor = accent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(
                                    text = if (isUser) "YOU" else msg.role.uppercase(),
                                    accentColor = accent
                                )
                                Text(
                                    text = "${msg.providerLabel} · ${msg.tokenCount} tok · ${msg.latencyMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeonTextField(
                value = input,
                onValueChange = { input = it },
                label = "MESSAGE LILITH",
                accentColor = NeonGreen,
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.weight(1f),
                testTag = "chat_input"
            )
            if (isBusy) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = NeonCyan,
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        val txt = input.trim()
                        if (txt.isNotEmpty()) {
                            onSend(txt)
                            input = ""
                        }
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send prompt",
                        tint = NeonGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceScreen(
    settings: LilithSettings,
    telemetry: TelemetrySnapshot,
    onUpdateVoice: (Boolean?, String?, Float?, Boolean?) -> Unit,
    onSpeakPreview: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onStartDbMonitor: (String) -> Unit,
    onStopDbMonitor: () -> Unit,
    onSendTranscript: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var sampleText by remember { mutableStateOf("[sigh] Standing by... [laugh] ready when you are — let's build.") }
    var transcript by remember { mutableStateOf("") }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var listening by remember { mutableStateOf(false) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopDbMonitor()
            recognizer?.destroy()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        if (granted) onStartDbMonitor(settings.whisperMode)
    }

    LaunchedEffect(hasMicPerm, settings.duplexEnabled, settings.whisperMode) {
        if (hasMicPerm && settings.duplexEnabled) {
            onStartDbMonitor(settings.whisperMode)
        } else {
            onStopDbMonitor()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "VOICE",
            badge = "DUPLEX",
            accentColor = NeonCyan,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabel("PROSODY & TTS OUTPUT", NeonCyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (settings.ttsEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "TTS output state",
                                    tint = if (settings.ttsEnabled) NeonGreen else TextSecondary
                                )
                                Text("Speak Replies (Hide Bubble)", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = settings.ttsEnabled,
                                onCheckedChange = { onUpdateVoice(it, null, null, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen, checkedTrackColor = NeonGreen.copy(alpha = 0.25f))
                            )
                        }

                        Text(
                            text = "Voice Blend (Sarah <-> Emma UK): ${(settings.voiceBlend * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Slider(
                            value = settings.voiceBlend,
                            onValueChange = { onUpdateVoice(null, null, it, null) },
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )

                        NeonTextField(
                            value = sampleText,
                            onValueChange = { sampleText = it },
                            label = "PROSODY TAG TEST ([sigh], [laugh], [gasp], [hesitate])",
                            accentColor = NeonCyan,
                            singleLine = false,
                            minLines = 2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonButton(
                                text = "SPEAK",
                                accentColor = NeonGreen,
                                onClick = { onSpeakPreview(sampleText) },
                                modifier = Modifier.weight(1f),
                                testTag = "voice_speak_button"
                            )
                            NeonButton(
                                text = "BARGE-IN STOP",
                                accentColor = NeonRed,
                                onClick = onStopSpeaking,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonGreen, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabel("DUPLEX & WHISPER MODE", NeonGreen)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Live dB Whisper Monitor", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = settings.duplexEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && !hasMicPerm) {
                                        permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                    onUpdateVoice(null, null, null, enable)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = NeonCyan.copy(alpha = 0.25f))
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("AUTO", "FORCE", "NORMAL").forEach { mode ->
                                NeonChip(
                                    label = mode,
                                    selected = settings.whisperMode == mode,
                                    accentColor = NeonGreen,
                                    onClick = { onUpdateVoice(null, mode, null, null) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(OledBlack)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Microphone level",
                                    tint = if (telemetry.isWhisperDetected) NeonAmber else NeonCyan
                                )
                                Text(
                                    text = "%.1f dB".format(telemetry.inputDb),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                            StatusBadge(
                                text = if (telemetry.isWhisperDetected) "WHISPER" else "NORMAL",
                                accentColor = if (telemetry.isWhisperDetected) NeonAmber else NeonGreen
                            )
                        }

                        NeonButton(
                            text = if (listening) "STOP LISTENING" else "PUSH-TO-TALK STT",
                            accentColor = if (listening) NeonRed else NeonCyan,
                            onClick = {
                                if (!hasMicPerm) {
                                    permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    return@NeonButton
                                }
                                if (listening) {
                                    recognizer?.stopListening()
                                    listening = false
                                } else {
                                    onStopSpeaking()
                                    recognizer?.setRecognitionListener(object : RecognitionListener {
                                        override fun onReadyForSpeech(params: Bundle?) { listening = true }
                                        override fun onBeginningOfSpeech() {}
                                        override fun onRmsChanged(rmsdB: Float) {}
                                        override fun onBufferReceived(buffer: ByteArray?) {}
                                        override fun onEndOfSpeech() { listening = false }
                                        override fun onError(error: Int) { listening = false }
                                        override fun onResults(results: Bundle?) {
                                            listening = false
                                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                            transcript = matches?.firstOrNull().orEmpty()
                                        }
                                        override fun onPartialResults(partialResults: Bundle?) {
                                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                            transcript = matches?.firstOrNull().orEmpty()
                                        }
                                        override fun onEvent(eventType: Int, params: Bundle?) {}
                                    })
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                                    }
                                    recognizer?.startListening(intent)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (transcript.isNotBlank()) {
                            Text(
                                text = "Transcript: $transcript",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            NeonButton(
                                text = "SEND TO CHAT",
                                accentColor = NeonGreen,
                                onClick = {
                                    onSendTranscript(transcript)
                                    transcript = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
