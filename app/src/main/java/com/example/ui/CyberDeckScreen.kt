package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.People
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CampaignSaveEntity
import com.example.game.CityWorldData
import com.example.game.CyberwareId
import com.example.game.DistrictId
import com.example.game.FactionId
import com.example.game.HudSnapshot
import com.example.game.VehicleType
import com.example.story.StoryCampaign
import com.example.ui.components.CyberGridBackdrop
import com.example.ui.components.CyberPanel
import com.example.ui.components.SegmentedTelemetryBar
import com.example.ui.components.TelemetryStatCell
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
fun CyberDeckScreen(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onClose: () -> Unit,
    onReturnToTitle: () -> Unit,
    onOpenMissionLog: () -> Unit = {},
    onAutopilotMission: () -> Unit,
    onStartMissionDirect: (String) -> Unit,
    onFastTravelDistrict: (DistrictId) -> Unit,
    onBuyOrEquipVehicle: (VehicleType) -> Unit,
    onBuyCyberware: (CyberwareId) -> Unit,
    onCompleteContract: (FactionId) -> Unit
) {
    BackHandler { onClose() }
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.94f))
    ) {
        CyberGridBackdrop(accent = NeonCyan, secondary = NeonMagenta)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .widthIn(max = 940.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header & Live Telemetry Bar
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
                            text = "VEX MERCER // CYBER-DECK OS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NeonCyan
                        )
                        Text(
                            text = "${hud.currentDistrict.displayName.uppercase()} • HULL ${hud.health}/${hud.maxHealth}",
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

                // Beveled Tactical Tab Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CyberDeckTabChip(
                        index = 0,
                        selected = selectedTab == 0,
                        label = "01 STORY",
                        icon = Icons.Default.People,
                        accent = NeonCyan,
                        onClick = { selectedTab = 0 }
                    )
                    CyberDeckTabChip(
                        index = 1,
                        selected = selectedTab == 1,
                        label = "02 HOLO-MAP",
                        icon = Icons.Default.Map,
                        accent = NeonMagenta,
                        onClick = { selectedTab = 1 }
                    )
                    CyberDeckTabChip(
                        index = 2,
                        selected = selectedTab == 2,
                        label = "03 GARAGE",
                        icon = Icons.Default.Memory,
                        accent = NetEmerald,
                        onClick = { selectedTab = 2 }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenMissionLog,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, NetEmerald.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cyberdeck_mission_log_button")
                    ) {
                        Text("LOGS", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                    }
                    OutlinedButton(
                        onClick = onReturnToTitle,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, TextMuted.copy(alpha = 0.5f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("MENU", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_cyberdeck_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Return to city",
                            tint = NeonMagenta
                        )
                    }
                }
            }

            // Tab Body (Widescreen Two-Column Splits)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> StoryAndFactionsTab(
                        save = save,
                        onStartMissionDirect = onStartMissionDirect,
                        onAutopilotMission = onAutopilotMission,
                        onCompleteContract = onCompleteContract
                    )
                    1 -> HoloMapTab(
                        save = save,
                        hud = hud,
                        onFastTravelDistrict = onFastTravelDistrict,
                        onAutopilotMission = onAutopilotMission
                    )
                    2 -> GarageAndCyberwareTab(
                        save = save,
                        onBuyOrEquipVehicle = onBuyOrEquipVehicle,
                        onBuyCyberware = onBuyCyberware
                    )
                }
            }
        }
    }
}

@Composable
private fun CyberDeckTabChip(
    index: Int,
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.22f) else NightPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (selected) accent else TextMuted.copy(alpha = 0.3f)),
        shape = CutCornerShape(6.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag("cyberdeck_tab_$index")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextIce
            )
        }
    }
}

