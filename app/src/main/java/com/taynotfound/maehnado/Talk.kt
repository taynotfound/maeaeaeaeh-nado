package com.taynotfound.maehnado

/** Aufmachung einer Zwischensequenz. */
enum class Frame { MODERN, HOEHLE, PAPYRUS, VASE, MOSAIK, RUNEN, BUCH, CODEX, KNOTEN, ROLLE, PLAKAT, ZEITUNG, STUMMFILM, VHS, HOLO, WELLEN, STERNE, GLUT, ZUCKER, LAMETTA, FROST }

/** Wie eine Kultur Neuigkeiten verkuendet: wer spricht, worauf es steht, in welchen Farben. */
class Herald(val foe: String, val me: String, val gate: String, val frame: Frame, val bg: Int, val fg: Int, val trim: Int)

/** Sprueche und Aufmachung je Kultur. Lustig sind die Umstaende, nicht die Leute. */
object Talk {
    fun of(c: Culture): List<String> = LINES[c] ?: c.kin?.let { LINES[it] } ?: emptyList()
    fun herald(c: Culture): Herald = HERALDS[c] ?: c.kin?.let { HERALDS[it] } ?: PLAIN

    private val LINES = mapOf(
        Culture.RUHR to listOf("Hömma! Mein Dach!", "Die Trinkhalle! Rettet die Trinkhalle!", "Dat zieht wie Hechtsuppe!", "Erst die Zeche, jetzt dat!"),
        Culture.ALPEN to listOf("Die Kuh fliegt! Die KUH!", "Mein Fondue! Es ist waagerecht!", "Jodeln hilft nicht!", "Nicht die Bergbahn!"),
        Culture.KARPATEN to listOf("Der Knoblauchzopf hält nichts ab!", "Das ist kein Vampir, das ist WETTER!", "Der Graf ist schon im Keller!"),
        Culture.PRAERIE to listOf("In den Keller! Heu mitnehmen!", "Mein Truck! Mein ANDERER Truck!", "Der Mais steht quer!"),
        Culture.OSTKUESTE to listOf("Mein Kaffee! Zwölf Dollar!", "Ich war hier zuerst in der Schlange!", "Taxi! TAXI! Oh, da fliegt eins."),
        Culture.MIAMI to listOf("Meine Sonnenbrille!", "Der Flamingo ist aus Plastik! Und schnell!", "Das ist schlecht für die Bräune!"),
        Culture.ANDEN to listOf("Haltet den Poncho fest!", "Das Lama wusste es zuerst!", "Hier oben ist eh kaum Luft! Und jetzt ZU VIEL!"),
        Culture.LAPLATA to listOf("Das Steak! Wendet das Steak!", "Mein Mate fliegt!", "Tango war anders!"),
        Culture.RIO to listOf("Karneval war doch schon!", "Mein Kostüm! Vierhundert Federn!", "Er dribbelt mit meinem Dach!"),
        Culture.NIL to listOf("Mein Tee! Mit Minze!", "Alle Esel hupen!", "Sand! Schon wieder Sand! Überall!"),
        Culture.KAP to listOf("Das ist nicht der normale Südoster!", "Die Paviane haben die Schlüssel!", "Rettet den Braai!"),
        Culture.INDIEN to listOf("Der Zug fährt pünktlich! In den Himmel!", "Mein Drachen! Die Schnur!", "Das ist kein Monsun!"),
        Culture.THAI to listOf("Meine Nudelsuppe! Extra scharf!", "Das Tuk-Tuk kann fliegen?!", "Der Markt schwimmt! Und fliegt!"),
        Culture.VIETNAM to listOf("Wo hab ich den Roller geparkt? OBEN?", "Der Kaffee tropft noch!", "Fünf Leute, ein Roller, kein Boden!"),
        Culture.JAPAN to listOf("Entschuldigung! Ich fliege!", "Der Zug hat drei Sekunden Verspätung!", "Mein Regenschirm hat aufgegeben!"),
        Culture.KOREA to listOf("Ich hab das Ende der Serie noch nicht gesehen!", "Mein Kimchi-Topf!", "Der Akku war gerade voll!"),
        Culture.OUTBACK to listOf("Das Känguru hat gewunken!", "Keine Sorge. Doch, Sorge!", "Alles hier will mich umbringen. Jetzt auch die LUFT!"),
        Culture.SUEDSEE to listOf("Die Kokosnüsse haben Rückenwind!", "Haltet das Boot fest! Mit dem Haus drauf!", "Das steht nicht im Prospekt!"),
        Culture.LONDON to listOf("Ein bisschen frisch heute.", "Verzeihung, war das mein Haus?", "Der Tee ist noch heiß!"),
        Culture.PARIS to listOf("Mein Baguette! Es zeigt nach Norden!", "Frechheit! Mit Aussicht!", "Garçon! Die Rechnung fliegt weg!"),
        Culture.BERLIN to listOf("Kann ick mal hier durch?", "Mein Späti!", "Dit is Kunst! Oder?"),
        Culture.RHEIN to listOf("Der Zoch kütt! Von OBEN!", "Et hätt noch immer … nee.", "Mein Stammtisch!"),
        Culture.RIVIERA to listOf("Die Yacht! Die kleine!", "Alles auf Rot! ALLES!", "Das Buffet hebt ab!"),
        Culture.STEINZEIT to listOf("UGH! Haus weg! Haus war NEU!", "Wer hat Wind erfunden?", "Feuer aus! FEUER AUS!", "Mammut fliegt! Mammut nicht normal!"),
        Culture.AEGYPTEN to listOf("Zwanzig Jahre gestapelt!", "Die Katze hat es gewusst!", "Mein Schilfboot! Es segelt! In der Luft!", "Der Pharao will eine Erklärung! In Bildern!"),
        Culture.HELLAS to listOf("Ich weiß, dass ich nichts … HALT MICH FEST!", "Stimmen wir ab! SCHNELL!", "Die Säule! Dorisch! Nein, flach!"),
        Culture.ROM to listOf("Meine Toga! Nicht hingucken!", "Alle Wege führen nach OBEN!", "Das Aquädukt spritzt!", "Brot! Spiele! HILFE!"),
        Culture.WIKING to listOf("ENDLICH ein guter Tag zum … nee, doch nicht!", "Mein Met! Rettet das MET!", "Das Langboot ist jetzt ein Luftboot!"),
        Culture.MITTELALTER to listOf("Holt den Bader! Oder den Dachdecker!", "Das ist Hexerei! Nein, Wetter!", "Mein Schwein! Mein einziges Schwein!", "Der Dom! Der war fast fertig!"),
        Culture.AZTEKEN to listOf("Der Kakao! Rettet den Kakao!", "Der Kalender hat NICHTS gesagt!", "Mein Federschmuck fliegt vor!"),
        Culture.SEIDE to listOf("Die Mauer ist NEBEN der Stadt! Mist!", "Mein Drachen zieht MICH!", "Zehntausend Schritte heute! Alle in der Luft!"),
        Culture.SIAM to listOf("Der Elefant hält sich an MIR fest!", "Das Reisfeld ist jetzt oben!"),
        Culture.REVOLUTION to listOf("Freiheit! Gleichheit! FESTHALTEN!", "Meine Perücke! Ein Nest!", "Der Kuchen! Es gab doch Kuchen!"),
        Culture.WESTERN to listOf("Mein Hut! Dann das Pferd! DANN ich!", "Diese Stadt ist zu leicht für uns beide!", "Der Saloon dreht sich! Ich hab nichts getrunken!"),
        Culture.VIKTORIA to listOf("Unerhört! Ohne Voranmeldung!", "Mein Zylinder, Sir! Folgen Sie ihm!", "Höchst unschickliches Wetter!"),
        Culture.ZWANZIGER to listOf("Die Kurse steigen! Ich auch!", "Haltet das Orchester fest!", "Mein Charleston war anders gemeint!"),
        Culture.WENDE to listOf("Dreizehn Jahre auf das Auto gewartet!", "Gilt das ab sofort?", "Meine Kassettensammlung!"),
        Culture.NEO to listOf("Mein Haus hat gekündigt!", "Bitte Update abwarten!", "Der Hausroboter war schneller weg!"),
        Culture.HOELLE to listOf("Endlich mal frische Luft!", "Das ist meine Strafe? Schön!", "Der Kessel! Er kippt!"),
        Culture.MOND to listOf("Houston! Es ZIEHT!", "Wo kommt hier Luft her?"),
        Culture.ATLANTIS to listOf("Blubb! Trockene Luft!", "Mein Seepferd scheut!"))

