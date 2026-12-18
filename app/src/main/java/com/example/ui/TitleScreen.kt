package com.example.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.example.R
import com.example.data.CampaignSaveEntity
import com.example.story.StoryCampaign
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NetEmerald
import com.example.ui.theme.NightPanel
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidObsidian

@Composable
fun TitleScreen(
    save: CampaignSaveEntity,
    hasExistingProgress: Boolean,
    onContinue: () -> Unit,
    onNewGame: () -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_keyart_1797606768124),
            contentDescription = "Neon Graves futuristic city skyline with flying hovercars",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidObsidian.copy(alpha = 0.55f),
                            VoidObsidian.copy(alpha = 0.40f),
                            VoidObsidian.copy(alpha = 0.94f),
                            VoidObsidian
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top sector badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = NightPanel.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    shape = CutCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlightTakeoff,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SECTOR 09 // SKYLINE OPEN WORLD",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Main Title & Story Hook
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "NEON",
                    style = MaterialTheme.typography.displayLarge,
                    color = NeonCyan
                )
                Text(
                    text = "GRAVES",
                    style = MaterialTheme.typography.displayLarge,
                    color = NeonMagenta
                )
                Text(
                    text = "Three years after the Blackout of '74, your sister's mind is trapped inside Aethelgard's skyline. Hijack the skyways, choose your allies, and decide who survives the neon rain.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextIce.copy(alpha = 0.92f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 3 Faction Emblems preview strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FactionBadgeChip(
                        drawableId = R.drawable.img_faction_syndicate_1797606768629,
                        label = "VIPERS",
                        accent = NeonMagenta,
                        modifier = Modifier.weight(1f)
                    )
                    FactionBadgeChip(
                        drawableId = R.drawable.img_faction_corp_1797606768627,
                        label = "AETHELGARD",
                        accent = CyberAmber,
                        modifier = Modifier.weight(1f)
                    )
                    FactionBadgeChip(
                        drawableId = R.drawable.img_faction_netrunners_1797606769891,
                        label = "GHOST",
                        accent = NetEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (hasExistingProgress && activeMission != null) {
                    Surface(
                        color = NightPanel.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "SAVED CAMPAIGN // ${activeMission.actLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${activeMission.title} • ₡${save.credits}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIce,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("play_continue_button"),
                    shape = CutCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = VoidObsidian
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasExistingProgress) "CONTINUE CAMPAIGN" else "ENTER NEON GRAVES",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (hasExistingProgress) {
                    OutlinedButton(
                        onClick = onNewGame,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("new_campaign_button"),
                        shape = CutCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "NEW STORY CAMPAIGN",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Text(
                    text = "Drag anywhere on screen to orbit 3D camera • Left stick to move/fly • Board any hovercar",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun FactionBadgeChip(
    drawableId: Int,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = NightPanel.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = CutCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = "$label faction emblem",
                modifier = Modifier
                    .size(28.dp)
                    .clip(CutCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}
