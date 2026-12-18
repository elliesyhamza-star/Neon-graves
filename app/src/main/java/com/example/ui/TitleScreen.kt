package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CampaignSaveEntity
import com.example.game.FactionId
import com.example.game.PhoneBrandCatalog
import com.example.game.PhoneEcosystem
import com.example.game.VehicleType
import com.example.story.StoryCampaign
import com.example.ui.theme.BebasNeueFamily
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

private enum class MainMenuSection(
    val label: String,
    val icon: ImageVector
) {
    STORY_MODE("Story Mode", Icons.Default.PlayArrow),
    SETTINGS("Settings", Icons.Default.Settings),
    STATISTICS("Statistics", Icons.Default.BarChart),
    CREDITS("Credits", Icons.Default.Info),
    EXIT("Exit", Icons.AutoMirrored.Filled.ExitToApp)
}

@Composable
fun TitleScreen(
    save: CampaignSaveEntity,
    hasExistingProgress: Boolean,
    isVoiceMuted: Boolean,
    isSfxMuted: Boolean,
    narrateStageDirections: Boolean = true,
    selectedPhoneId: String = "PEAR_PHONE_16",
    onToggleVoiceMute: () -> Unit,
    onToggleSfxMute: () -> Unit,
    onToggleNarrationMode: () -> Unit = {},
    onSelectPhoneBrand: (String) -> Unit = {},
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onExitApp: () -> Unit = {}
) {
    var activeSection by remember { mutableStateOf(MainMenuSection.STORY_MODE) }

    // Subtle cinematic slow Ken Burns drift on city artwork
    val bgMotion = rememberInfiniteTransition(label = "city_bg_motion")
    val driftScale by bgMotion.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse),
        label = "bg_scale"
    )
    val driftX by bgMotion.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Reverse),
        label = "bg_pan"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GtaObsidian)
    ) {
        // Full-bleed GTA-inspired dusk cityscape background
        Image(
            painter = painterResource(id = R.drawable.img_rockstar_city_bg_1797610966561),
            contentDescription = "Neon Graves dusk skyline",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = driftScale
                    scaleY = driftScale
                    translationX = driftX
                }
        )

        // Cinematic dark gradient vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to GtaObsidian.copy(alpha = 0.94f),
                        0.42f to GtaObsidian.copy(alpha = 0.72f),
                        0.75f to GtaObsidian.copy(alpha = 0.45f),
                        1.0f to GtaObsidian.copy(alpha = 0.84f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // LEFT RAIL: Bold Title Lockup + 5 Rockstar Menu Options
            Column(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "NEON GRAVES",
                        fontFamily = BebasNeueFamily,
                        fontSize = 46.sp,
                        letterSpacing = 2.5.sp,
                        color = TextIce
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(3.dp)
                            .background(GtaGold)
                    )
                    Text(
                        text = "OPEN-WORLD CRIME EPIC",
                        fontFamily = OswaldFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp,
                        color = GtaGold
                    )
                }

                // Menu Option Rail
                Surface(
                    color = GtaPanelDark,
                    border = BorderStroke(1.dp, GtaDivider),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        MainMenuSection.entries.forEach { section ->
                            val selected = section == activeSection
                            Surface(
                                onClick = { activeSection = section },
                                color = if (selected) GtaGold.copy(alpha = 0.18f) else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("main_menu_${section.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(22.dp)
                                            .background(if (selected) GtaGold else Color.Transparent)
                                    )
                                    Icon(
                                        imageVector = section.icon,
                                        contentDescription = null,
                                        tint = if (selected) GtaGold else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = section.label.uppercase(),
                                        fontFamily = OswaldFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 15.sp,
                                        letterSpacing = 1.sp,
                                        color = if (selected) TextIce else TextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "30 FPS LOCKED • DYNAMIC WEATHER • OFFLINE VO",
                    fontFamily = InterFamily,
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }

            // RIGHT PANEL: Contextual Dark Translucent Detail Card
            Surface(
                color = GtaPanelDark,
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "title_menu_content"
                ) { section ->
                    when (section) {
                        MainMenuSection.STORY_MODE -> StoryModePanel(
                            save = save,
                            hasExistingProgress = hasExistingProgress,
                            onContinue = onContinue,
                            onNewGame = onNewGame
                        )
                        MainMenuSection.SETTINGS -> MainSettingsPanel(
                            isVoiceMuted = isVoiceMuted,
                            isSfxMuted = isSfxMuted,
                            narrateStageDirections = narrateStageDirections,
                            selectedPhoneId = selectedPhoneId,
                            onToggleVoiceMute = onToggleVoiceMute,
                            onToggleSfxMute = onToggleSfxMute,
                            onToggleNarrationMode = onToggleNarrationMode,
                            onSelectPhoneBrand = onSelectPhoneBrand
                        )
                        MainMenuSection.STATISTICS -> MainStatisticsPanel(
                            save = save,
                            selectedPhoneId = selectedPhoneId
                        )
                        MainMenuSection.CREDITS -> MainCreditsPanel()
                        MainMenuSection.EXIT -> MainExitPanel(
                            onCancel = { activeSection = MainMenuSection.STORY_MODE },
                            onConfirmExit = onExitApp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryModePanel(
    save: CampaignSaveEntity,
    hasExistingProgress: Boolean,
    onContinue: () -> Unit,
    onNewGame: () -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]
    val completedCount = save.completedMissionsCsv.split(",").count { it.isNotBlank() }
    val totalMissions = StoryCampaign.orderedMissionIds.size
    val equippedVehicle = VehicleType.entries.firstOrNull { it.name == save.equippedVehicle }
        ?: VehicleType.VIPER_INTERCEPTOR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hasExistingProgress && activeMission != null) {
                        "RESUME STORY • ${activeMission.actLabel}"
                    } else {
                        "NEW CAMPAIGN • PROLOGUE"
                    },
                    fontFamily = OswaldFamily,
                    fontSize = 14.sp,
                    letterSpacing = 1.2.sp,
                    color = GtaGold
                )
                Text(
                    text = "$completedCount / $totalMissions CHAPTERS",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }

            if (activeMission != null) {
                Text(
                    text = activeMission.title,
                    fontFamily = BebasNeueFamily,
                    fontSize = 28.sp,
                    letterSpacing = 1.2.sp,
                    color = TextIce
                )
                Text(
                    text = activeMission.hudObjective,
                    fontFamily = InterFamily,
                    fontSize = 13.sp,
                    color = TextIce.copy(alpha = 0.85f)
                )
            }

            // Quick Save Telemetry Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RStarStatChip("BANK", "$${save.credits}", GtaEmeraldCash, Modifier.weight(0.8f))
                RStarStatChip("RIDE", equippedVehicle.displayName, TextIce, Modifier.weight(1.2f))
                RStarStatChip("ENDING", save.endingUnlocked.ifBlank { "In Progress" }, GtaGold, Modifier.weight(1f))
            }
        }

        // Faction Roster Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FactionStandingCard(
                drawableId = R.drawable.img_faction_syndicate_1797606768629,
                faction = FactionId.CHROME_VIPERS,
                rep = save.vipersRep,
                modifier = Modifier.weight(1f)
            )
            FactionStandingCard(
                drawableId = R.drawable.img_faction_corp_1797606768627,
                faction = FactionId.AETHELGARD_CORP,
                rep = save.corpRep,
                modifier = Modifier.weight(1f)
            )
            FactionStandingCard(
                drawableId = R.drawable.img_faction_netrunners_1797606769891,
                faction = FactionId.GHOST_PROTOCOL,
                rep = save.ghostRep,
                modifier = Modifier.weight(1f)
            )
        }

        // Launch Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("play_continue_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasExistingProgress) "CONTINUE STORY" else "ENTER CITY",
                    fontFamily = OswaldFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp
                )
            }

            if (hasExistingProgress) {
                OutlinedButton(
                    onClick = onNewGame,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, GtaDivider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextIce),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(50.dp)
                        .testTag("new_campaign_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NEW STORY",
                        fontFamily = OswaldFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MainSettingsPanel(
    isVoiceMuted: Boolean,
    isSfxMuted: Boolean,
    narrateStageDirections: Boolean,
    selectedPhoneId: String,
    onToggleVoiceMute: () -> Unit,
    onToggleSfxMute: () -> Unit,
    onToggleNarrationMode: () -> Unit,
    onSelectPhoneBrand: (String) -> Unit
) {
    val activeDevice = PhoneBrandCatalog.byId(selectedPhoneId)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AUDIO & DEVICE PREFERENCES", fontFamily = BebasNeueFamily, fontSize = 26.sp, color = TextIce)
        HorizontalDivider(color = GtaDivider)

        SettingsToggleRow(
            title = "Character Voice Acting",
            subtitle = "Offline regional & character-cast human voice synthesis",
            enabled = !isVoiceMuted,
            icon = if (isVoiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            onClick = onToggleVoiceMute
        )
        SettingsToggleRow(
            title = "Scene Narration",
            subtitle = if (narrateStageDirections) "Narrate atmospheric scene cues + spoken dialogue" else "Spoken character dialogue only",
            enabled = narrateStageDirections,
            icon = Icons.Default.RecordVoiceOver,
            onClick = onToggleNarrationMode
        )
        SettingsToggleRow(
            title = "Sound Effects & Vehicles",
            subtitle = "Engines, boosts, impacts, EMP & phone ringtones",
            enabled = !isSfxMuted,
            icon = Icons.Default.MusicNote,
            onClick = onToggleSfxMute
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text("DEFAULT SMARTPHONE BRAND", fontFamily = OswaldFamily, fontSize = 13.sp, color = GtaGold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val pearSelected = activeDevice.ecosystem == PhoneEcosystem.PEAR_OS
            Surface(
                onClick = { onSelectPhoneBrand("PEAR_PHONE_16") },
                color = if (pearSelected) GtaArmorBlue.copy(alpha = 0.20f) else GtaCardSurface,
                border = BorderStroke(1.dp, if (pearSelected) GtaArmorBlue else GtaDivider),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PhoneIphone, contentDescription = null, tint = GtaArmorBlue)
                    Column {
                        Text("PearPhone 16 Pro", fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextIce)
                        Text("FruitTech / PearMobile", fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted)
                    }
                }
            }
            Surface(
                onClick = { onSelectPhoneBrand("ROBO_DROID_ULTRA") },
                color = if (!pearSelected) GtaHealthGreen.copy(alpha = 0.20f) else GtaCardSurface,
                border = BorderStroke(1.dp, if (!pearSelected) GtaHealthGreen else GtaDivider),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = GtaHealthGreen)
                    Column {
                        Text("RoboDroid Ultra", fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextIce)
                        Text("RoboCell / Phandroid / Droidify", fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MainStatisticsPanel(
    save: CampaignSaveEntity,
    selectedPhoneId: String
) {
    val completed = save.completedMissionsCsv.split(",").count { it.isNotBlank() }
    val choices = save.choiceFlagsCsv.split(",").count { it.isNotBlank() }
    val vehicles = save.unlockedVehiclesCsv.split(",").count { it.isNotBlank() }
    val cyberware = save.unlockedCyberwareCsv.split(",").count { it.isNotBlank() }
    val device = PhoneBrandCatalog.byId(selectedPhoneId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("CAREER LEDGER", fontFamily = BebasNeueFamily, fontSize = 26.sp, color = TextIce)
        HorizontalDivider(color = GtaDivider)

        StatLedgerRow("Cash Balance", "$${save.credits}", GtaEmeraldCash)
        StatLedgerRow("Story Chapters Completed", "$completed / ${StoryCampaign.orderedMissionIds.size}", GtaGold)
        StatLedgerRow("Branching Choices Locked", "$choices decisions", TextIce)
        StatLedgerRow("Garage Fleet Unlocked", "$vehicles / ${VehicleType.entries.size} vehicles", TextIce)
        StatLedgerRow("Cyberware Upgrades", "$cyberware / 3 modules", GtaArmorBlue)
        StatLedgerRow("Personal Smartphone", "${device.modelName} (${device.companyName})", Color(device.accentHex))
        StatLedgerRow("Chrome Vipers Standing", "${save.vipersRep}", Color(FactionId.CHROME_VIPERS.accentHex))
        StatLedgerRow("Aethelgard Corp Standing", "${save.corpRep}", Color(FactionId.AETHELGARD_CORP.accentHex))
        StatLedgerRow("Ghost Protocol Standing", "${save.ghostRep}", Color(FactionId.GHOST_PROTOCOL.accentHex))
    }
}

@Composable
private fun MainCreditsPanel() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("NEON GRAVES — CREDITS", fontFamily = BebasNeueFamily, fontSize = 26.sp, color = TextIce)
        HorizontalDivider(color = GtaDivider)
        StatLedgerRow("Protagonist", "Vex Mercer", GtaGold)
        StatLedgerRow("Supporting Cast", "Kaelen Vance • 0xNYX • Evelyn Kerr • Lyra", TextIce)
        StatLedgerRow("Fictional Tech Sponsors", "PearMobile / FruitTech • RoboCell / Phandroid / Droidify", TextMuted)
        StatLedgerRow("Vehicle Division", "Viper-X • Valkyrie • Ironclad Rig • Ghost Wraith • Cobra GT", TextMuted)
        StatLedgerRow("Audio & Foley", "Offline Voice Cast & Real-Time Acoustic Synthesizer", GtaHealthGreen)
        StatLedgerRow("Graphics Pipeline", "OpenGL ES 3.0 PBR Shaders • Dynamic Weather & Day/Night", GtaArmorBlue)
    }
}

@Composable
private fun MainExitPanel(
    onCancel: () -> Unit,
    onConfirmExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text("EXIT NEON GRAVES", fontFamily = BebasNeueFamily, fontSize = 30.sp, color = TextIce)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "All campaign progress, unlocked vehicles, and faction standings are saved automatically.",
            fontFamily = InterFamily,
            fontSize = 13.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onConfirmExit,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GtaCrimson, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Text("QUIT TO DEVICE", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, GtaDivider),
                modifier = Modifier.height(48.dp)
            ) {
                Text("CANCEL", fontFamily = OswaldFamily, fontSize = 14.sp, color = TextIce)
            }
        }
    }
}

@Composable
private fun FactionStandingCard(
    drawableId: Int,
    faction: FactionId,
    rep: Int,
    modifier: Modifier = Modifier
) {
    val accent = Color(faction.accentHex)
    Surface(
        color = GtaCardSurface,
        border = BorderStroke(1.dp, GtaDivider),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = faction.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = faction.displayName,
                    fontFamily = OswaldFamily,
                    fontSize = 12.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "REP $rep",
                    fontFamily = InterFamily,
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun RStarStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GtaCardSurface,
        border = BorderStroke(1.dp, GtaDivider),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, fontFamily = InterFamily, fontSize = 9.sp, color = TextMuted)
            Text(value, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = GtaCardSurface,
        border = BorderStroke(1.dp, if (enabled) GtaGold.copy(alpha = 0.55f) else GtaDivider),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = if (enabled) GtaGold else TextMuted)
                Column {
                    Text(title, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextIce)
                    Text(subtitle, fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                text = if (enabled) "ON" else "OFF",
                fontFamily = OswaldFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (enabled) GtaHealthGreen else TextMuted
            )
        }
    }
}

@Composable
private fun StatLedgerRow(label: String, value: String, valueColor: Color) {
    Surface(
        color = GtaCardSurface,
        border = BorderStroke(1.dp, GtaDivider),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontFamily = InterFamily, fontSize = 12.sp, color = TextMuted)
            Text(value, fontFamily = OswaldFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = valueColor)
        }
    }
}
