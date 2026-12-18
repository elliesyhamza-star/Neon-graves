package com.example.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.random.Random

class TextureAtlas {
    var roadTex: Int = 0
        private set
    val towerTextures = IntArray(4)
    var billboardTex: Int = 0
        private set
    var billboardAltTex: Int = 0
        private set
    var billboardBladeTex: Int = 0
        private set
    var vehicleTex: Int = 0
        private set
    var playerTex: Int = 0
        private set
    var skyTex: Int = 0
        private set
    var glowTex: Int = 0
        private set
    var beamTex: Int = 0
        private set
    var storefrontTex: Int = 0
        private set
    var npcOutfitTex: Int = 0
        private set
    var foliageTex: Int = 0
        private set
    var barkTex: Int = 0
        private set

    private var maxAnisotropy = 1f

    fun initAll() {
        val exts = GLES30.glGetString(GLES30.GL_EXTENSIONS) ?: ""
        if (exts.contains("GL_EXT_texture_filter_anisotropic")) {
            val valBuf = FloatArray(1)
            GLES30.glGetFloatv(0x84FF /* GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT */, valBuf, 0)
            maxAnisotropy = valBuf[0].coerceIn(1f, 8f)
        }

        roadTex = uploadBitmap(createRoadBitmap())
        // Grounded architectural materials: Steel-Glass, Warm Limestone, Concrete Brutalist, Reddish Brick-Glass
        towerTextures[0] = uploadBitmap(createTowerBitmap(Color.rgb(42, 54, 68), Color.rgb(22, 28, 36), Color.rgb(185, 220, 245), 101, style = 0))
        towerTextures[1] = uploadBitmap(createTowerBitmap(Color.rgb(74, 54, 48), Color.rgb(46, 34, 30), Color.rgb(255, 214, 165), 202, style = 1))
        towerTextures[2] = uploadBitmap(createTowerBitmap(Color.rgb(58, 62, 68), Color.rgb(34, 37, 42), Color.rgb(210, 232, 250), 303, style = 2))
        towerTextures[3] = uploadBitmap(createTowerBitmap(Color.rgb(66, 60, 52), Color.rgb(40, 36, 32), Color.rgb(255, 198, 130), 404, style = 3))
        billboardTex = uploadBitmap(createBillboardBitmap("PEARMOBILE", "PEARPHONE 16 PRO // THINK DIFFERENTLY", Color.rgb(235, 240, 248), Color.rgb(45, 155, 220)))
        billboardAltTex = uploadBitmap(createBillboardBitmap("ROBOCELL", "ROBODROID ULTRA // NO WALLS", Color.rgb(120, 225, 145), Color.rgb(235, 240, 245)))
        billboardBladeTex = uploadBitmap(createBladeSignBitmap())
        vehicleTex = uploadBitmap(createVehicleHullBitmap())
        playerTex = uploadBitmap(createPlayerArmorBitmap())
        skyTex = uploadBitmap(createSkyDomeBitmap())
        glowTex = uploadBitmap(createRadialGlowBitmap())
        beamTex = uploadBitmap(createVolumetricBeamBitmap())
        storefrontTex = uploadBitmap(createStorefrontBitmap())
        npcOutfitTex = uploadBitmap(createNpcOutfitBitmap())
        foliageTex = uploadBitmap(createFoliageBitmap())
        barkTex = uploadBitmap(createBarkBitmap())
    }

    private fun uploadBitmap(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        if (maxAnisotropy > 1f) {
            GLES30.glTexParameterf(GLES30.GL_TEXTURE_2D, 0x84FE /* GL_TEXTURE_MAX_ANISOTROPY_EXT */, maxAnisotropy)
        }
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bitmap.recycle()
        return texId
    }

    private fun createRoadBitmap(): Bitmap {
        val size = 1024
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(42)

        // Realistic dark weathered asphalt base
        canvas.drawColor(Color.rgb(29, 31, 35))

        // Asphalt mineral aggregate & micro-cracks
        for (i in 0 until 9000) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val v = 22 + rng.nextInt(26)
            p.color = Color.argb(120, v, v + 1, v + 2)
            canvas.drawCircle(x, y, 0.8f + rng.nextFloat() * 2.8f, p)
        }
        p.color = Color.argb(80, 14, 15, 17)
        p.strokeWidth = 1.6f
        for (i in 0 until 26) {
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            canvas.drawLine(cx, cy, cx + (rng.nextFloat() - 0.5f) * 90f, cy + (rng.nextFloat() - 0.5f) * 90f, p)
        }

