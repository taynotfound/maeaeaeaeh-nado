package com.taynotfound.maehnado

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.taynotfound.maehnado.Art.Companion.INK
import com.taynotfound.maehnado.Art.Companion.RED
import com.taynotfound.maehnado.Art.Companion.WHITE
import com.taynotfound.maehnado.Art.Companion.YELLOW
import com.taynotfound.maehnado.Art.Companion.alpha
import com.taynotfound.maehnado.gl.Camera
import com.taynotfound.maehnado.gl.mouthOf
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Schrift, Balken und Papier ueber den Zwischensequenzen. Dazu der Ton. */
class Cinema(private val art: Art, private val out: Speaker) {
    private companion object { const val PAPER = 0xFFF6EDD6.toInt(); const val PINK = 0xFFFF7FB4.toInt(); const val CYAN = 0xFF35E8F0.toInt() }
    private val path = Path()
    private var l = 0f; private var r = 400f; private var h = 800f; private var top = 0f; private var bottom = 0f
    fun frame(l: Float, r: Float, h: Float, top: Float, bottom: Float) { this.l = l; this.r = r; this.h = h; this.top = top; this.bottom = bottom }
    private fun rnd(n: Int) = ((n * 7919L + 104729L) * 31L % 997L) / 997f
    private fun lines(t: String, size: Float, w: Float): List<String> {
        val o = ArrayList<String>(); var cur = ""
        for (q in t.split(' ')) { val n = if (cur.isEmpty()) q else "$cur $q"; if (art.width(n, size) > w && cur.isNotEmpty()) { o += cur; cur = q } else cur = n }
        return o + cur
    }

    // ---------------------------------------------------------------- Ton: a = vorher, b = jetzt

    fun hear(b: Debut, a: Float, t: Float) {
        fun at(q: Float, f: () -> Unit) { if (a < q && t >= q) f() }
        val d = b.doom
        if (d == null) { at(.001f) { out.sound(Sfx.GUST, .7f, 1.5f) }; at(1f) { out.sound(Sfx.GUST, .6f, 1.8f) }; at(2f) { out.sound(voice(b), .9f, 1.01f); out.sound(Sfx.DRUM, .6f); out.buzz(60) }; return }
        val e = Timing.horror(d)
        at(.001f) { out.sound(Sfx.CREEP, 1f, 1.001f) }
        for (k in d.tale.lore.indices) at(k * Timing.LORE + .3f) { out.sound(Sfx.DOOM, .5f + k * .2f, .7f + .001f - k * .06f); out.buzz(90L + 60 * k) }
        at(e - .35f) { out.stop(Sfx.CREEP); out.stop(Sfx.DOOM) }
        at(e + .05f) { out.sound(Sfx.MUSICBOX, .8f, 1.001f) }
        for (k in d.tale.chiefs.indices) { at(e + .12f + k * .16f) { out.sound(Sfx.POP, .9f, 1f + k * .13f); out.buzz(20) }; at(e + .6f + k * Timing.SAY) { out.sound(Sfx.GIGGLE, .8f, .9f + (k * 5 + d.ordinal) % 4 * .12f) } }
    }
    private fun voice(b: Debut) = when (b.side) {
        Side.ZOMBIES -> Sfx.ZOMBIE; Side.ZIEGE -> Sfx.DEMON; Side.HOERNCHEN -> Sfx.SQUIRREL; Side.SEUCHE, Side.VIREN -> Sfx.COUGH; Side.LAMAS -> Sfx.LAMA; Side.RATTEN -> Sfx.NEEDLE; Side.DROGEN -> Sfx.DISCO
        Side.REICHE -> Sfx.KACHING; Side.KRIEG -> Sfx.HORN; Side.WERWOLF, Side.VAMPIR -> Sfx.HOWL; Side.TORNADO -> Sfx.THUNDER; else -> if (b.who?.who == Who.BOSS) Sfx.BOSS else Sfx.TAPE
    }

    // ---------------------------------------------------------------- Vorstellung

