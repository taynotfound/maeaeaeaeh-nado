package com.taynotfound.maehnado

/** Eine Weltreise: einmal rund um die Erde, immer im selben Zeitalter. Am Ende wartet, wer gerade Dienst hat. */
class Trip(val nr: Int, val year: String, val title: String, val note: String, val era: Era?, val levels: List<Level>, /** Eigener Kontinent abseits der Weltkarte, sonst -1. */ val realm: Int = -1) {
    val last get() = levels.last()
    val velthar get() = era == Era.VELTHAR
}

/** Ein Halt, den es nur in einem Zeitalter gibt. on: Nummer des Kontinents in World.continents. */
private class Halt(val name: String, val joke: String, val on: Int, val theme: Theme, val sight: Sight, val look: Culture)

private const val EU = 0; private const val NA = 1; private const val SA = 2; private const val AF = 3; private const val AS = 4; private const val OZ = 5

/** Der Reiseplan. Zahlen sind Orte aus dem Atlas, alles andere stand damals dort. Das Ziel der Reise steht in Era. */
private val PLAN: Map<Era?, List<Pair<Any, Culture?>>> = mapOf(
    Era.STEINZEIT to list(Halt("Savannenhausen", "Wiege der Menschheit. Jetzt im Schleudergang.", AF, Theme.DESERT, Sight.TERMITEN, Culture.STEINZEIT), Halt("Mammutkirchen", "Das Mammut stand im Halteverbot.", AS, Theme.ALPINE, Sight.MATTERHORN, Culture.STEINZEIT),
        Halt("Beutelhausen", "Wombats so groß wie Autos. Autos gibt es nicht.", OZ, Theme.DESERT, Sight.TAFELBERG, Culture.FALE), Halt("Faultierfurt", "Das Riesenfaultier flüchtet. Seit Dienstag.", SA, Theme.WARM, Sight.HEADS, Culture.STEINZEIT), Halt("Landbrücke-Ost", "Gerade erst rübergelaufen. Und zurück.", NA, Theme.ALPINE, Sight.SEQUOIA, Culture.STEINZEIT)),
    Era.THEBEN to list(Halt("Ur", "Ur-alt. Gleich ur-plötzlich weg.", AS, Theme.DESERT, Sight.ZIKKURAT, Culture.NILDORF), Halt("Kanuhafen", "Gerade erst angekommen. Geht gleich weiter.", OZ, Theme.WARM, Sight.KANU, Culture.FALE),
        Halt("Caral", "Alte Stadt. Neue Aussicht.", SA, Theme.DESERT, Sight.TEMPLO, Culture.INKA), Halt("La Venta", "Große Köpfe. Kein Helm passt.", NA, Theme.WARM, Sight.RIESENKOPF, Culture.AZTEKEN), Halt("Stonehenge", "Niemand weiß, wozu. Jetzt auch egal.", EU, Theme.MILD, Sight.STEINKREIS, Culture.STEINZEIT)),
    Era.ATHEN to list(Halt("Meroe", "Mehr Pyramiden als Ägypten. Noch.", AF, Theme.DESERT, Sight.PYRAMIDEN, Culture.NILDORF), Halt("Persepolis", "Hundert Säulen. Zähl gleich nochmal nach.", AS, Theme.DESERT, Sight.KARNAK, Culture.NILDORF),
        Halt("Tonga", "Fahrplan: Wenn der Wind stimmt. Er stimmt.", OZ, Theme.WARM, Sight.KANU, Culture.FALE), Halt("Chavín", "Unterirdische Gänge. Wer klug ist, bleibt drin.", SA, Theme.ALPINE, Sight.TEMPLO, Culture.INKA), Halt("Monte Albán", "Bergspitze abgetragen, für den Blick. Können wir auch.", NA, Theme.WARM, Sight.RIESENKOPF, Culture.AZTEKEN)),
    Era.ROM to list(Halt("Alexandria", "Der Leuchtturm sieht dich kommen. Hilft nichts.", AF, Theme.WARM, Sight.LEUCHTTURM, Culture.HELLAS), Halt("Xi'an", "Achttausend Soldaten. Alle aus Ton.", AS, Theme.MILD, Sight.MAUER, Culture.SEIDE),
        Halt("Samoa", "Noch kein Kreisverkehr. Gleich schon.", OZ, Theme.WARM, Sight.KANU, Culture.FALE), Halt("Nazca", "Von oben sieht man es besser. Moment.", SA, Theme.DESERT, Sight.NAZCA, Culture.INKA), Halt("Teotihuacan", "Stadt der Götter. Heute Ruhetag.", NA, Theme.WARM, Sight.TEMPLO, Culture.AZTEKEN)),
    Era.HAITHABU to list(Halt("Aksum", "Die Stelen stehen seit Jahrhunderten. Standen.", AF, Theme.DESERT, Sight.OBELISK, Culture.NILDORF), Halt("Angkor", "Der Dschungel holt es sich. Wir sind schneller.", AS, Theme.WARM, Sight.WATARUN, Culture.SIAM),
        Halt("Rapa Nui", "Die Köpfe gucken weg. Diplomatisch.", OZ, Theme.WARM, Sight.MOAI, Culture.FALE), Halt("Tiwanaku", "Viertausend Meter hoch. Puste mitbringen.", SA, Theme.ALPINE, Sight.TEMPLO, Culture.INKA), Halt("Vinland", "Leif war gerade erst da. Hat nichts gesagt.", NA, Theme.ALPINE, Sight.SEQUOIA, Culture.WIKING)),
    Era.KOELN1349 to list(Halt("Groß-Simbabwe", "Mauern ohne Mörtel. Halten besser als dein Regal.", AF, Theme.WARM, Sight.STEINBURG, Culture.NILDORF), Halt("Kyoto", "Erst verbeugen. Dann abheben.", AS, Theme.MILD, Sight.OSAKA, Culture.SEIDE),
        Halt("Aotearoa", "Die Riesenvögel rennen schon.", OZ, Theme.MILD, Sight.KANU, Culture.FALE), Halt("Chan Chan", "Größte Lehmstadt der Welt. Es zieht auf.", SA, Theme.DESERT, Sight.LEHMTURM, Culture.INKA), Halt("Chichén Itzá", "91 Stufen je Seite. Oder ein Aufwind.", NA, Theme.WARM, Sight.TEMPLO, Culture.AZTEKEN)),
    Era.TENOCHTITLAN to list(Halt("Timbuktu", "Sehr weit weg. Gleich noch weiter.", AF, Theme.DESERT, Sight.LEHMTURM, Culture.NILDORF), Halt("Ayutthaya", "Vierhundert Tempel. Räumen wir auf.", AS, Theme.WARM, Sight.WATARUN, Culture.SIAM),
        Halt("Nan Madol", "Stadt auf Korallen. Venedig war voll.", OZ, Theme.WARM, Sight.STEINBURG, Culture.FALE), 12 to Culture.INKA, 4 to Culture.MITTELALTER),
    Era.PARIS1789 to list(22 to Culture.KAPHOF, 25 to Culture.SIAM, Halt("Tahiti", "Erst kam Cook. Dann kamst du.", OZ, Theme.WARM, Sight.KANU, Culture.FALE), 13 to Culture.INKA, 9 to Culture.REVOLUTION),
    Era.DODGE1876 to list(23 to Culture.KAPHOF, 27 to Culture.SEIDE, Halt("Ballarat", "Goldrausch. Kater folgt.", OZ, Theme.DESERT, Sight.GOLDWAAGE, Culture.WESTERN), Halt("Mendoza", "Zehntausend Rinder. Gleich im Freiflug.", SA, Theme.WARM, Sight.WEINGUT, Culture.PAMPA), 5 to Culture.ALM),
    Era.LONDON1888 to list(19 to Culture.NILDORF, Halt("Peking", "Die Mauer hält alle ab. Außer Wetter.", AS, Theme.MILD, Sight.MAUER, Culture.SEIDE), 32 to Culture.OUTBACK, Halt("Valparaíso", "Die Seilbahn fährt hoch. Mehr sagt sie nicht.", SA, Theme.WARM, Sight.SEILBAHN, Culture.PAMPA), 10 to Culture.ZWANZIGER),
    Era.NEWYORK1929 to list(20 to null, 24 to null, 34 to null, 15 to null, Halt("Paris", "Der Turm sollte nur 20 Jahre stehen. Verspätung.", EU, Theme.MILD, Sight.EIFFEL, Culture.PARIS)),
    Era.BERLIN1989 to list(18 to null, 29 to null, Halt("Sydney", "Das Dach klatscht Beifall.", OZ, Theme.WARM, Sight.OPER, Culture.SUEDSEE), 17 to null, 11 to null),
    Era.NEOBOTTROP to list(Halt("Neu-Kairo", "Die Pyramiden halten immer noch. Angeber.", AF, Theme.DESERT, Sight.PYRAMIDEN, Culture.NEO), Halt("Mega-Tokio", "Die Echse kam 2741. War sehr nett.", AS, Theme.MILD, Sight.TOKYOTOWER, Culture.NEO), Halt("Auckland-Orbit", "Der Himmelsturm hängt jetzt am Himmel.", OZ, Theme.WARM, Sight.SKYTOWER, Culture.NEO),
        Halt("Rio Plus", "Arme immer noch oben. Respekt.", SA, Theme.WARM, Sight.CHRISTUS, Culture.NEO), Halt("New New York", "Sie steckt bis zum Hals im Sand. Kennt man.", NA, Theme.DESERT, Sight.FREIHEIT, Culture.NEO))
)
private val TODAY = listOf(listOf(21, 26, 33, 14, 7, 30, 1, 3), listOf(28, 31, 16, 6, 35, 8, 2, 0))
/** Abstecher in Hoelle und Schlaraffenland, spaeter mit Rakete und Expeditionsschiff. Station und Rakete gibt es vor 1888 nicht. */
private val DETOUR = listOf(listOf(54, 60), listOf(61, 55), listOf(56, 62), listOf(63), listOf(57), listOf(64), listOf(58), listOf(65), listOf(59), listOf(36, 48), listOf(49, 37), listOf(38, 50), listOf(51, 39), listOf(40, 52), listOf(53, 41))

