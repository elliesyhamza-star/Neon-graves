package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CampaignSaveEntity
import com.example.game.CityWorldData
import com.example.game.DistrictId
import com.example.game.FactionId
import com.example.game.HudSnapshot
import com.example.game.PhoneBrandCatalog
import com.example.game.VehicleType
import com.example.story.StoryCampaign
import com.example.ui.theme.GtaArmorBlue
import com.example.ui.theme.GtaCardSurface
import com.example.ui.theme.GtaCrimson
import com.example.ui.theme.GtaDivider
import com.example.ui.theme.GtaEmeraldCash
import com.example.ui.theme.GtaGold
import com.example.ui.theme.GtaHealthGreen
import com.example.ui.theme.GtaObsidian
import com.example.ui.theme.GtaPanelDark
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OswaldFamily
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import kotlin.math.min

private enum class PauseMenuTab(
    val title: String,
    val icon: ImageVector
) {
    MAP("Map", Icons.Default.Map),
    GAME("Game", Icons.Default.Gamepad),
    BRIEF("Brief", Icons.Default.Description),
    STATISTICS("Statistics", Icons.Default.BarChart),
    SETTINGS("Settings", Icons.Default.Settings),
    EXIT("Exit", Icons.AutoMirrored.Filled.ExitToApp)
}

