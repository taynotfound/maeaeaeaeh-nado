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
}

interface Speaker : Fx {
    fun stop(s: Sfx)
    /** 0 = Stille, 1 = Menue, 2 = im Einsatz, 3 = Maehlstrom */
    fun mood(m: Int)
    /** Tonhoehe und Musikstueck des naechsten Ortes. */
    fun world(pitch: Float, track: Int)
    fun applySettings()
}

enum class Screen { TITLE, MAP, SHOP, PLAY }

/** Zustand, Eingabe und Bild. Laeuft komplett im Render-Thread. Einheiten: 400 breit, Hoehe je nach Geraet. */
class Game(private val art: Art, private val store: Store, private val out: Speaker) {
    companion object {
        const val W = 400f
        private const val NIGHT = 0xFF17252E.toInt()
        private const val VIOLET = 0xFF8D4FD0.toInt()
    }

    private class Hit(val l: Float, val t: Float, val r: Float, val b: Float, val act: () -> Unit)

    var screen = Screen.TITLE; private set
    var sim: Sim? = null; private set
    private var h = 800f
    private var top = 0f
    private var bottom = 0f
    private var t = 0f
    private val hits = ArrayList<Hit>()
    private var wrap = 0f                       // Rand links bei breiten Geraeten
    private var scale = 1f

    private var continent = 0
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
    private var poked = 0f; private var pokes = 0; private val splash = (System.nanoTime() / 1000 % 97).toInt()

    private val rf = RectF()

    init { continent = min(World.continents.size - 1, store.unlocked / World.PER_CONTINENT) }

    // ---------------------------------------------------------------- Eingabe

    fun down(px: Float, py: Float) {
        curX = px / scale - wrap; curY = py / scale
        downX = curX; downY = curY; lastY = curY
        held = true; dragged = false
    }

    fun move(px: Float, py: Float) {
        if (!held) return
        curX = px / scale - wrap; curY = py / scale
        if (hypot(curX - downX, curY - downY) > 10f) dragged = true
        if (screen == Screen.SHOP && dragged) scroll -= curY - lastY
        lastY = curY
        if (playing()) steer()
    }

    fun up() {
        if (!held) return
        held = false
        sim?.let { it.jx = 0f; it.jy = 0f }
        if (screen == Screen.MAP && dragged && abs(curX - downX) > 50f) { flip(if (curX < downX) 1 else -1); return }
        if (dragged && !(playing())) { if (hypot(curX - downX, curY - downY) > 24f) return }
        val hit = hits.lastOrNull { downX in it.l..it.r && downY in it.t..it.b } ?: return
        if (hypot(curX - downX, curY - downY) < 30f) { out.sound(Sfx.CLICK); hit.act() }
    }

    fun cancel() { held = false; sim?.let { it.jx = 0f; it.jy = 0f } }

