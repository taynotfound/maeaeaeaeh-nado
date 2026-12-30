package com.taynotfound.maehnado

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class Line(val node: Kind, val plant: Kind, val title: String) {
    STROM(Kind.MAST, Kind.KRAFTWERK, "Strom"), WASSER(Kind.HYDRANT, Kind.WASSERTURM, "Wasser"), GAS(Kind.GASKASTEN, Kind.GASTANK, "Gas")
}

/** Folge eines Schadens: Funken, Wasserlache oder Gaswolke. */
class Hazard(val line: Line, val x: Float, val y: Float, val by: Side, val life: Float, val reach: Float) {
    var age = 0f
    var gone = false
    /** Funken in einer Lache oder Lache mit Funken. */
    var live = false
    val r get() = if (line == Line.STROM) reach else reach * min(1f, .25f + age / 3.5f)
}

/**
 * Strom, Wasser und Gas. Jeder Block hat je einen Anschluss, jeder Anschluss haengt am Nachbarn
 * Richtung Werk. Faellt einer aus, ist alles dahinter tot. Folgen:
 *
 *  - Kabel gerissen: Funken, Licht aus. Kein Strom am Wasserturm heisst nach kurzer Zeit kein Druck.
 *  - Wasser weg: Braende loescht keiner mehr, die Seuche springt leichter ueber.
 *  - Gas weg: Kueche kalt, die Leute gehen vor die Tuer. Gasleck plus Funke oder Feuer: Bumm.
 */
class Grid(private val s: Sim) {
    private val n = s.cells
    class Node(val line: Line, val cell: Int, val thing: Thing, val parent: Int) { var on = true }
    val nodes = Array(3) { arrayOfNulls<Node>(n * n) }
    val plants = arrayOfNulls<Thing>(3)
    private val owner = HashMap<Thing, Node>()
    val hazards = ArrayList<Hazard>()
    private var pressure = 8f
    /** Wasserturm noch heil, aber die Pumpe steht. */
    val dry get() = pressure <= 0f
    var booms = 0; private set

    fun cellAt(x: Float, y: Float) = min(n - 1, max(0, ((x - Sim.STREET / 2) / Sim.CELL).toInt())) + n * min(n - 1, max(0, ((y - Sim.STREET / 2) / Sim.CELL).toInt()))
    fun on(l: Line, cell: Int) = nodes[l.ordinal][cell]?.on != false && !(l == Line.WASSER && dry)
    fun on(l: Line, x: Float, y: Float) = on(l, cellAt(x, y))
    fun share(l: Line) = if (l == Line.WASSER && dry) 0f else nodes[l.ordinal].count { it?.on == true } / (n * n).toFloat()

    fun build() {
        for (l in Line.entries) {
            // Werk an eine Strassenecke, die drei moeglichst weit auseinander
            val px = when (l) { Line.STROM -> 0; Line.WASSER -> n - 1; Line.GAS -> n / 2 }
            val py = when (l) { Line.STROM -> n / 2; Line.WASSER -> 0; Line.GAS -> n - 1 }
            for (c in 0 until n * n) {
                val cx = c % n; val cy = c / n
                // Strom laeuft erst quer, Wasser erst laengs: So reissen nie alle Netze gleich
                val p = when {
                    cx == px && cy == py -> -1
                    l == Line.WASSER && cy != py || cx == px -> c + if (cy > py) -n else n
                    else -> c + if (cx > px) -1 else 1
                }
                val bx = cx * Sim.CELL + Sim.STREET; val by = cy * Sim.CELL + Sim.STREET
                val t = when (l) {
                    Line.STROM -> s.add(Kind.MAST, bx - 11f, by - 11f, 12f, 12f, 74f)
                    Line.WASSER -> s.add(Kind.HYDRANT, bx + Sim.BLOCK * .34f, by - 10f, 10f, 10f, 16f)
                    Line.GAS -> s.add(Kind.GASKASTEN, bx + Sim.BLOCK * .7f, by - 10f, 16f, 10f, 18f)
                }
                val q = Node(l, c, t, p); nodes[l.ordinal][c] = q; owner[t] = q
                if (p == -1) plants[l.ordinal] = s.add(l.plant, bx + Sim.BLOCK * .5f, by - 30f, 54f, 34f, if (l == Line.GAS) 44f else 88f)
            }
        }
    }