@Composable
fun PauseMenuOverlay(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    isVoiceMuted: Boolean,
    isSfxMuted: Boolean,
    narrateStageDirections: Boolean = true,
    selectedPhoneId: String = "PEAR_PHONE_16",
    onResume: () -> Unit,
    onOpenCyberDeck: () -> Unit,
    onOpenMissionLog: () -> Unit = {},
    onAutopilotToMission: () -> Unit = {},
    onFastTravelDistrict: (DistrictId) -> Unit = {},
    onToggleVoiceMute: () -> Unit,
    onToggleSfxMute: () -> Unit,
    onToggleNarrationMode: () -> Unit = {},
    onSelectPhoneBrand: (String) -> Unit = {},
    onRespawnPlaza: () -> Unit,
    onReturnToMainMenu: () -> Unit,
    onExitApp: () -> Unit = onReturnToMainMenu
) {
    BackHandler { onResume() }

    var activeTab by remember { mutableStateOf(PauseMenuTab.GAME) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GtaObsidian.copy(alpha = 0.90f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 980.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Rockstar Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NEON GRAVES",
                        fontFamily = OswaldFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = 1.5.sp,
                        color = TextIce
                    )
                    Text(
                        text = "${hud.currentDistrict.displayName.uppercase()} • ${hud.gameTimeFormatted}",
                        fontFamily = InterFamily,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${save.credits}",
                        fontFamily = OswaldFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = GtaEmeraldCash
                    )
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pause_resume_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESUME", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            // 6-Tab Navigation Bar (Game, Map, Brief, Statistics, Settings, Exit)
            Surface(
                color = GtaPanelDark,
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val orderedTabs = listOf(
                        PauseMenuTab.GAME,
                        PauseMenuTab.MAP,
                        PauseMenuTab.BRIEF,
                        PauseMenuTab.STATISTICS,
                        PauseMenuTab.SETTINGS,
                        PauseMenuTab.EXIT
                    )
                    orderedTabs.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            onClick = { activeTab = tab },
                            color = if (selected) GtaGold.copy(alpha = 0.16f) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pause_tab_${tab.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        tint = if (selected) GtaGold else TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tab.title.uppercase(),
                                        fontFamily = OswaldFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (selected) TextIce else TextMuted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .background(if (selected) GtaGold else Color.Transparent)
                                )
                            }
                        }
                    }
                }
            }

            // Tab Body Area
            Surface(
                color = GtaPanelDark,
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "pause_tab_content"
                ) { tab ->
                    when (tab) {
                        PauseMenuTab.MAP -> PauseMapTab(
                            save = save,
                            hud = hud,
                            onAutopilotToMission = onAutopilotToMission,
                            onFastTravelDistrict = onFastTravelDistrict
                        )
                        PauseMenuTab.GAME -> PauseGameTab(
                            save = save,
                            hud = hud,
                            onResume = onResume,
                            onOpenCyberDeck = onOpenCyberDeck,
                            onOpenMissionLog = onOpenMissionLog,
                            onRespawnPlaza = onRespawnPlaza
                        )
                        PauseMenuTab.BRIEF -> PauseBriefTab(save = save, hud = hud)
                        PauseMenuTab.STATISTICS -> PauseStatsTab(save = save, hud = hud, selectedPhoneId = selectedPhoneId)
                        PauseMenuTab.SETTINGS -> PauseSettingsTab(
                            isVoiceMuted = isVoiceMuted,
                            isSfxMuted = isSfxMuted,
                            narrateStageDirections = narrateStageDirections,
                            selectedPhoneId = selectedPhoneId,
                            onToggleVoiceMute = onToggleVoiceMute,
                            onToggleSfxMute = onToggleSfxMute,
                            onToggleNarrationMode = onToggleNarrationMode,
                            onSelectPhoneBrand = onSelectPhoneBrand
                        )
                        PauseMenuTab.EXIT -> PauseExitTab(
                            onReturnToMainMenu = onReturnToMainMenu,
                            onExitApp = onExitApp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseMapTab(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onAutopilotToMission: () -> Unit,
    onFastTravelDistrict: (DistrictId) -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]
    val missionPending = activeMission != null &&
        !save.completedMissionsCsv.split(",").contains(activeMission.id)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Large Rockstar Interactive City Map
        Surface(
            color = Color(0xFF0E1219),
            border = BorderStroke(1.dp, GtaDivider),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .weight(1.45f)
                .fillMaxHeight()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val scale = (min(size.width, size.height) * 0.46f) / CityWorldData.WORLD_HALF_EXTENT

                    // Grid avenues
                    for (a in listOf(-160f, -120f, -80f, -40f, 0f, 40f, 80f, 120f, 160f)) {
                        drawLine(Color(0xFF232834), Offset(cx + a * scale, 0f), Offset(cx + a * scale, size.height), 2f)
                        drawLine(Color(0xFF232834), Offset(0f, cy + a * scale), Offset(size.width, cy + a * scale), 2f)
                    }

                    // All city blocks
                    for (b in CityWorldData.generateCityBuildings()) {
                        val bx = cx + b.x * scale
                        val bz = cy + b.z * scale
                        val bw = (b.width * scale).coerceAtLeast(3f)
                        val bd = (b.depth * scale).coerceAtLeast(3f)
                        drawRect(
                            color = Color(0xFF2F3646),
                            topLeft = Offset(bx - bw / 2f, bz - bd / 2f),
                            size = Size(bw, bd)
                        )
                    }

                    // District markers
                    for (d in DistrictId.entries) {
                        val dx = cx + d.centerX * scale
                        val dz = cy + d.centerZ * scale
                        drawCircle(Color(d.accentHex).copy(alpha = 0.25f), radius = 14f, center = Offset(dx, dz))
                        drawCircle(Color(d.accentHex), radius = 4f, center = Offset(dx, dz))
                    }

                    // Active mission waypoint
                    if (missionPending && activeMission != null) {
                        val mx = cx + activeMission.beaconX * scale
                        val my = cy + activeMission.beaconZ * scale
                        drawCircle(GtaGold.copy(alpha = 0.35f), radius = 14f, center = Offset(mx, my))
                        drawCircle(GtaGold, radius = 6f, center = Offset(mx, my))
                    }

                    // Player location arrow
                    val px = cx + hud.playerX * scale
                    val py = cy + hud.playerZ * scale
                    rotate(degrees = -hud.playerYaw, pivot = Offset(px, py)) {
                        val p = Path().apply {
                            moveTo(px, py + 9f)
                            lineTo(px - 6f, py - 6f)
                            lineTo(px + 6f, py - 6f)
                            close()
                        }
                        drawPath(p, Color.White)
                    }
                }
                Text(
                    text = "POS X:${hud.playerX.toInt()} Z:${hud.playerZ.toInt()}",
                    fontFamily = InterFamily,
                    fontSize = 10.sp,
                    color = TextIce,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(GtaObsidian.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Right GPS Waypoint & Fast Travel Column
        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("GPS & FAST TRAVEL", fontFamily = OswaldFamily, fontSize = 15.sp, color = GtaGold)
            if (missionPending && activeMission != null) {
                Button(
                    onClick = onAutopilotToMission,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GO TO: ${activeMission.title}", fontFamily = OswaldFamily, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text("DISTRICTS", fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, color = TextMuted)
            DistrictId.entries.forEach { d ->
                OutlinedButton(
                    onClick = { onFastTravelDistrict(d) },
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(d.accentHex).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(d.displayName.uppercase(), fontFamily = OswaldFamily, fontSize = 12.sp, color = Color(d.accentHex))
                }
            }
        }
    }
}

@Composable
private fun PauseGameTab(
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onResume: () -> Unit,
    onOpenCyberDeck: () -> Unit,
    onOpenMissionLog: () -> Unit,
    onRespawnPlaza: () -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("OPERATOR STATUS", fontFamily = OswaldFamily, fontSize = 15.sp, color = GtaGold)
            Surface(
                color = GtaCardSurface,
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Health", fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
                        Text("${hud.health} / ${hud.maxHealth}", fontFamily = OswaldFamily, fontSize = 13.sp, color = GtaHealthGreen)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Armor", fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
                        Text("${hud.armor} / ${hud.maxArmor}", fontFamily = OswaldFamily, fontSize = 13.sp, color = GtaArmorBlue)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Wanted Heat", fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
                        Text(if (hud.wantedStars > 0) "${hud.wantedStars} Stars" else "Clean", fontFamily = OswaldFamily, fontSize = 13.sp, color = if (hud.wantedStars > 0) GtaCrimson else GtaHealthGreen)
                    }
                }
            }
            if (activeMission != null) {
                Surface(
                    color = GtaCardSurface,
                    border = BorderStroke(1.dp, GtaGold.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("ACTIVE OBJECTIVE // ${activeMission.title}", fontFamily = OswaldFamily, fontSize = 12.sp, color = GtaGold)
                        Text(activeMission.hudObjective, fontFamily = InterFamily, fontSize = 12.sp, color = TextIce)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("QUICK ACTIONS", fontFamily = OswaldFamily, fontSize = 15.sp, color = GtaGold)
            OutlinedButton(
                onClick = onOpenMissionLog,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, GtaHealthGreen.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_mission_log_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, tint = GtaHealthGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("MISSION LOG & FACTIONS", fontFamily = OswaldFamily, fontSize = 13.sp, color = GtaHealthGreen)
            }
            OutlinedButton(
                onClick = onOpenCyberDeck,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, GtaGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_cyberdeck_button")
            ) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = GtaGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CYBER-DECK GARAGE & UPGRADES", fontFamily = OswaldFamily, fontSize = 13.sp, color = GtaGold)
            }
            OutlinedButton(
                onClick = onRespawnPlaza,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, GtaDivider),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_respawn_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = TextIce)
                Spacer(modifier = Modifier.width(8.dp))
                Text("RESPAWN AT NEON PLAZA", fontFamily = OswaldFamily, fontSize = 13.sp, color = TextIce)
            }
        }
    }
}

