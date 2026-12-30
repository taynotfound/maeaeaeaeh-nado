package com.taynotfound.maehnado

/** Wahrzeichen. Die ersten 66 gehoeren der Reihe nach zu den Orten der Weltkarte. */
enum class Sight(val title: String) {
    TETRAEDER("Der Tetraeder auf der Halde"), CRANGE("Das Riesenrad der Cranger Kirmes"), HERKULES("Herkules auf dem Nordsternturm"),
    SCHANZE("Die Skisprungschanze"), GOLDDACH("Das Goldene Dachl"), MATTERHORN("Das Matterhorn"),
    SALOON("Der Saloon an der Front Street"), KEEPER("Der Wächter der Ebenen"), BRUECKE("Die geschwungene Fußgängerbrücke"),
    CUSTOM("Der Uhrturm am Hafen"), FREIHEIT("Die Freiheitsstatue und das Hochhaus dahinter"), ARTDECO("Das Art-déco-Hotel"),
    CUSCO("Die Kathedrale auf Inkamauern"), MITTE("Das Denkmal am Äquator"), SEILBAHN("Die Seilbahn vor dem Illimani"),
    SALVO("Der Palacio Salvo"), OBELISK("Der Obelisk"), CHRISTUS("Der Mann mit den offenen Armen auf dem Berg"),
    DAMM("Der Hochdamm mit Lotusturm"), LUXOR("Der Tempel von Luxor"), PYRAMIDEN("Pyramiden mit Sphinx"),
    HEADS("Die Felsen an der Lagune"), WEINGUT("Das Weingut mit Giebel"), TAFELBERG("Der Tafelberg"),
    GATEWAY("Das Tor am Hafen"), WATARUN("Der Tempel der Morgenröte"), BITEXCO("Der Turm mit Landeplatz"),
    OSAKA("Die Burg von Osaka"), NAMSAN("Der Turm auf dem Namsan"), TOKYOTOWER("Der rot-weiße Turm"),
    WINCH("Die große Winde"), BANK("Die viel zu große Bank"), TELEGRAF("Die Telegrafenstation"),
    UHRAPIA("Der Uhrturm am Kreisel"), SUVA("Das Regierungsgebäude"), SKYTOWER("Der Sky Tower"),
    NEUMAYER("Die Station auf Stelzen"), HALLEY("Die Raupe aus Modulen"), MCMURDO("Der Golfball auf dem Hügel"),
    BOHRTURM("Der Eisbohrer"), CONCORDIA("Zwei Türme in der Kälte"), POL("Der Pol, mit Kugel und Fahnen"),
    GURKE("Die Große Seegurke"), SALZ("Das Salzstreuer-Denkmal"), BUG("Der Bug von 1912"),
    AMBOSS("Der Amboss"), FLUNDER("Die Flunder"), ATLANTIS("Der Palast von Atlantis"),
    KRATER("Das Loch mit Aussicht"), SAUGER("Der Staubsauger"), KAESE("Der Käse"),
    SCHUESSEL("Die Schüssel ohne Empfang"), NICHTS("Das Denkmal für nichts"), RAKETE("Die geparkte Rakete"),
    NUMMER("Der Nummernzieher"), HOERER("Der Telefonhörer"), KAFFEE("Die leere Kaffeetasse"),
    STUHL("Der viel zu kleine Stuhl"), ORDNER("Der Aktenordnerturm"), DRUCKER("Der Drucker"),
    PUDDING("Der Pudding"), KEKS("Der Keksturm"), ZAHN("Der letzte Zahn"),
    TORTE("Die Torte"), TOPF("Omas Topf"), HANDY("Dein Handy"),
    // Nur in den DLCs
    EIFFEL("Der Eiffelturm"), FERNSEHTURM("Der Fernsehturm"), BRAN("Das Schloss in den Karpaten"), HAMELN("Das Haus des Rattenfängers"),
    CASINO("Das Casino"), DOM("Der Dom, endlich fertig"), BIGBEN("Die große Uhr"),
    STEINKREIS("Der Steinkreis"), KARNAK("Die Säulenhalle"), PARTHENON("Der Parthenon"), KOLOSSEUM("Das Kolosseum"), STABKIRCHE("Drachenboot und Stabkirche"),
    BAUSTELLE("Der Dom, seit 101 Jahren Baustelle"), TEMPLO("Der große Stufentempel"), BASTILLE("Die Bastille"), CHRYSLER("Der Turm mit der Krone"), BRANDENBURG("Das Brandenburger Tor"),
    NEO("Das schwebende Rathaus")
}

