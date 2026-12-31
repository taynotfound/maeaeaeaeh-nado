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

enum class Sfx { GOAT_LAUGH, GOAT_SHORT, GOAT_SHORT2, SPLAT, FLY, BRAIN, CRUNCH, SMALL, CHOMP, SQUID, KIDS, FREEZE, SPLASH, TIRE, GUST, CLICK, NOPE, BUY, THUNDER, STAGE, PLING, RAGE, SCREAM, SCREAM2, FLUSH, NEWS,
    MOO, MOO2, OMA, BONK, TUBA, FART, FART2, BURP, BOING, HONK, ALARM, DISCO, KACHING, BOSS, BOSS_HIT, BOSS_DEAD, DUCK, NOOT, TROMBONE, SLIDE, CROWD, DRUM, HICCUP, BLUBB, SHEEP, BELL,
    ZAP, HISS, BOOM, ZOMBIE, SQUIRREL, DEMON, COUGH, DNA, TAPE,
    LAMA, NEEDLE, HORN, HOWL, DOOM, HAMMER, GLITTER, CREEP, MUSICBOX, GIGGLE, POP, FLIP }

/** Alles, was die Simulation nach aussen meldet. */
interface Fx {
    fun sound(s: Sfx, vol: Float = 1f, rate: Float = 1f)
    fun buzz(ms: Long)
}

/** Gemeinsame Basis fuer alles, was nach Tiefe sortiert gezeichnet wird. */
abstract class Ent(@JvmField var x: Float, @JvmField var y: Float) {
    open val sortY: Float get() = y
}

/** people: gemeldete Bewohner. */
enum class Kind(val hp: Float, val value: Int, val people: Int = 0) {
    BENCH(1f, 1), TREE(5f, 1), CAR(12f, 2),
    MAST(9f, 2), HYDRANT(6f, 1), GASKASTEN(7f, 1), KRAFTWERK(90f, 14), WASSERTURM(80f, 12), GASTANK(70f, 12),
    /** Sandsaecke der Gegenwehr; Karussell, Bude, Zelt, Zoohaus oder Stall. */
    WALL(16f, 1), BUDE(26f, 5, 3),
    HOUSE(34f, 5, 5), BLOCK(80f, 11, 14), TOWER(150f, 22, 30), LANDMARK(330f, 70, 24);
}

/** Gebaeude und Zeug. x/y ist die Mitte der Grundflaeche w*d, h die Hoehe. */
class Thing(val kind: Kind, x: Float, y: Float, val w: Float, val d: Float, var h: Float, val variant: Int, hpMul: Float) : Ent(x, y) {
    val maxHp = kind.hp * hpMul
    var hp = maxHp
    var hurt = 0f
    var people = kind.people
    var sick = false
    var fever = 0f
    /** Brenndauer, 0 = brennt nicht. */
    var fire = 0f
    var fireBy = Side.STURM
    /** BUDE: 0 Karussell, 1 Bude, 2 Zelt, 3 Zoohaus, 4 Stall. */
    var look = 0
    /** Von einem Reichen gekauft. */
    var owned = false
    var rent = 0f
    /** Ausbaustufe: Zelt, Huette, Haus, Villa. */
    var tier = 2
    /** Baufortschritt, 1 = steht. */
    var site = 1f
    /** Vorrat in Sekunden, Geschirr, und ob das Haus vom Stadtrat veredelt wurde. */
    var food = 0f; var pots = false; var fancy = false
    /** Wie gut der Stadtrat das Haus versorgt. */
    var served = 0f
    /** Leergefressen, aber die Mauern stehen noch. */
    var hollow = false
    fun revive() { hp = maxHp; fall = 0f }
    /** Laeuft nach dem Ende von 0 bis 1, solange das Haus in sich zusammensackt. */
    var fall = 0f
    val alive get() = hp > 0f
    override val sortY get() = y + d / 2
    fun dist(px: Float, py: Float) = hypot(max(0f, abs(px - x) - w / 2), max(0f, abs(py - y) - d / 2))
}

/** side: fuer wen die Figur arbeitet. human: zaehlt zur Bevoelkerung. */
enum class Who(val side: Side? = null, val human: Boolean = false) {
    PERSON(human = true), KID, GOAT, TRUCK, SITTER(human = true), BOSS, ZOMBIE(Side.ZOMBIES), HOERNCHEN(Side.HOERNCHEN), ZHOERNCHEN(Side.ZOMBIES), DAEMON(Side.ZIEGE), SCHURKE,
    LAMA(Side.LAMAS), RATTE(Side.RATTEN), VIRUS(Side.VIREN), PILLE(Side.DROGEN), WOLF(Side.WERWOLF), VAMP(Side.VAMPIR), REICHER(Side.REICHE),
    /** Aufgehetzter Nachbar, loot ist die Partei, high die Rauferei. */
    SOLDAT(Side.KRIEG, true), WACHE(human = true), TIER,
    /** Laufbursche des Stadtrats, loot = Job. */
    BUERGER(human = true), TORNADO(Side.TORNADO), DOOM(Side.APOKALYPSE),
    /** Rotzilla. loot 1 ist ein kleiner Ableger. */
    SCHLEIM(Side.SEUCHE),
    /** Kommt aus dem Hoellentor. */
    TEUFEL(Side.ZIEGE),
    /** Hetzt mit der Fluestertuete Nachbarn aufeinander, loot = Partei. */
    STREITHAHN(Side.KRIEG),
    /** Freiwillige, bringen Leute in den Keller. */
    FEUERWEHR(Side.MENSCHEN);
    /** Fussvolk, das der Sturm einfach frisst. */
    val prey get() = this == ZOMBIE || this == HOERNCHEN || this == ZHOERNCHEN || this in LAMA..REICHER || this == TEUFEL || this == STREITHAHN || this == FEUERWEHR
}

class Actor(val who: Who, x: Float, y: Float, val variant: Int) : Ent(x, y) {
    var vx = 0f; var vy = 0f
    var hp = 1f
    var frozen = 0f
    var inked = 0f
    var laugh = 0f
    var panic = false
    var gone = false
    var timer = 0f
    var bite = 0f
    /** Sekunden seit der Ansteckung, 0 = gesund. */
    var sick = 0f
    var wet = 0f
    var film: Film? = null
    /** Von der Daemonenziege besessen. */
    var cursed = false
    /** Sekunden im Bann der Partypillen. */
    var high = 0f
    /** Lama: gesammelte Huete. Reicher: gekaufte Haeuser. */
    var loot = 0
    var aim: Thing? = null
    var prey: Actor? = null
    var face = 1f
    /** Geglaettete Blickrichtung und Schrittphase, nur fuer das Bild. */
    var yaw = 0f
    var step = 0f
}

enum class Shot { TIRE, SHARK, SQUID, DIXI, KID, GUST, GOAT, OMA, KUH, TICKET, STEIN, NUSS, BAT }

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
class Orbiter { var type = Junk.PLANK; var variant = -1; var ang = 0f; var h = 0f; var life = 0f; var color = 0; var spin = 0f }

class Mark(val x: Float, val y: Float, val w: Float, val d: Float, val color: Int, val puddle: Boolean)
/** Sprechblase, haengt an einer Figur. */
class Bubble(val who: Actor, val text: String) { var age = 0f }

/** Erbgut zum Einsammeln, Waehrung des Forschungsbaums. */
class Orb(val x: Float, val y: Float) { var age = 0f }

/** Drei Sekunden Buehne fuer einen Konkurrenten. doom: die lange Fassung. */
class Debut(val title: String, val line: String, val color: Int, val x: Float, val y: Float, val who: Actor?, val side: Side?, val doom: Doom? = null, /** Hoellentor. */ val gate: Boolean = false, /** Du selbst. */ val own: Boolean = false)

class Ring(val x: Float, val y: Float, val r: Float) { var age = 0f }

/** Kleinkram und Leute auf dem Weg in den Trichter. Nur Optik. */
class Sucked(val x: Float, val y: Float, val type: Junk, val color: Int, val variant: Int = -1) { var age = 0f }

class Bolt(val x: Float, val y: Float, val seed: Int) { var age = 0f }

/** Was man beim Stufenaufstieg waehlen darf. up == null sind Einmal-Effekte. */
enum class Perk(val title: String, val desc: String, val up: Up?, val hero: Boolean = false) {
    APPETIT("Großer Appetit", "Du frisst ein Fünftel schneller", null, true),
    RUDEL("Verstärkung", "Kollegen! Sofort! Mit Hunger!", null, true),
    SPEZIAL("Spezialität des Hauses", "Deine Fähigkeit kommt öfter und härter", null, true),
    KINDER("Klassenfahrt", "Ansaugen, ausspucken, staunen", Up.KINDER),
    REIFEN("Reifenwechsel", "Mehr Gummi, mehr Gehirne", Up.REIFEN),
    HAIE("Fütterungszeit", "Haie mit Appetit auf Altbau", Up.HAIE),
    TINTE("Acht auf einen Streich", "Tintenfische teilen aus", Up.TINTE),
    DIXI("Festivalsaison", "Blaue Bomben, alle besetzt", Up.DIXI),
    OMAS("Kaffeefahrt", "Omas steigen aus und hauen zu", Up.OMAS),
    KUEHE("Almabtrieb", "Kühe. Von oben nach unten.", Up.KUEHE),
    TUBA("Volksfest", "Uff. Ta. Uff. Ta. Einsturz.", Up.TUBA),
    GROESSE("Nachschlag", "Breiter und viel stärker", Up.GROESSE),
    TEMPO("Rücken frei", "Schneller am nächsten Haus", Up.TEMPO),
    LUFT("Tief durchatmen", "Puste sofort wieder voll", null),
    ZIEGEN("Ziegenregen", "Zwölf Ziegen. Von oben. Jetzt.", null),
    KNIFF1("", "", null, true), KNIFF2("", "", null, true), KNIFF3("", "", null, true), KNIFF4("", "", null, true),
    BOHNEN("Bohneneintopf", "Vierzehn Sekunden Eigenantrieb", null);
    /** Eigene Faehigkeit der DLC-Figur, 0 bis 3. */
    val trick get() = if (this in KNIFF1..KNIFF4) ordinal - KNIFF1.ordinal else -1
}

