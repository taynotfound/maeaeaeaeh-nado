package com.taynotfound.maehnado

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class Sfx { GOAT_LAUGH, GOAT_SHORT, GOAT_SHORT2, SPLAT, FLY, BRAIN, CRUNCH, SMALL, CHOMP, SQUID, KIDS, FREEZE, SPLASH, TIRE, GUST, CLICK, NOPE, BUY, THUNDER, STAGE, PLING, RAGE, SCREAM, SCREAM2, FLUSH, NEWS }

/** Alles, was die Simulation nach aussen meldet. */
interface Fx {
    fun sound(s: Sfx, vol: Float = 1f, rate: Float = 1f)
    fun buzz(ms: Long)
}

/** Gemeinsame Basis fuer alles, was nach Tiefe sortiert gezeichnet wird. */
abstract class Ent(@JvmField var x: Float, @JvmField var y: Float) {
    open val sortY: Float get() = y
}

enum class Kind(val hp: Float, val value: Int) {
    BENCH(1f, 1), TREE(5f, 1), CAR(12f, 2), HOUSE(34f, 5), BLOCK(80f, 11), TOWER(150f, 22), LANDMARK(330f, 70)
}

/** Gebaeude und Zeug. x/y ist die Mitte der Grundflaeche w*d, h die Hoehe. */
class Thing(val kind: Kind, x: Float, y: Float, val w: Float, val d: Float, val h: Float, val variant: Int, hpMul: Float) : Ent(x, y) {
    val maxHp = kind.hp * hpMul
    var hp = maxHp
    var hurt = 0f
    /** Laeuft nach dem Ende von 0 bis 1, solange das Haus in sich zusammensackt. */
    var fall = 0f
    val alive get() = hp > 0f
    override val sortY get() = y + d / 2
    fun dist(px: Float, py: Float) = hypot(max(0f, abs(px - x) - w / 2), max(0f, abs(py - y) - d / 2))
}

enum class Who { PERSON, KID, GOAT, TRUCK, SITTER }

class Actor(val who: Who, x: Float, y: Float, val variant: Int) : Ent(x, y) {
    var vx = 0f; var vy = 0f
    var hp = 1f
    var frozen = 0f
    var inked = 0f
    var laugh = 0f
    var panic = false
    var gone = false
    var timer = 0f
    var face = 1f
    /** Geglaettete Blickrichtung und Schrittphase, nur fuer das Bild. */
    var yaw = 0f
    var step = 0f
}

enum class Shot { TIRE, SHARK, SQUID, DIXI, KID, GUST, GOAT }

class Projectile(val type: Shot, x: Float, y: Float) : Ent(x, y) {
    var z = 0f
    var sx = 0f; var sy = 0f
    var vx = 0f; var vy = 0f
    var tx = 0f; var ty = 0f
    var age = 0f
    var flight = 1f
    var landed = false
    var hits = 0
    var target: Thing? = null
    var gone = false
}

enum class Bit { CHUNK, DUST, BRAIN, SPLASH, INK, SPARK }

class Particle {
    var type = Bit.CHUNK
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var life = 0f; var max = 1f; var size = 4f; var color = 0
}

class FloatText { var text = ""; var x = 0f; var y = 0f; var life = 0f; var color = 0; var big = false }

enum class Junk { PLANK, ROOF, CAR, TREE, PERSON, KID, SITTER, SOFA, WASHER, GNOME, GRILL }

/** Zeug, das sichtbar im Trichter kreist. */
class Orbiter { var type = Junk.PLANK; var ang = 0f; var h = 0f; var life = 0f; var color = 0; var spin = 0f }

class Mark(val x: Float, val y: Float, val w: Float, val d: Float, val color: Int, val puddle: Boolean)
/** Sprechblase, haengt an einer Figur. */
class Bubble(val who: Actor, val text: String) { var age = 0f }

class Ring(val x: Float, val y: Float, val r: Float) { var age = 0f }

/** Kleinkram und Leute auf dem Weg in den Trichter. Nur Optik. */
class Sucked(val x: Float, val y: Float, val type: Junk, val color: Int) { var age = 0f }

class Bolt(val x: Float, val y: Float, val seed: Int) { var age = 0f }

/** Was man beim Stufenaufstieg waehlen darf. up == null sind Einmal-Effekte. */
enum class Perk(val title: String, val desc: String, val up: Up?) {
    KINDER("Klassenfahrt", "Ansaugen, ausspucken, Schockstarre", Up.KINDER),
    REIFEN("Reifenwechsel", "Mehr Gummi, mehr Gehirne", Up.REIFEN),
    HAIE("Fütterungszeit", "Haie mit Appetit auf Altbau", Up.HAIE),
    TINTE("Acht auf einen Streich", "Tintenfische teilen aus", Up.TINTE),
    DIXI("Festivalsaison", "Blaue Bomben, alle besetzt", Up.DIXI),
    GROESSE("Nachschlag", "Breiter und viel stärker", Up.GROESSE),
    TEMPO("Rücken frei", "Schneller am nächsten Haus", Up.TEMPO),
    LUFT("Tief durchatmen", "Puste sofort wieder voll", null),
    ZIEGEN("Ziegenregen", "Zwölf Ziegen. Von oben. Jetzt.", null)
}

enum class Phase { RUN, WON, LOST }

class Block(val x: Float, val y: Float, val park: Boolean)

class Sim(val level: Level, bought: IntArray, private val fx: Fx, seed: Int = level.index * 977 + 13) {
    companion object {
        const val BLOCK = 270f
        const val STREET = 62f
        const val CELL = BLOCK + STREET
        const val PINK = 0xFFFF8FA8.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        const val YELLOW = 0xFFFFC91F.toInt()
        const val MAX_PEOPLE = 80
        const val CHAIN_TIME = 1.8f
        const val DRAIN = 1.5f
        val STAGES = floatArrayOf(0f, .2f, .47f, .74f)
    }