@Composable
private fun StoryAndFactionsTab(
    save: CampaignSaveEntity,
    onStartMissionDirect: (String) -> Unit,
    onAutopilotMission: () -> Unit,
    onCompleteContract: (FactionId) -> Unit
) {
    val completedSet = save.completedMissionsCsv.split(",").filter { it.isNotBlank() }.toSet()

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Column: Factions & Contracts
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
        ) {
            if (save.endingUnlocked.isNotBlank()) {
                item {
                    CyberPanel(accent = NetEmerald, cornerCut = 8.dp) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("ENDING UNLOCKED", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                            Text(
                                text = save.endingUnlocked.replace("ENDING_", "").replace("_", " "),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIce,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Text("FACTION STANDING & CONTRACTS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
            }

            items(FactionId.entries) { faction ->
                val rep = when (faction) {
                    FactionId.CHROME_VIPERS -> save.vipersRep
                    FactionId.AETHELGARD_CORP -> save.corpRep
                    FactionId.GHOST_PROTOCOL -> save.ghostRep
                }
                val accent = Color(faction.accentHex)
                val imgRes = when (faction) {
                    FactionId.CHROME_VIPERS -> R.drawable.img_faction_syndicate_1797606768629
                    FactionId.AETHELGARD_CORP -> R.drawable.img_faction_corp_1797606768627
                    FactionId.GHOST_PROTOCOL -> R.drawable.img_faction_netrunners_1797606769891
                }

                CyberPanel(accent = accent, cornerCut = 8.dp, showScanlines = false) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = imgRes),
                            contentDescription = faction.displayName,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CutCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(faction.displayName, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                            Text("${faction.leaderName} • REP $rep", style = MaterialTheme.typography.labelSmall, color = TextIce)
                            SegmentedTelemetryBar(
                                progress = ((rep + 100) / 200f).coerceIn(0f, 1f),
                                accent = accent,
                                segments = 10,
                                modifier = Modifier.fillMaxWidth(),
                                height = 5.dp
                            )
                            Text(faction.perkSummary, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        OutlinedButton(
                            onClick = { onCompleteContract(faction) },
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("JOB", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }
        }

        // Right Column: Story Campaign Chapters
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
        ) {
            item {
                Text("STORY CAMPAIGN CHAPTERS", style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
            }

            items(StoryCampaign.orderedMissionIds) { missionId ->
                val m = StoryCampaign.missions[missionId] ?: return@items
                val isDone = completedSet.contains(m.id)
                val isCurrent = save.currentMissionId == m.id && !isDone
                val borderCol = when {
                    isCurrent -> NeonCyan
                    isDone -> NetEmerald.copy(alpha = 0.7f)
                    else -> TextMuted.copy(alpha = 0.35f)
                }

                CyberPanel(
                    accent = borderCol,
                    backgroundColor = NightSurface.copy(alpha = 0.90f),
                    cornerCut = 8.dp,
                    showScanlines = false
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(m.actLabel, style = MaterialTheme.typography.labelSmall, color = borderCol)
                            Text(
                                text = when {
                                    isDone -> "COMPLETED"
                                    isCurrent -> "ACTIVE"
                                    else -> "LOCKED"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = borderCol
                            )
                        }
                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextIce, fontWeight = FontWeight.Bold)
                        Text(m.summary, style = MaterialTheme.typography.bodyMedium, color = TextMuted)

                        if (isCurrent) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onAutopilotMission,
                                    shape = CutCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidObsidian),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("FLY TO BEACON", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { onStartMissionDirect(m.id) },
                                    shape = CutCornerShape(6.dp),
                                    border = BorderStroke(1.dp, NeonMagenta),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("PLAY SCENE", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                                }
                            }
                        } else if (isDone) {
                            OutlinedButton(
                                onClick = { onStartMissionDirect(m.id) },
                                shape = CutCornerShape(6.dp),
                                border = BorderStroke(1.dp, NetEmerald.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("REPLAY CHAPTER", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoloMapTab(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onFastTravelDistrict: (DistrictId) -> Unit,
    onAutopilotMission: () -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left: Intricate Tactical Holo-Map Grid
        Column(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CyberPanel(
                accent = NeonCyan,
                cornerCut = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val w = size.width
                    val h = size.height
                    val half = CityWorldData.WORLD_HALF_EXTENT

                    // Tactical city grid lines
                    val gridSteps = 8
                    for (i in 1 until gridSteps) {
                        val gx = w * (i.toFloat() / gridSteps)
                        val gy = h * (i.toFloat() / gridSteps)
                        drawLine(NeonCyan.copy(alpha = 0.12f), Offset(gx, 0f), Offset(gx, h), 1f)
                        drawLine(NeonCyan.copy(alpha = 0.12f), Offset(0f, gy), Offset(w, gy), 1f)
                    }

                    // Major avenue crosshairs
                    drawLine(NeonCyan.copy(alpha = 0.45f), Offset(w / 2f, 0f), Offset(w / 2f, h), 2f)
                    drawLine(NeonCyan.copy(alpha = 0.45f), Offset(0f, h / 2f), Offset(w, h / 2f), 2f)

                    // District sector hubs
                    DistrictId.entries.forEach { d ->
                        val dx = w / 2f + (d.centerX / half) * (w / 2f)
                        val dy = h / 2f + (d.centerZ / half) * (h / 2f)
                        val col = Color(d.accentHex)
                        drawCircle(col.copy(alpha = 0.18f), radius = 34f, center = Offset(dx, dy))
                        drawCircle(col.copy(alpha = 0.65f), radius = 34f, center = Offset(dx, dy), style = Stroke(1.5f))
                        drawCircle(col, radius = 5f, center = Offset(dx, dy))
                    }

                    // Active mission beacon target
                    if (activeMission != null) {
                        val bx = w / 2f + (activeMission.beaconX / half) * (w / 2f)
                        val by = h / 2f + (activeMission.beaconZ / half) * (h / 2f)
                        drawCircle(NeonMagenta.copy(alpha = 0.25f), radius = 18f, center = Offset(bx, by))
                        drawCircle(NeonMagenta, radius = 8f, center = Offset(bx, by))
                    }

                    // Player vector
                    val px = (w / 2f + (hud.playerX / half) * (w / 2f)).coerceIn(8f, w - 8f)
                    val py = (h / 2f + (hud.playerZ / half) * (h / 2f)).coerceIn(8f, h - 8f)
                    drawCircle(NetEmerald.copy(alpha = 0.28f), radius = 14f, center = Offset(px, py))
                    drawCircle(NetEmerald, radius = 7f, center = Offset(px, py))
                }
            }

            if (activeMission != null) {
                Button(
                    onClick = onAutopilotMission,
                    shape = CutCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextIce),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.FlightTakeoff, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AUTOPILOT: ${activeMission.title.uppercase()}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Right: Fast-Travel Skyway Sectors
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(0.46f)
                .fillMaxHeight()
        ) {
            item {
                Text("FAST-TRAVEL SKYWAY SECTORS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
            }

            items(DistrictId.entries) { district ->
                val accent = Color(district.accentHex)
                CyberPanel(
                    accent = accent,
                    backgroundColor = NightSurface.copy(alpha = 0.90f),
                    cornerCut = 8.dp,
                    showScanlines = false
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(district.displayName, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                            Text(district.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                        OutlinedButton(
                            onClick = { onFastTravelDistrict(district) },
                            shape = CutCornerShape(6.dp),
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("WARP", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GarageAndCyberwareTab(
    save: CampaignSaveEntity,
    onBuyOrEquipVehicle: (VehicleType) -> Unit,
    onBuyCyberware: (CyberwareId) -> Unit
) {
    val unlockedVehicles = save.unlockedVehiclesCsv.split(",").filter { it.isNotBlank() }.toSet()
    val unlockedMods = save.unlockedCyberwareCsv.split(",").filter { it.isNotBlank() }.toSet()

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left: Hovercar Fleet with Segmented Spec Bars
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
        ) {
            item {
                Text("FLYING HOVERCAR FLEET", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
            }

            items(VehicleType.entries) { v ->
                val isUnlocked = unlockedVehicles.contains(v.name)
                val isEquipped = save.equippedVehicle == v.name
                val accent = Color(v.neonColorRgb[0], v.neonColorRgb[1], v.neonColorRgb[2])

                CyberPanel(
                    accent = if (isEquipped) NetEmerald else accent,
                    backgroundColor = NightSurface.copy(alpha = 0.90f),
                    cornerCut = 8.dp,
                    showScanlines = false
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(v.displayName, style = MaterialTheme.typography.titleMedium, color = TextIce, fontWeight = FontWeight.Bold)
                            Text(v.description, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("SPD", style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.width(26.dp))
                                SegmentedTelemetryBar(
                                    progress = (v.topSpeed / 75f).coerceIn(0f, 1f),
                                    accent = accent,
                                    segments = 8,
                                    modifier = Modifier.width(72.dp),
                                    height = 5.dp
                                )
                                Text("${(v.topSpeed * 3.8f).toInt()} KM/H • +${v.armorBonus} HP", style = MaterialTheme.typography.labelSmall, color = TextIce)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onBuyOrEquipVehicle(v) },
                            enabled = isUnlocked || save.credits >= v.unlockCost,
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEquipped) NetEmerald else accent,
                                contentColor = VoidObsidian
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = when {
                                    isEquipped -> "EQUIPPED"
                                    isUnlocked -> "EQUIP"
                                    else -> "₡${v.unlockCost}"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Right: Black-Market Cyberware Neural Augmentation
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight()
        ) {
            item {
                Text("BLACK-MARKET CYBERWARE", style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
            }

            items(CyberwareId.entries) { mod ->
                val owned = unlockedMods.contains(mod.name)
                CyberPanel(
                    accent = if (owned) NetEmerald else NeonMagenta,
                    backgroundColor = NightSurface.copy(alpha = 0.90f),
                    cornerCut = 8.dp,
                    showScanlines = false
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(mod.displayName, style = MaterialTheme.typography.titleMedium, color = TextIce, fontWeight = FontWeight.Bold)
                            Text(mod.description, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onBuyCyberware(mod) },
                            enabled = !owned && save.credits >= mod.cost,
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (owned) NetEmerald else NeonMagenta,
                                contentColor = VoidObsidian
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (owned) "INSTALLED" else "₡${mod.cost}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
