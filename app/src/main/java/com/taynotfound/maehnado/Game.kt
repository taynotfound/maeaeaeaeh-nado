package com.taynotfound.maehnado

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.taynotfound.maehnado.Art.Companion.BLUE
import com.taynotfound.maehnado.Art.Companion.BROWN
import com.taynotfound.maehnado.Art.Companion.GREEN
import com.taynotfound.maehnado.Art.Companion.INK
import com.taynotfound.maehnado.Art.Companion.PINK
import com.taynotfound.maehnado.Art.Companion.RED
import com.taynotfound.maehnado.Art.Companion.WHITE
import com.taynotfound.maehnado.Art.Companion.YELLOW
import com.taynotfound.maehnado.Art.Companion.alpha
import com.taynotfound.maehnado.Art.Companion.mix
import com.taynotfound.maehnado.gl.Camera
import com.taynotfound.maehnado.gl.FLY_AT
import com.taynotfound.maehnado.gl.Shoot
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Spielstand. */
interface Store {
    var coins: Int
    var unlocked: Int
    var sound: Boolean
    var vibration: Boolean
    fun level(u: Up): Int
    fun setLevel(u: Up, l: Int)
    /** Bitmaske der Ziegentaler eines Ortes. */
    fun medals(level: Int): Int
    fun setMedals(level: Int, bits: Int)
    /** Erbgut, Waehrung des Forschungsbaums. */
    var dna: Int
    fun tech(t: Tech): Boolean
    fun learn(t: Tech)
    fun film(f: Film): Boolean
    fun addFilm(f: Film)
    /** Kleiner Merkzettel fuer alles Uebrige: Gedaechtnis der Orte, Faehigkeiten der DLC-Figuren. */
    fun note(key: String): Int
    fun note(key: String, v: Int)
    /** Vorgeschichte schon gesehen. */
    var story: Boolean
}

/** Zustand der Selbstaktualisierung, von aussen gesetzt. */
interface Updater {
    /** Zeile fuer den Startbildschirm, leer = nichts zu tun. */
    val line: String
    val ready: Boolean
    fun act()
}

interface Speaker : Fx {
    fun stop(s: Sfx)
    /** 0 = Stille, 1 = Menue, 2 = im Einsatz, 3 = Maehlstrom */
    fun mood(m: Int)
    /** Tonhoehe und Musikstueck des naechsten Ortes. */
    fun world(pitch: Float, track: Int)
    fun applySettings()
}

enum class Screen { TITLE, MAP, SHOP, PLAY, LAB, FILMS, STORY, DLC, STOPS, SKILLS, FINALE }

/** Zustand, Eingabe und Bild. Laeuft komplett im Render-Thread. Einheiten: 400 breit, Hoehe je nach Geraet. */
class Game(private val art: Art, private val store: Store, private val out: Speaker, private val updater: Updater? = null) {
    companion object {
        const val W = 400f
        /** Mitte des Aktionsknopfs. */
        private const val BX = 342f
        private const val NIGHT = 0xFF17252E.toInt()
        private const val VIOLET = 0xFF8D4FD0.toInt()
    }

    private class Hit(val l: Float, val t: Float, val r: Float, val b: Float, val act: () -> Unit)

    var screen = if (store.story) Screen.TITLE else Screen.STORY; private set
    var sim: Sim? = null; private set
    private var h = 800f
    private var top = 0f
    private var bottom = 0f
    private var t = 0f
    private val hits = ArrayList<Hit>()
    private var wrap = 0f                       // Rand links bei breiten Geraeten
    private var scale = 1f

    private val atlas = Atlas(art)
    private val chronicle = Chronicle(store)
    private var trip = 0; private var pick: Level = World.levels[0]; private var news: List<Report> = emptyList()
    private var slide = 0f
    private var scroll = 0f
    private var shopFrom = Screen.MAP
    var paused = false; private set
    private var endT = 0f
    private var gain = 0
    private var firstWin = false
    private var fired = 0
    private var offerT = 0f
    private var newMedals = 0
    private var allMedals = 0
    private var wild = false
    /** Wird vom Renderer gesetzt; die Kamera brauchen wir, um Texte an Figuren zu heften. */
    var cam: Camera? = null
    private var demo: Sim? = null
    private var demoN = 0
    private var stepDt = 0f
    private var shownScrap = 0f

    private var downX = 0f; private var downY = 0f; private var lastY = 0f
    private var curX = 0f; private var curY = 0f
    private var held = false; private var dragged = false
    private var denied = 0f
    private var labFrom = Screen.MAP; private var branch = Branch.SYMPTOME; private var pickTech: Tech? = null
    private var gotDna = 0; private var newFilms = 0
    /** Jede Runde faellt anders aus, nur im Test nicht. */
    internal var dice: () -> Int = { (System.nanoTime() / 1000 % 9999).toInt() }
    private var poked = 0f; private var pokes = 0; private val splash = (System.nanoTime() / 1000 % 97).toInt()

    private val rf = RectF()
    private val cinema = Cinema(art, out)
    /** Laufende Vorstellung oder Untergangsvideo; solange steht die Stadt still. */
    var show: Debut? = null; private set
    private var showT = 0f
    private var page = 0; private var pageT = 0f; private var turnT = -1f
    private var pack = Dlc.SUPERNATURAL
    private var vel = 0f

    init { toFront() }
    /** Karte auf den naechsten offenen Ort stellen. */
    private fun toFront() { pick = World.levels[min(World.levels.size - 1, store.unlocked)]; trip = pick.trip; news = chronicle.reports() }

    // ---------------------------------------------------------------- Eingabe

    fun down(px: Float, py: Float) {
        curX = px / scale - wrap; curY = py / scale
        if (playing() && sim?.hero != null && hypot(curX - BX, curY - by) < 50f) { sim?.press(); return }
        downX = curX; downY = curY; lastY = curY
        held = true; dragged = false
    }

    /** Liegt ein Daumen auf dem Schirm? */
    val busy get() = held
    /** Zweiter Finger: der Aktionsknopf, egal wo er landet. */
    fun second() { if (playing()) sim?.press() }
    private val by get() = h - bottom - 104f

    fun move(px: Float, py: Float) {
        if (!held) return
        curX = px / scale - wrap; curY = py / scale
        if (hypot(curX - downX, curY - downY) > 10f) dragged = true
        if (rolls() && dragged) { scroll -= curY - lastY; vel = vel * .5f + (lastY - curY) * 30f }
        lastY = curY
        if (screen == Screen.MAP && dragged && downY in line - 22f..line + 24f) slideTo(curX)
        if (playing()) steer()
    }

    private fun rolls() = screen == Screen.SHOP || screen == Screen.FILMS || screen == Screen.DLC || screen == Screen.STOPS || screen == Screen.SKILLS

    fun up() {
        if (!held) return
        held = false; if (!dragged) vel = 0f
        sim?.let { it.jx = 0f; it.jy = 0f }
        if (screen == Screen.MAP && dragged && downY in line - 22f..line + 24f) return
        if (screen == Screen.MAP && dragged && abs(curX - downX) > 50f) { flip(if (curX < downX) 1 else -1); return }
        if (dragged && !(playing())) { if (hypot(curX - downX, curY - downY) > 24f) return }
        val hit = hits.lastOrNull { downX in it.l..it.r && downY in it.t..it.b } ?: run { if (playing() && !dragged) sim?.press(); return }
        if (hypot(curX - downX, curY - downY) < 30f) { out.sound(Sfx.CLICK); hit.act() }
    }

    fun cancel() { held = false; sim?.let { it.jx = 0f; it.jy = 0f } }

    private fun playing() = screen == Screen.PLAY && !paused && sim?.phase == Phase.RUN && sim?.offer == null && show == null

    private fun steer() {
        val s = sim ?: return
        val dx = curX - downX; val dy = curY - downY
        val d = hypot(dx, dy)
        if (d < 6f) { s.jx = 0f; s.jy = 0f; return }
        val m = min(1f, d / 46f)
        s.jx = dx / d * m; s.jy = dy / d * m
        // Der Knueppel wandert mit, wenn der Daumen weit wegzieht
        if (d > 64f) { downX = curX - dx / d * 64f; downY = curY - dy / d * 64f }
    }

    /** true, wenn das Spiel die Zurueck-Geste selbst verarbeitet hat. */
    fun back(): Boolean {
        when (screen) {
            Screen.TITLE -> return false
            Screen.MAP -> go(Screen.TITLE)
            Screen.SHOP -> go(shopFrom)
            Screen.LAB, Screen.FILMS -> closeLab()
            Screen.STORY -> endStory()
            Screen.DLC -> go(Screen.TITLE)
            Screen.SKILLS -> { scroll = 0f; go(Screen.STOPS) }
            Screen.FINALE -> endFinale()
            Screen.STOPS -> { scroll = 0f; go(Screen.DLC) }
            Screen.PLAY -> if (sim?.phase == Phase.RUN) paused = !paused else leave()
        }
        return true
    }

    fun suspendPlay() { cancel(); if (sim?.phase == Phase.RUN) paused = true }

    private fun go(s: Screen) { screen = s; vel = 0f; hits.clear(); out.mood(if (s == Screen.PLAY) 2 else if (s == Screen.STORY || s == Screen.FINALE) 0 else 1) }
    private fun leave() { out.stop(Sfx.FLY); out.stop(Sfx.GOAT_LAUGH); val d = sim?.level?.dlc; sim = null; show = null; toFront(); if (d != null) { pack = d; scroll = 0f; go(Screen.STOPS) } else go(Screen.MAP) }
    private fun flip(d: Int) = show(trip + d)
    private fun show(n: Int) { if (n !in World.trips.indices || n == trip) return; slide = if (n > trip) W else -W; trip = n; val l = World.trips[n].levels; pick = l.lastOrNull { it.nr <= store.unlocked } ?: l.first(); out.sound(Sfx.CLICK, .5f, 1.2f) }
    /** Hoehe des Zeitstrahls. */
    private val line get() = top + 88f
    private fun slideTo(x: Float) = show(((x - 26f) / 348f * (World.trips.size - 1) + .5f).toInt().coerceIn(0, World.trips.size - 1))
    private fun endFinale() { out.stop(Sfx.MUSICBOX); toFront(); go(Screen.MAP) }
    fun finale() { if (sim != null) leave(); pageT = 0f; go(Screen.FINALE) }
    private fun lab(from: Screen) { labFrom = from; pickTech = null; go(Screen.LAB) }
    private fun closeLab() { val f = labFrom; go(f); if (f == Screen.PLAY) paused = true }
    private fun shop() { shopFrom = Screen.MAP; if (sim != null) leave(); scroll = 0f; go(Screen.SHOP) }

    fun tell() { page = 0; pageT = 0f; turnT = -1f; go(Screen.STORY); out.sound(Sfx.FLIP) }
    private fun endStory() { store.story = true; out.stop(Sfx.MUSICBOX); go(Screen.TITLE) }
    private fun leaf() { if (page < Story.pages.size) { if (turnT < 0f && pageT > .35f) { turnT = 0f; out.sound(Sfx.FLIP) } } else if (pageT > Story.ASK + 1.2f) endStory() }
    /** Zwischensequenz abbrechen. */
    fun skip() { show = null; showT = 0f; out.stop(Sfx.CREEP); out.stop(Sfx.MUSICBOX) }

    /** Wie weit man in einem DLC ist. */
    private fun reached(d: Dlc) = d.levels.indexOfFirst { store.medals(it.key) and 1 == 0 }.let { if (it < 0) d.levels.size else it }

    fun play(index: Int) = play(World.levels[index])

    fun play(level: Level) {
        out.stop(Sfx.FLY); out.stop(Sfx.GOAT_LAUGH)
        val hero = level.hero != null
        val lv = if (hero) heroGear(level) else IntArray(Up.entries.size) { store.level(Up.entries[it]) }
        sim = Sim(level, lv, out, level.key * 977 + dice(), if (hero) emptySet() else Tech.entries.filter { store.tech(it) }.toSet(), if (hero) emptySet() else Film.entries.filter { store.film(it) }.toSet(), chronicle.past(level), level.hero?.let { q -> Skill.of(q).map { store.note("skill_" + it.name) }.toIntArray() } ?: IntArray(4))
        show = null; showT = 0f
        paused = false; endT = 0f; fired = 0; gain = 0; gotDna = 0; newFilms = 0; offerT = 0f; wild = false; shownScrap = 0f
        out.world(when (level.region.theme) { Theme.MEER -> .82f; Theme.MOND -> .7f; Theme.HOELLE -> 1.15f; Theme.SUESS -> 1.3f; Theme.WEIHNACHT -> 1.2f; Theme.VELTHAR -> .76f; else -> 1f }, if (level.dlc == null) level.trip % 2 else level.nr % 2)
        go(Screen.PLAY)
        out.sound(Sfx.SLIDE, .6f)
    }

    // ---------------------------------------------------------------- Takt

