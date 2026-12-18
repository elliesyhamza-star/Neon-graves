package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.NeonGravesViewModel
import com.example.game.ScreenMode
import com.example.gl.CyberpunkViewport
import com.example.ui.CyberDeckScreen
import com.example.ui.DialogueOverlay
import com.example.ui.GameHudOverlay
import com.example.ui.InGamePhoneOverlay
import com.example.ui.MissionLogScreen
import com.example.ui.PauseMenuOverlay
import com.example.ui.TitleScreen
import com.example.ui.theme.NeonGravesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Immersive full-bleed horizontal gaming viewport
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            NeonGravesTheme {
                val vm: NeonGravesViewModel = viewModel()
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                val isSpeaking by vm.voiceActor.isSpeaking.collectAsStateWithLifecycle()
                val isVoiceMuted by vm.voiceActor.isMuted.collectAsStateWithLifecycle()
                val activeDeliveryLabel by vm.voiceActor.activeDeliveryLabel.collectAsStateWithLifecycle()
                val activeSubtitleSpeaker by vm.voiceActor.activeSubtitleSpeaker.collectAsStateWithLifecycle()
                val activeSubtitleText by vm.voiceActor.activeSubtitleText.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    if (uiState.screenMode != ScreenMode.TITLE) {
                        CyberpunkViewport(
                            simulation = vm.simulation,
                            onHudSnapshot = vm::onHudSnapshot,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    when (uiState.screenMode) {
                        ScreenMode.TITLE -> {
                            TitleScreen(
                                save = uiState.save,
                                hasExistingProgress = uiState.hasExistingProgress,
                                isVoiceMuted = isVoiceMuted,
                                isSfxMuted = uiState.isSfxMuted,
                                narrateStageDirections = uiState.narrateStageDirections,
                                selectedPhoneId = uiState.selectedPhoneId,
                                onToggleVoiceMute = vm::toggleVoiceMute,
                                onToggleSfxMute = vm::toggleSfxMute,
                                onToggleNarrationMode = { vm.toggleNarrationVoice() },
                                onSelectPhoneBrand = vm::selectPhoneBrand,
                                onContinue = vm::continueCampaign,
                                onNewGame = vm::startNewCampaign,
                                onExitApp = { finish() }
                            )
                        }

                        ScreenMode.PLAYING -> {
                            GameHudOverlay(
                                hud = uiState.hud,
                                save = uiState.save,
                                input = vm.simulation.input,
                                selectedPhoneId = uiState.selectedPhoneId,
                                unreadMessagesCount = uiState.unreadMessagesCount,
                                isPhoneOpen = uiState.isPhoneOpen,
                                isVoiceSpeaking = isSpeaking && !isVoiceMuted,
                                activeSubtitleSpeaker = activeSubtitleSpeaker,
                                activeSubtitleText = activeSubtitleText,
                                onOpenPhone = vm::togglePhone,
                                onOpenPause = vm::openPauseMenu,
                                onOpenCyberDeck = vm::openCyberDeck,
                                onOpenMissionLog = vm::openMissionLog,
                                onTriggerActiveMission = vm::openMissionDialogue,
                                onAutopilotToMission = vm::autopilotToActiveBeacon
                            )

                            AnimatedVisibility(
                                visible = uiState.isPhoneOpen,
                                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .padding(end = 14.dp, bottom = 10.dp)
                            ) {
                                InGamePhoneOverlay(
                                    selectedPhoneId = uiState.selectedPhoneId,
                                    save = uiState.save,
                                    hud = uiState.hud,
                                    unreadMessagesCount = uiState.unreadMessagesCount,
                                    cameraShotsCount = uiState.cameraShotsCount,
                                    activeCameraFilter = uiState.activeCameraFilter,
                                    isVoiceMuted = isVoiceMuted,
                                    isSfxMuted = uiState.isSfxMuted,
                                    onClose = vm::closePhone,
                                    onSelectBrand = vm::selectPhoneBrand,
                                    onCallContact = vm::phoneCallContact,
                                    onScrubWanted = vm::phoneScrubWanted,
                                    onSummonCar = vm::phoneSummonVehicle,
                                    onMarkMessagesRead = vm::markMessagesRead,
                                    onOpenCyberDeck = vm::openCyberDeck,
                                    onSetCameraFilter = vm::phoneSetCameraFilter,
                                    onCapturePhoto = vm::phoneCapturePhoto,
                                    onAutopilotMission = vm::autopilotToActiveBeacon,
                                    onFastTravelDistrict = vm::fastTravelToDistrict,
                                    onToggleVoiceMute = vm::toggleVoiceMute,
                                    onToggleSfxMute = vm::toggleSfxMute
                                )
                            }
                        }

                        ScreenMode.PAUSED -> {
                            PauseMenuOverlay(
                                save = uiState.save,
                                hud = uiState.hud,
                                isVoiceMuted = isVoiceMuted,
                                isSfxMuted = uiState.isSfxMuted,
                                narrateStageDirections = uiState.narrateStageDirections,
                                selectedPhoneId = uiState.selectedPhoneId,
                                onResume = vm::closeOverlayToPlay,
                                onOpenCyberDeck = vm::openCyberDeck,
                                onOpenMissionLog = vm::openMissionLog,
                                onAutopilotToMission = vm::autopilotToActiveBeacon,
                                onFastTravelDistrict = vm::fastTravelToDistrict,
                                onToggleVoiceMute = vm::toggleVoiceMute,
                                onToggleSfxMute = vm::toggleSfxMute,
                                onToggleNarrationMode = { vm.toggleNarrationVoice() },
                                onSelectPhoneBrand = vm::selectPhoneBrand,
                                onRespawnPlaza = vm::respawnAtPlaza,
                                onReturnToMainMenu = vm::returnToTitle,
                                onExitApp = { finish() }
                            )
                        }

                        ScreenMode.DIALOGUE -> {
                            val mission = uiState.activeDialogueMission
                            val node = uiState.activeDialogueNode
                            if (mission != null && node != null) {
                                DialogueOverlay(
                                    mission = mission,
                                    node = node,
                                    isSpeaking = isSpeaking,
                                    isVoiceMuted = isVoiceMuted,
                                    narrateStageDirections = uiState.narrateStageDirections,
                                    activeDeliveryLabel = activeDeliveryLabel,
                                    onToggleMute = vm::toggleVoiceMute,
                                    onToggleNarrationMode = {
                                        vm.toggleNarrationVoice()
                                        vm.replayCurrentVoice()
                                    },
                                    onReplayVoice = vm::replayCurrentVoice,
                                    onContinueAuto = vm::advanceAutoNode,
                                    onSelectChoice = vm::selectStoryChoice,
                                    onMinimizeToCity = vm::closeOverlayToPlay
                                )
                            }
                        }

                        ScreenMode.CYBERDECK -> {
                            CyberDeckScreen(
                                save = uiState.save,
                                hud = uiState.hud,
                                onClose = vm::closeOverlayToPlay,
                                onReturnToTitle = vm::returnToTitle,
                                onOpenMissionLog = vm::openMissionLog,
                                onAutopilotMission = vm::autopilotToActiveBeacon,
                                onStartMissionDirect = vm::openMissionDialogue,
                                onFastTravelDistrict = vm::fastTravelToDistrict,
                                onBuyOrEquipVehicle = vm::buyOrEquipVehicle,
                                onBuyCyberware = vm::purchaseCyberware,
                                onCompleteContract = vm::completeSideContract
                            )
                        }

                        ScreenMode.MISSION_LOG -> {
                            MissionLogScreen(
                                save = uiState.save,
                                hud = uiState.hud,
                                onClose = vm::closeOverlayToPlay,
                                onOpenCyberDeck = vm::openCyberDeck,
                                onAutopilotMission = vm::autopilotToActiveBeacon,
                                onStartMissionDirect = vm::openMissionDialogue,
                                onCompleteContract = vm::completeSideContract
                            )
                        }
                    }
                }
            }
        }
    }
}
