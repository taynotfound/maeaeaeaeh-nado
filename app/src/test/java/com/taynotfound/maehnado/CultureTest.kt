package com.taynotfound.maehnado

import android.graphics.Bitmap
import android.graphics.Canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.taynotfound.maehnado.gl.Builder
import com.taynotfound.maehnado.gl.Ground
import com.taynotfound.maehnado.gl.Model
import com.taynotfound.maehnado.gl.Scene
import com.taynotfound.maehnado.gl.Shoot
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot
import kotlin.math.min
import com.taynotfound.maehnado.gl.block
import com.taynotfound.maehnado.gl.fit
import com.taynotfound.maehnado.gl.house
import com.taynotfound.maehnado.gl.tower

/** Haeuser und Kleidung passen zu Zeit und Gegend. */
class CultureTest : Rig() {
    private val all = World.levels + Dlc.entries.flatMap { it.levels }

    @Test fun jederOrtHatSeineBauweise() {
        for (l in all) { val c = l.culture; assertTrue("${l.city.name}: Epoche ohne eigene Tracht", l.era == null || l.era >= Era.NEWYORK1929 || c >= Culture.STEINZEIT || l.look != null); assertTrue("${l.city.name}: Epoche in der Gegenwart", l.era != null || c < Culture.STEINZEIT || c == Culture.WEIHNACHT || c == Culture.ATLANTIS) }
        for (c in Culture.entries) assertTrue("$c kommt nirgends vor", all.any { it.culture == c })
        for (f in Fit.entries) assertTrue("$f traegt niemand", Culture.entries.any { f in it.fits || f == it.guard })
        fun at(city: String) = all.first { it.city.name == city && it.era == null }.culture
        assertEquals(Culture.MIAMI, at("Miami")); assertEquals(Culture.JAPAN, at("Tokio")); assertEquals(Culture.KOREA, at("Seoul")); assertEquals(Culture.THAI, at("Bangkok")); assertEquals(Culture.RIO, at("Rio de Janeiro"))
    }

    @Test fun haeuserUndKleidungBleibenSchlank() {
        fun check(n: String, max: Int, f: Builder.() -> Unit): Int { val b = Builder().apply(f); assertTrue("$n leer", b.n > 0); assertTrue("$n kaputt", (0 until b.n).all { b.data[it].isFinite() }); val t = b.n / Builder.STRIDE / 3; assertTrue("$n hat $t Dreiecke", t < max); return t }
        val sizes = ArrayList<Pair<String, Int>>()
        for (c in Culture.entries) { assertTrue("$c", c.fits.size in 1..5); for (v in 0..1) sizes += "$c$v" to check("$c Haus $v", 5000) { house(c, v) }; sizes += "$c-Block" to check("$c Block", 8000) { block(c) }; sizes += "$c-Turm" to check("$c Turm", 6000) { tower(c) } }
        for (f in Fit.entries) sizes += "$f" to check("$f", 3000) { fit(f) }
        println("== " + sizes.sortedByDescending { it.second }.take(40).joinToString { "${it.first}=${it.second}" })
    }

    /** Ein Strassenzug und eine Reihe Leute je Bauweise. */
    private fun street(part: Int) {
        val g = gl ?: return; val sc = scene ?: return; g.current()
        val some = Culture.entries.drop(part * 11).take(11); val bw = 640; val bh = 400
        val out = Bitmap.createBitmap(bw * 2, bh * some.size, Bitmap.Config.ARGB_8888)
        for ((row, c) in some.withIndex()) {
            val l = all.first { it.culture == c }; val s = Sim(l, IntArray(Up.entries.size), log, 1); s.things.clear(); s.actors.clear()
            val b = s.blocks.first { it.x > 500f && it.y > 500f }; val x = b.x + 90f; val z = b.y + 60f; s.x = x; s.y = z + 480f
            fun put(k: Kind, px: Float, pz: Float, w: Float, d: Float, h: Float, v: Int) { s.things += Thing(k, x + px, z + pz, w, d, h, v, 1f) }
            put(Kind.HOUSE, -62f, 0f, 60f, 48f, 36f, 0); put(Kind.HOUSE, 12f, 0f, 60f, 48f, 36f, 8); put(Kind.BLOCK, 100f, -8f, 96f, 66f, 74f, 0); if (l.era?.cars != false) put(Kind.TOWER, 194f, -20f, 74f, 60f, 155f, 0)
            val n = c.fits.size; for (k in 0..6) s.actors += Actor(Who.PERSON, x - 48f + k * 16f, z + 60f, if (k < n) k + n * (k * 3 + 2) else k + n * 11)
            if (c.guard != null) s.actors += Actor(Who.WACHE, x + 66f, z + 60f, 2)
            for (view in 0..1) {
                sc.collect(Shoot(s, 1f, 0f, true, 0f, 0f, 0f), bw / bh.toFloat())
                sc.cam.run { if (view == 0) { tx = x + 62f; ty = 52f; tz = z; ex = x + 30f; ey = 120f; ez = z + 290f } else { tx = x + 10f; ty = 18f; tz = z + 60f; ex = x + 4f; ey = 34f; ez = z + 170f }; aspect = bw / bh.toFloat(); update() }
                val p = g.picture(bw, bh) { sc.render(bw, bh) }; out.setPixels(p, 0, bw, view * bw, row * bh, bw, bh)
            }
        }
        File("build/shots").mkdirs(); File("build/shots/101_bauweise_$part.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun strassenzugA() = street(0)
    @Test fun strassenzugB() = street(1)
    @Test fun strassenzugC() = street(2)
    @Test fun strassenzugD() = street(3)
}
