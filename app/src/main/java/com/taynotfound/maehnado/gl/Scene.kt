package com.taynotfound.maehnado.gl

import com.taynotfound.maehnado.Prop
import com.taynotfound.maehnado.Stuff
import com.taynotfound.maehnado.Swarm
import com.taynotfound.maehnado.Sewer
import com.taynotfound.maehnado.Ram
import com.taynotfound.maehnado.HatStack
import com.taynotfound.maehnado.Golf
import com.taynotfound.maehnado.Moon
import com.taynotfound.maehnado.Night
import com.taynotfound.maehnado.Actor
import com.taynotfound.maehnado.Culture
import com.taynotfound.maehnado.Cut
import com.taynotfound.maehnado.Doom
import com.taynotfound.maehnado.Era
import com.taynotfound.maehnado.Form
import com.taynotfound.maehnado.Hero
import com.taynotfound.maehnado.Look
import com.taynotfound.maehnado.Magic
import com.taynotfound.maehnado.Reel
import com.taynotfound.maehnado.Sight
import com.taynotfound.maehnado.Style
import com.taynotfound.maehnado.tale
import com.taynotfound.maehnado.Bit
import com.taynotfound.maehnado.Boss
import com.taynotfound.maehnado.Event
import com.taynotfound.maehnado.Film
import com.taynotfound.maehnado.Fit
import com.taynotfound.maehnado.Junk
import com.taynotfound.maehnado.Line
import com.taynotfound.maehnado.Side
import com.taynotfound.maehnado.Kind
import com.taynotfound.maehnado.Phase
import com.taynotfound.maehnado.Projectile
import com.taynotfound.maehnado.Shot
import com.taynotfound.maehnado.Sim
import com.taynotfound.maehnado.Theme
import com.taynotfound.maehnado.Thing
import com.taynotfound.maehnado.Who
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Kamera. Wird auch von der Bedienoberflaeche genutzt, um Texte an Figuren zu heften. */
class Camera {
    companion object { const val FOV = .80f }
    var ex = 0f; var ey = 900f; var ez = 900f
    var tx = 0f; var ty = 0f; var tz = 0f
    var aspect = .46f
    /** Schieflage, fuer Bilder, bei denen man sich nicht wohl fuehlen soll. */
    var roll = 0f
    var vp = FloatArray(16)
    val right = FloatArray(3); val up = FloatArray(3); val back = FloatArray(3)
    private val q = FloatArray(2)

    fun update() {
        val c = cos(roll); val q = sin(roll)
        val v = Mat.look(ex, ey, ez, tx, ty, tz).let { if (roll == 0f) it else Mat.mul(FloatArray(16).also { z -> z[0] = c; z[1] = q; z[4] = -q; z[5] = c; z[10] = 1f; z[15] = 1f }, it) }
        for (i in 0..2) { right[i] = v[i * 4]; up[i] = v[i * 4 + 1]; back[i] = v[i * 4 + 2] }
        vp = Mat.mul(Mat.perspective(FOV, aspect, 20f, 6000f), v)
    }

    /** Bildposition 0..1, oder null hinter der Kamera. */
    fun project(x: Float, y: Float, z: Float): FloatArray? {
        val w = vp[3] * x + vp[7] * y + vp[11] * z + vp[15]
        if (w < 1f) return null
        q[0] = ((vp[0] * x + vp[4] * y + vp[8] * z + vp[12]) / w + 1) / 2; q[1] = (1 - (vp[1] * x + vp[5] * y + vp[9] * z + vp[13]) / w) / 2
        return q
    }
}

/** Was das Spiel von der Szene sehen will. */
class Shoot(val sim: Sim, val t: Float, val dt: Float, val attract: Boolean, val endT: Float, val height: Float, val veil: Float, val reel: Reel? = null)

/** Form des Trichters, identisch zum Vertex-Shader. */
internal class Funnel {
    var x = 0f; var z = 0f; var y = 0f; var r = 40f; var h = 130f; var t = 0f; var lx = 0f; var lz = 0f
    fun rad(u: Float) = r * (.26f + .98f * u.pow(1.25f))
    fun cx(u: Float) = x + sin(t * 3.6f + u * 5.2f) * r * .16f * (.25f + u) + lx * u * u * r * 1.1f
    fun cz(u: Float) = z + cos(t * 3.1f + u * 4.4f) * r * .16f * (.25f + u) + lz * u * u * r * 1.1f
}

class Scene(private val gl: Gl, private val shadowSize: Int = 1536) {
    internal companion object {
        const val INST = 24
        const val TAU = (2 * PI).toFloat()
        const val WHITE = 0xFFFFFF
    }

    private class Batch { var data = FloatArray(INST * 16); var n = 0; var vbo = 0; var vao = 0 }
    private class Mesh(val vbo: Int, var verts: Int) { val layers = arrayOf(Batch(), Batch(), Batch()) }

    val cam = Camera()
    private val modelP = gl.program(Shaders.MODEL_VS, Shaders.MODEL_FS)
    private val depthP = gl.program(Shaders.DEPTH_VS, Shaders.DEPTH_FS)
    private val stormP = gl.program(Shaders.STORM_VS, Shaders.STORM_FS)
    private val backP = gl.program(Shaders.BACK_VS, Shaders.BACK_FS)
    private val locs = HashMap<Long, Int>()
    private val meshes: Array<Mesh>
    private var ground: Mesh? = null
    private var groundOf: Sim? = null
    private var groundData: Builder? = null
    private val stormVao: Int; private val stormVerts: Int
    private val quadVao: Int
    private val shadow = gl.shadowTarget(shadowSize)
    internal val m = Aff(); internal val k = Aff(); internal val j = Aff()
    internal var layer = 0
    /** Eigener Sturm, dazu in den DLCs der des Gegners. */
    private val own = Funnel(); private val twin = Funnel()
    internal var f = own
    private var twinOn = false
    internal var shot: Shoot? = null
    internal val stage = Stage(this)
    /** Buehnenbild ohne Stadt: eigene Farben, kein Boden. */
    internal var set: FloatArray? = null
    /** Was nur an diesem Ort steht: Wahrzeichen, Haeuser, Kleidung. */
    private val local = LinkedHashMap<Model, Builder>()
    internal var folk = Culture.RUHR; private set
    private var heroYaw = 0f; private var heroStep = 0f
    private var camX = 0f; private var camZ = 0f; private var camD = 0f; internal var lookX = 0f; internal var lookZ = 0f
    internal var rage = 0f

    init {
        meshes = Array(Model.entries.size) { i -> val b = Builder(); Model.entries[i].make(b); mesh(b) }
        // Trichter: Winkel x Hoehe
        val seg = 44; val rings = 34; val d = FloatArray(seg * rings * 18); var n = 0
        for (r in 0 until rings) for (s in 0 until seg) for ((ds, dr) in arrayOf(0 to 0, 0 to 1, 1 to 1, 0 to 0, 1 to 1, 1 to 0)) { d[n++] = (s + ds) * TAU / seg; d[n++] = (r + dr) / rings.toFloat(); d[n++] = 0f }
        stormVerts = n / 3; stormVao = plain(d, n)
        quadVao = plain(floatArrayOf(-1f, -1f, 0f, 3f, -1f, 0f, -1f, 3f, 0f), 9)
    }

    private fun plain(d: FloatArray, n: Int): Int { val v = gl.vao(); gl.bindVao(v); gl.upload(gl.vbo(), d, n, false); gl.attrib(0, 3, 3, 0, false); return v }
    private fun mesh(b: Builder): Mesh { gl.bindVao(0); val v = gl.vbo(); gl.upload(v, b.data, b.n, false); return Mesh(v, b.n / Builder.STRIDE) }
    private fun loc(p: Int, n: String) = locs.getOrPut(p.toLong() shl 32 or (n.hashCode().toLong() and 0xFFFFFFFFL)) { gl.loc(p, n) }

    // ---------------------------------------------------------------- Einsammeln

    internal fun put(md: Model, a: Aff, c1: Int = WHITE, c2: Int = WHITE, bx: Float = 0f, bz: Float = 0f, ice: Float = 0f, flash: Float = 0f, glow: Float = 0f) {
        val b = meshes[md.ordinal].layers[layer]
        var o = b.n * INST
        if (o + INST > b.data.size) b.data = b.data.copyOf(b.data.size * 2)
        val d = b.data
        a.a.copyInto(d, o); o += 12
        d[o++] = (c1 shr 16 and 255) / 255f; d[o++] = (c1 shr 8 and 255) / 255f; d[o++] = (c1 and 255) / 255f; d[o++] = bx
        d[o++] = (c2 shr 16 and 255) / 255f; d[o++] = (c2 shr 8 and 255) / 255f; d[o++] = (c2 and 255) / 255f; d[o++] = bz
        d[o++] = ice; d[o++] = flash; d[o++] = glow; d[o] = 0f
        b.n++
    }

    internal fun lift(x: Float, z: Float): Float {
        val s = shot!!.sim
        if (x < 0f || z < 0f || x > s.size || z > s.size) return 0f
        return if (x % Sim.CELL > Sim.STREET - 6f && z % Sim.CELL > Sim.STREET - 6f) Ground.LIFT else 0f
    }

    /** Haeuser und Kleidung einer Gegend bereitlegen. */
    private fun dress(c: Culture) {
        folk = c
        for (v in 0..1) local[HOMES[v]] = Builder().also { it.house(c, v) }
        local[Model.FLATS] = Builder().also { it.block(c) }; local[Model.HIGHRISE] = Builder().also { it.tower(c) }
        c.fits.forEachIndexed { i, f -> if (c.fits.indexOf(f) == i) local[FITS[i]] = Builder().also { it.fit(f) } }
        c.guard?.let { f -> local[Model.FIT_GUARD] = Builder().also { it.fit(f) } }
    }

    fun collect(sh: Shoot, aspect: Float) {
        shot = sh
        val s = sh.sim
        for (ms in meshes) for (b in ms.layers) b.n = 0
        layer = 0
        if (groundOf !== s) {
            groundOf = s
            groundData = Ground.build(s.size, s.cells, Sim.CELL, Sim.STREET, Sim.BLOCK, s.level.region.theme, s.level.era)
            local[Model.SIGHT] = Builder().also { it.sight(s.level.sight) }; dress(s.level.culture); local[Model.GATE] = Builder().also { it.hellgate(s.inferno.gate.maw) }
            for (n in 0..3) local[LOTS[n]] = Ground.lot(n, s.level.region.theme, s.level.era)
            camD = 0f; rage = 0f
        }
        val reel = sh.reel; set = null; cam.roll = 0f; twinOn = false; f = own
        if (reel != null && (reel.cut == Cut.STORY || reel.cut == Cut.CHIEFS || reel.cut == Cut.FINALE)) { cam.aspect = aspect; stage.play(sh, reel); return }
        rage += ((if (s.frenzy > 0f) 1f else 0f) - rage) * min(1f, sh.dt * 7f)
        val sp = s.speed()
        val dying = if (s.phase == Phase.LOST) max(0f, 1f - sh.endT * 1.4f) else 1f
        f.x = s.x; f.z = s.y; f.y = lift(s.x, s.y); f.t = sh.t; f.r = s.r * dying * (1f + .1f * s.kick); f.h = f.r * 3.5f
        lookX += (s.vx / sp - lookX) * min(1f, sh.dt * 7f); lookZ += (s.vy / sp - lookZ) * min(1f, sh.dt * 7f)
        // Lehnt sich vom Betrachter weg, sonst saehe man nur in den Schlund
        val shy = if (sh.attract) 0f else .95f
        f.lx = -lookX * .8f; f.lz = -lookZ * .55f - shy
        camera(sh, s, aspect)
        if (reel != null) { cam.aspect = aspect; stage.close(reel) }
        val cx = if (reel != null) stage.x else s.x; val cz = if (reel != null) stage.z else s.y
        val me = reel?.debut?.own == true
        fun free(x: Float, z: Float, w: Float) = reel == null || stage.free(x, z, w)

        val near = if (sh.attract) 620f else 350f + s.r * 2; val far = if (sh.attract) 1500f else 760f + s.r * 3
        fun seen(x: Float, z: Float, w: Float = 0f) = abs(x - cx) < near + w + (cz - z).coerceAtLeast(0f) * .35f && z - cz < 520f + w && cz - z < far + w
        for ((n, b) in s.blocks.withIndex()) if (seen(b.x + Sim.BLOCK / 2, b.y + Sim.BLOCK / 2, Sim.BLOCK * .6f)) put(LOTS[if (b.park) 3 else n * 7 % 3], m.id().t(b.x, 0f, b.y))
        for (th in s.things) if ((th.alive || th.hollow || th.fall < 1f && th.kind >= Kind.WALL) && seen(th.x, th.y) && free(th.x, th.y, max(th.w, th.d) * .6f)) thing(th, s, sh.t)
        for (a in s.actors) if (seen(a.x, a.y) && (reel == null || a === reel.debut?.who && reel.cut == Cut.DEBUT || a !== reel.debut?.who && free(a.x, a.y, 14f))) actor(a, s, sh)
        if (reel != null && reel.cut == Cut.HORROR) stage.lurk(reel, sh.t)
        strikes(s, sh.t)
        s.inferno.let { q ->
            if (q.open && seen(q.x, q.y)) { put(Model.GATE, m.id().t(q.x, 0f, q.y).s(1.12f), folk.walls[0] and WHITE, folk.roofs[0] and WHITE, glow = .06f + .05f * sin(sh.t * 6f))
                for (i in 0..13) { val u = (sh.t * .6f + i * .0714f) % 1f; val a = i * 2.4f; put(Model.CUBE, m.id().t(q.x + cos(a) * (14f + 18f * u), 6f + u * 92f, q.y + 8f + sin(a) * 16f).ry(sh.t * 4f + i).rz(.78f).s(4f * (1f - u) + .4f), if (i % 2 == 0) 0xFF7A1E else 0xFFD23A, glow = 1f) } }
            if (q.blaze > 0f) for (i in 0..19) { val u = (sh.t * 1.1f + i * .05f) % 1f; val a = i * 2.4f + sh.t * 5f; val rr = f.rad(u) * 1.12f; put(Model.FLAME, m.id().t(f.cx(u) + cos(a) * rr, f.y + f.h * u, f.cz(u) + sin(a) * rr).ry(-a).s(1.5f - u * .5f), glow = .7f) }
        }
        network(s, sh.t) { x, z -> seen(x, z) }
        for (q in s.shots) projectile(q, s, sh.t)
        s.hero?.craft?.props?.forEach { if (seen(it.x, it.y)) prop(it, sh.t) }
        for (q in s.marks) if (seen(q.x, q.y)) {
            m.id().t(q.x, lift(q.x, q.y) + (if (q.puddle) .6f + (q.x % 1f) * .3f else .2f), q.y)
            if (q.puddle) put(Model.PUDDLE, m.s(q.w / 2, 1f, q.d / 2), q.color) else put(Model.RUBBLE, m.s(q.w, 62f, q.d), q.color)
        }
        for (q in s.rings) { val u = q.age / .7f; for (i in 0 until 26) { val a = i * TAU / 26; val z = 9f * (1.1f - u); put(Model.PUFF, m.id().t(q.x + cos(a) * q.r * u, 4f + sin(u * 3.1f) * 12f, q.y + sin(a) * q.r * u).s(z), 0xC5EEFC, glow = .3f) } }
        for (p in s.particles) if (p.life > 0f && seen(p.x, p.y)) {
            val u = p.life / p.max; m.id().t(p.x, lift(p.x, p.y) + p.z + 2f, p.y)
            when (p.type) {
                Bit.DUST -> if (sh.reel?.debut?.gate != true) put(Model.PUFF, m.s(p.size * 1.25f * sin(min(1f, u * 1.3f) * 1.57f)), p.color)
                Bit.CHUNK -> put(Model.CUBE, m.rx(p.life * 7f + p.x).ry(p.life * 5f).s(p.size * 1.5f * min(1f, u * 3f)), p.color)
                Bit.BRAIN -> put(Model.BRAIN, m.ry(p.life * 6f).rx(p.life * 9f).s(p.size * .8f * min(1f, u * 3f)))
                Bit.SPARK -> put(Model.CUBE, m.s(p.size), WHITE, glow = 1f)
                else -> put(Model.PUFF, m.s(p.size * .7f * min(1f, u * 3f)), p.color)
            }
        }
        for (g in s.sucked) {
            val e = g.age * g.age; val a = g.age * 6.5f + g.x; val w = sin(g.age * PI.toFloat()) * f.r * 1.5f
            m.id().t(g.x + (f.cx(.6f) - g.x) * e + cos(a) * w, 8f + (f.h * .62f) * g.age + sin(g.age * 3.1f) * 26f, g.y + (f.cz(.6f) - g.y) * e + sin(a) * w).ry(g.age * 9f).rx(g.age * 11f).s(1.25f - g.age * .3f)
            junk(g.type, g.color, sh.t, g.variant)
        }
        val h = s.level.hero
        if (dying > .06f && (me || free(s.x, s.y, s.r))) if (h == null) storm(s, sh.t) else hero(h, s, sh, dying)
        s.out.twin?.takeIf { !it.gone && (it === reel?.debut?.who || free(it.x, it.y, s.out.girth)) && seen(it.x, it.y) }?.let { a ->
            f = twin; twinOn = true; f.x = a.x; f.z = a.y; f.y = lift(a.x, a.y); f.t = sh.t; f.r = s.out.girth; f.h = f.r * 3.5f; f.lx = -a.vx / 160f; f.lz = -a.vy / 160f - .7f
            storm(s, sh.t, true); f = own
        }
        if (h != null || reel != null && !me && !free(s.x, s.y, s.r)) f.r = 0f
        for (b in s.bolts) bolt(b.x, b.y, b.seed, b.age)
        surroundings(s, sh)
        layer = 2
        if (!sh.attract && s.phase != Phase.RUN) if (s.phase == Phase.WON) winner(sh) else loser(sh)
        layer = 0
    }

