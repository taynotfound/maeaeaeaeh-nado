package com.taynotfound.maehnado.gl

import com.taynotfound.maehnado.Actor
import com.taynotfound.maehnado.Cut
import com.taynotfound.maehnado.Look
import com.taynotfound.maehnado.Reel
import com.taynotfound.maehnado.Sim
import com.taynotfound.maehnado.Story
import com.taynotfound.maehnado.Timing
import com.taynotfound.maehnado.Who
import com.taynotfound.maehnado.tale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Regie: Nahaufnahme eines Konkurrenten, Albtraum vor dem Weltuntergang, Comic und seine Fortsetzung. */
internal class Stage(private val sc: Scene) {
    /** Worum sich gerade alles dreht. */
    var x = 0f; private set
    var z = 0f; private set
    /** Dorthin schaut der Star. */
    var facing = 0f; private set
    private val m get() = sc.m
    private val k get() = sc.k
    private val cam get() = sc.cam
    private companion object { const val W = 0xFFFFFF; const val FUR = 0xF3E6D0; const val TAU = 6.2832f }
    private var own = false; private var gate = false
    private fun ease(t: Float, a: Float, b: Float): Float { val u = ((t - a) / (b - a)).coerceIn(0f, 1f); return u * u * (3 - 2 * u) }
    private fun lerp(a: Float, b: Float, u: Float) = a + (b - a) * u
    private fun hash(n: Int) = ((n * 7919 + 131) % 997) / 997f

    // ---------------------------------------------------------------- In der Stadt

    private fun tall(a: Actor?): Float = if (a == null) (if (own) (if (sc.shot!!.sim.level.hero == null) sc.f.h * 1.02f else when (sc.shot!!.sim.level.hero!!) { com.taynotfound.maehnado.Hero.SEUCHE -> 120f; com.taynotfound.maehnado.Hero.LAMA, com.taynotfound.maehnado.Hero.REITER, com.taynotfound.maehnado.Hero.ZIEGE, com.taynotfound.maehnado.Hero.WERWOLF -> 124f; else -> 100f }) else if (gate) (if (sc.shot!!.sim.inferno.gate.maw == com.taynotfound.maehnado.Maw.LOCH) 34f else 104f) else 44f) else when (a.who) {
        Who.BOSS -> 130f; Who.TEUFEL -> 40f; Who.STREITHAHN -> 54f; Who.DOOM -> 124f; Who.TORNADO -> 190f; Who.DAEMON -> 76f; Who.LAMA -> 56f + max(0, a.loot) * 3f; Who.RATTE -> 20f; Who.VIRUS -> 36f; Who.HOERNCHEN, Who.ZHOERNCHEN -> 36f; Who.PILLE -> 38f; Who.SOLDAT -> 40f; Who.WOLF -> 50f; Who.VAMP -> 44f; Who.REICHER -> 46f; Who.SCHLEIM -> 66f
        Who.SCHURKE -> when (a.film!!.look) { Look.RIESE, Look.AFFE -> 110f; Look.ECHSE -> 140f; Look.SCHNEEMANN -> 100f; Look.VOGEL, Look.GEIST -> 84f; Look.DOPPELHAI -> 76f; Look.FLUGHAI -> 105f; Look.GLIBBER, Look.TOMATE -> 62f; Look.SPINNE, Look.NAGER, Look.AUTO -> 44f; Look.HAI -> 54f; else -> 70f }
        else -> 38f
    }

    /** Breite Schnauzen brauchen Abstand. */
    private fun wide(a: Actor?) = when (a?.film?.look) { Look.HAI -> 1.75f; Look.AUTO -> 1.8f; Look.GLIBBER, Look.TOMATE -> 1.25f; Look.VAMPIR, Look.SPINNE -> 1.15f; else -> 1f }