@Composable
private fun PauseBriefTab(save: CampaignSaveEntity, hud: HudSnapshot) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("MISSION & CITY BRIEFING", fontFamily = OswaldFamily, fontSize = 16.sp, color = GtaGold)
        HorizontalDivider(color = GtaDivider)
        if (activeMission != null) {
            Text("${activeMission.actLabel} — ${activeMission.title}", fontFamily = OswaldFamily, fontSize = 15.sp, color = TextIce)
            Text(activeMission.hudObjective, fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
        }
        Text("FACTION REPUTATION", fontFamily = OswaldFamily, fontSize = 14.sp, color = GtaGold)
        BriefRow(FactionId.CHROME_VIPERS.displayName, "${save.vipersRep}", Color(FactionId.CHROME_VIPERS.accentHex))
        BriefRow(FactionId.AETHELGARD_CORP.displayName, "${save.corpRep}", Color(FactionId.AETHELGARD_CORP.accentHex))
        BriefRow(FactionId.GHOST_PROTOCOL.displayName, "${save.ghostRep}", Color(FactionId.GHOST_PROTOCOL.accentHex))
        BriefRow("Active Citizens Nearby", "${hud.activeNpcsCount} NPCs on streets", TextIce)
    }
}

@Composable
private fun PauseStatsTab(save: CampaignSaveEntity, hud: HudSnapshot, selectedPhoneId: String) {
    val completed = save.completedMissionsCsv.split(",").count { it.isNotBlank() }
    val choices = save.choiceFlagsCsv.split(",").count { it.isNotBlank() }
    val vehicles = save.unlockedVehiclesCsv.split(",").count { it.isNotBlank() }
    val device = PhoneBrandCatalog.byId(selectedPhoneId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("PLAYER STATISTICS", fontFamily = OswaldFamily, fontSize = 16.sp, color = GtaGold)
        HorizontalDivider(color = GtaDivider)
        BriefRow("Cash", "$${save.credits}", GtaEmeraldCash)
        BriefRow("Health / Armor", "${hud.health}% / ${hud.armor}%", GtaHealthGreen)
        BriefRow("Campaign Progress", "$completed / ${StoryCampaign.orderedMissionIds.size} Chapters", GtaGold)
        BriefRow("Story Choices Recorded", "$choices decisions", TextIce)
        BriefRow("Vehicles Owned", "$vehicles / ${VehicleType.entries.size}", TextIce)
        BriefRow("Smartphone Handset", "${device.modelName} (${device.ecosystem.osName})", Color(device.accentHex))
        BriefRow("Current Coordinates", "X:${hud.playerX.toInt()} Y:${hud.playerY.toInt()} Z:${hud.playerZ.toInt()}", TextMuted)
    }
}