enum class Phase { RUN, WON, LOST }

enum class Use { NONE, PARK, ZOO, KIRMES, STALL, FELD }
class Block(val x: Float, val y: Float, val use: Use) { val park get() = use != Use.NONE }

/** Zombie im Trichter: noch nicht satt. */
class Rider(val squirrel: Boolean, val variant: Int, var ang: Float, val h: Float) { var life = 10f; var bite = 1.2f; var chew = 0f }

class Sim(val level: Level, bought: IntArray, internal val fx: Fx, seed: Int = level.index * 977 + 13,
    /** Erforschte Knoten und schon bekannte Schurken. */
    tech: Set<Tech> = emptySet(), private val known: Set<Film> = emptySet(),
    /** Woran sich der Ort erinnert, und was die DLC-Figur gelernt hat. */
    val past: Past = Past(), skills: IntArray = IntArray(4)) {
    companion object {
        private val MODERN = setOf(Event.SHORT, Event.SERVICE, Event.CINEMA, Event.DISCO, Event.SALE)
        const val BLOCK = 270f
        const val STREET = 62f
        const val CELL = BLOCK + STREET
        const val PINK = 0xFFFF8FA8.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        const val YELLOW = 0xFFFFC91F.toInt()
        const val MAX_PEOPLE = 140
        const val CHAIN_TIME = 1.8f
        const val DRAIN = 1.5f
        val STAGES = floatArrayOf(0f, .2f, .47f, .74f)
    }

    private val rnd = Random(seed)
    internal fun luck() = rnd.nextFloat()
    /** Kopie: Perks gelten nur fuer diesen Ort. */
    val lv = bought.copyOf()
    private val tech = tech.toMutableSet()
    fun has(k: Tech) = k in tech
    fun isNew(f: Film) = f !in known && caughtBefore(f)
    private fun caughtBefore(f: Film) = out.caught.count { it == f } == 1
    /** Mitten im Einsatz entwickelt: wirkt sofort. */
    fun learn(k: Tech) { tech += k }
    private val i = level.index
    val hero = level.hero?.let { Avatar(this, it, skills.copyOf()) }
    internal fun ally(o: Side?) = o != null && level.hero?.side == o
    /** Gegner, die man einfach aufsammeln darf. */
    internal fun enemy(a: Actor) = a.who.prey && !ally(a.who.side)
    private fun up(u: Up) = lv[u.ordinal]
    /** Schwierigkeit: steigt gegen Ende kaum noch, weil dann alle Upgrades ausgereizt sind. */
    private val hard = if (i < 34) i.toFloat() else 34f + min(i - 34, 7) * .35f + max(0, i - 41) * .06f

    /** Vier Mal so viel Stadt wie frueher. */
    val cells = 2 * min(7, 4 + i / 9)
    val size = cells * CELL + STREET
    internal val hpMul = 1f + .34f * min(hard, 12f) + .085f * max(0f, hard - 12f)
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
    val chainGoal = 20 + min(i, 41) * 2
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
    val wish = Wish.entries[(i * 3 + i / 5) % Wish.entries.size].let { if (level.hero == Hero.MENSCH) Wish.PEOPLE else if (it == Wish.CARS && level.era?.cars == false) Wish.TREES else it }
    val wishGoal = wish.want(min(i, 34))
    val wishNow get() = when (wish) { Wish.CARS -> count[Kind.CAR.ordinal]; Wish.TREES -> count[Kind.TREE.ordinal]; Wish.PEOPLE -> taken; Wish.SITTERS -> sitters; Wish.RAGE -> frenzies }
    /** Endgegner des Kontinents: kommt nach der Haelfte und muss weg, bevor die Ziege lacht. */
    var boss: Actor? = null; private set
    var bossMax = 1f; private set
    /** Wer heute Dienst hat. */
    val foe: Boss? = level.bosses.takeIf { it.isNotEmpty() }?.let { it[(seed and 0xFFFF) * 7 % it.size] }
    var bossDone = foe == null; private set
    private var bossOuch = 0f
    /** Laufender Zwischenfall. */
    var event: Event? = null; private set
    var eventLeft = 0f; private set
    private var eventIn = if (i == 0) 26f else 13f + seed % 7
    private var lastEvent: Event? = null
    private var puff = 0f
    // Wettbewerb um die Bevoelkerung
    val kills = IntArray(Side.entries.size)
    var population = 0; private set
    /** So viele Leute sind das Festmahl. Der Rest der Stadt lebt weiter, baut auf und erzaehlt davon. */
    var crowd = 1f; private set
    val persons get() = actors.count { it.who == Who.PERSON && !it.gone }
    /** Staerkster Rivale. */
    val rival get() = Side.entries.drop(1).maxBy { kills[it.ordinal] }
    val ahead get() = kills[0] > kills[rival.ordinal]
    /** Wer dich ueberholt hat, falls es daran lag. */
    var lostTo: Side? = null; private set
    var rivals = 0; internal set
    var dna = 0; internal set
    val orbs = ArrayList<Orb>()
    private var orbIn = 0
    private var warned = false
    val grid = Grid(this)
    val out = Outbreak(this)
    val riders = ArrayList<Rider>()
    /** Was der Sturm gerade ruft. */
    val debuts = ArrayDeque<Debut>()
    private val met = HashSet<Any>()
    /** Jeder Konkurrent bekommt in jedem Ort einmal seinen Auftritt. */
    internal fun introduce(o: Side, a: Actor?, px: Float, py: Float) {
        if (ally(o) || o == Side.STURM || !met.add(o)) return
        val d = level.doom
        debuts += if (o == Side.APOKALYPSE && d != null) Debut(d.title, d.intro, d.col, px, py, a, o, d) else Debut(o.title, Motto.of(o), o.color, px, py, a, o)
    }
    internal fun introduce(f: Film, a: Actor) { if (met.add(f)) debuts += Debut(f.villain, f.title + " (" + f.year + ")", 0xFF9FE8FF.toInt(), a.x, a.y, a, null) }
    val strikes = ArrayList<Strike>()
    val apocalypse = level.doom?.let { Apocalypse(this, it) }
    /** Weltuntergang verhindert. */
    var doomed = false
    var shout = ""; private set
    var shoutAge = 9f; private set
    private val cursedAt = FloatArray(Side.entries.size) { -99f }
    /** Der Sturm begruesst Konkurrenz auf seine Art. */
    internal fun curse(o: Side) {
        if (ally(o)) return
        val a = actors.lastOrNull { it.who.side == o && !it.gone }; val h = if (a == null) things.lastOrNull { it.sick && it.alive } else null
        if (a != null || h != null) introduce(o, a, a?.x ?: h!!.x, a?.y ?: h!!.y)
        if (o.curses.isEmpty() || time - cursedAt[o.ordinal] < 16f || shoutAge < 2.6f || !started) return
        cursedAt[o.ordinal] = time; shout = pick(o.curses.toList()); shoutAge = 0f; fx.sound(Sfx.FART2, .5f, .7f)
    }
    internal fun shoutOut(t: String) { shout = t; shoutAge = 0f; fx.sound(Sfx.FART2, .5f, .7f) }
    val sucked = ArrayList<Sucked>()
    val bolts = ArrayList<Bolt>()

    var phase = Phase.RUN; private set
    var time = 0f
    var started = false
    var shake = 0f
    var scrap = 0; private set
    private var total = 0
    val target = min(.8f, .58f + i * .006f)
    /** Anteil der Bevoelkerung, den irgendwer geholt hat. */
    val progress get() = kills.sum() / crowd
    var peopleShocked = 0; private set
    var brains = 0; private set
    private var truckTimer = 0f
    val maxTrucks = if (i == 0 || level.hero == Hero.MENSCH || level.era?.cars == false) 0 else min(7, 1 + i / 5)

    init {
        build()
        if (level.era?.wired != false) grid.build()
        population = things.sumOf { it.people } + actors.count { it.who.human }; crowd = max(1f, population / 3f)
        r = radius()
        val at = level.city.name
        debuts += Debut(hero?.who?.name1 ?: "MÄÄÄÄH-NADO", (if (hero?.who == Hero.MENSCH) Jokes.duty else if (past.visits > 0) Jokes.again else if (past.legend > 2) Jokes.legend else Jokes.arrive).let { l -> l[(seed and 0xFFFF) % l.size].format(at) }, (hero?.who?.side ?: Side.STURM).color, x, y, null, null, own = true)
    }
    val inferno = Inferno(this)
    val council = Council(this)
    init { hero?.craft?.setup(); hero?.start() }
    /** Neue Einwohner. */
    internal fun settle(n: Int) { population += n }

    private fun radius() = (33f + 3.6f * up(Up.GROESSE)) * (1f + .17f * (stage - 1)) * (if (frenzy > 0f) 1.22f else 1f) * (if (has(Tech.KATEGORIE)) 1.14f else 1f) * (hero?.craft?.bulk ?: 1f) * (1f + .06f * (hero?.knack(Knack.DICK) ?: 0))
    fun speed() = (165f + 13f * up(Up.TEMPO)) * (if (frenzy > 0f) 1.3f else 1f) * (if (event == Event.FART) 1.4f else 1f) * (if (hero?.who == Hero.WERWOLF && hero.hot > 0f) 1.35f else 1f) * (1f + .06f * (hero?.knack(Knack.TEMPO) ?: 0))

    // ---------------------------------------------------------------- Stadtplanung

    internal fun add(k: Kind, px: Float, py: Float, w: Float, d: Float, h: Float): Thing {
        val t = Thing(k, px, py, w, d, h, rnd.nextInt(1000), hpMul)
        things += t
        if (k != Kind.BENCH) total += k.value
        return t
    }

    /** Steht nur, wo du schon warst. */
    var memorial: Thing? = null; private set

    private fun build() {
        val n = cells * cells
        val order = (0 until n).shuffled(rnd)
        val landmark = order[0]
        val parks = order.subList(1, 1 + max(2, n / 7)).toSet()
        val venues = order.subList(1, 1 + max(1, cells / 4)).toSet()
        // Am Stadtrand liegen die Felder. Ohne sie bekommt der Markt nichts zu verkaufen
        val farms = if (level.region.theme == Theme.MOND || level.region.theme == Theme.ICE) emptySet() else order.filter { it !in parks && it != landmark && (it % cells == 0 || it % cells == cells - 1 || it < cells) }.take(cells / 3).toSet()
        val density = min(.75f, .12f + i * .02f)
        for (c in 0 until n) {
            val bx = STREET + (c % cells) * CELL
            val by = STREET + (c / cells) * CELL
            val special = c in venues
            blocks += Block(bx, by, if (c in farms) Use.FELD else if (c !in parks) Use.NONE else if (!special) Use.PARK else if (level.old) Use.STALL else if (i % 2 == 0) Use.ZOO else Use.KIRMES)
            when {
                c == landmark -> {
                    add(Kind.LANDMARK, bx + BLOCK / 2, by + BLOCK / 2, 120f, 90f, 190f)
                    for (k in 0 until 8) {
                        val a = k * PI.toFloat() / 4
                        add(Kind.TREE, bx + BLOCK / 2 + cos(a) * 112f, by + BLOCK / 2 + sin(a) * 112f, 16f, 10f, 34f)
                    }
                }
                special -> venue(blocks.last(), bx, by)
                c in farms -> { add(Kind.BUDE, bx + BLOCK * .24f, by + BLOCK * .22f, 86f, 56f, 48f).look = Job.HOF.look
                    for (k in 0..4) add(Kind.BUDE, bx + BLOCK * (if (k < 2) .72f else .2f + .3f * (k - 2)), by + BLOCK * (if (k == 0) .16f else if (k == 1) .46f else .8f), 74f, 60f, 9f).also { it.look = 13; it.people = 0 }
                    repeat(4) { spawn(Who.TIER, bx + rnd(100f, 200f), by + rnd(100f, 180f)) } }
                c in parks -> {
                    repeat(9) { add(Kind.TREE, bx + rnd(18f, BLOCK - 18f), by + rnd(18f, BLOCK - 18f), 16f, 10f, 34f) }
                    repeat(3) { add(Kind.BENCH, bx + rnd(30f, BLOCK - 30f), by + rnd(30f, BLOCK - 30f), 20f, 8f, 9f) }
                    if (past.visits > 0 && c == order[venues.size + 1]) add(Kind.BUDE, bx + BLOCK / 2, by + BLOCK / 2, 44f, 40f, 60f).also { it.look = 12; it.people = 0; memorial = it }
                    repeat(3) { spawn(Who.GOAT, bx + rnd(40f, BLOCK - 40f), by + rnd(40f, BLOCK - 40f)) }
                    repeat(3) { spawn(Who.KID, bx + rnd(40f, BLOCK - 40f), by + rnd(40f, BLOCK - 40f)) }
                }
                rnd.nextFloat() < density -> {
                    val towers = rnd.nextFloat() < density && level.era?.cars != false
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
        repeat(cells * cells * 5 / 4) {
            val lane = rnd.nextInt(cells + 1) * CELL + STREET / 2 + if (rnd.nextBoolean()) 14f else -14f
            val along = rnd(40f, size - 40f)
            if (rnd.nextBoolean()) add(Kind.CAR, lane, along, 20f, 36f, 13f) else add(Kind.CAR, along, lane, 38f, 20f, 13f)
        }
        repeat(min(120, 14 + cells * cells)) { spawn(Who.PERSON, rnd(30f, size - 30f), streetPos()) }
        repeat(4 + cells) { spawn(Who.KID, rnd(30f, size - 30f), streetPos()) }
        repeat(2) { spawn(Who.GOAT, rnd(30f, size - 30f), streetPos()) }
        repeat(min(maxTrucks, 1 + i / 8)) { spawnTruck() }
        // Noch nicht alles wieder aufgebaut: Zelte, Huetten und Baustellen vom letzten Mal
        if (past.ruin > 0f) for (n in things.indices) { val t = things[n]; if ((t.kind == Kind.HOUSE || t.kind == Kind.BLOCK) && rnd.nextFloat() < past.ruin * .7f) {
            if (t.kind == Kind.HOUSE) { t.tier = rnd.nextInt(2); t.people = 2 + t.tier } else { t.site = rnd(.2f, .8f); t.people = 0 } } }
    }

    /** Zoo, Jahrmarkt oder Stallungen. */
    private fun venue(b: Block, bx: Float, by: Float) {
        fun hut(look: Int, u: Float, v: Float, w: Float, d: Float, h: Float) { add(Kind.BUDE, bx + BLOCK * u, by + BLOCK * v, w, d, h).look = look }
        when (b.use) {
            Use.KIRMES -> { hut(0, .5f, .3f, 86f, 70f, 62f); hut(2, .2f, .74f, 70f, 56f, 56f); hut(1, .5f, .78f, 46f, 30f, 34f); hut(1, .78f, .78f, 46f, 30f, 34f); hut(1, .84f, .3f, 46f, 30f, 34f); repeat(5) { spawn(Who.KID, bx + rnd(40f, BLOCK - 40f), by + rnd(110f, 190f)) } }
            Use.ZOO -> { hut(3, .5f, .16f, 84f, 40f, 44f); hut(3, .16f, .8f, 50f, 40f, 34f); repeat(9) { spawn(Who.TIER, bx + rnd(40f, BLOCK - 40f), by + rnd(80f, BLOCK - 40f)) }; repeat(4) { add(Kind.TREE, bx + rnd(18f, BLOCK - 18f), by + rnd(60f, BLOCK - 18f), 16f, 10f, 34f) } }
            else -> { hut(4, .26f, .2f, 90f, 50f, 40f); hut(4, .76f, .2f, 80f, 50f, 40f); repeat(11) { spawn(Who.TIER, bx + rnd(30f, BLOCK - 30f), by + rnd(110f, BLOCK - 30f)) }; repeat(3) { spawn(Who.GOAT, bx + rnd(40f, BLOCK - 40f), by + rnd(110f, BLOCK - 40f)) } }
        }
    }

    private fun rnd(a: Float, b: Float) = a + rnd.nextFloat() * (b - a)
    internal fun street() = streetPos()
    private fun streetPos() = rnd.nextInt(cells + 1) * CELL + STREET / 2 + rnd(-20f, 20f)
    internal fun spawn(w: Who, px: Float, py: Float) = Actor(w, px, py, rnd.nextInt(1000)).also {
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
        val craft = hero?.craft
        if (craft != null) craft.steer(dt) else { vx += (jx * sp - vx) * k; vy += (jy * sp - vy) * k }
        // Mauern lenken ab, bis sie zerrieben sind
        if (!has(Tech.PIONIER) && craft?.over != true) for (w in things) if (w.kind == Kind.WALL && w.alive && w.dist(x, y) < r * .55f) { vx *= .72f; vy *= .72f; if (rnd.nextFloat() < dt * 6f) bit(Bit.DUST, w.x + rnd(-30f, 30f), w.y, 8f, 0xFFE3CF9A.toInt(), 12f); break }
        x = (x + vx * dt).coerceIn(0f, size); y = (y + vy * dt).coerceIn(0f, size)
        r += (radius() - r) * min(1f, dt * 2f)

        if (started) {
            if (frenzy > 0f) {
                frenzy -= dt
                if (rnd.nextFloat() < dt * 2.2f) nearestThing(r * .6f, 330f, rnd.nextInt(3))?.let { strike(it) }
            } else puste -= (if (hero != null) .78f * (1f - .08f * hero.knack(Knack.ZAEH)) else if (has(Tech.AUGE)) .86f else 1f) * (if (i == 0) 1.05f else DRAIN) * (4.6f + .2f * hard) * dt
            if (combo > 0) { comboLeft -= dt; if (comboLeft <= 0f) combo = 0 }
            grind(dt)
            hero?.update(dt)
            weapons(dt)
            events(dt)
            fightBoss(dt)
            science(dt)
            grid.update(dt)
            fires(dt)
            out.update(dt)
            ride(dt)
            council.update(dt)
            inferno.update(dt)
            craft?.late(dt)
            apocalypse?.update(dt)
            magic(dt)
        }
        shoutAge += dt
        updateActors(dt)
        chatter(dt)
        updateShots(dt)

        if (progress < target && stage < 4 && progress / target >= STAGES[stage]) stageUp()
        // Letzte Warnung, bevor abgerechnet wird
        if (!warned && !ahead && progress > target * .72f) { warned = true; say("ÜBERHOL SIE: " + rival.title.uppercase(), x, y - r * 4f, rival.color, true); fx.sound(Sfx.ALARM, .7f) }
        if (progress >= target && bossDone && apocalypse?.over != false) { if (!ahead) lostTo = rival; end(if (ahead) Phase.WON else Phase.LOST) } else if (puste <= 0f) { puste = 0f; end(Phase.LOST) }
    }

    internal fun news(n: News, urgent: Boolean = false) {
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
            Who.PERSON -> if (a.frozen > 0f) "…" else if (a.sick > 0f) pick(Jokes.sick) else if (jurgen == 1) Jokes.jurgen else if (level.region.theme == Theme.ICE) { fx.sound(Sfx.NOOT, .5f, rnd(.8f, 1.3f)); pick(Jokes.penguin) }
                else if (past.visits > 0 && rnd.nextFloat() < .3f) pick(Jokes.memory) else if (past.legend > 1 && rnd.nextFloat() < .12f) pick(Jokes.saga) else if (hero?.who == Hero.MENSCH) pick(Jokes.rescued) else if (!a.panic) return else pick(level.culture.talk.takeIf { it.isNotEmpty() && rnd.nextFloat() < .55f } ?: Jokes.local[level.region.theme]?.takeIf { rnd.nextFloat() < .6f } ?: Jokes.panic)
            Who.KID -> pick(Jokes.kid)
            Who.GOAT -> if (a.laugh > 0f) return else pick(Jokes.goat)
            Who.SITTER -> pick(Jokes.sitter)
            Who.TRUCK -> pick(Jokes.truck)
            Who.BOSS -> pick(foe!!.lines.toList())
            Who.ZOMBIE -> pick(Jokes.zombie)
            Who.HOERNCHEN -> pick(Jokes.squirrel)
            Who.ZHOERNCHEN -> "Gehirnuss!"
            Who.DAEMON -> pick(Jokes.demon)
            Who.SCHURKE -> a.film!!.intro
            Who.TEUFEL -> pick(Jokes.imp)
            Who.STREITHAHN -> pick(Jokes.rooster)
            Who.FEUERWEHR -> pick(Jokes.brigade)
            Who.LAMA -> pick(if (a.loot >= 0) Jokes.eater else Jokes.watcher)
            Who.RATTE -> pick(Jokes.rat)
            Who.VIRUS -> pick(Jokes.virus)
            Who.SCHLEIM -> pick(Jokes.slime)
            Who.PILLE -> pick(Jokes.pill)
            Who.REICHER -> pick(Jokes.rich)
            Who.SOLDAT -> pick(Jokes.soldier)
            Who.WACHE -> pick(Jokes.guard)
            Who.WOLF -> pick(Jokes.wolf)
            Who.VAMP -> pick(Jokes.vamp)
            Who.BUERGER -> pick(Jokes.citizen[a.loot])
            Who.TORNADO -> pick(Jokes.tornado)
            Who.DOOM -> pick(level.doom!!.tale.chiefs.map { it.line })
            Who.TIER -> if (a.cursed) "Mein Herr hat Hörner!" else pick(Jokes.animal)
        }
        if (level.region.theme == Theme.MEER) fx.sound(Sfx.BLUBB, .4f, rnd(.8f, 1.3f))
        if (text.contains("Jürgen!")) jurgen = 1 else if (jurgen == 1) jurgen = 2
        bubbles += Bubble(a, text)
        talk = rnd(.9f, 2.1f)
        if (a.who == Who.PERSON && a.panic && rnd.nextFloat() < .4f) fx.sound(if (rnd.nextBoolean()) Sfx.SCREAM else Sfx.SCREAM2, .35f, rnd(.85f, 1.35f))
    }

    private fun stageUp() {
        stage++
        kick = 1f; flash = .7f; shake = max(shake, 7f)
        fx.sound(Sfx.STAGE); fx.buzz(70)
        val pool = Perk.entries.filter { if (hero != null) it.hero || it == Perk.GROESSE || it == Perk.TEMPO || it == Perk.LUFT else !it.hero }.filter { it.trick < 0 || hero!!.skill[it.trick] < 6 }.filter { it.up == null || lv[it.up.ordinal] < Up.MAX + 4 }.shuffled(rnd)
        // Erst etwas Neues und Absurdes, dann der Rest
        val fresh = pool.filter { it.up != null && it.up.absurd }.minByOrNull { lv[it.up!!.ordinal] }
        offer = (listOfNotNull(fresh) + pool.filter { it != fresh }).take(3).shuffled(rnd)
    }

    fun choose(p: Perk) {
        if (offer?.contains(p) != true) return
        when (p) { Perk.HAIE -> news(News.SHARK, true); Perk.TINTE -> news(News.SQUID, true); Perk.DIXI -> news(News.DIXI, true); Perk.ZIEGEN -> news(News.GOATS, true); Perk.OMAS -> news(News.OMA, true); Perk.KUEHE -> news(News.COW, true); Perk.TUBA -> news(News.TUBA, true); else -> {} }
        offer = null
        when {
            p.up != null -> { lv[p.up.ordinal] += 2; cool[p.up.ordinal] = .3f; if (p == Perk.KINDER) kids = max(kids, 4) }
            p == Perk.LUFT -> puste = maxPuste
            p.hero -> hero?.let { when (p) { Perk.APPETIT -> it.appetite++; Perk.SPEZIAL -> it.special++; Perk.KNIFF1, Perk.KNIFF2, Perk.KNIFF3, Perk.KNIFF4 -> it.skill[p.trick]++; else -> it.pack(4) } }
            p == Perk.BOHNEN -> { incident(Event.FART); eventLeft = 14f }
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
        if (combo % 10 == 0) { news(News.CHAIN); fx.sound(Sfx.CROWD, .6f); scrap += combo / 2; say("${combo}ER-KETTE!", x, y - r * 3.9f, YELLOW, true) }
        if (frenzy > 0f || phase != Phase.RUN) return
        rage += th.kind.value / (total * .25f * target * .4f)
        if (rage >= 1f) {
            rage = 0f; frenzy = 6f; frenzies++
            flash = 1f; kick = 1f; shake = max(shake, 9f)
            say(level.hero?.fury?.uppercase()?.plus("!") ?: "MÄHLSTROM!", x, y - r * 4.2f, 0xFFD9A8FF.toInt(), true)
            fx.sound(Sfx.RAGE); fx.buzz(160); news(News.RAGE, true)
        }
    }

    private fun end(p: Phase) {
        phase = p
        jx = 0f; jy = 0f
        if (p == Phase.WON) { scrap += 25 + i * 6; slow = .7f; flash = 1f; kick = 1f; shake = max(shake, 12f); fx.sound(Sfx.THUNDER) }
    }

    /** Spaetere Orte haben mehr, aber muffigere Luft. */
    internal fun breathe(v: Float) { puste = min(maxPuste, puste + v * airQuality) }

    internal val force get() = 46f * (1f + .34f * up(Up.GROESSE)) * (1f + .17f * (stage - 1)) * (if (frenzy > 0f) 2.2f else 1f) * (if (inferno.blaze > 0f) 1.6f else 1f) * (if (has(Tech.ZWILLING)) 1.3f else 1f)

    /** Fressen geht nur mit den Fuessen am Boden. */
    private val biting get() = started && hero?.craft?.aloft != true
    /** Aktionsknopf der DLC-Figuren. */
    fun press() { if (phase == Phase.RUN && offer == null) { started = true; hero?.craft?.press() } }

    private fun grind(dt: Float) {
        if (!biting) return
        val dps = force * dt
        for (n in things.indices) {
            val th = things[n]
            if (th.alive && abs(th.x - x) < 200f && abs(th.y - y) < 200f && th.dist(x, y) < r) damage(th, if (hero != null && th.kind >= Kind.HOUSE) dps * hero.might * hero.bite(th) else dps)
        }
        boss?.let { if (hypot(it.x - x, it.y - y) < r + 34f) hurtBoss(dps * 1.25f) }
    }

    fun damage(th: Thing, amount: Float, from: Side = Side.STURM) {
        if (!th.alive || amount <= 0f) return
        val by = if (ally(from)) Side.STURM else from
        if (by == Side.STURM && hero?.craft?.spares(th) == true) return
        th.hp -= if (th.kind >= Kind.HOUSE && by == Side.STURM && has(Tech.DUNKEL) && !grid.on(Line.STROM, th.x, th.y)) amount * 1.5f else amount
        th.hurt = .15f
        if (rnd.nextFloat() < .12f) bit(Bit.CHUNK, th.x + rnd(-th.w, th.w) / 2, th.y + th.d / 2, rnd(0f, th.h), wall(th), 3.5f)
        if (!th.alive) collapse(th, by)
    }

    private fun wall(th: Thing) = level.culture.walls[th.variant % level.culture.walls.size]

    /** Jemand gibt Beute wieder her. */
    internal fun reclaim(from: Side, n: Int): Int { val k = min(n, kills[from.ordinal]); kills[from.ordinal] -= k; kills[Side.STURM.ordinal] += k; return k }
    internal fun kill(from: Side, n: Int) {
        val by = if (ally(from)) Side.STURM else from
        kills[by.ordinal] += n
        if (by != Side.STURM) return
        // Alle paar Dutzend Menschen bleibt Erbgut liegen
        orbIn += n
        if (orbIn >= crowd / 9 && orbs.size < 5) { orbIn = 0; val a = rnd(0f, 6.28f); orbs += Orb((x + cos(a) * 120f).coerceIn(20f, size - 20f), (y + sin(a) * 120f).coerceIn(20f, size - 20f)) }
    }
    internal fun addScrap(n: Int) { scrap += n }

    /** Zombie, Eichhoernchen oder beides in einem: vom Sturm erledigt. */
    internal fun rivalDown(a: Actor) {
        if (a.gone) return
        if (a.who.human) { rivals++; grab(a); return }   // Soldaten sind auch nur Leute
        a.gone = true; rivals++
        val side = a.who.side ?: return
        if (a.who.side == Side.ZOMBIES && hypot(a.x - x, a.y - y) < r * 1.2f && riders.size < 7 && hero == null && !has(Tech.FILTER)) riders += Rider(a.who == Who.ZHOERNCHEN, a.variant, rnd(0f, 6.28f), rnd(.35f, .8f))
        when (a.who) {
            Who.LAMA -> { scrap += 4 + a.loot * 2; if (a.loot > 0) say("${a.loot} HÜTE!", a.x, a.y - 44f, YELLOW, false); fx.sound(Sfx.SHEEP, .8f, .7f) }
            Who.REICHER -> { val k = if (has(Tech.ERBSCHAFT)) 3 else 1; scrap += (12 + a.loot * 6) * k; breathe(5f * k); say("YACHT WEG!", a.x, a.y - 44f, YELLOW, true); fx.sound(Sfx.KACHING) }
            else -> {}
        }
        scrap += 1 + if (has(Tech.KOPFGELD)) 2 else 0
        breathe(if (has(Tech.FILTER) && side == Side.ZOMBIES) 3f else .8f)
        if (has(Tech.PLATZHIRSCH) && kills[side.ordinal] > 0) { kills[side.ordinal]--; kills[0]++ }
        repeat(5) { bit(Bit.CHUNK, a.x, a.y, 14f, side.color, 4f) }
        suck(a.x, a.y, if (a.who == Who.ZOMBIE || a.who == Who.REICHER) Junk.PERSON else Junk.PLANK, side.color)
    }

    /** Stromschlag oder Druckwelle: Verursacher bekommt den Menschen gutgeschrieben. */
    internal fun shocked(a: Actor, by: Side) {
        when (a.who) {
            Who.PERSON, Who.SOLDAT, Who.WACHE, Who.BUERGER -> { a.gone = true; kill(by, 1); say("BZZT", a.x, a.y - 30f, YELLOW, false) }
            else -> if (!enemy(a)) return else if (by == Side.STURM) rivalDown(a) else a.gone = true
        }
        repeat(4) { bit(Bit.SPARK, a.x, a.y, 14f, WHITE, 4f) }
    }

    internal fun ignite(t: Thing, by: Side) { if (t.alive && t.kind >= Kind.HOUSE && t.fire <= 0f) { t.fire = .01f; t.fireBy = by; news(News.FIRE) } }
    internal fun burnNear(px: Float, py: Float, rad: Float, by: Side) {
        for (t in things) if (t.alive && t.dist(px, py) < rad && luck() < .4f) ignite(t, by)
        for (a in actors) if (hypot(a.x - px, a.y - py) < rad * .7f) shocked(a, by)
    }

    private var fireTick = 0f
    private fun fires(dt: Float) {
        fireTick += dt
        if (fireTick < .4f) return
        val d = fireTick; fireTick = 0f
        for (n in things.indices) {
            val t = things[n]; if (!t.alive || t.fire <= 0f) continue
            t.fire += d
            val water = grid.on(Line.WASSER, t.x, t.y)
            if (water && t.fire > 6f) { t.fire = 0f; repeat(4) { bit(Bit.DUST, t.x, t.y, t.h, WHITE, 14f) }; continue }
            damage(t, 3.4f * hpMul * d, t.fireBy)
            // Liegt der Brandstifter vorn, geht ihm das Zuendeln aus
            if (rnd.nextFloat() < (if (water) .05f else .16f) * (if (t.fireBy != Side.STURM && kills[t.fireBy.ordinal] > kills[0]) .2f else 1f) * d) things.firstOrNull { it.alive && it.kind >= Kind.HOUSE && it.fire <= 0f && it !== t && hypot(it.x - t.x, it.y - t.y) < 135f }?.let { ignite(it, t.fireBy) }
        }
    }

    private var tBolt = 8f; private var tHail = 6f; private var tSneeze = 7f; private var tGuest = 14f; private var guest = 0
    /** Dauerwirkungen aus dem Forschungsbaum. */
    private fun science(dt: Float) {
        for (o in orbs) { o.age += dt; if (hypot(o.x - x, o.y - y) < r + 26f && o.age > .4f) { o.age = 99f; dna++; say("+1 ERBGUT", o.x, o.y - 30f, 0xFF7CF0C0.toInt(), false); fx.sound(Sfx.DNA, .7f) } }
        orbs.removeAll { it.age > 26f }
        if (has(Tech.GEWITTER)) { tBolt -= dt; if (tBolt <= 0f) { tBolt = 8f; nearestThing(r, 420f, 0)?.let { strike(it) } } }
        if (has(Tech.HAGEL)) { tHail -= dt; if (tHail <= 0f) { tHail = 6f
            rings += Ring(x, y, 230f); fx.sound(Sfx.SMALL, .6f, 1.6f)
            actors.filter { enemy(it) && hypot(it.x - x, it.y - y) < 230f }.take(6).forEach { rivalDown(it) } } }
        if (has(Tech.NIESEN)) { tSneeze -= dt; if (tSneeze <= 0f) { tSneeze = 7f
            val rad = r + 85f; rings += Ring(x, y, rad); blast(x, y, rad, 22f * hpMul); say("HAAATSCHI!", x, y - r * 3f, 0xFFB6E36A.toInt(), true); fx.sound(Sfx.COUGH, 1f, .6f)
            for (a in actors) if (a.who == Who.PERSON && !a.gone && hypot(a.x - x, a.y - y) < rad) grab(a) } }
        tGuest -= dt
        if (tGuest <= 0f) { tGuest = 30f; val g = tech.mapNotNull { it.genre }; if (g.isNotEmpty()) { val q = g[guest++ % g.size]; tGuest = max(9f, 30f / g.size); say("GASTAUFTRITT: " + q.title.uppercase(), x, y - r * 3.6f, 0xFF9FE8FF.toInt(), false); cameo(q) } }
        if (has(Tech.STRUDEL)) for (h in grid.hazards) if (h.line == Line.WASSER) for (a in actors) if (a.who == Who.PERSON && !a.gone && hypot(a.x - h.x, a.y - h.y) < h.r && rnd.nextFloat() < dt * .35f) grab(a)
    }

    /** Zombies hoeren auch im Trichter nicht auf: Sie klauen dir Leute vom Teller. */
    private fun ride(dt: Float) {
        for (q in riders) {
            q.life -= dt; q.bite -= dt; q.chew -= dt; q.ang += dt * 4.6f
            if (q.bite <= 0f) {
                q.bite = rnd(1.1f, 1.9f)
                if (taken > 0 && kills[0] > 8) { kills[0]--; kills[Side.ZOMBIES.ordinal]++; q.chew = .6f; say(if (q.squirrel) "KNUSPER IM STURM!" else "SCHMATZ IM STURM!", x, y - r * (2f + q.h), Side.ZOMBIES.color, false); fx.sound(Sfx.CHOMP, .4f, .8f) }
            }
        }
        riders.removeAll { it.life <= 0f }
    }

    /** Einen Menschen holen. */
    internal fun grab(a: Actor) {
        if (a.gone) return
        a.gone = true; taken++; kill(Side.STURM, 1); hero?.ate(1)
        if (hero?.who == Hero.ZOMBIE && actors.count { it.who == Who.ZOMBIE } < 24) spawn(Who.ZOMBIE, a.x, a.y).timer = 0f
        if (taken % 7 == 0) fx.sound(Sfx.BURP, .7f, rnd(.8f, 1.2f))
        if (event == Event.GIANT) breathe(3f)
        scrap += if (a.frozen > 0f) 2 else 1
        if (a.sick > 0f) { if (has(Tech.SCHNUPFEN)) breathe(2f) else if (frenzy <= 0f) { puste -= .8f; say("SCHNIEF", x, y - r * 3f, Side.SEUCHE.color, false) } }
        breathe(if (has(Tech.PANDEMIE)) 1.2f else .6f)
        suck(a.x, a.y, Junk.PERSON, shirt(a.variant), a.variant)
    }

    /** Was ein uebergelaufener Filmschurke fuer dich tut. */
    internal fun cameo(g: Genre) {
        when (g) {
            Genre.HAI -> repeat(4) { k -> nearestThing(r, 480f, k)?.let { th -> shots += Projectile(Shot.SHARK, x, y).also { it.target = th; it.z = r * 2.2f; it.flight = 6f } } }
            Genre.TIER -> repeat(3) { k -> nearestThing(r, 460f, k)?.let { lob(Shot.KUH, it.x, it.y, .9f + k * .15f) } }
            Genre.INSEKT -> { for (a in actors) if (a.who == Who.PERSON && a.sick > 0f && hypot(a.x - x, a.y - y) < 420f) grab(a); for (t in things) if (t.sick && t.alive && t.dist(x, y) < 260f) { val n = min(3, t.people); t.people -= n; kill(Side.STURM, n); t.sick = false } }
            Genre.WUCHERUNG -> { rings += Ring(x, y, r + 100f); blast(x, y, r + 100f, 30f * hpMul); repeat(18) { bit(Bit.SPLASH, x + rnd(-90f, 90f), y + rnd(-70f, 70f), 10f, 0xFFE8455A.toInt(), 7f) } }
            Genre.ALIEN -> repeat(3) { k -> nearestThing(r * .5f, 460f, k)?.let { strike(it) } }
            Genre.UNTOTE -> for (a in actors) if ((a.who == Who.ZOMBIE || a.who == Who.ZHOERNCHEN) && hypot(a.x - x, a.y - y) < 420f) rivalDown(a)
            Genre.DAEMON -> repeat(6) { k -> val a = k * 1.047f; lob(Shot.GOAT, x + cos(a) * 170f, y + sin(a) * 170f, .8f + k * .08f) }
            Genre.SCHLITZER -> repeat(4) { k -> val a = k * 1.571f + rnd(0f, 1f); shots += Projectile(Shot.TIRE, x + cos(a) * r, y + sin(a) * r).also { it.vx = cos(a) * 290f; it.vy = sin(a) * 290f; it.flight = 3.2f; it.hits = 6 } }
            Genre.DING -> repeat(3) { k -> nearestThing(r, 460f, k)?.let { lob(Shot.DIXI, it.x, it.y, .9f + k * .12f) } }
            Genre.KOLOSS -> nearestThing(r, 420f, 1)?.let { rings += Ring(it.x, it.y, 130f); blast(it.x, it.y, 130f, 70f * hpMul); shake = max(shake, 9f); fx.sound(Sfx.BOOM, .7f, .7f) }
            Genre.NACHT -> repeat(3) { k -> nearestThing(r, 460f, k)?.let { lob(Shot.OMA, it.x, it.y + it.d / 2 + 10f, .9f) } }
            Genre.FORSCHER -> puste = min(maxPuste, puste + maxPuste * .3f)
        }
    }

    private fun collapse(th: Thing, by: Side) {
        val near = hypot(th.x - x, th.y - y) < 420f
        val mine = by == Side.STURM
        th.fire = 0f
        if (mine) { if (th.kind != Kind.BENCH) chain(th) }
        if (mine) scrap += th.kind.value * if (event == Event.SALE) 2 else 1
        if (mine && event == Event.SALE) fx.sound(Sfx.KACHING, .4f, rnd(.9f, 1.3f))
        if (mine) { count[th.kind.ordinal]++; hero?.craft?.fell(th) }
        if (mine) breathe(when (th.kind) {
            Kind.MAST, Kind.HYDRANT, Kind.GASKASTEN -> .8f; Kind.KRAFTWERK, Kind.WASSERTURM, Kind.GASTANK -> 8f
            Kind.WALL -> 1f; Kind.BUDE -> 5f
            Kind.BENCH -> .2f; Kind.TREE -> .5f; Kind.CAR -> 1.4f; Kind.HOUSE -> 3.4f
            Kind.BLOCK -> 6.5f; Kind.TOWER -> 11f; Kind.LANDMARK -> 28f
        })
        val big = th.kind >= Kind.HOUSE
        when (th.kind) {
            Kind.TREE -> suck(th.x, th.y, Junk.TREE, 0xFF5E8C3A.toInt())
            Kind.CAR -> { suck(th.x, th.y, Junk.CAR, carColor(th.variant)); news(News.CAR); fx.sound(if (th.variant % 4 == 0) Sfx.ALARM else Sfx.HONK, .4f, rnd(.75f, 1.35f)) }
            Kind.BENCH, Kind.WALL, Kind.BUDE, Kind.MAST, Kind.HYDRANT, Kind.GASKASTEN, Kind.KRAFTWERK, Kind.WASSERTURM, Kind.GASTANK -> suck(th.x, th.y, Junk.PLANK, 0xFF8A5A3A.toInt())
            else -> { news(if (th.kind == Kind.LANDMARK) News.LANDMARK else News.HOUSE, th.kind == Kind.LANDMARK)
                if (th.variant % 9 == 1) fx.sound(Sfx.DUCK, .6f, rnd(.8f, 1.3f)) else if (th.variant % 11 == 2) fx.sound(Sfx.BELL, .5f, rnd(.8f, 1.2f))
                suck(th.x - 14f, th.y, Junk.entries[Junk.SOFA.ordinal + th.variant % 4], WHITE)
                suck(th.x, th.y - th.h, Junk.ROOF, level.culture.roofs[th.variant % 3]); suck(th.x, th.y, Junk.PLANK, wall(th)); suck(th.x + th.w * .3f, th.y - th.h * .5f, Junk.PLANK, wall(th)) }
        }
        val n = when (th.kind) { Kind.LANDMARK -> 40; Kind.TOWER -> 20; Kind.BLOCK -> 14; Kind.HOUSE -> 9; else -> 4 }
        repeat(n) {
            bit(Bit.CHUNK, th.x + rnd(-th.w, th.w) / 2, th.y + rnd(-th.d, th.d) / 2, rnd(0f, th.h), wall(th), rnd(3f, 8f))
            if (it % 3 == 0) bit(Bit.DUST, th.x + rnd(-th.w, th.w) / 2, th.y + th.d / 2, rnd(0f, 20f), 0xFFE9DEC9.toInt(), rnd(12f, 24f))
        }
        // Das Haus ist weg, die Sitzung nicht
        if ((th.kind == Kind.HOUSE || th.kind == Kind.BLOCK) && th.variant % 7 == 0 && th.people > 0) {
            th.people--
            val s = spawn(Who.SITTER, th.x, th.y + 6f)
            bubbles += Bubble(s, Jokes.sitter[th.variant % Jokes.sitter.size]); news(News.SITTER, true)
            fx.sound(Sfx.FLUSH, .6f)
        }
        if (big) {
            if (hero?.who?.hollow == true && mine) th.hollow = true else marks += Mark(th.x, th.y, th.w, th.d, wall(th), false)
            repeat(if (mine && has(Tech.TUEREN)) 0 else if (th.kind == Kind.HOUSE) 1 else 2) {
                if (th.people > 0 && persons < MAX_PEOPLE) { th.people--; spawn(Who.PERSON, th.x + rnd(-20f, 20f), th.y + th.d / 2 + 6f).also { it.panic = true; if (th.sick) it.sick = .01f } }
            }
            if (th.people > 0) { if (mine) hero?.ate(th.people); kill(by, th.people); th.people = 0 }
        }
        if (th.kind == Kind.BUDE && th.people > 0) { kill(by, th.people); th.people = 0 }
        if (near) {
            fx.sound(if (big) Sfx.CRUNCH else Sfx.SMALL, if (big) .8f else .45f)
            if (th.kind >= Kind.BLOCK) { shake = max(shake, if (th.kind == Kind.LANDMARK) 12f else 4f); fx.buzz(if (th.kind == Kind.LANDMARK) 120 else 25) }
        }
        if (th.kind != Kind.TREE && th.kind != Kind.CAR && th.kind != Kind.BENCH && th.kind != Kind.WALL && th.kind != Kind.BUDE) grid.broke(th, by)
        if (th.kind == Kind.LANDMARK) { say("WAHRZEICHEN WEG!", th.x, th.y - 60f, YELLOW, true); slow = .45f; kick = 1f; flash = .8f }
    }

    fun carColor(v: Int) = CARS[v % CARS.size]
    /** Nuesse, Spucke, Nadeln, Geldsaecke: fliegt ein Haus an und trifft. */
    internal fun volley(t: Thing, dmg: Float) { shots += Projectile(Shot.NUSS, x, y).also { it.sx = x; it.sy = y; it.tx = t.x; it.ty = t.y + t.d / 2; it.target = t; it.vx = dmg * hpMul; it.flight = .55f; it.z = 30f } }
    internal fun bat(t: Thing) { shots += Projectile(Shot.BAT, x, y).also { it.target = t; it.z = 60f; it.flight = 6f } }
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
            fx.sound(Sfx.KIDS); fx.sound(Sfx.BOING, .4f, rnd(.8f, 1.3f))
        }
        if (ready(Up.REIFEN, dt, 4.4f - .28f * lr)) {
            repeat(1 + lr / 2) {
                val p = if (it % 2 == 0) nearestPerson(0f, 500f) else null
                val a = if (p != null) atan2(p.y - y, p.x - x) else rnd(0f, 6.28f)
                shots += Projectile(Shot.TIRE, x + cos(a) * r, y + sin(a) * r).also { s ->
                    s.vx = cos(a) * 290f; s.vy = sin(a) * 290f; s.flight = 3.2f; s.hits = 3 + lr + if (has(Tech.M_REIFEN)) 4 else 0
                }
            }
            fx.sound(Sfx.TIRE)
        }
        if (ready(Up.HAIE, dt, 5f - .3f * lh)) repeat(1 + lh / 3 + if (has(Tech.M_HAIE)) 1 else 0) {
            nearestThing(r + 5f, 480f, it)?.let { th ->
                shots += Projectile(Shot.SHARK, x, y).also { s -> s.target = th; s.z = r * 2.2f; s.flight = 6f }
            }
        }
        if (ready(Up.TINTE, dt, 8.6f - .5f * lt)) nearestThing(r, 460f, 0)?.let { lob(Shot.SQUID, it.x, it.y + it.d / 2 + 8f, .8f) }
        if (ready(Up.DIXI, dt, 6.4f - .36f * ld)) repeat(if (has(Tech.M_DIXI)) 2 else 1) { n -> nearestThing(r, 460f, n + 1)?.let { lob(Shot.DIXI, it.x, it.y, 1f + n * .15f) } }
        val lo = up(Up.OMAS); val lc = up(Up.KUEHE); val lb = up(Up.TUBA)
        if (ready(Up.OMAS, dt, 7.4f - .4f * lo)) repeat(1 + lo / 4 + if (has(Tech.M_OMAS)) 1 else 0) { n -> nearestThing(r, 460f, n + 1)?.let { lob(Shot.OMA, it.x, it.y + it.d / 2 + 10f, .9f); fx.sound(Sfx.OMA, .6f, rnd(.85f, 1.2f)) } }
        if (ready(Up.KUEHE, dt, 7f - .38f * lc)) nearestThing(r, 480f, 2)?.let { lob(Shot.KUH, it.x, it.y, 1.15f); fx.sound(Sfx.MOO, .7f, rnd(.85f, 1.2f)) }
        if (ready(Up.TUBA, dt, 5.6f - .3f * lb)) {
            val rad = r + 70f + 9f * lb + if (has(Tech.M_TUBA)) 40f else 0f
            rings += Ring(x, y, rad); blast(x, y, rad, (14f + 9f * lb) * if (has(Tech.M_TUBA)) 1.4f else 1f)
            say(if (++uff % 2 == 1) "UFF!" else "TA!", x, y - r * 2f, YELLOW, false)
            fx.sound(Sfx.TUBA, .7f, if (uff % 2 == 1) 1f else 1.33f); shake = max(shake, 3f)
        }
    }

    private var uff = 0

    // ---------------------------------------------------------------- Zwischenfaelle

    private fun incident(e: Event) {
        event = e; eventLeft = e.length; lastEvent = e
        say(e.title, x, y - r * 4.4f, YELLOW, true); news(e.news, true); kick = max(kick, .5f)
        when (e) {
            Event.COWS -> repeat(8) { val a = it * .785f + rnd(0f, .6f); val d = rnd(110f, 290f); lob(Shot.KUH, x + cos(a) * d, y + sin(a) * d, .9f + it * .14f) }
            Event.PIZZA -> { puste = min(maxPuste, puste + maxPuste * .35f); fx.sound(Sfx.BURP) }
            Event.SALE -> fx.sound(Sfx.KACHING)
            Event.DISCO -> fx.sound(Sfx.DISCO, .9f)
            Event.GIANT -> fx.sound(Sfx.SLIDE)
            Event.FART -> puff = 0f
            Event.FULLMOON -> fx.sound(Sfx.DEMON, .7f, .8f)
            Event.VACCINE -> { out.vaccinate(); fx.sound(Sfx.BELL) }
            Event.SERVICE -> { grid.repair(); fx.sound(Sfx.HONK, .7f, .8f) }
            Event.NUTS -> { out.pack(5 + i / 10); fx.sound(Sfx.SQUIRREL) }
            Event.GRAVES -> { val a = rnd(0f, 6.28f); out.rise((x + cos(a) * 240f).coerceIn(30f, size - 30f), (y + sin(a) * 240f).coerceIn(30f, size - 30f), 5 + i / 12); fx.sound(Sfx.ZOMBIE) }
            Event.SHORT -> grid.target(Line.STROM, x, y)?.let { damage(it, 999f * hpMul, Side.STURM) }
            Event.CINEMA -> { out.premiere(Film.entries[rnd.nextInt(Film.entries.size)]); fx.sound(Sfx.TAPE) }
            Event.PAPER -> { for (t in things.filter { it.alive && it.people > 4 && it.dist(x, y) < 520f }.shuffled(rnd).take(14)) if (persons < MAX_PEOPLE) { t.people--; spawn(Who.PERSON, t.x, t.y + t.d / 2 + 8f) }; fx.sound(Sfx.CROWD) }
            Event.BEER -> fx.sound(Sfx.BURP)
        }
        if (e == Event.COWS) fx.sound(Sfx.MOO2)
    }

    private fun events(dt: Float) {
        if (event != null) {
            eventLeft -= dt
            if (event == Event.FART) {
                puff -= dt
                if (puff <= 0f) {
                    puff = rnd(.35f, .9f); fx.sound(if (rnd.nextBoolean()) Sfx.FART else Sfx.FART2, .8f, rnd(.7f, 1.4f))
                    repeat(5) { bit(Bit.DUST, x - vx * .15f + rnd(-14f, 14f), y - vy * .15f + rnd(-14f, 14f), 8f, 0xFFA9C455.toInt(), rnd(12f, 22f)) }
                }
            }
            if (eventLeft <= 0f) event = null
            return
        }
        eventIn -= dt
        if (eventIn > 0f || frenzy > 0f) return
        eventIn = rnd(15f, 24f)
        incident(Event.entries.filter { it != lastEvent && (level.era?.wired != false || it !in MODERN) && (hero == null || it != Event.CINEMA) && (it.needs == null || out.active(it.needs)) }.random(rnd))
    }

    // ---------------------------------------------------------------- Endgegner

    private fun fightBoss(dt: Float) {
        val who = foe ?: return
        bossOuch -= dt
        val b = boss
        if (b == null) {
            if (bossDone || progress < target * .5f) return
            val side = if (x > size / 2) -1f else 1f
            val n = spawn(Who.BOSS, (x + side * 210f).coerceIn(60f, size - 60f), (y + 150f).coerceIn(60f, size - 60f))
            boss = n; bossMax = 300f * hpMul * (1f + min(i, 41) * .012f); n.hp = bossMax; n.timer = 2.4f
            bubbles.clear(); bubbles += Bubble(n, who.intro); talk = 2.6f
            debuts += Debut(who.title, who.intro, 0xFFFF6A5A.toInt(), n.x, n.y, n, null)
            say("ENDGEGNER!", x, y - r * 4.2f, 0xFFFF6A5A.toInt(), true)
            shake = max(shake, 8f); flash = .6f; slow = .6f; fx.sound(Sfx.BOSS); fx.buzz(140); news(News.BOSS, true)
            return
        }
        if (b.hp <= 0f) { koBoss(b); return }
        if (event == Event.DISCO || b.frozen > 0f) { b.vx = 0f; b.vy = 0f; return }
        val dx = x - b.x; val dy = y - b.y; val d = max(1f, hypot(dx, dy))
        // Er baut sich vor dem Sturm auf, damit man sein Gesicht sieht
        val gx = (x + (if (b.x > x) 105f else -105f)).coerceIn(50f, size - 50f) - b.x; val gy = (y + 120f).coerceIn(50f, size - 50f) - b.y
        val gd = max(1f, hypot(gx, gy)); val v = if (gd < 14f) 0f else if (d < 90f) 34f else 74f
        b.vx = gx / gd * v; b.vy = gy / gd * v
        if (b.timer <= 0f && d < 460f) {
            b.timer = max(1.5f, 2.7f - i * .016f)
            shots += Projectile(Shot.TICKET, b.x, b.y).also { s -> s.vx = dx / d * 215f; s.vy = dy / d * 215f; s.flight = 2.6f; s.z = 40f }
            fx.sound(Sfx.HICCUP, .5f, .7f)
            // Goetter zaubern bei jedem zweiten Wurf
            who.magic?.let { q -> if (++spells % 2 == 0) { strikes += Strike(x + vx * .45f, y + vy * .45f, q, 74f, 1.05f, Side.KRIEG); if (b.hp < bossMax * .5f) for (k in -1..1 step 2) strikes += Strike(x + k * 150f, y - 40f, q, 74f, 1.35f, Side.KRIEG) } }
        }
    }

    private var spells = 0
    private fun magic(dt: Float) {
        for (n in strikes.indices) {
            val q = strikes[n]; q.age += dt
            if (q.done || q.age < q.delay) continue
            q.done = true
            val hit = hypot(q.x - x, q.y - y) < q.r + r * .3f && q.by != Side.STURM
            if (hit) {
                puste -= 6f + .1f * hard; shake = max(shake, 8f); fx.buzz(60)
                say(when (q.kind) { Magic.BLITZ -> "BRUZZEL!"; Magic.METEOR -> "RUMMS!"; Magic.FEUER -> "HEISS!"; Magic.FLUT -> "PLATSCH!"; Magic.EIS -> "BIBBER!" }, x, y - r * 3.4f, q.kind.col, true)
                if (q.kind == Magic.EIS) { vx *= .1f; vy *= .1f } else { vx = (x - q.x) * 3f; vy = (y - q.y) * 3f }
            }
            if (q.by == Side.STURM) blast(q.x, q.y, q.r, 52f * hpMul * (1f + .3f * (hero?.special ?: 0)))
            else { for (k in things.indices) { val t = things[k]; if (t.alive && t.kind != Kind.LANDMARK && t.dist(q.x, q.y) < q.r) damage(t, 20f * hpMul, q.by) }
                for (a in actors) if (!a.gone && (a.who == Who.PERSON || a.who == Who.WACHE) && hypot(a.x - q.x, a.y - q.y) < q.r * .7f) shocked(a, q.by) }
            when (q.kind) { Magic.BLITZ -> { bolts += Bolt(q.x, q.y, rnd.nextInt(1000)); flash = max(flash, .35f); fx.sound(Sfx.THUNDER, .5f, 1.2f) }
                Magic.FEUER -> { things.firstOrNull { it.alive && it.kind >= Kind.HOUSE && it.dist(q.x, q.y) < q.r }?.let { ignite(it, q.by) }; fx.sound(Sfx.BOOM, .4f, 1.3f) }
                Magic.FLUT -> { marks += Mark(q.x, q.y, q.r * 1.9f, q.r * 1.3f, 0xFF4FB4E0.toInt(), true); fx.sound(Sfx.SPLASH, .7f, .7f) }; Magic.EIS -> { rings += Ring(q.x, q.y, q.r); fx.sound(Sfx.FREEZE, .6f, .8f) }; Magic.METEOR -> fx.sound(Sfx.BOOM, .5f) }
            repeat(9) { bit(if (it % 2 == 0) Bit.DUST else Bit.CHUNK, q.x + rnd(-30f, 30f), q.y + rnd(-20f, 20f), 8f, q.kind.col, rnd(6f, 13f)) }
        }
        strikes.removeAll { it.age > it.delay + .4f }
    }

    private fun hurtBoss(amount: Float) {
        val b = boss ?: return
        b.hp -= amount
        puste = min(maxPuste, puste + maxPuste * .75f * amount / bossMax)
        if (bossOuch <= 0f) {
            bossOuch = .45f; b.panic = !b.panic
            repeat(4) { bit(Bit.SPARK, b.x, b.y, rnd(30f, 110f), WHITE, 5f) }
            fx.sound(Sfx.BOSS_HIT, .7f, rnd(.8f, 1.25f)); shake = max(shake, 3f)
        }
    }

    private fun koBoss(b: Actor) {
        b.gone = true; boss = null; bossDone = true
        scrap += 40 + i * 4; puste = maxPuste
        flash = 1f; kick = 1f; slow = .8f; shake = max(shake, 13f)
        say("UND TSCHÜSS!", b.x, b.y - 60f, YELLOW, true)
        repeat(50) { bit(Bit.CHUNK, b.x + rnd(-40f, 40f), b.y + rnd(-30f, 30f), rnd(10f, 140f), if (it % 2 == 0) YELLOW else PINK, rnd(4f, 9f)) }
        for (a in actors) if (a.who == Who.GOAT) a.laugh = 3f
        blast(b.x, b.y, 190f, 120f * hpMul)
        fx.sound(Sfx.BOSS_DEAD); fx.sound(Sfx.GOAT_SHORT2); fx.buzz(220); news(News.BOSS_DEAD, true)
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

    internal fun blast(px: Float, py: Float, rad: Float, dmg: Float, by: Side = Side.STURM) {
        for (n in things.indices) { val th = things[n]; if (th.alive && th.dist(px, py) < rad) damage(th, dmg, by) }
        if (by != Side.STURM) return
        for (n in actors.indices) { val a = actors[n]; if (enemy(a) && hypot(a.x - px, a.y - py) < rad) rivalDown(a) else if ((a.who == Who.SOLDAT || a.who == Who.WACHE || a.who == Who.BUERGER) && !a.gone && hypot(a.x - px, a.y - py) < rad) grab(a) else if (a.who == Who.SCHURKE && !a.gone && hypot(a.x - px, a.y - py) < rad + 14f) a.hp -= dmg * .35f }
        for (a in actors) if (a.who == Who.TRUCK && !a.gone && hypot(a.x - px, a.y - py) < rad) hitTruck(a, dmg)
        boss?.let { if (hypot(it.x - px, it.y - py) < rad + 30f) hurtBoss(dmg) }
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
        val rad = (95f + 14f * l) * if (has(Tech.M_KINDER)) 1.25f else 1f; val ice = (3f + .4f * l) * if (has(Tech.M_KINDER)) 1.4f else 1f
        rings += Ring(px, py, rad)
        var goats = 0
        for (a in actors) {
            if (a.gone || hypot(a.x - px, a.y - py) > (if (a.who == Who.GOAT) rad * 2.2f else rad)) continue
            when (a.who) {
                Who.PERSON -> { if (a.frozen <= 0f) peopleShocked++; a.frozen = ice }
                Who.KID, Who.SITTER -> {}
                Who.GOAT -> if (a.laugh <= 0f) {
                    a.laugh = 2.4f; goats++
                    breathe(4f + .4f * l)
                    say("MÄHÄHÄHÄ", a.x, a.y - 34f, WHITE, false)
                }
                Who.BOSS -> a.frozen = 1.2f
                else -> a.frozen = ice
            }
        }
        fx.sound(Sfx.FREEZE, .6f)
        kidsFlown++
        news(if (goats > 0) News.GOATS else News.KIDS)
        if (goats > 0) fx.sound(if (rnd.nextBoolean()) Sfx.GOAT_SHORT else Sfx.GOAT_SHORT2)
    }

    private fun popBrain(a: Actor) {
        a.gone = true
        brains++; kill(Side.STURM, 1)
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
                    a.wet -= dt
                    if (a.high > 0f && !(biting && d < r)) { a.vx = 0f; a.vy = 0f; continue }
                    if (biting && d < r * if (has(Tech.SOG)) 1.05f else .75f) { grab(a); continue }
                    if (event == Event.BEER && !still && d < 520f) { a.vx = -dx / d * 74f; a.vy = -dy / d * 74f; a.x += a.vx * dt; a.y += a.vy * dt; continue }
                    a.panic = started && d < r + 150f && hero?.craft?.meek != true
                    if (still || event == Event.DISCO) { a.vx = 0f; a.vy = 0f }
                    else if (a.panic) { val v = (if (has(Tech.SCHWINDEL)) 66f else 88f) * (if (a.wet > 0f) .55f else 1f); a.vx = dx / d * v; a.vy = dy / d * v }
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
                    sitters++; scrap += 10; breathe(3f); kill(Side.STURM, 1)
                    suck(a.x, a.y, Junk.SITTER, WHITE)
                    say("FRECHHEIT!", a.x, a.y - 30f, WHITE, false)
                    fx.sound(Sfx.FLUSH, .8f, 1.2f)
                    continue
                }
                Who.BOSS, Who.DAEMON, Who.SCHURKE, Who.TORNADO, Who.DOOM -> {}
                // Zaeh: Der Sturm muss eine Weile dranbleiben
                Who.SCHLEIM -> { a.wet -= dt; a.laugh = 0f; if (biting && !ally(Side.SEUCHE) && d < r + 14f) { a.hp -= dt * (if (has(Tech.DESINFEKT)) 1f else .55f); a.laugh = .2f
                    if (a.hp <= 0f) { rivalDown(a); scrap += 20; breathe(9f); say("GESUNDHEIT!", a.x, a.y - 60f, Side.SEUCHE.color, true); fx.sound(Sfx.SPLASH, .9f, .5f); repeat(14) { bit(Bit.SPLASH, a.x, a.y, 24f, Side.SEUCHE.color, 8f) }; continue } } }
                Who.SOLDAT, Who.WACHE, Who.BUERGER -> { a.wet -= dt; if (biting && d < r * .8f) { grab(a); continue } }
                Who.TIER -> {
                    if (hero?.who == Hero.ZIEGE) { if (!a.cursed && a.timer <= 0f) stroll(a, 18f) } else if (started && d < r * .8f) { a.gone = true; scrap += 3; breathe(1.6f); suck(a.x, a.y, Junk.PLANK, 0xFFB98A5A.toInt()); say(Jokes.noise(a.variant), a.x, a.y - 30f, WHITE, false); if (a.cursed) rivals++; fx.sound(Sfx.MOO, .5f, rnd(.6f, 1.6f)); continue }
                    if (!a.cursed) { if (started && d < r + 120f) { a.vx = dx / d * 72f; a.vy = dy / d * 72f } else if (a.timer <= 0f) stroll(a, 18f) }
                }
                Who.ZOMBIE, Who.HOERNCHEN, Who.ZHOERNCHEN, Who.LAMA, Who.RATTE, Who.VIRUS, Who.PILLE, Who.WOLF, Who.VAMP, Who.REICHER, Who.TEUFEL, Who.STREITHAHN, Who.FEUERWEHR -> { a.wet -= dt; if (biting && enemy(a) && d < r * .85f) { rivalDown(a); continue } }
                Who.GOAT -> if (a.cursed) {} else if (a.laugh > 0f) { a.vx = 0f; a.vy = 0f } else if (a.timer <= 0f) stroll(a, 14f)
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

    fun shirt(v: Int) = level.culture.shirt(v)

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
                        else if (enemy(a) && d < 20f) { rivalDown(a); say(if (a.who == Who.HOERNCHEN) "QUIEK" else "PLOPP (LEER)", a.x, a.y - 30f, WHITE, false); fx.sound(Sfx.BRAIN, .5f, 1.3f) }
                        else if (a.who == Who.SCHURKE && d < 34f) { a.hp -= 10f + 5f * up(Up.REIFEN); s.vx = -s.vx; s.vy = -s.vy; s.hits-- }
                        else if (a.who == Who.BOSS && d < 44f) { hurtBoss(24f + 10f * up(Up.REIFEN)); s.vx = -s.vx; s.vy = -s.vy; s.hits-- }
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
                Shot.SHARK, Shot.BAT -> shark(s, dt)
                Shot.NUSS -> { val u = min(1f, s.age / s.flight); s.x = s.sx + (s.tx - s.sx) * u; s.y = s.sy + (s.ty - s.sy) * u; s.z = 30f + 60f * u * (1f - u) * 4f * .5f
                    if (u >= 1f) { s.gone = true; s.target?.let { damage(it, s.vx) }; repeat(4) { bit(Bit.CHUNK, s.x, s.y, 20f, level.hero?.side?.color ?: WHITE, 4f) }; fx.sound(Sfx.SMALL, .35f, 1.4f) } }
                Shot.GUST, Shot.TICKET, Shot.STEIN -> {
                    s.x += s.vx * dt; s.y += s.vy * dt
                    if (s.age > s.flight) s.gone = true
                    else if (hypot(s.x - x, s.y - y) < r * .7f) {
                        s.gone = true
                        if (rnd.nextFloat() < .22f * (hero?.knack(Knack.SCHIRM) ?: 0)) { say("PLING!", x, y - r * 3.2f, WHITE, false); fx.sound(Sfx.PLING, .4f, 1.4f); continue }
                        if (s.type == Shot.STEIN) { puste -= 1.6f + .04f * hard; say("AUA!", x, y - r * 3.2f, WHITE, false); fx.sound(Sfx.BONK, .4f, 1.4f); continue }
                        puste -= 5f + .12f * hard
                        vx += s.vx * .8f; vy += s.vy * .8f
                        shake = max(shake, 3f)
                        say(if (s.type == Shot.TICKET) foe!!.shot else "KALTE LUFT!", x, y - r * 3.4f, 0xFFBFE6F5.toInt(), false)
                        if (s.type == Shot.TICKET) fx.sound(Sfx.BONK, .6f)
                        fx.buzz(30)
                    }
                }
                Shot.KID, Shot.DIXI, Shot.SQUID, Shot.GOAT, Shot.OMA, Shot.KUH -> if (!s.landed) {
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
                    if (s.age > if (has(Tech.M_TINTE)) 4.8f else 3.6f) s.gone = true
                } else if (s.type == Shot.OMA) {
                    if (s.age > 9f) s.gone = true else shark(s, dt)
                } else if (s.type == Shot.KUH) { if (s.age > 2.4f) s.gone = true }
                else s.gone = true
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
            Shot.OMA -> { s.flight = 99f; repeat(3) { bit(Bit.DUST, s.x, s.y, 4f, 0xFFE9DEC9.toInt(), rnd(10f, 16f)) } }
            Shot.KUH -> {
                val l = up(Up.KUEHE)
                blast(s.x, s.y, (64f + 5f * l) * if (has(Tech.M_KUEHE)) 1.33f else 1f, 40f + 22f * l)
                repeat(6) { bit(Bit.DUST, s.x, s.y, 4f, 0xFFE9DEC9.toInt(), rnd(12f, 24f)) }
                say("MUH.", s.x, s.y - 34f, WHITE, false)
                fx.sound(Sfx.MOO2, .7f, rnd(.8f, 1.2f)); shake = max(shake, 5f)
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
        // Omas nutzen dieselbe Zielsuche, nur zu Fuss und mit Handtasche
        val oma = s.type == Shot.OMA; val v = if (oma) 135f else 330f
        s.vx = dx / d * v; s.vy = dy / d * v
        if (oma) s.z = 0f
        if (oma && d > 14f) { s.x += s.vx * dt; s.y += s.vy * dt }
        else if (d > 14f) { s.x += s.vx * dt; s.y += s.vy * dt; s.z += (th.h * .5f - s.z) * min(1f, dt * 4f) }
        else {
            s.tx -= dt
            if (s.tx <= 0f) {
                s.tx = .32f
                s.hits++
                damage(th, if (oma) 18f + 12f * up(Up.OMAS) else 20f + 13f * up(Up.HAIE))
                if (hypot(s.x - x, s.y - y) < 420f) fx.sound(if (oma) Sfx.BONK else Sfx.CHOMP, .7f, if (oma) rnd(.8f, 1.3f) else 1f)
                if (oma && s.hits % 3 == 1) say("BONK", s.x, s.y - 30f, YELLOW, false)
                repeat(4) { bit(Bit.SPARK, s.x, s.y, s.z, WHITE, 3f) }
            }
        }
        if (s.hits >= (if (oma) 9 else 4) || s.age > s.flight) s.gone = true
    }

    // ---------------------------------------------------------------- Deko

    fun say(t: String, px: Float, py: Float, c: Int, big: Boolean) {
        // Zwei Ausrufe gleichzeitig: der neue rueckt nach oben
        val busy = big && texts.any { it.big && it.life > .5f }
        val f = texts[ti++ % texts.size]
        f.text = t; f.x = px; f.y = if (busy) py - 46f else py; f.life = 1.3f; f.color = c; f.big = big
    }

    private fun suck(px: Float, py: Float, t: Junk, c: Int, v: Int = -1) {
        if (hero != null) { if (hypot(px - x, py - y) < 200f) repeat(3) { bit(Bit.CHUNK, px, py, 14f, c, 4f) }; return }
        if (hypot(px - x, py - y) < 260f && sucked.size < 40) sucked += Sucked(px, py, t, c, v)
        orbiter(t, c, v)
    }

    private fun orbiter(t: Junk, c: Int, v: Int = -1) {
        val o = orbit[oi++ % orbit.size]
        o.type = t; o.variant = v; o.ang = rnd(0f, 6.28f); o.h = rnd(.15f, 1f); o.life = rnd(3f, 6f); o.color = c; o.spin = rnd(0f, 360f)
    }

    internal fun bit(t: Bit, px: Float, py: Float, pz: Float, c: Int, s: Float) {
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
            if (p.type != Bit.DUST) { p.vz -= 520f * level.region.theme.gravity * dt; if (p.z < 0f) { p.z = 0f; p.vz = 0f; p.vx *= .8f; p.vy *= .8f } }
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