    fun update(dt: Float) {
        t += dt
        slide -= slide * min(1f, dt * 12f)
        if (rolls() && !held) { scroll += vel * dt; vel -= vel * min(1f, dt * 2.6f) }
        denied = max(0f, denied - dt); poked = max(0f, poked - dt)
        stepDt = 0f
        val s = sim
        if (screen == Screen.STORY) { story(dt); return }
        if (screen == Screen.FINALE) { stepDt = dt; if (demo == null) attract(dt); val old = pageT; pageT += dt; cinema.hearFinale(old, pageT); return }
        if (screen != Screen.PLAY || s == null) { stepDt = dt; attract(dt); return }
        if (paused) return
        if (s.offer != null) { offerT += dt; return }
        if (show == null && s.phase == Phase.RUN) while (show == null && s.debuts.isNotEmpty()) { show = s.debuts.removeFirst().takeIf { it.who?.gone != true }; showT = 0f; if (show != null) { held = false; s.jx = 0f; s.jy = 0f; out.mood(if (show!!.doom != null) 0 else 2) } }
        show?.let { b ->
            val old = showT; showT += dt; cinema.hear(b, old, showT)
            if (showT >= Timing.length(b)) skip()
            if (show == null) out.mood(if (wild) 3 else 2)
            return
        }
        val was = s.phase
        val slowed = s.slow > 0f
        s.slow = max(0f, s.slow - dt)
        stepDt = if (slowed) dt * .28f else dt
        s.update(stepDt)
        // Gefundenes sofort sichern, damit man mitten im Einsatz forschen kann
        if (s.dna > 0) { store.dna += s.dna; gotDna += s.dna; s.dna = 0 }
        for (f in s.out.caught) if (!store.film(f)) { store.addFilm(f); newFilms++ }
        shownScrap += (s.scrap - shownScrap) * min(1f, dt * 9f)
        if (s.offer != null) { cancel(); offerT = 0f }
        if (was == Phase.RUN && s.phase != Phase.RUN) { finish(s); endT = if (s.phase == Phase.WON) -.75f else 0f; cancel() }
        else if (s.phase == Phase.RUN && wild != s.frenzy > 0f) { wild = !wild; out.mood(if (wild) 3 else 2) }
        if (s.phase != Phase.RUN) {
            endT += dt
            if (s.phase == Phase.WON) {
                cue(0, .45f) { out.sound(Sfx.GOAT_LAUGH); out.buzz(60) }
                for (k in 0..2) cue(1 + k, 1.75f + k * .28f) { if (allMedals shr k and 1 == 1) { out.sound(Sfx.PLING, 1f, 1f + k * .25f); out.buzz(20) } }
                cue(4, 2.75f) { out.sound(Sfx.DRUM); out.buzz(40) }
            } else {
                cue(0, .32f) { out.sound(Sfx.SPLAT); out.buzz(260) }
                cue(1, .8f) { out.sound(Sfx.TROMBONE, .55f) }
                cue(2, FLY_AT) { out.sound(Sfx.FLY) }
            }
        }
    }

    private fun story(dt: Float) {
        if (demo == null) attract(dt)
        val old = pageT; pageT += dt
        if (page < Story.pages.size) { cinema.hearPage(page, old, pageT); if (pageT > (if (page == 1) 8f else 6.4f)) leaf() } else cinema.hearStory(old, pageT)
        if (turnT >= 0f) { val was = turnT; turnT += dt; if (was < Story.TURN / 2 && turnT >= Story.TURN / 2) { page++; pageT = 0f }; if (turnT >= Story.TURN) turnT = -1f }
    }

    /** Hinter den Menues spielt der Sturm mit sich selbst. */
    private fun attract(dt: Float) {
        var d = demo
        if (d == null || d.phase != Phase.RUN || d.time > 50f) {
            d = Sim(World.levels[(store.unlocked + demoN++ * 7) % World.levels.size], IntArray(Up.entries.size) { 5 }, Mute, 4711 + demoN * 31); demo = d
        }
        d.offer?.let { o -> d.choose(o[demoN % o.size]) }
        d.puste = d.maxPuste
        val aim = d.things.filter { it.alive && it.kind >= Kind.CAR }.minByOrNull { hypot(it.x - d.x, it.y - d.y) + (if (it.kind >= Kind.HOUSE) 0f else 120f) }
        if (aim != null) { val q = hypot(aim.x - d.x, aim.y - d.y).coerceAtLeast(1f); d.jx += ((aim.x - d.x) / q * .7f - d.jx) * min(1f, dt * 4f); d.jy += ((aim.y - d.y) / q * .7f - d.jy) * min(1f, dt * 4f) }
        d.slow = max(0f, d.slow - dt)
        d.update(dt)
    }

    private object Mute : Fx { override fun sound(s: Sfx, vol: Float, rate: Float) {}; override fun buzz(ms: Long) {} }

    /** Was der 3D-Renderer als naechstes zeigen soll. */
    fun shoot(): Shoot? {
        val s = if (screen == Screen.PLAY) sim else null
        if (s != null) return Shoot(s, t, stepDt, false, endT, h, 0f, reel())
        return demo?.let { Shoot(it, t, stepDt, true, 0f, h, 0f, if (screen == Screen.STORY) Reel(Cut.STORY, pageT, page) else if (screen == Screen.FINALE) Reel(Cut.FINALE, pageT) else null) }
    }
    private fun reel(): Reel? = show?.let { b ->
        val d = b.doom ?: return@let Reel(Cut.DEBUT, showT, debut = b)
        val e = Timing.horror(d); if (showT < e) Reel(Cut.HORROR, showT, debut = b) else Reel(Cut.CHIEFS, showT - e, debut = b)
    }

    private inline fun cue(n: Int, at: Float, f: () -> Unit) { if (fired == n && endT >= at) { fired++; f() } }

    private fun finish(s: Sim) {
        out.mood(0); chronicle.remember(s)
        val idx = s.level.index; val key = s.level.key
        firstWin = s.phase == Phase.WON && if (s.level.dlc == null) s.level.nr == store.unlocked else store.medals(key) and 1 == 0
        gain = if (firstWin) s.scrap else s.scrap / 2
        newMedals = 0
        if (s.phase == Phase.WON) {
            allMedals = 1 or (if (s.bestCombo >= s.chainGoal) 2 else 0) or (if (s.wishNow >= s.wishGoal) 4 else 0)
            newMedals = allMedals and store.medals(key).inv()
            store.setMedals(key, store.medals(key) or allMedals)
            gain += Integer.bitCount(newMedals and 6) * (30 + idx * 8)
            if (s.doomed) gain += 40 + idx * 6
            val d = (if (firstWin) 6 else 2) + idx / 12 + Integer.bitCount(newMedals and 6) * 2; store.dna += d; gotDna += d
        }
        store.coins += gain
        if (firstWin && s.level.dlc == null) store.unlocked = s.level.nr + 1
    }

    // ---------------------------------------------------------------- Bild

    fun layout(pw: Int, ph: Int, insetTop: Int, insetBottom: Int) {
        scale = min(pw / W, ph / 700f)
        wrap = (pw / scale - W) / 2
        h = ph / scale
        top = insetTop / scale; bottom = insetBottom / scale
    }

    fun draw(c: Canvas) {
        hits.clear()
        c.save()
        c.scale(scale, scale)
        c.translate(wrap, 0f)
        when (screen) {
            Screen.TITLE -> title(c)
            Screen.MAP -> map(c)
            Screen.SHOP -> shopScreen(c)
            Screen.PLAY -> play(c)
            Screen.LAB -> labScreen(c)
            Screen.FILMS -> filmScreen(c)
            Screen.STORY -> storyScreen(c)
            Screen.DLC -> dlcScreen(c)
            Screen.STOPS -> stopScreen(c)
            Screen.SKILLS -> skillScreen(c)
            Screen.FINALE -> finaleScreen(c)
        }
        c.restore()
    }

    private fun full(c: Canvas, col: Int) = art.rect(c, -wrap, 0f, W + wrap, h, col)
    private fun hit(l: Float, t: Float, r: Float, b: Float, act: () -> Unit) { hits += Hit(l, t, r, b, act) }

    private fun button(c: Canvas, l: Float, tp: Float, r: Float, b: Float, label: String, bg: Int, fg: Int, size: Float = 24f, act: () -> Unit) {
        val press = held && !dragged && downX in l..r && downY in tp..b
        val o = if (press) 3f else 0f
        art.round(c, l, tp + 5f, r, b + 5f, 10f, INK)
        art.round(c, l, tp + o, r, b + o, 10f, INK)
        art.round(c, l + 2.5f, tp + 2.5f + o, r - 2.5f, b - 2.5f + o, 8f, bg)
        art.text(c, label, (l + r) / 2, (tp + b) / 2 + size * .35f + o, size, fg, art.sign, Paint.Align.CENTER, r - l - 16f)
        hit(l, tp, r, b, act)
    }

    /** Schleier ueber der 3D-Buehne, damit Schilder lesbar bleiben. */
    private fun veil(c: Canvas, a: Float) = full(c, alpha(NIGHT, a))

    private fun rain(c: Canvas, n: Int, a: Float) {
        for (k in 0 until n) {
            val sp = 620f + (k * 71 % 260)
            val y = (t * sp + k * 167f) % (h + 80f) - 40f; val x = ((k * 61.7f + t * -150f) % (W + 2 * wrap) + W + 2 * wrap) % (W + 2 * wrap) - wrap
            art.seg(c, x, y, x - 6f, y + 24f, alpha(0xFFE4F3F5.toInt(), a), 1.6f)
        }
    }

    private fun speakerButton(c: Canvas, l: Float, tp: Float) {
        art.round(c, l, tp, l + 48f, tp + 48f, 10f, INK); art.round(c, l + 2.5f, tp + 2.5f, l + 45.5f, tp + 45.5f, 8f, WHITE)
        val x = l + 24f; val y = tp + 24f
        art.rect(c, x - 13f, y - 5f, x - 6f, y + 5f, INK)
        art.seg(c, x - 6f, y - 4f, x, y - 10f, INK, 3f); art.seg(c, x, y - 10f, x, y + 10f, INK, 3f); art.seg(c, x, y + 10f, x - 6f, y + 4f, INK, 3f)
        if (store.sound) { art.line.color = INK; art.line.strokeWidth = 3f; for (k in 0..1) { rf.set(x - 4f - k * 5, y - 6f - k * 5, x + 7f + k * 5, y + 6f + k * 5); c.drawArc(rf, -45f, 90f, false, art.line) } }
        else { art.seg(c, x + 5f, y - 5f, x + 14f, y + 5f, RED, 3.5f); art.seg(c, x + 14f, y - 5f, x + 5f, y + 5f, RED, 3.5f) }
        hit(l, tp, l + 48f, tp + 48f) { store.sound = !store.sound; out.applySettings() }
    }

    private fun buzzButton(c: Canvas, l: Float, tp: Float) {
        art.round(c, l, tp, l + 48f, tp + 48f, 10f, INK); art.round(c, l + 2.5f, tp + 2.5f, l + 45.5f, tp + 45.5f, 8f, WHITE)
        val x = l + 24f; val y = tp + 24f
        art.roundLine(c, x - 7f, y - 11f, x + 7f, y + 11f, 3f, INK, 3f)
        if (store.vibration) for (s in intArrayOf(-1, 1)) { art.seg(c, x + s * 12f, y - 5f, x + s * 12f, y + 5f, INK, 2.6f); art.seg(c, x + s * 16.5f, y - 3f, x + s * 16.5f, y + 3f, INK, 2.6f) }
        else art.seg(c, x - 13f, y + 13f, x + 13f, y - 13f, RED, 3.5f)
        hit(l, tp, l + 48f, tp + 48f) { store.vibration = !store.vibration; out.applySettings(); out.buzz(40) }
    }

    private fun title(c: Canvas) {
        art.vignette(c, -wrap, 0f, W + wrap, h, 0xFF101C2B.toInt(), .7f)
        rain(c, 26, .25f)
        val ty = top + max(128f, h * .16f)
        c.save(); c.rotate(-4f + sin(t * 1.7f) * 1.2f, 200f, ty)
        for (k in 5 downTo 1) art.text(c, "MÄÄÄÄH-NADO", 200f, ty + k * 2.2f, 62f, INK, art.loud, Paint.Align.CENTER, 372f, 11f)
        art.text(c, "MÄÄÄÄH-NADO", 200f, ty, 62f, YELLOW, art.loud, Paint.Align.CENTER, 372f, 11f)
        c.restore()
        art.text(c, if (poked > 0f) "»" + Jokes.poke[pokes % Jokes.poke.size] + "«" else Jokes.splash[(splash + (t / 7f).toInt()) % Jokes.splash.size], 200f, ty + 40f, 22f, WHITE, art.sign, Paint.Align.CENTER, 360f, 5f)
        val by = h - bottom - 92f
        // Den Sturm darf man anstupsen
        hit(40f, h * .3f, 360f, by - 124f) { pokes++; poked = 2.4f; out.sound(intArrayOf(Sfx.BURP.ordinal, Sfx.FART.ordinal, Sfx.BOING.ordinal, Sfx.DUCK.ordinal, Sfx.SHEEP.ordinal, Sfx.MOO.ordinal)[pokes % 6].let { Sfx.entries[it] }, 1f, .85f + pokes % 5 * .1f); out.buzz(20) }
        button(c, 78f, by, 322f, by + 62f, if (store.unlocked == 0) "Aufwirbeln" else "Weiterwirbeln", YELLOW, INK, 32f) { go(Screen.MAP) }
        speakerButton(c, 338f, top + 12f)
        buzzButton(c, 282f, top + 12f)
        button(c, 78f, by - 60f, 194f, by - 14f, "DLCs", VIOLET, WHITE, 24f) { scroll = 0f; go(Screen.DLC) }
        button(c, 206f, by - 60f, 322f, by - 14f, "Es war einmal", WHITE, INK, 21f) { tell() }
        updater?.let { u -> if (u.line.isNotEmpty()) { if (u.ready) button(c, 78f, by - 118f, 322f, by - 76f, u.line, GREEN, WHITE, 21f) { u.act() } else art.text(c, u.line, 200f, by - 78f, 18f, WHITE, art.sign, Paint.Align.CENTER, 340f, 4f) } }
    }

