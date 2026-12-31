package com.taynotfound.maehnado

/** Anlaesse, zu denen der Liveticker etwas zu sagen hat. */
enum class News { GATE, START, HOUSE, KIDS, BRAIN, SHARK, SQUID, DIXI, LANDMARK, SITTER, CHAIN, RAGE, LOW, GOATS, TRUCK, CAR, IDLE, OMA, COW, TUBA, BOSS, BOSS_DEAD, DISCO, GIANT, PIZZA, FART, SALE,
    POWER, WATER, GAS, PUMP, BOOM, FIRE, ZOMBIE, SQUIRREL, ZSQUIRREL, DEMON, PLAGUE, FILM, FULLMOON, VACCINE, SERVICE, NUTS, GRAVES, SHORT, CINEMA, PAPER, BEER,
    LAMA, RAT, VIRUS, PILL, RICH, WAR, WALL, CURSE,
    WOLF, VAMP, TWISTER, DOOM, DOOM_OFF, COUNCIL }

/** Alles Gesprochene und Geschriebene. Wer lustiger ist, darf hier anbauen. */
object Jokes {
    val panic = listOf("Mein Carport!", "Nicht der Thermomix!", "Ich hab Parkschein bis 14 Uhr!", "Zahlt das die Hausrat?", "Ich wollte nur Brötchen!", "Das ist doch kein Wetter!",
        "Ich ruf das Ordnungsamt!", "Nehmt Jürgen!", "Wer hat den bestellt?", "Frisch gestrichen!", "Homeoffice, haben sie gesagt!", "Die Wäsche hängt draußen!", "Ich bin im Urlaub!",
        "Der Grill ist noch an!", "Hat jemand genetzt?", "Ist hier noch frei?", "Mein Bausparvertrag!", "Früher war mehr Windstille!", "Ich kenn meine Rechte!", "Das gibt null Sterne!",
        "Kevin, rein mit dir!", "Ich hab doch gelüftet!", "Bitte hinten anstellen!", "Ich hab Rücken!", "Erst die Miete, jetzt das!", "Wo ist der Betriebsrat?",
        "Mein Balkonkraftwerk!", "Ich hab noch Pfand oben!", "Das war denkmalgeschützt!", "Ich bin nur zu Besuch!", "Nicht die gute Gardine!", "Ist das Kunst?", "Muss ich da jetzt mit?", "Ich hab eine Brille auf!",
        "Wer passt auf den Hamster auf?", "Das kommt in die Bewertung!", "Ich hatte Vorfahrt!", "Mama hatte recht!", "Der Akku ist auch gleich leer!", "Ich möchte Ihren Chef sprechen!", "Bei uns im Dorf gab es das nicht!")
    val zombie = listOf("Gehirn?", "Hrrrgh. Moin.", "Langsam, langsam.", "Mein Arm! Ach, da.", "Früher war ich Beamter.", "Vegan? Gehirn aus Soja?", "Ich bin schon tot, danke.")
    val squirrel = listOf("Weltherrschaft! Dann Nüsse!", "Erst der Strom, dann ihr!", "Nieder mit dem Vogelhaus!", "Ich weiß, wo du schläfst.", "Für den Haselstrauch!", "Wo hab ich die Bombe vergraben?")
    val demon = listOf("Mäh, Sterblicher.", "Sechs, sechs, sechs Kilo Heu!", "Unterschreib hier. Mit Klee.", "Die Finsternis ist trächtig.")
    val eater = listOf("Ich? Gefressen? Nein.", "Der Hut lag da schon.", "Das ist nicht mein Arm.", "Detlef darf nichts merken.", "Mmh. Dreispitz.", "Er wollte in meinen Mund.")
    val watcher = listOf("GÜNTHER!", "Günther, wo ist der Postbote?", "Woher hast du den Hut?", "Das schmeckt nach Mensch, Günther.", "Ich guck kurz weg.", "Schon wieder Hände, Günther?!")
    val rat = listOf("Pssst. Schlaf schön.", "Piks!", "Nur ein kleiner Stich.", "Licht aus, Nadel raus.", "Akupunktur! Sozusagen.")
    val virus = listOf("Ich teile gern. Mich.", "Darf ich rein?", "Mutieren macht Spaß!", "Wo ist deine Nase?", "Seife? IIIH!")
    val pill = listOf("UNZ UNZ UNZ!", "Nur eine! Haha. Nein.", "Wer schläft, verliert!", "Drop it! Ihn. Den Kreislauf.", "Afterhour für immer!")
    val rich = listOf("Hier fehlt ein Golfplatz.", "Papa hat ein Boot. Das Boot hat ein Boot.", "Arm? Einfach nicht machen!", "Sorry, bin gerade auf Sylt. Mental.", "Handicap? Ja, Charakter.", "Ist der Smoothie regional?")
    val slime = listOf("BLUBB. Umarmung?", "Ich war mal ein Taschentuch!", "Hände waschen? Womit?", "Ich bin 90 % Rotz, 10 % Gefühl.", "HATSCH… nee, doch nicht.")
    val soldier = listOf("DU hast gehupt!", "Wer hat angefangen? Egal!", "Mein Zaun! Meiner!", "Gib mir meine Bohrmaschine wieder!", "Und dein Kuchen war trocken!", "Ich grüße dich NIE wieder!")
    val guard = listOf("Bürgerwehr! Zurück!", "Nicht in unserer Straße!", "Mit Bratpfanne und Mut!", "Mehr Sand! MEHR SAND!", "Haltet die Mauer!")
    val wolf = listOf("Auuuu! Tschuldigung. Reflex.", "Wer ist hier der Brave?", "Ich hab Flöhe. Und dich.", "Rasieren lohnt nicht.")
    val vamp = listOf("Darf ich reinkommen? Danke.", "Welche Blutgruppe? Egal.", "Knoblauch? Unhöflich!", "Ich glitzere NICHT.")
    val citizen = listOf(listOf("Wasser! Frisches Wasser!", "Brunnen läuft. Ich auch."), listOf("Der Nächste bitte! Alle!", "Sagen Sie mal Sturm."), listOf("Brennt's hier? Ja. Überall.", "Eimer voll, Hose auch."), listOf("Rüben! Fast ohne Trümmer!", "Mehr Bürger gebraucht!"), listOf("Korn kommt! Platz da!", "Der Esel hat Rücken. Ich bin der Esel."), listOf("Teller! Halten jedem Wind stand! Fast!", "Mit Goldrand. Für die Villa."), listOf("Speicher voll, Magen leer.", "Ich zähle Körner. Wieder von vorn."), listOf("Hier soll es ruhig sein!", "Der Makler sagte: gute Luft.", "Zimmer mit Aussicht. Auf was?"))
    val imp = listOf("Ist das hier der Kindergeburtstag?", "Chef sagt, ich soll piksen.", "Oben ist es ja NOCH schlimmer!", "Hihi! Seele to go!", "Ich bin nur Praktikant!")
    val rooster = listOf("Weißt du, was DER gesagt hat?", "Ich will ja nichts sagen, ABER …", "Und das lässt du dir gefallen?", "Der Zaun steht auf DEINER Seite!", "KIKERIKRIEG!")
    val brigade = listOf("Ruhig bleiben! AAAH!", "Der Schlauch klemmt!", "Keller links, Klo rechts!", "Ich bin freiwillig hier. Glaub ich.")
    val rescued = listOf("Ich hab Kuchen dabei!", "Ist da unten WLAN?", "Mein Meerschwein kommt mit!", "Endlich sehe ich mal die Nachbarn!", "Danke, Helga!", "Ich hab den Herd an! … Nee, aus.")
    val duty = listOf("%s bleibt stehen. Ich hab gerade gewischt.", "Kehrwoche in %s. Auch für Wetter.", "In %s hab ich alle Schlüssel. ALLE.")
    /** Auftritt des eigenen Monsters. */
    val arrive = listOf("%s? Klingt lecker.", "%s weiß noch nichts von seinem Pech.", "Guten Tag, %s. Es zieht gleich.", "%s hat ein Dach. Noch.", "Nur kurz durch %s. Ganz kurz.")
    val again = listOf("Da bin ich wieder, %s!", "%s! Ihr habt ja renoviert!", "%s, ich hab was vergessen: den Rest.", "Vermisst, %s?")
    val legend = listOf("In %s singen sie Lieder über mich.", "%s kennt mich aus dem Geschichtsunterricht.", "Eure Großeltern lassen grüßen, %s.")
    val memory = listOf("Nicht DER schon wieder!", "Ich hab doch gerade erst gestrichen!", "Letztes Mal hatte ich noch einen Bruder. Und ein Dach.", "Diesmal hab ich Schrauben!", "Er ist zurück! Und dicker!", "Das Denkmal war nett gemeint!", "Mein Therapeut sagte, du kommst nicht wieder!")
    val saga = listOf("Uropa hat davon erzählt! Keiner hat ihm geglaubt!", "Wie auf dem alten Teppich!", "Die Sage! Sie hat ein Gesicht!", "In der Chronik war er kleiner!")
    val tornado = listOf("DAS IST MEINE STADT!", "Platz da, Kleinvieh!", "Ich hatte mal ein Horn.", "Spürst du den Wind? ICH BIN DER WIND.", "Pups dich weg!")
    val animal = listOf("Fütterungszeit?", "Endlich Ausgang!", "Der Zaun war eh offen.", "Ich bin nur zu Besuch.", "Wer gafft hier wen an?")
    fun noise(v: Int) = listOf("TÖRÖÖ!", "ROAR?", "WUFF!", "OINK!", "GACK!", "WIEHER!")[v % 6]
    val sick = listOf("Hatschi!", "Nur 37,2. Ich sterbe!", "Ist das ansteckend? Hust.", "Hat jemand ein Taschentuch?", "Meine Nase hat Durchfall!")
    /** In Sonderlagen redet man anders. */
    val local = mapOf(
        Theme.VELTHAR to listOf("Ich bin unsterblich! Dachte ich!", "Wer hat dich denn erschaffen?", "Das melde ich dem Hohen Rat!", "Mein Nektar! Verschüttet!", "Sterbliches Wetter! Hier! Skandal!", "Ich bin der Gott der Fenster! ZU!"),
        Theme.WEIHNACHT to listOf("Nicht der Baum! NICHT DER BAUM!", "Die Gans ist noch drin!", "Wir schenken uns dieses Jahr nichts!", "Das war die letzte Lichterkette!", "Stille Nacht? HA!", "Kassenbon! Wo ist der Kassenbon?"),
        Theme.MEER to listOf("Blubb!", "Blubb blubb Hausrat!", "Mein Haus ist undicht!", "Wer hat den Stöpsel gezogen?", "Nicht das Aquarium!", "Ich kann gar nicht schwimmen!"),
        Theme.MOND to listOf("Ein kleiner Schritt weg hier!", "Houston, wir haben Wetter!", "Hier GIBT es keinen Wind!", "Wer hat das Fenster aufgemacht?", "Nicht die Fahne!", "Im Weltall hört dich jeder meckern!"),
        Theme.HOELLE to listOf("Endlich Durchzug!", "Hölle, was für ein Wetter!", "Ich war doch immer brav! Fast!", "Der Chef wird kochen!", "Nummer 6.661.204, bitte!", "Ist das noch Strafe oder schon Wetter?"),
        Theme.SUESS to listOf("Mein Haus schmilzt!", "Nicht die Sahne!", "Ich bin auf Diät!", "Wer hat das Dach gegessen?", "Zucker schießt ein!", "Ich brauche einen Löffel!"))
    val jurgen = "Ich bin Jürgen."
    val penguin = listOf("Nööt?", "NÖÖÖT!", "Nööt. Nööt.", "Nö.", "Nööötausgang?")
    val kid = listOf("Höher!", "Ich zuerst!", "Mama guckt nicht!", "Schneller!", "Darf Finn auch?", "Ich hab keine Angst!", "Freihändig!")
    val goat = listOf("Mäh.", "Meh.", "Määhr davon.", "Kenn ich schon.", "Mähnsch.", "Schmeckt nach Putz.")
    val sitter = listOf("Besetzt.", "Es zieht.", "Moment noch.", "Tür zu!", "Papier ist alle.", "Seite drei fehlt.")
    val truck = listOf("Leichte Brise, hieß es!", "Regenrisiko 20 Prozent!", "Volle Pulle, Uwe!", "Das steht nicht im Skript!")

