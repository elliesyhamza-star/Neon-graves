package com.example.game

import kotlin.math.abs
import kotlin.random.Random

object CityWorldData {
    const val WORLD_HALF_EXTENT = 220f
    const val BLOCK_STRIDE = 48f

    fun generateCityBuildings(): List<BuildingSpec> {
        val rng = Random(2077)
        val buildings = mutableListOf<BuildingSpec>()
        var id = 0

        // Structured cyberpunk avenue grid: avenues at multiples of 48f, buildings inside blocks
        val centers = listOf(-168f, -120f, -72f, -24f, 24f, 72f, 120f, 168f)
        for (gx in centers) {
            for (gz in centers) {
                // Keep central spawn plaza open at (-24, -24) or (0,0) - roads are at 0, ±48, ±96...
                val district = districtAt(gx, gz)

                // Subdivide each 34x34 block into 1 big megatower or 2 medium towers
                val singleTower = rng.nextFloat() < 0.45f
                if (singleTower) {
                    val w = 20f + rng.nextFloat() * 8f
                    val d = 20f + rng.nextFloat() * 8f
                    val h = towerHeightFor(district, rng)
                    val (r, g, b) = accentFor(district, rng)
                    buildings.add(
                        BuildingSpec(
                            id = id++,
                            x = gx + (rng.nextFloat() - 0.5f) * 3f,
                            z = gz + (rng.nextFloat() - 0.5f) * 3f,
                            width = w,
                            depth = d,
                            height = h,
                            district = district,
                            textureVariant = variantFor(district, rng),
                            accentR = r,
                            accentG = g,
                            accentB = b,
                            hasSpire = h > 52f || rng.nextFloat() < 0.35f,
                            hasBillboard = rng.nextFloat() < 0.65f,
                            billboardHeight = (h * (0.45f + rng.nextFloat() * 0.3f)).coerceAtLeast(12f)
                        )
                    )
                } else {
                    val offsets = listOf(-7.5f to -7.0f, 7.5f to 7.0f)
                    for ((ox, oz) in offsets) {
                        val w = 11f + rng.nextFloat() * 4f
                        val d = 11f + rng.nextFloat() * 5f
                        val h = towerHeightFor(district, rng) * 0.85f
                        val (r, g, b) = accentFor(district, rng)
                        buildings.add(
                            BuildingSpec(
                                id = id++,
                                x = gx + ox,
                                z = gz + oz,
                                width = w,
                                depth = d,
                                height = h,
                                district = district,
                                textureVariant = variantFor(district, rng),
                                accentR = r,
                                accentG = g,
                                accentB = b,
                                hasSpire = h > 48f,
                                hasBillboard = rng.nextFloat() < 0.45f,
                                billboardHeight = (h * 0.58f).coerceAtLeast(10f)
                            )
                        )
                    }
                }
            }
        }
        return buildings
    }

    fun generateSkybridges(): List<SkybridgeSpec> {
        return listOf(
            SkybridgeSpec(-72f, 26f, -48f, 28f, 4.5f, rotatedZ = true, 0f, 0.94f, 1f),
            SkybridgeSpec(-48f, 32f, -72f, 28f, 4.5f, rotatedZ = false, 1f, 0.16f, 0.52f),
            SkybridgeSpec(72f, 40f, -48f, 28f, 5.0f, rotatedZ = true, 1f, 0.72f, 0f),
            SkybridgeSpec(48f, 36f, -72f, 28f, 5.0f, rotatedZ = false, 0f, 0.94f, 1f),
            SkybridgeSpec(72f, 22f, 48f, 28f, 4.0f, rotatedZ = true, 0f, 1f, 0.61f),
            SkybridgeSpec(-72f, 18f, 48f, 28f, 4.2f, rotatedZ = true, 1f, 0.16f, 0.52f),
            SkybridgeSpec(0f, 28f, -72f, 34f, 4.8f, rotatedZ = false, 0f, 0.94f, 1f),
            SkybridgeSpec(0f, 24f, 72f, 34f, 4.5f, rotatedZ = false, 1f, 0.16f, 0.52f)
        )
    }