    /** Drei Schnitte in drei Sekunden: von unten, von der Seite, mitten ins Gesicht. */
    fun close(r: Reel) {
        val b = r.debut!!; val a = b.who; own = b.own; gate = b.gate; x = a?.x ?: b.x; z = a?.y ?: b.y; val y = sc.lift(x, z); val t = r.t
        if (r.cut == Cut.HORROR) {
            val u = t / Timing.LORE; val cut = u.toInt(); val q = u - cut
            val w = cut * 2.1f + .4f + q * .12f; val d = 300f - cut * 70f - q * 34f
            cam.tx = x + sin(t * 1.3f) * 9f; cam.ty = y + 60f; cam.tz = z; cam.ex = x + sin(w) * d; cam.ez = z + cos(w) * d; cam.ey = y + 26f + 10f * cut
            cam.roll = (if (cut % 2 == 0) .17f else -.22f) + sin(t * 2.3f) * .05f + (if (sin(t * 3.1f) * sin(t * 7.7f) > .55f) .12f else 0f)
            cam.update(); return
        }
        val h = tall(a); val cut = min(2, t.toInt()); val q = t - cut
        // Fuer kleine Figuren naeher heran, fuers Hochformat weiter weg
        val fit = max(h * 1.7f, 44f) * wide(a) / (min(cam.aspect, 1f) / .5f).coerceIn(.7f, 1.4f)
        val w = floatArrayOf(-.5f, .95f, .05f)[cut] + q * floatArrayOf(.35f, -.3f, .08f)[cut]
        val d = fit * floatArrayOf(1.75f, 1.9f, 1.55f - .4f * ease(q, 0f, .35f))[cut]
        facing = (if (cut == 2) w else .1f) + if (a?.film?.look == Look.REIFEN || a?.film?.look == Look.FLUGHAI) .7f else 0f
        cam.tx = x; cam.tz = z; cam.ty = y + h * floatArrayOf(.55f, .5f, .62f)[cut]
        if (cut == 2) cam.ty -= d * if (h < 37f || a?.film != null && h < 63f) .17f else .09f
        cam.ex = x + sin(w) * d; cam.ez = z + cos(w) * d; cam.ey = y + h * floatArrayOf(.22f, .9f, .75f)[cut] + 8f
        // In ein Loch schaut man von oben, vor einem Tor steht niemand im Weg
        if (gate) { val hole = h < 50f; val far = if (hole) 185f else d * 1.25f; cam.ex = x + sin(w * .6f) * far; cam.ez = z + cos(w * .6f) * far; cam.ey = y + if (hole) 150f - 20f * cut else h * .55f; cam.ty = y + if (hole) -14f else h * .34f }
        cam.roll = floatArrayOf(.1f, -.07f, 0f)[cut]
        if (cut == 2 && q < .3f) { cam.tx += sin(t * 90f) * h * .03f * (1f - q / .3f); cam.ty += cos(t * 83f) * h * .03f * (1f - q / .3f) }
        cam.update()
    }

    /** Steht etwas zwischen Kamera und Star? */
    fun free(px: Float, pz: Float, w: Float): Boolean {
        val dx = x - cam.ex; val dz = z - cam.ez; val l = max(1f, hypot(dx, dz)); val u = ((px - cam.ex) * dx + (pz - cam.ez) * dz) / (l * l)
        if (u < -.35f || u > 1f + (w + 26f) / l) return true
        return abs((px - cam.ex) * dz - (pz - cam.ez) * dx) / l > w + 24f * u.coerceIn(.3f, 1f) + 14f
    }

    /** Zwei Augen im Dunkeln, die mit jedem Satz naeher sind. */
    fun lurk(r: Reel, t: Float) {
        val n = (r.t / Timing.LORE).toInt(); val dx = cam.ex - x; val dz = cam.ez - z; val a = atan2(dx, dz); val y = sc.lift(x, z)
        sc.f.r = 0f
        for (i in 0..n * 3) { val q = if (i == 0) 0f else (hash(i) - .5f) * 260f; val far = if (i == 0) 0f else -40f - hash(i + 9) * 160f; val h = if (i == 0) 84f else 20f + hash(i + 5) * 90f; val z0 = if (i == 0) 9f + 5f * n else 3.4f
            val shut = if ((t * 1.7f + hash(i) * 5f) % 2.4f < .12f) .1f else 1f
            for (e in floatArrayOf(-1f, 1f)) { val o = q + e * z0 * 1.5f; m.id().t(x + cos(a) * o + sin(a) * far, y + h, z - sin(a) * o + cos(a) * far).ry(a).rz(e * -.3f).s(z0, z0 * .55f * shut, z0 * .4f); sc.put(Model.EYE, m, 0xFF2A1E, glow = 1f)
                sc.put(Model.CUBE, m.t(0f, 0f, 1f).s(.16f, 1.5f, .3f), 0x120405) } }
        // Nebel kriecht durch die Strasse
        for (i in 0..17) { val w = i * .35f + t * .1f; val d = 60f + hash(i) * 150f; sc.put(Model.PUFF, m.id().t(x + sin(w) * d, y + 4f + hash(i + 3) * 10f, z + cos(w) * d).s(34f, 9f, 26f), 0x3A1418) }
    }

    // ---------------------------------------------------------------- Auf der Buehne

    fun play(sh: Shoot, r: Reel) {
        x = 0f; z = 0f; sc.layer = 0; sc.f.r = 0f
        if (r.cut == Cut.FINALE) finale(sh.sim, r.t) else if (r.cut == Cut.CHIEFS) chiefs(r) else if (r.page < Story.pages.size) page(r.page, r.t) else film(sh.sim, r.t)
        cam.update()
    }

