package com.example.game

import androidx.compose.runtime.Immutable

enum class DistrictId(
    val displayName: String,
    val subtitle: String,
    val accentHex: Long,
    val centerX: Float,
    val centerZ: Float
) {
    NEON_PLAZA("Neon Plaza", "Entertainment Core", 0xFF00F0FF, -65f, -65f),
    CHROME_DOCKS("Chrome Docks", "Syndicate Freight Sector", 0xFFFF2A85, -75f, 75f),
    AETHELGARD_SPIRE("Aethelgard Spire", "Corporate Citadel", 0xFFFFB800, 75f, -75f),
    UNDERCITY("The Undercity", "Netrunner Vaults", 0xFF00FF9C, 75f, 75f)
}

enum class FactionId(
    val displayName: String,
    val leaderName: String,
    val tagline: String,
    val perkSummary: String,
    val accentHex: Long
) {
    CHROME_VIPERS(
        displayName = "Chrome Vipers",
        leaderName = "Kaelen 'Viper' Vance",
        tagline = "Own the streets. Burn the spires.",
        perkSummary = "+25% Overdrive Speed & Heavy Blasters",
        accentHex = 0xFFFF2A85
    ),
    AETHELGARD_CORP(
        displayName = "Aethelgard Corp",
        leaderName = "Director Evelyn Vance-Kerr",
        tagline = "Order through orbital supremacy.",
        perkSummary = "Enforcer Clearance & Armored Hulls",
        accentHex = 0xFFFFB800
    ),
    GHOST_PROTOCOL(
        displayName = "Ghost Protocol",
        leaderName = "0xNYX",
        tagline = "Erase the ledger. Free the grid.",
        perkSummary = "Instant Wanted Scrub & EMP Recharge",
        accentHex = 0xFF00FF9C
    )
}

enum class VehicleType(
    val displayName: String,
    val description: String,
    val topSpeed: Float,
    val climbSpeed: Float,
    val armorBonus: Int,
    val unlockCost: Int,
    val primaryColorRgb: FloatArray,
    val neonColorRgb: FloatArray
) {
    VIPER_INTERCEPTOR(
        displayName = "Viper-X Interceptor",
        description = "Agile street-modded hover-coupe with twin cyan plasma pods.",
        topSpeed = 48f,
        climbSpeed = 20f,
        armorBonus = 0,
        unlockCost = 0,
        primaryColorRgb = floatArrayOf(0.12f, 0.14f, 0.22f),
        neonColorRgb = floatArrayOf(0.0f, 0.94f, 1.0f)
    ),
    OMNI_VALKYRIE(
        displayName = "Aethelgard Valkyrie",
        description = "Armored corporate executive spinner with gold-trim thrusters.",
        topSpeed = 54f,
        climbSpeed = 24f,
        armorBonus = 40,
        unlockCost = 2500,
        primaryColorRgb = floatArrayOf(0.20f, 0.19f, 0.16f),
        neonColorRgb = floatArrayOf(1.0f, 0.72f, 0.0f)
    ),
    GHOST_WRAITH(
        displayName = "Ghost Wraith MK-IV",
        description = "Stealth netrunner interceptor built for extreme vertical dives.",
        topSpeed = 62f,
        climbSpeed = 30f,
        armorBonus = 25,
        unlockCost = 4200,
        primaryColorRgb = floatArrayOf(0.08f, 0.16f, 0.16f),
        neonColorRgb = floatArrayOf(0.0f, 1.0f, 0.61f)
    ),
    CRIMSON_COBRA(
        displayName = "Syndicate Cobra GT",
        description = "Hot-magenta street-racer tuned for low-altitude canyon drift.",
        topSpeed = 68f,
        climbSpeed = 26f,
        armorBonus = 15,
        unlockCost = 5800,
        primaryColorRgb = floatArrayOf(0.18f, 0.08f, 0.18f),
        neonColorRgb = floatArrayOf(1.0f, 0.16f, 0.52f)
    )
}

enum class CyberwareId(
    val displayName: String,
    val description: String,
    val cost: Int
) {
    THRUSTER_OVERDRIVE("Keres Thruster Link", "+25% Hovercar Turbo & faster recharge", 1500),
    SUBDERMAL_ARMOR("Titan Subdermal Mesh", "+50 Max Health & 25% damage resistance", 1800),
    SIGNAL_SCRAMBLER("Black-Ice Scrambler", "Wanted level decays 2x faster + EMP blast", 2200)
}

data class BuildingSpec(
    val id: Int,
    val x: Float,
    val z: Float,
    val width: Float,
    val depth: Float,
    val height: Float,
    val district: DistrictId,
    val textureVariant: Int,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float,
    val hasSpire: Boolean,
    val hasBillboard: Boolean,
    val billboardHeight: Float
)

data class SkybridgeSpec(
    val x: Float,
    val y: Float,
    val z: Float,
    val length: Float,
    val width: Float,
    val rotatedZ: Boolean,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float
)

data class FlyingCarEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var speed: Float,
    val laneAxisX: Boolean,
    val laneSign: Float,
    val altitude: Float,
    val bodyR: Float,
    val bodyG: Float,
    val bodyB: Float,
    val neonR: Float,
    val neonG: Float,
    val neonB: Float,
    val isParked: Boolean = false
)

data class DroneEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var hp: Float,
    var maxHp: Float,
    var fireCooldown: Float,
    var alive: Boolean = true
)

data class CollectibleEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val credits: Int,
    var collected: Boolean = false
)

data class ProjectileEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val fromPlayer: Boolean,
    val r: Float,
    val g: Float,
    val b: Float
)

data class MissionBeacon(
    val missionId: String,
    val title: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

@Immutable
data class HudSnapshot(
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val speedKmh: Int = 0,
    val altitudeMeters: Int = 0,
    val health: Int = 100,
    val maxHealth: Int = 100,
    val boostEnergy: Float = 1f,
    val inVehicle: Boolean = false,
    val canEnterNearbyCar: Boolean = false,
    val currentDistrict: DistrictId = DistrictId.NEON_PLAZA,
    val wantedStars: Int = 0,
    val activeDronesCount: Int = 0,
    val distanceToObjective: Int = -1,
    val objectiveBearingDeg: Float = 0f,
    val nearObjectiveBeacon: Boolean = false,
    val recentPickupBanner: String? = null
)
