package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class PlayerInputState {
    @Volatile var moveX: Float = 0f // -1..1 strafe/steer
    @Volatile var moveY: Float = 0f // -1..1 forward/back
    @Volatile var climbInput: Float = 0f // -1 dive, +1 climb (in flying car)
    @Volatile var boosting: Boolean = false
    @Volatile var cameraYawDelta: Float = 0f
    @Volatile var cameraPitchDelta: Float = 0f

    @Volatile var jumpRequested: Boolean = false
    @Volatile var fireRequested: Boolean = false
    @Volatile var interactVehicleRequested: Boolean = false
    @Volatile var empRequested: Boolean = false
    @Volatile var summonCarRequested: Boolean = false
}

class WorldSimulation(
    val onCreditsEarned: (Int) -> Unit,
    val onMissionBeaconTriggered: (String) -> Unit,
    val onPlayerDefeated: () -> Unit
) {
    val buildings: List<BuildingSpec> = CityWorldData.generateCityBuildings()
    val skybridges: List<SkybridgeSpec> = CityWorldData.generateSkybridges()
    val trafficCars: MutableList<FlyingCarEntity> = CityWorldData.generateFlyingTraffic()
    val collectibles: MutableList<CollectibleEntity> = CityWorldData.generateCollectibles()
    val drones: MutableList<DroneEntity> = mutableListOf()
    val projectiles: MutableList<ProjectileEntity> = mutableListOf()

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
    var carYaw = 35f
    var carPitch = 0f
    var carRoll = 0f
    var carSpeed = 0f
    var boostEnergy = 1f

    // Camera orbit
    var camYaw = 0f
    var camPitch = 18f
    var camPosX = 0f
    var camPosY = 4f
    var camPosZ = -8f
    var currentFov = 62f

    // Combat & progression modifiers
    var health = 100
    var maxHealth = 100
    var hasArmorMod = false
    var hasThrusterMod = false
    var hasScramblerMod = false

    var wantedStars = 0
    private var wantedDecayTimer = 0f
    private var fireCooldown = 0f
    private var empCooldown = 0f
    private var droneSpawnTimer = 0f
    private var nextDroneId = 1000
    private var nextCarId = 2000

    // Objective beacon
    @Volatile var activeBeacon: MissionBeacon? = null
    private var beaconCooldown = 0f
    private var bannerTimer = 0f
    private var bannerText: String? = null

    private var simTime = 0f
    private var hudEmitTimer = 0f
    private var lastHud = HudSnapshot()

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
        health = maxHealth
        wantedStars = 0
        drones.clear()
        projectiles.clear()
    }

    fun warpNear(x: Float, z: Float) {
        if (inVehicle) {
            carX = x
            carZ = z
            carY = 18f
            carSpeed = 0f
            playerX = x
            playerY = 18f
            playerZ = z
        } else {
            playerX = x
            playerZ = z
            playerY = 0f
        }
    }

    fun update(dtRaw: Float): HudSnapshot? {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt

        // Consume camera orbit drag
        camYaw = (camYaw + input.cameraYawDelta) % 360f
        camPitch = (camPitch + input.cameraPitchDelta).coerceIn(-12f, 58f)
        input.cameraYawDelta = 0f
        input.cameraPitchDelta = 0f

        if (fireCooldown > 0f) fireCooldown -= dt
        if (empCooldown > 0f) empCooldown -= dt
        if (beaconCooldown > 0f) beaconCooldown -= dt
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        // Handle summon hovercar
        if (input.summonCarRequested) {
            input.summonCarRequested = false
            if (!inVehicle) {
                val rad = Math.toRadians(playerYaw.toDouble())
                carX = (playerX + sin(rad).toFloat() * 4.5f).coerceIn(-210f, 210f)
                carZ = (playerZ + cos(rad).toFloat() * 4.5f).coerceIn(-210f, 210f)
                carY = (playerY + 1.0f).coerceAtLeast(0.95f)
                carYaw = playerYaw
                carSpeed = 0f
                showBanner("SUMMONED ${activeVehicleType.displayName.uppercase()}")
            }
        }

        // Handle Enter / Exit Hovercar
        if (input.interactVehicleRequested) {
            input.interactVehicleRequested = false
            if (inVehicle) {
                // Exit hovercar smoothly
                inVehicle = false
                val sideRad = Math.toRadians((carYaw + 90f).toDouble())
                playerX = carX + sin(sideRad).toFloat() * 2.2f
                playerZ = carZ + cos(sideRad).toFloat() * 2.2f
                playerY = (carY - 0.8f).coerceAtLeast(0f)
                playerVy = 0f
                playerYaw = carYaw
                // Leave car hovering safely
                carSpeed = 0f
                carRoll = 0f
                carPitch = 0f
            } else {
                // Check personal hovercar or nearest traffic/parked hovercar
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
        updateCollectibles()
        updateCombatAndDrones(dt)
        updateMissionBeacon()
        updateCamera(dt)

        hudEmitTimer += dt
        if (hudEmitTimer >= 0.05f) {
            hudEmitTimer = 0f
            lastHud = buildHudSnapshot()
            return lastHud
        }
        return null
    }

    private fun updateOnFoot(dt: Float) {
        val ix = input.moveX
        val iy = input.moveY
        val mag = sqrt(ix * ix + iy * iy)
        isMoving = mag > 0.08f

        if (isMoving) {
            // Camera-relative movement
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

        // Jump / cyber-boot boost
        if (input.jumpRequested) {
            input.jumpRequested = false
            if (playerVy == 0f || playerY <= groundHeightAt(playerX, playerZ, playerY) + 0.08f) {
                playerVy = 11.5f
            }
        }

        // Gravity & rooftop landing
        playerVy -= 26f * dt
        playerY += playerVy * dt
        val floorY = groundHeightAt(playerX, playerZ, playerY)
        if (playerY <= floorY) {
            playerY = floorY
            playerVy = 0f
        }

        // Building horizontal collision
        val resolved = resolveBuildingCollision(playerX, playerY, playerZ, radius = 0.65f)
        playerX = resolved.first.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)
        playerZ = resolved.second.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)

        // Fire plasma pistol
        if (input.fireRequested) {
            input.fireRequested = false
            if (fireCooldown <= 0f) {
                fireCooldown = 0.22f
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
            else -> carSpeed * 0.94f
        }
        carSpeed += (targetSpeed - carSpeed) * (dt * 4.5f)

        // Steering turns faster while moving, plus gentle yaw in hover
        val turnRate = 95f
        carYaw = (carYaw - steer * turnRate * dt) % 360f
        carRoll += ((-steer * 22f) - carRoll) * (dt * 6f)

        // Altitude climb / dive
        val climbRate = activeVehicleType.climbSpeed
        carY += climb * climbRate * dt
        carY = carY.coerceIn(0.95f, 115f)
        carPitch += ((climb * -16f) - carPitch) * (dt * 6f)

        // Move forward along yaw
        val rad = Math.toRadians(carYaw.toDouble())
        carX += sin(rad).toFloat() * carSpeed * dt
        carZ += cos(rad).toFloat() * carSpeed * dt

        // Keep above rooftops when crossing building footprints unless colliding at side
        val resolved = resolveBuildingCollision(carX, carY - 0.5f, carZ, radius = 1.65f)
        carX = resolved.first.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)
        carZ = resolved.second.coerceIn(-CityWorldData.WORLD_HALF_EXTENT, CityWorldData.WORLD_HALF_EXTENT)

        // Keep player anchored inside cockpit
        playerX = carX
        playerY = carY
        playerZ = carZ
        playerYaw = carYaw

        // Smoothly align camera behind flying car if user isn't dragging
        val yawDiff = shortestAngleDiff(camYaw, carYaw)
        camYaw += yawDiff * dt * 2.4f

        // Dynamic FOV kick during turbo flight
        val targetFov = if (isBoosting) 78f else 62f + (abs(carSpeed) / topSpeed) * 8f
        currentFov += (targetFov - currentFov) * (dt * 6f)

        // Vehicle twin plasma blasters
        if (input.fireRequested) {
            input.fireRequested = false
            if (fireCooldown <= 0f) {
                fireCooldown = 0.16f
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

        // EMP shockwave
        if (input.empRequested) {
            input.empRequested = false
            if (empCooldown <= 0f) {
                empCooldown = if (hasScramblerMod) 4f else 7f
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

    private fun updateTraffic(dt: Float) {
        val extent = 205f
        for (car in trafficCars) {
            if (car.isParked) continue
            val rad = Math.toRadians(car.yaw.toDouble())
            car.x += sin(rad).toFloat() * car.speed * dt
            car.z += cos(rad).toFloat() * car.speed * dt
            // Subtle hover bob
            car.y = car.altitude + sin(simTime * 2.3f + car.id) * 0.25f

            if (car.x > extent) car.x = -extent
            if (car.x < -extent) car.x = extent
            if (car.z > extent) car.z = -extent
            if (car.z < -extent) car.z = extent
        }

        // Respawn parked car if few remain
        if (trafficCars.count { it.isParked } < 3) {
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
                    bodyR = 0.14f,
                    bodyG = 0.16f,
                    bodyB = 0.24f,
                    neonR = 0f,
                    neonG = 0.94f,
                    neonB = 1f,
                    isParked = true
                )
            )
        }
    }

    private fun updateCollectibles() {
        for (c in collectibles) {
            if (!c.collected && dist3D(playerX, playerY + 0.8f, playerZ, c.x, c.y, c.z) < 3.5f) {
                c.collected = true
                onCreditsEarned(c.credits)
                showBanner("+₡${c.credits} DATA SHARD RECOVERED")
            }
        }
    }

    private fun updateCombatAndDrones(dt: Float) {
        // Update projectiles & hits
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

            if (p.fromPlayer) {
                var hit = false
                for (d in drones) {
                    if (d.alive && dist3D(p.x, p.y, p.z, d.x, d.y, d.z) < 2.6f) {
                        d.hp -= 38f
                        hit = true
                        if (d.hp <= 0f) {
                            d.alive = false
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
                            hit = true
                            break
                        }
                    }
                }
                if (hit) iter.remove()
            } else {
                // Enemy bolt hitting player
                val targetY = if (inVehicle) carY else playerY + 1.0f
                val hitDist = if (inVehicle) 2.4f else 1.3f
                if (dist3D(p.x, p.y, p.z, playerX, targetY, playerZ) < hitDist) {
                    val dmg = if (hasArmorMod) 6 else 9
                    health -= dmg
                    iter.remove()
                    if (health <= 0) {
                        health = maxHealth
                        onPlayerDefeated()
                        resetToSafePlaza()
                        showBanner("TRAUMA TEAM EXTRACTION — RESTORED AT PLAZA")
                        return
                    }
                }
            }
        }

        drones.removeAll { !it.alive }

        // Spawn NCPD drones based on Wanted level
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
            // Passive health regen when out of danger
            if (health < maxHealth && (simTime % 1f) < dt) {
                health = (health + 2).coerceAtMost(maxHealth)
            }
        }

        // Update chasing drones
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
            currentFov += (60f - currentFov) * (dt * 6f)
        }
        val dist = if (inVehicle) 10.5f else 6.8f
        val lookHeight = if (inVehicle) 1.4f else 1.7f
        val yawRad = Math.toRadians(camYaw.toDouble())
        val pitchRad = Math.toRadians(camPitch.toDouble())

        val horiz = cos(pitchRad).toFloat() * dist
        val vert = sin(pitchRad).toFloat() * dist

        val targetX = playerX - sin(yawRad).toFloat() * horiz
        val targetY = (playerY + lookHeight + vert).coerceAtLeast(1.1f)
        val targetZ = playerZ - cos(yawRad).toFloat() * horiz

        val smooth = (dt * 10f).coerceAtMost(1f)
        camPosX += (targetX - camPosX) * smooth
        camPosY += (targetY - camPosY) * smooth
        camPosZ += (targetZ - camPosZ) * smooth
    }

    fun raiseWanted(delta: Int) {
        wantedStars = (wantedStars + delta).coerceIn(0, 5)
        wantedDecayTimer = 0f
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
        return maxH
    }

    private fun resolveBuildingCollision(x: Float, y: Float, z: Float, radius: Float): Pair<Float, Float> {
        var rx = x
        var rz = z
        for (b in buildings) {
            if (y >= b.height - 0.4f) continue
            val hw = b.width * 0.5f + radius
            val hd = b.depth * 0.5f + radius
            val dx = rx - b.x
            val dz = rz - b.z
            if (abs(dx) < hw && abs(dz) < hd) {
                val overlapX = hw - abs(dx)
                val overlapZ = hd - abs(dz)
                if (overlapX < overlapZ) {
                    rx += if (dx >= 0f) overlapX else -overlapX
                } else {
                    rz += if (dz >= 0f) overlapZ else -overlapZ
                }
            }
        }
        return rx to rz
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

        return HudSnapshot(
            playerX = playerX,
            playerY = playerY,
            playerZ = playerZ,
            playerYaw = playerYaw,
            speedKmh = if (inVehicle) (abs(carSpeed) * 3.8f).toInt() else if (isMoving) 18 else 0,
            altitudeMeters = (playerY * 1.2f).toInt(),
            health = health,
            maxHealth = maxHealth,
            boostEnergy = boostEnergy,
            inVehicle = inVehicle,
            canEnterNearbyCar = nearCar,
            currentDistrict = CityWorldData.districtAt(playerX, playerZ),
            wantedStars = wantedStars,
            activeDronesCount = drones.size,
            distanceToObjective = distObj,
            objectiveBearingDeg = bearing,
            nearObjectiveBeacon = beacon != null && distObj in 0..beacon.radius.toInt(),
            recentPickupBanner = bannerText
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