    private fun shot(tx: Float, ty: Float, tz: Float, w: Float, h: Float, d: Float) {
        // Im Hochformat zaehlt die Breite, im Querformat die Hoehe
        val q = d / (min(cam.aspect, .9f) / .5f).coerceIn(.62f, 1.3f)
        cam.tx = tx; cam.ty = ty; cam.tz = tz; cam.ex = tx + sin(w) * q; cam.ez = tz + cos(w) * q; cam.ey = ty + h * q
    }
    private fun colors(vararg c: Int) { sc.set = FloatArray(9) { (c[it / 3] shr (16 - it % 3 * 8) and 255) / 255f } }
    private fun disc(px: Float, py: Float, pz: Float, r: Float, h: Float, c: Int) = sc.put(Model.PUFF, m.id().t(px, py - h, pz).s(r, h, r * .8f), c)
    private fun meadow(c: Int, c2: Int) { disc(0f, 0f, 0f, 300f, 26f, c); disc(-210f, 24f, -230f, 190f, 90f, c2); disc(190f, 34f, -260f, 220f, 110f, c2); disc(20f, 14f, -330f, 260f, 90f, c) }
    private fun flowers(n: Int) { for (i in 0 until n) { val a = i * 2.4f; val d = 34f + hash(i) * 110f; sc.put(Model.FLOWER, m.id().t(cos(a) * d, -1.5f, sin(a) * d * .8f).s(1f + hash(i + 7) * .6f), intArrayOf(0xFF8FB0, 0xFFF4DC, 0x8FB8F0, 0xF2C53D)[i % 4]) } }
    private fun clouds(t: Float, c: Int = W) { for (i in 0..4) { val px = -260f + i * 120f + sin(t * .2f + i) * 14f; for (q in 0..2) sc.put(Model.PUFF, m.id().t(px + q * 26f, 190f + i % 2 * 44f + q % 2 * 9f, -300f).s(30f, 17f, 16f), c) } }
    /** Das Alpaka. horn: 0 kein, sonst Farbe des Stocks. */
    private fun paka(px: Float, pz: Float, yaw: Float, size: Float, coat: Int = FUR, step: Float = 0f, horn: Int = 0, hop: Float = 0f, lean: Float = 0f, sad: Boolean = false) {
        m.id().t(px, hop, pz).ry(yaw).rx(lean).s(size); sc.lama(coat, step, alpaca = true)
        if (horn != 0) sc.put(Model.STICK, sc.j.set(m).t(0f, 36.6f, 12f).rx(.7f).s(.95f), horn)
        if (sad) for (q in floatArrayOf(-1f, 1f)) sc.put(Model.TEAR, sc.j.set(m).t(q * 3f, 32f, 13f).s(.9f, .7f, .9f))
    }

