package com.example.story

import com.example.data.CampaignSaveEntity
import com.example.game.FactionId

enum class ChapterStatus {
    COMPLETED,
    ACTIVE,
    LOCKED
}

enum class FactionStandingTier(val label: String, val colorHex: Long) {
    HOSTILE("HOSTILE", 0xFFFF3B5C),
    SUSPICIOUS("SUSPICIOUS", 0xFFFF8844),
    NEUTRAL("NEUTRAL", 0xFF98A6C7),
    TRUSTED("TRUSTED", 0xFF00F0FF),
    ALLIED("ALLIED", 0xFF00FF9C),
    EXALTED("EXALTED", 0xFFFFB800)
}

data class FactionStandingDetail(
    val faction: FactionId,
    val rep: Int,
    val tier: FactionStandingTier,
    val perkUnlocked: Boolean,
    val normalizedProgress: Float
)

data class DecisionBranchRecord(
    val choice: StoryChoice,
    val wasChosen: Boolean
)

data class DecisionPointRecord(
    val missionId: String,
    val missionTitle: String,
    val nodeId: String,
    val speaker: String,
    val branches: List<DecisionBranchRecord>,
    val resolvedChoice: StoryChoice?
)

data class MissionLogEntry(
    val mission: StoryMission,
    val status: ChapterStatus,
    val decisionPoints: List<DecisionPointRecord>
)

data class CampaignSummaryStats(
    val completedCount: Int,
    val totalChapters: Int,
    val recordedChoicesCount: Int,
    val totalDecisionPoints: Int
)

object MissionLogAnalyzer {

    fun standingTierFor(rep: Int): FactionStandingTier {
        return when {
            rep <= -20 -> FactionStandingTier.HOSTILE
            rep < 0 -> FactionStandingTier.SUSPICIOUS
            rep < 15 -> FactionStandingTier.NEUTRAL
            rep < 40 -> FactionStandingTier.TRUSTED
            rep < 70 -> FactionStandingTier.ALLIED
            else -> FactionStandingTier.EXALTED
        }
    }

    fun analyzeFactions(save: CampaignSaveEntity): List<FactionStandingDetail> {
        return FactionId.entries.map { faction ->
            val rep = when (faction) {
                FactionId.CHROME_VIPERS -> save.vipersRep
                FactionId.AETHELGARD_CORP -> save.corpRep
                FactionId.GHOST_PROTOCOL -> save.ghostRep
            }
            FactionStandingDetail(
                faction = faction,
                rep = rep,
                tier = standingTierFor(rep),
                perkUnlocked = rep >= 25,
                normalizedProgress = ((rep + 100) / 200f).coerceIn(0f, 1f)
            )
        }
    }

    fun buildMissionLogEntries(save: CampaignSaveEntity): List<MissionLogEntry> {
        val completedSet = parseCsv(save.completedMissionsCsv)
        val flagsSet = parseCsv(save.choiceFlagsCsv)

        return StoryCampaign.orderedMissionIds.mapNotNull { id ->
            val mission = StoryCampaign.missions[id] ?: return@mapNotNull null
            val status = when {
                completedSet.contains(id) -> ChapterStatus.COMPLETED
                save.currentMissionId == id -> ChapterStatus.ACTIVE
                else -> ChapterStatus.LOCKED
            }
            val decisions = extractDecisionPoints(mission, flagsSet)
            MissionLogEntry(
                mission = mission,
                status = status,
                decisionPoints = decisions
            )
        }
    }

    fun computeStats(entries: List<MissionLogEntry>): CampaignSummaryStats {
        val completed = entries.count { it.status == ChapterStatus.COMPLETED }
        val allPoints = entries.flatMap { it.decisionPoints }
        val resolved = allPoints.count { it.resolvedChoice != null }
        return CampaignSummaryStats(
            completedCount = completed,
            totalChapters = entries.size,
            recordedChoicesCount = resolved,
            totalDecisionPoints = allPoints.size
        )
    }

    private fun extractDecisionPoints(
        mission: StoryMission,
        flagsSet: Set<String>
    ): List<DecisionPointRecord> {
        // Only treat nodes with 2+ choices as true branching story forks
        return mission.nodes.values
            .filter { it.choices.size >= 2 }
            .map { node ->
                val branches = node.choices.map { choice ->
                    DecisionBranchRecord(
                        choice = choice,
                        wasChosen = choice.flagGranted.isNotBlank() && flagsSet.contains(choice.flagGranted)
                    )
                }
                DecisionPointRecord(
                    missionId = mission.id,
                    missionTitle = mission.title,
                    nodeId = node.id,
                    speaker = node.speaker,
                    branches = branches,
                    resolvedChoice = branches.firstOrNull { it.wasChosen }?.choice
                )
            }
    }

    private fun parseCsv(csv: String): Set<String> {
        return csv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }
}
