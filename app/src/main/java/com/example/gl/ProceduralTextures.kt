package com.example.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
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
    var vehicleTex: Int = 0
        private set
    var playerTex: Int = 0
        private set
    var skyTex: Int = 0
        private set

    fun initAll() {
        roadTex = uploadBitmap(createRoadBitmap())
        towerTextures[0] = uploadBitmap(createTowerBitmap(0xFF00F0FF.toInt(), 0xFFFF2A85.toInt(), 101))
        towerTextures[1] = uploadBitmap(createTowerBitmap(0xFFFF2A85.toInt(), 0xFF8A2BE2.toInt(), 202))
        towerTextures[2] = uploadBitmap(createTowerBitmap(0xFFFFB800.toInt(), 0xFF00E5FF.toInt(), 303))
        towerTextures[3] = uploadBitmap(createTowerBitmap(0xFF00FF9C.toInt(), 0xFFFF5500.toInt(), 404))
        billboardTex = uploadBitmap(createBillboardBitmap())
        vehicleTex = uploadBitmap(createVehicleHullBitmap())
        playerTex = uploadBitmap(createPlayerArmorBitmap())
        skyTex = uploadBitmap(createSkyDomeBitmap())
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
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bitmap.recycle()
        return texId
    }

    private fun createRoadBitmap(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Wet dark asphalt base
        canvas.drawColor(Color.rgb(16, 18, 28))
        val rng = Random(42)
        for (i in 0 until 2400) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val v = 18 + rng.nextInt(26)
            p.color = Color.argb(90, v, v + 4, v + 14)
            canvas.drawCircle(x, y, 1f + rng.nextFloat() * 3.5f, p)
        }

        // Sidewalk plaza grid borders (outer 18%)
        p.color = Color.rgb(24, 29, 44)
        canvas.drawRect(0f, 0f, 76f, size.toFloat(), p)
        canvas.drawRect(size - 76f, 0f, size.toFloat(), size.toFloat(), p)
        canvas.drawRect(0f, 0f, size.toFloat(), 76f, p)
        canvas.drawRect(0f, size - 76f, size.toFloat(), size.toFloat(), p)

        // Glowing cyan and magenta sidewalk curb strips
        p.color = Color.rgb(0, 225, 255)
        p.strokeWidth = 4f
        canvas.drawLine(78f, 0f, 78f, size.toFloat(), p)
        canvas.drawLine(size - 78f, 0f, size - 78f, size.toFloat(), p)

        p.color = Color.rgb(255, 42, 133)
        canvas.drawLine(0f, 78f, size.toFloat(), 78f, p)
        canvas.drawLine(0f, size - 78f, size.toFloat(), size - 78f, p)

        // Road center dashed lines
        p.color = Color.rgb(255, 196, 30)
        p.strokeWidth = 5f
        for (d in 100 until 420 step 42) {
            canvas.drawLine(size / 2f, d.toFloat(), size / 2f, (d + 22).toFloat(), p)
            canvas.drawLine(d.toFloat(), size / 2f, (d + 22).toFloat(), size / 2f, p)
        }

        // Cyber grid lines inside city blocks
        p.color = Color.argb(70, 0, 240, 255)
        p.strokeWidth = 1.5f
        for (g in 16..64 step 16) {
            canvas.drawLine(g.toFloat(), 0f, g.toFloat(), size.toFloat(), p)
            canvas.drawLine(0f, g.toFloat(), size.toFloat(), g.toFloat(), p)
        }

        return bmp
    }

    private fun createTowerBitmap(primaryNeon: Int, secondaryNeon: Int, seed: Int): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        val rng = Random(seed)

        // Dark metallic-obsidian building facade
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            Color.rgb(12, 15, 28),
            Color.rgb(22, 27, 46),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Structural concrete/steel ribs
        p.color = Color.rgb(10, 12, 20)
        for (col in 0 until w step 64) {
            canvas.drawRect(col.toFloat(), 0f, col + 10f, h.toFloat(), p)
        }
        for (row in 0 until h step 32) {
            canvas.drawRect(0f, row.toFloat(), w.toFloat(), row + 5f, p)
        }

        // Illuminated cyberpunk windows
        for (row in 8 until h step 16) {
            for (col in 14 until w step 22) {
                if (col % 64 < 10) continue
                val lit = rng.nextFloat()
                if (lit < 0.52f) {
                    val alpha = 150 + rng.nextInt(105)
                    p.color = when {
                        lit < 0.14f -> Color.argb(alpha, Color.red(secondaryNeon), Color.green(secondaryNeon), Color.blue(secondaryNeon))
                        lit < 0.34f -> Color.argb(alpha, Color.red(primaryNeon), Color.green(primaryNeon), Color.blue(primaryNeon))
                        else -> Color.argb(alpha, 180, 225, 255)
                    }
                    canvas.drawRect(col.toFloat(), row.toFloat(), col + 14f, row + 8f, p)
                } else {
                    p.color = Color.rgb(16, 22, 38)
                    canvas.drawRect(col.toFloat(), row.toFloat(), col + 14f, row + 8f, p)
                }
            }
        }

        // Bright vertical neon light strips along edges
        p.color = primaryNeon
        canvas.drawRect(4f, 0f, 9f, h.toFloat(), p)
        p.color = secondaryNeon
        canvas.drawRect(w - 9f, 0f, w - 4f, h.toFloat(), p)

        return bmp
    }

    private fun createBillboardBitmap(): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            Color.rgb(14, 8, 36),
            Color.rgb(44, 12, 58),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Neon frame
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = Color.rgb(0, 240, 255)
        canvas.drawRect(10f, 10f, w - 10f, h - 10f, p)

        p.style = Paint.Style.FILL
        p.color = Color.rgb(255, 42, 133)
        p.textSize = 58f
        p.isFakeBoldText = true
        canvas.drawText("NEON GRAVES", 42f, 118f, p)

        p.color = Color.rgb(0, 240, 255)
        p.textSize = 28f
        canvas.drawText("AETHELGARD // SECTOR 09", 52f, 178f, p)

        // Hologram scanlines
        p.color = Color.argb(55, 0, 255, 255)
        for (y in 0 until h step 8) {
            canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)
        }
        return bmp
    }

    private fun createVehicleHullBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()

        canvas.drawColor(Color.rgb(185, 195, 215))

        // Carbon-fiber diagonal weave + armor panel seams
        p.color = Color.rgb(155, 165, 185)
        for (i in 0 until size step 8) {
            canvas.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
            canvas.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
        }
        p.color = Color.rgb(95, 105, 125)
        p.strokeWidth = 4f
        canvas.drawRect(8f, 8f, size - 8f, size - 8f, p)
        canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, p)
        return bmp
    }

    private fun createPlayerArmorBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        canvas.drawColor(Color.rgb(26, 30, 48))

        // Tactical plates + glowing seam
        p.color = Color.rgb(44, 52, 80)
        canvas.drawRect(20f, 20f, size - 20f, size - 20f, p)
        p.color = Color.rgb(0, 240, 255)
        p.strokeWidth = 6f
        canvas.drawLine(0f, size / 2f, size.toFloat(), size / 2f, p)
        p.color = Color.rgb(255, 42, 133)
        canvas.drawLine(size / 2f, 0f, size / 2f, size.toFloat(), p)
        return bmp
    }

    private fun createSkyDomeBitmap(): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                Color.rgb(4, 6, 16),
                Color.rgb(12, 10, 34),
                Color.rgb(36, 14, 58),
                Color.rgb(16, 32, 62)
            ),
            floatArrayOf(0f, 0.45f, 0.80f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Stars in upper sky
        val rng = Random(777)
        p.color = Color.argb(180, 200, 235, 255)
        for (i in 0 until 120) {
            canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h * 0.55f, 1.1f, p)
        }
        return bmp
    }
}
