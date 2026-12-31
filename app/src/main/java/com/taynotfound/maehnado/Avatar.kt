package com.taynotfound.maehnado

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Besondere Faehigkeiten der DLC-Figuren. Wie sie laufen und was ihr Knopf tut, steht in Craft.kt. */
class Avatar(private val s: Sim, val who: Hero) {
    val craft = Craft.of(s, who)
    /** Stufen aus der Auswahl beim Aufstieg. */
    var appetite = 0; var special = 0
    /** Ohne Waffen muss der Hunger reichen; der eine frisst dafuer kraeftiger als der andere. */
    val might = MIGHT[who.ordinal]
    /** Laufzeit bis zur naechsten Spezialitaet, 0..1 fuer die Anzeige. */
    var load = 0f; private set
    /** Guenthers Hutstapel. */
    var hats = 0; private set
    var seen = 0f; private set
    /** Verstaerkung, die gerade noch zieht (Werwolf heult, Pille droehnt). */
    var hot = 0f; private set
    private var tick = 0f
    private var detlef: Actor? = null

    /** Wie viel schneller Haeuser leer werden. */
    fun bite(t: Thing): Float {
        var k = (1f + .22f * appetite) * craft.bite(t)
        if (who == Hero.RATTE) k *= if (!s.grid.on(Line.STROM, t.x, t.y)) 1.7f else .95f
        if (who == Hero.LAMA && seen > 0f) k = 0f
        if (who == Hero.WERWOLF && (hot > 0f || s.event == Event.FULLMOON)) k *= 1.6f
        return k
    }

    fun drop(n: Int) { hats = max(0, hats - n) }
    /** Detlef schaut woanders hin. */
    fun distract(t: Float) { seen = 0f; detlef?.let { it.high = t; it.vx = -it.vx; it.vy = -it.vy } }

    fun ate(n: Int) {
        craft.ate(n)
        if (who == Hero.LAMA) { val old = hats; hats = min(30, hats + n); if (hats / 5 > old / 5) { s.addScrap(hats / 2); s.say("$hats HÜTE!", s.x, s.y - 90f - hats * 2, Sim.YELLOW, false) } }
        if (who == Hero.VAMPIR) s.breathe(.3f * n)
        if (who == Hero.REICHER) s.addScrap(n / 2)
    }

    fun pack(n: Int) = repeat(n) { k -> val a = k * 2.4f; s.spawn(mate(), (s.x + cos(a) * 60f).coerceIn(10f, s.size - 10f), (s.y + sin(a) * 60f).coerceIn(10f, s.size - 10f)).also { it.timer = 0f; if (who == Hero.ZIEGE) { it.cursed = true; it.bite = 1f }; if (who == Hero.REITER) it.loot = 0; if (who == Hero.LAMA) it.loot = 0; if (who == Hero.SEUCHE) it.loot = 1 } }
    private fun mate() = when (who) {
        Hero.ZOMBIE -> Who.ZOMBIE; Hero.ZIEGE -> Who.TIER; Hero.HOERNCHEN -> Who.HOERNCHEN; Hero.SEUCHE -> Who.SCHLEIM; Hero.VIRUS -> Who.VIRUS; Hero.LAMA -> Who.LAMA; Hero.RATTE -> Who.RATTE
        Hero.PILLE -> Who.PILLE; Hero.REICHER -> Who.REICHER; Hero.REITER -> Who.HOERNCHEN; Hero.WERWOLF -> Who.WOLF; Hero.VAMPIR -> Who.VAMP
    }

    fun update(dt: Float) {
        hot = max(0f, hot - dt); seen = max(0f, seen - dt)
        load = min(1f, load + dt / (who.every / (1f + .18f * special)))
        tick -= dt; if (tick <= 0f) { tick = .3f; aura() }
        if (who == Hero.LAMA) watch(dt)
        if (load >= 1f && s.things.any { it.alive && it.kind >= Kind.HOUSE && it.dist(s.x, s.y) < 380f } && !craft.aloft) { load = 0f; fire() }
        craft.update(dt)
    }

    private inline fun near(rad: Float, f: (Actor) -> Unit) { for (n in s.actors.indices) { val a = s.actors[n]; if (!a.gone && hypot(a.x - s.x, a.y - s.y) < rad) f(a) } }
    private fun homes(n: Int, rad: Float) = s.things.filter { it.alive && it.kind >= Kind.HOUSE && it.dist(s.x, s.y) < rad }.sortedBy { it.dist(s.x, s.y) }.take(n)

    /** Was staendig um die Figur herum passiert. */
    private fun aura() {
        when (who) {
            Hero.ZIEGE -> near(s.r + 130f) { if ((it.who == Who.TIER || it.who == Who.GOAT) && !it.cursed) { it.cursed = true; it.bite = 1f; s.say("JA, MEISTER", it.x, it.y - 30f, Side.ZIEGE.color, false) } }
            Hero.SEUCHE -> { for (t in homes(2, s.r + 20f)) if (!t.sick) s.out.infect(t); near(s.r + 60f) { if (it.who == Who.PERSON && it.sick <= 0f) it.sick = 7f } }
            Hero.PILLE -> near(s.r + 95f) { if (it.who == Who.PERSON) { it.high += .3f; if (it.high > 7f) { it.gone = true; s.kill(Side.STURM, 1); s.say("UMGEKIPPT", it.x, it.y - 26f, Side.DROGEN.color, false) } } }
            Hero.ZOMBIE -> near(s.r) { if (it.who == Who.SOLDAT || it.who == Who.WACHE) s.out.turn(it) }
            else -> {}
        }
    }

