package com.taynotfound.maehnado

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Was die DLC-Figuren in der Stadt vorfinden oder hinterlassen. */
enum class Stuff { GRAB, GULLY, SCHLEIM, GLUT, FAHNE }
class Prop(val kind: Stuff, val x: Float, val y: Float, val r: Float, val life: Float = 1e9f) { var age = 0f; /** Sekunden, bis es wieder etwas taugt. */ var spent = 0f }

/**
 * Handhabung einer DLC-Figur: wie sie laeuft, womit sie arbeitet und was der Aktionsknopf tut.
 * Alles ausser dem Knopf passiert von selbst beim Lenken, damit ein Daumen reicht.
 */
abstract class Craft(protected val s: Sim, /** Beschriftung des Knopfs. */ val label: String, /** Einzeiler zum Einstieg. */ val how: String, private val every: Float) {
    var ready = 1f; private set
    /** Hoehe ueber dem Boden, nur fuers Bild. */
    var z = 0f; protected set
    /** In der Luft oder unter der Erde wird nichts gefressen. */
    open val aloft get() = leapT > 0f
    /** Mauern sind egal. */
    open val over get() = aloft
    /** Niemand laeuft weg. */
    open val meek get() = false
    /** Koerperfuelle, macht den Fresskreis groesser. */
    open val bulk get() = 1f
    open val note get() = ""
    val props = ArrayList<Prop>()
    private val felled = ArrayList<Thing>()

    open fun setup() {}
    open fun steer(dt: Float) = glide(dt, 1f)
    protected open fun step(dt: Float) {}
    /** Nach den Verbuendeten, um sie umzulenken. */
    open fun late(dt: Float) {}
    protected abstract fun act(): Boolean
    open fun bite(t: Thing) = 1f
    open fun spares(t: Thing) = false
    open fun ate(n: Int) {}
    protected open fun wrecked(t: Thing) {}
    fun fell(t: Thing) { felled += t }

    fun press() { if (ready < 1f) return; if (act()) { ready = 0f; s.kick = max(s.kick, .5f); s.fx.buzz(20) } else s.fx.sound(Sfx.CLICK, .5f, .6f) }
    fun update(dt: Float) {
        ready = min(1f, ready + dt / every * (1f + .15f * (s.hero?.special ?: 0) + .2f * (s.hero?.knack(Knack.KNOPF) ?: 0)))
        for (p in props) { p.age += dt; p.spent = max(0f, p.spent - dt) }
        props.removeAll { it.age > it.life }
        if (felled.isNotEmpty()) { val l = felled.toList(); felled.clear(); l.forEach { wrecked(it) } }
        step(dt)
    }

    // ---------------------------------------------------------------- Werkzeug

    protected val pushed get() = hypot(s.jx, s.jy) > .25f
    protected fun face(): Pair<Float, Float> { val a = if (pushed) s.jx else s.vx; val b = if (pushed) s.jy else s.vy; val d = hypot(a, b); return if (d < .01f) 0f to -1f else a / d to b / d }
    protected fun glide(dt: Float, k: Float, grip: Float = 6f) { val v = s.speed() * k; val q = min(1f, dt * grip); s.vx += (s.jx * v - s.vx) * q; s.vy += (s.jy * v - s.vy) * q }
    protected fun home(rad: Float, ok: (Thing) -> Boolean = { true }): Thing? {
        var b: Thing? = null; var bd = rad
        for (t in s.things) if (t.alive && t.kind >= Kind.HOUSE) { val d = t.dist(s.x, s.y); if (d < bd && ok(t)) { bd = d; b = t } }
        return b
    }
    /** Naechstes Haus, bevorzugt in Blickrichtung. */
    protected fun ahead(rad: Float, from: Float = 0f): Thing? { val (fx, fy) = face(); return s.things.filter { it.alive && it.kind >= Kind.HOUSE && it.dist(s.x, s.y) in from..rad }.minByOrNull { val dx = it.x - s.x; val dy = it.y - s.y; it.dist(s.x, s.y) - .7f * (dx * fx + dy * fy) } }
    protected inline fun people(rad: Float, f: (Actor) -> Unit) { for (n in s.actors.indices) { val a = s.actors[n]; if (!a.gone && a.who == Who.PERSON && hypot(a.x - s.x, a.y - s.y) < rad) f(a) } }
    protected fun boom(rad: Float, dmg: Float) { s.rings += Ring(s.x, s.y, rad); s.blast(s.x, s.y, rad, dmg * s.hpMul); s.shake = max(s.shake, 4f); s.fx.sound(Sfx.SMALL, .8f, .7f) }
    protected fun shoutOut(t: String) = s.say(t, s.x, s.y - 100f, s.hero!!.who.side.color, true)
    protected fun street(v: Float) = v % Sim.CELL < Sim.STREET
    protected val onStreet get() = street(s.x) || street(s.y)

