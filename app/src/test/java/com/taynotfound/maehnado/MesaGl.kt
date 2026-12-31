package com.taynotfound.maehnado

import com.taynotfound.maehnado.gl.Gl
import org.lwjgl.egl.EGL
import org.lwjgl.egl.EGL15
import org.lwjgl.opengles.GLES
import org.lwjgl.opengles.GLES30.*
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.MemoryStack

/** OpenGL ES ohne Bildschirm, damit Tests die echte 3D-Szene mit den echten Shadern malen. */
class MesaGl : Gl {
    private val display: Long
    private val ctx: Long

    init {
        // Eigener Ordner je Testprozess: Entpacken mehrere gleichzeitig in denselben, stuerzt die JVM mit SIGBUS ab
        val own = java.nio.file.Files.createTempDirectory("maehnado-gl").toFile().also { it.deleteOnExit() }
        org.lwjgl.system.Configuration.SHARED_LIBRARY_EXTRACT_PATH.set(own.path)
        display = EGL15.eglGetDisplay(0L) // EGL_PLATFORM=surfaceless, siehe build.gradle.kts
        val a = MemoryUtil.memAllocInt(1); val b = MemoryUtil.memAllocInt(1)
        check(EGL15.eglInitialize(display, a, b)) { "Kein EGL" }
        EGL.createDisplayCapabilities(display, a[0], b[0])
        EGL15.eglBindAPI(EGL15.EGL_OPENGL_ES_API)
        val cfg = MemoryUtil.memAllocPointer(1); val n = MemoryUtil.memAllocInt(1)
        MemoryStack.stackPush().use { EGL15.eglChooseConfig(display, it.ints(EGL15.EGL_RENDERABLE_TYPE, 0x40, EGL15.EGL_SURFACE_TYPE, 0, EGL15.EGL_NONE), cfg, n) }
        check(n[0] > 0) { "Keine EGL-Konfiguration" }
        ctx = MemoryStack.stackPush().use { EGL15.eglCreateContext(display, cfg[0], 0L, it.ints(EGL15.EGL_CONTEXT_CLIENT_VERSION, 3, EGL15.EGL_NONE)) }
        current(); GLES.createCapabilities()
    }

    fun current() = check(EGL15.eglMakeCurrent(display, 0L, 0L, ctx))