    private fun page(n: Int, t: Float) {
        when (n) {
            0 -> { colors(0x7EC8E8, 0xCDEBEE, 0xFFF1C8); meadow(0x9CCB6A, 0x7DB85E); clouds(t); flowers(26); disc(-120f, 230f, -320f, 34f, 34f, 0xFFE07A)
                paka(0f, 0f, .25f + sin(t * .8f) * .3f, .9f, hop = abs(sin(t * 4f)) * 7f, step = t * 6f); moth(34f + sin(t * 1.3f) * 14f, 46f + sin(t * 2.1f) * 8f, 14f, t, 1f); shot(0f, 24f, 0f, .1f, .26f, 150f) }
            1 -> { colors(0x9AA8C8, 0xD8D0DA, 0xE8D8C8); meadow(0x9ABF70, 0x7A9E62); clouds(t, 0xD8D8E4)
                for (i in 0..4) { val a = -1.25f + i * .62f; val px = sin(a) * 62f; val pz = -14f - cos(a) * 26f; val laugh = abs(sin(t * 9f + i)) * 3f; paka(px, pz, atan2(-px, 30f - pz), 1.75f, intArrayOf(0x8A6A4C, 0xB98A5E, 0x5A4A44, 0xD8C0A0, 0x9A7A5A)[i], hop = laugh, lean = .16f + .05f * sin(t * 9f + i)) }
                paka(0f, 34f, .5f + sin(t) * .05f, .78f, lean = .12f, sad = true); shot(0f, 36f, 6f, -.12f, .3f, 215f) }
            2 -> { colors(0x8AD0E0, 0xD8F0E4, 0xFFF1C8); meadow(0x9CCB6A, 0x7DB85E); flowers(12); val q = t % 3.4f; val run = ease(q, 0f, 1.1f); val hit = q in 1.1f..1.9f
                sc.put(Model.TREE, m.id().t(48f, 0f, -6f).rz(if (hit) sin(t * 40f) * .04f else 0f).s(3f), 0x86B548); if (t < 1.1f) sc.put(Model.STICK, m.id().t(33f, 25f, 6f).rz(1.5708f).s(1.5f), 0x9A6A3C)
                paka(lerp(-62f, 14f, run) - (if (q > 1.1f) 12f * ease(q, 1.1f, 1.4f) else 0f), 6f, 1.45f - (if (q > 1.5f) ease(q, 1.5f, 2f) * 1.1f else 0f), 1f, step = t * 16f * (if (run < 1f) 1f else 0f), horn = if (t < 1.1f) 0 else 0x9A6A3C, hop = if (run < 1f) abs(sin(t * 10f)) * 6f else 0f, lean = if (q > 1.5f) sin(t * 5f) * .06f else .1f)
                if (q in 1.1f..3f) for (i in 0..4) { val a = t * 5f + i * 1.257f; sc.put(Model.CUBE, m.id().t(4f + cos(a) * 17f, 56f + sin(a * 2) * 2f, 10f + sin(a) * 14f).ry(a).rz(.78f).s(3.4f), 0xFFE07A, glow = .6f) }; shot(6f, 32f, 0f, .16f, .24f, 175f) }
            3 -> { colors(0xBFD8D8, 0xE8F0EA, 0xF4EAD8); disc(0f, 0f, 0f, 300f, 20f, 0xE4DCCB); for (i in 0..5) sc.put(Model.STALL_6, m.id().t(-250f + i * 100f, 0f, -190f).s(2f), 0xF4F7F8, 0xD8322A)
                m.id().t(-30f, 0f, -30f).ry(.75f).s(1.9f); sc.put(Model.ELEPHANT, m, 0x9A6A48); sc.put(Model.TUSKS, m); sc.put(Model.HOOP, k.set(m).t(0f, 33f, 13f).rx(1.2f).s(6f, 4f, 6f), 0xE9EDEE); sc.put(Model.PUFF, k.set(m).t(0f, 36f, 18f).s(2.6f), 0xC9D2D6, glow = .4f)
                paka(24f, 34f, -.6f, .95f, horn = 0x9A6A3C, lean = -.08f + sin(t * 2f) * .03f, sad = true); shot(-4f, 38f, 0f, .05f, .22f, 225f) }
            4 -> { val u = (t / 5f).coerceIn(0f, 1f); val warm = (t * 1.6f).toInt() % 4; when (warm) { 0 -> colors(0x8AD0E0, 0xD8F0E4, 0xFFF1C8); 1 -> colors(0x5FC0E8, 0xBFE8F0, 0xFFE8A8); 2 -> colors(0xD8A070, 0xF0D0A0, 0xE8C090); else -> colors(0xA8B8D0, 0xDDE4EC, 0xF4F7FA) }
                meadow(intArrayOf(0x9CCB6A, 0x7DB85E, 0xC9A050, 0xEAF2F6)[warm], intArrayOf(0x7DB85E, 0x5E9A45, 0xB07A3A, 0xD8E4EC)[warm]); sc.put(Model.TREE, m.id().t(-58f, 0f, -50f).s(2.6f), intArrayOf(0x9CCB6A, 0x5E9A45, 0xD8822A, 0xE4EEF4)[warm])
                if (warm == 3) for (i in 0..30) sc.put(Model.PUFF, m.id().t((hash(i) - .5f) * 170f, 110f - (t * 40f + hash(i + 4) * 120f) % 115f, (hash(i + 8) - .5f) * 90f).s(1.8f), W)
                val c = { q: Int, a: Int, b: Int -> lerp((a shr q and 255).toFloat(), (b shr q and 255).toFloat(), u).toInt() shl q }
                paka(0f, 0f, .5f, 1.25f, horn = c(16, 0x9A6A3C, 0xA8A49C) or c(8, 0x9A6A3C, 0xA8A49C) or c(0, 0x9A6A3C, 0xA8A49C)); shot(6f, 46f, 6f, .35f, .14f, lerp(125f, 84f, ease(t, 0f, 4f))) }
            5 -> { colors(0x6A6A9A, 0xC8A0A8, 0xF0C090); meadow(0x7A9A5A, 0x5E7A50); for (i in 0..13) { val px = -96f + i % 7 * 32f + (i / 7) * 14f; val pz = -34f - i / 7 * 44f; sc.put(Model.GRAVE, m.id().t(px, 0f, pz).ry(sin(i * 2f) * .14f).rz(sin(i * 3f) * .05f).s(1.35f)) }
                for (i in 0..5) sc.put(Model.FLOWER, m.id().t(-60f + i * 24f, 0f, -14f).s(1f), 0xFFF4DC); paka(0f, 18f, .2f + sin(t * .7f) * .5f, 1.1f, horn = 0xA8A49C); shot(0f, 32f, -8f, .08f, .3f, 185f) }
            else -> { colors(0x141C3C, 0x34406E, 0x5A6A94); disc(0f, 0f, 0f, 90f, 30f, 0x4A5A78); disc(-190f, -50f, -200f, 170f, 60f, 0x36446A); disc(180f, -44f, -260f, 190f, 80f, 0x36446A); disc(70f, 190f, -330f, 40f, 40f, 0xFFF4D0)
                for (i in 0..44) sc.put(Model.CUBE, m.id().t((hash(i) - .5f) * 620f, 60f + hash(i + 11) * 300f, -420f).rz(.78f).s(2f + 1.4f * abs(sin(t * 1.4f + i))), 0xFFF6D8, glow = 1f); paka(0f, -4f, .5f, .95f, horn = 0xA8A49C, sad = true); shot(0f, 46f, 0f, .08f, .1f, lerp(150f, 240f, ease(t, 0f, 6f))) }
        }
    }

