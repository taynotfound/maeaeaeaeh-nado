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
    private var zoom = 1f
    private var camX = 0f; private var camY = 0f
    private var shownScrap = 0f

    private var downX = 0f; private var downY = 0f; private var lastY = 0f
    private var curX = 0f; private var curY = 0f
    private var held = false; private var dragged = false
    private var denied = 0f

    private val sorted = ArrayList<Ent>()
    private val rf = RectF()
    private val dash = Paint().apply { color = alpha(WHITE, .55f) }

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
        paused = false; endT = 0f; fired = 0; gain = 0; offerT = 0f; wild = false; zoom = 0f; shownScrap = 0f
        go(Screen.PLAY)
    }

    // ---------------------------------------------------------------- Takt

    fun update(dt: Float) {
        t += dt
        slide -= slide * min(1f, dt * 12f)
        denied = max(0f, denied - dt)
        val s = sim ?: return
        if (screen != Screen.PLAY || paused) return
        if (s.offer != null) { offerT += dt; return }
        val was = s.phase
        val slowed = s.slow > 0f
        s.slow = max(0f, s.slow - dt)
        s.update(if (slowed) dt * .28f else dt)
        shownScrap += (s.scrap - shownScrap) * min(1f, dt * 9f)
        if (s.offer != null) { cancel(); offerT = 0f }
        if (was == Phase.RUN && s.phase != Phase.RUN) { finish(s); endT = if (s.phase == Phase.WON) -.75f else 0f; cancel() }
        else if (s.phase == Phase.RUN && wild != s.frenzy > 0f) { wild = !wild; out.mood(if (wild) 3 else 2) }
        if (s.phase != Phase.RUN) {
            endT += dt
            if (s.phase == Phase.WON) {
                cue(0, .45f) { out.sound(Sfx.GOAT_LAUGH); out.buzz(60) }
                for (k in 0..2) cue(1 + k, 1.75f + k * .28f) { if (allMedals shr k and 1 == 1) { out.sound(Sfx.PLING, 1f, 1f + k * .25f); out.buzz(20) } }
            } else {
                cue(0, .32f) { out.sound(Sfx.SPLAT); out.buzz(260) }
                cue(1, FLY_AT) { out.sound(Sfx.FLY) }
            }
        }
    }

    private inline fun cue(n: Int, at: Float, f: () -> Unit) { if (fired == n && endT >= at) { fired++; f() } }

    private fun finish(s: Sim) {
        out.mood(0)
        val idx = s.level.index
        firstWin = s.phase == Phase.WON && idx == store.unlocked
        gain = if (firstWin) s.scrap else s.scrap / 2
        newMedals = 0
        if (s.phase == Phase.WON) {
            allMedals = 1 or (if (s.bestCombo >= s.chainGoal) 2 else 0) or (if (s.puste >= s.maxPuste * .5f) 4 else 0)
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

    /** Gewitterhimmel mit Skyline, Hintergrund der Menues. */
    private fun sky(c: Canvas) {
        val l = -wrap; val r = W + wrap
        art.gradient(c, l, r, h, NIGHT, 0xFF3F6E70.toInt(), 0xFFF0B63F.toInt())
        art.glow(c, 210f, h * .8f, 340f + wrap, h * .3f, 0xFFFFE9A0.toInt(), .55f)
        val beat = t % 6.5f
        if (beat < .3f) { art.rect(c, l, 0f, r, h, alpha(WHITE, .22f * (1f - beat / .3f))); val n = (t / 6.5f).toInt(); art.bolt(c, 60f + (n * 137) % 290, h * .08f, h * .72f, n * 13 + 5, 1f - beat / .3f) }
        // Wolkendecke in zwei Lagen
        for (lay in 0..1) for (k in 0..8) {
            val span = W + 2 * wrap + 220f
            val x = (k * 83f + t * (7f + lay * 9f)) % span - 110f - wrap
            val y = h * (.055f - lay * .035f) + sin(k * 2.1f) * 12f
            art.oval(c, x, y, 96f, 40f + (k * 17 % 22), if (lay == 0) 0xFF2B444B.toInt() else 0xFF1E313A.toInt())
        }
        // Skyline, die im Wind schwankt
        for (lay in 0..1) for (k in 0..(12 + (wrap / 20f).toInt() * 2)) {
            val bw = 30f + (k * 29 + lay * 11) % 26; val bh = h * (.09f + ((k * 37 + lay * 53) % 100) * .0013f) * (1.25f - lay * .35f)
            val x = -wrap - 10f + k * 37f + lay * 17f; val base = h * (.86f + lay * .045f)
            c.save(); c.translate(x, base); c.skew(.05f * sin(t * 1.4f + k * .6f + lay), 0f)
            val col = if (lay == 0) 0xFF55705F.toInt() else 0xFF304C4B.toInt()
            art.rect(c, 0f, -bh, bw, 60f, col)
            if (k % 3 == 0) art.rect(c, bw * .42f, -bh - 16f, bw * .5f, -bh, col)
            if (lay == 1) for (q in 0..5) if ((k * 7 + q * 5) % 3 != 0) art.rect(c, 6f + (q % 2) * (bw - 20f), -bh + 10f + (q / 2) * 17f, 13f + (q % 2) * (bw - 20f), -bh + 18f + (q / 2) * 17f, 0xFFFFD766.toInt())
            c.restore()
        }
        art.oval(c, 60f, h * 1.05f, 340f + wrap, h * .17f, 0xFF223A38.toInt()); art.oval(c, 360f, h * 1.09f, 340f + wrap, h * .18f, 0xFF182C2D.toInt())
        rain(c, 34, .3f)
    }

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
        sky(c)
        val cy = h * .79f
        // Kreisende Truemmer hinter dem Titelhelden
        for (k in 0..7) {
            val a = -t * 1.1f - k * .785f; val d = 150f + (k * 31 % 60)
            c.save(); c.translate(200f + cos(a) * d, cy - 90f - k * 26f + sin(a) * 30f); c.rotate(t * 90f + k * 50f)
            art.round(c, -11f, -8f, 11f, 8f, 2f, INK); art.round(c, -9.5f, -6.5f, 9.5f, 6.5f, 1f, if (k % 3 == 0) RED else if (k % 3 == 1) 0xFFE4BE8C.toInt() else 0xFF5E8C3A.toInt()); c.restore()
        }
        art.oval(c, 200f, cy + 4f, 104f, 28f, alpha(INK, .45f))
        art.tornado(c, 200f + sin(t * .9f) * 14f, cy, 92f, t, sin(t * .9f) * .4f, cos(t * .7f), .2f, if (t % 9f > 7.6f) 1 else 0, null)
        for (k in 0..3) {
            val a = t * 1.7f + k * 1.571f
            val y = cy - 76f - k * 60f + sin(a) * 26f
            if (sin(a) < -.75f) continue
            c.save(); c.translate(200f + cos(a) * (100f + k * 24f), y); c.rotate(sin(t * 2 + k) * 24f)
            when (k) {
                0 -> { c.scale(1.7f, 1.7f); art.tire(c, t * 5f) }
                1 -> { c.scale(1.5f, 1.5f); art.goat(c, if (cos(t * 1.7f) > 0) 1f else -1f, 1f, t) }
                2 -> { c.scale(1.5f, 1.5f); art.shark(c, .5f + .5f * sin(t * 8f)) }
                else -> { c.scale(1.4f, 1.4f); art.squid(c, t * .6f, 26f) }
            }
            c.restore()
        }
        val ty = top + max(128f, h * .16f)
        c.save(); c.rotate(-4f + sin(t * 1.7f) * 1.2f, 200f, ty)
        for (k in 5 downTo 1) art.text(c, "MÄHNADO", 200f, ty + k * 2.2f, 62f, INK, art.loud, Paint.Align.CENTER, 372f, 11f)
        art.text(c, "MÄHNADO", 200f, ty, 62f, YELLOW, art.loud, Paint.Align.CENTER, 372f, 11f)
        c.restore()
        art.text(c, "Amtliche Unwetterwarnung, Stufe Ziege", 200f, ty + 40f, 22f, WHITE, art.sign, Paint.Align.CENTER, 360f, 5f)
        val by = h - bottom - 92f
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
        sky(c)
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
        art.gradient(c, -wrap, W + wrap, h, 0xFF2B4A50.toInt(), 0xFF3F6E70.toInt(), 0xFFC79A3C.toInt())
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
        for (k in 0 until Up.MAX) { val px = 292f + k * 11.3f; art.round(c, px, y + 13f, px + 9f, y + 22f, 2f, if (k < l) INK else 0xFFD3D8D4.toInt()) }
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

    private fun world(c: Canvas, s: Sim) {
        val th = s.level.region.theme
        full(c, mix(th.ground, INK, .28f))
        val want = W / (400f + (s.r - 33f) * 4f)
        val fresh = zoom == 0f
        zoom = if (fresh) want else zoom + (want - zoom) * .06f
        val z = zoom * (1f + .07f * s.kick * s.kick)
        val vw = (W + 2 * wrap) / z; val vh = h / z
        // Tornado leicht unter der Mitte, damit der Trichter ins Bild passt
        var cx = if (vw > s.size + 80f) s.size / 2 else s.x.coerceIn(vw / 2 - 40f, s.size - vw / 2 + 40f)
        var cy = if (vh > s.size + 260f) s.size / 2 else (s.y - s.r * 1.3f).coerceIn(vh / 2 - 190f, s.size - vh / 2 + 110f)
        // Kamera schaut in Fahrtrichtung voraus und zieht weich nach
        val gx = (s.vx * .28f).coerceIn(-70f, 70f); val gy = (s.vy * .22f).coerceIn(-60f, 60f)
        if (fresh) { camX = 0f; camY = 0f }
        camX += (gx - camX) * .05f; camY += (gy - camY) * .05f
        if (vw <= s.size + 80f) cx = (cx + camX).coerceIn(vw / 2 - 40f, s.size - vw / 2 + 40f)
        if (vh <= s.size + 260f) cy = (cy + camY).coerceIn(vh / 2 - 190f, s.size - vh / 2 + 110f)
        cx += sin(t * 71f) * s.shake * .5f; cy += cos(t * 83f) * s.shake * .5f
        c.save()
        c.translate(W / 2, h / 2); c.scale(z, z); c.translate(-cx, -cy)
        val l = cx - vw / 2 - 90f; val r = cx + vw / 2 + 90f; val tp = cy - vh / 2 - 60f; val b = cy + vh / 2 + 230f

        art.rect(c, 0f, 0f, s.size, s.size, th.street)
        for (n in 0..s.cells) {
            val m = n * Sim.CELL + Sim.STREET / 2
            var a = max(0f, tp - tp % 40f)
            if (m in l..r) while (a < min(s.size, b)) { c.drawRect(m - 1.5f, a, m + 1.5f, a + 18f, dash); a += 40f }
            a = max(0f, l - l % 40f)
            if (m in tp..b) while (a < min(s.size, r)) { c.drawRect(a, m - 1.5f, a + 18f, m + 1.5f, dash); a += 40f }
        }
        // Zebrastreifen
        for (gx2 in 0..s.cells) for (gy2 in 0..s.cells) {
            val qx = gx2 * Sim.CELL; val qy = gy2 * Sim.CELL
            if (qx > r || qx + 80f < l || qy > b || qy + 80f < tp) continue
            for (k in 0..5) { val o = 6f + k * 9f; c.drawRect(qx + o, qy - 13f, qx + o + 5f, qy - 2f, dash); c.drawRect(qx - 13f, qy + o, qx - 2f, qy + o + 5f, dash) }
        }
        for (bl in s.blocks) if (bl.x < r && bl.x + Sim.BLOCK > l && bl.y < b && bl.y + Sim.BLOCK > tp) {
            art.round(c, bl.x - 5f, bl.y - 5f, bl.x + Sim.BLOCK + 5f, bl.y + Sim.BLOCK + 5f, 12f, mix(th.street, WHITE, .45f))
            art.round(c, bl.x, bl.y, bl.x + Sim.BLOCK, bl.y + Sim.BLOCK, 9f, if (bl.park) th.patch else th.ground)
            // Wiese ist nie ganz glatt
            for (k in 0..15) {
                val q = (k * 7919 + bl.x.toInt() * 31 + bl.y.toInt() * 17) and 0xFFFF
                val dx = bl.x + 10f + q % 250; val dy = bl.y + 12f + (q / 250 * 53 + k * 41) % 246
                when (k % 4) {
                    0 -> art.oval(c, dx, dy, 16f + k, 7f + k * .4f, mix(if (bl.park) th.patch else th.ground, WHITE, .13f))
                    3 -> art.oval(c, dx, dy, 2.4f, 2.4f, if (th == Theme.ICE) WHITE else if (k % 8 == 3) YELLOW else 0xFFFFF4E4.toInt())
                    else -> { val gc = mix(th.ground, INK, .22f); art.seg(c, dx, dy, dx - 3f, dy - 6f, gc, 1.7f); art.seg(c, dx + 2f, dy, dx + 4f, dy - 6f, gc, 1.7f) }
                }
            }
            if (bl.park) art.oval(c, bl.x + Sim.BLOCK * .5f, bl.y + Sim.BLOCK * .52f, 62f, 34f, 0xFF8CC5DB.toInt())
        }
        for (m in s.marks) if (m.x in l..r && m.y in tp..b) {
            if (m.puddle) { art.oval(c, m.x, m.y, m.w / 2, m.d / 2, alpha(m.color, .8f)); art.oval(c, m.x + m.w * .4f, m.y + m.d * .3f, m.w * .16f, m.d * .15f, alpha(m.color, .8f)) }
            else {
                art.rect(c, m.x - m.w / 2, m.y - m.d / 2, m.x + m.w / 2, m.y + m.d / 2, mix(th.ground, INK, .3f))
                for (k in 0..5) { val qx = m.x + sin(k * 2.4f + m.x) * m.w * .38f; val qy = m.y + cos(k * 1.7f + m.y) * m.d * .36f; art.rect(c, qx - 7f, qy - 4f, qx + 7f, qy + 4f, INK); art.rect(c, qx - 5.6f, qy - 2.6f, qx + 5.6f, qy + 2.6f, if (k % 2 == 0) m.color else 0xFF8D8790.toInt()) }
            }
        }
        for (g in s.rings) { val u = g.age / .7f; art.ovalLine(c, g.x, g.y, g.r * u, g.r * u, alpha(0xFFBFE6F5.toInt(), 1f - u), 9f * (1f - u) + 1f) }

        // Schatten
        for (o in s.things) if (o.alive && o.x in l..r && o.y in tp..b) {
            if (o.kind >= Kind.HOUSE) art.shadow(c, o.x, o.y, o.w, o.d, o.h) else if (o.kind == Kind.TREE) art.oval(c, o.x + 3f, o.y + 3f, 12f, 5f, alpha(INK, .22f))
        }
        for (o in s.shots) if (!(o.landed)) art.oval(c, o.x, o.y, 11f, 5f, alpha(INK, .25f))
        if (s.phase != Phase.LOST || endT < .5f) art.oval(c, s.x, s.y, s.r, s.r * .5f, alpha(INK, .3f))

        // Nach Tiefe sortieren und malen
        sorted.clear()
        for (o in s.things) if ((o.alive || o.fall < 1f && o.kind >= Kind.HOUSE) && o.x in l..r && o.y in tp..b) sorted += o
        for (o in s.actors) if (o.x in l..r && o.y in tp..b) sorted += o
        for (o in s.shots) sorted += o
        sorted.sortBy { it.sortY }
        var drawn = false
        for (e in sorted) {
            if (!drawn && e.sortY > s.y) { funnel(c, s); drawn = true }
            when (e) {
                is Thing -> art.thing(c, e, th, t, s.carColor(e.variant), s.x, s.y)
                is Actor -> actor(c, e, s)
                is Projectile -> shot(c, e)
            }
        }
        if (!drawn) funnel(c, s)
        for (g in s.sucked) art.sucked(c, g, s.x, s.y, s.r, t)
        for (g in s.bolts) art.bolt(c, g.x, cy - vh / 2 - 20f, g.y, g.seed, 1f - g.age / .28f)

        for (p in s.particles) if (p.life > 0f && p.x in l..r && p.y in tp..b) {
            val u = p.life / p.max; val y = p.y - p.z
            when (p.type) {
                Bit.DUST -> art.oval(c, p.x, y, p.size * (1.5f - u * .6f), p.size * (1.1f - u * .4f), alpha(p.color, u * .7f))
                Bit.CHUNK -> { art.rect(c, p.x - p.size / 2 - 1.2f, y - p.size / 2 - 1.2f, p.x + p.size / 2 + 1.2f, y + p.size / 2 + 1.2f, INK); art.rect(c, p.x - p.size / 2, y - p.size / 2, p.x + p.size / 2, y + p.size / 2, p.color) }
                else -> { art.oval(c, p.x, y, p.size * .6f + 1.2f, p.size * .6f + 1.2f, INK); art.oval(c, p.x, y, p.size * .6f, p.size * .6f, p.color) }
            }
        }
        for (f in s.texts) if (f.life > 0f) {
            val pop = 1f + max(0f, f.life - 1.15f) * 3f
            art.text(c, f.text, f.x, f.y, (if (f.big) 34f else 17f) * pop, alpha(f.color, min(1f, f.life * 3f)), art.loud, Paint.Align.CENTER, outline = if (f.life > .3f) 5f else 0f)
        }
        c.restore()
        weather(c, s)
    }

    /** Alles, was ueber der Welt liegt: Wolkenschatten, Wind, Niederschlag, Licht. */
    private fun weather(c: Canvas, s: Sim) {
        val th = s.level.region.theme; val l = -wrap; val r = W + wrap; val span = W + 2 * wrap + 300f
        val wild = s.frenzy > 0f
        for (k in 0..2) { val x = (k * 260f + t * 16f) % span - 150f - wrap; val y = h * (.2f + k * .3f); art.glow(c, x, y, 190f, 110f, 0xFF16263A.toInt(), .3f) }
        when (th) {
            Theme.MILD -> rain(c, 26, .32f)
            Theme.ICE, Theme.ALPINE -> for (k in 0 until 30) { val y = (t * (70f + k % 5 * 22f) + k * 97f) % (h + 20f) - 10f; val x = ((k * 53f + sin(t * 1.3f + k) * 22f - t * 40f) % (W + 2 * wrap) + W + 2 * wrap) % (W + 2 * wrap) - wrap; val q = 1.6f + k % 3; art.oval(c, x, y, q, q, alpha(WHITE, .85f)) }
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
        art.vignette(c, l, 0f, r, h, if (wild) 0xFF3A1466.toInt() else 0xFF101C2B.toInt(), if (wild) .95f else .62f)
        val low = s.puste / s.maxPuste
        if (s.phase == Phase.RUN && low < .28f && !wild) art.vignette(c, l, 0f, r, h, RED, (1f - low / .28f) * (.55f + .35f * sin(t * 7f)))
        if (s.flash > 0f) art.rect(c, l, 0f, r, h, alpha(WHITE, s.flash * .55f))
    }

    private fun funnel(c: Canvas, s: Sim) {
        val sp = s.speed()
        if (s.phase == Phase.LOST) {
            val k = max(0f, 1f - endT * 1.4f)
            if (k > .05f) art.tornado(c, s.x, s.y, s.r * k, t, 0f, 0f, 0f, 2, null)
        } else art.tornado(c, s.x, s.y, s.r, t, s.vx / sp, s.vx / sp, s.vy / sp, if (s.frenzy > 0f) 1 else 0, s.orbit)
    }

    private fun actor(c: Canvas, a: Actor, s: Sim) {
        when (a.who) {
            Who.PERSON -> art.person(c, a, s.shirt(a.variant), t, s.level.region.theme == Theme.ICE)
            Who.KID -> { c.save(); c.translate(a.x, a.y); art.kidBody(c, s.shirt(a.variant), t * 12f + a.variant); c.restore() }
            Who.GOAT -> { c.save(); c.translate(a.x, a.y); c.scale(1.15f, 1.15f); art.goat(c, a.face, a.laugh, t + a.variant); c.restore() }
            Who.TRUCK -> art.truck(c, a, t)
        }
    }

    private fun shot(c: Canvas, s: Projectile) {
        c.save(); c.translate(s.x, s.y - s.z)
        when (s.type) {
            Shot.TIRE -> { c.translate(0f, -12f); art.tire(c, s.age * 14f * if (s.vx < 0) -1 else 1) }
            Shot.SHARK -> { c.translate(0f, -10f); if (s.vx < 0) c.scale(-1f, 1f); c.rotate(sin(s.age * 12f) * 9f); c.scale(1.25f, 1.25f); art.shark(c, abs(sin(s.age * 10f))) }
            Shot.SQUID -> { c.scale(1.5f, 1.5f); art.squid(c, s.age, if (s.landed) 46f else 20f) }
            Shot.DIXI -> { c.rotate(s.age * 420f); c.scale(1.15f, 1.15f); art.dixi(c) }
            Shot.GOAT -> { c.rotate(s.age * 300f); c.scale(1.6f, 1.6f); c.translate(0f, 10f); art.goat(c, 1f, 1f, t) }
            Shot.KID -> { c.rotate(s.age * 400f); c.translate(0f, 12f); c.scale(1.2f, 1.2f); art.kidBody(c, 0xFF6C4A8C.toInt(), s.age * 20f) }
            Shot.GUST -> for (k in 0..2) { rf.set(-13f + k * 3f, -12f + k * 4f, 13f - k * 3f, 12f - k * 4f); art.line.color = if (k % 2 == 0) WHITE else 0xFF7CC8EA.toInt(); art.line.strokeWidth = 3.4f; c.drawArc(rf, s.age * 500f + k * 120f, 210f, false, art.line) }
        }
        c.restore()
    }

    private fun hud(c: Canvas, s: Sim) {
        if (s.phase != Phase.RUN) return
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
        var iy2 = y2 + 78f
        for (u in Up.entries) if (u.absurd && s.lv[u.ordinal] > 0) {
            art.oval(c, 30f, iy2, 19f, 19f, INK); art.oval(c, 30f, iy2, 17f, 17f, 0xFFF4EFE2.toInt())
            c.save(); c.translate(30f, iy2); c.scale(.56f, .56f); art.icon(c, u, t); c.restore()
            art.line.color = YELLOW; art.line.strokeWidth = 3f; rf.set(12.5f, iy2 - 17.5f, 47.5f, iy2 + 17.5f)
            c.drawArc(rf, -90f, 360f * (1f - (s.cool[u.ordinal] / 5f).coerceIn(0f, 1f)), false, art.line)
            art.text(c, if (u == Up.KINDER) "${s.lv[u.ordinal]}  (${s.kids} an Bord)" else "${s.lv[u.ordinal]}", 52f, iy2 + 7f, 18f, WHITE, outline = 4f)
            iy2 += 43f
        }
        // Ortsschild zum Einstieg
        val intro = min(1f, min(s.time * 4f, (3.6f - s.time) * 4f))
        if (intro > 0f) {
            val iy = y2 + 66f - (1f - intro) * 260f
            art.plate(c, 50f, iy, 350f, iy + 92f, YELLOW, INK, 10f)
            art.text(c, s.level.city.name, 200f, iy + 44f, 38f, INK, art.sign, Paint.Align.CENTER, 270f)
            art.text(c, s.level.city.joke, 200f, iy + 73f, 19f, INK, art.sign, Paint.Align.CENTER, 274f)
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
            when (p) { Perk.ZIEGEN -> { c.translate(0f, 13f); art.goat(c, 1f, 1f, t) } ; Perk.LUFT -> art.icon(c, Up.PUSTE, t); else -> art.icon(c, p.up!!, t) }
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
        full(c, alpha(0xFF2F5A5C.toInt(), .94f * ease(0f, .35f)))
        // Strahlen
        art.fill.color = alpha(YELLOW, .5f * ease(.3f, .7f))
        val gx = 200f; val gy = h * .43f
        rf.set(gx - 900f, gy - 900f, gx + 900f, gy + 900f)
        for (k in 0 until 9) c.drawArc(rf, t * 9f + k * 40f, 20f, true, art.fill)
        // Ziege
        val laughing = endT > .45f && endT < 3.6f
        val ha = if (laughing) abs(sin(endT * 19f)) else .12f + .1f * sin(t * 2f)
        c.save(); c.translate(gx, gy + 24f + (1f - ease(.25f, .6f)) * h); val z = 1.08f; c.scale(z, z); c.rotate(if (laughing) sin(endT * 9.5f) * 7f else 0f); c.translate(0f, if (laughing) -ha * 9f else 0f)
        art.goatHead(c, ha); c.restore()
        if (laughing) for (k in 0..2) { val u = ((endT - .45f) * .9f + k * .33f) % 1f; art.text(c, "HÄ", 200f + (if (k % 2 == 0) -1 else 1) * (110f + u * 50f), gy - 20f - u * 130f + k * 26f, 30f + 14f * u, alpha(WHITE, 1f - u), art.loud, Paint.Align.CENTER, outline = if (u < .7f) 6f else 0f) }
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
        val y = h - (bottom + 282f) * p
        art.plate(c, 14f, y, 386f, h + 30f, WHITE, INK, 14f)
        val headline = when {
            !firstWin -> "Nochmal drübergefegt"
            idx == World.levels.size - 1 -> "Die Welt ist aufgeräumt"
            idx % 6 == 5 -> "${s.level.continent.name} ist komplett verweht"
            else -> "Ort verlassen. Dauerhaft."
        }
        art.text(c, headline, 200f, y + 40f, 29f, INK, art.sign, Paint.Align.CENTER, 340f)
        for (k in 0..2) {
            val e = ((endT - 1.75f - k * .28f) * 5f).coerceIn(0f, 1f); val got = allMedals shr k and 1 == 1; val x = 78f + k * 122f
            art.medal(c, x, y + 82f, 25f, false)
            if (got && e > 0f) { c.save(); c.translate(x, y + 82f); val z2 = 1f + (1f - e) * 1.6f; c.scale(z2, z2); art.medal(c, 0f, 0f, 25f, true); c.restore() }
            art.text(c, when (k) { 0 -> "Ort verweht"; 1 -> "${s.chainGoal}er-Kette"; else -> "Halbe Puste übrig" }, x, y + 126f, 17f, if (got) INK else 0xFF6B706F.toInt(), art.sign, Paint.Align.CENTER, 106f)
        }
        stats(c, s, y + 158f)
        nav(c, y + 190f, if (idx + 1 < World.levels.size) "Nächster Ort" else "Zur Karte") { if (idx + 1 < World.levels.size) play(idx + 1) else leave() }
    }

    private fun stats(c: Canvas, s: Sim, y: Float) {
        val extra = buildList {
            add("+$gain Schrott")
            if (s.brains > 0) add(if (s.brains == 1) "1 Gehirn" else "${s.brains} Gehirne")
            if (s.peopleShocked > 0) add("${s.peopleShocked}-mal Schockstarre")
        }
        art.text(c, extra.joinToString("   "), 200f, y, 22f, GREEN, art.sign, Paint.Align.CENTER, 344f)
    }

    private fun nav(c: Canvas, y: Float, label: String, next: () -> Unit) {
        button(c, 30f, y, 222f, y + 58f, label, YELLOW, INK, 27f, next)
        button(c, 234f, y, 370f, y + 58f, "Aufrüsten", GREEN, WHITE, 25f) { shop() }
    }

    private val FLY_AT get() = 1.1f

    /** Flugzeit ohne die Pausen, in denen die Fliege (auch im Ton) sitzt. */
    private fun flown(u: Float) = u - (u - 2.64f).coerceIn(0f, .54f) - (u - 5.33f).coerceIn(0f, .4f) - max(0f, u - 6.9f)

    private fun lostBox(c: Canvas, s: Sim) {
        full(c, alpha(INK, .5f * ease(0f, .3f)))
        val land = .32f
        val u = (endT / land).coerceIn(0f, 1f)
        val len = h * .62f
        val slip = if (endT > land) (1f - 1f / (1f + (endT - land) * .5f)) * h * .1f else 0f
        val jolt = if (endT > land) kotlin.math.exp(-(endT - land) * 9f) else 0f
        val tx = 196f + sin(endT * 90f) * jolt * 9f; val ty = h * .13f + slip
        if (endT > land) {
            // Schleimspur und Spritzer
            val a = 0xFF7A2347.toInt()
            art.round(c, 150f, h * .13f, 246f, ty + len * .4f, 44f, alpha(PINK, .35f))
            for (k in 0..13) {
                val g = k * 2.4f; val d = 104f + (k * 37 % 90)
                val px = 200f + cos(g) * d; val py = h * .4f + sin(g) * d * 1.55f; val rr = 7f + (k * 13 % 15)
                val run = min(1f, (endT - land) * .3f) * (24f + k * 7 % 50)
                art.round(c, px - rr * .32f, py, px + rr * .32f, py + run, rr * .3f, a); art.oval(c, px, py, rr, rr * .9f, a); art.oval(c, px - rr * .3f, py - rr * .3f, rr * .24f, rr * .2f, PINK)
            }
        }
        c.save(); c.translate(tx, ty); val z = 1f + (1f - u) * 2.6f; c.scale(z * (1f + jolt * .3f), z * (1f - jolt * .12f)); c.rotate((1f - u) * 80f - 7f)
        art.tentacle(c, len, if (endT < 1.4f) endT * 4f else endT * .4f); c.restore()
        if (endT > land && endT < land + .3f) {
            val f = (endT - land) / .3f
            c.save(); c.rotate(-8f, 200f, h * .3f); art.text(c, "KLATSCH", 200f, h * .33f, 66f + f * 14f, WHITE, art.loud, Paint.Align.CENTER, 390f, 12f); c.restore()
        }
        // Fliege
        val ft = endT - FLY_AT
        if (ft > 0f) {
            val w = flown(ft); val e = .03f
            fun fx(v: Float) = 200f + sin(v * 2.3f) * 120f + sin(v * 5.1f + 1f) * 48f
            fun fy(v: Float) = h * .36f + cos(v * 1.7f) * h * .16f + sin(v * 4.3f) * 40f
            val came = min(1f, ft * 1.6f)
            val x = fx(w) * came + (1 - came) * -40f; val y = fy(w)
            val rot = Math.toDegrees(kotlin.math.atan2(fy(w + e) - fy(w), fx(w + e) - fx(w)).toDouble()).toFloat() + 90f
            val sits = flown(ft + .01f) - w < .005f
            art.oval(c, x + 6f, y + 12f, 9f, 6f, alpha(INK, if (sits) .35f else .14f)); art.fly(c, x, y, rot, sits, t)
        }
        val p = ease(1.5f, 1.9f)
        if (p <= 0f) return
        val y = h - (bottom + 206f) * p
        art.plate(c, 14f, y, 386f, h + 30f, WHITE, INK, 14f)
        art.text(c, "Laues Lüftchen", 200f, y + 40f, 32f, INK, art.sign, Paint.Align.CENTER, 340f)
        art.text(c, "${s.level.city.name} steht noch. ${(min(1f, s.progress / s.target) * 100).toInt()} % hattest du. +$gain Schrott", 200f, y + 74f, 20f, 0xFF45424F.toInt(), art.sign, Paint.Align.CENTER, 348f)
        val idx = s.level.index
        nav(c, y + 116f, "Nochmal") { play(idx) }
    }
}
