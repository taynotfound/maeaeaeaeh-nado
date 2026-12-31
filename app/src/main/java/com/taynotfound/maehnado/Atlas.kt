package com.taynotfound.maehnado

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.taynotfound.maehnado.Art.Companion.INK
import com.taynotfound.maehnado.Art.Companion.RED
import com.taynotfound.maehnado.Art.Companion.WHITE
import com.taynotfound.maehnado.Art.Companion.YELLOW
import com.taynotfound.maehnado.Art.Companion.alpha
import com.taynotfound.maehnado.Art.Companion.mix
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Die gezeichnete Weltkarte. Papier, Farben und Bewohner richten sich nach dem Zeitalter der Reise. */
class Atlas(private val art: Art) {
    /** Kartenpapier. land, coast, sea, deep, ink. */
    private class Paper(val land: Int, val coast: Int, val sea: Int, val deep: Int, val ink: Int, val old: Boolean)
    private val path = Path()
    private var l = 0f; private var t = 0f; private var w = 400f; private var h = 300f
    fun frame(l: Float, t: Float, w: Float, h: Float) { this.l = l; this.t = t; this.w = w; this.h = h }

    private fun x(lon: Float) = l + (lon + 172f) / 356f * w
    private fun y(lat: Float) = t + (80f - lat) / 152f * h

    private fun paper(trip: Trip): Paper = when {
        trip.realm == World.WEIHNACHT -> Paper(0xFFF4FAFC.toInt(), 0xFFB8D4E0.toInt(), 0xFF7FB0CC.toInt(), 0xFF4F86A8.toInt(), INK, false)
        trip.realm == World.VELTHAR -> Paper(0xFF7A6AB0.toInt(), 0xFF35C4B8.toInt(), 0xFF1E1840.toInt(), 0xFF120E2A.toInt(), WHITE, false)
        trip.era == Era.NEOBOTTROP -> Paper(0xFF2A3F7A.toInt(), 0xFF7FE8FF.toInt(), 0xFF0E1A3A.toInt(), 0xFF081028.toInt(), 0xFF7FE8FF.toInt(), false)
        trip.era != null && trip.era < Era.LONDON1888 -> Paper(0xFFE2C48A.toInt(), 0xFF8A6238.toInt(), 0xFFF0E0B8.toInt(), 0xFFDCC592.toInt(), 0xFF5A3A24.toInt(), true)
        trip.era == Era.LONDON1888 || trip.era == Era.NEWYORK1929 -> Paper(0xFFD8CBA8.toInt(), 0xFF6A5A48.toInt(), 0xFFB8CCC8.toInt(), 0xFF94B0B0.toInt(), 0xFF3A2F2A.toInt(), true)
        else -> Paper(0xFFA9C87A.toInt(), 0xFFF4EBD0.toInt(), 0xFF6FB4CE.toInt(), 0xFF4A8FB0.toInt(), INK, false)
    }

    private fun shape(c: Canvas, p: Paper, col: Int, edge: Int, pts: FloatArray, map: Boolean = true) {
        val n = pts.size / 2; 
        fun px(i: Int): Float { val v = pts[i % n * 2]; return if (map) x(v) else v }
        fun py(i: Int): Float { val v = pts[i % n * 2 + 1]; return if (map) y(v) else v }
        path.rewind(); path.moveTo((px(0) + px(n - 1)) / 2, (py(0) + py(n - 1)) / 2)
        for (i in 0 until n) path.quadTo(px(i), py(i), (px(i) + px(i + 1)) / 2, (py(i) + py(i + 1)) / 2)
        path.close(); art.line.color = alpha(p.deep, .55f); art.line.strokeWidth = 11f; c.drawPath(path, art.line)
        art.line.color = edge; art.line.strokeWidth = 5f; c.drawPath(path, art.line); art.fill.color = col; c.drawPath(path, art.fill)
        art.line.color = alpha(INK, .55f); art.line.strokeWidth = 1.3f; c.drawPath(path, art.line)
    }