    private fun bars(c: Canvas, u: Float) { val b = h * .11f * u; art.rect(c, l, 0f, r, b + top * u, INK); art.rect(c, l, h - b - bottom * u, r, h, INK) }

    fun debut(c: Canvas, b: Debut, t: Float, clock: Float) {
        val inn = min(1f, t * 6f) * min(1f, (Timing.DEBUT - t) * 6f).coerceAtLeast(0f)
        bars(c, inn)
        for (k in 1..2) if (t - k in 0f..0.09f) art.rect(c, l, 0f, r, h, alpha(WHITE, .8f - (t - k) * 8f))
        if (t in 1.95f..2.4f || t > 2f) for (k in 0..15) { val a = k * .3927f + clock * .2f; val x = 200f + kotlin.math.cos(a) * 330f; val y = h * .46f + sin(a) * 430f; art.seg(c, x, y, 200f + kotlin.math.cos(a) * 640f, h * .46f + sin(a) * 830f, alpha(b.color, .5f * inn), 16f) }
        if (t < 2f) { val u = min(1f, t * 3f); art.text(c, if (b.who?.who == Who.BOSS) "Endgegner" else if (b.side == null) "Filmschurke" else "Neue Konkurrenz", 200f - (1f - u) * 300f, h * .11f + top + 40f, 26f, WHITE, art.sign, Paint.Align.CENTER, 340f, 6f) }
        // Name knallt erst beim dritten Schnitt rein
        val s = ((t - 2f) * 7f).coerceIn(0f, 1f); if (s <= 0f) return
        val y = h * .76f; val z = 1f + (1f - s) * 2.2f
        c.save(); c.rotate(-4f, 200f, y); c.scale(z, z, 200f, y)
        val ls = if (art.width(b.title, 44f, art.loud) > 360f) halves(b.title) else listOf(b.title); val hh = ls.size * 42f + 18f
        art.rect(c, l - 40f, y - hh + 8f, r + 40f, y + 16f, alpha(INK, .92f * inn)); art.rect(c, l - 40f, y + 16f, r + 40f, y + 48f, alpha(b.color, inn))
        ls.forEachIndexed { k, q -> art.text(c, q, 200f, y - (ls.size - 1 - k) * 42f, 42f, alpha(YELLOW, inn), art.loud, Paint.Align.CENTER, 370f) }
        art.text(c, b.line, 200f, y + 39f, 22f, alpha(WHITE, inn), art.sign, Paint.Align.CENTER, 376f, 5f); c.restore()
    }
    private fun halves(t: String): List<String> { val cut = t.indices.filter { t[it] == ' ' }.minByOrNull { abs(it - t.length / 2) } ?: return listOf(t); return listOf(t.substring(0, cut), t.substring(cut + 1)) }

    // ---------------------------------------------------------------- Weltuntergang