    private val news = mapOf(
        News.START to listOf("Leichte Brise erwartet. Experten entspannt.", "Wetterbericht: heiter bis Ziege.", "Bürgermeister: »Wir haben einen Laubsauger.«"),
        News.HOUSE to listOf("Immobilienmarkt in Bewegung.", "Altbau jetzt Neubau. Beziehungsweise Bauplatz.", "Makler nennt Trümmer »offene Raumgestaltung«.", "Mietpreise trotzdem gestiegen.", "Handwerker frühestens im März 2041."),
        News.KIDS to listOf("Hüpfburg-Branche fürchtet Konkurrenz.", "Schulausflug spontan in die Luft verlegt.", "Kita meldet: heute kein Mittagsschlaf."),
        News.BRAIN to listOf("Mann verliert Kopf wegen Reifendruck.", "Geplatztes Hirn: Besitzer merkt nichts.", "Winterreifenpflicht neu diskutiert."),
        News.SHARK to listOf("Haie im Landesinneren. Bademeister ratlos.", "Hai: »Schmeckt nach Rigips.«", "Aquarium vermisst nichts. Verdächtig."),
        News.SQUID to listOf("Tintenfisch ohrfeigt Reihenhaus.", "Acht Arme, null Mitgefühl.", "Oktopus sagt, er sei ein Kalmar."),
        News.DIXI to listOf("Festival fällt aus. Klo nicht.", "Blauer Fleck entpuppt sich als blauer Fleck.", "Passant getroffen. Will nicht reden."),
        News.LANDMARK to listOf("Wahrzeichen weg. Postkarten jetzt wertvoll.", "Stadtführung um 40 Minuten kürzer.", "UNESCO streicht eine Zeile."),
        News.SITTER to listOf("Mann auf Klo: »Ich war zuerst hier.«", "Haus weg, Sitzung läuft weiter.", "Badezimmer jetzt mit Panoramablick."),
        News.CHAIN to listOf("Abrissfirma meldet Kurzarbeit.", "Google Maps kommt nicht mehr hinterher.", "Statiker weint."),
        News.RAGE to listOf("WARNSTUFE LILA. Die gab es vorher nicht.", "Tornado hat schlecht geschlafen.", "Bitte jetzt nicht lüften."),
        News.LOW to listOf("Tornado kurzatmig. Rauchen kann schaden.", "Bürger hoffen auf Asthma.", "Lüftchen in der Krise."),
        News.GOATS to listOf("Ziegenherde lacht. Grund: alles.", "Ziegen bewerten Unwetter mit fünf Hufen.", "Ziege zum Reporter: »Mäh.«"),
        News.TRUCK to listOf("Wetterdienst korrigiert Prognose nach oben.", "Ventilator verliert gegen Tornado. Physik bestätigt.", "Uwe geht es gut."),
        News.CAR to listOf("Parkplatzproblem gelöst.", "Auto fliegt. Tempolimit unklar.", "Falschparker endlich entfernt."),
        News.OMA to listOf("Seniorin fällt aus Wolke. »Ich helfe nur kurz.«", "Handtasche enthielt Ziegelstein und Hustenbonbons.", "Rollator jetzt mit Allrad."),
        News.COW to listOf("Kuh fliegt. Bauer: »Tut sie sonst nicht.«", "Milchpreis stürzt ab. Milch auch.", "Bodenhaltung vorübergehend ausgesetzt."),
        News.TUBA to listOf("Blaskapelle bläst Reihenhaus um.", "Nachbarn klagen über Uff. Und über Ta.", "Tuba gilt jetzt als Baugerät."),
        News.BOSS to listOf("Lokalmatador stellt sich dem Wetter.", "Endgegner erschienen. Hatte Termin.", "Zeuge: »Der war gestern noch kleiner.«"),
        News.BOSS_DEAD to listOf("Endgegner verreist. Rückkehr ungewiss.", "Stadt bietet jetzt freie Stelle als Endgegner.", "Kampf entschieden: Wetter gewinnt."),
        News.DISCO to listOf("Spontane Disco. Ursache: Physik.", "Tanzverbot verweht.", "DJ ist ein Stromausfall."),
        News.GIANT to listOf("Alle plötzlich riesig. Hosen nicht.", "Türrahmen melden sich krank.", "Arzt: »Das verwächst sich.«"),
        News.PIZZA to listOf("Pizzabote trotzt Sturm. 30 Minuten eingehalten.", "Mit extra Zwiebeln. Das merkt man.", "Trinkgeld weggeweht."),
        News.FART to listOf("Sturm hatte Bohnen. Anwohner informiert.", "Bitte Fenster und Nasen geschlossen halten.", "Methanwerte: ja."),
        News.SALE to listOf("Alles muss raus. Auch die Wände.", "Zwei Trümmer zum Preis von einem.", "Rabatt auf Ruinen."),
        News.POWER to listOf("Stromausfall. Jugend spricht mit Eltern.", "Licht weg. Vermieter: »War so abgemacht.«", "Kabel liegt offen. Bitte nicht probieren."),
        News.WATER to listOf("Rohrbruch. Stadt wirbt jetzt mit Seeblick.", "Hydrant sprudelt. Hunde irritiert.", "Kein Wasser mehr. Feuerwehr bläst."),
        News.GAS to listOf("Es riecht nach Gas. Oder nach Bernd.", "Küche kalt. Alle suchen eine Pizzeria.", "Bitte jetzt kein Räucherstäbchen."),
        News.PUMP to listOf("Kein Strom, keine Pumpe, kein Kaffee.", "Wasserturm leer. Stecker war gezogen.", "Physik: Wasser braucht Strom, um hochzulaufen."),
        News.BOOM to listOf("Gas trifft Funke. Es war sofort Liebe.", "Knall gehört. Grillsaison eröffnet.", "Haus jetzt mit offenem Grundriss."),
        News.FIRE to listOf("Es brennt. Nachbar holt Würstchen.", "Feuer greift über. Wasser war aus.", "Brandschutzbeauftragter hatte Urlaub."),
        News.ZOMBIE to listOf("Tote stehen auf. Rentenkasse entsetzt.", "Zombies in der Innenstadt. Tempo wie immer.", "Zombie sucht Gehirn. Im Rathaus Fehlanzeige."),
        News.SQUIRREL to listOf("Eichhörnchen fordern Weltherrschaft. Und Nüsse.", "Nagetiere besetzen Umspannwerk.", "Eichhörnchen gründen Partei. Umfrage: 12 Prozent."),
        News.ZSQUIRREL to listOf("Untotes Eichhörnchen gesichtet. Es vergaß, wo es begraben war.", "Zombiehörnchen: niedlich bis zum Biss."),
        News.DEMON to listOf("Ziege beschwört Finsternis. Frisst danach Hecke.", "Pentagramm im Vorgarten. Ordnungsamt misst nach.", "Kirche warnt vor Paarhufern."),
        News.PLAGUE to listOf("Neue Krankheit. Symptome: ja.", "Alle husten. Keiner war's.", "Ärzte raten zu Tee. Tee ist aus."),
        News.FILM to listOf("Filmmonster in der Stadt. Drehgenehmigung fehlt.", "Trashfilm bricht aus. Kritik gemischt.", "Statist verlangt Gage von Ungeheuer."),
        News.FULLMOON to listOf("Vollmond. Ziege dreht auf.", "Mond voll. Kneipe auch."),
        News.VACCINE to listOf("Impfbus hält. Virus steigt aus.", "Alle geimpft, die Pflaster haben Dinos."),
        News.SERVICE to listOf("Stadtwerke reparieren Leitung. Rechnung kommt.", "Techniker war da. Zwischen 8 und 16 Uhr."),
        News.NUTS to listOf("Rekordernte bei Nüssen. Das bedeutet Krieg.", "Eichhörnchen rekrutieren auf dem Spielplatz."),
        News.GRAVES to listOf("Friedhof hat Tag der offenen Tür.", "Grabstein zu vermieten, kaum benutzt."),
        News.SHORT to listOf("Kurzschluss. Jemand hat Toast in den Föhn gesteckt.", "Sicherung raus. Hausmeister auch."),
        News.CINEMA to listOf("Freiluftkino außer Kontrolle.", "Vorstellung ausverkauft, Publikum verspeist."),
        News.PAPER to listOf("Klopapier im Angebot. Alle rennen.", "Panikkäufe: Nudeln, Papier, Nudeln aus Papier."),
        News.BEER to listOf("Freibier im Auge des Sturms!", "Wer zuerst weht, trinkt zuerst."),
        News.LAMA to listOf("Lama mit elf Hüten gesehen. Besitzer fehlen.", "Zweites Lama entsetzt: »GÜNTHER!«"),
        News.RAT to listOf("Ratten mit Nadeln unterwegs. Schlaf gestrichen.", "Schneiderei vermisst 4000 Nadeln.", "Akupunktur jetzt kostenlos und unfreiwillig."),
        News.VIRUS to listOf("Virus hat sich geteilt. Über die Hälfte ist begeistert.", "Seife ausverkauft. Virus erleichtert."),
        News.PILL to listOf("Party läuft seit drei Tagen. Gäste eher nicht mehr.", "Polizei warnt: bunt, klein, saudumm.", "Tanzfläche voll. Notaufnahme auch."),
        News.RICH to listOf("Wohnviertel wird Golfplatz. Loch 1 ist Ihr Bad.", "Schnösel parkt Yacht auf Gehweg.", "Golfwagen überholt Krankenwagen."),
        News.GATE to listOf("Tor zur Hölle geöffnet. Bauamt wurde nicht gefragt.", "Es riecht nach Schwefel. Und nach Eintritt frei.", "Hölle meldet Fachkräfteüberschuss."),
        News.WAR to listOf("Streithahn gesichtet. Er hat gehört, was SIE gesagt hat.", "Pfannen ausverkauft. Pantoffeln auch.", "Nachbarn reden wieder miteinander. Sehr laut.","Linke Straßenseite erklärt rechter den Krieg.", "Krieg ausgebrochen. Grund wird nachgereicht.", "Frieden scheitert an Parkplatz."),
        News.WALL to listOf("Bürger bauen Sandmauer. Wirbel bedankt sich für Sand.", "Bauhof meldet: Sandkästen leer.", "Freiwillige stapeln Säcke. Und Mut."),
        News.WOLF to listOf("Vollbartträger heult Mond an. Anwohner auch.", "Hundesteuer für Nachbarn gefordert."),
        News.VAMP to listOf("Blasser Herr bittet um Einlass. Und um einen Liter.", "Knoblauch ausverkauft. Pech."),
        News.TWISTER to listOf("Sturm auf dem Weg. Er sieht aus, als hätte er schon ein Ziel.", "Unwetterwarnung: Es kann beleidigend werden."),
        News.DOOM to listOf("Weltuntergang begonnen. Müllabfuhr kommt trotzdem.", "Ende der Welt: Bitte Fenster schließen.", "Prophet hatte recht. Peinlich für alle."),
        News.DOOM_OFF to listOf("Weltuntergang abgesagt. Montag also doch Schule.", "Sturm rettet Welt. Für sich."),
        News.COUNCIL to listOf("Stadtrat baut Brunnen. Mitten im Sturm.", "Neubaugebiet erschlossen. Von allen Seiten.", "Stadtrat: Mehr Arbeitskräfte gebraucht. Und Dächer.", "Zuzug! Drei Zelte mit Aussicht.", "Laufbursche verlangt Gefahrenzulage."),
        News.CURSE to listOf("Zootiere reden rückwärts. Wärter kündigt.", "Dackel beschwört Unterwelt.", "Tiere gehorchen Ziege. Ziege unterschreibt nichts."),
        News.IDLE to listOf("Umfrage: 60 Prozent dagegen, 40 weggeflogen.", "Taube behält als Einzige die Nerven.", "Bahn fährt trotzdem nicht.", "Horoskop: Heute lieber nicht wohnen.", "Mann saugt Einfahrt. Unverdrossen.", "Wetterfrosch hat gekündigt.", "Jürgens Katze heißt auch Jürgen.", "Meteorologe: »Ich hab Kunst studiert.«", "Jürgen weiterhin vermisst.", "Bäckerei hat noch geöffnet.", "Gartenzwerg in 300 Metern Höhe gesichtet.", "Nachbar findet, der Wind sei zu laut.", "Ordnungsamt verteilt Knöllchen an Luft.")
    )
    fun line(n: News, k: Int) = news.getValue(n).let { it[k % it.size] }