    fun draw(c: Canvas, trip: Trip, time: Float, x0: Float, x1: Float) {
        val p = paper(trip); art.rect(c, x0, t - 4f, x1, t + h + 4f, p.sea)
        // Gradnetz und Wellen
        for (k in 0..8) { val gx = x0 + (x1 - x0) * k / 8f; art.seg(c, gx, t, gx, t + h, alpha(p.ink, .09f), 1f) }; for (k in 0..6) { val gy = t + h * k / 6f; art.seg(c, x0, gy, x1, gy, alpha(p.ink, .09f), 1f) }
        for (k in 0 until 26) { val a = (k * 137.5f + time * 5f) % (x1 - x0) + x0; val b = t + (k * 61.8f) % h; art.line.color = alpha(p.deep, .8f); art.line.strokeWidth = 1.6f; path.rewind(); path.moveTo(a, b); path.quadTo(a + 4f, b - 4f, a + 8f, b); path.quadTo(a + 12f, b - 4f, a + 16f, b); c.drawPath(path, art.line) }
        if (trip.realm >= 0) realm(c, p, trip, time) else world(c, p, trip, time)
    }

    private fun world(c: Canvas, p: Paper, trip: Trip, time: Float) {
        for (q in LANDS) shape(c, p, p.land, p.coast, q)
        // Berge, Wald und Sand als kleine Zeichen
        for (k in PEAKS.indices step 2) { val a = x(PEAKS[k]); val b = y(PEAKS[k + 1]); for (q in 0..1) { path.rewind(); path.moveTo(a - 6f + q * 7f, b + 5f); path.lineTo(a + q * 7f, b - 6f + q * 2f); path.lineTo(a + 6f + q * 7f, b + 5f); path.close(); art.fill.color = mix(p.land, INK, .38f); c.drawPath(path, art.fill) } }
        for (k in WOODS.indices step 2) for (q in 0..2) { val a = x(WOODS[k]) + q * 5f; val b = y(WOODS[k + 1]) + q % 2 * 4f; art.oval(c, a, b, 3.4f, 4.2f, mix(p.land, 0xFF2E7A4A.toInt(), .55f)) }
        // Suedpol, Hoelle, Mond, Schlaraffenland
        shape(c, p, mix(WHITE, p.land, .12f), p.coast, floatArrayOf(-150f, -72f, -100f, -64f, -50f, -67f, 0f, -63f, 60f, -65f, 110f, -63f, 160f, -67f, 172f, -74f, 100f, -78f, -60f, -79f))
        val hx = x(-140f); val hy = y(-42f); art.oval(c, hx, hy, 25f, 17f, INK); for (k in 0..2) art.oval(c, hx, hy, 22f - k * 6f, 14f - k * 4f, intArrayOf(0xFF8A1E1E.toInt(), 0xFFE0481E.toInt(), YELLOW)[k]); for (k in 0..4) { val u = (time * .5f + k * .2f) % 1f; art.oval(c, hx - 14f + k * 7f, hy - u * 24f, 2.4f * (1f - u) + .6f, 2.4f * (1f - u) + .6f, alpha(0xFFFF7A2E.toInt(), 1f - u)) }
        val sx = x(-18f); val sy = y(-46f); art.oval(c, sx, sy, 23f, 14f, INK); art.oval(c, sx, sy, 21f, 12f, 0xFFFBD3DE.toInt()); art.oval(c, sx - 6f, sy - 5f, 7f, 8f, 0xFFE8455A.toInt()); art.oval(c, sx - 6f, sy - 5f, 4f, 5f, WHITE); art.seg(c, sx + 7f, sy + 4f, sx + 7f, sy - 10f, 0xFFE8455A.toInt(), 3f)
        val mx = x(158f); val my = y(66f) - h * .06f; art.oval(c, mx, my, 20f, 20f, INK); art.oval(c, mx, my, 18f, 18f, 0xFFF4F0DC.toInt()); for (k in 0..3) art.oval(c, mx - 8f + k * 5.5f, my - 6f + k * 71 % 13, 3f, 2.6f, 0xFFD0CBB8.toInt())
        // Die drei Kontinente, die auf keiner anderen Karte stehen
        isle(c, p, World.ATLANTIS, 0xFFF6C9C0.toInt(), time); isle(c, p, World.WEIHNACHT, WHITE, time); isle(c, p, World.VELTHAR, 0xFF7A6AB0.toInt(), time)
        life(c, p, trip, time)
    }
    private fun isle(c: Canvas, p: Paper, n: Int, col: Int, time: Float) {
        val (a, b) = where(n); val bob = if (n == World.VELTHAR) sin(time) * 2.5f else 0f
        shape(c, p, col, p.coast, floatArrayOf(a - 24f, b + bob, a - 12f, b - 13f + bob, a + 8f, b - 11f + bob, a + 25f, b - 2f + bob, a + 14f, b + 12f + bob, a - 10f, b + 12f + bob), false)
        when (n) { World.ATLANTIS -> for (k in 0..2) { art.rect(c, a - 9f + k * 8f, b - 8f, a - 6f + k * 8f, b + 4f, 0xFFE8708A.toInt()) }
            World.WEIHNACHT -> { path.rewind(); path.moveTo(a, b - 14f); path.lineTo(a + 9f, b + 5f); path.lineTo(a - 9f, b + 5f); path.close(); art.fill.color = 0xFF2E7A4A.toInt(); c.drawPath(path, art.fill); art.oval(c, a, b - 14f, 2.6f, 2.6f, YELLOW) }
            else -> { path.rewind(); path.moveTo(a - 2f, b - 15f + bob); path.lineTo(a + 6f, b + bob); path.lineTo(a - 2f, b + 8f + bob); path.lineTo(a - 9f, b + bob); path.close(); art.fill.color = 0xFF35C4B8.toInt(); c.drawPath(path, art.fill) } }
    }
    /** Mitte eines Kontinents abseits der Weltkarte. */
    fun where(n: Int) = when (n) { World.ATLANTIS -> x(-38f) to y(26f); World.WEIHNACHT -> x(-4f) to y(75f); else -> x(76f) to y(-32f) }

