package com.taynotfound.maehnado

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/** Ein mittelmaessig begabter Bot, der auch ganze Kampagnen durchspielt. */
abstract class BotTest {
    protected object Mute : Fx {
        override fun sound(s: Sfx, vol: Float, rate: Float) {}
        override fun buzz(ms: Long) {}
    }

    /** lazy: Anteil der Zeit, in der der Bot traeumt und nicht steuert. */
    protected fun play(sim: Sim, lazy: Float, keen: Boolean = false, press: Boolean = false): Sim {
        var goal: Thing? = null
        var frame = 0
        while (sim.phase == Phase.RUN && sim.time < 400f) {
            sim.offer?.let { sim.choose(it[frame % 3]) }
            if (goal == null || !goal.alive) goal = sim.things.filter { it.alive && it.kind != Kind.BENCH && sim.hero?.craft?.spares(it) != true }
                .minByOrNull { (it.dist(sim.x, sim.y) + 60f) / it.kind.value.coerceAtMost(20) }
            val g = goal!!
            // keen: jagt dem Ziegenwunsch nach, solange die Puste reicht
            val hunt = if (!keen || sim.wishNow >= sim.wishGoal || sim.puste < sim.maxPuste * .45f) null else when (sim.wish) {
                Wish.CARS, Wish.TREES -> sim.things.filter { it.alive && it.kind == (if (sim.wish == Wish.CARS) Kind.CAR else Kind.TREE) }.map { it.x to it.y }
                Wish.PEOPLE, Wish.SITTERS -> sim.actors.filter { it.who == (if (sim.wish == Wish.PEOPLE) Who.PERSON else Who.SITTER) }.map { it.x to it.y }
                Wish.RAGE -> null
            }?.minByOrNull { hypot(it.first - sim.x, it.second - sim.y) }?.takeIf { hypot(it.first - sim.x, it.second - sim.y) < 420f }
            val b = sim.boss ?: sim.apocalypse?.lead
            // Erbgut und Stargaeste nimmt auch der Bot mit, wenn sie nah sind
            val near = sim.orbs.firstOrNull { hypot(it.x - sim.x, it.y - sim.y) < 160f }?.let { it.x to it.y } ?: sim.actors.firstOrNull { (it.who == Who.SCHURKE || it.who == Who.DAEMON) && hypot(it.x - sim.x, it.y - sim.y) < 300f }?.let { it.x to it.y }
            val dx = (b?.x ?: hunt?.first ?: near?.first ?: g.x) - sim.x; val dy = (b?.y ?: hunt?.second ?: near?.second ?: g.y) - sim.y; val d = hypot(dx, dy)
            val dream = (frame / 30) % 10 < lazy * 10
            if (d > 12f && !dream) { sim.jx = dx / d; sim.jy = dy / d } else { sim.jx = 0f; sim.jy = 0.0001f }
            if (press && frame % 20 == 0) sim.press()
            sim.update(1 / 60f)
            frame++
        }
        return sim
    }