    private fun wallet(c: Canvas, x: Float, y: Float, col: Int = WHITE) {
        val s = "%,d".format(java.util.Locale.GERMANY, store.coins)
        art.text(c, "Schrott", x, y - 9f, 16f, col)
        art.text(c, s, x, y + 16f, 29f, if (denied > 0f && (denied * 12).toInt() % 2 == 0) RED else col)
    }

    private fun post(c: Canvas, x: Float, y0: Float, y1: Float) { art.rect(c, x - 5f, y0, x + 5f, y1, INK); art.rect(c, x - 3f, y0, x + 3f, y1, 0xFFBFC6C8.toInt()) }

    private fun arrow(c: Canvas, x: Float, y: Float, d: Int, col: Int) { art.seg(c, x - d * 6f, y - 11f, x + d * 5f, y, col, 5f); art.seg(c, x + d * 5f, y, x - d * 6f, y + 11f, col, 5f) }

    /** Weltkarte mit Zeitstrahl. Jede Reise geht einmal um die Welt, jede in einer anderen Zeit. */
    private fun map(c: Canvas) {
        val tr = World.trips[trip]; val open = store.unlocked; full(c, 0xFF23303A.toInt())
        wallet(c, 16f, top + 32f)
        button(c, 226f, top + 10f, 328f, top + 50f, "DLCs", VIOLET, WHITE, 22f) { scroll = 0f; go(Screen.DLC) }
        speakerButton(c, 338f, top + 6f)
        // Zeitstrahl
        val n = World.trips.size; fun kx(k: Int) = 26f + 348f * k / (n - 1)
        art.rect(c, -wrap, line - 22f, W + wrap, line + 24f, 0xFF17212A.toInt()); art.seg(c, 26f, line, 374f, line, 0xFF59656E.toInt(), 5f)
        val front = World.levels[min(World.levels.size - 1, open)].trip; if (front > 0) art.seg(c, 26f, line, kx(front), line, YELLOW, 5f)
        for (k in 0 until n) { val on = k == trip; val q = if (on) 11f + sin(t * 4f) else 6.5f; art.oval(c, kx(k), line, q + 2f, q + 2f, INK); art.oval(c, kx(k), line, q, q, if (on) WHITE else if (World.trips[k].last.nr < open) VIOLET else if (k <= front) YELLOW else 0xFF7A868E.toInt()) }
        art.text(c, World.trips[0].year, 8f, line + 21f, 13f, 0xFFB8C2C8.toInt()); art.text(c, "Jenseits", 392f, line + 21f, 13f, 0xFFB8C2C8.toInt(), align = Paint.Align.RIGHT)
        hit(-wrap, line - 22f, W + wrap, line + 24f) { slideTo(downX) }

        val y0 = line + 76f; val by = h - bottom - 66f; val cardH = 158f; val y1 = by - cardH - 40f
        // Schild der Reise
        art.rect(c, -wrap, line + 24f, W + wrap, y0, BLUE); art.rect(c, -wrap, y0 - 3f, W + wrap, y0, WHITE)
        val done = tr.levels.count { it.nr < open }
        art.text(c, tr.year, 200f, line + 47f, 25f, YELLOW, art.sign, Paint.Align.CENTER, 270f); art.text(c, tr.title + "  ·  " + (if (done == tr.levels.size) "komplett verweht" else "$done von ${tr.levels.size}"), 200f, line + 67f, 18f, WHITE, art.sign, Paint.Align.CENTER, 300f)
        if (trip > 0) { arrow(c, 28f, line + 49f, -1, WHITE); hit(-wrap, line + 24f, 70f, y0) { flip(-1) } }
        if (trip < n - 1) { arrow(c, 372f, line + 49f, 1, WHITE); hit(330f, line + 24f, W + wrap, y0) { flip(1) } }

        c.save(); c.clipRect(-wrap, y0, W + wrap, y1); c.translate(slide, 0f)
        atlas.frame(0f, y0 + 4f, W, y1 - y0 - 8f); atlas.draw(c, tr, t, -wrap - 400f, W + wrap + 400f)
        val p = atlas.pins(tr)
        for (k in 0 until tr.levels.size - 1) { val on = tr.levels[k].nr < open; val x0 = p[k * 2]; val v0 = p[k * 2 + 1]; val dx = p[k * 2 + 2] - x0; val dy = p[k * 2 + 3] - v0; val m = max(3, (hypot(dx, dy) / 11f).toInt()); for (q in 1 until m) art.oval(c, x0 + dx * q / m, v0 + dy * q / m, 2.2f, 2.2f, if (on) RED else alpha(INK, .35f)) }
        if (tr.realm < 0) for (r in intArrayOf(World.ATLANTIS, World.WEIHNACHT, World.VELTHAR)) { val (a, b) = atlas.where(r); hit(a - 26f, b - 18f, a + 26f, b + 18f) { show(World.trips.first { it.realm == r }.nr) } }
        tr.levels.indices.sortedBy { p[it * 2 + 1] + if (tr.levels[it] === pick) 999f else 0f }.forEach { k -> val q = tr.levels[k]; val a = p[k * 2]; val b = p[k * 2 + 1]
            atlas.pin(c, a, b, k + 1, if (q.nr < open) 2 else if (q.nr == open) 1 else 0, q === pick, chronicle.ruin(q), t)
            news.firstOrNull { it.level === q && it.side != null }?.let { badge(c, a + 17f, b - 27f + sin(t * 5f) * 2f, 8f, it.side!!) }
            if (b in y0..y1) hit(a - 19f, b - 38f, a + 19f, b + 9f) { pick = q } }
        c.restore()

        // Was in der Welt los ist
        art.rect(c, -wrap, y1, W + wrap, y1 + 30f, WHITE); art.rect(c, -wrap, y1, W + wrap, y1 + 2f, INK); art.rect(c, -wrap, y1 + 2f, 52f, y1 + 30f, RED); art.text(c, "TAG " + (chronicle.day + 1), 26f, y1 + 22f, 17f, WHITE, art.sign, Paint.Align.CENTER, 46f)
        if (news.isNotEmpty()) { val q = news[(t / 5f).toInt() % news.size]; art.text(c, q.text, 60f, y1 + 22f, 17.5f, INK, max = 332f); hit(52f, y1, W + wrap, y1 + 30f) { show(q.level.trip); pick = q.level } }

        // Karteikarte des Ortes
        val l = pick; val y = y1 + 36f; val can = l.nr <= open; art.plate(c, 10f, y, 390f, y + cardH - 8f, if (can) YELLOW else 0xFFC4CAC6.toInt(), INK, 11f)
        art.text(c, l.city.name, 24f, y + 34f, 31f, INK, max = 236f); art.text(c, if (l.era != null && l.era.city == l.city.name) l.era.year + ", " + l.continent.name else l.continent.name, 24f, y + 54f, 17f, 0xFF5A4A20.toInt(), max = 236f)
        if (l.nr < open) for (k in 0..2) art.medal(c, 316f + k * 24f, y + 25f, 10f, store.medals(l.key) shr k and 1 == 1)
        art.para(c, l.city.joke, 24f, y + 76f, 18.5f, INK, 236f, 19.5f)
        val v = chronicle.visits(l); val rr = chronicle.ruin(l)
        val note = when { !can -> "Erst Ort ${l.nr} leer fegen."; v == 0 -> if (l.bosses.isNotEmpty()) "Hier wartet jemand auf dich." else if (l.doom != null) "Hier droht der Weltuntergang." else "Kennt dich noch nicht."
            rr > .05f -> "Baut noch auf: ${((1f - rr) * 100).toInt()} % fertig"; else -> "Erinnert sich: $v× da, ${chronicle.taken(l)} Leute weg" }
        art.text(c, note, 24f, y + cardH - 22f, 17f, if (can) RED else INK, max = 236f)
        button(c, 272f, y + 56f, 378f, y + cardH - 24f, if (can) "Los!" else "Zu", if (can) GREEN else 0xFFD3D8D4.toInt(), if (can) WHITE else 0xFF59605F.toInt(), 32f) { if (can) play(l) else out.sound(Sfx.NOPE) }

        val cash = Up.entries.any { store.level(it) < Up.MAX && it.cost(store.level(it)) <= store.coins }; val b1 = by + 50f
        button(c, 10f, by, 132f, b1, "Aufrüsten", if (cash) GREEN else WHITE, if (cash) WHITE else INK, 21f) { shop() }
        val new = Tech.entries.any { why(it) == null }
        button(c, 139f, by, 261f, b1, "Forschung", if (new) VIOLET else WHITE, if (new) WHITE else INK, 21f) { lab(Screen.MAP) }
        button(c, 268f, by, 390f, b1, "Filme " + Film.entries.count { store.film(it) } + "/" + Film.entries.size, WHITE, INK, 21f) { labFrom = Screen.MAP; scroll = 0f; go(Screen.FILMS) }
    }

    private fun finaleScreen(c: Canvas) {
        cinema.frame(-wrap, W + wrap, h, top, bottom); cinema.finale(c, pageT)
        if (pageT > Finale.CREDITS + 3f) button(c, 78f, h - bottom - 96f, 322f, h - bottom - 36f, "Nochmal alle umhauen", YELLOW, INK, 25f) { endFinale() }
        else button(c, 268f, top + 12f, 386f, top + 50f, "Überspringen", WHITE, INK, 19f) { endFinale() }
    }

    /** Handwerk der DLC-Figur, bezahlt mit Schrott. */
    private fun skillScreen(c: Canvas) {
        val all = pack.levels.mapNotNull { it.hero }.distinct().flatMap { Skill.of(it) }; val head = top + 66f
        list(c, "Fähigkeiten", all.size, 104f, { scroll = 0f; go(Screen.STOPS) }) { n, y ->
            val q = all[n]; val key = "skill_" + q.name; val lv = store.note(key); val full = lv >= Skill.MAX; val price = if (full) 0 else Skill.PRICE[lv]; val ok = !full && price <= store.coins
            art.plate(c, 10f, y, 390f, y + 96f, WHITE, INK, 10f); badge(c, 46f, y + 50f, 19f, q.hero.side)
            art.text(c, q.title, 80f, y + 29f, 23f, INK, max = 206f); art.para(c, q.text, 80f, y + 49f, 16.5f, 0xFF45424F.toInt(), 206f, 17f)
            for (k in 0 until Skill.MAX) art.round(c, 296f + k * 28f, y + 12f, 320f + k * 28f, y + 22f, 3f, if (k < lv) q.hero.side.color else 0xFFD3D8D4.toInt())
            button(c, 296f, y + 32f, 378f, y + 80f, if (full) "Voll" else "$price", if (ok) GREEN else 0xFFD3D8D4.toInt(), if (ok) WHITE else 0xFF59605F.toInt(), 25f) { if (downY < head) return@button
                if (ok) { store.coins -= price; store.note(key, lv + 1); out.sound(Sfx.BUY); out.buzz(25) } else { out.sound(Sfx.NOPE); if (!full) denied = .5f } }
        }
        art.text(c, "%,d".format(java.util.Locale.GERMANY, store.coins) + " Schrott", 386f, top + 43f, 20f, if (denied > 0f && (denied * 12).toInt() % 2 == 0) RED else WHITE, align = Paint.Align.RIGHT)
    }

    private fun storyScreen(c: Canvas) {
        cinema.frame(-wrap, W + wrap, h, top, bottom)
        if (page < Story.pages.size) cinema.page(c, page, pageT) else cinema.film(c, pageT)
        if (turnT >= 0f) cinema.turn(c, turnT / Story.TURN)
        hit(-wrap, 0f, W + wrap, h) { leaf() }
        if (page < Story.pages.size || pageT < Story.ASK) button(c, 268f, top + 12f, 386f, top + 50f, "Überspringen", WHITE, INK, 19f) { endStory() }
        else if (pageT > Story.ASK + 1.6f) button(c, 78f, h - bottom - 130f, 322f, h - bottom - 68f, "Ja. Aufwirbeln!", YELLOW, INK, 30f) { endStory() }
    }

    /** Kopfzeile ueber einer Liste, die darunter rollt. */
    private fun list(c: Canvas, title: String, rows: Int, ch: Float, back: () -> Unit, row: (Int, Float) -> Unit) {
        veil(c, .62f); val head = top + 66f
        scroll = scroll.coerceIn(0f, max(0f, rows * ch + 24f - (h - head - bottom)))
        c.save(); c.clipRect(-wrap, head, W + wrap, h)
        for (n in 0 until rows) { val y = head + 12f + n * ch - scroll; if (y < h && y + ch > head) row(n, y) }
        c.restore(); hit(-wrap, 0f, W + wrap, head) {}
        art.rect(c, -wrap, 0f, W + wrap, head, VIOLET); art.rect(c, -wrap, head - 3f, W + wrap, head, INK); arrow(c, 34f, top + 34f, -1, WHITE)
        art.text(c, title, 62f, top + 44f, 30f, WHITE, max = 326f); hit(0f, top, 70f, head) { back() }
    }