    fun horror(c: Canvas, d: Doom, t: Float, clock: Float) {
        val n = d.tale.lore.size; val k = min(n - 1, (t / Timing.LORE).toInt()); val u = t - k * Timing.LORE; val tick = (clock * 24f).toInt()
        art.vignette(c, l, 0f, r, h, 0xFF000000.toInt(), 1f); art.rect(c, l, 0f, r, h, alpha(0xFF300008.toInt(), .16f + .12f * sin(clock * 9f)))
        // Kratzer, Korn, verrutschte Zeilen
        for (q in 0..59) art.rect(c, l + rnd(q + tick * 61) * (r - l), rnd(q * 3 + tick * 17) * h, l + rnd(q + tick * 61) * (r - l) + 1.6f, rnd(q * 3 + tick * 17) * h + 1.6f + rnd(q) * 3f, alpha(WHITE, .28f))
        if (tick % 5 < 2) { val x = l + rnd(tick / 5) * (r - l); art.seg(c, x, 0f, x + 3f, h, alpha(WHITE, .22f), 1.2f) }
        var y = 0f; while (y < h) { art.rect(c, l, y, r, y + 1.4f, alpha(0xFF000000.toInt(), .3f)); y += 5f }
        val glitch = sin(clock * 3.1f) * sin(clock * 7.7f) > .55f
        if (glitch) for (q in 0..5) { val gy = rnd(q + tick) * h; val gh = 4f + rnd(q + tick + 7) * 26f; art.rect(c, l, gy, r, gy + gh, alpha(if (q % 2 == 0) CYAN else RED, .28f)) }
        bars(c, 1f)
        val cut = u < .13f || t > n * Timing.LORE - .35f
        if (cut) { art.rect(c, l, 0f, r, h, 0xFF000000.toInt()); if (t > n * Timing.LORE - .35f) return }
        // Die Schrift atmet und zerfaellt in Farben
        val words = d.tale.lore[k].split(' '); val shown = min(words.size, (u / (Timing.LORE * .55f) * words.size).toInt() + 1)
        val size = 34f + k * 4f; val ls = lines(d.tale.lore[k], size, 330f); var left = shown; val y0 = h * .5f - ls.size * size * .55f
        val shiver = 1.4f + k * 1.3f + (if (glitch) 9f else 0f)
        ls.forEachIndexed { i, line -> val w = line.split(' '); val s = w.take(max(0, left)).joinToString(" "); left -= w.size; if (s.isEmpty()) return@forEachIndexed
            val x = 200f - art.width(line, size) / 2 + sin(clock * 31f + i * 3f) * shiver * .4f; val ly = y0 + (i + 1) * size * 1.12f + sin(clock * 5f + i) * 3f
            c.save(); c.skew(sin(clock * 2.1f + i) * .08f, 0f); c.translate(-sin(clock * 2.1f + i) * .08f * ly, 0f)
            art.text(c, s, x - shiver, ly, size, alpha(RED, .85f)); art.text(c, s, x + shiver, ly + 1f, size, alpha(CYAN, .7f)); art.text(c, s, x, ly, size, WHITE); c.restore() }
        // Fuer den Bruchteil einer Sekunde: ein Laecheln
        if (k == n - 1 && u in 1.1f..1.2f) { art.rect(c, l, 0f, r, h, 0xFF000000.toInt()); for (s in intArrayOf(-1, 1)) art.oval(c, 200f + s * 62f, h * .4f, 24f, 34f, WHITE); art.line.color = WHITE; art.line.strokeWidth = 12f; path.rewind(); path.moveTo(90f, h * .5f); path.quadTo(200f, h * .68f, 310f, h * .5f); c.drawPath(path, art.line) }
    }