    protected fun campaign(lazy: Float): Int {
        val lv = IntArray(Up.entries.size)
        var coins = 0
        var losses = 0
        var tries = 0
        var n = 0
        var clock = 0f
        var dna = 0; val tech = HashSet<Tech>(); val films = HashSet<Film>()
        while (n < World.levels.size && tries < World.levels.size * 2) {
            val s = play(Sim(World.levels[n], lv, Mute, n * 977 + 13 + tries, tech, films), lazy)
            tries++
            clock += s.time
            val won = s.phase == Phase.WON
            coins += if (won) s.scrap else s.scrap / 2
            films += s.out.caught; dna += s.dna + if (won) 6 + n / 12 else 0
            println("lazy=$lazy L$n k=${s.kills.joinToString("/")} v${s.population} lost=${s.lostTo} dna=$dna tech=${tech.size} film=${films.size} boom=${s.grid.booms} riv=${s.rivals} ${World.levels[n].city.name} ${s.phase} t=${s.time.toInt()}s puste=${s.puste.toInt()}/${s.maxPuste.toInt()} prog=${(s.progress * 100).toInt()}/${(s.target * 100).toInt()} scrap=${s.scrap} lv=${lv.joinToString("")}")
            if (won) n++ else losses++
            while (true) {
                val k = Tech.entries.filter { it !in tech && it.parent.let { p -> p == null || p in tech } && (it.genre == null || films.any { f -> f.genre == it.genre }) && (it.up == null || lv[it.up.ordinal] > 0) }.minByOrNull { it.cost } ?: break
                if (k.cost > dna) break
                dna -= k.cost; tech += k
            }
            while (true) {
                val u = Up.entries.filter { lv[it.ordinal] < Up.MAX }.minByOrNull { it.cost(lv[it.ordinal]) } ?: break
                val c = u.cost(lv[u.ordinal])
                if (c > coins) break
                coins -= c; lv[u.ordinal]++
            }
        }
        println("== lazy=$lazy: $n Orte, $losses Niederlagen, ${(clock / 60).toInt()} min, Rest $coins, Technik ${tech.size}, Filme ${films.size}, Erbgut $dna, lv=${lv.joinToString("")}")
        assertEquals("Kampagne nicht schaffbar", World.levels.size, n)
        return losses
    }
}

class GoodCampaignTest : BotTest() {
    @Test fun guterBotSchafftKampagne() = assertTrue(campaign(.1f) <= 15)
}

class LazyCampaignTest : BotTest() {
    @Test fun traeumerSchafftKampagneMitNiederlagen() = assertTrue(campaign(.4f) >= 3)
}

/** Leitungen, Rivalen, Forschung: jede Regel einzeln. */
class OutbreakTest : BotTest() {
    private fun sim(level: Int = 0, vararg k: Tech) = Sim(World.atlas[level], IntArray(Up.entries.size), Mute, 7, k.toSet()).also { it.jx = .001f }
    private fun Sim.run(sec: Float) = repeat((sec * 60).toInt()) { puste = maxPuste; offer?.let { choose(it[0]) }; update(1 / 60f) }

