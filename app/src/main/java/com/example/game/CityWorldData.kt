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
                    bodyR = 0.08f + rng.nextFloat() * 0.12f,
                    bodyG = 0.09f + rng.nextFloat() * 0.12f,
                    bodyB = 0.15f + rng.nextFloat() * 0.14f,
                    neonR = nr,
                    neonG = ng,
                    neonB = nb,
                    isParked = false
                )
            )
        }

        // 4 Parked Hijackable Hovercars near key districts & spawn
        val parkedSpots = listOf(
            Triple(6f, 6f, 35f),
            Triple(-52f, -44f, 120f),
            Triple(52f, -52f, 210f),
            Triple(-54f, 52f, 45f)
        )
        parkedSpots.forEachIndexed { idx, (px, pz, pyaw) ->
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
                    bodyR = 0.14f,
                    bodyG = 0.16f,
                    bodyB = 0.24f,
                    neonR = if (idx % 2 == 0) 0f else 1f,
                    neonG = if (idx % 2 == 0) 0.94f else 0.16f,
                    neonB = if (idx % 2 == 0) 1f else 0.52f,
                    isParked = true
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

    fun isOnRoad(x: Float, z: Float): Boolean {
        val modX = abs(x % BLOCK_STRIDE)
        val modZ = abs(z % BLOCK_STRIDE)
        return modX < 7.5f || modX > (BLOCK_STRIDE - 7.5f) || modZ < 7.5f || modZ > (BLOCK_STRIDE - 7.5f)
    }
}
