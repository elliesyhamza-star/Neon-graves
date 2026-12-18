package com.example.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.CityWorldData
import com.example.game.HudSnapshot
import com.example.game.WorldSimulation
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class CyberpunkRenderer(
    val simulation: WorldSimulation,
    private val onHudSnapshot: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shader: LitShaderProgram
    private val textures = TextureAtlas()

    private lateinit var groundMesh: GlMesh
    private lateinit var boxMesh: GlMesh
    private lateinit var quadMesh: GlMesh
    private lateinit var carChassisMesh: GlMesh
    private lateinit var carCanopyMesh: GlMesh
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
    private var animTime = 0f
    private var aspectRatio = 16f / 9f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.03f, 0.035f, 0.08f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        shader = LitShaderProgram()
        textures.initAll()

        groundMesh = MeshBuilder.createTexturedGround(CityWorldData.WORLD_HALF_EXTENT + 40f, 48f)
        boxMesh = MeshBuilder.createUnitBox()
        quadMesh = MeshBuilder.createQuad()
        carChassisMesh = MeshBuilder.createHovercarChassis()
        carCanopyMesh = MeshBuilder.createHovercarCanopy()
        thrusterPodMesh = MeshBuilder.createCylinder(0.24f, 0.28f, 0.55f, 8)
        exhaustConeMesh = MeshBuilder.createCylinder(0.20f, 0.02f, 0.85f, 8)
        skyDomeMesh = MeshBuilder.createSkyDome(380f)
        beaconMesh = MeshBuilder.createCylinder(1.2f, 1.2f, 120f, 12)

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        animTime += dt

        val hud = simulation.update(dt)
        if (hud != null) {
            onHudSnapshot(hud)
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        Matrix.perspectiveM(projMatrix, 0, simulation.currentFov, aspectRatio, 0.4f, 520f)
        val lookY = if (simulation.inVehicle) simulation.carY + 0.6f else simulation.playerY + 1.4f
        Matrix.setLookAtM(
            viewMatrix, 0,
            simulation.camPosX, simulation.camPosY, simulation.camPosZ,
            simulation.playerX, lookY, simulation.playerZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUseProgram(shader.programId)
        GLES30.glUniform3f(shader.uCameraPos, simulation.camPosX, simulation.camPosY, simulation.camPosZ)
        GLES30.glUniform3f(shader.uFogColor, 0.055f, 0.045f, 0.12f)
        GLES30.glUniform1f(shader.uFogDensity, 0.0044f)

        // 1. Sky Dome
        drawSkyDome()

        // 2. Wet Cyberpunk Ground Grid
        drawMesh(
            mesh = groundMesh,
            textureId = textures.roadTex,
            x = 0f, y = 0f, z = 0f,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 1f, sy = 1f, sz = 1f,
            r = 1f, g = 1f, b = 1f,
            emissive = 0.25f,
            uvX = 1f, uvY = 1f
        )

        // 3. Skyscrapers, Spires & Holographic Billboards
        drawCityBuildings()

        // 4. Skybridges
        for (sb in simulation.skybridges) {
            val sx = if (sb.rotatedZ) sb.width else sb.length
            val sz = if (sb.rotatedZ) sb.length else sb.width
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = sb.x, y = sb.y, z = sb.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = sx, sy = 1.4f, sz = sz,
                r = 0.25f, g = 0.28f, b = 0.38f,
                emissive = 0.2f
            )
            // Neon trim along skybridge
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = sb.x, y = sb.y + 0.8f, z = sb.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = sx + 0.2f, sy = 0.25f, sz = sz + 0.2f,
                r = sb.accentR, g = sb.accentG, b = sb.accentB,
                emissive = 1.3f
            )
        }

        // 5. Flying Traffic Hovercars & Parked Cars
        for (car in simulation.trafficCars) {
            if (distSqToCam(car.x, car.z) > 220f * 220f) continue
            drawHovercar(
                x = car.x, y = car.y, z = car.z,
                yaw = car.yaw, pitch = 0f, roll = 0f,
                bodyR = car.bodyR, bodyG = car.bodyG, bodyB = car.bodyB,
                neonR = car.neonR, neonG = car.neonG, neonB = car.neonB,
                isBoosting = false,
                isHovering = !car.isParked
            )
        }

        // 6. Player's Personal Hovercar (if not inside, draw parked/hovering at carX/carY/carZ)
        val vt = simulation.activeVehicleType
        drawHovercar(
            x = simulation.carX, y = simulation.carY, z = simulation.carZ,
            yaw = simulation.carYaw, pitch = simulation.carPitch, roll = simulation.carRoll,
            bodyR = vt.primaryColorRgb[0], bodyG = vt.primaryColorRgb[1], bodyB = vt.primaryColorRgb[2],
            neonR = vt.neonColorRgb[0], neonG = vt.neonColorRgb[1], neonB = vt.neonColorRgb[2],
            isBoosting = simulation.inVehicle && simulation.input.boosting,
            isHovering = simulation.inVehicle
        )

        // 7. Articulated Player Character (when on foot)
        if (!simulation.inVehicle) {
            drawArticulatedPlayer()
        }

        // 8. NCPD Enforcer Drones
        for (d in simulation.drones) {
            drawDrone(d.x, d.y, d.z, d.yaw)
        }

        // 9. Spinning Collectible Data Shards
        for (c in simulation.collectibles) {
            if (c.collected) continue
            val bob = sin(animTime * 3.2f + c.id) * 0.35f
            drawMesh(
                mesh = boxMesh,
                textureId = textures.billboardTex,
                x = c.x, y = c.y + bob, z = c.z,
                rx = 35f, ry = animTime * 95f, rz = 25f,
                sx = 1.1f, sy = 1.1f, sz = 1.1f,
                r = 0f, g = 1f, b = 0.78f,
                emissive = 1.4f
            )
        }

        // 10. Projectiles (Plasma & Lasers)
        for (p in simulation.projectiles) {
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = p.x, y = p.y, z = p.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = 0.28f, sy = 0.28f, sz = 0.9f,
                r = p.r, g = p.g, b = p.b,
                emissive = 2.0f
            )
        }

        // 11. Active Story Mission Light Pillar Beacon
        simulation.activeBeacon?.let { b ->
            val pulse = 0.85f + 0.25f * sin(animTime * 4f)
            drawMesh(
                mesh = beaconMesh,
                textureId = textures.vehicleTex,
                x = b.x, y = b.y + 60f, z = b.z,
                rx = 0f, ry = animTime * 40f, rz = 0f,
                sx = b.radius * 0.35f * pulse, sy = 1f, sz = b.radius * 0.35f * pulse,
                r = b.r, g = b.g, b = b.b,
                emissive = 1.8f,
                alpha = 0.38f
            )
        }
    }

    private fun drawSkyDome() {
        GLES30.glDepthMask(false)
        GLES30.glUniform1f(shader.uFogDensity, 0.0f)
        drawMesh(
            mesh = skyDomeMesh,
            textureId = textures.skyTex,
            x = simulation.camPosX, y = -20f, z = simulation.camPosZ,
            rx = 0f, ry = 0f, rz = 0f,
            sx = 1f, sy = 1f, sz = 1f,
            r = 1f, g = 1f, b = 1f,
            emissive = 0.95f
        )
        GLES30.glUniform1f(shader.uFogDensity, 0.0044f)
        GLES30.glDepthMask(true)
    }

    private fun drawCityBuildings() {
        for (b in simulation.buildings) {
            if (distSqToCam(b.x, b.z) > 250f * 250f) continue
            val tex = textures.towerTextures[b.textureVariant % textures.towerTextures.size]

            // Main tower shaft
            val uvW = (b.width / 16f).coerceAtLeast(1f)
            val uvH = (b.height / 28f).coerceAtLeast(1f)
            drawMesh(
                mesh = boxMesh,
                textureId = tex,
                x = b.x, y = b.height * 0.5f, z = b.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = b.width, sy = b.height, sz = b.depth,
                r = 1f, g = 1f, b = 1f,
                emissive = 0.55f,
                uvX = uvW, uvY = uvH
            )

            // Glowing rooftop crown trim
            drawMesh(
                mesh = boxMesh,
                textureId = textures.vehicleTex,
                x = b.x, y = b.height + 0.35f, z = b.z,
                rx = 0f, ry = 0f, rz = 0f,
                sx = b.width * 0.92f, sy = 0.7f, sz = b.depth * 0.92f,
                r = b.accentR, g = b.accentG, b = b.accentB,
                emissive = 1.4f
            )

            // Corporate spire needle on tall skyscrapers
            if (b.hasSpire) {
                drawMesh(
                    mesh = thrusterPodMesh,
                    textureId = textures.vehicleTex,
                    x = b.x, y = b.height + 7.5f, z = b.z,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = 1.2f, sy = 26f, sz = 1.2f,
                    r = b.accentR, g = b.accentG, b = b.accentB,
                    emissive = 1.5f
                )
            }

            // Floating Holographic Billboard attached to facade
            if (b.hasBillboard) {
                drawMesh(
                    mesh = quadMesh,
                    textureId = textures.billboardTex,
                    x = b.x, y = b.billboardHeight, z = b.z + b.depth * 0.5f + 0.4f,
                    rx = 0f, ry = 0f, rz = 0f,
                    sx = (b.width * 0.72f).coerceAtLeast(8f), sy = 4.6f, sz = 1f,
                    r = 1f, g = 1f, b = 1f,
                    emissive = 1.2f
                )
            }
        }
    }

    private fun drawHovercar(
        x: Float, y: Float, z: Float,
        yaw: Float, pitch: Float, roll: Float,
        bodyR: Float, bodyG: Float, bodyB: Float,
        neonR: Float, neonG: Float, neonB: Float,
        isBoosting: Boolean,
        isHovering: Boolean
    ) {
        val hoverOffset = if (isHovering) sin(animTime * 5.2f) * 0.08f else 0f

        // Sculpted main hull
        drawMeshTransformed(carChassisMesh, textures.vehicleTex, x, y + hoverOffset, z, yaw, pitch, roll, 1f, 1f, 1f, bodyR * 2.2f, bodyG * 2.2f, bodyB * 2.2f, 0.15f)

        // Tinted cockpit canopy
        drawMeshTransformed(carCanopyMesh, textures.vehicleTex, x, y + hoverOffset, z, yaw, pitch, roll, 1f, 1f, 1f, 0.12f, 0.20f, 0.35f, 0.35f)

        // 4 Articulated VTOL thruster pods + glowing plasma jets
        val podOffsets = listOf(
            Triple(-1.18f, -0.08f, 1.38f),
            Triple(1.18f, -0.08f, 1.38f),
            Triple(-1.22f, -0.05f, -1.42f),
            Triple(1.22f, -0.05f, -1.42f)
        )
        val yawRad = Math.toRadians(yaw.toDouble())
        val sinY = sin(yawRad).toFloat()
        val cosY = cos(yawRad).toFloat()

        for ((ox, oy, oz) in podOffsets) {
            val wx = x + ox * cosY + oz * sinY
            val wz = z - ox * sinY + oz * cosY
            val wy = y + hoverOffset + oy

            drawMesh(
                mesh = thrusterPodMesh,
                textureId = textures.vehicleTex,
                x = wx, y = wy, z = wz,
                rx = if (isBoosting) 65f else 18f, ry = yaw, rz = 0f,
                sx = 1f, sy = 1f, sz = 1f,
                r = 0.22f, g = 0.24f, b = 0.32f,
                emissive = 0.2f
            )

            // Plasma exhaust cone
            val flameScale = if (isBoosting) 1.75f else if (isHovering) 1.0f else 0.35f
            drawMesh(
                mesh = exhaustConeMesh,
                textureId = textures.vehicleTex,
                x = wx, y = wy - 0.42f, z = wz,
                rx = if (isBoosting) 65f else 18f, ry = yaw, rz = 0f,
                sx = 1f, sy = flameScale, sz = 1f,
                r = neonR, g = neonG, b = neonB,
                emissive = 2.0f,
                alpha = 0.88f
            )
        }

        // Neon underglow bar
        drawMeshTransformed(
            boxMesh, textures.vehicleTex,
            x, y + hoverOffset - 0.35f, z,
            yaw, pitch, roll,
            1.7f, 0.08f, 3.8f,
            neonR, neonG, neonB,
            1.8f, alpha = 0.55f
        )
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

        // Left & Right Legs (pivoted stride)
        drawMesh(boxMesh, textures.playerTex, px - rightX * 0.16f, py + 0.42f, pz - rightZ * 0.16f, swing, yaw, 0f, 0.24f, 0.84f, 0.26f, 0.32f, 0.36f, 0.48f, 0.2f)
        drawMesh(boxMesh, textures.playerTex, px + rightX * 0.16f, py + 0.42f, pz + rightZ * 0.16f, -swing, yaw, 0f, 0.24f, 0.84f, 0.26f, 0.32f, 0.36f, 0.48f, 0.2f)

        // Armored Trench-Jacket Torso
        drawMesh(boxMesh, textures.playerTex, px, py + 1.18f, pz, 0f, yaw, 0f, 0.62f, 0.72f, 0.34f, 0.9f, 0.95f, 1.0f, 0.4f)

        // Dorsal Cyber-Pack with glowing cyan spine strip
        drawMesh(boxMesh, textures.vehicleTex, px - fwdX * 0.22f, py + 1.24f, pz - fwdZ * 0.22f, 0f, yaw, 0f, 0.32f, 0.46f, 0.16f, 0f, 0.94f, 1f, 1.5f)

        // Arms (opposite swing to legs)
        drawMesh(boxMesh, textures.playerTex, px - rightX * 0.44f, py + 1.14f, pz - rightZ * 0.44f, -swing, yaw, 0f, 0.20f, 0.64f, 0.22f, 0.35f, 0.38f, 0.52f, 0.25f)
        drawMesh(boxMesh, textures.playerTex, px + rightX * 0.44f, py + 1.14f, pz + rightZ * 0.44f, swing, yaw, 0f, 0.20f, 0.64f, 0.22f, 0.35f, 0.38f, 0.52f, 0.25f)

        // Head & Glowing Neon Visor
        drawMesh(boxMesh, textures.playerTex, px, py + 1.72f, pz, 0f, yaw, 0f, 0.34f, 0.34f, 0.34f, 0.5f, 0.55f, 0.65f, 0.3f)
        drawMesh(boxMesh, textures.vehicleTex, px + fwdX * 0.14f, py + 1.74f, pz + fwdZ * 0.14f, 0f, yaw, 0f, 0.30f, 0.10f, 0.14f, 1f, 0.16f, 0.52f, 1.9f)
    }

    private fun drawDrone(x: Float, y: Float, z: Float, yaw: Float) {
        val bob = sin(animTime * 6f + x) * 0.2f
        drawMesh(boxMesh, textures.vehicleTex, x, y + bob, z, 0f, yaw, 0f, 1.4f, 0.55f, 1.8f, 0.25f, 0.26f, 0.32f, 0.3f)
        // Red NCPD scanner eye
        drawMesh(boxMesh, textures.vehicleTex, x, y + bob, z, 0f, yaw, 0f, 1.5f, 0.2f, 0.4f, 1f, 0.15f, 0.28f, 2.0f)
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
}
