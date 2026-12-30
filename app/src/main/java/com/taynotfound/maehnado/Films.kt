package com.taynotfound.maehnado

/**
 * Gattungen der Filmschurken. Jede haelt zu einer Seite, hat ein Lieblingsziel in der Stadt
 * und hilft dem Sturm auf ihre Art, sobald er sie eingesaugt hat.
 */
enum class Genre(val title: String, val side: Side, val habit: String, val help: String) {
    HAI("Haie", Side.SEUCHE, "Beißt Wasserleitungen auf. Brackwasser macht krank.", "Vier Haie beißen für dich."),
    TIER("Tierhorror", Side.HOERNCHEN, "Jagt Leute, im Auftrag der Eichhörnchen.", "Eine Stampede aus drei Kühen."),
    INSEKT("Krabbler", Side.SEUCHE, "Trägt Keime von Haus zu Haus.", "Der Schwarm holt alle Kranken in der Nähe zu dir."),
    WUCHERUNG("Glibber und Gemüse", Side.ZOMBIES, "Überwuchert Häuser. Auf nassem Boden doppelt so schnell.", "Eine klebrige Druckwelle."),
    ALIEN("Außerirdische", Side.HOERNCHEN, "Zapft Strom ab, bis die Leitung reißt.", "Drei Blitze aus dem Mutterschiff."),
    UNTOTE("Untote", Side.ZOMBIES, "Weckt alle paar Sekunden neue Zombies.", "Schickt nahe Zombies in Rente."),
    DAEMON("Dämonen", Side.ZIEGE, "Zündet Häuser an.", "Sechs Ziegen von oben."),
    SCHLITZER("Maskenmänner", Side.ZOMBIES, "Jagt Leute. Die stehen danach als Zombie auf.", "Vier Autoreifen mit Wut."),
    DING("Besessene Dinge", Side.ZIEGE, "Dreht das Gas auf.", "Drei Dixi-Klos."),
    KOLOSS("Kolosse", Side.HOERNCHEN, "Trampelt Häuser platt. Am Steuer: Eichhörnchen.", "Ein einziger großer Tritt."),
    NACHT("Nachtgestalten", Side.ZIEGE, "Kappt erst den Strom und beißt dann im Dunkeln.", "Drei Omas mit Knoblauch in der Handtasche."),
    FORSCHER("Irre Forscher", Side.SEUCHE, "Testet Krankheiten und züchtet Eichhörnchen.", "Frische Puste aus dem Reagenzglas.")
}

/** Welche Figur die Szene dafuer aufstellt. */
enum class Look { AFFE, AUTO, BAER, CLOWN, DONUT, DOPPELHAI, ECHSE, FISCHMANN, FLIEGE, FLUGHAI, FORSCHER, GEIST, GLIBBER, HAI, HIRN, KRAKE, KUERBIS, KUSCHEL, LEBKUCHEN, MARS, MASCHINE, MASKE, MUMIE, NADEL, NAGER, OMA, PFLANZE, PULLI, PUPPE, REIFEN, RIESE, SCHAF, SCHLANGE, SCHNEEMANN, SCHWEIN, SPINNE, TEUFEL, TOMATE, VAMPIR, VOGEL, WEIHNACHT, WERWOLF, WICHTEL, ZOMBIE }

/**
 * 105 Trash- und Monsterfilme, ausgewaehlt nach Bekanntheit (Wikipedia-Sprachversionen laut
 * Wikidata) und danach, ob sie zu den Spielregeln passen. Titel und Jahr nach Wikidata (CC0).
 * Die Schurken sind frei beschrieben, Namen aus den Filmen kommen nicht vor.
 * regions: wo der Schurke Stargast ist, als Nummer der Region.
 */
