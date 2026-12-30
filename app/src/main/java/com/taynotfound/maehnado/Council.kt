package com.taynotfound.maehnado

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Was ein Laufbursche der Stadt bringt. look: Gebaeude, aus dem er kommt. */
enum class Job(val look: Int, val title: String, val color: Int) {
    WASSER(5, "Brunnen", 0xFF4FB4E0.toInt()), ARZT(6, "Praxis", 0xFFE8455A.toInt()), FEUER(7, "Löschwache", 0xFFF08A24.toInt()), MARKT(8, "Markt", 0xFF7DB356.toInt())
}

/**
 * Der Stadtrat spielt im Hintergrund sein eigenes Aufbauspiel, waehrend alles untergeht:
 * Steuern eintreiben, Brunnen, Praxen, Loeschwachen und Maerkte bauen, Laufburschen durch die
 * Strassen schicken. Haeuser, an denen genug Dienste vorbeikommen, werden groesser und voller.
 * Truemmer werden abgeraeumt, dann zieht erst ein Zelt ein, spaeter eine Villa.
 */
class Council(private val s: Sim) {
    val mayor = MAYORS[s.level.index % MAYORS.size]
    var gold = 40f; private set
    var built = 0; private set
    var raised = 0; private set
    var doused = 0; private set
    private var tick = 3f
    private var roll = 1f
    private var mend = 18f
    private val since = HashMap<Thing, Float>()
    /** Mehr Zuzug vertraegt das Spiel nicht, sonst wird man nie fertig. */
    private var room = (s.population * .12f).toInt()

    fun update(dt: Float) {
        roll -= dt
        if (roll <= 0f) { roll = .5f; watch(.5f) }
        for (t in s.things) if (t.site < 1f && t.alive) { t.site = min(1f, t.site + dt / 4.5f); if (t.site >= 1f) finish(t) }
        for (n in s.actors.indices) { val a = s.actors[n]; if (a.who == Who.BUERGER && !a.gone) walk(a, dt) }
        tick -= dt
        if (tick > 0f) return
        tick = max(1.1f, 2.4f - s.level.index * .012f)
        gold += s.things.count { it.alive && it.people > 0 } * .16f
        when {
            fire() -> {}
            gold > 14f && service() -> gold -= 14f
            gold > 8f && rebuild() -> gold -= 8f
            gold > 10f && raise() -> gold -= 10f
        }
    }

    private fun watch(dt: Float) {
        mend -= dt
        for (t in s.things) { t.served = max(0f, t.served - dt); if (!t.alive && t.kind == Kind.HOUSE && !t.hollow) since[t] = (since[t] ?: 0f) + dt }
        if (mend <= 0f) { mend = 22f; if (gold > 12f) for (l in Line.entries) { val q = s.grid.nodes[l.ordinal].firstOrNull { it != null && !it.thing.alive && it.thing.dist(s.x, s.y) > 320f } ?: continue
            q.thing.revive(); s.grid.reflow(); gold -= 12f; s.say("GEFLICKT!", q.thing.x, q.thing.y - 40f, Sim.WHITE, false); break } }
        // Wer genug Dienste sieht, packt die Koffer nicht
        for (a in s.actors) if (a.who == Who.BUERGER && !a.gone) for (t in s.things) if (t.alive && t.kind == Kind.HOUSE && t.dist(a.x, a.y) < 46f) t.served = min(12f, t.served + 2.4f)
    }

    private fun walkers() = s.actors.count { it.who == Who.BUERGER && !it.gone }
    private fun posts(j: Job) = s.things.filter { it.alive && it.kind == Kind.BUDE && it.look == j.look && it.site >= 1f }

    /** Brandmeldung: Einer rennt mit dem Eimer. */
    private fun fire(): Boolean {
        val f = s.things.filter { it.alive && it.fire > .4f && it.dist(s.x, s.y) > s.r + 60f }.minByOrNull { it.fire } ?: return false
        if (s.actors.any { it.who == Who.BUERGER && !it.gone && it.aim === f }) return false
        val from = posts(Job.FEUER).minByOrNull { hypot(it.x - f.x, it.y - f.y) } ?: return false
        send(from, Job.FEUER)?.aim = f
        return true
    }

    private fun send(from: Thing, j: Job): Actor? {
        if (walkers() > 9) return null
        val home = s.things.filter { it.alive && it.people > 2 && it.kind >= Kind.HOUSE }.minByOrNull { hypot(it.x - from.x, it.y - from.y) } ?: return null
        home.people--
        return s.spawn(Who.BUERGER, from.x, from.y + from.d / 2 + 6f).also { it.loot = j.ordinal; it.timer = 0f; it.bite = 16f }
    }

    private fun plot() = s.things.withIndex().firstOrNull { (_, t) -> t.kind == Kind.HOUSE && !t.alive && !t.hollow && (since[t] ?: 0f) > 8f && far(t) }
    private fun far(t: Thing) = t.dist(s.x, s.y) > 300f && s.boss?.let { t.dist(it.x, it.y) < 120f } != true
    private fun put(n: Int, k: Kind, look: Int, tier: Int): Thing {
        val o = s.things[n]; since.remove(o)
        val t = Thing(k, o.x, o.y, if (k == Kind.HOUSE) 60f else 44f, if (k == Kind.HOUSE) 48f else 34f, if (k == Kind.HOUSE) 34f else 36f, (s.luck() * 1000).toInt(), s.hpMul)
        t.look = look; t.tier = tier; t.site = .01f; t.people = 0
        s.things[n] = t; s.marks.removeAll { it.x == o.x && it.y == o.y }
        s.fx.sound(Sfx.HAMMER, .3f, .9f + s.luck() * .3f)
        return t
    }

