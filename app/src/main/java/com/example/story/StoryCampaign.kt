package com.example.story

import com.example.game.DistrictId
import com.example.game.FactionId

data class StoryChoice(
    val id: String,
    val label: String,
    val emotionalSubtext: String,
    val flagGranted: String,
    val vipersRepDelta: Int = 0,
    val corpRepDelta: Int = 0,
    val ghostRepDelta: Int = 0,
    val creditsDelta: Int = 0,
    val wantedDelta: Int = 0,
    val nextNodeId: String?, // null = finish mission
    val overrideNextMissionId: String? = null
)

data class DialogueNode(
    val id: String,
    val speaker: String,
    val speakerRole: String,
    val faction: FactionId?,
    val body: String,
    val choices: List<StoryChoice>,
    val autoContinueNodeId: String? = null
)

data class StoryMission(
    val id: String,
    val actLabel: String,
    val title: String,
    val district: DistrictId,
    val beaconX: Float,
    val beaconY: Float,
    val beaconZ: Float,
    val hudObjective: String,
    val summary: String,
    val rewardCredits: Int,
    val defaultNextMissionId: String?,
    val startNodeId: String,
    val nodes: Map<String, DialogueNode>
)

object StoryCampaign {

    val missions: Map<String, StoryMission> = mapOf(
        "act1_ashes" to StoryMission(
            id = "act1_ashes",
            actLabel = "ACT I // ECHOES IN THE RAIN",
            title = "Ashes in the Rain",
            district = DistrictId.NEON_PLAZA,
            beaconX = -48f,
            beaconY = 0f,
            beaconZ = -48f,
            hudObjective = "Reach the crashed courier beacon in Neon Plaza",
            summary = "Three years after the Blackout of '74, a dying courier drops a neural shard humming with your sister Lyra's childhood lullaby.",
            rewardCredits = 800,
            defaultNextMissionId = "act2_docks",
            startNodeId = "n1",
            nodes = mapOf(
                "n1" to DialogueNode(
                    id = "n1",
                    speaker = "Kaelen 'Viper' Vance",
                    speakerRole = "Chrome Vipers Lieutenant",
                    faction = FactionId.CHROME_VIPERS,
                    body = "Rain hits the cracked asphalt like static. Kaelen kneels beside the smoking courier wreck, holding a fractured blue memory core—and a tarnished silver locket with your sister's initials.\n\n\"Vex... I didn't want to believe the rumors,\" Kaelen whispers, his voice shaking beneath his helmet. \"Lyra's signal didn't flatline in '74. Aethelgard pulled her mind out of the rubble.\"",
                    choices = emptyList(),
                    autoContinueNodeId = "n2"
                ),
                "n2" to DialogueNode(
                    id = "n2",
                    speaker = "Vex Mercer",
                    speakerRole = "Former Rescue Pilot",
                    faction = null,
                    body = "Your chest tightens around an ache you've carried for three hollow years. You remember holding Lyra's hand on the Docks walkway moments before the sky fell—and waking up alone in a Trauma Bay.\n\nKaelen looks at you, guilt burning in his eyes. \"I ran when the spire collapsed, Vex. I left her behind. Tell me what you want from me.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_forgive_kaelen",
                            label = "\"We were kids, Kaelen. We find her together.\"",
                            emotionalSubtext = "Forgive Kaelen and bond with the Chrome Vipers.",
                            flagGranted = "FORGAVE_KAELEN",
                            vipersRepDelta = 25,
                            ghostRepDelta = 5,
                            creditsDelta = 400,
                            nextNodeId = "n3_bond"
                        ),
                        StoryChoice(
                            id = "c_lone_wolf",
                            label = "\"Just give me the shard. I'm not losing anyone else.\"",
                            emotionalSubtext = "Keep your pain guarded; push Kaelen away.",
                            flagGranted = "GUARDED_HEART",
                            vipersRepDelta = -10,
                            corpRepDelta = 10,
                            ghostRepDelta = 15,
                            creditsDelta = 400,
                            nextNodeId = "n3_cold"
                        )
                    )
                ),
                "n3_bond" to DialogueNode(
                    id = "n3_bond",
                    speaker = "Kaelen 'Viper' Vance",
                    speakerRole = "Chrome Vipers Lieutenant",
                    faction = FactionId.CHROME_VIPERS,
                    body = "Kaelen exhales slowly, pressing the warm locket into your palm. \"Then we tear the skyline apart until she's breathing real air again. Meet me over at the Chrome Docks—Aethelgard's freighters still carry the black-box manifests from that night.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_finish_act1_a",
                            label = "Accept Kaelen's alliance & head for Chrome Docks",
                            emotionalSubtext = "Continue to Act II",
                            flagGranted = "ACT1_COMPLETE",
                            nextNodeId = null
                        )
                    )
                ),
                "n3_cold" to DialogueNode(
                    id = "n3_cold",
                    speaker = "0xNYX [ENCRYPTED COMMS]",
                    speakerRole = "Ghost Protocol Netrunner",
                    faction = FactionId.GHOST_PROTOCOL,
                    body = "A quiet, gentle voice cuts through your neural link before Kaelen can answer. \"Don't shut everyone out, Vex. I've been listening to your sister's ghost hum beneath the neon grid for months. She's frightened—and she still remembers your voice. Come to the Chrome Docks before Aethelgard scrubs the manifest.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_finish_act1_b",
                            label = "Pocket the locket & fly to Chrome Docks",
                            emotionalSubtext = "Continue to Act II",
                            flagGranted = "ACT1_COMPLETE",
                            nextNodeId = null
                        )
                    )
                )
            )
        ),

        "act2_docks" to StoryMission(
            id = "act2_docks",
            actLabel = "ACT II // WEIGHT OF IRON",
            title = "The Docks Remember",
            district = DistrictId.CHROME_DOCKS,
            beaconX = -96f,
            beaconY = 0f,
            beaconZ = 96f,
            hudObjective = "Fly to Chrome Docks freight yard",
            summary = "Aethelgard purge-drones are incinerating the '74 disaster archives—while Dockworkers remain trapped inside the burning gantry.",
            rewardCredits = 1200,
            defaultNextMissionId = "act2_undercity",
            startNodeId = "n1",
            nodes = mapOf(
                "n1" to DialogueNode(
                    id = "n1",
                    speaker = "Aethelgard Purge Commander",
                    speakerRole = "Corporate Lockdown Unit",
                    faction = FactionId.AETHELGARD_CORP,
                    body = "Searchlights sweep the rain-soaked shipping containers. Smoke rises from Gantry 4 where a dozen civilian dockworkers—families who survived the Blackout—are sealed behind plasma shutters.\n\nAcross the pier, an armored data-skiff is spooling up to lift off with the decrypted Elysium Vault coordinates.",
                    choices = emptyList(),
                    autoContinueNodeId = "n2"
                ),
                "n2" to DialogueNode(
                    id = "n2",
                    speaker = "0xNYX",
                    speakerRole = "Ghost Protocol",
                    faction = FactionId.GHOST_PROTOCOL,
                    body = "\"Vex, you only have seconds before the skiff clears airspace!\" Nyx's voice breaks with urgency. \"If you blow the shutter locks to save those workers, the skiff escapes and NCPD will flag your transponder. If you chase the skiff, those people won't survive the thermal purge.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_save_workers",
                            label = "Shatter the locks & rescue the Dockworkers",
                            emotionalSubtext = "Lyra wouldn't want blood on her name.",
                            flagGranted = "SAVED_DOCKWORKERS",
                            vipersRepDelta = 20,
                            ghostRepDelta = 25,
                            corpRepDelta = -20,
                            wantedDelta = 2,
                            creditsDelta = 300,
                            nextNodeId = "n3_saved"
                        ),
                        StoryChoice(
                            id = "c_seize_skiff",
                            label = "Intercept the data-skiff at all costs",
                            emotionalSubtext = "Nothing matters except finding Lyra first.",
                            flagGranted = "SEIZED_SKIFF_DATA",
                            vipersRepDelta = -10,
                            corpRepDelta = 15,
                            ghostRepDelta = -20,
                            creditsDelta = 900,
                            nextNodeId = "n3_seized"
                        )
                    )
                ),
                "n3_saved" to DialogueNode(
                    id = "n3_saved",
                    speaker = "Rescued Dockworker",
                    speakerRole = "Sector 4 Survivor",
                    faction = FactionId.CHROME_VIPERS,
                    body = "Exhausted families stumble into the neon mist, clutching one another. An elderly engineer presses a weathered access token into your hand. \"We saw your sister the night the towers fell, kid. She gave her oxygen mask to a crying child before the med-ship took her. Look beneath the Undercity relays—0xNYX can patch you into her voice.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_to_undercity_a",
                            label = "Head to the Undercity to hear Lyra",
                            emotionalSubtext = "Proceed to Undercity Vault",
                            flagGranted = "HEARD_LYRA_KINDNESS",
                            nextNodeId = null
                        )
                    )
                ),
                "n3_seized" to DialogueNode(
                    id = "n3_seized",
                    speaker = "Director Evelyn Vance-Kerr",
                    speakerRole = "Aethelgard Executive",
                    faction = FactionId.AETHELGARD_CORP,
                    body = "As the skiff's drive cores fall silent in your crosshairs, an encrypted corporate hologram flickers onto your windshield. Evelyn's face is pale, tired, devoid of arrogance.\n\n\"You're ruthless enough to survive this city, Mercer,\" she says softly. \"Before you storm my spire, descend to the Undercity and talk to the girl you think you're saving.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_to_undercity_b",
                            label = "Fly down to the Undercity relays",
                            emotionalSubtext = "Proceed to Undercity Vault",
                            flagGranted = "CORP_NOTICED_VEX",
                            nextNodeId = null
                        )
                    )
                )
            )
        ),

        "act2_undercity" to StoryMission(
            id = "act2_undercity",
            actLabel = "ACT II // GHOST IN THE STATIC",
            title = "Lullaby in Blue",
            district = DistrictId.UNDERCITY,
            beaconX = 96f,
            beaconY = 0f,
            beaconZ = 96f,
            hudObjective = "Descend to the Undercity netrunner relay",
            summary = "Inside a cathedral of humming server racks, 0xNYX opens a fragile channel to Lyra's trapped consciousness.",
            rewardCredits = 1500,
            defaultNextMissionId = "act3_convoy",
            startNodeId = "n1",
            nodes = mapOf(
                "n1" to DialogueNode(
                    id = "n1",
                    speaker = "0xNYX",
                    speakerRole = "Ghost Protocol",
                    faction = FactionId.GHOST_PROTOCOL,
                    body = "Emerald holographic threads cascade through the damp alley. Nyx connects your neural link to a pulsing crystal node. For three heartbeats there is only rain—and then a small, fragile voice you know better than your own breath.\n\n\"...Vex? Is that really you? The rain sounds so loud up there.\"",
                    choices = emptyList(),
                    autoContinueNodeId = "n2"
                ),
                "n2" to DialogueNode(
                    id = "n2",
                    speaker = "Lyra Mercer [NEURAL ECHO]",
                    speakerRole = "Elysium Vault Subject 09",
                    faction = null,
                    body = "\"I'm scared, Vex. My body didn't survive the collapse—they only saved my mind inside glass. Every time someone draws power from my lattice, I forget a piece of our home. Yesterday I forgot what mom's laugh sounded like.\"\n\nHer hologram reaches out, trembling. \"Please don't let me become just another ghost in the Neon Graves.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_promise_return",
                            label = "\"Hold on, Lyra. I'll build you a new body and bring you home.\"",
                            emotionalSubtext = "Vow to pull Lyra back into the physical world.",
                            flagGranted = "PROMISE_RETURN",
                            vipersRepDelta = 15,
                            ghostRepDelta = 10,
                            nextNodeId = "n3_lyra"
                        ),
                        StoryChoice(
                            id = "c_promise_peace",
                            label = "\"I won't let them hurt you anymore. I swear I'll set you free.\"",
                            emotionalSubtext = "Vow to end her suffering—whatever the cost.",
                            flagGranted = "PROMISE_FREEDOM",
                            ghostRepDelta = 25,
                            corpRepDelta = 5,
                            nextNodeId = "n3_lyra"
                        )
                    )
                ),
                "n3_lyra" to DialogueNode(
                    id = "n3_lyra",
                    speaker = "Lyra Mercer [NEURAL ECHO]",
                    speakerRole = "Elysium Vault Subject 09",
                    faction = null,
                    body = "Before the signal fractures into static, Lyra smiles through the interference. \"Remember when we used to watch the flying cars from the Docks roof? Wait for me there... one way or another.\"\n\nNyx wipes a tear from beneath their circuit mask. \"Aethelgard's transfer convoy launches over Neon Plaza in minutes. If we want into the Spire, we take it now.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_undercity_done",
                            label = "Launch toward the skyline convoy",
                            emotionalSubtext = "Advance to Act III",
                            flagGranted = "SPOKE_WITH_LYRA",
                            nextNodeId = null
                        )
                    )
                )
            )
        ),

        "act3_convoy" to StoryMission(
            id = "act3_convoy",
            actLabel = "ACT III // SKYLINE RECKONING",
            title = "Blood & Chrome",
            district = DistrictId.NEON_PLAZA,
            beaconX = 0f,
            beaconY = 28f,
            beaconZ = -72f,
            hudObjective = "Fly up to the Neon Plaza skybridge (Alt 28m)",
            summary = "High above the neon avenues, Aethelgard's orbital convoy carries the master override key—and an unexpected truth.",
            rewardCredits = 1900,
            defaultNextMissionId = "act3_spire",
            startNodeId = "n1",
            nodes = mapOf(
                "n1" to DialogueNode(
                    id = "n1",
                    speaker = "Dr. Aris Chen",
                    speakerRole = "Aethelgard Med-Tech",
                    faction = FactionId.AETHELGARD_CORP,
                    body = "Your hovercar banks hard beside the disabled corporate transport on the skybridge. Inside the shattered cockpit, a young med-tech clutches a cryo-case—not weapons, but pediatric neural stabilizers.\n\n\"Wait! Don't shoot!\" he cries out. \"The Elysium lattice isn't a weapon—it's keeping forty children from the Blackout alive, including Director Vance-Kerr's daughter!\"",
                    choices = emptyList(),
                    autoContinueNodeId = "n2"
                ),
                "n2" to DialogueNode(
                    id = "n2",
                    speaker = "Kaelen 'Viper' Vance",
                    speakerRole = "Chrome Vipers",
                    faction = FactionId.CHROME_VIPERS,
                    body = "\"He's lying to stall for NCPD backup, Vex!\" Kaelen barks over comms. \"Take the override key and dump the rest—we didn't come this far to play charity for Aethelgard!\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_spare_tech",
                            label = "Take only the key & let the med-tech deliver the stabilizers",
                            emotionalSubtext = "Show mercy even in war (+Corp & Ghost respect).",
                            flagGranted = "SPARED_MEDTECH",
                            corpRepDelta = 25,
                            ghostRepDelta = 15,
                            vipersRepDelta = -10,
                            nextNodeId = "n3_after"
                        ),
                        StoryChoice(
                            id = "c_ruthless_take",
                            label = "Seize the entire cryo-core for the Chrome Vipers",
                            emotionalSubtext = "Arm the streets; burn Aethelgard's leverage.",
                            flagGranted = "SEIZED_CRYO_CORE",
                            vipersRepDelta = 30,
                            corpRepDelta = -25,
                            wantedDelta = 2,
                            creditsDelta = 700,
                            nextNodeId = "n3_after"
                        )
                    )
                ),
                "n3_after" to DialogueNode(
                    id = "n3_after",
                    speaker = "Vex Mercer",
                    speakerRole = "Protagonist",
                    faction = null,
                    body = "The override key hums cold against your ribs. Across the rain-streaked skyline, the golden monolith of Aethelgard Spire pierces the violet clouds. Everything ends—or begins again—at the top.",
                    choices = listOf(
                        StoryChoice(
                            id = "c_to_spire",
                            label = "Fly to Aethelgard Spire",
                            emotionalSubtext = "Enter the Final Act",
                            flagGranted = "CONVOY_CLEARED",
                            nextNodeId = null
                        )
                    )
                )
            )
        ),

        "act3_spire" to StoryMission(
            id = "act3_spire",
            actLabel = "FINALE // BENEATH THE NEON GRAVES",
            title = "The Spire's Weight",
            district = DistrictId.AETHELGARD_SPIRE,
            beaconX = 72f,
            beaconY = 40f,
            beaconZ = -48f,
            hudObjective = "Ascend to Aethelgard Spire skybridge (Alt 40m)",
            summary = "Inside the Elysium Vault, you face Director Evelyn Vance-Kerr and make the final choice that decides Lyra's fate—and your own.",
            rewardCredits = 3500,
            defaultNextMissionId = null,
            startNodeId = "n1",
            nodes = mapOf(
                "n1" to DialogueNode(
                    id = "n1",
                    speaker = "Director Evelyn Vance-Kerr",
                    speakerRole = "Aethelgard Corp",
                    faction = FactionId.AETHELGARD_CORP,
                    body = "The Vault is silent, lit by a cathedral of suspended blue light. In the center floats Lyra's neural sphere—and beside it, forty smaller beacons, including Evelyn's own sleeping daughter.\n\n\"I never wanted to steal your sister, Vex,\" Evelyn whispers, lowering her sidearm. \"Her mind was the only signal strong enough to anchor the lattice. Pull her out violently, and the ward goes dark. Or... let Kaelen detonate the core, or let Nyx dissolve the boundary into the open orbital sky.\"",
                    choices = emptyList(),
                    autoContinueNodeId = "n2"
                ),
                "n2" to DialogueNode(
                    id = "n2",
                    speaker = "Lyra Mercer [NEURAL ECHO]",
                    speakerRole = "Elysium Vault Subject 09",
                    faction = null,
                    body = "Lyra's voice fills the chamber, clear as morning glass. \"Vex... I hear all of them dreaming in here. Whatever you choose, don't carry guilt into tomorrow. I love you, big sibling. Now wake the city up.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_ending_vipers",
                            label = "[VIPERS] Tear open the Vault & carry Lyra's synth-shell home",
                            emotionalSubtext = "Ending: Dawn Over Chrome Docks — Rebel fury & family reunited.",
                            flagGranted = "ENDING_DAWN_OVER_DOCKS",
                            vipersRepDelta = 35,
                            corpRepDelta = -40,
                            creditsDelta = 2000,
                            nextNodeId = "end_vipers"
                        ),
                        StoryChoice(
                            id = "c_ending_corp",
                            label = "[MERCY] Upload your own anchor engram so Lyra & the children live",
                            emotionalSubtext = "Ending: Glass Mercy — The quietest, noblest sacrifice.",
                            flagGranted = "ENDING_GLASS_MERCY",
                            corpRepDelta = 40,
                            ghostRepDelta = 15,
                            creditsDelta = 2000,
                            nextNodeId = "end_corp"
                        ),
                        StoryChoice(
                            id = "c_ending_ghost",
                            label = "[GHOST] Shatter the cages & merge the Vault into the Starlight Grid",
                            emotionalSubtext = "Ending: Signal in the Stars — Free every soul in Neon Graves.",
                            flagGranted = "ENDING_SIGNAL_IN_STARS",
                            ghostRepDelta = 45,
                            vipersRepDelta = 10,
                            creditsDelta = 2000,
                            nextNodeId = "end_ghost"
                        )
                    )
                ),
                "end_vipers" to DialogueNode(
                    id = "end_vipers",
                    speaker = "EPILOGUE // DAWN OVER CHROME DOCKS",
                    speakerRole = "Campaign Finale",
                    faction = FactionId.CHROME_VIPERS,
                    body = "Sirens wail across the skyline as Kaelen's hover-fleet covers your escape. In the passenger seat of your Interceptor, Lyra's newly booted synth-frame looks out at the rain-washed neon towers for the first time in three years.\n\n\"Look, Vex,\" she breathes, touching the frosted canopy as morning sun breaks over the Chrome Docks. \"The city isn't so dark anymore.\"",
                    choices = listOf(
                        StoryChoice(
                            id = "c_free_roam_vipers",
                            label = "Return to Open World (Free Roam & Contracts)",
                            emotionalSubtext = "Keep flying, upgrading, and patrolling Neon Graves.",
                            flagGranted = "CAMPAIGN_FINISHED",
                            nextNodeId = null
                        )
                    )
                ),
                "end_corp" to DialogueNode(
                    id = "end_corp",
                    speaker = "EPILOGUE // GLASS MERCY",
                    speakerRole = "Campaign Finale",
                    faction = FactionId.AETHELGARD_CORP,
                    body = "You take Lyra's place inside the golden lattice long enough for Evelyn to stabilize the pediatric ward and transfer Lyra safely into a real body. Months later, a girl with a silver locket stands on the Chrome Docks rooftop watching the hovercars drift past—never knowing why the neon billboards briefly flash 'SAFE FLIGHT, LITTLE STAR' whenever the rain begins.",
                    choices = listOf(
                        StoryChoice(
                            id = "c_free_roam_corp",
                            label = "Return to Open World (Free Roam & Contracts)",
                            emotionalSubtext = "Keep flying, upgrading, and patrolling Neon Graves.",
                            flagGranted = "CAMPAIGN_FINISHED",
                            nextNodeId = null
                        )
                    )
                ),
                "end_ghost" to DialogueNode(
                    id = "end_ghost",
                    speaker = "EPILOGUE // SIGNAL IN THE STARS",
                    speakerRole = "Campaign Finale",
                    faction = FactionId.GHOST_PROTOCOL,
                    body = "0xNYX unleashes the Ghost Protocol key. Every billboard across Neon Plaza, Chrome Docks, and the Undercity flickers into quiet starlight as forty trapped minds—and Lyra—soar free into the orbital mesh beyond corporate reach.\n\nWhenever you boost above the skyscrapers at midnight, your cockpit radio hums a soft three-note lullaby from the clouds.",
                    choices = listOf(
                        StoryChoice(
                            id = "c_free_roam_ghost",
                            label = "Return to Open World (Free Roam & Contracts)",
                            emotionalSubtext = "Keep flying, upgrading, and patrolling Neon Graves.",
                            flagGranted = "CAMPAIGN_FINISHED",
                            nextNodeId = null
                        )
                    )
                )
            )
        )
    )

    val orderedMissionIds = listOf(
        "act1_ashes",
        "act2_docks",
        "act2_undercity",
        "act3_convoy",
        "act3_spire"
    )
}