    private val rnd = Random(seed)
    /** Kopie: Perks gelten nur fuer diesen Ort. */
    val lv = bought.copyOf()
    private val i = level.index
    private fun up(u: Up) = lv[u.ordinal]
    /** Schwierigkeit: steigt gegen Ende kaum noch, weil dann alle Upgrades ausgereizt sind. */
    private val hard = if (i < 34) i.toFloat() else 34f + (i - 34) * .35f

    val cells = min(7, 4 + i / 9)
    val size = cells * CELL + STREET
    private val hpMul = 1f + .34f * min(hard, 12f) + .085f * max(0f, hard - 12f)
    private val airQuality = .72f / (1f + .013f * hard)

    val things = ArrayList<Thing>()
    val actors = ArrayList<Actor>()
    val shots = ArrayList<Projectile>()
    val blocks = ArrayList<Block>()
    val marks = ArrayList<Mark>()
    val rings = ArrayList<Ring>()
    val particles = Array(260) { Particle() }
    val texts = Array(24) { FloatText() }
    val orbit = Array(30) { Orbiter() }
    private var pi = 0; private var ti = 0; private var oi = 0

    // Tornado
    var x = size / 2; var y = size - STREET / 2 - CELL
    var vx = 0f; var vy = 0f
    var jx = 0f; var jy = 0f
    var r = 0f
    val maxPuste = 100f + 16f * up(Up.PUSTE)
    var puste = maxPuste
    var kids = 0
    val cool = FloatArray(Up.entries.size) { 1.5f + it * .6f }

    // Stufe F1 bis F4, dazwischen darf man sich etwas aussuchen
    var stage = 1; private set
    var offer: List<Perk>? = null; private set
    // Kette und Maehlstrom
    var combo = 0; private set
    var comboLeft = 0f; private set
    var bestCombo = 0; private set
    var rage = 0f; private set
    var frenzy = 0f; private set
    var frenzies = 0; private set
    /** Zeitlupe in echten Sekunden, wird von aussen heruntergezaehlt. */
    var slow = 0f
    var flash = 0f
    var kick = 0f
    /** Laenge der Kette fuer den zweiten Ziegentaler. */
    val chainGoal = 20 + i * 2
    val bubbles = ArrayList<Bubble>()
    private var talk = 1.2f
    private var jurgen = 0
    private val told = ArrayDeque<String>()
    /** Keinen Spruch wiederholen, solange noch frische da sind. */
    private fun pick(l: List<String>): String { val s = l.filter { it !in told }.ifEmpty { l }.random(rnd); told += s; if (told.size > 40) told.removeFirst(); return s }
    /** Schlagzeile des Livetickers. */
    var headline = ""; private set
    var headAge = 99f; private set
    private var newsCount = seed and 0xFF
    /** Strichliste fuer Schadensmeldung und Ziegenwunsch. */
    val count = IntArray(Kind.entries.size)
    var taken = 0; private set
    var sitters = 0; private set
    var trucks = 0; private set
    var kidsFlown = 0; private set
    val wish = Wish.entries[(i * 3 + i / 5) % Wish.entries.size]
    val wishGoal = wish.want(i)
    val wishNow get() = when (wish) { Wish.CARS -> count[Kind.CAR.ordinal]; Wish.TREES -> count[Kind.TREE.ordinal]; Wish.PEOPLE -> taken; Wish.SITTERS -> sitters; Wish.RAGE -> frenzies }
    val sucked = ArrayList<Sucked>()
    val bolts = ArrayList<Bolt>()

    var phase = Phase.RUN; private set
    var time = 0f
    var started = false
    var shake = 0f
    var scrap = 0; private set
    private var total = 0
    private var broken = 0
    val target = min(.8f, .58f + i * .006f)
    val progress get() = if (total == 0) 0f else broken.toFloat() / total
    var peopleShocked = 0; private set
    var brains = 0; private set
    private var truckTimer = 0f
    val maxTrucks = if (i == 0) 0 else min(7, 1 + i / 5)

    init {
        build()
        r = radius()
    }

    private fun radius() = (33f + 3.6f * up(Up.GROESSE)) * (1f + .17f * (stage - 1)) * (if (frenzy > 0f) 1.22f else 1f)
    fun speed() = (165f + 13f * up(Up.TEMPO)) * (if (frenzy > 0f) 1.3f else 1f)

    // ---------------------------------------------------------------- Stadtplanung

    private fun add(k: Kind, px: Float, py: Float, w: Float, d: Float, h: Float) {
        things += Thing(k, px, py, w, d, h, rnd.nextInt(1000), hpMul)
        if (k != Kind.BENCH) total += k.value
    }