    private fun moth(px: Float, py: Float, pz: Float, t: Float, s: Float, flap: Float = .3f + 1f * abs(sin(t * 9f))) { m.id().t(px, py, pz).ry(.6f + sin(t) * .4f).rx(-.3f).s(s * .8f); for (q in floatArrayOf(-1f, 1f)) sc.put(Model.MOTH_WING, k.set(m).s(q, 1f, 1f).rz(flap), 0x7FB8F0, 0xFFE07A); sc.put(Model.CUBE, k.set(m).s(1.4f, 1.4f, 10f), 0x3A3240) }

    /** Der Comic endet, das Unglueck beginnt. */
    private fun film(s: Sim, t: Float) {
        val storm = ease(t, Story.STORM, Story.STORM + 2.4f)
        if (storm > .3f) colors(0x3A4660, 0x8A98A8, 0xC8B8A0) else colors(0x7EC0E0, 0xD8ECEE, 0xFFE8C4)
        disc(0f, 0f, 0f, 360f, 22f, 0xB4AEB4); disc(0f, 1.2f, 0f, 120f, 6f, 0xC8C2C4)
        val shirt = intArrayOf(0xE8C9A0, 0xC9D8D0, 0xE0A890, 0xD8D0E0)
        for (i in 0..8) { val a = -1.35f + i * .34f; val d = 235f + i % 2 * 34f; val fly = ease(storm * 2f - hash(i), .4f, 1f); m.id().t(sin(a) * d * (1f - fly * .7f), fly * 200f, -cos(a) * d * (1f - fly * .7f)).ry(-a + fly * 5f).rz(fly * 2f).s(1.3f * (1f - fly * .5f)); sc.put(if (i % 3 == 1) Model.BLOCK else Model.HOUSE_A, m, shirt[i % 4], if (i % 2 == 0) 0xB5563C else 0x5A6A7A) }
        clouds(t, if (storm > .3f) 0x7A8494 else W)
        val fall = ease(t, Story.TIP, Story.CRASH).let { it * it }; val down = t > Story.CRASH; val since = t - Story.CRASH
        // Der Turm kippt nach vorn
        if (!down) sc.put(Model.TOWER, m.id().t(0f, 0f, -44f).rz(if (t > Story.SCREAM) sin(t * 34f) * .008f else 0f).rx(fall * 1.5f).s(.62f, .8f, .62f), 0xD8C9B0, 0x7A5A6A)
        else { for (i in 0..15) { val a = i * 2.4f; val d = 8f + i * 3.4f; sc.put(if (i % 3 == 0) Model.ROOF_BIT else Model.CUBE, m.id().t(cos(a) * d, 5f + hash(i) * 9f, sin(a) * d * .8f).ry(a).rz(hash(i + 3)).let { if (i % 3 == 0) it.s(1.5f) else it.s(17f + hash(i) * 14f, 13f, 14f) }, intArrayOf(0xD8C9B0, 0xB8A890, 0x7A5A6A)[i % 3]) }; for (i in 0..5) sc.put(Model.CUBE, m.id().t(-20f + i * 9f, 20f + hash(i + 2) * 7f, -8f + i % 2 * 12f).ry(i * 1f).rz(.2f).s(18f, 10f, 13f), 0xC9B99E)
            if (since < 1.6f) for (i in 0..21) { val a = i * 2.4f; val u = since / 1.6f; sc.put(Model.PUFF, m.id().t(cos(a) * (20f + u * 110f), 8f + 40f * u * hash(i), sin(a) * (20f + u * 90f)).s(30f * (1f - u) + .1f), 0xE8DCC8) } }
        // Das Alpaka sitzt und schreit. Danach sieht man noch Horn, Kopf und Fuesse
        val scream = t in Story.SCREAM..Story.CRASH; val dead = t > Story.FART + .8f
        if (!down) { paka(0f, 26f, .15f, .95f, horn = 0xA8A49C, lean = if (scream) -.2f + sin(t * 40f) * .02f else 0f); if (scream) sc.put(Model.MAW, sc.j.set(m).t(0f, 30.4f, 14.6f).s(3.4f, 4.4f + sin(t * 24f), 2f)) }
        else { m.id().t(4f, -12f, 40f).ry(.35f).rx(.22f).s(.95f); sc.put(Model.ALPACA, m, FUR); sc.put(Model.STICK, sc.j.set(m).t(0f, 36.6f, 12f).rx(.7f), 0xA8A49C); if (dead) for (q in floatArrayOf(-1f, 1f)) for (e in floatArrayOf(-.78f, .78f)) sc.put(Model.BROW, k.set(m).t(q * 2.7f, 33.8f, 13.6f).rz(e).s(1.7f)) }
        // Ein Mensch. Natuerlich.
        if (t > Story.JUMP && storm < .5f) { val u = ease(t, Story.JUMP, Story.JUMP + .7f); val yay = t > Story.YAY; val hop = if (yay) abs(sin(t * 9f)) * 7f else 0f
            m.id().t(lerp(110f, -4f, u), lerp(0f, 32f, u) + sin(u * 3.14f) * 46f + hop, lerp(30f, 2f, u)).ry(if (yay) 0f else -1.2f).s(1.25f); sc.human(0xF08A24, 0x5A3A24, t * 12f, true, 0f, t)
            if (yay) { val g = ease(t, Story.YAY, Story.YAY + .25f); sc.put(Model.FLAG, m.id().t(17f, 28f + (1f - g) * 26f, 6f).s(1.5f), 0xD8222A) } }
        // Der letzte Pups und seine Karriere
        val gas = t - Story.FART
        if (gas > 0f && storm < 1f) { val beat = ease(t, Story.BEAT, Story.GLITTER); val fly = max(0f, t - Story.GLITTER)
            val a = fly * 2.4f; val px = lerp(-17f, 10f, beat) + sin(a) * 15f * min(1f, fly); val py = 18f + gas.coerceAtMost(2.4f) * 7f + beat * 34f + min(fly, 4f) * 13f; val pz = 48f + cos(a) * 24f * min(1f, fly) - fly * 4f; val pop = ease(gas, 0f, .3f) * (1f - storm)
            for (i in 0..6) { val q = i * .9f + t * 2f; sc.put(Model.PUFF, m.id().t(px + cos(q) * 5f, py + sin(q * 1.3f) * 4f, pz + sin(q) * 5f).s((4.2f + i % 3) * pop + .1f), if (fly > 0f) (if (i % 2 == 0) 0xB8F0A8 else 0xD8B8FF) else 0xA8C86A, glow = if (fly > 0f) .35f else 0f) }
            if (fly > .2f) { for (q in floatArrayOf(-1f, 1f)) { sc.put(Model.EYE, m.id().t(px + q * 4f, py + 3f, pz + 9f).s(2.8f * pop + .1f), W); sc.put(Model.PUPIL, m.t(0f, .1f, .7f).s(.5f)) } }
            if (beat > 0f) for (i in 0..25) { val q = (t * 1.1f + hash(i)) % 1f; val b = hash(i + 6) * TAU; sc.put(Model.CUBE, m.id().t(px + cos(b) * q * 26f - sin(a) * q * 12f, py + sin(b * 2) * q * 20f - q * 9f, pz + sin(b) * q * 20f).ry(t * 8f + i).rz(.78f).s(2.6f * (1f - q) * pop + .1f), if (i % 3 == 0) 0xFFE07A else if (i % 3 == 1) 0xFF9AD8 else 0x9AF0FF, glow = .9f) } }
        if (t > Story.MOTH && storm < .4f) { val u = ease(t, Story.MOTH, Story.BEAT - .2f); val gone = ease(t, Story.GLITTER, Story.GLITTER + 2f); moth(lerp(-100f, -36f, u) - gone * 90f, lerp(92f, 46f, u) + sin(t * 3f) * 3f + gone * 80f, 54f, t, 1.25f, if (t in Story.BEAT - .35f..Story.BEAT + .1f) -1f + 5f * (t - Story.BEAT + .35f) else .3f + abs(sin(t * 9f))) }
        if (storm > 0f) { val f = sc.f; f.x = 0f; f.z = 10f; f.y = 0f; f.t = t; f.r = 40f * storm; f.h = f.r * 3.5f; f.lx = 0f; f.lz = 0f; sc.lookX = 0f; sc.lookZ = 0f; sc.rage = ease(t, Story.STORM + 1.6f, Story.STORM + 2.6f) * .45f; if (storm > .1f) sc.storm(s, t) }
        val near = ease(t, 0f, Story.SCREAM); val tight = lerp(330f, 125f, near)
        when {
            t < Story.TIP - .3f -> shot(0f, lerp(74f, 28f, near), 20f, .1f, .16f, tight)
            t < Story.JUMP - .3f -> { shot(0f, 56f, 6f, .3f, .2f, 250f); if (down && since < .7f) { cam.tx += sin(t * 80f) * 7f * (1f - since / .7f); cam.ty += cos(t * 91f) * 7f * (1f - since / .7f) } }
            t < Story.FART - .1f -> shot(2f, 48f, 10f, -.18f, .1f, 150f)
            t < Story.STORM - .4f -> { val u = ease(t, Story.GLITTER, Story.GLITTER + 2.6f); shot(lerp(-10f, 2f, u), lerp(36f, 70f, u), 46f, .05f, .08f, lerp(150f, 175f, u)) }
            else -> shot(0f, lerp(74f, 84f, storm), 0f, sin((t - Story.STORM) * .22f) * .5f, .1f, lerp(170f, 330f, storm))
        }
    }