    private fun badge(c: Canvas, x: Float, y: Float, r: Float, o: Side) {
        art.oval(c, x, y, r + 3f, r + 3f, INK); art.oval(c, x, y, r, r, o.color); val w = WHITE; val k = r / 20f
        fun eye(q: Float, py: Float = -3f, z: Float = 5f) { art.oval(c, x + q * k, y + py * k, z * k, z * k, w); art.oval(c, x + q * k, y + py * k, z * k * .45f, z * k * .45f, INK) }
        eye(-7f); eye(7f)
        when (o) {
            Side.VAMPIR -> { for (q in intArrayOf(-1, 1)) art.seg(c, x + q * 4f * k, y + 6f * k, x + q * 4f * k, y + 13f * k, w, 3.4f * k); art.seg(c, x - 8f * k, y + 6f * k, x + 8f * k, y + 6f * k, INK, 2.4f * k) }
            Side.ZIEGE, Side.KRIEG -> { for (q in intArrayOf(-1, 1)) art.seg(c, x + q * 9f * k, y - 14f * k, x + q * 17f * k, y - 26f * k, INK, 5f * k); art.seg(c, x - 6f * k, y + 9f * k, x + 6f * k, y + 9f * k, INK, 3f * k) }
            Side.WERWOLF, Side.RATTEN, Side.HOERNCHEN -> { for (q in intArrayOf(-1, 1)) art.oval(c, x + q * 13f * k, y - 17f * k, 6f * k, 7f * k, INK); for (q in intArrayOf(-1, 1)) art.rect(c, x + q * 2.6f * k - 2f * k, y + 7f * k, x + q * 2.6f * k + 2f * k, y + 14f * k, w) }
            Side.REICHE -> { art.rect(c, x - 14f * k, y - 19f * k, x + 14f * k, y - 11f * k, w); art.rect(c, x - 4f * k, y - 13f * k, x + 21f * k, y - 9f * k, w); for (q in intArrayOf(-1, 1)) art.rect(c, x + q * 7f * k - 6f * k, y - 6f * k, x + q * 7f * k + 6f * k, y + 2f * k, INK); art.seg(c, x - 13f * k, y - 4f * k, x + 13f * k, y - 4f * k, INK, 2.4f * k); art.seg(c, x - 5f * k, y + 10f * k, x + 7f * k, y + 8f * k, w, 3f * k) }
            Side.LAMAS -> { art.rect(c, x - 19f * k, y - 17f * k, x + 19f * k, y - 13f * k, INK); art.oval(c, x, y - 18f * k, 10f * k, 8f * k, INK); art.oval(c, x, y + 9f * k, 6f * k, 4f * k, INK) }
            else -> { art.line.color = INK; art.line.strokeWidth = 3f * k; rf.set(x - 9f * k, y - 2f * k, x + 9f * k, y + 12f * k); c.drawArc(rf, 10f, 160f, false, art.line) }
        }
    }

    private fun dlcScreen(c: Canvas) = list(c, "DLCs. Kosten nix.", Dlc.entries.size, 104f, { go(Screen.TITLE) }) { n, y ->
        val d = Dlc.entries[n]; val got = reached(d); val all = d.levels.size; val o = d.levels.first().hero?.side ?: d.side
        art.plate(c, 12f, y, 388f, y + 94f, WHITE, INK, 11f); badge(c, 58f, y + 50f, 25f, o)
        art.text(c, d.title, 104f, y + 34f, 26f, INK, max = 274f); art.para(c, d.blurb, 104f, y + 54f, 17f, 0xFF45424F.toInt(), 214f, 17.5f)
        art.text(c, if (got == all) "Durch!" else "$got/$all", 376f, y + 78f, 23f, if (got == all) GREEN else VIOLET, align = Paint.Align.RIGHT)
        hit(12f, y, 388f, y + 94f) { pack = d; scroll = 0f; go(Screen.STOPS) }
    }

    private fun stopScreen(c: Canvas) { val got = reached(pack)
        list(c, pack.title, pack.levels.size + 1, 88f, { scroll = 0f; go(Screen.DLC) }) { m, y ->
            if (m == 0) { val own = pack.levels.mapNotNull { it.hero }.distinct().flatMap { Skill.of(it) }; button(c, 14f, y + 6f, 386f, y + 70f, "Fähigkeiten  " + own.sumOf { store.note("skill_" + it.name) } + "/" + own.size * Skill.MAX, if (own.any { val l = store.note("skill_" + it.name); l < Skill.MAX && Skill.PRICE[l] <= store.coins }) GREEN else VIOLET, WHITE, 28f) { scroll = 0f; go(Screen.SKILLS) }; return@list }
            val n = m - 1
            val q = pack.levels[n]; val open = n <= got; val g = if (n == got) (sin(t * 4f) * .5f + .5f) * 2.5f else 0f
            art.plate(c, 14f - g, y - g, 386f + g, y + 78f + g, if (open) YELLOW else 0xFFB4BBB6.toInt(), INK, 10f)
            q.hero?.let { badge(c, 50f, y + 42f, 18f, it.side) }
            art.text(c, q.city.name, 90f, y + 34f, 27f, INK, max = 210f); art.para(c, if (open) q.hero?.let { "Du bist: " + it.name1 } ?: q.region.note else "Noch zu. Erst " + pack.levels[n - 1].city.name + ".", 90f, y + 53f, 16.5f, 0xFF45424F.toInt(), 284f, 17f)
            if (n < got || store.medals(q.key) != 0) for (k in 0..2) art.medal(c, 324f + k * 20f, y + 25f, 9f, store.medals(q.key) shr k and 1 == 1)
            hit(14f, y, 386f, y + 78f) { if (open) play(q) else out.sound(Sfx.NOPE) }
        }
    }

    private fun shopScreen(c: Canvas) {
        veil(c, .62f)
        val head = top + 74f
        val ch = 104f
        val content = Up.entries.size * (ch + 10f) + 84f
        scroll = scroll.coerceIn(0f, max(0f, content - (h - head - bottom)))
        c.save()
        c.clipRect(-wrap, head, W + wrap, h)
        var y = head + 8f - scroll
        for (absurd in booleanArrayOf(true, false)) {
            art.text(c, if (absurd) "Völlig absurd" else "Halbwegs seriös", 16f, y + 22f, 25f, WHITE); y += 34f
            for (u in Up.entries) if (u.absurd == absurd) { if (y < h && y + ch > head) card(c, u, y, ch, head); y += ch + 10f }
        }
        c.restore()
        art.rect(c, -wrap, 0f, W + wrap, head, YELLOW); art.rect(c, -wrap, head - 3f, W + wrap, head, INK)
        // Kopfzeile verdeckt Karten, also deren Treffer dort sperren
        hit(-wrap, 0f, W + wrap, head) {}
        arrow(c, 34f, top + 37f, -1, INK); hit(0f, top, 70f, head) { go(shopFrom) }
        art.text(c, "Aufrüsten", 70f, top + 47f, 32f, INK)
        wallet(c, 286f, top + 40f, INK)
    }

    private fun card(c: Canvas, u: Up, y: Float, ch: Float, head: Float) {
        val l = store.level(u); val full = l >= Up.MAX; val price = u.cost(l); val ok = !full && price <= store.coins
        art.plate(c, 10f, y, 390f, y + ch, WHITE, INK, 9f)
        c.save(); c.translate(52f, y + ch / 2 - 2f); c.scale(1.12f, 1.12f); art.icon(c, u, t); c.restore()
        art.text(c, u.title, 96f, y + 28f, 24f, INK, max = 184f)
        art.para(c, u.desc, 96f, y + 45f, 15f, 0xFF45424F.toInt(), 184f, 15.5f)
        for (k in 0 until Up.MAX) { val px = 292f + k * 9f; art.round(c, px, y + 13f, px + 7f, y + 22f, 2f, if (k < l) INK else 0xFFD3D8D4.toInt()) }
        button(c, 292f, y + 34f, 380f, y + 84f, if (full) "Voll" else "$price", if (ok) GREEN else 0xFFD3D8D4.toInt(), if (ok) WHITE else 0xFF59605F.toInt(), 27f) {
            if (downY < head) return@button
            if (ok) { store.coins -= price; store.setLevel(u, l + 1); out.sound(Sfx.BUY); out.buzz(25) } else { out.sound(Sfx.NOPE); if (!full) denied = .5f }
        }
    }

    // ---------------------------------------------------------------- Forschung und Videothek

    /** Warum ein Knoten noch nicht geht, null = kann entwickelt werden. */
    private fun why(k: Tech): String? = when {
        store.tech(k) -> "Erforscht"
        k.parent?.let { !store.tech(it) } == true -> "Braucht erst: " + k.parent!!.title
        k.genre != null && Film.entries.none { it.genre == k.genre && store.film(it) } -> "Sauge erst ein: " + Film.entries.filter { it.genre == k.genre }.joinToString(" oder ") { it.title }
        k.up != null && store.level(k.up) == 0 -> "Braucht die Waffe: " + k.up.title
        k.cost > store.dna -> "Dir fehlen " + (k.cost - store.dna) + " Erbgut"
        else -> null
    }

    private fun hex(c: Canvas, x: Float, y: Float, r: Float, col: Int) { hexP.rewind(); for (k in 0..5) { val a = k * 1.0472f + .5236f; if (k == 0) hexP.moveTo(x + cos(a) * r, y + sin(a) * r) else hexP.lineTo(x + cos(a) * r, y + sin(a) * r) }; hexP.close(); art.fill.color = col; c.drawPath(hexP, art.fill) }
    private val hexP = android.graphics.Path()

    private fun labHead(c: Canvas, title: String) {
        full(c, alpha(0xFF1A1030.toInt(), .9f))
        // Wabenmuster wie im Labor
        for (a in 0..7) for (b in 0..(h / 62f).toInt()) hex(c, a * 62f - 10f + b % 2 * 31f, b * 54f + 20f, 28f, alpha(VIOLET, .07f + .04f * sin(t + a + b)))
        art.rect(c, -wrap, 0f, W + wrap, top + 66f, VIOLET); art.rect(c, -wrap, top + 63f, W + wrap, top + 66f, INK)
        arrow(c, 34f, top + 34f, -1, WHITE)
        art.text(c, title, 62f, top + 44f, 31f, WHITE)
        art.text(c, "Erbgut", 384f, top + 25f, 16f, WHITE, align = Paint.Align.RIGHT); art.text(c, "${store.dna}", 384f, top + 51f, 28f, if (denied > 0f && (denied * 12).toInt() % 2 == 0) RED else 0xFF9FF5D0.toInt(), align = Paint.Align.RIGHT)
    }

    private fun labScreen(c: Canvas) {
        labHead(c, "Forschung")
        hit(0f, top, 70f, top + 66f) { closeLab() }
        val ty = top + 76f
        Branch.entries.forEachIndexed { k, b ->
            val l = 10f + k % 3 * 128f; val y = ty + k / 3 * 42f; val on = b == branch; val all = Tech.entries.filter { it.branch == b }
            art.round(c, l, y, l + 122f, y + 36f, 8f, INK); art.round(c, l + 2f, y + 2f, l + 120f, y + 34f, 7f, if (on) YELLOW else 0xFFF4EFE2.toInt())
            art.text(c, b.title, l + 9f, y + 25f, 20f, INK, max = 78f); art.text(c, "${all.count { store.tech(it) }}/${all.size}", l + 113f, y + 24f, 15f, 0xFF59605F.toInt(), align = Paint.Align.RIGHT)
            hit(l, y, l + 122f, y + 36f) { branch = b; pickTech = null }
        }
        art.text(c, branch.note, 200f, ty + 106f, 19f, WHITE, art.sign, Paint.Align.CENTER, 360f)
        val list = Tech.entries.filter { it.branch == branch }; val rows = list.maxOf { it.row } + 1
        val y0 = ty + 160f; val room = h - bottom - 158f - y0; val step = min(118f, room / rows)
        val r = min(40f, step * .4f)
        fun nx(k: Tech) = 72f + k.col * 128f
        fun ny(k: Tech) = y0 + k.row * step
        for (k in list) k.parent?.let { p -> val on = store.tech(p); art.seg(c, nx(p), ny(p), nx(k), ny(k), INK, 9f); art.seg(c, nx(p), ny(p), nx(k), ny(k), if (on) 0xFF9FF5D0.toInt() else 0xFF6B5C88.toInt(), 4.5f) }
        for (k in list) {
            val got = store.tech(k); val no = why(k); val x = nx(k); val y = ny(k); val sel = k == pickTech; val open = !got && no == null
            val z = r * (1f + (if (open) .05f * sin(t * 4f) else 0f) + (if (sel) .1f else 0f))
            hex(c, x, y + 3f, z + 4f, INK); hex(c, x, y, z + 3f, if (sel) YELLOW else INK); hex(c, x, y, z, if (got) 0xFF2E9E78.toInt() else if (open) VIOLET else 0xFF4A3F62.toInt())
            c.save(); c.translate(x, y); c.scale(z / 40f, z / 40f); techIcon(c, k, got || open); c.restore()
            art.text(c, k.title, x, y + r + 17f, 16f, if (got) 0xFF9FF5D0.toInt() else WHITE, art.sign, Paint.Align.CENTER, 122f, 4f)
            hit(x - 58f, y - r, x + 58f, y + r + 18f) { pickTech = k }
        }
        val by = h - bottom - 142f
        art.plate(c, 10f, by, 390f, h - bottom - 10f, WHITE, INK, 11f)
        val k = pickTech
        if (k == null) { art.text(c, "Erbgut gibt es für Siege, Filmschurken", 200f, by + 50f, 20f, INK, art.sign, Paint.Align.CENTER, 350f); art.text(c, "und die bunten Spiralen in der Stadt.", 200f, by + 74f, 20f, INK, art.sign, Paint.Align.CENTER, 350f); art.text(c, "Tippe eine Wabe an.", 200f, by + 102f, 18f, 0xFF59605F.toInt(), art.sign, Paint.Align.CENTER) }
        else {
            val no = why(k)
            art.text(c, k.title, 26f, by + 32f, 27f, INK, max = 260f); art.para(c, k.text, 26f, by + 54f, 18f, 0xFF45424F.toInt(), 348f, 20f)
            if (no != null) art.text(c, no, 26f, by + 116f, 18f, if (store.tech(k)) GREEN else RED, max = 348f)
            else button(c, 214f, by + 82f, 374f, by + 122f, "Entwickeln (${k.cost})", GREEN, WHITE, 21f) { store.dna -= k.cost; store.learn(k); sim?.learn(k); out.sound(Sfx.DNA); out.sound(Sfx.BUY); out.buzz(40) }
        }
    }