    @Test fun mastWegMachtAllesDahinterDunkel() {
        val s = sim(); s.run(.1f)
        val list = s.grid.nodes[Line.STROM.ordinal].filterNotNull(); assertTrue(list.all { it.on })
        val hub = list.first { q -> q.parent >= 0 && list.any { it.parent == q.cell } }; val child = list.first { it.parent == hub.cell }
        s.damage(hub.thing, 9999f)
        assertTrue(!hub.on && !child.on); assertTrue(list.first { it.parent < 0 }.on)
        assertTrue(s.grid.hazards.any { it.line == Line.STROM })
    }
    @Test fun ohneKraftwerkFaelltDasWasserAus() {
        val s = sim(); s.run(.1f); s.damage(s.grid.plants[0]!!, 9999f)
        assertEquals(0f, s.grid.share(Line.STROM), 0f); assertTrue(s.grid.share(Line.WASSER) > 0f)
        s.run(9f); assertTrue(s.grid.dry); assertEquals(0f, s.grid.share(Line.WASSER), 0f)
    }
    @Test fun gasUndFunkeExplodieren() {
        val s = sim(); s.run(.1f); s.grid.leak(Line.GAS, 300f, 300f, Side.STURM, 1f); s.run(2f); assertEquals(0, s.grid.booms)
        s.grid.leak(Line.STROM, 310f, 300f, Side.STURM, 1f); s.run(1f); assertTrue(s.grid.booms > 0)
    }
    @Test fun feuerGehtNurMitWasserAus() {
        fun burn(dry: Boolean): Boolean { val s = sim(); s.run(.1f); if (dry) s.damage(s.grid.plants[1]!!, 9999f); val t = s.things.first { it.kind == Kind.BLOCK || it.kind == Kind.TOWER || it.kind == Kind.HOUSE }; s.ignite(t, Side.ZIEGE); assertTrue(t.fire > 0f); s.run(6.8f); return t.fire > 0f || !t.alive }
        assertTrue(!burn(false)); assertTrue(burn(true))
    }
    @Test fun stoerdienstFlickt() { val s = sim(); s.run(.1f); val q = s.grid.nodes[0].filterNotNull().first { it.parent >= 0 }; s.damage(q.thing, 9999f); assertTrue(!q.on); assertTrue(s.grid.repair() > 0); assertTrue(q.on) }
    @Test fun zombieBeisstEichhoernchen() {
        val s = sim(4); s.run(.1f); val h = s.spawn(Who.HOERNCHEN, 60f, 60f); s.spawn(Who.ZOMBIE, 62f, 60f); s.out.turn(h); s.run(.05f)
        assertTrue(s.actors.any { it.who == Who.ZHOERNCHEN })
    }
    @Test fun sturmFrisstZombiesUndEichhoernchen() {
        val s = sim(4); s.run(.1f); val a = s.spawn(Who.ZOMBIE, s.x, s.y); val b = s.spawn(Who.HOERNCHEN, s.x, s.y); val n = s.rivals; s.run(.1f)
        assertTrue(a.gone && b.gone); assertTrue(s.rivals >= n + 2)
    }
    @Test fun jederSchurkeTutWasUndLaesstSichFangen() {
        for (f in Film.entries) {
            val s = sim(20); s.run(.1f); s.out.premiere(f); s.x = 40f; s.y = 40f
            val a = s.actors.last { it.film == f }; val before = s.kills[f.genre.side.ordinal]; val broken = s.things.count { !it.alive }
            repeat(60 * 25) { s.puste = s.maxPuste; s.x = 40f; s.y = 40f; s.update(1 / 60f) }
            assertTrue("$f untaetig", s.kills[f.genre.side.ordinal] > before || s.things.count { !it.alive } > broken)
            a.x = s.x; a.y = s.y; a.hp = .1f; s.run(.1f); assertTrue("$f nicht gefangen", f in s.out.caught); assertTrue(s.dna >= 6)
        }
    }
    @Test fun rivaleVornHeisstVerloren() {
        val s = sim(9); s.run(.1f); s.kill(Side.ZOMBIES, (s.crowd * s.target).toInt() + 1); s.run(.05f)
        assertEquals(Phase.LOST, s.phase); assertEquals(Side.ZOMBIES, s.lostTo)
    }
    @Test fun jederFilmHatEinenOrtUndJedeGattungEinenFilm() {
        assertTrue(Film.entries.size >= 100); assertEquals(Film.entries.size, Film.entries.map { it.title }.toSet().size); assertTrue(Look.entries.all { l -> Film.entries.any { it.look == l } }); assertTrue(Genre.entries.all { g -> Film.entries.any { it.genre == g } && Tech.entries.any { it.genre == g } })
        val met = World.levels.flatMap { Film.at(it.place) }.toSet(); assertEquals(Film.entries.toSet() - met, emptySet<Film>())
        for (r in 0 until 22) assertTrue("Region $r", Film.entries.any { r in it.regions } || r == 21)
    }
    @Test fun forschungsbaumIstVollstaendigErreichbar() {
        val got = HashSet<Tech>(); var n = -1
        while (n != got.size) { n = got.size; Tech.entries.filter { it.parent == null || it.parent in got }.forEach { got += it } }
        assertEquals(Tech.entries.size, got.size); assertTrue(Tech.entries.groupBy { Triple(it.branch, it.col, it.row) }.all { it.value.size == 1 })
        println("== Forschung gesamt: ${Tech.entries.sumOf { it.cost }} Erbgut")
    }
}