    private var leapT = 0f; private var leapD = 1f; private var leapH = 0f; private var land: () -> Unit = {}
    /** Sprung im Bogen. steer() muss solange fly() aufrufen. */
    protected fun leap(tx: Float, ty: Float, v: Float, high: Float, then: () -> Unit) {
        val d = hypot(tx - s.x, ty - s.y); leapD = (d / v).coerceIn(.18f, .9f); leapT = leapD; leapH = high; land = then
        s.vx = (tx - s.x) / leapD; s.vy = (ty - s.y) / leapD
    }
    protected fun fly(dt: Float): Boolean {
        if (leapT <= 0f) return false
        leapT -= dt; z = max(0f, sin((1f - leapT / leapD).coerceIn(0f, 1f) * PI.toFloat()) * leapH)
        if (leapT <= 0f) { z = 0f; s.vx *= .3f; s.vy *= .3f; land() }
        return true
    }

    companion object {
        fun of(s: Sim, h: Hero): Craft = when (h) {
            Hero.ZOMBIE -> Horde(s); Hero.ZIEGE -> Ram(s); Hero.HOERNCHEN -> Treetops(s); Hero.SEUCHE -> Slime(s); Hero.LAMA -> HatStack(s); Hero.RATTE -> Sewer(s)
            Hero.VIRUS -> Swarm(s); Hero.PILLE -> Conga(s); Hero.REICHER -> Golf(s); Hero.REITER -> Gallop(s); Hero.WERWOLF -> Moon(s); Hero.VAMPIR -> Night(s); Hero.MENSCH -> Rescue(s)
        }
    }
}

/** General Haselnuss: von Baum zu Baum. Wo ein Haus war, waechst der naechste. */
class Treetops(s: Sim) : Craft(s, "Baumsprung", "Lauf an Bäume: Du springst von Krone zu Krone. Jeder Baum gibt Nüsse.", 3.2f) {
    var nuts = 0; private set
    private val seen = HashSet<Thing>(); private var planted = 0
    override val note get() = "$nuts Nüsse"
    override fun spares(t: Thing) = t.kind == Kind.TREE
    override fun bite(t: Thing) = 1f + .025f * nuts
    override fun setup() { for (b in s.blocks) if (!b.park) for ((u, v) in SPOTS) plant(b.x + Sim.BLOCK * u, b.y + Sim.BLOCK * v) }
    private fun plant(x: Float, y: Float): Thing? { if (x < 10f || y < 10f || x > s.size - 10f || y > s.size - 10f || s.things.any { it.alive && it.dist(x, y) < 9f }) return null; return s.add(Kind.TREE, x, y, 16f, 10f, 34f) }
    private fun next(from: Float, to: Float, tight: Float): Thing? {
        val (fx, fy) = face(); var b: Thing? = null; var bs = -1e9f
        for (t in s.things) if (t.kind == Kind.TREE && t.alive) { val dx = t.x - s.x; val dy = t.y - s.y; val d = hypot(dx, dy); if (d < from || d > to) continue; val c = (dx * fx + dy * fy) / d; if (c < tight) continue; val k = c * 200f + d * .35f - if (t in seen) 40f else 0f; if (k > bs) { bs = k; b = t } }
        return b
    }
    private fun hop(t: Thing) { s.fx.sound(Sfx.SMALL, .35f, 1.7f); leap(t.x, t.y, s.speed() * 2.3f, 74f) {
        t.hurt = .15f; repeat(5) { s.bit(Bit.CHUNK, t.x, t.y, 34f, 0xFF6FA544.toInt(), 5f) }
        if (seen.add(t)) { nuts = min(24, nuts + 2); s.count[Kind.TREE.ordinal]++; s.breathe(1.6f); s.say("+2 NÜSSE", t.x, t.y - 60f, 0xFFE0A060.toInt(), false) }
        boom(74f, 9f)
    } }
    override fun steer(dt: Float) {
        if (fly(dt)) return
        glide(dt, .95f)
        if (!pushed || home(s.r + 8f) != null) return
        if (s.things.any { it.kind == Kind.TREE && it.alive && it.dist(s.x, s.y) < s.r * .7f }) next(70f, 270f, .72f)?.let { hop(it) }
    }
    override fun act(): Boolean {
        if (aloft) return false
        next(60f, 380f, .3f)?.let { hop(it); shoutOut("HOPP!"); return true }
        val (fx, fy) = face(); val t = plant(s.x + fx * 90f, s.y + fy * 90f) ?: return false
        shoutOut("GEPFLANZT!"); hop(t); return true
    }
    override fun wrecked(t: Thing) { if (t.kind >= Kind.HOUSE) { if (planted < 40 && plant(t.x + t.w * .3f, t.y + t.d / 2 + 16f) != null) { planted++; s.say("KEIMT!", t.x, t.y - 20f, 0xFF8FD060.toInt(), false) }; val k = min(4 , nuts / 5); if (k > 0) { nuts -= k; ahead(260f, s.r)?.let { s.volley(it, 12f * k) } } } }
    private companion object { val SPOTS = listOf(.34f to .06f, .66f to .94f, .035f to .5f, .965f to .5f) }
}

