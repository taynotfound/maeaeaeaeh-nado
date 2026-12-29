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
}

interface Speaker : Fx {
    fun stop(s: Sfx)
    /** 0 = Stille, 1 = Menue, 2 = im Einsatz */
    fun mood(m: Int)
    fun applySettings()
}

enum class Screen { TITLE, MAP, SHOP, PLAY }

/** Zustand, Eingabe und Bild. Laeuft komplett im Render-Thread. Einheiten: 400 breit, Hoehe je nach Geraet. */
class Game(private val art: Art, private val store: Store, private val out: Speaker) {
    companion object { const val W = 400f }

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

    private fun playing() = screen == Screen.PLAY && !paused && sim?.phase == Phase.RUN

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
        paused = false; endT = 0f; fired = 0; gain = 0
        go(Screen.PLAY)
    }

    // ---------------------------------------------------------------- Takt

    fun update(dt: Float) {
        t += dt
        slide -= slide * min(1f, dt * 12f)
        denied = max(0f, denied - dt)
        val s = sim ?: return
        if (screen != Screen.PLAY || paused) return
        val was = s.phase
        s.update(dt)
        if (was == Phase.RUN && s.phase != Phase.RUN) finish(s)
        if (s.phase != Phase.RUN) {
            endT += dt
            if (s.phase == Phase.WON) {
                cue(0, .45f) { out.sound(Sfx.GOAT_LAUGH); out.buzz(60) }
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

    /** Gewitterhimmel mit Huegeln, Hintergrund der Menues. */
    private fun sky(c: Canvas) {
        full(c, 0xFFB9CDB9.toInt())
        for (k in 0..5) {
            val x = (k * 97f + t * (5f + k)) % (W + 2 * wrap + 240f) - 120f - wrap
            val y = h * .07f + (k * 53f) % (h * .34f)
            art.oval(c, x, y, 92f, 24f, 0xFFA5BDB0.toInt()); art.oval(c, x + 34f, y - 14f, 54f, 24f, 0xFFA5BDB0.toInt())
        }
        art.oval(c, 70f, h * .96f, 330f + wrap, h * .22f, 0xFF87A27A.toInt())
        art.oval(c, 350f, h * 1.02f, 340f + wrap, h * .22f, 0xFF6E8C68.toInt())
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
        val cy = h * .74f
        art.oval(c, 200f, cy + 4f, 96f, 26f, alpha(INK, .3f))
        art.tornado(c, 200f + sin(t * .9f) * 12f, cy, 84f, t, sin(t * .9f) * .3f, cos(t * .7f), .2f, 0, null)
        for (k in 0..3) {
            val a = t * 1.7f + k * 1.571f
            val y = cy - 70f - k * 52f + sin(a) * 26f
            if (sin(a) < -.75f) continue
            c.save(); c.translate(200f + cos(a) * (92f + k * 24f), y); c.rotate(sin(t * 2 + k) * 24f)
            when (k) {
                0 -> { c.scale(1.7f, 1.7f); art.tire(c, t * 5f) }
                1 -> { c.scale(1.5f, 1.5f); art.goat(c, if (cos(t * 1.7f) > 0) 1f else -1f, 1f, t) }
                2 -> { c.scale(1.5f, 1.5f); art.shark(c, .5f + .5f * sin(t * 8f)) }
                else -> { c.scale(1.4f, 1.4f); art.squid(c, t * .6f, 26f) }
            }
            c.restore()
        }
        val ty = top + max(128f, h * .16f)
        c.save(); c.rotate(-4f, 200f, ty)
        art.text(c, "MÄHNADO", 200f, ty, 62f, YELLOW, art.loud, Paint.Align.CENTER, 372f, 11f)
        c.restore()
        art.text(c, "Amtliche Unwetterwarnung, Stufe Ziege", 200f, ty + 38f, 21f, INK, art.sign, Paint.Align.CENTER, 360f)
        val by = h - bottom - 92f
        button(c, 78f, by, 322f, by + 62f, if (store.unlocked == 0) "Aufwirbeln" else "Weiterwirbeln", YELLOW, INK, 32f) { go(Screen.MAP) }
        speakerButton(c, 338f, top + 12f)
        buzzButton(c, 282f, top + 12f)
    }

    private fun wallet(c: Canvas, x: Float, y: Float) {
        val s = "%,d".format(java.util.Locale.GERMANY, store.coins)
        art.text(c, "Schrott", x, y - 9f, 15f, INK)
        art.text(c, s, x, y + 16f, 29f, if (denied > 0f && (denied * 12).toInt() % 2 == 0) RED else INK)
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
                art.text(c, city.name, 200f, y + ch * .5f + 10f, 29f, if (open) INK else 0xFF59605F.toInt(), art.sign, Paint.Align.CENTER, 280f)
                if (won) art.seg(c, 52f, y + ch - 8f, 348f, y + 8f, RED, 5f)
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
        full(c, 0xFFB9CDB9.toInt())
        val head = top + 74f
        val ch = 104f
        val content = Up.entries.size * (ch + 10f) + 84f
        scroll = scroll.coerceIn(0f, max(0f, content - (h - head - bottom)))
        c.save()
        c.clipRect(-wrap, head, W + wrap, h)
        var y = head + 8f - scroll
        for (absurd in booleanArrayOf(true, false)) {
            art.text(c, if (absurd) "Völlig absurd" else "Halbwegs seriös", 16f, y + 22f, 25f, INK); y += 34f
            for (u in Up.entries) if (u.absurd == absurd) { if (y < h && y + ch > head) card(c, u, y, ch, head); y += ch + 10f }
        }
        c.restore()
        art.rect(c, -wrap, 0f, W + wrap, head, YELLOW); art.rect(c, -wrap, head - 3f, W + wrap, head, INK)
        // Kopfzeile verdeckt Karten, also deren Treffer dort sperren
        hit(-wrap, 0f, W + wrap, head) {}
        arrow(c, 34f, top + 37f, -1, INK); hit(0f, top, 70f, head) { go(shopFrom) }
        art.text(c, "Aufrüsten", 70f, top + 47f, 32f, INK)
        wallet(c, 286f, top + 40f)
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
            s.phase == Phase.WON -> wonBox(c, s)
            s.phase == Phase.LOST -> lostBox(c, s)
        }
    }

    private fun world(c: Canvas, s: Sim) {
        val th = s.level.region.theme
        full(c, mix(th.ground, INK, .28f))
        val z = W / (400f + (s.r - 33f) * 4.2f)
        val vw = (W + 2 * wrap) / z; val vh = h / z
        // Tornado leicht unter der Mitte, damit der Trichter ins Bild passt
        var cx = if (vw > s.size + 80f) s.size / 2 else s.x.coerceIn(vw / 2 - 40f, s.size - vw / 2 + 40f)
        var cy = if (vh > s.size + 260f) s.size / 2 else (s.y - s.r * 1.3f).coerceIn(vh / 2 - 190f, s.size - vh / 2 + 110f)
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
        for (bl in s.blocks) if (bl.x < r && bl.x + Sim.BLOCK > l && bl.y < b && bl.y + Sim.BLOCK > tp) {
            art.round(c, bl.x - 5f, bl.y - 5f, bl.x + Sim.BLOCK + 5f, bl.y + Sim.BLOCK + 5f, 12f, mix(th.street, WHITE, .45f))
            art.round(c, bl.x, bl.y, bl.x + Sim.BLOCK, bl.y + Sim.BLOCK, 9f, if (bl.park) th.patch else th.ground)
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
            if (o.kind >= Kind.HOUSE) art.rect(c, o.x - o.w / 2 + 4f, o.y - o.d / 2 + 6f, o.x + o.w / 2 + 10f, o.y + o.d / 2 + 5f, alpha(INK, .22f)) else if (o.kind == Kind.TREE) art.oval(c, o.x + 3f, o.y + 3f, 12f, 5f, alpha(INK, .22f))
        }
        for (o in s.shots) if (!(o.landed)) art.oval(c, o.x, o.y, 11f, 5f, alpha(INK, .25f))
        if (s.phase != Phase.LOST || endT < .5f) art.oval(c, s.x, s.y, s.r, s.r * .5f, alpha(INK, .3f))

        // Nach Tiefe sortieren und malen
        sorted.clear()
        for (o in s.things) if (o.alive && o.x in l..r && o.y in tp..b) sorted += o
        for (o in s.actors) if (o.x in l..r && o.y in tp..b) sorted += o
        for (o in s.shots) sorted += o
        sorted.sortBy { it.sortY }
        var drawn = false
        for (e in sorted) {
            if (!drawn && e.sortY > s.y) { funnel(c, s); drawn = true }
            when (e) {
                is Thing -> art.thing(c, e, th, t, s.carColor(e.variant))
                is Actor -> actor(c, e, s)
                is Projectile -> shot(c, e)
            }
        }
        if (!drawn) funnel(c, s)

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
    }

    private fun funnel(c: Canvas, s: Sim) {
        val sp = s.speed()
        if (s.phase == Phase.LOST) {
            val k = max(0f, 1f - endT * 1.4f)
            if (k > .05f) art.tornado(c, s.x, s.y, s.r * k, t, 0f, 0f, 0f, 2, null)
        } else art.tornado(c, s.x, s.y, s.r, t, s.vx / sp, s.vx / sp, s.vy / sp, 0, s.orbit)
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
        art.text(c, "Verwüstung", 20f, y2 + 20f, 19f, WHITE, outline = 4f)
        art.text(c, "${(min(1f, s.progress / s.target) * 100).toInt()} %", 324f, y2 + 20f, 19f, WHITE, align = Paint.Align.RIGHT, outline = 4f)
        // Pause
        art.round(c, 342f, y, 392f, y + 50f, 10f, INK); art.round(c, 344.5f, y + 2.5f, 389.5f, y + 47.5f, 8f, WHITE)
        art.rect(c, 358f, y + 14f, 364f, y + 36f, INK); art.rect(c, 370f, y + 14f, 376f, y + 36f, INK)
        hit(338f, y - 6f, 400f, y + 58f) { paused = true }
        // Kinder an Bord
        if (s.kids > 0) {
            c.save(); c.translate(30f, y2 + 62f); art.kidBody(c, 0xFF6C4A8C.toInt(), t * 10f); c.restore()
            art.text(c, "${s.kids} an Bord", 46f, y2 + 58f, 20f, WHITE, outline = 4f)
        }
        // Ortsschild zum Einstieg
        val intro = min(1f, min(s.time * 4f, (3.6f - s.time) * 4f))
        if (intro > 0f) {
            val iy = y2 + 44f - (1f - intro) * 220f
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
        full(c, alpha(0xFF87A27A.toInt(), .9f * ease(0f, .35f)))
        // Strahlen
        art.fill.color = alpha(YELLOW, .5f * ease(.3f, .7f))
        val gx = 200f; val gy = h * .47f
        rf.set(gx - 900f, gy - 900f, gx + 900f, gy + 900f)
        for (k in 0 until 9) c.drawArc(rf, t * 9f + k * 40f, 20f, true, art.fill)
        // Ziege
        val laughing = endT > .45f && endT < 3.6f
        val ha = if (laughing) abs(sin(endT * 19f)) else .12f + .1f * sin(t * 2f)
        c.save(); c.translate(gx, gy + 24f + (1f - ease(.25f, .6f)) * h); val z = 1.22f; c.scale(z, z); c.rotate(if (laughing) sin(endT * 9.5f) * 7f else 0f); c.translate(0f, if (laughing) -ha * 9f else 0f)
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
        val y = h - (bottom + 206f) * p
        art.plate(c, 14f, y, 386f, h + 30f, WHITE, INK, 14f)
        val headline = when {
            !firstWin -> "Nochmal drübergefegt"
            idx == World.levels.size - 1 -> "Die Welt ist aufgeräumt"
            idx % 6 == 5 -> "${s.level.continent.name} ist komplett verweht"
            else -> "Ort verlassen. Dauerhaft."
        }
        art.text(c, headline, 200f, y + 40f, 29f, INK, art.sign, Paint.Align.CENTER, 340f)
        stats(c, s, y + 76f)
        nav(c, y + 116f, if (idx + 1 < World.levels.size) "Nächster Ort" else "Zur Karte") { if (idx + 1 < World.levels.size) play(idx + 1) else leave() }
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