/** Nimmt Halte und Paare aus Atlasnummer und Bauweise gemischt. */
private fun list(vararg q: Any): List<Pair<Any, Culture?>> = q.map { if (it is Pair<*, *>) it.first!! to it.second as Culture? else it to null }

/** Eine geplante Reise: durch ein Zeitalter, durch heute oder auf einen Kontinent, der nicht auf jeder Karte steht. */
private class Plan(val era: Era?, val realm: Int = -1, val year: String = "", val title: String = "", val note: String = "", val finale: List<Boss> = emptyList())

internal object Route {
    private val PLANS = listOf(Plan(Era.STEINZEIT), Plan(Era.THEBEN), Plan(Era.ATHEN),
        Plan(null, World.ATLANTIS, "kurz vor knapp", "Atlantis", "Der versunkene Kontinent. Noch schaut er raus.", listOf(Boss.HAI, Boss.POSEIDON)),
        Plan(Era.ROM), Plan(Era.HAITHABU), Plan(Era.KOELN1349), Plan(Era.TENOCHTITLAN), Plan(Era.PARIS1789), Plan(Era.DODGE1876), Plan(Era.LONDON1888),
        Plan(null, World.WEIHNACHT, "24. Dezember", "Weihnachtswelt", "Ein Kontinent, auf dem immer Heiligabend ist. Ja, auch der Streit.", listOf(Boss.WEIHNACHTSMANN, Boss.KRAMPUS, Boss.GANS)),
        Plan(Era.NEWYORK1929), Plan(Era.BERLIN1989),
        Plan(null, -1, "Heute", "Hinweg", "Endlich Asphalt. Der fliegt besser.", listOf(Boss.KUH, Boss.LAMA, Boss.MUMIE, Boss.KRAKE)),
        Plan(null, -1, "Morgen", "Rückweg", "Einmal hast du sie vergessen.", listOf(Boss.KRAUSE, Boss.ZWERG, Boss.HAI)),
        Plan(Era.NEOBOTTROP), Plan(Era.VELTHAR, World.VELTHAR))