/** Oberzombie Horst: allein eine Schnecke, mit Horde eine Lawine. Graeber liefern Nachschub. */
class Horde(s: Sim) : Craft(s, "Horde los!", "Langsam, aber nie allein. Gräber abklappern, dann die Horde loslassen.", 7f) {
    private var rally = 0f; private var goal: Thing? = null; private var tick = 0f
    var pals = 0; private set
    override val note get() = "Horde: $pals"
    override fun setup() { for (b in s.blocks) { val x = b.x + Sim.BLOCK * .5f; val y = b.y + Sim.BLOCK * .5f; if (s.things.none { it.dist(x, y) < 12f }) props += Prop(Stuff.GRAB, x, y, 20f) } }
    override fun steer(dt: Float) { glide(dt, .8f + .012f * min(16, pals), 3.5f); if (hypot(s.vx, s.vy) > 20f) { val q = sin(s.time * 3.4f) * 26f * dt; s.vx += -s.vy * q * .06f; s.vy += s.vx * q * .06f } }
    override fun bite(t: Thing) = 1f + .055f * min(18, pals)
    override fun step(dt: Float) {
        rally = max(0f, rally - dt); tick -= dt
        if (tick <= 0f) { tick = .4f; pals = s.actors.count { it.who == Who.ZOMBIE && !it.gone && hypot(it.x - s.x, it.y - s.y) < 260f } }
        for (p in props) if (p.spent <= 0f && hypot(p.x - s.x, p.y - s.y) < s.r + 12f) { p.spent = 28f; s.out.rise(p.x, p.y + 10f, 3); s.say("AUFSTEHEN!", p.x, p.y - 40f, Side.ZOMBIES.color, false); s.fx.sound(Sfx.ZOMBIE, .7f, .8f) }
        if (rally > 0f && goal?.alive != true) goal = ahead(420f)
    }
    override fun late(dt: Float) {
        val g = goal?.takeIf { it.alive && rally > 0f }; var k = 0
        for (n in s.actors.indices) { val a = s.actors[n]; if (a.who != Who.ZOMBIE || a.gone || a.frozen > 0f) continue
            val d = hypot(a.x - s.x, a.y - s.y); if (d > 520f) continue
            if (g != null) { val q = max(1f, hypot(g.x - a.x, g.y - a.y)); if (g.dist(a.x, a.y) < 14f) { a.vx = 0f; a.vy = 0f; s.damage(g, 9f * s.hpMul * dt) } else { a.vx = (g.x - a.x) / q * 190f; a.vy = (g.y - a.y) / q * 190f } }
            else if (d > s.r + 80f && pushed) { val e = k++ * 2.4f; val tx = s.x + cos(e) * (s.r + 40f) - a.x; val ty = s.y + sin(e) * (s.r + 40f) - a.y; val q = max(1f, hypot(tx, ty)); a.vx = tx / q * 125f; a.vy = ty / q * 125f } }
    }
    override fun act(): Boolean { goal = ahead(420f) ?: return false; if (pals < 4) s.out.rise(s.x, s.y + 20f, 4); rally = 5.5f; shoutOut("HIRNE! DA LANG!"); s.fx.sound(Sfx.ZOMBIE); return true }
}

/** Maeh-Phisto: Anlauf, Einschlag, Rueckstoss. Die Hufe brennen. */
class Ram(s: Sim) : Craft(s, "Rammbock", "Geradeaus laufen gibt Anlauf. Mit vollem Tempo ins Haus!", 5f) {
    var run = 0f; private set
    private var dazed = 0f; private var burst = 0f; private var drop = 0f
    override val note get() = "Anlauf ${(run * 100).toInt()} %"
    override val over get() = run > .55f
    override fun steer(dt: Float) {
        dazed -= dt; burst = max(0f, burst - dt)
        if (dazed > 0f) { s.vx *= 1f - min(1f, dt * 5f); s.vy *= 1f - min(1f, dt * 5f); return }
        val v = hypot(s.vx, s.vy); val (fx, fy) = face(); val straight = pushed && (v < 30f || (s.vx * fx + s.vy * fy) / v > .93f)
        run = if (burst > 0f) 1f else (run + if (straight) dt / 1.5f else -dt * 1.8f).coerceIn(0f, 1f)
        val b = s.speed() * (.85f + 1.05f * run + if (burst > 0f) .6f else 0f)
        if (burst > 0f && !pushed) { s.vx = fx * b; s.vy = fy * b } else { val q = min(1f, dt * (6f - 2.5f * run)); s.vx += (s.jx * b - s.vx) * q; s.vy += (s.jy * b - s.vy) * q }
    }
    override fun step(dt: Float) {
        drop -= dt
        if (run > .45f && drop <= 0f) { drop = .13f; props += Prop(Stuff.GLUT, s.x, s.y, 20f, 3.4f) }
        if (run > .5f) s.things.firstOrNull { it.alive && (it.kind >= Kind.HOUSE || it.kind == Kind.WALL) && it.dist(s.x, s.y) < s.r * .6f }?.let { t ->
            val (fx, fy) = face(); val p = run; s.damage(t, 46f * p * s.hpMul * if (burst > 0f) 1.7f else 1f); if (t.alive && t.kind >= Kind.HOUSE) s.ignite(t, Side.STURM)
            boom(80f, 10f * p); s.say("KAWUMM!", t.x, t.y - 50f, Side.ZIEGE.color, false); s.fx.sound(Sfx.BOOM, .5f, 1.3f); s.fx.buzz(30)
            run = 0f; burst = 0f; dazed = .22f; s.vx = -fx * 150f; s.vy = -fy * 150f
        }
        for (p in props) if (p.kind == Stuff.GLUT && p.spent <= 0f) { p.spent = 9f; if (s.luck() < .3f) s.things.firstOrNull { it.alive && it.kind >= Kind.HOUSE && it.fire <= 0f && it.dist(p.x, p.y) < 30f }?.let { s.ignite(it, Side.STURM) } }
    }
    override fun act(): Boolean { if (dazed > 0f) return false; burst = .9f; run = 1f; shoutOut("HÖRNER VORAN!"); s.fx.sound(Sfx.GOAT_SHORT); return true }
}

