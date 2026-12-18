package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CampaignSaveEntity
import com.example.game.CityWorldData
import com.example.game.DistrictId
import com.example.game.HudSnapshot
import com.example.game.ParodyPhoneBrand
import com.example.game.PhoneBrandCatalog
import com.example.game.PhoneEcosystem
import com.example.story.StoryCampaign
import com.example.ui.theme.GtaArmorBlue
import com.example.ui.theme.GtaCardSurface
import com.example.ui.theme.GtaCrimson
import com.example.ui.theme.GtaDivider
import com.example.ui.theme.GtaEmeraldCash
import com.example.ui.theme.GtaGold
import com.example.ui.theme.GtaHealthGreen
import com.example.ui.theme.GtaObsidian
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OswaldFamily
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted

enum class PhoneAppPage(val title: String) {
    HOME("Home"),
    CONTACTS("Contacts"),
    MESSAGES("Messages"),
    INTERNET("Eyefind"),
    CAMERA("Snapmatic"),
    MAPS("GPS"),
    SETTINGS("Devices")
}

@Composable
fun InGamePhoneOverlay(
    selectedPhoneId: String,
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    unreadMessagesCount: Int,
    cameraShotsCount: Int,
    activeCameraFilter: String,
    isVoiceMuted: Boolean,
    isSfxMuted: Boolean,
    onClose: () -> Unit,
    onSelectBrand: (String) -> Unit,
    onCallContact: (name: String, line: String) -> Unit,
    onScrubWanted: () -> Unit,
    onSummonCar: () -> Unit,
    onMarkMessagesRead: () -> Unit,
    onOpenCyberDeck: () -> Unit,
    onSetCameraFilter: (String) -> Unit,
    onCapturePhoto: () -> Unit,
    onAutopilotMission: () -> Unit,
    onFastTravelDistrict: (DistrictId) -> Unit,
    onToggleVoiceMute: () -> Unit,
    onToggleSfxMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val device = PhoneBrandCatalog.byId(selectedPhoneId)
    val accent = Color(device.accentHex)
    val secondary = Color(device.secondaryHex)
    val chassis = Color(device.frameHex)
    val isPear = device.ecosystem == PhoneEcosystem.PEAR_OS

    var currentPage by remember { mutableStateOf(PhoneAppPage.HOME) }

    BackHandler {
        if (currentPage != PhoneAppPage.HOME) {
            currentPage = PhoneAppPage.HOME
        } else {
            onClose()
        }
    }

    LaunchedEffect(currentPage) {
        if (currentPage == PhoneAppPage.MESSAGES && unreadMessagesCount > 0) {
            onMarkMessagesRead()
        }
    }

    Surface(
        color = chassis,
        border = BorderStroke(2.dp, accent.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 18.dp,
        modifier = modifier
            .width(264.dp)
            .fillMaxHeight(0.86f)
            .testTag("in_game_phone_handset")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E1219),
                            secondary.copy(alpha = 0.16f),
                            GtaObsidian
                        )
                    )
                )
        ) {
            // Top Device Bezel: Dynamic Pill (PearOS) vs Center Punch-Hole (RoboOS)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = hud.gameTimeFormatted.substringAfter(" "),
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = TextIce
                    )
                    if (isPear) {
                        // PearOS Dynamic Pill
                        Box(
                            modifier = Modifier
                                .width(66.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.55f))
                            )
                        }
                    } else {
                        // RoboOS Camera Punch-hole
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SignalCellularAlt,
                            contentDescription = "Signal",
                            tint = accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isPear) "PM5G" else "RC5G",
                            fontFamily = InterFamily,
                            fontSize = 9.sp,
                            color = TextMuted
                        )
                        Icon(
                            imageVector = Icons.Default.BatteryFull,
                            contentDescription = "Battery",
                            tint = GtaHealthGreen,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // OS Header Strip with Back / Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (currentPage != PhoneAppPage.HOME) {
                    IconButton(
                        onClick = { currentPage = PhoneAppPage.HOME },
                        modifier = Modifier.testTag("phone_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to phone home",
                            tint = accent
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPear) Icons.Default.PhoneIphone else Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = device.modelName,
                            fontFamily = OswaldFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = TextIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("phone_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Put away phone",
                        tint = TextMuted
                    )
                }
            }

            HorizontalDivider(color = GtaDivider)

            // Active Phone App Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "phone_app_transition"
                ) { page ->
                    when (page) {
                        PhoneAppPage.HOME -> PhoneHomeGrid(
                            device = device,
                            save = save,
                            hud = hud,
                            unreadCount = unreadMessagesCount,
                            onOpenApp = { currentPage = it }
                        )
                        PhoneAppPage.CONTACTS -> PhoneContactsScreen(
                            accent = accent,
                            wantedStars = hud.wantedStars,
                            onCallContact = onCallContact,
                            onScrubWanted = onScrubWanted,
                            onSummonCar = onSummonCar
                        )
                        PhoneAppPage.MESSAGES -> PhoneMessagesScreen(accent = accent)
                        PhoneAppPage.INTERNET -> PhoneInternetScreen(
                            accent = accent,
                            onOpenGarage = {
                                onClose()
                                onOpenCyberDeck()
                            }
                        )
                        PhoneAppPage.CAMERA -> PhoneCameraScreen(
                            accent = accent,
                            deviceName = device.modelName,
                            activeFilter = activeCameraFilter,
                            shotsCount = cameraShotsCount,
                            onSelectFilter = onSetCameraFilter,
                            onCapture = onCapturePhoto
                        )
                        PhoneAppPage.MAPS -> PhoneMapsScreen(
                            accent = accent,
                            save = save,
                            hud = hud,
                            onAutopilot = onAutopilotMission,
                            onFastTravel = onFastTravelDistrict
                        )
                        PhoneAppPage.SETTINGS -> PhoneSettingsScreen(
                            selectedDevice = device,
                            isVoiceMuted = isVoiceMuted,
                            isSfxMuted = isSfxMuted,
                            onSelectBrand = onSelectBrand,
                            onToggleVoiceMute = onToggleVoiceMute,
                            onToggleSfxMute = onToggleSfxMute
                        )
                    }
                }
            }

            // Bottom Home Gesture Pill / Nav
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = {
                        if (currentPage != PhoneAppPage.HOME) currentPage = PhoneAppPage.HOME else onClose()
                    },
                    color = TextIce.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .width(84.dp)
                        .height(48.dp)
                        .padding(vertical = 21.dp)
                ) {}
            }
        }
    }
}

