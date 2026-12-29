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
        val med = HashMap<Int, Int>()
        override fun medals(level: Int) = med[level] ?: 0
        override fun setMedals(level: Int, bits: Int) { med[level] = bits }
    }

    private class Log : Speaker {
        val heard = ArrayList<Sfx>()
        override fun sound(s: Sfx, vol: Float, rate: Float) { heard += s }
        override fun buzz(ms: Long) {}
        override fun stop(s: Sfx) {}
        override fun mood(m: Int) {}
        override fun world(pitch: Float, track: Int) {}
        override fun applySettings() {}
    }

    companion object {
        /** Ein GL-Kontext fuer alle Tests dieser JVM; ohne Mesa bleiben die Bilder ohne 3D. */
        val gl: MesaGl? by lazy { runCatching { MesaGl() }.onFailure { println("== kein 3D im Test: ${it.stackTraceToString().take(900)}") }.getOrNull() }
        val scene: Scene? by lazy { gl?.let { Scene(it) } }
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
    private fun full(b: Bitmap, c: Canvas) {
        val g = gl; val sc = scene
        if (g != null && sc != null) { g.current(); game.shoot()!!.let { sc.collect(Shoot(it.sim, it.t, 1f, it.attract, it.endT, it.height, it.veil), b.width / b.height.toFloat()) }; game.cam = sc.cam; g.tris = 0; g.calls = 0
            b.setPixels(g.picture(b.width, b.height) { sc.render(b.width, b.height) }, 0, b.width, 0, 0, b.width, b.height); println("== ${g.tris / 1000}k Dreiecke, ${g.calls} Aufrufe") }
        game.draw(c)
    }
    private fun shot(name: String) {
        game.layout(w, h, 40, 0); full(bmp, cv)
        val f = File("build/shots/$name.png"); f.parentFile!!.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun tap(x: Float, y: Float) { paint(); val s = w / 400f; game.down(x * s, y * s); game.up(); frame() }
    private val vh = h / (w / 400f)

    /** Steuert wie ein Mensch ueber den Knueppel zum naechsten Haus. */
    private fun drive(seconds: Float, stopAtOffer: Boolean = false, until: () -> Boolean = { false }) {
        var f = 0
        game.down(360f, 1200f)
        while (f++ < seconds * 60 && game.sim!!.phase == Phase.RUN && !until()) {
            val s = game.sim!!
            if (s.offer != null) { if (stopAtOffer) return; s.choose(s.offer!![0]) }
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
        mem.unlocked = 11; mem.coins = 1234; for (k in 0..10) mem.med[k] = intArrayOf(7, 1, 3, 5)[k % 4]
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
        assertEquals(1, mem.medals(0) and 1); frame(95); shot("13_sieg_a"); assertTrue(Sfx.GOAT_LAUGH in log.heard); assertTrue(Sfx.SPLAT !in log.heard)
        frame(100); shot("14_sieg_b")
        tap(100f, vh - 65f); assertEquals(1, game.sim!!.level.index)
    }

    @Test fun stufenaufstiegBietetAuswahl() {
        game.play(0); frame()
        drive(60f, stopAtOffer = true)
        val s = game.sim!!
        assertEquals(3, s.offer!!.toSet().size); assertEquals(2, s.stage)
        frame(6); shot("15_auswahl_a"); tap(200f, 400f); assertTrue("zu frueh getippt", s.offer != null)
        frame(40); shot("16_auswahl_b")
        val before = s.puste; frame(120); assertEquals("Spiel steht waehrend der Wahl", before, s.puste, 0f)
        tap(200f, maxOf(40 / 1.8f + 96f, vh * .17f) + 66f + 124f + 50f)
        assertTrue(s.offer == null)
        drive(120f) { s.frenzy in 4.6f..5.4f }; assertTrue("kein Maehlstrom", s.frenzy > 0f); shot("17_maehlstrom")
    }

    @Test fun ziegenregen() {
        var n = 0
        do { game.play(0); drive(60f, stopAtOffer = true) } while (n++ < 60 && game.sim!!.offer?.contains(Perk.ZIEGEN) != true)
        val goats = game.sim!!.actors.count { it.who == Who.GOAT }
        game.sim!!.choose(Perk.ZIEGEN); frame(48); shot("18_ziegenregen"); repeat(120) { game.sim!!.puste = 90f; game.sim!!.offer?.let { o -> game.sim!!.choose(o[0]) }; frame() }
        assertTrue(game.sim!!.actors.count { it.who == Who.GOAT } >= goats + 12)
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

    @Test fun arsenalAtlantis() = arsenal(43, "atlantis")
    @Test fun arsenalMond() = arsenal(49, "mond")
    @Test fun arsenalHoelle() = arsenal(56, "hoelle")
    @Test fun arsenalSchlaraffenland() = arsenal(62, "schlaraffenland")

    private fun boss(vararg which: Int) {
        for (n in which) {
            for (u in Up.entries) mem.lv[u.ordinal] = min(8, 1 + n)
            game.play(n * 6 + 5); var f = 0
            while (game.sim!!.boss == null && f++ < 80 && game.sim!!.phase == Phase.RUN) { game.sim!!.puste = game.sim!!.maxPuste; drive(2f) { game.sim!!.boss != null } }
            val b = game.sim!!.boss; assertTrue("${Boss.entries[n]} kommt nicht", b != null)
            game.up(); repeat(110) { game.sim!!.let { s -> s.offer?.let { o -> s.choose(o[0]) }; s.puste = s.maxPuste; b!!.hp = game.sim!!.bossMax }; frame() }; shot("60_boss_%02d".format(n)); assertTrue(Sfx.BOSS in log.heard)
        }
    }
    @Test fun endgegnerA() = boss(0, 1, 2, 3)
    @Test fun endgegnerB() = boss(4, 5, 6, 7)
    @Test fun endgegnerC() = boss(8, 9, 10)

    @Test fun breitesTablet() {
        val b = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        game.play(8); game.layout(1200, 900, 0, 0); drive(3f); game.layout(1200, 900, 0, 0); full(b, Canvas(b))
        File("build/shots").mkdirs(); File("build/shots/40_tablet.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun modelleBleibenSchlank() {
        val all = Model.entries.map { m -> val b = Builder(); m.make(b); assertTrue("$m leer", b.n > 0); assertTrue("$m kaputt", (0 until b.n).all { b.data[it].isFinite() }); m to b.n / Builder.STRIDE / 3 }.sortedByDescending { it.second }
        println("== " + all.joinToString { "${it.first}=${it.second}" })
        for (l in listOf(World.levels.first(), World.levels.last())) { val s = Sim(l, IntArray(Up.entries.size), log, 1); println("== Boden ${Ground.build(s.size, s.cells, Sim.CELL, Sim.STREET, Sim.BLOCK, s.blocks.map { Triple(it.x, it.y, it.park) }, l.region.theme).n / Builder.STRIDE / 3}, Leute ${s.actors.size}, Dinge ${s.things.size}") }
        assertTrue(all.all { it.second < 5000 })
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
