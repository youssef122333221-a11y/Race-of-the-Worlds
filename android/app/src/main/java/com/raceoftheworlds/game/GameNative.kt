package com.raceoftheworlds.game

import android.content.Context
import android.content.pm.PackageManager
import android.opengl.GLSurfaceView
import android.os.Build
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

object GameNative {
    init {
        System.loadLibrary("rotwnative")
    }

    @JvmStatic external fun initGL()
    @JvmStatic external fun resize(width: Int, height: Int)
    @JvmStatic external fun step(dt: Float)
    @JvmStatic external fun setMode(mode: Int) // 0=menu, 1=customize 360, 2=race
    @JvmStatic external fun configureRace(cityId: Int, stageId: Int, difficulty: Int, cpuCount: Int)
    @JvmStatic external fun setLoadout(birdId: Int, hatId: Int, scarfId: Int, glassesId: Int)
    @JvmStatic external fun setQuality(tier: Int)
    @JvmStatic external fun setInput(sx: Float, sy: Float, turbo: Boolean, brake: Boolean)
    @JvmStatic external fun setCameraOffset(yawOff: Float, pitchOff: Float)
    @JvmStatic external fun spinShowcase(delta: Float)
    @JvmStatic external fun triggerRoll()
    @JvmStatic external fun getTelemetry(): FloatArray
    @JvmStatic external fun getMinimapPositions(): FloatArray
    @JvmStatic external fun setRemotePlayers(data: FloatArray)

    /** Detects supported Vulkan (1.1–1.4) and OpenGL ES (3.0–3.2) levels for real runtime fallback reporting. */
    fun detectGraphicsApi(context: Context): String {
        val pm = context.packageManager
        val hasVulkan11 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x00401000)
        val reqGlEs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            (context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager)
                .deviceConfigurationInfo.reqGlEsVersion
        } else 0x00030000
        val glesLabel = when {
            reqGlEs >= 0x00030002 -> "OpenGL ES 3.2"
            reqGlEs >= 0x00030001 -> "OpenGL ES 3.1"
            else -> "OpenGL ES 3.0"
        }
        return if (hasVulkan11) "$glesLabel (Vulkan 1.1+ ready)" else glesLabel
    }
}

class NativeRenderer : GLSurfaceView.Renderer {
    private var lastNs = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GameNative.initGL()
        lastNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GameNative.resize(width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNs = now
        GameNative.step(dt)
    }
}
