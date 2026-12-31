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
abstract class Rig {
    protected class Mem : Store {
        override var coins = 0; override var unlocked = 0; override var sound = true; override var vibration = true
        val lv = IntArray(Up.entries.size)
        override fun level(u: Up) = lv[u.ordinal]
        override fun setLevel(u: Up, l: Int) { lv[u.ordinal] = l }
        val med = HashMap<Int, Int>()
        override fun medals(level: Int) = med[level] ?: 0
        override fun setMedals(level: Int, bits: Int) { med[level] = bits }
        override var dna = 0; val known = HashSet<Tech>(); val tapes = HashSet<Film>()
        override fun tech(t: Tech) = t in known
        override fun learn(t: Tech) { known += t }
        val notes = HashMap<String, Int>()
        override fun note(key: String) = notes[key] ?: 0
        override fun note(key: String, v: Int) { notes[key] = v }
        override fun film(f: Film) = f in tapes
        override fun addFilm(f: Film) { tapes += f }
        override var story = true
    }

    protected class Log : Speaker {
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

    protected val w = 720; private val h = 1560
    protected val mem = Mem(); protected val log = Log()
    protected val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    protected val cv = Canvas(bmp)
    protected val game by lazy {
        val r = RuntimeEnvironment.getApplication().resources
        Game(Art(r.getFont(R.font.barlow_condensed_bold), r.getFont(R.font.bowlby_one)), mem, log).also { g -> var n = 0; g.dice = { n += 37; n } }
    }