    private fun techIcon(c: Canvas, k: Tech, lit: Boolean) {
        val w = if (lit) WHITE else 0xFF9A90B0.toInt()
        val u = k.up
        when {
            u != null -> art.icon(c, u, if (lit) t else 0f)
            k.genre != null -> { art.round(c, -24f, -15f, 24f, 15f, 4f, INK); art.round(c, -21f, -12f, 21f, 12f, 3f, w); for (s in intArrayOf(-1, 1)) { art.oval(c, s * 10f, 2f, 6.5f, 6.5f, INK); art.oval(c, s * 10f, 2f, 2.6f, 2.6f, w) }; art.rect(c, -17f, -10f, 17f, -6f, k.genre.side.color) }
            k.branch == Branch.WETTER -> { for (q in 0..2) art.oval(c, -12f + q * 12f, -6f - q % 2 * 6f, 11f, 10f, w); art.rect(c, -20f, -6f, 20f, 3f, w); art.seg(c, 2f, 4f, -5f, 14f, YELLOW, 4.5f); art.seg(c, -5f, 14f, 5f, 13f, YELLOW, 4.5f); art.seg(c, 5f, 13f, -2f, 25f, YELLOW, 4.5f) }
            k.branch == Branch.NETZE -> when (k.col) { 0 -> { art.seg(c, 6f, -22f, -8f, 3f, YELLOW, 6f); art.seg(c, -8f, 3f, 8f, 1f, YELLOW, 6f); art.seg(c, 8f, 1f, -6f, 23f, YELLOW, 6f) }
                1 -> { art.oval(c, 0f, 7f, 14f, 14f, 0xFF7CC8EA.toInt()); art.seg(c, 0f, -20f, -9f, 0f, 0xFF7CC8EA.toInt(), 7f); art.seg(c, 0f, -20f, 9f, 0f, 0xFF7CC8EA.toInt(), 7f) }
                else -> { art.oval(c, 0f, 8f, 13f, 14f, 0xFFFF7A2E.toInt()); art.seg(c, 0f, -20f, -7f, 2f, 0xFFFF7A2E.toInt(), 8f); art.seg(c, 0f, -20f, 8f, 4f, 0xFFFF7A2E.toInt(), 8f); art.oval(c, 0f, 13f, 6f, 8f, YELLOW) } }
            k.branch == Branch.RIVALEN -> { art.round(c, -16f, -20f, 16f, 8f, 5f, w); hexP.rewind(); hexP.moveTo(-16f, 4f); hexP.lineTo(16f, 4f); hexP.lineTo(0f, 23f); hexP.close(); art.fill.color = w; c.drawPath(hexP, art.fill); art.oval(c, 0f, -4f, 8f, 8f, when (k.col) { 0 -> Side.ZIEGE.color; 1 -> Side.HOERNCHEN.color; else -> Side.ZOMBIES.color }) }
            else -> { art.oval(c, 0f, -2f, 17f, 17f, w); for (s in intArrayOf(-1, 1)) { art.seg(c, s * 7f - 4f, -10f, s * 7f + 4f, -2f, INK, 3f); art.seg(c, s * 7f + 4f, -10f, s * 7f - 4f, -2f, INK, 3f) }; art.ovalLine(c, 0f, 7f, 5f, 4f, INK, 3f); for (q in 0..4) art.oval(c, 14f + q * 3f, 12f + q % 2 * 7f, 2f, 2f, 0xFFB6E36A.toInt()) }
        }
    }

    private fun filmScreen(c: Canvas) {
        labHead(c, "Videothek")
        val head = top + 66f; val ch = 92f; val content = Film.entries.size * (ch + 8f) + 20f
        scroll = scroll.coerceIn(0f, max(0f, content - (h - head - bottom)))
        c.save(); c.clipRect(-wrap, head, W + wrap, h)
        Film.entries.sortedBy { !store.film(it) }.forEachIndexed { n, f ->
            val y = head + 10f + n * (ch + 8f) - scroll; if (y > h || y + ch < head) return@forEachIndexed
            val got = store.film(f)
            art.plate(c, 10f, y, 390f, y + ch, if (got) 0xFFF4EFE2.toInt() else 0xFF8D86A0.toInt(), INK, 8f)
            // Kassette mit Farbe der Fraktion
            art.round(c, 20f, y + 18f, 92f, y + ch - 18f, 5f, INK); art.round(c, 23f, y + 21f, 89f, y + 38f, 3f, if (got) f.genre.side.color else 0xFF6B6680.toInt())
            for (s in 0..1) { art.oval(c, 40f + s * 32f, y + 56f, 11f, 11f, 0xFF4A4450.toInt()); art.oval(c, 40f + s * 32f, y + 56f, 4.5f, 4.5f, WHITE); if (got) { val a = t * 2f; art.seg(c, 40f + s * 32f, y + 56f, 40f + s * 32f + cos(a) * 10f, y + 56f + sin(a) * 10f, WHITE, 2f) } }
            art.text(c, if (got) f.villain else "Noch auf freiem Fuß", 104f, y + 27f, 21f, INK, max = 276f)
            art.text(c, f.title + " (" + f.year + ")", 104f, y + 46f, 17f, if (got) RED else INK, max = 276f)
            art.text(c, if (got) f.genre.habit else "Stargast in: " + region(f), 104f, y + 64f, 15.5f, 0xFF45424F.toInt(), max = 276f)
            art.text(c, if (got) "Für dich: " + f.genre.help else "Einsaugen macht ihn zum Überläufer.", 104f, y + 81f, 15.5f, if (got) GREEN else 0xFF45424F.toInt(), max = 276f)
        }
        c.restore()
        hit(0f, top, 70f, head) { closeLab() }
    }
    private fun region(f: Film) = f.regions.joinToString(", ") { World.atlas[it * 3].region.name }

    // ---------------------------------------------------------------- Einsatz

    private fun play(c: Canvas) {
        val s = sim ?: return
        cinema.frame(-wrap, W + wrap, h, top, bottom)
        show?.let { b ->
            val d = b.doom
            if (d == null) cinema.debut(c, b, showT, t, Talk.herald(s.level.culture)) else { val e = Timing.horror(d); if (showT < e) cinema.horror(c, d, showT, t, Talk.herald(s.level.culture)) else cinema.chiefs(c, d, showT - e, t, cam, Talk.herald(s.level.culture)) }
            if (showT > .25f) hit(-wrap, 0f, W + wrap, h) { skip() }
            if (paused) pauseBox(c) else if (showT > .8f) art.text(c, "Tippen: weiter", 388f, h - bottom - 14f, 17f, alpha(WHITE, .7f), align = Paint.Align.RIGHT)
            return
        }
        world(c, s)
        hud(c, s)
        when {
            paused -> pauseBox(c)
            s.offer != null -> offerBox(c, s)
            s.phase == Phase.WON -> wonBox(c, s)
            s.phase == Phase.LOST -> lostBox(c, s)
        }
    }

    /** Bildposition eines Weltpunkts in Bedieneinheiten. */
    private fun spot(x: Float, y: Float, z: Float): Boolean {
        val q = cam?.project(x, y, z) ?: return false
        px = q[0] * (W + 2 * wrap) - wrap; py = q[1] * h
        return px > -wrap - 60f && px < W + wrap + 60f && py > -60f && py < h + 60f
    }
    private var px = 0f; private var py = 0f

    private fun world(c: Canvas, s: Sim) {
        weather(c, s)
        if (s.phase != Phase.RUN) return
        for (f in s.texts) if (f.life > 0f && spot(f.x, if (f.big) 90f else 46f, f.y + 24f)) {
            val pop = 1f + max(0f, f.life - 1.15f) * 3f
            val size = (if (f.big) 36f else 19f) * pop; val half = min(165f, art.width(f.text, size, art.loud) / 2) + 8f
            art.text(c, f.text, px.coerceIn(if (f.big) min(half + 48f, 200f) else half, W - half), py, size, alpha(f.color, min(1f, f.life * 3f)), art.loud, Paint.Align.CENTER, 330f, if (f.life > .3f) 6f else 0f)
        }
        for (b in s.bubbles) bubble(c, b)
        rant(c, s)
    }

    /** Der Sturm hat eine Meinung zur Konkurrenz. */
    private fun rant(c: Canvas, s: Sim) {
        if (s.shout.isEmpty() || s.shoutAge > 2.6f) return
        val u = min(1f, s.shoutAge * 8f) * min(1f, (2.6f - s.shoutAge) * 7f).coerceAtLeast(0f); if (u < .05f) return
        if (!spot(s.x, s.r * 3.7f, s.y)) return
        val tx = px.coerceIn(90f, 310f); val ty = py.coerceIn(top + 330f, h - 240f); val ls = split(s.shout.uppercase()); val w = min(330f, ls.maxOf { art.width(it, 25f, art.loud) } + 44f); val hh = ls.size * 28f + 26f
        val cx = tx.coerceIn(w / 2 + 12f, 388f - w / 2); val b = ty - 26f; val shiver = sin(t * 60f) * 1.6f * max(0f, 1f - s.shoutAge)
        c.save(); c.scale(u * (1f + .3f * (1f - u)), u * (1f + .3f * (1f - u)), tx, ty); c.translate(shiver, 0f)
        // Zackenrand: hier wird geschimpft
        for (pass in 0..1) { val e = if (pass == 0) 4f else 0f; tail.rewind(); val n = 26
            for (k in 0 until n) { val a = k * 6.2832f / n; val z = if (k % 2 == 0) 1.16f else .98f; val qx = cx + cos(a) * (w / 2 * 1.12f * z + e); val qy = b - hh / 2 + sin(a) * (hh / 2 * 1.4f * z + e); if (k == 0) tail.moveTo(qx, qy) else tail.lineTo(qx, qy) }
            tail.close(); art.fill.color = if (pass == 0) INK else 0xFFE9DCFF.toInt(); c.drawPath(tail, art.fill) }
        ls.forEachIndexed { k, l -> art.text(c, l, cx, b - hh + 32f + k * 28f, 25f, 0xFF5A1E9A.toInt(), art.loud, Paint.Align.CENTER, w - 30f) }
        c.restore()
    }

    private fun bubble(c: Canvas, b: Bubble) {
        val a = b.who
        val tall = when (a.who) { Who.TRUCK -> 58f; Who.GOAT -> 46f; Who.SITTER -> 40f; Who.KID -> 34f; Who.BOSS -> 150f; Who.SCHURKE -> 92f; Who.DAEMON -> 88f; Who.DOOM -> 170f; Who.LAMA -> 58f + max(0, a.loot) * 3f; Who.TORNADO -> 150f; Who.STREITHAHN -> 58f; Who.TEUFEL -> 42f; else -> 36f }
        if (!spot(a.x, tall, a.y)) return
        val tx = px; val ty = py
        val pop = min(1f, b.age * 9f).let { it * (1f + .35f * (1f - it)) } * min(1f, (2.4f - b.age) * 7f).coerceAtLeast(0f)
        if (pop < .05f) return
        art.line.typeface = art.sign
        val lines = split(b.text)
        val w = lines.maxOf { art.width(it, 19f) } + 22f; val hh = lines.size * 20f + 12f
        val by = ty - 14f
        // Links oben haengt die Bewaffnung
        val cx = tx.coerceIn(w / 2 + if (by - hh < top + 350f && screen == Screen.PLAY) 76f else 6f, W - w / 2 - 6f)
        if (by - hh < top + 100f) return
        c.save(); c.scale(pop, pop, tx, ty)
        tail.rewind(); tail.moveTo(tx.coerceIn(cx - w / 2 + 14f, cx + w / 2 - 14f) - 7f, by - 3f); tail.rLineTo(14f, 0f); tail.lineTo(tx, ty + 1f); tail.close()
        art.round(c, cx - w / 2 - 2.5f, by - hh - 2.5f, cx + w / 2 + 2.5f, by + 2.5f, 12f, INK)
        art.line.color = INK; art.line.strokeWidth = 5f; c.drawPath(tail, art.line)
        art.round(c, cx - w / 2, by - hh, cx + w / 2, by, 10f, WHITE)
        art.fill.color = WHITE; c.drawPath(tail, art.fill)
        lines.forEachIndexed { k, l -> art.text(c, l, cx, by - hh + 21f + k * 20f, 19f, INK, art.sign, Paint.Align.CENTER) }
        c.restore()
    }
    private val tail = android.graphics.Path()

