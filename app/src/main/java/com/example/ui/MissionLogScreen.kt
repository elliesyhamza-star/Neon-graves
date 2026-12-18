package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.CampaignSaveEntity
import com.example.game.FactionId
import com.example.game.HudSnapshot
import com.example.story.ChapterStatus
import com.example.story.DecisionPointRecord
import com.example.story.FactionStandingDetail
import com.example.story.MissionLogAnalyzer
import com.example.story.MissionLogEntry
import com.example.story.StoryChoice
import com.example.ui.components.CyberGridBackdrop
import com.example.ui.components.CyberPanel
import com.example.ui.components.SegmentedTelemetryBar
import com.example.ui.components.TelemetryStatCell
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NetEmerald
import com.example.ui.theme.NightPanel
import com.example.ui.theme.NightSurface
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidObsidian

private enum class MissionFilter(val label: String) {
    ALL("ALL"),
    ACTIVE("ACTIVE"),
    DONE("DONE")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionLogScreen(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onClose: () -> Unit,
    onOpenCyberDeck: () -> Unit,
    onAutopilotMission: () -> Unit,
    onStartMissionDirect: (String) -> Unit,
    onCompleteContract: (FactionId) -> Unit
) {
    BackHandler { onClose() }

    val entries = remember(save.currentMissionId, save.completedMissionsCsv, save.choiceFlagsCsv) {
        MissionLogAnalyzer.buildMissionLogEntries(save)
    }
    val factions = remember(save.vipersRep, save.corpRep, save.ghostRep) {
        MissionLogAnalyzer.analyzeFactions(save)
    }
    val stats = remember(entries) {
        MissionLogAnalyzer.computeStats(entries)
    }

    var filter by remember { mutableStateOf(MissionFilter.ALL) }
    var selectedMissionId by remember(save.currentMissionId) {
        mutableStateOf(save.currentMissionId)
    }
    var rightPaneTab by remember { mutableIntStateOf(0) } // 0 = Chapter Detail, 1 = Factions, 2 = Choice Ledger

    val filteredEntries = remember(entries, filter) {
        when (filter) {
            MissionFilter.ALL -> entries
            MissionFilter.ACTIVE -> entries.filter { it.status == ChapterStatus.ACTIVE }
            MissionFilter.DONE -> entries.filter { it.status == ChapterStatus.COMPLETED }
        }
    }

    val selectedEntry = entries.firstOrNull { it.mission.id == selectedMissionId }
        ?: entries.firstOrNull()
    val activeEntry = entries.firstOrNull { it.status == ChapterStatus.ACTIVE }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.95f))
    ) {
        CyberGridBackdrop(accent = NeonCyan, secondary = NeonMagenta)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .widthIn(max = 960.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(
                            text = "NEURAL DOSSIER // MISSION LOG",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NeonCyan
                        )
                        Text(
                            text = "CHAPTERS ${stats.completedCount}/${stats.totalChapters} • CHOICES RECORDED ${stats.recordedChoicesCount}/${stats.totalDecisionPoints}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    TelemetryStatCell(
                        label = "CREDITS",
                        value = "₡${save.credits}",
                        accent = CyberAmber
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCyberDeck,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mission_log_cyberdeck_button")
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CYBER-DECK", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_mission_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Mission Log",
                            tint = NeonCyan
                        )
                    }
                }
            }

            // Two-Column Widescreen Body
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT COLUMN: Active Objective Card + Filterable Chapter List
                Column(
                    modifier = Modifier
                        .weight(0.39f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Active Objective Spotlight OR Campaign Ending Badge
                    if (activeEntry != null) {
                        CyberPanel(accent = NeonMagenta, cornerCut = 10.dp) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ACTIVE OBJECTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonMagenta
                                    )
                                    Text(
                                        text = "${hud.distanceToObjective.coerceAtLeast(0)}M AWAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                                Text(
                                    text = activeEntry.mission.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextIce,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activeEntry.mission.hudObjective,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onAutopilotMission,
                                        shape = CutCornerShape(6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidObsidian),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("mission_log_autopilot_button")
                                    ) {
                                        Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("FLY", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onStartMissionDirect(activeEntry.mission.id) },
                                        shape = CutCornerShape(6.dp),
                                        border = BorderStroke(1.dp, NeonMagenta),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("mission_log_play_active_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ENGAGE", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                                    }
                                }
                            }
                        }
                    } else if (save.endingUnlocked.isNotBlank()) {
                        CyberPanel(accent = NetEmerald, cornerCut = 10.dp) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("CAMPAIGN COMPLETED", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                                Text(
                                    text = save.endingUnlocked.replace("ENDING_", "").replace("_", " "),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextIce,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Free roam active — replay chapters or run faction contracts.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    // Filter Chips Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MissionFilter.entries.forEach { f ->
                            val selected = filter == f
                            Surface(
                                onClick = { filter = f },
                                color = if (selected) NeonCyan.copy(alpha = 0.22f) else NightPanel,
                                border = BorderStroke(1.dp, if (selected) NeonCyan else TextMuted.copy(alpha = 0.35f)),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("mission_filter_${f.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = f.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) NeonCyan else TextMuted
                                    )
                                }
                            }
                        }
                    }

                    // Chapter Timeline List
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (filteredEntries.isEmpty()) {
                            item {
                                Surface(
                                    color = NightSurface,
                                    border = BorderStroke(1.dp, TextMuted.copy(alpha = 0.3f)),
                                    shape = CutCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No chapters match this filter yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredEntries, key = { it.mission.id }) { entry ->
                                ChapterTimelineItem(
                                    entry = entry,
                                    isSelected = entry.mission.id == selectedMissionId,
                                    onSelect = {
                                        selectedMissionId = entry.mission.id
                                        rightPaneTab = 0
                                    }
                                )
                            }
                        }
                    }
                }

                // RIGHT COLUMN: Tabbed Inspector (Chapter Detail | Faction Rep | Choice Ledger)
                Column(
                    modifier = Modifier
                        .weight(0.61f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InspectorTabButton(
                            label = "01 CHAPTER DETAIL",
                            icon = Icons.Default.Flag,
                            selected = rightPaneTab == 0,
                            accent = NeonCyan,
                            testTag = "log_tab_detail",
                            modifier = Modifier.weight(1f),
                            onClick = { rightPaneTab = 0 }
                        )
                        InspectorTabButton(
                            label = "02 FACTIONS",
                            icon = Icons.Default.Groups,
                            selected = rightPaneTab == 1,
                            accent = CyberAmber,
                            testTag = "log_tab_factions",
                            modifier = Modifier.weight(0.88f),
                            onClick = { rightPaneTab = 1 }
                        )
                        InspectorTabButton(
                            label = "03 CHOICES",
                            icon = Icons.AutoMirrored.Filled.AltRoute,
                            selected = rightPaneTab == 2,
                            accent = NeonMagenta,
                            testTag = "log_tab_choices",
                            modifier = Modifier.weight(0.88f),
                            onClick = { rightPaneTab = 2 }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        when (rightPaneTab) {
                            0 -> selectedEntry?.let {
                                ChapterDetailInspector(
                                    entry = it,
                                    onAutopilotMission = onAutopilotMission,
                                    onStartMissionDirect = onStartMissionDirect
                                )
                            }
                            1 -> FactionReputationInspector(
                                factions = factions,
                                onCompleteContract = onCompleteContract
                            )
                            2 -> BranchingChoiceLedger(
                                entries = entries,
                                endingUnlocked = save.endingUnlocked,
                                choiceFlagsCsv = save.choiceFlagsCsv
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.22f) else NightPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (selected) accent else TextMuted.copy(alpha = 0.32f)),
        shape = CutCornerShape(6.dp),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextIce,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChapterTimelineItem(
    entry: MissionLogEntry,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val statusColor = when (entry.status) {
        ChapterStatus.ACTIVE -> NeonCyan
        ChapterStatus.COMPLETED -> NetEmerald
        ChapterStatus.LOCKED -> TextMuted
    }
    val resolvedCount = entry.decisionPoints.count { it.resolvedChoice != null }

    Surface(
        onClick = onSelect,
        color = if (isSelected) statusColor.copy(alpha = 0.16f) else NightSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) statusColor else statusColor.copy(alpha = 0.4f)
        ),
        shape = CutCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_item_${entry.mission.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (entry.status) {
                    ChapterStatus.COMPLETED -> Icons.Default.CheckCircle
                    ChapterStatus.ACTIVE -> Icons.Default.RadioButtonUnchecked
                    ChapterStatus.LOCKED -> Icons.Default.Lock
                },
                contentDescription = entry.status.name,
                tint = statusColor,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.mission.actLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    maxLines = 1
                )
                Text(
                    text = entry.mission.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextIce,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "${entry.mission.district.displayName} • $resolvedCount/${entry.decisionPoints.size} Decisions",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun ChapterDetailInspector(
    entry: MissionLogEntry,
    onAutopilotMission: () -> Unit,
    onStartMissionDirect: (String) -> Unit
) {
    val m = entry.mission
    val statusColor = when (entry.status) {
        ChapterStatus.ACTIVE -> NeonCyan
        ChapterStatus.COMPLETED -> NetEmerald
        ChapterStatus.LOCKED -> TextMuted
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CyberPanel(accent = statusColor, cornerCut = 10.dp) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(m.actLabel, style = MaterialTheme.typography.labelSmall, color = statusColor)
                        Surface(
                            color = statusColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, statusColor),
                            shape = CutCornerShape(4.dp)
                        ) {
                            Text(
                                text = entry.status.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(m.title, style = MaterialTheme.typography.headlineSmall, color = TextIce)
                    Text(m.summary, style = MaterialTheme.typography.bodyMedium, color = TextMuted)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryStatCell(
                            label = "DISTRICT",
                            value = m.district.displayName.uppercase(),
                            accent = Color(m.district.accentHex),
                            modifier = Modifier.weight(1.1f)
                        )
                        TelemetryStatCell(
                            label = "COORDS",
                            value = "${m.beaconX.toInt()},${m.beaconZ.toInt()} (${m.beaconY.toInt()}M)",
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryStatCell(
                            label = "PAYOUT",
                            value = "₡${m.rewardCredits}",
                            accent = CyberAmber,
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    if (entry.status == ChapterStatus.ACTIVE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onAutopilotMission,
                                shape = CutCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidObsidian),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("FLY TO BEACON", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { onStartMissionDirect(m.id) },
                                shape = CutCornerShape(6.dp),
                                border = BorderStroke(1.dp, NeonMagenta),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("PLAY SCENE", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                            }
                        }
                    } else if (entry.status == ChapterStatus.COMPLETED) {
                        OutlinedButton(
                            onClick = { onStartMissionDirect(m.id) },
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, NetEmerald),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("REPLAY CHAPTER SCENE", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "BRANCHING STORY CHOICES IN CHAPTER",
                style = MaterialTheme.typography.labelLarge,
                color = NeonMagenta
            )
        }

        items(entry.decisionPoints, key = { "${it.missionId}_${it.nodeId}" }) { dp ->
            DecisionPointCard(dp)
        }
    }
}

@Composable
private fun FactionReputationInspector(
    factions: List<FactionStandingDetail>,
    onCompleteContract: (FactionId) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "FACTION REPUTATION LEVELS & PERK THRESHOLDS",
                style = MaterialTheme.typography.labelLarge,
                color = CyberAmber
            )
        }

        items(factions, key = { it.faction.name }) { detail ->
            val f = detail.faction
            val accent = Color(f.accentHex)
            val tierColor = Color(detail.tier.colorHex)
            val imgRes = when (f) {
                FactionId.CHROME_VIPERS -> R.drawable.img_faction_syndicate_1797606768629
                FactionId.AETHELGARD_CORP -> R.drawable.img_faction_corp_1797606768627
                FactionId.GHOST_PROTOCOL -> R.drawable.img_faction_netrunners_1797606769891
            }

            CyberPanel(accent = accent, cornerCut = 10.dp, showScanlines = false) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = imgRes),
                            contentDescription = f.displayName,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CutCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = f.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = tierColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, tierColor),
                                    shape = CutCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${detail.tier.label} (${detail.rep})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tierColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("${f.leaderName} — \"${f.tagline}\"", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            SegmentedTelemetryBar(
                                progress = detail.normalizedProgress,
                                accent = accent,
                                segments = 16,
                                modifier = Modifier.fillMaxWidth(),
                                height = 7.dp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (detail.perkUnlocked) "PERK ACTIVE: ${f.perkSummary}"
                                else "PERK LOCKED (25+ REP): ${f.perkSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (detail.perkUnlocked) NetEmerald else TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onCompleteContract(f) },
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mission_log_contract_${f.name.lowercase()}")
                        ) {
                            Text("RUN CONTRACT (+10)", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BranchingChoiceLedger(
    entries: List<MissionLogEntry>,
    endingUnlocked: String,
    choiceFlagsCsv: String
) {
    val activeFlags = remember(choiceFlagsCsv) {
        choiceFlagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "CAMPAIGN DECISION TREE & BUTTERFLY EFFECT",
                style = MaterialTheme.typography.labelLarge,
                color = NeonMagenta
            )
        }

        if (endingUnlocked.isNotBlank()) {
            item {
                CyberPanel(accent = NetEmerald, cornerCut = 8.dp) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("FINAL OUTCOME REACHED", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                        Text(
                            text = endingUnlocked.replace("ENDING_", "").replace("_", " "),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIce,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        entries.forEach { entry ->
            items(entry.decisionPoints, key = { "ledger_${it.missionId}_${it.nodeId}" }) { dp ->
                DecisionPointCard(dp, showMissionHeader = true)
            }
        }

        if (activeFlags.isNotEmpty()) {
            item {
                CyberPanel(accent = NeonCyan, cornerCut = 8.dp, showScanlines = false) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("RECORDED STORY FLAGS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            activeFlags.forEach { flag ->
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                                    shape = CutCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = flag.replace("_", " "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextIce,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DecisionPointCard(
    dp: DecisionPointRecord,
    showMissionHeader: Boolean = false
) {
    val isResolved = dp.resolvedChoice != null
    val cardAccent = if (isResolved) NetEmerald else NeonMagenta

    CyberPanel(
        accent = cardAccent,
        backgroundColor = NightSurface.copy(alpha = 0.90f),
        cornerCut = 8.dp,
        showScanlines = false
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
                Text(
                    text = if (showMissionHeader) "${dp.missionTitle.uppercase()} // ${dp.speaker}"
                    else "DECISION PROMPT // ${dp.speaker}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cardAccent
                )
                Text(
                    text = if (isResolved) "DECIDED" else "PENDING",
                    style = MaterialTheme.typography.labelSmall,
                    color = cardAccent
                )
            }

            dp.branches.forEach { branch ->
                val chosen = branch.wasChosen
                val choice = branch.choice
                val borderCol = when {
                    chosen -> NetEmerald
                    isResolved -> TextMuted.copy(alpha = 0.25f)
                    else -> NeonCyan.copy(alpha = 0.45f)
                }

                Surface(
                    color = if (chosen) NetEmerald.copy(alpha = 0.14f) else VoidObsidian.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, borderCol),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (chosen || !isResolved) TextIce else TextMuted,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    chosen -> "CHOSEN"
                                    isResolved -> "SKIPPED"
                                    else -> "OPTION"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (chosen) NetEmerald else TextMuted
                            )
                        }
                        Text(
                            text = choice.emotionalSubtext,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ChoiceDeltaPill("₡", choice.creditsDelta, CyberAmber)
                            ChoiceDeltaPill("VIPERS ", choice.vipersRepDelta, NeonMagenta)
                            ChoiceDeltaPill("CORP ", choice.corpRepDelta, CyberAmber)
                            ChoiceDeltaPill("GHOST ", choice.ghostRepDelta, NetEmerald)
                            if (choice.wantedDelta > 0) {
                                ChoiceDeltaPill("NCPD +${choice.wantedDelta}★", choice.wantedDelta, CrimsonAlert, showZeroPrefix = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceDeltaPill(
    prefix: String,
    delta: Int,
    accent: Color,
    showZeroPrefix: Boolean = true
) {
    if (delta == 0) return
    val text = if (showZeroPrefix) {
        "$prefix${if (delta > 0) "+" else ""}$delta"
    } else {
        prefix
    }
    Surface(
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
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