        // Tire-worn lane polish tracks
        p.color = Color.argb(55, 15, 16, 19)
        for (laneOffset in listOf(300f, 385f, 640f, 725f)) {
            canvas.drawRect(laneOffset - 16f, 0f, laneOffset + 16f, size.toFloat(), p)
            canvas.drawRect(0f, laneOffset - 16f, size.toFloat(), laneOffset + 16f, p)
        }

        // Realistic poured concrete sidewalks (GTA IV/V weathered concrete slabs)
        val sw = 152f
        p.color = Color.rgb(74, 76, 80)
        canvas.drawRect(0f, 0f, sw, size.toFloat(), p)
        canvas.drawRect(size - sw, 0f, size.toFloat(), size.toFloat(), p)
        canvas.drawRect(0f, 0f, size.toFloat(), sw, p)
        canvas.drawRect(0f, size - sw, size.toFloat(), size.toFloat(), p)

        // Subtle sidewalk concrete tile joints & grime mottling
        for (i in 0 until 850) {
            val sx = rng.nextFloat() * size
            val sy = rng.nextFloat() * size
            if (sx < sw || sx > size - sw || sy < sw || sy > size - sw) {
                val shade = 58 + rng.nextInt(30)
                p.color = Color.argb(42, shade, shade, shade + 2)
                canvas.drawCircle(sx, sy, 3f + rng.nextFloat() * 9f, p)
            }
        }
        p.color = Color.argb(125, 38, 40, 44)
        p.strokeWidth = 2.2f
        for (g in 0..size step 38) {
            canvas.drawLine(g.toFloat(), 0f, g.toFloat(), sw, p)
            canvas.drawLine(g.toFloat(), size - sw, g.toFloat(), size.toFloat(), p)
            canvas.drawLine(0f, g.toFloat(), sw, g.toFloat(), p)
            canvas.drawLine(size - sw, g.toFloat(), size.toFloat(), g.toFloat(), p)
        }

        // Realistic concrete curb lip + red no-parking curb sections + storm drain grates
        p.color = Color.rgb(92, 95, 100)
        p.strokeWidth = 8f
        canvas.drawLine(sw, 0f, sw, size.toFloat(), p)
        canvas.drawLine(size - sw, 0f, size - sw, size.toFloat(), p)
        canvas.drawLine(0f, sw, size.toFloat(), sw, p)
        canvas.drawLine(0f, size - sw, size.toFloat(), size - sw, p)

        p.color = Color.rgb(18, 20, 23)
        canvas.drawRect(sw + 10f, size / 2f - 28f, sw + 38f, size / 2f + 28f, p)
        canvas.drawRect(size - sw - 38f, size / 2f - 28f, size - sw - 10f, size / 2f + 28f, p)

        // Weathered white zebra crosswalk stripes
        p.color = Color.argb(195, 198, 200, 196)
        for (stripe in (sw.toInt() + 24) until (size - sw.toInt() - 24) step 34) {
            canvas.drawRect(stripe.toFloat(), sw + 12f, stripe + 18f, sw + 46f, p)
            canvas.drawRect(stripe.toFloat(), size - sw - 46f, stripe + 18f, size - sw - 12f, p)
            canvas.drawRect(sw + 12f, stripe.toFloat(), sw + 46f, stripe + 18f, p)
            canvas.drawRect(size - sw - 46f, stripe.toFloat(), size - sw - 12f, stripe + 18f, p)
        }

        // Grounded muted gold/amber double center lane lines
        p.color = Color.rgb(188, 146, 52)
        p.strokeWidth = 4.5f
        for (d in 210 until 820 step 52) {
            canvas.drawLine(size / 2f - 5f, d.toFloat(), size / 2f - 5f, d + 28f, p)
            canvas.drawLine(size / 2f + 5f, d.toFloat(), size / 2f + 5f, d + 28f, p)
            canvas.drawLine(d.toFloat(), size / 2f - 5f, d + 28f, size / 2f - 5f, p)
            canvas.drawLine(d.toFloat(), size / 2f + 5f, d + 28f, size / 2f + 5f, p)
        }