    private fun camera(sh: Shoot, s: Sim, aspect: Float) {
        cam.aspect = aspect
        val half = tan(Camera.FOV / 2)
        if (sh.attract) {
            val a = sin(sh.t * .13f) * .65f + .15f; val d = 560f / (min(aspect, .8f) / .46f).coerceAtLeast(.8f)
            cam.tx = s.x; cam.ty = 128f; cam.tz = s.y
            cam.ex = s.x + sin(a) * d; cam.ey = 235f + 40f * sin(sh.t * .21f); cam.ez = s.y + cos(a) * d
        } else {
            // Blick voraus, weich nachgezogen, mit Stoss bei grossen Treffern
            val want = (178f + (s.r - 33f) * 2.3f) / (half * min(aspect, .72f))
            val snap = camD == 0f; val e = if (snap) 1f else min(1f, sh.dt * 4.5f)
            camD += (want - camD) * (if (snap) 1f else min(1f, sh.dt * 2f))
            val gx = (s.x + s.vx * .3f).coerceIn(120f, s.size - 120f); val gz = (s.y + s.vy * .24f).coerceIn(190f, s.size - 235f)
            camX += (gx - camX) * e; camZ += (gz - camZ) * e
            val d = camD * (1f - .1f * s.kick * s.kick); val pitch = .80f
            val qx = sin(sh.t * 71f) * s.shake * .8f; val qy = cos(sh.t * 83f) * s.shake * .8f
            cam.tx = camX + qx; cam.ty = 40f + qy; cam.tz = camZ - 52f
            cam.ex = cam.tx + sin(sh.t * .3f) * 14f; cam.ey = cam.ty + sin(pitch) * d; cam.ez = cam.tz + cos(pitch) * d
        }
        cam.update()
    }

    private fun thing(th: Thing, s: Sim, t: Float) {
        val th0 = s.level.region.theme
        val dx = s.x - th.x; val dz = s.y - th.y; val d = hypot(dx, dz).coerceAtLeast(1f)
        val hurt = th.alive && th.hurt > 0f
        m.id().t(th.x + if (hurt) sin(t * 90f) * 1.6f else 0f, lift(th.x, th.y), th.y)
        if (th.kind == Kind.TREE || th.kind == Kind.BENCH) {
            val pull = (1f - d / 270f).coerceIn(0f, 1f); val sway = sin(t * 2.2f + th.variant) * 5f
            val bx = dx / d * pull * 95f + sway; val bz = dz / d * pull * 70f
            m.ry(th.variant * .7f)
            if (th.kind == Kind.BENCH) { put(Model.BENCH, m); return }
            m.s(.85f + th.variant % 5 * .09f)
            when (th0.tree) {
                Theme.Tree.ROUND -> put(Model.TREE, m, intArrayOf(0x6FA544, 0x86B548, 0x5C9650, 0xE0A23C)[if (th.variant % 11 == 0) 3 else th.variant % 3], bx = bx, bz = bz)
                Theme.Tree.FIR -> put(Model.FIR, m, if (th.variant % 2 == 0) 0x3F7A54 else 0x4E8C5E, bx = bx, bz = bz)
                Theme.Tree.PALM -> put(Model.PALM, m, if (th.variant % 2 == 0) 0x57A24C else 0x6DB04A, bx = bx, bz = bz)
                Theme.Tree.CACTUS -> put(Model.CACTUS, m, 0x5FA05A, bx = bx * .6f, bz = bz * .6f)
                Theme.Tree.SPIKE -> put(Model.SPIKES, m)
                Theme.Tree.CORAL -> put(Model.CORAL, m, intArrayOf(0xF0607E, 0xF59A3C, 0xA86BD6, 0xF2C53D)[th.variant % 4], bx = bx * .8f + sin(t * 1.3f + th.variant) * 9f, bz = bz * .8f)
                Theme.Tree.FLAG -> put(Model.FLAG, m, intArrayOf(0xD8222A, 0x2F6E8E, 0x5E9A45)[th.variant % 3], bx = bx, bz = bz)
                Theme.Tree.FLAME -> put(Model.FLAME, m.s(1f, 1f + .16f * sin(t * 9f + th.variant), 1f), bx = bx + sin(t * 7f + th.variant) * 12f, bz = bz)
                Theme.Tree.KRISTALL -> put(Model.CRYSTAL, m, intArrayOf(0x35C4B8, 0xE86AB0, 0xB8A8E8, 0xF2BE3A)[th.variant % 4], glow = .12f)
                Theme.Tree.CHRISTBAUM -> put(Model.TANNE, m, if (th.variant % 2 == 0) 0x2E7A4A else 0x3A8A58, bx = bx, bz = bz)
                Theme.Tree.LOLLY -> put(Model.LOLLY, m, intArrayOf(0xE8455A, 0x5CB8A8, 0xF0A04B, 0xA86BD6)[th.variant % 4], bx = bx, bz = bz)
            }
            return
        }
        val pole = when (th.kind) { Kind.MAST -> Model.MAST; Kind.HYDRANT -> Model.HYDRANT; Kind.GASKASTEN -> Model.GASBOX; Kind.KRAFTWERK -> Model.POWER_PLANT; Kind.WASSERTURM -> Model.WATER_TOWER; Kind.GASTANK -> Model.GAS_TANK; else -> null }
        if (pole != null) { val lean = (1f - d / 210f).coerceIn(0f, 1f); m.rz(-dx / d * lean * .22f * (1f + .4f * sin(t * 19f))); put(pole, m, bx = dx / d * lean * 14f, bz = dz / d * lean * 10f); return }
        if (th.kind == Kind.CAR) {
            // Autos rutschen und wackeln, bevor sie abheben
            val pull = (1f - d / 190f).coerceIn(0f, 1f)
            m.ry((if (th.w > th.d) 1.5708f else 0f) + (if (th.variant % 2 == 0) PI.toFloat() else 0f)); m.rz(sin(t * 22f + th.variant) * pull * .16f); m.t(0f, pull * pull * 7f, 0f)
            put(if (s.level.era?.cars == false) Model.CART else Model.CAR, m, s.carColor(th.variant)); return
        }
        if (th.kind == Kind.WALL) {
            if (th.d > th.w) m.ry(1.5708f); m.s(1.7f, 1.3f * (1f - th.fall), 1.5f)
            val e = s.level.era
            when { e == Era.NEOBOTTROP -> put(Model.FIELD, m); e != null && (e.style == Style.LANGHAUS || e.style == Style.FACHWERK || e.style == Style.HUETTE) -> put(Model.PALISADE, m, 0xB8844E); else -> put(Model.BAGS, m, if (e == Era.BERLIN1989) 0xBEBAB2 else if (th0 == Theme.ICE) 0xEAF4F8 else 0xE6CD92) }
            return
        }
        // Ohne Strom steht das Haus im Dunkeln
        val dark = !s.grid.on(Line.STROM, th.x, th.y); val empty = th.hollow && !th.alive
        fun dim(c: Int) = if (empty) ((c shr 16 and 255) * 2 / 7 shl 16) or ((c shr 8 and 255) * 2 / 7 shl 8) or ((c and 255) * 3 / 8) else if (!dark) c else ((c shr 16 and 255) * 11 / 20 shl 16) or ((c shr 8 and 255) * 11 / 20 shl 8) or ((c and 255) * 14 / 20)
        val wall = dim(folk.walls[th.variant % folk.walls.size]); val roof = dim(folk.roofs[th.variant % 3])
        if (th.alive && th.people > 0 && th.sick) for (q in 0..2) { val u = (t * .4f + q * .33f + th.variant * .1f) % 1f; put(Model.PUFF, k.id().t(th.x + sin(u * 5f + q) * 12f, th.h + 6f + u * 34f, th.y).s(8f * sin(u * 3.1f)), Side.SEUCHE.color) }
        if (th.alive && th.fire > 0f) for (q in 0..2) put(Model.FLAME, k.id().t(th.x + (q - 1) * th.w * .3f, th.h * (if (q == 1) .85f else .5f), th.y + th.d * (if (q == 1) .1f else .45f)).s(1.1f, 1.1f + .3f * sin(t * 11f + q * 2 + th.variant), 1.1f), bx = sin(t * 8f + q) * 14f)
        val give = when (th.kind) { Kind.HOUSE -> 42f; Kind.BLOCK -> 28f; Kind.TOWER -> 11f; else -> 7f }
        val pull = if (hurt) 1f + .35f * sin(t * 34f) else (1f - d / (150f + s.r)).coerceIn(0f, 1f) * .35f * (1f + .6f * sin(t * 27f + th.x))
        val bx = dx / d * give * pull; val bz = dz / d * give * pull * .8f
        if (th.hollow && !th.alive) m.s(1.02f, .97f, 1.02f)
        else if (!th.alive) { val u = th.fall; m.rz(sin(th.variant.toFloat()) * u * .5f).rx(u * .25f * if (th.variant % 2 == 0) 1f else -1f).s(1f + u * .22f, max(.02f, 1f - u * u), 1f + u * .22f) }
        else if (hurt) { val q = sin(t * 34f) * .025f; m.s(1f - q, 1f + q * 1.6f, 1f - q) }
        val flash = if (hurt && (t * 18f).toInt() % 3 == 0) .13f else 0f
        // Was den Sturm verdeckt, wird durchsichtig
        val hides = !shot!!.attract && th.alive && dz < 0f && -dz < th.h * 1.15f + 12f && abs(dx) < th.w * .5f + s.r * .8f && th.h > 60f
        if (hides) layer = 1
        when (th.kind) {
            Kind.HOUSE -> {
                val mine = when (th.tier) { 0 -> Model.TENT; 1 -> Model.HUT; 3 -> Model.VILLA; else -> HOMES[th.variant / 7 % 2] }
                if (th.site < 1f) { k.set(m); put(Model.SCAFFOLD, k.s(th.w / 62f, .4f + .6f * th.site, th.d / 52f)); m.s(1f, .1f + .9f * th.site, 1f) }
                put(mine, m.s(th.w / 62f, th.h / 34f, th.d / 48f), if (th.tier == 0) WHITE else wall, roof, bx, bz, flash = flash)
                if (th.owned && th.alive) put(Model.TICKET, m.id().t(th.x + th.w * .28f, lift(th.x, th.y) + 15f, th.y + th.d * .5f + 3f).rz(.12f + .05f * sin(t * 3f + th.x)).s(1.3f), glow = .1f)
            }
            Kind.BUDE -> {
                if (th.site < 1f) { k.set(m); put(Model.SCAFFOLD, k.s(th.w / 62f, .3f + .6f * th.site, th.d / 52f)); m.s(1f, .1f + .9f * th.site, 1f) }
                val w = th.w / floatArrayOf(86f, 46f, 70f, 84f, 90f, 44f, 44f, 44f, 44f, 44f, 44f, 44f, 44f, 76f)[th.look]
                m.s(w, w, w); if (th.look == 0) m.ry(t * if (hurt) 5f else .7f)
                put(STALLS[th.look], m, bx = bx * .5f, bz = bz * .5f, flash = flash)
            }
            Kind.BLOCK -> put(Model.FLATS, m.s(th.w / 96f, th.h / 74f, th.d / 66f), wall, roof, bx, bz, flash = flash)
            Kind.TOWER -> put(Model.HIGHRISE, m.s(th.w / 74f, th.h / 155f, th.d / 60f), wall, roof, bx, bz, flash = flash)
            else -> landmark(th, t, bx, bz, flash)
        }
        layer = 0
    }

    /** Baustil vergangener Zeiten, null = Haeuser der Gegend. */
    private fun landmark(th: Thing, t: Float, bx: Float, bz: Float, flash: Float) {
        k.set(m)
        put(Model.SIGHT, m, bx = bx, bz = bz, flash = flash)
        if (shot!!.sim.level.sight != Sight.CRANGE) return
        val sp = if (th.hurt > 0f || !th.alive) 4f else .35f
        put(Model.WHEEL, m.t(0f, 92f, 0f).rz(t * sp), flash = flash)
        for (i in 0 until 12) { val a = t * sp + i * TAU / 12; put(Model.GONDOLA, m.set(k).t(cos(a) * 78f, 92f + sin(a) * 78f, 0f).rz(sin(t * 3f + i) * .12f), intArrayOf(0xD8222A, 0x2F86C0, 0xFFC91F, 0x5E9A45)[i % 4]) }
    }

    /** Zauber von oben: erst der Ring, dann der Aerger. */
    private fun strikes(s: Sim, t: Float) {
        for (q in s.strikes) {
            val u = min(1f, q.age / q.delay); val y = lift(q.x, q.y); val c = q.kind.col and WHITE; val out = max(0f, q.age - q.delay) / .4f
            if (!q.done) { put(Model.HOOP, m.id().t(q.x, y + 3f, q.y).s(q.r, 1f, q.r), c, glow = .5f + .4f * sin(t * 24f)); put(Model.HOOP, m.id().t(q.x, y + 3f, q.y).s(q.r * (1f - u) + 2f, 1f, q.r * (1f - u) + 2f), c, glow = .7f) }
            when (q.kind) {
                Magic.METEOR, Magic.FEUER -> if (!q.done) { val h = (1f - u) * 620f; put(Model.BOULDER, m.id().t(q.x + h * .3f, y + h + 10f, q.y - h * .2f).rx(t * 9f).rz(t * 6f).s(4.4f), if (q.kind == Magic.FEUER) 0xFF6A2E else 0x8A7468, glow = if (q.kind == Magic.FEUER) .4f else 0f); for (n in 1..5) put(Model.PUFF, m.id().t(q.x + (h + n * 26f) * .3f, y + h + 10f + n * 26f, q.y - (h + n * 26f) * .2f).s(24f - n * 3.6f), if (n < 3) 0xFFB02E else 0xFF6A2E, glow = .5f) }
                Magic.FLUT -> for (n in 0..13) { val a = n * TAU / 14; val rr = if (q.done) q.r * (.3f + out * .8f) else q.r * (1.5f - u * .5f); put(Model.PUFF, m.id().t(q.x + cos(a) * rr, y + 6f + 26f * u * (1f - out), q.y + sin(a) * rr).s(17f * u * (1f - out * .8f) + .1f), if (n % 2 == 0) 0x4FB4E0 else 0xDDF3FB) }
                Magic.EIS -> if (u > .6f || q.done) for (n in 0..6) { val a = n * 2.4f; val z = q.r * .13f * n; put(Model.CUBE, m.id().t(q.x + cos(a) * z, y + 14f * (1f - out), q.y + sin(a) * z).rz(cos(a) * .4f).rx(-sin(a) * .4f).s(9f, 60f * (u - .6f) * 2.5f * (1f - out) + .1f, 9f), 0xBFE9FA, glow = .2f) }
                Magic.BLITZ -> if (!q.done && u > .5f) for (n in 0..2) put(Model.CUBE, m.id().t(q.x + sin(t * 40f + n * 2f) * q.r * .5f, y + 10f + n * 14f, q.y + cos(t * 37f + n) * q.r * .5f).s(4f), 0xFFF6B0, glow = 1f)
            }
        }
    }

