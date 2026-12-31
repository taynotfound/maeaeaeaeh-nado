package com.taynotfound.maehnado

/** Zwischensequenzen, in denen die Welt anhaelt. */
enum class Cut { DEBUT, HORROR, CHIEFS, STORY, FINALE }
class Reel(val cut: Cut, val t: Float, val page: Int = 0, val debut: Debut? = null)

/** Zeitplan der Sequenzen. Bild und Text richten sich beide danach. */
object Timing {
    const val DEBUT = 3f
    const val LORE = 2.1f
    const val POP = .45f
    const val SAY = 1.9f
    /** Dauer der langen Fassung: drei Saetze Grusel, dann kommen die Anfuehrer zu Wort. */
    fun horror(d: Doom) = d.tale.lore.size * LORE
    fun chiefs(d: Doom) = .6f + d.tale.chiefs.size * SAY + .5f
    fun length(b: Debut) = b.doom?.let { horror(it) + chiefs(it) } ?: DEBUT
    /** Wer von den Anfuehrern gerade spricht. */
    fun speaker(d: Doom, t: Float) = ((t - .6f) / SAY).toInt().takeIf { t >= .6f && it < d.tale.chiefs.size }
}

/** Vorgeschichte: blaettern wie im Comic, dann springt das Bild ins Leben. */
class Page(val text: String, val speech: String = "", val noise: String = "")

object Story {
    val pages = listOf(
        Page("Es war einmal ein kleines Alpaka."),
        Page("Die anderen Alpakas waren gemein zu ihm.", "So schwach, wie du bist, wirst du nie etwas in der Welt ändern. Dein Leben ist sinnlos."),
        Page("Es war auch nicht das Hellste. Eines Tages rammte es sich aus Versehen einen Stock in die Stirn.", noise = "BONK!"),
        Page("Nicht einmal Doktor Mammut wollte ihn herausziehen.", "Oh. Nein. Also … das bleibt jetzt so."),
        Page("Also lebte es mit dem Horn. Und das Horn wurde ganz, ganz langsam zu Stein.", noise = "knirsch"),
        Page("Irgendwann begriff es seine einzige Zauberkraft: Es überlebte alle.", noise = "Tick. Tack."),
        Page("Die anderen hatten recht gehabt. Und das kleine Alpaka lebte seit Tausenden von Jahren allein.")
    )
    /** Nach dem letzten Umblaettern laeuft der Film. Zeiten in Sekunden. */
    const val SCREAM = 2.2f; const val TIP = 3.6f; const val CRASH = 4.7f; const val JUMP = 6f; const val YAY = 7f
    const val FART = 8.8f; const val MOTH = 10f; const val BEAT = 11.4f; const val GLITTER = 12f; const val STORM = 16f; const val ASK = 19.5f
    val lines = listOf(FART + .2f to "Sterbend ließ es noch einen fahren.", BEAT + .3f to "Der Flügelschlag eines Schmetterlings schleuderte den Pups davon.",
        GLITTER + 1.9f to "Der kleine, glitzernde Zauberpups war inspiriert. Er würde die Welt verändern!", STORM + .2f to "Leider hatte er nur eins verstanden: Weg mit der Menschheit.")
    const val QUESTION = "Veränderte das Alpakahörnchen doch noch die Welt?"
    const val TURN = .8f
}

/** Abspann: Velthar geht kaputt. */
object Finale {
    const val CRACK = 3f; const val BANG = 5f; const val RIDE = 9.5f; const val ASK = 17f; const val CREDITS = 21f
    val lines = listOf(.4f to "Velthar. Die Welt, in der alle Götter wohnen.", CRACK to "Ein Riss. Dann noch einer. Dann hat es jemand gemerkt.", BANG + 1.4f to "Zeus wohnt jetzt wieder bei seiner Mutter.", RIDE to "Die Menschheit: verweht. Die Götter: obdachlos.",
        13f to "Und der kleine Zauberpups? Der hatte immer noch Hunger.")
    const val ANSWER = "Veränderte das Alpakahörnchen doch noch die Welt?"
    val credits = listOf("Ja. Alle beide.", "", "Es wehten:", "Ein Pups", "Ein Schmetterling, unschuldig", "Doktor Mammut, bis heute kein Arzt", "", "Kein Alpaka wurde verletzt.", "Bis auf das eine.", "", "Das Horn steht jetzt im Museum.", "Das Museum steht nicht mehr.", "", "Fortsetzung folgt.", "Sobald sich jemand traut,", "wieder etwas aufzubauen.")
}
