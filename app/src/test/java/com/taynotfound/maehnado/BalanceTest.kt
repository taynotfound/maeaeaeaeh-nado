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
    protected fun play(sim: Sim, lazy: Float): Sim {
        var goal: Thing? = null
        var frame = 0
        while (sim.phase == Phase.RUN && sim.time < 400f) {
            sim.offer?.let { sim.choose(it[frame % 3]) }
            if (goal == null || !goal.alive) goal = sim.things.filter { it.alive && it.kind != Kind.BENCH }
                .minByOrNull { (it.dist(sim.x, sim.y) + 60f) / it.kind.value.coerceAtMost(20) }
            val g = goal!!
            val dx = g.x - sim.x; val dy = g.y - sim.y; val d = hypot(dx, dy)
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
        while (n < World.levels.size && tries < 110) {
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

    @Test fun weltHat42Orte() {
        assertEquals(42, World.levels.size)
        assertTrue(World.continents.all { c -> c.regions.sumOf { it.cities.size } == World.PER_CONTINENT })
        assertEquals(42, World.levels.map { it.city.name }.toSet().size)
    }
}