    private fun playing() = screen == Screen.PLAY && !paused && sim?.phase == Phase.RUN && sim?.offer == null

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
            Screen.PLAY -> if (sim?.phase == Phase.RUN) paused = !paused else leave()
        }
        return true
    }

    fun suspendPlay() { cancel(); if (sim?.phase == Phase.RUN) paused = true }

    private fun go(s: Screen) { screen = s; hits.clear(); out.mood(if (s == Screen.PLAY) 2 else 1) }
    private fun leave() { out.stop(Sfx.FLY); out.stop(Sfx.GOAT_LAUGH); sim = null; continent = min(World.continents.size - 1, store.unlocked / World.PER_CONTINENT); go(Screen.MAP) }
    private fun flip(d: Int) { val n = continent + d; if (n in World.continents.indices) { continent = n; slide = d * W } }
    private fun shop() { shopFrom = Screen.MAP; scroll = 0f; if (sim != null) leave(); go(Screen.SHOP) }

    fun play(index: Int) {
        out.stop(Sfx.FLY); out.stop(Sfx.GOAT_LAUGH)
        val lv = IntArray(Up.entries.size) { store.level(Up.entries[it]) }
        sim = Sim(World.levels[index], lv, out, index * 977 + (System.nanoTime() / 1000 % 9999).toInt())
        paused = false; endT = 0f; fired = 0; gain = 0; offerT = 0f; wild = false; shownScrap = 0f
        out.world(when (World.levels[index].region.theme) { Theme.MEER -> .82f; Theme.MOND -> .7f; Theme.HOELLE -> 1.15f; Theme.SUESS -> 1.3f; else -> 1f }, index / World.PER_CONTINENT % 2)
        go(Screen.PLAY)
        out.sound(Sfx.SLIDE, .6f)
    }

    // ---------------------------------------------------------------- Takt

    fun update(dt: Float) {
        t += dt
        slide -= slide * min(1f, dt * 12f)
        denied = max(0f, denied - dt); poked = max(0f, poked - dt)
        stepDt = 0f
        val s = sim
        if (screen != Screen.PLAY || s == null) { stepDt = dt; attract(dt); return }
        if (paused) return
        if (s.offer != null) { offerT += dt; return }
        val was = s.phase
        val slowed = s.slow > 0f
        s.slow = max(0f, s.slow - dt)
        stepDt = if (slowed) dt * .28f else dt
        s.update(stepDt)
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
        if (s != null) return Shoot(s, t, stepDt, false, endT, h, 0f)
        return demo?.let { Shoot(it, t, stepDt, true, 0f, h, 0f) }
    }

    private inline fun cue(n: Int, at: Float, f: () -> Unit) { if (fired == n && endT >= at) { fired++; f() } }

    private fun finish(s: Sim) {
        out.mood(0)
        val idx = s.level.index
        firstWin = s.phase == Phase.WON && idx == store.unlocked
        gain = if (firstWin) s.scrap else s.scrap / 2
        newMedals = 0
        if (s.phase == Phase.WON) {
            allMedals = 1 or (if (s.bestCombo >= s.chainGoal) 2 else 0) or (if (s.wishNow >= s.wishGoal) 4 else 0)
            newMedals = allMedals and store.medals(idx).inv()
            store.setMedals(idx, store.medals(idx) or allMedals)
            gain += Integer.bitCount(newMedals and 6) * (30 + idx * 8)
        }
        store.coins += gain
        if (firstWin) store.unlocked = idx + 1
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
        for (k in 5 downTo 1) art.text(c, "MÄHNADO", 200f, ty + k * 2.2f, 62f, INK, art.loud, Paint.Align.CENTER, 372f, 11f)
        art.text(c, "MÄHNADO", 200f, ty, 62f, YELLOW, art.loud, Paint.Align.CENTER, 372f, 11f)
        c.restore()
        art.text(c, if (poked > 0f) "»" + Jokes.poke[pokes % Jokes.poke.size] + "«" else Jokes.splash[(splash + (t / 7f).toInt()) % Jokes.splash.size], 200f, ty + 40f, 22f, WHITE, art.sign, Paint.Align.CENTER, 360f, 5f)
        val by = h - bottom - 92f
        // Den Sturm darf man anstupsen
        hit(40f, h * .3f, 360f, by - 20f) { pokes++; poked = 2.4f; out.sound(intArrayOf(Sfx.BURP.ordinal, Sfx.FART.ordinal, Sfx.BOING.ordinal, Sfx.DUCK.ordinal, Sfx.SHEEP.ordinal, Sfx.MOO.ordinal)[pokes % 6].let { Sfx.entries[it] }, 1f, .85f + pokes % 5 * .1f); out.buzz(20) }
        button(c, 78f, by, 322f, by + 62f, if (store.unlocked == 0) "Aufwirbeln" else "Weiterwirbeln", YELLOW, INK, 32f) { go(Screen.MAP) }
        speakerButton(c, 338f, top + 12f)
        buzzButton(c, 282f, top + 12f)
    }

    private fun wallet(c: Canvas, x: Float, y: Float, col: Int = WHITE) {
        val s = "%,d".format(java.util.Locale.GERMANY, store.coins)
        art.text(c, "Schrott", x, y - 9f, 16f, col)
        art.text(c, s, x, y + 16f, 29f, if (denied > 0f && (denied * 12).toInt() % 2 == 0) RED else col)
    }

    private fun post(c: Canvas, x: Float, y0: Float, y1: Float) { art.rect(c, x - 5f, y0, x + 5f, y1, INK); art.rect(c, x - 3f, y0, x + 3f, y1, 0xFFBFC6C8.toInt()) }

    private fun arrow(c: Canvas, x: Float, y: Float, d: Int, col: Int) { art.seg(c, x - d * 6f, y - 11f, x + d * 5f, y, col, 5f); art.seg(c, x + d * 5f, y, x - d * 6f, y + 11f, col, 5f) }

    private fun map(c: Canvas) {
        veil(c, .52f)
        val cont = World.continents[continent]
        val base = continent * World.PER_CONTINENT
        wallet(c, 20f, top + 36f)
        speakerButton(c, 338f, top + 12f)

        c.save()
        c.translate(slide, 0f)
        val room = h - top - bottom - 72f - 92f
        val k = min(1.18f, room / 500f)               // Schilder dehnen sich auf hohen Geraeten
        var y = top + 74f
        post(c, 60f, y + 20f, h); post(c, 340f, y + 20f, h)

        // Autobahnschild: der Kontinent
        val bh = 82f * k
        art.plate(c, 14f, y, 386f, y + bh, BLUE, WHITE, 11f)
        art.text(c, cont.name, 200f, y + bh * .56f, 40f, WHITE, art.sign, Paint.Align.CENTER, 270f)
        val done = (store.unlocked - base).coerceIn(0, 6)
        art.text(c, when (done) { 6 -> "Komplett verweht"; else -> "$done von 6 verweht" }, 200f, y + bh * .83f, 18f, WHITE, art.sign, Paint.Align.CENTER)
        if (continent > 0) { arrow(c, 40f, y + bh / 2, -1, WHITE); hit(14f, y, 84f, y + bh) { flip(-1) } }
        if (continent < World.continents.size - 1) { arrow(c, 360f, y + bh / 2, 1, WHITE); hit(316f, y, 386f, y + bh) { flip(1) } }
        y += bh + 10f

        var n = base
        for (reg in cont.regions) {
            val rh = 48f * k
            art.plate(c, 26f, y, 374f, y + rh, BROWN, WHITE)
            art.text(c, reg.name, 40f, y + rh * .5f + 1f, 23f, WHITE, art.sign, max = 320f)
            art.text(c, reg.note, 40f, y + rh * .83f, 15f, WHITE, art.sign, max = 320f)
            y += rh + 7f
            for (city in reg.cities) {
                val ch = 46f * k
                val idx = n++
                val open = idx <= store.unlocked; val won = idx < store.unlocked; val next = idx == store.unlocked
                val g = if (next) (sin(t * 4f) * .5f + .5f) * 2.5f else 0f
                art.plate(c, 40f - g, y - g, 360f + g, y + ch + g, if (open) YELLOW else 0xFFB4BBB6.toInt(), INK, 7f)
                art.text(c, city.name, if (won) 172f else 200f, y + ch * .5f + 10f, 29f, if (open) INK else 0xFF59605F.toInt(), art.sign, Paint.Align.CENTER, if (won) 190f else 280f)
                if (won) {
                    art.seg(c, 52f, y + ch - 8f, 292f, y + 8f, RED, 5f)
                    val m = store.medals(idx); for (q in 0..2) art.medal(c, 306f + q * 19f, y + ch / 2, 8.5f, m shr q and 1 == 1)
                }
                if (open) hit(40f, y, 360f, y + ch) { play(idx) } else hit(40f, y, 360f, y + ch) { out.sound(Sfx.NOPE) }
                y += ch + 6f
            }
            y += 6f
        }
        c.restore()
        val by = h - bottom - 74f
        val can = Up.entries.any { store.level(it) < Up.MAX && it.cost(store.level(it)) <= store.coins }
        button(c, 60f, by, 340f, by + 54f, if (can) "Aufrüsten (es reicht für was)" else "Aufrüsten", if (can) GREEN else WHITE, if (can) WHITE else INK, 25f) { shop() }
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

    // ---------------------------------------------------------------- Einsatz

    private fun play(c: Canvas) {
        val s = sim ?: return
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
    }

    private fun bubble(c: Canvas, b: Bubble) {
        val a = b.who
        val tall = when (a.who) { Who.TRUCK -> 58f; Who.GOAT -> 46f; Who.SITTER -> 40f; Who.KID -> 34f; Who.BOSS -> 150f; else -> 36f }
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

    private fun hud(c: Canvas, s: Sim) {
        if (s.phase != Phase.RUN) return
        ticker(c, s)
        val y = top + 10f
        // Puste
        val low = s.puste < s.maxPuste * .28f
        art.round(c, 10f, y, 334f, y + 26f, 8f, INK)
        val w = 319f * (s.puste / s.maxPuste).coerceIn(0f, 1f)
        if (w > 4f) art.round(c, 12.5f, y + 2.5f, 12.5f + w, y + 23.5f, 6f, if (low && (t * 6).toInt() % 2 == 0) WHITE else if (low) RED else 0xFF7CC8EA.toInt())
        art.text(c, "Puste", 20f, y + 20f, 19f, WHITE, outline = 4f)
        // Verwuestung
        val y2 = y + 32f
        art.round(c, 10f, y2, 334f, y2 + 26f, 8f, INK)
        val pw = 319f * min(1f, s.progress / s.target)
        if (pw > 4f) art.round(c, 12.5f, y2 + 2.5f, 12.5f + pw, y2 + 23.5f, 6f, YELLOW)
        for (k in 1..3) { val px = 12.5f + 319f * Sim.STAGES[k]; art.rect(c, px - 1f, y2 + 3f, px + 1f, y2 + 23f, if (s.stage > k) INK else WHITE) }
        art.text(c, "Verwüstung", 20f, y2 + 20f, 19f, WHITE, outline = 4f)
        art.text(c, "${(min(1f, s.progress / s.target) * 100).toInt()} %", 324f, y2 + 20f, 19f, WHITE, align = Paint.Align.RIGHT, outline = 4f)
        // Maehlstrom-Leiste
        art.round(c, 10f, y2 + 32f, 334f, y2 + 52f, 7f, INK)
        val rw = 320f * if (s.frenzy > 0f) s.frenzy / 6f else s.rage
        if (rw > 5f) art.round(c, 12f, y2 + 34f, 12f + rw, y2 + 50f, 5f, if (s.frenzy > 0f && (t * 10).toInt() % 2 == 0) WHITE else if (s.rage > .8f) 0xFFC98BFF.toInt() else VIOLET)
        art.text(c, "Mählstrom", 20f, y2 + 47.5f, 16f, WHITE, outline = 4f)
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
        s.event?.let { e -> if (e.length > 3f) {
            art.round(c, 232f, y2 + 58f, 334f, y2 + 86f, 9f, INK); art.round(c, 234f, y2 + 60f, 234f + 98f * (s.eventLeft / max(e.length, s.eventLeft)).coerceIn(.12f, 1f), y2 + 84f, 7f, VIOLET)
            art.text(c, e.title.trimEnd('!').lowercase().replaceFirstChar { it.uppercase() }, 283f, y2 + 78f, 17f, WHITE, art.sign, Paint.Align.CENTER, 90f, 4f)
        } }
        bossBar(c, s)
        // Ortsschild zum Einstieg
        val intro = min(1f, min(s.time * 4f, (3.6f - s.time) * 4f))
        if (intro > 0f) {
            val iy = y2 + 96f - (1f - intro) * 330f
            art.plate(c, 50f, iy, 350f, iy + 116f, YELLOW, INK, 10f)
            art.text(c, s.level.city.name, 200f, iy + 44f, 38f, INK, art.sign, Paint.Align.CENTER, 270f)
            art.text(c, s.level.city.joke, 200f, iy + 73f, 19f, INK, art.sign, Paint.Align.CENTER, 274f)
            art.text(c, "Ziegenwunsch: " + s.wish.text.format(s.wishGoal) + ". " + s.wish.why, 200f, iy + 98f, 17f, RED, art.sign, Paint.Align.CENTER, 280f)
        }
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

    private fun bossBar(c: Canvas, s: Sim) {
        val b = s.boss ?: return; val who = s.level.boss ?: return
        val y = h - bottom - 96f
        art.round(c, 40f, y, 360f, y + 24f, 8f, INK)
        val w = 315f * (b.hp / s.bossMax).coerceIn(0f, 1f); if (w > 5f) art.round(c, 42.5f, y + 2.5f, 42.5f + w, y + 21.5f, 6f, RED)
        art.text(c, who.title, 200f, y - 6f, 22f, WHITE, art.sign, Paint.Align.CENTER, 320f, 5f)
        // Pfeil, wenn er ausserhalb des Bildes schmollt
        if (spot(b.x, 60f, b.y) && px in 10f..390f && py in top + 60f..h - 60f) return
        val a = kotlin.math.atan2(b.y - s.y, b.x - s.x); val ax = 200f + cos(a) * 150f; val ay = h * .5f + sin(a) * min(230f, h * .3f)
        c.save(); c.translate(ax, ay); c.rotate(Math.toDegrees(a.toDouble()).toFloat()); val k = 1f + .15f * sin(t * 10f); c.scale(k, k)
        art.seg(c, -14f, 0f, 12f, 0f, INK, 13f); art.seg(c, 12f, 0f, 0f, -12f, INK, 13f); art.seg(c, 12f, 0f, 0f, 12f, INK, 13f); art.seg(c, -14f, 0f, 12f, 0f, RED, 7f); art.seg(c, 12f, 0f, 0f, -12f, RED, 7f); art.seg(c, 12f, 0f, 0f, 12f, RED, 7f); c.restore()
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
        art.text(c, "Der Sturm wächst. Such dir was aus.", 200f, hy + 36f, 23f, WHITE, art.sign, Paint.Align.CENTER, 370f, 5f)
        o.forEachIndexed { k, p ->
            val u = ((offerT - .12f - k * .09f) * 4.5f).coerceIn(0f, 1f); val e = 1f - (1f - u) * (1f - u) * (1f - u)
            val y = hy + 66f + k * 124f; val sh = (1f - e) * (if (k % 2 == 0) -440f else 440f)
            val press = held && downX in 22f..378f && downY in y..y + 110f
            c.save(); c.translate(sh, if (press) 3f else 0f); c.rotate((k - 1) * .8f, 200f, y + 55f)
            val old = p.up?.let { s.lv[it.ordinal] } ?: 0; val new = p.up != null && old == 0
            art.plate(c, 22f, y, 378f, y + 110f, if (p.up == null) YELLOW else WHITE, INK, 13f)
            c.save(); c.translate(76f, y + 55f); c.scale(1.75f, 1.75f)
            when (p) { Perk.ZIEGEN -> { c.translate(0f, 13f); art.goat(c, 1f, 1f, t) } ; Perk.LUFT -> art.icon(c, Up.PUSTE, t); Perk.BOHNEN -> art.icon(c, Up.TEMPO, t); else -> art.icon(c, p.up!!, t) }
            c.restore()
            art.text(c, p.title, 134f, y + 45f, 29f, INK, max = 230f)
            art.para(c, p.desc, 134f, y + 68f, 19f, 0xFF45424F.toInt(), 228f)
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
        art.plate(c, 40f, y, 360f, y + 262f, WHITE, INK, 12f)
        art.text(c, "Windstille", 200f, y + 52f, 38f, INK, art.sign, Paint.Align.CENTER)
        button(c, 62f, y + 76f, 338f, y + 130f, "Weiterwirbeln", YELLOW, INK, 27f) { paused = false }
        button(c, 62f, y + 146f, 338f, y + 192f, "Aufgeben", 0xFFD3D8D4.toInt(), INK, 23f) { paused = false; leave() }
        val a = store.sound; val b = store.vibration
        toggle(c, 62f, y + 206f, "Ton", a) { store.sound = !a; out.applySettings() }
        toggle(c, 206f, y + 206f, "Vibration", b) { store.vibration = !b; out.applySettings(); out.buzz(40) }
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
        val idx = s.level.index
        val y = h - (bottom + 352f) * p
        art.plate(c, 14f, y, 386f, h + 30f, WHITE, INK, 14f)
        val headline = when {
            !firstWin -> "Nochmal drübergefegt"
            idx == World.levels.size - 1 -> "Die Welt ist aufgeräumt"
            idx % 6 == 5 -> "${s.level.continent.name} ist komplett verweht"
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
        nav(c, y + 274f, if (idx + 1 < World.levels.size) "Nächster Ort" else "Zur Karte") { if (idx + 1 < World.levels.size) play(idx + 1) else leave() }
    }

    /** Die Versicherung will es genau wissen. */
    private fun damage(s: Sim) = listOf(
        "Häuser, standen im Weg" to s.count[Kind.HOUSE.ordinal] + s.count[Kind.BLOCK.ordinal] + s.count[Kind.TOWER.ordinal],
        "Gehirne, geplatzt" to s.brains,
        "Männer, weiterhin auf Klo" to s.sitters,
        "Kinder, begeistert" to s.kidsFlown,
        "Autos, waren falsch geparkt" to s.count[Kind.CAR.ordinal],
        "Leute, spontan verreist" to s.taken,
        "Bäume, wollten eh weg" to s.count[Kind.TREE.ordinal],
        "Schrott, eingesteckt" to gain
    ).filter { it.second > 0 }.let { it.take(4) + it.last() }.distinct()

    private fun nav(c: Canvas, y: Float, label: String, next: () -> Unit) {
        button(c, 30f, y, 222f, y + 58f, label, YELLOW, INK, 27f, next)
        button(c, 234f, y, 370f, y + 58f, "Aufrüsten", GREEN, WHITE, 25f) { shop() }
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
        val pc = (min(1f, s.progress / s.target) * 100).toInt()
        art.text(c, if (pc >= 85) "Nur noch ${100 - pc} %!" else if (pc >= 50) "Laues Lüftchen" else "Das war ein Pups", 200f, y + 42f, 34f, if (pc >= 85) RED else INK, art.sign, Paint.Align.CENTER, 340f)
        art.text(c, "${s.level.city.name} steht noch.  +$gain Schrott", 200f, y + 72f, 21f, GREEN, art.sign, Paint.Align.CENTER, 348f)
        art.text(c, Jokes.lost[(s.level.index + pc) % Jokes.lost.size], 200f, y + 100f, 21f, 0xFF45424F.toInt(), art.sign, Paint.Align.CENTER, 348f)
        val idx = s.level.index
        nav(c, y + 138f, "Nochmal") { play(idx) }
    }
}
