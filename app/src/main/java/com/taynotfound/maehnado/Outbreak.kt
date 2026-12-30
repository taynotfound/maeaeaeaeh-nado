package com.taynotfound.maehnado

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Die Konkurrenz: Zombies, Daemonenziege, Eichhoernchen, Seuche und die Filmschurken.
 * Alle wollen dieselben Menschen wie der Sturm. Wer am Ende die meisten hat, gewinnt.
 */
class Outbreak(private val s: Sim) {
    private val i = s.level.index
    private val power = min(1.45f, .7f + i * .015f)
    val disease = DISEASES[i / World.PER_CONTINENT % DISEASES.size]
    fun active(o: Side) = when (o) { Side.STURM -> true; Side.ZOMBIES -> true; Side.SEUCHE -> i >= 1; Side.HOERNCHEN -> i >= 2; Side.ZIEGE -> i >= 3 }

    /** Einer der Rivalen hat hier Heimvorteil. */
    val lead = Side.entries.drop(1).filter { active(it) }.let { it[(i * 7 + i / 5) % it.size] }
    /** Groessere Staedte, groesserer Hunger: sonst waeren Rivalen in Metropolen Statisten. */
    private fun appetite(o: Side) = LEAD * (if (o == lead) 1f else .4f) * min(1f, .5f + i * .05f) * s.population / 900f * (1f + max(0, i - 36) * .03f)
    private val owed = FloatArray(Side.entries.size)

    private var tick = 0f
    private var seeded = false
    private var reseed = 0f
    private var breed = 9f
    private var graves = 7f
    private var cough = 0f
    /** Verbannung der Daemonenziege, 0 = sie ist da. */
    var exile = 6f; private set
    var demon: Actor? = null; private set
    private val queue = ArrayDeque(Film.at(i))
    val films = Film.at(i)
    private var nextFilm = 8f
    val caught = ArrayList<Film>()

    private fun count(w: Who) = s.actors.count { it.who == w && !it.gone }
    private fun house(x: Float, y: Float, reach: Float = 9999f, ok: (Thing) -> Boolean = { true }): Thing? {
        var b: Thing? = null; var bd = reach
        for (t in s.things) if (t.alive && t.people > 0) { val d = t.dist(x, y); if (d < bd && ok(t)) { bd = d; b = t } }
        return b
    }
    private fun person(x: Float, y: Float, reach: Float): Actor? {
        var b: Actor? = null; var bd = reach
        for (a in s.actors) if (a.who == Who.PERSON && !a.gone) { val d = hypot(a.x - x, a.y - y); if (d < bd) { bd = d; b = a } }
        return b
    }

    /** Bewohner erwischt es im eigenen Haus. */
    private fun reap(t: Thing, by: Side, n: Int) {
        owed[by.ordinal] += n * max(1f, appetite(by))
        // Was im Haus nicht reicht, holen sie sich nebenan
        var at: Thing? = t; var hops = 0
        while (at != null && hops++ < 6) {
            val k = min(owed[by.ordinal].toInt(), at.people)
            if (k > 0) { at.people -= k; owed[by.ordinal] -= k; s.kill(by, k) }
            at = if (owed[by.ordinal] >= 1f) house(t.x, t.y, 260f) else null
        }
        owed[by.ordinal] = min(6f, owed[by.ordinal])
    }

    fun update(dt: Float) {
        tick += dt; cough -= dt
        if (tick >= .5f) { tick -= .5f; plague(.5f) }
        zombies(dt); squirrels(dt); goat(dt); films(dt)
        for (n in s.actors.indices) { val a = s.actors[n]; if (!a.gone) when (a.who) { Who.ZOMBIE, Who.ZHOERNCHEN -> zombie(a, dt); Who.HOERNCHEN -> squirrel(a, dt); Who.SCHURKE -> villain(a, dt); else -> {} } }
    }

    // ---------------------------------------------------------------- Seuche