/** Zauber von Goettern und Weltuntergaengen. Er kuendigt sich mit einem Ring am Boden an. */
enum class Magic(val col: Int) { BLITZ(0xFFFFE45C.toInt()), METEOR(0xFFFF7A2E.toInt()), FEUER(0xFFFF4A2A.toInt()), FLUT(0xFF4FB4E0.toInt()), EIS(0xFFBFE9FA.toInt()) }
class Strike(val x: Float, val y: Float, val kind: Magic, val r: Float, val delay: Float, val by: Side) { var age = 0f; var done = false }

enum class Form { REITER, SCHLANGE, RIESE, BESTIE, KRAKE, WELS, VOGEL, DREIBEIN, KOMET, FENSTER, DIAET }

/**
 * Weltuntergaenge. Jede Gegend hat ihren eigenen, nach alten Sagen, Romanen oder Behoerdenlogik.
 * Der Sturm hat aber noch Termine und muss ihn absagen.
 */
enum class Doom(val title: String, val intro: String, val gone: String, val form: Form, val magic: Magic, col: Long) {
    // Je Region der Weltkarte einer
    REITER("Die vier Reiter", "Hunger, Krieg, Tod und Dieter.", "Dieter hat Rücken.", Form.REITER, Magic.FEUER, 0xFFB03A3A),
    PERCHTEN("Die wilde Jagd", "Buh. In den Raunächten. Mit Glocken.", "Glocke kaputt.", Form.REITER, Magic.EIS, 0xFF5A6A8A),
    PROPHET("Weltuntergang, Ersatztermin", "Diesmal stimmt das Datum!", "Neuer Termin: Dienstag.", Form.KOMET, Magic.METEOR, 0xFFE07A2E),
    ALTER("Der sehr Große Alte", "Ich schlief. Wer war das?", "Noch fünf Äonen, bitte.", Form.KRAKE, Magic.FLUT, 0xFF4E8A6A),
    UMKEHR("Pachakuti, die Weltwende", "Oben ist jetzt unten. Festhalten!", "Mir ist schlecht.", Form.RIESE, Magic.METEOR, 0xFFC9A24A),
    JAGUAR("Der Himmelsjaguar", "Den Mond hatte ich schon. Lecker.", "Haarballen!", Form.BESTIE, Magic.BLITZ, 0xFFE8A23A),
    APOPHIS("Apophis, der Sonnenfresser", "Licht aus. Mund auf.", "Sonne war zu heiß.", Form.SCHLANGE, Magic.FEUER, 0xFF7A4A9A),
    ADAMASTOR("Adamastor, Riese vom Kap", "MEIN Kap! MEIN Sturm!", "Ich steh dann wieder als Berg.", Form.RIESE, Magic.FLUT, 0xFF7A8A92),
    RAHU("Rahu, Kopf ohne Bauch", "Ich schlucke die Sonne. Sie fällt hinten raus.", "Kein Magen, kein Problem.", Form.KOMET, Magic.FEUER, 0xFF8A4A6A),
    NAMAZU("Namazu, der Bebenwels", "Ich dreh mich nur kurz um.", "Bin ja schon ruhig.", Form.WELS, Magic.METEOR, 0xFF5A6A72),
    BUNYIP("Der Bunyip", "Wasserloch besetzt!", "Ich geh wieder gurgeln.", Form.BESTIE, Magic.FLUT, 0xFF5A7A4A),
    WHEKE("Te Wheke, Riesenkrake", "Acht Arme, ein Untergang.", "Acht Arme, acht Gipse.", Form.KRAKE, Magic.FLUT, 0xFFC2417A),
    FIMBUL("Fimbulwinter", "Drei Winter am Stück. Ohne Heizung.", "Tauwetter. Mist.", Form.BESTIE, Magic.EIS, 0xFF9AB8D0),
    SCHOGG("Das Ding unterm Eis", "Tekeli-li! Heißt: Moin.", "Zurück in den Froster.", Form.KRAKE, Magic.EIS, 0xFF3A4A5A),
    POSEIDON("Poseidons Rohrbruch", "Atlantis sinkt. Nochmal!", "Klempner ist bestellt.", Form.RIESE, Magic.FLUT, 0xFF2F9AA0),
    LEVIATHAN("Leviathan", "Ich bin das Ende. Und sehr lang.", "Ich hab 'nen Knoten.", Form.SCHLANGE, Magic.FLUT, 0xFF2F6E8E),
    MONDFALL("Der Mond fällt auf den Mond", "Geht nicht? Guck halt.", "Physik hat gewonnen.", Form.KOMET, Magic.METEOR, 0xFFC8C6D0),
    SELENIT("Mondkalb, sehr groß", "Muh. Aber luftleer.", "… (hört man nicht)", Form.BESTIE, Magic.METEOR, 0xFF9A9AB0),
    ENGEL("Der Himmel macht Inventur", "Hölle, aufräumen! SOFORT!", "Halleluja, Feierabend.", Form.VOGEL, Magic.BLITZ, 0xFFFFF4D0),
    PRUEFUNG("Die Betriebsprüfung", "Belege der letzten Ewigkeit, bitte.", "Verjährt.", Form.FENSTER, Magic.FEUER, 0xFF8A8078),
    DIAET("Die Große Diät", "Ab morgen nur noch Gurke.", "Ein Stück geht noch.", Form.DIAET, Magic.FLUT, 0xFF6FBF5A),
    ZAHNFEE("Die Zahnfee, abrechnend", "Alle Zähne. Alle. Jetzt.", "Zuckerschock!", Form.VOGEL, Magic.BLITZ, 0xFFF0B8E0),
    // Epochen
    EISZEIT("Eiszeit, Teil zwei", "Wer friert, war Dinosaurier.", "Klima wandelt sich.", Form.BESTIE, Magic.EIS, 0xFFA8C8DC),
    TITANEN("Aufstand der Titanen", "Olymp? Gehörte mal uns!", "Zurück in den Keller.", Form.RIESE, Magic.METEOR, 0xFF9A6A4A),
    VULKAN("Vulcanus schlägt durch", "Esse zu heiß. Rom zu nah.", "Ofen aus.", Form.RIESE, Magic.FEUER, 0xFFD8502A),
    RAGNAROEK("Ragnarök", "Der Wolf ist los. Der große.", "Sitz! Braver Weltuntergang.", Form.BESTIE, Magic.EIS, 0xFF5A5A6A),
    PEST("Die vier Reiter, Original", "Schwarzer Tod, Schwarzbrot, Schwarzgeld, Dieter.", "Dieter lahmt.", Form.REITER, Magic.FEUER, 0xFF3A3A44),
    SONNE5("Die Fünfte Sonne geht aus", "Vier waren schon kaputt.", "Birne gewechselt.", Form.KOMET, Magic.FEUER, 0xFFF2B53A),
    SINTFLUT("Nach uns die Sintflut", "Ihr habt sie ja bestellt.", "Stöpsel gezogen.", Form.SCHLANGE, Magic.FLUT, 0xFF3F8FC0),
    GEISTER("Geisterreiter am Himmel", "Jippie-ja-buh!", "Pferd hat Feierabend.", Form.REITER, Magic.BLITZ, 0xFF9AD0C8),
    DREIBEIN("Dreibeiner vom Mars", "ULLA! Habt ihr Schnupfen?", "HATSCHI. Oh nein.", Form.DREIBEIN, Magic.FEUER, 0xFFB8C0C4),
    AFFE("Affe auf Turmsuche", "Welcher ist der höchste?", "Höhenangst!", Form.RIESE, Magic.METEOR, 0xFF5A4030),
    KNOPF("Der Rote Knopf", "Wer hat da drauf gesessen?", "War nur die Klospülung.", Form.KOMET, Magic.METEOR, 0xFFD8222A),
    UPDATE("Updates werden installiert", "Schalten Sie die Welt nicht aus. 3 %.", "Neustart erforderlich.", Form.FENSTER, Magic.BLITZ, 0xFF2F6ED8);
    val col = col.toInt()
}

