package com.taynotfound.maehnado.gl

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Affine 3x4-Matrix, zeilenweise. Operationen haengen hinten an, wie bei Canvas. */
class Aff {
    @JvmField val a = FloatArray(12)
    init { id() }
    fun id(): Aff { a.fill(0f); a[0] = 1f; a[5] = 1f; a[10] = 1f; return this }
    fun set(o: Aff): Aff { o.a.copyInto(a); return this }
    fun t(x: Float, y: Float, z: Float): Aff { for (r in 0..8 step 4) a[r + 3] += a[r] * x + a[r + 1] * y + a[r + 2] * z; return this }
    fun s(x: Float, y: Float = x, z: Float = x): Aff { for (r in 0..8 step 4) { a[r] *= x; a[r + 1] *= y; a[r + 2] *= z }; return this }
    private fun mix(p: Int, q: Int, c: Float, s: Float) { for (r in 0..8 step 4) { val u = a[r + p]; val v = a[r + q]; a[r + p] = c * u + s * v; a[r + q] = -s * u + c * v } }
    fun rx(w: Float): Aff { mix(1, 2, cos(w), sin(w)); return this }
    fun ry(w: Float): Aff { mix(2, 0, cos(w), sin(w)); return this }
    fun rz(w: Float): Aff { mix(0, 1, cos(w), sin(w)); return this }
}

/** 4x4, spaltenweise fuer GL. */
object Mat {
    fun mul(a: FloatArray, b: FloatArray) = FloatArray(16) { i -> val c = i / 4; val r = i % 4; (0..3).sumOf { (a[r + it * 4] * b[c * 4 + it]).toDouble() }.toFloat() }
    fun perspective(fovY: Float, aspect: Float, n: Float, f: Float) = FloatArray(16).also { val t = 1f / tan(fovY / 2); it[0] = t / aspect; it[5] = t; it[10] = (f + n) / (n - f); it[11] = -1f; it[14] = 2 * f * n / (n - f) }
    fun ortho(r: Float, n: Float, f: Float) = FloatArray(16).also { it[0] = 1 / r; it[5] = 1 / r; it[10] = -2 / (f - n); it[14] = -(f + n) / (f - n); it[15] = 1f }
    fun look(ex: Float, ey: Float, ez: Float, tx: Float, ty: Float, tz: Float): FloatArray {
        var fx = tx - ex; var fy = ty - ey; var fz = tz - ez
        var l = sqrt(fx * fx + fy * fy + fz * fz); fx /= l; fy /= l; fz /= l
        var sx = -fz; val sy = 0f; var sz = fx
        l = sqrt(sx * sx + sz * sz); sx /= l; sz /= l
        val ux = sy * fz - sz * fy; val uy = sz * fx - sx * fz; val uz = sx * fy - sy * fx
        return floatArrayOf(sx, ux, -fx, 0f, sy, uy, -fy, 0f, sz, uz, -fz, 0f, -(sx * ex + sy * ey + sz * ez), -(ux * ex + uy * ey + uz * ez), fx * ex + fy * ey + fz * ez, 1f)
    }
}

/** Baut Netze aus Grundkoerpern. Ecke: Position 3, Normale 3, Farbe 3, Art 1. */
class Builder {
    companion object {
        const val OWN = 0f      // eigene Farbe
        const val TINT1 = 1f    // mal erste Instanzfarbe
        const val TINT2 = 2f    // mal zweite Instanzfarbe
        const val LIGHT = 3f    // leuchtet selbst
        const val STRIDE = 10
        private const val TAU = (2 * PI).toFloat()
    }

    var data = FloatArray(4096); private set
    var n = 0; private set
    val m = Aff()
    private val saved = ArrayList<Aff>()
    fun push() { saved += Aff().set(m) }
    fun pop() { m.set(saved.removeAt(saved.size - 1)) }
    inline fun at(x: Float, y: Float, z: Float, f: Builder.() -> Unit) { push(); m.t(x, y, z); f(); pop() }

    fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, col: Int, kind: Float) {
        if (n + STRIDE > data.size) data = data.copyOf(data.size * 2)
        val a = m.a
        val sx = a[0] * a[0] + a[4] * a[4] + a[8] * a[8]; val sy = a[1] * a[1] + a[5] * a[5] + a[9] * a[9]; val sz = a[2] * a[2] + a[6] * a[6] + a[10] * a[10]
        val ux = nx / sx; val uy = ny / sy; val uz = nz / sz
        val px = a[0] * ux + a[1] * uy + a[2] * uz; val py = a[4] * ux + a[5] * uy + a[6] * uz; val pz = a[8] * ux + a[9] * uy + a[10] * uz
        val l = 1f / sqrt(px * px + py * py + pz * pz).coerceAtLeast(1e-6f)
        data[n++] = a[0] * x + a[1] * y + a[2] * z + a[3]; data[n++] = a[4] * x + a[5] * y + a[6] * z + a[7]; data[n++] = a[8] * x + a[9] * y + a[10] * z + a[11]
        data[n++] = px * l; data[n++] = py * l; data[n++] = pz * l
        data[n++] = (col shr 16 and 255) / 255f; data[n++] = (col shr 8 and 255) / 255f; data[n++] = (col and 255) / 255f; data[n++] = kind
    }

    /** Ebenes Viereck, die Normale zeigt weg von (rx, ry, rz). */
    fun quad(p: FloatArray, col: Int, kind: Float, rx: Float, ry: Float, rz: Float) {
        val ax = p[3] - p[0]; val ay = p[4] - p[1]; val az = p[5] - p[2]; val bx = p[p.size - 3] - p[0]; val by = p[p.size - 2] - p[1]; val bz = p[p.size - 1] - p[2]
        var nx = ay * bz - az * by; var ny = az * bx - ax * bz; var nz = ax * by - ay * bx
        if (nx * (p[0] - rx) + ny * (p[1] - ry) + nz * (p[2] - rz) < 0) { nx = -nx; ny = -ny; nz = -nz }
        for (i in 1 until p.size / 3 - 1) for (k in intArrayOf(0, i, i + 1)) v(p[k * 3], p[k * 3 + 1], p[k * 3 + 2], nx, ny, nz, col, kind)
    }

    fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, col: Int, kind: Float = OWN) {
        val cx = (x0 + x1) / 2; val cy = (y0 + y1) / 2; val cz = (z0 + z1) / 2
        quad(floatArrayOf(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0), col, kind, cx, cy, cz); quad(floatArrayOf(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1), col, kind, cx, cy, cz)
        quad(floatArrayOf(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0), col, kind, cx, cy, cz); quad(floatArrayOf(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0), col, kind, cx, cy, cz)
        quad(floatArrayOf(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1), col, kind, cx, cy, cz); quad(floatArrayOf(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1), col, kind, cx, cy, cz)
    }

    /** Kasten mit runden Kanten, Mitte (cx,cy,cz), halbe Kanten h, Radius r. */
    fun soft(cx: Float, cy: Float, cz: Float, hx: Float, hy: Float, hz: Float, round: Float, col: Int, kind: Float = OWN) {
        val r = minOf(round, minOf(hx, hy, hz) * .98f)
        val h = floatArrayOf(hx, hy, hz)
        val p = FloatArray(3); val q = FloatArray(3)
        fun point(axis: Int, sg: Float, u: Int, w: Int) {
            val ua = (axis + 1) % 3; val wa = (axis + 2) % 3
            fun g(k: Int, e: Float) = when (k) { 0 -> -e; 1 -> -(e - r); 2 -> e - r; else -> e }
            p[axis] = sg * h[axis]; p[ua] = g(u, h[ua]); p[wa] = g(w, h[wa])
            var l = 0f
            for (i in 0..2) { val inner = p[i].coerceIn(-(h[i] - r), h[i] - r); q[i] = p[i] - inner; p[i] = inner; l += q[i] * q[i] }
            l = sqrt(l); for (i in 0..2) { q[i] /= l; p[i] += q[i] * r }
            v(cx + p[0], cy + p[1], cz + p[2], q[0], q[1], q[2], col, kind)
        }
        for (axis in 0..2) for (sg in floatArrayOf(-1f, 1f)) for (u in 0..2) for (w in 0..2) {
            point(axis, sg, u, w); point(axis, sg, u + 1, w); point(axis, sg, u + 1, w + 1); point(axis, sg, u, w); point(axis, sg, u + 1, w + 1); point(axis, sg, u, w + 1)
        }
    }

    /** Drehkoerper um die y-Achse, prof = r0,y0,r1,y1,... */
    fun lathe(prof: FloatArray, seg: Int, col: Int, kind: Float = OWN) {
        val k = prof.size / 2
        val nr = FloatArray(k); val ny = FloatArray(k)
        for (i in 0 until k) {
            val a = maxOf(0, i - 1); val b = minOf(k - 1, i + 1)
            val dr = prof[b * 2] - prof[a * 2]; val dy = prof[b * 2 + 1] - prof[a * 2 + 1]; val l = sqrt(dr * dr + dy * dy).coerceAtLeast(1e-5f)
            nr[i] = dy / l; ny[i] = -dr / l
        }
        fun p(i: Int, s: Int) { val w = s * TAU / seg; val c = cos(w); val d = sin(w); v(prof[i * 2] * c, prof[i * 2 + 1], prof[i * 2] * d, nr[i] * c, ny[i], nr[i] * d, col, kind) }
        for (i in 0 until k - 1) for (s in 0 until seg) { p(i, s); p(i + 1, s); p(i + 1, s + 1); p(i, s); p(i + 1, s + 1); p(i, s + 1) }
    }

    fun ball(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, col: Int, kind: Float = OWN, seg: Int = 12, rings: Int = 8) = at(cx, cy, cz) {
        m.s(rx, ry, rz)
        lathe(FloatArray((rings + 1) * 2) { val w = -PI.toFloat() / 2 + PI.toFloat() * (it / 2) / rings; if (it % 2 == 0) cos(w).coerceAtLeast(0f) else sin(w) }, seg, col, kind)
    }

    /** Zylinder oder Kegelstumpf mit flachen Deckeln. */
    fun cyl(x: Float, z: Float, r0: Float, r1: Float, y0: Float, y1: Float, col: Int, kind: Float = OWN, seg: Int = 10) = at(x, 0f, z) {
        val l = sqrt((y1 - y0) * (y1 - y0) + (r0 - r1) * (r0 - r1)); val nr = abs(y1 - y0) / l; val ny = (r0 - r1) / l
        for (s in 0 until seg) {
            val a = s * TAU / seg; val b = (s + 1) * TAU / seg; val ca = cos(a); val sa = sin(a); val cb = cos(b); val sb = sin(b)
            v(r0 * ca, y0, r0 * sa, nr * ca, ny, nr * sa, col, kind); v(r1 * ca, y1, r1 * sa, nr * ca, ny, nr * sa, col, kind); v(r1 * cb, y1, r1 * sb, nr * cb, ny, nr * sb, col, kind)
            v(r0 * ca, y0, r0 * sa, nr * ca, ny, nr * sa, col, kind); v(r1 * cb, y1, r1 * sb, nr * cb, ny, nr * sb, col, kind); v(r0 * cb, y0, r0 * sb, nr * cb, ny, nr * sb, col, kind)
            if (r1 > .01f) { v(0f, y1, 0f, 0f, 1f, 0f, col, kind); v(r1 * ca, y1, r1 * sa, 0f, 1f, 0f, col, kind); v(r1 * cb, y1, r1 * sb, 0f, 1f, 0f, col, kind) }
            if (r0 > .01f) { v(0f, y0, 0f, 0f, -1f, 0f, col, kind); v(r0 * ca, y0, r0 * sa, 0f, -1f, 0f, col, kind); v(r0 * cb, y0, r0 * sb, 0f, -1f, 0f, col, kind) }
        }
    }

    /** Ring in der x/y-Ebene, Achse z. */
    fun torus(big: Float, small: Float, col: Int, kind: Float = OWN, seg: Int = 16, side: Int = 8) {
        fun p(i: Int, j: Int) { val a = i * TAU / seg; val b = j * TAU / side; val q = big + small * cos(b); v(q * cos(a), q * sin(a), small * sin(b), cos(a) * cos(b), sin(a) * cos(b), sin(b), col, kind) }
        for (i in 0 until seg) for (j in 0 until side) { p(i, j); p(i + 1, j); p(i + 1, j + 1); p(i, j); p(i + 1, j + 1); p(i, j + 1) }
    }

    /** Kette aus Kugeln und Kegelstuempfen entlang x,y,z,r-Punkten. Fuer Hoerner, Aeste, Arme. */
    fun tube(pts: FloatArray, col: Int, kind: Float = OWN, seg: Int = 8) {
        for (i in 0 until pts.size / 4) {
            val x = pts[i * 4]; val y = pts[i * 4 + 1]; val z = pts[i * 4 + 2]; val r = pts[i * 4 + 3]
            ball(x, y, z, r, r, r, col, kind, seg, 5)
            if (i == 0) continue
            val dx = x - pts[i * 4 - 4]; val dy = y - pts[i * 4 - 3]; val dz = z - pts[i * 4 - 2]; val l = sqrt(dx * dx + dy * dy + dz * dz)
            at(pts[i * 4 - 4], pts[i * 4 - 3], pts[i * 4 - 2]) {
                m.ry(kotlin.math.atan2(dx, dz)); m.rx(kotlin.math.acos((dy / l).coerceIn(-1f, 1f)))
                cyl(0f, 0f, pts[i * 4 - 1], r, 0f, l, col, kind, seg)
            }
        }
    }

    /** Satteldach, First entlang x. */
    fun gable(x0: Float, x1: Float, y0: Float, y1: Float, z: Float, col: Int, kind: Float, steps: Int = 4) {
        for (sg in floatArrayOf(-1f, 1f)) for (k in 0 until steps) {
            // Ziegelreihen: jede liegt etwas ueber der naechsttieferen
            val u0 = k / steps.toFloat(); val u1 = (k + 1.12f) / steps
            val za = sg * z * u0; val zb = sg * z * u1; val ya = y1 - (y1 - y0) * u0; val yb = y1 - (y1 - y0) * u1
            quad(floatArrayOf(x0, ya + 1.4f, za, x1, ya + 1.4f, za, x1, yb + 2.4f, zb, x0, yb + 2.4f, zb), col, kind, 0f, y0 - 40f, 0f)
            quad(floatArrayOf(x0, yb + 2.4f, zb, x1, yb + 2.4f, zb, x1, yb, zb, x0, yb, zb), col, kind, 0f, y0, 0f)
            for (x in floatArrayOf(x0, x1)) quad(floatArrayOf(x, ya + 1.4f, za, x, yb + 2.4f, zb, x, yb - 1f, zb, x, ya - 2f, za), col, kind, 0f, y0, 0f)
        }
    }
}