    private fun plague(dt: Float) {
        if (!active(Side.SEUCHE)) return
        if (s.things.none { it.sick && it.alive && it.people > 0 }) {
            reseed -= dt
            if (reseed <= 0f && s.time > 4f) {
                reseed = 9f; val h = s.things.filter { it.alive && it.people > 0 && it.dist(s.x, s.y) > 160f }
                if (h.isNotEmpty()) { infect(h[(s.luck() * h.size).toInt().coerceAtMost(h.size - 1)]); if (!seeded) { seeded = true; s.news(News.PLAGUE, true) } }
            }
        }
        val slow = if (s.has(Tech.DESINFEKT)) .5f else 1f
        for (n in s.things.indices) {
            val t = s.things[n]; if (!t.sick || !t.alive || t.people <= 0) continue
            // Ohne Wasser keine Hygiene, ohne Strom kein Krankenhaus
            val bad = (if (!s.grid.on(Line.WASSER, t.x, t.y)) 1.6f else 1f) * (if (!s.grid.on(Line.STROM, t.x, t.y)) 1.25f else 1f)
            t.fever += dt * bad * power
            if (t.fever > 2.6f) { t.fever = 0f; reap(t, Side.SEUCHE, 1 + t.people / 14) }
            if (s.luck() < .11f * dt * bad * power * slow) house(t.x, t.y, 150f) { it !== t && !it.sick }?.let { infect(it) }
        }
        for (a in s.actors) if (a.who == Who.PERSON && !a.gone) {
            if (a.sick <= 0f) {
                val near = s.actors.any { it !== a && it.who == Who.PERSON && it.sick > 0f && hypot(it.x - a.x, it.y - a.y) < 40f } || s.things.any { it.sick && it.alive && it.people > 0 && it.dist(a.x, a.y) < 26f }
                if (near && s.luck() < .22f * dt * slow * power) a.sick = .01f
            } else {
                a.sick += dt
                if (s.luck() < .1f * dt * slow) house(a.x, a.y, 20f) { !it.sick }?.let { infect(it) }
                if (a.sick > 13f) { a.gone = true; s.kill(Side.SEUCHE, 1); s.say("HATSCHI", a.x, a.y - 30f, Side.SEUCHE.color, false) }
                else if (cough <= 0f && hypot(a.x - s.x, a.y - s.y) < 300f) { cough = 2.4f; s.fx.sound(Sfx.COUGH, .4f, .8f + s.luck() * .5f) }
            }
        }
    }
    fun infect(t: Thing) { t.sick = true; t.fever = 0f }
    /** Impfaktion: die Haelfte wird gesund. */
    fun vaccinate() { for (t in s.things) if (t.sick && s.luck() < .5f) t.sick = false; for (a in s.actors) if (s.luck() < .5f) a.sick = 0f }

    // ---------------------------------------------------------------- Zombies

    private val zCap get() = min(34, 8 + i / 2)
    fun rise(x: Float, y: Float, n: Int = 1) { repeat(n) { if (count(Who.ZOMBIE) < zCap) s.spawn(Who.ZOMBIE, x + (s.luck() - .5f) * 30f, y + (s.luck() - .5f) * 20f).let { it.timer = 0f; s.bit(Bit.CHUNK, it.x, it.y, 2f, 0xFF5B3C2C.toInt(), 5f) } } }

    private fun zombies(dt: Float) {
        graves -= dt
        if (graves > 0f) return
        graves = 17f - 5f * power
        val far = List(6) { s.luck() * (s.size - 80f) + 40f to s.street() }.maxBy { hypot(it.first - s.x, it.second - s.y) }
        val first = count(Who.ZOMBIE) == 0
        rise(far.first, far.second, 2 + i / 14)
        if (first) { s.news(News.ZOMBIE, s.time < 20f); s.fx.sound(Sfx.ZOMBIE, .5f) }
    }

    private fun toward(a: Actor, x: Float, y: Float, v: Float) {
        val dx = x - a.x; val dy = y - a.y; val d = max(1f, hypot(dx, dy)); val near = hypot(a.x - s.x, a.y - s.y) < s.r + 130f
        val k = v * (if (near && s.has(Tech.REIF)) .55f else 1f) * (if (a.wet > 0f && a.who != Who.SCHURKE) .5f else 1f)
        a.vx = dx / d * k; a.vy = dy / d * k
    }