    private fun build() {
        val n = cells * cells
        val order = (0 until n).shuffled(rnd)
        val landmark = order[0]
        val parks = order.subList(1, 1 + max(2, n / 7)).toSet()
        val density = min(.75f, .12f + i * .02f)
        for (c in 0 until n) {
            val bx = STREET + (c % cells) * CELL
            val by = STREET + (c / cells) * CELL
            blocks += Block(bx, by, c in parks)
            when {
                c == landmark -> {
                    add(Kind.LANDMARK, bx + BLOCK / 2, by + BLOCK / 2, 120f, 90f, 190f)
                    for (k in 0 until 8) {
                        val a = k * PI.toFloat() / 4
                        add(Kind.TREE, bx + BLOCK / 2 + cos(a) * 112f, by + BLOCK / 2 + sin(a) * 112f, 16f, 10f, 34f)
                    }
                }
                c in parks -> {
                    repeat(9) { add(Kind.TREE, bx + rnd(18f, BLOCK - 18f), by + rnd(18f, BLOCK - 18f), 16f, 10f, 34f) }
                    repeat(3) { add(Kind.BENCH, bx + rnd(30f, BLOCK - 30f), by + rnd(30f, BLOCK - 30f), 20f, 8f, 9f) }
                    repeat(3) { spawn(Who.GOAT, bx + rnd(40f, BLOCK - 40f), by + rnd(40f, BLOCK - 40f)) }
                    repeat(4) { spawn(Who.KID, bx + rnd(40f, BLOCK - 40f), by + rnd(40f, BLOCK - 40f)) }
                }
                rnd.nextFloat() < density -> {
                    val towers = rnd.nextFloat() < density
                    for (gx in 0..1) for (gy in 0..1) {
                        val px = bx + BLOCK * (.26f + .48f * gx); val py = by + BLOCK * (.26f + .48f * gy)
                        if (towers && rnd.nextFloat() < .6f) add(Kind.TOWER, px, py, 74f, 60f, rnd(125f, 185f))
                        else add(Kind.BLOCK, px, py, 96f, 66f, rnd(58f, 88f))
                    }
                }
                else -> for (gx in 0..2) for (gy in 0..1) {
                    val px = bx + BLOCK * (.18f + .32f * gx); val py = by + BLOCK * (.26f + .48f * gy)
                    if (rnd.nextFloat() < .86f) add(Kind.HOUSE, px, py, 60f, 48f, rnd(30f, 40f))
                    else add(Kind.TREE, px, py, 16f, 10f, 34f)
                }
            }
        }
        repeat(cells * 5) {
            val lane = rnd.nextInt(cells + 1) * CELL + STREET / 2 + if (rnd.nextBoolean()) 14f else -14f
            val along = rnd(40f, size - 40f)
            if (rnd.nextBoolean()) add(Kind.CAR, lane, along, 20f, 36f, 13f) else add(Kind.CAR, along, lane, 38f, 20f, 13f)
        }
        repeat(14 + cells * 5) { spawn(Who.PERSON, rnd(30f, size - 30f), streetPos()) }
        repeat(3 + cells) { spawn(Who.KID, rnd(30f, size - 30f), streetPos()) }
        repeat(2) { spawn(Who.GOAT, rnd(30f, size - 30f), streetPos()) }
        repeat(min(maxTrucks, 1 + i / 8)) { spawnTruck() }
    }

    private fun rnd(a: Float, b: Float) = a + rnd.nextFloat() * (b - a)
    private fun streetPos() = rnd.nextInt(cells + 1) * CELL + STREET / 2 + rnd(-20f, 20f)
    private fun spawn(w: Who, px: Float, py: Float) = Actor(w, px, py, rnd.nextInt(1000)).also {
        it.timer = rnd(0f, 2f); actors += it
    }

    private fun spawnTruck() {
        val lane = rnd.nextInt(cells + 1) * CELL + STREET / 2
        val a = spawn(Who.TRUCK, lane, if (y > size / 2) STREET / 2 else size - STREET / 2)
        a.hp = 45f * hpMul
        a.timer = rnd(1.5f, 3f)
    }

    // ---------------------------------------------------------------- Ablauf

    fun update(dt: Float) {
        time += dt
        shake = max(0f, shake - dt * 14f)
        updateVisuals(dt)
        if (phase != Phase.RUN || offer != null) return
        if (jx != 0f || jy != 0f) started = true

        val sp = speed()
        val k = min(1f, dt * 6f)
        vx += (jx * sp - vx) * k; vy += (jy * sp - vy) * k
        x = (x + vx * dt).coerceIn(0f, size); y = (y + vy * dt).coerceIn(0f, size)
        r += (radius() - r) * min(1f, dt * 2f)

        if (started) {
            if (frenzy > 0f) {
                frenzy -= dt
                if (rnd.nextFloat() < dt * 2.2f) nearestThing(r * .6f, 330f, rnd.nextInt(3))?.let { strike(it) }
            } else puste -= (if (i == 0) 1.05f else DRAIN) * (3.7f + .08f * hard) * dt
            if (combo > 0) { comboLeft -= dt; if (comboLeft <= 0f) combo = 0 }
            grind(dt)
            weapons(dt)
        }
        updateActors(dt)
        chatter(dt)
        updateShots(dt)

        if (progress < target && stage < 4 && progress / target >= STAGES[stage]) stageUp()
        if (progress >= target) end(Phase.WON) else if (puste <= 0f) { puste = 0f; end(Phase.LOST) }
    }

    private fun news(n: News, urgent: Boolean = false) {
        if (headAge < (if (urgent) 1.6f else 5.5f)) return
        headline = Jokes.line(n, newsCount++); headAge = 0f
        fx.sound(Sfx.NEWS, .3f)
    }

    /** Wer gerade was zu sagen hat. */
    private fun chatter(dt: Float) {
        if (time in .5f..1f && headline.isEmpty()) news(News.START)
        if (headAge > 11f) news(News.IDLE)
        if (started && frenzy <= 0f && puste < maxPuste * .25f) news(News.LOW)
        talk -= dt
        if (talk > 0f || bubbles.size >= 3) return
        val near = actors.filter { a -> !a.gone && hypot(a.x - x, a.y - y) in r * 1.5f..340f && bubbles.none { it.who === a } }
        val a = near.randomOrNull(rnd) ?: return
        val text = when (a.who) {
            Who.PERSON -> if (a.frozen > 0f) "…" else if (jurgen == 1) Jokes.jurgen else if (level.region.theme == Theme.ICE) pick(Jokes.penguin) else if (a.panic) pick(Jokes.panic) else return
            Who.KID -> pick(Jokes.kid)
            Who.GOAT -> if (a.laugh > 0f) return else pick(Jokes.goat)
            Who.SITTER -> pick(Jokes.sitter)
            Who.TRUCK -> pick(Jokes.truck)
        }
        if (text.contains("Jürgen!")) jurgen = 1 else if (jurgen == 1) jurgen = 2
        bubbles += Bubble(a, text)
        talk = rnd(.9f, 2.1f)
        if (a.who == Who.PERSON && a.panic && rnd.nextFloat() < .4f) fx.sound(if (rnd.nextBoolean()) Sfx.SCREAM else Sfx.SCREAM2, .35f, rnd(.85f, 1.35f))
    }