/** Bauweise einer Epoche. */
enum class Style { NEU, HUETTE, LEHM, LANGHAUS, FACHWERK }

/** Ein Ort zu einer Zeit. walls und guards: womit die Leute sich wehren. */
enum class Era(val year: String, val city: String, val joke: String, val theme: Theme, val sight: Sight, val boss: Boss, val doom: Doom, val style: Style,
    val guards: Int, val walls: Int, val twist: String, val shout: String, vararg val sides: Side) {
    STEINZEIT("10 000 v. Chr.", "Höhlenhausen", "Hier wollte schon mal einer den Stock nicht ziehen.", Theme.ALPINE, Sight.STEINKREIS, Boss.MAMMUT, Doom.EISZEIT, Style.HUETTE, 7, 0, "Alle haben Keulen. Keiner einen Plan.", "KEULE!", Side.RATTEN, Side.ZIEGE),
    THEBEN("1250 v. Chr.", "Theben", "Sand ist hier Baustoff, Währung und Mittagessen.", Theme.DESERT, Sight.KARNAK, Boss.RA, Doom.APOPHIS, Style.LEHM, 3, 10, "Kleine Sandmauern lenken dich ab. Viele kleine.", "SANDMAUER!", Side.ZOMBIES, Side.SEUCHE),
    ATHEN("432 v. Chr.", "Athen", "Erst Demokratie, dann Durchzug.", Theme.WARM, Sight.PARTHENON, Boss.ZEUS, Doom.TITANEN, Style.LEHM, 5, 5, "Zeus wirft Blitze. Weg vom gelben Ring!", "PHALANX!", Side.KRIEG, Side.LAMAS),
    ROM("80 n. Chr.", "Rom", "Alle Wege führen gleich woandershin.", Theme.WARM, Sight.KOLOSSEUM, Boss.JUPITER, Doom.VULKAN, Style.LEHM, 12, 4, "Die Legion steht in Reihe. Und wirft.", "SCHILDKRÖTE!", Side.REICHE, Side.KRIEG),
    HAITHABU("950", "Haithabu", "Endlich plündert mal jemand die Wikinger.", Theme.ALPINE, Sight.STABKIRCHE, Boss.THOR, Doom.RAGNAROEK, Style.LANGHAUS, 9, 3, "Thor hat einen Hammer. Du bist der Nagel.", "SCHILDWALL!", Side.ZIEGE, Side.KRIEG),
    KOELN1349("1349", "Köln", "Der Dom ist bald fertig. In 531 Jahren.", Theme.MILD, Sight.BAUSTELLE, Boss.PESTDOKTOR, Doom.PEST, Style.FACHWERK, 5, 6, "Die Seuche hat Heimvorteil. Bader hilft nicht.", "STADTMAUER!", Side.SEUCHE, Side.RATTEN),
    TENOCHTITLAN("1500", "Tenochtitlan", "Stadt im See. Praktisch zum Abwaschen.", Theme.WARM, Sight.TEMPLO, Boss.FEDERSCHLANGE, Doom.SONNE5, Style.LEHM, 8, 5, "Die Sonne braucht Hilfe. Du nicht.", "DAMM ZU!", Side.ZIEGE, Side.HOERNCHEN),
    PARIS1789("1789", "Paris", "Sollen sie doch Wind essen.", Theme.MILD, Sight.BASTILLE, Boss.GUILLOTINE, Doom.SINTFLUT, Style.FACHWERK, 11, 9, "Barrikaden! Das Volk übt schon mal.", "BARRIKADE!", Side.REICHE, Side.KRIEG),
    DODGE1876("1876", "Dodge City", "Zwölf Uhr mittags. Du bist pünktlich.", Theme.DESERT, Sight.SALOON, Boss.SHERIFF, Doom.GEISTER, Style.LANGHAUS, 9, 3, "Alle schießen zuerst. Und daneben.", "WAGENBURG!", Side.DROGEN, Side.HOERNCHEN),
    LONDON1888("1888", "London", "Nebel, Tee und ein sehr großer Verdächtiger.", Theme.MILD, Sight.BIGBEN, Boss.DETEKTIV, Doom.DREIBEIN, Style.FACHWERK, 6, 5, "Gaslaternen überall. Bumm überall.", "ABSPERREN!", Side.WERWOLF, Side.RATTEN),
    NEWYORK1929("1929", "New York", "Die Kurse fallen. Die Häuser auch.", Theme.MILD, Sight.CHRYSLER, Boss.BULLE, Doom.AFFE, Style.NEU, 6, 4, "Die Reichen kaufen noch schnell alles auf.", "GOLDBARREN!", Side.REICHE, Side.DROGEN),
    BERLIN1989("1989", "Berlin", "Ausnahmsweise wollen alle, dass du durchbrichst.", Theme.MILD, Sight.BRANDENBURG, Boss.GRENZER, Doom.KNOPF, Style.NEU, 6, 13, "Die Mauer. Diesmal wirklich eine.", "MAUER!", Side.DROGEN, Side.KRIEG),
    NEOBOTTROP("2999", "Neo-Bottrop", "Hier parkt heute keiner mehr. Autos fliegen.", Theme.MOND, Sight.NEO, Boss.KI, Doom.UPDATE, Style.NEU, 7, 7, "Kraftfelder statt Sand. Prallt schöner ab.", "KRAFTFELD!", Side.VIREN, Side.HOERNCHEN);
    /** Leitungen und Autos gibt es erst spaeter. */
    val wired get() = this >= LONDON1888
    val cars get() = this >= NEWYORK1929
    val old get() = this < LONDON1888
}

