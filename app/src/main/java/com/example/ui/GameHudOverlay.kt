package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CampaignSaveEntity
import com.example.game.CityWorldData
import com.example.game.HudSnapshot
import com.example.game.NpcDisposition
import com.example.game.PhoneBrandCatalog
import com.example.game.PhoneEcosystem
import com.example.game.PlayerInputState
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
import com.example.ui.theme.GtaStaminaAmber
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OswaldFamily
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    save: CampaignSaveEntity,
    input: PlayerInputState,
    selectedPhoneId: String = "PEAR_PHONE_16",
    unreadMessagesCount: Int = 0,
    isPhoneOpen: Boolean = false,
    isVoiceSpeaking: Boolean = false,
    activeSubtitleSpeaker: String = "",
    activeSubtitleText: String = "",
    onOpenPhone: () -> Unit = {},
    onOpenPause: () -> Unit,
    onOpenCyberDeck: () -> Unit,
    onOpenMissionLog: () -> Unit = {},
    onTriggerActiveMission: (String) -> Unit,
    onAutopilotToMission: () -> Unit
) {
    BackHandler {
        if (isPhoneOpen) onOpenPhone() else onOpenPause()
    }

    val activeMission = StoryCampaign.missions[save.currentMissionId]
    val missionPending = activeMission != null &&
        !save.completedMissionsCsv.split(",").contains(activeMission.id)
    val phoneBrand = PhoneBrandCatalog.byId(selectedPhoneId)
    val isPear = phoneBrand.ecosystem == PhoneEcosystem.PEAR_OS

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Subtle GTA-style center dot reticle (crisp minimal crosshair)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color.White.copy(alpha = 0.25f), radius = 4.dp.toPx(), center = c, style = Stroke(1.2f))
            drawCircle(Color.White.copy(alpha = 0.85f), radius = 1.6.dp.toPx(), center = c)
        }

        // TOP-LEFT: Mission Objective Notification & Banner Alerts
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .widthIn(max = 285.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (missionPending && activeMission != null) {
                Surface(
                    color = GtaPanelDark,
                    border = BorderStroke(1.dp, GtaDivider),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(36.dp)
                                .background(GtaGold)
                        )
                        Surface(
                            onClick = onOpenMissionLog,
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hud_objective_banner")
                        ) {
                            Column(verticalArrangement = Arrangement.Center) {
                                Text(
                                    text = activeMission.title.uppercase(),
                                    fontFamily = OswaldFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = GtaGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeMission.hudObjective,
                                    fontFamily = InterFamily,
                                    fontSize = 11.sp,
                                    color = TextIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (hud.nearObjectiveBeacon) {
                            Button(
                                onClick = { onTriggerActiveMission(activeMission.id) },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("enter_mission_button")
                            ) {
                                Text("START", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            Surface(
                                onClick = onAutopilotToMission,
                                color = GtaCardSurface,
                                border = BorderStroke(1.dp, GtaGold.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("autopilot_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Explore, contentDescription = "Waypoint", tint = GtaGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (hud.distanceToObjective > 0) "${hud.distanceToObjective}m" else "GO",
                                        fontFamily = OswaldFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = GtaGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = hud.recentPickupBanner != null, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = GtaPanelDark,
                    border = BorderStroke(1.dp, GtaGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        text = hud.recentPickupBanner.orEmpty(),
                        fontFamily = OswaldFamily,
                        fontSize = 12.sp,
                        color = GtaGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // TOP-RIGHT: Rockstar GTA V Telemetry Stack (Wanted Stars, $ Cash, Digital Clock, Weapon + Ammo, System Buttons)
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hud.wantedStars > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { idx ->
                        val active = idx < hud.wantedStars
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Wanted Star",
                            tint = if (active) Color.White else Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Cash + Clock Pill
            Surface(
                color = GtaPanelDark,
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = hud.gameTimeFormatted,
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                        Text(
                            text = "${hud.currentFps} FPS",
                            fontFamily = InterFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                    Text(
                        text = "$${save.credits}",
                        fontFamily = OswaldFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp,
                        color = GtaEmeraldCash
                    )
                    // Weapon + Ammo Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (hud.inVehicle) Icons.Default.FlightTakeoff else Icons.Default.GpsFixed,
                            contentDescription = "Equipped Weapon",
                            tint = GtaGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = hud.weaponName,
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            color = TextIce
                        )
                        Text(
                            text = hud.ammoDisplay,
                            fontFamily = OswaldFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = GtaGold
                        )
                    }
                }
            }

            // Compact 48.dp System Utility Buttons Row (Phone, Logs, Deck, Pause)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HudUtilityButton(
                    icon = if (isPear) Icons.Default.PhoneIphone else Icons.Default.PhoneAndroid,
                    label = "PHONE",
                    accent = Color(phoneBrand.accentHex),
                    badge = if (unreadMessagesCount > 0) "$unreadMessagesCount" else null,
                    contentDescription = "Open Smartphone",
                    testTag = "phone_button",
                    onClick = onOpenPhone
                )
                HudUtilityButton(
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    label = "LOG",
                    accent = GtaHealthGreen,
                    contentDescription = "Open Mission Log",
                    testTag = "mission_log_button",
                    onClick = onOpenMissionLog
                )
                HudUtilityButton(
                    icon = Icons.Default.Menu,
                    label = "DECK",
                    accent = GtaGold,
                    contentDescription = "Open Cyber-Deck",
                    testTag = "cyberdeck_button",
                    onClick = onOpenCyberDeck
                )
                HudUtilityButton(
                    icon = Icons.Default.Pause,
                    label = "MENU",
                    accent = TextIce,
                    contentDescription = "Pause Menu",
                    testTag = "pause_button",
                    onClick = onOpenPause
                )
            }
        }

        // BOTTOM-LEFT: Rockstar Minimap + Integrated Health/Armor/Stamina Bars + Analog Thumbstick
        Row(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rectangular GTA Minimap + Health / Armor / Boost Strips
            Column(
                modifier = Modifier.width(150.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = GtaObsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, Color(0xFF3E4552)),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RectangularRadarMinimap(
                            hud = hud,
                            beaconX = if (missionPending) activeMission?.beaconX else null,
                            beaconZ = if (missionPending) activeMission?.beaconZ else null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = hud.currentDistrict.displayName.uppercase(),
                            fontFamily = OswaldFamily,
                            fontSize = 9.sp,
                            color = TextIce.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .background(GtaObsidian.copy(alpha = 0.65f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                // Health + Armor + Jet/Stamina 3-Bar Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SegmentedFlatBar(
                        progress = hud.health.toFloat() / hud.maxHealth.coerceAtLeast(1),
                        fillColor = if (hud.health > 30) GtaHealthGreen else GtaCrimson,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    SegmentedFlatBar(
                        progress = hud.armor.toFloat() / hud.maxArmor.coerceAtLeast(1),
                        fillColor = GtaArmorBlue,
                        modifier = Modifier.weight(0.7f).fillMaxHeight()
                    )
                    SegmentedFlatBar(
                        progress = hud.boostEnergy,
                        fillColor = GtaStaminaAmber,
                        modifier = Modifier.weight(0.65f).fillMaxHeight()
                    )
                }
            }

            // Analog Steering Stick
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = GtaPanelDark,
                    border = BorderStroke(1.dp, GtaDivider),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = if (hud.inVehicle) "${hud.speedKmh} KM/H • ${hud.altitudeMeters}M" else "ON FOOT • ${hud.speedKmh} KM/H",
                        fontFamily = InterFamily,
                        fontSize = 9.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                StealthAnalogJoystick(
                    onVectorChanged = { x, y ->
                        input.moveX = x
                        input.moveY = y
                    }
                )
            }
        }

        // BOTTOM-CENTER: Synchronized Rockstar Dialogue Subtitles
        AnimatedVisibility(
            visible = isVoiceSpeaking && activeSubtitleText.isNotBlank() && !isPhoneOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .widthIn(max = 360.dp)
        ) {
            Surface(
                color = GtaObsidian.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (activeSubtitleSpeaker.isNotBlank() && activeSubtitleSpeaker != "SCENE") {
                        Text(
                            text = activeSubtitleSpeaker.uppercase(),
                            fontFamily = OswaldFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = GtaGold
                        )
                    }
                    Text(
                        text = activeSubtitleText,
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        color = TextIce,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // BOTTOM-RIGHT: Context-Aware Rockstar Tactile Action Cluster (Hidden smoothly when Phone is open)
        if (!isPhoneOpen) {
            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                if (hud.inVehicle) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HoldableHudPad(
                                label = "CLIMB",
                                icon = Icons.Default.ArrowUpward,
                                accent = TextIce,
                                testTag = "climb_button",
                                onPressedChange = { pressed -> input.climbInput = if (pressed) 1f else 0f }
                            )
                            HoldableHudPad(
                                label = "DIVE",
                                icon = Icons.Default.ArrowDownward,
                                accent = GtaGold,
                                testTag = "dive_button",
                                onPressedChange = { pressed -> input.climbInput = if (pressed) -1f else 0f }
                            )
                            TapHudPad(
                                label = "EXIT",
                                icon = Icons.AutoMirrored.Filled.ExitToApp,
                                accent = TextMuted,
                                testTag = "exit_car_button",
                                onClick = { input.interactVehicleRequested = true }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            TapHudPad(
                                label = "EMP",
                                icon = Icons.Default.Bolt,
                                accent = GtaHealthGreen,
                                testTag = "emp_button",
                                onClick = { input.empRequested = true }
                            )
                            TapHudPad(
                                label = "BLAST",
                                icon = Icons.Default.GpsFixed,
                                accent = GtaCrimson,
                                testTag = "fire_button",
                                onClick = { input.fireRequested = true }
                            )
                            HoldableHudPad(
                                label = "TURBO",
                                icon = Icons.Default.RocketLaunch,
                                accent = GtaArmorBlue,
                                testTag = "turbo_button",
                                onPressedChange = { pressed -> input.boosting = pressed }
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (hud.nearbyNpcLabel != null) {
                            val disp = hud.nearbyNpcDisposition ?: NpcDisposition.NEUTRAL
                            val dispColor = when (disp) {
                                NpcDisposition.FRIENDLY -> GtaHealthGreen
                                NpcDisposition.HOSTILE -> GtaCrimson
                                NpcDisposition.NEUTRAL -> GtaGold
                            }
                            Surface(
                                color = GtaPanelDark,
                                border = BorderStroke(1.dp, dispColor.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "${hud.nearbyNpcLabel} • ${disp.name}",
                                    fontFamily = InterFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    color = dispColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                TapHudPad(
                                    label = "GREET",
                                    icon = Icons.Default.Forum,
                                    accent = GtaHealthGreen,
                                    testTag = "greet_npc_button",
                                    onClick = { input.greetNpcRequested = true }
                                )
                                TapHudPad(
                                    label = "TAUNT",
                                    icon = Icons.Default.Warning,
                                    accent = GtaCrimson,
                                    testTag = "antagonize_npc_button",
                                    onClick = { input.antagonizeNpcRequested = true }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            TapHudPad(
                                label = "SUMMON",
                                icon = Icons.Default.FlightTakeoff,
                                accent = GtaGold,
                                testTag = "summon_car_button",
                                onClick = { input.summonCarRequested = true }
                            )
                            TapHudPad(
                                label = if (hud.canEnterNearbyCar) "BOARD" else "CAR",
                                icon = Icons.Default.DirectionsCar,
                                accent = if (hud.canEnterNearbyCar) GtaHealthGreen else TextMuted,
                                testTag = "board_car_button",
                                onClick = { input.interactVehicleRequested = true }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            TapHudPad(
                                label = "JUMP",
                                icon = Icons.Default.ArrowUpward,
                                accent = TextIce,
                                testTag = "jump_button",
                                onClick = { input.jumpRequested = true }
                            )
                            TapHudPad(
                                label = "FIRE",
                                icon = Icons.Default.GpsFixed,
                                accent = GtaCrimson,
                                testTag = "fire_button",
                                onClick = { input.fireRequested = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedFlatBar(
    progress: Float,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(GtaObsidian.copy(alpha = 0.85f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .background(fillColor)
        )
    }
}

@Composable
private fun HudUtilityButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    badge: String? = null,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = GtaPanelDark,
        border = BorderStroke(1.dp, GtaDivider),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(imageVector = icon, contentDescription = contentDescription, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 8.sp, color = TextIce)
            }
            if (badge != null) {
                Surface(
                    color = GtaCrimson,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(13.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(badge, fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun TapHudPad(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = GtaPanelDark,
        border = BorderStroke(1.dp, GtaDivider),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .size(width = 62.dp, height = 52.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, fontFamily = OswaldFamily, fontSize = 10.sp, color = TextIce)
        }
    }
}

@Composable
private fun HoldableHudPad(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Surface(
        color = if (pressed) accent.copy(alpha = 0.28f) else GtaPanelDark,
        border = BorderStroke(1.dp, if (pressed) accent else GtaDivider),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .size(width = 62.dp, height = 52.dp)
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val stillDown = event.changes.any { it.id == down.id && it.pressed }
                        if (!stillDown) break
                    }
                    pressed = false
                    onPressedChange(false)
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, fontFamily = OswaldFamily, fontSize = 10.sp, color = TextIce)
        }
    }
}

@Composable
private fun StealthAnalogJoystick(
    onVectorChanged: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .size(112.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun update(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = sqrt(dx * dx + dy * dy)
                        val clamped = min(dist, maxRadius)
                        val angle = atan2(dy, dx)
                        val kx = cos(angle) * clamped
                        val ky = sin(angle) * clamped
                        knobOffset = Offset(kx, ky)
                        onVectorChanged(
                            (kx / maxRadius).coerceIn(-1f, 1f),
                            (-ky / maxRadius).coerceIn(-1f, 1f)
                        )
                    }
                    update(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        update(change.position)
                    }
                    knobOffset = Offset.Zero
                    onVectorChanged(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.45f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xA01C2029), Color(0x880C0E14)),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
            drawCircle(color = Color.White.copy(alpha = 0.25f), radius = r, center = c, style = Stroke(2f))
            drawCircle(color = GtaGold.copy(alpha = 0.85f), radius = r * 0.28f, center = c + knobOffset)
        }
    }
}

@Composable
private fun RectangularRadarMinimap(
    hud: HudSnapshot,
    beaconX: Float?,
    beaconZ: Float?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val scale = (min(w, h) * 0.46f) / CityWorldData.WORLD_HALF_EXTENT

        // Dark asphalt street grid
        drawRect(Color(0xFF141820), size = size)
        val avenues = listOf(-120f, -60f, 0f, 60f, 120f)
        for (a in avenues) {
            val gx = cx + a * scale
            val gy = cy + a * scale
            drawLine(Color(0xFF2B313D), Offset(gx, 0f), Offset(gx, h), 3f)
            drawLine(Color(0xFF2B313D), Offset(0f, gy), Offset(w, gy), 3f)
        }

        // City blocks hint
        for (b in CityWorldData.generateCityBuildings().take(36)) {
            val bx = cx + b.x * scale
            val bz = cy + b.z * scale
            val bw = (b.width * scale).coerceAtLeast(3f)
            val bd = (b.depth * scale).coerceAtLeast(3f)
            drawRect(
                color = Color(0xFF232833),
                topLeft = Offset(bx - bw / 2f, bz - bd / 2f),
                size = Size(bw, bd)
            )
        }

        // Mission Waypoint
        if (beaconX != null && beaconZ != null) {
            val mx = (cx + beaconX * scale).coerceIn(6f, w - 6f)
            val my = (cy + beaconZ * scale).coerceIn(6f, h - 6f)
            drawCircle(GtaGold.copy(alpha = 0.35f), radius = 8f, center = Offset(mx, my))
            drawCircle(GtaGold, radius = 4.5f, center = Offset(mx, my))
        }

        // Player arrow
        val px = (cx + hud.playerX * scale).coerceIn(6f, w - 6f)
        val py = (cy + hud.playerZ * scale).coerceIn(6f, h - 6f)
        rotate(degrees = -hud.playerYaw, pivot = Offset(px, py)) {
            val arrow = Path().apply {
                moveTo(px, py + 6f)
                lineTo(px - 4.2f, py - 4f)
                lineTo(px + 4.2f, py - 4f)
                close()
            }
            drawPath(arrow, color = Color.White)
        }
    }
}
