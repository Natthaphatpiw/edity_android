package com.edity.app.editor.draw

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.opengl.GLUtils
import android.view.Surface
import java.nio.ByteBuffer

/** A drawing context with one thread of its own, and the surfaces it can draw to */
internal class GlContext {
    private val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private val config: EGLConfig
    private val context: EGLContext
    private val idle: EGLSurface

    init {
        val v = IntArray(2)
        check(EGL14.eglInitialize(display, v, 0, v, 1)) { "no display" }
        val want = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
            RECORDABLE, 1, EGL14.EGL_NONE,
        )
        val found = arrayOfNulls<EGLConfig>(1)
        val n = IntArray(1)
        if (!EGL14.eglChooseConfig(display, want, 0, found, 0, 1, n, 0) || n[0] == 0) {
            want[want.size - 2] = -1 // any
            check(EGL14.eglChooseConfig(display, want, 0, found, 0, 1, n, 0) && n[0] > 0) { "no config" }
        }
        config = found[0]!!
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        check(context != EGL14.EGL_NO_CONTEXT) { "no context" }
        idle = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        rest()
    }

    /** ready to draw into textures */
    fun rest() { EGL14.eglMakeCurrent(display, idle, idle, context) }

    fun window(surface: Any): EGLSurface? =
        runCatching { EGL14.eglCreateWindowSurface(display, config, surface as? Surface ?: surface, intArrayOf(EGL14.EGL_NONE), 0) }.getOrNull()?.takeIf { it != EGL14.EGL_NO_SURFACE }

    fun use(s: EGLSurface) = EGL14.eglMakeCurrent(display, s, s, context)
    fun swap(s: EGLSurface) = EGL14.eglSwapBuffers(display, s)
    fun time(s: EGLSurface, nanos: Long) { EGLExt.eglPresentationTimeANDROID(display, s, nanos) }
    fun size(s: EGLSurface): Pair<Int, Int> {
        val v = IntArray(2)
        EGL14.eglQuerySurface(display, s, EGL14.EGL_WIDTH, v, 0)
        EGL14.eglQuerySurface(display, s, EGL14.EGL_HEIGHT, v, 1)
        return v[0] to v[1]
    }

    fun drop(s: EGLSurface) {
        rest()
        EGL14.eglDestroySurface(display, s)
    }

    fun release() {
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, idle)
        EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
    }

    private companion object { const val RECORDABLE = 0x3142 }
}

/** a texture; one made with [GlKit.sheet] can be drawn on. The first row in memory is the top of the picture */
internal class Sheet(val id: Int, val fbo: Int, val width: Int, val height: Int) {
    val bytes get() = width * height * 4
    fun release() {
        Gl.deleteTexture(id)
        if (fbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
    }
}

internal object Gl {
    fun texture(): Int = IntArray(1).also { GLES30.glGenTextures(1, it, 0) }[0]
    fun deleteTexture(id: Int) = GLES30.glDeleteTextures(1, intArrayOf(id), 0)

    fun oesTexture(): Int = texture().also {
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, it)
        clamp(GLES11Ext.GL_TEXTURE_EXTERNAL_OES)
    }

    fun clamp(target: Int, small: Int = GLES30.GL_LINEAR) {
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_MIN_FILTER, small)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(target, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
    }

    /** [levels] keeps a big picture smooth when it is shown small */
    fun upload(b: Bitmap, levels: Boolean = false): Sheet {
        val id = texture()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        clamp(GLES30.GL_TEXTURE_2D, if (levels) GLES30.GL_LINEAR_MIPMAP_LINEAR else GLES30.GL_LINEAR)
        val plain = if (b.config == Bitmap.Config.ARGB_8888 || b.config == Bitmap.Config.ALPHA_8) b else b.copy(Bitmap.Config.ARGB_8888, false)
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, plain, 0)
        if (levels) GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        return Sheet(id, 0, b.width, b.height)
    }

    /** one row of 0…255 levels */
    fun table(bytes: ByteArray): Sheet {
        val id = texture()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        clamp(GLES30.GL_TEXTURE_2D)
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_R8, bytes.size, 1, 0, GLES30.GL_RED, GLES30.GL_UNSIGNED_BYTE, ByteBuffer.wrap(bytes))
        return Sheet(id, 0, bytes.size, 1)
    }

    fun program(vertex: String, fragment: String): Int {
        fun part(kind: Int, text: String): Int {
            val s = GLES30.glCreateShader(kind)
            GLES30.glShaderSource(s, text)
            GLES30.glCompileShader(s)
            val ok = IntArray(1)
            GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "shader: " + GLES30.glGetShaderInfoLog(s) }
            return s
        }
        val p = GLES30.glCreateProgram()
        val a = part(GLES30.GL_VERTEX_SHADER, vertex)
        val b = part(GLES30.GL_FRAGMENT_SHADER, fragment)
        GLES30.glAttachShader(p, a)
        GLES30.glAttachShader(p, b)
        GLES30.glLinkProgram(p)
        val ok = IntArray(1)
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "program: " + GLES30.glGetProgramInfoLog(p) }
        GLES30.glDeleteShader(a)
        GLES30.glDeleteShader(b)
        return p
    }
}