/** Spielfiguren der DLCs. Sie steuern sich wie der Sturm, fressen aber auf ihre Art. */
enum class Hero(val side: Side, val name1: String, val energy: String, val fury: String, val special: String, val hollow: Boolean, val every: Float) {
    ZOMBIE(Side.ZOMBIES, "Oberzombie Horst", "Gehirnzucker", "Fressrausch", "GEMEINSAM SCHLURFEN!", true, 5f),
    ZIEGE(Side.ZIEGE, "Mäh-Phisto", "Höllenglut", "Meckerstunde", "MÄH-PHISTO!", false, 5f),
    HOERNCHEN(Side.HOERNCHEN, "General Haselnuss", "Nussvorrat", "Nussknacker", "NUSS-SALVE!", true, 4f),
    SEUCHE(Side.SEUCHE, "Rotz, der Schreckliche", "Schleim", "Fieberschub", "HAAATSCHI!", true, 5f),
    LAMA(Side.LAMAS, "Günther", "Unschuld", "Hutrausch", "SPUCKE!", true, 4.5f),
    RATTE(Side.RATTEN, "Nadel-Norbert", "Käse", "Nähmaschine", "LICHT AUS!", true, 7f),
    VIRUS(Side.VIREN, "Virus Nr. 1", "Wirtszellen", "Mutation", "TEILUNG!", true, 5f),
    PILLE(Side.DROGEN, "DJ Drops", "Bass", "Afterhour", "DROP!", true, 5.5f),
    REICHER(Side.REICHE, "Graf Goldzahn", "Liquidität", "Kaufrausch", "ALLES MEINS!", true, 5f),
    REITER(Side.KRIEG, "Krieg, der zweite Reiter", "Zorn", "Trommelfeuer", "FEUER FREI!", false, 5f),
    WERWOLF(Side.WERWOLF, "Wolfgang", "Mondlicht", "Vollmond", "AUUUUUH!", false, 6f),
    VAMPIR(Side.VAMPIR, "Vlad, Baujahr 1431", "Blutorangensaft", "Mitternacht", "FLEDERMÄUSE!", true, 5f)
}