    /** Schiffe, Ungeheuer, Flieger: Die Welt macht weiter. */
    private fun life(c: Canvas, p: Paper, trip: Trip, time: Float) {
        for (k in 0..2) {
            val u = (time * .012f + k * .37f) % 1f; val a = x(-168f + 340f * u); val b = y(floatArrayOf(-24f, 44f, -54f)[k]) + sin(time * 1.4f + k) * 2f
            if (p.old) { art.seg(c, a - 7f, b, a + 7f, b, INK, 4f); art.seg(c, a, b, a, b - 13f, INK, 1.6f); path.rewind(); path.moveTo(a + 1f, b - 13f); path.lineTo(a + 9f, b - 4f); path.lineTo(a + 1f, b - 3f); path.close(); art.fill.color = if (k == 1) RED else WHITE; c.drawPath(path, art.fill) }
            else { art.seg(c, a - 8f, b - 12f, a + 8f, b - 12f, WHITE, 4f); art.seg(c, a, b - 12f, a - 5f, b - 5f, WHITE, 3f); art.seg(c, a, b - 12f, a - 5f, b - 19f, WHITE, 3f); art.seg(c, a - 26f, b - 12f, a - 11f, b - 12f, alpha(WHITE, .45f), 1.6f) }
        }
        val s = (sin(time * .5f) * 3f); val a = x(-112f); val b = y(-14f); for (k in 0..2) { art.line.color = if (p.old) 0xFF6A8A5A.toInt() else 0xFF2F6A5A.toInt(); art.line.strokeWidth = 6f - k; path.rewind(); path.moveTo(a + k * 14f - 7f, b + 4f); path.quadTo(a + k * 14f, b - 16f + s + k * 3f, a + k * 14f + 7f, b + 4f); c.drawPath(path, art.line) }
        art.oval(c, a - 11f, b - 8f - s, 6f, 5f, if (p.old) 0xFF6A8A5A.toInt() else 0xFF2F6A5A.toInt()); art.oval(c, a - 13f, b - 9f - s, 1.8f, 1.8f, WHITE)
        art.text(c, if (p.old) "Hier Ungeheuer" else "Hier nur Plastik", a + 6f, b + 17f, 12f, p.ink, align = Paint.Align.CENTER)
    }