    private var ms = 0; private var plain = 0; private var pw = 0; private var ph = 0
    /** Rendert f in ein geglaettetes Ziel und liefert ARGB-Pixel, oben zuerst. */
    fun picture(w: Int, h: Int, f: () -> Unit): IntArray {
        if (w != pw || h != ph) {
            pw = w; ph = h
            ms = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, ms)
            for ((fmt, at) in listOf(GL_RGBA8 to GL_COLOR_ATTACHMENT0, GL_DEPTH_COMPONENT24 to GL_DEPTH_ATTACHMENT)) { val r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, fmt, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, at, GL_RENDERBUFFER, r) }
            plain = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, plain)
            val r = glGenRenderbuffers(); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r)
        }
        glBindFramebuffer(GL_FRAMEBUFFER, ms)
        f()
        val err = glGetError(); check(err == 0) { "GL-Fehler $err" }
        glBindFramebuffer(GL_READ_FRAMEBUFFER, ms); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, plain)
        glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST)
        glBindFramebuffer(GL_FRAMEBUFFER, plain)
        val buf = MemoryUtil.memAlloc(w * h * 4); glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf)
        val out = IntArray(w * h) { val i = ((h - 1 - it / w) * w + it % w) * 4; (255 shl 24) or ((buf[i].toInt() and 255) shl 16) or ((buf[i + 1].toInt() and 255) shl 8) or (buf[i + 2].toInt() and 255) }
        MemoryUtil.memFree(buf)
        return out
    }

    private fun shader(type: Int, src: String): Int {
        val s = glCreateShader(type); glShaderSource(s, src); glCompileShader(s)
        check(glGetShaderi(s, GL_COMPILE_STATUS) != 0) { "Shader: " + glGetShaderInfoLog(s) }
        return s
    }
    override fun program(vs: String, fs: String): Int {
        val p = glCreateProgram(); glAttachShader(p, shader(GL_VERTEX_SHADER, vs)); glAttachShader(p, shader(GL_FRAGMENT_SHADER, fs)); glLinkProgram(p)
        check(glGetProgrami(p, GL_LINK_STATUS) != 0) { "Programm: " + glGetProgramInfoLog(p) }
        return p
    }
    override fun use(p: Int) = glUseProgram(p)
    override fun loc(p: Int, n: String) = glGetUniformLocation(p, n)
    override fun u1i(l: Int, v: Int) = glUniform1i(l, v)
    override fun u1f(l: Int, v: Float) = glUniform1f(l, v)
    override fun u2f(l: Int, x: Float, y: Float) = glUniform2f(l, x, y)
    override fun u3f(l: Int, x: Float, y: Float, z: Float) = glUniform3f(l, x, y, z)
    override fun mat4(l: Int, m: FloatArray) = glUniformMatrix4fv(l, false, m)
    override fun vao() = glGenVertexArrays()
    override fun bindVao(v: Int) = glBindVertexArray(v)
    override fun vbo() = glGenBuffers()
    override fun bindVbo(b: Int) = glBindBuffer(GL_ARRAY_BUFFER, b)
    override fun upload(b: Int, data: FloatArray, floats: Int, dynamic: Boolean) {
        glBindBuffer(GL_ARRAY_BUFFER, b)
        val f = MemoryUtil.memAllocFloat(floats); f.put(data, 0, floats).flip(); glBufferData(GL_ARRAY_BUFFER, f, if (dynamic) GL_STREAM_DRAW else GL_STATIC_DRAW); MemoryUtil.memFree(f)
    }
    override fun attrib(l: Int, size: Int, stride: Int, offset: Int, perInstance: Boolean) { glEnableVertexAttribArray(l); glVertexAttribPointer(l, size, GL_FLOAT, false, stride * 4, offset * 4L); glVertexAttribDivisor(l, if (perInstance) 1 else 0) }
    override fun draw(verts: Int, instances: Int) { tris += verts / 3L * instances; calls++; glDrawArraysInstanced(GL_TRIANGLES, 0, verts, instances) }
    var tris = 0L; var calls = 0
    override fun deleteBuffer(b: Int) = glDeleteBuffers(b)
    override fun deleteVao(v: Int) = glDeleteVertexArrays(v)
    override fun shadowTarget(size: Int): IntArray {
        val tex = glGenTextures(); glBindTexture(GL_TEXTURE_2D, tex); glTexStorage2D(GL_TEXTURE_2D, 1, GL_DEPTH_COMPONENT24, size, size)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE)
        val old = currentTarget(); val fbo = glGenFramebuffers(); glBindFramebuffer(GL_FRAMEBUFFER, fbo)
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, tex, 0); glDrawBuffers(GL_NONE); glReadBuffer(GL_NONE)
        glBindFramebuffer(GL_FRAMEBUFFER, old)
        return intArrayOf(fbo, tex)
    }
    override fun bindTarget(fbo: Int, w: Int, h: Int) { glBindFramebuffer(GL_FRAMEBUFFER, fbo); glViewport(0, 0, w, h) }
    override fun currentTarget() = glGetInteger(GL_FRAMEBUFFER_BINDING)
    override fun bindShadow(tex: Int) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, tex) }
    override fun clear(r: Float, g: Float, b: Float, color: Boolean) { glDepthMask(true); glClearColor(r, g, b, 1f); glClear(GL_DEPTH_BUFFER_BIT or if (color) GL_COLOR_BUFFER_BIT else 0) }
    override fun depth(on: Boolean) { if (on) glEnable(GL_DEPTH_TEST) else glDisable(GL_DEPTH_TEST) }
    override fun blend(on: Boolean, write: Boolean) { if (on) { glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA) } else glDisable(GL_BLEND); glDepthMask(write) }
    override fun offset(on: Boolean) { if (on) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(2f, 4f) } else glDisable(GL_POLYGON_OFFSET_FILL) }
}