abstract class CountTest : BotTest() {
    /** Jeder Ort, jedes DLC, jedes Bild: Gefangene, Verlorene und Uebrige ergeben immer alle Einwohner. */
    protected fun count(part: Int) {
        for (l in (World.levels + Dlc.entries.flatMap { it.levels }).filterIndexed { n, _ -> n % 4 == part }) {
            val s = Sim(l, IntArray(Up.entries.size) { 3 }, Mute, 5)
            while (s.phase == Phase.RUN && s.time < 60f) {
                s.offer?.let { s.choose(it[0]) }
                val g: Ent? = s.boss ?: s.apocalypse?.lead ?: s.things.filter { it.alive }.minByOrNull { it.dist(s.x, s.y) }
                if (g != null) { val d = hypot(g.x - s.x, g.y - s.y).coerceAtLeast(1f); s.jx = (g.x - s.x) / d; s.jy = (g.y - s.y) / d }
                s.update(1 / 60f)
                val left = s.things.sumOf { if (it.alive) it.people else 0 } + s.actors.count { it.who.human && !it.gone }
                assertEquals("${l.city.name} ${l.dlc} t=${s.time}", s.population, s.kills.sum() + left)
            }
        }
    }
}
class CountATest : CountTest() { @Test fun niemandWirdDoppeltGezaehltA() { count(0); count(1) } }
class CountBTest : CountTest() { @Test fun niemandWirdDoppeltGezaehltB() { count(2); count(3) } }

class SimTest : BotTest() {
    @Test fun werNichtsTutVerliert() {
        val s = Sim(World.levels[0], IntArray(Up.entries.size), Mute)
        s.jx = 1f; repeat(60) { s.update(1 / 60f) }
        s.jx = 0f; repeat(60 * 90) { s.offer?.let { o -> s.choose(o[0]) }; s.update(1 / 60f) }
        assertEquals(Phase.LOST, s.phase)
    }

    @Test fun kinderMachenSchockstarreUndZiegenLachen() {
        val lv = IntArray(Up.entries.size).also { it[Up.KINDER.ordinal] = 3 }
        var goats = 0; var shocked = 0
        val fx = object : Fx {
            override fun sound(s: Sfx, vol: Float, rate: Float) { if (s == Sfx.GOAT_SHORT || s == Sfx.GOAT_SHORT2) goats++ }
            override fun buzz(ms: Long) {}
        }
        repeat(4) { shocked += play(Sim(World.levels[it], lv, fx), .1f).peopleShocked }
        assertTrue("niemand erstarrt", shocked > 0)
        assertTrue("keine Ziege lacht", goats > 0)
    }

    @Test fun reifenLassenGehirnePlatzen() {
        val lv = IntArray(Up.entries.size).also { it[Up.REIFEN.ordinal] = 4 }
        assertTrue(play(Sim(World.levels[2], lv, Mute), .1f).brains > 0)
    }

    @Test fun derMannAufDemKloLiestWeiter() {
        var sat = 0; var lines = 0
        repeat(5) { val s = play(Sim(World.levels[it], IntArray(Up.entries.size) { 3 }, Mute, 9 + it), .1f); sat += s.sitters + s.actors.count { a -> a.who == Who.SITTER }; if (s.headline.isNotEmpty()) lines++ }
        assertTrue("niemand sass", sat > 0); assertEquals(5, lines)
    }

    @Test fun jederAnlassHatEineSchlagzeile() { for (n in News.entries) for (k in 0..9) assertTrue(Jokes.line(n, k).isNotBlank()) }

