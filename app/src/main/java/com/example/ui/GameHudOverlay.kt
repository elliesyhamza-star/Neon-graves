package com.example.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CampaignSaveEntity
import com.example.game.CityWorldData
import com.example.game.HudSnapshot
import com.example.game.PlayerInputState
import com.example.story.StoryCampaign
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NetEmerald
import com.example.ui.theme.NightPanel
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidObsidian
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
    onOpenCyberDeck: () -> Unit,
    onTriggerActiveMission: (String) -> Unit,
    onAutopilotToMission: () -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]
    val missionPending = activeMission != null &&
        !save.completedMissionsCsv.split(",").contains(activeMission.id)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // TOP HUD BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Vitals, District, Credits & Wanted Stars
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Surface(
                    color = NightPanel.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    shape = CutCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = hud.currentDistrict.displayName.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(hud.currentDistrict.accentHex)
                            )
                            Text(
                                text = "₡${save.credits}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // HP bar
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "HP",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.width(24.dp)
                            )
                            LinearProgressIndicator(
                                progress = { (hud.health.toFloat() / hud.maxHealth.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(7.dp),
                                color = if (hud.health > 35) NetEmerald else CrimsonAlert,
                                trackColor = VoidObsidian
                            )
                        }

                        // Boost bar when in vehicle
                        if (hud.inVehicle) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "JET",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.width(24.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { hud.boostEnergy.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .width(116.dp)
                                        .height(6.dp),
                                    color = NeonCyan,
                                    trackColor = VoidObsidian
                                )
                            }
                        }
                    }
                }

                // Wanted Stars
                if (hud.wantedStars > 0) {
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        shape = CutCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "NCPD",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonAlert
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (idx < hud.wantedStars) CyberAmber else TextMuted.copy(alpha = 0.3f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Right: Radar Minimap + Cyber-Deck Button
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                RadarMinimap(
                    hud = hud,
                    beaconX = if (missionPending) activeMission?.beaconX else null,
                    beaconZ = if (missionPending) activeMission?.beaconZ else null
                )

                Surface(
                    onClick = onOpenCyberDeck,
                    color = NightPanel.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("cyberdeck_button")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Cyber-Deck Menu",
                            tint = NeonMagenta,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "DECK",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextIce
                        )
                    }
                }
            }
        }

        // MISSION OBJECTIVE & BANNER STACK
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 92.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (missionPending && activeMission != null) {
                Surface(
                    color = NightPanel.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    shape = CutCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "${activeMission.title.uppercase()} • ${hud.distanceToObjective.coerceAtLeast(0)}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Text(
                                text = activeMission.hudObjective,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIce,
                                maxLines = 1
                            )
                        }
                        if (hud.nearObjectiveBeacon) {
                            Button(
                                onClick = { onTriggerActiveMission(activeMission.id) },
                                shape = CutCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextIce),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("enter_mission_button")
                            ) {
                                Text("ENGAGE", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Button(
                                onClick = onAutopilotToMission,
                                shape = CutCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.22f), contentColor = NeonCyan),
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("autopilot_button")
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = "Autopilot to mission", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("GO", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = hud.recentPickupBanner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    color = VoidObsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, NetEmerald),
                    shape = CutCornerShape(6.dp)
                ) {
                    Text(
                        text = hud.recentPickupBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = NetEmerald,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // BOTTOM CONTROLS: LEFT JOYSTICK + RIGHT ACTION CLUSTER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left: Virtual Analog Thumbstick + Speed/Alt telemetry
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hud.inVehicle) {
                    Surface(
                        color = NightPanel.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                        shape = CutCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${hud.speedKmh} KM/H  •  ALT ${hud.altitudeMeters}M",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                VirtualJoystick(
                    accent = if (hud.inVehicle) NeonCyan else NeonMagenta,
                    onVectorChanged = { x, y ->
                        input.moveX = x
                        input.moveY = y
                    }
                )
            }

            // Right: Context-Aware Action Cluster (Flying Car vs On-Foot)
            if (hud.inVehicle) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Climb / Dive + Exit row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HoldableActionButton(
                            label = "CLIMB",
                            icon = Icons.Default.ArrowUpward,
                            accent = NeonCyan,
                            testTag = "climb_button",
                            onPressedChange = { pressed ->
                                input.climbInput = if (pressed) 1f else 0f
                            }
                        )
                        HoldableActionButton(
                            label = "DIVE",
                            icon = Icons.Default.ArrowDownward,
                            accent = CyberAmber,
                            testTag = "dive_button",
                            onPressedChange = { pressed ->
                                input.climbInput = if (pressed) -1f else 0f
                            }
                        )
                        ActionPadButton(
                            label = "EXIT",
                            icon = Icons.Default.ExitToApp,
                            accent = TextIce,
                            testTag = "exit_car_button",
                            onClick = { input.interactVehicleRequested = true }
                        )
                    }

                    // Boost + Blasters + EMP row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionPadButton(
                            label = "EMP",
                            icon = Icons.Default.Bolt,
                            accent = NetEmerald,
                            testTag = "emp_button",
                            onClick = { input.empRequested = true }
                        )
                        ActionPadButton(
                            label = "BLAST",
                            icon = Icons.Default.GpsFixed,
                            accent = NeonMagenta,
                            testTag = "fire_button",
                            onClick = { input.fireRequested = true }
                        )
                        HoldableActionButton(
                            label = "TURBO",
                            icon = Icons.Default.RocketLaunch,
                            accent = NeonCyan,
                            testTag = "turbo_button",
                            onPressedChange = { pressed ->
                                input.boosting = pressed
                            }
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionPadButton(
                            label = "SUMMON",
                            icon = Icons.Default.FlightTakeoff,
                            accent = CyberAmber,
                            testTag = "summon_car_button",
                            onClick = { input.summonCarRequested = true }
                        )
                        ActionPadButton(
                            label = if (hud.canEnterNearbyCar) "BOARD" else "CAR",
                            icon = Icons.Default.DirectionsCar,
                            accent = if (hud.canEnterNearbyCar) NetEmerald else TextMuted,
                            testTag = "board_car_button",
                            onClick = { input.interactVehicleRequested = true }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionPadButton(
                            label = "JUMP",
                            icon = Icons.Default.ArrowUpward,
                            accent = NeonCyan,
                            testTag = "jump_button",
                            onClick = { input.jumpRequested = true }
                        )
                        ActionPadButton(
                            label = "FIRE",
                            icon = Icons.Default.GpsFixed,
                            accent = NeonMagenta,
                            testTag = "fire_button",
                            onClick = { input.fireRequested = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    accent: Color,
    onVectorChanged: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val sizeDp = 122.dp

    Box(
        modifier = Modifier
            .size(sizeDp)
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
            val r = size.minDimension * 0.44f
            drawCircle(
                color = NightPanel.copy(alpha = 0.65f),
                radius = r,
                center = c
            )
            drawCircle(
                color = accent.copy(alpha = 0.55f),
                radius = r,
                center = c,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = r * 0.38f,
                center = c + knobOffset
            )
        }
    }
}

@Composable
private fun ActionPadButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = NightPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
        shape = CutCornerShape(10.dp),
        modifier = Modifier
            .size(width = 64.dp, height = 56.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextIce)
        }
    }
}