    private fun flow() {
        for (l in Line.entries) {
            val list = nodes[l.ordinal]
            for (q in list) if (q != null) {
                var c: Node? = q; var ok = plants[l.ordinal]?.alive == true
                while (c != null && ok) { if (!c.thing.alive) ok = false; c = if (c.parent < 0) null else list[c.parent] }
                val was = q.on; q.on = ok
                if (was && !ok) lost(q)
            }
        }
    }

    private fun lost(q: Node) {
        if (q.line != Line.GAS || !s.started) return
        // Kalte Kueche: Pro Block gehen zwei Leute raus und suchen eine Pizzeria
        val h = s.things.filter { it.alive && it.people > 3 && cellAt(it.x, it.y) == q.cell }
        for (th in h.take(2)) if (s.persons < Sim.MAX_PEOPLE) { th.people--; s.spawn(Who.PERSON, th.x, th.y + th.d / 2 + 8f) }
    }

    /** Ein Anschluss, Werk oder Haus ist kaputt. */
    fun broke(th: Thing, by: Side) {
        val q = owner[th]
        val line = Line.entries.firstOrNull { it.node == th.kind || it.plant == th.kind }
        if (line == null) {
            if (th.kind < Kind.HOUSE || s.level.era?.wired == false) return
            val c = cellAt(th.x, th.y); val gas = if (s.has(Tech.LECK)) .4f else .2f
            if (on(Line.GAS, c) && s.luck() < gas) leak(Line.GAS, th.x, th.y, by, .7f)
            if (on(Line.STROM, c) && s.luck() < .12f) leak(Line.STROM, th.x + 12f, th.y + 6f, by, .6f)
            return
        }
        val fed = line.plant == th.kind || q?.on == true && !(line == Line.WASSER && dry)
        flow()
        val big = th.kind == line.plant
        if (fed) leak(line, th.x, th.y, by, if (big) 1.9f else 1f)
        s.news(when (line) { Line.STROM -> News.POWER; Line.WASSER -> News.WATER; Line.GAS -> News.GAS }, big)
        if (big) {
            s.say(when (line) { Line.STROM -> "KRAFTWERK AUS!"; Line.WASSER -> "WASSERTURM LEER!"; Line.GAS -> "GASTANK!" }, th.x, th.y - 40f, Sim.WHITE, true)
            s.shake = max(s.shake, 9f); s.flash = max(s.flash, .5f)
            if (line == Line.GAS) boom(th.x, th.y, by, 170f)
        } else if (fed) s.say(when (line) { Line.STROM -> "ZZZAPP!"; Line.WASSER -> "PSCHHH!"; Line.GAS -> "FFFFF…" }, th.x, th.y - 50f, Sim.WHITE, false)
    }

    fun leak(l: Line, x: Float, y: Float, by: Side, size: Float) {
        if (hazards.size > 26) return
        hazards += when (l) {
            Line.STROM -> Hazard(l, x, y, by, if (s.has(Tech.FUNKEN)) 15f else 9f, (if (s.has(Tech.FUNKEN)) 62f else 42f) * size)
            Line.WASSER -> Hazard(l, x, y, by, 15f, (if (s.has(Tech.BRUCH)) 118f else 80f) * min(1.6f, size))
            Line.GAS -> Hazard(l, x, y, by, 14f, 62f * min(1.4f, size))
        }
        s.fx.sound(when (l) { Line.STROM -> Sfx.ZAP; Line.WASSER -> Sfx.SPLASH; Line.GAS -> Sfx.HISS }, .5f, .9f + s.luck() * .3f)
    }