/** Rotzilla: rutscht statt zu laufen, wird mit jedem Bissen dicker und kriecht durch die Wasserleitung. */
class Slime(s: Sim) : Craft(s, "Flutsch!", "Du rutschst! Auf eigenem Schleim schneller. Hydranten verschleimen die Leitung.", 4f) {
    private var drop = 0f; private var fed = 0; private var tick = 0f; private var slick = false
    override val bulk get() = 1f + .5f * min(1f, fed / 160f)
    override val note get() = "${(18 * bulk * bulk).toInt()} Tonnen Schleim"
    override fun ate(n: Int) { fed += n }
    override fun steer(dt: Float) = glide(dt, if (slick) 1.45f else 1.02f, 2.3f)
    override fun step(dt: Float) {
        drop -= dt; tick -= dt
        if (drop <= 0f && hypot(s.vx, s.vy) > 40f) { drop = .2f; props += Prop(Stuff.SCHLEIM, s.x, s.y, s.r * .75f, 13f) }
        if (tick > 0f) return
        tick = .25f
        slick = props.any { it.age > 1.6f && hypot(it.x - s.x, it.y - s.y) < it.r }
        for (n in s.actors.indices) { val a = s.actors[n]; if (a.gone || a.who.side == Side.SEUCHE) continue; if (props.any { abs(it.x - a.x) < it.r && hypot(it.x - a.x, it.y - a.y) < it.r }) { a.wet = max(a.wet, .6f); if (a.who == Who.PERSON && a.sick <= 0f) a.sick = 5f } }
    }
    override fun wrecked(t: Thing) {
        if (t.kind != Kind.HYDRANT && t.kind != Kind.WASSERTURM) return
        val c = s.grid.cellAt(t.x, t.y); var n = 0
        for (h in s.things) if (h.alive && h.people > 0 && !h.sick && (t.kind == Kind.WASSERTURM || s.grid.cellAt(h.x, h.y) == c)) { s.out.infect(h); n++ }
        if (n > 0) { s.say("SCHLEIM AUS DEM HAHN!", t.x, t.y - 50f, Side.SEUCHE.color, true); s.fx.sound(Sfx.BLUBB, .9f, .6f) }
    }
    override fun act(): Boolean {
        val (fx, fy) = face(); s.vx = fx * s.speed() * 3f; s.vy = fy * s.speed() * 3f
        for (k in 0..7) props += Prop(Stuff.SCHLEIM, (s.x + fx * k * 34f).coerceIn(0f, s.size), (s.y + fy * k * 34f).coerceIn(0f, s.size), s.r, 13f).also { it.age = 1f }
        boom(s.r + 60f, 26f); shoutOut("FLUTSCH!"); s.fx.sound(Sfx.SPLASH, .9f, .6f); return true
    }
}

/** Guenther: Huete stapeln, nicht wackeln, und stillstehen, wenn Detlef guckt. */
class HatStack(s: Sim) : Craft(s, "Hut werfen", "Detlef guckt? Stehen bleiben! Zu viele Hüte? Sanft lenken!", 3f) {
    var wobble = 0f; private set
    private var dir = 0f
    override val note get() = if (wobble > .6f) "DER STAPEL WACKELT!" else ""
    override fun bite(t: Thing) = 1f + .02f * s.hero!!.hats
    override fun steer(dt: Float) = glide(dt, 1.12f - .007f * s.hero!!.hats)
    override fun step(dt: Float) {
        val h = s.hero!!; val v = hypot(s.vx, s.vy); wobble = max(0f, wobble - dt * .55f)
        if (v < 60f) return
        val a = atan2(s.vy, s.vx); var d = abs(a - dir); if (d > PI) d = 2 * PI.toFloat() - d; dir = a
        wobble += d * h.hats * .016f
        if (wobble > 1f) { wobble = 0f; val n = min(4, h.hats); if (n > 0) { h.drop(n); shoutOut("UPS! -$n HÜTE"); s.fx.sound(Sfx.LAMA, .7f, 1.5f); home(200f)?.let { s.volley(it, 8f * n) } } }
    }
    override fun act(): Boolean {
        val h = s.hero!!; if (h.hats < 1) { shoutOut("KEIN HUT DA!"); return false }
        h.drop(1); h.distract(6f); ahead(380f)?.let { s.volley(it, 62f) }; shoutOut("GUCK MAL, DETLEF!"); s.fx.sound(Sfx.LAMA); return true
    }
}