/** Station eines DLCs. */
class Stop(val name: String, val joke: String, val sight: Sight, val theme: Theme, val hero: Hero? = null, val era: Era? = null)

enum class Dlc(val title: String, val blurb: String, val side: Side, vararg val stops: Stop) {
    EPOCHEN("Sturm der Jahrhunderte", "Du, 13 Epochen, lauter schlecht gelaunte Götter", Side.STURM, *Era.entries.map { Stop(it.city, it.joke, it.sight, it.theme, era = it) }.toTypedArray()),
    SUPERNATURAL("Supernatürlich", "Abwechselnd Werwolf und Vampir. Sie mögen sich nicht.", Side.VAMPIR,
        Stop("Bran", "Knoblauch steht auf der Karte. Du auch.", Sight.BRAN, Theme.ALPINE, Hero.VAMPIR), Stop("Innsbruck", "Vollmond über der Bergrettung.", Sight.GOLDDACH, Theme.ALPINE, Hero.WERWOLF),
        Stop("London", "Nur echt mit Umhang und Nebel.", Sight.BIGBEN, Theme.MILD, Hero.VAMPIR), Stop("Paris", "Stadt der Liebe. Und der Flöhe.", Sight.EIFFEL, Theme.MILD, Hero.WERWOLF),
        Stop("New York", "Schläft nie. Vlad tagsüber schon.", Sight.FREIHEIT, Theme.MILD, Hero.VAMPIR), Stop("Bran bei Vollmond", "Hausfriedensbruch, mit Fell.", Sight.BRAN, Theme.ALPINE, Hero.WERWOLF)),
    ZOMBIES("Feierabend der Toten", "Langsam, hungrig und immer mehr", Side.ZOMBIES, *hero(Hero.ZOMBIE,
        Stop("Bottrop", "Merkt keiner, dass du tot bist.", Sight.TETRAEDER, Theme.MILD), Stop("Gelsenkirchen", "Auferstehung! Leider nicht im Fußball.", Sight.HERKULES, Theme.MILD), Stop("Paris", "Unten sind sechs Millionen Kollegen.", Sight.EIFFEL, Theme.MILD),
        Stop("Kairo", "Verwandtschaftsbesuch in Mullbinden.", Sight.PYRAMIDEN, Theme.DESERT), Stop("New York", "Berufsverkehr. Du fällst nicht auf.", Sight.FREIHEIT, Theme.MILD))),
    ZIEGE("Mäh-Phisto", "Der Teufel trägt Glöckchen", Side.ZIEGE, *hero(Hero.ZIEGE,
        Stop("Garmisch", "Almabtrieb, rückwärts gesprochen.", Sight.SCHANZE, Theme.ALPINE), Stop("Innsbruck", "Das Goldene Dachl schmilzt bei 1064 Grad.", Sight.GOLDDACH, Theme.ALPINE), Stop("Cusco", "Die Lamas unterschreiben alles.", Sight.CUSCO, Theme.ALPINE),
        Stop("Kapstadt", "Gleich ist der Tisch gedeckt.", Sight.TAFELBERG, Theme.WARM), Stop("Rio de Janeiro", "Er da oben guckt schon böse.", Sight.CHRISTUS, Theme.WARM))),
    HOERNCHEN("Operation Nuss", "Weltherrschaft, danach Winterschlaf", Side.HOERNCHEN, *hero(Hero.HOERNCHEN,
        Stop("Boston", "Es begann im Stadtpark. Wie immer.", Sight.CUSTOM, Theme.MILD), Stop("Omaha", "Viel Mais. Keine Nuss. Rache.", Sight.BRUECKE, Theme.WARM), Stop("London", "Grau gegen Rot. Alle gegen Menschen.", Sight.BIGBEN, Theme.MILD),
        Stop("Seoul", "Turm auf Berg. Ideal zum Nüsseverstecken.", Sight.NAMSAN, Theme.MILD), Stop("Tokio", "Ihr wartet auf die Echse? Tja.", Sight.TOKYOTOWER, Theme.MILD))),
    SEUCHE("Hatschi!", "Klein, grün und nicht krankgeschrieben", Side.SEUCHE, *hero(Hero.SEUCHE,
        Stop("Köln", "Karneval. Alle bützen. Perfekt.", Sight.DOM, Theme.MILD), Stop("Miami", "Klimaanlage auf 16 Grad. Danke!", Sight.ARTDECO, Theme.WARM), Stop("Buenos Aires", "Ein Mate-Strohhalm für alle.", Sight.OBELISK, Theme.WARM),
        Stop("Bangkok", "Straßenküche, Straßenhusten.", Sight.WATARUN, Theme.WARM), Stop("Mumbai", "Der Zug ist voll. Tief einatmen!", Sight.GATEWAY, Theme.WARM))),
    LAMAS("Günther und Detlef", "Friss heimlich. Sammle Hüte. Detlef darf nichts merken.", Side.LAMAS, *hero(Hero.LAMA,
        Stop("Cusco", "Heimspiel. Detlef kennt hier jeden.", Sight.CUSCO, Theme.ALPINE), Stop("La Paz", "Die Melonen hier! Die auf den Köpfen!", Sight.SEILBAHN, Theme.ALPINE), Stop("Quito", "Hut auf null Grad Breite.", Sight.MITTE, Theme.ALPINE),
        Stop("Montevideo", "Er wollte in den Grill. In deinen Mund.", Sight.SALVO, Theme.WARM), Stop("Wichita", "Cowboyhüte. COWBOYHÜTE!", Sight.KEEPER, Theme.WARM))),
    RATTEN("Nadelstreich", "Erst Licht aus, dann Nadel raus", Side.RATTEN, *hero(Hero.RATTE,
        Stop("Hameln", "Diesmal pfeifen wir.", Sight.HAMELN, Theme.MILD), Stop("Paris", "Hier kocht sonst eine von euch.", Sight.EIFFEL, Theme.MILD), Stop("Osaka", "Nähkurs mit Todesfolge.", Sight.OSAKA, Theme.MILD),
        Stop("London", "Unter der Stadt ist noch eine Stadt.", Sight.BIGBEN, Theme.MILD), Stop("New York", "Pizza zieht sich nicht von allein.", Sight.FREIHEIT, Theme.MILD))),
    VIREN("Teile und herrsche", "Du bist einer. Gleich seid ihr viele.", Side.VIREN, *hero(Hero.VIRUS,
        Stop("McMurdo-Station", "Null Kranke. Noch.", Sight.MCMURDO, Theme.ICE), Stop("Boston", "Viele Labore. Du wohnst schon in einem.", Sight.CUSTOM, Theme.MILD), Stop("Auckland", "Insel. Ha. Ha. Ha.", Sight.SKYTOWER, Theme.WARM),
        Stop("Ho-Chi-Minh-Stadt", "Neun Millionen Roller, null Abstand.", Sight.BITEXCO, Theme.WARM), Stop("Seoul", "Alle tragen Maske. Unhöflich.", Sight.NAMSAN, Theme.MILD))),
    DROGEN("Bis einer umfällt", "Sieht bunt aus. Endet am Boden. Lass es.", Side.DROGEN, *hero(Hero.PILLE,
        Stop("Berlin", "Die Schlange ist länger als dein Leben.", Sight.FERNSEHTURM, Theme.MILD), Stop("Köln", "Seit elf Uhr elf wach.", Sight.DOM, Theme.MILD), Stop("Miami", "Neonlicht verzeiht nichts.", Sight.ARTDECO, Theme.WARM),
        Stop("Bangkok", "Eimer mit Strohhalm. Was soll schiefgehen.", Sight.WATARUN, Theme.WARM), Stop("Rio de Janeiro", "Vier Tage Umzug, drei Tage Koma.", Sight.CHRISTUS, Theme.WARM))),
    REICHE("Mietwahnsinn", "Töte mit Armut. Der der anderen.", Side.REICHE, *hero(Hero.REICHER,
        Stop("Monaco", "Hier bist du der Arme. Ändere das.", Sight.CASINO, Theme.WARM), Stop("Zermatt", "Der Berg kostet jetzt Eintritt.", Sight.MATTERHORN, Theme.ALPINE), Stop("Berlin", "Einzimmerwohnung, 4800 kalt.", Sight.FERNSEHTURM, Theme.MILD),
        Stop("Kapstadt", "Meerblick gekauft. Meer auch.", Sight.TAFELBERG, Theme.WARM), Stop("New York", "Luft über der Stadt: auch deine.", Sight.FREIHEIT, Theme.MILD))),
    KRIEG("Vorgartenkrieg", "Es ging um einen Zaun. Jetzt reitest du.", Side.KRIEG, *hero(Hero.REITER,
        Stop("Wanne-Eickel", "Wanne gegen Eickel. Seit 1926.", Sight.CRANGE, Theme.MILD), Stop("Dodge City", "Diese Stadt ist zu klein für alle.", Sight.SALOON, Theme.DESERT), Stop("Luxor", "Ramses hat das schon mal gewonnen. Sagt er.", Sight.LUXOR, Theme.DESERT),
        Stop("Athen", "Wegen einer Frau? Wegen eines Parkplatzes!", Sight.PARTHENON, Theme.WARM), Stop("Rom", "Ave. Die Totgeweihten grüßen zurück.", Sight.KOLOSSEUM, Theme.WARM)));

    val levels: List<Level> by lazy {
        val c = Continent(title)
        stops.mapIndexed { k, s ->
            // Epochen beginnen gemuetlich, enden aber dort, wo die Weltkarte haerter wird
            val hard = if (this == EPOCHEN) 3 + k * 2 + k / 3 else 3 + k * 4
            Level(hard, City(s.name, s.joke), Region(s.era?.year ?: title, s.era?.twist ?: blurb, s.theme), c, s.sight, s.era?.doom ?: if (k == stops.size - 1) Doom.entries[(ordinal * 5) % 22] else null, s.era?.boss, this, k, s.hero, s.era)
        }
    }
}

private fun hero(h: Hero, vararg s: Stop) = s.map { Stop(it.name, it.joke, it.sight, it.theme, h) }.toTypedArray()

/** DLC-Figuren haben feste Muskeln statt Waffen aus dem Laden. */
fun heroGear(l: Level) = IntArray(Up.entries.size) { if (Up.entries[it].absurd) 0 else kotlin.math.min(Up.MAX, 1 + l.nr * 2) }
