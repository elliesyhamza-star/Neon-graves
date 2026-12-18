package com.example.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(
    val vaoId: Int,
    val vboId: Int,
    val vertexCount: Int
) {
    fun draw(mode: Int = GLES30.GL_TRIANGLES) {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(mode, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }
}

object MeshBuilder {
    // Interleaved layout: pos(3) + normal(3) + uv(2) = 8 floats per vertex
    private fun upload(data: FloatArray): GlMesh {
        val vao = IntArray(1)
        val vbo = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vbo, 0)

        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data)
        buf.position(0)

        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
        return GlMesh(vao[0], vbo[0], data.size / 8)
    }

    private fun MutableList<Float>.pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        add(x); add(y); add(z)
        add(nx); add(ny); add(nz)
        add(u); add(v)
    }

    private fun MutableList<Float>.pushQuad(
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        x4: Float, y4: Float, z4: Float, u4: Float, v4: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        pushVertex(x1, y1, z1, nx, ny, nz, u1, v1)
        pushVertex(x2, y2, z2, nx, ny, nz, u2, v2)
        pushVertex(x3, y3, z3, nx, ny, nz, u3, v3)
        pushVertex(x1, y1, z1, nx, ny, nz, u1, v1)
        pushVertex(x3, y3, z3, nx, ny, nz, u3, v3)
        pushVertex(x4, y4, z4, nx, ny, nz, u4, v4)
    }

    private fun MutableList<Float>.pushTriangleAutoNormal(
        ax: Float, ay: Float, az: Float, au: Float, av: Float,
        bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
        cx: Float, cy: Float, cz: Float, cu: Float, cv: Float
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        pushVertex(ax, ay, az, nx, ny, nz, au, av)
        pushVertex(bx, by, bz, nx, ny, nz, bu, bv)
        pushVertex(cx, cy, cz, nx, ny, nz, cu, cv)
    }

    fun createTexturedGround(halfExtent: Float, tileSize: Float): GlMesh {
        val verts = mutableListOf<Float>()
        val uvScale = (halfExtent * 2f) / tileSize
        verts.pushQuad(
            -halfExtent, 0f, -halfExtent, 0f, 0f,
            -halfExtent, 0f, halfExtent, 0f, uvScale,
            halfExtent, 0f, halfExtent, uvScale, uvScale,
            halfExtent, 0f, -halfExtent, uvScale, 0f,
            0f, 1f, 0f
        )
        return upload(verts.toFloatArray())
    }

    fun createUnitBox(uScale: Float = 1f, vScale: Float = 1f): GlMesh {
        val verts = mutableListOf<Float>()
        val h = 0.5f
        verts.pushQuad(-h, -h, h, 0f, vScale, h, -h, h, uScale, vScale, h, h, h, uScale, 0f, -h, h, h, 0f, 0f, 0f, 0f, 1f)
        verts.pushQuad(h, -h, -h, 0f, vScale, -h, -h, -h, uScale, vScale, -h, h, -h, uScale, 0f, h, h, -h, 0f, 0f, 0f, 0f, -1f)
        verts.pushQuad(h, -h, h, 0f, vScale, h, -h, -h, uScale, vScale, h, h, -h, uScale, 0f, h, h, h, 0f, 0f, 1f, 0f, 0f)
        verts.pushQuad(-h, -h, -h, 0f, vScale, -h, -h, h, uScale, vScale, -h, h, h, uScale, 0f, -h, h, -h, 0f, 0f, -1f, 0f, 0f)
        verts.pushQuad(-h, h, h, 0f, 1f, h, h, h, 1f, 1f, h, h, -h, 1f, 0f, -h, h, -h, 0f, 0f, 0f, 1f, 0f)
        verts.pushQuad(-h, -h, -h, 0f, 1f, h, -h, -h, 1f, 1f, h, -h, h, 1f, 0f, -h, -h, h, 0f, 0f, 0f, -1f, 0f)
        return upload(verts.toFloatArray())
    }

    fun createQuad(): GlMesh {
        val verts = mutableListOf<Float>()
        verts.pushQuad(
            -0.5f, -0.5f, 0f, 0f, 1f,
            0.5f, -0.5f, 0f, 1f, 1f,
            0.5f, 0.5f, 0f, 1f, 0f,
            -0.5f, 0.5f, 0f, 0f, 0f,
            0f, 0f, 1f
        )
        return upload(verts.toFloatArray())
    }

    /**
     * Sculpted widebody aerodynamic hovercar chassis (+Z is forward nose) with front splitter,
     * flared wheel-arch pods, vented cowl, and twin rear diffuser fins.
     */
    fun createHovercarChassis(): GlMesh {
        val v = mutableListOf<Float>()
        val nw = 0.74f; val mw = 1.08f; val rw = 1.15f
        val yBot = -0.32f; val yNose = 0.12f; val yMid = 0.38f; val yRear = 0.44f

        // Bottom pan & front aero splitter lip
        v.pushQuad(-nw, yBot, 2.30f, 0f, 0f, nw, yBot, 2.30f, 1f, 0f, rw, yBot, -2.18f, 1f, 1f, -rw, yBot, -2.18f, 0f, 1f, 0f, -1f, 0f)
        v.pushQuad(-0.92f, yBot - 0.04f, 2.52f, 0f, 0f, 0.92f, yBot - 0.04f, 2.52f, 1f, 0f, nw, yBot, 2.25f, 1f, 0.2f, -nw, yBot, 2.25f, 0f, 0.2f, 0f, 0.9f, 0.4f)

        // Hood slope & rear engine deck
        v.pushQuad(-mw, yMid, 0.55f, 0f, 0.4f, mw, yMid, 0.55f, 1f, 0.4f, nw, yNose, 2.38f, 0.85f, 0f, -nw, yNose, 2.38f, 0.15f, 0f, 0f, 0.92f, 0.38f)
        v.pushQuad(-rw, yRear, -2.22f, 0f, 1f, rw, yRear, -2.22f, 1f, 1f, mw, yMid, 0.55f, 1f, 0.4f, -mw, yMid, 0.55f, 0f, 0.4f, 0f, 1f, -0.05f)

        // Front nose grille + rear bulkhead
        v.pushQuad(-nw, yBot, 2.30f, 0f, 1f, nw, yBot, 2.30f, 1f, 1f, nw, yNose, 2.38f, 1f, 0f, -nw, yNose, 2.38f, 0f, 0f, 0f, -0.1f, 1f)
        v.pushQuad(rw, yBot, -2.18f, 0f, 1f, -rw, yBot, -2.18f, 1f, 1f, -rw, yRear, -2.22f, 1f, 0f, rw, yRear, -2.22f, 0f, 0f, 0f, 0f, -1f)

        // Sculpted left & right flanks
        v.pushTriangleAutoNormal(-nw, yBot, 2.30f, 0f, 1f, -nw, yNose, 2.38f, 0f, 0f, -mw, yMid, 0.55f, 0.5f, 0f)
        v.pushTriangleAutoNormal(-nw, yBot, 2.30f, 0f, 1f, -mw, yMid, 0.55f, 0.5f, 0f, -rw, yBot, -2.18f, 1f, 1f)
        v.pushTriangleAutoNormal(-rw, yBot, -2.18f, 1f, 1f, -mw, yMid, 0.55f, 0.5f, 0f, -rw, yRear, -2.22f, 1f, 0f)

        v.pushTriangleAutoNormal(nw, yNose, 2.38f, 0f, 0f, nw, yBot, 2.30f, 0f, 1f, mw, yMid, 0.55f, 0.5f, 0f)
        v.pushTriangleAutoNormal(mw, yMid, 0.55f, 0.5f, 0f, nw, yBot, 2.30f, 0f, 1f, rw, yBot, -2.18f, 1f, 1f)
        v.pushTriangleAutoNormal(mw, yMid, 0.55f, 0.5f, 0f, rw, yBot, -2.18f, 1f, 1f, rw, yRear, -2.22f, 1f, 0f)

        // Flared side aero skirts (left & right)
        v.pushQuad(-1.26f, yBot - 0.02f, 1.55f, 0f, 0f, -mw, yBot + 0.14f, 1.55f, 1f, 0f, -rw, yBot + 0.14f, -1.65f, 1f, 1f, -1.30f, yBot - 0.02f, -1.65f, 0f, 1f, -0.85f, 0.5f, 0f)
        v.pushQuad(mw, yBot + 0.14f, 1.55f, 0f, 0f, 1.26f, yBot - 0.02f, 1.55f, 1f, 0f, 1.30f, yBot - 0.02f, -1.65f, 1f, 1f, rw, yBot + 0.14f, -1.65f, 0f, 1f, 0.85f, 0.5f, 0f)

        // Rear cyber-spoiler wing & twin side endplates
        val sy1 = 0.74f; val sy2 = 0.82f
        v.pushQuad(-1.24f, sy1, -1.75f, 0f, 0f, 1.24f, sy1, -1.75f, 1f, 0f, 1.24f, sy2, -2.28f, 1f, 1f, -1.24f, sy2, -2.28f, 0f, 1f, 0f, 1f, 0.1f)
        v.pushQuad(-0.78f, yRear, -1.95f, 0f, 1f, -0.70f, yRear, -1.95f, 1f, 1f, -0.70f, sy1, -2.05f, 1f, 0f, -0.78f, sy1, -2.05f, 0f, 0f, 0f, 0f, 1f)
        v.pushQuad(0.70f, yRear, -1.95f, 0f, 1f, 0.78f, yRear, -1.95f, 1f, 1f, 0.78f, sy1, -2.05f, 1f, 0f, 0.70f, sy1, -2.05f, 0f, 0f, 0f, 0f, 1f)
        // Wing endplate fins
        v.pushTriangleAutoNormal(-1.24f, sy1 - 0.14f, -1.72f, 0f, 1f, -1.24f, sy2 + 0.12f, -2.30f, 1f, 0f, -1.24f, sy1 - 0.14f, -2.30f, 1f, 1f)
        v.pushTriangleAutoNormal(1.24f, sy2 + 0.12f, -2.30f, 1f, 0f, 1.24f, sy1 - 0.14f, -1.72f, 0f, 1f, 1.24f, sy1 - 0.14f, -2.30f, 1f, 1f)

        return upload(v.toFloatArray())
    }

    /**
     * Tinted armored cockpit canopy for the hovercar.
     */
    fun createHovercarCanopy(): GlMesh {
        val v = mutableListOf<Float>()
        val bw = 0.82f; val tw = 0.55f
        val yB = 0.35f; val yT = 0.78f
        v.pushQuad(-tw, yT, 0.15f, 0f, 0f, tw, yT, 0.15f, 1f, 0f, tw, yT - 0.04f, -0.95f, 1f, 1f, -tw, yT - 0.04f, -0.95f, 0f, 1f, 0f, 1f, 0f)
        v.pushQuad(-bw, yB, 0.88f, 0f, 1f, bw, yB, 0.88f, 1f, 1f, tw, yT, 0.15f, 1f, 0f, -tw, yT, 0.15f, 0f, 0f, 0f, 0.7f, 0.7f)
        v.pushQuad(bw, yB + 0.06f, -1.48f, 0f, 1f, -bw, yB + 0.06f, -1.48f, 1f, 1f, -tw, yT - 0.04f, -0.95f, 1f, 0f, tw, yT - 0.04f, -0.95f, 0f, 0f, 0f, 0.7f, -0.7f)
        v.pushQuad(-bw, yB, 0.88f, 0f, 1f, -tw, yT, 0.15f, 0f, 0f, -tw, yT - 0.04f, -0.95f, 1f, 0f, -bw, yB + 0.06f, -1.48f, 1f, 1f, -0.92f, 0.38f, 0f)
        v.pushQuad(tw, yT, 0.15f, 0f, 0f, bw, yB, 0.88f, 0f, 1f, bw, yB + 0.06f, -1.48f, 1f, 1f, tw, yT - 0.04f, -0.95f, 1f, 0f, 0.92f, 0.38f, 0f)
        return upload(v.toFloatArray())
    }

    /**
     * Heavy long-wheelbase Executive Corporate Sedan chassis (+Z forward).
     */
    fun createSedanChassis(): GlMesh {
        val v = mutableListOf<Float>()
        val w = 1.18f
        val yBot = -0.34f; val yMid = 0.42f; val zF = 2.65f; val zR = -2.55f
        // Main armored slab body
        v.pushQuad(-w, yBot, zF, 0f, 1f, w, yBot, zF, 1f, 1f, w, yMid, zF - 0.12f, 1f, 0f, -w, yMid, zF - 0.12f, 0f, 0f, 0f, 0f, 1f)
        v.pushQuad(w, yBot, zR, 0f, 1f, -w, yBot, zR, 1f, 1f, -w, yMid, zR, 1f, 0f, w, yMid, zR, 0f, 0f, 0f, 0f, -1f)
        v.pushQuad(-w, yMid, zR, 0f, 1f, w, yMid, zR, 1f, 1f, w, yMid, zF - 0.12f, 1f, 0f, -w, yMid, zF - 0.12f, 0f, 0f, 0f, 1f, 0f)
        v.pushQuad(-w, yBot, zF, 0f, 0f, w, yBot, zF, 1f, 0f, w, yBot, zR, 1f, 1f, -w, yBot, zR, 0f, 1f, 0f, -1f, 0f)
        v.pushQuad(-w, yBot, zR, 0f, 1f, -w, yBot, zF, 1f, 1f, -w, yMid, zF - 0.12f, 1f, 0f, -w, yMid, zR, 0f, 0f, -1f, 0f, 0f)
        v.pushQuad(w, yBot, zF, 0f, 1f, w, yBot, zR, 1f, 1f, w, yMid, zR, 1f, 0f, w, yMid, zF - 0.12f, 0f, 0f, 1f, 0f, 0f)
        // Heavy armored side turbine pods
        v.pushQuad(-1.38f, -0.22f, 1.4f, 0f, 0f, -w, 0.25f, 1.4f, 1f, 0f, -w, 0.25f, -1.6f, 1f, 1f, -1.38f, -0.22f, -1.6f, 0f, 1f, -0.8f, 0.6f, 0f)
        v.pushQuad(w, 0.25f, 1.4f, 0f, 0f, 1.38f, -0.22f, 1.4f, 1f, 0f, 1.38f, -0.22f, -1.6f, 1f, 1f, w, 0.25f, -1.6f, 0f, 1f, 0.8f, 0.6f, 0f)
        return upload(v.toFloatArray())
    }

    fun createSedanCanopy(): GlMesh {
        val v = mutableListOf<Float>()
        val bw = 0.98f; val tw = 0.80f
        val yB = 0.42f; val yT = 0.98f
        v.pushQuad(-tw, yT, 0.72f, 0f, 0f, tw, yT, 0.72f, 1f, 0f, tw, yT, -1.55f, 1f, 1f, -tw, yT, -1.55f, 0f, 1f, 0f, 1f, 0f)
        v.pushQuad(-bw, yB, 1.35f, 0f, 1f, bw, yB, 1.35f, 1f, 1f, tw, yT, 0.72f, 1f, 0f, -tw, yT, 0.72f, 0f, 0f, 0f, 0.7f, 0.7f)
        v.pushQuad(bw, yB, -2.05f, 0f, 1f, -bw, yB, -2.05f, 1f, 1f, -tw, yT, -1.55f, 1f, 0f, tw, yT, -1.55f, 0f, 0f, 0f, 0.7f, -0.7f)
        v.pushQuad(-bw, yB, 1.35f, 0f, 1f, -tw, yT, 0.72f, 0f, 0f, -tw, yT, -1.55f, 1f, 0f, -bw, yB, -2.05f, 1f, 1f, -0.94f, 0.34f, 0f)
        v.pushQuad(tw, yT, 0.72f, 0f, 0f, bw, yB, 1.35f, 0f, 1f, bw, yB, -2.05f, 1f, 1f, tw, yT, -1.55f, 1f, 0f, 0.94f, 0.34f, 0f)
        return upload(v.toFloatArray())
    }

    /**
     * Angular armored Cyber-Truck / SUV tactical cargo hauler (+Z forward).
     */
    fun createCyberTruckChassis(): GlMesh {
        val v = mutableListOf<Float>()
        val w = 1.24f
        val yBot = -0.30f; val yMid = 0.62f; val zF = 2.50f; val zR = -2.45f
        // Heavy chiseled truck lower hull
        v.pushQuad(-w, yBot, zF, 0f, 1f, w, yBot, zF, 1f, 1f, w, yMid, zF - 0.18f, 1f, 0f, -w, yMid, zF - 0.18f, 0f, 0f, 0f, 0.2f, 0.98f)
        v.pushQuad(w, yBot, zR, 0f, 1f, -w, yBot, zR, 1f, 1f, -w, yMid, zR, 1f, 0f, w, yMid, zR, 0f, 0f, 0f, 0f, -1f)
        v.pushQuad(-w, yMid, zR, 0f, 1f, w, yMid, zR, 1f, 1f, w, yMid, zF - 0.18f, 1f, 0f, -w, yMid, zF - 0.18f, 0f, 0f, 0f, 1f, 0f)
        v.pushQuad(-w, yBot, zF, 0f, 0f, w, yBot, zF, 1f, 0f, w, yBot, zR, 1f, 1f, -w, yBot, zR, 0f, 1f, 0f, -1f, 0f)
        v.pushQuad(-w, yBot, zR, 0f, 1f, -w, yBot, zF, 1f, 1f, -w, yMid, zF - 0.18f, 1f, 0f, -w, yMid, zR, 0f, 0f, -1f, 0f, 0f)
        v.pushQuad(w, yBot, zF, 0f, 1f, w, yBot, zR, 1f, 1f, w, yMid, zR, 1f, 0f, w, yMid, zF - 0.18f, 0f, 0f, 1f, 0f, 0f)
        // Heavy front ram bullbar bumper
        v.pushQuad(-1.32f, -0.34f, zF + 0.18f, 0f, 1f, 1.32f, -0.34f, zF + 0.18f, 1f, 1f, 1.24f, 0.18f, zF + 0.10f, 1f, 0f, -1.24f, 0.18f, zF + 0.10f, 0f, 0f, 0f, 0.3f, 0.95f)
        return upload(v.toFloatArray())
    }

    fun createCyberTruckCanopy(): GlMesh {
        val v = mutableListOf<Float>()
        // Wedge cyber-pickup / armored SUV silhouette rising to sharp apex
        val w = 1.06f
        val yB = 0.62f; val yApex = 1.28f
        v.pushQuad(-w, yB, 1.45f, 0f, 1f, w, yB, 1.45f, 1f, 1f, w * 0.88f, yApex, 0.15f, 1f, 0f, -w * 0.88f, yApex, 0.15f, 0f, 0f, 0f, 0.65f, 0.76f)
        v.pushQuad(w, yB, -2.30f, 0f, 1f, -w, yB, -2.30f, 1f, 1f, -w * 0.88f, yApex, 0.15f, 1f, 0f, w * 0.88f, yApex, 0.15f, 0f, 0f, 0f, 0.35f, -0.94f)
        v.pushTriangleAutoNormal(-w, yB, 1.45f, 0f, 1f, -w * 0.88f, yApex, 0.15f, 0.5f, 0f, -w, yB, -2.30f, 1f, 1f)
        v.pushTriangleAutoNormal(w * 0.88f, yApex, 0.15f, 0.5f, 0f, w, yB, 1.45f, 0f, 1f, w, yB, -2.30f, 1f, 1f)
        return upload(v.toFloatArray())
    }

    /**
     * Razor-thin delta-wing Stealth Interceptor chassis (+Z forward).
     */
    fun createStealthChassis(): GlMesh {
        val v = mutableListOf<Float>()
        val yBot = -0.22f; val yTop = 0.28f
        // Central needle hull + swept delta wings
        v.pushTriangleAutoNormal(0f, yTop, 2.75f, 0.5f, 0f, -1.65f, 0.04f, -1.85f, 0f, 1f, 1.65f, 0.04f, -1.85f, 1f, 1f)
        v.pushTriangleAutoNormal(0f, yBot, 2.75f, 0.5f, 0f, 1.65f, 0.04f, -1.85f, 1f, 1f, -1.65f, 0.04f, -1.85f, 0f, 1f)
        // Wing thickness walls & rear nozzle bar
        v.pushQuad(-1.65f, 0.04f, -1.85f, 0f, 1f, 1.65f, 0.04f, -1.85f, 1f, 1f, 1.30f, yTop, -2.15f, 1f, 0f, -1.30f, yTop, -2.15f, 0f, 0f, 0f, 0.5f, -0.86f)
        v.pushQuad(1.30f, yBot, -2.15f, 0f, 1f, -1.30f, yBot, -2.15f, 1f, 1f, -1.65f, 0.04f, -1.85f, 1f, 0f, 1.65f, 0.04f, -1.85f, 0f, 0f, 0f, -0.5f, -0.86f)
        return upload(v.toFloatArray())
    }

    fun createStealthCanopy(): GlMesh {
        val v = mutableListOf<Float>()
        val bw = 0.52f; val tw = 0.28f
        val yB = 0.22f; val yT = 0.64f
        v.pushQuad(-tw, yT, 0.30f, 0f, 0f, tw, yT, 0.30f, 1f, 0f, tw, yT - 0.05f, -0.85f, 1f, 1f, -tw, yT - 0.05f, -0.85f, 0f, 1f, 0f, 1f, 0f)
        v.pushQuad(-bw, yB, 1.35f, 0f, 1f, bw, yB, 1.35f, 1f, 1f, tw, yT, 0.30f, 1f, 0f, -tw, yT, 0.30f, 0f, 0f, 0f, 0.72f, 0.69f)
        v.pushQuad(bw, yB, -1.35f, 0f, 1f, -bw, yB, -1.35f, 1f, 1f, -tw, yT - 0.05f, -0.85f, 1f, 0f, tw, yT - 0.05f, -0.85f, 0f, 0f, 0f, 0.72f, -0.69f)
        v.pushQuad(-bw, yB, 1.35f, 0f, 1f, -tw, yT, 0.30f, 0f, 0f, -tw, yT - 0.05f, -0.85f, 1f, 0f, -bw, yB, -1.35f, 1f, 1f, -0.92f, 0.38f, 0f)
        v.pushQuad(tw, yT, 0.30f, 0f, 0f, bw, yB, 1.35f, 0f, 1f, bw, yB, -1.35f, 1f, 1f, tw, yT - 0.05f, -0.85f, 1f, 0f, 0.92f, 0.38f, 0f)
        return upload(v.toFloatArray())
    }

    /**
     * Tapered NCPD Stealth Gunship Drone fuselage (+Z forward).
     */
    fun createDroneFuselage(): GlMesh {
        val v = mutableListOf<Float>()
        // Diamond stealth hull + swept wing blades
        v.pushTriangleAutoNormal(0f, 0.28f, 1.15f, 0.5f, 0f, -0.75f, 0.05f, -0.25f, 0f, 0.6f, 0.75f, 0.05f, -0.25f, 1f, 0.6f)
        v.pushTriangleAutoNormal(-0.75f, 0.05f, -0.25f, 0f, 0.6f, 0f, 0.22f, -1.05f, 0.5f, 1f, 0.75f, 0.05f, -0.25f, 1f, 0.6f)
        v.pushTriangleAutoNormal(0f, -0.24f, 1.15f, 0.5f, 0f, 0.75f, 0.05f, -0.25f, 1f, 0.6f, -0.75f, 0.05f, -0.25f, 0f, 0.6f)
        v.pushTriangleAutoNormal(0.75f, 0.05f, -0.25f, 1f, 0.6f, 0f, -0.22f, -1.05f, 0.5f, 1f, -0.75f, 0.05f, -0.25f, 0f, 0.6f)
        // Left & right swept winglets
        v.pushQuad(-0.65f, 0.08f, 0.1f, 0f, 0f, -1.45f, -0.05f, -0.55f, 1f, 1f, -1.45f, 0.08f, -0.55f, 1f, 0f, -0.65f, 0.14f, 0.1f, 0f, 0f, 0f, 1f, 0f)
        v.pushQuad(1.45f, -0.05f, -0.55f, 1f, 1f, 0.65f, 0.08f, 0.1f, 0f, 0f, 0.65f, 0.14f, 0.1f, 0f, 0f, 1.45f, 0.08f, -0.55f, 1f, 0f, 0f, 1f, 0f)
        return upload(v.toFloatArray())
    }

    /**
     * Tapered octagonal cylinder / cone / beveled limb.
     */
    fun createCylinder(radiusTop: Float, radiusBottom: Float, height: Float, segments: Int = 10): GlMesh {
        val v = mutableListOf<Float>()
        val halfH = height * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            v.pushTriangleAutoNormal(
                c0 * radiusBottom, -halfH, s0 * radiusBottom, u0, 1f,
                c1 * radiusBottom, -halfH, s1 * radiusBottom, u1, 1f,
                c1 * radiusTop, halfH, s1 * radiusTop, u1, 0f
            )
            v.pushTriangleAutoNormal(
                c0 * radiusBottom, -halfH, s0 * radiusBottom, u0, 1f,
                c1 * radiusTop, halfH, s1 * radiusTop, u1, 0f,
                c0 * radiusTop, halfH, s0 * radiusTop, u0, 0f
            )
            if (radiusTop > 0.001f) {
                v.pushTriangleAutoNormal(
                    0f, halfH, 0f, 0.5f, 0.5f,
                    c0 * radiusTop, halfH, s0 * radiusTop, u0, 0f,
                    c1 * radiusTop, halfH, s1 * radiusTop, u1, 0f
                )
            }
            if (radiusBottom > 0.001f) {
                v.pushTriangleAutoNormal(
                    0f, -halfH, 0f, 0.5f, 0.5f,
                    c1 * radiusBottom, -halfH, s1 * radiusBottom, u1, 1f,
                    c0 * radiusBottom, -halfH, s0 * radiusBottom, u0, 1f
                )
            }
        }
        return upload(v.toFloatArray())
    }

    /**
     * Inverted sky dome sphere so the city sits inside a seamless cyberpunk horizon.
     */
    fun createSkyDome(radius: Float = 380f): GlMesh {
        val v = mutableListOf<Float>()
        val stacks = 14
        val slices = 24
        for (i in 0 until stacks) {
            val phi0 = (i.toFloat() / stacks) * (PI.toFloat() * 0.6f) - 0.1f
            val phi1 = ((i + 1).toFloat() / stacks) * (PI.toFloat() * 0.6f) - 0.1f
            for (j in 0 until slices) {
                val th0 = (j.toFloat() / slices) * (2f * PI.toFloat())
                val th1 = ((j + 1).toFloat() / slices) * (2f * PI.toFloat())

                val x00 = radius * cos(phi0) * cos(th0); val y00 = radius * sin(phi0); val z00 = radius * cos(phi0) * sin(th0)
                val x10 = radius * cos(phi0) * cos(th1); val y10 = radius * sin(phi0); val z10 = radius * cos(phi0) * sin(th1)
                val x11 = radius * cos(phi1) * cos(th1); val y11 = radius * sin(phi1); val z11 = radius * cos(phi1) * sin(th1)
                val x01 = radius * cos(phi1) * cos(th0); val y01 = radius * sin(phi1); val z01 = radius * cos(phi1) * sin(th0)

                val v0 = 1f - i.toFloat() / stacks
                val v1 = 1f - (i + 1).toFloat() / stacks
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices

                v.pushVertex(x00, y00, z00, 0f, 1f, 0f, u0, v0)
                v.pushVertex(x11, y11, z11, 0f, 1f, 0f, u1, v1)
                v.pushVertex(x10, y10, z10, 0f, 1f, 0f, u1, v0)

                v.pushVertex(x00, y00, z00, 0f, 1f, 0f, u0, v0)
                v.pushVertex(x01, y01, z01, 0f, 1f, 0f, u0, v1)
                v.pushVertex(x11, y11, z11, 0f, 1f, 0f, u1, v1)
            }
        }
        return upload(v.toFloatArray())
    }

    /**
     * Chamfered octagon-like futuristic megatower (-0.5..0.5) with angled bevel corners.
     */
    fun createChamferedTower(): GlMesh {
        val v = mutableListOf<Float>()
        val h = 0.5f
        val c = 0.36f
        val pts = listOf(
            -c to h, c to h,
            h to c, h to -c,
            c to -h, -c to -h,
            -h to -c, -h to c
        )
        for (i in pts.indices) {
            val (x0, z0) = pts[i]
            val (x1, z1) = pts[(i + 1) % pts.size]
            val u0 = if (i % 2 == 0) 0f else 0.7f
            val u1 = if (i % 2 == 0) 0.7f else 1f
            v.pushTriangleAutoNormal(x0, -h, z0, u0, 1f, x1, -h, z1, u1, 1f, x1, h, z1, u1, 0f)
            v.pushTriangleAutoNormal(x0, -h, z0, u0, 1f, x1, h, z1, u1, 0f, x0, h, z0, u0, 0f)
            v.pushTriangleAutoNormal(0f, h, 0f, 0.5f, 0.5f, x0, h, z0, u0, 0f, x1, h, z1, u1, 0f)
        }
        return upload(v.toFloatArray())
    }

    /**
     * Sloped diagonal cyber-pyramid / fin crown for skyscrapers.
     */
    fun createSlopedCrown(): GlMesh {
        val v = mutableListOf<Float>()
        val h = 0.5f
        v.pushTriangleAutoNormal(-h, -h, h, 0f, 1f, h, -h, h, 1f, 1f, h, h, -h, 1f, 0f)
        v.pushTriangleAutoNormal(-h, -h, h, 0f, 1f, h, h, -h, 1f, 0f, -h, h, -h, 0f, 0f)
        v.pushTriangleAutoNormal(h, -h, -h, 0f, 1f, -h, -h, -h, 1f, 1f, -h, h, -h, 1f, 0f)
        v.pushTriangleAutoNormal(h, -h, -h, 0f, 1f, -h, h, -h, 1f, 0f, h, h, -h, 0f, 0f)
        v.pushTriangleAutoNormal(-h, -h, -h, 0f, 1f, -h, -h, h, 1f, 1f, -h, h, -h, 0f, 0f)
        v.pushTriangleAutoNormal(h, -h, h, 0f, 1f, h, -h, -h, 1f, 1f, h, h, -h, 1f, 0f)
        return upload(v.toFloatArray())
    }
}
