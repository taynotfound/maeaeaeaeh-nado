package com.taynotfound.maehnado

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Farben und Zeichenwerkzeug. Alles ist Vektor, keine Bilddateien. */
class Art(val sign: Typeface, val loud: Typeface) {
    companion object {
        const val INK = 0xFF1D1B26.toInt()
        const val YELLOW = 0xFFFFC91F.toInt()
        const val RED = 0xFFD8222A.toInt()
        const val BLUE = 0xFF0B5AA5.toInt()
        const val BROWN = 0xFF7A4526.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GREEN = 0xFF2E8B63.toInt()
        const val FLESH = 0xFFF0B98D.toInt()
        const val STORM = 0xFF5F7F86.toInt()
        const val PINK = 0xFFFF8FA8.toInt()
        const val TENTACLE = 0xFFB23A6B.toInt()
        const val SHARK = 0xFF7C94A6.toInt()

        fun mix(a: Int, b: Int, t: Float) = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())
        fun alpha(c: Int, a: Float) = (c and 0xFFFFFF) or ((a.coerceIn(0f, 1f) * 255).toInt() shl 24)
    }

    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
    val txt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private val path = Path()

    fun rect(c: Canvas, l: Float, t: Float, r: Float, b: Float, col: Int) { fill.color = col; c.drawRect(l, t, r, b, fill) }
    fun oval(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, col: Int) { fill.color = col; c.drawOval(x - rx, y - ry, x + rx, y + ry, fill) }
    fun ovalLine(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, col: Int, w: Float) { line.color = col; line.strokeWidth = w; c.drawOval(x - rx, y - ry, x + rx, y + ry, line) }
    fun round(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, col: Int) { fill.color = col; c.drawRoundRect(l, t, r, b, rad, rad, fill) }
    fun roundLine(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, col: Int, w: Float) { line.color = col; line.strokeWidth = w; c.drawRoundRect(l, t, r, b, rad, rad, line) }
    fun seg(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, col: Int, w: Float) { line.color = col; line.strokeWidth = w; c.drawLine(x0, y0, x1, y1, line) }
    private fun poly(c: Canvas, col: Int, outline: Float, vararg p: Float) {
        path.rewind(); path.moveTo(p[0], p[1])
        var i = 2
        while (i < p.size) { path.lineTo(p[i], p[i + 1]); i += 2 }
        path.close()
        fill.color = col; c.drawPath(path, fill)
        if (outline > 0) { line.color = INK; line.strokeWidth = outline; c.drawPath(path, line) }
    }

    /** Text, der bei Bedarf schrumpft, bis er in max passt. Liefert die Breite. */
    fun text(c: Canvas, t: String, x: Float, y: Float, size: Float, col: Int, face: Typeface = sign,
             align: Paint.Align = Paint.Align.LEFT, max: Float = 9999f, outline: Float = 0f): Float {
        txt.typeface = face; txt.textAlign = align; txt.textSize = size
        val w = txt.measureText(t)
        if (w > max) txt.textSize = size * max / w
        if (outline > 0) {
            txt.style = Paint.Style.STROKE; txt.strokeWidth = outline; txt.strokeJoin = Paint.Join.ROUND; txt.color = INK
            c.drawText(t, x, y, txt)
            txt.style = Paint.Style.FILL
        }
        txt.color = col
        c.drawText(t, x, y, txt)
        return min(w, max)
    }

    /** Umbruch nach Woertern, liefert die Zeilenzahl. */
    fun para(c: Canvas, t: String, x: Float, y: Float, size: Float, col: Int, max: Float, lead: Float = size * 1.15f, align: Paint.Align = Paint.Align.LEFT): Int {
        txt.typeface = sign; txt.textSize = size
        var cur = ""; var n = 0
        for (w in t.split(' ')) {
            val next = if (cur.isEmpty()) w else "$cur $w"
            if (txt.measureText(next) > max && cur.isNotEmpty()) { text(c, cur, x, y + n++ * lead, size, col, sign, align); cur = w } else cur = next
            txt.textSize = size
        }
        text(c, cur, x, y + n++ * lead, size, col, sign, align)
        return n
    }

    /** Blechschild mit Rand. */
    fun plate(c: Canvas, l: Float, t: Float, r: Float, b: Float, bg: Int, edge: Int, rad: Float = 9f) {
        round(c, l, t + 3f, r, b + 3f, rad, alpha(INK, .35f))
        round(c, l, t, r, b, rad, bg)
        roundLine(c, l + 4f, t + 4f, r - 4f, b - 4f, rad - 3f, edge, 2f)
    }

    // ------------------------------------------------------------------ Licht und Wetter

    private val shaders = HashMap<String, Shader>()
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)

    /** Senkrechter Verlauf ueber drei Farben. */
    fun gradient(c: Canvas, l: Float, r: Float, b: Float, top: Int, mid: Int, low: Int) {
        glow.shader = shaders.getOrPut("g$b,$top,$mid,$low") { LinearGradient(0f, 0f, 0f, b, intArrayOf(top, mid, low), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP) }
        glow.alpha = 255
        c.drawRect(l, 0f, r, b, glow)
    }

    /** Weicher Rand: innen durchsichtig, aussen col. */
    fun vignette(c: Canvas, l: Float, t: Float, r: Float, b: Float, col: Int, strength: Float) = radial(c, (l + r) / 2, (t + b) / 2, (r - l) / 2, (b - t) / 2, "v$col", alpha(col, 0f), col, .45f, 1.38f, strength)

    /** Weicher Lichtfleck: innen col, aussen durchsichtig. */
    fun glow(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, col: Int, strength: Float) = radial(c, x, y, rx, ry, "o$col", col, alpha(col, 0f), 0f, 1f, strength)

    private fun radial(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, key: String, a: Int, b: Int, from: Float, size: Float, strength: Float) {
        glow.shader = shaders.getOrPut(key) { RadialGradient(0f, 0f, size, intArrayOf(a, b), floatArrayOf(from, 1f), Shader.TileMode.CLAMP) }
        glow.alpha = (strength.coerceIn(0f, 1f) * 255).toInt()
        c.save(); c.translate(x, y); c.scale(rx, ry); c.drawRect(-1f, -1f, 1f, 1f, glow); c.restore()
    }

    fun bolt(c: Canvas, x: Float, y0: Float, y1: Float, seed: Int, a: Float) {
        path.rewind(); path.moveTo(x + (seed % 7 - 3) * 14f, y0)
        for (k in 1..7) path.lineTo(x + (if (k == 7) 0f else ((seed * (k * 31 + 7)) % 61 - 30f)), y0 + (y1 - y0) * k / 7f)
        for ((w, col) in arrayOf(17f to alpha(0xFFB48CFF.toInt(), a * .4f), 8f to alpha(0xFFFFF0A8.toInt(), a * .9f), 3.4f to alpha(WHITE, a))) { line.color = col; line.strokeWidth = w; c.drawPath(path, line) }
    }

    /** Schlagschatten: Parallelogramm nach rechts hinten. */
    fun shadow(c: Canvas, x: Float, y: Float, w: Float, d: Float, h: Float) {
        val o = h * .42f; val u = h * .16f
        path.rewind(); path.moveTo(x - w / 2, y + d / 2); path.lineTo(x + w / 2, y + d / 2); path.lineTo(x + w / 2 + o, y + d / 2 - u)
        path.lineTo(x + w / 2 + o, y - d / 2 - u); path.lineTo(x + w / 2, y - d / 2); path.close()
        fill.color = alpha(0xFF1B2740.toInt(), .3f); c.drawPath(path, fill)
    }

    // ------------------------------------------------------------------ Tornado

    /** x/y ist der Fusspunkt, r der Radius am Boden der Wirkung. inside zeichnet kreisendes Zeug zwischen hinten und vorn. */
    fun tornado(c: Canvas, x: Float, y: Float, r: Float, t: Float, lean: Float, lookX: Float, lookY: Float, mood: Int, orbit: Array<Orbiter>?) {
        val n = 17
        val edge = min(2f, r * .05f)
        val hgt = r * 3.3f
        val wild = mood == 1
        if (wild) glow(c, x - lean * r * .35f, y - hgt * .55f, r * 3f, hgt * .85f, 0xFFB45CFF.toInt(), .55f + .15f * sin(t * 20f))
        // Staubkranz, hintere Haelfte
        skirt(c, x, y, r, t, false)
        orbit?.let { orbiters(c, it, x, y, r, t, lean, hgt, false) }
        val dark = if (wild) 0xFF3B2360.toInt() else 0xFF31474F.toInt(); val bright = if (wild) 0xFFB07BE0.toInt() else 0xFFA3C0BA.toInt()
        for (k in 0..n) {
            val u = k / n.toFloat()
            val pulse = 1f + .05f * sin(t * 11f - k * .9f)
            val rx = r * (.24f + 1.16f * u.pow(1.35f)) * pulse
            val ry = rx * .36f
            val cx = x + sin(t * 4.2f + k * .42f) * r * .12f * (.3f + u) - lean * u * r * .8f
            val cy = y - hgt * u
            val base = mix(dark, bright, (k % 3) * .16f + u * .45f)
            oval(c, cx, cy, rx + edge, ry + edge, INK)
            oval(c, cx, cy, rx, ry, mix(base, INK, .28f))
            oval(c, cx - rx * .1f, cy - ry * .04f, rx * .88f, ry * .92f, base)
            oval(c, cx - rx * .34f, cy, rx * .5f, ry * .68f, mix(base, WHITE, .17f))
            line.color = alpha(WHITE, .6f); line.strokeWidth = r * .045f
            rf.set(cx - rx * .86f, cy - ry * .78f, cx + rx * .86f, cy + ry * .78f)
            c.drawArc(rf, (t * 520f + k * 67f) % 360f, 60f, false, line)
            line.color = alpha(INK, .35f); c.drawArc(rf, (t * 430f + k * 101f + 160f) % 360f, 44f, false, line)
            if (k == n) {
                // Schlund oben und Wolkenkragen
                oval(c, cx, cy - ry * .06f, rx * .76f, ry * .66f, INK); oval(c, cx, cy + ry * .1f, rx * .66f, ry * .46f, mix(dark, INK, .45f))
                line.color = alpha(WHITE, .45f); rf.set(cx - rx * .55f, cy - ry * .4f, cx + rx * .55f, cy + ry * .4f); c.drawArc(rf, (t * 700f) % 360f, 110f, false, line)
            }
        }
        skirt(c, x, y, r, t, true)
        // Gesicht
        val fx = x + sin(t * 4.2f + n * .4f) * r * .08f - lean * .52f * r
        val fy = y - hgt * .72f
        val e = r * .27f
        val white = if (wild) 0xFFFFE45C.toInt() else WHITE
        for (side in intArrayOf(-1, 1)) {
            val ex = fx + side * e * 1.05f
            val er = if (side < 0) e else e * .84f
            oval(c, ex, fy, er + 2f, er + 2f, INK); oval(c, ex, fy, er, er, white)
            if (mood == 2) {
                seg(c, ex - er * .5f, fy - er * .5f, ex + er * .5f, fy + er * .5f, INK, r * .06f); seg(c, ex + er * .5f, fy - er * .5f, ex - er * .5f, fy + er * .5f, INK, r * .06f)
            } else oval(c, ex + lookX * er * .4f, fy + lookY * er * .4f, er * (if (wild) .24f else .42f), er * (if (wild) .24f else .42f), INK)
            if (mood == 0) oval(c, ex + lookX * er * .4f - er * .14f, fy + lookY * er * .4f - er * .16f, er * .13f, er * .13f, WHITE)
        }
        if (mood != 2) {
            seg(c, fx - e * 2f, fy - e * 1.5f, fx - e * .4f, fy - e * .95f, INK, r * .1f); seg(c, fx + e * 2f, fy - e * 1.35f, fx + e * .4f, fy - e * .9f, INK, r * .1f)
        }
        val gape = if (wild) 1.5f else 1f
        rf.set(fx - e * .9f * gape, fy + e * .75f, fx + e * .9f * gape, fy + e * (.75f + 1.2f * gape))
        fill.color = INK
        if (mood == 2) c.drawArc(rf, 180f, 180f, true, fill) else {
            c.drawArc(rf, 0f, 180f, true, fill)
            val my = fy + e * (.75f + .6f * gape)
            rect(c, fx - e * .5f, my, fx - e * .1f, my + e * .23f, WHITE); if (wild) { rect(c, fx + e * .1f, my, fx + e * .45f, my + e * .2f, WHITE); oval(c, fx, my + e * .62f, e * .5f, e * .2f, PINK) }
        }
        orbit?.let { orbiters(c, it, x, y, r, t, lean, hgt, true) }
    }

    private fun skirt(c: Canvas, x: Float, y: Float, r: Float, t: Float, front: Boolean) {
        for (k in 0 until 14) {
            val a = t * 5.2f + k * .449f
            if ((sin(a) > 0f) != front) continue
            val p = (t * 1.6f + k * .37f) % 1f
            val d = r * (.55f + .75f * p)
            val q = r * (.12f + .2f * p)
            oval(c, x + cos(a) * d, y + sin(a) * d * .42f - p * r * .2f, q * 1.2f, q, alpha(if (k % 3 == 0) 0xFFCDBFA6.toInt() else 0xFFEDE3CF.toInt(), .72f * (1f - p)))
        }
    }

    /** Kleinkram, der in einer Spirale Richtung Trichter fliegt. */
    fun sucked(c: Canvas, g: Sucked, tx: Float, ty: Float, r: Float, t: Float) {
        val u = g.age; val e = u * u
        val a = u * 5.5f + g.x
        val x = g.x + (tx - g.x) * e + cos(a) * r * .8f * sin(u * PI.toFloat())
        val y = g.y + (ty - r * 2.4f - g.y) * e + sin(a) * r * .3f * sin(u * PI.toFloat())
        c.save(); c.translate(x, y); c.rotate(u * 620f); val k = 1.25f - u * .5f; c.scale(k, k)
        junk(c, g.type, g.color, t); c.restore()
    }

    private fun junk(c: Canvas, type: Junk, col: Int, t: Float) {
        when (type) {
            Junk.PLANK -> { rect(c, -9f, -2.5f, 9f, 2.5f, INK); rect(c, -8f, -1.5f, 8f, 1.5f, col) }
            Junk.ROOF -> poly(c, col, 1.5f, -13f, 5f, 0f, -8f, 13f, 5f)
            Junk.CAR -> carSide(c, col)
            Junk.TREE -> { rect(c, -2f, 0f, 2f, 12f, BROWN); oval(c, 0f, -4f, 9f, 9f, INK); oval(c, 0f, -4f, 7.8f, 7.8f, col) }
            Junk.PERSON -> { c.translate(0f, 10f); body(c, col, 1f, t * 14f, true, false) }
            Junk.KID -> { c.translate(0f, 8f); kidBody(c, col, t * 14f) }
        }
    }

    private fun orbiters(c: Canvas, all: Array<Orbiter>, x: Float, y: Float, r: Float, t: Float, lean: Float, hgt: Float, front: Boolean) {
        for (o in all) {
            if (o.life <= 0f) continue
            val sn = sin(o.ang)
            if ((sn > 0f) != front) continue
            val rx = r * (.5f + 1.05f * o.h.pow(1.35f))
            c.save()
            c.translate(x + cos(o.ang) * rx - lean * o.h * r * .7f, y - hgt * o.h + sn * rx * .36f)
            c.rotate(o.spin)
            val k = min(1f, o.life)
            c.scale(k, k)
            junk(c, o.type, o.color, t)
            c.restore()
        }
    }

    private fun carSide(c: Canvas, col: Int) {
        round(c, -9f, -9f, 8f, 0f, 4f, INK); round(c, -15f, -4f, 15f, 5f, 3f, INK)
        round(c, -13.5f, -3f, 13.5f, 4f, 2f, col); rect(c, -7f, -7.5f, 6f, -3f, 0xFFBFE6F5.toInt())
        oval(c, -8f, 5f, 3.4f, 3.4f, INK); oval(c, 8f, 5f, 3.4f, 3.4f, INK)
    }

    // ------------------------------------------------------------------ Stadt

    fun thing(c: Canvas, th: Thing, theme: Theme, t: Float, carCol: Int, wx: Float, wy: Float) {
        val dx = if (th.hurt > 0f) sin(t * 90f) * 2.2f else 0f
        c.save()
        c.translate(th.x + dx, th.y)
        val l = -th.w / 2; val r = th.w / 2; val f = th.d / 2; val h = th.h
        val dir = if (wx > th.x) 1f else -1f
        if (!th.alive) {
            // In sich zusammensacken: hinter der Bodenkante verschwinden
            c.clipRect(l - 60f, -h - 260f, r + 60f, f + 2f)
            c.translate(0f, (h + th.d) * th.fall * th.fall); c.rotate(dir * th.fall * 11f)
        } else if (th.kind == Kind.TREE || th.hurt > 0f && th.kind >= Kind.HOUSE) {
            // Gummiwelt: alles biegt sich zum Trichter hin
            val pull = if (th.kind == Kind.TREE) (1f - kotlin.math.hypot(wx - th.x, wy - th.y) / 250f).coerceIn(0f, 1f) * .75f else .1f + .05f * sin(t * 40f)
            if (pull > 0f) { c.translate(0f, f); c.skew(-dir * pull, 0f); c.translate(0f, -f) }
        }
        val wall = theme.walls[th.variant % theme.walls.size]; val roof = theme.roofs[th.variant % 3]
        when (th.kind) {
            Kind.BENCH -> { rect(c, l, -7f, r, -4f, BROWN); rect(c, l, -2f, r, 1f, BROWN); rect(c, l + 2, 1f, l + 4, 5f, INK); rect(c, r - 4, 1f, r - 2, 5f, INK) }
            Kind.TREE -> tree(c, theme.tree, th.variant, t)
            Kind.CAR -> car(c, th.w, th.d, carCol)
            Kind.HOUSE -> {
                box(c, l, f, r, h, wall)
                rect(c, l, f - 4f, r, f, mix(wall, INK, .35f))
                rect(c, -8f, f - 18.5f, 7f, f, INK); rect(c, -6.5f, f - 17f, 5.5f, f, theme.roofs[(th.variant / 3) % 3]); oval(c, 3f, f - 8f, 1.2f, 1.2f, YELLOW)
                window(c, l + 7f, f - h + 9f, 11f, 10f); window(c, r - 18f, f - h + 9f, 11f, 10f)
                if (theme == Theme.DESERT || theme == Theme.ICE) {
                    rect(c, l - 2f, -f - h, r + 2f, f - h, INK); rect(c, l, -f - h + 2, r, f - h - 1.5f, if (theme == Theme.ICE) roof else mix(wall, WHITE, .3f))
                } else {
                    // Satteldach: hintere und vordere Flaeche
                    poly(c, mix(roof, INK, .25f), 2f, l - 4, -f - h + 4, r + 4, -f - h + 4, r + 4, -h - 9, l - 4, -h - 9)
                    poly(c, roof, 2f, l - 4, -h - 9, r + 4, -h - 9, r + 5, f - h + 5, l - 5, f - h + 5)
                    for (k in 1..2) { val ry = -h - 9 + (f + 14) * k / 3f; seg(c, l - 2f, ry, r + 2f, ry, alpha(INK, .28f), 1.6f) }
                    seg(c, l - 1f, -h - 6.5f, r + 1f, -h - 6.5f, alpha(WHITE, .4f), 2f)
                    rect(c, l, f - h + 6f, r, f - h + 9f, alpha(INK, .2f))
                    rect(c, r - 18f, -h - 20f, r - 10f, -h - 5f, INK); rect(c, r - 16.5f, -h - 18.5f, r - 11.5f, -h - 6f, wall)
                }
            }
            Kind.BLOCK -> {
                box(c, l, f, r, h, wall)
                grid(c, l, f, th.w, h, 5, max(2, (h / 22).toInt()), th.variant)
                // Ladenzeile mit Markise
                rect(c, l, f - 19f, r, f, mix(wall, INK, .3f))
                rect(c, l + 6f, f - 14f, l + 40f, f - 2f, 0xFFFFE28A.toInt()); rect(c, r - 40f, f - 14f, r - 6f, f - 2f, 0xFFBFE6F5.toInt()); rect(c, -5f, f - 15f, 5f, f, INK)
                for (k in 0 until 8) rect(c, l + k * th.w / 8, f - 22f, l + (k + 1) * th.w / 8, f - 14f, if (k % 2 == 0) WHITE else roof)
                rect(c, l, f - 14f, r, f - 12.6f, INK)
                flatRoof(c, l, r, f, h, roof)
                rect(c, l + 14f, -f - h + 14f, l + 32f, -f - h + 28f, INK); rect(c, l + 15.5f, -f - h + 15.5f, l + 30.5f, -f - h + 24f, 0xFFBFC6C8.toInt())
            }
            Kind.TOWER -> {
                box(c, l, f, r, h, mix(wall, 0xFF6F98A8.toInt(), .45f))
                grid(c, l, f, th.w, h, 4, (h / 17).toInt(), th.variant)
                flatRoof(c, l, r, f, h, roof)
                seg(c, 0f, -h, 0f, -h - 34f, INK, 3f); oval(c, 0f, -h - 35f, 3.4f, 3.4f, if ((t * 2).toInt() % 2 == 0) RED else INK)
            }
            Kind.LANDMARK -> landmark(c, th, theme, t)
        }
        if (th.kind >= Kind.HOUSE && th.hp < th.maxHp * .65f) {
            line.color = INK; line.strokeWidth = 2f
            path.rewind(); path.moveTo(l * .2f, f - h * .95f); path.lineTo(l * .45f, f - h * .7f); path.lineTo(l * .1f, f - h * .5f); path.lineTo(l * .35f, f - h * .2f)
            if (th.hp < th.maxHp * .35f) { path.moveTo(r * .7f, f - h * .9f); path.lineTo(r * .4f, f - h * .6f); path.lineTo(r * .65f, f - h * .35f) }
            c.drawPath(path, line)
        }
        c.restore()
    }

    private fun max(a: Int, b: Int) = if (a > b) a else b
    private fun box(c: Canvas, l: Float, f: Float, r: Float, h: Float, wall: Int) {
        rect(c, l - 1.8f, f - h, r + 1.8f, f + 1.8f, INK); rect(c, l, f - h, r, f, wall)
        rect(c, l, f - h, r, f - h + 7f, alpha(INK, .2f)); rect(c, l + (r - l) * .72f, f - h, r, f, alpha(0xFF1B2740.toInt(), .17f)); rect(c, l, f - h, l + 3.5f, f, alpha(WHITE, .35f))
    }
    private fun flatRoof(c: Canvas, l: Float, r: Float, f: Float, h: Float, col: Int) {
        rect(c, l - 3f, -f - h - 1f, r + 3f, f - h + 2f, INK); rect(c, l - 1f, -f - h + 1f, r + 1f, f - h, col)
        rect(c, l + 5f, -f - h + 7f, r - 5f, f - h - 6f, mix(col, INK, .22f))
    }
    private fun window(c: Canvas, x: Float, y: Float, w: Float, h: Float) { rect(c, x - 1.5f, y - 1.5f, x + w + 1.5f, y + h + 1.5f, INK); rect(c, x, y, x + w, y + h, 0xFFBFE6F5.toInt()) }
    private fun grid(c: Canvas, l: Float, f: Float, w: Float, h: Float, nx: Int, ny: Int, seed: Int) {
        val gx = w / nx; val gy = (h - 8f) / ny
        for (a in 0 until ny) for (b in 0 until nx) {
            val lit = (seed + a * 7 + b * 13) % 4 == 0
            rect(c, l + b * gx + gx * .24f, f - h + 9f + a * gy, l + (b + 1) * gx - gx * .24f, f - h + 9f + a * gy + gy * .58f, if (lit) 0xFFFFE28A.toInt() else 0xFF43525C.toInt())
        }
    }

    private fun tree(c: Canvas, k: Theme.Tree, v: Int, t: Float) {
        val s = .85f + (v % 5) * .09f
        val sw = sin(t * 3f + v) * 1.6f
        c.scale(s, s)
        when (k) {
            Theme.Tree.ROUND -> { rect(c, -3f, -14f, 3f, 4f, INK); rect(c, -1.8f, -14f, 1.8f, 3f, BROWN); oval(c, sw, -23f, 14.5f, 14.5f, INK); oval(c, sw, -23f, 13f, 13f, if (v % 2 == 0) 0xFF5E8C3A.toInt() else 0xFF759F3F.toInt()); oval(c, sw - 4f, -28f, 4f, 3f, alpha(WHITE, .35f)) }
            Theme.Tree.FIR -> { rect(c, -2.5f, -6f, 2.5f, 4f, INK); poly(c, 0xFF3F6B4C.toInt(), 2f, -14f, -4f, sw * .4f, -24f, 14f, -4f); poly(c, 0xFF4E7D59.toInt(), 2f, -10f, -17f, sw, -38f, 10f, -17f) }
            Theme.Tree.PALM -> {
                seg(c, 0f, 3f, 3f + sw, -30f, INK, 6f); seg(c, 0f, 3f, 3f + sw, -30f, 0xFFA8743F.toInt(), 3f)
                for (a in 0 until 6) { val g = a * PI.toFloat() / 3 + .3f; val ex = 3f + sw + cos(g) * 15f; val ey = -30f + sin(g) * 9f + 2f; seg(c, 3f + sw, -31f, ex, ey, INK, 6.5f); seg(c, 3f + sw, -31f, ex, ey, 0xFF4F9148.toInt(), 4f) }
            }
            Theme.Tree.CACTUS -> { for ((w, col) in arrayOf(9f to INK, 6f to 0xFF5B9150.toInt())) { seg(c, 0f, 2f, 0f, -28f, col, w); seg(c, 0f, -12f, -9f, -14f, col, w * .75f); seg(c, -9f, -14f, -9f, -21f, col, w * .75f); seg(c, 0f, -8f, 9f, -11f, col, w * .75f); seg(c, 9f, -11f, 9f, -18f, col, w * .75f) } }
            Theme.Tree.SPIKE -> { poly(c, 0xFFBFE2EE.toInt(), 2f, -10f, 3f, -3f, -27f, 4f, 3f); poly(c, WHITE, 2f, -1f, 4f, 6f, -17f, 12f, 4f) }
        }
    }

    private fun car(c: Canvas, w: Float, d: Float, col: Int) {
        val l = -w / 2; val f = d / 2
        round(c, l - 1.5f, -f - 8f, w / 2 + 1.5f, f + 2f, 6f, INK)
        round(c, l, -f - 6.5f, w / 2, f, 5f, mix(col, INK, .25f)); round(c, l, -f - 6.5f, w / 2, f - 6f, 5f, col)
        if (w > d) { round(c, l + 9f, -f - 4f, w / 2 - 9f, f - 8f, 3f, INK); round(c, l + 13f, -f - 3f, w / 2 - 13f, f - 9f, 2f, col) }
        else { round(c, l + 3f, -f + 3f, w / 2 - 3f, f - 14f, 3f, INK); round(c, l + 4f, -f + 7f, w / 2 - 4f, f - 19f, 2f, col) }
    }

    private fun landmark(c: Canvas, th: Thing, theme: Theme, t: Float) {
        val f = th.d / 2; val h = th.h
        when (th.variant % 4) {
            0 -> { // Fernsehturm
                poly(c, 0xFFD9D4CF.toInt(), 2.5f, -30f, f, -9f, -h * .62f, 9f, -h * .62f, 30f, f)
                rect(c, -5f, -h - 26f, 5f, -h * .6f, INK); rect(c, -3f, -h - 24f, 3f, -h * .6f, RED)
                oval(c, 0f, -h * .68f, 42f, 21f, INK); oval(c, 0f, -h * .68f, 39.5f, 18.5f, theme.roofs[0]); rect(c, -34f, -h * .69f, 34f, -h * .69f + 7f, 0xFFFFE28A.toInt())
            }
            1 -> { // Riesenrad
                seg(c, 0f, -h * .5f, -34f, f, INK, 8f); seg(c, 0f, -h * .5f, 34f, f, INK, 8f)
                ovalLine(c, 0f, -h * .5f, 72f, 72f, INK, 8f); ovalLine(c, 0f, -h * .5f, 72f, 72f, YELLOW, 4f)
                for (k in 0 until 8) {
                    val a = t * .4f + k * PI.toFloat() / 4; val px = cos(a) * 72f; val py = -h * .5f + sin(a) * 72f
                    seg(c, 0f, -h * .5f, px, py, INK, 2f); round(c, px - 10f, py - 1f, px + 10f, py + 15f, 4f, INK); round(c, px - 8.5f, py + .5f, px + 8.5f, py + 13.5f, 3f, if (k % 2 == 0) RED else 0xFFBFE6F5.toInt())
                }
            }
            2 -> { // Kuppelbau
                box(c, -60f, f, 60f, 60f, theme.walls[0])
                for (k in 0 until 7) { rect(c, -54f + k * 16.5f, f - 50f, -46f + k * 16.5f, f, INK); rect(c, -52.5f + k * 16.5f, f - 50f, -47.5f + k * 16.5f, f, WHITE) }
                rf.set(-44f, f - 112f, 44f, f - 14f); fill.color = theme.roofs[1]; c.drawArc(rf, 180f, 180f, true, fill); line.color = INK; line.strokeWidth = 2.5f; c.drawArc(rf, 180f, 180f, true, line)
                poly(c, 0xFFD9D4CF.toInt(), 2.5f, -66f, f - 58f, 66f, f - 58f, 60f, f - 66f, -60f, f - 66f)
                seg(c, 0f, f - 112f, 0f, f - 136f, INK, 3f); poly(c, RED, 1.5f, 0f, f - 136f, 20f + sin(t * 6f) * 3f, f - 131f, 0f, f - 124f)
            }
            else -> { // Die groesste Ziegenstatue der Welt
                box(c, -46f, f, 46f, 34f, 0xFFD9D4CF.toInt())
                text(c, "ZIEGE", 0f, f - 10f, 20f, INK, loud, Paint.Align.CENTER)
                c.save(); c.translate(0f, f - 32f); c.scale(4.6f, 4.6f); goat(c, 1f, 0f, 0f, 0xFFD9A62E.toInt()); c.restore()
            }
        }
    }

    // ------------------------------------------------------------------ Bewohner

    fun person(c: Canvas, a: Actor, shirt: Int, t: Float, penguin: Boolean) {
        c.save(); c.translate(a.x, a.y)
        val icy = a.frozen > 0f
        if (icy) c.translate(sin(t * 70f) * .6f, 0f)
        if (penguin) penguin(c, t * 14f + a.variant, a.panic && !icy) else body(c, shirt, a.face, t * 14f + a.variant, a.panic || icy, icy)
        if (icy) {
            fill.color = 0x70BFE6F5; c.drawRoundRect(-11f, -33f, 11f, 3f, 4f, 4f, fill)
            roundLine(c, -11f, -33f, 11f, 3f, 4f, 0xFFEFFBFF.toInt(), 1.8f); seg(c, -7f, -27f, -7f, -18f, WHITE, 2f)
        }
        c.restore()
    }

    fun body(c: Canvas, shirt: Int, face: Float, step: Float, arms: Boolean, stiff: Boolean) {
        val k = if (stiff) 0f else sin(step) * 3.4f
        seg(c, -2.5f, -8f, -2.5f + k, 0f, INK, 3.4f); seg(c, 2.5f, -8f, 2.5f - k, 0f, INK, 3.4f)
        if (arms) { val w = if (stiff) 0f else sin(step * 1.3f) * 2f; seg(c, -4f, -16f, -9f + w, -25f, INK, 3.4f); seg(c, 4f, -16f, 9f + w, -25f, INK, 3.4f) }
        else { seg(c, -4f, -16f, -7f, -9f, INK, 3.4f); seg(c, 4f, -16f, 7f, -9f, INK, 3.4f) }
        round(c, -6.4f, -19f, 6.4f, -6f, 4f, INK); round(c, -5f, -17.8f, 5f, -7.2f, 3f, shirt)
        oval(c, 0f, -23.5f, 6.6f, 6.6f, INK); oval(c, 0f, -23.5f, 5.3f, 5.3f, FLESH)
        if (arms) { oval(c, -2f, -24.5f, 1.7f, 1.7f, WHITE); oval(c, 2.4f, -24.5f, 1.7f, 1.7f, WHITE); oval(c, -2f, -24.5f, .8f, .8f, INK); oval(c, 2.4f, -24.5f, .8f, .8f, INK); oval(c, .2f, -20.8f, 1.5f, 1.9f, INK) }
        else { oval(c, face * 1f, -24f, .9f, 1.2f, INK); oval(c, face * 3.6f, -24f, .9f, 1.2f, INK) }
    }

    fun kidBody(c: Canvas, shirt: Int, step: Float) {
        val k = sin(step) * 3f
        seg(c, -2f, -6f, -2f + k, 0f, INK, 3f); seg(c, 2f, -6f, 2f - k, 0f, INK, 3f)
        seg(c, -3f, -11f, -8f, -17f - k, INK, 3f); seg(c, 3f, -11f, 8f, -17f + k, INK, 3f)
        round(c, -5f, -13.5f, 5f, -4f, 3f, INK); round(c, -3.8f, -12.4f, 3.8f, -5f, 2f, shirt)
        oval(c, 0f, -18f, 6.6f, 6.4f, INK); oval(c, 0f, -18f, 5.3f, 5.1f, FLESH)
        oval(c, -2f, -18.5f, .9f, 1.2f, INK); oval(c, 2f, -18.5f, .9f, 1.2f, INK)
        fill.color = INK; rf.set(-2.8f, -18.5f, 2.8f, -14f); c.drawArc(rf, 0f, 180f, true, fill)
        // Propellermuetze
        fill.color = RED; rf.set(-5.6f, -25f, 5.6f, -15f); c.drawArc(rf, 180f, 180f, true, fill)
        seg(c, 0f, -25f, 0f, -28f, INK, 1.6f); val p = cos(step * 2f) * 7f; seg(c, -p, -28f, p, -28f, YELLOW, 2.6f)
    }

    private fun penguin(c: Canvas, step: Float, panic: Boolean) {
        c.save(); c.rotate(sin(step) * 8f)
        oval(c, 0f, -11f, 8f, 12f, INK); oval(c, 0f, -9f, 5f, 9f, WHITE)
        val w = if (panic) sin(step) * 6f - 5f else 5f
        seg(c, -7f, -14f, -12f, -14f + w, INK, 3.5f); seg(c, 7f, -14f, 12f, -14f + w, INK, 3.5f)
        oval(c, 0f, -23f, 6f, 6f, INK); oval(c, -2.2f, -24f, 1.6f, 1.6f, WHITE); oval(c, 2.2f, -24f, 1.6f, 1.6f, WHITE)
        poly(c, 0xFFE8832A.toInt(), 0f, -2.5f, -21.5f, 2.5f, -21.5f, 0f, -17.5f)
        c.restore()
    }

    fun goat(c: Canvas, face: Float, laugh: Float, t: Float, coat: Int = 0xFFF6F1E6.toInt()) {
        c.save(); c.scale(face, 1f)
        val ha = if (laugh > 0f) kotlin.math.abs(sin(t * 16f)) else 0f
        for (lx in floatArrayOf(-8f, -4f, 4f, 8f)) seg(c, lx, -8f, lx, 0f, INK, 3f)
        round(c, -12f, -18f - ha, 11f, -6f - ha, 6f, INK); round(c, -10.6f, -16.6f - ha, 9.6f, -7.4f - ha, 5f, coat)
        seg(c, -11f, -15f, -15f, -19f, INK, 3f)
        c.translate(11f, -20f - ha); c.rotate(if (laugh > 0f) -28f + ha * 14f else 4f)
        line.color = INK; line.strokeWidth = 2.8f
        path.rewind(); path.moveTo(0f, -4f); path.quadTo(-2f, -14f, -12f, -11f); c.drawPath(path, line)
        oval(c, 3f, 0f, 8f, 5.6f, INK); oval(c, 3f, 0f, 6.6f, 4.3f, coat)
        if (laugh > 0f) { oval(c, 7f, 3.6f + ha, 3.4f, 2.6f + ha * 1.6f, INK); oval(c, 7f, 4.8f + ha, 1.8f, 1.2f, PINK); seg(c, -.5f, -2f, 1.2f, -.8f, INK, 1.3f); seg(c, 1.2f, -.8f, 3f, -2f, INK, 1.3f) }
        else { oval(c, 1.6f, -1.4f, 1.9f, 1.5f, YELLOW); rect(c, .4f, -1.8f, 2.8f, -1f, INK) }
        seg(c, 6f, 5f, 5f, 10f, INK, 2.4f); seg(c, -4f, 0f, -8f, 3f, INK, 3f)
        c.restore()
    }

    fun truck(c: Canvas, a: Actor, t: Float) {
        c.save(); c.translate(a.x, a.y); c.scale(a.face, 1f)
        val col = if (a.inked > 0f) 0xFF3A3154.toInt() else 0xFFE8832A.toInt()
        oval(c, -12f, 6f, 6f, 6f, INK); oval(c, 14f, 6f, 6f, 6f, INK)
        round(c, -24f, -16f, 24f, 5f, 4f, INK); round(c, -22.5f, -14.5f, 22.5f, 3.5f, 3f, col)
        rect(c, 10f, -12f, 21f, -5f, 0xFFBFE6F5.toInt()); rect(c, -22.5f, -3f, 22.5f, 0f, WHITE)
        rect(c, 2f, -24f, 6f, -14f, INK)
        oval(c, 6f, -30f, 9f, 13f, INK); oval(c, 6f, -30f, 7f, 11f, 0xFFD9D4CF.toInt())
        val on = a.frozen <= 0f && a.inked <= 0f
        for (k in 0..2) { val g = (if (on) t * 22f else 0f) + k * 2.09f; seg(c, 6f, -30f, 6f + cos(g) * 5.5f, -30f + sin(g) * 9.5f, 0xFF2F6E8E.toInt(), 3.2f) }
        if (a.frozen > 0f) { fill.color = 0x70BFE6F5; c.drawRoundRect(-27f, -45f, 27f, 12f, 5f, 5f, fill); roundLine(c, -27f, -45f, 27f, 12f, 5f, WHITE, 2f) }
        c.restore()
    }

    // ------------------------------------------------------------------ Munition

    /** Alle Motive mittig um 0/0, etwa 36 breit. Dienen auch als Symbole im Laden. */
    fun tire(c: Canvas, rot: Float) {
        oval(c, 0f, 0f, 14f, 14f, INK); ovalLine(c, 0f, 0f, 11f, 11f, 0xFF46424F.toInt(), 3f); oval(c, 0f, 0f, 7.4f, 7.4f, 0xFFBFC6C8.toInt()); oval(c, 0f, 0f, 2.2f, 2.2f, INK)
        for (k in 0..4) { val g = rot + k * 1.257f; seg(c, cos(g) * 2f, sin(g) * 2f, cos(g) * 6f, sin(g) * 6f, INK, 1.8f) }
    }

    fun shark(c: Canvas, bite: Float) {
        poly(c, SHARK, 2f, -17f, 0f, -29f, -11f, -25f, 0f, -29f, 9f)
        poly(c, SHARK, 2f, -5f, -8f, -8f, -20f, 6f, -8f)
        oval(c, 0f, 0f, 22f, 10.5f, INK); oval(c, 0f, 0f, 20.2f, 8.8f, SHARK)
        c.save(); c.clipRect(-20f, 2f, 20f, 10f); oval(c, 0f, 0f, 20.2f, 8.8f, 0xFFEFF4F5.toInt()); c.restore()
        val o = 3f + bite * 5f
        poly(c, RED, 1.6f, 6f, 2f, 21f, 2f - o * .4f, 17f, 2f + o)
        for (k in 0..2) poly(c, WHITE, 0f, 8f + k * 4f, 2f, 12f + k * 4f, 1.6f, 10f + k * 4f, 5f)
        oval(c, 11f, -3.4f, 2.6f, 2.6f, WHITE); oval(c, 11.8f, -3f, 1.3f, 1.3f, INK); seg(c, 8f, -7f, 14f, -5f, INK, 1.8f)
    }

    fun squid(c: Canvas, t: Float, reach: Float) {
        for (k in 0 until 8) {
            val a = k * .785f + .39f
            val sl = sin(t * 9f + k * 1.9f)
            val ex = cos(a) * reach; val ey = sin(a) * reach * .6f - (.5f + .5f * sl) * reach * .5f
            path.rewind(); path.moveTo(0f, 0f); path.quadTo(cos(a) * reach * .6f, sin(a) * reach * .3f - reach * .5f * sl, ex, ey)
            line.color = INK; line.strokeWidth = 7f; c.drawPath(path, line); line.color = TENTACLE; line.strokeWidth = 4f; c.drawPath(path, line)
        }
        oval(c, 0f, -11f, 13.5f, 17f, INK); oval(c, 0f, -11f, 11.8f, 15.2f, TENTACLE)
        for (sd in intArrayOf(-1, 1)) { oval(c, sd * 5f, -7f, 4.4f, 4.8f, WHITE); oval(c, sd * 5f + 1f, -6f, 1.9f, 2.2f, INK) }
    }

    fun dixi(c: Canvas) {
        rect(c, -11.5f, -19f, 11.5f, 19f, INK); rect(c, -10f, -17.5f, 10f, 17.5f, 0xFF2F86C0.toInt()); rect(c, -7f, -11f, 7f, 16f, 0xFF63B0DE.toInt())
        poly(c, WHITE, 1.8f, -12f, -17f, -9f, -23f, 9f, -23f, 12f, -17f); rect(c, 3f, 1f, 6f, 4f, RED)
        oval(c, 0f, -5f, 2f, 2f, WHITE); rect(c, -2.4f, -2.5f, 2.4f, 3f, WHITE)
    }

    fun icon(c: Canvas, u: Up, t: Float) = when (u) {
        Up.KINDER -> { c.save(); c.translate(0f, 17f); c.scale(1.3f, 1.3f); kidBody(c, 0xFF6C4A8C.toInt(), t * 6f); c.restore() }
        Up.REIFEN -> { c.save(); c.scale(1.2f, 1.2f); tire(c, t * 3f); c.restore() }
        Up.HAIE -> { c.save(); c.translate(3f, 2f); c.scale(.85f, .85f); shark(c, .5f + .5f * sin(t * 6f)); c.restore() }
        Up.TINTE -> { c.save(); c.translate(0f, 6f); c.scale(.9f, .9f); squid(c, t * .5f, 24f); c.restore() }
        Up.DIXI -> { c.save(); c.translate(0f, 2f); c.scale(.9f, .9f); dixi(c); c.restore() }
        Up.GROESSE -> tornado(c, 0f, 20f, 11f, t, 0f, .5f, 0f, 0, null)
        Up.TEMPO -> { for (k in 0..2) { val w = 9f + k * 4f + sin(t * 4 + k) * 2f; val y = -10f + k * 10f; path.rewind(); path.moveTo(-18f, y); path.lineTo(w - 6f, y); path.quadTo(w + 5f, y - 1f, w, y - 7f); line.color = INK; line.strokeWidth = 6.5f; c.drawPath(path, line); line.color = WHITE; line.strokeWidth = 3f; c.drawPath(path, line) }; Unit }
        Up.PUSTE -> { val b = 1f + .07f * sin(t * 3f); c.save(); c.scale(b, b); seg(c, 0f, -19f, 0f, -4f, INK, 7f); seg(c, 0f, -19f, 0f, -4f, PINK, 4f); for (sd in intArrayOf(-1, 1)) { oval(c, sd * 9f, 4f, 8.6f, 13.5f, INK); oval(c, sd * 9f, 4f, 7f, 12f, PINK); seg(c, sd * 2f, -4f, sd * 9f, 3f, INK, 2f) }; c.restore() }
    }

    // ------------------------------------------------------------------ Endbildschirme

    /** Ziegenkopf in Grossaufnahme, lachend. ha 0..1 oeffnet das Maul. */
    fun goatHead(c: Canvas, ha: Float) {
        for (sd in intArrayOf(-1, 1)) {
            path.rewind(); path.moveTo(sd * 22f, -62f); path.cubicTo(sd * 34f, -120f, sd * 78f, -128f, sd * 92f, -92f); path.cubicTo(sd * 70f, -104f, sd * 52f, -90f, sd * 48f, -52f); path.close()
            fill.color = 0xFFB59A73.toInt(); c.drawPath(path, fill); line.color = INK; line.strokeWidth = 5f; c.drawPath(path, line)
            path.rewind(); path.moveTo(sd * 48f, -40f); path.quadTo(sd * 108f, -46f - ha * 14f, sd * 118f, -14f - ha * 10f); path.quadTo(sd * 80f, -4f, sd * 48f, -16f); path.close()
            fill.color = 0xFFF6F1E6.toInt(); c.drawPath(path, fill); c.drawPath(path, line)
        }
        // Unterkiefer mit Bart
        val j = 16f + ha * 34f
        path.rewind(); path.moveTo(-13f, 70f + j); path.lineTo(0f, 122f + j); path.lineTo(13f, 70f + j); path.close()
        fill.color = 0xFFD9CDB8.toInt(); c.drawPath(path, fill); line.color = INK; line.strokeWidth = 5f; c.drawPath(path, line)
        round(c, -33f, 24f, 33f, 82f + j, 28f, INK); round(c, -28f, 28f, 28f, 77f + j, 24f, 0xFFF6F1E6.toInt())
        round(c, -24f, 30f, 24f, 64f + j, 20f, 0xFF5A1626.toInt()); oval(c, 0f, 58f + j, 15f, 10f, PINK)
        for (k in -1..1) round(c, k * 11f - 5f, 56f + j - 2f, k * 11f + 5f, 67f + j, 2f, WHITE)
        // Schaedel
        path.rewind(); path.moveTo(-54f, -52f); path.cubicTo(-46f, -90f, 46f, -90f, 54f, -52f); path.cubicTo(56f, -10f, 40f, 20f, 38f, 42f); path.cubicTo(34f, 66f, -34f, 66f, -38f, 42f); path.cubicTo(-40f, 20f, -56f, -10f, -54f, -52f); path.close()
        fill.color = 0xFFF6F1E6.toInt(); c.drawPath(path, fill); line.color = INK; line.strokeWidth = 5f; c.drawPath(path, line)
        oval(c, -12f, 44f, 4f, 6f, INK); oval(c, 12f, 44f, 4f, 6f, INK)
        for (sd in intArrayOf(-1, 1)) {
            val sq = 1f - ha * .5f
            oval(c, sd * 29f, -28f, 17f, 14f * sq + 2f, INK); oval(c, sd * 29f, -28f, 13.5f, 11f * sq + 1f, YELLOW); round(c, sd * 29f - 9f, -31f, sd * 29f + 9f, -25f, 2f, INK)
            oval(c, sd * 44f, -4f + ha * 5f, 4f, 7f, 0xFF7CC8EA.toInt())
        }
        // Haarbueschel
        line.color = INK; line.strokeWidth = 5f
        for (k in -1..1) c.drawLine(k * 9f, -78f, k * 14f + 3f, -96f, line)
    }

    /** Abgerissener Tentakel. Haengt vom Stumpf (0/0) nach unten, len lang. */
    fun tentacle(c: Canvas, len: Float, t: Float) {
        val n = 34
        fun px(u: Float) = sin(u * 4.4f + .4f) * len * .13f * (1f + u) + sin(t * 5f + u * 7f) * len * .008f * u
        c.save(); c.clipRect(-len, -len * .02f, len, len * 1.3f)
        for (pass in 0..1) for (k in 0..n) {
            val u = k / n.toFloat()
            val w = len * (.105f - .088f * u) + if (pass == 0) 4f else 0f
            oval(c, px(u), len * u, w, w, if (pass == 0) INK else TENTACLE)
        }
        for (k in 0..n) { val u = k / n.toFloat(); val w = len * (.105f - .088f * u); oval(c, px(u) + w * .38f, len * u, w * .5f, w * .62f, 0xFFE58BA6.toInt()) }
        c.restore()
        var u = .05f
        while (u < .96f) { val w = len * (.105f - .088f * u); val x = px(u) + w * .42f; oval(c, x, len * u, w * .4f, w * .36f, INK); oval(c, x, len * u, w * .31f, w * .27f, 0xFFFFD3DC.toInt()); oval(c, x, len * u, w * .13f, w * .11f, 0xFF7A2347.toInt()); u += .052f - .03f * u }
        // Abrisskante
        val w = len * .105f; val x0 = px(0f)
        path.rewind(); path.moveTo(x0 - w - 3f, 2f)
        for (k in 0..8) path.lineTo(x0 - w + w * 2 * k / 8f, if (k % 2 == 0) -w * .75f else -w * .15f)
        path.lineTo(x0 + w + 3f, 2f); path.close()
        fill.color = 0xFF8E1F3C.toInt(); c.drawPath(path, fill); line.color = INK; line.strokeWidth = 4f; c.drawPath(path, line)
        oval(c, x0, 0f, w * .8f, w * .34f, 0xFF8E1F3C.toInt()); oval(c, x0, -1f, w * .3f, w * .16f, 0xFFF3E6D0.toInt())
    }

    /** Ziegentaler: Auszeichnung. on = geprägt, sonst leere Fassung. */
    fun medal(c: Canvas, x: Float, y: Float, rad: Float, on: Boolean) {
        oval(c, x, y, rad + 1.5f, rad + 1.5f, INK)
        if (!on) { oval(c, x, y, rad - 1f, rad - 1f, 0xFF8E9893.toInt()); return }
        oval(c, x, y, rad, rad, 0xFFFFB000.toInt()); oval(c, x, y, rad * .82f, rad * .82f, 0xFFFFDE59.toInt())
        c.save(); c.translate(x, y + rad * .02f); val k = rad / 165f; c.scale(k, k); goatHead(c, .3f); c.restore()
    }

    fun fly(c: Canvas, x: Float, y: Float, rot: Float, sitting: Boolean, t: Float) {
        c.save(); c.translate(x, y); c.rotate(rot); c.scale(2.3f, 2.3f)
        for (sd in intArrayOf(-1, 1)) for (k in -1..1) seg(c, sd * 3f, k * 3f, sd * 9f, k * 5f + (if (sitting) sin(t * 18f + k) else 0f), INK, 1.2f)
        val f = if (sitting) 18f else 58f + sin(t * 190f) * 24f
        for (sd in intArrayOf(-1, 1)) { c.save(); c.rotate(sd * f); fill.color = 0xA8DFF3FA.toInt(); c.drawOval(-3.4f, 0f, 3.4f, 14f, fill); line.color = INK; line.strokeWidth = .8f; c.drawOval(-3.4f, 0f, 3.4f, 14f, line); c.restore() }
        oval(c, 0f, 3f, 4f, 6f, INK); oval(c, 0f, 4f, 2.4f, 3.6f, 0xFF2E6B57.toInt()); oval(c, 0f, -4.4f, 3.6f, 3f, INK); oval(c, -2.4f, -5.4f, 2f, 2f, RED); oval(c, 2.4f, -5.4f, 2f, 2f, RED)
        c.restore()
    }
}
