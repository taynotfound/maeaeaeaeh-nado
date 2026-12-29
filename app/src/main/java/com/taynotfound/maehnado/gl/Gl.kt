package com.taynotfound.maehnado.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/** Duenne Schicht ueber GLES 3.0, damit dieselben Shader im Test auf Mesa laufen. */
interface Gl {
    fun program(vs: String, fs: String): Int
    fun use(p: Int)
    fun loc(p: Int, n: String): Int
    fun u1i(l: Int, v: Int)
    fun u1f(l: Int, v: Float)
    fun u2f(l: Int, x: Float, y: Float)
    fun u3f(l: Int, x: Float, y: Float, z: Float)
    fun mat4(l: Int, m: FloatArray)
    fun vao(): Int
    fun bindVao(v: Int)
    fun vbo(): Int
    fun bindVbo(b: Int)
    fun upload(b: Int, data: FloatArray, floats: Int, dynamic: Boolean)
    fun attrib(l: Int, size: Int, stride: Int, offset: Int, perInstance: Boolean)
    fun draw(verts: Int, instances: Int)
    fun deleteBuffer(b: Int)
    fun deleteVao(v: Int)
    /** Liefert Framebuffer und Tiefentextur fuer den Schattenwurf. */
    fun shadowTarget(size: Int): IntArray
    fun bindTarget(fbo: Int, w: Int, h: Int)
    fun currentTarget(): Int
    fun bindShadow(tex: Int)
    fun clear(r: Float, g: Float, b: Float, color: Boolean)
    fun depth(on: Boolean)
    /** write: durchscheinende Flaechen verdecken trotzdem, was hinter ihnen liegt. */
    fun blend(on: Boolean, write: Boolean = !on)
    fun offset(on: Boolean)
}

class AndroidGl : Gl {
    private var buf: FloatBuffer = ByteBuffer.allocateDirect(1 shl 18).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private fun fill(d: FloatArray, n: Int): FloatBuffer {
        if (buf.capacity() < n) buf = ByteBuffer.allocateDirect(n * 6).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.clear(); buf.put(d, 0, n); buf.flip()
        return buf
    }

    private fun shader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src); GLES30.glCompileShader(s)
        val ok = IntArray(1); GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
        check(ok[0] != 0) { "Shader: " + GLES30.glGetShaderInfoLog(s) }
        return s
    }

    override fun program(vs: String, fs: String): Int {
        val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, shader(GLES30.GL_VERTEX_SHADER, vs)); GLES30.glAttachShader(p, shader(GLES30.GL_FRAGMENT_SHADER, fs))
        GLES30.glLinkProgram(p)
        val ok = IntArray(1); GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "Programm: " + GLES30.glGetProgramInfoLog(p) }
        return p
    }

    override fun use(p: Int) = GLES30.glUseProgram(p)
    override fun loc(p: Int, n: String) = GLES30.glGetUniformLocation(p, n)
    override fun u1i(l: Int, v: Int) = GLES30.glUniform1i(l, v)
    override fun u1f(l: Int, v: Float) = GLES30.glUniform1f(l, v)
    override fun u2f(l: Int, x: Float, y: Float) = GLES30.glUniform2f(l, x, y)
    override fun u3f(l: Int, x: Float, y: Float, z: Float) = GLES30.glUniform3f(l, x, y, z)
    override fun mat4(l: Int, m: FloatArray) = GLES30.glUniformMatrix4fv(l, 1, false, m, 0)
    private inline fun gen(f: (IntArray) -> Unit): Int { val i = IntArray(1); f(i); return i[0] }
    override fun vao() = gen { GLES30.glGenVertexArrays(1, it, 0) }
    override fun bindVao(v: Int) = GLES30.glBindVertexArray(v)
    override fun vbo() = gen { GLES30.glGenBuffers(1, it, 0) }
    override fun bindVbo(b: Int) = GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, b)
    override fun upload(b: Int, data: FloatArray, floats: Int, dynamic: Boolean) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, b)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floats * 4, fill(data, floats), if (dynamic) GLES30.GL_STREAM_DRAW else GLES30.GL_STATIC_DRAW)
    }
    override fun attrib(l: Int, size: Int, stride: Int, offset: Int, perInstance: Boolean) {
        GLES30.glEnableVertexAttribArray(l)
        GLES30.glVertexAttribPointer(l, size, GLES30.GL_FLOAT, false, stride * 4, offset * 4)
        GLES30.glVertexAttribDivisor(l, if (perInstance) 1 else 0)
    }
    override fun draw(verts: Int, instances: Int) = GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, verts, instances)
    override fun deleteBuffer(b: Int) = GLES30.glDeleteBuffers(1, intArrayOf(b), 0)
    override fun deleteVao(v: Int) = GLES30.glDeleteVertexArrays(1, intArrayOf(v), 0)
    override fun shadowTarget(size: Int): IntArray {
        val tex = gen { GLES30.glGenTextures(1, it, 0) }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        GLES30.glTexStorage2D(GLES30.GL_TEXTURE_2D, 1, GLES30.GL_DEPTH_COMPONENT24, size, size)
        for ((k, v) in intArrayOf(GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_TEXTURE_MAG_FILTER).map { it to GLES30.GL_LINEAR } +
            intArrayOf(GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_TEXTURE_WRAP_T).map { it to GLES30.GL_CLAMP_TO_EDGE } +
            (GLES30.GL_TEXTURE_COMPARE_MODE to GLES30.GL_COMPARE_REF_TO_TEXTURE)) GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, k, v)
        val old = currentTarget()
        val fbo = gen { GLES30.glGenFramebuffers(1, it, 0) }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, tex, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0); GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, old)
        return intArrayOf(fbo, tex)
    }
    override fun bindTarget(fbo: Int, w: Int, h: Int) { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo); GLES30.glViewport(0, 0, w, h) }
    override fun currentTarget() = gen { GLES30.glGetIntegerv(GLES30.GL_FRAMEBUFFER_BINDING, it, 0) }
    override fun bindShadow(tex: Int) { GLES30.glActiveTexture(GLES30.GL_TEXTURE0); GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex) }
    override fun clear(r: Float, g: Float, b: Float, color: Boolean) {
        GLES30.glDepthMask(true); GLES30.glClearColor(r, g, b, 1f)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT or if (color) GLES30.GL_COLOR_BUFFER_BIT else 0)
    }
    override fun depth(on: Boolean) { if (on) GLES30.glEnable(GLES30.GL_DEPTH_TEST) else GLES30.glDisable(GLES30.GL_DEPTH_TEST) }
    override fun blend(on: Boolean, write: Boolean) {
        if (on) { GLES30.glEnable(GLES30.GL_BLEND); GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA) } else GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glDepthMask(write)
    }
    override fun offset(on: Boolean) { if (on) { GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL); GLES30.glPolygonOffset(2f, 4f) } else GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL) }
}
