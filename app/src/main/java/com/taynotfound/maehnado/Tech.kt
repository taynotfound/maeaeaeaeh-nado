package com.taynotfound.maehnado

/** Wer hier um die Menschheit konkurriert. */
enum class Side(val title: String, val beat: String, val color: Int) {
    STURM("Du", "", 0xFFFFC91F.toInt()),
    ZOMBIES("Zombies", "Die Zombies waren gründlicher. Und langsamer.", 0xFF7DB356.toInt()),
    ZIEGE("Dämonenziege", "Die Dämonenziege hat gewonnen. Mäh, in Moll.", 0xFFE0402E.toInt()),
    HOERNCHEN("Eichhörnchen", "Die Weltherrschaft geht an die Eichhörnchen.", 0xFFD9833A.toInt()),
    SEUCHE("Seuche", "Ein Schnupfen war schneller als du.", 0xFFB06FE0.toInt())
}

enum class Branch(val title: String, val note: String) {
    SYMPTOME("Symptome", "Was die Leute merken"),
    WETTER("Wetter", "Was der Himmel kann"),
    ARSENAL("Mutation", "Deine Waffen, weiterentwickelt"),
    NETZE("Netze", "Strom, Wasser, Gas"),
    RIVALEN("Abwehr", "Gegen die Konkurrenz"),
    VIDEO("Videothek", "Überläufer aus Filmen")
}

/**
 * Forschungsbaum. col/row ist der Platz im Reiter, after die noetige Vorstufe,
 * up die Waffe, die man besitzen muss, genre der Schurke, den man eingesaugt haben muss.
 */
enum class Tech(val branch: Branch, val title: String, val desc: String, val cost: Int, val col: Int, val row: Int, val after: String? = null, val up: Up? = null, val genre: Genre? = null) {
    SCHWINDEL(Branch.SYMPTOME, "Drehwurm", "Menschen fliehen ein Viertel langsamer.", 6, 1, 0),
    SOG(Branch.SYMPTOME, "Magnetismus", "Du greifst Leute aus einem Drittel mehr Abstand.", 12, 0, 1, "SCHWINDEL"),
    SCHNUPFEN(Branch.SYMPTOME, "Abhärtung", "Kranke kosten dich keine Puste mehr, sie bringen welche.", 10, 2, 1, "SCHWINDEL"),
    NIESEN(Branch.SYMPTOME, "Niesanfall", "Alle sieben Sekunden ein Nieser. Er wirkt auf alles im Umkreis.", 20, 2, 2, "SCHNUPFEN"),
    TUEREN(Branch.SYMPTOME, "Türen klemmen", "Aus einstürzenden Häusern entkommt niemand mehr.", 22, 0, 2, "SOG"),
    PANDEMIE(Branch.SYMPTOME, "Du bist das Symptom", "Jeder geholte Mensch gibt doppelt Puste.", 40, 1, 3, "NIESEN"),

    AUGE(Branch.WETTER, "Ruhiges Auge", "Deine Puste hält ein Sechstel länger.", 6, 1, 0),
    GEWITTER(Branch.WETTER, "Gewitterzelle", "Alle acht Sekunden trifft ein Blitz das nächste Haus.", 14, 0, 1, "AUGE"),
    REIF(Branch.WETTER, "Blitzeis", "Rivalen in deiner Nähe rutschen: fast halbes Tempo.", 12, 2, 1, "AUGE"),
    HAGEL(Branch.WETTER, "Hagelschlag", "Alle sechs Sekunden Hagel auf Zombies und Eichhörnchen.", 24, 2, 2, "REIF"),
    ZWILLING(Branch.WETTER, "Doppelwirbel", "Drei Zehntel mehr Abrisskraft.", 24, 0, 2, "GEWITTER"),
    KATEGORIE(Branch.WETTER, "Kategorie sechs", "Ein Siebtel mehr Umfang. Meteorologen kündigen.", 42, 1, 3, "ZWILLING"),

    M_KINDER(Branch.ARSENAL, "Klassenfahrt", "Der Schock hält länger und reicht weiter.", 12, 0, 0, up = Up.KINDER),
    M_REIFEN(Branch.ARSENAL, "Spikereifen", "Reifen überstehen vier Treffer mehr.", 12, 1, 0, up = Up.REIFEN),
    M_HAIE(Branch.ARSENAL, "Rudelhaie", "Immer ein Hai mehr.", 14, 2, 0, up = Up.HAIE),
    M_TINTE(Branch.ARSENAL, "Riesenkrake", "Tintenfische bleiben ein Drittel länger.", 16, 0, 1, "M_KINDER", Up.TINTE),
    M_DIXI(Branch.ARSENAL, "Doppelkabine", "Dixi-Klos kommen zu zweit.", 20, 1, 1, "M_REIFEN", Up.DIXI),
    M_OMAS(Branch.ARSENAL, "Kaffeefahrt", "Immer eine Oma mehr.", 18, 2, 1, "M_HAIE", Up.OMAS),
    M_KUEHE(Branch.ARSENAL, "Muhbombe", "Aufprall mit einem Drittel mehr Umkreis.", 22, 0, 2, "M_TINTE", Up.KUEHE),
    M_TUBA(Branch.ARSENAL, "Tuba-Quintett", "Jedes Uff und jedes Ta reicht weiter und haut fester.", 26, 2, 2, "M_OMAS", Up.TUBA),