enum class Film(val title: String, val year: Int, val genre: Genre, val look: Look, val villain: String, val intro: String, val outro: String, vararg val regions: Int) {
    NACHBAR("Night of the Living Dead", 1968, Genre.UNTOTE, Look.ZOMBIE, "Der erste langsame Nachbar", "Ich komme. Dauert.", "Endlich mal schnell!", 0),
    BAER("Cocaine Bear", 2023, Genre.TIER, Look.BAER, "Bär mit weißer Nase", "ICH HAB SO VIELE IDEEN!", "HUI! NOCHMAL! NOCHMAL!", 1),
    REIFEN("Rubber", 2010, Genre.DING, Look.REIFEN, "Autoreifen, lässt Köpfe platzen", "…", "Pfffft.", 2),
    GELEE("The Blob", 1958, Genre.WUCHERUNG, Look.GLIBBER, "Gelee mit Kinokarte", "Blubb. Noch frei hier?", "Ich zieh Fäden!", 3),
    SCHLANGE("Anaconda", 1997, Genre.TIER, Look.SCHLANGE, "Schlange, die nachschluckt", "Ich ess dich zweimal.", "Jetzt hab ich 'nen Knoten!", 4),
    KUSCHEL("Gremlins", 1984, Genre.NACHT, Look.KUSCHEL, "Kuscheltier nach Mitternachtssnack", "Ist es schon nach zwölf?", "Bitte nicht nass machen!", 5),
    SPINNE("Eight Legged Freaks", 2002, Genre.INSEKT, Look.SPINNE, "Spinne aus dem Einkaufszentrum", "Acht Schuhe, alle reduziert!", "Meine Schnürsenkel!", 6),
    PUPPE("Child's Play", 1988, Genre.DING, Look.PUPPE, "Puppe mit Vorstrafen", "Willst du spielen? Musst du.", "Umtausch ausgeschlossen!", 7),
    FLIEGE("The Fly", 1986, Genre.INSEKT, Look.FLIEGE, "Forscher, versehentlich Fliege", "Bsss. Doktor Bsss.", "Ich hätte klopfen sollen!", 8, 19),
    ECHSE("Godzilla", 1954, Genre.KOLOSS, Look.ECHSE, "Echse mit Atomatem", "Ist hier Einbahnstraße?", "Tschuldigung, war das Ihr Haus?", 9),
    CAMPER("Friday the 13th", 1980, Genre.SCHLITZER, Look.MASKE, "Schweiger mit Sportmaske", "…", "… oh.", 10),
    MUTTI("Braindead", 1992, Genre.UNTOTE, Look.OMA, "Mutti nach Affenbiss", "Komm zu Mutti!", "Und zieh dir was an!", 11),
    SPRITZE("Re-Animator", 1985, Genre.FORSCHER, Look.FORSCHER, "Student mit Leuchtspritze", "Nur ein kleiner Piks!", "Das war erst die Zwischenprüfung!", 12),
    WALDGEIST("The Evil Dead", 1981, Genre.DAEMON, Look.GEIST, "Waldgeist mit Kellerzugang", "Wer hat das Buch vorgelesen?", "Ich nehm die Kellertreppe!", 13),
    HAI("Jaws", 1975, Genre.HAI, Look.HAI, "Hai mit Appetit auf Luftmatratzen", "Dö-döm. Dö-döm.", "Ihr braucht ein größeres Wetter!", 14),
    FLUGHAI("Sharknado", 2013, Genre.HAI, Look.FLUGHAI, "Hai mit Flugschein", "Kollege! Mein Sturm ist besser!", "Na gut. Fusion.", 15),
    MARS("Mars Attacks!", 1996, Genre.ALIEN, Look.MARS, "Marsmännchen mit Humor", "Ack! Wir kommen in Frieden! Ack!", "Ack!", 16),
    CLOWN("Killer Klowns from Outer Space", 1988, Genre.ALIEN, Look.CLOWN, "Clown mit Zuckerwattekanone", "Einmal Zuckerwatte, mit dir drin?", "Meine Nase! Honk!", 17),
    PULLI("A Nightmare on Elm Street", 1984, Genre.SCHLITZER, Look.PULLI, "Ringelpulli mit Nagelstudio", "Müde? Gut.", "Das träum ich doch nur!", 18),
    TOMATE("Attack of the Killer Tomatoes", 1978, Genre.WUCHERUNG, Look.TOMATE, "Tomate. Einfach eine Tomate.", "Ich bin eine Frucht!", "Ketchuuup!", 20),