/** Nadel-Norbert: in den Gassen flink, im Kanal unsichtbar, im Dunkeln gefaehrlich. */
class Sewer(s: Sim) : Craft(s, "Abtauchen", "Auf Straßen flitzt du. Tauch in den Kanal ab und platz unterm Haus wieder raus!", 5f) {
    var under = 0f; private set
    override val aloft get() = under > 0f
    override val note get() = if (under > 0f) "Im Kanal" else if (!s.grid.on(Line.STROM, s.x, s.y)) "Dunkel! Beißt fester" else ""
    override fun setup() { for (i in 0..s.cells) for (k in 0..s.cells) if ((i + k) % 2 == 0) props += Prop(Stuff.GULLY, i * Sim.CELL + Sim.STREET / 2, k * Sim.CELL + Sim.STREET / 2, 15f) }
    override fun steer(dt: Float) { glide(dt, if (under > 0f) 2.1f else if (onStreet) 1.35f else 1f, 9f) }
    override fun step(dt: Float) {
        if (under > 0f) {
            under -= dt; z = -60f * min(1f, min(under, 1.6f - under) * 6f).coerceAtLeast(0f)
            for (t in s.things) if (t.alive && (t.kind == Kind.MAST || t.kind == Kind.GASKASTEN) && t.dist(s.x, s.y) < 40f) { s.damage(t, 60f * dt * s.hpMul); break }
            if (under <= 0f) { z = 0f; boom(120f, 40f); people(110f) { it.frozen = 1.6f }; shoutOut("PIKS VON UNTEN!"); s.fx.sound(Sfx.NEEDLE) }
        }
    }
    override fun act(): Boolean { if (under > 0f) return false; under = if (props.any { hypot(it.x - s.x, it.y - s.y) < 70f }) 2.2f else 1.5f; shoutOut("PLATSCH!"); s.fx.sound(Sfx.SPLASH, .6f, 1.4f); return true }
}

/** Virus Nr. 1: kein Einzelgaenger. Daumen druecken buendelt den Schwarm, loslassen breitet ihn aus. */
class Swarm(s: Sim) : Craft(s, "Ausschwärmen", "Futter teilt dich. Lenken bündelt den Schwarm, Loslassen breitet ihn aus.", 5f) {
    class Pod(var x: Float, var y: Float, val seed: Float) { var aim: Thing? = null }
    val pods = ArrayList<Pod>()
    private var food = 0; private var hunger = 0f; private var out = 0f; private var wide = 0f
    override val note get() = "${pods.size + 1} von dir"
    override fun setup() { repeat(2) { pod() } }
    /** Kommt erst im naechsten Schritt dazu, weil auch die Ableger selbst fressen. */
    private var born = 0
    private fun pod() { born++ }
    override fun ate(n: Int) { food += n; hunger = 0f; while (food >= 9 + pods.size * 2) { food -= 9 + pods.size * 2; pod(); s.say("TEILUNG!", s.x, s.y - 80f, Side.VIREN.color, false) } }
    override fun steer(dt: Float) = glide(dt, 1.12f - .02f * pods.size, 7f)
    override fun step(dt: Float) {
        while (born > 0) { born--; if (pods.size < 9) pods += Pod(s.x, s.y, s.luck() * 6f) }
        out = max(0f, out - dt); hunger += dt; wide += ((if (pushed) 0f else 1f) - wide) * min(1f, dt * 4f)
        if (hunger > 7f && pods.size > 1) { hunger = 3f; val p = pods.removeAt(pods.size - 1); s.say("VERHUNGERT", p.x, p.y - 30f, WHITEISH, false) }
        val dps = s.force * dt * .3f * s.hero!!.might
        for ((n, p) in pods.withIndex()) {
            val g = p.aim?.takeIf { out > 0f && it.alive }; val a = s.time * 1.5f + n * 6.283f / pods.size; val rad = s.r + 14f + 66f * wide
            val tx = g?.x ?: (s.x + cos(a) * rad); val ty = g?.y ?: (s.y + sin(a) * rad); val q = min(1f, dt * if (g != null) 5f else 7f)
            p.x += (tx - p.x) * q; p.y += (ty - p.y) * q
            for (k in s.things.indices) { val t = s.things[k]; if (t.alive && abs(t.x - p.x) < 90f && abs(t.y - p.y) < 80f && t.dist(p.x, p.y) < 14f) s.damage(t, if (g != null) dps * 2.4f else dps) }
            for (k in s.actors.indices) { val b = s.actors[k]; if (!b.gone && b.who == Who.PERSON && hypot(b.x - p.x, b.y - p.y) < 20f) s.grab(b) }
        }
    }
    override fun act(): Boolean {
        val l = s.things.filter { it.alive && it.kind >= Kind.HOUSE && it.dist(s.x, s.y) < 380f }.sortedBy { it.dist(s.x, s.y) }; if (l.isEmpty()) return false
        for ((n, p) in pods.withIndex()) p.aim = l[n % l.size]; out = 3f; shoutOut("AUSSCHWÄRMEN!"); s.fx.sound(Sfx.BLUBB, .9f, 1.4f); return true
    }
    private companion object { const val WHITEISH = 0xFFE8F4EE.toInt() }
}

