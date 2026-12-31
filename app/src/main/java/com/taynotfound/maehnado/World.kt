package com.taynotfound.maehnado

/** Die Welt besteht aus Kontinenten, Regionen und Orten. Laender gibt es absichtlich nicht. */
enum class Theme(ground: Long, street: Long, patch: Long, val roofs: IntArray, val walls: IntArray, val tree: Tree, val gravity: Float = 1f) {
    MILD(0xFFA9BC72, 0xFF6D6A73, 0xFF8FA85C, iarr(0xFFB4472F, 0xFF8D3B34, 0xFF5B5563), iarr(0xFFF1E3C6, 0xFFE4BE8C, 0xFFD9D4CF, 0xFFC98563), Tree.ROUND),
    ALPINE(0xFFC5D3B4, 0xFF757481, 0xFF9DB98B, iarr(0xFF6B4330, 0xFF4F3A3A, 0xFFE9EEF0), iarr(0xFFF7F0E2, 0xFFB98556, 0xFFD8B78D), Tree.FIR),
    WARM(0xFFD8C184, 0xFF837A74, 0xFFB7B265, iarr(0xFFC9603A, 0xFFDB8248, 0xFF9E4B3A), iarr(0xFFFFF3DD, 0xFFF3C98B, 0xFFEFA98A, 0xFF9CC4C1), Tree.PALM),
    DESERT(0xFFE3B978, 0xFF9A8272, 0xFFCF9F5F, iarr(0xFFB9764A, 0xFFD39A64, 0xFF8A5A45), iarr(0xFFF0D2A0, 0xFFDDAE77, 0xFFF8E7C8), Tree.CACTUS),
    ICE(0xFFDCEBEF, 0xFFB6CBD6, 0xFFC8DDE6, iarr(0xFFD8222A, 0xFF2F6E8E, 0xFFE8832A), iarr(0xFFF7FBFC, 0xFFE5B93C, 0xFFBFD4DD), Tree.SPIKE),
    MEER(0xFFE2D3A0, 0xFF5B8A97, 0xFFBFD3A2, iarr(0xFFE8708A, 0xFFF0A04B, 0xFF7E6BC4), iarr(0xFFF7E8DC, 0xFFF6C9C0, 0xFFBFE3DC), Tree.CORAL),
    MOND(0xFFB4B3BD, 0xFF85848F, 0xFFA09FAB, iarr(0xFF4C6FA5, 0xFFD8622A, 0xFF6E6A78), iarr(0xFFF4F4F8, 0xFFD5D8E2, 0xFFE8DCC0), Tree.FLAG, .3f),
    HOELLE(0xFF6A3A38, 0xFF352A31, 0xFF7E3F33, iarr(0xFFD8222A, 0xFF3A2430, 0xFFF08A24), iarr(0xFF9A5A50, 0xFF7A4650, 0xFFB57A58), Tree.FLAME),
    SUESS(0xFFFBD3DE, 0xFFA8705A, 0xFFD9F0C8, iarr(0xFFE8455A, 0xFF7A4526, 0xFF8FD0C8), iarr(0xFFFFF4DC, 0xFFF6C98A, 0xFFFFD9E4), Tree.LOLLY),
    VELTHAR(0xFF6A5A9E, 0xFF3C3166, 0xFF3F9590, iarr(0xFF35C4B8, 0xFFE86AB0, 0xFFF2BE3A), iarr(0xFFE4DCF8, 0xFFB8A8E8, 0xFF8FD8D0), Tree.KRISTALL, .55f),
    WEIHNACHT(0xFFEAF2F6, 0xFF8E98AC, 0xFFD4E6E2, iarr(0xFFC2392E, 0xFF2E7A4A, 0xFFF7FBFC), iarr(0xFFB5743E, 0xFFC98A4C, 0xFFF4E4C4), Tree.CHRISTBAUM);

    val ground = ground.toInt()
    val street = street.toInt()
    val patch = patch.toInt()

    enum class Tree { ROUND, FIR, PALM, CACTUS, SPIKE, CORAL, FLAG, FLAME, LOLLY, KRISTALL, CHRISTBAUM }
}

private fun iarr(vararg c: Long) = IntArray(c.size) { c[it].toInt() }