    FUNKEN(Branch.NETZE, "Offene Kabel", "Gerissene Leitungen funken länger und weiter.", 10, 0, 0),
    BRUCH(Branch.NETZE, "Rohrbruch", "Überschwemmungen werden um die Hälfte größer.", 10, 1, 0),
    LECK(Branch.NETZE, "Gasgeruch", "Doppelt so viele Häuser hinterlassen ein Gasleck.", 12, 2, 0),
    DUNKEL(Branch.NETZE, "Lichter aus", "Häuser ohne Strom halten ein Drittel weniger aus.", 22, 0, 1, "FUNKEN"),
    STRUDEL(Branch.NETZE, "Strudel", "Überschwemmungen spülen dir Menschen zu.", 24, 1, 1, "BRUCH"),
    KETTE(Branch.NETZE, "Kettenreaktion", "Gasexplosionen laufen fast immer die Leitung entlang.", 28, 2, 1, "LECK"),

    DESINFEKT(Branch.RIVALEN, "Händewaschen", "Die Seuche springt nur noch halb so oft über.", 10, 0, 0),
    NUSS(Branch.RIVALEN, "Nussallergie", "Eichhörnchen kippen schon in deiner Nähe um.", 14, 1, 0),
    FILTER(Branch.RIVALEN, "Zombiefilter", "Eingesaugte Zombies geben ordentlich Puste.", 12, 2, 0),
    WEIHWASSER(Branch.RIVALEN, "Weihwasserregen", "Die Dämonenziege bleibt doppelt so lange verbannt.", 18, 0, 1, "DESINFEKT"),
    KOPFGELD(Branch.RIVALEN, "Kopfgeld", "Jeder erledigte Rival bringt zwei Schrott extra.", 16, 2, 1, "FILTER"),
    PLATZHIRSCH(Branch.RIVALEN, "Platzhirsch", "Was du Rivalen abjagst, zählt für dich: Zombies waren auch mal Menschen.", 40, 1, 2, "NUSS"),

    V_HAI(Branch.VIDEO, "Beckenrand", "", 14, 0, 0, genre = Genre.HAI),
    V_TIER(Branch.VIDEO, "Wildwechsel", "", 14, 1, 0, genre = Genre.TIER),
    V_INSEKT(Branch.VIDEO, "Schwarmwissen", "", 14, 2, 0, genre = Genre.INSEKT),
    V_WUCHERUNG(Branch.VIDEO, "Götterspeise", "", 16, 0, 1, genre = Genre.WUCHERUNG),
    V_ALIEN(Branch.VIDEO, "Mutterschiff", "", 18, 1, 1, genre = Genre.ALIEN),
    V_UNTOTE(Branch.VIDEO, "Betriebsrat der Toten", "", 16, 2, 1, genre = Genre.UNTOTE),
    V_DAEMON(Branch.VIDEO, "Schwarze Messe", "", 18, 0, 2, genre = Genre.DAEMON),
    V_SCHLITZER(Branch.VIDEO, "Fortsetzung folgt", "", 16, 1, 2, genre = Genre.SCHLITZER),
    V_DING(Branch.VIDEO, "Poltergeist-Abo", "", 18, 2, 2, genre = Genre.DING),
    V_KOLOSS(Branch.VIDEO, "Schuhgröße 900", "", 20, 0, 3, genre = Genre.KOLOSS),
    V_NACHT(Branch.VIDEO, "Nachtschicht", "", 16, 1, 3, genre = Genre.NACHT),
    V_FORSCHER(Branch.VIDEO, "Drittmittel", "", 16, 2, 3, genre = Genre.FORSCHER);

    val text get() = genre?.let { "Regelmäßiger Gastauftritt: " + it.help } ?: desc
    val parent get() = after?.let { valueOf(it) }
}

/** Was in den Wohnzimmern der Region gerade umgeht. */
val DISEASES = listOf("Männergrippe", "Montagsfieber", "Homeoffice-Husten", "Akute Unlust", "Schlagerohr", "Bohnenpest", "WLAN-Entzug", "Steuerausschlag", "Kaffeemangel", "Rückspiegel-Röteln", "Selfie-Arm")
