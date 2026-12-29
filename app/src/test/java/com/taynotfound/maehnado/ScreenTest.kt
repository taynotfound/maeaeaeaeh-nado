package com.taynotfound.maehnado

import android.graphics.Bitmap
import android.graphics.Canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot

/** Bedient das echte Spiel per Fingertipp und legt Bilder unter build/shots ab. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ScreenTest {
    private class Mem : Store {
        override var coins = 0; override var unlocked = 0; override var sound = true; override var vibration = true
        val lv = IntArray(Up.entries.size)
        override fun level(u: Up) = lv[u.ordinal]
        override fun setLevel(u: Up, l: Int) { lv[u.ordinal] = l }
    }

    private class Log : Speaker {
        val heard = ArrayList<Sfx>()
        override fun sound(s: Sfx, vol: Float) { heard += s }
        override fun buzz(ms: Long) {}
        override fun stop(s: Sfx) {}
        override fun mood(m: Int) {}
        override fun applySettings() {}
    }

    private val w = 720; private val h = 1560
    private val mem = Mem(); private val log = Log()
    private val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private val cv = Canvas(bmp)
    private val game by lazy {
        val r = RuntimeEnvironment.getApplication().resources
        Game(Art(r.getFont(R.font.barlow_condensed_bold), r.getFont(R.font.bowlby_one)), mem, log)
    }

    private fun frame(n: Int = 1) = repeat(n) { game.update(1 / 60f); }
    private fun paint(bw: Int = w, bh: Int = h) { game.layout(bw, bh, 40, 0); game.draw(cv) }
    private fun shot(name: String) {
        paint()
        val f = File("build/shots/$name.png"); f.parentFile!!.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun tap(x: Float, y: Float) { paint(); val s = w / 400f; game.down(x * s, y * s); game.up(); frame() }
    private val vh = h / (w / 400f)

    /** Steuert wie ein Mensch ueber den Knueppel zum naechsten Haus. */
    private fun drive(seconds: Float, until: () -> Boolean = { false }) {
        var f = 0
        game.down(360f, 1200f)
        while (f++ < seconds * 60 && game.sim!!.phase == Phase.RUN && !until()) {
            val s = game.sim!!
            s.things.filter { it.alive && it.kind != Kind.BENCH }.minByOrNull { it.dist(s.x, s.y) }?.let {
                val d = hypot(it.x - s.x, it.y - s.y).coerceAtLeast(1f)
                game.down(360f, 1200f); game.move(360f + (it.x - s.x) / d * 100f, 1200f + (it.y - s.y) / d * 100f)
            }
            frame()
        }
    }

    @Test fun menues() {
        frame(40); shot("01_titel")
        tap(200f, vh - 60f); assertEquals(Screen.MAP, game.screen)
        shot("02_karte_neu")
        mem.unlocked = 11; mem.coins = 1234
        tap(360f, 140f); frame(60); shot("03_karte_mitte")
        tap(200f, vh - 45f); assertEquals(Screen.SHOP, game.screen)
        mem.lv[0] = 3; mem.lv[2] = 8
        shot("04_laden")
        // Reifen kaufen: 70 Schrott
        tap(336f, 22f + 74f + 8f + 34f + 114f + 58f)
        assertEquals(1, mem.lv[Up.REIFEN.ordinal]); assertEquals(1234 - 70, mem.coins)
        game.down(300f, 1400f); game.move(300f, 200f); game.up(); shot("05_laden_unten")
        assertTrue(game.back()); assertEquals(Screen.MAP, game.screen)
        assertTrue(game.back()); assertTrue(!game.back())
    }

    @Test fun ersterOrtBisZiege() {
        frame(); tap(200f, vh - 60f)
        game.play(0); frame(60); shot("10_start")
        drive(9f); shot("11_bottrop")
        game.back(); assertTrue(game.paused); shot("12_pause"); game.back(); assertTrue(!game.paused)
        while (game.sim!!.phase == Phase.RUN) { game.sim!!.puste = 90f; drive(5f) }
        assertEquals(Phase.WON, game.sim!!.phase); game.cancel()
        assertEquals(1, mem.unlocked); assertTrue(mem.coins > 0)
        frame(50); shot("13_sieg_a"); assertTrue(Sfx.GOAT_LAUGH in log.heard); assertTrue(Sfx.SPLAT !in log.heard)
        frame(90); shot("14_sieg_b")
        tap(100f, vh - 65f); assertEquals(1, game.sim!!.level.index)
    }

    @Test fun niederlageMitTentakelUndFliege() {
        game.play(3); drive(8f); game.sim!!.puste = .01f; frame(2); game.cancel()
        assertEquals(Phase.LOST, game.sim!!.phase)
        frame(10); shot("20_tentakel_fliegt")
        frame(18); shot("21_klatsch"); assertTrue(Sfx.SPLAT in log.heard)
        frame(60); assertTrue(Sfx.FLY in log.heard); assertTrue(Sfx.GOAT_LAUGH !in log.heard)
        frame(70); shot("22_fliege")
        tap(100f, vh - 65f); assertEquals(Phase.RUN, game.sim!!.phase)
    }

    private fun arsenal(level: Int, tag: String) {
        for (u in Up.entries) mem.lv[u.ordinal] = 5
        game.play(level)
        drive(7f); shot("30_${tag}_a")
        drive(6f) { game.sim!!.rings.any { it.age > .25f } }; frame(6); shot("30_${tag}_b")
        drive(9f) { game.sim!!.shots.any { it.type == Shot.SQUID && it.landed && it.age > .6f } }; shot("30_${tag}_c")
    }
    @Test fun arsenalNewYork() = arsenal(10, "newyork")
    @Test fun arsenalKairo() = arsenal(20, "kairo")
    @Test fun arsenalAlpen() = arsenal(5, "alpen")
    @Test fun arsenalSuedpol() = arsenal(41, "suedpol")

    @Test fun breitesTablet() {
        val b = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        game.play(8); game.layout(1200, 900, 0, 0); drive(3f); game.layout(1200, 900, 0, 0); game.draw(Canvas(b))
        File("build/shots").mkdirs(); File("build/shots/40_tablet.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun symbol() {
        val b = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        RuntimeEnvironment.getApplication().getDrawable(R.mipmap.ic_launcher)!!.apply { setBounds(0, 0, 432, 432); draw(Canvas(b)) }
        File("build/shots").mkdirs(); File("build/shots/50_symbol.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun aktivitaetStartetMitAllenRessourcen() {
        org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup().pause().resume().destroy()
    }
}
