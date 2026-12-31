package com.taynotfound.maehnado

import kotlin.math.hypot
import kotlin.math.max

/** Bauform eines Hoellentors, gebaut in gl/Ages.kt. */
enum class Maw { LOCH, TOR, HOEHLE, TREPPE, BRUNNEN, TUER, MAUL, BAUM, AUFZUG, VULKAN }

/** Jede Kultur hat ihren eigenen Weg nach unten. */
enum class Gate(val title: String, val line: String, val maw: Maw, vararg val of: Culture) {
    ZECHE("Schacht 666", "Unter Tage. Ganz unter Tage. Glück ab!", Maw.AUFZUG, Culture.RUHR),
    GLETSCHER("Krampushöhle, beheizt", "Schuhe abklopfen, dann Seele abgeben.", Maw.HOEHLE, Culture.ALPEN, Culture.ALM),
    GRUFT("Gruft mit Durchzug", "Der Vormieter liegt noch drin.", Maw.TOR, Culture.KARPATEN),
    STURMKELLER("Sturmkeller, viel zu tief", "Opa hat einfach nie aufgehört zu graben.", Maw.LOCH, Culture.PRAERIE),
    UBAHN("Linie 6-6-6, Endstation", "Bitte alle aussteigen. ALLE.", Maw.TREPPE, Culture.OSTKUESTE),
    POOL("Pool ohne Boden", "Nichtschwimmerbereich: keiner.", Maw.LOCH, Culture.MIAMI),
    UKHU("Tor zur Unteren Welt", "Mit Panflöte im Wartebereich.", Maw.HOEHLE, Culture.ANDEN, Culture.INKA),
    GRILL("Grillgrube, durchgebrannt", "Gut durch? Hier ist alles durch.", Maw.LOCH, Culture.LAPLATA, Culture.PAMPA),
    KELLERDISCO("Kellerdisco Inferno", "Eintritt frei. Austritt nicht.", Maw.TUER, Culture.RIO, Culture.BERLIN),
    DUAT("Tor der Unterwelt", "Zwölf Tore. Das hier klemmt.", Maw.TOR, Culture.AEGYPTEN, Culture.NIL, Culture.NILDORF),
    RAUCHSALON("Rauchsalon am Tafelberg", "Wettrauchen mit dem Teufel, seit 1700.", Maw.HOEHLE, Culture.KAP, Culture.KAPHOF),
    AUFZUG("Aufzug, fährt nur abwärts", "Außer Betrieb. Leider nicht.", Maw.AUFZUG, Culture.INDIEN),
    NACHTMARKT("Nachtmarkt, Untergeschoss", "Schärfegrad: Hölle.", Maw.TUER, Culture.THAI),
    TIEFGARAGE("Rollergarage, Ebene −666", "Parkplätze: unendlich. Ausfahrt: nö.", Maw.AUFZUG, Culture.VIETNAM),
    BRUNNEN("Der Brunnen, aus dem es klettert", "In sieben Tagen ist Tag der offenen Tür.", Maw.BRUNNEN, Culture.JAPAN),
    SOUTERRAIN("Kellerwohnung, sehr Souterrain", "Blick nach unten. Nur nach unten.", Maw.TREPPE, Culture.KOREA),
    OPALMINE("Opalmine, zu tief", "Kein Opal. Aber Augen.", Maw.LOCH, Culture.OUTBACK),
    LAVAROEHRE("Lavaröhre in Wohnlage", "Meerblick kostet extra Finger.", Maw.VULKAN, Culture.SUEDSEE, Culture.FALE),
    GLEIS("Gleis sechs zwei Drittel", "Mind the gap. The gap minds you.", Maw.TREPPE, Culture.LONDON),
    KATAKOMBEN("Katakomben, Personaleingang", "Sechs Millionen Kollegen. Sehr ruhig.", Maw.TOR, Culture.PARIS, Culture.REVOLUTION),
    ELFERRAT("Gulli zum Elferrat", "Hölle Alaaf! Kamelle sind Kohlen.", Maw.LOCH, Culture.RHEIN),
    FALLTUER("Falltür im Casino", "Das Haus gewinnt. Immer. Dich.", Maw.LOCH, Culture.RIVIERA),
    EISLOCH("Das Loch, in dem das Eis kocht", "Nööt. Ganz tiefes Nööt.", Maw.LOCH, Culture.EIS),
    RAUCHER("Schwarzer Raucher mit Klingel", "Unter Wasser brennt es doch. Guck.", Maw.VULKAN, Culture.ATLANTIS),
    KRATER("Krater ohne Boden", "Hinten kommt man in Bielefeld raus.", Maw.LOCH, Culture.MOND),
    NOTAUSGANG("Notausgang der Hölle", "Führt wieder rein. Brandschutz!", Maw.TUER, Culture.HOELLE),
    KARIES("Der Karieskrater", "Er bohrt zurück.", Maw.LOCH, Culture.ZUCKER),
    URHOEHLE("Höhle, aus der keiner zurückkam", "Einer kam zurück. Fragt ihn nicht.", Maw.HOEHLE, Culture.STEINZEIT),
    HADES("Eingang zum Hades", "Ein Hund, drei Köpfe, null Erziehung.", Maw.TOR, Culture.HELLAS),
    AVERNUS("Avernersee, beheiztes Becken", "Runter ist leicht. Rauf kostet Aufschlag.", Maw.BRUNNEN, Culture.ROM),
    HEL("Wurzel nach Helheim", "Kalt, dunkel, Fisch. Also wie oben.", Maw.BAUM, Culture.WIKING),
    HOELLENMAUL("Das Höllenmaul", "Wie im Kirchenbuch, nur mit Mundgeruch.", Maw.MAUL, Culture.MITTELALTER),
    MICTLAN("Treppe nach Mictlan", "Neun Ebenen, kein Geländer.", Maw.TREPPE, Culture.AZTEKEN),
    AMT("Amt für Abwärtsfragen", "Zehn Schalter, einer offen, Mittagspause.", Maw.TOR, Culture.SEIDE),
    ECHO("Tempelbrunnen mit Echo", "Es antwortet, bevor du rufst.", Maw.BRUNNEN, Culture.SIAM),
    GOLDMINE("Goldmine, Abzweig Hölle", "Es gab Gold. Und Hörner.", Maw.HOEHLE, Culture.WESTERN),
    DAMPFLIFT("Dampf-Fahrstuhl abwärts", "Fahrschein bitte. Und die Seele, Sir.", Maw.AUFZUG, Culture.VIKTORIA),
    FLUESTER("Flüsterkneipe, ganz unten", "Losungswort: AAAAAH.", Maw.TUER, Culture.ZWANZIGER),
    GEISTERBAHNHOF("Geisterbahnhof", "Zurückbleiben bitte. Für immer.", Maw.TREPPE, Culture.WENDE),
    ABSTELLKAMMER("Abstellkammer der Götter", "Hier liegen die misslungenen Welten.", Maw.TUER, Culture.VELTHAR),
    KAMIN("Der falsche Kamin", "Da kommt kein Weihnachtsmann raus.", Maw.BRUNNEN, Culture.WEIHNACHT),
    DOWNLOAD("Hölle 2.0, Download läuft", "Nutzungsbedingungen: Ja. Zu allem.", Maw.TUER, Culture.NEO);

