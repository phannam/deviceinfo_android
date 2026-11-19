package vn.npstudio.deviceinfo.data.source

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.GLES20
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** `GL_RENDERER`, `GL_VENDOR`, `GL_VERSION`, and `GL_EXTENSIONS` from an OpenGL ES context. */
data class GlStrings(
    val renderer: String?,
    val vendor: String?,
    val version: String?,
    val extensions: List<String>,
)

/** OpenGL ES and Vulkan details. Blocking; call on the IO dispatcher. Never throws. */
interface GpuDataSource {
    /** Null when no OpenGL ES context can be created. */
    fun glStrings(): GlStrings?

    /** Highest OpenGL ES version the device declares, for example `3.2`. */
    fun glEsVersion(): String?

    /** Packed `android.hardware.vulkan.version` feature version; null without Vulkan. */
    fun vulkanVersion(): Int?
}

class GpuDataSourceImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : GpuDataSource {

    override fun glStrings(): GlStrings? = try {
        readGlStrings()
    } catch (_: Exception) {
        null
    }

    override fun glEsVersion(): String? = try {
        context.getSystemService(ActivityManager::class.java)?.deviceConfigurationInfo?.glEsVersion
    } catch (_: Exception) {
        null
    }

    override fun vulkanVersion(): Int? = context.packageManager.systemAvailableFeatures
        .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
        ?.version
        ?.takeIf { it > 0 }

    /**
     * Uses a 1x1 pbuffer, so no window is needed. The default display is not terminated: the UI renderer
     * shares it in this process.
     */
    private fun readGlStrings(): GlStrings? {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return null
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) return null
        for (clientVersion in intArrayOf(3, 2)) {
            val config = chooseConfig(display, clientVersion) ?: continue
            val glContext = EGL14.eglCreateContext(
                display,
                config,
                EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, clientVersion, EGL14.EGL_NONE),
                0,
            )
            if (glContext == EGL14.EGL_NO_CONTEXT) continue
            val surface = EGL14.eglCreatePbufferSurface(
                display,
                config,
                intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE),
                0,
            )
            try {
                if (surface != EGL14.EGL_NO_SURFACE && EGL14.eglMakeCurrent(display, surface, surface, glContext)) {
                    return GlStrings(
                        renderer = GLES20.glGetString(GLES20.GL_RENDERER)?.trim()?.ifEmpty { null },
                        vendor = GLES20.glGetString(GLES20.GL_VENDOR)?.trim()?.ifEmpty { null },
                        version = GLES20.glGetString(GLES20.GL_VERSION)?.trim()?.ifEmpty { null },
                        extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS)
                            ?.split(' ')
                            ?.filter { it.isNotBlank() }
                            ?.sorted()
                            .orEmpty(),
                    )
                }
            } finally {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                EGL14.eglDestroyContext(display, glContext)
            }
        }
        return null
    }

    private fun chooseConfig(display: EGLDisplay, clientVersion: Int): EGLConfig? {
        val renderable = if (clientVersion == 3) EGLExt.EGL_OPENGL_ES3_BIT_KHR else EGL14.EGL_OPENGL_ES2_BIT
        val attributes = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, renderable,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        val found = EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0)
        return if (found && count[0] > 0) configs[0] else null
    }
}
