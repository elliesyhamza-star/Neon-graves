package com.example

import com.example.game.WorldSimulation
import com.example.story.StoryCampaign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
