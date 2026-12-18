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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "VEX MERCER // CYBER-DECK",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NeonCyan
                    )
                    Text(
                        text = "CREDITS: ₡${save.credits} • ${hud.currentDistrict.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberAmber
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onReturnToTitle,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, TextMuted.copy(alpha = 0.5f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("TITLE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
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

            // 3 Tabs: Story & Factions | Holo-Map | Garage & Cyberware
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = NightPanel,
                contentColor = NeonCyan
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("STORY", style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("HOLO-MAP", style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("GARAGE", style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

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

@Composable
private fun StoryAndFactionsTab(
    save: CampaignSaveEntity,
    onStartMissionDirect: (String) -> Unit,
    onAutopilotMission: () -> Unit,
    onCompleteContract: (FactionId) -> Unit
) {
    val completedSet = save.completedMissionsCsv.split(",").filter { it.isNotBlank() }.toSet()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (save.endingUnlocked.isNotBlank()) {
            item {
                Surface(
                    color = NetEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NetEmerald),
                    shape = CutCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("CAMPAIGN ENDING UNLOCKED", style = MaterialTheme.typography.labelSmall, color = NetEmerald)
                        Text(
                            text = save.endingUnlocked.replace("ENDING_", "").replace("_", " "),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIce
                        )
                    }
                }
            }
        }

        item {
            Text("FACTION STANDING & SYNDICATE CONTRACTS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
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

            Surface(
                color = NightPanel,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                shape = CutCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = imgRes),
                        contentDescription = faction.displayName,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CutCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(faction.displayName, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                        Text("${faction.leaderName} • Rep: $rep", style = MaterialTheme.typography.labelSmall, color = TextIce)
                        LinearProgressIndicator(
                            progress = { ((rep + 100) / 200f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = accent,
                            trackColor = VoidObsidian
                        )
                        Text(faction.perkSummary, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                    OutlinedButton(
                        onClick = { onCompleteContract(faction) },
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("CONTRACT", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("STORY CAMPAIGN CHAPTERS", style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
        }

        items(StoryCampaign.orderedMissionIds) { missionId ->
            val m = StoryCampaign.missions[missionId] ?: return@items
            val isDone = completedSet.contains(m.id)
            val isCurrent = save.currentMissionId == m.id && !isDone
            val borderCol = when {
                isCurrent -> NeonCyan
                isDone -> NetEmerald.copy(alpha = 0.6f)
                else -> TextMuted.copy(alpha = 0.3f)
            }

            Surface(
                color = NightSurface,
                border = BorderStroke(1.dp, borderCol),
                shape = CutCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Text(m.title, style = MaterialTheme.typography.titleLarge, color = TextIce)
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

@Composable
private fun HoloMapTab(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onFastTravelDistrict: (DistrictId) -> Unit,
    onAutopilotMission: () -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = NightPanel,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                shape = CutCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    val w = size.width
                    val h = size.height
                    val half = CityWorldData.WORLD_HALF_EXTENT

                    // Quadrant divider lines
                    drawLine(NeonCyan.copy(alpha = 0.3f), Offset(w / 2f, 0f), Offset(w / 2f, h), 2f)
                    drawLine(NeonCyan.copy(alpha = 0.3f), Offset(0f, h / 2f), Offset(w, h / 2f), 2f)

                    // District centers
                    DistrictId.entries.forEach { d ->
                        val dx = w / 2f + (d.centerX / half) * (w / 2f)
                        val dy = h / 2f + (d.centerZ / half) * (h / 2f)
                        drawCircle(Color(d.accentHex).copy(alpha = 0.25f), radius = 26f, center = Offset(dx, dy))
                    }

                    // Active beacon
                    if (activeMission != null) {
                        val bx = w / 2f + (activeMission.beaconX / half) * (w / 2f)
                        val by = h / 2f + (activeMission.beaconZ / half) * (h / 2f)
                        drawCircle(NeonMagenta, radius = 10f, center = Offset(bx, by))
                    }

                    // Player position
                    val px = (w / 2f + (hud.playerX / half) * (w / 2f)).coerceIn(8f, w - 8f)
                    val py = (h / 2f + (hud.playerZ / half) * (h / 2f)).coerceIn(8f, h - 8f)
                    drawCircle(NetEmerald, radius = 8f, center = Offset(px, py))
                }
            }
        }

        if (activeMission != null) {
            item {
                Button(
                    onClick = onAutopilotMission,
                    shape = CutCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextIce),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.FlightTakeoff, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AUTOPILOT TO ACTIVE MISSION (${activeMission.title.uppercase()})", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item {
            Text("FAST-TRAVEL SKYWAY SECTORS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
        }

        items(DistrictId.entries) { district ->
            val accent = Color(district.accentHex)
            Surface(
                color = NightSurface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                shape = CutCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(district.displayName, style = MaterialTheme.typography.titleMedium, color = accent)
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

@Composable
private fun GarageAndCyberwareTab(
    save: CampaignSaveEntity,
    onBuyOrEquipVehicle: (VehicleType) -> Unit,
    onBuyCyberware: (CyberwareId) -> Unit
) {
    val unlockedVehicles = save.unlockedVehiclesCsv.split(",").filter { it.isNotBlank() }.toSet()
    val unlockedMods = save.unlockedCyberwareCsv.split(",").filter { it.isNotBlank() }.toSet()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("FLYING HOVERCAR FLEET", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
        }

        items(VehicleType.entries) { v ->
            val isUnlocked = unlockedVehicles.contains(v.name)
            val isEquipped = save.equippedVehicle == v.name
            val accent = Color(v.neonColorRgb[0], v.neonColorRgb[1], v.neonColorRgb[2])

            Surface(
                color = NightSurface,
                border = BorderStroke(1.dp, if (isEquipped) NetEmerald else accent.copy(alpha = 0.5f)),
                shape = CutCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(v.displayName, style = MaterialTheme.typography.titleMedium, color = TextIce, fontWeight = FontWeight.Bold)
                        Text(v.description, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        Text(
                            text = "TOP ${(v.topSpeed * 3.8f).toInt()} KM/H • CLIMB ${v.climbSpeed.toInt()}M/S • +${v.armorBonus} HP",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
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

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("BLACK-MARKET CYBERWARE", style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
        }

        items(CyberwareId.entries) { mod ->
            val owned = unlockedMods.contains(mod.name)
            Surface(
                color = NightSurface,
                border = BorderStroke(1.dp, if (owned) NetEmerald else NeonMagenta.copy(alpha = 0.5f)),
                shape = CutCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(mod.displayName, style = MaterialTheme.typography.titleMedium, color = TextIce)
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