    /** Lange Sprueche in zwei etwa gleich lange Zeilen. */
    private fun split(t: String): List<String> {
        if (t.length < 17) return listOf(t)
        val cut = t.indices.filter { t[it] == ' ' }.minByOrNull { abs(it - t.length / 2) } ?: return listOf(t)
        return listOf(t.substring(0, cut), t.substring(cut + 1))
    }

    /** Eilmeldung am unteren Rand. */
    private fun ticker(c: Canvas, s: Sim) {
        if (s.headline.isEmpty() || s.headAge > 5f) return
        val e = min(1f, min(s.headAge * 5f, (5f - s.headAge) * 5f)); val y = h - bottom * .6f - 40f * e
        art.rect(c, -wrap, y, W + wrap, h, INK); art.rect(c, -wrap, y + 2.5f, W + wrap, h, WHITE)
        art.rect(c, -wrap, y + 2.5f, 50f, h, RED)
        art.text(c, "EIL", 25f, y + 27f, 22f, WHITE, art.sign, Paint.Align.CENTER)
        art.text(c, s.headline, 60f, y + 26.5f, 20f, INK, art.sign, max = 330f)
    }

    /** Alles, was ueber der Welt liegt: Wolkenschatten, Wind, Niederschlag, Licht. */
    private fun weather(c: Canvas, s: Sim) {
        val th = s.level.region.theme; val l = -wrap; val r = W + wrap; val span = W + 2 * wrap + 300f
        val wild = s.frenzy > 0f
        when (th) {
            Theme.MILD -> rain(c, 26, .32f)
            Theme.WEIHNACHT -> for (k in 0 until 44) { val y = (t * (60f + k % 5 * 18f) + k * 97f) % (h + 20f) - 10f; val x = ((k * 53f + sin(t + k) * 26f) % (W + 2 * wrap) + W + 2 * wrap) % (W + 2 * wrap) - wrap; val q = 1.8f + k % 3; art.oval(c, x, y, q, q, alpha(WHITE, .9f)) }
            Theme.VELTHAR -> for (k in 0 until 30) { val y = h + 10f - (t * (34f + k % 5 * 14f) + k * 97f) % (h + 20f); val x = -wrap + (k * 61.7f) % (W + 2 * wrap) + sin(t + k) * 18f; val a = .35f + .6f * abs(sin(t * 2f + k)); art.seg(c, x - 4f, y, x + 4f, y, alpha(longArrayOf(0xFF35C4B8, 0xFFE86AB0, 0xFFF2BE3A)[k % 3].toInt(), a), 2f); art.seg(c, x, y - 4f, x, y + 4f, alpha(WHITE, a), 2f) }
            Theme.ICE, Theme.ALPINE -> for (k in 0 until 30) { val y = (t * (70f + k % 5 * 22f) + k * 97f) % (h + 20f) - 10f; val x = ((k * 53f + sin(t * 1.3f + k) * 22f - t * 40f) % (W + 2 * wrap) + W + 2 * wrap) % (W + 2 * wrap) - wrap; val q = 1.6f + k % 3; art.oval(c, x, y, q, q, alpha(WHITE, .85f)) }
            Theme.MEER -> for (k in 0 until 22) { val y = h + 20f - (t * (60f + k % 5 * 20f) + k * 97f) % (h + 40f); val x = -wrap + (k * 61.7f) % (W + 2 * wrap) + sin(t * 2f + k) * 9f; art.ovalLine(c, x, y, 3f + k % 4 * 2f, 3f + k % 4 * 2f, alpha(WHITE, .5f), 1.8f) }
            Theme.MOND -> for (k in 0 until 26) { val a = .25f + .5f * abs(sin(t * .8f + k * 1.7f)); art.oval(c, -wrap + (k * 97.3f) % (W + 2 * wrap), (k * 53.9f + t * 3f) % h, 1.4f, 1.4f, alpha(WHITE, a)) }
            Theme.HOELLE -> for (k in 0 until 26) { val y = h + 10f - (t * (90f + k % 5 * 26f) + k * 97f) % (h + 20f); val x = -wrap + (k * 61.7f) % (W + 2 * wrap) + sin(t * 3f + k) * 12f; art.oval(c, x, y, 2f + k % 2, 2f + k % 2, alpha(if (k % 3 == 0) YELLOW else 0xFFFF7A2E.toInt(), .8f)) }
            Theme.SUESS -> for (k in 0 until 26) { val y = (t * (80f + k % 5 * 20f) + k * 97f) % (h + 20f) - 10f; val x = -wrap + (k * 61.7f) % (W + 2 * wrap); val a = t * 3f + k; art.seg(c, x, y, x + cos(a) * 7f, y + sin(a) * 7f, intArrayOf(RED, YELLOW, 0xFF5CB8A8.toInt(), 0xFFA86BD6.toInt(), WHITE)[k % 5], 3f) }
            Theme.DESERT -> for (k in 0 until 20) { val x = (t * (260f + k % 4 * 70f) + k * 91f) % (span) - 60f - wrap; val y = (k * 79f) % h + sin(t * 2f + k) * 10f; art.seg(c, x, y, x + 26f, y + 2f, alpha(0xFFFFE6B5.toInt(), .5f), 2f) }
            Theme.WARM -> for (k in 0 until 14) { val x = (t * (90f + k % 4 * 34f) + k * 71f) % (W + 2 * wrap + 40f) - 20f - wrap; val y = (k * 113f + t * 50f) % (h + 20f); c.save(); c.translate(x, y + sin(t * 3f + k) * 9f); c.rotate(t * 160f + k * 40f); art.oval(c, 0f, 0f, 6f, 2.6f, if (k % 3 == 0) 0xFFE0743A.toInt() else 0xFF6FA24A.toInt()); c.restore() }
        }
        // Windfahnen, je schneller desto deutlicher
        val v = min(1f, hypot(s.vx, s.vy) / 200f)
        if (v > .15f) for (k in 0..6) {
            val p = (t * 1.5f + k * .143f) % 1f; val a = k * 2.4f + t * .5f; val d = 90f + p * 190f
            rf.set(200f - d, h * .5f - d * 1.2f, 200f + d, h * .5f + d * 1.2f)
            art.line.color = alpha(WHITE, .3f * v * sin(p * 3.14f)); art.line.strokeWidth = 2.4f
            c.drawArc(rf, Math.toDegrees(a.toDouble()).toFloat() + t * 130f, 26f, false, art.line)
        }
        art.vignette(c, l, 0f, r, h, if (wild) 0xFF3A1466.toInt() else 0xFF101C2B.toInt(), if (wild) .8f else .42f)
        val low = s.puste / s.maxPuste
        if (s.phase == Phase.RUN && low < .28f && !wild) art.vignette(c, l, 0f, r, h, RED, (1f - low / .28f) * (.55f + .35f * sin(t * 7f)))
        if (s.flash > 0f) art.rect(c, l, 0f, r, h, alpha(WHITE, s.flash * .55f))
    }

    /** Aktionsknopf und Vorrat der DLC-Figur. */
    private fun grip(c: Canvas, q: Avatar) {
        val g = q.craft; val on = g.ready >= 1f; val s = sim ?: return
        val z = if (g is Conga && g.hit) 5f else if (on) 1.5f * sin(t * 5f) else 0f
        art.oval(c, BX, by, 43f + z, 43f + z, INK); art.oval(c, BX, by, 38f + z, 38f + z, if (on) q.who.side.color else 0xFF6A6675.toInt()); badge(c, BX, by, 19f, q.who.side)
        if (!on) { art.line.color = WHITE; art.line.strokeWidth = 5f; rf.set(BX - 39f, by - 39f, BX + 39f, by + 39f); c.drawArc(rf, -90f, 360f * g.ready, false, art.line) }
        art.text(c, g.label, BX, by + 62f, 21f, WHITE, art.sign, Paint.Align.CENTER, 112f, 5f)
        if (g.note.isNotEmpty()) art.text(c, g.note, BX + 48f, by - 54f, 20f, YELLOW, art.sign, Paint.Align.RIGHT, 230f, 5f)
        val show = min(1f, min((s.time - 3.8f) * 4f, (11f - s.time) * 3f))
        if (show > 0f) { val tall = 30f + 24f * art.para(c, g.how, 34f, -999f, 21f, INK, 332f, 24f); val y = h - bottom - 172f - tall; art.plate(c, 18f, y, 382f, y + tall, WHITE, INK, 12f); art.para(c, g.how, 34f, y + 32f, 21f, INK, 332f, 24f) }
    }