    private fun realm(c: Canvas, p: Paper, trip: Trip, time: Float) {
        val a = l + w / 2; val b = t + h * .52f; val pts = FloatArray(28); for (k in 0..13) { val q = k * .4488f; val z = .86f + .14f * sin(k * 2.3f + trip.realm); pts[k * 2] = a + cos(q) * w * .46f * z; pts[k * 2 + 1] = b + sin(q) * h * .4f * z }
        shape(c, p, if (trip.realm == World.ATLANTIS) 0xFFF6D8B8.toInt() else p.land, p.coast, pts, false)
        for (k in 0 until 16) {
            val q = k * 2.4f; val d = .2f + .055f * (k % 11); val e = a + cos(q) * w * d * .72f; val f = b + sin(q) * h * d * .6f
            when (trip.realm) {
                World.ATLANTIS -> { if (k % 2 == 0) { for (i in 0..2) art.rect(c, e - 8f + i * 7f, f - 14f, e - 5f + i * 7f, f, 0xFFE8708A.toInt()); art.rect(c, e - 10f, f - 17f, e + 11f, f - 14f, WHITE) } else { val u = (time * .4f + k * .13f) % 1f; art.ovalLine(c, e, f - u * 34f, 3f + k % 3, 3f + k % 3, alpha(WHITE, 1f - u), 1.8f) } }
                World.WEIHNACHT -> { for (i in 0..2) { path.rewind(); val g = f - i * 7f; path.moveTo(e, g - 12f); path.lineTo(e + 10f - i * 2f, g); path.lineTo(e - 10f + i * 2f, g); path.close(); art.fill.color = if (k % 3 == 0) 0xFF3A8A58.toInt() else 0xFF2E7A4A.toInt(); c.drawPath(path, art.fill) }; art.oval(c, e, f - 27f, 2.6f, 2.6f, if ((time * 2f + k).toInt() % 2 == 0) YELLOW else RED) }
                else -> { val z = 8f + k % 4 * 3f; val o = sin(time + k) * 2f; path.rewind(); path.moveTo(e, f - z * 1.8f + o); path.lineTo(e + z * .5f, f - z * .4f + o); path.lineTo(e, f + z * .3f + o); path.lineTo(e - z * .5f, f - z * .4f + o); path.close(); art.fill.color = longArrayOf(0xFF35C4B8, 0xFFE86AB0, 0xFFF2BE3A)[k % 3].toInt(); c.drawPath(path, art.fill) }
            }
        }
        if (trip.realm == World.WEIHNACHT) for (k in 0 until 24) art.oval(c, l + (k * 53f + sin(time + k) * 12f) % w, t + (k * 37f + time * 22f) % h, 1.9f, 1.9f, WHITE)
        if (trip.realm == World.VELTHAR) for (k in 0 until 26) art.oval(c, l + (k * 97.3f) % w, t + (k * 53.9f) % h, 1.3f, 1.3f, alpha(WHITE, .3f + .6f * abs(sin(time + k * 1.7f))))
    }

    private var pinsOf: Trip? = null; private var pinW = 0f; private var pinH = 0f; private var pinT = 0f; private var pins = FloatArray(0)
    /** Lage aller Orte einer Reise als x, y, x, y. Nachbarn ruecken auseinander, damit jeder Daumen trifft. */
    fun pins(trip: Trip): FloatArray {
        if (pinsOf === trip && pinW == w && pinH == h && pinT == t) return pins
        val n = trip.levels.size; val o = FloatArray(n * 2)
        trip.levels.forEachIndexed { k, q ->
            if (trip.realm >= 0) { val a = -2.5f + k * 1.05f; o[k * 2] = l + w / 2 + (if (k == n - 1) 0f else cos(a) * w * .3f); o[k * 2 + 1] = t + h * .52f + (if (k == n - 1) 0f else sin(a) * h * .26f) }
            else { val on = World.continents.indexOf(q.continent); val s = SPOTS[q.city.name]
                val (a, b) = when { s != null -> x(s.first) to y(s.second); on == 6 -> x(-60f + q.nr % 3 * 60f) to y(-69f); on == 8 -> x(158f) to y(66f) - h * .06f; on == 9 -> x(-140f) to y(-42f); on == 10 -> x(-18f) to y(-46f); else -> where(on) }
                o[k * 2] = a; o[k * 2 + 1] = b }
        }
        repeat(60) { for (i in 0 until n) for (k in 0 until i) { val dx = o[i * 2] - o[k * 2]; val dy = o[i * 2 + 1] - o[k * 2 + 1]; val d = hypot(dx, dy); if (d < 37f) { val a = if (d < 1f) i * 2.4f else kotlin.math.atan2(dy, dx); val m = (37f - d) / 2 + .1f; o[i * 2] += cos(a) * m; o[i * 2 + 1] += sin(a) * m; o[k * 2] -= cos(a) * m; o[k * 2 + 1] -= sin(a) * m } }
            for (i in 0 until n) { o[i * 2] = o[i * 2].coerceIn(l + 20f, l + w - 20f); o[i * 2 + 1] = o[i * 2 + 1].coerceIn(t + 34f, t + max(40f, h - 12f)) } }
        pinsOf = trip; pinW = w; pinH = h; pinT = t; pins = o; return o
    }