/** sight: nur fuer Orte, die spaeter in den Atlas kamen. */
class City(val name: String, val joke: String, val sight: Sight? = null)
class Region(val name: String, val note: String, val theme: Theme, vararg val cities: City, val doom: Doom? = null)
class Continent(val name: String, vararg val regions: Region)
/**
 * index bestimmt die Schwierigkeit, nr zaehlt innerhalb der Weltreisen oder eines DLCs.
 * bosses: einer davon hat am Tag des Besuchs Dienst. place: Platz im Atlas, danach richten sich die Stargaeste.
 */
class Level(val index: Int, val city: City, val region: Region, val continent: Continent, val sight: Sight, val doom: Doom?, val bosses: List<Boss>, val dlc: Dlc? = null, val nr: Int = index, val hero: Hero? = null, val era: Era? = null, val place: Int = index, val look: Culture? = null, val trip: Int = -1) {
    /** Schluessel im Spielstand. DLCs deshalb nie umsortieren. */
    val key get() = if (dlc == null) 5000 + nr else 1100 + dlc.ordinal * 100 + nr
    /** Alte Staedte haben Stallungen, moderne Zoo oder Jahrmarkt. */
    val old get() = era?.old ?: (sight in OLD)
    /** Bauweise und Kleidung. */
    val culture by lazy { Culture.of(this) }
    private companion object { val OLD = setOf(Sight.SCHANZE, Sight.GOLDDACH, Sight.CUSCO, Sight.LUXOR, Sight.WEINGUT, Sight.BRAN, Sight.HAMELN, Sight.TELEGRAF, Sight.SALOON) }
}