    private fun hud(c: Canvas, s: Sim) {
        if (s.phase != Phase.RUN) return
        ticker(c, s)
        val y = top + 10f
        // Puste
        val low = s.puste < s.maxPuste * .28f
        art.round(c, 10f, y, 334f, y + 26f, 8f, INK)
        val w = 319f * (s.puste / s.maxPuste).coerceIn(0f, 1f)
        if (w > 4f) art.round(c, 12.5f, y + 2.5f, 12.5f + w, y + 23.5f, 6f, if (low && (t * 6).toInt() % 2 == 0) WHITE else if (low) RED else 0xFF7CC8EA.toInt())
        art.text(c, s.level.hero?.energy ?: "Puste", 20f, y + 20f, 19f, WHITE, outline = 4f)
        // Verwuestung
        val y2 = y + 32f
        art.round(c, 10f, y2, 334f, y2 + 26f, 8f, INK)
        // Wer hat wie viele? Jede Seite in ihrer Farbe
        var sx = 12.5f; val per = 319f / (s.crowd * s.target).coerceAtLeast(1f)
        c.save(); c.clipRect(12.5f, y2 + 2.5f, 331.5f, y2 + 23.5f)
        for (o in Side.entries) { val q = s.kills[o.ordinal] * per; if (q > 0f) art.rect(c, sx, y2 + 2.5f, sx + q, y2 + 23.5f, if (o == Side.STURM) s.level.hero?.side?.color ?: o.color else o.color); sx += q }
        c.restore()
        for (k in 1..3) { val px = 12.5f + 319f * Sim.STAGES[k]; art.rect(c, px - 1f, y2 + 3f, px + 1f, y2 + 23f, if (s.stage > k) INK else WHITE) }
        val foe = s.rival
        art.text(c, "Du ${s.kills[0]}", 20f, y2 + 20f, 19f, WHITE, outline = 4f)
        art.text(c, if (s.kills[foe.ordinal] == 0) "noch keine Konkurrenz" else "${foe.title} ${s.kills[foe.ordinal]}", 324f, y2 + 20f, 19f, WHITE, align = Paint.Align.RIGHT, outline = 4f)
        // Maehlstrom-Leiste
        art.round(c, 10f, y2 + 32f, 334f, y2 + 52f, 7f, INK)
        val rw = 320f * if (s.frenzy > 0f) s.frenzy / 6f else s.rage
        if (rw > 5f) art.round(c, 12f, y2 + 34f, 12f + rw, y2 + 50f, 5f, if (s.frenzy > 0f && (t * 10).toInt() % 2 == 0) WHITE else if (s.rage > .8f) 0xFFC98BFF.toInt() else VIOLET)
        art.text(c, s.level.hero?.fury ?: "Mählstrom", 20f, y2 + 47.5f, 16f, WHITE, outline = 4f)
        // Ziegenwunsch
        val done = s.wishNow >= s.wishGoal
        art.round(c, 10f, y2 + 58f, 226f, y2 + 86f, 9f, INK); art.round(c, 12f, y2 + 60f, 224f, y2 + 84f, 7f, if (done) GREEN else 0xFFF4EFE2.toInt())
        c.save(); c.translate(27f, y2 + 74f); c.scale(.095f, .095f); art.goatHead(c, if (done) abs(sin(t * 12f)) else .1f); c.restore()
        art.text(c, if (done) "Ziege zufrieden" else "Ziege will " + s.wish.text.format(s.wishGoal), 44f, y2 + 78f, 17f, if (done) WHITE else INK, max = 132f)
        art.text(c, "${min(s.wishNow, s.wishGoal)}/${s.wishGoal}", 218f, y2 + 78f, 18f, if (done) WHITE else INK, align = Paint.Align.RIGHT)
        // Sturmstufe
        art.round(c, 342f, y + 58f, 392f, y + 100f, 10f, INK); art.round(c, 344.5f, y + 60.5f, 389.5f, y + 97.5f, 8f, if (s.frenzy > 0f) VIOLET else YELLOW)
        art.text(c, "F${s.stage}", 367f, y + 89f, 25f + 12f * s.kick, if (s.frenzy > 0f) WHITE else INK, art.loud, Paint.Align.CENTER)
        art.text(c, "+${shownScrap.toInt()}", 390f, y + 122f, 20f, YELLOW, art.sign, Paint.Align.RIGHT, outline = 4f)
        // Kette
        if (s.combo >= 3) {
            val hot = min(1f, s.combo / 30f); val sz = 34f + 20f * hot + (if (s.comboLeft > Sim.CHAIN_TIME - .15f) 7f else 0f)
            c.save(); c.translate(360f, y + 176f); c.rotate(-7f + sin(t * 30f) * hot * 2.5f)
            art.text(c, "${s.combo}", 26f, 0f, sz, mix(WHITE, 0xFFFF7A2E.toInt(), hot), art.loud, Paint.Align.RIGHT, outline = 8f)
            art.text(c, "Kette", 26f, 20f, 19f, WHITE, art.sign, Paint.Align.RIGHT, outline = 5f)
            art.rect(c, -44f, 27f, 26f, 33f, INK); art.rect(c, -42.5f, 28.5f, -42.5f + 67f * (s.comboLeft / Sim.CHAIN_TIME).coerceIn(0f, 1f), 31.5f, YELLOW); c.restore()
        }
        // Pause
        art.round(c, 342f, y, 392f, y + 50f, 10f, INK); art.round(c, 344.5f, y + 2.5f, 389.5f, y + 47.5f, 8f, WHITE)
        art.rect(c, 358f, y + 14f, 364f, y + 36f, INK); art.rect(c, 370f, y + 14f, 376f, y + 36f, INK)
        hit(338f, y - 6f, 400f, y + 58f) { paused = true }
        // Bewaffnung mit Ladeanzeige
        var iy2 = y2 + 112f; val step = if (Up.entries.count { it.absurd && s.lv[it.ordinal] > 0 } > 5) 38f else 43f
        for (u in Up.entries) if (u.absurd && s.lv[u.ordinal] > 0) {
            art.oval(c, 30f, iy2, 19f, 19f, INK); art.oval(c, 30f, iy2, 17f, 17f, 0xFFF4EFE2.toInt())
            c.save(); c.translate(30f, iy2); c.scale(.56f, .56f); art.icon(c, u, t); c.restore()
            art.line.color = YELLOW; art.line.strokeWidth = 3f; rf.set(12.5f, iy2 - 17.5f, 47.5f, iy2 + 17.5f)
            c.drawArc(rf, -90f, 360f * (1f - (s.cool[u.ordinal] / 5f).coerceIn(0f, 1f)), false, art.line)
            art.text(c, if (u == Up.KINDER) "${s.lv[u.ordinal]}  (${s.kids} an Bord)" else "${s.lv[u.ordinal]}", 52f, iy2 + 7f, 18f, WHITE, outline = 4f)
            iy2 += step
        }
        s.hero?.let { q ->
            val hy = y2 + 114f; val z = if (q.load < .06f) 5f else 0f
            art.oval(c, 34f, hy, 25f + z, 25f + z, INK); badge(c, 34f, hy, 15f + z, q.who.side)
            art.line.color = YELLOW; art.line.strokeWidth = 4f; rf.set(12f - z, hy - 22f - z, 56f + z, hy + 22f + z); c.drawArc(rf, -90f, 360f * q.load, false, art.line)
            art.text(c, q.who.special.trimEnd('!').lowercase().replaceFirstChar { it.uppercase() }, 66f, hy + 7f, 19f, WHITE, outline = 4f)
            grip(c, q)
            if (q.who == Hero.LAMA) art.text(c, if (q.seen > 0f) "Detlef guckt! Stehen bleiben!" else "${q.hats} Hüte", 14f, hy + 48f, 20f, if (q.seen > 0f && (t * 6).toInt() % 2 == 0) RED else YELLOW, outline = 5f)
        }
        s.event?.let { e -> if (e.length > 3f) {
            art.round(c, 232f, y2 + 58f, 334f, y2 + 86f, 9f, INK); art.round(c, 234f, y2 + 60f, 234f + 98f * (s.eventLeft / max(e.length, s.eventLeft)).coerceIn(.12f, 1f), y2 + 84f, 7f, VIOLET)
            art.text(c, e.title.trimEnd('!').lowercase().replaceFirstChar { it.uppercase() }, 283f, y2 + 78f, 17f, WHITE, art.sign, Paint.Align.CENTER, 90f, 4f)
        } }
        if (s.time > 3.6f && s.level.era?.wired != false) utilities(c, s, y2 + 170f)
        radar(c, s)
        bossBar(c, s)
        // Ortsschild zum Einstieg
        val intro = min(1f, min(s.time * 4f, (3.6f - s.time) * 4f))
        if (intro > 0f) {
            val iy = y2 + 96f - (1f - intro) * 330f
            val era = s.level.era; val hero = s.level.hero
            art.plate(c, 50f, iy, 350f, iy + 162f, YELLOW, INK, 10f)
            art.text(c, if (era != null) era.twist else if (hero != null) "Du bist " + hero.name1 else "Im Rathaus: " + s.council.mayor, 200f, iy + 145f, 18f, 0xFF5A1E9A.toInt(), art.sign, Paint.Align.CENTER, 284f)
            art.text(c, "Heimvorteil: " + (if (s.out.lead == Side.SEUCHE) s.out.disease else s.out.lead.title), 200f, iy + 121f, 18f, INK, art.sign, Paint.Align.CENTER, 280f)
            art.text(c, s.level.city.name, 200f, iy + 44f, 38f, INK, art.sign, Paint.Align.CENTER, 270f)
            art.text(c, s.level.city.joke, 200f, iy + 73f, 19f, INK, art.sign, Paint.Align.CENTER, 274f)
            art.text(c, "Ziegenwunsch: " + s.wish.text.format(s.wishGoal) + ". " + s.wish.why, 200f, iy + 98f, 17f, RED, art.sign, Paint.Align.CENTER, 280f)
        }
        // Worum es geht, steht in den ersten beiden Orten dabei
        if (s.level.dlc == null && s.level.nr < 2 && s.time > 3.8f && s.time < 9f) { art.text(c, "Hol mehr Menschen als", 200f, y2 + 120f, 27f, WHITE, art.sign, Paint.Align.CENTER, 300f, 6f); art.text(c, s.out.lead.title + " und Kollegen!", 200f, y2 + 150f, 27f, YELLOW, art.sign, Paint.Align.CENTER, 300f, 6f) }
        // Daumenknueppel
        if (held && dragged && !paused) {
            art.ovalLine(c, downX, downY, 46f, 46f, alpha(WHITE, .6f), 4f)
            art.oval(c, downX + s.jx * 46f, downY + s.jy * 46f, 21f, 21f, alpha(INK, .55f)); art.oval(c, downX + s.jx * 46f, downY + s.jy * 46f, 18f, 18f, alpha(WHITE, .85f))
        } else if (!s.started && s.time > .6f) {
            val py = h - bottom - 120f; val a = sin(t * 2.4f)
            art.text(c, "Daumen drauf und ziehen", 200f, py - 58f, 26f, WHITE, art.sign, Paint.Align.CENTER, outline = 6f)
            art.ovalLine(c, 200f, py, 46f, 46f, alpha(WHITE, .7f), 4f); art.oval(c, 200f + a * 34f, py, 21f, 21f, INK); art.oval(c, 200f + a * 34f, py, 18f, 18f, WHITE)
        }
    }

    private var cells = IntArray(0); private var cellsOf: Sim? = null; private var cellsAt = 0f
    /** Kleine Karte: Die Stadt ist jetzt zu gross fuer einen Blick. */
    private fun radar(c: Canvas, s: Sim) {
        val n = s.cells
        if (cellsOf !== s || s.time - cellsAt > .6f || s.time < cellsAt) {
            cellsOf = s; cellsAt = s.time; val up = IntArray(n * n); val all = IntArray(n * n)
            for (q in s.things) if (q.kind >= Kind.HOUSE) { val k = (q.x / Sim.CELL).toInt().coerceIn(0, n - 1) + (q.y / Sim.CELL).toInt().coerceIn(0, n - 1) * n; all[k]++; if (q.alive) up[k]++ }
            cells = IntArray(n * n) { if (all[it] == 0) 0xFF6FA24A.toInt() else mix(0xFF4A3A40.toInt(), 0xFFF0D8A8.toInt(), up[it] / all[it].toFloat()) }
        }
        val z = 88f; val x0 = 10f; val y0 = h - bottom - 146f; val q = z / n; art.round(c, x0 - 3f, y0 - 3f, x0 + z + 3f, y0 + z + 3f, 8f, INK)
        for (k in 0 until n * n) { val a = x0 + k % n * q; val b = y0 + k / n * q; art.rect(c, a + .5f, b + .5f, a + q - .5f, b + q - .5f, cells[k]) }
        val m = z / s.size
        for (a in s.actors) { if (a.gone) continue; val o = a.who.side; if (o != null && o != Side.STURM) art.rect(c, x0 + a.x * m - 1.5f, y0 + a.y * m - 1.5f, x0 + a.x * m + 1.5f, y0 + a.y * m + 1.5f, o.color); if (a.who == Who.BOSS || a.who == Who.TORNADO) art.oval(c, x0 + a.x * m, y0 + a.y * m, 4f, 4f, RED) }
        if (s.inferno.open) { val g = 4f + sin(t * 8f); art.oval(c, x0 + s.inferno.x * m, y0 + s.inferno.y * m, g, g, 0xFFFF5A1E.toInt()) }
        art.oval(c, x0 + s.x * m, y0 + s.y * m, 5.5f, 5.5f, INK); art.oval(c, x0 + s.x * m, y0 + s.y * m, 4f, 4f, WHITE)
    }

    /** Strom, Wasser, Gas: Anteil der versorgten Bloecke. */
    private fun utilities(c: Canvas, s: Sim, y: Float) {
        for (l in Line.entries) {
            val v = s.grid.share(l); val yy = y + l.ordinal * 30f; val col = when (l) { Line.STROM -> YELLOW; Line.WASSER -> 0xFF7CC8EA.toInt(); Line.GAS -> 0xFFFF9A4A.toInt() }
            art.round(c, 326f, yy, 392f, yy + 24f, 7f, INK); if (v > .06f) art.round(c, 328f, yy + 2f, 328f + 62f * v, yy + 22f, 5f, col)
            art.text(c, if (v == 0f) l.title + " aus" else l.title, 359f, yy + 17.5f, 15f, WHITE, art.sign, Paint.Align.CENTER, 60f, 3.5f)
        }
    }

    private fun bossBar(c: Canvas, s: Sim) {
        val b = s.boss; val who = s.foe
        if (b != null && who != null) rage(c, s, b, who.title, b.hp / s.bossMax, RED, h - bottom - 96f)
        val a = s.apocalypse; val l = a?.lead
        if (s.progress >= s.target && (b != null || l != null)) art.text(c, if (b != null) "Erst den da unten wegpusten!" else "Erst den Weltuntergang absagen!", 200f, h - bottom - (if (b != null && l != null) 186f else 132f), 24f, if ((t * 3).toInt() % 2 == 0) YELLOW else WHITE, art.sign, Paint.Align.CENTER, 330f, 6f)
        if (a != null && l != null && !a.over) rage(c, s, l, a.doom.title, l.hp / a.max, a.doom.col, h - bottom - if (b != null) 150f else 96f)
    }

    private fun rage(c: Canvas, s: Sim, b: Actor, title: String, hp: Float, col: Int, y: Float) {
        art.round(c, 40f, y, 360f, y + 24f, 8f, INK)
        val w = 315f * hp.coerceIn(0f, 1f); if (w > 5f) art.round(c, 42.5f, y + 2.5f, 42.5f + w, y + 21.5f, 6f, col)
        art.text(c, title, 200f, y - 6f, 22f, WHITE, art.sign, Paint.Align.CENTER, 320f, 5f)
        // Pfeil, wenn er ausserhalb des Bildes schmollt
        if (spot(b.x, 60f, b.y) && px in 10f..390f && py in top + 60f..h - 60f) return
        val a = kotlin.math.atan2(b.y - s.y, b.x - s.x); val ax = 200f + cos(a) * 150f; val ay = h * .5f + sin(a) * min(230f, h * .3f)
        c.save(); c.translate(ax, ay); c.rotate(Math.toDegrees(a.toDouble()).toFloat()); val k = 1f + .15f * sin(t * 10f); c.scale(k, k)
        for ((q, z) in arrayOf(INK to 13f, col to 7f)) { art.seg(c, -14f, 0f, 12f, 0f, q, z); art.seg(c, 12f, 0f, 0f, -12f, q, z); art.seg(c, 12f, 0f, 0f, 12f, q, z) }; c.restore()
    }

