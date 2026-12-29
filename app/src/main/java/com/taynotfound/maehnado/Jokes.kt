package com.taynotfound.maehnado

/** Anlaesse, zu denen der Liveticker etwas zu sagen hat. */
enum class News { START, HOUSE, KIDS, BRAIN, SHARK, SQUID, DIXI, LANDMARK, SITTER, CHAIN, RAGE, LOW, GOATS, TRUCK, CAR, IDLE }

/** Alles Gesprochene und Geschriebene. Wer lustiger ist, darf hier anbauen. */
object Jokes {
    val panic = listOf("Mein Carport!", "Nicht der Thermomix!", "Ich hab Parkschein bis 14 Uhr!", "Zahlt das die Hausrat?", "Ich wollte nur Brötchen!", "Das ist doch kein Wetter!",
        "Ich ruf das Ordnungsamt!", "Nehmt Jürgen!", "Wer hat den bestellt?", "Frisch gestrichen!", "Homeoffice, haben sie gesagt!", "Die Wäsche hängt draußen!", "Ich bin im Urlaub!",
        "Der Grill ist noch an!", "Hat jemand genetzt?", "Ist hier noch frei?", "Mein Bausparvertrag!", "Früher war mehr Windstille!", "Ich kenn meine Rechte!", "Das gibt null Sterne!",
        "Kevin, rein mit dir!", "Ich hab doch gelüftet!", "Bitte hinten anstellen!", "Ich hab Rücken!", "Erst die Miete, jetzt das!", "Wo ist der Betriebsrat?")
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
        News.IDLE to listOf("Jürgen weiterhin vermisst.", "Bäckerei hat noch geöffnet.", "Gartenzwerg in 300 Metern Höhe gesichtet.", "Nachbar findet, der Wind sei zu laut.", "Ordnungsamt verteilt Knöllchen an Luft.")
    )
    fun line(n: News, k: Int) = news.getValue(n).let { it[k % it.size] }

    val lost = listOf("Das Ordnungsamt lobt die Windstille.", "Jemand hat ein Fenster zugemacht.", "Selbst der Föhn ist enttäuscht.", "Eine Oma hat zurückgepustet.", "Die Bäckerei hatte durchgehend geöffnet.")
    val stamps = listOf("HÖHERE ZIEGE", "ABGELEHNT", "KANN SO BLEIBEN", "WAR SO")
}

/** Der dritte Ziegentaler: was die Ziege heute sehen will. */
enum class Wish(val want: (Int) -> Int, val text: String, val why: String) {
    CARS({ 8 + it / 3 }, "%d Autos", "Sie parken auf der Wiese."),
    TREES({ 14 + it / 3 }, "%d Bäume", "Die Ziege wollte die Rinde."),
    PEOPLE({ 14 + it / 2 }, "%d Leute mitnehmen", "Mitfahrgelegenheit."),
    SITTERS({ 2 + it / 14 }, "%d Männer auf Klo", "Irgendwer muss ja."),
    RAGE({ 1 + it / 16 }, "%d-mal Mählstrom", "Lila steht dir.");
}
