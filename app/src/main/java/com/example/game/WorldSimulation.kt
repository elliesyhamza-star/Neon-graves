package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class PlayerInputState {
    @Volatile var moveX: Float = 0f
    @Volatile var moveY: Float = 0f
    @Volatile var climbInput: Float = 0f
    @Volatile var boosting: Boolean = false
    @Volatile var cameraYawDelta: Float = 0f
    @Volatile var cameraPitchDelta: Float = 0f

    @Volatile var jumpRequested: Boolean = false
    @Volatile var fireRequested: Boolean = false
    @Volatile var interactVehicleRequested: Boolean = false
    @Volatile var empRequested: Boolean = false
    @Volatile var summonCarRequested: Boolean = false
    @Volatile var talkNpcRequested: Boolean = false
    @Volatile var greetNpcRequested: Boolean = false
    @Volatile var antagonizeNpcRequested: Boolean = false
}

class WorldSimulation(
    val onCreditsEarned: (Int) -> Unit,
    val onMissionBeaconTriggered: (String) -> Unit,
    val onPlayerDefeated: () -> Unit,
    val onLaserFired: () -> Unit = {},
    val onCrashImpact: (Float) -> Unit = {},
    val onBoostIgnited: () -> Unit = {},
    val onEmpTriggered: () -> Unit = {},
    val onPickupCollected: () -> Unit = {},
    val onJumpTriggered: () -> Unit = {},
    val onRadioBark: (speaker: String, line: String) -> Unit = { _, _ -> }
) {
    val buildings: List<BuildingSpec> = CityWorldData.generateCityBuildings()
    val skybridges: List<SkybridgeSpec> = CityWorldData.generateSkybridges()
    val streetKiosks: List<StreetKioskSpec> = CityWorldData.generateStreetKiosks()
    val npcs: MutableList<NpcEntity> = CityWorldData.generateStreetNpcs(streetKiosks)
    val trafficCars: MutableList<FlyingCarEntity> = CityWorldData.generateFlyingTraffic()
    val collectibles: MutableList<CollectibleEntity> = CityWorldData.generateCollectibles()
    val drones: MutableList<DroneEntity> = mutableListOf()
    val projectiles: MutableList<ProjectileEntity> = mutableListOf()
    val sparks: MutableList<SparkEntity> = mutableListOf()

    val input = PlayerInputState()

    // Player on-foot state
    var playerX = 0f
    var playerY = 0f
    var playerZ = 0f
    var playerVy = 0f
    var playerYaw = 0f
    var walkCycle = 0f
    var isMoving = false

    // Vehicle state
    var inVehicle = false
    var activeVehicleType = VehicleType.VIPER_INTERCEPTOR
    var carX = 6f
    var carY = 0.95f
    var carZ = 6f
    var carYaw = 0f
    var carPitch = 0f
    var carRoll = 0f
    var carSpeed = 0f
    var carKnockVx = 0f
    var carKnockVz = 0f
    var boostEnergy = 1f
    private var wasBoosting = false

    // Camera orbit + crash shake
    var camYaw = 0f
    var camPitch = 16f
    var camPosX = 0f
    var camPosY = 4f
    var camPosZ = -8f
    var currentFov = 64f
    var crashShake = 0f

    // Combat & progression modifiers
    var health = 100
    var maxHealth = 100
    var armor = 60
    var maxArmor = 100
    var ammoClip = 18
    var ammoReserve = 72
    var hasArmorMod = false
    var hasThrusterMod = false
    var hasScramblerMod = false

    var wantedStars = 0
    private var wantedDecayTimer = 0f
    private var fireCooldown = 0f
    private var empCooldown = 0f
    private var crashCooldown = 0f
    private var droneSpawnTimer = 0f
    private var nextDroneId = 1000
    private var nextCarId = 2000

    @Volatile var activeBeacon: MissionBeacon? = null
    @Volatile var isPaused: Boolean = false
    @Volatile var currentFps: Int = 30
    private var beaconCooldown = 0f
    private var bannerTimer = 0f
    private var bannerText: String? = null
    private var lastDistrict: DistrictId = DistrictId.NEON_PLAZA
    private var radioBarkCooldown = 4f
    private var ambientChatterTimer = 9f

    private var simTime = 0f
    private var hudEmitTimer = 0f

    fun configureLoadout(
        vehicleType: VehicleType,
        armorMod: Boolean,
        thrusterMod: Boolean,
        scramblerMod: Boolean
    ) {
        activeVehicleType = vehicleType
        hasArmorMod = armorMod
        hasThrusterMod = thrusterMod
        hasScramblerMod = scramblerMod
        maxHealth = 100 + vehicleType.armorBonus + (if (armorMod) 50 else 0)
        health = health.coerceAtMost(maxHealth)
        maxArmor = 80 + vehicleType.armorBonus + (if (armorMod) 40 else 0)
        armor = armor.coerceAtMost(maxArmor)
    }

    fun resetToSafePlaza() {
        inVehicle = false
        playerX = 0f
        playerY = 0f
        playerZ = 0f
        playerVy = 0f
        carX = 6f
        carY = 0.95f
        carZ = 6f
        carSpeed = 0f
        carKnockVx = 0f
        carKnockVz = 0f
        health = maxHealth
        armor = maxArmor
        ammoClip = 18
        ammoReserve = 72
        wantedStars = 0
        drones.clear()
        projectiles.clear()
        sparks.clear()
    }

    fun warpNear(x: Float, z: Float) {
        if (inVehicle) {
            carX = x
            carZ = z
            carY = 22f
            carSpeed = 0f
            carKnockVx = 0f
            carKnockVz = 0f
            playerX = x
            playerY = 22f
            playerZ = z
        } else {
            playerX = x
            playerZ = z
            playerY = 0f
        }
    }

    fun update(dtRaw: Float): HudSnapshot? {
        if (isPaused) return null
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt

        camYaw = (camYaw + input.cameraYawDelta) % 360f
        camPitch = (camPitch + input.cameraPitchDelta).coerceIn(-12f, 58f)
        input.cameraYawDelta = 0f
        input.cameraPitchDelta = 0f

        if (fireCooldown > 0f) fireCooldown -= dt
        if (empCooldown > 0f) empCooldown -= dt
        if (crashCooldown > 0f) crashCooldown -= dt
        if (beaconCooldown > 0f) beaconCooldown -= dt
        if (radioBarkCooldown > 0f) radioBarkCooldown -= dt
        if (crashShake > 0f) crashShake = (crashShake - dt * 2.8f).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        if (input.summonCarRequested) {
            input.summonCarRequested = false
            if (!inVehicle) {
                val rad = Math.toRadians(playerYaw.toDouble())
                var sx = (playerX + sin(rad).toFloat() * 4.5f).coerceIn(-210f, 210f)
                var sz = (playerZ + cos(rad).toFloat() * 4.5f).coerceIn(-210f, 210f)
                val safe = resolveSolidObstacles(sx, playerY + 0.5f, sz, radius = 1.8f)
                carX = safe.x
                carZ = safe.z
                carY = (playerY + 1.0f).coerceAtLeast(0.95f)
                carYaw = playerYaw
                carSpeed = 0f
                showBanner("SUMMONED ${activeVehicleType.displayName.uppercase()}")
            }
        }

        if (input.interactVehicleRequested) {
            input.interactVehicleRequested = false
            if (inVehicle) {
                inVehicle = false
                val sideRad = Math.toRadians((carYaw + 90f).toDouble())
                val ex = carX + sin(sideRad).toFloat() * 2.3f
                val ez = carZ + cos(sideRad).toFloat() * 2.3f
                val safe = resolveSolidObstacles(ex, (carY - 0.5f).coerceAtLeast(0f), ez, radius = 0.75f)
                playerX = safe.x
                playerZ = safe.z
                playerY = (carY - 0.8f).coerceAtLeast(0f)
                playerVy = 0f
                playerYaw = carYaw
                carSpeed = 0f
                carRoll = 0f
                carPitch = 0f
            } else {
                val distPersonal = dist2D(playerX, playerZ, carX, carZ)
                if (distPersonal < 6.5f && abs(playerY - carY) < 4.5f) {
                    inVehicle = true
                    camYaw = carYaw
                } else {
                    val nearest = findNearestTrafficCar(6.5f)
                    if (nearest != null) {
                        carX = nearest.x
                        carY = nearest.y.coerceAtLeast(0.95f)
                        carZ = nearest.z
                        carYaw = nearest.yaw
                        carSpeed = nearest.speed * 0.5f
                        trafficCars.remove(nearest)
                        inVehicle = true
                        camYaw = carYaw
                        raiseWanted(1)
                        showBanner("HOVERCAR HIJACKED!")
                        if (radioBarkCooldown <= 0f) {
                            radioBarkCooldown = 14f
                            onRadioBark("Kaelen", "Clean snatch, Vex! Thrusters are live, punch it!")
                        }
                    }
                }
            }
        }

        if (inVehicle) {
            updateFlyingCar(dt)
        } else {
            updateOnFoot(dt)
        }

        updateTraffic(dt)
        updateNpcs(dt)
        updateCollectibles()
        updateCombatAndDrones(dt)
        updateSparks(dt)
        updateMissionBeacon()
        updateDistrictRadioBark()
        updateCamera(dt)

        hudEmitTimer += dt
        if (hudEmitTimer >= 0.032f) {
            hudEmitTimer = 0f
            return buildHudSnapshot()
        }
        return null
    }

    private fun updateOnFoot(dt: Float) {
        val ix = input.moveX
        val iy = input.moveY
        val mag = sqrt(ix * ix + iy * iy)
        isMoving = mag > 0.08f

        if (isMoving) {
            val camRad = Math.toRadians(camYaw.toDouble())
            val fwdX = sin(camRad).toFloat()
            val fwdZ = cos(camRad).toFloat()
            val rightX = -cos(camRad).toFloat()
            val rightZ = sin(camRad).toFloat()

            val dirX = fwdX * iy + rightX * ix
            val dirZ = fwdZ * iy + rightZ * ix
            val len = sqrt(dirX * dirX + dirZ * dirZ).coerceAtLeast(0.001f)
            val nx = dirX / len
            val nz = dirZ / len

            val speed = 10.5f * mag.coerceAtMost(1f)
            playerX += nx * speed * dt
            playerZ += nz * speed * dt
            playerYaw = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()
            walkCycle += dt * 11f * mag
        } else {
            walkCycle = 0f
        }

        if (input.jumpRequested) {
            input.jumpRequested = false
            if (playerVy == 0f || playerY <= groundHeightAt(playerX, playerZ, playerY) + 0.1f) {
                playerVy = 11.8f
                onJumpTriggered()
            }
        }

        playerVy -= 26f * dt
        playerY += playerVy * dt
        val floorY = groundHeightAt(playerX, playerZ, playerY)
        if (playerY <= floorY) {
            playerY = floorY
            playerVy = 0f
        }

        val col = resolveSolidObstacles(playerX, playerY, playerZ, radius = 0.72f)
        playerX = col.x.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)
        playerZ = col.z.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)

        if (input.fireRequested) {
            input.fireRequested = false
            if (fireCooldown <= 0f) {
                fireCooldown = 0.22f
                ammoClip = if (ammoClip > 1) ammoClip - 1 else 18
                onLaserFired()
                alertNearbyNpcs(playerX, playerZ, 22f)
                val rad = Math.toRadians(playerYaw.toDouble())
                val vx = sin(rad).toFloat() * 72f
                val vz = cos(rad).toFloat() * 72f
                projectiles.add(
                    ProjectileEntity(
                        x = playerX + sin(rad).toFloat() * 0.9f,
                        y = playerY + 1.25f,
                        z = playerZ + cos(rad).toFloat() * 0.9f,
                        vx = vx,
                        vy = 0f,
                        vz = vz,
                        life = 1.4f,
                        fromPlayer = true,
                        r = 0f,
                        g = 0.95f,
                        b = 1f
                    )
                )
            }
        }
    }

    private fun updateFlyingCar(dt: Float) {
        val throttle = input.moveY
        val steer = input.moveX
        val climb = input.climbInput

        val topSpeed = activeVehicleType.topSpeed * (if (hasThrusterMod) 1.2f else 1f)
        val isBoosting = input.boosting && boostEnergy > 0.05f
        if (isBoosting && !wasBoosting) {
            onBoostIgnited()
        }
        wasBoosting = isBoosting

        val effectiveMax = if (isBoosting) topSpeed * 1.48f else topSpeed

        if (isBoosting) {
            boostEnergy = (boostEnergy - dt * 0.34f).coerceAtLeast(0f)
        } else {
            val recharge = if (hasThrusterMod) 0.28f else 0.18f
            boostEnergy = (boostEnergy + dt * recharge).coerceAtMost(1f)
        }

        val targetSpeed = when {
            isBoosting -> effectiveMax
            abs(throttle) > 0.05f -> throttle * topSpeed
            else -> carSpeed * (1f - dt * 2.4f).coerceAtLeast(0f)
        }
        carSpeed += (targetSpeed - carSpeed) * (dt * 4.5f)

        val turnRate = 95f
        carYaw = (carYaw - steer * turnRate * dt) % 360f
        carRoll += ((-steer * 22f) - carRoll) * (dt * 6f)

        val climbRate = activeVehicleType.climbSpeed
        carY += climb * climbRate * dt
        carY = carY.coerceIn(0.95f, 115f)
        carPitch += ((climb * -16f) - carPitch) * (dt * 6f)

        // Sub-step motion to prevent tunneling through buildings at turbo speeds
        val rad = Math.toRadians(carYaw.toDouble())
        val vx = sin(rad).toFloat() * carSpeed + carKnockVx
        val vz = cos(rad).toFloat() * carSpeed + carKnockVz
        carKnockVx *= (1f - dt * 5.5f).coerceAtLeast(0f)
        carKnockVz *= (1f - dt * 5.5f).coerceAtLeast(0f)

        val steps = 4
        val subDt = dt / steps
        for (step in 0 until steps) {
            carX += vx * subDt
            carZ += vz * subDt

            // Check rooftop landing vs side-wall crash
            val roofY = groundHeightAt(carX, carZ, carY)
            if (carY < roofY + 0.95f && roofY > 0.5f && carY >= roofY - 1.2f) {
                // Land or bounce cleanly on building roof / skybridge
                carY = roofY + 0.95f
                if (climb < -0.2f && crashCooldown <= 0f) {
                    triggerCrash(16f, 0f, 1f, 0f)
                }
            }

            // Solid wall/building & podium collision with crash rebound!
            val col = resolveSolidObstacles(carX, carY - 0.35f, carZ, radius = 1.95f)
            carX = col.x.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)
            carZ = col.z.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)

            if (col.collided) {
                val impactSpeed = abs(carSpeed)
                if (impactSpeed > 12f && crashCooldown <= 0f) {
                    triggerCrash(impactSpeed, col.normalX, 0.25f, col.normalZ)
                    carSpeed = -carSpeed * 0.38f
                    carKnockVx = col.normalX * impactSpeed * 0.45f
                    carKnockVz = col.normalZ * impactSpeed * 0.45f
                    carRoll += (if (Random.nextBoolean()) 18f else -18f)
                } else {
                    carSpeed *= 0.65f
                }
            }
        }

        // Mid-air collision with flying traffic cars!
        for (t in trafficCars) {
            if (dist3D(carX, carY, carZ, t.x, t.y, t.z) < 3.4f) {
                val dx = carX - t.x
                val dz = carZ - t.z
                val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                val nx = dx / d
                val nz = dz / d
                carX += nx * (3.5f - d)
                carZ += nz * (3.5f - d)
                if (abs(carSpeed) > 12f && crashCooldown <= 0f) {
                    triggerCrash(abs(carSpeed), nx, 0.2f, nz)
                    carSpeed *= -0.30f
                    carKnockVx = nx * 18f
                    carKnockVz = nz * 18f
                    t.speed *= 0.3f
                    raiseWanted(1)
                }
            }
        }

        playerX = carX
        playerY = carY
        playerZ = carZ
        playerYaw = carYaw

        val yawDiff = shortestAngleDiff(camYaw, carYaw)
        camYaw += yawDiff * dt * 2.4f

        val targetFov = if (isBoosting) 80f else 64f + (abs(carSpeed) / topSpeed) * 9f
        currentFov += (targetFov - currentFov) * (dt * 6f)

        if (input.fireRequested) {
            input.fireRequested = false
            if (fireCooldown <= 0f) {
                fireCooldown = 0.16f
                onLaserFired()
                val fwdX = sin(rad).toFloat()
                val fwdZ = cos(rad).toFloat()
                val rightX = cos(rad).toFloat()
                val rightZ = -sin(rad).toFloat()
                val pitchRad = Math.toRadians(carPitch.toDouble())
                val vy = -sin(pitchRad).toFloat() * 88f
                for (side in listOf(-0.9f, 0.9f)) {
                    projectiles.add(
                        ProjectileEntity(
                            x = carX + fwdX * 2.3f + rightX * side,
                            y = carY + 0.1f,
                            z = carZ + fwdZ * 2.3f + rightZ * side,
                            vx = fwdX * 92f,
                            vy = vy,
                            vz = fwdZ * 92f,
                            life = 1.5f,
                            fromPlayer = true,
                            r = activeVehicleType.neonColorRgb[0],
                            g = activeVehicleType.neonColorRgb[1],
                            b = activeVehicleType.neonColorRgb[2]
                        )
                    )
                }
            }
        }

        if (input.empRequested) {
            input.empRequested = false
            if (empCooldown <= 0f) {
                empCooldown = if (hasScramblerMod) 4f else 7f
                onEmpTriggered()
                alertNearbyNpcs(carX, carZ, 30f)
                spawnSparks(carX, carY, carZ, 18, 0f, 0.95f, 1f)
                var hits = 0
                for (d in drones) {
                    if (d.alive && dist3D(carX, carY, carZ, d.x, d.y, d.z) < 35f) {
                        d.hp -= 70f
                        hits++
                        if (d.hp <= 0f) {
                            d.alive = false
                            onCreditsEarned(150)
                        }
                    }
                }
                if (hasScramblerMod && wantedStars > 0) {
                    wantedStars = (wantedStars - 1).coerceAtLeast(0)
                }
                showBanner(if (hits > 0) "EMP SHOCKWAVE: $hits DRONES DISRUPTED" else "EMP SHOCKWAVE DISCHARGED")
            }
        }
    }

    private fun triggerCrash(impactSpeed: Float, nx: Float, ny: Float, nz: Float) {
        crashCooldown = 0.45f
        val severity = (impactSpeed / 55f).coerceIn(0.25f, 1.0f)
        crashShake = 0.55f + severity * 0.9f
        onCrashImpact(severity)
        alertNearbyNpcs(carX, carZ, 24f)

        val dmg = ((impactSpeed - 12f) * (if (hasArmorMod) 0.16f else 0.28f)).toInt().coerceIn(3, 24)
        health -= dmg
        spawnSparks(
            carX - nx * 1.4f,
            carY,
            carZ - nz * 1.4f,
            count = 16,
            r = 1f, g = 0.65f, b = 0.15f
        )
        showBanner("IMPACT! -$dmg HULL")
        if (health <= 0) {
            health = maxHealth
            onPlayerDefeated()
            resetToSafePlaza()
            showBanner("TRAUMA TEAM EXTRACTION — RESTORED AT PLAZA")
        }
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 6f + Random.nextFloat() * 14f
            sparks.add(
                SparkEntity(
                    x = x,
                    y = y,
                    z = z,
                    vx = cos(a) * spd,
                    vy = 3f + Random.nextFloat() * 9f,
                    vz = sin(a) * spd,
                    life = 0.45f + Random.nextFloat() * 0.35f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    private fun updateSparks(dt: Float) {
        val iter = sparks.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.z += s.vz * dt
            s.vy -= 22f * dt
            s.life -= dt
            if (s.life <= 0f || s.y < 0f) iter.remove()
        }
    }

    private fun updateTraffic(dt: Float) {
        val extent = 205f
        for (car in trafficCars) {
            if (car.isParked) continue
            val rad = Math.toRadians(car.yaw.toDouble())
            car.x += sin(rad).toFloat() * car.speed * dt
            car.z += cos(rad).toFloat() * car.speed * dt
            car.y = car.altitude + sin(simTime * 2.3f + car.id) * 0.25f

            if (car.x > extent) car.x = -extent
            if (car.x < -extent) car.x = extent
            if (car.z > extent) car.z = -extent
            if (car.z < -extent) car.z = extent
        }

        if (trafficCars.count { it.isParked } < 3) {
            val styles = VehicleBodyStyle.entries
            val nextStyle = styles[nextCarId % styles.size]
            trafficCars.add(
                FlyingCarEntity(
                    id = nextCarId++,
                    x = -48f + (Random.nextFloat() - 0.5f) * 16f,
                    y = 0.95f,
                    z = (Random.nextFloat() - 0.5f) * 16f,
                    yaw = Random.nextFloat() * 360f,
                    speed = 0f,
                    laneAxisX = true,
                    laneSign = 1f,
                    altitude = 0.95f,
                    bodyR = 0.16f,
                    bodyG = 0.18f,
                    bodyB = 0.24f,
                    neonR = 0.90f,
                    neonG = 0.72f,
                    neonB = 0.35f,
                    isParked = true,
                    bodyStyle = nextStyle
                )
            )
        }
    }

    private fun updateNpcs(dt: Float) {
        val wantsGreet = input.greetNpcRequested || input.talkNpcRequested
        if (wantsGreet) {
            input.greetNpcRequested = false
            input.talkNpcRequested = false
            val target = findNearestNpc(5.8f)
            if (target != null) {
                target.yaw = Math.toDegrees(atan2((playerX - target.x).toDouble(), (playerZ - target.z).toDouble())).toFloat()
                if (target.disposition == NpcDisposition.HOSTILE) {
                    onRadioBark(target.name, "Too late to play nice, Mercer. Keep walking.")
                    showBanner("${target.name.uppercase()}: STILL HOSTILE")
                } else {
                    target.disposition = NpcDisposition.FRIENDLY
                    onRadioBark(target.name, target.friendlyReply)
                    if (target.talkCooldown <= 0f) {
                        target.talkCooldown = 30f
                        val tip = if (target.archetype == NpcArchetype.STREET_VENDOR) 25 else 45
                        onCreditsEarned(tip)
                        showBanner("GREETED ${target.name.uppercase()} (+₡$tip INTEL)")
                    } else {
                        showBanner("${target.name.uppercase()}: \"${target.friendlyReply.take(36)}...\"")
                    }
                }
            }
        }

        if (input.antagonizeNpcRequested) {
            input.antagonizeNpcRequested = false
            val target = findNearestNpc(5.8f)
            if (target != null) {
                target.yaw = Math.toDegrees(atan2((playerX - target.x).toDouble(), (playerZ - target.z).toDouble())).toFloat()
                target.disposition = NpcDisposition.HOSTILE
                target.tauntHits++
                if (target.tauntHits >= 2) {
                    when (target.archetype) {
                        NpcArchetype.CORP_SECURITY,
                        NpcArchetype.SYNDICATE_RUNNER -> {
                            onRadioBark(target.name, "That's it—NCPD and sector units inbound on you!")
                            raiseWanted(1)
                            alertNearbyNpcs(target.x, target.z, 16f)
                            showBanner("${target.name.uppercase()} CALLED IN NCPD!")
                        }
                        NpcArchetype.STREET_VENDOR -> {
                            onRadioBark(target.name, "Security! Someone get this psycho away from my stall!")
                            raiseWanted(1)
                            alertNearbyNpcs(target.x, target.z, 14f)
                            showBanner("${target.name.uppercase()} TRIGGERED BLOCK ALARM!")
                        }
                        NpcArchetype.CITIZEN,
                        NpcArchetype.NETRUNNER -> {
                            target.fleeTimer = 6.5f
                            onRadioBark(target.name, "Stay away from me! NCPD, help!")
                            raiseWanted(1)
                            showBanner("${target.name.uppercase()} PANICKED & FLED!")
                        }
                    }
                } else {
                    onRadioBark(target.name, target.antagonizeReply)
                    showBanner("ANTAGONIZED ${target.name.uppercase()} — WARNING")
                }
            }
        }

        val bound = 168f
        for (npc in npcs) {
            if (npc.talkCooldown > 0f) npc.talkCooldown -= dt

            if (npc.fleeTimer > 0f) {
                npc.fleeTimer -= dt
                val dx = npc.x - playerX
                val dz = npc.z - playerZ
                val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                val nx = dx / d
                val nz = dz / d
                val fleeSpeed = npc.baseSpeed.coerceAtLeast(2.4f) * 2.4f
                val res = resolveSolidObstacles(
                    (npc.x + nx * fleeSpeed * dt).coerceIn(-bound, bound),
                    0.5f,
                    (npc.z + nz * fleeSpeed * dt).coerceIn(-bound, bound),
                    radius = 0.55f
                )
                npc.x = res.x
                npc.z = res.z
                npc.yaw = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()
                npc.walkCycle += dt * 15f
                continue
            }

            if (npc.isStationary) {
                npc.walkCycle += dt * 1.6f
                val distPlayer = dist2D(npc.x, npc.z, playerX, playerZ)
                if (distPlayer < 7.5f) {
                    npc.yaw = Math.toDegrees(atan2((playerX - npc.x).toDouble(), (playerZ - npc.z).toDouble())).toFloat()
                }
                continue
            }

            // Sidewalk patrol with solid building collision reversal
            var nextX = npc.x
            var nextZ = npc.z
            if (npc.patrolAxisX) {
                nextX += npc.patrolDir * npc.speed * dt
            } else {
                nextZ += npc.patrolDir * npc.speed * dt
            }
            val col = resolveSolidObstacles(nextX, 0.5f, nextZ, radius = 0.55f)
            if (col.collided || abs(nextX) > bound || abs(nextZ) > bound) {
                npc.patrolDir = -npc.patrolDir
            } else {
                npc.x = col.x
                npc.z = col.z
            }
            npc.yaw = when {
                npc.patrolAxisX && npc.patrolDir > 0f -> 90f
                npc.patrolAxisX && npc.patrolDir < 0f -> 270f
                !npc.patrolAxisX && npc.patrolDir > 0f -> 0f
                else -> 180f
            }
            npc.walkCycle += dt * 7.5f

            // React if speeding hovercar clips near pedestrian
            if (inVehicle && abs(carSpeed) > 10f && carY < 3.2f) {
                val carDist = dist2D(carX, carZ, npc.x, npc.z)
                if (carDist < 2.6f) {
                    val pushX = (npc.x - carX).coerceIn(-1f, 1f)
                    val pushZ = (npc.z - carZ).coerceIn(-1f, 1f)
                    npc.x += pushX * 2.0f
                    npc.z += pushZ * 2.0f
                    npc.fleeTimer = 6f
                    alertNearbyNpcs(npc.x, npc.z, 20f)
                    raiseWanted(1)
                    showBanner("PEDESTRIAN SCATTERED — NCPD ALERTED")
                }
            }
        }

        // Ambient neighborhood pedestrian banter (spontaneous street chatter without stepping on comms)
        ambientChatterTimer -= dt
        if (ambientChatterTimer <= 0f && !inVehicle) {
            ambientChatterTimer = 19f
            val nearby = findNearestNpc(14f)
            if (nearby != null && radioBarkCooldown <= 0f && nearby.disposition != NpcDisposition.HOSTILE) {
                radioBarkCooldown = 14f
                val district = CityWorldData.districtAt(playerX, playerZ)
                val ambientLine = when (district) {
                    DistrictId.NEON_PLAZA -> listOf(
                        "Did you see the line outside the PearMobile store? Crazy.",
                        "Traffic on Plaza Avenue is backed up all the way to the bridge."
                    ).random()
                    DistrictId.CHROME_DOCKS -> listOf(
                        "Shift change at Pier Four... my feet are killing me.",
                        "Aethelgard drones been sweeping low all evening."
                    ).random()
                    DistrictId.AETHELGARD_SPIRE -> listOf(
                        "Broker told me FRUT stock jumped three points before lunch.",
                        "Keep your badge visible around the Spire plazas."
                    ).random()
                    DistrictId.UNDERCITY -> listOf(
                        "Signal drops down here, glad I swapped to a RoboDroid.",
                        "Keep moving, Ghost relays are running hot tonight."
                    ).random()
                }
                onRadioBark(nearby.name, ambientLine)
            }
        }
    }

    private fun alertNearbyNpcs(originX: Float, originZ: Float, radius: Float) {
        var barked = false
        for (npc in npcs) {
            if (!npc.isStationary && dist2D(originX, originZ, npc.x, npc.z) <= radius) {
                npc.fleeTimer = 5.5f
                if (!barked && radioBarkCooldown <= 0f) {
                    barked = true
                    radioBarkCooldown = 14f
                    onRadioBark(npc.name, "Watch out! Shots fired in the sector!")
                }
            }
        }
    }

    private fun findNearestNpc(maxDist: Float): NpcEntity? {
        var best: NpcEntity? = null
        var bestDist = maxDist
        for (npc in npcs) {
            if (abs(playerY - npc.y) > 3.5f) continue
            val d = dist2D(playerX, playerZ, npc.x, npc.z)
            if (d < bestDist) {
                bestDist = d
                best = npc
            }
        }
        return best
    }

    private fun updateCollectibles() {
        for (c in collectibles) {
            if (!c.collected && dist3D(playerX, playerY + 0.8f, playerZ, c.x, c.y, c.z) < 3.6f) {
                c.collected = true
                onPickupCollected()
                onCreditsEarned(c.credits)
                spawnSparks(c.x, c.y, c.z, 10, 0f, 1f, 0.78f)
                showBanner("+₡${c.credits} DATA SHARD RECOVERED")
            }
        }
    }

    private fun updateCombatAndDrones(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.life -= dt

            if (p.life <= 0f || p.y < 0f) {
                iter.remove()
                continue
            }

            // Projectiles also impact buildings!
            val bCol = resolveSolidObstacles(p.x, p.y, p.z, radius = 0.2f)
            if (bCol.collided) {
                spawnSparks(p.x, p.y, p.z, 6, p.r, p.g, p.b)
                iter.remove()
                continue
            }

            if (p.fromPlayer) {
                var hit = false
                for (d in drones) {
                    if (d.alive && dist3D(p.x, p.y, p.z, d.x, d.y, d.z) < 2.6f) {
                        d.hp -= 38f
                        hit = true
                        spawnSparks(d.x, d.y, d.z, 8, 0f, 0.95f, 1f)
                        if (d.hp <= 0f) {
                            d.alive = false
                            onCrashImpact(0.7f)
                            spawnSparks(d.x, d.y, d.z, 16, 1f, 0.4f, 0.1f)
                            onCreditsEarned(120)
                            showBanner("NCPD DRONE NEUTRALIZED (+₡120)")
                        }
                        break
                    }
                }
                if (!hit) {
                    for (t in trafficCars) {
                        if (dist3D(p.x, p.y, p.z, t.x, t.y, t.z) < 2.5f) {
                            raiseWanted(1)
                            spawnSparks(t.x, t.y, t.z, 8, 1f, 0.6f, 0.2f)
                            hit = true
                            break
                        }
                    }
                }
                if (hit) iter.remove()
            } else {
                val targetY = if (inVehicle) carY else playerY + 1.0f
                val hitDist = if (inVehicle) 2.4f else 1.3f
                if (dist3D(p.x, p.y, p.z, playerX, targetY, playerZ) < hitDist) {
                    val dmg = if (hasArmorMod) 6 else 9
                    if (armor > 0) {
                        val absorbed = dmg.coerceAtMost(armor)
                        armor -= absorbed
                        val rem = dmg - absorbed
                        if (rem > 0) health -= rem
                    } else {
                        health -= dmg
                    }
                    crashShake = 0.35f
                    iter.remove()
                    if (health <= 0) {
                        health = maxHealth
                        armor = maxArmor
                        onPlayerDefeated()
                        resetToSafePlaza()
                        showBanner("TRAUMA TEAM EXTRACTION — RESTORED AT PLAZA")
                        return
                    }
                }
            }
        }

        drones.removeAll { !it.alive }

        if (wantedStars > 0) {
            wantedDecayTimer += dt
            val decayNeeded = if (hasScramblerMod) 8f else 16f
            if (wantedDecayTimer >= decayNeeded) {
                wantedDecayTimer = 0f
                wantedStars = (wantedStars - 1).coerceAtLeast(0)
            }

            val desiredDrones = (wantedStars * 2).coerceAtMost(6)
            droneSpawnTimer += dt
            if (drones.size < desiredDrones && droneSpawnTimer >= 2.2f) {
                droneSpawnTimer = 0f
                val angle = Random.nextFloat() * 2f * PI.toFloat()
                drones.add(
                    DroneEntity(
                        id = nextDroneId++,
                        x = (playerX + cos(angle) * 38f).coerceIn(-200f, 200f),
                        y = (playerY + 12f).coerceIn(6f, 90f),
                        z = (playerZ + sin(angle) * 38f).coerceIn(-200f, 200f),
                        yaw = 0f,
                        hp = 70f + wantedStars * 15f,
                        maxHp = 70f + wantedStars * 15f,
                        fireCooldown = 1.5f
                    )
                )
            }
        } else {
            if (health < maxHealth && (simTime % 1f) < dt) {
                health = (health + 2).coerceAtMost(maxHealth)
            }
        }

        for (d in drones) {
            val dx = playerX - d.x
            val dy = (playerY + 4f) - d.y
            val dz = playerZ - d.z
            val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
            d.yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()

            if (dist > 16f) {
                val spd = 19f
                d.x += (dx / dist) * spd * dt
                d.y += (dy / dist) * spd * dt
                d.z += (dz / dist) * spd * dt
            }
            d.fireCooldown -= dt
            if (d.fireCooldown <= 0f && dist < 48f) {
                d.fireCooldown = 1.6f
                val spd = 48f
                projectiles.add(
                    ProjectileEntity(
                        x = d.x,
                        y = d.y,
                        z = d.z,
                        vx = (dx / dist) * spd,
                        vy = ((playerY + 0.8f - d.y) / dist) * spd,
                        vz = (dz / dist) * spd,
                        life = 1.6f,
                        fromPlayer = false,
                        r = 1f,
                        g = 0.2f,
                        b = 0.3f
                    )
                )
            }
        }
    }

    private fun updateMissionBeacon() {
        val beacon = activeBeacon ?: return
        if (beaconCooldown > 0f) return
        val d = dist2D(playerX, playerZ, beacon.x, beacon.z)
        if (d < beacon.radius && abs(playerY - beacon.y) < 16f) {
            beaconCooldown = 3.5f
            onMissionBeaconTriggered(beacon.missionId)
        }
    }

    private fun updateCamera(dt: Float) {
        if (!inVehicle) {
            currentFov += (62f - currentFov) * (dt * 6f)
        }
        val dist = if (inVehicle) 10.2f else 6.4f
        val lookHeight = if (inVehicle) 1.3f else 1.6f
        val yawRad = Math.toRadians(camYaw.toDouble())
        val pitchRad = Math.toRadians(camPitch.toDouble())

        val horiz = cos(pitchRad).toFloat() * dist
        val vert = sin(pitchRad).toFloat() * dist

        val shakeX = if (crashShake > 0f) (Random.nextFloat() - 0.5f) * crashShake * 1.1f else 0f
        val shakeY = if (crashShake > 0f) (Random.nextFloat() - 0.5f) * crashShake * 0.9f else 0f

        val targetX = playerX - sin(yawRad).toFloat() * horiz + shakeX
        val targetY = (playerY + lookHeight + vert + shakeY).coerceAtLeast(1.1f)
        val targetZ = playerZ - cos(yawRad).toFloat() * horiz

        val smooth = (dt * 11f).coerceAtMost(1f)
        camPosX += (targetX - camPosX) * smooth
        camPosY += (targetY - camPosY) * smooth
        camPosZ += (targetZ - camPosZ) * smooth
    }

    private fun updateDistrictRadioBark() {
        val current = CityWorldData.districtAt(playerX, playerZ)
        if (current != lastDistrict) {
            lastDistrict = current
            if (radioBarkCooldown <= 0f) {
                radioBarkCooldown = 18f
                when (current) {
                    DistrictId.CHROME_DOCKS -> onRadioBark("Kaelen", "Chrome Docks airspace. Watch the gantries, Aethelgard sweeps this pier heavy.")
                    DistrictId.AETHELGARD_SPIRE -> onRadioBark("Evelyn", "Unauthorized transponder near Aethelgard Spire. Turn back now, Mercer.")
                    DistrictId.UNDERCITY -> onRadioBark("0xNYX", "Signal's clean down in the Undercity, Vex. Follow the green relays.")
                    DistrictId.NEON_PLAZA -> onRadioBark("Vex Mercer", "Back in Neon Plaza. Keep your eyes on the skyways.")
                }
            }
        }
    }

    fun raiseWanted(delta: Int) {
        val prev = wantedStars
        wantedStars = (wantedStars + delta).coerceIn(0, 5)
        wantedDecayTimer = 0f
        if (delta > 0 && prev == 0 && wantedStars >= 1 && radioBarkCooldown <= 0f) {
            radioBarkCooldown = 15f
            onRadioBark("NCPD Dispatch", "All skyway units: suspect Vex Mercer flagged in sector. Deploy interceptor drones!")
        }
    }

    fun showBanner(text: String) {
        bannerText = text
        bannerTimer = 3.0f
    }

    private fun findNearestTrafficCar(maxDist: Float): FlyingCarEntity? {
        var best: FlyingCarEntity? = null
        var bestDist = maxDist
        for (c in trafficCars) {
            val d = dist2D(playerX, playerZ, c.x, c.z)
            if (d < bestDist && abs(playerY - c.y) < 4.5f) {
                bestDist = d
                best = c
            }
        }
        return best
    }

    private fun groundHeightAt(x: Float, z: Float, currentY: Float): Float {
        var maxH = 0f
        for (b in buildings) {
            val hw = b.width * 0.5f
            val hd = b.depth * 0.5f
            if (abs(x - b.x) <= hw && abs(z - b.z) <= hd && currentY >= b.height - 0.8f) {
                if (b.height > maxH) maxH = b.height
            }
        }
        for (sb in skybridges) {
            val sx = (if (sb.rotatedZ) sb.width else sb.length) * 0.5f
            val sz = (if (sb.rotatedZ) sb.length else sb.width) * 0.5f
            if (abs(x - sb.x) <= sx && abs(z - sb.z) <= sz && currentY >= sb.y + 0.3f) {
                if (sb.y + 0.8f > maxH) maxH = sb.y + 0.8f
            }
        }
        return maxH
    }

    private data class CollisionResult(
        val x: Float,
        val z: Float,
        val collided: Boolean,
        val normalX: Float,
        val normalZ: Float
    )

    private fun resolveSolidObstacles(x: Float, y: Float, z: Float, radius: Float): CollisionResult {
        var rx = x
        var rz = z
        var hit = false
        var nx = 0f
        var nz = 0f

        for (b in buildings) {
            if (y >= b.height - 0.25f) continue
            val podiumH = (b.height * 0.22f).coerceIn(5f, 11f)
            val scale = if (y < podiumH) 1.08f else 1.0f
            val hw = (b.width * scale) * 0.5f + radius
            val hd = (b.depth * scale) * 0.5f + radius
            val dx = rx - b.x
            val dz = rz - b.z
            if (abs(dx) < hw && abs(dz) < hd) {
                hit = true
                val overlapX = hw - abs(dx)
                val overlapZ = hd - abs(dz)
                if (overlapX < overlapZ) {
                    val s = if (dx >= 0f) 1f else -1f
                    rx += s * overlapX
                    nx = s
                    nz = 0f
                } else {
                    val s = if (dz >= 0f) 1f else -1f
                    rz += s * overlapZ
                    nx = 0f
                    nz = s
                }
            }
        }

        // Solid skybridge sides if flying at skybridge altitude
        for (sb in skybridges) {
            if (y < sb.y - 1.2f || y > sb.y + 1.0f) continue
            val sx = (if (sb.rotatedZ) sb.width else sb.length) * 0.5f + radius
            val sz = (if (sb.rotatedZ) sb.length else sb.width) * 0.5f + radius
            val dx = rx - sb.x
            val dz = rz - sb.z
            if (abs(dx) < sx && abs(dz) < sz) {
                hit = true
                val overlapX = sx - abs(dx)
                val overlapZ = sz - abs(dz)
                if (overlapX < overlapZ) {
                    val s = if (dx >= 0f) 1f else -1f
                    rx += s * overlapX
                    nx = s
                } else {
                    val s = if (dz >= 0f) 1f else -1f
                    rz += s * overlapZ
                    nz = s
                }
            }
        }

        return CollisionResult(rx, rz, hit, nx, nz)
    }

    private fun buildHudSnapshot(): HudSnapshot {
        val beacon = activeBeacon
        val distObj = if (beacon != null) dist2D(playerX, playerZ, beacon.x, beacon.z).toInt() else -1
        val bearing = if (beacon != null) {
            val dx = beacon.x - playerX
            val dz = beacon.z - playerZ
            val targetYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            shortestAngleDiff(playerYaw, targetYaw)
        } else 0f

        val nearCar = !inVehicle && (
            (dist2D(playerX, playerZ, carX, carZ) < 6.5f && abs(playerY - carY) < 4.5f) ||
                findNearestTrafficCar(6.5f) != null
            )

        val nearbyNpc = if (!inVehicle) findNearestNpc(5.8f) else null

        val totalMinutes = (18 * 60 + 24 + (simTime * 0.85f).toInt()) % (24 * 60)
        val hh = (totalMinutes / 60).toString().padStart(2, '0')
        val mm = (totalMinutes % 60).toString().padStart(2, '0')
        val dayNames = listOf("FRI", "SAT", "SUN", "MON")
        val day = dayNames[((18 * 60 + 24 + (simTime * 0.85f).toInt()) / (24 * 60)) % dayNames.size]

        return HudSnapshot(
            playerX = playerX,
            playerY = playerY,
            playerZ = playerZ,
            playerYaw = playerYaw,
            speedKmh = if (inVehicle) (abs(carSpeed) * 3.8f).toInt() else if (isMoving) 18 else 0,
            altitudeMeters = (playerY * 1.2f).toInt(),
            health = health,
            maxHealth = maxHealth,
            armor = armor,
            maxArmor = maxArmor,
            boostEnergy = boostEnergy,
            inVehicle = inVehicle,
            canEnterNearbyCar = nearCar,
            currentDistrict = CityWorldData.districtAt(playerX, playerZ),
            wantedStars = wantedStars,
            activeDronesCount = drones.size,
            distanceToObjective = distObj,
            objectiveBearingDeg = bearing,
            nearObjectiveBeacon = beacon != null && distObj in 0..beacon.radius.toInt(),
            recentPickupBanner = bannerText,
            currentFps = currentFps,
            nearbyNpcLabel = nearbyNpc?.let { "${it.name} • ${it.archetype.roleLabel}" },
            nearbyNpcDisposition = nearbyNpc?.disposition,
            activeNpcsCount = npcs.size,
            gameTimeFormatted = "$day $hh:$mm",
            weaponName = if (inVehicle) "TWIN POD CANNON" else "VX-9 SIDEARM",
            ammoDisplay = if (inVehicle) "∞ / TURRET" else "$ammoClip / $ammoReserve"
        )
    }

    private fun dist2D(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2
        val dz = z1 - z2
        return sqrt(dx * dx + dz * dz)
    }

    private fun dist3D(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        val dz = z1 - z2
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun shortestAngleDiff(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }
}