/** DJ Drops: huepft im Takt, zieht eine Polonaise hinter sich her und laesst sie beim Drop umfallen. */
class Conga(s: Sim) : Craft(s, "DROP!", "Sammel eine Polonaise ein. Dann den DROP genau im Takt drücken!", 3f) {
    val line = ArrayList<Actor>()
    private val trail = ArrayDeque<FloatArray>(); private var mark = 0f
    /** 0 auf dem Schlag, dann bis 1. */
    val beat get() = s.time / BEAT % 1f
    val hit get() = beat < .22f || beat > .86f
    override val note get() = if (line.isEmpty()) "Keine Polonaise" else "Polonaise: ${line.size}"
    override fun steer(dt: Float) = glide(dt, .72f + .95f * max(0f, 1f - beat * 1.7f), 12f)
    override fun bite(t: Thing) = (if (hit) 1.7f else 1f) * (1f + .03f * line.size)
    override fun step(dt: Float) {
        mark -= dt; if (mark <= 0f) { mark = .05f; trail.addFirst(floatArrayOf(s.x, s.y)); while (trail.size > 130) trail.removeLast() }
        line.removeAll { it.gone }
        if (line.size < 16) people(s.r + 95f) { if (it.high > .5f && it !in line && line.size < 16) { line += it; if (line.size % 5 == 0) { shoutOut("POLONAISE! ${line.size}"); s.fx.sound(Sfx.DISCO, .6f) } } }
        for ((n, a) in line.withIndex()) { a.high = max(a.high, 1f); a.frozen = 0f; val p = trail.getOrNull(8 + n * 6) ?: trail.lastOrNull() ?: continue; val q = min(1f, dt * 9f); val ox = a.x; val oy = a.y; a.x += (p[0] - a.x) * q; a.y += (p[1] - a.y) * q; a.yaw = atan2(a.x - ox, a.y - oy) }
    }
    override fun act(): Boolean {
        val good = hit; val n = line.size; for (a in line) if (!a.gone) { a.gone = true; s.kill(Side.STURM, 1); s.hero?.ate(1); s.say("UMGEKIPPT", a.x, a.y - 26f, Side.DROGEN.color, false) }; line.clear()
        boom(150f + 7f * n, (20f + 5f * n) * if (good) 1.8f else 1f); shoutOut(if (good) "IM TAKT! DROP!" else "DANEBEN… DROP."); s.fx.sound(Sfx.DISCO, .9f, if (good) 1.2f else .7f); return true
    }
    private companion object { const val BEAT = .5f }
}

/** Thorben-Chad: im Golfwagen ueber die Strassen. Ganze Bloecke werden Golfplatz. */
class Golf(s: Sim) : Craft(s, "Block kaufen", "Fahr an Häuser ran, dann gehören sie dir. Hast du den ganzen Block, wird er Golfplatz.", 5f) {
    var cash = 14f; private set
    private var tick = 0f; private val greens = HashSet<Block>()
    val cart get() = onStreet && hypot(s.vx, s.vy) > 60f
    override val note get() = "${cash.toInt()} Mio. in der Kasse"
    override fun ate(n: Int) { cash += n * .7f }
    override fun steer(dt: Float) = glide(dt, if (onStreet) 1.5f else .88f, if (onStreet) 4f else 7f)
    override fun bite(t: Thing) = if (t.owned) 1.55f else .85f
    private fun price(t: Thing) = when (t.kind) { Kind.LANDMARK -> 14f; Kind.TOWER -> 8f; Kind.BLOCK -> 5f; else -> 2f }
    private fun lots(b: Block) = s.things.filter { it.alive && it.kind >= Kind.HOUSE && it.x in b.x..b.x + Sim.BLOCK && it.y in b.y..b.y + Sim.BLOCK }
    private fun near() = s.blocks.filter { it !in greens && lots(it).isNotEmpty() }.minByOrNull { hypot(it.x + Sim.BLOCK / 2 - s.x, it.y + Sim.BLOCK / 2 - s.y) }
    private fun buy(t: Thing) { t.owned = true; s.say("MEINS!", t.x, t.y - t.h, Side.REICHE.color, false) }
    override fun step(dt: Float) {
        tick -= dt; if (tick > 0f) return
        tick = .3f; cash = min(99f, cash + .3f * min(2.5f, .1f * s.things.count { it.owned && it.alive } + .4f * greens.size))
        for (t in s.things) if (t.alive && !t.owned && t.kind >= Kind.HOUSE && t.dist(s.x, s.y) < s.r + 10f && cash >= price(t)) { cash -= price(t); buy(t); s.fx.sound(Sfx.KACHING, .4f, 1.2f); break }
        near()?.let { b -> val l = lots(b); if (l.size > 1 && l.all { it.owned }) green(b, l) }
    }
    private fun green(b: Block, l: List<Thing>) {
        greens += b; props += Prop(Stuff.FAHNE, b.x + Sim.BLOCK / 2, b.y + Sim.BLOCK / 2, 60f); shoutOut("GOLFPLATZ!"); s.fx.sound(Sfx.CROWD, .8f); s.shake = max(s.shake, 6f)
        for (t in l) s.damage(t, 48f * s.hpMul)
    }
    override fun act(): Boolean {
        val b = near() ?: return false; val l = lots(b); val c = l.filter { !it.owned }.sumOf { price(it).toDouble() }.toFloat() * .6f
        if (hypot(b.x + Sim.BLOCK / 2 - s.x, b.y + Sim.BLOCK / 2 - s.y) > 330f) return false
        if (c > cash) { shoutOut("NOCH ${(c - cash).toInt() + 1} MIO. SPAREN!"); return false }
        cash -= c; l.forEach { if (!it.owned) buy(it) }; s.fx.sound(Sfx.KACHING); green(b, l); return true
    }
}

