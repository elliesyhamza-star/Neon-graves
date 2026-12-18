package com.example

import com.example.data.CampaignSaveEntity
import com.example.game.FactionId
import com.example.game.NpcDisposition
import com.example.game.WorldSimulation
import com.example.gl.FramePacer
import com.example.story.ChapterStatus
import com.example.story.FactionStandingTier
import com.example.story.MissionLogAnalyzer
import com.example.story.StoryCampaign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun storyCampaignGraphIsValidAndHasThreeEndings() {
        assertEquals(5, StoryCampaign.orderedMissionIds.size)
        for (id in StoryCampaign.orderedMissionIds) {
            val mission = StoryCampaign.missions[id]
            assertNotNull("Mission $id should exist", mission)
            assertNotNull("Start node missing in $id", mission!!.nodes[mission.startNodeId])
            for (node in mission.nodes.values) {
                node.autoContinueNodeId?.let { next ->
                    assertNotNull("Auto node $next missing in $id", mission.nodes[next])
                }
                for (choice in node.choices) {
                    choice.nextNodeId?.let { next ->
                        assertNotNull("Choice node $next missing in $id", mission.nodes[next])
                    }
                }
            }
        }
        val finale = StoryCampaign.missions["act3_spire"]!!
        assertEquals(3, finale.nodes["n2"]!!.choices.size)
    }

    @Test
    fun worldSimulationHovercarFlightAndBoardWorks() {
        val sim = WorldSimulation(
            onCreditsEarned = {},
            onMissionBeaconTriggered = {},
            onPlayerDefeated = {}
        )
        // Walk near personal hovercar at (6, 6) and board
        sim.playerX = 5f
        sim.playerZ = 5f
        sim.input.interactVehicleRequested = true
        sim.update(0.02f)
        assertTrue("Player should board nearby hovercar", sim.inVehicle)

        // Climb and boost
        val startY = sim.carY
        sim.input.climbInput = 1f
        sim.input.boosting = true
        sim.input.moveY = 1f
        repeat(10) { sim.update(0.03f) }
        assertTrue("Hovercar should climb in altitude", sim.carY > startY)
        assertTrue("Hovercar should gain forward speed", sim.carSpeed > 5f)
    }

    @Test
    fun worldSimulationBuildingCrashPhysicsAndPauseWork() {
        var crashCount = 0
        val sim = WorldSimulation(
            onCreditsEarned = {},
            onMissionBeaconTriggered = {},
            onPlayerDefeated = {},
            onCrashImpact = { crashCount++ }
        )
        // Pause freezes simulation updates
        sim.isPaused = true
        val startX = sim.playerX
        sim.input.moveY = 1f
        assertNull(sim.update(0.05f))
        assertEquals(startX, sim.playerX, 0.001f)
        sim.isPaused = false

        // Fly directly into the first solid building to trigger crash physics & sparks
        val target = sim.buildings.first()
        sim.inVehicle = true
        sim.carX = target.x - (target.width * 0.5f + 4.0f)
        sim.carY = (target.height * 0.5f).coerceAtLeast(3f)
        sim.carZ = target.z
        sim.carYaw = 90f // +X direction toward building wall
        sim.carSpeed = 40f
        sim.input.moveY = 1f

        repeat(8) { sim.update(0.03f) }
        assertTrue("Building collision should trigger crash impact", crashCount > 0)
        assertTrue("Building crash should damage vehicle hull", sim.health < sim.maxHealth)
        assertTrue("Building crash should emit impact sparks", sim.sparks.isNotEmpty())
    }

    @Test
    fun voiceActorScriptBeatsSeparateNarrationAndQuotes() {
        val sample = "Rain hits the street. Kaelen whispers, \"Vex... are you awake?\" He turns away."
        val fullBeats = com.example.audio.VoiceActorEngine.parseScriptBeats(sample, includeNarration = true)
        assertTrue("Should include both narration and quote beats", fullBeats.any { !it.isDialogueQuote } && fullBeats.any { it.isDialogueQuote })
        val quoteBeats = fullBeats.filter { it.isDialogueQuote }
        assertEquals("Vex...", quoteBeats[0].text)
        assertTrue("Ellipsis beat should add dramatic pause", quoteBeats[0].pauseAfterMs >= 300L)
        assertEquals("are you awake?", quoteBeats[1].text)
        assertTrue("Question beat should add dramatic pause", quoteBeats[1].pauseAfterMs >= 240L)

        val linesOnly = com.example.audio.VoiceActorEngine.parseScriptBeats(sample, includeNarration = false)
        assertEquals(2, linesOnly.size)
        assertTrue(linesOnly.all { it.isDialogueQuote })
    }

    @Test
    fun missionLogAnalyzerTracksObjectivesFactionsAndChoices() {
        val save = CampaignSaveEntity(
            currentMissionId = "act2_docks",
            completedMissionsCsv = "act1_ashes",
            choiceFlagsCsv = "FORGAVE_KAELEN",
            vipersRep = 35,
            corpRep = -25,
            ghostRep = 15
        )

        val factions = MissionLogAnalyzer.analyzeFactions(save)
        val vipers = factions.first { it.faction == FactionId.CHROME_VIPERS }
        val corp = factions.first { it.faction == FactionId.AETHELGARD_CORP }
        val ghost = factions.first { it.faction == FactionId.GHOST_PROTOCOL }

        assertEquals(FactionStandingTier.TRUSTED, vipers.tier)
        assertTrue("Vipers perk should unlock at 25+ rep", vipers.perkUnlocked)
        assertEquals(FactionStandingTier.HOSTILE, corp.tier)
        assertFalse("Corp perk should remain locked below 25 rep", corp.perkUnlocked)
        assertEquals(FactionStandingTier.TRUSTED, ghost.tier)

        val entries = MissionLogAnalyzer.buildMissionLogEntries(save)
        assertEquals(StoryCampaign.orderedMissionIds.size, entries.size)
        assertEquals(ChapterStatus.COMPLETED, entries[0].status)
        assertEquals(ChapterStatus.ACTIVE, entries[1].status)
        assertEquals(ChapterStatus.LOCKED, entries[2].status)

        val act1Choices = entries[0].decisionPoints.first()
        assertEquals("c_forgive_kaelen", act1Choices.resolvedChoice?.id)
        assertTrue(act1Choices.branches.first { it.choice.id == "c_forgive_kaelen" }.wasChosen)
        assertFalse(act1Choices.branches.first { it.choice.id == "c_lone_wolf" }.wasChosen)

        val stats = MissionLogAnalyzer.computeStats(entries)
        assertEquals(1, stats.completedCount)
        assertEquals(1, stats.recordedChoicesCount)
    }

    @Test
    fun framePacerLocksTo30FpsAcrossRefreshRates() {
        val refreshRates = listOf(60, 90, 120)
        for (hz in refreshRates) {
            val pacer = FramePacer(FramePacer.DEFAULT_TARGET_FPS)
            val vsyncStepNs = 1_000_000_000L / hz
            var rendered = 0
            for (frame in 0 until hz) {
                val tNs = 1_000_000_000L + frame * vsyncStepNs
                if (pacer.shouldRenderFrame(tNs)) {
                    rendered++
                }
            }
            assertEquals("Expected exact 30 FPS on ${hz}Hz display", 30, rendered)
        }
    }

    @Test
    fun streetNpcsPatrolPanicAndTalkInteraction() {
        var creditsAwarded = 0
        val barks = mutableListOf<String>()
        val sim = WorldSimulation(
            onCreditsEarned = { creditsAwarded += it },
            onMissionBeaconTriggered = {},
            onPlayerDefeated = {},
            onRadioBark = { speaker, line -> barks.add("$speaker:$line") }
        )

        assertTrue("City should spawn street NPCs and vendors", sim.npcs.size >= 40)
        assertTrue("City should spawn illuminated kiosks", sim.streetKiosks.size >= 6)

        val movingNpc = sim.npcs.first { !it.isStationary }
        val startX = movingNpc.x
        val startZ = movingNpc.z
        repeat(5) { sim.update(0.033f) }
        assertTrue(
            "Patrolling NPC should walk along sidewalk",
            movingNpc.x != startX || movingNpc.z != startZ
        )

        // Greet vendor -> marks FRIENDLY, awards credits, speaks friendly reply
        val vendor = sim.npcs.first { it.isStationary }
        sim.inVehicle = false
        sim.playerX = vendor.x + 1.5f
        sim.playerZ = vendor.z
        sim.input.greetNpcRequested = true
        sim.update(0.033f)
        assertEquals(NpcDisposition.FRIENDLY, vendor.disposition)
        assertTrue("Greeting nearby NPC should award intel credits", creditsAwarded > 0)
        assertTrue("Greeting nearby NPC should trigger voiced bark", barks.isNotEmpty())

        // Antagonize patrolling NPC twice -> first warns (HOSTILE), second triggers panic & wanted
        sim.playerX = movingNpc.x + 2.0f
        sim.playerZ = movingNpc.z
        sim.input.antagonizeNpcRequested = true
        sim.update(0.033f)
        assertEquals(NpcDisposition.HOSTILE, movingNpc.disposition)
        assertEquals(1, movingNpc.tauntHits)

        sim.playerX = movingNpc.x + 2.0f
        sim.playerZ = movingNpc.z
        sim.input.antagonizeNpcRequested = true
        sim.update(0.033f)
        assertTrue("Repeat antagonize should escalate Wanted level", sim.wantedStars >= 1)
    }

    @Test
    fun trafficAndFleetIncludeFourDistinctVehicleBodyStyles() {
        val fleetStyles = com.example.game.VehicleType.entries.map { it.bodyStyle }.toSet()
        assertEquals(4, fleetStyles.size)
        assertTrue(com.example.game.VehicleType.entries.contains(com.example.game.VehicleType.IRONCLAD_HAULER))

        val traffic = com.example.game.CityWorldData.generateFlyingTraffic()
        val trafficStyles = traffic.map { it.bodyStyle }.toSet()
        assertEquals(
            "City traffic should spawn all 4 vehicle silhouettes",
            com.example.game.VehicleBodyStyle.entries.toSet(),
            trafficStyles
        )
    }

    @Test
    fun parodyPhoneCatalogIncludesPearPhoneRoboDroidAndAllRequestedBrands() {
        val devices = com.example.game.PhoneBrandCatalog.allDevices
        assertEquals(17, devices.size)

        val names = devices.map { it.modelName }.joinToString(" ")
        val companies = devices.map { it.companyName }.joinToString(" ")
        for (expectedBrand in listOf(
            "PearPhone", "iFone", "iPone", "FruitX", "iLuxury", "iBite",
            "RoboDroid", "Roboid", "Androyd", "Bugdroid", "RoboPhone",
            "DroidX", "BotBerry", "AndroMax", "RoboTech", "GreenDroid", "Driod"
        )) {
            assertTrue("Missing phone brand $expectedBrand", names.contains(expectedBrand))
        }
        for (expectedCompany in listOf("FruitTech", "PearMobile", "Phandroid", "Droidify", "RoboCell")) {
            assertTrue("Missing company $expectedCompany", companies.contains(expectedCompany))
        }
        assertTrue(com.example.game.PhoneBrandCatalog.sampleMessages.isNotEmpty())
        assertTrue(com.example.game.PhoneBrandCatalog.eyefindArticles.isNotEmpty())
    }

    @Test
    fun simulationHudSnapshotEmitsArmorClockAndAmmoTelemetry() {
        val sim = WorldSimulation(
            onCreditsEarned = {},
            onMissionBeaconTriggered = {},
            onPlayerDefeated = {}
        )
        var snapshot: com.example.game.HudSnapshot? = null
        repeat(3) {
            snapshot = sim.update(0.033f) ?: snapshot
        }
        assertNotNull(snapshot)
        assertTrue(snapshot!!.maxArmor >= 100)
        assertTrue(snapshot!!.gameTimeFormatted.contains(":"))
        assertTrue(snapshot!!.weaponName.isNotBlank())
        assertTrue(snapshot!!.ammoDisplay.contains("/"))
    }
}