    @Test fun achtzehnReisenUmDieWelt() {
        assertEquals(18, World.trips.size); assertEquals(World.levels.size, World.trips.sumOf { it.levels.size }); println("== Orte ${World.levels.size}, je Reise ${World.trips.map { it.levels.size }}")
        assertEquals(78, World.atlas.size); assertTrue(World.continents.all { c -> c.regions.sumOf { it.cities.size } == World.PER_CONTINENT })
        World.levels.forEachIndexed { n, l -> assertEquals(n, l.nr); assertTrue(l === World.trips[l.trip].levels[n - World.trips[l.trip].levels[0].nr]) }
        assertTrue(World.trips.all { it.last.bosses.isNotEmpty() }); assertEquals(Boss.entries.toSet(), World.levels.flatMap { it.bosses }.toSet())
        assertEquals(listOf(World.ATLANTIS, World.WEIHNACHT, World.VELTHAR), World.trips.filter { it.realm >= 0 }.map { it.realm }); assertTrue(World.trips.last().velthar)
        assertEquals("Namen doppelt in einer Reise", 0, World.trips.sumOf { t -> t.levels.size - t.levels.map { it.city.name }.toSet().size })
    }
    @Test fun jedeKulturHatIhrHoellentor() { for (c in Culture.entries) { assertTrue(Gate.of(c).title.isNotBlank()); assertTrue("$c spricht nicht", Talk.herald(c).me.isNotBlank()) }; assertEquals(Culture.entries.size, Gate.entries.sumOf { it.of.size }); assertEquals(Hero.entries.size * 4, Skill.entries.size) }
    @Test fun hoellentorGehtAufUndZu() {
        val s = Sim(World.levels[6], IntArray(Up.entries.size) { 2 }, Mute, 3); s.jx = .001f; repeat(30) { s.update(1 / 60f) }; s.kill(Side.STURM, 0); var f = 0
        while (!s.inferno.open && f++ < 60 * 120 && s.phase == Phase.RUN) { s.puste = s.maxPuste; s.offer?.let { s.choose(it[0]) }; val g = s.things.filter { it.alive && it.kind >= Kind.HOUSE }.minByOrNull { it.dist(s.x, s.y) }!!; val d = hypot(g.x - s.x, g.y - s.y).coerceAtLeast(1f); s.jx = (g.x - s.x) / d; s.jy = (g.y - s.y) / d; s.update(1 / 60f) }
        assertTrue("kein Tor", s.inferno.open); assertTrue(s.debuts.any { it.gate }); s.x = s.inferno.x; s.y = s.inferno.y; s.offer?.let { s.choose(it[0]) }; s.update(1 / 60f); assertTrue(s.inferno.shut && s.inferno.blaze > 0f)
    }
    @Test fun ortErinnertSich() {
        val m = HashMap<String, Int>(); val st = java.lang.reflect.Proxy.newProxyInstance(Store::class.java.classLoader, arrayOf(Store::class.java)) { _, me, a -> when (me.name) { "note" -> if (a.size == 1) m[a[0]] ?: 0 else { m[a[0] as String] = a[1] as Int; null }; "getUnlocked" -> 20; else -> null } } as Store
        val c = Chronicle(st); val l = World.levels[3]; assertEquals(0, c.past(l).visits); val s = play(Sim(l, IntArray(Up.entries.size) { 4 }, Mute, 5), .1f); c.remember(s)
        val p = c.past(l); assertEquals(1, p.visits); assertTrue(p.taken > 0); assertTrue(p.ruin > 0f); repeat(9) { c.remember(play(Sim(World.levels[0], IntArray(Up.entries.size) { 9 }, Mute, it), .1f)) }; assertEquals("wieder aufgebaut", 0f, c.ruin(l), 0f); assertEquals(3, c.reports().size.coerceAtLeast(3))
        val again = Sim(l, IntArray(Up.entries.size), Mute, 5, past = p); assertTrue(again.memorial != null); assertTrue(again.things.any { it.kind == Kind.HOUSE && it.tier < 2 })
    }
    @Test fun krieghetztUndHaeuserBleibenStehen() {
        val s = Sim(Dlc.KRIEG.levels[0], heroGear(Dlc.KRIEG.levels[0]), Mute, 5); s.jx = .001f; s.update(1 / 60f); val h = s.things.filter { it.alive && it.kind >= Kind.HOUSE && it.people > 3 }.minByOrNull { it.dist(s.x, s.y) }!!; s.x = h.x; s.y = h.y + 120f; assertTrue(s.out.incite(h, 2)); val was = s.kills[0]
        repeat(60 * 14) { s.puste = s.maxPuste; s.offer?.let { s.choose(it[0]) }; s.jx = 0f; s.jy = 0f; s.update(1 / 60f) }; assertTrue("niemand zieht weg", s.kills[0] > was)
    }
}