/** Krieg, der zweite Reiter: Das Pferd kennt nur Galopp und weite Boegen. */
class Gallop(s: Sim) : Craft(s, "Anstacheln", "Du haust nicht, du hetzt! Reite an Häusern vorbei: Nachbarn geraten aneinander und ziehen beleidigt weg.", 5f) {
    private var head = -PI.toFloat() / 2; private var pace = 0f; private var charge = 0f; private var trot = 0f; private var gossip = 0f; private val told = HashSet<Thing>()
    override val over get() = true
    override val note get() = if (charge > 0f) "DER WAR'S!" else if (s.actors.any { it.who == Who.SOLDAT }) "Zank: " + s.actors.count { it.who == Who.SOLDAT } else ""
    override fun bite(t: Thing) = .5f + .5f * pace + if (charge > 0f) .8f else 0f
    override fun steer(dt: Float) {
        charge = max(0f, charge - dt)
        if (pushed) {
            val want = atan2(s.jy, s.jx); var d = (want - head) % 6.2832f; if (d > PI) d -= 6.2832f; if (d < -PI) d += 6.2832f
            val turn = (6.2f - 2.9f * pace) * dt; head += d.coerceIn(-turn, turn)
            pace = (pace + if (abs(d) < .7f) dt * .8f else -dt * 1.5f).coerceIn(.15f, 1f)
        } else pace = max(0f, pace - dt * .8f)
        if (charge > 0f) pace = 1f
        val v = s.speed() * (1.3f * pace + if (charge > 0f) .9f else 0f); s.vx = cos(head) * v; s.vy = sin(head) * v
        z = if (charge > 0f) abs(sin(charge * 7f)) * 16f else 0f
    }
    override fun step(dt: Float) {
        gossip -= dt; if (pace > .35f && gossip <= 0f) home(s.r + 95f) { it.people > 1 && told.add(it) }?.let { gossip = .5f; s.out.incite(it, 1 + (s.hero!!.knack(Knack.WUCHT) + 1) / 2); if (told.size > 14) told.clear() }
        trot -= dt; if (pace > .75f && trot <= 0f) { trot = if (charge > 0f) .14f else .34f; for (k in 0..1) s.bit(Bit.DUST, s.x, s.y, 6f, 0xFFD8C8A0.toInt(), 12f); if (charge > 0f) s.blast(s.x, s.y, s.r + 34f, 11f * s.hpMul) }
    }
    override fun act(): Boolean {
        charge = 1.1f; if (pushed) head = atan2(s.jy, s.jx); shoutOut("DER WAR'S!"); s.fx.sound(Sfx.HORN); s.rings += Ring(s.x, s.y, 260f)
        for (t in s.things.filter { it.alive && it.people > 1 && it.kind >= Kind.HOUSE && it.dist(s.x, s.y) < 280f }.take(4)) s.out.incite(t, 1)
        people(260f) { if (s.luck() < .5f) { it.gone = true; s.spawn(Who.SOLDAT, it.x, it.y).also { q -> q.loot = it.variant % 2; q.timer = 0f } } }; return true
    }
}

/** Wolfgang: mal Sachbearbeiter, mal Bestie. Der Mond entscheidet, der Knopf hilft nach. */
class Moon(s: Sim) : Craft(s, "Sprung", "Als Mensch schleichst du dich an. Bei Vollmond: springen und reißen!", 3.4f) {
    var wolf = true; private set
    var phase = 9f; private set
    override val meek get() = !wolf
    override val note get() = if (wolf) "Vollmond: ${phase.toInt() + 1}" else "Sachbearbeiter: ${phase.toInt() + 1}"
    override fun bite(t: Thing) = if (wolf) 1.3f else .75f
    override fun ate(n: Int) { if (wolf) phase = min(11f, phase + .07f * n) }
    override fun steer(dt: Float) { if (!fly(dt)) glide(dt, if (wolf) 1.22f else .85f, if (wolf) 7f else 5f) }
    override fun step(dt: Float) { phase -= dt; if (phase <= 0f && !aloft) turn() }
    private fun turn() {
        wolf = !wolf; phase = if (wolf) 9f else 5f; s.rings += Ring(s.x, s.y, 110f); repeat(10) { s.bit(Bit.DUST, s.x, s.y, 30f, if (wolf) 0xFF6E5A4A.toInt() else 0xFFE8E0D0.toInt(), 14f) }
        if (wolf) { shoutOut("AUUUUU!"); s.fx.sound(Sfx.HOWL); boom(130f, 26f); people(200f) { it.frozen = 1.3f } } else { shoutOut("Oh. Guten Tag."); s.fx.sound(Sfx.CLICK) }
    }
    override fun act(): Boolean {
        if (aloft) return false
        if (!wolf) { turn(); return true }
        val prey = s.actors.filter { it.who == Who.PERSON && !it.gone && hypot(it.x - s.x, it.y - s.y) in 60f..260f }.minByOrNull { val (fx, fy) = face(); hypot(it.x - s.x, it.y - s.y) - .8f * ((it.x - s.x) * fx + (it.y - s.y) * fy) }
        val t = ahead(300f, 20f); val x = t?.x ?: prey?.x ?: return false; val y = t?.y ?: prey?.y ?: return false
        s.fx.sound(Sfx.HOWL, .5f, 1.5f); leap(x, y, s.speed() * 2.6f, 66f) { boom(105f, 34f); people(105f) { s.grab(it) }; shoutOut("SCHNAPP!") }; return true
    }
}