@Composable
private fun HoldableActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Surface(
        color = if (pressed) accent.copy(alpha = 0.38f) else NightPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, accent),
        shape = CutCornerShape(10.dp),
        modifier = Modifier
            .size(width = 64.dp, height = 56.dp)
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
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextIce)
        }
    }
}

@Composable
private fun RadarMinimap(
    hud: HudSnapshot,
    beaconX: Float?,
    beaconZ: Float?
) {
    Surface(
        color = NightPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
        shape = CircleShape,
        modifier = Modifier.size(66.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val rad = size.minDimension / 2f
            val scale = rad / CityWorldData.WORLD_HALF_EXTENT

            // Radar rings
            drawCircle(color = NeonCyan.copy(alpha = 0.25f), radius = rad, center = c, style = Stroke(1.5f))
            drawCircle(color = NeonCyan.copy(alpha = 0.15f), radius = rad * 0.5f, center = c, style = Stroke(1f))

            // Mission beacon dot
            if (beaconX != null && beaconZ != null) {
                val bx = c.x + beaconX * scale
                val by = c.y + beaconZ * scale
                drawCircle(color = NeonMagenta, radius = 4.5f, center = Offset(bx, by))
            }

            // Player dot + heading arrow
            val px = (c.x + hud.playerX * scale).coerceIn(4f, size.width - 4f)
            val py = (c.y + hud.playerZ * scale).coerceIn(4f, size.height - 4f)
            rotate(degrees = -hud.playerYaw, pivot = Offset(px, py)) {
                val path = Path().apply {
                    moveTo(px, py + 6f)
                    lineTo(px - 4f, py - 4f)
                    lineTo(px + 4f, py - 4f)
                    close()
                }
                drawPath(path, color = NetEmerald)
            }
        }
    }
}
