package com.example.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.CityWorldData
import com.example.game.HudSnapshot
import com.example.game.NpcArchetype
import com.example.game.NpcDisposition
import com.example.game.VehicleBodyStyle
import com.example.game.WorldSimulation
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class CyberpunkRenderer(
    val simulation: WorldSimulation,
    private val onHudSnapshot: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shader: LitShaderProgram
    private val textures = TextureAtlas()

    private lateinit var groundMesh: GlMesh
    private lateinit var boxMesh: GlMesh
    private lateinit var chamferedTowerMesh: GlMesh
    private lateinit var slopedCrownMesh: GlMesh
    private lateinit var quadMesh: GlMesh

    // Distinct vehicle silhouette meshes
    private lateinit var carChassisMesh: GlMesh
    private lateinit var carCanopyMesh: GlMesh
    private lateinit var sedanChassisMesh: GlMesh
    private lateinit var sedanCanopyMesh: GlMesh
    private lateinit var truckChassisMesh: GlMesh
    private lateinit var truckCanopyMesh: GlMesh
    private lateinit var stealthChassisMesh: GlMesh
    private lateinit var stealthCanopyMesh: GlMesh

    private lateinit var droneFuselageMesh: GlMesh
    private lateinit var limbMesh: GlMesh
    private lateinit var thrusterPodMesh: GlMesh
    private lateinit var exhaustConeMesh: GlMesh
    private lateinit var skyDomeMesh: GlMesh
    private lateinit var beaconMesh: GlMesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L
    private var fpsWindowStartNs = 0L
    private var fpsFrameCount = 0
    private var animTime = 0f
    private var aspectRatio = 16f / 9f

    private data class AtmosphereState(
        val sunDirX: Float,
        val sunDirY: Float,
        val sunDirZ: Float,
        val sunR: Float,
        val sunG: Float,
        val sunB: Float,
        val skyTopR: Float,
        val skyTopG: Float,
        val skyTopB: Float,
        val skyHorR: Float,
        val skyHorG: Float,
        val skyHorB: Float,
        val fogR: Float,
        val fogG: Float,
        val fogB: Float,
        val fogDensity: Float,
        val rainWetness: Float,
        val lightningFlash: Float,
        val nightFactor: Float
    )

    private data class RainDrop(var ox: Float, var oy: Float, var oz: Float, val speed: Float)
    private val rainDrops = List(140) {
        val rng = Random(it + 500)
        RainDrop(
            ox = (rng.nextFloat() - 0.5f) * 34f,
            oy = rng.nextFloat() * 18f,
            oz = (rng.nextFloat() - 0.5f) * 34f,
            speed = 25f + rng.nextFloat() * 11f
        )
    }

    private data class HorizonTower(val x: Float, val z: Float, val w: Float, val h: Float)
    private val horizonTowers = List(24) { i ->
        val angle = (i.toFloat() / 24f) * (2f * Math.PI.toFloat())
        val dist = 278f + (i % 3) * 26f
        HorizonTower(
            x = cos(angle) * dist,
            z = sin(angle) * dist,
            w = 24f + (i % 4) * 8f,
            h = 85f + (i % 5) * 24f
        )
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.08f, 0.10f, 0.14f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        shader = LitShaderProgram()
        textures.initAll()

        groundMesh = MeshBuilder.createTexturedGround(CityWorldData.WORLD_HALF_EXTENT + 90f, 48f)
        boxMesh = MeshBuilder.createUnitBox()
        chamferedTowerMesh = MeshBuilder.createChamferedTower()
        slopedCrownMesh = MeshBuilder.createSlopedCrown()
        quadMesh = MeshBuilder.createQuad()

        carChassisMesh = MeshBuilder.createHovercarChassis()
        carCanopyMesh = MeshBuilder.createHovercarCanopy()
        sedanChassisMesh = MeshBuilder.createSedanChassis()
        sedanCanopyMesh = MeshBuilder.createSedanCanopy()
        truckChassisMesh = MeshBuilder.createCyberTruckChassis()
        truckCanopyMesh = MeshBuilder.createCyberTruckCanopy()
        stealthChassisMesh = MeshBuilder.createStealthChassis()
        stealthCanopyMesh = MeshBuilder.createStealthCanopy()

        droneFuselageMesh = MeshBuilder.createDroneFuselage()
        limbMesh = MeshBuilder.createCylinder(0.11f, 0.14f, 1f, 8)
        thrusterPodMesh = MeshBuilder.createCylinder(0.24f, 0.28f, 0.55f, 10)
        exhaustConeMesh = MeshBuilder.createCylinder(0.22f, 0.01f, 0.95f, 10)
        skyDomeMesh = MeshBuilder.createSkyDome(450f)
        beaconMesh = MeshBuilder.createCylinder(1.2f, 1.2f, 130f, 14)

        lastFrameNs = System.nanoTime()
        fpsWindowStartNs = lastFrameNs
        fpsFrameCount = 0
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val elapsedNs = (now - lastFrameNs).coerceAtLeast(1L)
        val dt = if (lastFrameNs == 0L) FramePacer.TARGET_FRAME_DT_SEC else (elapsedNs / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        animTime += dt

        fpsFrameCount++
        val windowElapsed = now - fpsWindowStartNs
        if (windowElapsed >= 500_000_000L) {
            val measured = ((fpsFrameCount * 1_000_000_000.0) / windowElapsed).toInt().coerceIn(1, 60)
            simulation.currentFps = measured
            fpsFrameCount = 0
            fpsWindowStartNs = now
        }

        val hud = simulation.update(dt)
        if (hud != null) {
            onHudSnapshot(hud)
        }

        val atmo = computeAtmosphereState(animTime)
        GLES30.glClearColor(atmo.fogR, atmo.fogG, atmo.fogB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        Matrix.perspectiveM(projMatrix, 0, simulation.currentFov, aspectRatio, 0.4f, 580f)

        val camYawRad = Math.toRadians(simulation.camYaw.toDouble())
        val shoulderOffset = if (simulation.inVehicle) 0f else 0.55f
        val lookX = simulation.playerX + cos(camYawRad).toFloat() * shoulderOffset
        val lookZ = simulation.playerZ - sin(camYawRad).toFloat() * shoulderOffset
        val lookY = if (simulation.inVehicle) simulation.carY + 0.55f else simulation.playerY + 1.45f

        Matrix.setLookAtM(
            viewMatrix, 0,
            simulation.camPosX, simulation.camPosY, simulation.camPosZ,
            lookX, lookY, lookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUseProgram(shader.programId)
        GLES30.glUniform3f(shader.uCameraPos, simulation.camPosX, simulation.camPosY, simulation.camPosZ)
        GLES30.glUniform3f(shader.uFogColor, atmo.fogR, atmo.fogG, atmo.fogB)
        GLES30.glUniform1f(shader.uFogDensity, atmo.fogDensity)
        GLES30.glUniform1f(shader.uTime, animTime)
        GLES30.glUniform3f(shader.uSunDir, atmo.sunDirX, atmo.sunDirY, atmo.sunDirZ)
        GLES30.glUniform3f(shader.uSunColor, atmo.sunR, atmo.sunG, atmo.sunB)
        GLES30.glUniform3f(shader.uSkyTopColor, atmo.skyTopR, atmo.skyTopG, atmo.skyTopB)
        GLES30.glUniform3f(shader.uSkyHorizonColor, atmo.skyHorR, atmo.skyHorG, atmo.skyHorB)
        GLES30.glUniform1f(shader.uRainWetness, atmo.rainWetness)
        GLES30.glUniform1f(shader.uLightningFlash, atmo.lightningFlash)
        setMaterial(roughness = 0.65f, metallic = 0.08f, damageWear = 0f)

        // Primary dynamic spotlight: realistic warm-white vehicle headlights or tactical flashlight
        val vt = simulation.activeVehicleType
        val fwdRad = Math.toRadians(simulation.playerYaw.toDouble())
        val fwdX = sin(fwdRad).toFloat()
        val fwdZ = cos(fwdRad).toFloat()
        val lightOffset = if (simulation.inVehicle) 5.8f else 1.5f
        GLES30.glUniform3f(
            shader.uPointLightPos,
            simulation.playerX + fwdX * lightOffset,
            simulation.playerY + 1.8f,
            simulation.playerZ + fwdZ * lightOffset
        )
        GLES30.glUniform3f(shader.uSpotDir, fwdX, -0.18f, fwdZ)
        if (simulation.inVehicle) {
            GLES30.glUniform3f(shader.uPointLightColor, 1.0f, 0.94f, 0.84f)
        } else {
            val lum = 0.55f + 0.45f * atmo.nightFactor
            GLES30.glUniform3f(shader.uPointLightColor, 0.92f * lum, 0.94f * lum, 1.0f * lum)
        }

        // Secondary bounce light: mission objective marker or district ambient bounce
        val beacon = simulation.activeBeacon
        if (beacon != null) {
            GLES30.glUniform3f(shader.uSecondaryLightPos, beacon.x, beacon.y + 8f, beacon.z)
            GLES30.glUniform3f(shader.uSecondaryLightColor, beacon.r * 0.75f, beacon.g * 0.75f, beacon.b * 0.75f)
        } else {
            val d = hud?.currentDistrict
            GLES30.glUniform3f(shader.uSecondaryLightPos, d?.centerX ?: 0f, 12f, d?.centerZ ?: 0f)
            GLES30.glUniform3f(shader.uSecondaryLightColor, 0.95f, 0.72f, 0.45f)
        }

        // 1. Dynamic Atmospheric Sky Dome
        drawSkyDome(atmo)

        // 2. Weathered Asphalt & Concrete Sidewalks (SurfaceMode = 1)
        GLES30.glUniform1i(shader.uSurfaceMode, 1)
        GLES30.glUniform1f(shader.uShininess, 44f)
        setMaterial(roughness = 0.76f, metallic = 0.04f, damageWear = 0f)
        drawMesh(
            mesh = groundMesh,
            textureId = textures.roadTex,
            x = 0f, y = 0f, z = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 1f, sy = 1f, sz = 1f,
            r = 1f, g = 1f, b = 1f,
            emissive = 0.02f
        )

        // 3. Soft Ground Contact Shadows (SurfaceMode = 4)
        drawGroundContactShadows()

        // 4. Realistic City Architecture, Street Furniture & Palm Vegetation (SurfaceMode = 0)
        GLES30.glUniform1i(shader.uSurfaceMode, 0)
        GLES30.glUniform1f(shader.uShininess, 32f)
        drawHorizonMegatowers()
        drawCityBuildings(atmo.nightFactor)
        drawStreetlampsAndGantries(atmo.nightFactor)
        drawStreetFurniture()
        drawStreetVegetation()
        drawStreetKiosks(atmo.nightFactor)
        drawSkybridges()

        // 5. Distinct 3D Vehicle Models (Sports Coupe, Exec Sedan, Cyber-Truck SUV, Stealth Jet)
        val playerHullWear = (1f - (simulation.health.toFloat() / simulation.maxHealth.coerceAtLeast(1)))
            .coerceIn(0.04f, 0.88f)

        for (car in simulation.trafficCars) {
            if (distSqToCam(car.x, car.z) > 235f * 235f) continue
            val wear = 0.08f + (car.id % 4) * 0.06f
            drawHovercarOpaque(
                bodyStyle = car.bodyStyle,
                x = car.x, y = car.y, z = car.z,
                yaw = car.yaw, pitch = 0f, roll = 0f,
                bodyR = car.bodyR, bodyG = car.bodyG, bodyB = car.bodyB,
                neonR = car.neonR, neonG = car.neonG, neonB = car.neonB,
                isBoosting = false,
                isHovering = !car.isParked,
                damageWear = wear,
                nightFactor = atmo.nightFactor
            )
        }

        drawHovercarOpaque(
            bodyStyle = vt.bodyStyle,
            x = simulation.carX, y = simulation.carY, z = simulation.carZ,
            yaw = simulation.carYaw, pitch = simulation.carPitch, roll = simulation.carRoll,
            bodyR = vt.primaryColorRgb[0], bodyG = vt.primaryColorRgb[1], bodyB = vt.primaryColorRgb[2],
            neonR = vt.neonColorRgb[0], neonG = vt.neonColorRgb[1], neonB = vt.neonColorRgb[2],
            isBoosting = simulation.inVehicle && simulation.input.boosting,
            isHovering = simulation.inVehicle,
            damageWear = playerHullWear,
            nightFactor = atmo.nightFactor
        )

        // 6. Detailed Protagonist & Street Pedestrians (Naturalistic Clothing & Gait)
        setMaterial(roughness = 0.78f, metallic = 0.05f, damageWear = 0f)
        if (!simulation.inVehicle) {
            drawArticulatedPlayer()
        }
        drawStreetNpcs()

        // 7. Patrol Drones
        setMaterial(roughness = 0.24f, metallic = 0.82f, damageWear = 0.12f)
        for (d in simulation.drones) {
            drawDroneOpaque(d.x, d.y, d.z, d.yaw)
        }

        // 8. Collectible Data Shards
        setMaterial(roughness = 0.18f, metallic = 0.88f, damageWear = 0f)
        for (c in simulation.collectibles) {
            if (c.collected) continue
            val bob = sin(animTime * 3.2f + c.id) * 0.30f
            drawMesh(
                mesh = boxMesh,
                textureId = textures.billboardTex,
                x = c.x, y = c.y + bob, z = c.z,
                rx = 35f, ry = animTime * 95f, rz = 25f,
                sx = 1.15f, sy = 1.15f, sz = 1.15f,
                r = 0.85f, g = 0.98f, b = 1.0f,
                emissive = 1.15f
            )
        }

        // 9. Atmospheric Volumetric Cones, Rain Streaks, Headlights & Sparks
        drawAdditiveBloomPass(dt, atmo)
    }

    private fun computeAtmosphereState(t: Float): AtmosphereState {
        // 180s full cycle starting right in GTA V Golden Hour (phase ~ 0.16):
        // 0.00..0.28 Golden Sunset -> 0.28..0.55 Stormy Rainy Night -> 0.55..0.75 Sunrise -> 0.75..1.00 Crisp Overcast Day
        val cycle = ((t + 22f) % 180f) / 180f
        val sunAngle = cycle * (2f * Math.PI.toFloat())
        val sunElevation = sin(sunAngle)
        val sunX = cos(sunAngle) * 0.82f
        val sunY = sunElevation.coerceAtLeast(-0.18f)
        val sunZ = 0.45f

        val daylight = ((sunElevation + 0.15f) / 0.90f).coerceIn(0f, 1f)
        val nightFactor = (1f - daylight).coerceIn(0f, 1f)
        val goldenHour = (1f - abs(sunElevation) * 3.2f).coerceIn(0f, 1f)

        // Rainy thunderstorm rolls in during night/dusk (cycle 0.32..0.66)
        val rainWave = sin((cycle - 0.28f).coerceIn(0f, 1f) * Math.PI.toFloat() * 1.45f)
        val rainWetness = if (cycle in 0.30f..0.70f) rainWave.coerceIn(0.18f, 0.92f) else 0.14f

        // Occasional natural thunderstorm lightning pulse during heavy rain
        val stormPhase = (t * 0.21f) % 11.3f
        val lightningFlash = if (rainWetness > 0.55f && stormPhase < 0.24f) {
            val pulse = sin((stormPhase / 0.24f) * Math.PI.toFloat())
            pulse * pulse * 0.95f
        } else 0f

        val sunR = lerp(0.24f, lerp(0.98f, 1.0f, goldenHour), daylight)
        val sunG = lerp(0.30f, lerp(0.92f, 0.64f, goldenHour), daylight)
        val sunB = lerp(0.42f, lerp(0.84f, 0.38f, goldenHour), daylight)

        val skyTopR = lerp(0.035f, lerp(0.17f, 0.22f, goldenHour), daylight) * (1f - rainWetness * 0.30f)
        val skyTopG = lerp(0.055f, lerp(0.36f, 0.28f, goldenHour), daylight) * (1f - rainWetness * 0.26f)
        val skyTopB = lerp(0.105f, lerp(0.64f, 0.44f, goldenHour), daylight) * (1f - rainWetness * 0.18f)

        val skyHorR = lerp(0.07f, lerp(0.56f, 0.92f, goldenHour), daylight) * (1f - rainWetness * 0.28f)
        val skyHorG = lerp(0.09f, lerp(0.64f, 0.54f, goldenHour), daylight) * (1f - rainWetness * 0.26f)
        val skyHorB = lerp(0.14f, lerp(0.76f, 0.42f, goldenHour), daylight) * (1f - rainWetness * 0.18f)

        val fogR = skyHorR * 0.78f
        val fogG = skyHorG * 0.80f
        val fogB = skyHorB * 0.84f
        val fogDensity = 0.0022f + rainWetness * 0.0022f + nightFactor * 0.0007f

        return AtmosphereState(
            sunDirX = sunX, sunDirY = max(sunY, 0.18f), sunDirZ = sunZ,
            sunR = sunR, sunG = sunG, sunB = sunB,
            skyTopR = skyTopR, skyTopG = skyTopG, skyTopB = skyTopB,
            skyHorR = skyHorR, skyHorG = skyHorG, skyHorB = skyHorB,
            fogR = fogR, fogG = fogG, fogB = fogB,
            fogDensity = fogDensity,
            rainWetness = rainWetness,
            lightningFlash = lightningFlash,
            nightFactor = nightFactor
        )
    }

    private fun drawSkyDome(atmo: AtmosphereState) {
        GLES30.glDepthMask(false)
        GLES30.glUniform1i(shader.uSurfaceMode, 2)
        GLES30.glUniform1f(shader.uFogDensity, 0.0f)
        drawMesh(
            mesh = skyDomeMesh,
            textureId = textures.skyTex,
            x = simulation.camPosX, y = -22f, z = simulation.camPosZ,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 1f, sy = 1f, sz = 1f,
            r = 1f, g = 1f, b = 1f,
            emissive = 1.0f
        )
        GLES30.glUniform1f(shader.uFogDensity, atmo.fogDensity)
        GLES30.glDepthMask(true)
    }

    private fun drawGroundContactShadows() {
        GLES30.glDepthMask(false)
        GLES30.glUniform1i(shader.uSurfaceMode, 4)

        // Personal hovercar shadow scales down & softens with altitude
        val carAlt = (simulation.carY - 0.95f).coerceAtLeast(0f)
        if (carAlt < 24f) {
            val scaleFactor = 1f + carAlt * 0.06f
            val alpha = (1f - carAlt / 24f) * 0.85f
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = simulation.carX, y = 0.04f, z = simulation.carZ,
                rx = -90f, ry = simulation.carYaw, rz = 0f,
                sx = 3.4f * scaleFactor, sy = 5.4f * scaleFactor, sz = 1f,
                r = 0f, g = 0f, b = 0f,
                emissive = 0f,
                alpha = alpha
            )
        }

        // Low-flying and parked traffic car contact shadows
        for (car in simulation.trafficCars) {
            if (car.y > 14f || distSqToCam(car.x, car.z) > 130f * 130f) continue
            val altFade = (1f - (car.y - 0.95f).coerceAtLeast(0f) / 13f).coerceIn(0f, 1f)
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = car.x, y = 0.04f, z = car.z,
                rx = -90f, ry = car.yaw, rz = 0f,
                sx = 3.2f, sy = 5.2f, sz = 1f,
                r = 0f, g = 0f, b = 0f,
                emissive = 0f,
                alpha = altFade * 0.78f
            )
        }

        // Protagonist & pedestrian ground contact shadows
        if (!simulation.inVehicle) {
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = simulation.playerX, y = 0.03f, z = simulation.playerZ,
                rx = -90f, ry = 0f, rz = 0f,
                sx = 1.45f, sy = 1.45f, sz = 1f,
                r = 0f, g = 0f, b = 0f,
                emissive = 0f,
                alpha = (1f - simulation.playerY * 0.12f).coerceIn(0.15f, 0.85f)
            )
        }
        for (npc in simulation.npcs) {
            if (distSqToCam(npc.x, npc.z) > 85f * 85f) continue
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = npc.x, y = 0.03f, z = npc.z,
                rx = -90f, ry = 0f, rz = 0f,
                sx = 1.35f, sy = 1.35f, sz = 1f,
                r = 0f, g = 0f, b = 0f,
                emissive = 0f,
                alpha = 0.78f
            )
        }

        // Kiosk & tree shadows
        for (k in simulation.streetKiosks) {
            if (distSqToCam(k.x, k.z) > 110f * 110f) continue
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = k.x, y = 0.035f, z = k.z,
                rx = -90f, ry = k.yaw, rz = 0f,
                sx = k.width * 1.35f, sy = k.depth * 1.35f, sz = 1f,
                r = 0f, g = 0f, b = 0f,
                emissive = 0f,
                alpha = 0.65f
            )
        }

        GLES30.glDepthMask(true)
        GLES30.glUniform1i(shader.uSurfaceMode, 0)
    }

    private fun drawHorizonMegatowers() {
        setMaterial(roughness = 0.42f, metallic = 0.52f, damageWear = 0f)
        for (t in horizonTowers) {
            drawMesh(
                mesh = chamferedTowerMesh,
                textureId = textures.towerTextures[2],
                x = t.x, y = t.h * 0.5f, z = t.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = t.w, sy = t.h, sz = t.w,
                r = 0.72f, g = 0.76f, b = 0.82f,
                emissive = 0.14f,
                uvX = 2f, uvY = 3f
            )
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = t.x, y = t.h + 0.6f, z = t.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = t.w * 0.85f, sy = 1.0f, sz = t.w * 0.85f,
                r = 0.90f, g = 0.30f, b = 0.25f,
                emissive = 0.65f
            )
        }
    }

    private fun drawCityBuildings(nightFactor: Float) {
        val windowGlow = 0.12f + nightFactor * 0.38f
        for (b in simulation.buildings) {
            if (distSqToCam(b.x, b.z) > 255f * 255f) continue
            val variant = b.textureVariant % textures.towerTextures.size
            val tex = textures.towerTextures[variant]
            val isGlassTower = variant == 0 || variant == 2

            // 1. Lower Storefront Podium Base (Masonry/granite street shopfronts)
            val podiumH = (b.height * 0.22f).coerceIn(5f, 11f)
            setMaterial(roughness = 0.76f, metallic = 0.08f, damageWear = 0f)
            drawMesh(
                mesh = boxMesh,
                textureId = textures.storefrontTex,
                x = b.x, y = podiumH * 0.5f, z = b.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = b.width * 1.08f, sy = podiumH, sz = b.depth * 1.08f,
                r = 0.98f, g = 0.97f, b = 0.95f,
                emissive = 0.18f + nightFactor * 0.42f,
                uvX = (b.width / 12f).coerceAtLeast(1f),
                uvY = 1f
            )
            // Architectural cornice & restrained awning sign strip
            setMaterial(roughness = 0.35f, metallic = 0.58f, damageWear = 0f)
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = b.x, y = podiumH + 0.2f, z = b.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = b.width * 1.11f, sy = 0.44f, sz = b.depth * 1.11f,
                r = 0.36f + b.accentR * 0.45f,
                g = 0.36f + b.accentG * 0.45f,
                b = 0.38f + b.accentB * 0.45f,
                emissive = 0.16f + nightFactor * 0.34f
            )

            // 2. Main Tower Shaft (Reflective Steel-Glass vs Limestone/Brick)
            setMaterial(
                roughness = if (isGlassTower) 0.20f else 0.74f,
                metallic = if (isGlassTower) 0.52f else 0.08f,
                damageWear = 0f
            )
            val uvW = (b.width / 15f).coerceAtLeast(1f)
            val uvH = (b.height / 24f).coerceAtLeast(1f)
            val shaftMesh = if (b.id % 3 == 0) chamferedTowerMesh else boxMesh
            drawMesh(
                mesh = shaftMesh,
                textureId = tex,
                x = b.x, y = b.height * 0.5f, z = b.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = b.width, sy = b.height, sz = b.depth,
                r = 1f, g = 1f, b = 1f,
                emissive = windowGlow,
                uvX = uvW, uvY = uvH
            )

            // 3. Stepped Upper Setback Tier
            var roofBaseY = b.height
            if (b.height > 36f) {
                val tierH = b.height * 0.24f
                drawMesh(
                    mesh = shaftMesh,
                    textureId = tex,
                    x = b.x, y = b.height + tierH * 0.5f, z = b.z,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = b.width * 0.72f, sy = tierH, sz = b.depth * 0.72f,
                    r = 1f, g = 1f, b = 1f,
                    emissive = windowGlow,
                    uvX = uvW * 0.75f, uvY = 1f
                )
                roofBaseY = b.height + tierH
            }

            // 4. Rooftop Parapet Trim + Mechanical Penthouse + Spire
            setMaterial(roughness = 0.42f, metallic = 0.65f, damageWear = 0f)
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = b.x, y = roofBaseY + 0.35f, z = b.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = b.width * 0.70f, sy = 0.75f, sz = b.depth * 0.70f,
                r = 0.28f + b.accentR * 0.28f,
                g = 0.30f + b.accentG * 0.28f,
                b = 0.34f + b.accentB * 0.28f,
                emissive = 0.14f + nightFactor * 0.24f
            )

            if (b.hasSpire) {
                drawMesh(
                    mesh = slopedCrownMesh,
                    textureId = tex,
                    x = b.x, y = roofBaseY + 3.8f, z = b.z,
                    rx = 0f, ry = (b.id % 4) * 90f, rz = 0f,
                    sx = b.width * 0.54f, sy = 6.5f, sz = b.depth * 0.54f,
                    r = 0.72f, g = 0.75f, b = 0.80f,
                    emissive = 0.12f
                )
                drawMesh(
                    mesh = thrusterPodMesh,
                    textureId = textures.vehicleTex,
                    x = b.x, y = roofBaseY + 11.5f, z = b.z,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 0.85f, sy = 25f, sz = 0.85f,
                    r = 0.78f, g = 0.80f, b = 0.84f,
                    emissive = 0.08f
                )
                // Aviation warning beacon tip
                drawMesh(
                    mesh = boxMesh,
                    textureId = textures.vehicleTex,
                    x = b.x, y = roofBaseY + 18.4f, z = b.z,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 0.65f, sy = 0.65f, sz = 0.65f,
                    r = 0.98f, g = 0.18f, b = 0.15f,
                    emissive = 1.6f
                )
            }

            // 5. Realistic PearMobile / RoboCell Billboards & Architectural Signs
            if (b.hasBillboard) {
                setMaterial(roughness = 0.28f, metallic = 0.12f, damageWear = 0f)
                val bTex = if (b.id % 2 == 0) textures.billboardTex else textures.billboardAltTex
                drawMesh(
                    mesh = quadMesh,
                    textureId = bTex,
                    x = b.x, y = b.billboardHeight, z = b.z + b.depth * 0.5f + 0.5f,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = (b.width * 0.78f).coerceAtLeast(8.5f), sy = 4.6f, sz = 1f,
                    r = 1f, g = 1f, b = 1f,
                    emissive = 0.48f + nightFactor * 0.62f
                )
                drawMesh(
                    mesh = quadMesh,
                    textureId = bTex,
                    x = b.x + b.width * 0.5f + 0.5f, y = b.billboardHeight * 0.8f, z = b.z,
                    rx = 0f, ry = 90f, rz = 0f,
                    sx = (b.depth * 0.75f).coerceAtLeast(8f), sy = 4.2f, sz = 1f,
                    r = 1f, g = 1f, b = 1f,
                    emissive = 0.48f + nightFactor * 0.62f
                )
            }
            if (b.id % 2 == 1) {
                setMaterial(roughness = 0.35f, metallic = 0.20f, damageWear = 0f)
                drawMesh(
                    mesh = quadMesh,
                    textureId = textures.billboardBladeTex,
                    x = b.x - b.width * 0.5f - 1.4f, y = podiumH + 5.2f, z = b.z + b.depth * 0.35f,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 2.0f, sy = 7.8f, sz = 1f,
                    r = 1f, g = 1f, b = 1f,
                    emissive = 0.42f + nightFactor * 0.68f
                )
            }
        }
    }

    private fun drawStreetlampsAndGantries(nightFactor: Float) {
        val roadGrid = listOf(-96f, -48f, 0f, 48f, 96f)
        setMaterial(roughness = 0.35f, metallic = 0.75f, damageWear = 0f)
        for (rx in roadGrid) {
            for (rz in roadGrid) {
                if (distSqToCam(rx, rz) > 170f * 170f) continue
                val isWarmSodium = ((rx + rz).toInt() % 96 == 0)
                val lr = if (isWarmSodium) 1.0f else 0.85f
                val lg = if (isWarmSodium) 0.80f else 0.92f
                val lb = if (isWarmSodium) 0.52f else 1.0f

                val lampX = rx + 7.2f
                val lampZ = rz + 7.2f
                drawMesh(
                    mesh = thrusterPodMesh,
                    textureId = textures.vehicleTex,
                    x = lampX, y = 3.2f, z = lampZ,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 0.42f, sy = 11.5f, sz = 0.42f,
                    r = 0.24f, g = 0.26f, b = 0.30f,
                    emissive = 0.04f
                )
                drawMesh(
                    mesh = boxMesh,
                    textureId = textures.vehicleTex,
                    x = lampX - 0.9f, y = 6.3f, z = lampZ,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 2.0f, sy = 0.20f, sz = 0.50f,
                    r = lr, g = lg, b = lb,
                    emissive = 0.45f + nightFactor * 1.45f
                )

                // Overhead highway signage gantries
                if (rx == 0f || rz == 0f) {
                    drawMesh(
                        mesh = boxMesh,
                        textureId = textures.vehicleTex,
                        x = rx, y = 9.5f, z = rz + 18f,
                        rx = 0f, ry = 0f, rz = 0f,
                        sx = 15.5f, sy = 0.55f, sz = 0.75f,
                        r = 0.25f, g = 0.27f, b = 0.30f,
                        emissive = 0.05f
                    )
                    drawMesh(
                        mesh = quadMesh,
                        textureId = if (isWarmSodium) textures.billboardTex else textures.billboardAltTex,
                        x = rx, y = 9.5f, z = rz + 17.5f,
                        rx = 0f, ry = 0f, rz = 0f,
                        sx = 7.4f, sy = 2.3f, sz = 1f,
                        r = 1f, g = 1f, b = 1f,
                        emissive = 0.40f + nightFactor * 0.55f
                    )
                }
            }
        }
    }

    private fun drawStreetFurniture() {
        val roadGrid = listOf(-96f, -48f, 0f, 48f, 96f)
        for (rx in roadGrid) {
            for (rz in roadGrid) {
                if (distSqToCam(rx, rz) > 110f * 110f) continue
                // Traffic signal stanchion on opposite corner from streetlamp
                val sigX = rx - 7.4f
                val sigZ = rz - 7.4f
                setMaterial(roughness = 0.38f, metallic = 0.72f, damageWear = 0.1f)
                drawMesh(thrusterPodMesh, textures.vehicleTex, sigX, 2.3f, sigZ, 0f, 0f, 0f, 0.32f, 8.2f, 0.32f, 0.22f, 0.24f, 0.26f, 0.03f)
                drawMesh(boxMesh, textures.vehicleTex, sigX, 4.4f, sigZ, 0f, 0f, 0f, 0.34f, 0.95f, 0.34f, 0.12f, 0.13f, 0.15f, 0.04f)
                val greenActive = ((animTime * 0.25f + (rx + rz) * 0.01f).toInt() % 2 == 0)
                drawMesh(
                    mesh = boxMesh,
                    textureId = textures.vehicleTex,
                    x = sigX, y = if (greenActive) 4.15f else 4.65f, z = sigZ + 0.16f,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 0.16f, sy = 0.16f, sz = 0.08f,
                    r = if (greenActive) 0.16f else 0.98f,
                    g = if (greenActive) 0.92f else 0.20f,
                    b = if (greenActive) 0.42f else 0.14f,
                    emissive = 1.6f
                )

                // Weathered timber & cast-iron sidewalk bench
                setMaterial(roughness = 0.78f, metallic = 0.12f, damageWear = 0.2f)
                val bx = rx + 8.6f
                val bz = rz + 12.2f
                drawMesh(boxMesh, textures.barkTex, bx, 0.46f, bz, 0f, 0f, 0f, 0.65f, 0.12f, 1.85f, 0.68f, 0.48f, 0.34f, 0.02f)
                drawMesh(boxMesh, textures.barkTex, bx + 0.26f, 0.78f, bz, 0f, 0f, -10f, 0.10f, 0.52f, 1.85f, 0.64f, 0.44f, 0.30f, 0.02f)
                drawMesh(boxMesh, textures.vehicleTex, bx, 0.22f, bz - 0.72f, 0f, 0f, 0f, 0.52f, 0.44f, 0.10f, 0.16f, 0.18f, 0.20f, 0.02f)
                drawMesh(boxMesh, textures.vehicleTex, bx, 0.22f, bz + 0.72f, 0f, 0f, 0f, 0.52f, 0.44f, 0.10f, 0.16f, 0.18f, 0.20f, 0.02f)
            }
        }
    }

    private fun drawStreetVegetation() {
        val roadGrid = listOf(-96f, -48f, 0f, 48f, 96f)
        for (rx in roadGrid) {
            for (rz in roadGrid) {
                if (distSqToCam(rx, rz) > 135f * 135f) continue
                // Roadside boulevard palm trees on corner planter pads
                val tx = rx - 8.4f
                val tz = rz + 12.5f
                val sway = sin(animTime * 1.4f + tx * 0.2f + tz * 0.15f) * 2.4f

                // Concrete planter curb
                setMaterial(roughness = 0.85f, metallic = 0.04f, damageWear = 0f)
                drawMesh(boxMesh, textures.barkTex, tx, 0.22f, tz, 0f, 0f, 0f, 1.6f, 0.44f, 1.6f, 0.42f, 0.42f, 0.40f, 0.02f)

                // Segmented curving palm trunk
                setMaterial(roughness = 0.88f, metallic = 0.02f, damageWear = 0f)
                drawMesh(thrusterPodMesh, textures.barkTex, tx, 2.2f, tz, sway * 0.4f, 0f, 2f, 0.65f, 7.6f, 0.65f, 0.66f, 0.54f, 0.42f, 0.01f)
                drawMesh(thrusterPodMesh, textures.barkTex, tx + 0.16f, 5.4f, tz, sway * 0.7f, 0f, 5f, 0.48f, 6.4f, 0.48f, 0.62f, 0.50f, 0.38f, 0.01f)

                // Layered palm crown fronds
                setMaterial(roughness = 0.62f, metallic = 0.04f, damageWear = 0f)
                for (frond in 0 until 5) {
                    val fYaw = frond * 72f + (rx + rz) * 0.5f
                    drawMesh(
                        mesh = quadMesh,
                        textureId = textures.foliageTex,
                        x = tx + 0.28f, y = 7.25f, z = tz,
                        rx = -62f + sway, ry = fYaw, rz = 0f,
                        sx = 3.2f, sy = 4.6f, sz = 1f,
                        r = 0.72f, g = 0.86f, b = 0.64f,
                        emissive = 0.04f
                    )
                }
            }
        }
    }

    private fun drawStreetKiosks(nightFactor: Float) {
        for (k in simulation.streetKiosks) {
            if (distSqToCam(k.x, k.z) > 165f * 165f) continue
            setMaterial(roughness = 0.62f, metallic = 0.15f, damageWear = 0.08f)
            drawMesh(
                mesh = boxMesh,
                textureId = textures.storefrontTex,
                x = k.x, y = k.height * 0.45f, z = k.z,
                rx = 0f, ry = k.yaw, rz = 0f,
                sx = k.width, sy = k.height * 0.9f, sz = k.depth,
                r = 0.96f, g = 0.94f, b = 0.92f,
                emissive = 0.22f + nightFactor * 0.45f
            )
            setMaterial(roughness = 0.38f, metallic = 0.45f, damageWear = 0f)
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = k.x, y = k.height + 0.15f, z = k.z,
                rx = 0f, ry = k.yaw, rz = 0f,
                sx = k.width + 0.8f, sy = 0.28f, sz = k.depth + 1.1f,
                r = 0.35f + k.accentR * 0.45f,
                g = 0.35f + k.accentG * 0.45f,
                b = 0.35f + k.accentB * 0.45f,
                emissive = 0.25f + nightFactor * 0.55f
            )
        }
    }

    private fun drawSkybridges() {
        setMaterial(roughness = 0.38f, metallic = 0.68f, damageWear = 0f)
        for (sb in simulation.skybridges) {
            val sx = if (sb.rotatedZ) sb.width else sb.length
            val sz = if (sb.rotatedZ) sb.length else sb.width
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = sb.x, y = sb.y, z = sb.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = sx, sy = 1.5f, sz = sz,
                r = 0.32f, g = 0.35f, b = 0.40f,
                emissive = 0.08f
            )
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = sb.x, y = sb.y + 0.85f, z = sb.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = sx + 0.3f, sy = 0.26f, sz = sz + 0.3f,
                r = 0.45f + sb.accentR * 0.35f,
                g = 0.45f + sb.accentG * 0.35f,
                b = 0.45f + sb.accentB * 0.35f,
                emissive = 0.28f
            )
        }
    }

    private fun drawHovercarOpaque(
        bodyStyle: VehicleBodyStyle,
        x: Float, y: Float, z: Float,
        yaw: Float, pitch: Float, roll: Float,
        bodyR: Float, bodyG: Float, bodyB: Float,
        neonR: Float, neonG: Float, neonB: Float,
        isBoosting: Boolean,
        isHovering: Boolean,
        damageWear: Float,
        nightFactor: Float
    ) {
        val hoverOffset = if (isHovering) sin(animTime * 5.2f) * 0.07f else 0f
        val cy = y + hoverOffset

        val (chassisMesh, canopyMesh) = when (bodyStyle) {
            VehicleBodyStyle.SPORTS_COUPE -> carChassisMesh to carCanopyMesh
            VehicleBodyStyle.EXECUTIVE_SEDAN -> sedanChassisMesh to sedanCanopyMesh
            VehicleBodyStyle.CYBER_TRUCK_SUV -> truckChassisMesh to truckCanopyMesh
            VehicleBodyStyle.STEALTH_INTERCEPTOR -> stealthChassisMesh to stealthCanopyMesh
        }

        // Automotive clear-coat metallic paint + subtle hull dirt/damage wear
        setMaterial(roughness = 0.16f, metallic = 0.85f, damageWear = damageWear)
        drawMeshTransformed(
            chassisMesh, textures.vehicleTex, x, cy, z, yaw, pitch, roll,
            1f, 1f, 1f,
            (bodyR * 2.2f).coerceIn(0.14f, 0.88f),
            (bodyG * 2.2f).coerceIn(0.14f, 0.88f),
            (bodyB * 2.2f).coerceIn(0.14f, 0.88f),
            0.03f
        )

        // Tinted automotive glass canopy with high sky/cityscape clearcoat reflections
        setMaterial(roughness = 0.05f, metallic = 0.34f, damageWear = damageWear * 0.35f)
        drawMeshTransformed(canopyMesh, textures.vehicleTex, x, cy, z, yaw, pitch, roll, 1f, 1f, 1f, 0.11f, 0.15f, 0.21f, 0.06f)

        val yawRad = Math.toRadians(yaw.toDouble())
        val sinY = sin(yawRad).toFloat()
        val cosY = cos(yawRad).toFloat()

        // Length adjustments by vehicle silhouette
        val noseZ = when (bodyStyle) {
            VehicleBodyStyle.EXECUTIVE_SEDAN -> 2.66f
            VehicleBodyStyle.CYBER_TRUCK_SUV -> 2.58f
            VehicleBodyStyle.STEALTH_INTERCEPTOR -> 2.40f
            VehicleBodyStyle.SPORTS_COUPE -> 2.34f
        }
        val rearZ = when (bodyStyle) {
            VehicleBodyStyle.EXECUTIVE_SEDAN -> -2.56f
            VehicleBodyStyle.CYBER_TRUCK_SUV -> -2.46f
            VehicleBodyStyle.STEALTH_INTERCEPTOR -> -2.16f
            VehicleBodyStyle.SPORTS_COUPE -> -2.22f
        }
        val trimY = if (bodyStyle == VehicleBodyStyle.CYBER_TRUCK_SUV) 0.10f else -0.18f

        // Subtle metallic rocker accent stripe
        setMaterial(roughness = 0.25f, metallic = 0.8f, damageWear = 0f)
        for (side in listOf(-1.22f, 1.22f)) {
            val sx = x + side * cosY
            val sz = z - side * sinY
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = sx, y = cy + trimY, z = sz,
                rx = 0f, ry = yaw, rz = 0f,
                sx = 0.06f, sy = 0.07f, sz = 3.0f,
                r = neonR * 0.72f, g = neonG * 0.72f, b = neonB * 0.72f,
                emissive = 0.35f + nightFactor * 0.45f
            )
        }

        // Realistic warm xenon headlights
        val headlightEmissive = if (isHovering) 1.85f + nightFactor * 0.55f else 0.18f
        for (side in listOf(-0.66f, 0.66f)) {
            val hx = x + side * cosY + noseZ * sinY
            val hz = z - side * sinY + noseZ * cosY
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = hx, y = cy - 0.02f, z = hz,
                rx = 0f, ry = yaw, rz = 0f,
                sx = 0.36f, sy = 0.12f, sz = 0.14f,
                r = 1.0f, g = 0.94f, b = 0.84f,
                emissive = headlightEmissive
            )
        }

        // Realistic crimson taillight bar
        val rxPos = x + rearZ * sinY
        val rzPos = z + rearZ * cosY
        drawMesh(
            mesh = boxMesh,
            textureId = textures.vehicleTex,
            x = rxPos, y = cy + 0.18f, z = rzPos,
            rx = 0f, ry = yaw, rz = 0f,
            sx = 1.92f, sy = 0.12f, sz = 0.12f,
            r = 0.96f, g = 0.08f, b = 0.10f,
            emissive = if (isHovering) 1.75f else 0.25f
        )

        // 4 Hover-turbine housings
        setMaterial(roughness = 0.32f, metallic = 0.74f, damageWear = damageWear * 0.5f)
        val podOffsets = listOf(
            Triple(-1.20f, -0.08f, 1.38f),
            Triple(1.20f, -0.08f, 1.38f),
            Triple(-1.24f, -0.05f, -1.42f),
            Triple(1.24f, -0.05f, -1.42f)
        )
        for ((ox, oy, oz) in podOffsets) {
            val wx = x + ox * cosY + oz * sinY
            val wz = z - ox * sinY + oz * cosY
            drawMesh(
                mesh = thrusterPodMesh,
                textureId = textures.vehicleTex,
                x = wx, y = cy + oy, z = wz,
                rx = if (isBoosting) 68f else 18f, ry = yaw, rz = 0f,
                sx = 1f, sy = 1f, sz = 1f,
                r = 0.22f, g = 0.24f, b = 0.28f,
                emissive = 0.04f
            )
        }
    }

    private fun drawArticulatedPlayer() {
        val px = simulation.playerX
        val py = simulation.playerY
        val pz = simulation.playerZ
        val yaw = simulation.playerYaw
        val swing = sin(simulation.walkCycle) * 32f

        val yawRad = Math.toRadians(yaw.toDouble())
        val rightX = cos(yawRad).toFloat()
        val rightZ = -sin(yawRad).toFloat()
        val fwdX = sin(yawRad).toFloat()
        val fwdZ = cos(yawRad).toFloat()

        // Dark tactical denim trousers & boots
        drawMesh(limbMesh, textures.playerTex, px - rightX * 0.16f, py + 0.42f, pz - rightZ * 0.16f, swing, yaw, 0f, 1f, 0.84f, 1f, 0.22f, 0.25f, 0.30f, 0.02f)
        drawMesh(limbMesh, textures.playerTex, px + rightX * 0.16f, py + 0.42f, pz + rightZ * 0.16f, -swing, yaw, 0f, 1f, 0.84f, 1f, 0.22f, 0.25f, 0.30f, 0.02f)

        // Tailored leather street jacket & shoulders
        drawMesh(chamferedTowerMesh, textures.playerTex, px, py + 1.18f, pz, 0f, yaw, 0f, 0.60f, 0.72f, 0.36f, 0.32f, 0.24f, 0.20f, 0.04f)
        drawMesh(chamferedTowerMesh, textures.playerTex, px - rightX * 0.38f, py + 1.42f, pz - rightZ * 0.38f, 0f, yaw, 14f, 0.24f, 0.17f, 0.28f, 0.28f, 0.21f, 0.18f, 0.03f)
        drawMesh(chamferedTowerMesh, textures.playerTex, px + rightX * 0.38f, py + 1.42f, pz + rightZ * 0.38f, 0f, yaw, -14f, 0.24f, 0.17f, 0.28f, 0.28f, 0.21f, 0.18f, 0.03f)

        // Tactical backpack + subtle comm link LED
        drawMesh(boxMesh, textures.playerTex, px - fwdX * 0.22f, py + 1.24f, pz - fwdZ * 0.22f, 0f, yaw, 0f, 0.30f, 0.44f, 0.15f, 0.18f, 0.20f, 0.22f, 0.03f)

        // Articulated Arms + Matte Steel Sidearm
        drawMesh(limbMesh, textures.playerTex, px - rightX * 0.44f, py + 1.14f, pz - rightZ * 0.44f, -swing, yaw, 0f, 0.85f, 0.64f, 0.85f, 0.32f, 0.24f, 0.20f, 0.02f)
        drawMesh(limbMesh, textures.playerTex, px + rightX * 0.44f, py + 1.14f, pz + rightZ * 0.44f, swing * 0.4f - 20f, yaw, 0f, 0.85f, 0.64f, 0.85f, 0.32f, 0.24f, 0.20f, 0.02f)
        drawMesh(boxMesh, textures.vehicleTex, px + rightX * 0.44f + fwdX * 0.34f, py + 1.04f, pz + rightZ * 0.44f + fwdZ * 0.34f, 0f, yaw, 0f, 0.08f, 0.12f, 0.34f, 0.18f, 0.20f, 0.22f, 0.04f)

        // Natural head, short hair crown & understated sunglasses
        drawMesh(chamferedTowerMesh, textures.npcOutfitTex, px, py + 1.72f, pz, 0f, yaw, 0f, 0.31f, 0.32f, 0.33f, 0.78f, 0.60f, 0.49f, 0.02f)
        drawMesh(boxMesh, textures.barkTex, px, py + 1.87f, pz - fwdZ * 0.02f, 0f, yaw, 0f, 0.32f, 0.10f, 0.34f, 0.16f, 0.13f, 0.11f, 0.01f)
        drawMesh(boxMesh, textures.vehicleTex, px + fwdX * 0.15f, py + 1.74f, pz + fwdZ * 0.15f, 0f, yaw, 0f, 0.26f, 0.07f, 0.10f, 0.08f, 0.09f, 0.11f, 0.05f)
    }

    private fun drawStreetNpcs() {
        for (npc in simulation.npcs) {
            if (distSqToCam(npc.x, npc.z) > 115f * 115f) continue

            val swing = if (npc.isStationary) sin(npc.walkCycle) * 5f else sin(npc.walkCycle) * 29f
            val panicking = npc.fleeTimer > 0f
            val armRaise = if (panicking) -125f else swing

            val yawRad = Math.toRadians(npc.yaw.toDouble())
            val rightX = cos(yawRad).toFloat()
            val rightZ = -sin(yawRad).toFloat()
            val fwdX = sin(yawRad).toFloat()
            val fwdZ = cos(yawRad).toFloat()

            val px = npc.x
            val py = npc.y
            val pz = npc.z
            val yaw = npc.yaw

            // Natural grounded clothing saturation (avoid neon-plastic NPC coats)
            val coatR = 0.18f + npc.jacketR * 0.45f
            val coatG = 0.19f + npc.jacketG * 0.45f
            val coatB = 0.20f + npc.jacketB * 0.45f

            // Jeans / Slacks
            drawMesh(limbMesh, textures.npcOutfitTex, px - rightX * 0.14f, py + 0.40f, pz - rightZ * 0.14f, swing, yaw, 0f, 0.9f, 0.80f, 0.9f, 0.20f, 0.24f, 0.30f, 0.02f)
            drawMesh(limbMesh, textures.npcOutfitTex, px + rightX * 0.14f, py + 0.40f, pz + rightZ * 0.14f, -swing, yaw, 0f, 0.9f, 0.80f, 0.9f, 0.20f, 0.24f, 0.30f, 0.02f)

            // Jacket Torso + Arms
            drawMesh(chamferedTowerMesh, textures.npcOutfitTex, px, py + 1.12f, pz, 0f, yaw, 0f, 0.54f, 0.68f, 0.34f, coatR, coatG, coatB, 0.03f)
            drawMesh(limbMesh, textures.npcOutfitTex, px - rightX * 0.38f, py + 1.10f, pz - rightZ * 0.38f, -armRaise, yaw, 0f, 0.78f, 0.60f, 0.78f, coatR * 0.92f, coatG * 0.92f, coatB * 0.92f, 0.02f)
            drawMesh(limbMesh, textures.npcOutfitTex, px + rightX * 0.38f, py + 1.10f, pz + rightZ * 0.38f, armRaise, yaw, 0f, 0.78f, 0.60f, 0.78f, coatR * 0.92f, coatG * 0.92f, coatB * 0.92f, 0.02f)

            // Diverse natural skin tone + hair + facial shade/glasses
            val skinPalette = npc.id % 4
            val (skinR, skinG, skinB) = when (skinPalette) {
                0 -> Triple(0.84f, 0.68f, 0.56f)
                1 -> Triple(0.68f, 0.50f, 0.38f)
                2 -> Triple(0.48f, 0.34f, 0.26f)
                else -> Triple(0.76f, 0.58f, 0.45f)
            }
            drawMesh(chamferedTowerMesh, textures.npcOutfitTex, px, py + 1.64f, pz, 0f, yaw, 0f, 0.29f, 0.30f, 0.31f, skinR, skinG, skinB, 0.02f)
            drawMesh(boxMesh, textures.barkTex, px, py + 1.79f, pz - fwdZ * 0.02f, 0f, yaw, 0f, 0.30f, 0.09f, 0.32f, 0.14f + (npc.id % 3) * 0.08f, 0.11f + (npc.id % 2) * 0.05f, 0.09f, 0.01f)

            val isCyberUnit = npc.archetype == NpcArchetype.CORP_SECURITY || npc.archetype == NpcArchetype.NETRUNNER
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = px + fwdX * 0.13f, y = py + 1.66f, z = pz + fwdZ * 0.13f,
                rx = 0f, ry = yaw, rz = 0f,
                sx = 0.24f, sy = 0.06f, sz = 0.10f,
                r = if (isCyberUnit) npc.visorR * 0.55f else 0.09f,
                g = if (isCyberUnit) npc.visorG * 0.55f else 0.09f,
                b = if (isCyberUnit) npc.visorB * 0.55f else 0.10f,
                emissive = if (isCyberUnit) 0.45f else 0.02f
            )
        }
    }

    private fun drawDroneOpaque(x: Float, y: Float, z: Float, yaw: Float) {
        val bob = sin(animTime * 6f + x) * 0.20f
        drawMesh(droneFuselageMesh, textures.vehicleTex, x, y + bob, z, 0f, yaw, 0f, 1.3f, 1.3f, 1.3f, 0.22f, 0.24f, 0.27f, 0.04f)
        drawMesh(boxMesh, textures.vehicleTex, x, y + bob, z, 0f, yaw, 0f, 0.52f, 0.14f, 0.52f, 0.96f, 0.14f, 0.18f, 1.5f)
    }

    private fun drawAdditiveBloomPass(dt: Float, atmo: AtmosphereState) {
        GLES30.glDepthMask(false)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glUniform1i(shader.uSurfaceMode, 3)

        val lampIntensity = 0.25f + atmo.nightFactor * 0.65f + atmo.rainWetness * 0.15f

        // 1. Subtle wet-asphalt streetlamp glare & cone
        val roadGrid = listOf(-96f, -48f, 0f, 48f, 96f)
        for (rx in roadGrid) {
            for (rz in roadGrid) {
                if (distSqToCam(rx, rz) > 145f * 145f) continue
                val isWarmSodium = ((rx + rz).toInt() % 96 == 0)
                val lr = if (isWarmSodium) 1.0f else 0.85f
                val lg = if (isWarmSodium) 0.78f else 0.92f
                val lb = if (isWarmSodium) 0.46f else 1.0f
                drawMesh(
                    mesh = quadMesh,
                    textureId = textures.glowTex,
                    x = rx + 5.7f, y = 0.08f, z = rz + 7.2f,
                    rx = -90f, ry = 0f, rz = 0f,
                    sx = 11.5f, sy = 11.5f, sz = 1f,
                    r = lr, g = lg, b = lb,
                    emissive = 0.85f,
                    alpha = 0.26f * lampIntensity
                )
                if (distSqToCam(rx, rz) < 95f * 95f && atmo.nightFactor > 0.2f) {
                    drawMesh(
                        mesh = quadMesh,
                        textureId = textures.beamTex,
                        x = rx + 5.7f, y = 3.2f, z = rz + 7.2f,
                        rx = 0f, ry = simulation.camYaw, rz = 0f,
                        sx = 4.2f, sy = 6.0f, sz = 1f,
                        r = lr, g = lg, b = lb,
                        emissive = 0.75f,
                        alpha = 0.14f * atmo.nightFactor
                    )
                }
            }
        }

        // Interactive NPC disposition marker rings (subtle so street stays realistic)
        for (npc in simulation.npcs) {
            if (distSqToCam(npc.x, npc.z) > 42f * 42f) continue
            if (npc.disposition == NpcDisposition.NEUTRAL && distSqToCam(npc.x, npc.z) > 18f * 18f) continue
            val (gr, gg, gb) = when (npc.disposition) {
                NpcDisposition.FRIENDLY -> Triple(0.18f, 0.92f, 0.56f)
                NpcDisposition.HOSTILE -> Triple(0.98f, 0.22f, 0.22f)
                NpcDisposition.NEUTRAL -> Triple(0.75f, 0.82f, 0.90f)
            }
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = npc.x, y = 0.06f, z = npc.z,
                rx = -90f, ry = 0f, rz = 0f,
                sx = 1.6f, sy = 1.6f, sz = 1f,
                r = gr, g = gg, b = gb,
                emissive = 0.9f,
                alpha = if (npc.disposition == NpcDisposition.NEUTRAL) 0.16f else 0.34f
            )
        }

        // 2. Vehicle warm projector headlight cones & hover thrusters
        val vt = simulation.activeVehicleType
        drawHovercarBloom(
            x = simulation.carX, y = simulation.carY, z = simulation.carZ,
            yaw = simulation.carYaw,
            neonR = vt.neonColorRgb[0], neonG = vt.neonColorRgb[1], neonB = vt.neonColorRgb[2],
            isBoosting = simulation.inVehicle && simulation.input.boosting,
            isHovering = simulation.inVehicle,
            nightFactor = atmo.nightFactor
        )
        for (car in simulation.trafficCars) {
            if (distSqToCam(car.x, car.z) > 165f * 165f) continue
            drawHovercarBloom(
                x = car.x, y = car.y, z = car.z,
                yaw = car.yaw,
                neonR = car.neonR, neonG = car.neonG, neonB = car.neonB,
                isBoosting = false,
                isHovering = !car.isParked,
                nightFactor = atmo.nightFactor
            )
        }

        // 3. Drone searchlight cones
        for (d in simulation.drones) {
            drawMesh(
                mesh = quadMesh,
                textureId = textures.beamTex,
                x = d.x, y = d.y - 6f, z = d.z,
                rx = 0f, ry = d.yaw, rz = 0f,
                sx = 4.2f, sy = 12f, sz = 1f,
                r = 0.98f, g = 0.25f, b = 0.25f,
                emissive = 1.15f,
                alpha = 0.30f
            )
        }

        // 4. Projectiles & Crash Sparks
        for (p in simulation.projectiles) {
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = p.x, y = p.y, z = p.z,
                rx = 0f, ry = simulation.camYaw, rz = 0f,
                sx = 1.35f, sy = 1.35f, sz = 1f,
                r = p.r, g = p.g, b = p.b,
                emissive = 1.8f,
                alpha = 0.88f
            )
        }
        for (s in simulation.sparks) {
            drawMesh(
                mesh = quadMesh,
                textureId = textures.glowTex,
                x = s.x, y = s.y, z = s.z,
                rx = 0f, ry = simulation.camYaw, rz = 0f,
                sx = 0.90f, sy = 0.90f, sz = 1f,
                r = s.r, g = s.g, b = s.b,
                emissive = 2.0f,
                alpha = 0.82f
            )
        }

        // 5. Active Mission Objective Pillar
        simulation.activeBeacon?.let { b ->
            val pulse = 0.88f + 0.18f * sin(animTime * 4f)
            drawMesh(
                mesh = beaconMesh,
                textureId = textures.vehicleTex,
                x = b.x, y = b.y + 65f, z = b.z,
                rx = 0f, ry = animTime * 36f, rz = 0f,
                sx = b.radius * 0.30f * pulse, sy = 1f, sz = b.radius * 0.30f * pulse,
                r = b.r, g = b.g, b = b.b,
                emissive = 1.4f,
                alpha = 0.25f
            )
        }

        // 6. Realistic Atmospheric Rain Streaks during wet weather
        if (atmo.rainWetness > 0.20f) {
            val rainAlpha = (atmo.rainWetness - 0.15f).coerceIn(0f, 0.55f) * 0.52f
            for (drop in rainDrops) {
                drop.oy -= drop.speed * dt
                if (drop.oy < 0f) drop.oy += 18f
                val wx = simulation.playerX + drop.ox
                val wy = simulation.playerY + drop.oy
                val wz = simulation.playerZ + drop.oz
                drawMesh(
                    mesh = boxMesh,
                    textureId = textures.vehicleTex,
                    x = wx, y = wy, z = wz,
                    rx = 0f, ry = simulation.camYaw, rz = 6f,
                    sx = 0.02f, sy = 0.85f, sz = 0.02f,
                    r = 0.72f, g = 0.78f, b = 0.86f,
                    emissive = 0.75f,
                    alpha = rainAlpha
                )
            }
        }

        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(true)
        GLES30.glUniform1i(shader.uSurfaceMode, 0)
    }

    private fun drawHovercarBloom(
        x: Float, y: Float, z: Float,
        yaw: Float,
        neonR: Float, neonG: Float, neonB: Float,
        isBoosting: Boolean,
        isHovering: Boolean,
        nightFactor: Float
    ) {
        val hoverOffset = if (isHovering) sin(animTime * 5.2f) * 0.07f else 0f
        val cy = y + hoverOffset
        val yawRad = Math.toRadians(yaw.toDouble())
        val sinY = sin(yawRad).toFloat()
        val cosY = cos(yawRad).toFloat()

        // Forward volumetric warm headlight cones
        if (isHovering) {
            for (side in listOf(-0.66f, 0.66f)) {
                val gx = x + side * cosY + 6.0f * sinY
                val gz = z - side * sinY + 6.0f * cosY
                drawMesh(
                    mesh = quadMesh,
                    textureId = textures.beamTex,
                    x = gx, y = cy - 0.25f, z = gz,
                    rx = -90f, ry = yaw, rz = 0f,
                    sx = 2.6f, sy = 7.8f, sz = 1f,
                    r = 1.0f, g = 0.94f, b = 0.82f,
                    emissive = 1.1f,
                    alpha = 0.16f + nightFactor * 0.24f
                )
            }
        }

        // 4 Hover-turbine exhaust plumes
        val podOffsets = listOf(
            Triple(-1.20f, -0.08f, 1.38f),
            Triple(1.20f, -0.08f, 1.38f),
            Triple(-1.24f, -0.05f, -1.42f),
            Triple(1.24f, -0.05f, -1.42f)
        )
        val flameScale = if (isBoosting) 1.95f else if (isHovering) 0.95f else 0.20f
        for ((ox, oy, oz) in podOffsets) {
            val wx = x + ox * cosY + oz * sinY
            val wz = z - ox * sinY + oz * cosY
            drawMesh(
                mesh = exhaustConeMesh,
                textureId = textures.vehicleTex,
                x = wx, y = cy + oy - 0.45f, z = wz,
                rx = if (isBoosting) 68f else 18f, ry = yaw, rz = 0f,
                sx = 0.95f, sy = flameScale, sz = 0.95f,
                r = if (isBoosting) neonR else 0.85f,
                g = if (isBoosting) neonG else 0.90f,
                b = if (isBoosting) neonB else 1.0f,
                emissive = 1.45f,
                alpha = if (isHovering) 0.62f else 0.18f
            )
        }
    }

    private fun setMaterial(roughness: Float, metallic: Float, damageWear: Float) {
        GLES30.glUniform1f(shader.uRoughness, roughness)
        GLES30.glUniform1f(shader.uMetallic, metallic)
        GLES30.glUniform1f(shader.uDamageWear, damageWear)
    }

    private fun drawMeshTransformed(
        mesh: GlMesh,
        textureId: Int,
        x: Float, y: Float, z: Float,
        yaw: Float, pitch: Float, roll: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float,
        alpha: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, roll, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        commitAndDraw(mesh, textureId, r, g, b, emissive, 1f, 1f, alpha)
    }

    private fun drawMesh(
        mesh: GlMesh,
        textureId: Int,
        x: Float, y: Float, z: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float,
        uvX: Float = 1f,
        uvY: Float = 1f,
        alpha: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        commitAndDraw(mesh, textureId, r, g, b, emissive, uvX, uvY, alpha)
    }

    private fun commitAndDraw(
        mesh: GlMesh,
        textureId: Int,
        r: Float, g: Float, b: Float,
        emissive: Float,
        uvX: Float, uvY: Float,
        alpha: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uMvp, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(shader.uModel, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(shader.uTintColor, r, g, b)
        GLES30.glUniform1f(shader.uEmissive, emissive)
        GLES30.glUniform2f(shader.uUvScale, uvX, uvY)
        GLES30.glUniform1f(shader.uAlpha, alpha)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(shader.uTexture, 0)

        mesh.draw()
    }

    private fun distSqToCam(x: Float, z: Float): Float {
        val dx = x - simulation.camPosX
        val dz = z - simulation.camPosZ
        return dx * dx + dz * dz
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