        return bmp
    }

    private fun createTowerBitmap(
        wallLight: Int,
        wallDark: Int,
        windowWarm: Int,
        seed: Int,
        style: Int
    ): Bitmap {
        val w = 512
        val h = 1024
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        val rng = Random(seed)

        // Realistic architectural facade vertical gradient
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), wallDark, wallLight, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Subtle stone/brick or aluminum panel texture
        for (i in 0 until 2400) {
            val shade = if (rng.nextBoolean()) Color.argb(18, 255, 255, 255) else Color.argb(24, 0, 0, 0)
            p.color = shade
            canvas.drawRect(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * w + 12f, rng.nextFloat() * h + 4f, p)
        }

        // Structural columns & floor slab ledges
        val colStep = if (style % 2 == 0) 64 else 84
        p.color = Color.argb(190, 18, 20, 24)
        for (col in 0 until w step colStep) {
            canvas.drawRect(col.toFloat(), 0f, col + 12f, h.toFloat(), p)
        }
        for (row in 0 until h step 32) {
            p.color = Color.argb(210, 18, 20, 24)
            canvas.drawRect(0f, row.toFloat(), w.toFloat(), row + 8f, p)
            // Mechanical louver service floor every 7 floors
            if ((row / 32) % 7 == 3) {
                p.color = Color.rgb(26, 28, 32)
                canvas.drawRect(0f, row + 8f, w.toFloat(), row + 28f, p)
            }
        }

        // Naturalistic interior room & office windows (warm tungsten & cool daylight glass)
        for (row in 10 until h step 16) {
            if ((row / 32) % 7 == 3) continue
            val floorLitBias = if ((row / 32) % 3 == 0) 0.48f else 0.28f
            for (col in 15 until w - 14 step 20) {
                if (col % colStep < 12) continue
                val roll = rng.nextFloat()
                if (roll < floorLitBias) {
                    val alpha = 155 + rng.nextInt(80)
                    p.color = if (roll < floorLitBias * 0.65f) {
                        Color.argb(alpha, Color.red(windowWarm), Color.green(windowWarm), Color.blue(windowWarm))
                    } else {
                        Color.argb(alpha, 195, 222, 245)
                    }
                    canvas.drawRect(col.toFloat(), row.toFloat(), col + 14f, row + 10f, p)
                    // Window venetian blind / ceiling beam shadow
                    p.color = Color.argb(85, 18, 20, 24)
                    canvas.drawRect(col.toFloat(), row + 6f, col + 14f, row + 10f, p)
                } else {
                    // Reflective dark tinted architectural glass
                    p.color = Color.rgb(28, 36, 46)
                    canvas.drawRect(col.toFloat(), row.toFloat(), col + 14f, row + 10f, p)
                    p.color = Color.argb(45, 130, 160, 185)
                    canvas.drawRect(col.toFloat(), row.toFloat(), col + 14f, row + 3f, p)
                }
            }
        }

        // Subtle weathering water streaks under sills
        for (i in 0 until 55) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h
            p.color = Color.argb(32, 8, 10, 12)
            canvas.drawRect(sx, sy, sx + 3f, sy + 60f + rng.nextFloat() * 120f, p)
        }

        return bmp
    }

    private fun createBillboardBitmap(title: String, sub: String, c1: Int, c2: Int): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            Color.rgb(18, 22, 30),
            Color.rgb(34, 42, 54),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        p.style = Paint.Style.STROKE
        p.strokeWidth = 8f
        p.color = c2
        canvas.drawRect(10f, 10f, w - 10f, h - 10f, p)

        p.style = Paint.Style.FILL
        p.color = c1
        p.textSize = 52f
        p.isFakeBoldText = true
        canvas.drawText(title, 34f, 118f, p)

        p.color = c2
        p.textSize = 21f
        canvas.drawText(sub, 36f, 176f, p)
        return bmp
    }

    private fun createBladeSignBitmap(): Bitmap {
        val w = 128
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        canvas.drawColor(Color.rgb(24, 24, 30))
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = Color.rgb(215, 165, 78)
        canvas.drawRect(6f, 6f, w - 6f, h - 6f, p)

        p.style = Paint.Style.FILL
        p.textSize = 40f
        p.isFakeBoldText = true
        val chars = listOf("H", "O", "T", "E", "L", "0", "9")
        chars.forEachIndexed { idx, ch ->
            p.color = if (idx % 2 == 0) Color.rgb(235, 228, 210) else Color.rgb(235, 165, 75)
            canvas.drawText(ch, 42f, 74f + idx * 62f, p)
        }
        return bmp
    }

    private fun createVehicleHullBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()

        p.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            Color.rgb(236, 240, 246),
            Color.rgb(174, 180, 192),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null

        // Subtle metallic flake & crisp body panel shutlines
        val rng = Random(88)
        for (i in 0 until 1200) {
            val v = 195 + rng.nextInt(55)
            p.color = Color.argb(26, v, v, v)
            canvas.drawPoint(rng.nextFloat() * size, rng.nextFloat() * size, p)
        }
        p.color = Color.argb(120, 62, 68, 78)
        p.strokeWidth = 3f
        p.style = Paint.Style.STROKE
        canvas.drawRect(8f, 8f, size - 8f, size - 8f, p)
        canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, p)
        canvas.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), p)
        return bmp
    }

    private fun createPlayerArmorBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        // Realistic dark leather / denim jacket weave
        canvas.drawColor(Color.rgb(46, 50, 58))
        val rng = Random(123)
        for (i in 0 until 900) {
            val v = 35 + rng.nextInt(32)
            p.color = Color.argb(45, v, v + 2, v + 5)
            canvas.drawRect(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * size + 6f, rng.nextFloat() * size + 3f, p)
        }
        p.color = Color.rgb(30, 34, 40)
        p.strokeWidth = 5f
        canvas.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), p)
        canvas.drawLine(0f, size * 0.65f, size.toFloat(), size * 0.65f, p)
        return bmp
    }

    private fun createSkyDomeBitmap(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        canvas.drawColor(Color.BLACK)
        val rng = Random(777)
        for (i in 0 until 320) {
            p.color = Color.argb(110 + rng.nextInt(145), 225, 235, 255)
            canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h * 0.56f, 0.8f + rng.nextFloat() * 1.1f, p)
        }
        return bmp
    }

    private fun createRadialGlowBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(
                Color.argb(255, 255, 255, 255),
                Color.argb(175, 255, 255, 255),
                Color.argb(48, 255, 255, 255),
                Color.argb(0, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.25f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        return bmp
    }

    private fun createVolumetricBeamBitmap(): Bitmap {
        val w = 128
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                Color.argb(200, 255, 255, 255),
                Color.argb(85, 255, 255, 255),
                Color.argb(0, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            intArrayOf(Color.TRANSPARENT, Color.argb(140, 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun createStorefrontBitmap(): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Realistic masonry / charcoal granite street-level shop facade
        canvas.drawColor(Color.rgb(34, 34, 38))

        // Masonry joints
        p.color = Color.argb(65, 16, 16, 18)
        for (row in 0 until h step 18) {
            canvas.drawLine(0f, row.toFloat(), w.toFloat(), row.toFloat(), p)
        }

        // Warm lit restaurant / boutique display windows + recessed reflections
        for (i in 0 until 4) {
            val x0 = 20f + i * 120f
            p.color = if (i % 2 == 0) Color.argb(215, 245, 206, 145) else Color.argb(200, 175, 215, 238)
            canvas.drawRect(x0, 74f, x0 + 96f, 224f, p)
            p.color = Color.argb(150, 24, 24, 28)
            canvas.drawRect(x0 + 5f, 164f, x0 + 91f, 218f, p)
            p.color = Color.argb(95, 255, 255, 255)
            canvas.drawRect(x0 + 8f, 78f, x0 + 26f, 150f, p)
        }

        // Clean GTA-style neighborhood storefront awning fascia
        p.color = Color.rgb(22, 24, 28)
        canvas.drawRect(12f, 14f, w - 12f, 58f, p)
        p.color = Color.rgb(235, 210, 162)
        p.textSize = 24f
        p.isFakeBoldText = true
        canvas.drawText("BISTRO 24H  •  PAWN  •  AUTO CARE", 28f, 44f, p)
        return bmp
    }

    private fun createNpcOutfitBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        // Natural cotton/denim fabric base
        canvas.drawColor(Color.rgb(188, 190, 195))
        val rng = Random(321)
        for (i in 0 until 1200) {
            val v = 145 + rng.nextInt(55)
            p.color = Color.argb(38, v, v, v)
            canvas.drawRect(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * size + 5f, rng.nextFloat() * size + 2f, p)
        }
        // Realistic belt, collar & jacket seam
        p.color = Color.rgb(72, 68, 65)
        canvas.drawRect(0f, size * 0.62f, size.toFloat(), size * 0.72f, p)
        p.color = Color.rgb(110, 112, 118)
        p.strokeWidth = 4f
        canvas.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), p)
        return bmp
    }

    private fun createFoliageBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(Color.TRANSPARENT)
        val rng = Random(515)
        for (i in 0 until 120) {
            val ang = rng.nextFloat() * 6.28f
            val dist = rng.nextFloat() * 88f
            val cx = size / 2f + kotlin.math.cos(ang) * dist
            val cy = size / 2f + kotlin.math.sin(ang) * dist
            val g = 75 + rng.nextInt(70)
            p.color = Color.argb(235, 34 + rng.nextInt(25), g, 32 + rng.nextInt(22))
            canvas.drawCircle(cx, cy, 14f + rng.nextFloat() * 18f, p)
        }
        return bmp
    }

    private fun createBarkBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        canvas.drawColor(Color.rgb(64, 52, 42))
        val rng = Random(616)
        for (i in 0 until 220) {
            val v = 35 + rng.nextInt(40)
            p.color = Color.argb(140, v + 14, v + 6, v)
            val x = rng.nextFloat() * size
            canvas.drawRect(x, rng.nextFloat() * size, x + 3f, rng.nextFloat() * size + 24f, p)
        }
        return bmp
    }
}