    /** Requisiten der DLC-Figuren: Graeber, Gullys, Schleim, Glut und Fahnen. */
    private fun prop(p: Prop, t: Float) {
        val y = lift(p.x, p.y); val end = min(1f, (p.life - p.age) * .8f)
        when (p.kind) {
            Stuff.GRAB -> { put(Model.PUDDLE, m.id().t(p.x, y + .5f, p.y + 9f).s(12f, 1f, 17f), if (p.spent > 0f) 0x2E231C else 0x6A4E38); put(Model.GRAVE, m.id().t(p.x, y, p.y - 8f).rz(if (p.spent > 0f) .3f else 0f)); if (p.spent <= 0f) put(Model.HOOP, m.id().t(p.x, y + 1.6f, p.y).s(22f + 2f * sin(t * 4f), 1f, 22f + 2f * sin(t * 4f)), Side.ZOMBIES.color and WHITE, glow = .5f) }
            Stuff.GULLY -> { put(Model.PUDDLE, m.id().t(p.x, y + .5f, p.y).s(15f, 1f, 15f), 0x2A2830); for (k in -2..2) put(Model.CUBE, m.id().t(p.x + k * 5f, y + 1.3f, p.y).s(1.8f, 1f, 22f - abs(k) * 4f), 0x8C8794) }
            Stuff.SCHLEIM -> put(Model.PUDDLE, m.id().t(p.x, y + .5f + p.x % 1f * .5f, p.y).ry(p.x).s(p.r * end * min(1f, .4f + p.age * 3f), 1f, p.r * .85f * end * min(1f, .4f + p.age * 3f)), Side.SEUCHE.color and WHITE, glow = .1f)
            Stuff.GLUT -> { put(Model.PUDDLE, m.id().t(p.x, y + .6f, p.y).s(p.r * .7f * end, 1f, p.r * .7f * end), 0x5A2018, glow = .3f); put(Model.FLAME, m.id().t(p.x, y, p.y).ry(p.x + t).s(.8f * end * (1f + .2f * sin(t * 13f + p.x)))) }
            Stuff.FAHNE -> { put(Model.PUDDLE, m.id().t(p.x, y + .8f, p.y).s(p.r, 1f, p.r * .8f), 0x5FBF52); put(Model.CUBE, m.id().t(p.x, y + 32f, p.y).s(1.6f, 64f, 1.6f), 0xF7F7F2); put(Model.CUBE, m.id().t(p.x + 11f, y + 55f + sin(t * 4f), p.y).ry(.2f * sin(t * 5f)).s(21f, 13f, 1f), 0xD8322A); put(Model.PUFF, m.id().t(p.x - 14f, y + 3f, p.y + 9f).s(2.6f), WHITE) }
        }
    }

    /** Eine DLC-Hauptfigur anstelle des Sturms. */
    private fun hero(h: Hero, s: Sim, sh: Shoot, dying: Float) {
        val v = hypot(s.vx, s.vy); val t = sh.t; val hot = s.hero?.hot ?: 0f
        if (sh.reel?.debut?.own == true) heroYaw = stage.facing else if (v > 8f) { var d = (atan2(s.vx, s.vy) - heroYaw) % TAU; if (d > PI) d -= TAU; if (d < -PI) d += TAU; heroYaw += d * min(1f, sh.dt * 10f) }
        heroStep += v * sh.dt * .085f
        val craft = s.hero!!.craft; val ground = lift(s.x, s.y); val y = ground + craft.z; val c = h.side.color and WHITE; val wild = s.frenzy > 0f
        put(Model.HOOP, m.id().t(s.x, ground + 2.4f, s.y).s(s.r, 1f, s.r), c, glow = .35f + .15f * sin(t * 5f))
        if (wild || hot > 0f) for (i in 0..15) { val p = (t * 1.6f + i * .0625f) % 1f; val a = i * 2.4f + t * 3f; put(Model.PUFF, m.id().t(s.x + cos(a) * s.r * (.5f + p * .5f), y + p * 90f, s.y + sin(a) * s.r * (.5f + p * .5f)).s(9f * sin(p * 3.1f)), c, glow = .6f) }
        val z = s.r / 33f * (1f + .12f * s.kick) * dying
        m.id().t(s.x, y, s.y).ry(heroYaw).s(z); if (s.phase == Phase.LOST) m.rz(1.5f * min(1f, sh.endT * 3f))
        val run = abs(sin(heroStep * 1.3f)) * min(1f, v / 80f); val g = sin(heroStep) * .8f
        if (craft is Swarm) for (p in craft.pods) put(Model.VIRUS, k.id().t(p.x, lift(p.x, p.y) + 24f + 6f * sin(t * 4f + p.seed), p.y).rz(sin(t * 5f + p.seed) * .3f).ry(heroYaw).s(1.45f), c, 0xFFE45C)
        if (craft is Sewer && craft.under > 0f) { for (n in 0..5) put(Model.PUFF, k.id().t(s.x + sin(n * 2.1f + t * 9f) * 16f, ground + 4f + 5f * abs(sin(t * 12f + n)), s.y + cos(n * 2.1f + t * 9f) * 16f).s(8f), 0x8A7A66); return }
        when (h) {
            Hero.ZOMBIE -> { m.rz(sin(heroStep * .6f) * .14f).s(2.7f); put(Model.ZOMBIE, m, 0x7A3A4A, 0x3A2A22); put(Model.CROWN, m); put(Model.MOUTH_OPEN, m); limb(Model.LEG, -2.3f, 8f, 0f, g, 0f, 0x9FB08A); limb(Model.LEG, 2.3f, 8f, 0f, -g, 0f, 0x9FB08A); for (q in SIDE) limb(Model.ARM, q * 5f, 17f, 0f, -1.45f + .16f * sin(t * 5f + q), 0f, 0x7A3A4A) }
            Hero.ZIEGE -> { val go = (craft as Ram).run; put(Model.PENTAGRAM, k.set(m).t(0f, .8f, 0f).ry(t).s(27f)); m.t(0f, 3f * run, 0f).rx(.3f * go).s(2.5f); goat(0x3A2430, if (wild || hot > 0f) 1f else 0f, t, heroStep, false); put(Model.DEMON_HORNS, j.set(m).t(0f, 25f, 11.4f)); for (q in SIDE) put(Model.EYE, j.set(m).t(q * 2.6f, 27.6f, 15f).s(1.5f), 0xFF3A1E, glow = 1f) }
            Hero.HOERNCHEN -> { if (craft.aloft) m.rx(.5f) else m.t(0f, run * 16f, 0f); m.s(3.4f); put(Model.SQUIRREL, m, 0xC8682E); put(Model.HELMET, m) }
            Hero.SEUCHE -> { val w = sin(t * 6f) * .06f; m.s(2.1f * (1f + w), 2.1f * (1f - w * 2f) , 2.1f * (1f + w) * (1f + min(.35f, v / 900f))); put(Model.ROTZILLA, m, c) }
            Hero.LAMA -> { m.t(0f, 5f * run, 0f).s(1.95f); lama(0xE8C08A, heroStep, 0xD8322A); m.rz(sin(t * 14f) * .12f * (craft as HatStack).wobble); hats(s.hero?.hats ?: 0); if ((s.hero?.seen ?: 0f) > 0f) put(Model.TEAR, j.set(m).t(4.4f, 42f, 11f).s(1.6f)) }
            Hero.RATTE -> { m.t(0f, 6f * run, 0f).s(4f); put(Model.RAT, m, 0x7A7484) }
            Hero.VIRUS -> { m.t(0f, 38f + 7f * sin(t * 3f), 0f).ry(sin(t * 2f) * .2f).rz(sin(t * 4f) * .14f).s(3f * (1f + .05f * sin(t * 9f))); put(Model.VIRUS, m, c, 0xFFE45C) }
            Hero.PILLE -> { m.t(0f, 8f * abs(sin(t * 7.2f)), 0f).rz(sin(t * 7.2f) * .16f).s(2.4f); put(Model.PILL, m, c); for (q in SIDE) put(Model.PUFF, j.set(m).t(q * 7.6f, 20f, 0f).s(1.6f, 3f, 3f), 0x2B2430); put(Model.HOOP, j.set(m).t(0f, 21f, 0f).rx(1.5708f).s(8f, 1f, 9.4f), 0x2B2430) }
            Hero.REICHER -> { if ((craft as Golf).cart) { m.t(0f, abs(sin(t * 18f)), 0f).s(2.8f); put(Model.GOLF_CART, m); m.t(0f, 4.6f, -2f) } else m.t(0f, 3f * run, 0f).s(2.8f); human(0xF7F7F2, 0xE8C060, if (craft.cart) 0f else heroStep, false, 0f, t); put(Model.RICH, m) }
            Hero.REITER -> { m.t(0f, 8f * run, 0f).rx(sin(heroStep * 1.3f) * .07f).s(2.1f); put(Model.HORSE, m, 0xB03A3A, 0x2B2430); m.t(0f, 17f, -2f).s(.95f); put(Model.PERSON, m, 0x3A2430, 0x2B2430); put(Model.TROOP, m, 0x9AA4AE); put(Model.MOUTH_OPEN, m) }
            Hero.WERWOLF -> if (!(craft as Moon).wolf) { m.t(0f, 3f * run, 0f).s(2.6f); human(0x8FA8C0, 0x6E5A4A, heroStep, false, 0f, t); put(Model.BEARD, m, 0x6E5A4A) } else { m.t(0f, 7f * run, 0f).rx(if (craft.aloft) .55f else .12f).s(2.8f); wolf(0x6E5A4A, heroStep, t, hot > 0f || wild) }
            Hero.MENSCH -> { val b = (craft as com.taynotfound.maehnado.Rescue).blow; m.t(0f, 3f * run, 0f).s(2.6f); human(0xFF9A2E, 0xC9C2B8, heroStep, false, 0f, t); put(Model.SAFETY, m)
                put(Model.HOOP, j.set(m).t(8f, 14f, 9f).rx(1.5708f).s(7f, 4f, 7f), 0xC9D2D6); for (q in 0..3) put(Model.CUBE, j.set(m).t(8f, 14f, 9f).rz(t * (if (b > 0f) 34f else 5f) + q * 1.5708f).t(3f, 0f, 0f).s(5f, 1.8f, .6f), 0x5AB8F0); put(Model.CUBE, j.set(m).t(8f, 5f, 8f).s(1.4f, 9f, 1.4f), 0x5A5A6A)
                if (b > 0f) for (i in 0..23) { val u = (t * 1.6f + i * .0417f) % 1f; val a = i * 2.4f; put(Model.PUFF, k.id().t(s.x + cos(a) * u * 290f, ground + 26f, s.y + sin(a) * u * 290f).s(14f * (1f - u) + 1f), 0xDFF4FA) } }
            Hero.VAMPIR -> if ((craft as Night).bat) { m.rx(.25f).s(2.9f, 2.9f * (.5f + .7f * abs(sin(t * 11f))), 2.9f); put(Model.BAT, m) } else { m.t(0f, 6f + 3f * sin(t * 2.4f), 0f).rx(v / 900f).s(2.7f); put(Model.VAMP, m, WHITE, 0x1D1B26); for (q in 0..2) { val a = t * 2.6f + q * 2.1f; put(Model.BAT, j.set(m).t(cos(a) * 15f, 26f + 4f * sin(t * 4f + q), sin(a) * 15f).ry(-a).s(.55f, .55f * (.4f + abs(sin(t * 13f + q))), .55f)) } }
        }
    }
    private fun wolf(fur: Int, step: Float, t: Float, howl: Boolean, ice: Float = 0f) {
        if (howl) m.rx(-.5f); put(Model.WOLF, m, fur, ice = ice)
        for (q in SIDE) { limb(Model.LEG, q * 2.4f, 8f, 0f, q * sin(step) * .9f, 0f, fur, 1f, ice); limb(Model.ARM, q * 5.6f, 17f, 0f, -.9f - .4f * sin(t * 9f + q), q * .4f, fur, 1.15f, ice) }
    }
    internal fun lama(coat: Int, step: Float, scarf: Int = 0, alpaca: Boolean = false, ice: Float = 0f) {
        put(if (alpaca) Model.ALPACA else Model.LAMA, m, coat, ice = ice)
        for (i in 0..3) { val q = if (i % 2 == 0) -1f else 1f; put(Model.GOAT_LEG, j.set(m).t(q * 3.4f, if (alpaca) 10.6f else 12.6f, if (i < 2) 4f else -8f).rx(sin(step + (if (i == 0 || i == 3) 0f else PI.toFloat())) * .55f).s(1.05f, if (alpaca) 1f else 1.18f, 1.05f), coat, ice = ice) }
        if (scarf != 0) put(Model.HOOP, j.set(m).t(0f, 28f, 8.6f).rx(.2f).s(4.2f, 6f, 4.2f), scarf)
    }
    private fun hats(n: Int) { for (q in 0 until min(n, 12)) put(HATS[q % 3], j.set(m).t(sin(shot!!.t * 3f + q * .5f) * q * .14f, 43.4f + q * 3.2f, 8.4f).rz(sin(q * 2f) * .1f).s(.72f), HATCOL[q % HATCOL.size]) }

    /** Knuddeliger Weltuntergang. n: wievielter Anfuehrer. */
    internal fun chief(d: Doom, n: Int, t: Float, talk: Boolean) {
        val c = (if (d.form == Form.REITER) intArrayOf(0x8AA06A, 0xD8524A, 0xF0EDE4, 0x5A5A6A)[n % 4] else if (n == 0) d.col else mix(d.col, 0xFFD3E6, .45f)) and WHITE; val c2 = mix(d.col, 0x2B2430, .35f)
        val w = sin(t * (if (talk) 13f else 3f) + n) * (if (talk) .07f else .03f); m.rz(sin(t * 2.2f + n * 2f) * .07f)
        when (d.form) {
            Form.REITER -> { put(Model.HORSE, k.set(m).ry(1.05f), intArrayOf(0x2B2430, 0xB8402E, 0xE9E4DC, 0x8A7A6A)[n % 4], intArrayOf(0x5A5A6A, 0x3A1A1A, 0xB8B4AC, 0x4A3A2E)[n % 4]); m.t(-2f, 21f, 2f).s(.78f) }
            Form.SCHLANGE -> for (q in 0..8) put(Model.PUFF, j.set(m).t(sin(t * 2.4f + q * .7f) * 9f, 6f + abs(sin(t * 1.6f + q * .6f)) * 6f, -12f - q * 8f).s(9.4f - q * .8f), if (q % 2 == 0) c else c2)
            Form.KRAKE -> for (q in 0..5) for (u in 1..5) { val a = -1.1f + q * .44f + PI.toFloat() * .5f; val z = 11f + u * 4.6f; put(Model.PUFF, j.set(m).t(cos(a) * z, 3f + abs(sin(t * 3f + q + u * .5f)) * u * 2.2f, sin(a) * z * .8f).s(4.4f - u * .5f), if (u % 2 == 0) c2 else c) }
            Form.DREIBEIN -> { for (q in 0..2) { val a = q * 2.094f + .5f; put(Model.CUBE, j.set(m).t(cos(a) * 14f, 16f, sin(a) * 14f).rz(-cos(a) * .34f).rx(sin(a) * .34f).s(2.4f, 36f, 2.4f), 0xC9D2D6) }; m.t(0f, 30f + 2f * sin(t * 3f), 0f) }
            Form.KOMET, Form.VOGEL, Form.FENSTER -> m.t(0f, 9f + 4f * sin(t * 2.6f + n), 0f)
            else -> {}
        }
        m.s(1f + w, 1f - w, 1f + w); put(Model.DOOMLING, m, c); put(GEARS[d.form.ordinal], m, c, c2)
        if (d.form == Form.VOGEL) for (q in SIDE) put(Model.WING, j.set(m).t(q * 14f, 18f, -3f).rz(q * (1.9f + .5f * sin(t * 12f))).s(3.4f, 3f, 3f), WHITE)
    }
    private fun mix(a: Int, b: Int, u: Float): Int { val h = { q: Int -> ((a shr q and 255) * (1 - u) + (b shr q and 255) * u).toInt() shl q }; return h(16) or h(8) or h(0) }

    /** Ziege ab aktueller Matrix m. laugh 0..1, step = Schrittphase. */
    internal fun goat(coat: Int, laugh: Float, t: Float, step: Float, shades: Boolean, look: Float = 0f, ice: Float = 0f, pose: Float = .45f) {
        val ha = if (laugh > 0f) abs(sin(t * 15f)) else 0f
        j.set(m)
        put(Model.GOAT_BODY, j.t(0f, ha * 1.4f, 0f).s(1f + ha * .05f, 1f - ha * .07f, 1f), coat, ice = ice)
        for (i in 0..3) {
            val s = if (i % 2 == 0) -1f else 1f; val z = if (i < 2) 5.4f else -7.4f
            j.set(m).t(s * 3.6f, 10.6f, z).rx(if (laugh > 0f) sin(t * 21f + i * 2f) * .35f * laugh else sin(step + (if (i == 0 || i == 3) 0f else PI.toFloat())) * .55f)
            put(Model.GOAT_LEG, j, coat, ice = ice)
        }
        j.set(m).t(0f, 25f + ha * 2f, 11.4f).ry(look).rx(if (laugh > 0f) -pose + ha * .22f else sin(t * 1.4f + step) * .08f).rz(if (laugh > 0f) sin(t * 7f) * .13f else 0f)
        put(Model.GOAT_HEAD, j, coat, ice = ice)
        if (shades) put(Model.SHADES, j)
        // Wiederkaeuen oder losbruellen
        val open = if (laugh > 0f) .2f + ha * .55f else .05f + .07f * sin(t * 7f)
        put(Model.GOAT_JAW, j.t(if (laugh > 0f) 0f else sin(t * 7f) * .7f, -2.6f, 1.6f).rx(open), coat, ice = ice)
    }

