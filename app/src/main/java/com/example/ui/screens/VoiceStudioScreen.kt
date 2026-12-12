package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AssistantSettings
import com.example.data.local.VoiceGenderOption
import com.example.data.local.VoiceLocaleOption
import com.example.data.model.ChatMessage
import com.example.ui.StreamState
import com.example.ui.components.SiriVoiceOrb
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText
import com.example.ui.theme.StatusError
import com.example.voice.VoiceState

@Composable
fun VoiceStudioScreen(
    voiceState: VoiceState,
    rmsLevel: Float,
    partialTranscript: String,
    voiceError: String?,
    streamingReply: String?,
    chatsState: StreamState<List<ChatMessage>>,
    settings: AssistantSettings,
    onBack: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onLocaleChange: (VoiceLocaleOption) -> Unit,
    onGenderChange: (VoiceGenderOption) -> Unit,
    onTtsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val chats = (chatsState as? StreamState.Success)?.data.orEmpty()
    val latestAssistantText = streamingReply?.takeIf { it.isNotBlank() }
        ?: chats.lastOrNull { !it.isFromUser }?.text
    val latestUserText = partialTranscript.takeIf { it.isNotBlank() }
        ?: chats.lastOrNull { it.isFromUser }?.text

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Column {
                    Text("AI Voice Assistant", style = MaterialTheme.typography.titleLarge, color = SilverText)
                    Text("Hands-free multilingual speech & female TTS", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceLocaleOption.entries.forEach { locale ->
                        val selected = settings.voiceLocale == locale
                        FilterChip(
                            selected = selected,
                            onClick = { onLocaleChange(locale) },
                            label = { Text(locale.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkSurfaceBright,
                                selectedLabelColor = CyberTeal,
                                containerColor = DarkSurface,
                                labelColor = MutedSilver
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DarkOutline,
                                selectedBorderColor = CyberTeal
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                SiriVoiceOrb(
                    voiceState = voiceState,
                    rmsLevel = rmsLevel,
                    size = 192.dp,
                    onClick = {
                        when (voiceState) {
                            VoiceState.LISTENING -> onStopListening()
                            VoiceState.SPEAKING -> onStopSpeaking()
                            else -> onStartListening()
                        }
                    }
                )

                Text(
                    text = when (voiceState) {
                        VoiceState.LISTENING -> "Listening in ${settings.voiceLocale.label}… Tap orb to finish"
                        VoiceState.PROCESSING -> "Dark GPT is thinking…"
                        VoiceState.SPEAKING -> "Speaking reply… Tap orb to stop"
                        VoiceState.IDLE -> "Tap the Dark GPT Orb to speak"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = when (voiceState) {
                        VoiceState.LISTENING -> PlasmaMagenta
                        VoiceState.SPEAKING -> CyberTeal
                        else -> NeonViolet
                    },
                    textAlign = TextAlign.Center
                )

                if (!voiceError.isNullOrBlank()) {
                    Surface(
                        color = StatusError.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(voiceError, color = StatusError, modifier = Modifier.padding(12.dp))
                    }
                }

                if (!latestUserText.isNullOrBlank()) {
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, DarkOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("YOU SAID", style = MaterialTheme.typography.labelSmall, color = CyberTeal)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(latestUserText, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        }
                    }
                }

                if (!latestAssistantText.isNullOrBlank()) {
                    Surface(
                        color = DarkSurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("DARK GPT", style = MaterialTheme.typography.labelSmall, color = NeonViolet)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onSpeakText(latestAssistantText) },
                                        border = BorderStroke(1.dp, CyberTeal)
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Replay", color = CyberTeal)
                                    }
                                    if (voiceState == VoiceState.SPEAKING) {
                                        OutlinedButton(
                                            onClick = onStopSpeaking,
                                            border = BorderStroke(1.dp, StatusError)
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = null, tint = StatusError, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Stop", color = StatusError)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(latestAssistantText, style = MaterialTheme.typography.bodyMedium, color = SilverText)
                        }
                    }
                }

                // Voice Settings Card
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, DarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Voice Preferences", style = MaterialTheme.typography.titleSmall, color = SilverText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VoiceGenderOption.entries.forEach { g ->
                                val selected = settings.voiceGender == g
                                FilterChip(
                                    selected = selected,
                                    onClick = { onGenderChange(g) },
                                    label = { Text(g.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DarkSurfaceBright,
                                        selectedLabelColor = PlasmaMagenta,
                                        containerColor = DarkObsidian,
                                        labelColor = MutedSilver
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = DarkOutline,
                                        selectedBorderColor = PlasmaMagenta
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Auto-speak AI responses", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                            Switch(
                                checked = settings.ttsEnabled,
                                onCheckedChange = onTtsChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = NeonViolet,
                                    uncheckedTrackColor = DarkSurfaceBright
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