class WishTest : BotTest() {
    @Test fun ziegenwunschIstUeberallErfuellbar() {
        var met = 0; var won = 0
        for (l in World.levels) {
            val lv = IntArray(Up.entries.size) { minOf(Up.MAX, (l.index + 2) / 3) }
            val s = Sim(l, lv, Mute, 5)
            val there = when (s.wish) {
                Wish.CARS -> s.things.count { it.kind == Kind.CAR }
                Wish.TREES -> s.things.count { it.kind == Kind.TREE }
                Wish.PEOPLE -> s.actors.count { it.who == Who.PERSON }
                Wish.SITTERS -> s.things.count { (it.kind == Kind.HOUSE || it.kind == Kind.BLOCK) && it.variant % 7 == 0 }
                Wish.RAGE -> 99
            }
            play(s, .1f, keen = true)
            if (s.phase == Phase.WON) won++
            println("== Wunsch ${l.city.name}: ${s.wish} ${s.wishNow}/${s.wishGoal}, vorhanden $there")
            assertTrue("${l.city.name}: ${s.wish} $there fuer ${s.wishGoal}", there >= s.wishGoal * 1.3f)
            if (s.wishNow >= s.wishGoal) met++
        }
        println("== Wuensche erfuellt: $met von ${World.levels.size}, gewonnen $won")
        assertTrue("$met", met >= World.levels.size * 2 / 3); assertTrue("$won", won >= World.levels.size * 4 / 5)
    }

}

/** Alle DLCs mit dem Durchschnittsbot. */
class DlcTest : BotTest() {
    private fun run(l: Level, press: Boolean = false): Int { var lost = 0
        val lv = if (l.hero != null) heroGear(l) else IntArray(Up.entries.size) { minOf(Up.MAX, 1 + (l.index + 1) / 4) }
        for (seed in 1..6) { val s = play(Sim(l, lv, Mute, seed * 91 + l.key), .15f, press = press)
            println("dlc=${l.dlc} $press ${l.nr} ${l.city.name} L${l.index} k=${s.kills.joinToString("/")} v${s.population} ${s.phase} an=${s.lostTo} t=${s.time.toInt()} puste=${s.puste.toInt()}/${s.maxPuste.toInt()} prog=${(s.progress * 100).toInt()}/${(s.target * 100).toInt()} doom=${s.doomed} boss=${s.boss != null} gebaut=${s.council.built}")
            if (s.phase == Phase.WON) return lost; lost++ }
        return 9 }
    private fun pack(vararg d: Dlc) { val bad = d.flatMap { q -> q.levels.map { it to maxOf(run(it), if (it.hero != null) run(it, true) else 0) } }; println("== DLC " + bad.joinToString { "${it.first.dlc}${it.first.nr}:${it.second}" }); assertTrue(bad.filter { it.second == 9 }.joinToString { it.first.dlc!!.title + " " + it.first.city.name }, bad.none { it.second == 9 }) }
    @Test fun nacht() = pack(Dlc.SUPERNATURAL, Dlc.ZOMBIES, Dlc.ZIEGE, Dlc.HOERNCHEN)
    @Test fun krankheit() = pack(Dlc.SEUCHE, Dlc.LAMAS, Dlc.RATTEN, Dlc.VIREN)
    @Test fun gesellschaft() = pack(Dlc.DROGEN, Dlc.REICHE, Dlc.KRIEG)
    @Test fun menschen() = pack(Dlc.MENSCHEN)
    @Test fun schluesselSindEindeutig() { val k = (World.levels + Dlc.entries.flatMap { it.levels }).map { it.key }; assertEquals(k.size, k.toSet().size) }
}