enum class Boss(val title: String, val intro: String, val shot: String, vararg val lines: String, val magic: Magic? = null) {
    KRAUSE("Herr Krause, Ordnungsamt", "Sie wirbeln im Halteverbot!", "KNÖLLCHEN!", "Haben Sie dafür eine Genehmigung?", "Das macht 25 Euro!", "Ich notiere das!", "Zwischen 13 und 15 Uhr ist Ruhe!"),
    ZWERG("Gernot, der Gartenzwerg", "Runter von meinem Rasen!", "HARKE!", "Ich stand hier zuerst!", "Betreten verboten!", "Ich bin größer, als ich aussehe!"),
    LAMA("Kein Lama", "Ich bin KEIN Lama.", "SPUCKE!", "Alpaka? Frechheit!", "Ich spucke nicht. Ich niese.", "Sprich mit meinem Agenten!"),
    MUMIE("Mumie Müller", "4500 Jahre Schlaf. Und jetzt du.", "KLOPAPIER!", "Fünf Minuten noch!", "Wer hat hier gelüftet?", "Ich hab nichts drunter!"),
    KRAKE("Tintenfisch a. D.", "Ich kündige!", "TINTE!", "Acht Arme, acht Überstunden!", "Wo bleibt mein Zeugnis?", "Der Betriebsrat hört davon!"),
    KUH("Elsa, nachtragend", "Du hast mich 1996 fallen lassen.", "FLADEN!", "Muh. Im Ernst: muh.", "Ich vergesse nie!", "Milch gibt es heute nicht!"),
    KAISER("Kaiserpinguin. Echter Kaiser.", "Knie nieder! Kann ich selbst nicht.", "FISCH!", "Nööt, Untertan!", "Ein Volk, null Knie!", "Wo ist mein Frack? Ach."),
    HAI("Hai mit Rechtsschutz", "Mein Anwalt ist auch ein Hai.", "KLAGE!", "Das wird teuer!", "Einspruch!", "Wir sehen uns vor Gericht!"),
    MANN("Der Mann im Mond", "Besetzt. Seit 1969.", "SPÜLUNG!", "Die Aussicht war besser ohne dich!", "Hier hört dich niemand spülen!", "Houston, kein Papier!"),
    OMA("Des Teufels Großmutter", "Du bist ja ganz dünn!", "NACHSCHLAG!", "Hast du eine Jacke dabei?", "Es ist noch Suppe da!", "In meinem Alter hat man noch gehauen!"),
    MASCHINE("Waschmaschine, Schleudergang", "Noch 1 Minute. Seit 40 Minuten.", "SOCKE!", "E18! E18!", "Flusensieb voll!", "Eine Socke behalte ich!"),
    // Epochen
    MAMMUT("Doktor Mammut", "Den Stock ziehe ich NICHT.", "PILLE!", "Machen Sie mal Mäh!", "Privatpatient oder Neandertaler?", "Das wächst sich raus!", magic = Magic.EIS),
    RA("Ra, Sonnengott in Teilzeit", "Ich mache hier das Wetter!", "SONNENBRAND!", "Schau mich nicht direkt an!", "Lichtschutzfaktor Null!", "Ab 19 Uhr hab ich frei!", magic = Magic.FEUER),
    ZEUS("Zeus, Blitzableiter außer Dienst", "Wetter ist CHEFSACHE!", "WOLKE!", "Ich war mal ein Schwan!", "Hera darf nichts wissen!", "Blitz! Donner! Unterhalt!", magic = Magic.BLITZ),
    JUPITER("Jupiter, völlig anderer Gott", "Ich bin NICHT Zeus!", "LORBEER!", "Zufällig auch mit Blitz!", "Mein Bart ist römisch!", "Anwalt! Auf Latein!", magic = Magic.BLITZ),
    THOR("Thor mit Hammer", "Alles, was ich habe, ist ein Hammer.", "HAMMER!", "Und du bist ein Nagel!", "Wer hat meine Ziegen?", "Met! Dann Hammer!", magic = Magic.BLITZ),
    PESTDOKTOR("Doktor Schnabel", "Aderlass hilft. Mir.", "BLUTEGEL!", "Sagen Sie Aaah. Lauter!", "Kräuter in den Schnabel!", "Das ist nur ein Dämon im Knie!", magic = Magic.FEUER),
    FEDERSCHLANGE("Die Gefiederte Schlange", "Wind? Hab ICH erfunden!", "FEDER!", "Zisch. Und Piep.", "Ich mausere gerade!", "Kakao für alle! Außer dir!", magic = Magic.BLITZ),
    GUILLOTINE("Madame Guillotine", "Einmal Spitzen schneiden?", "KUCHEN!", "Kopf hoch! Danke.", "Der Nächste, bitte!", "Ich nehme dich nicht für voll. Nur zu drei Vierteln.", magic = Magic.FEUER),
    SHERIFF("Sheriff Zwölf-Uhr-Fünf", "Du bist zu spät.", "KUGEL!", "Zieh! Also, nicht so!", "Mein Pferd kündigt!", "Die Stadt ist zu klein. Jetzt noch mehr.", magic = Magic.METEOR),
    DETEKTIV("Detektiv ohne Fall", "Der Täter war der Wind. Elementar.", "LUPE!", "Sie waren zuletzt überall!", "Mein Tee ist weg!", "Ich kombiniere: Aua!", magic = Magic.FEUER),
    BULLE("Börsenbulle, abgestürzt", "KAUFEN! VERKAUFEN! MUH!", "AKTIE!", "Der Markt regelt dich!", "Ich bin zu groß zum Umfallen!", "Kurs: nach unten!", magic = Magic.METEOR),
    GRENZER("Grenzbeamter, überfordert", "Gilt das ab sofort? Unverzüglich?", "STEMPEL!", "Haben Sie was zu verzollen?", "Ich ruf mal an!", "Schilder! Wo sind die Schilder!", magic = Magic.METEOR),
    FEUER("Das Feuer, frisch erfunden", "Mich kann man nicht zurückgeben!", "FUNKEN!", "Wer hat hier Holz?", "Ich bin noch in der Testphase!", "Nicht pusten! Nicht PUSTEN!", magic = Magic.FEUER),
    HOEHLENBAER("Höhlenbär, geweckt", "Es ist FEBRUAR!", "HONIGTOPF!", "Wer hat an meiner Höhle geklopft?", "Noch fünf Wochen!", "Ich war das Fell. Jetzt bin ich sauer!", magic = Magic.EIS),
    ANUBIS("Anubis, Waage defekt", "Dein Herz wiegt nichts. Bist du leer?", "GEWICHT!", "Bitte einzeln auf die Waage!", "Mumie to go!", "Ich bin KEIN Schoßhund!", magic = Magic.METEOR),
    BASTET("Bastet, Katze mit Personal", "Das stand auf MEINEM Tisch.", "VASE!", "Ich schubse alles runter. Auch dich.", "Füttern! Nein, das nicht!", "Drei Stunden Audienz. Ich schlafe dabei.", magic = Magic.FEUER),
    ATHENE("Athene, hat es kommen sehen", "Weisheit sagt: Geh weg.", "EULE!", "Ich habe einen Plan. Und einen Speer.", "Meine Eule hat Abitur!", "Taktisch gesehen bist du Luft.", magic = Magic.BLITZ),
    HADES("Hades, Kellerbewohner", "Wer trampelt da oben?", "HAUSSCHLÜSSEL!", "Bei mir ist es wenigstens windstill!", "Der Hund hat drei Köpfe und einen Napf!", "Immer kriege ICH den Keller!", magic = Magic.FEUER),
    MARS("Mars, bringt verbrauchte Energie", "Endlich ist hier was los!", "SPEER!", "Links, zwo, drei, WUSCH!", "Ich habe einen ganzen Monat!", "Rückzug? Ist das Latein?", magic = Magic.METEOR),
    BACCHUS("Bacchus, Traubensaft-Sommelier", "Fruchtig im Abgang. Wie du gleich.", "TRAUBE!", "Einer geht noch!", "Der Jahrgang war 80. Also jetzt!", "Wer dreht hier das Zimmer?", magic = Magic.FLUT),
    ODIN("Odin, einäugig unterwegs", "Ich hab ein Auge auf dich. Das eine.", "RABE!", "Hugin! Munin! Fass!", "Das andere Auge war es wert!", "Wer hat mein Pferd gezählt? Acht Beine!", magic = Magic.METEOR),
    LOKI("Loki, war es nicht", "Das war ich nicht. Das auch nicht.", "TRICK!", "Schau mal, hinter dir!", "Ich war mal eine Stute. Lange Geschichte!", "April, April! Es ist Oktober!", magic = Magic.FEUER),
    GEVATTER("Gevatter Tod, überarbeitet", "Nicht auch noch du. Ich hab Überstunden.", "FORMULAR!", "Nummer ziehen, bitte!", "Seit 1347 kein freier Tag!", "Die Sense ist im Service!", magic = Magic.EIS),
    REGENGOTT("Der Regengott, sehr nass", "Niederschlag mache ICH.", "TROPFEN!", "Plitsch heißt: verschwinde!", "Ich hab vier Krüge. Alle voll!", "Regen quer? Wer macht denn so was?", magic = Magic.FLUT),
    VERNUNFT("Göttin der Vernunft", "Ein Tornado mit Gesicht. Unlogisch.", "FACKEL!", "Freiheit! Gleichheit! Windstille!", "Der neue Kalender hat zehn Tage!", "Ich bin gewählt! Glaube ich!", magic = Magic.BLITZ),
    DAMPFLOK("Die 12-Uhr-10, verspätet", "TUUUT! Nächster Halt: DU!", "KOHLE!", "Bitte zurücktreten!", "Verzögerungen im Betriebsablauf!", "Ich brauche keine Schienen! Doch!", magic = Magic.FEUER),
    MAJESTAET("Ihre Majestät, nicht amüsiert", "Wir sind nicht amüsiert.", "TEETASSE!", "Man verneigt sich! Auch als Wind!", "Wir hatten gerade Scones!", "Wo ist Unser Empire hin? Ach, da oben!", magic = Magic.BLITZ),
    BOERSENBAER("Börsenbär, übel gelaunt", "Alles fällt. Ich hab's gesagt.", "VERLUST!", "Ich brumme auf hohem Niveau!", "Der Bulle hat angefangen!", "Honig: minus neunzig Prozent!", magic = Magic.EIS),
    ZWEITAKTER("Zweitakter, 13 Jahre bestellt", "Reng-teng-teng! Endlich ausgeliefert!", "AUSPUFF!", "Ich bin aus Pappe. Und aus Prinzip!", "Ersatzteil: Damenstrumpf!", "Von null auf hundert: vielleicht!", magic = Magic.FEUER),
    KI("KI 9000", "Es tut mir leid. Ich kann dich nicht wehen lassen.", "CAPTCHA!", "Bist du ein Roboter?", "Wähle alle Bilder mit Sturm!", "Als Sprachmodell haue ich zu!", magic = Magic.BLITZ),
    POSEIDON("Poseidon, Bademeister", "Vom Beckenrand SPRINGEN verboten!", "BADEKAPPE!", "Ohne Seepferdchen kommst du hier nicht rein!", "Wer hat ins Meer … ALLE!", "Mein Dreizack ist eine Grillgabel!", magic = Magic.FLUT),
    WEIHNACHTSMANN("Der Weihnachtsmann, auf Diät", "Ich hab seit Januar KEINEN Keks.", "GESCHENK!", "Du stehst auf der sehr unartigen Liste!", "Ho. Ho. Hunger.", "Umtausch nur mit Kassenbon!", magic = Magic.EIS),
    KRAMPUS("Krampus, Teilzeit", "Ich mach hier die schlechte Hälfte.", "RUTE!", "Warst du brav? Rhetorische Frage!", "Der Rote kriegt Kekse. Ich krieg Rücken!", "In den Sack mit dir! Ist nur Luft drin!", magic = Magic.FEUER),
    GANS("Die Weihnachtsgans, nachtragend", "Dieses Jahr esse ICH euch.", "KLOSS!", "Mit Rotkohl? DU mit Rotkohl!", "SCHNATTER heißt Rache!", "Bei 180 Grad war ich in Kur!", magic = Magic.FEUER),
    WOLKE("Die Cloud", "Deine Daten? Ich hab nur Regen.", "BACKUP!", "Ich bin doch nur der Computer von jemand anderem!", "Speicher voll. Wind auch.", "Synchronisiere Ärger!", magic = Magic.BLITZ),
    VELTHAR("Velthar, eine ganze Welt", "Kleiner Pups. Ich bin der BODEN, auf dem du stehst.", "KONTINENT!", "Alle Götter wohnen in mir!", "Ich drehe mich nur für mich!", "Wer mich zerbricht, muss mich auch fegen!", "Das Alpaka hatte recht. Du bist … Wind.", magic = Magic.METEOR)
}