    companion object { private val map by lazy { entries.flatMap { g -> g.of.map { it to g } }.toMap() }; fun of(c: Culture) = map.getValue(c) }
}

/**
 * Das Hoellentor geht einmal je Besuch auf. Teufelchen holen dann Leute fuer die Daemonenziege.
 * Wer hineinfaehrt, stopft es zu und brennt danach selbst: Feuertornado.
 */
class Inferno(private val s: Sim) {
    val gate = Gate.of(s.level.culture)
    var x = 0f; private set
    var y = 0f; private set
    /** 0 zu, danach Sekunden seit dem Aufgehen. */
    var age = 0f; private set
    val open get() = age > 0f && !shut
    var shut = false; private set
    /** Restzeit des Feuertornados. */
    var blaze = 0f; private set
    private var next = 3f; private var lick = 0f

    fun update(dt: Float) {
        if (blaze > 0f) {
            blaze = max(0f, blaze - dt); lick -= dt
            if (lick <= 0f) { lick = .45f; s.things.firstOrNull { it.alive && it.kind >= Kind.HOUSE && it.fire <= 0f && it.dist(s.x, s.y) < s.r + 70f }?.let { s.ignite(it, Side.STURM) } }
        }
        if (shut) return
        if (age <= 0f) { if (s.time > 9f && s.progress > s.target * .3f) burst(); return }
        age += dt; next -= dt
        if (next <= 0f && s.actors.count { it.who == Who.TEUFEL } < 5) { next = 5.5f; s.spawn(Who.TEUFEL, x, y + 20f).also { it.timer = 0f; it.bite = 1.5f }; if (hypot(x - s.x, y - s.y) < 420f) s.fx.sound(Sfx.GIGGLE, .4f, .7f) }
        if (hypot(x - s.x, y - s.y) < s.r + 16f && s.hero?.craft?.aloft != true) plug()
    }

    internal fun pop() = burst()
    private fun burst() {
        // An einer Kreuzung in der Naehe, damit kein Haus davorsteht
        val c = Sim.CELL; val m = Sim.STREET / 2; var best = 1e9f
        for (i in 0..s.cells) for (k in 0..s.cells) { val px = i * c + m; val py = k * c + m; val d = kotlin.math.abs(hypot(px - s.x, py - s.y) - 330f); if (d < best && px in 40f..s.size - 40f && py in 40f..s.size - 40f) { best = d; x = px; y = py } }
        age = .01f
        for (t in s.things) if (t.alive && (t.kind == Kind.CAR || t.kind == Kind.MAST) && t.dist(x, y) < 46f) s.damage(t, 9999f, Side.ZIEGE)
        s.debuts += Debut(gate.title, gate.line, 0xFFFF5A1E.toInt(), x, y, null, Side.ZIEGE, gate = true)
        s.shake = max(s.shake, 9f); s.flash = max(s.flash, .4f); s.fx.sound(Sfx.DOOM, .7f, 1.2f); s.news(News.GATE, true)
    }

    private fun plug() {
        shut = true; blaze = if (s.level.hero == Hero.MENSCH) 0f else 10f
        for (a in s.actors) if (a.who == Who.TEUFEL && !a.gone) s.rivalDown(a)
        s.dna += 2; s.addScrap(20); s.breathe(22f); s.kick = 1f; s.flash = 1f
        s.rings += Ring(s.x, s.y, 220f); s.blast(s.x, s.y, 200f, 60f * s.hpMul)
        s.say(if (s.hero == null) "FEUERTORNADO!" else if (blaze == 0f) "DECKEL DRAUF!" else "HÖLLISCH GUT!", s.x, s.y - s.r * 4f, 0xFFFF7A1E.toInt(), true); s.fx.sound(Sfx.RAGE); s.fx.buzz(120)
        repeat(20) { s.bit(Bit.CHUNK, x, y, 20f, 0xFFFF7A1E.toInt(), 8f) }
    }
}