    /** Zwischensequenzen haben eigene Tests, sonst wird weitergetippt. */
    protected var watch = false
    protected fun frame(n: Int = 1) = repeat(n) { game.update(1 / 60f); if (!watch) while (game.show != null || game.sim?.let { it.phase == Phase.RUN && it.debuts.isNotEmpty() } == true) { game.skip(); game.sim?.debuts?.clear() } }
    protected fun paint(bw: Int = w, bh: Int = h) { game.layout(bw, bh, 40, 0); game.draw(cv) }
    protected fun full(b: Bitmap, c: Canvas) {
        val g = gl; val sc = scene
        if (g != null && sc != null) { g.current(); game.shoot()!!.let { sc.collect(Shoot(it.sim, it.t, if (it.reel == null) 1f else 0f, it.attract, it.endT, it.height, it.veil, it.reel), b.width / b.height.toFloat()) }; game.cam = sc.cam; g.tris = 0; g.calls = 0
            b.setPixels(g.picture(b.width, b.height) { sc.render(b.width, b.height) }, 0, b.width, 0, 0, b.width, b.height); println("== ${g.tris / 1000}k Dreiecke, ${g.calls} Aufrufe") }
        game.draw(c)
    }
    protected fun shot(name: String) {
        game.layout(w, h, 40, 0); full(bmp, cv)
        val f = File("build/shots/$name.png"); f.parentFile!!.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    protected fun tap(x: Float, y: Float) { paint(); val s = w / 400f; game.down(x * s, y * s); game.up(); frame() }
    protected val vh = h / (w / 400f)

    /** Steuert wie ein Mensch ueber den Knueppel zum naechsten Haus. */
    protected fun drive(seconds: Float, stopAtOffer: Boolean = false, until: () -> Boolean = { false }) {
        var f = 0
        game.down(360f, 1200f)
        while (f++ < seconds * 60 && game.sim!!.phase == Phase.RUN && !until()) {
            val s = game.sim!!
            if (s.offer != null) { if (stopAtOffer) return; s.choose(s.offer!![0]) }
            val it: Ent? = s.boss ?: s.apocalypse?.lead ?: s.things.filter { it.alive && it.kind != Kind.BENCH }.minByOrNull { it.dist(s.x, s.y) }
            if (it != null) {
                val d = hypot(it.x - s.x, it.y - s.y).coerceAtLeast(1f)
                game.down(360f, 1200f); game.move(360f + (it.x - s.x) / d * 100f, 1200f + (it.y - s.y) / d * 100f)
            }
            frame()
        }
    }

    /** Jede neue Figur einmal im letzten Schnitt ihrer Vorstellung, als Bogen mit 4 x 3 Bildern. */
    protected fun sheet(name: String, n: Int, cols: Int = 5, bw: Int = 300, bh: Int = 560, each: (Int) -> Unit) {
        val out = Bitmap.createBitmap(bw * cols, bh * ((n + cols - 1) / cols), Bitmap.Config.ARGB_8888); val c = Canvas(out); val b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        for (k in 0 until n) { each(k); game.layout(bw, bh, 10, 0); full(b, Canvas(b)); c.drawBitmap(b, (k % cols * bw).toFloat(), (k / cols * bh).toFloat(), null) }
        File("build/shots").mkdirs(); File("build/shots/$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    protected fun present(d: (Sim) -> Unit, at: Float) { watch = true; val s = game.sim!!; s.debuts.clear(); d(s); game.update(.001f); var q = at; while (q > 0f) { game.update(min(q, .05f)); q -= .05f } }
}

/** Menues, Regeln und Ablauf. */
class ScreenTest : Rig() {
    @Test fun menues() {
        frame(40); shot("01_titel")
        tap(200f, vh - 60f); assertEquals(Screen.MAP, game.screen)
        shot("02_karte_neu")
        mem.unlocked = 11; mem.coins = 1234; for (k in 0..10) mem.med[5000 + k] = intArrayOf(7, 1, 3, 5)[k % 4]
        for (n in World.trips.indices) { tap(26f + 348f * n / 17f, 40 / 1.8f + 88f); frame(50); shot("03_karte_%02d".format(n)) }
        mem.unlocked = 40; mem.notes["ruine_5003"] = 80; mem.notes["besuche_5003"] = 2; game.back(); tap(200f, vh - 60f); frame(5); shot("03_karte_mitte"); mem.unlocked = 11
        tap(74f, vh - 45f); assertEquals(Screen.SHOP, game.screen)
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
        while (game.sim!!.phase == Phase.RUN) drive(5f) { game.sim!!.puste = 90f; false }
        assertEquals(Phase.WON, game.sim!!.phase); game.cancel()
        assertEquals(1, mem.unlocked); assertTrue(mem.coins > 0)
        assertEquals(1, mem.medals(5000) and 1); assertEquals(1, mem.note("besuche_5000")); frame(95); shot("13_sieg_a"); assertTrue(Sfx.GOAT_LAUGH in log.heard); assertTrue(Sfx.SPLAT !in log.heard)
        frame(100); shot("14_sieg_b")
        tap(100f, vh - 65f); assertEquals(1, game.sim!!.level.nr)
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
        game.play(World.atlas[3]); drive(8f); game.sim!!.puste = .01f; frame(2); game.cancel()
        assertEquals(Phase.LOST, game.sim!!.phase)
        frame(10); shot("20_tentakel_fliegt")
        frame(18); shot("21_klatsch"); assertTrue(Sfx.SPLAT in log.heard)
        frame(60); assertTrue(Sfx.FLY in log.heard); assertTrue(Sfx.GOAT_LAUGH !in log.heard)
        frame(70); shot("22_fliege")
        tap(100f, vh - 65f); assertEquals(Phase.RUN, game.sim!!.phase)
    }

    @Test fun breitesTablet() {
        val b = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        game.play(World.atlas[8]); game.layout(1200, 900, 0, 0); drive(3f); game.layout(1200, 900, 0, 0); full(b, Canvas(b))
        File("build/shots").mkdirs(); File("build/shots/40_tablet.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun modelleBleibenSchlank() {
        val all = Model.entries.map { m -> val b = Builder(); m.make(b); assertTrue("$m leer", b.n > 0); assertTrue("$m kaputt", (0 until b.n).all { b.data[it].isFinite() }); m to b.n / Builder.STRIDE / 3 }.sortedByDescending { it.second }
        println("== " + all.joinToString { "${it.first}=${it.second}" })
        for (l in listOf(World.levels.first(), World.levels.last())) { val s = Sim(l, IntArray(Up.entries.size), log, 1); println("== Boden ${Ground.build(s.size, s.cells, Sim.CELL, Sim.STREET, Sim.BLOCK, l.region.theme, l.era).n / Builder.STRIDE / 3}, Leute ${s.actors.size}, Dinge ${s.things.size}") }
        assertTrue(all.all { it.second < 5200 })
    }

    @Test fun forschungUndVideothek() {
        mem.unlocked = 30; mem.dna = 90; for (k in listOf(Tech.SCHWINDEL, Tech.SCHNUPFEN, Tech.AUGE)) mem.known += k
        for (f in listOf(Film.HAI, Film.ECHSE, Film.TOMATE, Film.PUPPE, Film.NACHBAR)) mem.tapes += f; mem.lv[0] = 2; mem.lv[2] = 1
        frame(); tap(200f, vh - 60f); tap(200f, vh - 45f); assertEquals(Screen.LAB, game.screen); frame(20); shot("70_symptome")
        val top = 40 / 1.8f; val y0 = top + 76f + 160f; val step = min(118f, (vh - 158f - y0) / 4)
        tap(72f, y0 + step); shot("71_knoten"); val had = mem.dna; tap(294f, vh - 40f); assertTrue(Tech.SOG in mem.known); assertEquals(had - Tech.SOG.cost, mem.dna)
        Branch.entries.forEachIndexed { k, b -> if (k > 0) { tap(60f + k % 3 * 128f, top + 94f + k / 3 * 42f); shot("72_" + b.name.lowercase()) } }
        assertTrue(game.back()); assertEquals(Screen.MAP, game.screen)
        tap(326f, vh - 45f); assertEquals(Screen.FILMS, game.screen); shot("73_filme"); game.down(300f, 1400f); game.move(300f, 200f); game.up(); shot("74_filme_unten"); assertTrue(game.back()); assertEquals(Screen.MAP, game.screen)
    }

    @Test fun forschungMittenImEinsatz() {
        mem.dna = 50; game.play(World.atlas[6]); drive(2f); game.back(); assertTrue(game.paused); shot("75_pause")
        tap(200f, vh / 2f + 10f); println("== Schirm ${game.screen}")
        if (game.screen == Screen.LAB) { assertTrue(game.back()); assertEquals(Screen.PLAY, game.screen); assertTrue(game.paused) } else error("Forschung nicht erreicht")
    }

    @Test fun dlcMenue() {
        frame(); tap(136f, vh - 92f - 37f); assertEquals(Screen.DLC, game.screen); shot("96_dlc"); mem.coins = 500
        tap(200f, 40 / 1.8f + 66f + 50f); assertEquals(Screen.STOPS, game.screen); shot("96_dlc_orte"); tap(200f, 40 / 1.8f + 66f + 12f + 36f); assertEquals(Screen.SKILLS, game.screen); shot("96_faehigkeiten"); tap(336f, 40 / 1.8f + 66f + 12f + 55f); assertEquals(1, mem.note("skill_VLAD_1")); assertEquals(500 - Skill.PRICE[0], mem.coins); game.back()
        tap(200f, 40 / 1.8f + 66f + 12f + 88f + 40f); assertEquals(Screen.PLAY, game.screen); assertEquals(Hero.VAMPIR, game.sim!!.level.hero); assertEquals(1, game.sim!!.hero!!.knack(Knack.SNACK))
        assertEquals("Weltkarte bleibt unberuehrt", 0, mem.unlocked)
        game.back(); tap(200f, vh * .32f + 226f); assertEquals(Screen.STOPS, game.screen); game.back(); assertEquals(Screen.DLC, game.screen); game.back(); assertEquals(Screen.TITLE, game.screen)
    }

    @Test fun weltuntergangImEinsatz() { for (u in Up.entries) mem.lv[u.ordinal] = 6; for (n in listOf(1, 10, 28)) { val l = World.levels.filter { it.doom != null }.let { it[n % it.size] }; game.play(l); val s = game.sim!!; var f = 0; while (s.apocalypse!!.lead == null && f++ < 80 && s.phase == Phase.RUN) { s.puste = s.maxPuste; drive(2f) { s.apocalypse!!.lead != null } }
        val a = s.apocalypse!!.lead ?: error("Kein Untergang in " + l.city.name); game.up(); repeat(200) { s.offer?.let { o -> s.choose(o[0]) }; s.puste = s.maxPuste; a.hp = s.apocalypse!!.max; s.x += (a.x - 110f - s.x) * .05f; s.y += (a.y + 90f - s.y) * .05f; frame() }; shot("89_untergang_$n") } }

    @Test fun konkurrenzUndLeitungen() {
        game.play(World.atlas[12]); drive(1f); game.up(); val s = game.sim!!
        for (k in 0..3) s.spawn(Who.ZOMBIE, s.x + 60f + k * 22f, s.y + 90f); for (k in 0..3) s.spawn(Who.HOERNCHEN, s.x - 120f + k * 24f, s.y + 100f); s.spawn(Who.ZHOERNCHEN, s.x + 20f, s.y + 120f)
        s.grid.leak(Line.WASSER, s.x - 90f, s.y + 40f, Side.STURM, 1f); s.grid.leak(Line.STROM, s.x + 110f, s.y - 10f, Side.STURM, 1f); s.grid.leak(Line.GAS, s.x - 60f, s.y - 130f, Side.STURM, 1f)
        s.orbs += Orb(s.x + 60f, s.y + 40f); s.spawn(Who.DAEMON, s.x + 130f, s.y + 60f).bite = 2f
        s.things.filter { it.alive && it.kind >= Kind.HOUSE }.sortedBy { it.dist(s.x, s.y) }.drop(1).take(3).forEachIndexed { k, th -> if (k < 2) s.ignite(th, Side.ZIEGE) else s.out.infect(th) }
        frame(14); shot("81_konkurrenz"); s.damage(s.grid.plants[0]!!, 99999f); s.x = s.grid.plants[1]!!.x; s.y = s.grid.plants[1]!!.y + 120f; frame(50); shot("82_blackout")
    }

    @Test fun updateLiestNurEigeneVeroeffentlichungen() {
        fun j(tag: String, url: String) = "{\"tag_name\":\"$tag\",\"assets\":[{\"name\":\"a.apk\",\"size\":5,\"digest\":\"sha256:ab\",\"browser_download_url\":\"$url\"}]}"
        val ok = Release.parse(j("v5.1", "https://github.com/taynotfound/maeaeaeaeh-nado/releases/download/v5.1/a.apk"))!!
        assertEquals("5.1", ok.version); assertEquals("ab", ok.sha256)
        assertEquals(null, Release.parse(j("v9", "https://example.com/a.apk"))); assertEquals(null, Release.parse("{\"message\":\"Not Found\"}"))
        assertTrue(Release.newer("5.1", "5.0") && Release.newer("5.10", "5.9") && Release.newer("6", "5.9") && !Release.newer("5.0", "5.0") && !Release.newer("4.9", "5.0") && !Release.newer("x", "5.0"))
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

/** Filmschurken A bis Z. */
class FilmTest : Rig() {
    private fun villains(from: Int, to: Int) = sheet("80_filme_%03d".format(from), to - from) { k -> val f = Film.entries[from + k]
        watch = false; game.play(World.atlas[f.regions[0] * 3]); drive(.6f); game.up(); val s = game.sim!!; s.out.premiere(f); val a = s.actors.last { it.film == f }; a.x = s.x + 105f; a.y = s.y + 70f
        assertTrue("$f hat keinen Auftritt", s.debuts.any { it.who === a }); val b = s.debuts.last { it.who === a }; present({ it.debuts += b }, 2.5f); assertEquals(b, game.show) }
    @Test fun schurkenA() = villains(0, 20)
    @Test fun schurkenB() = villains(20, 40)
    @Test fun schurkenC() = villains(40, 60)
    @Test fun schurkenD() = villains(60, 80)
    @Test fun schurkenE() = villains(80, Film.entries.size)
}

/** Comic und Untergangsvideo. */
class CinemaTest : Rig() {
    @Test fun vorgeschichteWieEinComic() {
        mem.story = false; assertEquals(Screen.STORY, game.screen)
        for (n in 0..6) { frame(150); shot("90_comic_$n"); if (n == 2) { tap(200f, 500f); frame(16); shot("90_comic_blatt"); frame(12) } else { tap(200f, 500f); frame(30) } }
        val at = floatArrayOf(.5f, 3f, 4.2f, 4.9f, 6.4f, 7.8f, 9.6f, 11.3f, 14.5f, 17.8f, 21.5f); var q = 0f
        for ((k, v) in at.withIndex()) { while (q < v) { frame(); q += 1 / 60f }; shot("91_ende_%02d".format(k)) }
        frame(80); tap(200f, vh - 100f); assertEquals(Screen.TITLE, game.screen); assertTrue(mem.story)
        tap(264f, vh - 92f - 37f); assertEquals(Screen.STORY, game.screen); assertTrue(game.back()); assertEquals(Screen.TITLE, game.screen)
    }

    @Test fun weltuntergangsvideo() {
        val l = World.levels.first { it.doom == Doom.REITER }; game.play(l); drive(1f); game.up(); val d = l.doom!!
        val s = game.sim!!; val a = s.spawn(Who.DOOM, s.x + 200f, s.y - 100f); present({ it.introduce(Side.APOKALYPSE, a, a.x, a.y) }, .9f); assertEquals(d, game.show!!.doom)
        val was = s.time; var q = .9f; for (v in floatArrayOf(1.6f, 3.6f, 5.35f, 5.9f, 6.75f, 7.6f, 9.5f, 11.4f, 13.4f)) { while (q < v) { game.update(1 / 60f); q += 1 / 60f }; shot("92_untergang_%04.1f".format(v).replace(',', '.')) }
        assertEquals("Stadt steht waehrend des Videos", was, s.time, 0f); while (game.show != null) game.update(1 / 60f); game.update(1 / 60f); assertTrue(s.time > was)
        assertTrue(listOf(Sfx.CREEP, Sfx.MUSICBOX, Sfx.POP, Sfx.GIGGLE).all { it in log.heard })
    }
}

/** Figuren und Anfuehrer. */
class CastTest : Rig() {
    private fun dooms(from: Int, to: Int) = sheet("93_anfuehrer_%02d".format(from), to - from, 6) { k -> val d = Doom.entries[from + k]; val l = (World.levels + Dlc.entries.flatMap { it.levels }).first { it.doom == d }
        watch = false; game.play(l); frame(2); val s = game.sim!!; val a = s.spawn(Who.DOOM, s.x + 200f, s.y - 100f); present({ it.introduce(Side.APOKALYPSE, a, a.x, a.y) }, Timing.horror(d) + 1.4f) }
    @Test fun anfuehrerA() = dooms(0, 18)
    @Test fun anfuehrerB() = dooms(18, Doom.entries.size)

    @Test fun vorstellungen() { val who = listOf(Side.LAMAS to Who.LAMA, Side.RATTEN to Who.RATTE, Side.VIREN to Who.VIRUS, Side.DROGEN to Who.PILLE, Side.REICHE to Who.REICHER, Side.KRIEG to Who.STREITHAHN, Side.WERWOLF to Who.WOLF, Side.VAMPIR to Who.VAMP, Side.TORNADO to Who.TORNADO, Side.ZIEGE to Who.DAEMON, Side.HOERNCHEN to Who.HOERNCHEN, Side.ZOMBIES to Who.ZOMBIE, Side.SEUCHE to Who.SCHLEIM)
        sheet("94_vorstellung", who.size, 6) { k -> watch = false; game.play(World.atlas[12]); drive(.6f); game.up(); val s = game.sim!!; val a = s.spawn(who[k].second, s.x + 150f, s.y + 90f); if (k == 0) a.loot = 7; if (k == 8) { s.out.twin = a; }; present({ it.debuts += Debut(who[k].first.title, Motto.of(who[k].first), who[k].first.color, a.x, a.y, a, who[k].first) }, 2.5f) }
        game.play(World.atlas[12]); watch = false; drive(1f); val s = game.sim!!; val a = s.spawn(Who.LAMA, s.x + 120f, s.y + 60f); a.loot = 5; present({ it.introduce(Side.LAMAS, a, a.x, a.y) }, .5f); shot("95_lama_a"); repeat(60) { game.update(1 / 60f) }; shot("95_lama_b"); repeat(62) { game.update(1 / 60f) }; shot("95_lama_c")
        tap(200f, 400f); assertEquals(null, game.show); assertEquals(Phase.RUN, s.phase)
    }
}

/** Epochen, Helden, Wahrzeichen. */
class EraTest : Rig() {
    /** Zielort jeder Reise. */
    private fun eras(from: Int, to: Int) { for (n in from until to) { watch = false; game.play(World.trips[n].last); val s = game.sim!!; frame(2); s.things.first { it.kind == Kind.LANDMARK }.let { s.x = it.x + 40f; s.y = it.y + 190f }; frame(230); shot("97_reise_%02d".format(n)) } }
    @Test fun reisenA() = eras(0, 9)
    @Test fun reisenB() = eras(9, World.trips.size)

    @Test fun hoellentore() = sheet("88_tore", Gate.entries.size, 7, 300, 420) { k -> val g = Gate.entries[k]; watch = false; val l = (World.levels + Dlc.entries.flatMap { it.levels }).first { it.culture in g.of }; game.play(l); val s = game.sim!!; frame(3); s.inferno.pop(); val b = s.debuts.last(); assertTrue(b.gate); present({ it.debuts += b }, 2.5f) }
    @Test fun eigenerAuftritt() = sheet("87_auftritt", 6 + Hero.entries.size, 7, 300, 460) { k -> watch = true; game.play(if (k < 6) World.trips[k * 3].last else Dlc.entries.flatMap { it.levels }.first { it.hero == Hero.entries[k - 6] }); game.update(.001f); assertTrue(game.show!!.own); repeat(if (k < 3) 30 else 50) { game.update(.05f) } }
    @Test fun abspann() { mem.unlocked = World.levels.size - 1; game.play(World.levels.last()); frame(3); game.finale(); assertEquals(Screen.FINALE, game.screen); var q = 0f; for ((k, v) in floatArrayOf(1f, 4.5f, 5.6f, 7f, 11f, 15f, 19f, 24f, 31f).withIndex()) { while (q < v) { game.update(1 / 60f); q += 1 / 60f }; shot("86_abspann_$k") }; assertTrue(game.back()); assertEquals(Screen.MAP, game.screen) }

    @Test fun heldenbilder() { for (h in Hero.entries) { val l = Dlc.entries.flatMap { it.levels }.first { it.hero == h }; watch = false; game.play(l); drive(9f); game.up(); game.sim!!.let { q -> while (q.offer != null) { q.choose(q.offer!![0]); frame() }; q.puste = q.maxPuste }; var f = 0; while (f++ < 400 && game.sim!!.hero!!.craft.let { it.ready >= 1f && it !is Golf }) { game.sim!!.let { q -> q.puste = q.maxPuste; while (q.offer != null) { q.choose(q.offer!![0]); frame() } }; game.second(); frame() }; game.second(); drive(.45f); assertTrue("$h frisst nicht", game.sim!!.kills[0] > 0); assertTrue("$h: Knopf tut nichts", game.sim!!.hero!!.craft.let { it.ready < 1f || it is Golf }); shot("98_held_" + h.name.lowercase()) } }

    @Test fun wahrzeichen() { val all = (World.levels + Dlc.entries.flatMap { it.levels }).distinctBy { it.sight }; for (part in 0..3) sheet("99_wahrzeichen_$part", minOf(21, all.size - part * 21), 7, 260, 420) { k -> val l = all[part * 21 + k]; watch = false; game.play(l); val s = game.sim!!; frame(2); s.things.first { it.kind == Kind.LANDMARK }.let { s.x = it.x + 20f; s.y = it.y + 150f }; frame(5); s.time = 9f; game.update(.001f) } }
}

/** Endgegner der Kontinente. */
class BossTest : Rig() {
    private fun boss(part: Int) = sheet("60_boss_$part", 11, 6, 300, 440) { k -> val b = Boss.entries[(part * 11 + k) % Boss.entries.size]; watch = false; val l = World.levels.first { b in it.bosses }; do game.play(l) while (game.sim!!.foe != b)
        val s = game.sim!!; frame(3); val a = s.spawn(Who.BOSS, s.x + 110f, s.y + 70f); a.hp = 1e9f; repeat(40) { s.puste = s.maxPuste; frame() }; present({ it.debuts += Debut(b.title, b.intro, b.magic?.let { 0xFF8D4FD0.toInt() } ?: Side.STURM.color, a.x, a.y, a, null) }, 2.5f) }
    @Test fun endgegnerA() = boss(0)
    @Test fun endgegnerB() = boss(1)
    @Test fun endgegnerC() = boss(2)
    @Test fun endgegnerD() = boss(3)
}

/** Volle Bewaffnung in jeder Gegend. */
class ArsenalTest : Rig() {
    private fun arsenal(level: Int, tag: String) {
        for (u in Up.entries) mem.lv[u.ordinal] = 5
        game.play(World.atlas[level])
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
}