object World {
    val continents = listOf(
        Continent("Europa",
            Region("Ruhrgebiet", "Merkt den Unterschied erst morgen", Theme.MILD,
                City("Bottrop", "Hier parkt heute keiner mehr."),
                City("Wanne-Eickel", "Zwei Orte, ein Abwasch."),
                City("Gelsenkirchen", "Abstieg ist hier Tradition.")),
            Region("Alpen", "Bergluft, jetzt mit Bergen drin", Theme.ALPINE,
                City("Garmisch", "Der Almabtrieb geht heute aufwärts."),
                City("Innsbruck", "Föhn war gestern."),
                City("Zermatt", "Autofrei. Gleich auch hausfrei."))),
        Continent("Nordamerika",
            Region("Große Ebenen", "Heimspiel", Theme.WARM,
                City("Dodge City", "Get the Dodge out of here."),
                City("Wichita", "Toto, wir sind schuld."),
                City("Omaha", "Das Steak kommt heute geflogen.")),
            Region("Ostküste", "Zugig", Theme.MILD,
                City("Boston", "Diesmal fliegt mehr als Tee."),
                City("New York", "Schläft nie. Liegt gleich."),
                City("Miami", "Haie bringen wir selbst mit."))),
        Continent("Südamerika",
            Region("Anden", "Dünne Luft, dicker Wirbel", Theme.ALPINE,
                City("Cusco", "Lamas zählen nicht als Ziegen. Sagen die Ziegen."),
                City("Quito", "Mittelpunkt der Welt. Kurz."),
                City("La Paz", "Die Seilbahn fährt jetzt im Kreis.")),
            Region("Atlantikküste", "Mit Meerblick, ohne Wände", Theme.WARM,
                City("Montevideo", "Der Grill bleibt an."),
                City("Buenos Aires", "Heißt gute Lüfte. Na ja."),
                City("Rio de Janeiro", "Alle Arme hoch."))),
        Continent("Afrika",
            Region("Niltal", "4500 Jahre gehalten. Bis eben.", Theme.DESERT,
                City("Assuan", "Dieser Damm hält alles. Fast alles."),
                City("Luxor", "Die Mumien wickeln sich aus."),
                City("Kairo", "Stau löst sich auf. In Luft.")),
            Region("Kapregion", "Wind war hier schon erfunden", Theme.WARM,
                City("Knysna", "Elefanten bitte anleinen."),
                City("Stellenbosch", "Der Wein atmet jetzt auch."),
                City("Kapstadt", "Tisch ist gleich abgeräumt."))),
        Continent("Asien",
            Region("Monsunküste", "Regenschirm zwecklos", Theme.WARM,
                City("Mumbai", "Der Zug ist voll. Der Wirbel nicht."),
                City("Bangkok", "Tuk-Tuk-Tuk-Tuk-Weg."),
                City("Ho-Chi-Minh-Stadt", "Neun Millionen Roller in der Luft.")),
            Region("Pazifikrand", "Pünktlich verwüstet", Theme.MILD,
                City("Osaka", "Tintenfisch gibt es hier sonst am Spieß."),
                City("Seoul", "Bis in die letzte Etage."),
                City("Tokio", "Endlich mal keine Echse."))),
        Continent("Ozeanien",
            Region("Outback", "Nichts da. Gleich weniger.", Theme.DESERT,
                City("Coober Pedy", "Wohnen unterirdisch. Schlau."),
                City("Broken Hill", "Der Name war eine Einladung."),
                City("Alice Springs", "Nicht nur Alice.")),
            Region("Südsee", "Postkarte retour an Absender", Theme.WARM,
                City("Apia", "Badeschluss."),
                City("Suva", "Kokosnüsse sind auch Munition."),
                City("Auckland", "Hier wollte man eigentlich hinflüchten."))),
        Continent("Antarktis",
            Region("Schelfeis", "Warum sind hier Kinder?", Theme.ICE,
                City("Neumayer-Station", "Die Wetterstation meldet: dich."),
                City("Halley-Station", "Steht auf Stelzen. Noch."),
                City("McMurdo-Station", "Einziger Geldautomat weit und breit.")),
            Region("Polplateau", "Warum sind hier Ziegen?", Theme.ICE,
                City("Dome Fuji", "Minus 54 Grad, gefühlt egal."),
                City("Concordia", "Eintracht. Bis eben."),
                City("Südpol", "Ab hier geht alles nach Norden."))),
        Continent("Atlantis",
            Region("Flachwasser", "Wie kommt hier Wind hin?", Theme.MEER,
                City("Seegurkingen", "Zieht sich. Wie die Gurke."),
                City("Bad Salzig", "Kurort. Kur ist vorbei."),
                City("Untergang", "Gegründet 1912.")),
            Region("Tiefsee", "Handy bitte abtrocknen", Theme.MEER,
                City("Druckhausen", "Alles etwas platt hier."),
                City("Flunder an der Knatter", "Liegt sowieso schon flach."),
                City("Atlantis-Mitte", "War schon mal weg. Kennt das."))),
        Continent("Mond",
            Region("Vorderseite", "Kein Wind möglich. Eigentlich.", Theme.MOND,
                City("Kraterhausen", "Loch gebucht, Loch bekommen."),
                City("Staubingen", "Hier wischt seit Milliarden Jahren keiner."),
                City("Käsingen", "Er ist wirklich aus Käse.")),
            Region("Rückseite", "Kein Netz", Theme.MOND,
                City("Funkloch-Süd", "Wie Brandenburg, nur mit Empfang."),
                City("Leere-Ost", "Nichts los. Gleich nichts da."),
                City("Hinterm Mond", "Und der Nachbar wohnt gleich dahinter."))),
        Continent("Hölle",
            Region("Vorhölle", "Bitte Nummer ziehen", Theme.HOELLE,
                City("Wartezimmer", "Die Zeitschriften sind von 1987."),
                City("Warteschleife", "Ihr Unwetter ist uns wichtig."),
                City("Montagmorgen", "Dagegen hilft nur Abriss.")),
            Region("Ganz unten", "Heiß, aber trockene Hitze", Theme.HOELLE,
                City("Elternabend", "Wer macht den Kuchen?"),
                City("Steuererklärung", "Bitte Belege festhalten."),
                City("Druckerei", "PC LOAD LETTER. Niemand weiß warum."))),
        Continent("Schlaraffenland",
            Region("Zuckerküste", "Diabetes mit Meerblick", Theme.SUESS,
                City("Puddingen", "Bausubstanz: wackelig."),
                City("Bad Krokant", "Knuspert beim Einsturz."),
                City("Karies-Süd", "Partnerstadt von Bohrer.")),
            Region("Nachtisch", "Einer geht noch", Theme.SUESS,
                City("Sahnestedt", "Der Wirbel schlägt sie steif."),
                City("Omas Küche", "Du bleibst, bis der Teller leer ist."),
                City("Dein Handy", "Bitte jetzt gut festhalten."))),
        Continent("Weihnachtswelt",
            Region("Lebkuchenland", "Seit September im Regal", Theme.WEIHNACHT,
                City("Lamettahausen", "Früher war mehr. Gleich ist gar nichts.", Sight.CHRISTBAUM),
                City("Bad Plätzchen", "Vanillekipferl kippen um. Steht ja drin.", Sight.LEBKUCHEN),
                City("Klebeband-Süd", "Den Anfang vom Tesafilm hat noch keiner gefunden.", Sight.GESCHENKE), doom = Doom.BESCHERUNG),
            Region("Nordpol-Werkstatt", "Betriebsrat: ein Rentier", Theme.WEIHNACHT,
                City("Wichtelstadt", "Achtstundentag. Am Stück. Seit 1823.", Sight.NUSSKNACKER),
                City("Rentierhausen", "Rudolf steht im Halteverbot. Mit Blinklicht.", Sight.SCHLITTEN),
                City("Heiligabend", "Alle streiten schon. Du störst kaum.", Sight.SCHNEEMANN), doom = Doom.BESCHERUNG)),
        Continent("Velthar",
            Region("Götterviertel", "Reihenhäuser für Unsterbliche", Theme.VELTHAR,
                City("Götterdorf", "Reihenhäuser. Aber mit Blitzableiter.", Sight.WELTENTOR),
                City("Nektarhausen", "Ambrosia ist aus. Gleich sind es alle.", Sight.NEKTAR),
                City("Wolkenkuckucksheim", "Kuckuck weg, Heim gleich auch.", Sight.WOLKENHEIM), doom = Doom.WELTGERICHT),
            Region("Innenwelt", "Hier wird die Welt gemacht. Mit Restteilen.", Theme.VELTHAR,
                City("Weltenschmiede", "Deine Welt? Montagsproduktion.", Sight.SCHMIEDE),
                City("Hoher Rat", "Seit Äonen kein Beschluss. Heute schon.", Sight.THRON),
                City("Herz von Velthar", "Bitte nicht anfassen. Zu spät.", Sight.WELTHERZ), doom = Doom.WELTGERICHT)),
    )
    const val ATLANTIS = 7; const val WEIHNACHT = 11; const val VELTHAR = 12