@Composable
private fun PhoneHomeGrid(
    device: ParodyPhoneBrand,
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    unreadCount: Int,
    onOpenApp: (PhoneAppPage) -> Unit
) {
    val accent = Color(device.accentHex)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Wallpaper Banner Card
        Surface(
            color = GtaCardSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${device.ecosystem.osName} • ${device.companyName}",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${save.credits}",
                        fontFamily = OswaldFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = GtaEmeraldCash
                    )
                    Text(
                        text = hud.currentDistrict.displayName,
                        fontFamily = InterFamily,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }
        }

        // 2x3 App Icon Launcher Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhoneAppTile(
                    label = "Contacts",
                    icon = Icons.Default.Call,
                    tint = GtaHealthGreen,
                    badge = null,
                    testTag = "phone_app_contacts",
                    onClick = { onOpenApp(PhoneAppPage.CONTACTS) },
                    modifier = Modifier.weight(1f)
                )
                PhoneAppTile(
                    label = "Messages",
                    icon = Icons.Default.Message,
                    tint = Color(0xFF4CA8FF),
                    badge = if (unreadCount > 0) "$unreadCount" else null,
                    testTag = "phone_app_messages",
                    onClick = { onOpenApp(PhoneAppPage.MESSAGES) },
                    modifier = Modifier.weight(1f)
                )
                PhoneAppTile(
                    label = "Internet",
                    icon = Icons.Default.Language,
                    tint = GtaGold,
                    badge = null,
                    testTag = "phone_app_internet",
                    onClick = { onOpenApp(PhoneAppPage.INTERNET) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhoneAppTile(
                    label = "Camera",
                    icon = Icons.Default.CameraAlt,
                    tint = Color(0xFFE06C9F),
                    badge = null,
                    testTag = "phone_app_camera",
                    onClick = { onOpenApp(PhoneAppPage.CAMERA) },
                    modifier = Modifier.weight(1f)
                )
                PhoneAppTile(
                    label = "Maps",
                    icon = Icons.Default.Map,
                    tint = Color(0xFF53C972),
                    badge = null,
                    testTag = "phone_app_maps",
                    onClick = { onOpenApp(PhoneAppPage.MAPS) },
                    modifier = Modifier.weight(1f)
                )
                PhoneAppTile(
                    label = "Settings",
                    icon = Icons.Default.Settings,
                    tint = accent,
                    badge = null,
                    testTag = "phone_app_settings",
                    onClick = { onOpenApp(PhoneAppPage.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = device.tagline,
            fontFamily = InterFamily,
            fontSize = 10.sp,
            color = TextMuted,
            maxLines = 2
        )
    }
}

@Composable
private fun PhoneAppTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    badge: String?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = GtaCardSurface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .height(64.dp)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    fontFamily = InterFamily,
                    fontSize = 10.sp,
                    color = TextIce,
                    maxLines = 1
                )
            }
            if (badge != null) {
                Surface(
                    color = GtaCrimson,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = badge,
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneContactsScreen(
    accent: Color,
    wantedStars: Int,
    onCallContact: (String, String) -> Unit,
    onScrubWanted: () -> Unit,
    onSummonCar: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Text(
                text = "SPEED DIAL CONTACTS",
                fontFamily = OswaldFamily,
                fontSize = 14.sp,
                color = accent
            )
        }
        item {
            ContactActionRow(
                name = "0xNYX — Scrub Wanted",
                subtitle = if (wantedStars > 0) "Clear $wantedStars★ NCPD heat" else "Clean record",
                icon = Icons.Default.Security,
                tint = GtaHealthGreen,
                onClick = onScrubWanted
            )
        }
        item {
            ContactActionRow(
                name = "Valet — Hovercar Drop",
                subtitle = "Deliver personal ride nearby",
                icon = Icons.Default.DirectionsCar,
                tint = GtaGold,
                onClick = onSummonCar
            )
        }
        item {
            ContactActionRow(
                name = "Kaelen 'Viper' Vance",
                subtitle = "Chrome Vipers Syndicate",
                icon = Icons.Default.Call,
                tint = Color(0xFFFF4F8B),
                onClick = {
                    onCallContact(
                        "Kaelen",
                        "Yeah Vex, I hear you. Keep pushing through Chrome Docks, the crew's watching the gantries."
                    )
                }
            )
        }
        item {
            ContactActionRow(
                name = "Director Evelyn",
                subtitle = "Aethelgard Executive Line",
                icon = Icons.Default.Call,
                tint = GtaArmorBlue,
                onClick = {
                    onCallContact(
                        "Evelyn",
                        "Make this brief, Mercer. Aethelgard remembers every favor—and every betrayal."
                    )
                }
            )
        }
        item {
            ContactActionRow(
                name = "0xNYX — Direct Comms",
                subtitle = "Ghost Protocol Relay",
                icon = Icons.Default.Call,
                tint = GtaHealthGreen,
                onClick = {
                    onCallContact(
                        "0xNYX",
                        "Encrypted line's green. Stay off the spire cameras until we crack Lyra's partition."
                    )
                }
            )
        }
    }
}