    private fun stageUp() {
        stage++
        kick = 1f; flash = .7f; shake = max(shake, 7f)
        fx.sound(Sfx.STAGE); fx.buzz(70)
        val pool = Perk.entries.filter { it.up == null || lv[it.up.ordinal] < Up.MAX + 4 }.shuffled(rnd)
        // Erst etwas Neues und Absurdes, dann der Rest
        val fresh = pool.filter { it.up != null && it.up.absurd }.minByOrNull { lv[it.up!!.ordinal] }
        offer = (listOfNotNull(fresh) + pool.filter { it != fresh }).take(3).shuffled(rnd)
    }

    fun choose(p: Perk) {
        if (offer?.contains(p) != true) return
        when (p) { Perk.HAIE -> news(News.SHARK, true); Perk.TINTE -> news(News.SQUID, true); Perk.DIXI -> news(News.DIXI, true); Perk.ZIEGEN -> news(News.GOATS, true); else -> {} }
        offer = null
        when {
            p.up != null -> { lv[p.up.ordinal] += 2; cool[p.up.ordinal] = .3f; if (p == Perk.KINDER) kids = max(kids, 4) }
            p == Perk.LUFT -> puste = maxPuste
            else -> repeat(12) {
                val a = it * .5236f; val d = 90f + rnd(0f, 190f)
                lob(Shot.GOAT, x + cos(a) * d, y + sin(a) * d, .7f + it * .09f)
            }
        }
        kick = .6f
    }

    private fun strike(th: Thing) {
        bolts += Bolt(th.x, th.y, rnd.nextInt(1000))
        flash = max(flash, .45f)
        damage(th, 60f * (1f + .34f * up(Up.GROESSE)))
        fx.sound(Sfx.THUNDER, .6f)
    }

    /** Jeder Abriss verlaengert die Kette und fuellt den Maehlstrom. */
    private fun chain(th: Thing) {
        combo++
        comboLeft = CHAIN_TIME
        bestCombo = max(bestCombo, combo)
        fx.sound(Sfx.PLING, .35f, min(2f, .8f + combo * .035f))
        if (combo % 10 == 0) { news(News.CHAIN); scrap += combo / 2; say("${combo}ER-KETTE!", x, y - r * 3.9f, YELLOW, true) }
        if (frenzy > 0f || phase != Phase.RUN) return
        rage += th.kind.value / (total * target * .4f)
        if (rage >= 1f) {
            rage = 0f; frenzy = 6f; frenzies++
            flash = 1f; kick = 1f; shake = max(shake, 9f)
            say("MÄHLSTROM!", x, y - r * 4.2f, 0xFFD9A8FF.toInt(), true)
            fx.sound(Sfx.RAGE); fx.buzz(160); news(News.RAGE, true)
        }
    }

    private fun end(p: Phase) {
        phase = p
        jx = 0f; jy = 0f
        if (p == Phase.WON) { scrap += 25 + i * 6; slow = .7f; flash = 1f; kick = 1f; shake = max(shake, 12f); fx.sound(Sfx.THUNDER) }
    }

    /** Spaetere Orte haben mehr, aber muffigere Luft. */
    private fun breathe(v: Float) { puste = min(maxPuste, puste + v * airQuality) }

    private fun grind(dt: Float) {
        val dps = 46f * (1f + .34f * up(Up.GROESSE)) * (1f + .17f * (stage - 1)) * (if (frenzy > 0f) 2.2f else 1f) * dt
        for (n in things.indices) {
            val th = things[n]
            if (th.alive && abs(th.x - x) < 200f && abs(th.y - y) < 200f && th.dist(x, y) < r) damage(th, dps)
        }
    }

    fun damage(th: Thing, amount: Float) {
        if (!th.alive) return
        th.hp -= amount
        th.hurt = .15f
        if (rnd.nextFloat() < .12f) bit(Bit.CHUNK, th.x + rnd(-th.w, th.w) / 2, th.y + th.d / 2, rnd(0f, th.h), wall(th), 3.5f)
        if (!th.alive) collapse(th)
    }

    private fun wall(th: Thing) = level.region.theme.walls[th.variant % level.region.theme.walls.size]

