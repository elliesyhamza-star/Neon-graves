package com.example.gl

import android.opengl.GLSurfaceView
import android.os.Build
import android.view.Choreographer
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.HudSnapshot
import com.example.game.WorldSimulation

@Composable
fun CyberpunkViewport(
    simulation: WorldSimulation,
    onHudSnapshot: (HudSnapshot) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember(simulation) {
        CyberpunkRenderer(simulation, onHudSnapshot)
    }

    val glViewHolder = remember { arrayOfNulls<PacedCyberpunkGLSurfaceView>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewHolder[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewHolder[0]?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewHolder[0]?.stopFramePacing()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            PacedCyberpunkGLSurfaceView(context, simulation).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 24, 0)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                glViewHolder[0] = this
                startFramePacing()
            }
        }
    )
}

private class PacedCyberpunkGLSurfaceView(
    context: android.content.Context,
    private val simulation: WorldSimulation
) : GLSurfaceView(context) {

    private var lastX = 0f
    private var lastY = 0f
    private val framePacer = FramePacer(FramePacer.DEFAULT_TARGET_FPS)
    private var pacingActive = false

    private val vsyncCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!pacingActive) return
            if (framePacer.shouldRenderFrame(frameTimeNanos)) {
                requestRender()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
        super.surfaceChanged(holder, format, w, h)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val surface = holder.surface
                if (surface != null && surface.isValid) {
                    surface.setFrameRate(
                        FramePacer.DEFAULT_TARGET_FPS.toFloat(),
                        Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                    )
                }
            } catch (_: Throwable) {
                // Ignore on devices/emulators that reject dynamic frame rate hints
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startFramePacing()
    }

    override fun onDetachedFromWindow() {
        stopFramePacing()
        super.onDetachedFromWindow()
    }

    override fun onResume() {
        super.onResume()
        startFramePacing()
    }

    override fun onPause() {
        stopFramePacing()
        super.onPause()
    }

    fun startFramePacing() {
        if (pacingActive) return
        pacingActive = true
        framePacer.reset()
        Choreographer.getInstance().postFrameCallback(vsyncCallback)
    }

    fun stopFramePacing() {
        if (!pacingActive) return
        pacingActive = false
        Choreographer.getInstance().removeFrameCallback(vsyncCallback)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                val dy = event.y - lastY
                lastX = event.x
                lastY = event.y
                simulation.input.cameraYawDelta -= dx * 0.28f
                simulation.input.cameraPitchDelta = (simulation.input.cameraPitchDelta + dy * 0.20f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
