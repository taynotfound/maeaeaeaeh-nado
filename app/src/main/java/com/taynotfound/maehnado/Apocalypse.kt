package com.taynotfound.maehnado

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Der Weltuntergang der Gegend. Er holt sich Menschen wie jeder andere, nur mit mehr Aufwand. */
class Apocalypse(private val s: Sim, val doom: Doom) {
    var lead: Actor? = null; private set
    var over = false; private set
    val max = 210f * s.hpMul * (1f + min(s.level.index, 41) * .01f)
    private var magic = 2.5f
    private var eat = 0f

    fun update(dt: Float) {
        if (over) return
        val a = lead
        if (a == null) {
            if (s.progress < s.target * .34f || s.boss != null) return
            val x = if (s.x > s.size / 2) s.size * .22f else s.size * .78f
            lead = s.spawn(Who.DOOM, x, (s.y - 160f).coerceIn(80f, s.size - 80f)).also { it.hp = max; it.timer = 1f }
            s.introduce(Side.APOKALYPSE, lead, x, lead!!.y)
            s.say("WELTUNTERGANG!", s.x, s.y - s.r * 4f, doom.col, true); s.news(News.DOOM, true); s.fx.sound(Sfx.DOOM, .8f); s.shake = max(s.shake, 9f); s.fx.buzz(180)
            return
        }
        val d = hypot(a.x - s.x, a.y - s.y)
        if (d < s.r + 30f) {
            a.hp -= s.force * dt; a.laugh = .2f; s.breathe(3.2f * dt)
            if (s.luck() < .2f) s.bit(Bit.SPARK, a.x, a.y, 30f + s.luck() * 60f, Sim.WHITE, 5f)
        }
        if (a.hp <= 0f) { cancel(a); return }
        if (a.frozen > 0f || s.event == Event.DISCO) { a.vx = 0f; a.vy = 0f; return }
        a.bite -= dt; magic -= dt; eat -= dt
        val t = a.aim
        if (t == null || !t.alive || t.people <= 0) { a.aim = s.out.house(a.x, a.y) { it.dist(s.x, s.y) > 60f } ?: s.out.house(a.x, a.y); a.vx = 0f; a.vy = 0f }
        else if (t.dist(a.x, a.y) > 34f) { val q = max(1f, hypot(t.x - a.x, t.y - a.y)); a.vx = (t.x - a.x) / q * 50f; a.vy = (t.y - a.y) / q * 50f }
        else {
            a.vx = 0f; a.vy = 0f
            if (a.bite <= 0f) { a.bite = 1.9f; s.out.reap(t, Side.APOKALYPSE, 2); s.damage(t, t.maxHp * .22f, Side.APOKALYPSE); s.shake = max(s.shake, if (d < 320f) 3f else 0f); if (doom.magic == Magic.FEUER) s.ignite(t, Side.APOKALYPSE) }
        }
        if (magic <= 0f) {
            magic = max(1.7f, 3.4f - s.level.index * .015f)
            // Jeder zweite Einschlag gilt dir, der andere der Stadt
            if (s.luck() < .5f) s.strikes += Strike(s.x + s.vx * .5f, s.y + s.vy * .5f, doom.magic, 78f, 1.15f, Side.APOKALYPSE)
            else s.out.house(a.x + (s.luck() - .5f) * 500f, a.y + (s.luck() - .5f) * 500f)?.let { s.strikes += Strike(it.x, it.y, doom.magic, 78f, 1.15f, Side.APOKALYPSE) }
        }
    }

    private fun cancel(a: Actor) {
        a.gone = true; lead = null; over = true; s.rivals++; s.doomed = true
        s.addScrap(45 + s.level.index * 3); s.puste = min(s.maxPuste, s.puste + s.maxPuste * .5f); s.dna += 4
        s.flash = 1f; s.kick = 1f; s.slow = .6f; s.shake = max(s.shake, 12f)
        for (k in 0 until 40) s.bit(if (k % 2 == 0) Bit.CHUNK else Bit.DUST, a.x + (s.luck() - .5f) * 70f, a.y + (s.luck() - .5f) * 40f, s.luck() * 110f, if (k % 2 == 0) doom.col else 0xFFFFD3E6.toInt(), 8f)
        s.say("WELTUNTERGANG ABGESAGT!", a.x, a.y - 80f, Sim.YELLOW, true); s.say(doom.gone, a.x, a.y - 30f, Sim.WHITE, false)
        s.fx.sound(Sfx.BOSS_DEAD); s.fx.sound(Sfx.GIGGLE, .8f, .7f); s.fx.buzz(200); s.news(News.DOOM_OFF, true)
    }
}