    private fun service(): Boolean {
        val j = Job.entries.minBy { posts(it).size * 10 + it.ordinal }
        if (posts(j).size >= 1 + s.cells / 4 || s.things.any { it.kind == Kind.BUDE && it.site < 1f }) return patrol()
        // Freies Grundstueck: eine Ruine, sonst ein einzelner Baum im Wohnviertel
        val at = plot()?.index ?: s.things.withIndex().firstOrNull { (_, t) -> t.kind == Kind.TREE && t.alive && far(t) && s.things.none { o -> o !== t && o.alive && o.kind != Kind.TREE && o.dist(t.x, t.y) < 26f } }?.index ?: return patrol()
        put(at, Kind.BUDE, j.look, 1); built++
        s.news(News.COUNCIL); return true
    }
    private var turn = 0
    private fun patrol(): Boolean { val j = Job.entries[turn++ % 4]; val p = posts(j); if (p.isEmpty() || walkers() > 5) return false; send(p[turn / 4 % p.size], j); return false }

    private fun rebuild(): Boolean { if (room <= 0) return false; val (n, _) = plot() ?: return false; put(n, Kind.HOUSE, 0, 0); built++; if (built % 3 == 1) s.news(News.COUNCIL); return true }

    private fun finish(t: Thing) {
        if (t.kind != Kind.HOUSE) { Job.entries.firstOrNull { it.look == t.look }?.let { s.say(it.title.uppercase() + " FERTIG", t.x, t.y - 50f, it.color, false); send(t, it) }; return }
        val n = min(2, room); room -= n; t.people += n; s.settle(n)
        s.say("ZIMMER FREI!", t.x, t.y - 40f, Sim.WHITE, false)
    }

    /** Zelt, Huette, Haus, Villa. */
    private fun raise(): Boolean {
        if (room <= 0) return false
        val t = s.things.filter { it.alive && it.kind == Kind.HOUSE && it.site >= 1f && it.tier < 3 && it.served > 5f && it.fire <= 0f && !it.sick && it.dist(s.x, s.y) > 200f && s.grid.on(Line.WASSER, it.x, it.y) }.maxByOrNull { it.served - it.tier * 3 } ?: return false
        t.tier++; t.served = 0f; t.h *= 1.14f; raised++
        val n = min(1 + t.tier, room); room -= n; t.people += n; s.settle(n)
        s.say(if (t.tier == 3) "VILLA!" else "AUFSTIEG!", t.x, t.y - t.h, 0xFFF2D34A.toInt(), false)
        for (k in 0..3) s.bit(Bit.DUST, t.x + (s.luck() - .5f) * t.w, t.y + t.d / 2, 6f, 0xFFF6EED8.toInt(), 12f)
        return true
    }

    /** Laufburschen folgen der Strasse und biegen an Kreuzungen nach Laune ab. */
    private fun walk(a: Actor, dt: Float) {
        a.bite -= dt; a.wet -= dt
        if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return }
        val f = a.aim
        if (f != null) {
            if (!f.alive || f.fire <= 0f) { a.aim = null; return }
            if (f.dist(a.x, a.y) > 18f) { go(a, f.x, f.y + f.d / 2 + 8f, 92f); return }
            f.fire = 0f; a.aim = null; doused++; for (k in 0..6) s.bit(Bit.SPLASH, f.x, f.y + f.d / 2, 20f, 0xFF4FB4E0.toInt(), 6f)
            s.say("GELÖSCHT!", f.x, f.y - f.h, 0xFF7CC8EA.toInt(), false); s.fx.sound(Sfx.SPLASH, .3f, 1.4f); return
        }
        if (a.bite <= 0f) {   // Feierabend, ab nach Hause
            val h = s.things.filter { it.alive && it.kind >= Kind.HOUSE && it.people > 0 }.minByOrNull { it.dist(a.x, a.y) }
            if (h == null) { a.gone = true; s.spawn(Who.PERSON, a.x, a.y); return }
            if (h.dist(a.x, a.y) < 14f) { a.gone = true; h.people++; return }
            go(a, h.x, h.y + h.d / 2, 56f); return
        }
        if (a.timer <= 0f) {
            a.timer = 2.6f + s.luck() * 2f
            val lane = Math.round((a.x - Sim.STREET / 2) / Sim.CELL) * Sim.CELL + Sim.STREET / 2; val row = Math.round((a.y - Sim.STREET / 2) / Sim.CELL) * Sim.CELL + Sim.STREET / 2
            val v = if (s.luck() < .5f) 44f else -44f
            if (kotlin.math.abs(a.y - row) < kotlin.math.abs(a.x - lane)) { a.y += (row - a.y) * .5f; a.vx = v; a.vy = (row - a.y) } else { a.vy = v; a.vx = (lane - a.x) }
        }
    }
    private fun go(a: Actor, x: Float, y: Float, v: Float) { val d = max(1f, hypot(x - a.x, y - a.y)); a.vx = (x - a.x) / d * v; a.vy = (y - a.y) / d * v }

    private companion object { val MAYORS = listOf("Berta Backstein", "Konrad Kachel", "Traudel Traufhöhe", "Mörtel-Manni", "Dr. Bauantrag", "Gisela Grundriss", "Prefekt Pflaster", "Ines Estrich") }
}