    internal fun limb(md: Model, x: Float, y: Float, z: Float, rx: Float, rz: Float, col: Int, scale: Float = 1f, ice: Float = 0f) = put(md, j.set(m).t(x, y, z).rz(rz).rx(rx).s(scale), col, ice = ice)

    internal fun human(shirt: Int, hair: Int, step: Float, wild: Boolean, ice: Float, t: Float, flail: Boolean = false) {
        val th = shot!!.sim.level.region.theme
        put(if (th == Theme.HOELLE) Model.DEVIL else Model.PERSON, m, if (th == Theme.MOND) 0xF4F4F8 else shirt, hair, ice = ice)
        if (th == Theme.SUESS && hair == HAIR[0]) put(Model.CHEF, m)
        if (th == Theme.MOND || th == Theme.MEER) { put(Model.BACKPACK, m); if (layer == 0) { layer = 1; put(Model.GLASS_BOWL, m); layer = 0 } }
        put(if (wild) Model.MOUTH_OPEN else Model.MOUTH_FLAT, m, ice = ice)
        val g = sin(step) * if (flail) 1.2f else if (wild) 1f else .5f
        limb(Model.LEG, -2.3f, 8f, 0f, g, 0f, WHITE, ice = ice); limb(Model.LEG, 2.3f, 8f, 0f, -g, 0f, WHITE, ice = ice)
        for (s in floatArrayOf(-1f, 1f)) if (wild) limb(Model.ARM, s * 5f, 17f, 0f, sin(t * 19f + s) * .3f, s * (2.6f + .35f * sin(t * 23f + s * 2)), shirt, ice = ice) else limb(Model.ARM, s * 5.4f, 17f, 0f, -s * g, s * .16f, shirt, ice = ice)
    }

    /** Einwohner in Landestracht. role: Dienstkleidung in dieser Farbe statt der eigenen, guard: Wache. */
    internal fun citizen(v: Int, step: Float, wild: Boolean, ice: Float, t: Float, flail: Boolean = false, role: Int = 0, guard: Boolean = false) {
        val th = shot!!.sim.level.region.theme; val c = folk
        val g = if (guard) c.guard else null; val f = g ?: c.fit(v)
        val shirt = if (role != 0) role else c.shirt(v, f); val skin = c.skin(v); val hair = c.hair(v)
        val space = c == Culture.MOND || c == Culture.ATLANTIS
        if (th == Theme.HOELLE) human(shirt, hair, step, wild, ice, t, flail)
        else {
            if (space) { put(Model.BACKPACK, m); if (layer == 0) { layer = 1; put(Model.GLASS_BOWL, m); layer = 0 } }
            put(Model.BODY, m, if (c == Culture.MOND) 0xF4F4F8 else shirt, f.legs, ice = ice); put(Model.HEAD, m, skin, hair, ice = ice); put(if (wild) Model.MOUTH_OPEN else Model.MOUTH_FLAT, m, ice = ice)
            val q = sin(step) * if (flail) 1.2f else if (wild) 1f else .5f
            for (s in SIDE) put(Model.TROUSER, j.set(m).t(s * 2.3f, 8f, 0f).rx(-s * q), f.legs, ice = ice)
            for (s in SIDE) { j.set(m); if (wild) j.t(s * 5f, 17f, 0f).rz(s * (2.6f + .35f * sin(t * 23f + s * 2))).rx(sin(t * 19f + s) * .3f) else j.t(s * 5.4f, 17f, 0f).rz(s * .16f).rx(-s * q); put(Model.SLEEVE, j, shirt, skin, ice = ice) }
        }
        if (role == 0 && !space) attire(v, f, g != null, ice)
    }
    /** Nur die Kleidung, etwa fuer Zombies. */
    internal fun attire(v: Int, f: Fit = folk.fit(v), guard: Boolean = false, ice: Float = 0f) = put(if (guard) Model.FIT_GUARD else FITS[folk.fits.indexOf(f)], m, folk.shirt(v, f), f.trim(v), ice = ice)

    internal fun kid(shirt: Int, t: Float, step: Float, skin: Int = 0xF2BC92) {
        put(Model.KID, m, shirt, skin)
        put(Model.PROPELLER, j.set(m).t(0f, 26f, 0f).ry(t * 16f))
        val g = sin(step) * .9f
        limb(Model.LEG, -2f, 5.6f, 0f, g, 0f, WHITE, .7f); limb(Model.LEG, 2f, 5.6f, 0f, -g, 0f, WHITE, .7f)
        for (s in floatArrayOf(-1f, 1f)) limb(Model.ARM, s * 4f, 11.4f, 0f, 0f, s * (2.4f + .4f * sin(t * 14f + s)), shirt, .8f)
    }

    internal fun actor(a: Actor, s: Sim, sh: Shoot) {
        val t = sh.t; val icy = a.frozen > 0f; val v = hypot(a.vx, a.vy); val ice = if (icy) 1f else 0f
        val star = sh.reel?.debut?.who === a
        val aim = if (v > 3f) atan2(a.vx, a.vy) else if (a.who == Who.SITTER || a.laugh > 0f || a.who == Who.DOOM) 0f else a.yaw
        if (star) a.yaw = stage.facing else if (!icy) { var dy = (aim - a.yaw) % TAU; if (dy > PI) dy -= TAU; if (dy < -PI) dy += TAU; a.yaw += dy * min(1f, sh.dt * 9f); a.step += v * sh.dt * .22f }
        val hop = if (v > 40f && !icy) abs(sin(a.step)) * 3.4f else 0f
        m.id().t(a.x, lift(a.x, a.y) + hop, a.y)
        if (icy) m.t(sin(t * 60f) * .5f, 0f, 0f)
        m.ry(a.yaw)
        val giant = s.event == Event.GIANT
        if (giant && a.who <= Who.GOAT) m.s(1f + 1.1f * min(1f, min((Event.GIANT.length - s.eventLeft) * 4f, s.eventLeft * 4f)))
        // Disco: alle drehen sich und huepfen im Takt
        val disco = s.event == Event.DISCO && !icy && a.who != Who.TRUCK
        if (a.high > 0f && !icy && !disco && a.who == Who.PERSON) m.t(0f, abs(sin(t * 8f + a.variant)) * 7f, 0f).ry(t * 5f)
        if (disco && a.who < Who.TORNADO) m.t(0f, abs(sin(t * 7.2f + a.variant % 2 * .4f)) * 9f, 0f).ry(sin(t * 3.6f + a.variant) * 2.4f).rz(sin(t * 7.2f) * .16f)
        when (a.who) {
            Who.BOSS -> boss(a, s, t)
            Who.LAMA -> { m.t(0f, abs(sin(a.step)) * 2f, 0f).s(1.15f); val det = a.loot < 0; lama(if (det) 0x8A6A4C else 0xE8C08A, a.step, if (det) 0x2F6EB0 else 0xD8322A, false, ice); if (det) put(Model.SHADES, j.set(m).t(0f, 34.6f, 3f).s(.9f)) else hats(a.loot) }
            Who.RATTE -> { m.t(0f, abs(sin(a.step * 1.3f)) * 3f, 0f).s(1.35f); put(Model.RAT, m, intArrayOf(0x7A7484, 0x5E5866, 0x8A7466)[a.variant % 3], ice = ice) }
            Who.VIRUS -> { m.t(0f, 20f + 5f * sin(t * 3.4f + a.variant), 0f).rz(sin(t * 5f + a.variant) * .2f).s(1.15f); put(Model.VIRUS, m, Side.VIREN.color and WHITE, 0xFFE45C, ice = ice) }
            Who.PILLE -> { m.t(0f, abs(sin(t * 7.2f + a.variant)) * 6f, 0f).rz(sin(t * 7.2f + a.variant) * .2f); put(Model.PILL, m, intArrayOf(0xF06FD0, 0x5ED0E8, 0xFFC93A)[a.variant % 3], ice = ice) }
            Who.WOLF -> { m.t(0f, hop, 0f).s(1.35f); wolf(intArrayOf(0x6E5A4A, 0x5A5A66, 0x8A6A4A)[a.variant % 3], a.step, t, false, ice) }
            Who.VAMP -> { m.t(0f, 4f + 2f * sin(t * 2.6f + a.variant), 0f).s(1.25f); put(Model.VAMP, m, WHITE, 0x1D1B26, ice = ice) }
            Who.REICHER -> { m.s(1.25f); human(0xF7F7F2, 0xE8C060, a.step, false, ice, t); put(Model.RICH, m, ice = ice) }
            Who.SCHLEIM -> { val w = sin(t * 5f + a.variant) * .06f + if (a.laugh > 0f) .1f * sin(t * 50f) else 0f; val z = if (a.loot == 1) .62f else 1.75f; m.s(z * (1f + w), z * (1f - w * 2f), z * (1f + w)); put(Model.ROTZILLA, m, Side.SEUCHE.color and WHITE, ice = ice) }
            Who.FEUERWEHR -> { citizen(a.variant, a.step, true, ice, t, role = 0xC2392E); put(Model.FIRE_HAT, m) }
            Who.SOLDAT -> { val c = if (a.loot == 0) 0xC2392E else 0x2F6EB0; if (a.high > 0f) m.t(sin(t * 31f + a.variant) * 5f, 3f * abs(sin(t * 23f)), cos(t * 27f + a.variant) * 4f).ry(t * 9f); citizen(a.variant, a.step, true, ice, t, flail = true, role = c); put(Model.HOOP, j.set(m).t(0f, 26.4f, 0f).s(5.9f, 5f, 5.7f), c); put(Model.PAN, m)
                if (a.high > 0f && a.loot == 0) { for (q in 0..7) { val w = q * .785f + t * 5f; put(Model.PUFF, k.id().t(a.x + cos(w) * 17f, lift(a.x, a.y) + 9f + 9f * abs(sin(t * 9f + q)), a.y + sin(w) * 14f).s(9f + 3f * sin(t * 13f + q)), 0xE8DCC8) }; for (q in 0..2) { val w = t * 7f + q * 2.1f; put(Model.CUBE, k.id().t(a.x + cos(w) * 20f, lift(a.x, a.y) + 32f + 6f * sin(w * 1.7f), a.y + sin(w) * 16f).rz(.78f).ry(t * 8f).s(4.6f), 0xFFE07A, glow = .8f) } } }
            Who.WACHE -> { val e = s.level.era; citizen(a.variant, a.step, false, ice, t, role = if (e == null) 0xE8832A else 0, guard = true); if (e == null) put(Model.SAFETY, m, ice = ice); put(if (e == Era.STEINZEIT) Model.CLUB else if (e?.old == true && e != Era.DODGE1876) Model.SPEAR else Model.SLING, m, WHITE, if (a.variant % 2 == 0) 0xB8322A else 0x2F6EB0, ice = ice) }
            Who.BUERGER -> { val b = a.loot; citizen(a.variant, a.step, false, ice, t, role = if (b == 1) 0xF4F7F8 else if (b == 2) 0xB8322A else 0); if (b == 1) put(Model.COAT, m) else if (b == 4) put(Model.CART, j.set(m).t(0f, 0f, 24f).s(.9f)) else put(Model.BASKET, m, if (b == 3) 0x9A6A3C else if (b == 5) 0x7A4A34 else 0xB8C2C8, if (b == 3) 0xF08A24 else if (b == 5) 0xC2392E else 0x4FB4E0); if (b == 2) put(Model.FIRE_HAT, m) }
            Who.TIER -> { val md = (if (s.level.old) FARM else ZOO)[a.variant % 4]; val x = a.variant / 4 % 3
                m.s(if (md == Model.ELEPHANT) 1.25f else 1.15f)
                put(md, m, when (md) { Model.DOG -> intArrayOf(0xB98A5E, 0x4A3A30, 0xE8D8C0)[x]; Model.PIG -> 0xF7B0BC; Model.HORSE -> intArrayOf(0x8A5A3A, 0x3A2E2A, 0xE0D4C4)[x]; Model.ELEPHANT -> 0x9A9FA8; Model.LION -> 0xE0A84A; Model.GIRAFFE -> 0xF0C466; else -> WHITE }, when (md) { Model.DOG -> 0x5A3A26; Model.LION -> 0x9A5426; else -> 0x2B2430 }, ice = ice)
                if (a.cursed) { put(Model.HOOP, j.set(m).t(0f, 1.4f, 0f).s(16f, 1f, 16f), 0xFF3A1E, glow = .8f); for (q in 0..1) put(Model.FLAME, k.set(m).t(0f, 12f, -7f + q * 9f).s(.5f)) } }
            Who.TORNADO -> {}
            Who.DOOM -> { val d = s.level.doom!!; k.set(m); val base = Aff().set(m); val hit = if (a.laugh > 0f) sin(t * 50f) * 3f else 0f; for (n in d.tale.chiefs.indices.reversed()) { m.set(base); if (n == 0) m.t(hit, 0f, 0f).s(4.1f) else m.t((if (n % 2 == 1) 1f else -1f) * (74f + n * 8f), 0f, -26f + n * 14f).s(2.3f); chief(d, n, t, n == 0 && a.bite > 1.4f) } }
            Who.SCHURKE -> a.film?.let { m.s(1f + .03f * sin(t * 8f)).rz(if (a.laugh > .1f) sin(t * 40f) * .12f else 0f); villain(it, a, t) }
            Who.ZOMBIE -> { m.rz(sin(a.step * .7f + a.variant) * .14f).s(1.08f); put(Model.ZOMBIE, m, s.shirt(a.variant), folk.hair(a.variant), ice = ice); attire(a.variant, ice = ice); put(Model.MOUTH_OPEN, m); val g = sin(a.step) * .5f
                limb(Model.LEG, -2.3f, 8f, 0f, g, 0f, 0x9FB08A); limb(Model.LEG, 2.3f, 8f, 0f, -g, 0f, 0x9FB08A); for (q in floatArrayOf(-1f, 1f)) limb(Model.ARM, q * 5f, 17f, 0f, -1.45f + .12f * sin(t * 4f + q + a.variant), 0f, s.shirt(a.variant)) }
            Who.HOERNCHEN, Who.ZHOERNCHEN -> { val z = a.who == Who.ZHOERNCHEN; m.t(0f, abs(sin(a.step * 1.2f)) * 5f, 0f).s(1.75f); put(Model.SQUIRREL, m, if (z) 0x7DA35A else intArrayOf(0xC8682E, 0xB55426, 0x8A5A3A)[a.variant % 3], ice = if (icy) 1f else 0f); if (a.variant % 3 == 0 && !z) put(Model.HELMET, m) }
            Who.TEUFEL -> { m.t(0f, 3f * abs(sin(a.step * 1.4f)) + 2f, 0f).s(1.3f); put(Model.IMP, m, ice = ice) }
            Who.STREITHAHN -> { m.t(0f, 4f * abs(sin(a.step * 1.4f)), 0f).rz(if (a.bite > 0f && v < 3f) sin(t * 26f) * .08f else 0f).s(1.5f); put(Model.ROOSTER, m, if (a.loot == 0) 0xC2392E else 0x2F6EB0, ice = ice) }
            Who.DAEMON -> {
                put(Model.PENTAGRAM, k.set(m).t(0f, .8f, 0f).ry(t * .8f).s(30f + 5f * a.bite)); m.t(0f, 3f + 3f * sin(t * 2.4f), 0f).s(2.1f); goat(0x3A2430, if (a.laugh > 0f) 1f else 0f, t, a.step, false)
                put(Model.DEMON_HORNS, j.set(m).t(0f, 25f, 11.4f)); for (q in floatArrayOf(-1f, 1f)) put(Model.EYE, j.set(m).t(q * 2.6f, 27.6f, 15f).s(1.5f), 0xFF3A1E, glow = 1f)
            }
            Who.PERSON -> if (s.level.region.theme == Theme.ICE) {
                put(Model.PENGUIN, m.rz(sin(a.step * 1.4f) * .24f), ice = if (icy) 1f else 0f)
                for (q in floatArrayOf(-1f, 1f)) limb(Model.WING, q * 7f, 15f, 0f, 0f, q * (if (a.panic) 1.5f + .7f * sin(t * 25f) else .25f), WHITE, ice = if (icy) 1f else 0f)
            } else citizen(a.variant, if (disco) t * 14f else a.step, a.panic || icy || disco, if (icy) 1f else 0f, if (icy) 0f else t + a.variant)
            Who.KID -> kid(folk.kid(a.variant), t + a.variant, a.step, folk.skin(a.variant))
            Who.GOAT -> {
                // Jede dritte Ziege lacht im Liegen
                if (a.laugh > 0f && a.variant % 3 == 0) { m.t(0f, 19f, 0f).rz(PI.toFloat() + sin(t * 9f) * .25f) }
                m.s(1.1f)
                val lk = if (a.laugh <= 0f && v < 3f) (atan2(s.x - a.x, s.y - a.y) - a.yaw).let { var q = it % TAU; if (q > PI) q -= TAU; if (q < -PI) q += TAU; q.coerceIn(-1.3f, 1.3f) } else 0f
                goat(COATS[a.variant / 3 % COATS.size], if (a.laugh > 0f) 1f else 0f, t + a.variant * .37f, a.step, a.variant % 5 == 0, lk)
            }
            Who.SITTER -> put(Model.SITTER, m.rz(sin(t * 1.7f) * .02f))
            Who.TRUCK -> {
                put(Model.TRUCK, m, if (a.inked > 0f) 0x3A3154 else 0xF08A24, ice = if (icy) 1f else 0f)
                // Der Ventilator zielt immer auf den Sturm
                m.id().t(a.x, lift(a.x, a.y), a.y).ry(a.yaw).t(0f, 34f, -9f).ry(atan2(s.x - a.x, s.y - a.y) - a.yaw)
                put(Model.FAN_RING, m, ice = if (icy) 1f else 0f); if (icy || a.inked > 0f) put(Model.FAN_BLADES, m) else put(Model.FAN_BLADES, m.rz(t * 26f))
            }
        }
        if (a.who == Who.PERSON && a.sick > 0f) { val u = (t * .7f + a.variant * .1f) % 1f; put(Model.PUFF, k.id().t(a.x + 4f, lift(a.x, a.y) + 34f + u * 16f, a.y).s(5f * sin(u * 3.1f)), Side.SEUCHE.color) }
        if (icy) { layer = 1; m.id().t(a.x, lift(a.x, a.y), a.y).ry(a.yaw); if (a.who == Who.DOOM) m.s(9f, 8f, 9f) else if (a.who == Who.TRUCK) m.s(2.6f, 1.5f, 2.8f) else if (a.who == Who.BOSS) m.s(4.6f); put(Model.ICE_CUBE, m); layer = 0 }
    }