/** Vlad: weite Wege fliegt er. Hinein darf er nur, wenn man ihn bittet. */
class Night(s: Sim) : Craft(s, "Fledermaus", "Freie Bahn? Du fliegst. Am Haus wird geklingelt, dann leergetrunken.", 4.5f) {
    private val invited = HashSet<Thing>(); private var bell = 0f; private var host: Thing? = null; private var forced = 0f; private var sip = 0f
    var bat = false; private set
    override val aloft get() = bat
    override val note get() = if (bat) "Im Flug" else if (host != null) "Klingeling…" else if (!s.grid.on(Line.STROM, s.x, s.y)) "Dunkel! Trinkt schneller" else ""
    override fun bite(t: Thing) = if (t in invited) (if (s.grid.on(Line.STROM, t.x, t.y)) 1.3f else 1.7f) else .1f
    override fun steer(dt: Float) {
        forced = max(0f, forced - dt)
        val was = bat; bat = forced > 0f || pushed && home(s.r + 34f) == null && s.boss == null && s.apocalypse?.lead == null
        if (bat != was) { repeat(6) { s.bit(Bit.DUST, s.x, s.y, 24f, 0xFF3A3040.toInt(), 13f) }; if (bat) s.fx.sound(Sfx.SQUIRREL, .3f, 1.8f) }
        z += ((if (bat) 58f else 0f) - z) * min(1f, dt * 8f)
        glide(dt, if (forced > 0f) 2.1f else if (bat) 1.6f else .95f, if (bat) 4f else 8f)
    }
    override fun step(dt: Float) {
        if (bat) { host = null; sip -= dt; if (forced > 0f && sip <= 0f) { sip = .16f; home(120f)?.let { s.bat(it) }; people(s.r + 40f) { s.grab(it) } }; return }
        val h = host
        if (h != null) { bell -= dt; if (!h.alive || h.dist(s.x, s.y) > s.r + 30f) host = null else if (bell <= 0f) { invited += h; host = null; s.say(YES[h.variant % YES.size], h.x, h.y - h.h, 0xFFFFFFFF.toInt(), false) } }
        else home(s.r + 6f) { it !in invited }?.let { host = it; bell = .3f; s.say("KLINGELING!", it.x, it.y - it.h - 20f, Side.VAMPIR.color, false); s.fx.sound(Sfx.BELL, .5f, 1.4f) }
    }
    override fun act(): Boolean { forced = 1.5f; shoutOut("FLATTERFLATTER!"); s.fx.sound(Sfx.SQUIRREL, .7f, 1.6f); return true }
    private companion object { val YES = listOf("KOMMEN SIE REIN!", "SCHUHE AUS!", "SIND SIE VOM GAS?", "WIR KAUFEN NICHTS. NA GUT.") }
}

/** Helga rettet statt zu fressen. Der Ventilator scheucht den Maehstrom weg, und er spuckt Leute wieder aus. */
class Rescue(s: Sim) : Craft(s, "Ventilator", "Lauf an Häuser, alle gehen in den Keller. Knopf: Mähstrom wegpusten, er spuckt Leute aus.", 6f) {
    var blow = 0f; private set
    private var safe = 0
    override val meek get() = true
    override val note get() = "$safe gerettet"
    override fun spares(t: Thing) = t.kind < Kind.HOUSE
    override fun ate(n: Int) { safe += n }
    override fun bite(t: Thing) = 1.35f
    override fun step(dt: Float) { blow = max(0f, blow - dt) }
    override fun wrecked(t: Thing) { if (t.kind >= Kind.HOUSE) s.say(CALLS[(s.luck() * CALLS.size).toInt().coerceAtMost(CALLS.size - 1)], t.x, t.y - 26f, Sim.WHITE, false) }
    override fun act(): Boolean {
        blow = 1.2f; shoutOut("PUUUUST!"); s.fx.sound(Sfx.GUST, 1f, 1.3f); s.rings += Ring(s.x, s.y, REACH)
        for (n in s.actors.indices) { val a = s.actors[n]; val d = hypot(a.x - s.x, a.y - s.y); if (a.gone || d > REACH || a.who.side == null || a.who.side == Side.MENSCHEN) continue
            val u = max(1f, d); a.frozen = max(a.frozen, 1.6f); a.x = (a.x + (a.x - s.x) / u * 150f).coerceIn(20f, s.size - 20f); a.y = (a.y + (a.y - s.y) / u * 150f).coerceIn(20f, s.size - 20f)
            if (a.who == Who.TORNADO) { a.frozen = 3f; val k = s.reclaim(Side.TORNADO, 6 + 2 * s.hero!!.special); safe += k; if (k > 0) s.say("$k ZURÜCKGEHOLT!", a.x, a.y - 120f, Sim.YELLOW, true) } }
        return true
    }
    private companion object { const val REACH = 300f; val CALLS = listOf("ALLE UNTEN!", "TÜR ZU, ES ZIEHT!", "HAT WER KEKSE?", "LICHT AUS!", "WER SCHNARCHT DA?", "KATZE IST AUCH DA!") }
}