    fun generateFlyingTraffic(): MutableList<FlyingCarEntity> {
        val rng = Random(9099)
        val cars = mutableListOf<FlyingCarEntity>()
        val roadLines = listOf(-144f, -96f, -48f, 0f, 48f, 96f, 144f)
        val altitudes = listOf(1.1f, 12f, 22f, 34f)
        var id = 0

        // 28 active flying traffic vehicles across multi-level skyways + street level
        for (i in 0 until 28) {
            val axisX = i % 2 == 0
            val roadCoord = roadLines[i % roadLines.size]
            val sign = if ((i / 2) % 2 == 0) 1f else -1f
            val laneOffset = sign * 3.5f
            val alt = altitudes[i % altitudes.size]
            val posAlong = -190f + rng.nextFloat() * 380f
            val x = if (axisX) posAlong else roadCoord + laneOffset
            val z = if (axisX) roadCoord + laneOffset else posAlong
            val yaw = when {
                axisX && sign > 0f -> 90f
                axisX && sign < 0f -> 270f
                !axisX && sign > 0f -> 0f
                else -> 180f
            }
            val neonChoice = i % 4
            val (nr, ng, nb) = when (neonChoice) {
                0 -> Triple(0f, 0.95f, 1f)
                1 -> Triple(1f, 0.16f, 0.52f)
                2 -> Triple(1f, 0.72f, 0f)
                else -> Triple(0f, 1f, 0.61f)
            }
            val bodyStyle = VehicleBodyStyle.entries[i % VehicleBodyStyle.entries.size]
            val bodyScaleR = when (bodyStyle) {
                VehicleBodyStyle.CYBER_TRUCK_SUV -> 0.18f
                VehicleBodyStyle.EXECUTIVE_SEDAN -> 0.15f
                else -> 0.09f
            }
            cars.add(
                FlyingCarEntity(
                    id = id++,
                    x = x,
                    y = alt,
                    z = z,
                    yaw = yaw,
                    speed = if (alt < 3f) 14f + rng.nextFloat() * 8f else 22f + rng.nextFloat() * 14f,
                    laneAxisX = axisX,
                    laneSign = sign,
                    altitude = alt,
                    bodyR = bodyScaleR + rng.nextFloat() * 0.10f,
                    bodyG = 0.09f + rng.nextFloat() * 0.12f,
                    bodyB = 0.15f + rng.nextFloat() * 0.14f,
                    neonR = nr,
                    neonG = ng,
                    neonB = nb,
                    isParked = false,
                    bodyStyle = bodyStyle
                )
            )
        }

        // 4 Parked Hijackable Hovercars near key districts & spawn (one of each model!)
        val parkedSpots = listOf(
            Triple(6f, 6f, 35f),
            Triple(-52f, -44f, 120f),
            Triple(52f, -52f, 210f),
            Triple(-54f, 52f, 45f)
        )
        parkedSpots.forEachIndexed { idx, (px, pz, pyaw) ->
            val style = VehicleBodyStyle.entries[idx % VehicleBodyStyle.entries.size]
            cars.add(
                FlyingCarEntity(
                    id = id++,
                    x = px,
                    y = 0.95f,
                    z = pz,
                    yaw = pyaw,
                    speed = 0f,
                    laneAxisX = true,
                    laneSign = 1f,
                    altitude = 0.95f,
                    bodyR = 0.14f + (idx * 0.02f),
                    bodyG = 0.16f,
                    bodyB = 0.24f,
                    neonR = if (idx % 2 == 0) 0f else 1f,
                    neonG = if (idx % 2 == 0) 0.94f else 0.16f,
                    neonB = if (idx % 2 == 0) 1f else 0.52f,
                    isParked = true,
                    bodyStyle = style
                )
            )
        }

        return cars
    }

    fun generateCollectibles(): MutableList<CollectibleEntity> {
        return mutableListOf(
            CollectibleEntity(0, 0f, 2.0f, -48f, 250, false),
            CollectibleEntity(1, -48f, 2.0f, 0f, 250, false),
            CollectibleEntity(2, 48f, 2.0f, 0f, 300, false),
            CollectibleEntity(3, 0f, 2.0f, 48f, 300, false),
            CollectibleEntity(4, -72f, 27.5f, -48f, 600, false), // On skybridge
            CollectibleEntity(5, 72f, 41.5f, -48f, 800, false), // High corporate skybridge
            CollectibleEntity(6, -96f, 2.0f, 96f, 400, false),
            CollectibleEntity(7, 96f, 2.0f, 96f, 400, false),
            CollectibleEntity(8, -144f, 2.0f, -96f, 500, false),
            CollectibleEntity(9, 144f, 2.0f, -144f, 750, false),
            CollectibleEntity(10, 72f, 23.5f, 48f, 600, false),
            CollectibleEntity(11, 0f, 29.5f, -72f, 650, false)
        )
    }