    /** Auch Zombieeichhoernchen: gleiche Tischmanieren, doppeltes Tempo. */
    private fun zombie(a: Actor, dt: Float) {
        if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return }
        val quick = a.who == Who.ZHOERNCHEN
        a.bite -= dt
        val p = a.prey
        if (a.timer <= 0f || p != null && p.gone) {
            a.timer = .7f; a.prey = person(a.x, a.y, 230f)
            // Eichhoernchen sind naeher am Boden und schmecken nach Nuss
            var bd = if (a.prey == null) 200f else 70f
            for (o in s.actors) if (o.who == Who.HOERNCHEN && !o.gone) { val d = hypot(o.x - a.x, o.y - a.y); if (d < bd) { bd = d; a.prey = o } }
            a.aim = if (a.prey == null) house(a.x, a.y) else null
        }
        val q = a.prey; val h = a.aim; val v = if (quick) 82f else 36f + i * .2f
        if (q != null) {
            toward(a, q.x, q.y, v)
            if (hypot(q.x - a.x, q.y - a.y) < 13f && a.bite <= 0f) { a.bite = 1.1f; turn(q) }
        } else if (h != null && h.alive && h.people > 0) {
            if (h.dist(a.x, a.y) > 7f) toward(a, h.x, h.y + h.d / 2, v) else {
                a.vx = 0f; a.vy = 0f
                if (a.bite <= 0f) { a.bite = 2.5f / power; reap(h, Side.ZOMBIES, 1); if (s.luck() < .14f) rise(a.x, a.y + 8f) }
            }
        } else a.timer = min(a.timer, .1f)
    }

    /** Gebissen: Mensch wird Zombie, Eichhoernchen wird Zombieeichhoernchen. */
    fun turn(q: Actor) {
        if (q.gone) return
        q.gone = true
        if (q.who == Who.HOERNCHEN) {
            s.spawn(Who.ZHOERNCHEN, q.x, q.y); s.say("ZOMBIEHÖRNCHEN!", q.x, q.y - 26f, Side.ZOMBIES.color, false)
            s.news(News.ZSQUIRREL); s.fx.sound(Sfx.SQUIRREL, .4f, .6f)
        } else {
            s.kill(Side.ZOMBIES, 1)
            if (count(Who.ZOMBIE) < zCap) s.spawn(Who.ZOMBIE, q.x, q.y).step = q.step
            if (hypot(q.x - s.x, q.y - s.y) < 320f) { s.say("GEHIRN? NEIN? OK.", q.x, q.y - 30f, Side.ZOMBIES.color, false); s.fx.sound(Sfx.ZOMBIE, .35f, .8f + s.luck() * .4f) }
        }
        for (k in 0..4) s.bit(Bit.SPLASH, q.x, q.y, 14f, Side.ZOMBIES.color, 4f)
    }

    // ---------------------------------------------------------------- Eichhoernchen

    private val hCap get() = min(22, 5 + i / 3)
    fun pack(n: Int) {
        val t = s.things.filter { it.alive && it.kind == Kind.TREE && it.dist(s.x, s.y) > 90f }
        if (t.isEmpty()) return
        val at = t[(s.luck() * t.size).toInt().coerceAtMost(t.size - 1)]
        repeat(n) { if (count(Who.HOERNCHEN) < hCap) s.spawn(Who.HOERNCHEN, at.x + (s.luck() - .5f) * 26f, at.y + 8f).timer = 0f }
    }

    private fun squirrels(dt: Float) {
        if (!active(Side.HOERNCHEN)) return
        breed -= dt
        if (breed > 0f) return
        breed = 12f / power
        val first = count(Who.HOERNCHEN) == 0
        // Nachwuchs braucht Baeume. Wer Parks abraeumt, trocknet die Bewegung aus.
        pack(2 + i / 16)
        if (first) { s.news(News.SQUIRREL, s.time < 25f); s.fx.sound(Sfx.SQUIRREL, .5f) }
    }

    private fun squirrel(a: Actor, dt: Float) {
        if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return }
        val dx = a.x - s.x; val dy = a.y - s.y; val d = max(1f, hypot(dx, dy))
        if (s.has(Tech.NUSS) && d < s.r + 75f) { s.rivalDown(a); return }
        a.bite -= dt
        if (d < s.r + 65f) { toward(a, a.x + dx, a.y + dy, 104f); return }
        if (a.timer <= 0f || a.aim?.alive != true) {
            a.timer = 3f
            // Jedes dritte nagt am Stromnetz, der Rest wirft Nuesse
            a.aim = if (a.variant % 3 == 0) s.grid.target(Line.STROM, a.x, a.y) ?: house(a.x, a.y) else house(a.x, a.y)
        }
        val t = a.aim ?: return
        if (t.dist(a.x, a.y) > (if (t.kind == Kind.MAST) 8f else 26f)) { toward(a, t.x, t.y + t.d / 2, 78f); return }
        a.vx = 0f; a.vy = 0f
        if (a.bite > 0f) return
        if (t.kind == Kind.MAST) { a.bite = .8f; s.damage(t, 2.6f * s.hpMul, Side.HOERNCHEN); s.bit(Bit.SPARK, t.x, t.y, 12f, Sim.WHITE, 3f) }
        else { a.bite = 2.7f / power; reap(t, Side.HOERNCHEN, 1); s.bit(Bit.CHUNK, t.x, t.y + t.d / 2, t.h * .6f, 0xFF8A5A2A.toInt(), 5f) }
    }

    // ---------------------------------------------------------------- Daemonenziege

    private fun goat(dt: Float) {
        if (!active(Side.ZIEGE)) return
        val g = demon
        if (g == null) {
            exile -= dt; if (exile > 0f) return
            val h = s.things.filter { it.alive && it.people > 0 && it.dist(s.x, s.y) > 200f }; if (h.isEmpty()) return
            val at = h[(s.luck() * h.size).toInt().coerceAtMost(h.size - 1)]
            demon = s.spawn(Who.DAEMON, at.x + 40f, at.y + at.d / 2 + 30f).also { it.aim = at; it.bite = 0f }
            s.news(News.DEMON, true); s.fx.sound(Sfx.DEMON, .6f); return
        }
        if (hypot(g.x - s.x, g.y - s.y) < s.r + 12f) { banish(g); return }
        if (g.frozen > 0f) { g.vx = 0f; g.vy = 0f; return }
        val t = g.aim
        if (t == null || !t.alive || t.people <= 0 || t.fire > 0f) { g.aim = house(g.x, g.y) { it.fire <= 0f && it.dist(s.x, s.y) > 120f }; g.bite = 0f; if (g.aim == null) { g.vx = 0f; g.vy = 0f }; return }
        if (t.dist(g.x, g.y) > 26f) { toward(g, t.x, t.y + t.d / 2 + 22f, 58f); g.bite = 0f; return }
        g.vx = 0f; g.vy = 0f
        // Im Dunkeln geht die Beschwoerung schneller
        g.bite += dt * power * (if (s.grid.on(Line.STROM, g.x, g.y)) 1f else 1.6f) * (if (s.event == Event.FULLMOON) 1.8f else 1f)
        if (g.bite > 3.4f) {
            g.bite = 0f; g.laugh = 1.2f
            reap(t, Side.ZIEGE, 2 + t.people / 5); s.ignite(t, Side.ZIEGE)
            s.rings += Ring(g.x, g.y, 70f); s.say("MÄH-PHISTO!", g.x, g.y - 60f, Side.ZIEGE.color, false)
            if (hypot(g.x - s.x, g.y - s.y) < 420f) s.fx.sound(Sfx.DEMON, .5f, 1.2f)
        }
    }

    private fun banish(g: Actor) {
        g.gone = true; demon = null; exile = if (s.has(Tech.WEIHWASSER)) 22f else 11f
        s.rivals++; s.addScrap(12); s.breathe(9f)
        for (k in 0 until 24) s.bit(if (k % 2 == 0) Bit.DUST else Bit.CHUNK, g.x, g.y, 20f, if (k % 2 == 0) 0xFF3A2430.toInt() else Side.ZIEGE.color, 9f)
        s.say("WEICHE, WIEDERKÄUER!", g.x, g.y - 50f, Sim.WHITE, false); s.fx.sound(Sfx.DEMON, .8f, .7f); s.fx.buzz(60); s.shake = max(s.shake, 6f)
    }

    // ---------------------------------------------------------------- Filmschurken

    fun premiere(f: Film? = queue.removeFirstOrNull()) {
        val q = f ?: return
        val left = s.x > s.size / 2
        val a = s.spawn(Who.SCHURKE, (s.x + if (left) -250f else 250f).coerceIn(50f, s.size - 50f), (s.y - 60f + 200f * s.luck()).coerceIn(50f, s.size - 50f))
        a.film = q; a.hp = 26f * s.hpMul; a.timer = 1.4f; a.bite = 2f
        s.bubbles += Bubble(a, q.intro); s.say("STARGAST!", a.x, a.y - 80f, 0xFF9FE8FF.toInt(), true)
        s.news(News.FILM, true); s.fx.sound(Sfx.TAPE)
    }

    private fun films(dt: Float) {
        nextFilm -= dt
        if (nextFilm > 0f || queue.isEmpty() || count(Who.SCHURKE) >= 2) return
        nextFilm = 15f; premiere()
    }

    private fun villain(a: Actor, dt: Float) {
        val f = a.film ?: return
        val d = hypot(a.x - s.x, a.y - s.y)
        if (d < s.r + 14f) {
            a.hp -= s.force * dt; a.laugh = .2f
            if (s.luck() < .2f) s.bit(Bit.SPARK, a.x, a.y, 24f, Sim.WHITE, 4f)
            if (a.hp <= 0f) { capture(a, f); return }
        }
        if (a.frozen > 0f || s.event == Event.DISCO) { a.vx = 0f; a.vy = 0f; return }
        a.bite -= dt
        val v = when (f.genre) { Genre.TIER, Genre.INSEKT -> 72f; Genre.UNTOTE, Genre.WUCHERUNG -> 34f; else -> 54f }
        val g = s.grid
        if (f.genre == Genre.TIER || f.genre == Genre.SCHLITZER) {
            if (a.prey?.gone != false || a.timer <= 0f) { a.timer = 1.5f; a.prey = person(a.x, a.y, 600f) }
            val p = a.prey
            if (p != null) {
                toward(a, p.x, p.y, v)
                if (a.bite <= 0f && hypot(p.x - a.x, p.y - a.y) < 24f) { a.bite = .9f; if (f.genre == Genre.SCHLITZER) turn(p) else { p.gone = true; s.kill(Side.HOERNCHEN, 1); s.fx.sound(Sfx.CHOMP, .4f) } }
                return
            }
        }
        val t0 = a.aim
        if (t0 == null || !t0.alive || t0.kind >= Kind.HOUSE && t0.people <= 0 || f.genre == Genre.INSEKT && t0.sick) a.aim = when (f.genre) {
            Genre.HAI -> g.target(Line.WASSER, a.x, a.y)
            Genre.ALIEN -> g.target(Line.STROM, a.x, a.y)
            Genre.NACHT -> house(a.x, a.y, 500f) { !g.on(Line.STROM, it.x, it.y) } ?: g.target(Line.STROM, a.x, a.y)
            Genre.DING -> g.target(Line.GAS, a.x, a.y)
            Genre.INSEKT, Genre.FORSCHER -> house(a.x, a.y) { !it.sick }
            else -> null
        } ?: house(a.x, a.y)
        val t = a.aim ?: run { a.vx = 0f; a.vy = 0f; return }
        if (t.dist(a.x, a.y) > 20f) { toward(a, t.x, t.y + t.d / 2 + 6f, v); return }
        a.vx = 0f; a.vy = 0f
        if (a.bite > 0f) return
        a.bite = 2f
        val by = f.genre.side
        if (t.kind < Kind.HOUSE) {
            s.damage(t, t.maxHp * .5f, by)
            if (f.genre == Genre.DING && !t.alive && s.luck() < .5f) g.leak(Line.STROM, t.x + 10f, t.y, by, .7f)
            return
        }
        when (f.genre) {
            Genre.HAI -> { reap(t, by, 1); if (!t.sick) infect(t) }
            Genre.INSEKT -> { infect(t); reap(t, by, 1) }
            Genre.WUCHERUNG -> { val wet = g.hazards.any { it.line == Line.WASSER && hypot(it.x - a.x, it.y - a.y) < it.r + 40f }; reap(t, by, if (wet) 4 else 2); s.bit(Bit.SPLASH, t.x, t.y, t.h, 0xFFE8455A.toInt(), 8f) }
            Genre.UNTOTE -> { reap(t, by, 1); rise(a.x, a.y + 12f) }
            Genre.DAEMON -> { s.ignite(t, by); reap(t, by, 1); a.aim = null }
            Genre.KOLOSS -> { s.damage(t, 22f * s.hpMul, by); s.shake = max(s.shake, if (d < 300f) 4f else 0f); s.fx.sound(Sfx.CRUNCH, .5f, .7f) }
            Genre.FORSCHER -> { infect(t); reap(t, by, 1); if (active(Side.HOERNCHEN)) s.spawn(Who.HOERNCHEN, a.x, a.y + 10f); a.aim = null }
            else -> reap(t, by, if (f.genre == Genre.NACHT && !g.on(Line.STROM, t.x, t.y)) 4 else 2)
        }
    }

    private fun capture(a: Actor, f: Film) {
        a.gone = true; caught += f; s.rivals++
        s.addScrap(20 + i); s.breathe(14f); s.dna += if (s.isNew(f)) 6 else 1
        s.say(f.outro.uppercase(), a.x, a.y - 70f, 0xFF9FE8FF.toInt(), true); s.say("ÜBERLÄUFER: " + f.genre.title.uppercase(), a.x, a.y - 20f, Sim.YELLOW, false)
        s.kick = 1f; s.flash = max(s.flash, .6f); s.shake = max(s.shake, 7f); s.fx.sound(Sfx.TAPE, 1f, 1.3f); s.fx.buzz(90)
        s.cameo(f.genre)
    }

    private companion object { const val LEAD = 13f }
}