    private val PLAIN = Herald("Neue Konkurrenz", "Heute im Angebot: du", "Eilmeldung von unten", Frame.MODERN, 0xFF23242F.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFC91F.toInt())
    private fun h(foe: String, me: String, gate: String, f: Frame, bg: Long, fg: Long, trim: Long) = Herald(foe, me, gate, f, bg.toInt(), fg.toInt(), trim.toInt())
    private val HERALDS = mapOf(
        Culture.RUHR to h("Am Büdchen erzählt man sich", "Hömma, da kommt wat", "Glück ab", Frame.MODERN, 0xFF2B2A30, 0xFFFFFFFF, 0xFFFFC91F),
        Culture.ALPEN to h("Vom Berg her jodelt", "Der Föhn hat ein Gesicht", "Unterm Gletscher klopft es", Frame.PLAKAT, 0xFF5A3A24, 0xFFFFF4DC, 0xFFC2392E),
        Culture.KARPATEN to h("Im Nebel flüstert man", "Etwas geht um", "Der Sargdeckel klemmt", Frame.BUCH, 0xFF3A2A34, 0xFFF1E6CC, 0xFF9A2F3A),
        Culture.PRAERIE to h("Radio Prärie meldet", "Sturmwarnung, persönlich", "Opas Keller ist offen", Frame.PLAKAT, 0xFF8A3A2A, 0xFFFFF4DC, 0xFFF2C53D),
        Culture.OSTKUESTE to h("Extrablatt! Extrablatt!", "Der Star des Abends", "Achtung, Zugausfall", Frame.ZEITUNG, 0xFFF4EFE2, 0xFF23242F, 0xFFC2392E),
        Culture.MIAMI to h("Heute Nacht am Strand", "Heiß. Windig. Ich.", "Der Pool ist tiefer als gedacht", Frame.VHS, 0xFF2A1A4A, 0xFFFF9AD8, 0xFF35E8F0),
        Culture.ANDEN to h("Die Knotenschnur sagt", "Ein neuer Knoten: du", "Von unten zupft jemand", Frame.KNOTEN, 0xFF6A2F2A, 0xFFFFF0D0, 0xFFF2BE3A),
        Culture.LAPLATA to h("Der Gaucho singt von", "Ein Tango für einen", "Der Grill hat keinen Boden", Frame.PLAKAT, 0xFF23425A, 0xFFFFF4DC, 0xFFF2C94A),
        Culture.RIO to h("Auf Wagen Nummer sieben", "Die Hauptattraktion", "Der Bass kommt von ganz unten", Frame.PLAKAT, 0xFF1F6A5A, 0xFFFFF6C8, 0xFFFF7A5A),
        Culture.NIL to h("Im Teehaus erzählt man", "Der Wind hat heute Namen", "Unterm Sand geht Licht an", Frame.PAPYRUS, 0xFFE4C78E, 0xFF4A3020, 0xFF2F86A0),
        Culture.AEGYPTEN to h("Der Schreiber meißelt", "Ein neues Zeichen: du", "Das siebte Tor knarrt", Frame.PAPYRUS, 0xFFE4C78E, 0xFF4A3020, 0xFFC2502E),
        Culture.KAP to h("Vom Tafelberg gesehen", "Der Südoster ist nichts dagegen", "Rauch über dem Berg", Frame.PLAKAT, 0xFF1F5A6A, 0xFFFFFFFF, 0xFFF2BE3A),
        Culture.INDIEN to h("Demnächst in diesem Kino", "Der Held. Mit Windmaschine.", "Pause! Der Keller brennt", Frame.PLAKAT, 0xFFB0305A, 0xFFFFF0C8, 0xFFF2BE3A),
        Culture.THAI to h("Das Schattenspiel zeigt", "Auftritt des Winds", "Hinter der Leinwand glüht es", Frame.ROLLE, 0xFF7A2A22, 0xFFFFE8B0, 0xFFF2BE3A),
        Culture.VIETNAM to h("Die Wasserpuppen spielen", "Neue Puppe, sehr groß", "Das Becken hat ein Loch", Frame.ROLLE, 0xFF1F5A50, 0xFFFFF4DC, 0xFFD8322A),
        Culture.JAPAN to h("Holzschnitt Nr. 37:", "Die große Welle, in trocken", "Aus dem Brunnen klettert", Frame.ROLLE, 0xFFF1E4C8, 0xFF23314A, 0xFFC2392E),
        Culture.KOREA to h("Folge 16, Vorschau:", "Der Neue in der Straße", "Es wohnt noch jemand unten", Frame.ROLLE, 0xFFF4EFE2, 0xFF2B3A5A, 0xFFE07A9A),
        Culture.OUTBACK to h("Der Buschfunk meldet", "Größer als dein Auto", "Die Mine antwortet", Frame.PLAKAT, 0xFF9A4A2A, 0xFFFFF0D0, 0xFFF2BE3A),
        Culture.SUEDSEE to h("Die Muschel ruft", "Einer kommt quer übers Meer", "Der Vulkan hat Besuch", Frame.WELLEN, 0xFF1F6A7A, 0xFFFFF4DC, 0xFFFF9A5A),
        Culture.LONDON to h("Die BBC bedauert", "Etwas windig, gnädige Frau", "Bitte auf die Lücke achten", Frame.ZEITUNG, 0xFFF4EFE2, 0xFF23242F, 0xFF2F4F8A),
        Culture.PARIS to h("Im Varieté heute Abend", "Der Skandal des Jahres", "Die Knochen klatschen", Frame.PLAKAT, 0xFF23314A, 0xFFFFF0C8, 0xFFD8322A),
        Culture.BERLIN to h("Aushang am Späti", "Kommt rein. Geht durch.", "Heute nicht. Doch, du", Frame.VHS, 0xFF1D1B26, 0xFFFFFFFF, 0xFF7CF03A),
        Culture.RHEIN to h("Der Elferrat verkündet", "Ne kölsche Jeck. In groß.", "Tusch von unten", Frame.PLAKAT, 0xFFB8322A, 0xFFFFFFFF, 0xFFF2C53D),
        Culture.RIVIERA to h("Rien ne va plus", "Jemand hat alles auf Wind", "Die Bank gewinnt. Dich", Frame.PLAKAT, 0xFF6A2030, 0xFFFFF4DC, 0xFFD8B24A),
        Culture.EIS to h("Funkspruch, stark verrauscht", "Messwert: Nein.", "Das Eis hat Augen", Frame.FROST, 0xFF23465A, 0xFFFFFFFF, 0xFF9FE8FF),
        Culture.ATLANTIS to h("Flaschenpost", "Trockener als erwartet", "Es blubbert heiß", Frame.WELLEN, 0xFF12465A, 0xFFBFF6F0, 0xFFF0A04B),
        Culture.MOND to h("Funk von der Rückseite", "Kleiner Schritt, großer Wind", "Der Krater hat kein Ende", Frame.STERNE, 0xFF14182C, 0xFFF4F4F8, 0xFF9FB8FF),
        Culture.HOELLE to h("Durchsage im Kessel 4", "Oh. Hoher Besuch.", "Notausgang entriegelt", Frame.GLUT, 0xFF3A1218, 0xFFFFE0A0, 0xFFFF5A1E),
        Culture.ZUCKER to h("Auf der Pralinenschachtel steht", "Mit Windbeuteln", "Es bohrt von unten", Frame.ZUCKER, 0xFFF08AB0, 0xFFFFFFFF, 0xFF7A4526),
        Culture.STEINZEIT to h("Höhlenwand, frisch bemalt", "Ugh malt dich. Schlecht.", "Höhle hat Husten", Frame.HOEHLE, 0xFF7A5A40, 0xFFF4DCB0, 0xFFB8402E),
        Culture.HELLAS to h("Der Chor singt", "Ein Held. Oder so.", "Der Hund bellt dreifach", Frame.VASE, 0xFFC9683A, 0xFF1D1B26, 0xFF1D1B26),
        Culture.ROM to h("Der Ausrufer am Forum", "Kam, sah und wehte", "Das Becken brodelt", Frame.MOSAIK, 0xFFE8DCC0, 0xFF7A1E22, 0xFF7A1E22),
        Culture.WIKING to h("Der Skalde grölt", "Eine Saga mit Durchzug", "Die Wurzel stöhnt", Frame.RUNEN, 0xFF4A3A30, 0xFFF1E6CC, 0xFF6FA8B8),
        Culture.MITTELALTER to h("Höret, höret!", "Ein Untier, gar garstig", "Der Schlund tut sich auf", Frame.BUCH, 0xFFF1E0B8, 0xFF3A2418, 0xFFB8322A),
        Culture.AZTEKEN to h("Der Codex zeigt", "Tag 1 Wind. Tag 2 auch.", "Neun Stufen abwärts", Frame.CODEX, 0xFFF0DCB0, 0xFF7A2A1E, 0xFF2FA0A0),
        Culture.SEIDE to h("Auf der Bildrolle erscheint", "Ein Drache? Nein. Du.", "Stempel fehlt, Tor offen", Frame.ROLLE, 0xFFF1E4C8, 0xFF2B2430, 0xFFC2392E),
        Culture.REVOLUTION to h("Flugblatt Nr. 1789", "Bürger Sturm", "Unten rollt es auch", Frame.ZEITUNG, 0xFFF1E3C6, 0xFF23314A, 0xFFC2392E),
        Culture.WESTERN to h("GESUCHT", "GESUCHT. Lebend. Schwer.", "Die Mine lacht", Frame.PLAKAT, 0xFFD8B884, 0xFF4A2F1E, 0xFF7A2A1E),
        Culture.VIKTORIA to h("Sonderausgabe, ein Penny", "Der Gentleman aus Luft", "Lift fährt nur abwärts", Frame.ZEITUNG, 0xFFE8DCC0, 0xFF2B2430, 0xFF6A4038),
        Culture.ZWANZIGER to h("Zwischentitel:", "In der Hauptrolle:", "Losungswort: AAAAH", Frame.STUMMFILM, 0xFF14120F, 0xFFF4EFE2, 0xFFD8B24A),
        Culture.WENDE to h("Aktuelle Kamera, unscharf", "Gilt ab sofort", "Endstation. Nicht aussteigen", Frame.VHS, 0xFF3A4A5A, 0xFFFFFFFF, 0xFFF2C53D),
        Culture.VELTHAR to h("Im Hohen Rat raunt man", "Ein Pups. Vom Alpaka.", "Die Kammer war abgeschlossen", Frame.STERNE, 0xFF2E2260, 0xFFE4DCF8, 0xFF35C4B8),
        Culture.WEIHNACHT to h("Türchen Nummer 24", "Ho. Ho. Huiiii.", "Im Kamin sitzt wer anders", Frame.LAMETTA, 0xFF8A1E26, 0xFFFFFFFF, 0xFF2E7A4A),
        Culture.NEO to h("Hologramm lädt … 99 %", "Neuer Nutzer: Wind", "Download abgeschlossen", Frame.HOLO, 0xFF0E1A3A, 0xFF7FE8FF, 0xFFFF6FD0))
}