@Composable
private fun ContactActionRow(
    name: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = GtaCardSurface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = TextIce, maxLines = 1)
                Text(subtitle, fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PhoneMessagesScreen(accent: Color) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("INBOX", fontFamily = OswaldFamily, fontSize = 14.sp, color = accent)
        }
        items(PhoneBrandCatalog.sampleMessages, key = { it.id }) { msg ->
            Surface(
                color = GtaCardSurface,
                border = BorderStroke(1.dp, GtaDivider),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(msg.sender, fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = accent)
                        Text(msg.timeLabel, fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted)
                    }
                    Text(msg.preview, fontFamily = InterFamily, fontSize = 11.sp, color = TextIce)
                }
            }
        }
    }
}

@Composable
private fun PhoneInternetScreen(
    accent: Color,
    onOpenGarage: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                color = Color(0xFF141923),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "eyefind.info // bleeter.net",
                    fontFamily = InterFamily,
                    fontSize = 11.sp,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        items(PhoneBrandCatalog.eyefindArticles, key = { it.id }) { article ->
            val col = Color(article.accentHex)
            Surface(
                color = GtaCardSurface,
                border = BorderStroke(1.dp, col.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(article.source, fontFamily = OswaldFamily, fontSize = 10.sp, color = col)
                    Text(article.headline, fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TextIce)
                    Text(article.summary, fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted)
                }
            }
        }
        item {
            Button(
                onClick = onOpenGarage,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("SOUTHERN MOTORS GARAGE", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PhoneCameraScreen(
    accent: Color,
    deviceName: String,
    activeFilter: String,
    shotsCount: Int,
    onSelectFilter: (String) -> Unit,
    onCapture: () -> Unit
) {
    val filters = listOf("NATURAL", "GRITTY IV", "GOLD V", "NIGHT")
    val tintColor = when (activeFilter) {
        "GRITTY IV" -> Color(0x5542525E)
        "GOLD V" -> Color(0x44E5A93B)
        "NIGHT" -> Color(0x5512264A)
        else -> Color.Transparent
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SNAPMATIC", fontFamily = OswaldFamily, fontSize = 14.sp, color = accent)
            Text("SHOTS: $shotsCount", fontFamily = InterFamily, fontSize = 10.sp, color = TextMuted)
        }

        // Viewfinder Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12))
                .background(tintColor)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val grid = Color.White.copy(alpha = 0.16f)
                drawLine(grid, Offset(w / 3f, 0f), Offset(w / 3f, h), 1f)
                drawLine(grid, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), 1f)
                drawLine(grid, Offset(0f, h / 3f), Offset(w, h / 3f), 1f)
                drawLine(grid, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), 1f)
                drawCircle(accent.copy(alpha = 0.65f), radius = 18.dp.toPx(), style = Stroke(1.5f))
            }
            Text(
                text = "$deviceName • $activeFilter",
                fontFamily = InterFamily,
                fontSize = 10.sp,
                color = TextIce.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            filters.forEach { f ->
                val sel = f == activeFilter
                Surface(
                    onClick = { onSelectFilter(f) },
                    color = if (sel) accent.copy(alpha = 0.25f) else GtaCardSurface,
                    border = BorderStroke(1.dp, if (sel) accent else GtaDivider),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = f.substringBefore(" "),
                            fontFamily = InterFamily,
                            fontSize = 9.sp,
                            color = if (sel) accent else TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onCapture,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = GtaObsidian),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("phone_camera_snap_button")
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("SNAP PHOTO", fontFamily = OswaldFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PhoneMapsScreen(
    accent: Color,
    save: CampaignSaveEntity,
    hud: HudSnapshot,
    onAutopilot: () -> Unit,
    onFastTravel: (DistrictId) -> Unit
) {
    val activeMission = StoryCampaign.missions[save.currentMissionId]
    val missionPending = activeMission != null &&
        !save.completedMissionsCsv.split(",").contains(activeMission.id)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Text("GPS & FAST TRAVEL", fontFamily = OswaldFamily, fontSize = 14.sp, color = accent)
        }
        item {
            Surface(
                color = Color(0xFF0A0F16),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val s = (size.minDimension * 0.45f) / CityWorldData.WORLD_HALF_EXTENT
                    drawLine(GtaDivider, Offset(cx, 0f), Offset(cx, size.height), 1f)
                    drawLine(GtaDivider, Offset(0f, cy), Offset(size.width, cy), 1f)
                    if (missionPending && activeMission != null) {
                        drawCircle(
                            GtaGold,
                            radius = 5.dp.toPx(),
                            center = Offset(cx + activeMission.beaconX * s, cy + activeMission.beaconZ * s)
                        )
                    }
                    drawCircle(
                        GtaHealthGreen,
                        radius = 4.5.dp.toPx(),
                        center = Offset(cx + hud.playerX * s, cy + hud.playerZ * s)
                    )
                }
            }
        }
        if (missionPending && activeMission != null) {
            item {
                Button(
                    onClick = onAutopilot,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GtaGold, contentColor = GtaObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WAYPOINT: ${activeMission.title}", fontFamily = OswaldFamily, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
        items(DistrictId.entries) { district ->
            OutlinedButton(
                onClick = { onFastTravel(district) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(district.accentHex).copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = district.displayName.uppercase(),
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = Color(district.accentHex)
                )
            }
        }
    }
}

@Composable
private fun PhoneSettingsScreen(
    selectedDevice: ParodyPhoneBrand,
    isVoiceMuted: Boolean,
    isSfxMuted: Boolean,
    onSelectBrand: (String) -> Unit,
    onToggleVoiceMute: () -> Unit,
    onToggleSfxMute: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Text(
                text = "ACTIVE HANDSET & AUDIO",
                fontFamily = OswaldFamily,
                fontSize = 14.sp,
                color = Color(selectedDevice.accentHex)
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleVoiceMute,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (isVoiceMuted) "VOICE: OFF" else "VOICE: ON", fontSize = 10.sp, color = TextIce)
                }
                OutlinedButton(
                    onClick = onToggleSfxMute,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (isSfxMuted) "SFX: OFF" else "SFX: ON", fontSize = 10.sp, color = TextIce)
                }
            }
        }
        item {
            Text(
                text = "PEARPHONE & ROBODROID CATALOG",
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = TextMuted
            )
        }
        items(PhoneBrandCatalog.allDevices, key = { it.id }) { brand ->
            val isSelected = brand.id == selectedDevice.id
            val brandColor = Color(brand.accentHex)
            Surface(
                onClick = { onSelectBrand(brand.id) },
                color = if (isSelected) brandColor.copy(alpha = 0.2f) else GtaCardSurface,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) brandColor else GtaDivider),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("phone_brand_${brand.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (brand.isFavorite) {
                                Icon(Icons.Default.Star, contentDescription = "Featured", tint = GtaGold, modifier = Modifier.size(12.dp))
                            }
                            Text(brand.modelName, fontFamily = InterFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TextIce, maxLines = 1)
                        }
                        Text("${brand.companyName} • ${brand.ecosystem.osName}", fontFamily = InterFamily, fontSize = 9.sp, color = TextMuted, maxLines = 1)
                    }
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = brandColor, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
