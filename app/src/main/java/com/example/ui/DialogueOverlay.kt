package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NetEmerald
import com.example.ui.theme.NightPanel
import com.example.ui.theme.NightSurface
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidObsidian

@Composable
fun DialogueOverlay(
    mission: StoryMission,
    node: DialogueNode,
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
        null -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            color = NightPanel.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
            shape = CutCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Act & Title strip
                Text(
                    text = "${mission.actLabel} // ${mission.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )

                // Speaker Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (portraitRes != null) {
                        Image(
                            painter = painterResource(id = portraitRes),
                            contentDescription = "${node.speaker} portrait",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CutCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column {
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
                }

                // Story Dialogue Body
                Surface(
                    color = NightSurface.copy(alpha = 0.8f),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = node.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextIce,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // Auto-continue or Branching Choices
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
                        Text("CONTINUE", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        node.choices.forEachIndexed { idx, choice ->
                            Surface(
                                onClick = { onSelectChoice(choice) },
                                color = NightSurface,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                shape = CutCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dialogue_choice_$idx")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = choice.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextIce,
                                        fontWeight = FontWeight.Bold
                                    )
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

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