    val lost = listOf("Das Ordnungsamt lobt die Windstille.", "Jemand hat ein Fenster zugemacht.", "Selbst der Föhn ist enttäuscht.", "Eine Oma hat zurückgepustet.", "Die Bäckerei hatte durchgehend geöffnet.", "Ein Kleinkind hat dich ausgeniest.", "Die Ziege tut, als kennt sie dich nicht.", "Ein Fächer hätte mehr geschafft.", "Der Wetterbericht nennt dich »Hauch«.", "Man hat dich für Zugluft gehalten.")
    /** Untertitel auf dem Titelbild. */
    val splash = listOf("Amtliche Unwetterwarnung, Stufe Ziege", "Jetzt mit 300 Prozent mehr Kuh", "Von Ziegen empfohlen", "Enthält Spuren von Jürgen", "Statiker hassen diesen Trick", "Kein Dixi-Klo kam zu Schaden. Fast.", "Bekannt aus dem Vorgarten",
        "Pädagogisch wertlos", "Laut Oma »ganz schön windig«", "Jetzt auch auf dem Mond", "Bitte nicht im Bad spielen", "Mäh.", "Versicherung zahlt nicht", "Besser als Lüften")
    val poke = listOf("Hey!", "Finger weg!", "Das kitzelt!", "Rülps. Verzeihung.", "Ich hatte Bohnen.", "Drück lieber den Knopf!", "Noch einmal und ich puste!", "Aua. Mein Auge.", "Du hast fettige Finger.")
    val stamps = listOf("HÖHERE ZIEGE", "ABGELEHNT", "KANN SO BLEIBEN", "WAR SO", "GEHT AUFS HAUS", "UWE WAR'S", "ZU DEN AKTEN")
}