    fun districtAt(x: Float, z: Float): DistrictId {
        return when {
            x <= 0f && z <= 0f -> DistrictId.NEON_PLAZA
            x <= 0f && z > 0f -> DistrictId.CHROME_DOCKS
            x > 0f && z <= 0f -> DistrictId.AETHELGARD_SPIRE
            else -> DistrictId.UNDERCITY
        }
    }

    private fun towerHeightFor(district: DistrictId, rng: Random): Float {
        return when (district) {
            DistrictId.AETHELGARD_SPIRE -> 44f + rng.nextFloat() * 48f
            DistrictId.NEON_PLAZA -> 30f + rng.nextFloat() * 40f
            DistrictId.CHROME_DOCKS -> 16f + rng.nextFloat() * 24f
            DistrictId.UNDERCITY -> 24f + rng.nextFloat() * 34f
        }
    }

    private fun variantFor(district: DistrictId, rng: Random): Int {
        return when (district) {
            DistrictId.NEON_PLAZA -> if (rng.nextFloat() < 0.5f) 0 else 1
            DistrictId.CHROME_DOCKS -> if (rng.nextFloat() < 0.65f) 3 else 1
            DistrictId.AETHELGARD_SPIRE -> 2
            DistrictId.UNDERCITY -> if (rng.nextFloat() < 0.6f) 0 else 3
        }
    }

    private fun accentFor(district: DistrictId, rng: Random): Triple<Float, Float, Float> {
        return when (district) {
            DistrictId.NEON_PLAZA -> if (rng.nextBoolean()) Triple(0f, 0.94f, 1f) else Triple(1f, 0.16f, 0.52f)
            DistrictId.CHROME_DOCKS -> if (rng.nextBoolean()) Triple(1f, 0.16f, 0.52f) else Triple(1f, 0.45f, 0.1f)
            DistrictId.AETHELGARD_SPIRE -> if (rng.nextBoolean()) Triple(1f, 0.72f, 0f) else Triple(0.35f, 0.85f, 1f)
            DistrictId.UNDERCITY -> if (rng.nextBoolean()) Triple(0f, 1f, 0.61f) else Triple(0f, 0.85f, 1f)
        }
    }

    fun generateStreetKiosks(): List<StreetKioskSpec> {
        val spots = listOf(
            StreetKioskSpec(0, -10.2f, -10.2f, 45f, 4.4f, 3.0f, 3.3f, 0f, 0.94f, 1f, "CYBER-RAMEN"),
            StreetKioskSpec(1, -38.0f, -10.2f, 180f, 4.6f, 3.0f, 3.4f, 1f, 0.16f, 0.52f, "SYNTH-CAFE"),
            StreetKioskSpec(2, -58.2f, 38.0f, 90f, 4.4f, 3.0f, 3.3f, 1f, 0.16f, 0.52f, "VIPER MODS"),
            StreetKioskSpec(3, 38.0f, -38.0f, 270f, 4.8f, 3.2f, 3.6f, 1f, 0.72f, 0f, "AETHEL-MED"),
            StreetKioskSpec(4, 58.2f, 38.0f, 90f, 4.4f, 3.0f, 3.3f, 0f, 1f, 0.61f, "DATA-DECK"),
            StreetKioskSpec(5, 10.2f, 38.0f, 0f, 4.2f, 2.8f, 3.2f, 0f, 1f, 0.61f, "NOODLE-99"),
            StreetKioskSpec(6, -10.2f, 58.2f, 180f, 4.4f, 3.0f, 3.3f, 1f, 0.45f, 0.1f, "CHROME-BAR"),
            StreetKioskSpec(7, 38.0f, -10.2f, 180f, 4.5f, 3.0f, 3.4f, 0f, 0.94f, 1f, "NEON-VEND")
        )
        return spots
    }

