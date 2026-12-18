package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.FactionId
import com.example.story.DialogueNode
import com.example.story.StoryChoice
import com.example.story.StoryMission
import com.example.ui.components.CyberGridBackdrop
import com.example.ui.components.CyberPanel
import com.example.ui.components.VoiceSpectrumVisualizer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NetEmerald
import com.example.ui.theme.NightSurface
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidObsidian

@Composable
fun DialogueOverlay(
    mission: StoryMission,
    node: DialogueNode,
    isSpeaking: Boolean,
    isVoiceMuted: Boolean,
    narrateStageDirections: Boolean,
    activeDeliveryLabel: String,
    onToggleMute: () -> Unit,
    onToggleNarrationMode: () -> Unit,
    onReplayVoice: () -> Unit,
    onContinueAuto: () -> Unit,
    onSelectChoice: (StoryChoice) -> Unit,
    onMinimizeToCity: () -> Unit
) {
    BackHandler { onMinimizeToCity() }

    val accent = when (node.faction) {
        FactionId.CHROME_VIPERS -> NeonMagenta
        FactionId.AETHELGARD_CORP -> CyberAmber
        FactionId.GHOST_PROTOCOL -> NetEmerald
        null -> NeonCyan
    }

    val portraitRes = when (node.faction) {
        FactionId.CHROME_VIPERS -> R.drawable.img_faction_syndicate_1797606768629
        FactionId.AETHELGARD_CORP -> R.drawable.img_faction_corp_1797606768627
        FactionId.GHOST_PROTOCOL -> R.drawable.img_faction_netrunners_1797606769891
        null -> R.drawable.img_hero_keyart_1797606768124
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val voicePulse by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.80f))
    ) {
        CyberGridBackdrop(accent = accent, secondary = NeonCyan)

        CyberPanel(
            accent = accent,
            cornerCut = 14.dp,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Neural Comms Channel Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            shape = CutCornerShape(4.dp)
                        ) {
                            Text(
                                text = "ENCRYPTED COMMS // ${mission.actLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = mission.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIce,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onToggleNarrationMode,
                            color = VoidObsidian.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("narration_mode_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (narrateStageDirections) "VOICE: FULL SCENE" else "VOICE: LINES ONLY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                        IconButton(onClick = onMinimizeToCity) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Return to city",
                                tint = TextMuted
                            )
                        }
                    }
                }

                // Two-Column Widescreen Body
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column: Portrait + Speaker Identity + Live Voice Spectrum
                    Column(
                        modifier = Modifier
                            .weight(0.36f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = VoidObsidian,
                                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                                shape = CutCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Image(
                                    painter = painterResource(id = portraitRes),
                                    contentDescription = "${node.speaker} portrait",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(126.dp)
                                        .clip(CutCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Text(
                                text = node.speaker,
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextIce
                            )
                            Text(
                                text = node.speakerRole,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }

                        // Voice Acting Telemetry & Equalizer Controls
                        Surface(
                            color = NightSurface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(
                                                    if (isSpeaking && !isVoiceMuted) accent.copy(alpha = voicePulse)
                                                    else TextMuted.copy(alpha = 0.35f),
                                                    shape = CutCornerShape(2.dp)
                                                )
                                        )
                                        Text(
                                            text = when {
                                                isVoiceMuted -> "MUTED"
                                                isSpeaking -> activeDeliveryLabel
                                                else -> "VOICE CAST READY"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSpeaking && !isVoiceMuted) accent else TextMuted,
                                            maxLines = 1
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = onReplayVoice,
                                            modifier = Modifier.testTag("replay_voice_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Replay,
                                                contentDescription = "Replay character voice",
                                                tint = accent
                                            )
                                        }
                                        IconButton(
                                            onClick = onToggleMute,
                                            modifier = Modifier.testTag("toggle_voice_mute_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isVoiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Toggle voice acting audio",
                                                tint = if (isVoiceMuted) TextMuted else accent
                                            )
                                        }
                                    }
                                }

                                VoiceSpectrumVisualizer(
                                    isActive = isSpeaking && !isVoiceMuted,
                                    accent = accent,
                                    barCount = 18,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Right Column: Narrative Feed & Numbered Tactical Choice Cards
                    Column(
                        modifier = Modifier
                            .weight(0.64f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = NightSurface.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            shape = CutCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = node.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextIce,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (node.choices.isEmpty() && node.autoContinueNodeId != null) {
                            Button(
                                onClick = onContinueAuto,
                                shape = CutCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidObsidian),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("dialogue_continue_button")
                            ) {
                                Text("CONTINUE TRANSMISSION", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                node.choices.forEachIndexed { idx, choice ->
                                    Surface(
                                        onClick = { onSelectChoice(choice) },
                                        color = NightSurface,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
                                        shape = CutCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dialogue_choice_$idx")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "[0${idx + 1}] ${choice.label}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextIce,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    if (choice.creditsDelta != 0) {
                                                        ChoiceImpactTag(
                                                            "${if (choice.creditsDelta > 0) "+" else ""}₡${choice.creditsDelta}",
                                                            CyberAmber
                                                        )
                                                    }
                                                    if (choice.vipersRepDelta != 0) {
                                                        ChoiceImpactTag(
                                                            "VIPERS ${if (choice.vipersRepDelta > 0) "+" else ""}${choice.vipersRepDelta}",
                                                            NeonMagenta
                                                        )
                                                    }
                                                    if (choice.corpRepDelta != 0) {
                                                        ChoiceImpactTag(
                                                            "CORP ${if (choice.corpRepDelta > 0) "+" else ""}${choice.corpRepDelta}",
                                                            CyberAmber
                                                        )
                                                    }
                                                    if (choice.ghostRepDelta != 0) {
                                                        ChoiceImpactTag(
                                                            "GHOST ${if (choice.ghostRepDelta > 0) "+" else ""}${choice.ghostRepDelta}",
                                                            NetEmerald
                                                        )
                                                    }
                                                    if (choice.wantedDelta > 0) {
                                                        ChoiceImpactTag("+${choice.wantedDelta}★", CrimsonAlert)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = choice.emotionalSubtext,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceImpactTag(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = CutCornerShape(4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