    private fun collapse(th: Thing) {
        val near = hypot(th.x - x, th.y - y) < 420f
        if (th.kind != Kind.BENCH) { broken += th.kind.value; chain(th) }
        scrap += th.kind.value
        count[th.kind.ordinal]++
        breathe(when (th.kind) {
            Kind.BENCH -> .2f; Kind.TREE -> .5f; Kind.CAR -> 1.4f; Kind.HOUSE -> 3.4f
            Kind.BLOCK -> 6.5f; Kind.TOWER -> 11f; Kind.LANDMARK -> 28f
        })
        val big = th.kind >= Kind.HOUSE
        when (th.kind) {
            Kind.TREE -> suck(th.x, th.y, Junk.TREE, 0xFF5E8C3A.toInt())
            Kind.CAR -> { suck(th.x, th.y, Junk.CAR, carColor(th.variant)); news(News.CAR) }
            Kind.BENCH -> suck(th.x, th.y, Junk.PLANK, 0xFF8A5A3A.toInt())
            else -> { news(if (th.kind == Kind.LANDMARK) News.LANDMARK else News.HOUSE, th.kind == Kind.LANDMARK)
                suck(th.x - 14f, th.y, Junk.entries[Junk.SOFA.ordinal + th.variant % 4], WHITE)
                suck(th.x, th.y - th.h, Junk.ROOF, level.region.theme.roofs[th.variant % 3]); suck(th.x, th.y, Junk.PLANK, wall(th)); suck(th.x + th.w * .3f, th.y - th.h * .5f, Junk.PLANK, wall(th)) }
        }
        val n = when (th.kind) { Kind.LANDMARK -> 40; Kind.TOWER -> 20; Kind.BLOCK -> 14; Kind.HOUSE -> 9; else -> 4 }
        repeat(n) {
            bit(Bit.CHUNK, th.x + rnd(-th.w, th.w) / 2, th.y + rnd(-th.d, th.d) / 2, rnd(0f, th.h), wall(th), rnd(3f, 8f))
            if (it % 3 == 0) bit(Bit.DUST, th.x + rnd(-th.w, th.w) / 2, th.y + th.d / 2, rnd(0f, 20f), 0xFFE9DEC9.toInt(), rnd(12f, 24f))
        }
        // Das Haus ist weg, die Sitzung nicht
        if ((th.kind == Kind.HOUSE || th.kind == Kind.BLOCK) && th.variant % 7 == 0) {
            val s = spawn(Who.SITTER, th.x, th.y + 6f)
            bubbles += Bubble(s, Jokes.sitter[th.variant % Jokes.sitter.size]); news(News.SITTER, true)
            fx.sound(Sfx.FLUSH, .6f)
        }
        if (big) {
            marks += Mark(th.x, th.y, th.w, th.d, wall(th), false)
            repeat(if (th.kind == Kind.HOUSE) 1 else 2) {
                if (actors.count { a -> a.who == Who.PERSON } < MAX_PEOPLE) spawn(Who.PERSON, th.x + rnd(-20f, 20f), th.y + th.d / 2 + 6f).panic = true
            }
        }
        if (near) {
            fx.sound(if (big) Sfx.CRUNCH else Sfx.SMALL, if (big) .8f else .45f)
            if (th.kind >= Kind.BLOCK) { shake = max(shake, if (th.kind == Kind.LANDMARK) 12f else 4f); fx.buzz(if (th.kind == Kind.LANDMARK) 120 else 25) }
        }
        if (th.kind == Kind.LANDMARK) { say("WAHRZEICHEN WEG!", th.x, th.y - 60f, YELLOW, true); slow = .45f; kick = 1f; flash = .8f }
    }

    fun carColor(v: Int) = CARS[v % CARS.size]
    private val CARS = intArrayOf(0xFFD8222A.toInt(), 0xFF2F6E8E.toInt(), 0xFFF2EFE8.toInt(), 0xFFFFC91F.toInt(), 0xFF46424F.toInt())

    // ---------------------------------------------------------------- Absurde Waffen

    private fun ready(u: Up, dt: Float, every: Float): Boolean {
        if (up(u) == 0) return false
        val n = u.ordinal
        cool[n] -= dt
        if (cool[n] > 0f) return false
        cool[n] = max(.9f, every)
        return true
    }

    private fun weapons(dt: Float) {
        val lk = up(Up.KINDER); val lr = up(Up.REIFEN); val lh = up(Up.HAIE); val lt = up(Up.TINTE); val ld = up(Up.DIXI)
        if (lk > 0 && (kids > 0 || cool[Up.KINDER.ordinal] > 0f) && ready(Up.KINDER, dt, 4.2f - .25f * lk)) {
            repeat(min(kids, 1 + lk / 3)) {
                kids--
                val p = nearestPerson(r + 40f, 420f)
                val a = rnd(0f, 6.28f)
                lob(Shot.KID, p?.x ?: (x + cos(a) * 190f), p?.y ?: (y + sin(a) * 190f), .9f)
            }
            fx.sound(Sfx.KIDS)
        }
        if (ready(Up.REIFEN, dt, 4.4f - .28f * lr)) {
            repeat(1 + lr / 2) {
                val p = if (it % 2 == 0) nearestPerson(0f, 500f) else null
                val a = if (p != null) atan2(p.y - y, p.x - x) else rnd(0f, 6.28f)
                shots += Projectile(Shot.TIRE, x + cos(a) * r, y + sin(a) * r).also { s ->
                    s.vx = cos(a) * 290f; s.vy = sin(a) * 290f; s.flight = 3.2f; s.hits = 3 + lr
                }
            }
            fx.sound(Sfx.TIRE)
        }
        if (ready(Up.HAIE, dt, 5f - .3f * lh)) repeat(1 + lh / 3) {
            nearestThing(r + 5f, 480f, it)?.let { th ->
                shots += Projectile(Shot.SHARK, x, y).also { s -> s.target = th; s.z = r * 2.2f; s.flight = 6f }
            }
        }
        if (ready(Up.TINTE, dt, 8.6f - .5f * lt)) nearestThing(r, 460f, 0)?.let { lob(Shot.SQUID, it.x, it.y + it.d / 2 + 8f, .8f) }
        if (ready(Up.DIXI, dt, 6.4f - .36f * ld)) nearestThing(r, 460f, 1)?.let { lob(Shot.DIXI, it.x, it.y, 1f) }
    }

    private fun lob(t: Shot, tx: Float, ty: Float, flight: Float) {
        shots += Projectile(t, x, y).also {
            it.sx = x; it.sy = y; it.tx = tx.coerceIn(0f, size); it.ty = ty.coerceIn(0f, size); it.flight = flight; it.z = r * 2
        }
    }

