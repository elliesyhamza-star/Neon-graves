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
        // Front (+Z)
        verts.pushQuad(-h, -h, h, 0f, vScale, h, -h, h, uScale, vScale, h, h, h, uScale, 0f, -h, h, h, 0f, 0f, 0f, 0f, 1f)
        // Back (-Z)
        verts.pushQuad(h, -h, -h, 0f, vScale, -h, -h, -h, uScale, vScale, -h, h, -h, uScale, 0f, h, h, -h, 0f, 0f, 0f, 0f, -1f)
        // Right (+X)
        verts.pushQuad(h, -h, h, 0f, vScale, h, -h, -h, uScale, vScale, h, h, -h, uScale, 0f, h, h, h, 0f, 0f, 1f, 0f, 0f)
        // Left (-X)
        verts.pushQuad(-h, -h, -h, 0f, vScale, -h, -h, h, uScale, vScale, -h, h, h, uScale, 0f, -h, h, -h, 0f, 0f, -1f, 0f, 0f)
        // Top (+Y)
        verts.pushQuad(-h, h, h, 0f, 1f, h, h, h, 1f, 1f, h, h, -h, 1f, 0f, -h, h, -h, 0f, 0f, 0f, 1f, 0f)
        // Bottom (-Y)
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
     * Sculpted aerodynamic flying hovercar chassis (+Z is forward nose).
     */
    fun createHovercarChassis(): GlMesh {
        val v = mutableListOf<Float>()
        // Main fuselage vertices (sleek wedge nose at +Z=2.4, rear engine deck at -Z=-2.2)
        val nw = 0.72f; val mw = 1.05f; val rw = 1.12f
        val yBot = -0.32f; val yNose = 0.10f; val yMid = 0.36f; val yRear = 0.42f

        // Bottom pan
        v.pushQuad(-nw, yBot, 2.25f, 0f, 0f, nw, yBot, 2.25f, 1f, 0f, rw, yBot, -2.15f, 1f, 1f, -rw, yBot, -2.15f, 0f, 1f, 0f, -1f, 0f)
        // Hood slope (nose -> mid deck)
        v.pushQuad(-mw, yMid, 0.55f, 0f, 0.4f, mw, yMid, 0.55f, 1f, 0.4f, nw, yNose, 2.35f, 0.85f, 0f, -nw, yNose, 2.35f, 0.15f, 0f, 0f, 0.92f, 0.38f)
        // Rear deck
        v.pushQuad(-rw, yRear, -2.20f, 0f, 1f, rw, yRear, -2.20f, 1f, 1f, mw, yMid, 0.55f, 1f, 0.4f, -mw, yMid, 0.55f, 0f, 0.4f, 0f, 1f, -0.05f)
        // Front bumper
        v.pushQuad(-nw, yBot, 2.25f, 0f, 1f, nw, yBot, 2.25f, 1f, 1f, nw, yNose, 2.35f, 1f, 0f, -nw, yNose, 2.35f, 0f, 0f, 0f, -0.1f, 1f)
        // Rear engine bulkhead
        v.pushQuad(rw, yBot, -2.15f, 0f, 1f, -rw, yBot, -2.15f, 1f, 1f, -rw, yRear, -2.20f, 1f, 0f, rw, yRear, -2.20f, 0f, 0f, 0f, 0f, -1f)

        // Left side flank
        v.pushTriangleAutoNormal(-nw, yBot, 2.25f, 0f, 1f, -nw, yNose, 2.35f, 0f, 0f, -mw, yMid, 0.55f, 0.5f, 0f)
        v.pushTriangleAutoNormal(-nw, yBot, 2.25f, 0f, 1f, -mw, yMid, 0.55f, 0.5f, 0f, -rw, yBot, -2.15f, 1f, 1f)
        v.pushTriangleAutoNormal(-rw, yBot, -2.15f, 1f, 1f, -mw, yMid, 0.55f, 0.5f, 0f, -rw, yRear, -2.20f, 1f, 0f)

        // Right side flank
        v.pushTriangleAutoNormal(nw, yNose, 2.35f, 0f, 0f, nw, yBot, 2.25f, 0f, 1f, mw, yMid, 0.55f, 0.5f, 0f)
        v.pushTriangleAutoNormal(mw, yMid, 0.55f, 0.5f, 0f, nw, yBot, 2.25f, 0f, 1f, rw, yBot, -2.15f, 1f, 1f)
        v.pushTriangleAutoNormal(mw, yMid, 0.55f, 0.5f, 0f, rw, yBot, -2.15f, 1f, 1f, rw, yRear, -2.20f, 1f, 0f)

        // Rear cyber-spoiler wing
        val sy1 = 0.72f; val sy2 = 0.78f
        v.pushQuad(-1.18f, sy1, -1.75f, 0f, 0f, 1.18f, sy1, -1.75f, 1f, 0f, 1.18f, sy2, -2.25f, 1f, 1f, -1.18f, sy2, -2.25f, 0f, 1f, 0f, 1f, 0.1f)
        // Spoiler struts
        v.pushQuad(-0.78f, yRear, -1.95f, 0f, 1f, -0.70f, yRear, -1.95f, 1f, 1f, -0.70f, sy1, -2.05f, 1f, 0f, -0.78f, sy1, -2.05f, 0f, 0f, 0f, 0f, 1f)
        v.pushQuad(0.70f, yRear, -1.95f, 0f, 1f, 0.78f, yRear, -1.95f, 1f, 1f, 0.78f, sy1, -2.05f, 1f, 0f, 0.70f, sy1, -2.05f, 0f, 0f, 0f, 0f, 1f)

        return upload(v.toFloatArray())
    }

    /**
     * Tinted armored cockpit canopy for the hovercar.
     */
    fun createHovercarCanopy(): GlMesh {
        val v = mutableListOf<Float>()
        val bw = 0.80f; val tw = 0.54f
        val yB = 0.34f; val yT = 0.76f
        // Roof
        v.pushQuad(-tw, yT, 0.15f, 0f, 0f, tw, yT, 0.15f, 1f, 0f, tw, yT - 0.04f, -0.95f, 1f, 1f, -tw, yT - 0.04f, -0.95f, 0f, 1f, 0f, 1f, 0f)
        // Windshield
        v.pushQuad(-bw, yB, 0.85f, 0f, 1f, bw, yB, 0.85f, 1f, 1f, tw, yT, 0.15f, 1f, 0f, -tw, yT, 0.15f, 0f, 0f, 0f, 0.7f, 0.7f)
        // Rear louver glass
        v.pushQuad(bw, yB + 0.06f, -1.45f, 0f, 1f, -bw, yB + 0.06f, -1.45f, 1f, 1f, -tw, yT - 0.04f, -0.95f, 1f, 0f, tw, yT - 0.04f, -0.95f, 0f, 0f, 0f, 0.7f, -0.7f)
        // Side glass windows
        v.pushQuad(-bw, yB, 0.85f, 0f, 1f, -tw, yT, 0.15f, 0f, 0f, -tw, yT - 0.04f, -0.95f, 1f, 0f, -bw, yB + 0.06f, -1.45f, 1f, 1f, -0.92f, 0.38f, 0f)
        v.pushQuad(tw, yT, 0.15f, 0f, 0f, bw, yB, 0.85f, 0f, 1f, bw, yB + 0.06f, -1.45f, 1f, 1f, tw, yT - 0.04f, -0.95f, 1f, 0f, 0.92f, 0.38f, 0f)
        return upload(v.toFloatArray())
    }

    /**
     * Octagonal VTOL thruster pod / cylinder or cone.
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
            // Top cap
            if (radiusTop > 0.001f) {
                v.pushTriangleAutoNormal(
                    0f, halfH, 0f, 0.5f, 0.5f,
                    c0 * radiusTop, halfH, s0 * radiusTop, u0, 0f,
                    c1 * radiusTop, halfH, s1 * radiusTop, u1, 0f
                )
            }
            // Bottom cap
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
        val stacks = 12
        val slices = 20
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
}
