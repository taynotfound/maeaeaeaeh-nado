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
    protected fun play(sim: Sim, lazy: Float, keen: Boolean = false): Sim {
        var goal: Thing? = null
        var frame = 0
        while (sim.phase == Phase.RUN && sim.time < 400f) {
            sim.offer?.let { sim.choose(it[frame % 3]) }
            if (goal == null || !goal.alive) goal = sim.things.filter { it.alive && it.kind != Kind.BENCH }
                .minByOrNull { (it.dist(sim.x, sim.y) + 60f) / it.kind.value.coerceAtMost(20) }
            val g = goal!!
            // keen: jagt dem Ziegenwunsch nach, solange die Puste reicht
            val hunt = if (!keen || sim.wishNow >= sim.wishGoal || sim.puste < sim.maxPuste * .45f) null else when (sim.wish) {
                Wish.CARS, Wish.TREES -> sim.things.filter { it.alive && it.kind == (if (sim.wish == Wish.CARS) Kind.CAR else Kind.TREE) }.map { it.x to it.y }
                Wish.PEOPLE, Wish.SITTERS -> sim.actors.filter { it.who == (if (sim.wish == Wish.PEOPLE) Who.PERSON else Who.SITTER) }.map { it.x to it.y }
                Wish.RAGE -> null
            }?.minByOrNull { hypot(it.first - sim.x, it.second - sim.y) }?.takeIf { hypot(it.first - sim.x, it.second - sim.y) < 420f }
            val b = sim.boss
            val dx = (b?.x ?: hunt?.first ?: g.x) - sim.x; val dy = (b?.y ?: hunt?.second ?: g.y) - sim.y; val d = hypot(dx, dy)
            val dream = (frame / 30) % 10 < lazy * 10
            if (d > 12f && !dream) { sim.jx = dx / d; sim.jy = dy / d } else { sim.jx = 0f; sim.jy = 0.0001f }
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
        while (n < World.levels.size && tries < 170) {
            val s = play(Sim(World.levels[n], lv, Mute, n * 977 + 13 + tries), lazy)
            tries++
            clock += s.time
            val won = s.phase == Phase.WON
            coins += if (won) s.scrap else s.scrap / 2
            println("lazy=$lazy L$n k=${s.bestCombo} m=${s.frenzies} ${World.levels[n].city.name} ${s.phase} t=${s.time.toInt()}s puste=${s.puste.toInt()}/${s.maxPuste.toInt()} prog=${(s.progress * 100).toInt()}/${(s.target * 100).toInt()} scrap=${s.scrap} lv=${lv.joinToString("")}")
            if (won) n++ else losses++
            while (true) {
                val u = Up.entries.filter { lv[it.ordinal] < Up.MAX }.minByOrNull { it.cost(lv[it.ordinal]) } ?: break
                val c = u.cost(lv[u.ordinal])
                if (c > coins) break
                coins -= c; lv[u.ordinal]++
            }
        }
        println("== lazy=$lazy: $n Orte, $losses Niederlagen, ${(clock / 60).toInt()} min, Rest $coins, lv=${lv.joinToString("")}")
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

class SimTest : BotTest() {
    @Test fun werNichtsTutVerliert() {
        val s = Sim(World.levels[0], IntArray(Up.entries.size), Mute)
        s.jx = 1f; repeat(60) { s.update(1 / 60f) }
        s.jx = 0f; repeat(60 * 90) { s.update(1 / 60f) }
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
        println("== Wuensche erfuellt: $met von 66, gewonnen $won")
        assertTrue("$met", met >= 45); assertTrue("$won", won >= 55)
    }

    @Test fun derMannAufDemKloLiestWeiter() {
        var sat = 0; var lines = 0
        repeat(5) { val s = play(Sim(World.levels[it], IntArray(Up.entries.size) { 3 }, Mute, 9 + it), .1f); sat += s.sitters + s.actors.count { a -> a.who == Who.SITTER }; if (s.headline.isNotEmpty()) lines++ }
        assertTrue("niemand sass", sat > 0); assertEquals(5, lines)
    }

    @Test fun jederAnlassHatEineSchlagzeile() { for (n in News.entries) for (k in 0..9) assertTrue(Jokes.line(n, k).isNotBlank()) }

    @Test fun weltHat66Orte() {
        assertEquals(66, World.levels.size); assertEquals(World.continents.size, Boss.entries.size)
        assertTrue(World.continents.all { c -> c.regions.sumOf { it.cities.size } == World.PER_CONTINENT })
        assertEquals(66, World.levels.map { it.city.name }.toSet().size)
    }
}