    fun generateStreetNpcs(kiosks: List<StreetKioskSpec>): MutableList<NpcEntity> {
        val rng = Random(7474)
        val npcs = mutableListOf<NpcEntity>()
        var id = 0

        val citizenNames = listOf(
            "Mira", "Jett", "Riku", "Sera", "Taro", "Kira", "Dax", "Nova",
            "Zane", "Hana", "Cole", "Vega", "Mina", "Rex", "Sora", "axel"
        )
        val citizenBarks = listOf(
            "Watch the skyways—NCPD sweeps are ruthless tonight.",
            "Rain smells like burnt ozone again. Classic Sector 09.",
            "Heard Aethelgard locked down the upper Spire.",
            "Stay off the main lanes when the corporate spinners dive!",
            "Need chrome? Check the alley kiosks near the Plaza."
        )

        // 1. Stationary Vendors at illuminated street kiosks
        kiosks.forEachIndexed { idx, kiosk ->
            val rad = Math.toRadians(kiosk.yaw.toDouble())
            val frontX = kiosk.x + kotlin.math.sin(rad).toFloat() * 2.1f
            val frontZ = kiosk.z + kotlin.math.cos(rad).toFloat() * 2.1f
            npcs.add(
                NpcEntity(
                    id = id++,
                    name = "Vendor ${citizenNames[idx % citizenNames.size]}",
                    archetype = NpcArchetype.STREET_VENDOR,
                    x = frontX,
                    y = 0f,
                    z = frontZ,
                    yaw = kiosk.yaw,
                    walkCycle = 0f,
                    speed = 0f,
                    baseSpeed = 0f,
                    patrolAxisX = true,
                    patrolDir = 1f,
                    jacketR = kiosk.accentR * 0.65f + 0.15f,
                    jacketG = kiosk.accentG * 0.65f + 0.15f,
                    jacketB = kiosk.accentB * 0.65f + 0.15f,
                    visorR = kiosk.accentR,
                    visorG = kiosk.accentG,
                    visorB = kiosk.accentB,
                    isStationary = true,
                    barkLine = "Fresh synth-ramen and clean neural patches right here, Mercer!",
                    friendlyReply = "Hey Vex! Regulars eat half-off—take a credit chip for the road.",
                    antagonizeReply = "Hey, keep your chrome out of my stall or I'm pinging NCPD!"
                )
            )
        }

        // 2. Sidewalk Pedestrians, Faction Operatives & Netrunners along avenue sidewalks
        val roadLines = listOf(-96f, -48f, 0f, 48f, 96f)
        for (i in 0 until 36) {
            val axisX = i % 2 == 0
            val roadCoord = roadLines[i % roadLines.size]
            val sideSign = if ((i / 2) % 2 == 0) 1f else -1f
            // Sidewalk centerline sits safely outside the 7.2m roadway lane and outside building footprints
            val sidewalkOffset = sideSign * (8.4f + (i % 3) * 0.45f)
            val along = -132f + ((i * 29) % 264)
            val x = if (axisX) along.toFloat() else roadCoord + sidewalkOffset
            val z = if (axisX) roadCoord + sidewalkOffset else along.toFloat()
            val dir = if (i % 3 == 0) -1f else 1f
            val district = districtAt(x, z)

            val archetype = when {
                i % 6 == 0 && district == DistrictId.CHROME_DOCKS -> NpcArchetype.SYNDICATE_RUNNER
                i % 6 == 0 && district == DistrictId.AETHELGARD_SPIRE -> NpcArchetype.CORP_SECURITY
                i % 5 == 0 && district == DistrictId.UNDERCITY -> NpcArchetype.NETRUNNER
                i % 7 == 0 -> NpcArchetype.SYNDICATE_RUNNER
                else -> NpcArchetype.CITIZEN
            }

            val (jacketRgb, visorRgb) = when (archetype) {
                NpcArchetype.SYNDICATE_RUNNER -> Triple(0.55f, 0.12f, 0.34f) to Triple(1f, 0.16f, 0.52f)
                NpcArchetype.CORP_SECURITY -> Triple(0.24f, 0.27f, 0.34f) to Triple(1f, 0.72f, 0f)
                NpcArchetype.NETRUNNER -> Triple(0.12f, 0.34f, 0.28f) to Triple(0f, 1f, 0.61f)
                NpcArchetype.STREET_VENDOR -> Triple(0.25f, 0.42f, 0.52f) to Triple(0f, 0.94f, 1f)
                NpcArchetype.CITIZEN -> when (i % 4) {
                    0 -> Triple(0.18f, 0.36f, 0.54f) to Triple(0f, 0.94f, 1f)
                    1 -> Triple(0.46f, 0.18f, 0.38f) to Triple(1f, 0.16f, 0.52f)
                    2 -> Triple(0.44f, 0.34f, 0.16f) to Triple(1f, 0.72f, 0f)
                    else -> Triple(0.26f, 0.30f, 0.42f) to Triple(0.6f, 0.92f, 1f)
                }
            }
            val (jr, jg, jb) = jacketRgb
            val (vr, vg, vb) = visorRgb

            val bark = when (archetype) {
                NpcArchetype.SYNDICATE_RUNNER -> "Chrome Vipers own these docks, Mercer. Keep the engines hot."
                NpcArchetype.CORP_SECURITY -> "Move along, citizen. This corporate sector is under surveillance."
                NpcArchetype.NETRUNNER -> "Encrypted ghosts everywhere tonight. Keep your scrambler charged."
                NpcArchetype.STREET_VENDOR -> "Best noodles in Sector 09!"
                NpcArchetype.CITIZEN -> citizenBarks[i % citizenBarks.size]
            }
            val friendlyReply = when (archetype) {
                NpcArchetype.SYNDICATE_RUNNER -> "Respect, Vex. Vipers have your back if Aethelgard drones drop."
                NpcArchetype.CORP_SECURITY -> "Identification verified. Safe flight through the Spire lanes."
                NpcArchetype.NETRUNNER -> "Smooth signal, Mercer. Dropping a clean bypass key into your deck."
                NpcArchetype.STREET_VENDOR -> "Good seeing you out here alive, Vex!"
                NpcArchetype.CITIZEN -> "${citizenBarks[i % citizenBarks.size]} Stay safe out there!"
            }
            val antagonizeReply = when (archetype) {
                NpcArchetype.SYNDICATE_RUNNER -> "You got a death wish talking to a Viper like that, pal?"
                NpcArchetype.CORP_SECURITY -> "Hostile demeanor logged. Step back immediately or face detainment!"
                NpcArchetype.NETRUNNER -> "Keep running your mouth and I'll fry your optics from here."
                NpcArchetype.STREET_VENDOR -> "Get lost before I sound the block alarm!"
                NpcArchetype.CITIZEN -> "Whoa, back off! Don't make me flag NCPD!"
            }

            val yaw = when {
                axisX && dir > 0f -> 90f
                axisX && dir < 0f -> 270f
                !axisX && dir > 0f -> 0f
                else -> 180f
            }
            val spd = 2.1f + rng.nextFloat() * 1.1f

            npcs.add(
                NpcEntity(
                    id = id++,
                    name = citizenNames[i % citizenNames.size].replaceFirstChar { it.uppercase() },
                    archetype = archetype,
                    x = x,
                    y = 0f,
                    z = z,
                    yaw = yaw,
                    walkCycle = rng.nextFloat() * 6.28f,
                    speed = spd,
                    baseSpeed = spd,
                    patrolAxisX = axisX,
                    patrolDir = dir,
                    jacketR = jr,
                    jacketG = jg,
                    jacketB = jb,
                    visorR = vr,
                    visorG = vg,
                    visorB = vb,
                    barkLine = bark,
                    friendlyReply = friendlyReply,
                    antagonizeReply = antagonizeReply
                )
            )
        }

        return npcs
    }

    fun isOnRoad(x: Float, z: Float): Boolean {
        val modX = abs(x % BLOCK_STRIDE)
        val modZ = abs(z % BLOCK_STRIDE)
        return modX < 7.5f || modX > (BLOCK_STRIDE - 7.5f) || modZ < 7.5f || modZ > (BLOCK_STRIDE - 7.5f)
    }
}