    /** Endgegner: bekannte Gesichter, viel zu gross. */
    private fun boss(a: Actor, s: Sim, t: Float) {
        val b = s.foe ?: return
        val hit = if (a.panic) 1f else -1f
        m.rz(sin(t * 5f) * .06f + hit * .03f).s(1f + .02f * sin(t * 9f), 1f + .04f * sin(t * 9f + 1f), 1f)
        when (b) {
            Boss.KRAUSE -> { m.s(4.6f); human(0x5C7FA8, 0x9A8F86, a.step * .4f, false, 0f, t); put(Model.COP, m); put(Model.TICKET, j.set(m).t(8f, 17f, 6f).ry(-.3f).s(.6f)) }
            Boss.ZWERG -> { m.s(6.2f); put(Model.GNOME, m) }
            Boss.LAMA -> { m.s(4.2f); goat(0xC89A6A, 0f, t, a.step * .4f, true) }
            Boss.MUMIE -> { m.s(4.6f); human(0xF3EAD2, 0xF3EAD2, a.step * .4f, true, 0f, 1f); put(Model.BANDAGE, m) }
            Boss.KRAKE -> { m.t(0f, 14f, 0f); squid(t * .8f, false, 2.7f) }
            Boss.KUH -> { m.s(4.4f); put(Model.COW, m); put(Model.SHADES, j.set(m).t(0f, 24f, 16f)) }
            Boss.KAISER -> { m.s(5f); put(Model.PENGUIN, m); put(Model.CROWN, m); for (q in floatArrayOf(-1f, 1f)) limb(Model.WING, q * 7f, 15f, 0f, 0f, q * (.5f + .4f * sin(t * 6f)), WHITE) }
            Boss.HAI -> { m.t(0f, 58f, 0f).rx(sin(t * 3f) * .1f).s(3.9f); put(Model.SHARK, m); put(Model.SHADES, j.set(m).t(0f, 3f, 13f).s(1.3f)); put(Model.SHARK_JAW, m.t(0f, -4.6f, 8f).rx(.1f + .4f * abs(sin(t * 5f)))) }
            Boss.MANN -> { m.t(0f, 6f + 4f * sin(t * 2f), 0f).s(4.4f); put(Model.SITTER, m); layer = 1; put(Model.GLASS_BOWL, j.set(m).t(0f, 1.6f, -1f)); layer = 0 }
            Boss.OMA -> { m.s(4.8f); oma(t) ; for (q in floatArrayOf(-1f, 1f)) put(Model.TEAR, j.set(m).t(q * 3f, 28.6f, 1f).s(1.4f, 3f, 1.4f), 0xD8222A) }
            Boss.MAMMUT -> { m.s(4f); put(Model.ELEPHANT, m, 0x8A5A3A); put(Model.TUSKS, m) }
            Boss.RA -> { m.s(4.6f); human(0xF4EFE2, 0x2F6FB0, a.step * .4f, false, 0f, t); put(Model.SUN_DISC, m) }
            Boss.ZEUS -> { m.s(4.6f); human(0xF7F4EA, 0xF4F7F8, a.step * .4f, true, 0f, t); put(Model.BEARD, m, 0xF4F7F8); put(Model.BOLT, j.set(m).t(11f, 26f, 5f).rz(-.4f + .2f * sin(t * 5f)).s(.8f), glow = .3f) }
            Boss.JUPITER -> { m.s(4.6f); human(0xB8322A, 0x9A6A3C, a.step * .4f, false, 0f, t); put(Model.BEARD, m, 0x9A6A3C); put(Model.LAUREL, m); put(Model.BOLT, j.set(m).t(9f, 12f, 5f).s(.6f), glow = .3f) }
            Boss.THOR -> { m.s(4.6f); human(0x4A5A7A, 0xE0A23C, a.step * .4f, false, 0f, t); put(Model.BEARD, m, 0xE0A23C); put(Model.WING_HELM, m); put(Model.HAMMER, j.set(m).t(11f, 18f, 5f).rz(-.5f).rx(sin(t * 6f) * .5f).s(.75f)) }
            Boss.PESTDOKTOR -> { m.s(4.6f); human(0x2B2430, 0x2B2430, a.step * .4f, false, 0f, t); put(Model.BEAK, m) }
            Boss.FEDERSCHLANGE -> { m.ry(sin(t * 3f) * .2f).s(4.4f); put(Model.SNAKE, m, 0x3FA66A); put(Model.FEATHERS, m) }
            Boss.GUILLOTINE -> { m.t(0f, abs(sin(t * 5f)) * 10f, 0f).s(3.1f); put(Model.GUILLOTINE, m) }
            Boss.SHERIFF -> { m.s(4.6f); human(0x8A5A3A, 0x5B3C2C, a.step * .4f, false, 0f, t); put(Model.STAR, m, 0x6A4630) }
            Boss.DETEKTIV -> { m.s(4.6f); human(0x9A7A52, 0x5B3C2C, a.step * .4f, false, 0f, t); put(Model.SLEUTH, m) }
            Boss.BULLE -> { m.rx(.1f * sin(t * 6f)).s(4.4f); put(Model.COW, m); put(Model.BULL_HORNS, m) }
            Boss.GRENZER -> { m.s(4.6f); human(0x6A7A6A, 0x5B3C2C, a.step * .4f, false, 0f, t); put(Model.COP, m); put(Model.TICKET, j.set(m).t(8f, 17f, 6f).ry(-.3f).s(.6f)) }
            Boss.FEUER -> { m.t(0f, 6f + 5f * sin(t * 3f), 0f).s(6f, 6f * (1f + .1f * sin(t * 11f)), 6f); put(Model.FLAME, m, bx = sin(t * 8f) * 4f, glow = .3f); for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 3f, 9f, 5f).s(2.4f), WHITE); put(Model.PUPIL, k.t(0f, .1f, .7f).s(.5f)) } }
            Boss.HOEHLENBAER, Boss.BOERSENBAER -> { m.s(4.2f); put(Model.BEAR, m, if (b == Boss.HOEHLENBAER) 0x7A5238 else 0x4A3A34); if (b == Boss.BOERSENBAER) put(Model.HAT_TOP, j.set(m).t(0f, 30f, 4f), 0x2B2430) }
            Boss.ANUBIS, Boss.BASTET, Boss.ATHENE, Boss.HADES, Boss.MARS, Boss.BACCHUS, Boss.ODIN, Boss.LOKI, Boss.GEVATTER, Boss.REGENGOTT, Boss.VERNUNFT, Boss.POSEIDON, Boss.WEIHNACHTSMANN, Boss.KRAMPUS -> { m.s(4.6f)
                val (md, c, h) = when (b) { Boss.ANUBIS -> Triple(Model.G_ANUBIS, 0x3A3A48, 0x23242F); Boss.BASTET -> Triple(Model.G_CAT, 0x3A3440, 0x3A3440); Boss.ATHENE -> Triple(Model.G_CREST, 0xF7F4EA, 0x6A4630); Boss.MARS -> Triple(Model.G_CREST, 0xB8322A, 0x5B3C2C); Boss.HADES -> Triple(Model.G_FORK, 0x3A3450, 0x2B2430); Boss.BACCHUS -> Triple(Model.G_GRAPES, 0x7A3A8A, 0x5B3C2C)
                    Boss.ODIN -> Triple(Model.G_WANDERER, 0x3A4258, 0xC9CED6); Boss.LOKI -> Triple(Model.G_TRICKSTER, 0x3F8A4E, 0xE0703C); Boss.GEVATTER -> Triple(Model.G_REAPER, 0x2E2A38, 0x2E2A38); Boss.REGENGOTT -> Triple(Model.G_RAIN, 0x2F6FB0, 0x1D1B26); Boss.VERNUNFT -> Triple(Model.G_LIBERTY, 0xF7F4EA, 0x8A5A34); Boss.POSEIDON -> Triple(Model.G_TRIDENT, 0x2F9AA0, 0x5FB8A8); Boss.KRAMPUS -> Triple(Model.G_KRAMPUS, 0x4A342A, 0x4A342A); else -> Triple(Model.G_SANTA, 0xC2392E, 0xFFFFFF) }
                human(c, h, a.step * .4f, false, 0f, t); put(md, m, if (b == Boss.ATHENE) 0x2F6FB0 else if (b == Boss.MARS) 0xE8455A else 0x9A4AA8); if (b == Boss.ODIN) put(Model.BEARD, m, 0xC9CED6) }
            Boss.DAMPFLOK -> { m.t(0f, abs(sin(t * 13f)) * 2f, 0f).s(2.9f); put(Model.G_LOCO, m); for (q in 0..3) { val u = (t * .8f + q * .25f) % 1f; put(Model.PUFF, j.set(m).t(0f, 44f + u * 26f, 1f - u * 14f).s(3f + u * 7f), 0xF4EFE2) } }
            Boss.MAJESTAET -> { m.s(4.8f); oma(t); put(Model.CROWN, m) }
            Boss.ZWEITAKTER -> { m.t(0f, abs(sin(t * 31f)) * 2f, 0f).s(3.1f); put(Model.CAR, m, 0x9AC0C8); for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 5f, 11f, 17f).s(3f), WHITE); put(Model.PUPIL, k.t(0f, .1f, .7f).s(.5f)) }; for (q in 0..3) { val u = (t + q * .25f) % 1f; put(Model.PUFF, j.set(m).t(4f, 5f + u * 9f, -19f - u * 16f).s(2f + u * 5f), 0x8A93A8) } }
            Boss.WOLKE -> { m.t(0f, 44f + 7f * sin(t * 2f), 0f).s(4.4f); for (q in 0..6) { val a = q * .9f; put(Model.PUFF, j.set(m).t(cos(a) * 9f * (q % 3) * .6f, 6f + q % 2 * 4f, sin(a) * 4f).s(8.4f - q * .5f), if (hit > 0f) 0xA8B4D0 else 0xDDE6F4) }; for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 3.6f, 9f, 9.4f).s(2.7f), WHITE); put(Model.PUPIL, k.t(0f, .1f, .7f).s(.5f)) }; if (sin(t * 7f) > .3f) for (q in -1..1) put(Model.BOLT, j.set(m).t(q * 6f, -12f, 2f).s(.6f), glow = .5f) }
            Boss.GANS -> { m.t(0f, abs(sin(t * 6f)) * 6f, 0f).s(4.2f); put(Model.G_GOOSE, m) }
            Boss.VELTHAR -> { m.t(0f, 12f + 6f * sin(t * 1.6f), 0f).s(4.6f); put(Model.G_WORLD, m, glow = if (hit > 0f) .12f else 0f); for (q in 0..5) { val a = t * .9f + q * 1.047f; put(Model.SHARD, k.set(m).t(cos(a) * 30f, 17f + sin(a * 2f) * 6f, sin(a) * 30f).ry(t * 2f + q).rx(t + q).s(.45f)) } }
            Boss.KI -> { m.t(0f, 10f + 6f * sin(t * 2f), 0f).s(3.6f); put(Model.SCREEN, m, glow = if (sin(t * 31f) > .8f) .2f else 0f) }
            Boss.MASCHINE -> { m.t(sin(t * 47f) * 2f, 46f, cos(t * 41f) * 2f).s(4.9f); put(Model.WASHER, m); for (q in floatArrayOf(-1f, 1f)) { put(Model.EYE, k.set(m).t(q * 3.6f, 11f, 5f).s(2.9f), WHITE); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.45f)) } }
        }
    }

    /** Gerader Stab zwischen zwei Punkten. */
    internal fun bar(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, w: Float, col: Int, glow: Float = 0f) {
        val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0; val l = sqrt(dx * dx + dy * dy + dz * dz)
        put(Model.CUBE, k.id().t((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2).ry(atan2(dx, dz)).rx(-kotlin.math.asin(dy / l)).s(w, w, l), col, glow = glow)
    }

    /** Leitungen, Pfuetzen, Funken, Gaswolken und Erbgut. */
    private inline fun network(s: Sim, t: Float, seen: (Float, Float) -> Boolean) {
        for (l in Line.entries) for (q in s.grid.nodes[l.ordinal]) {
            val a = q?.thing ?: continue; val b = if (q.parent < 0) s.grid.plants[l.ordinal]!! else s.grid.nodes[l.ordinal][q.parent]!!.thing
            if (!a.alive || !b.alive || !(seen(a.x, a.y) || seen(b.x, b.y))) continue
            if (l == Line.STROM) for (side in floatArrayOf(-13f, 13f)) {
                val along = abs(b.x - a.x) > abs(b.y - a.y); val ox = if (along) 0f else side; val oz = if (along) side * .2f else 0f; val top = if (q.parent < 0) 48f else 73f
                var px = a.x + ox; var py = 73f; var pz = a.y + oz
                for (n in 1..4) { val u = n / 4f; val nx = a.x + ox + (b.x - a.x) * u; val ny = 73f + (top - 73f) * u - sin(u * PI.toFloat()) * 17f + sin(t * 1.7f + a.x) * 1.2f; val nz = a.y + oz + (b.y - a.y) * u; bar(px, py, pz, nx, ny, nz, 1.3f, 0x2A2830); px = nx; py = ny; pz = nz }
            } else { val c = if (l == Line.WASSER) (if (q.on) 0x3FA7D6 else 0x7A8A92) else (if (q.on) 0xF2C53D else 0x8A8268); val e = if (l == Line.WASSER) 0f else 4f; bar(a.x + e, 2.6f, a.y + e, b.x + e, 2.6f, a.y + e, 4.4f, c); if (abs(b.y - a.y) > 1f) bar(b.x + e, 2.6f, a.y + e, b.x + e, 2.6f, b.y + e, 4.4f, c) }
        }
        for (h in s.grid.hazards) if (seen(h.x, h.y)) {
            val fade = min(1f, (h.life - h.age) * .8f)
            when (h.line) {
                Line.WASSER -> {
                    put(Model.PUDDLE, m.id().t(h.x, 3.5f + h.x % 1f * .3f, h.y).s(h.r * fade, 1f, h.r * .8f * fade), if (h.live && (t * 14f).toInt() % 2 == 0) 0xE8F8FF else 0x4FB4E0)
                    if (h.age < h.life * .7f) for (n in 0..6) { val u = (t * 1.4f + n / 7f) % 1f; put(Model.PUFF, m.id().t(h.x + sin(n * 2.4f) * u * 22f, 8f + u * (1f - u) * 230f, h.y + cos(n * 2.4f) * u * 16f).s(4f + 4f * u), 0xBFE6F5) }
                }
                Line.STROM -> for (n in 0..3) { val a = ((t * 17f).toInt() * 37 + n * 97) % 63 * .1f; val r = h.r * (.4f + (n * 31 + (t * 17f).toInt() * 7) % 10 * .05f); bar(h.x, 6f, h.y, h.x + cos(a) * r, 8f + (n * 13 + (t * 17f).toInt()) % 22, h.y + sin(a) * r, 1.8f, 0xBFF0FF, 1f) }
                Line.GAS -> for (n in 0..6) { val a = n * .9f + t * .5f; val u = h.r * (.3f + n % 3 * .3f); put(Model.PUFF, m.id().t(h.x + cos(a) * u, 12f + 7f * sin(t * 1.6f + n), h.y + sin(a) * u * .8f).s(h.r * .2f * fade), 0xD8D964) }
            }
            if (h.live) for (n in 0..2) { val a = ((t * 13f).toInt() * 41 + n * 71) % 63 * .1f; bar(h.x, 5f, h.y, h.x + cos(a) * h.r * .9f, 7f, h.y + sin(a) * h.r * .7f, 1.6f, 0xE8FBFF, 1f) }
        }
        for (o in s.orbs) if (seen(o.x, o.y)) put(Model.DNA, m.id().t(o.x, 10f + 5f * sin(t * 3f + o.x), o.y).ry(t * 2.4f).s(1.5f * min(1f, o.age * 4f)), glow = .15f)
    }

    /** Filmschurken. Kollegen mit derselben Figur unterscheiden sich in der Farbe. Ausgangsmatrix steht am Boden, Blick nach +z. */
    private fun villain(f: Film, a: Actor, t: Float) {
        val bob = abs(sin(a.step))
        val c = TINTS[f.ordinal * 5 % TINTS.size]; val first = f.ordinal < 20
        fun own(q: Int) = if (first) q else c
        when (f.look) {
            Look.ZOMBIE -> { m.s(2.3f).rz(sin(t * 1.6f) * .1f); put(Model.ZOMBIE, m, own(0x3A3A46), HAIR[f.ordinal % HAIR.size]); put(Model.MOUTH_OPEN, m); for (q in floatArrayOf(-1f, 1f)) { limb(Model.LEG, q * 2.3f, 8f, 0f, q * sin(a.step) * .4f, 0f, 0x55555F); limb(Model.ARM, q * 5f, 17f, 0f, -1.4f + .1f * sin(t * 3f + q), 0f, own(0x3A3A46)) } }
            Look.BAER -> { m.t(0f, bob * 7f, 0f).rz(sin(t * 31f) * .05f).s(2.2f); put(Model.BEAR, m, own(0x7A4A2A)) }
            Look.REIFEN -> { m.t(0f, 28f, 0f).ry(1.5708f).rz(-t * 5f).s(2f); put(Model.TIRE, m); m.id().t(a.x, 30f, a.y).ry(a.yaw + 1.5708f); for (q in floatArrayOf(-1f, 1f)) { put(Model.EYE, k.set(m).t(q * 7f, 6f, 10f).s(6f), WHITE); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.45f)) } }
            Look.GLIBBER -> { val w = sin(t * 4f) * .1f; put(Model.BLOB, m.s(1.9f * (1f + w), 1.9f * (1f - w), 1.9f * (1f + w)), own(0xE0506E)) }
            Look.SCHLANGE -> put(Model.SNAKE, m.ry(sin(t * 5f) * .18f).s(2.2f), own(0x5E8C3A))
            Look.KUSCHEL -> { m.t(0f, bob * 9f, 0f).s(1.8f); put(Model.CRITTER, m, own(0x5E9A45)) }
            Look.SPINNE -> put(Model.SPIDER, m.t(0f, abs(sin(t * 9f)) * 2f, 0f).s(2f), own(0x4A3A56))
            Look.PUPPE -> { m.s(1.7f); human(0xD8222A, 0xE0602A, a.step, true, 0f, t); m.t(0f, 4.4f, 0f); put(Model.BROW, j.set(m).t(-2.4f, 19.6f, 6f).rz(-.5f).s(2f)); put(Model.BROW, j.set(m).t(2.4f, 19.6f, 6f).rz(.5f).s(2f)) }
            Look.FLIEGE -> { m.t(0f, 36f + sin(t * 7f) * 6f, 0f).s(2.4f); put(Model.FLY_BODY, m); for (q in floatArrayOf(-1f, 1f)) put(Model.FLY_WING, j.set(m).t(q * 2f, 3.4f, 0f).ry(-q * .7f).rz(q * (.5f + .6f * sin(t * 70f)))) }
            Look.ECHSE -> { m.rz(sin(a.step * .5f) * .08f).s(3f); put(Model.KAIJU, m, own(0x4F6F56)); if (sin(t * 1.3f) > .6f) for (n in 0..3) put(Model.PUFF, k.set(m).t(0f, 32f, 14f + n * 6f).s(2.4f + n * 1.4f), 0x9FE8FF, glow = .6f) }
            Look.MASKE -> { m.s(2.4f); human(own(0x4A5A46), 0x2B2430, a.step, false, 0f, t); put(Model.MASK, m) }
            Look.OMA -> { m.s(2.5f).rz(sin(t * 3f) * .06f); oma(t); for (q in floatArrayOf(-1f, 1f)) put(Model.TEAR, j.set(m).t(q * 3f, 17f, 6f).s(1f, 1.6f, 1f), 0x8FB56A) }
            Look.FORSCHER -> { m.s(2.2f); human(0xF4F7F8, 0x2B2430, a.step, false, 0f, t); put(Model.COAT, m) }
            Look.GEIST -> if (f == Film.VIDEOSPUK) { m.t(sin(t * 31f) * .6f, 0f, 0f).s(2.4f); human(0xF4F7F8, 0x14121A, a.step * .4f, false, 0f, t); put(Model.PUFF, k.set(m).t(0f, 22f, 3.4f).s(5.6f, 7.4f, 4f), 0x14121A); put(Model.PUFF, k.set(m).t(0f, 14f, 5f).s(4.4f, 7f, 2f), 0x14121A); put(Model.EYE, k.set(m).t(2.2f, 22f, 7.4f).s(1.5f), WHITE); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.5f)) } else { m.t(0f, 8f + 5f * sin(t * 2.2f), 0f).s(2.3f); put(Model.DEVIL, m, own(0x5A4A3A), 0x2A1C1C); put(Model.MOUTH_OPEN, m); for (q in floatArrayOf(-1f, 1f)) limb(Model.ARM, q * 5f, 17f, 0f, sin(t * 9f + q) * .5f, q * 2f, 0x5A4A3A) }
            Look.HAI -> { m.t(0f, 30f + sin(t * 3f) * 4f, 0f).ry(sin(t * 6f) * .16f).s(2f); put(Model.SHARK, m); put(Model.SHARK_JAW, m.t(0f, -4.6f, 8f).rx(.1f + .4f * abs(sin(t * 6f)))) }
            Look.FLUGHAI -> { for (n in 0..7) { val an = t * 9f + n * .8f; put(Model.PUFF, k.set(m).t(cos(an) * (6f + n * 2.4f), 4f + n * 7f, sin(an) * (6f + n * 2.4f)).s(7f + n), 0xDDE6EA) }; m.t(0f, 66f, 0f).ry(t * 4f).rz(.3f).s(1.8f); put(Model.SHARK, m); put(Model.SHADES, j.set(m).t(0f, 3f, 13f).s(1.3f)); put(Model.SHARK_JAW, m.t(0f, -4.6f, 8f).rx(.3f)) }
            Look.MARS -> { put(Model.MARTIAN, m.t(0f, bob * 3f, 0f).s(2.2f)) }
            Look.CLOWN -> { m.t(0f, bob * 5f, 0f).s(2.3f); human(0x5CB8A8, 0xF4EFE2, a.step, true, 0f, t); put(Model.CLOWN, m) }
            Look.PULLI -> { m.s(2.3f); human(0xC2303E, 0x5B3C2C, a.step, false, 0f, t); put(Model.CLAWS, m) }
            Look.VAMPIR -> { m.t(0f, 5f + 3f * sin(t * 2.4f), 0f).s(2.3f); put(Model.VAMP, m, WHITE, HAIR[f.ordinal % HAIR.size]); for (n in 0..1) put(Model.BAT, j.set(m).t(cos(t * 3f + n * 3.1f) * 14f, 28f, sin(t * 3f + n * 3.1f) * 14f).s(.5f, .5f * (.4f + abs(sin(t * 14f))), .5f)) }
            Look.WERWOLF -> { m.t(0f, bob * 5f, 0f).s(2.2f); wolf(0x7A5A44, a.step, t, false) }
            Look.AFFE -> { m.t(0f, bob * 6f, 0f).s(3f); put(Model.BEAR, m.rx(-.5f), if (f == Film.AFFENKOENIG) 0x3A322E else 0x4A4038); if (f == Film.ROBOGORILLA) put(Model.PUFF, j.set(m).t(0f, 25f, 13f).s(9.6f), 0xC9D2D6) }
            Look.RIESE -> { m.s(3.9f); human(c, HAIR[f.ordinal % HAIR.size], a.step * .5f, true, 0f, t); if (f == Film.WISCHMOPP) put(Model.PLANK, j.set(m).t(8f, 17f, 6f).rz(1.4f).s(1.4f, .7f, .5f), 0x9A6A3C) }
            Look.NAGER -> { m.t(0f, bob * 6f, 0f).s(2.7f); put(Model.RAT, m, c) }
            Look.SCHAF -> { m.t(0f, bob * 5f, 0f).s(2.7f); put(Model.SHEEP, m); for (q in SIDE) put(Model.EYE, j.set(m).t(q * 1.8f, 15.4f, 12.8f).s(1.2f), 0xFF3A1E, glow = 1f) }
            Look.SCHWEIN -> { m.t(0f, bob * 3f, 0f).s(3.1f); put(Model.PIG, m, 0x8A6A58); for (q in SIDE) put(Model.HAT_TOP, j.set(m).t(q * 3f, 9f, 12f).rx(-1f).s(.24f, 1f, .24f), 0xFFF6E4) }
            Look.VOGEL -> { m.t(0f, 8f + bob * 6f, 0f).s(2.3f); put(Model.PENGUIN, m); put(Model.FEATHERS, j.set(m).t(0f, -6f, -5f)); for (q in SIDE) limb(Model.WING, q * 7f, 15f, 0f, 0f, q * (1.3f + .7f * sin(t * 15f)), c, 1.6f) }
            Look.FISCHMANN -> { m.s(2.3f); put(Model.ZOMBIE, m, 0x4E8A6A, 0x3F7A5A); put(Model.MOUTH_OPEN, m); put(Model.FEATHERS, j.set(m).t(0f, 2f, -5f).s(.8f)); for (q in SIDE) { limb(Model.LEG, q * 2.3f, 8f, 0f, q * sin(a.step) * .5f, 0f, 0x6AA88A, 1.2f); limb(Model.ARM, q * 5f, 17f, 0f, -1f, q * .5f, 0x4E8A6A, 1.2f) } }
            Look.KRAKE -> { m.t(0f, 10f, 0f); squid(t * .8f, false, 1.4f) }
            Look.DOPPELHAI -> { m.t(0f, 30f + sin(t * 3f) * 4f, 0f).s(1.9f); for (q in SIDE) { put(Model.SHARK, k.set(m).t(q * 5f, 0f, 0f).ry(q * (.35f + .1f * sin(t * 5f + q)))); put(Model.SHARK_JAW, k.t(0f, -4.6f, 8f).rx(.1f + .4f * abs(sin(t * 6f + q)))) } }
            Look.PFLANZE -> { m.s(2.2f).rz(sin(t * 3f) * .1f); put(Model.CACTUS, m, if (f == Film.KAROTTE) 0xF08A24 else if (f == Film.PILZMANN) 0xD8C8B0 else 0x5E9A45); for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 3f, 25f, 5f).s(2.6f), WHITE); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.45f)) }; put(Model.MAW, k.set(m).t(0f, 17f, 5.4f).s(4f, 3f + sin(t * 8f), 3f)) }
            Look.TEUFEL -> { m.t(0f, bob * 4f, 0f).s(2.4f); put(Model.DEVIL, m, c, 0x2A1C1C); put(Model.MOUTH_OPEN, m); for (q in SIDE) { limb(Model.LEG, q * 2.3f, 8f, 0f, q * sin(a.step) * .6f, 0f, WHITE); limb(Model.ARM, q * 5f, 17f, 0f, -.9f, q * .7f, c) } }
            Look.MUMIE -> { m.s(2.3f); human(0xF3EAD2, 0xF3EAD2, a.step, true, 0f, 1f); put(Model.BANDAGE, m); if (f == Film.RENTENMUMIE) put(Model.HAT_COWBOY, j.set(m).t(0f, 28f, 0f).s(1.2f), 0x8A5A34) }
            Look.HIRN -> { m.t(0f, 34f + 6f * sin(t * 2.6f), 0f); put(Model.BRAIN, j.set(m).s(24f)); for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 9f, 0f, 20f).s(8f), WHITE); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.45f)) }; for (n in 0..5) put(Model.PUFF, k.set(m).t(sin(t * 4f + n) * 4f, -14f - n * 4f, -8f).s(4f - n * .4f), 0xF28CA8) }
            Look.AUTO -> { m.t(0f, 3f + abs(sin(t * 20f)), 0f).s(2f); put(Model.CAR, m, c); for (q in SIDE) put(Model.EYE, k.set(m).t(q * 6f, 7f, 18f).s(3.2f), 0xFFE45C, glow = .8f); put(Model.MAW, k.set(m).t(0f, 4.4f, 18f).s(6f, 2.4f, 2f)) }
            Look.MASCHINE -> { m.t(sin(t * 43f), 28f, 0f).s(2.9f, if (f == Film.MANGEL) 2.9f else 4.2f, 2.9f); put(Model.WASHER, m); for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 3.2f, 5.4f, 7.6f).s(1.9f, if (f == Film.MANGEL) 1.9f else 1.3f, 1.5f), 0xFF5A3A, glow = .6f); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.45f)) } }
            Look.SCHNEEMANN -> { m.t(0f, bob * 6f, 0f).s(2f); put(Model.PUFF, k.set(m).t(0f, 9f, 0f).s(11f), WHITE); put(Model.PUFF, k.set(m).t(0f, 24f, 0f).s(8f), WHITE); put(Model.PUFF, k.set(m).t(0f, 36f, 0f).s(6f), WHITE); put(Model.HAT_TOP, k.set(m).t(0f, 40f, 0f).s(1.1f), 0x2B2430); put(Model.CUBE, k.set(m).t(0f, 36f, 8f).s(1.8f, 1.8f, 7f), 0xF08A24); for (q in SIDE) { put(Model.PUPIL, k.set(m).t(q * 2.4f, 38f, 5.4f).s(1.3f)); put(Model.BROW, k.set(m).t(q * 2.4f, 40f, 5.6f).rz(q * .5f).s(2f)) } }
            Look.LEBKUCHEN -> { m.t(0f, bob * 7f, 0f).s(2.4f); put(Model.PERSON, m, 0xA8622E, 0xA8622E); put(Model.MOUTH_OPEN, m); for (q in SIDE) { limb(Model.LEG, q * 2.3f, 8f, 0f, q * sin(a.step), 0f, 0xA8622E, 1.3f); limb(Model.ARM, q * 5f, 17f, 0f, 0f, q * 1.4f, 0xA8622E, 1.3f) }; for (n in 0..2) put(Model.PUFF, k.set(m).t(0f, 9f + n * 3.4f, 3.6f).s(1f), WHITE) }
            Look.WEIHNACHT -> { m.s(2.4f); human(0xC2202A, WHITE, a.step, false, 0f, t); put(Model.PUFF, k.set(m).t(0f, 16.6f, 5f).s(4f, 5f, 2.4f), WHITE); put(Model.FIRE_HAT, m); put(Model.PUFF, k.set(m).t(0f, 32f, 0f).s(2.4f), WHITE); put(Model.PUFF, k.set(m).t(-8f, 14f, -6f).s(8f), 0x9A6A3C) }
            Look.NADEL -> { m.s(2.3f); human(0x1D1B26, 0xE4E0E8, a.step, false, 0f, t); for (n in 0..17) { val q = n * 2.4f; val u = .15f + n / 24f; put(Model.CUBE, k.set(m).t(cos(q) * 5.6f * sin(u * 1.5f), 23f + 5.6f * cos(u * 1.5f), sin(q) * 5.4f * sin(u * 1.5f)).ry(-q).rz(-u * 1.5f).s(.4f, 5f, .4f), 0xE9F2F6) } }
            Look.KUERBIS -> { m.s(2.4f); human(0x4A3A2A, 0xF08A24, a.step, true, 0f, t); put(Model.PUFF, k.set(m).t(0f, 24f, 0f).s(8f, 6.6f, 7.6f), 0xF08A24); for (q in SIDE) put(Model.EYE, k.set(m).t(q * 3f, 25f, 6.6f).s(1.7f), 0xFFE45C, glow = 1f); put(Model.CUBE, k.set(m).t(0f, 21.4f, 7f).s(5f, 1.4f, 1f), 0xFFE45C, glow = 1f) }
            Look.WICHTEL -> { m.t(0f, bob * 6f, 0f).s(3f); put(Model.GNOME, m) }
            Look.DONUT -> { m.t(0f, 30f + bob * 8f, 0f).rz(sin(t * 3f) * .3f).s(1f); for (n in 0..11) { val q = n * TAU / 12; put(Model.PUFF, k.set(m).t(cos(q) * 17f, sin(q) * 17f, 0f).s(9.6f), 0xE0A25A); put(Model.PUFF, k.set(m).t(cos(q) * 17f, sin(q) * 17f, 3f).s(8.6f), 0xFF8AC0) }; for (q in SIDE) { put(Model.EYE, k.set(m).t(q * 7f, 16f, 11f).s(5f), WHITE); put(Model.PUPIL, k.t(0f, 0f, .7f).s(.45f)) } }
            Look.TOMATE -> { m.t(0f, bob * 12f, 0f).rx(sin(a.step) * .3f).s(1.9f); put(Model.TOMATO, m) }
        }
    }

    internal fun oma(t: Float) { put(Model.OMA, m); put(Model.HANDBAG, j.set(m).t(5f, 15f, 1f).rx(sin(t * 13f) * 1.3f).rz(-.5f)) }

    private fun junk(type: Junk, col: Int, t: Float, v: Int = -1) {
        when (type) {
            Junk.PLANK -> put(Model.PLANK, m, col); Junk.ROOF -> put(Model.ROOF_BIT, m, col); Junk.CAR -> put(Model.CAR, m.t(0f, -8f, 0f), col); Junk.TREE -> put(Model.TREE, m.t(0f, -14f, 0f).s(.8f), 0x6FA544)
            Junk.PERSON -> { m.t(0f, -14f, 0f); if (shot!!.sim.level.region.theme == Theme.ICE) put(Model.PENGUIN, m) else citizen(if (v < 0) col shr 4 and 1023 else v, t * 17f, true, 0f, t, true) }
            Junk.KID -> { m.t(0f, -11f, 0f); kid(col, t, t * 14f) }
            Junk.SITTER -> put(Model.SITTER, m.t(0f, -14f, 0f)); Junk.SOFA -> put(Model.SOFA, m); Junk.WASHER -> put(Model.WASHER, m); Junk.GNOME -> put(Model.GNOME, m.t(0f, -8f, 0f)); Junk.GRILL -> put(Model.GRILL, m)
        }
    }

    internal fun squid(t: Float, landed: Boolean, scale: Float) {
        k.set(m)
        put(Model.SQUID_HEAD, m.t(0f, sin(t * 9f) * 2f, 0f).s(scale, scale * (1f + .06f * sin(t * 12f)), scale))
        for (i in 0 until 8) {
            val a = i * TAU / 8 + .2f; val len = if (landed) 88f else 44f; val slap = sin(t * 8f + i * 2.3f)
            for (q in 1..13) {
                val u = q / 13f; val y = if (landed) max(4f, 9f + u * (1f - u) * 40f + max(0f, slap) * u * u * 78f) else 10f - u * 30f + slap * u * 9f
                val r = 7.8f * (1.1f - u * .6f)
                put(Model.SUCKER_BALL, m.set(k).t(cos(a + slap * u * .25f) * len * u, y, sin(a + slap * u * .25f) * len * u).s(r * scale))
            }
        }
    }

    private fun projectile(q: Projectile, s: Sim, t: Float) {
        m.id().t(q.x, lift(q.x, q.y) + q.z, q.y)
        val yaw = atan2(q.vx, q.vy)
        when (q.type) {
            Shot.TIRE -> put(Model.TIRE, m.t(0f, 14.5f, 0f).ry(yaw + 1.5708f).rz(q.age * 21f))
            Shot.STEIN -> put(Model.BOULDER, m.t(0f, 14f, 0f).rx(q.age * 12f).s(1f), 0x8A8478)
            Shot.NUSS -> { val h = s.level.hero; m.t(0f, 6f, 0f).rx(q.age * 14f); when (h) { Hero.LAMA -> put(Model.PUFF, m.s(7f), 0xDDF0C8); Hero.RATTE -> put(Model.CUBE, m.s(1.6f, 1.6f, 26f), 0xE9F2F6, glow = .3f); Hero.REICHER -> put(Model.PUFF, m.s(9f, 10f, 9f), 0xF7F7F2); Hero.SEUCHE -> put(Model.PUFF, m.s(8f), Side.SEUCHE.color and WHITE); else -> put(Model.PUFF, m.s(7f, 9f, 7f), 0x9A6232) } }
            Shot.BAT -> put(Model.BAT, m.t(0f, 16f, 0f).ry(yaw).s(1.5f, 1.5f * (.35f + abs(sin(q.age * 22f))), 1.5f))
            Shot.SHARK -> {
                m.t(0f, 16f, 0f).ry(yaw + sin(q.age * 15f) * .3f).rx(sin(q.age * 9f) * .16f).s(1.45f)
                put(Model.SHARK, m); put(Model.SHARK_JAW, m.t(0f, -4.6f, 8f).rx(.12f + .55f * abs(sin(q.age * 11f))))
            }
            Shot.SQUID -> squid(q.age, q.landed, if (q.landed) 1.35f else 1.1f)
            Shot.DIXI -> put(Model.DIXI, m.t(0f, 16f, 0f).rx(q.age * 7f).rz(q.age * 4f).t(0f, -18f, 0f).s(1.15f))
            Shot.OMA -> { if (q.landed) m.ry(yaw).rz(sin(q.age * 11f) * .08f).s(1.5f) else m.t(0f, 14f, 0f).rx(q.age * 6f).t(0f, -14f, 0f).s(1.5f); oma(if (q.landed && q.hits == 0) 0f else q.age) }
            Shot.KUH -> { if (q.landed) { val sq = max(0f, 1f - q.age * 3f); m.ry(q.tx).s(1.5f + sq * .6f, 1.5f * (1f - sq * .5f), 1.5f + sq * .6f) } else m.t(0f, 18f, 0f).rx(q.age * 4f).ry(q.tx).t(0f, -18f, 0f).s(1.5f); put(Model.COW, m) }
            Shot.TICKET -> put(Model.TICKET, m.t(0f, 10f, 0f).ry(q.age * 9f).rz(q.age * 5f).s(1.7f))
            Shot.GOAT -> { m.t(0f, 14f, 0f).rx(q.age * 6f).ry(q.sx + q.tx).t(0f, -14f, 0f).s(1.35f); goat(COATS[(q.tx.toInt() and 0xFF) % COATS.size], 1f, t, 0f, q.tx.toInt() % 3 == 0) }
            Shot.KID -> { m.t(0f, 13f, 0f).rx(q.age * 9f).t(0f, -13f, 0f).s(1.25f); kid(0x6C4A8C, t, t * 16f) }
            Shot.GUST -> for (i in 0..5) { val a = q.age * 13f + i * TAU / 6; val z = 6.5f - i * .8f; put(Model.PUFF, k.set(m).t(cos(a) * 10f, 8f + sin(a) * 10f, sin(a + 1f) * 6f).s(z), if (i % 2 == 0) WHITE else 0x9ADCF6, glow = .15f) }
        }
    }

    internal fun storm(s: Sim, t: Float, foe: Boolean = false) {
        // Gesicht: sitzt vorn auf dem Trichter und dreht sich zur Kamera
        val lost = s.phase == Phase.LOST && !foe; val wild = foe || rage > .5f
        val dx = cam.ex - f.x; val dz = cam.ez - f.z; val yaw = atan2(dx, dz) + lookX * .45f; val sx = sin(yaw); val sz = cos(yaw)
        val e = f.r * .34f
        fun face(u: Float, side: Float, rise: Float, out: Float): Aff { val rr = f.rad(u) * out; return m.id().t(f.cx(u) + sx * rr + sz * side, f.y + f.h * u + rise, f.cz(u) + sz * rr - sx * side).ry(yaw).rx(-.32f) }
        val blink = if (t % 3.7f < .13f) .12f else 1f
        for (q in floatArrayOf(-1f, 1f)) {
            val big = (if (q < 0) 1f else .86f) * (if (wild) 1.15f + .08f * sin(t * 31f + q) else 1f)
            face(.67f, q * e * 1.04f, 0f, .93f); put(Model.EYE, m.s(e * big, e * big * blink, e * big), if (wild) 0xFFE45C else WHITE, glow = if (wild) .5f else 0f)
            if (lost) { for (w in floatArrayOf(-.78f, .78f)) put(Model.BROW, k.set(m).t(0f, 0f, .8f).rz(w).s(.8f, .8f, .8f)) }
            else if (blink == 1f) put(Model.PUPIL, m.t(lookX * .38f, lookZ * -.3f + .02f, .66f).s(if (wild) .24f else .46f))
            face(.67f, q * e * 1.1f, e * (if (wild) 1.25f else 1.12f), 1f); put(Model.BROW, m.rz(q * (if (lost) -.35f else if (wild) .52f else .36f)).s(e * 1.05f, e * 1.05f, e))
        }
        val gape = if (wild) 1.5f + .3f * abs(sin(t * 17f)) else if (s.combo > 6) 1.15f + .2f * abs(sin(t * 9f)) else .8f
        if (!lost) { face(.5f, 0f, -e * .15f, .98f); put(Model.MAW, m.s(e * .95f * (.7f + gape * .3f), e * .72f * gape, e)) }

        // Das Hoernchen: ein Stock, laengst Stein
        face(.8f, 0f, 0f, .97f); put(Model.STICK, m.rx(.75f).s(e * .13f), 0x9A948C)
        for (o in s.riders) if (!foe) { val a = o.ang; val rr = f.rad(o.h) * 1.1f + 6f; m.id().t(f.cx(o.h) + cos(a) * rr, f.y + f.h * o.h, f.cz(o.h) + sin(a) * rr).ry(-a).s(1.05f); if (o.squirrel) put(Model.SQUIRREL, m.s(1.5f), 0x7DA35A) else { put(Model.ZOMBIE, m, s.shirt(o.variant), folk.hair(o.variant)); attire(o.variant); put(Model.MOUTH_OPEN, m); for (q in SIDE) limb(Model.ARM, q * 5f, 17f, 0f, -1.5f + .5f * sin(t * 12f + q), 0f, s.shirt(o.variant)) } }
        if (!foe) for (o in s.orbit) if (o.life > 0f) {
            val u = o.h * .88f + .08f; val rr = f.rad(u) * 1.2f + 7f; val z = min(1f, o.life)
            m.id().t(f.cx(u) + cos(o.ang) * rr, f.y + f.h * u, f.cz(u) + sin(o.ang) * rr).ry(-o.ang).rx(o.spin * .012f).rz(o.spin * .007f).s(z * (.62f + f.r * .0055f))
            junk(o.type, o.color, t, o.variant)
        }
        // Staub am Fuss, Wolkenkranz oben
        val dust = when (s.level.region.theme) { Theme.ICE -> 0xF4FBFD; Theme.DESERT -> 0xEFCF9C; Theme.ALPINE -> 0xE6E4D6; Theme.MOND -> 0xCFCED8; Theme.HOELLE -> 0x8A5A54; Theme.SUESS -> 0xFFF4F8; Theme.MEER -> 0xD6EEF0; Theme.VELTHAR -> 0xD8C8F0; Theme.WEIHNACHT -> 0xF7FBFC; else -> 0xE7DAC2 }
        for (i in 0 until 26) {
            val p = (t * 1.25f + i * .137f) % 1f; val a = t * 4.6f + i * 2.4f; val d = f.r * (.3f + (.8f + i % 5 * .12f) * p)
            put(Model.PUFF, m.id().t(f.x + cos(a) * d, f.y + 3f + p * f.r * .3f, f.z + sin(a) * d).s(f.r * (.13f + .2f * p) * sin((1f - p) * 1.57f) + .5f), dust)
        }
        val cloud = if (wild) 0xB98BE8 else 0xDCE6E8
        for (i in 0 until 15) { val a = -t * 1.3f + i * TAU / 15; val rr = f.rad(1f) * 1.07f; put(Model.PUFF, m.id().t(f.cx(1f) + cos(a) * rr, f.y + f.h * (1f + .025f * sin(t * 4f + i * 2f)), f.cz(1f) + sin(a) * rr).s(f.r * (.23f + .07f * (i * 7 % 4)), f.r * .19f, f.r * (.23f + .07f * (i * 7 % 4))), cloud) }
    }

    private fun link(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, w: Float, col: Int) {
        val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0; val l = sqrt(dx * dx + dy * dy + dz * dz)
        put(Model.CUBE, m.id().t((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2).ry(atan2(dx, dz)).rx(acos((dy / l).coerceIn(-1f, 1f))).s(w, l * 1.06f, w), col, glow = 1.4f)
    }

    internal fun bolt(x: Float, z: Float, seed: Int, age: Float) {
        var px = x; var py = 0f; var pz = z; val w = 9f * (1f - age / .3f) + 1f
        for (i in 1..7) { val nx = x + (seed * (i * 31 + 7)) % 71 - 35f; val ny = i * 78f; val nz = z + (seed * (i * 17 + 3)) % 51 - 25f; link(px, py, pz, nx, ny, nz, w, 0xFFF2A8); if (i % 3 == 1) link(nx, ny, nz, nx + (seed % 2 * 2 - 1) * 60f, ny - 46f, nz + 20f, w * .5f, 0xE2C2FF); px = nx; py = ny; pz = nz }
    }

    private fun surroundings(s: Sim, sh: Shoot) {
        // Die Stadt schwebt auf einem Wolkenmeer
        val c = palette(s.level.region.theme); val low = rgb(c, 6)
        for (i in 0 until 30) {
            val a = i * TAU / 30 + sh.t * .006f; val d = s.size * .5f + 210f + i * 53 % 170; val r = 120f + i * 37 % 90
            put(Model.PUFF, m.id().t(s.size / 2 + cos(a) * d * 1.18f, -150f + sin(sh.t * .4f + i) * 9f, s.size / 2 + sin(a) * d * 1.18f).s(r * 1.3f, r * .62f, r), low)
        }
        if (sh.attract) for (i in 0 until 16) { val a = i * TAU / 16 + sh.t * .012f; put(Model.PUFF, m.id().t(s.x + cos(a) * 1900f, 620f + i * 71 % 260, s.y + sin(a) * 1900f).s(420f, 120f, 260f), rgb(c, 0)) }
    }

    // ---------------------------------------------------------------- Schlussbilder, direkt vor der Linse

    /** Matrix im Kameraraum, z negativ = vor der Linse. */
    private fun lens(x: Float, y: Float, z: Float): Aff {
        m.id(); val a = m.a
        for (i in 0..2) { a[i * 4] = cam.right[i]; a[i * 4 + 1] = cam.up[i]; a[i * 4 + 2] = cam.back[i] }
        a[3] = cam.ex; a[7] = cam.ey; a[11] = cam.ez
        return m.t(x, y, z)
    }

    internal fun ease(t: Float, a: Float, b: Float): Float { val u = ((t - a) / (b - a)).coerceIn(0f, 1f); return 1f - (1f - u) * (1f - u) * (1f - u) }

    private fun winner(sh: Shoot) {
        val e = sh.endT; if (e < .1f) return
        val halfH = tan(Camera.FOV / 2) * 100f; val halfW = halfH * cam.aspect; val fit = min(1f, halfW / 19.5f).coerceAtLeast(.8f)
        val inn = ease(e, .15f, .6f); val laughing = e in .45f..3.7f; val over = 1f + .28f * sin(inn * PI.toFloat())
        // Ziege schiesst von unten ins Bild
        val y0 = halfH * .16f - 38f * fit - (1f - inn) * 80f
        lens(sin(e * 6f) * (if (laughing) .7f else .1f), y0, -100f).ry(sin(e * 2.2f) * .16f).s(1.5f * fit, 1.5f * fit * over, 1.5f * fit)
        goat(0xF2E8D6, if (laughing) 1f else 0f, e, 0f, e > 4.6f, pose = .02f)
        if (laughing) for (i in 0 until 10) { val u = (e * 1.5f + i * .1f) % 1f; val q = if (i % 2 == 0) -1f else 1f; put(Model.TEAR, lens(q * (6f + u * 13f), halfH * .1f + 8f * u - 24f * u * u, -78f).s(1.5f * (1.2f - u))) }
        // Konfetti aus Hausrat
        for (i in 0 until 14) { val u = (e * .34f + i * .0714f) % 1f; lens(((i * 61 % 100) / 50f - 1f) * halfW * 1.15f, halfH * (1.2f - 2.4f * u), -118f).rx(e * 3f + i).ry(e * 2f + i * 2f).s(.34f); junk(intArrayOf(7, 8, 9, 10, 0, 2, 6)[i % 7].let { Junk.entries[it] }, COATS[i % 4], e) }
    }

    private fun loser(sh: Shoot) {
        val e = sh.endT; val land = .32f; val dist = 100f
        val halfH = tan(Camera.FOV / 2) * dist; val halfW = halfH * cam.aspect; val fit = min(1f, halfW / 19.5f)
        val u0 = (e / land).coerceIn(0f, 1f); val hit = e > land
        val len = halfH * 1.36f; val jolt = if (hit) exp(-(e - land) * 6f) else 0f
        val slip = if (hit) (1f - 1f / (1f + (e - land) * .5f)) * halfH * .26f else 0f
        val z = -dist - (1f - u0) * 520f; val turn = (1f - u0) * 5.2f - .1f; val flat = if (hit) .34f + .25f * jolt * abs(sin(e * 34f)) else 1f
        val wide = if (hit) 1.12f + .3f * jolt else 1f
        fun px(u: Float) = (sin(u * 4.4f + .4f) * len * .13f * (1f + u) + sin(e * (if (e < 1.5f) 9f else 2.2f) + u * 7f) * len * (.006f + .02f * jolt) * u) * fit
        val top = halfH * .74f - slip
        fun at(u: Float, dz: Float) = lens(0f, top - len * .5f, z).rz(turn).t(px(u), len * .5f - len * u, dz)
        val n = 84
        for (i in 0..n) { val u = i / n.toFloat(); val w = len * (.108f - .09f * u) * wide * fit * (1f + .1f * jolt * sin(u * 25f + e * 40f)); put(Model.SUCKER_BALL, at(u, 0f).s(w, w, w * flat * 1.6f)) }
        put(Model.STUMP, at(0f, 0f).t(0f, len * .012f, 0f).s(len * .108f * wide * fit, len * .1f, len * .108f * flat * 1.6f * fit))
        var u = .045f; while (u < .97f) { val w = len * (.108f - .09f * u) * wide * fit; put(Model.SUCKER, at(u, w * flat * 1.62f).t(w * .3f, 0f, 0f).s(w * .34f, w * .34f, w * .3f)); u += .066f - .042f * u }
        if (hit) for (i in 0 until 15) { // Schleim
            val g = i * 2.4f; val d = .5f + (i * 37 % 60) / 100f; val r = (1.2f + i * 13 % 15 * .13f) * fit; val run = min(1f, (e - land) * .3f) * (3f + i * 7 % 5)
            val x = cos(g) * halfW * d; val y = halfH * .16f + sin(g) * halfH * .62f * d
            put(Model.PUFF, lens(x, y, -dist - 5f).s(r, r * .9f, r * .4f), 0x8E2752); put(Model.PUFF, lens(x, y - run / 2, -dist - 5f).s(r * .3f, r * .4f + run / 2, r * .25f), 0x8E2752); put(Model.PUFF, lens(x, y - run, -dist - 5f).s(r * .42f), 0x8E2752)
        }
        val ft = e - FLY_AT
        if (ft > 0f) {
            val w = flown(ft)
            fun fx(v: Float) = halfW * (.6f * sin(v * 2.3f) + .24f * sin(v * 5.1f + 1f))
            fun fy(v: Float) = halfH * (.28f - .32f * cos(v * 1.7f) - .1f * sin(v * 4.3f))
            val came = min(1f, ft * 1.6f); val sits = flown(ft + .01f) - w < .005f
            lens(fx(w) * came - (1f - came) * halfW * 1.4f, fy(w), -dist + 9f).rz(atan2(fy(w + .03f) - fy(w), fx(w + .03f) - fx(w)) + 1.5708f).rx(1.5708f).s(.36f * fit)
            if (sits) m.rz(sin(e * 5f) * .04f)
            k.set(m); put(Model.FLY_BODY, m)
            for (q in floatArrayOf(-1f, 1f)) { layer = 2; put(Model.FLY_WING, j.set(k).t(q * 1.4f, 3.6f, 1.6f).ry(q * if (sits) -.35f else -1.1f).rz(q * if (sits) .1f else .5f + .6f * sin(e * 170f))) }
        }
    }

    // ---------------------------------------------------------------- Rendern

    /** Je neun Werte: Himmel oben, Mitte, unten. */
    private fun palette(th: Theme) = when (th) {
        Theme.MILD -> floatArrayOf(.24f, .38f, .48f, .62f, .74f, .76f, .93f, .88f, .76f)
        Theme.ALPINE -> floatArrayOf(.27f, .42f, .60f, .66f, .80f, .88f, .93f, .95f, .96f)
        Theme.WARM -> floatArrayOf(.24f, .38f, .56f, .93f, .68f, .52f, 1f, .85f, .66f)
        Theme.DESERT -> floatArrayOf(.36f, .38f, .52f, .94f, .72f, .48f, .98f, .84f, .62f)
        Theme.MEER -> floatArrayOf(.04f, .22f, .34f, .16f, .52f, .60f, .42f, .78f, .74f)
        Theme.MOND -> floatArrayOf(.03f, .03f, .09f, .09f, .10f, .22f, .30f, .32f, .48f)
        Theme.HOELLE -> floatArrayOf(.14f, .03f, .06f, .48f, .13f, .10f, .98f, .46f, .14f)
        Theme.SUESS -> floatArrayOf(.52f, .74f, .92f, .96f, .78f, .86f, 1f, .93f, .82f)
        Theme.VELTHAR -> floatArrayOf(.10f, .05f, .26f, .46f, .24f, .62f, .98f, .62f, .74f)
        Theme.WEIHNACHT -> floatArrayOf(.08f, .13f, .32f, .30f, .42f, .62f, .92f, .80f, .74f)
        Theme.ICE -> floatArrayOf(.20f, .34f, .54f, .62f, .80f, .92f, .92f, .97f, 1f)
    }
    private fun rgb(c: FloatArray, o: Int) = ((c[o] * 255).toInt() shl 16) or ((c[o + 1] * 255).toInt() shl 8) or (c[o + 2] * 255).toInt()

    fun render(w: Int, h: Int) {
        val sh = shot ?: return
        val s = sh.sim
        val target = gl.currentTarget()
        for ((md, b) in local) { val ms = meshes[md.ordinal]; gl.bindVao(0); gl.upload(ms.vbo, b.data, b.n, false); ms.verts = b.n / Builder.STRIDE }; local.clear()
        groundData?.let { b -> ground?.let { g -> gl.deleteBuffer(g.vbo); for (l in g.layers) { if (l.vbo != 0) gl.deleteBuffer(l.vbo); if (l.vao != 0) gl.deleteVao(l.vao) } }; ground = mesh(b); groundData = null }
        ground!!.layers[0].let { b -> b.n = 1; b.data.fill(0f, 0, INST); b.data[0] = 1f; b.data[5] = 1f; b.data[10] = 1f }
        for (ms in meshes) for (b in ms.layers) if (b.n > 0) sync(ms, b)
        sync(ground!!, ground!!.layers[0])

        // Sonne: orthografisch um das Geschehen
        val reel = sh.reel; val bare = set; val funnels = listOfNotNull(own.takeIf { it.r > 3f }, twin.takeIf { twinOn })
        val reach = if (reel != null) 520f else if (sh.attract) 620f else 470f + s.r * 2.2f
        val sx = -.50f; val sy = .74f; val sz = .45f
        val fx = if (reel != null) stage.x else f.x; val fz = if (reel != null) stage.z - 60f else f.z - (if (sh.attract) 200f else 90f)
        val sun = Mat.mul(Mat.ortho(reach, 10f, 3000f), Mat.look(fx + sx * 1500f, sy * 1500f, fz + sz * 1500f, fx, 0f, fz))
        gl.depth(true); gl.blend(false)
        gl.bindTarget(shadow[0], shadowSize, shadowSize); gl.clear(0f, 0f, 0f, false)
        gl.use(depthP); gl.mat4(loc(depthP, "uVP"), sun); gl.offset(true)
        for (ms in meshes) { drawLayer(ms, 0); drawLayer(ms, 1) }
        gl.offset(false)
        // Der Trichter wirft seinen Schatten ueber denselben Trichter-Shader
        for (q in funnels) { gl.use(stormP); stormUniforms(sun, sh.t, q); gl.bindVao(stormVao); gl.u1f(loc(stormP, "uShell"), 1f); gl.u1f(loc(stormP, "uSpin"), 0f); gl.u1f(loc(stormP, "uCut"), 0f); gl.draw(stormVerts, 1) }

        val c = if (reel?.cut == Cut.HORROR) NIGHTMARE else bare ?: palette(s.level.region.theme)
        gl.bindTarget(target, w, h); gl.clear(c[3], c[4], c[5], true)
        backdrop(0f, c, 1f, sh.t)
        gl.bindShadow(shadow[1])
        light(modelP, c, sun, true); gl.u1f(loc(modelP, "uAlpha"), 1f)
        if (bare == null || reel?.cut == Cut.HORROR) drawLayer(ground!!, 0)
        for (ms in meshes) drawLayer(ms, 0)
        for (q in funnels) {
            light(stormP, c, sun, true); stormUniforms(cam.vp, sh.t, q); gl.bindVao(stormVao)
            SHELLS.forEach { (shell, spin, cut) -> gl.u1f(loc(stormP, "uShell"), shell); gl.u1f(loc(stormP, "uSpin"), spin); gl.u1f(loc(stormP, "uCut"), cut); gl.draw(stormVerts, 1) }
        }
        gl.use(modelP); gl.blend(true, true); gl.u1f(loc(modelP, "uAlpha"), .42f)
        for (ms in meshes) drawLayer(ms, 1)
        if (!sh.attract && s.phase != Phase.RUN && sh.endT > 0f) {
            if (s.phase == Phase.WON) backdrop(1f, floatArrayOf(.18f, .46f, .47f, .85f, .72f, .30f, .13f, .34f, .37f), .96f * ease(sh.endT, .05f, .4f), sh.t) else backdrop(2f, floatArrayOf(.10f, .09f, .16f, .10f, .09f, .16f, .10f, .09f, .16f), .5f * ease(sh.endT, 0f, .3f), sh.t)
            gl.blend(false); gl.clear(0f, 0f, 0f, false); gl.depth(true)
            light(modelP, floatArrayOf(.5f, .56f, .64f, .5f, .56f, .64f, 1f, 1f, 1f), sun, false); gl.u3f(loc(modelP, "uSunCol"), .62f, .56f, .42f); gl.u3f(loc(modelP, "uSky"), .40f, .44f, .52f); gl.u3f(loc(modelP, "uGround"), .30f, .26f, .32f); gl.u1f(loc(modelP, "uAlpha"), 1f)
            val r = cam.right; val q = cam.up; val b = cam.back
            gl.u3f(loc(modelP, "uSunDir"), r[0] * -.55f + q[0] * .62f + b[0] * .56f, r[1] * -.55f + q[1] * .62f + b[1] * .56f, r[2] * -.55f + q[2] * .62f + b[2] * .56f); gl.u1f(loc(modelP, "uFogFar"), 90000f)
            for (ms in meshes) drawLayer(ms, 2)
        }
        gl.blend(false); gl.bindVao(0)
    }

    private fun light(p: Int, c: FloatArray, sun: FloatArray, shadows: Boolean) {
        gl.use(p)
        gl.mat4(loc(p, "uVP"), cam.vp); gl.mat4(loc(p, "uSun"), sun)
        val fear = shot!!.reel?.cut == Cut.HORROR
        if (p == modelP) gl.u3f(loc(p, "uWarp"), if (fear) .022f + .05f * (if (sin(shot!!.t * 3.1f) * sin(shot!!.t * 7.7f) > .55f) 1f else 0f) else 0f, shot!!.t, 0f)
        gl.u3f(loc(p, "uEye"), cam.ex, cam.ey, cam.ez); gl.u3f(loc(p, "uFog"), c[3], c[4], c[5]); gl.u3f(loc(p, "uSunDir"), -.50f, .74f, .45f)
        val g = rage * .24f
        gl.u3f(loc(p, "uSunCol"), .70f - g * .2f, .60f - g * .7f, .43f + g * .7f)
        gl.u3f(loc(p, "uSky"), .47f + g * .2f, .53f - g * .3f, .64f + g * .5f); gl.u3f(loc(p, "uGround"), .37f + g * .1f, .31f - g * .2f, .35f + g * .3f)
        if (shot!!.sim.event == Event.DISCO && shadows) { val q = shot!!.t * 5f; gl.u3f(loc(p, "uSunCol"), .5f + .5f * sin(q), .5f + .5f * sin(q + 2.1f), .5f + .5f * sin(q + 4.2f)) }
        if (fear) { val q = if (sin(shot!!.t * 23f) + sin(shot!!.t * 9.1f) > 1.1f) .75f else .14f; gl.u3f(loc(p, "uSunCol"), q, q * .12f, q * .08f); gl.u3f(loc(p, "uSky"), .17f, .04f, .06f); gl.u3f(loc(p, "uGround"), .10f, .02f, .03f) }
        gl.u1f(loc(p, "uFogFar"), if (fear) 420f else if (set != null) 2600f else if (shot!!.attract) 2100f else camD * 1.75f); gl.u1f(loc(p, "uShadowOn"), if (shadows) 1f else 0f); gl.u1i(loc(p, "uShadow"), 0)
    }

    private fun stormUniforms(vp: FloatArray, t: Float, f: Funnel) {
        val p = stormP
        gl.mat4(loc(p, "uVP"), vp); gl.u3f(loc(p, "uBase"), f.x, f.y, f.z); gl.u3f(loc(p, "uLean"), f.lx, f.lz, 0f)
        gl.u1f(loc(p, "uR"), f.r); gl.u1f(loc(p, "uH"), f.h); gl.u1f(loc(p, "uT"), t); gl.u1f(loc(p, "uRage"), if (f === twin) 1f else rage)
    }

    private fun backdrop(mode: Float, c: FloatArray, a: Float, t: Float) {
        gl.depth(false); gl.blend(mode > 0f); gl.use(backP); val p = backP
        gl.u3f(loc(p, "uTop"), c[0], c[1], c[2]); gl.u3f(loc(p, "uMid"), c[3], c[4], c[5]); gl.u3f(loc(p, "uLow"), c[6], c[7], c[8])
        gl.u1f(loc(p, "uMode"), if (mode > 0f) 1f else 0f); gl.u1f(loc(p, "uT"), t); gl.u1f(loc(p, "uAlpha"), a); gl.u1f(loc(p, "uAspect"), cam.aspect)
        gl.bindVao(quadVao); gl.draw(3, 1); gl.depth(true); gl.blend(false)
    }

    private fun sync(ms: Mesh, b: Batch) {
        if (b.vao == 0) {
            b.vao = gl.vao(); b.vbo = gl.vbo(); gl.bindVao(b.vao)
            gl.bindVbo(ms.vbo)
            gl.attrib(0, 3, Builder.STRIDE, 0, false); gl.attrib(1, 3, Builder.STRIDE, 3, false); gl.attrib(2, 4, Builder.STRIDE, 6, false)
            gl.upload(b.vbo, b.data, b.n * INST, true)
            for (i in 0..5) gl.attrib(3 + i, 4, INST, i * 4, true)
            gl.bindVao(0)
        } else gl.upload(b.vbo, b.data, b.n * INST, true)
    }

    private fun drawLayer(ms: Mesh, l: Int) { val b = ms.layers[l]; if (b.n > 0) { gl.bindVao(b.vao); gl.draw(ms.verts, b.n) } }

    private val SHELLS = arrayOf(Triple(1f, 0f, 0f), Triple(1.13f, -1.6f, 1.02f), Triple(1.27f, -2.6f, 1.22f))
    private val SIDE = floatArrayOf(-1f, 1f)
    private val HOMES = arrayOf(Model.HOME_0, Model.HOME_1)
    private val FITS = arrayOf(Model.FIT_0, Model.FIT_1, Model.FIT_2, Model.FIT_3, Model.FIT_4)
    private val NIGHTMARE = floatArrayOf(.02f, .0f, .02f, .2f, .02f, .03f, .46f, .06f, .04f)
    private val HATS = arrayOf(Model.HAT_COWBOY, Model.HAT_BOWLER, Model.HAT_TOP)
    private val HATCOL = intArrayOf(0x8A5A34, 0x3A3240, 0x5A7A4A, 0xC2392E, 0xE0C080)
    private val FARM = arrayOf(Model.DOG, Model.SHEEP, Model.PIG, Model.HORSE)
    private val ZOO = arrayOf(Model.ELEPHANT, Model.LION, Model.GIRAFFE, Model.DOG)
    private val STALLS = Array(14) { if (it < 9) Model.valueOf("STALL_$it") else arrayOf(Model.HOF, Model.SPEICHER, Model.TOEPFEREI, Model.DENKMAL, Model.ACRE)[it - 9] }
    private val LOTS = arrayOf(Model.LOT_0, Model.LOT_1, Model.LOT_2, Model.LOT_PARK)
    private val GEARS = Array(11) { Model.valueOf("GEAR_$it") }
    private val TINTS = intArrayOf(0x5A7A9A, 0x9A5A4A, 0x6A8A5A, 0x8A6AA0, 0xC28A3A, 0x4A8A8A, 0xB05A80)
    private val HAIR = intArrayOf(0x5A3A24, 0x2B2430, 0xD9A441, 0xB5522B, 0x9A8F86, 0xF2BC92, 0xE46FA8)
    private val COATS = intArrayOf(0xF7F2E8, 0xF7F2E8, 0xB98A5E, 0x6E6470)
}

const val FLY_AT = 1.1f

/** Flugzeit der Fliege ohne die Pausen, in denen sie (auch im Ton) sitzt. */
fun flown(u: Float) = u - (u - 2.64f).coerceIn(0f, .54f) - (u - 5.33f).coerceIn(0f, .4f) - max(0f, u - 6.9f)