    private fun mix(a: Int, b: Int, u: Float): Int { fun q(s: Int) = lerp((a shr s and 255).toFloat(), (b shr s and 255).toFloat(), u).toInt() shl s
        return q(16) or q(8) or q(0) }

    /** Velthar zerbricht. Uebrig bleiben Scherben, ein Alpaka und ein Pups mit Hunger. */
    private fun finale(s: Sim, t: Float) {
        val F = com.taynotfound.maehnado.Finale; colors(0x0E0A24, 0x2A1E5A, 0x5A3F8E); val crack = ease(t, F.CRACK, F.BANG); val bang = max(0f, t - F.BANG)
        for (i in 0..59) sc.put(Model.CUBE, m.id().t((hash(i) - .5f) * 900f, (hash(i + 11) - .4f) * 700f, -480f).rz(.78f).s(2f + 2f * abs(sin(t * 1.4f + i))), if (i % 4 == 0) 0x7FE8E0 else 0xFFF6D8, glow = 1f)
        val shake = crack * (if (bang > 0f) 0f else 1f)
        if (bang <= 0f) {
            m.id().t(sin(t * 47f) * 2.4f * shake, sin(t * 53f) * 2.4f * shake, 0f).ry(t * .25f).s(4.7f).t(0f, -17f, 0f); sc.put(Model.G_WORLD, m)
            for (i in 0..13) if (hash(i) < crack) { val a = i * 2.4f; val v = (hash(i + 3) - .5f) * 1.8f; val o = kotlin.math.cos(v); sc.put(Model.CUBE, m.id().t(sin(a) * o * 74f, sin(v) * 74f, abs(cos(a)) * o * 74f).rz(a * 3f).ry(a).s(5f, 34f * crack, 5f), 0xFFE07A, glow = 1f) }
        } else for (i in 0..69) { val a = i * 2.4f; val v = (hash(i + 3) - .5f) * 3f; val o = cos(v); val d = 20f + hash(i) * 60f + (1f - 1f / (1f + bang * 1.6f)) * (150f + hash(i + 8) * 260f) + bang * 5f; m.id().t(sin(a) * o * d, sin(v) * d * .8f, cos(a) * o * d).ry(bang * (hash(i) - .5f) * 2f + a).rx(bang * hash(i + 2) + i).s(1.2f + hash(i + 5) * 3.4f); sc.put(Model.SHARD, m) }
        if (bang in .01f..1.4f) for (i in 0..25) { val a = i * 2.4f; val u = bang / 1.4f; sc.put(Model.PUFF, m.id().t(sin(a) * u * 210f, cos(a * 1.7f) * u * 150f, cos(a) * u * 120f).s(44f * (1f - u) + .1f), if (i % 2 == 0) 0xFFE07A else 0xE86AB0, glow = .6f) }
        // Auf der groessten Scherbe sitzt, wer immer uebrig bleibt
        val ride = ease(t, F.RIDE - 1.4f, F.RIDE)
        if (ride > 0f) { val y = -34f + sin(t * .9f) * 4f - (1f - ride) * 260f; m.id().t(0f, y, 110f).ry(.3f).rz(sin(t * .7f) * .05f).s(4.6f); sc.put(Model.SHARD, m); paka(0f, 110f, .35f + sin(t * .6f) * .2f, .95f, horn = 0xA8A49C, hop = y + 19f)
            val gas = ease(t, 13f, 14.2f); if (gas > 0f) for (i in 0..8) { val q = i * .9f + t * 2f; sc.put(Model.PUFF, m.id().t(-34f + cos(q) * 7f, y + 34f + gas * 16f + sin(q * 1.3f) * 5f, 100f + sin(q) * 6f).s((5f + i % 3) * gas + .1f), if (i % 2 == 0) 0xB8F0A8 else 0xD8B8FF, glow = .4f) }
            if (gas > .6f) for (q in floatArrayOf(-1f, 1f)) { sc.put(Model.EYE, m.id().t(-34f + q * 5f, y + 54f, 113f).s(3.6f), W); sc.put(Model.PUPIL, m.t(0f, .1f, .7f).s(.5f)) } }
        val near = ease(t, F.RIDE - 1f, F.RIDE + 2f); shot(0f, lerp(-24f, -8f, near), lerp(0f, 100f, near), sin(t * .2f) * .2f, .12f, lerp(330f, 200f, near)); if (shake > 0f) { cam.tx += sin(t * 80f) * 4f * shake; cam.ty += cos(t * 91f) * 4f * shake }
    }