    private fun nearestPerson(from: Float, to: Float): Actor? {
        var best: Actor? = null; var bd = to
        for (a in actors) if (a.who == Who.PERSON && !a.gone && a.frozen <= 0f) {
            val d = hypot(a.x - x, a.y - y)
            if (d in from..bd) { bd = d; best = a }
        }
        return best
    }

    private fun nearestThing(from: Float, to: Float, skip: Int): Thing? {
        var left = skip
        var min = from
        var best: Thing?
        do {
            best = null; var bd = to
            for (th in things) if (th.alive && th.kind >= Kind.HOUSE) {
                val d = th.dist(x, y)
                if (d > min && d < bd) { bd = d; best = th }
            }
            min = bd
        } while (left-- > 0 && best != null)
        return best
    }

    private fun blast(px: Float, py: Float, rad: Float, dmg: Float) {
        for (n in things.indices) { val th = things[n]; if (th.alive && th.dist(px, py) < rad) damage(th, dmg) }
        for (a in actors) if (a.who == Who.TRUCK && !a.gone && hypot(a.x - px, a.y - py) < rad) hitTruck(a, dmg)
    }

    private fun hitTruck(a: Actor, dmg: Float) {
        a.hp -= dmg
        if (a.hp > 0f || a.gone) return
        a.gone = true
        scrap += 12
        trucks++; news(News.TRUCK)
        breathe(10f)
        orbiter(Junk.CAR, 0xFFE8832A.toInt())
        repeat(10) { bit(Bit.CHUNK, a.x, a.y, 10f, 0xFFE8832A.toInt(), 5f) }
        say("VORHERSAGE: FALSCH", a.x, a.y - 30f, WHITE, false)
        fx.sound(Sfx.CRUNCH, .8f)
    }

    /** Ein Kind landet: Menschen erstarren, Ziegen finden es grossartig. */
    private fun shock(px: Float, py: Float) {
        val l = up(Up.KINDER)
        val rad = 95f + 14f * l
        rings += Ring(px, py, rad)
        var goats = 0
        for (a in actors) {
            if (a.gone || hypot(a.x - px, a.y - py) > (if (a.who == Who.GOAT) rad * 2.2f else rad)) continue
            when (a.who) {
                Who.PERSON -> { if (a.frozen <= 0f) peopleShocked++; a.frozen = 3f + .4f * l }
                Who.TRUCK -> a.frozen = 3f + .4f * l
                Who.GOAT -> if (a.laugh <= 0f) {
                    a.laugh = 2.4f; goats++
                    breathe(4f + .4f * l)
                    say("MÄHÄHÄHÄ", a.x, a.y - 34f, WHITE, false)
                }
                Who.KID, Who.SITTER -> {}
            }
        }
        fx.sound(Sfx.FREEZE, .6f)
        kidsFlown++
        news(if (goats > 0) News.GOATS else News.KIDS)
        if (goats > 0) fx.sound(if (rnd.nextBoolean()) Sfx.GOAT_SHORT else Sfx.GOAT_SHORT2)
    }

    private fun popBrain(a: Actor) {
        a.gone = true
        brains++
        news(News.BRAIN)
        scrap += if (a.frozen > 0f) 6 else 3
        breathe(1.2f)
        repeat(12) { bit(Bit.BRAIN, a.x, a.y, 20f, PINK, rnd(3f, 6f)) }
        say("PLOPP", a.x, a.y - 30f, PINK, false)
        fx.sound(Sfx.BRAIN, .9f)
        fx.buzz(15)
    }

    // ---------------------------------------------------------------- Bewohner

    private fun updateActors(dt: Float) {
        truckTimer += dt
        if (truckTimer > 14f && maxTrucks > 0) {
            truckTimer = 0f
            if (actors.count { it.who == Who.TRUCK } < maxTrucks) spawnTruck()
        }
        for (n in actors.indices) {
            val a = actors[n]
            if (a.gone) continue
            val dx = a.x - x; val dy = a.y - y
            val d = max(1f, hypot(dx, dy))
            a.laugh = max(0f, a.laugh - dt)
            a.inked = max(0f, a.inked - dt)
            if (a.frozen > 0f) a.frozen -= dt
            val still = a.frozen > 0f
            a.timer -= dt
            when (a.who) {
                Who.PERSON -> {
                    if (started && d < r * .75f) {
                        a.gone = true
                        taken++
                        scrap += if (still) 2 else 1
                        breathe(.6f)
                        suck(a.x, a.y, Junk.PERSON, shirt(a.variant))
                        continue
                    }
                    a.panic = started && d < r + 150f
                    if (still) { a.vx = 0f; a.vy = 0f }
                    else if (a.panic) { a.vx = dx / d * 88f; a.vy = dy / d * 88f }
                    else if (a.timer <= 0f) stroll(a, 26f)
                }
                Who.KID -> {
                    // Kinder rennen hin statt weg. Ohne Upgrade duerfen sie nur zuschauen.
                    if (started && d < r * .8f && up(Up.KINDER) > 0) {
                        a.gone = true
                        kids++
                        suck(a.x, a.y, Junk.KID, shirt(a.variant))
                        continue
                    }
                    if (d < 260f && (up(Up.KINDER) > 0 || d > r + 14f)) { a.vx = -dx / d * 66f; a.vy = -dy / d * 66f }
                    else if (d <= r + 14f) { a.vx = dx / d * 40f; a.vy = dy / d * 40f }
                    else if (a.timer <= 0f) stroll(a, 40f)
                }
                // Bleibt sitzen, bis der Sturm noch einmal vorbeikommt
                Who.SITTER -> if (started && a.timer < -.8f && d < r * .8f) {
                    a.gone = true
                    sitters++; scrap += 10; breathe(3f)
                    suck(a.x, a.y, Junk.SITTER, WHITE)
                    say("FRECHHEIT!", a.x, a.y - 30f, WHITE, false)
                    fx.sound(Sfx.FLUSH, .8f, 1.2f)
                    continue
                }
                Who.GOAT -> if (a.laugh > 0f) { a.vx = 0f; a.vy = 0f } else if (a.timer <= 0f) stroll(a, 14f)
                Who.TRUCK -> {
                    val off = still || a.inked > 0f
                    if (started && d < r) hitTruck(a, 60f * (1f + .34f * up(Up.GROESSE)) * dt)
                    if (a.gone) continue
                    val want = if (off) 0f else if (d > 260f) -92f else if (d < 190f) 70f else 0f
                    a.vx = dx / d * want; a.vy = dy / d * want
                    if (!off && started && d < 380f && a.timer <= 0f) {
                        a.timer = max(1.5f, 3f - i * .03f)
                        shots += Projectile(Shot.GUST, a.x, a.y).also { s -> s.vx = -dx / d * 235f; s.vy = -dy / d * 235f; s.flight = 2.4f; s.z = 14f }
                        if (d < 340f) fx.sound(Sfx.GUST, .5f)
                    }
                    a.face = if (dx > 0) -1f else 1f
                }
            }
            a.x = (a.x + a.vx * dt).coerceIn(4f, size - 4f); a.y = (a.y + a.vy * dt).coerceIn(4f, size - 4f)
            if (a.who != Who.TRUCK && abs(a.vx) > 2f) a.face = if (a.vx > 0) 1f else -1f
        }
        actors.removeAll { it.gone }
    }

