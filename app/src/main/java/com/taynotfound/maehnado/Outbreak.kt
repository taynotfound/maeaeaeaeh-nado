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
    val disease = DISEASES[(s.level.nr / 7) % DISEASES.size]
    /** Einer der Rivalen hat hier Heimvorteil. Wer neu ist, stellt sich so vor. */
    val lead: Side
    /** Hoechstens vier auf einmal, sonst wird es unuebersichtlich. */
    val roster: List<Side>
    init {
        val era = s.level.era; val me = s.level.hero
        val pool = (if (era != null) era.sides.toList() + listOf(Side.ZOMBIES, Side.SEUCHE, Side.RATTEN) else if (me != null) DEBUT.map { it.first } - me.side else DEBUT.filter { it.second <= i }.map { it.first }).distinct()
        if (me != null) {
            // Im DLC ist der Sturm der Gegner, die eigene Seite hilft
            lead = Side.TORNADO
            val rest = pool.shuffled(kotlin.random.Random(i * 31 + 5)).take(if (s.level.nr < 1) 1 else 2)
            roster = listOf(Side.TORNADO) + (when (me) { Hero.WERWOLF -> listOf(Side.VAMPIR); Hero.VAMPIR -> listOf(Side.WERWOLF); else -> emptyList() } + rest).take(2) + me.side
        } else {
        lead = if (era != null) era.sides[0] else DEBUT.firstOrNull { it.second == i }?.first ?: pool[(i * 7 + i / 5) % pool.size]
        val visitor = listOfNotNull(s.past.guest)
        roster = (listOf(lead) + visitor + (pool - lead).shuffled(kotlin.random.Random(i * 31 + 5))).distinct().take(4)
        }
    }
    fun active(o: Side) = o == Side.STURM || o in roster
    /** Groessere Staedte, groesserer Hunger: sonst waeren Rivalen in Metropolen Statisten. */
    private fun appetite(o: Side) = LEAD * (if (s.ally(o)) .3f else if (o == lead) 1f else if (o == Side.APOKALYPSE) .7f else .4f) * min(1f, .5f + i * .05f) * s.crowd / 900f * (1f + max(0, i - 36) * .03f)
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
    val films = if (s.level.dlc == null) Film.at(s.level.place) else emptyList()
    private val queue = ArrayDeque(films)
    private var nextFilm = 8f
    val caught = ArrayList<Film>()

    private fun count(w: Who) = s.actors.count { it.who == w && !it.gone }
    internal fun house(x: Float, y: Float, reach: Float = 9999f, ok: (Thing) -> Boolean = { true }): Thing? {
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
    /** Die ersten Orte sind zum Ueben da. */
    private val gentle = if (s.level.dlc != null) 1f else when (s.level.nr) { 0 -> .4f; 1 -> .45f; 2 -> .8f; else -> 1f }
    internal fun reap(t: Thing, by: Side, n: Int) {
        owed[by.ordinal] += n * max(1f, appetite(by)) * gentle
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
        if (active(Side.ZOMBIES)) zombies(dt)
        squirrels(dt); goat(dt); films(dt); arrivals(dt); landlords(dt); defence(dt)
        for (n in s.actors.indices) { val a = s.actors[n]; if (!a.gone) when (a.who) {
            Who.LAMA -> lama(a, dt); Who.RATTE -> rat(a, dt); Who.VIRUS -> virus(a, dt); Who.SCHLEIM -> slime(a, dt); Who.PILLE -> pill(a, dt); Who.REICHER -> rich(a, dt); Who.SOLDAT -> soldier(a, dt); Who.STREITHAHN -> rooster(a, dt); Who.FEUERWEHR -> { if (!idle(a, dt)) siege(a, Side.MENSCHEN, 84f, 2.6f, 2) }; Who.TEUFEL -> imp(a, dt); Who.WACHE -> guard(a, dt); Who.WOLF -> wolf(a, dt); Who.VAMP -> vamp(a, dt); Who.TORNADO -> twister(a, dt)
            Who.TIER, Who.GOAT -> if (a.cursed) beast(a, dt)
            Who.ZOMBIE, Who.ZHOERNCHEN -> zombie(a, dt); Who.HOERNCHEN -> squirrel(a, dt); Who.SCHURKE -> villain(a, dt); else -> {} } }
    }

    // ---------------------------------------------------------------- Seuche

    private fun plague(dt: Float) {
        if (active(Side.SEUCHE) && s.things.none { it.sick && it.alive && it.people > 0 }) {
            reseed -= dt
            if (reseed <= 0f && s.time > 4f) {
                reseed = 9f; val h = s.things.filter { it.alive && it.people > 0 && it.dist(s.x, s.y) > 160f }
                if (h.isNotEmpty()) { val q = h[(s.luck() * h.size).toInt().coerceAtMost(h.size - 1)]; infect(q); if (count(Who.SCHLEIM) == 0) s.spawn(Who.SCHLEIM, q.x, q.y + q.d / 2 + 14f); if (!seeded) { seeded = true; s.news(News.PLAGUE, true); s.curse(Side.SEUCHE) } }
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
    /** Rotzilla schleimt sich von Haus zu Haus. */
    private fun slime(a: Actor, dt: Float) {
        a.bite -= dt
        if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return }
        val h = a.aim
        if (h == null || !h.alive || h.sick || h.people <= 0) { a.aim = house(a.x, a.y) { !it.sick }; a.vx = 0f; a.vy = 0f; return }
        if (h.dist(a.x, a.y) > 10f) { toward(a, h.x, h.y + h.d / 2, if (a.loot == 1) 66f else 34f); a.bite = 2f } else { a.vx = 0f; a.vy = 0f; if (a.bite <= 0f) { infect(h); s.say("SCHLEIM!", h.x, h.y - h.h, Side.SEUCHE.color, false); s.fx.sound(Sfx.BLUBB, .4f, .6f) } }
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
        val far = far()
        val first = count(Who.ZOMBIE) == 0
        rise(far.first, far.second, 2 + i / 14)
        s.curse(Side.ZOMBIES)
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
        s.curse(Side.HOERNCHEN)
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
        if (!active(Side.ZIEGE) || s.hero?.who == Hero.ZIEGE) return
        val g = demon
        if (g == null) {
            exile -= dt; if (exile > 0f) return
            val h = s.things.filter { it.alive && it.people > 0 && it.dist(s.x, s.y) > 200f }; if (h.isEmpty()) return
            val at = h[(s.luck() * h.size).toInt().coerceAtMost(h.size - 1)]
            demon = s.spawn(Who.DAEMON, at.x + 40f, at.y + at.d / 2 + 30f).also { it.aim = at; it.bite = 0f }
            s.news(News.DEMON, true); s.curse(Side.ZIEGE); s.fx.sound(Sfx.DEMON, .6f); return
        }
        if (hypot(g.x - s.x, g.y - s.y) < s.r + 12f) { banish(g); return }
        if (g.frozen > 0f) { g.vx = 0f; g.vy = 0f; return }
        // Tiere im Umkreis hoeren auf ihn, solange er da ist
        g.timer -= dt
        if (g.timer <= 0f) {
            g.timer = 5f; val l = s.actors.filter { (it.who == Who.TIER || it.who == Who.GOAT) && !it.cursed && !it.gone }.sortedBy { hypot(it.x - g.x, it.y - g.y) }.take(if (s.actors.count { it.cursed } < 12) 3 else 0)
            for (q in l) { q.cursed = true; q.bite = 1f; s.bit(Bit.CHUNK, q.x, q.y, 20f, Side.ZIEGE.color, 5f) }
            if (l.isNotEmpty()) s.news(News.CURSE)
        }
        val t = g.aim
        if (t == null || !t.alive || t.people <= 0 || t.fire > 0f) { g.aim = house(g.x, g.y) { it.fire <= 0f && it.dist(s.x, s.y) > 120f }; g.bite = 0f; if (g.aim == null) { g.vx = 0f; g.vy = 0f }; return }
        if (t.dist(g.x, g.y) > 26f) { toward(g, t.x, t.y + t.d / 2 + 22f, 58f); g.bite = 0f; return }
        g.vx = 0f; g.vy = 0f
        // Im Dunkeln geht die Beschwoerung schneller
        g.bite += dt * power * (if (s.grid.on(Line.STROM, g.x, g.y)) 1f else 1.6f) * (if (s.event == Event.FULLMOON) 1.8f else 1f)
        if (g.bite > 3.4f) {
            g.bite = 0f; g.laugh = 1.2f
            reap(t, Side.ZIEGE, if (s.kills[Side.ZIEGE.ordinal] > s.kills[0]) 2 else 2 + t.people / 8); s.ignite(t, Side.ZIEGE)
            s.rings += Ring(g.x, g.y, 70f); s.say("MÄH-PHISTO!", g.x, g.y - 60f, Side.ZIEGE.color, false)
            if (hypot(g.x - s.x, g.y - s.y) < 420f) s.fx.sound(Sfx.DEMON, .5f, 1.2f)
        }
    }

    private fun banish(g: Actor) {
        for (q in s.actors) q.cursed = false
        g.gone = true; demon = null; exile = if (s.has(Tech.WEIHWASSER)) 22f else 11f
        s.rivals++; s.addScrap(12); s.breathe(9f)
        for (k in 0 until 24) s.bit(if (k % 2 == 0) Bit.DUST else Bit.CHUNK, g.x, g.y, 20f, if (k % 2 == 0) 0xFF3A2430.toInt() else Side.ZIEGE.color, 9f)
        s.say("WEICHE, WIEDERKÄUER!", g.x, g.y - 50f, Sim.WHITE, false); s.fx.sound(Sfx.DEMON, .8f, .7f); s.fx.buzz(60); s.shake = max(s.shake, 6f)
    }

    /** Besessene Tiere jagen fuer die Ziege. */
    private fun beast(a: Actor, dt: Float) {
        if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return }
        a.bite -= dt
        if (a.timer <= 0f || a.prey?.gone != false) { a.timer = 1f; a.prey = person(a.x, a.y, 420f) }
        val p = a.prey
        if (p != null) { toward(a, p.x, p.y, 74f); if (a.bite <= 0f && hypot(p.x - a.x, p.y - a.y) < 16f) { a.bite = 1.4f; p.gone = true; s.kill(Side.ZIEGE, 1); s.say("MAMPF", p.x, p.y - 26f, Side.ZIEGE.color, false) } }
        else siege(a, Side.ZIEGE, 62f, 3.4f, 1)
    }

    // ---------------------------------------------------------------- Die Neuen

    private val nextWave = FloatArray(Side.entries.size) { 5f + it * .8f }
    private fun far(): Pair<Float, Float> = List(14) { s.luck() * (s.size - 80f) + 40f to s.street() }.minBy { kotlin.math.abs(hypot(it.first - s.x, it.second - s.y) - 640f) }

    private fun wave(o: Side, w: Who, dt: Float, every: Float, cap: Int, n: Int, news: News, sound: Sfx, rate: Float) {
        if (!active(o)) return
        nextWave[o.ordinal] -= dt
        if (nextWave[o.ordinal] > 0f) return
        nextWave[o.ordinal] = every / power
        val had = count(w); if (had >= cap) return
        val (fx, fy) = far()
        repeat(min(n, cap - had)) { k -> val a = s.spawn(w, (fx + (s.luck() - .5f) * 40f).coerceIn(10f, s.size - 10f), (fy + (s.luck() - .5f) * 30f).coerceIn(10f, s.size - 10f)); a.timer = 0f; if (w == Who.LAMA) pairing(a) }
        s.curse(o); s.news(news, had == 0); s.fx.sound(sound, .5f, rate)
    }

    private fun arrivals(dt: Float) {
        wave(Side.LAMAS, Who.LAMA, dt, 9f, 2, 2, News.LAMA, Sfx.SHEEP, .7f)
        wave(Side.RATTEN, Who.RATTE, dt, 10f, min(20, 6 + i / 3), 3 + i / 12, News.RAT, Sfx.SQUIRREL, 1.5f)
        wave(Side.VIREN, Who.VIRUS, dt, 14f, 14, 2, News.VIRUS, Sfx.BLUBB, 1.4f)
        wave(Side.DROGEN, Who.PILLE, dt, 13f, 5 + i / 14, 2, News.PILL, Sfx.DISCO, 1f)
        wave(Side.REICHE, Who.REICHER, dt, 16f, 2 + i / 20, 1, News.RICH, Sfx.KACHING, .8f)
        wave(Side.WERWOLF, Who.WOLF, dt, 12f, 4 + i / 12, 2, News.WOLF, Sfx.HOWL, 1f)
        wave(Side.VAMPIR, Who.VAMP, dt, 12f, 4 + i / 12, 2, News.VAMP, Sfx.SQUIRREL, 1.8f)
        if (active(Side.TORNADO) && s.time > 2f && twin == null) {
            val (fx, fy) = far(); twin = s.spawn(Who.TORNADO, fx, fy.coerceIn(60f, s.size - 60f)).also { it.timer = 0f }
            s.introduce(Side.TORNADO, twin, fx, fy); s.news(News.TWISTER, true); s.fx.sound(Sfx.RAGE, .5f, .8f)
        }
        wave(Side.MENSCHEN, Who.FEUERWEHR, dt, 12f, 5, 1, News.START, Sfx.BELL, 1.2f)
        wave(Side.KRIEG, Who.STREITHAHN, dt, 11f, 2 + i / 28, 1, News.WAR, Sfx.TUBA, 1.4f)
    }

    // ---------------------------------------------------------------- DLC-Gegner

    var twin: Actor? = null; internal set
    /** Umfang des feindlichen Sturms: waechst mit seiner Beute. */
    val girth get() = 34f + 60f * min(.45f, s.kills[Side.TORNADO.ordinal] / s.crowd)

    private fun twister(a: Actor, dt: Float) {
        val rr = girth; val d = max(1f, hypot(a.x - s.x, a.y - s.y))
        if (d < s.r + rr * .8f) {
            // Zu nah: Er wirft dich raus, das kostet
            val push = 260f * dt; s.x = (s.x - (a.x - s.x) / d * push).coerceIn(0f, s.size); s.y = (s.y - (a.y - s.y) / d * push).coerceIn(0f, s.size)
            s.puste -= 7f * dt; s.shake = max(s.shake, 3f); if (a.wet <= 0f) { a.wet = 2f; s.say("HAU AB, KLEINVIEH!", a.x, a.y - 120f, Side.TORNADO.color, true); s.fx.sound(Sfx.GUST, .7f) }
        }
        a.wet -= dt
        if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return }
        if (a.timer <= 0f || a.aim?.alive != true || a.aim!!.people <= 0) { a.timer = 5f; a.aim = house(a.x, a.y) { it.dist(s.x, s.y) > 170f } ?: house(a.x, a.y) }
        a.aim?.let { if (it.dist(a.x, a.y) > rr * .5f) toward(a, it.x, it.y, 92f + i * .5f) else { a.vx *= .9f; a.vy *= .9f } }
        val dps = 30f * power * (1f + rr / 120f) * (.55f + .45f * s.hpMul) * (1f + i * .012f)
        for (n in s.things.indices) { val t = s.things[n]; if (t.alive && t.dist(a.x, a.y) < rr) s.damage(t, dps * dt, Side.TORNADO) }
        for (p in s.actors) if (p.who.human && p.who != Who.SITTER && !p.gone && hypot(p.x - a.x, p.y - a.y) < rr * .8f) { p.gone = true; s.kill(Side.TORNADO, 1) }
    }

    /** Wer gebissen wird, heult beim naechsten Vollmond mit. */
    private fun wolf(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        val v = if (s.event == Event.FULLMOON) 118f else 88f
        if (a.timer <= 0f || a.prey?.gone != false) { a.timer = .8f; a.prey = person(a.x, a.y, 320f) }
        val p = a.prey ?: run { siege(a, Side.WERWOLF, v, 2.3f, 2); return }
        toward(a, p.x, p.y, v)
        if (a.bite <= 0f && hypot(p.x - a.x, p.y - a.y) < 18f) { a.bite = 1f; p.gone = true; s.kill(Side.WERWOLF, 1); if (s.luck() < .25f && count(Who.WOLF) < 10) s.spawn(Who.WOLF, p.x, p.y).bite = 1.5f; s.say("HAPS", p.x, p.y - 26f, Side.WERWOLF.color, false) }
    }

    /** Vampire muessen hereingebeten werden. Ohne Licht fragt keiner. */
    private fun vamp(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        val h = a.aim; val dark = h != null && !s.grid.on(Line.STROM, h.x, h.y)
        if (siege(a, Side.VAMPIR, 70f, if (dark) 1.5f else 2.5f, 2, 9f) && s.luck() < .3f) s.say("SCHLÜRF", a.x, a.y - 40f, Side.VAMPIR.color, false)
    }

    /** Aus einem Haus eingezogen: Die Bevoelkerung bleibt dabei gleich gross. */
    private fun recruit(t: Thing, w: Who): Actor? { if (t.people <= 0) return null; t.people--; return s.spawn(w, t.x + (s.luck() - .5f) * t.w, t.y + t.d / 2 + 10f).also { it.timer = 0f } }
    /** Zwei Haushalte, ein Vorwurf: Die Leute kommen freiwillig raus und bringen Pfannen mit. */
    internal fun incite(h: Thing, n: Int): Boolean {
        if (h.people <= 0 || count(Who.SOLDAT) > 27) return false
        val o = house(h.x, h.y, 330f) { it !== h && it.people > 0 }
        repeat(n) { recruit(h, Who.SOLDAT)?.loot = 0; recruit(o ?: h, Who.SOLDAT)?.loot = 1 }
        s.say(QUARREL[(s.luck() * QUARREL.size).toInt().coerceAtMost(QUARREL.size - 1)], h.x, h.y - h.h, Side.KRIEG.color, false); return true
    }
    /** Der Streithahn wirft nie selbst. Er erzaehlt nur, was der Nachbar gesagt haben soll. */
    private fun rooster(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        val h = a.aim
        if (h == null || !h.alive || h.people < 2) { a.aim = house(a.x, a.y) { it.people > 1 && it.dist(a.x, a.y) > 90f } ?: house(a.x, a.y); a.vx = 0f; a.vy = 0f; return }
        if (h.dist(a.x, a.y) > 24f) { toward(a, h.x, h.y + h.d / 2 + 10f, 82f); return }
        a.vx = 0f; a.vy = 0f; if (a.bite > 0f) return
        a.bite = 3.4f / power; incite(h, 2); a.aim = null; s.rings += Ring(a.x, a.y, 70f); if (hypot(a.x - s.x, a.y - s.y) < 380f) s.fx.sound(Sfx.TUBA, .4f, 1.6f)
    }

    /** Zum naechsten bewohnten Haus laufen und dort alle paar Sekunden jemanden holen. true beim Zubeissen. */
    private fun siege(a: Actor, by: Side, v: Float, every: Float, n: Int, reach: Float = 8f, ok: (Thing) -> Boolean = { true }): Boolean {
        val h0 = a.aim
        if (h0 == null || !h0.alive || h0.people <= 0) { a.aim = house(a.x, a.y, 9999f, ok) ?: house(a.x, a.y); if (a.aim == null) { a.vx = 0f; a.vy = 0f; return false } }
        val h = a.aim!!
        if (h.dist(a.x, a.y) > reach) { toward(a, h.x, h.y + h.d / 2, v); return false }
        a.vx = 0f; a.vy = 0f
        if (a.bite > 0f) return false
        a.bite = every / power; reap(h, by, n); return true
    }
    private fun idle(a: Actor, dt: Float): Boolean { a.bite -= dt; if (a.frozen > 0f) { a.vx = 0f; a.vy = 0f; return true }; return false }

    // Guenther frisst, Detlef darf es nicht sehen
    private fun pairing(a: Actor) { val eater = s.actors.none { it.who == Who.LAMA && !it.gone && it !== a && it.loot >= 0 }; a.loot = if (eater) 0 else -1 }
    private fun lama(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        if (a.loot < 0) {   // Detlef schlendert und schaut sich um
            if (a.timer <= 0f) { a.timer = 2.4f; val g = s.actors.firstOrNull { it.who == Who.LAMA && it.loot >= 0 && !it.gone }; val near = g != null && s.luck() < .5f
                if (near) toward(a, g!!.x, g.y, 46f) else { val w = s.luck() * 6.28f; a.vx = kotlin.math.cos(w) * 40f; a.vy = kotlin.math.sin(w) * 40f } }
            return
        }
        val d = s.actors.firstOrNull { it.who == Who.LAMA && it.loot < 0 && !it.gone }
        val seen = d != null && d.frozen <= 0f && hypot(d.x - a.x, d.y - a.y).let { q -> q < 190f && ((a.x - d.x) * d.vx + (a.y - d.y) * d.vy) > .5f * q * max(1f, hypot(d.vx, d.vy)) }
        a.laugh = if (seen) .3f else 0f
        if (seen) {   // Unschuldig gucken
            a.vx = 0f; a.vy = 0f; a.bite = max(a.bite, .8f)
            if (a.high <= 0f) { a.high = 5f; s.bubbles += Bubble(d!!, "GÜNTHER!"); s.bubbles += Bubble(a, "Der hat angefangen."); s.fx.sound(Sfx.SHEEP, .5f, 1.4f) }
            return
        }
        a.high -= dt
        if (a.timer <= 0f || a.prey?.gone != false) { a.timer = 1f; a.prey = person(a.x, a.y, 200f) }
        val p = a.prey
        val fed = if (p != null) { toward(a, p.x, p.y, 84f); if (a.bite <= 0f && hypot(p.x - a.x, p.y - a.y) < 18f) { a.bite = 1f; p.gone = true; s.kill(Side.LAMAS, 1); true } else false } else siege(a, Side.LAMAS, 78f, 1.9f, 1 + min(3, a.loot / 4))
        if (fed) { a.loot = min(14, a.loot + 1); s.say(HATS[(s.luck() * HATS.size).toInt().coerceAtMost(HATS.size - 1)], a.x, a.y - 60f, Side.LAMAS.color, false); s.fx.sound(Sfx.CHOMP, .4f, 1.2f) }
    }

    /** Ratten warten, bis das Licht aus ist. Dann schlafen alle. */
    private fun rat(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        if (s.has(Tech.RATTENGIFT) && hypot(a.x - s.x, a.y - s.y) < s.r + 75f) { s.rivalDown(a); return }
        val h = a.aim; val asleep = h != null && !s.grid.on(Line.STROM, h.x, h.y)
        if (siege(a, Side.RATTEN, 84f, if (asleep) 1.7f else 3.2f, 1, 6f) { !s.grid.on(Line.STROM, it.x, it.y) || it.dist(a.x, a.y) < 160f } && s.luck() < .3f) s.say("PIKS", a.x, a.y - 24f, Sim.WHITE, false)
    }

    /** Killerviren springen von Mensch zu Mensch, teilen sich und hassen Wasser. */
    private fun virus(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        if (a.wet > 0f || s.has(Tech.RATTENGIFT) && hypot(a.x - s.x, a.y - s.y) < s.r + 60f) { if (a.wet > 0f) { a.gone = true; s.say("ABGEWASCHEN", a.x, a.y - 24f, Side.VIREN.color, false) } else s.rivalDown(a); return }
        if (a.timer <= 0f || a.prey?.gone != false) { a.timer = .8f; a.prey = person(a.x, a.y, 260f) }
        val p = a.prey
        if (p != null) { toward(a, p.x, p.y, 72f); if (a.bite <= 0f && hypot(p.x - a.x, p.y - a.y) < 15f) { a.bite = 1.2f; p.gone = true; s.kill(Side.VIREN, 1); split(a) } }
        else if (siege(a, Side.VIREN, 58f, 2.6f, 1) && s.luck() < .22f) split(a)
    }
    private fun split(a: Actor) { if (count(Who.VIRUS) < 14) { s.spawn(Who.VIRUS, a.x + 14f, a.y).bite = 1f; s.fx.sound(Sfx.BLUBB, .4f, 1.6f) } }

    /** Wer der Pille zu nahe kommt, tanzt, bis er umfaellt. */
    private fun pill(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        for (p in s.actors) if (p.who == Who.PERSON && !p.gone && hypot(p.x - a.x, p.y - a.y) < 74f) {
            p.high += dt
            if (p.high > 4.2f) { p.gone = true; s.kill(Side.DROGEN, 1); s.say("UMGEKIPPT", p.x, p.y - 26f, Side.DROGEN.color, false) }
        }
        if (siege(a, Side.DROGEN, 48f, 1.9f, 1, 14f)) { s.rings += Ring(a.x, a.y, 60f); if (hypot(a.x - s.x, a.y - s.y) < 300f && s.luck() < .5f) s.fx.sound(Sfx.DRUM, .3f, 1.5f) }
    }

    /** Reiche kaufen Haeuser. Ab dann zahlen die Bewohner drauf. */
    private fun rich(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        val h = a.aim
        if (h == null || !h.alive || h.owned || h.people <= 0) { a.aim = house(a.x, a.y) { !it.owned }; a.bite = 1.6f; if (a.aim == null) { a.vx = 0f; a.vy = 0f }; return }
        if (h.dist(a.x, a.y) > 12f) { toward(a, h.x, h.y + h.d / 2, 52f); a.bite = 1.6f; return }
        a.vx = 0f; a.vy = 0f
        if (a.bite <= 0f) { h.owned = true; h.rent = 0f; a.loot++; s.say("GEKAUFT!", h.x, h.y - h.h, Side.REICHE.color, false); s.fx.sound(Sfx.KACHING, .5f) }
    }
    private fun landlords(dt: Float) { for (t in s.things) if (t.owned && t.alive && t.people > 0) { t.rent += dt * power; if (t.rent > 5f) { t.rent = 0f; reap(t, Side.REICHE, 1); if (s.luck() < .25f) s.say("MIETE!", t.x, t.y - t.h, Side.REICHE.color, false) } } }

    /** Nachbarn im Streit: Staubwolke, Pfanne, Pantoffel. Wer verliert, zieht beleidigt weg. Ohne Hetzer vertragen sie sich. */
    private fun soldier(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        val mine = s.ally(Side.KRIEG)
        if (a.high > 0f) {   // Mitten in der Staubwolke
            a.high -= dt; a.vx = 0f; a.vy = 0f; val e = a.prey
            if (e == null || e.gone) { a.high = 0f; return }
            if (s.luck() < dt * 2.2f) s.say(POW[(s.luck() * POW.size).toInt().coerceAtMost(POW.size - 1)], a.x, a.y - 34f, Sim.YELLOW, false)
            if (a.high <= 0f && a.loot == 0) { val l = if (s.luck() < .5f) a else e; val w = if (l === a) e else a; l.gone = true; w.high = 0f; w.prey = null; w.bite = 1f; s.kill(Side.KRIEG, 1)
                s.say(LEAVE[(s.luck() * LEAVE.size).toInt().coerceAtMost(LEAVE.size - 1)], l.x, l.y - 30f, Side.KRIEG.color, false)
                // Und weil alle mithoeren, ziehen die Nachbarn gleich mit
                house(l.x, l.y, 260f)?.let { reap(it, Side.KRIEG, 1) } }
            return
        }
        if (a.timer <= 0f || a.prey?.gone != false) { a.timer = 1f; var b: Actor? = null; var bd = 520f; for (o in s.actors) if (o.who == Who.SOLDAT && !o.gone && o.loot != a.loot && o.high <= 0f) { val d = hypot(o.x - a.x, o.y - a.y); if (d < bd) { bd = d; b = o } }; a.prey = b }
        val e = a.prey
        if (e == null || e.high > 0f) {
            a.sick += dt; a.vx = 0f; a.vy = 0f
            if (a.sick > (if (mine) 7f else 3.5f)) { a.gone = true; s.spawn(Who.PERSON, a.x, a.y); s.say("ACH, KOMM HER.", a.x, a.y - 28f, Sim.WHITE, false) }   // Vertragen
            return
        }
        a.sick = 0f
        val d = hypot(e.x - a.x, e.y - a.y)
        if (d > 17f) { toward(a, e.x, e.y, 76f); return }
        a.high = 2.1f / power; e.high = a.high; e.prey = a; a.prey = e; e.x = a.x + 7f; e.y = a.y; if (hypot(a.x - s.x, a.y - s.y) < 320f) s.fx.sound(Sfx.BONK, .35f, 1.2f)
    }

    /** Kleine Teufel aus dem Hoellentor. */
    private fun imp(a: Actor, dt: Float) { if (idle(a, dt)) return; if (siege(a, Side.ZIEGE, 88f, 2.8f, 1) && s.luck() < .3f) { s.say("HIHI!", a.x, a.y - 34f, 0xFFFF7A1E.toInt(), false); a.aim?.let { if (s.luck() < .3f) s.ignite(it, Side.ZIEGE) } } }

    // ---------------------------------------------------------------- Gegenwehr der Menschen

    private var muster = 8f; private var bags = 12f
    private fun defence(dt: Float) {
        if (i < 1) return
        val era = s.level.era
        muster -= dt; bags -= dt
        if (muster <= 0f) {
            muster = (if (era != null) 8f else 11f) * if (s.past.visits > 0) .7f else 1f
            if (s.level.hero != Hero.MENSCH && count(Who.WACHE) < (era?.guards ?: min(9, 2 + i / 7))) house(s.x, s.y, 460f) { it.dist(s.x, s.y) > s.r + 90f && it.people > 3 }?.let { h -> repeat(2) { recruit(h, Who.WACHE) } }
        }
        val v = hypot(s.vx, s.vy)
        if (bags <= 0f && v > 60f && s.things.count { it.kind == Kind.WALL && it.alive } < (era?.walls ?: min(7, 2 + i / 8))) {
            bags = if (era != null) max(2.6f, 20f / era.walls) else max(6f, 14f - i * .15f)
            // Quer vor die Nase, wo er gleich hinwill
            val px = (s.x + s.vx / v * 230f).coerceIn(30f, s.size - 30f); val py = (s.y + s.vy / v * 230f).coerceIn(30f, s.size - 30f)
            if (s.things.none { it.alive && it.kind >= Kind.BUDE && it.dist(px, py) < 30f }) {
                val wide = kotlin.math.abs(s.vy) > kotlin.math.abs(s.vx)
                s.things += Thing(Kind.WALL, px, py, if (wide) 96f else 18f, if (wide) 18f else 96f, 20f, (s.luck() * 1000).toInt(), s.hpMul)
                s.say(era?.shout ?: "MAUER HOCH!", px, py - 34f, Sim.WHITE, false); s.news(News.WALL); repeat(5) { s.bit(Bit.DUST, px, py, 6f, 0xFFE3CF9A.toInt(), 14f) }
            }
        }
    }

    /** Die Buergerwehr geht auf jeden Eindringling los, auch auf dich. */
    private fun guard(a: Actor, dt: Float) {
        if (idle(a, dt)) return
        val ds = hypot(a.x - s.x, a.y - s.y)
        if (a.timer <= 0f || a.prey?.gone != false) { a.timer = .8f; var b: Actor? = null; var bd = 260f; for (o in s.actors) if (!o.gone && (o.who.prey || o.cursed)) { val d = hypot(o.x - a.x, o.y - a.y); if (d < bd) { bd = d; b = o } }; a.prey = b }
        val e = a.prey; val de = if (e == null) 1e9f else hypot(e.x - a.x, e.y - a.y)
        if (e != null && de < ds) {
            if (de > 24f) toward(a, e.x, e.y, 70f) else { a.vx = 0f; a.vy = 0f; if (a.bite <= 0f) { a.bite = 2.2f; if (e.cursed) e.cursed = false else if (!e.gone) { e.gone = true; if (e.who.human) s.spawn(Who.PERSON, e.x, e.y) }; s.say("PFANNE!", e.x, e.y - 26f, Sim.WHITE, false); if (ds < 320f) s.fx.sound(Sfx.BONK, .4f, 1.2f) } }
        } else if (ds > 210f) toward(a, s.x, s.y, 64f) else {
            if (ds < s.r + 70f) toward(a, a.x * 2 - s.x, a.y * 2 - s.y, 74f) else { a.vx = 0f; a.vy = 0f }
            if (a.bite <= 0f) { a.bite = 2.6f; s.shots += Projectile(Shot.STEIN, a.x, a.y).also { it.vx = (s.x - a.x) / ds * 210f; it.vy = (s.y - a.y) / ds * 210f; it.flight = 1.6f; it.z = 16f } }
        }
    }

    // ---------------------------------------------------------------- Filmschurken

    fun premiere(f: Film? = queue.removeFirstOrNull()) {
        val q = f ?: return
        val left = s.x > s.size / 2
        val a = s.spawn(Who.SCHURKE, (s.x + if (left) -250f else 250f).coerceIn(50f, s.size - 50f), (s.y - 60f + 200f * s.luck()).coerceIn(50f, s.size - 50f))
        a.film = q; a.hp = 26f * s.hpMul; a.timer = 1.4f; a.bite = 2f
        s.bubbles += Bubble(a, q.intro); s.say("STARGAST!", a.x, a.y - 80f, 0xFF9FE8FF.toInt(), true)
        s.introduce(q, a); s.news(News.FILM, true); s.fx.sound(Sfx.TAPE)
        if (s.shoutAge > 2.6f) s.shoutOut(FILMCURSE[(s.luck() * FILMCURSE.size).toInt().coerceAtMost(FILMCURSE.size - 1)])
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

    private companion object {
        const val LEAD = 13f
        val HATS = listOf("ZYLINDER!", "MELONE!", "PUDELMÜTZE!", "FEZ!", "CAP!", "STROHHUT!", "BAUHELM!", "BADEKAPPE!")
        val FILMCURSE = listOf("Dein Film war Mist!", "Geh zurück in die Videothek!", "Zwei Sterne! Höchstens!", "Billiges Kostüm, Schätzchen!", "Verflucht sei dein Drehbuch!", "Fortsetzung? BITTE NICHT!")
        val QUARREL = listOf("DER HAT DEINEN PARKPLATZ!", "DIE HECKE IST ZU HOCH!", "ER HAT GELACHT!", "DEIN GRILL STINKT, SAGT SIE!", "WER HAT GEHUPT?", "SEIN HUND WAR DAS!", "DU SCHULDEST IHM EIER!", "MUSIK NACH ZEHN!")
        val POW = listOf("PATSCH!", "PFANNE!", "PANTOFFEL!", "KARTOFFEL!", "ZWICK!", "NIMM DAS! UND DAS KISSEN!")
        val LEAVE = listOf("ICH ZIEH WEG!", "MIT EUCH NIE WIEDER!", "RUFT NICHT AN!", "BELEIDIGT AB!", "ICH SAG'S MAMA!")
        val DEBUT = listOf(Side.ZOMBIES to 0, Side.SEUCHE to 1, Side.HOERNCHEN to 2, Side.ZIEGE to 3, Side.RATTEN to 4, Side.LAMAS to 5, Side.KRIEG to 7, Side.VIREN to 9, Side.DROGEN to 11, Side.REICHE to 13)
    }
}