    fun chiefs(c: Canvas, d: Doom, t: Float, clock: Float, cam: Camera?) {
        if (t < .1f) { art.rect(c, l, 0f, r, h, alpha(WHITE, 1f - t * 10f)) }
        // Fast alles ist niedlich. Fast.
        if ((clock * 24f).toInt() % 71 < 2) { art.rect(c, l, 0f, r, h, alpha(0xFF300008.toInt(), .55f)) }
        val z = 1f + max(0f, .3f - t) * 2f; c.save(); c.scale(z, z, 200f, top + 90f)
        val title = if (art.width(d.title, 36f, art.loud) > 360f) halves(d.title) else listOf(d.title)
        title.forEachIndexed { k, q -> art.text(c, q, 200f, top + 80f + k * 38f, 36f, PINK, art.loud, Paint.Align.CENTER, 372f, 10f) }
        art.text(c, d.intro, 200f, top + 80f + title.size * 38f - 6f, 22f, INK, art.sign, Paint.Align.CENTER, 366f); c.restore()
        val k = Timing.speaker(d, t) ?: return; val who = d.tale.chiefs[k]; val u = t - .6f - k * Timing.SAY
        val q = cam?.let { mouthOf(it, d, k) }; val tx = (q?.let { l + it[0] * (r - l) } ?: 200f).coerceIn(40f, 360f); 
        val pop = min(1f, u * 8f).let { it * (1f + .4f * (1f - it)) } * min(1f, (Timing.SAY - u) * 9f).coerceAtLeast(0f); if (pop < .04f) return
        val ls = lines(who.line, 25f, 270f); val w = max(art.width(who.name, 19f) + 30f, ls.maxOf { art.width(it, 25f) }) + 40f; val hh = ls.size * 28f + 26f
        val ty = (q?.let { it[1] * h } ?: (h * .5f)).coerceIn(top + 130f + title.size * 38f + hh, h - 120f)   // Titel und Unterzeile bleiben frei
        val cx = tx.coerceIn(w / 2 + 10f, 390f - w / 2); val b = ty - 24f
        c.save(); c.scale(pop, pop, tx, ty)
        path.rewind(); path.moveTo(tx.coerceIn(cx - w / 2 + 24f, cx + w / 2 - 24f) - 11f, b - 4f); path.rLineTo(22f, 0f); path.lineTo(tx, ty); path.close()
        art.round(c, cx - w / 2 - 3f, b - hh - 3f, cx + w / 2 + 3f, b + 3f, 27f, INK); art.line.color = INK; art.line.strokeWidth = 6f; c.drawPath(path, art.line)
        art.round(c, cx - w / 2, b - hh, cx + w / 2, b, 24f, WHITE); art.fill.color = WHITE; c.drawPath(path, art.fill)
        val nw = art.width(who.name, 19f) + 24f; art.round(c, cx - nw / 2 - 2.5f, b - hh - 17f, cx + nw / 2 + 2.5f, b - hh + 13f, 15f, INK); art.round(c, cx - nw / 2, b - hh - 14.5f, cx + nw / 2, b - hh + 10.5f, 12.5f, PINK)
        art.text(c, who.name, cx, b - hh + 5f, 19f, WHITE, art.sign, Paint.Align.CENTER, outline = 0f)
        ls.forEachIndexed { i, s -> art.text(c, s, cx, b - hh + 36f + i * 28f, 25f, INK, art.sign, Paint.Align.CENTER) }
        c.restore()
    }

    // ---------------------------------------------------------------- Vorgeschichte

    fun page(c: Canvas, n: Int, t: Float) {
        val p = Story.pages[n]; val x0 = 18f; val x1 = 382f; val y0 = top + 66f; val y1 = h - bottom - 92f
        sheet(c, x0, y0, x1, y1)
        // Rasterpunkte in den Ecken, wie billig gedruckt
        for (i in 0..11) for (k in 0..11 - i) { val q = 4.6f * (1f - (i + k) / 12f); if (q > .5f) { art.oval(c, x0 + 6f + i * 10f + k % 2 * 5f, y1 - 6f - k * 10f, q, q, alpha(INK, .22f)); art.oval(c, x1 - 6f - i * 10f - k % 2 * 5f, y0 + 6f + k * 10f, q, q, alpha(WHITE, .35f)) } }
        val ls = lines(p.text, 25f, 312f); val hh = ls.size * 28f + 18f
        art.rect(c, x0 + 8f, y0 + 8f, x0 + 352f, y0 + 14f + hh, INK); art.rect(c, x0 + 11f, y0 + 11f, x0 + 349f, y0 + 11f + hh, 0xFFFFE79A.toInt())
        ls.forEachIndexed { i, s -> art.text(c, s, x0 + 24f, y0 + 36f + i * 28f, 25f, INK) }
        if (p.speech.isNotEmpty() && t > .9f) { val pop = min(1f, (t - .9f) * 7f); val w = lines(p.speech, 23f, 280f); val bh = w.size * 26f + 24f; val b = y1 - 34f; val tx = if (n == 1) 120f else 130f
            c.save(); c.scale(pop, pop, tx, b - bh); path.rewind(); path.moveTo(tx - 14f, b - bh + 5f); path.rLineTo(28f, 0f); path.lineTo(tx - 6f, b - bh - 34f); path.close(); art.line.color = INK; art.line.strokeWidth = 7f; art.round(c, 41f, b - bh - 3f, 359f, b + 3f, 25f, INK); c.drawPath(path, art.line); art.round(c, 44f, b - bh, 356f, b, 22f, WHITE); art.fill.color = WHITE; c.drawPath(path, art.fill)
            w.forEachIndexed { i, s -> art.text(c, s, 200f, b - bh + 31f + i * 26f, 23f, INK, art.sign, Paint.Align.CENTER) }; c.restore() }
        if (p.noise.isNotEmpty() && t > 1.1f) { val u = min(1f, (t - 1.1f) * 8f); val z = 1f + (1f - u) * 1.8f; val y = y1 - 74f; c.save(); c.rotate(-9f, 200f, y); c.scale(z, z, 200f, y); art.text(c, p.noise, 200f, y, if (p.noise.first().isUpperCase()) 74f else 40f, if (p.noise.first().isUpperCase()) YELLOW else WHITE, art.loud, Paint.Align.CENTER, 330f, 12f); c.restore() }
        art.text(c, "– ${n + 1} –", 200f, y1 + 30f, 20f, INK, art.sign, Paint.Align.CENTER)
        art.text(c, "Tippen zum Umblättern", 200f, y1 + 56f, 18f, alpha(INK, .45f + .3f * sin(t * 3f)), art.sign, Paint.Align.CENTER)
    }
    /** Papier rundherum, in der Mitte das Bild. */
    private fun sheet(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float) {
        art.rect(c, l, 0f, r, y0, PAPER); art.rect(c, l, y1, r, h, PAPER); art.rect(c, l, y0, x0, y1, PAPER); art.rect(c, x1, y0, r, y1, PAPER)
        if (x0 > l - 6f) art.roundLine(c, x0, y0, x1, y1, 3f, INK, 5f)
    }