    /** Der Atlas: 66 Orte von heute, dann Weihnachtswelt und Velthar. Bereist wird die Welt nach dem Plan in Tour.kt. */
    val atlas: List<Level> = buildList {
        for (c in continents) for (r in c.regions) for (city in r.cities) add(Level(size, city, r, c, city.sight ?: Sight.entries[size], if (size % 3 != 1) null else r.doom ?: Doom.entries[size / 3], emptyList()))
    }
    val trips: List<Trip> by lazy { Route.trips() }
    val levels: List<Level> by lazy { trips.flatMap { it.levels } }
    const val PER_CONTINENT = 6
}

enum class Up(val title: String, val desc: String, val baseCost: Int, val absurd: Boolean) {
    KINDER("Kinder", "Einsaugen, ausspucken. Menschen fallen in Schockstarre, Ziegen lachen und schenken dir Puste.", 60, true),
    REIFEN("Autoreifen", "Rollen los und lassen Gehirne platzen. Profil: 1,6 mm.", 70, true),
    HAIE("Haie", "Beißen Häuser. Das Meer vermissen sie nicht.", 80, true),
    TINTE("Tintenfische", "Acht Ohrfeigen gleichzeitig. Tinte legt den Wetterdienst lahm.", 110, true),
    DIXI("Dixi-Klos", "Besetzt. Bis zum Aufprall.", 130, true),
    OMAS("Omas", "Steigen aus und hauen mit der Handtasche auf Häuser.", 90, true),
    KUEHE("Kühe", "Fliegen zuerst. Landen danach.", 120, true),
    TUBA("Blaskapelle", "Uff. Ta. Alles im Umkreis fällt um.", 140, true),
    GROESSE("Dicke Luft", "Mehr Umfang, mehr Wumms.", 45, false),
    TEMPO("Rückenwind", "Schneller da, schneller weg.", 40, false),
    PUSTE("Raucherlunge, geheilt", "Mehr Puste für lange Abrisse.", 40, false);

    fun cost(level: Int): Int {
        var c = baseCost.toDouble()
        repeat(level) { c *= 1.75 }
        return (c / 5).toInt() * 5
    }

    companion object { const val MAX = 10 }
}