    // ---------------------------------------------------------------- Die Anfuehrer

    private fun chiefs(r: Reel) {
        val b = r.debut!!; val d = b.doom!!; val t = r.t; val n = d.tale.chiefs.size; val on = Timing.speaker(d, t)
        // Der Zuckerguss kommt vom Weltuntergang, das Dorf dahinter von hier
        val c = sc.folk; val q = com.taynotfound.maehnado.Talk.herald(c); val g = q.bg and W
        colors(mix(0xFFC8E0, g, .3f), mix(0xFFE8F0, g, .12f), 0xFFF6D8); disc(0f, 0f, 0f, 190f, 26f, mix(0xE88FB8, c.walls[0] and W, .45f)); disc(0f, 1.5f, 0f, 84f, 10f, mix(0xF2AFCB, c.walls[0] and W, .3f))
        for (i in 0..4) { val a = -1f + i * .5f; sc.put(if (i % 2 == 0) Model.HOME_0 else Model.HOME_1, m.id().t(sin(a) * 150f, 0f, -cos(a) * 128f).ry(-a * .7f).s(1.05f), c.walls[i % c.walls.size] and W, c.roofs[i % c.roofs.size] and W) }
        for (i in 0..5) { val s = if (i % 2 == 0) -1f else 1f; m.id().t(s * (74f + i * 9f), 0f, -30f - i * 9f).ry(-s * 1.1f).rz(sin(t * 40f + i) * .05f).s(1.05f); sc.citizen(i * 5 + 3, 0f, true, 0f, t + i) }
        for (i in 0..11) { val a = i * .524f; if (sin(a) < .1f) sc.put(Model.PUFF, m.id().t(cos(a) * 190f, 6f, sin(a) * 150f - 40f).s(46f, 30f, 34f), if (i % 2 == 0) W else 0xE8E0FF) }
        for (i in 0..9) sc.put(if (i % 3 == 0) Model.LOLLY else Model.FLOWER, m.id().t(-54f + i * 12f, -4f, 46f + hash(i) * 26f).ry(i * 1f).s(if (i % 3 == 0) .4f else 1.1f), intArrayOf(0xFFFFFF, 0xA8D8FF, 0xFFE07A)[i % 3])
        for (i in 0..15) { val a = i * 2.4f; sc.put(if (i % 2 == 0) Model.FLOWER else Model.LOLLY, m.id().t(cos(a) * (56f + i * 4f), -1f, sin(a) * (24f + i * 2f) - 66f).s(if (i % 2 == 0) 1.4f else .55f), intArrayOf(0xFF8FB0, 0xA8D8FF, 0xFFE07A, 0xC8F0B8)[i % 4]) }
        for (i in 0..22) sc.put(Model.CUBE, m.id().t((hash(i) - .5f) * 300f, 40f + (t * 14f + hash(i + 4) * 170f) % 170f, -130f).rz(.78f + t).s(4f), intArrayOf(0xFFE07A, 0xFF9AC8, 0xFFFFFF)[i % 3], glow = .7f)
        val gap = if (n > 2) 37f else 50f
        for (i in 0 until n) { val e = t - .12f - i * .16f; if (e < 0f) continue; val u = min(1f, e / Timing.POP); val pop = u * (1f + .9f * sin(u * PI.toFloat()) * (1f - u * .4f)); val row = if (n > 2) i % 2 * 26f else 0f
            m.id().t((i - (n - 1) / 2f) * gap, if (on == i) abs(sin(t * 8f)) * 6f else 0f, -row + (if (on == i) 12f else 0f)).ry(-(i - (n - 1) / 2f) * .16f).s(max(.01f, pop) * (if (on == i) 1.3f else 1.05f)); sc.chief(d, i, t, on == i) }
        val fx = on?.let { (it - (n - 1) / 2f) * gap * .8f } ?: 0f
        shot(fx, 36f, 0f, sin(t * .5f) * .1f, .3f, if (on == null) 185f else 150f)
    }
}

/** Kopfhoehe eines Anfuehrers fuer seine Sprechblase. */
fun mouthOf(cam: Camera, d: com.taynotfound.maehnado.Doom, i: Int): FloatArray? { val n = d.tale.chiefs.size; val gap = if (n > 2) 37f else 50f; return cam.project((i - (n - 1) / 2f) * gap, when (d.form.name) { "DREIBEIN" -> 86f; "REITER" -> 72f; else -> 56f }, 6f) }
