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

/**
 * Zwanzig Trash- und Monsterfilme, ausgewaehlt nach Bekanntheit (Wikipedia-Sprachversionen laut
 * Wikidata) und danach, ob sie zu den Spielregeln passen. Titel und Jahr nach Wikidata (CC0).
 * Die Schurken sind frei beschrieben, Namen aus den Filmen kommen nicht vor.
 * regions: wo der Schurke Stargast ist, als Nummer der Region.
 */
enum class Film(val title: String, val year: Int, val genre: Genre, val villain: String, val intro: String, val outro: String, vararg val regions: Int) {
    NACHBAR("Night of the Living Dead", 1968, Genre.UNTOTE, "Der erste langsame Nachbar", "Ich komme. Dauert.", "Endlich mal schnell!", 0),
    BAER("Cocaine Bear", 2023, Genre.TIER, "Bär mit weißer Nase", "ICH HAB SO VIELE IDEEN!", "HUI! NOCHMAL! NOCHMAL!", 1),
    REIFEN("Rubber", 2010, Genre.DING, "Autoreifen, lässt Köpfe platzen", "…", "Pfffft.", 2),
    GELEE("The Blob", 1958, Genre.WUCHERUNG, "Gelee mit Kinokarte", "Blubb. Noch frei hier?", "Ich zieh Fäden!", 3),
    SCHLANGE("Anaconda", 1997, Genre.TIER, "Schlange, die nachschluckt", "Ich ess dich zweimal.", "Jetzt hab ich 'nen Knoten!", 4),
    KUSCHEL("Gremlins", 1984, Genre.NACHT, "Kuscheltier nach Mitternachtssnack", "Ist es schon nach zwölf?", "Bitte nicht nass machen!", 5),
    SPINNE("Eight Legged Freaks", 2002, Genre.INSEKT, "Spinne aus dem Einkaufszentrum", "Acht Schuhe, alle reduziert!", "Meine Schnürsenkel!", 6),
    PUPPE("Child's Play", 1988, Genre.DING, "Puppe mit Vorstrafen", "Willst du spielen? Musst du.", "Umtausch ausgeschlossen!", 7),
    FLIEGE("The Fly", 1986, Genre.INSEKT, "Forscher, versehentlich Fliege", "Bsss. Doktor Bsss.", "Ich hätte klopfen sollen!", 8, 19),
    ECHSE("Godzilla", 1954, Genre.KOLOSS, "Echse mit Atomatem", "Ist hier Einbahnstraße?", "Tschuldigung, war das Ihr Haus?", 9),
    CAMPER("Friday the 13th", 1980, Genre.SCHLITZER, "Schweiger mit Sportmaske", "…", "… oh.", 10),
    MUTTI("Braindead", 1992, Genre.UNTOTE, "Mutti nach Affenbiss", "Komm zu Mutti!", "Und zieh dir was an!", 11),
    SPRITZE("Re-Animator", 1985, Genre.FORSCHER, "Student mit Leuchtspritze", "Nur ein kleiner Piks!", "Das war erst die Zwischenprüfung!", 12),
    WALDGEIST("The Evil Dead", 1981, Genre.DAEMON, "Waldgeist mit Kellerzugang", "Wer hat das Buch vorgelesen?", "Ich nehm die Kellertreppe!", 13),
    HAI("Jaws", 1975, Genre.HAI, "Hai mit Appetit auf Luftmatratzen", "Dö-döm. Dö-döm.", "Ihr braucht ein größeres Wetter!", 14),
    FLUGHAI("Sharknado", 2013, Genre.HAI, "Hai mit Flugschein", "Kollege! Mein Sturm ist besser!", "Na gut. Fusion.", 15),
    MARS("Mars Attacks!", 1996, Genre.ALIEN, "Marsmännchen mit Humor", "Ack! Wir kommen in Frieden! Ack!", "Ack!", 16),
    CLOWN("Killer Klowns from Outer Space", 1988, Genre.ALIEN, "Clown mit Zuckerwattekanone", "Einmal Zuckerwatte, mit dir drin?", "Meine Nase! Honk!", 17),
    PULLI("A Nightmare on Elm Street", 1984, Genre.SCHLITZER, "Ringelpulli mit Nagelstudio", "Müde? Gut.", "Das träum ich doch nur!", 18),
    TOMATE("Attack of the Killer Tomatoes", 1978, Genre.WUCHERUNG, "Tomate. Einfach eine Tomate.", "Ich bin eine Frucht!", "Ketchuuup!", 20);

    companion object {
        /** Stargast der Region, dazu alte Bekannte, die zur Gegend und zur Reihenfolge passen. */
        fun at(level: Int): List<Film> {
            val reg = level / 3
            val star = entries.firstOrNull { reg in it.regions } ?: entries[level % entries.size]
            val met = entries.filter { f -> f != star && f.regions.min() < reg }
            val extra = min(met.size, if (level < 9) 1 else if (level < 30) 2 else 3)
            return listOf(star) + List(extra) { k -> met[(level * 5 + k * 7) % met.size] }.distinct()
        }
        private fun min(a: Int, b: Int) = if (a < b) a else b
    }
}
