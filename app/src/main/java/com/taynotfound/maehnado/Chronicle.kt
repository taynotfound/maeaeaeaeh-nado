package com.taynotfound.maehnado

/** Was ein Ort noch von dir weiss. ruin: Anteil, der noch nicht wieder aufgebaut ist. */
class Past(val visits: Int = 0, val taken: Int = 0, val ruin: Float = 0f, val guest: Side? = null, /** So oft warst du auf diesem Kontinent, auch in anderen Zeitaltern. */ val legend: Int = 0)

/** Meldung aus der Welt, waehrend du woanders wuetest. */
class Report(val level: Level, val side: Side?, val text: String)

/**
 * Das Gedaechtnis der Welt. Nach jedem Einsatz vergeht ein Tag: Orte bauen sich wieder auf,
 * Rivalen fallen irgendwo ein, und wer dich einmal erlebt hat, erinnert sich.
 */
class Chronicle(private val store: Store) {
    val day get() = store.note("tag")
    private fun heal(l: Level): Float { val r = store.note("ruine_${l.key}") / 100f; return (r - .16f * (day - store.note("zuletzt_${l.key}"))).coerceIn(0f, 1f) }
    fun ruin(l: Level) = heal(l)
    fun visits(l: Level) = store.note("besuche_${l.key}")
    fun taken(l: Level) = store.note("opfer_${l.key}")
    private fun land(l: Level) = World.continents.indexOf(l.continent)

    fun past(l: Level): Past = Past(visits(l), taken(l), ruin(l), reports().firstOrNull { it.level === l && it.side != null }?.side, land(l).let { if (it < 0) 0 else store.note("land_$it") })

    fun remember(s: Sim) {
        val l = s.level; val k = l.key; store.note("tag", day + 1)
        if (l.dlc != null) return
        store.note("besuche_$k", visits(l) + 1); store.note("opfer_$k", taken(l) + s.kills[0]); store.note("zuletzt_$k", day)
        val homes = s.things.filter { it.kind >= Kind.HOUSE && it.kind != Kind.LANDMARK }
        if (homes.isNotEmpty()) store.note("ruine_$k", (100f * homes.count { !it.alive } / homes.size).toInt().coerceIn(if (s.phase == Phase.WON) 25 else 5, 100))
        land(l).let { if (it >= 0) store.note("land_$it", store.note("land_$it") + 1) }
    }

    /** Drei Meldungen vom Tage, alle aus Orten, die schon auf der Karte sind. */
    fun reports(): List<Report> {
        val open = World.levels.take(store.unlocked + 1); val r = kotlin.random.Random(day * 7919 + 17); val out = ArrayList<Report>()
        repeat(3) { n ->
            val l = open[r.nextInt(open.size)]; if (out.any { it.level === l }) return@repeat
            val hurt = ruin(l); val v = visits(l)
            if (n == 0 && open.size > 1) { val s = RAID.keys.random(r); out += Report(l, s, l.city.name + ": " + RAID.getValue(s)) }
            else out += Report(l, null, l.city.name + ": " + (if (hurt > .05f) HEAL else if (v > 0) REMEMBER else QUIET).random(r))
        }
        return out
    }
    private companion object {
        val RAID = mapOf(Side.ZOMBIES to "Zombies stehen an. Wofür, wissen sie nicht.", Side.HOERNCHEN to "Eichhörnchen haben das Rathaus. Und die Nüsse.", Side.ZIEGE to "Ziege predigt vor vollem Stall.", Side.SEUCHE to "Alle niesen. Rotzilla winkt.",
            Side.LAMAS to "Hutladen leer. Zwei Lamas gucken unschuldig.", Side.RATTEN to "Nadelgeschäft geplündert. Es piekst.", Side.REICHE to "Marktplatz wird Golfplatz.", Side.KRIEG to "Nachbarn streiten. Es geht ums Prinzip.")
        val HEAL = listOf("Gerüst steht. Der Kran auch. Schief.", "Richtfest! Der Richtkranz ist schon weggeweht.", "Wiederaufbau läuft. Der Bauleiter guckt oft nach oben.", "Zelte weg, erste Häuser stehen.")
        val REMEMBER = listOf("Schulkinder malen dich. Gut getroffen.", "Denkmal eingeweiht. Es zeigt eine Windhose.", "Feiertag: Tag der festgehaltenen Hüte.", "Sirenenprobe. Alle rennen trotzdem.", "Alle Dächer jetzt mit Schrauben.")
        val QUIET = listOf("Nichts los. Verdächtig.", "Markttag. Rüben im Angebot.", "Der Bürgermeister eröffnet eine Bank. Zum Sitzen.", "Neuer Brunnen. Alter Streit.", "Stadt wächst. Noch.")
    }
}