    /** Detlef taucht auf und guckt. Wer dabei frisst, verliert Huete. */
    private fun watch(dt: Float) {
        val d = detlef
        if (d == null || d.gone) { val a = s.luck() * 6.28f; detlef = s.spawn(Who.LAMA, (s.x + cos(a) * 260f).coerceIn(20f, s.size - 20f), (s.y + sin(a) * 260f).coerceIn(20f, s.size - 20f)).also { it.loot = -1; it.timer = 0f }; return }
        val q = hypot(d.x - s.x, d.y - s.y); val v = max(1f, hypot(d.vx, d.vy))
        if (seen <= 0f && d.high <= 0f && q < 210f && d.frozen <= 0f && ((s.x - d.x) * d.vx + (s.y - d.y) * d.vy) > .72f * q * v) {
            if (hypot(s.vx, s.vy) < 45f) { d.high = 5f; hats = min(30, hats + 1); s.say("ICH GRASE NUR. +1 HUT", s.x, s.y - 100f, Side.LAMAS.color, true); return }
            seen = 1.1f; d.high = 5f; val lost = min(3, hats); hats -= lost
            s.bubbles += Bubble(d, "GÜNTHER!!"); s.say(if (lost > 0) "ERWISCHT! -$lost HÜTE" else "ICH KAU KAUGUMMI!", s.x, s.y - 100f, Sim.WHITE, true); s.fx.sound(Sfx.LAMA, .8f, 1.3f)
        }
        d.high -= dt
    }

    private fun fire() {
        val k = 1f + .3f * special; s.say(who.special, s.x, s.y - 110f, who.side.color, true)
        when (who) {
            Hero.ZOMBIE -> { s.out.rise(s.x + 40f, s.y + 20f, 3 + special); wave(150f, 34f * k); s.fx.sound(Sfx.ZOMBIE, .8f) }
            Hero.ZIEGE -> { for (t in homes(2 + special, 220f)) s.ignite(t, Side.STURM); wave(140f, 36f * k); s.fx.sound(Sfx.DEMON, .7f) }
            Hero.HOERNCHEN -> { for (t in homes(3 + special, 380f)) s.volley(t, 46f * k); s.fx.sound(Sfx.SQUIRREL, .8f); if (s.actors.count { it.who == Who.HOERNCHEN } < 18) pack(1 + special) }
            Hero.SEUCHE -> { wave(190f, 32f * k); for (t in homes(6, 230f)) s.out.infect(t); s.fx.sound(Sfx.COUGH, 1f, .6f) }
            Hero.LAMA -> { for (t in homes(2 + special, 340f)) s.volley(t, 55f * k); s.fx.sound(Sfx.LAMA) }
            Hero.RATTE -> { s.grid.target(Line.STROM, s.x, s.y)?.let { s.damage(it, 9999f, Side.STURM) }; for (t in homes(2 + special, 260f)) s.volley(t, 48f * k); s.fx.sound(Sfx.NEEDLE) }
            Hero.VIRUS -> { if (s.actors.count { it.who == Who.VIRUS } < 16) pack(2 + special); wave(140f, 32f * k); s.fx.sound(Sfx.BLUBB, .8f, .7f) }
            Hero.PILLE -> { hot = 2.5f; wave(200f, 36f * k); near(240f) { if (it.who == Who.PERSON) it.high = max(it.high, 1f) }; s.fx.sound(Sfx.DISCO, .7f, 1.2f) }
            Hero.REICHER -> { for (t in homes(3 + special, 330f)) { s.volley(t, 48f * k) }; s.fx.sound(Sfx.BONK, .7f, 1.4f) }
            Hero.REITER -> { for (t in homes(3 + special, 400f)) s.strikes += Strike(t.x, t.y, Magic.METEOR, 62f, .5f, Side.STURM); s.fx.sound(Sfx.HORN) }
            Hero.WERWOLF -> { hot = 2.6f + .4f * special; near(280f) { if (it.who == Who.PERSON || it.who == Who.WACHE) it.frozen = 2.4f }; wave(150f, 30f * k); s.fx.sound(Sfx.HOWL) }
            Hero.VAMPIR -> { for (t in homes(3 + special, 380f)) s.bat(t); near(200f) { if (it.who == Who.PERSON) it.frozen = 1.2f }; s.fx.sound(Sfx.SQUIRREL, .6f, 1.7f) }
        }
        near(230f) { if (it.who == Who.TORNADO) { it.frozen = 1.2f } }
        s.kick = max(s.kick, .5f)
    }
    private fun wave(rad: Float, dmg: Float) { s.rings += Ring(s.x, s.y, rad); s.blast(s.x, s.y, rad, dmg * s.hpMul) }
}

private val MIGHT = floatArrayOf(1.7f, 2f, 1.6f, 1.8f, 1.9f, 1.8f, 1.8f, 1.7f, 2f, 1.8f, 1.9f, 1.9f)
