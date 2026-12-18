package com.example.game

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsEngine
import com.example.audio.SpeechPriority
import com.example.audio.VoiceActorEngine
import com.example.data.CampaignRepository
import com.example.data.CampaignSaveEntity
import com.example.data.NeonGravesDatabase
import com.example.story.DialogueNode
import com.example.story.StoryCampaign
import com.example.story.StoryChoice
import com.example.story.StoryMission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScreenMode {
    TITLE,
    PLAYING,
    PAUSED,
    DIALOGUE,
    CYBERDECK,
    MISSION_LOG
}

data class GameUiState(
    val screenMode: ScreenMode = ScreenMode.TITLE,
    val save: CampaignSaveEntity = CampaignSaveEntity(),
    val hud: HudSnapshot = HudSnapshot(),
    val activeDialogueMission: StoryMission? = null,
    val activeDialogueNode: DialogueNode? = null,
    val isSaveLoaded: Boolean = false,
    val hasExistingProgress: Boolean = false,
    val isSfxMuted: Boolean = false,
    val narrateStageDirections: Boolean = true,
    val isPhoneOpen: Boolean = false,
    val selectedPhoneId: String = "PEAR_PHONE_16",
    val unreadMessagesCount: Int = 2,
    val cameraShotsCount: Int = 0,
    val activeCameraFilter: String = "NATURAL"
)

class NeonGravesViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("neon_graves_prefs", Context.MODE_PRIVATE)
    private val dao = NeonGravesDatabase.getInstance(application).campaignDao()
    private val repository = CampaignRepository(dao)
    val sfx = SoundEffectsEngine()
    val voiceActor = VoiceActorEngine(
        context = application,
        onCommsStart = { sfx.playCommsOpen() },
        onCommsEnd = { sfx.playCommsClose() }
    )

    private val _uiState = MutableStateFlow(
        GameUiState(
            selectedPhoneId = prefs.getString("selected_phone_id", "PEAR_PHONE_16") ?: "PEAR_PHONE_16"
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    val simulation = WorldSimulation(
        onCreditsEarned = { delta -> addCredits(delta) },
        onMissionBeaconTriggered = { missionId ->
            viewModelScope.launch {
                openMissionDialogue(missionId)
            }
        },
        onPlayerDefeated = {
            viewModelScope.launch {
                val s = _uiState.value.save
                val updated = s.copy(credits = (s.credits - 150).coerceAtLeast(0))
                repository.saveProgress(updated)
            }
        },
        onLaserFired = { sfx.playLaser() },
        onCrashImpact = { intensity -> sfx.playCrash(intensity) },
        onBoostIgnited = { sfx.playBoost() },
        onEmpTriggered = { sfx.playEmp() },
        onPickupCollected = { sfx.playPickup() },
        onJumpTriggered = { sfx.playJump() },
        onRadioBark = { speaker, line ->
            if (_uiState.value.screenMode == ScreenMode.PLAYING) {
                val priority = when (speaker) {
                    "NCPD Dispatch", "Kaelen", "Evelyn", "0xNYX", "Vex Mercer" -> SpeechPriority.INTERACTION
                    else -> SpeechPriority.AMBIENT
                }
                voiceActor.speak(speaker, line, priority)
            }
        }
    )

    init {
        viewModelScope.launch {
            val initial = repository.ensureInitialized()
            syncSimulationWithSave(initial)
            _uiState.update {
                it.copy(
                    save = initial,
                    isSaveLoaded = true,
                    hasExistingProgress = initial.completedMissionsCsv.isNotBlank() ||
                        initial.credits != 1000 ||
                        initial.currentMissionId != "act1_ashes"
                )
            }
            repository.saveFlow.collect { latest ->
                if (latest != null) {
                    syncSimulationWithSave(latest)
                    _uiState.update {
                        it.copy(
                            save = latest,
                            hasExistingProgress = latest.completedMissionsCsv.isNotBlank() ||
                                latest.credits != 1000 ||
                                latest.currentMissionId != "act1_ashes"
                        )
                    }
                }
            }
        }
    }

    private fun syncSimulationWithSave(save: CampaignSaveEntity) {
        val vehicle = VehicleType.entries.firstOrNull { it.name == save.equippedVehicle }
            ?: VehicleType.VIPER_INTERCEPTOR
        val mods = save.unlockedCyberwareCsv.split(",").filter { it.isNotBlank() }.toSet()
        simulation.configureLoadout(
            vehicleType = vehicle,
            armorMod = mods.contains(CyberwareId.SUBDERMAL_ARMOR.name),
            thrusterMod = mods.contains(CyberwareId.THRUSTER_OVERDRIVE.name),
            scramblerMod = mods.contains(CyberwareId.SIGNAL_SCRAMBLER.name)
        )

        val currentMission = StoryCampaign.missions[save.currentMissionId]
        if (currentMission != null && !save.completedMissionsCsv.split(",").contains(currentMission.id)) {
            val (r, g, b) = when (currentMission.district) {
                DistrictId.NEON_PLAZA -> Triple(0f, 0.94f, 1f)
                DistrictId.CHROME_DOCKS -> Triple(1f, 0.16f, 0.52f)
                DistrictId.AETHELGARD_SPIRE -> Triple(1f, 0.72f, 0f)
                DistrictId.UNDERCITY -> Triple(0f, 1f, 0.61f)
            }
            simulation.activeBeacon = MissionBeacon(
                missionId = currentMission.id,
                title = currentMission.title,
                x = currentMission.beaconX,
                y = currentMission.beaconY,
                z = currentMission.beaconZ,
                radius = 9.5f,
                r = r, g = g, b = b
            )
        } else {
            simulation.activeBeacon = null
        }
    }

    fun onHudSnapshot(snapshot: HudSnapshot) {
        _uiState.update { it.copy(hud = snapshot) }
    }

    fun continueCampaign() {
        simulation.isPaused = false
        _uiState.update { it.copy(screenMode = ScreenMode.PLAYING, isPhoneOpen = false) }
        val m = StoryCampaign.missions[_uiState.value.save.currentMissionId]
        if (m != null) {
            voiceActor.speak("Vex Mercer", m.hudObjective, SpeechPriority.INTERACTION)
        }
    }

    fun startNewCampaign() {
        viewModelScope.launch {
            val fresh = repository.resetCampaign()
            simulation.resetToSafePlaza()
            simulation.isPaused = false
            syncSimulationWithSave(fresh)
            _uiState.update {
                it.copy(
                    save = fresh,
                    screenMode = ScreenMode.PLAYING,
                    activeDialogueMission = null,
                    activeDialogueNode = null,
                    isPhoneOpen = false
                )
            }
            simulation.showBanner("ACT I: REACH THE NEON PLAZA BEACON")
            voiceActor.speak("Kaelen", "Vex, get to the Neon Plaza crash site. Fast.", SpeechPriority.STORY_COMMS)
        }
    }

    fun openPauseMenu() {
        voiceActor.stop()
        simulation.isPaused = true
        _uiState.update { it.copy(screenMode = ScreenMode.PAUSED, isPhoneOpen = false) }
    }

    fun openCyberDeck() {
        voiceActor.stop()
        simulation.isPaused = true
        _uiState.update { it.copy(screenMode = ScreenMode.CYBERDECK, isPhoneOpen = false) }
    }

    fun openMissionLog() {
        voiceActor.stop()
        simulation.isPaused = true
        _uiState.update { it.copy(screenMode = ScreenMode.MISSION_LOG, isPhoneOpen = false) }
    }

    fun closeOverlayToPlay() {
        voiceActor.stop()
        simulation.isPaused = false
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.PLAYING,
                activeDialogueMission = null,
                activeDialogueNode = null,
                isPhoneOpen = false
            )
        }
    }

    fun togglePhone() {
        val willOpen = !_uiState.value.isPhoneOpen
        if (willOpen) {
            val device = PhoneBrandCatalog.byId(_uiState.value.selectedPhoneId)
            sfx.playPhoneChime(device.ecosystem == PhoneEcosystem.PEAR_OS)
        }
        _uiState.update { it.copy(isPhoneOpen = willOpen) }
    }

    fun closePhone() {
        _uiState.update { it.copy(isPhoneOpen = false) }
    }

    fun selectPhoneBrand(deviceId: String) {
        val device = PhoneBrandCatalog.byId(deviceId)
        prefs.edit().putString("selected_phone_id", device.id).apply()
        sfx.playPhoneChime(device.ecosystem == PhoneEcosystem.PEAR_OS)
        _uiState.update { it.copy(selectedPhoneId = device.id) }
        simulation.showBanner("DEVICE SWITCHED: ${device.modelName.uppercase()}")
    }

    fun markMessagesRead() {
        _uiState.update { it.copy(unreadMessagesCount = 0) }
    }

    fun phoneCallContact(contactName: String, spokenLine: String) {
        val device = PhoneBrandCatalog.byId(_uiState.value.selectedPhoneId)
        sfx.playPhoneChime(device.ecosystem == PhoneEcosystem.PEAR_OS)
        voiceActor.speak(contactName, spokenLine, SpeechPriority.INTERACTION)
        simulation.showBanner("ON CALL: ${contactName.uppercase()}")
    }

    fun phoneScrubWanted() {
        val device = PhoneBrandCatalog.byId(_uiState.value.selectedPhoneId)
        sfx.playPhoneChime(device.ecosystem == PhoneEcosystem.PEAR_OS)
        if (simulation.wantedStars <= 0) {
            voiceActor.speak("0xNYX", "Your plates are already clean, Vex. Stay sharp.", SpeechPriority.INTERACTION)
            simulation.showBanner("CLEARANCE: NO ACTIVE WARRANTS")
            return
        }
        simulation.wantedStars = (simulation.wantedStars - 2).coerceAtLeast(0)
        if (simulation.wantedStars == 0) {
            simulation.drones.clear()
        }
        voiceActor.speak("0xNYX", "Routing spoofed telemetry through the grid. NCPD heat scrubbed.", SpeechPriority.INTERACTION)
        simulation.showBanner("0xNYX SCRUBBED NCPD HEAT")
    }

    fun phoneSummonVehicle() {
        val device = PhoneBrandCatalog.byId(_uiState.value.selectedPhoneId)
        sfx.playPhoneChime(device.ecosystem == PhoneEcosystem.PEAR_OS)
        simulation.input.summonCarRequested = true
        _uiState.update { it.copy(isPhoneOpen = false) }
        voiceActor.speak("Kaelen", "Valet drone inbound with your hovercar. Keep moving.", SpeechPriority.INTERACTION)
    }

    fun phoneSetCameraFilter(filterName: String) {
        _uiState.update { it.copy(activeCameraFilter = filterName) }
    }

    fun phoneCapturePhoto() {
        val device = PhoneBrandCatalog.byId(_uiState.value.selectedPhoneId)
        sfx.playPickup()
        val nextCount = _uiState.value.cameraShotsCount + 1
        _uiState.update { it.copy(cameraShotsCount = nextCount) }
        simulation.showBanner("SNAP #$nextCount SAVED (${device.modelName.uppercase()})")
    }

    fun respawnAtPlaza() {
        simulation.resetToSafePlaza()
        simulation.isPaused = false
        _uiState.update { it.copy(screenMode = ScreenMode.PLAYING, isPhoneOpen = false) }
        simulation.showBanner("RESPAWNED AT NEON PLAZA")
    }

    fun toggleSfxMute() {
        val next = !_uiState.value.isSfxMuted
        sfx.isMuted = next
        _uiState.update { it.copy(isSfxMuted = next) }
    }

    fun returnToTitle() {
        voiceActor.stop()
        simulation.isPaused = true
        _uiState.update { it.copy(screenMode = ScreenMode.TITLE, isPhoneOpen = false) }
    }

    fun openMissionDialogue(missionId: String) {
        if (_uiState.value.screenMode == ScreenMode.DIALOGUE) return
        val mission = StoryCampaign.missions[missionId] ?: return
        val startNode = mission.nodes[mission.startNodeId] ?: return
        simulation.isPaused = true
        _uiState.update {
            it.copy(
                screenMode = ScreenMode.DIALOGUE,
                activeDialogueMission = mission,
                activeDialogueNode = startNode,
                isPhoneOpen = false
            )
        }
        voiceActor.speak(startNode.speaker, startNode.body, SpeechPriority.STORY_COMMS)
    }

    fun advanceAutoNode() {
        val state = _uiState.value
        val mission = state.activeDialogueMission ?: return
        val node = state.activeDialogueNode ?: return
        val nextId = node.autoContinueNodeId ?: return
        val nextNode = mission.nodes[nextId] ?: return
        _uiState.update { it.copy(activeDialogueNode = nextNode) }
        voiceActor.speak(nextNode.speaker, nextNode.body, SpeechPriority.STORY_COMMS)
    }

    fun replayCurrentVoice() {
        val node = _uiState.value.activeDialogueNode ?: return
        voiceActor.speak(node.speaker, node.body, SpeechPriority.STORY_COMMS)
    }

    fun toggleVoiceMute() {
        val node = _uiState.value.activeDialogueNode
        voiceActor.toggleMute(node?.speaker, node?.body)
    }

    fun toggleNarrationVoice(): Boolean {
        val next = !voiceActor.narrateStageDirections
        voiceActor.narrateStageDirections = next
        _uiState.update { it.copy(narrateStageDirections = next) }
        return next
    }

    override fun onCleared() {
        voiceActor.shutdown()
        super.onCleared()
    }

    fun selectStoryChoice(choice: StoryChoice) {
        val state = _uiState.value
        val mission = state.activeDialogueMission ?: return

        viewModelScope.launch {
            val save = _uiState.value.save
            val flags = save.choiceFlagsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (choice.flagGranted.isNotBlank()) {
                flags.add(choice.flagGranted)
            }

            if (choice.wantedDelta > 0) {
                simulation.raiseWanted(choice.wantedDelta)
            }

            val updatedEnding = when {
                choice.flagGranted.startsWith("ENDING_") -> choice.flagGranted
                else -> save.endingUnlocked
            }

            var updatedSave = save.copy(
                choiceFlagsCsv = flags.joinToString(","),
                endingUnlocked = updatedEnding,
                credits = (save.credits + choice.creditsDelta).coerceAtLeast(0),
                vipersRep = (save.vipersRep + choice.vipersRepDelta).coerceIn(-100, 100),
                corpRep = (save.corpRep + choice.corpRepDelta).coerceIn(-100, 100),
                ghostRep = (save.ghostRep + choice.ghostRepDelta).coerceIn(-100, 100)
            )

            val nextNodeId = choice.nextNodeId
            if (nextNodeId != null && mission.nodes.containsKey(nextNodeId)) {
                repository.saveProgress(updatedSave)
                val nextNode = mission.nodes[nextNodeId]!!
                _uiState.update {
                    it.copy(activeDialogueNode = nextNode)
                }
                voiceActor.speak(nextNode.speaker, nextNode.body, SpeechPriority.STORY_COMMS)
            } else {
                voiceActor.stop()
                val completed = save.completedMissionsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
                val firstCompletion = completed.add(mission.id)
                val nextMission = choice.overrideNextMissionId ?: mission.defaultNextMissionId ?: mission.id
                val bonus = if (firstCompletion) mission.rewardCredits else 0

                updatedSave = updatedSave.copy(
                    completedMissionsCsv = completed.joinToString(","),
                    currentMissionId = nextMission,
                    credits = updatedSave.credits + bonus
                )
                repository.saveProgress(updatedSave)
                simulation.isPaused = false
                _uiState.update {
                    it.copy(
                        screenMode = ScreenMode.PLAYING,
                        activeDialogueMission = null,
                        activeDialogueNode = null
                    )
                }
                simulation.showBanner("MISSION COMPLETE (+$${bonus + choice.creditsDelta})")
            }
        }
    }

    fun autopilotToActiveBeacon() {
        val beacon = simulation.activeBeacon ?: return
        val offsetX = (beacon.x - 10f).coerceIn(-205f, 205f)
        val offsetZ = (beacon.z - 10f).coerceIn(-205f, 205f)
        simulation.warpNear(offsetX, offsetZ)
        simulation.isPaused = false
        _uiState.update { it.copy(screenMode = ScreenMode.PLAYING, isPhoneOpen = false) }
        simulation.showBanner("AUTOPILOT ARRIVED: ${beacon.title.uppercase()}")
    }

    fun fastTravelToDistrict(district: DistrictId) {
        simulation.warpNear(district.centerX, district.centerZ)
        simulation.isPaused = false
        _uiState.update { it.copy(screenMode = ScreenMode.PLAYING, isPhoneOpen = false) }
        simulation.showBanner("ARRIVED IN ${district.displayName.uppercase()}")
    }

    fun buyOrEquipVehicle(vehicle: VehicleType) {
        viewModelScope.launch {
            val save = _uiState.value.save
            val unlocked = save.unlockedVehiclesCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (unlocked.contains(vehicle.name)) {
                repository.saveProgress(save.copy(equippedVehicle = vehicle.name))
                simulation.showBanner("EQUIPPED ${vehicle.displayName.uppercase()}")
            } else if (save.credits >= vehicle.unlockCost) {
                unlocked.add(vehicle.name)
                repository.saveProgress(
                    save.copy(
                        credits = save.credits - vehicle.unlockCost,
                        unlockedVehiclesCsv = unlocked.joinToString(","),
                        equippedVehicle = vehicle.name
                    )
                )
                simulation.showBanner("UNLOCKED ${vehicle.displayName.uppercase()}")
            }
        }
    }

    fun purchaseCyberware(mod: CyberwareId) {
        viewModelScope.launch {
            val save = _uiState.value.save
            val unlocked = save.unlockedCyberwareCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (!unlocked.contains(mod.name) && save.credits >= mod.cost) {
                unlocked.add(mod.name)
                repository.saveProgress(
                    save.copy(
                        credits = save.credits - mod.cost,
                        unlockedCyberwareCsv = unlocked.joinToString(",")
                    )
                )
                simulation.showBanner("INSTALLED ${mod.displayName.uppercase()}")
            }
        }
    }

    fun completeSideContract(faction: FactionId) {
        viewModelScope.launch {
            val save = _uiState.value.save
            val updated = when (faction) {
                FactionId.CHROME_VIPERS -> save.copy(
                    credits = save.credits + 450,
                    vipersRep = (save.vipersRep + 10).coerceIn(-100, 100)
                )
                FactionId.AETHELGARD_CORP -> save.copy(
                    credits = save.credits + 550,
                    corpRep = (save.corpRep + 10).coerceIn(-100, 100)
                )
                FactionId.GHOST_PROTOCOL -> save.copy(
                    credits = save.credits + 400,
                    ghostRep = (save.ghostRep + 10).coerceIn(-100, 100)
                )
            }
            repository.saveProgress(updated)
            simulation.showBanner("${faction.displayName.uppercase()} CONTRACT PAYOUT")
        }
    }

    private fun addCredits(delta: Int) {
        viewModelScope.launch {
            val save = _uiState.value.save
            repository.saveProgress(save.copy(credits = (save.credits + delta).coerceAtLeast(0)))
        }
    }
}