/** Der dritte Ziegentaler: was die Ziege heute sehen will. */
enum class Wish(val want: (Int) -> Int, val text: String, val why: String) {
    CARS({ 8 + it / 3 }, "%d Autos", "Sie parken auf der Wiese."),
    TREES({ 14 + it / 3 }, "%d Bäume", "Die Ziege wollte die Rinde."),
    PEOPLE({ 14 + it / 2 }, "%d Leute mitnehmen", "Mitfahrgelegenheit."),
    SITTERS({ 2 + it / 14 }, "%d Männer auf Klo", "Irgendwer muss ja."),
    RAGE({ 1 + it / 16 }, "%d-mal Mählstrom", "Lila steht dir.");
}

/** Zwischenfaelle, die niemand bestellt hat. */
enum class Event(val title: String, val length: Float, val news: News, val needs: Side? = null) {
    COWS("KUHREGEN!", 2f, News.COW),
    DISCO("DISCO!", 7f, News.DISCO),
    GIANT("ALLE RIESIG!", 9f, News.GIANT),
    PIZZA("PIZZA IST DA!", 2f, News.PIZZA),
    FART("BOHNENEINTOPF!", 6f, News.FART),
    SALE("SCHLUSSVERKAUF!", 9f, News.SALE),
    FULLMOON("VOLLMOND!", 10f, News.FULLMOON, Side.ZIEGE),
    VACCINE("IMPFBUS!", 2f, News.VACCINE, Side.SEUCHE),
    SERVICE("STÖRDIENST!", 2f, News.SERVICE),
    NUTS("NUSSERNTE!", 2f, News.NUTS, Side.HOERNCHEN),
    GRAVES("TOTENSONNTAG!", 2f, News.GRAVES),
    SHORT("KURZSCHLUSS!", 2f, News.SHORT),
    CINEMA("FILMABEND!", 2f, News.CINEMA),
    PAPER("KLOPAPIER DA!", 2f, News.PAPER),
    BEER("FREIBIER!", 7f, News.BEER)
}
