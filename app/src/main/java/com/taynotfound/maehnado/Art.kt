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
import kotlin.math.abs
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
    private val ruler = Paint(Paint.ANTI_ALIAS_FLAG)
    fun width(t: String, size: Float, face: Typeface = sign): Float { ruler.typeface = face; ruler.textSize = size; return ruler.measureText(t) }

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

    /** Weicher Rand: innen durchsichtig, aussen col. */
    fun vignette(c: Canvas, l: Float, t: Float, r: Float, b: Float, col: Int, strength: Float) = radial(c, (l + r) / 2, (t + b) / 2, (r - l) / 2, (b - t) / 2, "v$col", alpha(col, 0f), col, .45f, 1.38f, strength)

    /** Weicher Lichtfleck: innen col, aussen durchsichtig. */
    fun glow(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, col: Int, strength: Float) = radial(c, x, y, rx, ry, "o$col", col, alpha(col, 0f), 0f, 1f, strength)

    private fun radial(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, key: String, a: Int, b: Int, from: Float, size: Float, strength: Float) {
        glow.shader = shaders.getOrPut(key) { RadialGradient(0f, 0f, size, intArrayOf(a, b), floatArrayOf(from, 1f), Shader.TileMode.CLAMP) }
        glow.alpha = (strength.coerceIn(0f, 1f) * 255).toInt()
        c.save(); c.translate(x, y); c.scale(rx, ry); c.drawRect(-1f, -1f, 1f, 1f, glow); c.restore()
    }

    // ------------------------------------------------------------------ Tornado

    /** x/y ist der Fusspunkt, r der Radius am Boden der Wirkung. */
    fun tornado(c: Canvas, x: Float, y: Float, r: Float, t: Float, lean: Float, lookX: Float, lookY: Float, mood: Int) {
        val n = 17
        val edge = min(2f, r * .05f)
        val hgt = r * 3.3f
        val wild = mood == 1
        if (wild) glow(c, x - lean * r * .35f, y - hgt * .55f, r * 3f, hgt * .85f, 0xFFB45CFF.toInt(), .55f + .15f * sin(t * 20f))
        // Staubkranz, hintere Haelfte
        skirt(c, x, y, r, t, false)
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
        Up.OMAS -> { seg(c, 9f, -2f, 13f + 3f * sin(t * 8f), -13f, INK, 4f); round(c, 6f + 5f * sin(t * 8f), -22f, 20f + 5f * sin(t * 8f), -11f, 3f, INK); round(c, 8f + 5f * sin(t * 8f), -20f, 18f + 5f * sin(t * 8f), -13f, 2f, RED)
            round(c, -10f, -3f, 10f, 20f, 7f, INK); round(c, -8f, -1f, 8f, 18f, 6f, 0xFF7E5AA8.toInt()); oval(c, 0f, -20f, 6f, 5.6f, INK); oval(c, 0f, -20f, 4.4f, 4f, 0xFFDCDCE4.toInt()); oval(c, 0f, -9f, 11f, 10.5f, INK); oval(c, 0f, -11f, 9.4f, 8f, 0xFFDCDCE4.toInt()); oval(c, 0f, -7f, 8f, 7.4f, FLESH)
            ovalLine(c, -3.4f, -7.4f, 2.6f, 2.6f, INK, 1.4f); ovalLine(c, 3.4f, -7.4f, 2.6f, 2.6f, INK, 1.4f); seg(c, -2f, -2.4f, 2f, -2.4f, INK, 1.6f) }
        Up.KUEHE -> { round(c, -15f, -14f, 15f, 12f, 11f, INK); round(c, -13f, -12f, 13f, 10f, 9f, WHITE); oval(c, -8f, -7f, 5f, 4.4f, INK); oval(c, -17f, -7f, 5f, 3.4f, INK); oval(c, 17f, -7f, 5f, 3.4f, INK); seg(c, -8f, -14f, -10f, -20f, INK, 3.6f); seg(c, 8f, -14f, 10f, -20f, INK, 3.6f)
            oval(c, 0f, 9f, 13f, 8.6f, INK); oval(c, 0f, 9f, 11f, 6.8f, PINK); oval(c, -4f, 8f, 1.7f, 2.2f, INK); oval(c, 4f, 8f, 1.7f, 2.2f, INK); oval(c, -5f, -3f, 3.2f, 3.6f, WHITE); oval(c, -5f, -3f, 1.7f, 2.2f, INK); oval(c, 6f, -3f, 1.7f, 2.2f, INK) }
        Up.TUBA -> { val b = 1f + .08f * abs(sin(t * 5f)); c.save(); c.scale(b, b); oval(c, 2f, 6f, 14f, 13f, INK); oval(c, 2f, 6f, 11.6f, 10.6f, YELLOW); oval(c, 2f, 6f, 6.6f, 5.6f, INK); oval(c, 2f, 6f, 4.4f, 3.4f, 0xFFF4EFE2.toInt()); seg(c, -8f, 4f, -7f, -13f, INK, 9f); seg(c, -8f, 4f, -7f, -13f, YELLOW, 5.4f); oval(c, -7f, -15f, 12f, 6.4f, INK); oval(c, -7f, -15f, 10f, 4.6f, YELLOW); oval(c, -7f, -15f, 6.6f, 2.6f, INK); seg(c, 14f, 2f, 18f, -8f, INK, 3.6f); c.restore() }
        Up.GROESSE -> tornado(c, 0f, 20f, 11f, t, 0f, .5f, 0f, 0)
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

    /** Ziegentaler: Auszeichnung. on = geprägt, sonst leere Fassung. */
    fun medal(c: Canvas, x: Float, y: Float, rad: Float, on: Boolean) {
        oval(c, x, y, rad + 1.5f, rad + 1.5f, INK)
        if (!on) { oval(c, x, y, rad - 1f, rad - 1f, 0xFF8E9893.toInt()); return }
        oval(c, x, y, rad, rad, 0xFFFFB000.toInt()); oval(c, x, y, rad * .82f, rad * .82f, 0xFFFFDE59.toInt())
        c.save(); c.translate(x, y + rad * .02f); val k = rad / 165f; c.scale(k, k); goatHead(c, .3f); c.restore()
    }

}
