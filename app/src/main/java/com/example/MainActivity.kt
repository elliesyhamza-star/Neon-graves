package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.NeonGravesViewModel
import com.example.game.ScreenMode
import com.example.gl.CyberpunkViewport
import com.example.ui.CyberDeckScreen
import com.example.ui.DialogueOverlay
import com.example.ui.GameHudOverlay
import com.example.ui.TitleScreen
import com.example.ui.theme.NeonGravesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeonGravesTheme {
                val vm: NeonGravesViewModel = viewModel()
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Keep 3D OpenGL ES 3.0 Cyberpunk World rendered beneath HUD/Dialogue/Deck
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
                                onContinue = vm::continueCampaign,
                                onNewGame = vm::startNewCampaign
                            )
                        }

                        ScreenMode.PLAYING -> {
                            GameHudOverlay(
                                hud = uiState.hud,
                                save = uiState.save,
                                input = vm.simulation.input,
                                onOpenCyberDeck = vm::openCyberDeck,
                                onTriggerActiveMission = vm::openMissionDialogue,
                                onAutopilotToMission = vm::autopilotToActiveBeacon
                            )
                        }

                        ScreenMode.DIALOGUE -> {
                            val mission = uiState.activeDialogueMission
                            val node = uiState.activeDialogueNode
                            if (mission != null && node != null) {
                                DialogueOverlay(
                                    mission = mission,
                                    node = node,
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
                                onAutopilotMission = vm::autopilotToActiveBeacon,
                                onStartMissionDirect = vm::openMissionDialogue,
                                onFastTravelDistrict = vm::fastTravelToDistrict,
                                onBuyOrEquipVehicle = vm::buyOrEquipVehicle,
                                onBuyCyberware = vm::purchaseCyberware,
                                onCompleteContract = vm::completeSideContract
                            )
                        }
                    }
                }
            }
        }
    }
}