    /** Stecknadel. state: 0 zu, 1 offen, 2 verweht. */
    fun pin(c: Canvas, x: Float, y: Float, nr: Int, state: Int, chosen: Boolean, ruin: Float, time: Float) {
        val z = if (chosen) 15f else 12f; val b = y - z - 8f
        if (chosen) art.ovalLine(c, x, y, 11f + 5f * abs(sin(time * 3f)), 5f + 2.4f * abs(sin(time * 3f)), alpha(YELLOW, .9f), 3f)
        art.oval(c, x, y, 6f, 3f, alpha(INK, .4f)); art.seg(c, x, y, x, b, INK, 5f)
        art.oval(c, x, b, z + 2.5f, z + 2.5f, INK); art.oval(c, x, b, z, z, if (state == 0) 0xFF9AA0A4.toInt() else if (state == 1) YELLOW else 0xFF8D4FD0.toInt())
        art.text(c, "$nr", x, b + z * .42f, z * 1.25f, if (state == 2) WHITE else INK, align = Paint.Align.CENTER)
        if (ruin > .05f) for (k in 0..2) { val u = (time * .35f + k * .33f + nr * .1f) % 1f; art.oval(c, x + 13f + sin(u * 6f + k) * 3f, y - 2f - u * 24f, 2.5f + u * 5f, 2.5f + u * 5f, alpha(0xFF4A4450.toInt(), (1f - u) * .6f * (.4f + ruin))) }
    }