    fun shirt(v: Int) = SHIRTS[v % SHIRTS.size]
    private val SHIRTS = intArrayOf(0xFFD8222A.toInt(), 0xFF2F6E8E.toInt(), 0xFFE8832A.toInt(), 0xFF6C4A8C.toInt(), 0xFF2E8B63.toInt(), 0xFFF2EFE8.toInt())

    private fun stroll(a: Actor, sp: Float) {
        a.timer = rnd(1f, 3f)
        val ang = rnd(0f, 6.28f)
        val s = if (rnd.nextFloat() < .4f) 0f else sp
        a.vx = cos(ang) * s; a.vy = sin(ang) * s
    }

    // ---------------------------------------------------------------- Geschosse

    private fun updateShots(dt: Float) {
        for (n in shots.indices) {
            val s = shots[n]
            s.age += dt
            when (s.type) {
                Shot.TIRE -> {
                    s.x += s.vx * dt; s.y += s.vy * dt
                    s.z = abs(sin(s.age * 9f)) * 10f
                    if (s.x < 0f || s.x > size) s.vx = -s.vx
                    if (s.y < 0f || s.y > size) s.vy = -s.vy
                    for (a in actors) if (!a.gone) {
                        val d = hypot(a.x - s.x, a.y - s.y)
                        if (a.who == Who.PERSON && d < 20f) { popBrain(a); s.hits-- }
                        else if (a.who == Who.TRUCK && d < 26f) { hitTruck(a, 20f + 8f * up(Up.REIFEN)); s.vx = -s.vx; s.vy = -s.vy; s.hits-- }
                    }
                    for (th in things) if (th.alive && th.kind != Kind.BENCH && th.dist(s.x, s.y) < 9f) {
                        damage(th, 12f + 8f * up(Up.REIFEN))
                        if (th.alive) {
                            // An der naeheren Kante abprallen
                            if (abs(s.x - th.x) / th.w > abs(s.y - th.y) / th.d) s.vx = abs(s.vx) * if (s.x > th.x) 1 else -1
                            else s.vy = abs(s.vy) * if (s.y > th.y) 1 else -1
                            s.hits--
                        }
                        break
                    }
                    if (s.hits <= 0 || s.age > s.flight) s.gone = true
                }
                Shot.SHARK -> shark(s, dt)
                Shot.GUST -> {
                    s.x += s.vx * dt; s.y += s.vy * dt
                    if (s.age > s.flight) s.gone = true
                    else if (hypot(s.x - x, s.y - y) < r * .7f) {
                        s.gone = true
                        puste -= 5f + .12f * hard
                        vx += s.vx * .8f; vy += s.vy * .8f
                        shake = max(shake, 3f)
                        say("KALTE LUFT!", x, y - r * 3.4f, 0xFFBFE6F5.toInt(), false)
                        fx.buzz(30)
                    }
                }
                Shot.KID, Shot.DIXI, Shot.SQUID, Shot.GOAT -> if (!s.landed) {
                    val u = min(1f, s.age / s.flight)
                    s.x = s.sx + (s.tx - s.sx) * u; s.y = s.sy + (s.ty - s.sy) * u
                    s.z = (1 - u) * r * 2 + 4f * 95f * u * (1 - u)
                    if (u >= 1f) { s.landed = true; s.age = 0f; s.z = 0f; land(s) }
                } else if (s.type == Shot.SQUID) {
                    val l = up(Up.TINTE)
                    if ((s.age * 3).toInt() != s.hits) {
                        s.hits = (s.age * 3).toInt()
                        blast(s.x, s.y, 72f + 6f * l, (30f + 15f * l) / 3f)
                        for (a in actors) if (a.who == Who.TRUCK && hypot(a.x - s.x, a.y - s.y) < 170f) a.inked = 3f
                        if (s.hits % 2 == 0 && hypot(s.x - x, s.y - y) < 400f) fx.sound(Sfx.SQUID, .5f)
                    }
                    if (s.age > 3.6f) s.gone = true
                } else s.gone = true
            }
        }
        shots.removeAll { it.gone }
    }

