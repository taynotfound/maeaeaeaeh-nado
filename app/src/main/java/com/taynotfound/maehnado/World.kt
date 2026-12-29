package com.taynotfound.maehnado

/** Die Welt besteht aus Kontinenten, Regionen und Orten. Laender gibt es absichtlich nicht. */
enum class Theme(ground: Long, street: Long, patch: Long, val roofs: IntArray, val walls: IntArray, val tree: Tree) {
    MILD(0xFFA9BC72, 0xFF6D6A73, 0xFF8FA85C, iarr(0xFFB4472F, 0xFF8D3B34, 0xFF5B5563), iarr(0xFFF1E3C6, 0xFFE4BE8C, 0xFFD9D4CF, 0xFFC98563), Tree.ROUND),
    ALPINE(0xFFC5D3B4, 0xFF757481, 0xFF9DB98B, iarr(0xFF6B4330, 0xFF4F3A3A, 0xFFE9EEF0), iarr(0xFFF7F0E2, 0xFFB98556, 0xFFD8B78D), Tree.FIR),
    WARM(0xFFD8C184, 0xFF837A74, 0xFFB7B265, iarr(0xFFC9603A, 0xFFDB8248, 0xFF9E4B3A), iarr(0xFFFFF3DD, 0xFFF3C98B, 0xFFEFA98A, 0xFF9CC4C1), Tree.PALM),
    DESERT(0xFFE3B978, 0xFF9A8272, 0xFFCF9F5F, iarr(0xFFB9764A, 0xFFD39A64, 0xFF8A5A45), iarr(0xFFF0D2A0, 0xFFDDAE77, 0xFFF8E7C8), Tree.CACTUS),
    ICE(0xFFDCEBEF, 0xFFB6CBD6, 0xFFC8DDE6, iarr(0xFFD8222A, 0xFF2F6E8E, 0xFFE8832A), iarr(0xFFF7FBFC, 0xFFE5B93C, 0xFFBFD4DD), Tree.SPIKE);

    val ground = ground.toInt()
    val street = street.toInt()
    val patch = patch.toInt()

    enum class Tree { ROUND, FIR, PALM, CACTUS, SPIKE }
}

private fun iarr(vararg c: Long) = IntArray(c.size) { c[it].toInt() }

class City(val name: String, val joke: String)
class Region(val name: String, val note: String, val theme: Theme, vararg val cities: City)
class Continent(val name: String, vararg val regions: Region)
class Level(val index: Int, val city: City, val region: Region, val continent: Continent)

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
    )

    val levels: List<Level> = buildList {
        for (c in continents) for (r in c.regions) for (city in r.cities) add(Level(size, city, r, c))
    }
    const val PER_CONTINENT = 6
}

enum class Up(val title: String, val desc: String, val baseCost: Int, val absurd: Boolean) {
    KINDER("Kinder", "Einsaugen, ausspucken. Menschen fallen in Schockstarre, Ziegen lachen und schenken dir Puste.", 60, true),
    REIFEN("Autoreifen", "Rollen los und lassen Gehirne platzen. Profil: 1,6 mm.", 70, true),
    HAIE("Haie", "Beißen Häuser. Das Meer vermissen sie nicht.", 80, true),
    TINTE("Tintenfische", "Acht Ohrfeigen gleichzeitig. Tinte legt den Wetterdienst lahm.", 110, true),
    DIXI("Dixi-Klos", "Besetzt. Bis zum Aufprall.", 130, true),
    GROESSE("Dicke Luft", "Mehr Umfang, mehr Wumms.", 45, false),
    TEMPO("Rückenwind", "Schneller da, schneller weg.", 40, false),
    PUSTE("Raucherlunge, geheilt", "Mehr Puste für lange Abrisse.", 40, false);

    fun cost(level: Int): Int {
        var c = baseCost.toDouble()
        repeat(level) { c *= 1.75 }
        return (c / 5).toInt() * 5
    }

    companion object { const val MAX = 8 }
}