    private companion object {
        val LANDS = listOf(
            floatArrayOf(-166f, 66f, -156f, 71f, -125f, 70f, -95f, 72f, -80f, 73f, -62f, 60f, -56f, 52f, -66f, 45f, -75f, 38f, -81f, 31f, -80f, 24f, -84f, 30f, -97f, 27f, -96f, 19f, -88f, 21f, -83f, 11f, -78f, 7f, -92f, 14f, -105f, 20f, -112f, 28f, -122f, 37f, -124f, 47f, -135f, 58f, -152f, 60f, -164f, 56f),
            floatArrayOf(-56f, 78f, -22f, 78f, -22f, 70f, -43f, 60f, -53f, 68f),
            floatArrayOf(-79f, 8f, -72f, 12f, -60f, 9f, -50f, 1f, -35f, -6f, -39f, -18f, -48f, -27f, -57f, -37f, -65f, -45f, -68f, -55f, -74f, -50f, -72f, -30f, -71f, -18f, -81f, -5f),
            floatArrayOf(-8f, 35f, 10f, 37f, 20f, 32f, 32f, 31f, 37f, 20f, 43f, 12f, 52f, 11f, 41f, -3f, 40f, -15f, 35f, -24f, 27f, -34f, 18f, -35f, 12f, -17f, 9f, -1f, 8f, 5f, -8f, 5f, -17f, 14f, -16f, 25f),
            floatArrayOf(-10f, 37f, -9f, 44f, -1f, 45f, -5f, 49f, 4f, 52f, 9f, 56f, 5f, 60f, 13f, 67f, 25f, 71f, 42f, 67f, 60f, 69f, 75f, 73f, 105f, 77f, 140f, 73f, 178f, 68f, 170f, 60f, 160f, 53f, 155f, 60f, 142f, 57f, 140f, 50f, 130f, 43f, 127f, 35f, 121f, 38f, 121f, 29f, 110f, 21f, 108f, 11f, 103f, 10f, 104f, 1f, 99f, 9f, 94f, 17f, 88f, 22f, 80f, 14f, 77f, 7f, 73f, 18f, 67f, 25f, 57f, 26f, 58f, 19f, 44f, 12f, 35f, 28f, 36f, 36f, 27f, 37f, 22f, 37f, 20f, 41f, 13f, 45f, 18f, 40f, 15f, 38f, 9f, 44f, 3f, 42f, -1f, 37f),
            floatArrayOf(-7f, 50f, 2f, 52f, -2f, 59f, -8f, 57f), floatArrayOf(130f, 31f, 141f, 35f, 145f, 44f, 136f, 38f), floatArrayOf(95f, 5f, 106f, -8f, 122f, -9f, 119f, 4f, 108f, 0f),
            floatArrayOf(114f, -22f, 122f, -17f, 131f, -11f, 136f, -12f, 139f, -17f, 142f, -10f, 146f, -19f, 153f, -27f, 150f, -38f, 140f, -38f, 130f, -32f, 116f, -35f), floatArrayOf(172f, -34f, 179f, -38f, 171f, -47f, 166f, -45f), floatArrayOf(44f, -13f, 50f, -16f, 46f, -26f, 43f, -22f))
        val PEAKS = floatArrayOf(-115f, 50f, -110f, 40f, -72f, -14f, -70f, -34f, 10f, 47f, 78f, 34f, 88f, 30f, 98f, 34f, 38f, 8f, 60f, 60f)
        val WOODS = floatArrayOf(-100f, 56f, -86f, 46f, -62f, -4f, -56f, -12f, 20f, 0f, 26f, -6f, 40f, 60f, 100f, 62f, 120f, 58f, 28f, 54f, 104f, 16f, 144f, -34f)
        private infix fun Int.o(b: Int) = toFloat() to b.toFloat()
        /** Laenge und Breite, grob. Fuer eine Karte mit Ungeheuern reicht es. */
        val SPOTS: Map<String, Pair<Float, Float>> = mapOf(
            "Bottrop" to (7 o 52), "Wanne-Eickel" to (8 o 51), "Gelsenkirchen" to (7 o 51), "Garmisch" to (11 o 47), "Innsbruck" to (12 o 47), "Zermatt" to (8 o 46), "Dodge City" to (-100 o 38), "Wichita" to (-97 o 38), "Omaha" to (-96 o 41), "Boston" to (-71 o 42), "New York" to (-74 o 41), "Miami" to (-80 o 26),
            "Cusco" to (-72 o -13), "Quito" to (-78 o 0), "La Paz" to (-68 o -16), "Montevideo" to (-56 o -34), "Buenos Aires" to (-59 o -34), "Rio de Janeiro" to (-43 o -23), "Assuan" to (33 o 24), "Luxor" to (33 o 26), "Kairo" to (31 o 30), "Knysna" to (23 o -34), "Stellenbosch" to (19 o -33), "Kapstadt" to (18 o -34),
            "Mumbai" to (73 o 19), "Bangkok" to (100 o 14), "Ho-Chi-Minh-Stadt" to (107 o 11), "Osaka" to (135 o 35), "Seoul" to (127 o 38), "Tokio" to (140 o 36), "Coober Pedy" to (135 o -29), "Broken Hill" to (141 o -32), "Alice Springs" to (134 o -24), "Apia" to (170 o -10), "Suva" to (172 o -18), "Auckland" to (175 o -37),
            "Savannenhausen" to (36 o -3), "Mammutkirchen" to (100 o 62), "Beutelhausen" to (142 o -26), "Faultierfurt" to (-60 o -20), "Landbrücke-Ost" to (-158 o 66), "Ur" to (46 o 31), "Kanuhafen" to (160 o -10), "Caral" to (-77 o -11), "La Venta" to (-94 o 18), "Stonehenge" to (-2 o 51), "Meroe" to (34 o 17), "Persepolis" to (53 o 30), "Tonga" to (174 o -21), "Chavín" to (-77 o -9), "Monte Albán" to (-97 o 17),
            "Alexandria" to (30 o 31), "Xi'an" to (109 o 34), "Samoa" to (170 o -13), "Nazca" to (-75 o -15), "Teotihuacan" to (-99 o 20), "Aksum" to (39 o 14), "Angkor" to (104 o 13), "Rapa Nui" to (-109 o -27), "Tiwanaku" to (-68 o -17), "Vinland" to (-56 o 52), "Groß-Simbabwe" to (31 o -20), "Kyoto" to (136 o 35), "Aotearoa" to (174 o -40), "Chan Chan" to (-79 o -8), "Chichén Itzá" to (-89 o 21),
            "Timbuktu" to (-3 o 17), "Ayutthaya" to (101 o 14), "Nan Madol" to (158 o 7), "Tahiti" to (-149 o -17), "Ballarat" to (144 o -37), "Mendoza" to (-69 o -33), "Peking" to (116 o 40), "Valparaíso" to (-72 o -33), "Paris" to (2 o 48), "Sydney" to (151 o -34), "Neu-Kairo" to (31 o 30), "Mega-Tokio" to (140 o 36), "Auckland-Orbit" to (175 o -37), "Rio Plus" to (-43 o -23), "New New York" to (-74 o 41),
            "Höhlenhausen" to (3 o 45), "Theben" to (33 o 26), "Athen" to (24 o 38), "Rom" to (12 o 42), "Haithabu" to (10 o 55), "Köln" to (7 o 51), "Tenochtitlan" to (-99 o 19), "London" to (0 o 52), "Berlin" to (13 o 52), "Neo-Bottrop" to (7 o 52))
    }
}