@Composable
private fun PauseSettingsTab(
    isVoiceMuted: Boolean,
    isSfxMuted: Boolean,
    narrateStageDirections: Boolean,
    selectedPhoneId: String,
    onToggleVoiceMute: () -> Unit,
    onToggleSfxMute: () -> Unit,
    onToggleNarrationMode: () -> Unit,
    onSelectPhoneBrand: (String) -> Unit
) {
    val device = PhoneBrandCatalog.byId(selectedPhoneId)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("AUDIO & CONTROLS", fontFamily = OswaldFamily, fontSize = 16.sp, color = GtaGold)
        HorizontalDivider(color = GtaDivider)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onToggleVoiceMute,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("pause_voice_toggle")
            ) {
                Icon(if (isVoiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = if (isVoiceMuted) TextMuted else GtaHealthGreen)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isVoiceMuted) "VOICE OFF" else "VOICE ON", fontFamily = OswaldFamily, color = TextIce)
            }
            OutlinedButton(
                onClick = onToggleSfxMute,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("pause_sfx_toggle")
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = if (isSfxMuted) TextMuted else GtaGold)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSfxMuted) "SFX OFF" else "SFX ON", fontFamily = OswaldFamily, color = TextIce)
            }
            OutlinedButton(
                onClick = onToggleNarrationMode,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = if (narrateStageDirections) GtaArmorBlue else TextMuted)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (narrateStageDirections) "SCENE VO" else "LINES ONLY", fontFamily = OswaldFamily, color = TextIce)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelectPhoneBrand("PEAR_PHONE_16") },
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (device.id == "PEAR_PHONE_16") GtaArmorBlue else GtaDivider),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Default.PhoneIphone, contentDescription = null, tint = GtaArmorBlue)
                Spacer(modifier = Modifier.width(6.dp))
                Text("PEARPHONE 16 PRO", fontFamily = OswaldFamily, fontSize = 12.sp, color = TextIce)
            }
            OutlinedButton(
                onClick = { onSelectPhoneBrand("ROBO_DROID_ULTRA") },
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (device.id == "ROBO_DROID_ULTRA") GtaHealthGreen else GtaDivider),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = GtaHealthGreen)
                Spacer(modifier = Modifier.width(6.dp))
                Text("ROBODROID ULTRA", fontFamily = OswaldFamily, fontSize = 12.sp, color = TextIce)
            }
        }

        Surface(
            color = GtaCardSurface,
            border = BorderStroke(1.dp, GtaDivider),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("CONTROLS REFERENCE", fontFamily = OswaldFamily, fontSize = 12.sp, color = GtaGold)
                Text("• Left Stick: Move / Steer   • Drag Viewport: Orbit Camera", fontFamily = InterFamily, fontSize = 11.sp, color = TextMuted)
                Text("• Greet / Taunt: Interact with nearby pedestrians on foot", fontFamily = InterFamily, fontSize = 11.sp, color = TextMuted)
                Text("• Phone Button: Open PearPhone / RoboDroid apps, calls, maps & camera", fontFamily = InterFamily, fontSize = 11.sp, color = TextMuted)
            }
        }
    }
}

@Composable
private fun PauseExitTab(
    onReturnToMainMenu: () -> Unit,
    onExitApp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text("LEAVE CURRENT SESSION?", fontFamily = OswaldFamily, fontSize = 20.sp, color = TextIce)
        Spacer(modifier = Modifier.height(6.dp))
        Text("Campaign progress, credits, and faction standings are saved locally.", fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
        Spacer(modifier = Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onReturnToMainMenu,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                modifier = Modifier.height(48.dp).testTag("pause_main_menu_button")
            ) {
                Text("RETURN TO MAIN MENU", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = onExitApp,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, GtaCrimson),
                modifier = Modifier.height(48.dp).testTag("pause_exit_app_button")
            ) {
                Text("QUIT TO DEVICE", fontFamily = OswaldFamily, fontSize = 13.sp, color = GtaCrimson)
            }
        }
    }
}

@Composable
private fun BriefRow(label: String, value: String, color: Color) {
    Surface(
        color = GtaCardSurface,
        border = BorderStroke(1.dp, GtaDivider),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
            Text(value, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = color)
        }
    }
}