    /** Ein Blatt wischt von rechts nach links durchs Bild. u 0..1, bei .5 ist alles bedeckt. */
    fun turn(c: Canvas, u: Float) {
        val w = r - l; val e = u * u * (3 - 2 * u); val a = r + 60f - e * 2f * (w + 80f); val b = a + w + 90f; val bend = sin(u * 3.1416f) * 70f
        path.rewind(); path.moveTo(a + bend, -10f); path.quadTo(a - bend, h * .55f, a + bend * .3f, h + 10f); path.lineTo(b, h + 10f); path.quadTo(b + bend, h * .4f, b, -10f); path.close()
        art.fill.color = 0xFFEADFC2.toInt(); c.drawPath(path, art.fill); art.line.color = INK; art.line.strokeWidth = 4f; c.drawPath(path, art.line)
        for (k in 1..5) { path.rewind(); path.moveTo(a + bend + k * 9f, -10f); path.quadTo(a - bend + k * 13f, h * .55f, a + bend * .3f + k * 9f, h + 10f); art.line.color = alpha(0xFF7A6A48.toInt(), .22f - k * .035f); art.line.strokeWidth = 9f; c.drawPath(path, art.line) }
    }

    fun film(c: Canvas, t: Float) {
        // Der Rahmen platzt nach aussen weg: aus dem Comic wird Ernst
        val u = min(1f, t / 1.1f).let { it * it }
        if (u < 1f) sheet(c, 18f - u * (60f - l), top + 66f - u * (top + 90f), 382f + u * (r - 340f), h - bottom - 92f + u * (bottom + 120f))
        else bars(c, min(1f, (t - 1.1f) * 3f) * .8f)
        if (t in Story.SCREAM..Story.CRASH) { val s = 40f + (t - Story.SCREAM) * 16f; art.text(c, "MÄÄÄÄÄÄÄH!", 200f + sin(t * 60f) * 4f, h * .27f, s, WHITE, art.loud, Paint.Align.CENTER, 372f, 11f) }
        if (t in Story.CRASH..Story.CRASH + .9f) { val q = t - Story.CRASH; if (q < .08f) art.rect(c, l, 0f, r, h, WHITE); c.save(); c.rotate(-8f, 200f, h * .3f); art.text(c, "RUMMS!", 200f, h * .3f, 84f - q * 16f, YELLOW, art.loud, Paint.Align.CENTER, 372f, 14f); c.restore() }
        if (t in Story.YAY..Story.FART - .1f) { c.save(); c.rotate(6f, 200f, h * .26f); art.text(c, "Yayyy!", 200f, h * .26f + sin(t * 9f) * 5f, 54f, YELLOW, art.loud, Paint.Align.CENTER, 340f, 11f); c.restore() }
        if (t in Story.FART + .2f..Story.FART + 1.3f) art.text(c, "pfft", 120f, h * .5f - (t - Story.FART) * 30f, 30f, 0xFFC8E88A.toInt(), art.loud, Paint.Align.CENTER, outline = 7f)
        Story.lines.forEachIndexed { k, (at, s) -> val end = Story.lines.getOrNull(k + 1)?.first ?: (Story.ASK - .3f); if (t >= at && t < end) { val a = min(1f, (t - at) * 4f) * min(1f, (end - t) * 5f); val ls = lines(s, 25f, 340f); ls.forEachIndexed { i, q -> art.text(c, q, 200f, h * .8f + i * 30f, 25f, alpha(WHITE, a), art.sign, Paint.Align.CENTER, 372f, if (a > .6f) 6f else 0f) } } }
        if (t > Story.ASK) { val a = min(1f, (t - Story.ASK) * 1.6f); art.rect(c, l, 0f, r, h, alpha(INK, .5f * a)); val ls = lines(Story.QUESTION, 38f, 340f); ls.forEachIndexed { i, q -> art.text(c, q, 200f, h * .4f + i * 46f, 38f, alpha(YELLOW, a), art.sign, Paint.Align.CENTER, 372f, if (a > .6f) 8f else 0f) } }
    }
    fun hearStory(a: Float, t: Float) {
        fun at(q: Float, f: () -> Unit) { if (a < q && t >= q) f() }
        at(Story.SCREAM) { out.sound(Sfx.LAMA, 1f, 1.2f) }; at(Story.SCREAM + .9f) { out.sound(Sfx.LAMA, 1f, 1.45f) }; at(Story.CRASH) { out.sound(Sfx.CRUNCH, 1f, .701f); out.sound(Sfx.BOOM, .8f); out.buzz(260) }; at(Story.YAY) { out.sound(Sfx.KIDS, .9f, 1.1f) }
        at(Story.FART) { out.sound(Sfx.FART, 1f, 1.301f) }; at(Story.MOTH) { out.sound(Sfx.GUST, .25f, 1.9f) }; at(Story.BEAT) { out.sound(Sfx.GUST, .9f, 1.3f) }; at(Story.GLITTER) { out.sound(Sfx.GLITTER, 1f, 1.001f) }; at(Story.STORM) { out.sound(Sfx.STAGE); out.buzz(120) }; at(Story.STORM + 1.6f) { out.sound(Sfx.THUNDER) }; at(Story.ASK) { out.sound(Sfx.MUSICBOX, .7f, .901f) }
    }
    fun hearPage(n: Int, a: Float, t: Float) {
        fun at(q: Float, f: () -> Unit) { if (a < q && t >= q) f() }
        when (n) { 0 -> at(.5f) { out.sound(Sfx.LAMA, .5f, 1.5f) }; 1 -> { at(.9f) { out.sound(Sfx.LAMA, .8f, .8f) }; at(1.6f) { out.sound(Sfx.CROWD, .5f) } }; 2 -> at(1.1f) { out.sound(Sfx.BONK, 1f, 1.001f); out.buzz(40) }; 3 -> at(.9f) { out.sound(Sfx.TUBA, .6f, .7f) }; 4 -> at(1.1f) { out.sound(Sfx.CRUNCH, .4f, .6f) }; 5 -> at(1.1f) { out.sound(Sfx.BELL, .6f, .6f) }; else -> at(1f) { out.sound(Sfx.LAMA, .4f, .7f) } }
    }
}