    // Stammgaeste: Der Stargast der Region steht oben, hier folgen die Kollegen
    KAUFHAUS("Dawn of the Dead", 1978, Genre.UNTOTE, Look.ZOMBIE, "Zombie mit Kundenkarte", "Wo ist hier die Rolltreppe?", "Ich hatte noch Gutscheine!", 0),
    STAMMKNEIPE("Shaun of the Dead", 2004, Genre.UNTOTE, Look.ZOMBIE, "Zombie mit Deckel in der Stammkneipe", "Ein Helles. Und dein Hirn.", "Zahlt der Nächste!", 0),
    WISCHMOPP("The Toxic Avenger", 1984, Genre.KOLOSS, Look.RIESE, "Hausmeister mit Wischmopp", "Wer hat hier NICHT gewischt?", "Feucht durchgewischt!", 0),
    SCHNEEHEMD("Dead Snow", 2009, Genre.UNTOTE, Look.ZOMBIE, "Untote auf der Skipiste", "Lift kaputt. Wir laufen.", "Einkehrschwung!", 1),
    KRAMPUS("Krampus", 2015, Genre.DAEMON, Look.TEUFEL, "Der Kollege vom Weihnachtsmann", "Warst du brav? Ist mir egal.", "Rute abgebrochen!", 1),
    SCHLOSSGRAF("Dracula A.D. 1972", 1972, Genre.NACHT, Look.VAMPIR, "Graf unter Hippies", "Frieden. Und Halsweh.", "Ich bin zu alt für Batik!", 1),
    AMEISE("Them!", 1954, Genre.INSEKT, Look.SPINNE, "Ameise aus dem Atomtest", "Ich trag das Fünfzigfache. Dich auch.", "Wo ist meine Straße?", 2),
    VORGARTEN("Tremors", 1990, Genre.KOLOSS, Look.SCHLANGE, "Wurm unter dem Vorgarten", "Trampel ruhig weiter.", "Endlich mal Aussicht!", 2),
    HASE("Night of the Lepus", 1972, Genre.TIER, Look.NAGER, "Kaninchen, so groß wie ein Wolf", "Hoppel. HOPPEL!", "Möhre! Mööhre!", 2),
    KUEHLER("The Car", 1977, Genre.DING, Look.AUTO, "Auto ohne Fahrer und Manieren", "Rechts vor links? Nö.", "Totalschaden!", 2),
    TELLERMINE("Plan 9 from Outer Space", 1957, Genre.ALIEN, Look.MARS, "Außerirdischer mit Plan Nummer neun", "Plan eins bis acht waren Mist.", "Dann eben Plan zehn!", 3),
    GEISTERAUTO("Christine", 1983, Genre.DING, Look.AUTO, "Auto, sehr eifersüchtig", "Wer war das auf dem Beifahrersitz?", "Wir sind geschiedene Reifen!", 3),
    KANALTIER("C.H.U.D.", 1984, Genre.KOLOSS, Look.FISCHMANN, "Kanalbewohner mit Leuchtaugen", "Mach mal den Deckel zu.", "Oben riecht's schlimmer!", 3),
    STREIFE("Maniac Cop", 1988, Genre.SCHLITZER, Look.MASKE, "Polizist mit Aktenlage", "Allgemeine Verkehrskontrolle. Letzte.", "Ich will meinen Anwalt!", 3),
    WANZE("The Giant Spider Invasion", 1975, Genre.INSEKT, Look.SPINNE, "Spinne, darunter ein Kleinwagen", "Brumm. Äh. Zisch.", "Der Motor guckt raus!", 4),
    SPRITTER("Q", 1982, Genre.KOLOSS, Look.VOGEL, "Flugschlange mit Hochhausnest", "Schöne Dachterrasse. Meine.", "Das Nest! Der Mietvertrag!", 4),
    MAYAKLUMP("Caltiki – The Immortal Monster", 1959, Genre.WUCHERUNG, Look.GLIBBER, "Klumpen aus der Maya-Zeit", "Ich lag hier nur rum.", "Zurück in den Eimer!", 4),
    MASKENRING("Santo vs. las Mujeres Vampiro", 1962, Genre.NACHT, Look.VAMPIR, "Vampirin mit Ringerproblem", "Ding, ding! Runde eins!", "Abgeklatscht!", 4),
    PIRANHA("Piranha", 1978, Genre.HAI, Look.HAI, "Piranha mit Militärdienst", "Jawoll! Beißen, jawoll!", "Rührt euch!", 5),
    BLUMENTOPF("Little Shop of Horrors", 1986, Genre.WUCHERUNG, Look.PFLANZE, "Topfpflanze mit Plattenvertrag", "Gießen? Gieß MICH mit dir.", "Ich lass die Blätter hängen!", 5),
    BLUTLACHS("Humanoids from the Deep", 1980, Genre.HAI, Look.FISCHMANN, "Lachs mit schlechten Manieren", "Ich bin die Vorspeise. Nein, du.", "Räuchert mich nicht!", 5),
    SKARABAEUS("The Mummy", 1932, Genre.NACHT, Look.MUMIE, "Mumie, frisch aufgewickelt", "Dreitausend Jahre. Muss mal.", "Ich verliere den Faden!", 6),
    RENTENMUMIE("Bubba Ho-Tep", 2002, Genre.NACHT, Look.MUMIE, "Mumie mit Cowboystiefeln", "Ist hier das Altersheim?", "Mein Rollator!", 6),
    SANDHAI("Sand Sharks", 2011, Genre.HAI, Look.HAI, "Hai ohne Wasserbedarf", "Dö-döm. Staubtrocken.", "Sand in den Kiemen!", 6),
    PHARAOKOCH("Blood Feast", 1963, Genre.SCHLITZER, Look.MASKE, "Partyservice für Pharaonen", "Buffet ist eröffnet. Es sind Sie.", "Die Schnittchen!", 6),
    KREUZOTTER("Snakes on a Plane", 2006, Genre.TIER, Look.SCHLANGE, "Schlange ohne Bordkarte", "Gangplatz, bitte.", "Bitte anschnallen!", 7),
    ELEFANTENMOTTE("Wild Beasts", 1984, Genre.TIER, Look.BAER, "Zoobär nach schlechtem Trinkwasser", "Mir ist so komisch wild.", "Nur noch stilles Wasser!", 7),
    WEINGEIST("Demons", 1985, Genre.DAEMON, Look.TEUFEL, "Kinobesucher mit Krallen", "Der Platz ist besetzt. Von mir.", "Kein Geld zurück?", 7),
    TAUSENDFUSS("Slugs", 1988, Genre.INSEKT, Look.SCHLANGE, "Nacktschnecke im Salat", "Ich bin die Beilage.", "Salz! Nein! Salz!", 8),
    KOPFFLUG("Mystics in Bali", 1981, Genre.DAEMON, Look.HIRN, "Fliegender Kopf mit Anhang", "Ich bin nur kurz außer mir.", "Hat wer meinen Hals gesehen?", 8),
    DRUCKWESPE("The Wasp Woman", 1959, Genre.INSEKT, Look.FLIEGE, "Kosmetikchefin mit Stachel", "Falten? Ich stech die raus.", "Rabattcode SUMM!", 8),
    STRANDZOMBIE("Go Goa Gone", 2013, Genre.UNTOTE, Look.ZOMBIE, "Zombie nach der Strandparty", "Ist die Party noch? Bin ich noch?", "Jetzt dreht sich alles!", 8),
    VIDEOSPUK("Ring", 1998, Genre.DAEMON, Look.GEIST, "Mädchen aus der Videokassette", "Du hast nicht zurückgespult.", "Bandsalat!", 9),
    BLECHMANN("Tetsuo: The Iron Man", 1989, Genre.DING, Look.MASCHINE, "Mann, wird gerade Altmetall", "Mir wächst ein Auspuff.", "Schrottpreis im Keller!", 9),
    HANGAL("The Host", 2006, Genre.KOLOSS, Look.KRAKE, "Kaulquappe mit Turnerfahrung", "Ich schwing nur mal vorbei.", "Das war der Barren!", 9),
    ABTEIL("Train to Busan", 2016, Genre.UNTOTE, Look.ZOMBIE, "Zombie mit Sitzplatzreservierung", "Wagen 5, Platz 23. DU SITZT DA.", "Anschlusszug verpasst!", 9),
    PILZMANN("Matango", 1963, Genre.WUCHERUNG, Look.PFLANZE, "Wanderer, wurde Pilz", "Ich bin kein Fliegenpilz. Noch nicht.", "Schwamm drüber!", 9),
    SCHWEIN("Razorback", 1984, Genre.TIER, Look.SCHWEIN, "Wildschwein in Transportergröße", "Grunz. Platz da. Grunz.", "Schwein gehabt? Nein!", 10),
    BEUTELWOLF("Howling III", 1987, Genre.NACHT, Look.WERWOLF, "Werwolf mit Beutel", "Hab die Kleinen dabei. Auuu!", "Mein Beutel! Alles raus!", 10),
    SCHAF("Black Sheep", 2006, Genre.TIER, Look.SCHAF, "Schaf mit Blutdurst", "Mäh. MÄHR!", "Frisch geschoren!", 10),
    RIESENHAI("The Meg", 2018, Genre.HAI, Look.HAI, "Hai in Übergröße", "Gibt's den Strand auch in XL?", "Mir passt nichts mehr!", 11),
    KIEMENMANN("Creature from the Black Lagoon", 1954, Genre.HAI, Look.FISCHMANN, "Kiemenmann mit Badeverbot", "Ohne Badekappe. Na und?", "Vom Beckenrand gesprungen!", 11),
    MUTTERTAG("Attack of the Crab Monsters", 1957, Genre.KOLOSS, Look.SPINNE, "Krabbe mit geklauter Stimme", "Schatz, ich bin's. Komm raus.", "Ich kann auch Opa!", 11),
    GEISTERHAI("Ghost Shark", 2013, Genre.HAI, Look.HAI, "Geisterhai aus dem Wasserhahn", "Buh. Döm. Buh. Döm.", "Ich war doch schon tot!", 11),
    KAROTTE("The Thing from Another World", 1951, Genre.ALIEN, Look.PFLANZE, "Karotte aus dem All", "Gut für die Augen. Schlecht für dich.", "Ich werd püriert!", 12),
    MANTIS("The Deadly Mantis", 1957, Genre.INSEKT, Look.SPINNE, "Gottesanbeterin vom Nordpol", "Falscher Pol. Peinlich.", "Betet für mich!", 12),
    SCHNEEMANN("Jack Frost", 1997, Genre.DING, Look.SCHNEEMANN, "Schneemann mit Vorstrafen", "Hast du mal 'ne Karotte? Für DICH.", "Ich schmelze! Nicht schon wieder!", 12),
    SAURIER("The Beast from 20,000 Fathoms", 1953, Genre.KOLOSS, Look.ECHSE, "Saurier, frisch aufgetaut", "Welches Jahr? Egal. Hunger.", "Zurück ins Gefrierfach!", 13),
    DIXIEBAER("Prophecy", 1979, Genre.TIER, Look.BAER, "Bär, von innen nach außen", "Mir ist etwas zugig.", "Endlich eine Decke!", 13),
    ROBOGORILLA("Robot Monster", 1953, Genre.ALIEN, Look.AFFE, "Gorilla mit Taucherhelm", "Ich muss. Ich kann nicht. Ich muss.", "Helm beschlägt!", 13),
    TINTENHAI("Sharktopus", 2010, Genre.HAI, Look.KRAKE, "Halb Hai, halb Krake, ganz sauer", "Acht Arme! Und Zähne! Womit fang ich an?", "Alles verknotet!", 14),
    SCHWERTWAL("Orca", 1977, Genre.HAI, Look.HAI, "Schwertwal mit gutem Gedächtnis", "1977. Du hast gewunken. Falsch.", "Vergess ich dir nie!", 14),
    SEEZOMBIE("Shock Waves", 1977, Genre.UNTOTE, Look.ZOMBIE, "Zombie mit Taucherbrille", "Blubb. Gehirn. Blubb.", "Ohne Schnorchel!", 14),
    DOPPELHAI("2-Headed Shark Attack", 2012, Genre.HAI, Look.DOPPELHAI, "Hai mit Zweitkopf", "Links! — Nein, rechts!", "Du bist schuld! — Nein, du!", 14),
    RIESENKRAKE("It Came from Beneath the Sea", 1955, Genre.KOLOSS, Look.KRAKE, "Krake mit nur sechs Armen", "Das Budget war knapp.", "Ich zähl nochmal!", 15),
    SUPPE("Leviathan", 1989, Genre.HAI, Look.GLIBBER, "Tiefseesuppe mit Gesichtern", "Guten Appetit, sagen wir alle.", "Umrühren verboten!", 15),
    ELEKTROHAI("Mega Shark Versus Mecha Shark", 2014, Genre.HAI, Look.HAI, "Hai aus dem Baumarkt", "Batterien nicht enthalten.", "Garantiefall!", 15),
    HUMMER("Teenagers from Outer Space", 1959, Genre.ALIEN, Look.SPINNE, "Weltraumhummer, nur als Schatten zu sehen", "Fürchtet meinen Umriss!", "Mit Kräuterbutter?!", 15),
    FELLBALL("Critters", 1986, Genre.ALIEN, Look.NAGER, "Fellball mit Gebiss", "Rolli-rolli-HAPS.", "Ich bin doch flauschig!", 16),
    AUGENHIRN("The Brain from Planet Arous", 1957, Genre.ALIEN, Look.HIRN, "Schwebendes Gehirn mit Augen", "Ich denke, also spinn ich.", "Kopfschmerzen!", 16),
    VENUSGURKE("It Conquered the World", 1956, Genre.ALIEN, Look.PFLANZE, "Gurke von der Venus", "Ich komme in Scheiben.", "Sauer eingelegt!", 16),
    KOMET("Lifeforce", 1985, Genre.ALIEN, Look.VAMPIR, "Vampir aus dem Kometen", "Hundertjährige Anreise. Durst.", "Bis in 76 Jahren!", 17),
    SCHLEIMSTATION("The Green Slime", 1968, Genre.WUCHERUNG, Look.GLIBBER, "Schleim auf der Raumstation", "Wer hat mich reingetragen?", "Bitte nicht abwischen!", 17),
    WIEDERWURM("Slither", 2006, Genre.ALIEN, Look.SCHLANGE, "Schnecke mit Ortsvorsteher drin", "Ich kandidiere!", "Rücktritt! Rücktritt!", 17),
    NADELKISSEN("Hellraiser", 1987, Genre.DAEMON, Look.NADEL, "Nadelkissen mit Würfel", "Kniffel? Es wird wehtun.", "Autsch. Mehr. Nein, autsch!", 18),
    LEBKUCHEN("The Gingerdead Man", 2005, Genre.DING, Look.LEBKUCHEN, "Lebkuchenmann mit Buttermesser", "Knusper dich weg!", "Ich krümel!", 20),
    FAHRSTUHL("The Lift", 1983, Genre.DING, Look.MASCHINE, "Aufzug mit eigener Meinung", "Runter. Nur runter.", "Endlich mal nach oben!", 18),
    WUNSCHMANN("Wishmaster", 1997, Genre.DAEMON, Look.TEUFEL, "Wunscherfüller, wörtlich genommen", "Wünsch dir was. Aber genau.", "Hab ich mir SO nicht gewünscht!", 18),
    HAND("Idle Hands", 1999, Genre.DAEMON, Look.TEUFEL, "Hand mit Eigenleben, Rest hängt dran", "Schlag ein! EIN!", "Tschüss! Wink, wink!", 18),
    BILLIGMASKE("Halloween", 1978, Genre.SCHLITZER, Look.MASKE, "Schweiger mit Billigmaske", "… (atmet)", "… (atmet schneller)", 19),
    ZAHNARZT("The Dentist", 1996, Genre.SCHLITZER, Look.FORSCHER, "Zahnarzt ohne Betäubung", "Das kann jetzt kurz lang wehtun.", "Bitte ausspülen!", 20),
    KREIDEKOPF("Pumpkinhead", 1988, Genre.DAEMON, Look.KUERBIS, "Kürbisdämon auf Bestellung", "Lieferung! Ungeöffnet?", "Suppe! Sie machen Suppe!", 19),
    MANGEL("The Mangler", 1995, Genre.DING, Look.MASCHINE, "Wäschemangel, besessen", "Bügeln oder schleudern?", "Schleudern! Doch schleudern!", 19),
    KOBOLD("Leprechaun", 1993, Genre.DAEMON, Look.WICHTEL, "Kobold sucht Gold", "Wo ist mein Taler?", "Mein Topf! Mein Regenbogen!", 20),
    JOGHURT("The Stuff", 1985, Genre.WUCHERUNG, Look.GLIBBER, "Joghurt, der dich isst", "Mindestens haltbar bis: du.", "Deckel ablecken!", 20),
    KUCHENMONSTER("Attack of the Killer Donuts", 2016, Genre.WUCHERUNG, Look.DONUT, "Donut mit Biss", "In mir ist ein Loch. Füll es.", "Ich hab nur Zuckerguss!", 21),
    GARTENZWERG("Troll 2", 1990, Genre.NACHT, Look.WICHTEL, "Kobold, streng vegetarisch", "Erst wirst du Gemüse. Dann Essen.", "Ist das vegan?!", 21),
    KUEHLSCHRANK("The Refrigerator", 1991, Genre.DING, Look.MASCHINE, "Kühlschrank zur Hölle", "Mach auf. Das Licht bleibt an.", "Tür zu! Es zieht!", 21),
    RABENOMA("Rabid Grannies", 1988, Genre.DAEMON, Look.OMA, "Oma nach dem Geburtstagsgeschenk", "Du isst jetzt. Oder ich.", "Nimm noch was mit!", 21),
    TRUTHAHN("ThanksKilling", 2008, Genre.TIER, Look.VOGEL, "Truthahn mit großer Klappe", "Heute wird DER GAST gefüllt.", "Zweihundert Grad Umluft!", 21),
    WEIHNACHTSMANN("Santa's Slay", 2005, Genre.SCHLITZER, Look.WEIHNACHT, "Weihnachtsmann mit Büffelschlitten", "Ho. Ho. Lauf.", "Umtausch bis Januar!", 12),
    BIBER("Zombeavers", 2014, Genre.TIER, Look.NAGER, "Untoter Biber mit Bauplan", "Damm. Hirn. Damm.", "Ohne Genehmigung gebaut!", 3),
    HAUSHAI("House Shark", 2017, Genre.HAI, Look.HAI, "Hai mit Mietvertrag", "Nebenkosten? Dein Bein.", "Kaution zurück!", 0),
    RIESENFRAU("Attack of the 50 Foot Woman", 1958, Genre.KOLOSS, Look.RIESE, "Ehefrau, 15 Meter, sauer", "HARRY! ICH SEH DICH!", "Von hier oben war's schöner!", 2),
    AFFENKOENIG("King Kong", 1933, Genre.KOLOSS, Look.AFFE, "Affe mit Höhenlust", "Hübscher Turm. Ich steig mal rauf.", "Fahrstuhl wäre leichter gewesen!", 3);

    companion object {
        /** Stargast der Region, die Kollegen dieses Orts und dazu alte Bekannte. */
        fun at(level: Int): List<Film> {
            val reg = level / 3; val home = entries.filter { reg in it.regions }
            val crew = home.drop(1).filterIndexed { k, _ -> k % 3 == level % 3 }
            val met = entries.filter { f -> f !in home && f.regions.min() < reg }
            val extra = min(met.size, if (level < 9) 1 else 2)
            return (listOf(home[0]) + crew + List(extra) { k -> met[(level * 5 + k * 7) % met.size] }).distinct()
        }
        private fun min(a: Int, b: Int) = if (a < b) a else b
    }
}
