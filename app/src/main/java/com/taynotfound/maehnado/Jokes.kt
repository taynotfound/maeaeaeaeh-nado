package com.taynotfound.maehnado

/** Anlaesse, zu denen der Liveticker etwas zu sagen hat. */
enum class News { START, HOUSE, KIDS, BRAIN, SHARK, SQUID, DIXI, LANDMARK, SITTER, CHAIN, RAGE, LOW, GOATS, TRUCK, CAR, IDLE, OMA, COW, TUBA, BOSS, BOSS_DEAD, DISCO, GIANT, PIZZA, FART, SALE }

/** Alles Gesprochene und Geschriebene. Wer lustiger ist, darf hier anbauen. */
object Jokes {
    val panic = listOf("Mein Carport!", "Nicht der Thermomix!", "Ich hab Parkschein bis 14 Uhr!", "Zahlt das die Hausrat?", "Ich wollte nur Brötchen!", "Das ist doch kein Wetter!",
        "Ich ruf das Ordnungsamt!", "Nehmt Jürgen!", "Wer hat den bestellt?", "Frisch gestrichen!", "Homeoffice, haben sie gesagt!", "Die Wäsche hängt draußen!", "Ich bin im Urlaub!",
        "Der Grill ist noch an!", "Hat jemand genetzt?", "Ist hier noch frei?", "Mein Bausparvertrag!", "Früher war mehr Windstille!", "Ich kenn meine Rechte!", "Das gibt null Sterne!",
        "Kevin, rein mit dir!", "Ich hab doch gelüftet!", "Bitte hinten anstellen!", "Ich hab Rücken!", "Erst die Miete, jetzt das!", "Wo ist der Betriebsrat?",
        "Mein Balkonkraftwerk!", "Ich hab noch Pfand oben!", "Das war denkmalgeschützt!", "Ich bin nur zu Besuch!", "Nicht die gute Gardine!", "Ist das Kunst?", "Muss ich da jetzt mit?", "Ich hab eine Brille auf!",
        "Wer passt auf den Hamster auf?", "Das kommt in die Bewertung!", "Ich hatte Vorfahrt!", "Mama hatte recht!", "Der Akku ist auch gleich leer!", "Ich möchte Ihren Chef sprechen!", "Bei uns im Dorf gab es das nicht!")
    /** In Sonderlagen redet man anders. */
    val local = mapOf(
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
enum class Event(val title: String, val length: Float, val news: News) {
    COWS("KUHREGEN!", 2f, News.COW),
    DISCO("DISCO!", 7f, News.DISCO),
    GIANT("ALLE RIESIG!", 9f, News.GIANT),
    PIZZA("PIZZA IST DA!", 2f, News.PIZZA),
    FART("BOHNENEINTOPF!", 6f, News.FART),
    SALE("SCHLUSSVERKAUF!", 9f, News.SALE)
}