    private fun land(s: Projectile) {
        when (s.type) {
            Shot.KID -> {
                shock(s.x, s.y)
                spawn(Who.KID, s.x, s.y)
                say("NOCHMAL!", s.x, s.y - 26f, YELLOW, false)
            }
            Shot.GOAT -> {
                blast(s.x, s.y, 62f, 45f * hpMul)
                spawn(Who.GOAT, s.x, s.y).laugh = 2.6f
                breathe(3f)
                repeat(5) { bit(Bit.DUST, s.x, s.y, 4f, 0xFFE9DEC9.toInt(), rnd(12f, 22f)) }
                say("MÄH!", s.x, s.y - 34f, WHITE, false)
                fx.sound(Sfx.GOAT_SHORT, .8f, rnd(.85f, 1.3f)); shake = max(shake, 5f)
            }
            Shot.DIXI -> {
                val l = up(Up.DIXI)
                blast(s.x, s.y, 66f + 5f * l, 34f + 21f * l)
                marks += Mark(s.x, s.y, 100f, 62f, 0xFF3FA7D6.toInt(), true)
                repeat(22) { bit(Bit.SPLASH, s.x, s.y, 8f, 0xFF3FA7D6.toInt(), rnd(3f, 8f)) }
                say("BESETZT!", s.x, s.y - 40f, WHITE, false)
                fx.sound(Sfx.SPLASH)
                shake = max(shake, 4f)
            }
            else -> {
                repeat(14) { bit(Bit.INK, s.x, s.y, 8f, 0xFF2A2140.toInt(), rnd(4f, 8f)) }
                marks += Mark(s.x, s.y, 110f, 66f, 0xFF2A2140.toInt(), true)
                fx.sound(Sfx.SQUID)
            }
        }
    }

    private fun shark(s: Projectile, dt: Float) {
        var th = s.target
        if (th == null || !th.alive) {
            th = null
            var bd = 330f
            for (o in things) if (o.alive && o.kind >= Kind.HOUSE) { val d = o.dist(s.x, s.y); if (d < bd) { bd = d; th = o } }
            s.target = th
            if (th == null) { s.gone = true; return }
        }
        val dx = th.x - s.x; val dy = th.y + th.d / 2 - s.y
        val d = max(1f, hypot(dx, dy))
        s.vx = dx / d * 330f; s.vy = dy / d * 330f
        if (d > 14f) { s.x += s.vx * dt; s.y += s.vy * dt; s.z += (th.h * .5f - s.z) * min(1f, dt * 4f) }
        else {
            s.tx -= dt
            if (s.tx <= 0f) {
                s.tx = .32f
                s.hits++
                damage(th, 20f + 13f * up(Up.HAIE))
                if (hypot(s.x - x, s.y - y) < 420f) fx.sound(Sfx.CHOMP, .7f)
                repeat(4) { bit(Bit.SPARK, s.x, s.y, s.z, WHITE, 3f) }
            }
        }
        if (s.hits >= 4 || s.age > s.flight) s.gone = true
    }

    // ---------------------------------------------------------------- Deko

    fun say(t: String, px: Float, py: Float, c: Int, big: Boolean) {
        // Zwei Ausrufe gleichzeitig: der neue rueckt nach oben
        val busy = big && texts.any { it.big && it.life > .5f }
        val f = texts[ti++ % texts.size]
        f.text = t; f.x = px; f.y = if (busy) py - 46f else py; f.life = 1.3f; f.color = c; f.big = big
    }

    private fun suck(px: Float, py: Float, t: Junk, c: Int) {
        if (hypot(px - x, py - y) < 260f && sucked.size < 40) sucked += Sucked(px, py, t, c)
        orbiter(t, c)
    }

    private fun orbiter(t: Junk, c: Int) {
        val o = orbit[oi++ % orbit.size]
        o.type = t; o.ang = rnd(0f, 6.28f); o.h = rnd(.15f, 1f); o.life = rnd(3f, 6f); o.color = c; o.spin = rnd(0f, 360f)
    }

    private fun bit(t: Bit, px: Float, py: Float, pz: Float, c: Int, s: Float) {
        val p = particles[pi++ % particles.size]
        p.type = t; p.x = px; p.y = py; p.z = pz; p.color = c; p.size = s
        val a = rnd(0f, 6.28f); val v = if (t == Bit.DUST) rnd(10f, 40f) else rnd(30f, 150f)
        p.vx = cos(a) * v; p.vy = sin(a) * v * .6f; p.vz = if (t == Bit.DUST) rnd(10f, 30f) else rnd(80f, 230f)
        p.max = if (t == Bit.DUST) .9f else rnd(.6f, 1.2f); p.life = p.max
    }

    private fun updateVisuals(dt: Float) {
        for (p in particles) if (p.life > 0f) {
            p.life -= dt
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
            if (p.type != Bit.DUST) { p.vz -= 520f * dt; if (p.z < 0f) { p.z = 0f; p.vz = 0f; p.vx *= .8f; p.vy *= .8f } }
        }
        for (f in texts) if (f.life > 0f) { f.life -= dt; f.y -= 26f * dt }
        for (o in orbit) if (o.life > 0f) { o.life -= dt; o.ang += dt * (7f - 3f * o.h); o.spin += dt * 300f }
        for (th in things) { if (th.hurt > 0f) th.hurt -= dt; if (!th.alive && th.fall < 1f) th.fall += dt * if (th.kind == Kind.LANDMARK) .9f else 2.4f }
        for (g in sucked) g.age += dt * 1.7f
        sucked.removeAll { it.age >= 1f }
        for (g in bolts) g.age += dt
        bolts.removeAll { it.age > .28f }
        flash = max(0f, flash - dt * 2.6f)
        headAge += dt
        for (b in bubbles) b.age += dt
        bubbles.removeAll { it.age > 2.4f || it.who.gone }
        kick = max(0f, kick - dt * 2.4f)
        for (g in rings) g.age += dt
        rings.removeAll { it.age > .7f }
    }
}
