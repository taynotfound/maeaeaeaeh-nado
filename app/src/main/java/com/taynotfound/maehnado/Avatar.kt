package com.taynotfound.maehnado

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Besondere Faehigkeiten der DLC-Figuren. Wie sie laufen und was ihr Knopf tut, steht in Craft.kt. */
class Avatar(private val s: Sim, val who: Hero, /** Stufen der vier eigenen Faehigkeiten. */ val skill: IntArray = IntArray(4)) {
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
        var k = (1f + .22f * appetite + .18f * knack(Knack.BISS)) * craft.bite(t)
        if (who == Hero.RATTE) k *= if (!s.grid.on(Line.STROM, t.x, t.y)) 1.7f else .95f
        if (who == Hero.LAMA && seen > 0f) k = 0f
        if (who == Hero.WERWOLF && (hot > 0f || s.event == Event.FULLMOON)) k *= 1.6f
        return k
    }

    fun drop(n: Int) { hats = max(0, hats - n) }
    /** Detlef schaut woanders hin. */
    fun distract(t: Float) { seen = 0f; detlef?.let { it.high = t; it.vx = -it.vx; it.vy = -it.vy } }

    private var cash = 0
    fun ate(n: Int) {
        craft.ate(n)
        knack(Knack.GOLD).let { if (it > 0) { cash += n * it; if (cash >= 4) { s.addScrap(cash / 4); cash %= 4 } } }; knack(Knack.SNACK).let { if (it > 0) s.breathe(.18f * it * n) }
        if (who == Hero.LAMA) { val old = hats; hats = min(30, hats + n); if (hats / 5 > old / 5) { s.addScrap(hats / 2); s.say("$hats HÜTE!", s.x, s.y - 90f - hats * 2, Sim.YELLOW, false) } }
        if (who == Hero.VAMPIR || who == Hero.MENSCH) s.breathe(.3f * n)
        if (who == Hero.REICHER) s.addScrap(n / 2)
    }

    fun pack(n: Int) = repeat(n) { k -> val a = k * 2.4f; s.spawn(mate(), (s.x + cos(a) * 60f).coerceIn(10f, s.size - 10f), (s.y + sin(a) * 60f).coerceIn(10f, s.size - 10f)).also { it.timer = 0f; if (who == Hero.ZIEGE) { it.cursed = true; it.bite = 1f }; if (who == Hero.REITER) it.loot = 0; if (who == Hero.LAMA) it.loot = 0; if (who == Hero.SEUCHE) it.loot = 1 } }
    private fun mate() = when (who) {
        Hero.ZOMBIE -> Who.ZOMBIE; Hero.ZIEGE -> Who.TIER; Hero.HOERNCHEN -> Who.HOERNCHEN; Hero.SEUCHE -> Who.SCHLEIM; Hero.VIRUS -> Who.VIRUS; Hero.LAMA -> Who.LAMA; Hero.RATTE -> Who.RATTE
        Hero.PILLE -> Who.PILLE; Hero.REICHER -> Who.REICHER; Hero.REITER -> Who.STREITHAHN; Hero.WERWOLF -> Who.WOLF; Hero.VAMPIR -> Who.VAMP; Hero.MENSCH -> Who.FEUERWEHR
    }

    private val own = Skill.of(who)
    fun knack(k: Knack): Int { var n = 0; for (q in own.indices) if (own[q].knack == k) n += skill[q]; return n }
    private val wait = FloatArray(Knack.entries.size) { 5f + it % 4 }
    private fun due(k: Knack, dt: Float, every: Float): Int { val l = knack(k); if (l == 0) return 0; wait[k.ordinal] -= dt; if (wait[k.ordinal] > 0f) return 0; wait[k.ordinal] = every; return l }
    fun start() { knack(Knack.RUDEL).let { if (it > 0) pack(it * 2) } }
    private fun skills(dt: Float) {
        due(Knack.RUDEL, dt, 18f).let { if (it > 0 && s.actors.count { a -> a.who == mate() && !a.gone } < 6 + 4 * it) pack(it) }
        due(Knack.BRAND, dt, 9f).let { if (it > 0) for (t in homes(it, 240f)) s.ignite(t, Side.STURM) }
        due(Knack.WELLE, dt, 8f).let { if (it > 0) { wave(s.r + 90f + 14f * it, 11f + 8f * it); s.fx.sound(Sfx.DRUM, .5f, .8f) } }
        due(Knack.STARRE, dt, 7f).let { l -> if (l > 0) { s.rings += Ring(s.x, s.y, 190f); near(190f) { if (it.who == Who.PERSON || it.who == Who.WACHE) it.frozen = max(it.frozen, .8f + .6f * l) } } }
        due(Knack.GIFT, dt, 3f).let { l -> if (l > 0) for (t in homes(l, 230f)) if (t.people > 0) { t.people--; s.kill(Side.STURM, 1); s.bit(Bit.SPLASH, t.x, t.y + t.d / 2, t.h * .5f, who.side.color, 6f) } }
        due(Knack.NETZ, dt, 15f - 0f).let { l -> if (l > 0) s.grid.target(Line.STROM, s.x, s.y)?.let { t -> if (t.dist(s.x, s.y) < 220f + 90f * l) s.damage(t, 9999f, Side.STURM) } }
        val sog = knack(Knack.SOG); if (sog > 0) near(150f + 25f * sog) { if (it.who == Who.PERSON && it.frozen <= 0f) { val d = max(1f, hypot(it.x - s.x, it.y - s.y)); val v = (70f + 34f * sog) * dt; it.x -= (it.x - s.x) / d * v; it.y -= (it.y - s.y) / d * v } }
    }

    fun update(dt: Float) {
        skills(dt)
        hot = max(0f, hot - dt); seen = max(0f, seen - dt)
        load = min(1f, load + dt / (who.every / (1f + .18f * special + .14f * knack(Knack.WUCHT))))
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
        val k = 1f + .3f * special + .22f * knack(Knack.WUCHT); s.say(who.special, s.x, s.y - 110f, who.side.color, true)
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
            Hero.REITER -> { for (t in homes(2 + special, 420f)) s.out.incite(t, 2 + knack(Knack.WUCHT) / 2); wave(130f, 20f * k); s.fx.sound(Sfx.HORN) }
            Hero.WERWOLF -> { hot = 2.6f + .4f * special; near(280f) { if (it.who == Who.PERSON || it.who == Who.WACHE) it.frozen = 2.4f }; wave(150f, 30f * k); s.fx.sound(Sfx.HOWL) }
            Hero.MENSCH -> { for (t in homes(3 + special, 380f)) { val n = min(t.people, 2 + special); if (n > 0) { t.people -= n; s.kill(Side.STURM, n); ate(n); s.say("+$n IM KELLER", t.x, t.y - t.h, Side.MENSCHEN.color, false) } }; s.fx.sound(Sfx.BELL) }
            Hero.VAMPIR -> { for (t in homes(3 + special, 380f)) s.bat(t); near(200f) { if (it.who == Who.PERSON) it.frozen = 1.2f }; s.fx.sound(Sfx.SQUIRREL, .6f, 1.7f) }
        }
        near(230f) { if (it.who == Who.TORNADO) { it.frozen = 1.2f } }
        s.kick = max(s.kick, .5f)
    }
    private fun wave(rad: Float, dmg: Float) { s.rings += Ring(s.x, s.y, rad); s.blast(s.x, s.y, rad, dmg * s.hpMul) }
}

private val MIGHT = floatArrayOf(1.7f, 2f, 1.6f, 1.8f, 1.9f, 1.8f, 1.8f, 1.7f, 2f, 1.8f, 1.9f, 1.9f, 2f)