    private fun offerBox(c: Canvas, s: Sim) {
        val o = s.offer ?: return
        val inn = min(1f, offerT * 5f)
        full(c, alpha(NIGHT, .78f * inn))
        art.fill.color = alpha(VIOLET, .28f * inn)
        rf.set(-700f, h * .22f - 900f, 1100f, h * .22f + 900f)
        for (k in 0 until 10) c.drawArc(rf, t * 14f + k * 36f, 16f, true, art.fill)
        hits.clear()
        val hy = max(top + 96f, h * .17f)
        val pop = 1f + max(0f, .35f - offerT) * 3f
        art.text(c, "STUFE F${s.stage}", 200f, hy, 52f * pop, YELLOW, art.loud, Paint.Align.CENTER, 380f, 12f)
        art.text(c, (s.level.hero?.name1 ?: "Der Sturm") + " wächst. Such dir was aus.", 200f, hy + 36f, 23f, WHITE, art.sign, Paint.Align.CENTER, 370f, 5f)
        o.forEachIndexed { k, p ->
            val u = ((offerT - .12f - k * .09f) * 4.5f).coerceIn(0f, 1f); val e = 1f - (1f - u) * (1f - u) * (1f - u)
            val y = hy + 66f + k * 124f; val sh = (1f - e) * (if (k % 2 == 0) -440f else 440f)
            val press = held && downX in 22f..378f && downY in y..y + 110f
            c.save(); c.translate(sh, if (press) 3f else 0f); c.rotate((k - 1) * .8f, 200f, y + 55f)
            val old = p.up?.let { s.lv[it.ordinal] } ?: 0; val new = p.up != null && old == 0
            art.plate(c, 22f, y, 378f, y + 110f, if (p.up == null) YELLOW else WHITE, INK, 13f)
            c.save(); c.translate(76f, y + 55f); c.scale(1.75f, 1.75f)
            when (p) { Perk.APPETIT, Perk.RUDEL, Perk.SPEZIAL -> { val o = s.level.hero?.side ?: Side.STURM; when (p) { Perk.APPETIT -> badge(c, 0f, 0f, 21f, o); Perk.RUDEL -> { badge(c, -13f, 5f, 11f, o); badge(c, 13f, 5f, 11f, o); badge(c, 0f, -8f, 11f, o) } ; else -> { for (q in 0..7) { val a = q * .785f + t; art.seg(c, cos(a) * 15f, sin(a) * 15f, cos(a) * 26f, sin(a) * 26f, INK, 7f); art.seg(c, cos(a) * 15f, sin(a) * 15f, cos(a) * 26f, sin(a) * 26f, VIOLET, 4f) }; badge(c, 0f, 0f, 13f, o) } } }
                Perk.ZIEGEN -> { c.translate(0f, 13f); art.goat(c, 1f, 1f, t) } ; Perk.LUFT -> art.icon(c, Up.PUSTE, t); Perk.BOHNEN -> art.icon(c, Up.TEMPO, t); Perk.KNIFF1, Perk.KNIFF2, Perk.KNIFF3, Perk.KNIFF4 -> { badge(c, 0f, 2f, 17f, s.level.hero!!.side); for (q in 0..s.hero!!.skill[p.trick].coerceAtMost(5)) art.oval(c, -15f + q * 6f, -24f, 2.6f, 2.6f, INK) }; else -> art.icon(c, p.up!!, t) }
            c.restore()
            val own = if (p.trick >= 0) Skill.of(s.level.hero!!)[p.trick] else null
            art.text(c, own?.title ?: p.title, 134f, y + 45f, 29f, INK, max = 230f)
            art.para(c, own?.text ?: p.desc, 134f, y + 68f, 19f, 0xFF45424F.toInt(), 228f)
            if (p.up != null) art.text(c, if (new && p.up.absurd) "Neu an Bord" else "Stufe $old auf ${old + 2}", 134f, y + 95f, 18f, if (new && p.up.absurd) RED else GREEN)
            c.restore()
            // Kurze Sperre, damit der Daumen vom Steuern nicht versehentlich waehlt
            if (offerT > .45f) hit(22f, y, 378f, y + 110f) { s.choose(p); out.sound(Sfx.BUY); out.buzz(35) }
        }
    }

    private fun pauseBox(c: Canvas) {
        full(c, alpha(INK, .55f))
        hits.clear()
        val y = h * .32f
        art.plate(c, 40f, y, 360f, y + 318f, WHITE, INK, 12f)
        art.text(c, "Windstille", 200f, y + 52f, 38f, INK, art.sign, Paint.Align.CENTER)
        button(c, 62f, y + 76f, 338f, y + 130f, "Weiterwirbeln", YELLOW, INK, 27f) { paused = false }
        if (sim?.level?.hero == null) button(c, 62f, y + 144f, 338f, y + 190f, "Forschung (${store.dna} Erbgut)", VIOLET, WHITE, 23f) { lab(Screen.PLAY) }
        else art.para(c, "Hier zählt nur dein Hunger. Forschung und Waffen gehören dem Sturm.", 200f, y + 164f, 20f, 0xFF45424F.toInt(), 270f, align = Paint.Align.CENTER)
        button(c, 62f, y + 204f, 338f, y + 248f, "Aufgeben", 0xFFD3D8D4.toInt(), INK, 23f) { paused = false; leave() }
        val a = store.sound; val b = store.vibration
        toggle(c, 62f, y + 262f, "Ton", a) { store.sound = !a; out.applySettings() }
        toggle(c, 206f, y + 262f, "Vibration", b) { store.vibration = !b; out.applySettings(); out.buzz(40) }
    }

    private fun toggle(c: Canvas, x: Float, y: Float, label: String, on: Boolean, act: () -> Unit) {
        art.round(c, x, y + 10f, x + 38f, y + 30f, 10f, INK); art.round(c, x + 2f, y + 12f, x + 36f, y + 28f, 8f, if (on) GREEN else 0xFFB4BBB6.toInt())
        art.oval(c, if (on) x + 28f else x + 10f, y + 20f, 7f, 7f, WHITE)
        art.text(c, label, x + 46f, y + 27f, 21f, INK)
        hit(x - 4f, y - 4f, x + 132f, y + 46f, act)
    }

    private fun ease(a: Float, b: Float): Float { val u = ((endT - a) / (b - a)).coerceIn(0f, 1f); return 1f - (1f - u) * (1f - u) * (1f - u) }

    private fun wonBox(c: Canvas, s: Sim) {
        if (endT < 0f) return
        val gy = h * .36f
        val laughing = endT > .45f && endT < 3.6f
        if (laughing) for (k in 0..2) { val u = ((endT - .45f) * .9f + k * .33f) % 1f; art.text(c, "HÄ", 200f + (if (k % 2 == 0) -1 else 1) * (110f + u * 50f), gy - 20f - u * 130f + k * 26f, 30f + 14f * u, alpha(WHITE, min(1f, (1f - u) * 5f)), art.loud, Paint.Align.CENTER, outline = if (u < .8f) 6f else 0f) }
        // Ortsausgangsschild
        val sy = top + 26f - (1f - ease(0f, .35f)) * 220f
        art.plate(c, 36f, sy, 364f, sy + 104f, YELLOW, INK, 12f)
        art.text(c, s.level.city.name, 200f, sy + 54f, 44f, INK, art.sign, Paint.Align.CENTER, 292f)
        art.text(c, "Region ${s.level.region.name}", 200f, sy + 84f, 21f, INK, art.sign, Paint.Align.CENTER, 292f)
        val st = ease(.35f, .55f)
        if (st > 0f) art.seg(c, 52f, sy + 90f, 52f + 296f * st, sy + 90f - 76f * st, RED, 9f)

        val p = ease(1.3f, 1.7f)
        if (p <= 0f) return
        val idx = s.level.index; val nr = s.level.nr; val d = s.level.dlc; val list = d?.levels ?: World.levels
        val y = h - (bottom + 352f) * p
        art.plate(c, 14f, y, 386f, h + 30f, WHITE, INK, 14f)
        val headline = when {
            !firstWin -> "Nochmal drübergefegt"
            d != null -> if (nr == list.size - 1) "${d.title}: durchgespielt" else if (s.doomed) "Weltuntergang abgesagt" else "Satt. Für den Moment."
            nr == World.levels.size - 1 -> "Velthar: abgeschafft"
            World.trips[s.level.trip].last === s.level -> "Reise geschafft: ${World.trips[s.level.trip].title}"
            else -> "Ort verlassen. Dauerhaft."
        }
        art.text(c, "Schadensmeldung Nr. ${4711 + idx * 13}", 30f, y + 30f, 18f, 0xFF6B706F.toInt())
        art.text(c, headline, 30f, y + 59f, 28f, INK, max = 340f)
        art.rect(c, 30f, y + 69f, 370f, y + 71f, INK)
        damage(s).forEachIndexed { k, (what, n) ->
            val e = ((endT - 1.6f - k * .16f) * 5f).coerceIn(0f, 1f); if (e <= 0f) return@forEachIndexed
            val ly = y + 91f + k * 21f
            art.text(c, what, 30f - (1f - e) * 30f, ly, 18.5f, alpha(INK, e), max = 280f); art.text(c, "${(n * e).toInt()}", 370f, ly, 20f, alpha(INK, e), align = Paint.Align.RIGHT)
        }
        for (k in 0..2) {
            val e = ((endT - 1.75f - k * .28f) * 5f).coerceIn(0f, 1f); val got = allMedals shr k and 1 == 1; val x = 78f + k * 122f; val my = y + 222f
            art.medal(c, x, my, 19f, false)
            if (got && e > 0f) { c.save(); c.translate(x, my); val z2 = 1f + (1f - e) * 1.6f; c.scale(z2, z2); art.medal(c, 0f, 0f, 19f, true); c.restore() }
            art.text(c, when (k) { 0 -> "Ort verweht"; 1 -> "${s.chainGoal}er-Kette"; else -> s.wish.text.format(s.wishGoal) }, x, my + 36f, 16f, if (got) INK else 0xFF6B706F.toInt(), art.sign, Paint.Align.CENTER, 112f)
        }
        val st2 = ((endT - 2.7f) * 6f).coerceIn(0f, 1f)
        if (st2 > 0f) {
            val z2 = 1f + (1f - st2) * 2f; val word = Jokes.stamps[idx % Jokes.stamps.size]; val sw = art.width(word, 29f, art.loud) / 2 + 12f
            c.save(); c.translate(258f, y + 128f); c.rotate(-13f); c.scale(z2, z2)
            art.roundLine(c, -sw, -23f, sw, 19f, 6f, alpha(RED, .85f * st2), 4.5f); art.text(c, word, 0f, 9f, 29f, alpha(RED, .85f * st2), art.loud, Paint.Align.CENTER); c.restore()
        }
        nav(c, y + 274f, if (d == null && nr + 1 == list.size) "Und dann?" else if (nr + 1 < list.size) "Nächster Ort" else "Zum DLC") { if (d == null && nr + 1 == list.size) finale() else if (nr + 1 < list.size) play(list[nr + 1]) else leave() }
    }

    /** Die Versicherung will es genau wissen. */
    private fun damage(s: Sim) = listOf(
        (if (s.level.hero == Hero.MENSCH) "Häuser, ordentlich abgeschlossen" else "Häuser, standen im Weg") to s.count[Kind.HOUSE.ordinal] + s.count[Kind.BLOCK.ordinal] + s.count[Kind.TOWER.ordinal],
        "Gehirne, geplatzt" to s.brains,
        "Männer, weiterhin auf Klo" to s.sitters,
        "Kinder, begeistert" to s.kidsFlown,
        "Autos, waren falsch geparkt" to s.count[Kind.CAR.ordinal],
        "Leute, spontan verreist" to s.taken,
        "Bäume, wollten eh weg" to s.count[Kind.TREE.ordinal],
        "Rivalen, aussortiert" to s.rivals,
        "Weltuntergänge, abgesagt" to if (s.doomed) 1 else 0,
        "Neubauten, vergebliche" to s.council.built,
        "Stadtwerke, verärgert" to Kind.entries.filter { it in Kind.MAST..Kind.GASTANK }.sumOf { s.count[it.ordinal] },
        "Erbgut, für die Forschung" to gotDna,
        "Schrott, eingesteckt" to gain
    ).filter { it.second > 0 }.let { l -> listOf((if (s.level.hero == Hero.MENSCH) "Menschen, im Keller in Sicherheit" else "Menschen, insgesamt erwischt") to s.kills[0]) + l.take(2) + l.takeLast(if (gotDna > 0) 2 else 1) }.distinct()

    private fun nav(c: Canvas, y: Float, label: String, next: () -> Unit) {
        button(c, 30f, y, 222f, y + 58f, label, YELLOW, INK, 27f, next)
        if (sim?.level?.hero != null) button(c, 234f, y, 370f, y + 58f, "Zum DLC", GREEN, WHITE, 25f) { leave() }
        else button(c, 234f, y, 370f, y + 58f, "Aufrüsten", GREEN, WHITE, 25f) { shop() }
    }

    private fun lostBox(c: Canvas, s: Sim) {
        val land = .32f
        if (endT > land && endT < land + .3f) {
            val f = (endT - land) / .3f
            c.save(); c.rotate(-8f, 200f, h * .3f); art.text(c, "KLATSCH", 200f, h * .33f, 66f + f * 14f, WHITE, art.loud, Paint.Align.CENTER, 390f, 12f); c.restore()
        }
        val p = ease(1.5f, 1.9f)
        if (p <= 0f) return
        val y = h - (bottom + 228f) * p
        art.plate(c, 14f, y, 386f, h + 30f, WHITE, INK, 14f)
        val pc = (min(1f, s.progress / s.target) * 100).toInt(); val foe = s.lostTo
        art.text(c, if (foe != null) "${s.kills[foe.ordinal]} zu ${s.kills[0]} für ${foe.title}" else if (pc >= 85) "Nur noch ${100 - pc} %!" else if (pc >= 50) "Laues Lüftchen" else "Das war ein Pups", 200f, y + 42f, 34f, if (pc >= 85) RED else INK, art.sign, Paint.Align.CENTER, 340f)
        art.text(c, "${s.level.city.name} steht noch.  +$gain Schrott", 200f, y + 72f, 21f, GREEN, art.sign, Paint.Align.CENTER, 348f)
        art.text(c, foe?.beat ?: Jokes.lost[(s.level.index + pc) % Jokes.lost.size], 200f, y + 100f, 21f, 0xFF45424F.toInt(), art.sign, Paint.Align.CENTER, 348f)
        nav(c, y + 138f, "Nochmal") { play(s.level) }
    }
}