    /** Alles an einem Ort, bis auf seine Nummer. */
    private class Spec(val city: City, val region: Region, val on: Continent, val sight: Sight, val doom: Doom?, val bosses: List<Boss>, val era: Era?, val place: Int, val look: Culture?)

    fun trips(): List<Trip> {
        var world = 0; var today = 0
        val specs = PLANS.mapIndexed { t, p ->
            val out = ArrayList<Spec>()
            fun atlas(n: Int, look: Culture?, bosses: List<Boss>, doom: Doom?) { val a = World.atlas[n]; out += Spec(a.city, a.region, a.continent, a.sight, doom, bosses, if (n in 36..71) null else p.era, n % 66, look) }
            if (p.realm >= 0) for (k in 0..5) { val n = p.realm * World.PER_CONTINENT + k; atlas(n, null, when { k == 5 -> if (p.era == Era.VELTHAR) p.era.gods else p.finale; p.era == Era.VELTHAR && k % 2 == 1 -> GODS; k == 2 -> p.finale.take(1); else -> emptyList() }, World.atlas[n].doom) }
            else {
                val stops = if (p.era == null) TODAY[today++].map { it to null } else PLAN.getValue(p.era); val trip = DETOUR[world++]
                stops.forEachIndexed { k, (what, look) ->
                    if (k == 2) atlas(trip[0], null, far(trip[0]), World.atlas[trip[0]].doom)
                    if (k == 4 && trip.size > 1) atlas(trip[1], null, far(trip[1]), World.atlas[trip[1]].doom)
                    if (what is Halt) out += Spec(City(what.name, what.joke), Region(World.continents[what.on].name, "Damals noch ohne Umgehungsstraße", what.theme), World.continents[what.on], what.sight, doom(t, what.on), emptyList(), p.era, what.on * 6 + (t * 5 + 1) % 6, what.look)
                    else atlas(what as Int, look ?: World.atlas[what].culture, if (k == stops.size - 1) p.finale else emptyList(), doom(t, what / 6))
                }
                p.era?.let { e -> out += Spec(City(e.city, e.joke), Region(e.year, e.twist, e.theme), World.continents[e.on], e.sight, e.doom, e.gods, e, e.on * 6 + t % 6, null) }
            }
            out
        }
        val last = specs.sumOf { it.size } - 1; var n = 0
        return specs.mapIndexed { t, l -> val p = PLANS[t]
            Trip(t, p.era?.year ?: p.year, if (p.era == Era.VELTHAR) "Velthar" else p.era?.title ?: p.title, p.era?.twist ?: p.note, p.era, l.map { q -> Level(n * 65 / last, q.city, q.region, q.on, q.sight, q.doom, q.bosses, null, n++, null, q.era, q.place, q.look, t) }, p.realm) }
    }
    /** Am Ende einer fernen Gegend wohnt immer noch ihr alter Chef. */
    private fun far(n: Int) = if (n % 3 == 2) listOf(Boss.entries[n / 6]) else emptyList()
    /** Jede Gegend hat zwei eigene Weltuntergaenge, sie wechseln sich ab. */
    private fun doom(t: Int, on: Int) = if ((t + on) % 3 == 1) Doom.entries[on * 2 + t / 3 % 2] else null
    private val GODS = Era.entries.flatMap { it.gods }.filter { it.magic != null && it != Boss.VELTHAR }
}