    fun boom(x: Float, y: Float, by: Side, rad: Float) {
        booms++
        s.rings += Ring(x, y, rad)
        s.blast(x, y, rad, 60f * s.hpMul, by)
        for (k in 0 until 14) s.bit(if (k % 2 == 0) Bit.DUST else Bit.CHUNK, x + (s.luck() - .5f) * rad, y + (s.luck() - .5f) * rad, 20f, if (k % 4 == 0) 0xFF4A4450.toInt() else 0xFFFF8A2E.toInt(), 8f + s.luck() * 16f)
        s.burnNear(x, y, rad * 1.1f, by)
        s.fx.sound(Sfx.BOOM, .9f, .85f + s.luck() * .3f); s.shake = max(s.shake, 8f); s.news(News.BOOM)
    }

    private var tick = 0f

    fun update(dt: Float) {
        // Ohne Strom keine Pumpe: Der Turm laeuft leer, auch wenn alle Rohre heil sind
        val tower = plants[1]
        if (tower != null) {
            val fed = on(Line.STROM, tower.x, tower.y)
            val was = dry
            pressure = if (fed) min(8f, pressure + dt * 2f) else pressure - dt
            if (!was && dry) { s.news(News.PUMP, true); s.fx.sound(Sfx.FLUSH, .5f, .6f) }
        }
        for (h in hazards) h.age += dt
        tick -= dt
        if (tick <= 0f) { tick = .25f; react(.25f) }
        hazards.removeAll { it.gone || it.age > it.life }
    }

    private fun react(dt: Float) {
        for (i in hazards.indices) {
            val h = hazards[i]; if (h.gone) continue
            h.live = false
            if (h.line == Line.GAS) {
                val spark = hazards.firstOrNull { it.line == Line.STROM && !it.gone && hypot(it.x - h.x, it.y - h.y) < h.r + it.r } != null
                val fire = s.things.any { it.alive && it.fire > 0f && it.dist(h.x, h.y) < h.r }
                if (h.age > .8f && (spark || fire)) { h.gone = true; boom(h.x, h.y, h.by, 78f + h.r * .4f); follow(h); return }
            } else {
                val wet = hazards.firstOrNull { it.line != h.line && it.line != Line.GAS && !it.gone && hypot(it.x - h.x, it.y - h.y) < it.r + h.r * .6f }
                h.live = wet != null
            }
        }
        for (a in s.actors) if (!a.gone && (a.who.human && a.who != Who.SITTER || a.who.prey)) for (h in hazards) {
            if (h.gone || abs(a.x - h.x) > h.r || abs(a.y - h.y) > h.r || hypot(a.x - h.x, a.y - h.y) > h.r) continue
            if (h.line == Line.STROM || h.live) { if (s.luck() < dt * 1.6f) { s.shocked(a, h.by); break } }
            else if (h.line == Line.WASSER) a.wet = .5f
        }
    }

    /** Die Explosion laeuft die Leitung entlang zum naechsten Kasten. */
    private fun follow(h: Hazard) {
        if (s.luck() > if (s.has(Tech.KETTE)) .9f else .4f) return
        val near = nodes[2].filterNotNull().filter { it.thing.alive && it.on }.minByOrNull { it.thing.dist(h.x, h.y) } ?: return
        if (near.thing.dist(h.x, h.y) < Sim.CELL * 1.3f) s.damage(near.thing, 999f * s.hpMul, h.by)
        burn(near, h.by)
    }
    private fun burn(q: Node, by: Side) = s.burnNear(q.thing.x, q.thing.y, 70f, by)

    /** Naechster heiler Anschluss oder Werk eines Netzes. */
    fun target(l: Line, x: Float, y: Float) = nodes[l.ordinal].filter { it != null && it.thing.alive }.minByOrNull { hypot(it!!.thing.x - x, it.thing.y - y) }?.thing

    /** Der Entstoerdienst flickt pro Netz einen Anschluss. */
    internal fun reflow() = flow()
    fun repair(): Int {
        var k = 0
        for (l in Line.entries) nodes[l.ordinal].firstOrNull { it != null && !it.thing.alive }?.let { it.thing.revive(); k++ }
        if (k > 0) flow()
        return k
    }
}
