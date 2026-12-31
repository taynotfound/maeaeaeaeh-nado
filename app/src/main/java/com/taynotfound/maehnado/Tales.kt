package com.taynotfound.maehnado

/** Anfuehrer eines Weltuntergangs: niedlich anzusehen, furchtbar anzuhoeren. */
class Chief(val name: String, val line: String)
/** Drei Saetze Erklaerung im Gruselton, dann ploppen die Anfuehrer auf. */
class Tale(val lore: List<String>, val chiefs: List<Chief>)

val Doom.tale: Tale get() = TALES.getValue(this)

private fun t(a: String, b: String, c: String, vararg w: Pair<String, String>) = Tale(listOf(a, b, c), w.map { Chief(it.first, it.second) })

private val TALES = mapOf(
    Doom.REITER to t("In der letzten Nacht öffnet jemand sieben Siegel.", "Vier Pferde. Man hört sie, bevor man sie sieht.", "Wo sie reiten, wird es sehr, sehr still.",
        "Hungi" to "Ich hab euer Pausenbrot. Für immer!", "Kriegi" to "Streitet ihr für mich? Bitte bitte?", "Todi" to "Ich hab dich lieb. Bis gleich!", "Dieter" to "Ich weiß, wo du parkst. Hihi."),
    Doom.PERCHTEN to t("In den zwölf dunklen Nächten zieht ein Heer durch die Luft.", "Wer hinausschaut, wird mitgenommen.", "Du hast gerade hinausgeschaut.",
        "Glöckchen" to "Klingeling! Du kommst jetzt mit.", "Zotti" to "Ich wohn in deinem Keller. Du riechst gut."),
    Doom.PROPHET to t("Er hat das Datum ausgerechnet. Zum neunten Mal.", "Niemand hat zugehört. Niemand hat nach oben gesehen.", "Diesmal stimmt es.",
        "Komi" to "Ich fall nur kurz drauf. Mit allem.", "Rechni" to "Zwei plus zwei ist: niemand übrig!"),
    Doom.ALTER to t("Unter der Küste schläft etwas, das älter ist als Namen.", "Es träumt. Du bist in dem Traum.", "Jetzt wacht es auf.",
        "Schlummi" to "Ich hab von dir geträumt! Ohne Haut!", "Tenti" to "Darf ich deine Gedanken knabbern?"),
    Doom.UMKEHR to t("Alle tausend Jahre dreht sich die Welt um.", "Was oben war, kommt unter die Erde.", "Du stehst gerade oben.",
        "Purzel" to "Hui! Jetzt liegt ihr alle unten drunter!", "Wendi" to "Eure Omas sind schon da. Sie winken!"),
    Doom.JAGUAR to t("Am Himmel lebt ein Jäger mit blauem Fell.", "Den Mond hat er schon oft gefressen.", "Heute hat er noch mehr Hunger.",
        "Mausi" to "Miau! Du passt genau in mein Bäuchlein!", "Tatzi" to "Ich spiel nur. Mit allen Teilen von dir."),
    Doom.APOPHIS to t("Jede Nacht wartet unter der Welt eine Schlange auf die Sonne.", "Jede Nacht wurde sie besiegt.", "Letzte Nacht nicht.",
        "Schlängi" to "Ich hab das Licht aufgegessen! Hast du Angst?", "Dunkli" to "Pssst. Ich bin schon hinter dir. Kuschelkuschel!"),
    Doom.ADAMASTOR to t("Am Ende des Landes steht ein Riese aus Fels.", "Er hat jedes Schiff gezählt, das nicht zurückkam.", "Er zählt jetzt Häuser.",
        "Felsi" to "Ich hab eine Sammlung! Lauter kleine Leute!", "Wellchen" to "Komm baden! Nur rein, nie raus!"),
    Doom.RAHU to t("Ein Kopf ohne Körper jagt die Sonne.", "Immer wenn er sie fängt, wird es dunkel.", "Er hat gelernt, länger zu kauen.",
        "Köpfchen" to "Magst du auch nur noch ein Kopf sein?", "Happi" to "Ich beiß nur einmal. Dafür ganz!"),
    Doom.NAMAZU to t("Unter den Inseln liegt ein Wels. Ein Stein hält ihn fest.", "Jemand hat den Stein weggeräumt.", "Spürst du es?",
        "Welsi" to "Wackel, wackel! Hui, da ist ja ein Loch!", "Blubb" to "Alle rutschen zu mir! In den Mund!"),
    Doom.BUNYIP to t("Im Wasserloch lebt etwas, das nachts schreit.", "Man hat nur Spuren gefunden. Sie führen hinein.", "Keine führt heraus.",
        "Pfützi" to "Trink ruhig! Ich halt dich fest!", "Gurgel" to "Dein Name schmeckt lecker!"),
    Doom.WHEKE to t("Ein Fischer folgte einst einem Kraken über den ganzen Ozean.", "Der Krake hat nichts vergessen.", "Und er hat Arme für alle.",
        "Kraki" to "Gruppenkuscheln! Niemand darf loslassen!", "Saugi" to "Plopp! Plopp! Das war dein Gesicht!"),
    Doom.FIMBUL to t("Drei Winter, dazwischen kein Sommer.", "Ein Wolf ist der Sonne auf den Fersen.", "Es ist schon spät. Es ist schon kalt.",
        "Flocki" to "Mir ist so warm, wenn du ganz kalt bist!", "Wölfi" to "Ich puste dich aus. Wie ein Kerzchen!"),
    Doom.SCHOGG to t("Unter vier Kilometern Eis steht eine Stadt.", "Menschen haben sie nicht gebaut.", "Der Bohrer hat gerade etwas Weiches getroffen.",
        "Glibbi" to "Ich kann du sein! Guck! Jetzt brauch ich dich nicht mehr!", "Tekeli" to "Wir haben alle deine Stimme geübt!"),
    Doom.POSEIDON to t("Einmal ist diese Stadt schon versunken.", "In einem einzigen Tag und einer einzigen Nacht.", "Das Meer findet, es fehlt noch etwas.",
        "Posi" to "Luft ist langweilig! Atme mal mich!", "Blubbi" to "Ihr seid so schön still da unten."),
    Doom.LEVIATHAN to t("Das Echolot zeigt den Meeresboden.", "Der Meeresboden atmet.", "Er hat gerade ein Auge aufgemacht.",
        "Levi" to "Ich bin ganz klein! Nur mein Hunger nicht!", "Schuppi" to "In mir ist noch Platz neben den anderen!"),
    Doom.MONDFALL to t("Der Mond kommt jedes Jahr vier Zentimeter weiter weg.", "Seit gestern kommt er zurück.", "Du stehst darauf. Es gibt also zwei.",
        "Mondi" to "Bussi! Mit 70 Trillionen Tonnen!", "Kraterchen" to "Da passt ihr alle rein. Hab gemessen!"),
    Doom.SELENIT to t("Auf dieser Seite kann dich niemand sehen.", "Niemand außer den Herden.", "Sie haben noch nie etwas Warmes gegessen.",
        "Kälbchen" to "Muh! Hast du noch deine Knochen drin?", "Moni" to "Hier hört dich keiner. Hab's oft probiert!"),
    Doom.ENGEL to t("Einmal pro Ewigkeit wird die Hölle geputzt.", "Fürchtet euch nicht, sagen sie immer zuerst.", "Sie sagen es aus Gründen.",
        "Flausch" to "Fürchte dich nicht! Es geht ganz langsam!", "Heili" to "So viele Augen! Und alle nur für dich!"),
    Doom.PRUEFUNG to t("Der Brief kam ohne Absender.", "Darin stand nur ein Datum. Heute.", "Es klopft. Er hat einen Koffer dabei. Der Koffer atmet.",
        "Stempli" to "Du bist nicht absetzbar! Aber zersetzbar!", "Ordni" to "Ich hefte dich ab. Mit dem Locher!"),
    Doom.DIAET to t("Im Land aus Zucker war niemand je hungrig.", "Dann stand eines Morgens eine Gurke auf dem Tisch.", "Niemand hatte sie dort hingelegt.",
        "Gürkchen" to "Ich esse euch alle weg! Ganz ohne Reue!", "Knäcki" to "Hör mal, wie du knusperst!"),
    Doom.ZAHNFEE to t("Sie kommt, wenn du schläfst, und zahlt für jeden Zahn.", "Heute hat sie einen Sack dabei. Und eine Zange.", "Der Sack ist sehr groß.",
        "Glitzi" to "Zweiunddreißig Euro! Mund auf, Schatzi!", "Bohri" to "Brrrrr! Das kitzelt nur bis zum Hals!"),
    Doom.EISZEIT to t("Die Alten erzählen von einem Winter, der Tiere fraß.", "Sie erzählen es leise.", "Draußen hat gerade etwas aufgehört zu atmen.",
        "Frosti" to "Ich mach euch haltbar! Zehntausend Jahre!", "Zapfi" to "Nicht bewegen! Ja! So bleibt ihr!"),
    Doom.TITANEN to t("Bevor es Götter gab, gab es ihre Eltern.", "Man hat sie eingesperrt, ganz tief unten.", "Das Schloss war von innen verriegelt.",
        "Krönchen" to "Ich hab meine Kinder gegessen! Magst du mein Kind sein?", "Atli" to "Ups! Himmel fallen gelassen. Auf dich!"),
    Doom.VULKAN to t("Die Vögel sind schon gestern fortgeflogen.", "Die Brunnen sind leer. Der Boden ist warm.", "Jemand schmiedet darunter. Er braucht Material.",
        "Glühwürmchen" to "Ich back euch Förmchen! Von innen!", "Lavi" to "Umarmung! Uuund weg."),
    Doom.RAGNAROEK to t("Erst kräht ein Hahn. Dann noch einer. Dann der unter der Erde.", "Eine Kette reißt.", "Der Wolf hat lange gewartet.",
        "Fenni" to "Wuff! Ich hol das Stöckchen! Dein Bein!", "Midi" to "Ich bin so lang, ich umarm die ganze Welt. Fest!"),
    Doom.PEST to t("Erst starben die Ratten. Dann der, der sie wegräumte.", "An jeder Tür ein Kreuz.", "An deiner auch. Es ist noch nass.",
        "Beuli" to "Drück mich! Dann hast du auch welche!", "Hungi" to "Mein Bauch knurrt deinen Namen!", "Todi" to "Tanz mit mir! Alle anderen tanzen schon!", "Dieter" to "Ich war immer da. Schau unters Bett."),
    Doom.SONNE5 to t("Vier Welten gab es schon. Vier Sonnen sind verloschen.", "Diese hier flackert.", "Hinter ihr stehen welche und warten.",
        "Sonni" to "Knips! Jetzt könnt ihr die Sterne sehen. Sie kommen runter!", "Flacki" to "Ich brauch nur ein Herzchen. Deins!"),
    Doom.SINTFLUT to t("Nach uns die Sintflut, sagte jemand Vornehmes.", "Und lachte.", "Es regnet seit dem Lachen.",
        "Plitschi" to "Ich komm durch den Hahn! Mund auf!", "Platschi" to "Ihr treibt so hübsch!"),
    Doom.GEISTER to t("Am Himmel treibt jemand eine Herde mit glühenden Hufen.", "Wenn er dich beim Namen ruft, reitest du mit.", "Er räuspert sich.",
        "Buhboy" to "Jippie! Du brauchst keine Beine mehr!", "Huf" to "Ich trampel ganz zärtlich!"),
    Doom.DREIBEIN to t("Ein Zylinder liegt im Feld. Er ist noch warm.", "Der Deckel dreht sich. Von innen.", "Jemand sagt: Sie sehen friedlich aus.",
        "Ulli" to "Ulla! Ich trink dich mit dem Strohhalm!", "Dreibi" to "Drei Beinchen! Und unter jedem einer von euch!"),
    Doom.AFFE to t("Sie haben ihn in Ketten auf eine Bühne gestellt.", "Das Licht ging aus. Die Ketten lagen noch da.", "Zählt eure Stockwerke.",
        "Bananchen" to "Ich halt dich ganz doll fest! Oh. Kaputt.", "Klopfi" to "Ich schäl euch! Wie Bananen!"),
    Doom.KNOPF to t("Es gibt einen Raum mit einem Knopf.", "Seit Jahrzehnten hat ihn niemand berührt.", "Der Stuhl davor ist noch warm.",
        "Knöpfi" to "Drück mich! Drück mich! Ups. Alle weg.", "Rumsi" to "Ich mach euch ganz hell!"),
    Doom.BESCHERUNG to t("Er sieht dich, wenn du schläfst. Er weiß, wann du wach bist.", "Niemand hat je gefragt, warum.", "Heute kommt er durch jeden Kamin. Gleichzeitig.",
        "Schleifchen" to "Ich pack dich ein! Ohne Luftlöcher!", "Glöckli" to "Klingeling! Du warst nicht artig!", "Päckchen" to "Mach mich auf. Trau dich. Trau dich doch!"),
    Doom.WELTGERICHT to t("Der Hohe Rat tagt seit dem Anfang der Zeit.", "Auf der Tagesordnung stand immer nur ein Punkt.", "Der Punkt heißt wie du.",
        "Protokolli" to "Ich hab dich schon durchgestrichen! Hihi!", "Hämmerchen" to "Einspruch? Den ess ich auf!", "Siegelchen" to "Unterschreib hier. Mit allem, was du hast."),
    Doom.UPDATE to t("Die Maschinen haben immer gefragt: Später erinnern?", "Alle haben immer ja gesagt.", "Sie erinnern sich.",
        "Ladi" to "Noch drei Minuten zu leben! Noch vier! Noch eine!", "Kritzli" to "Ich hab dich gelöscht. Du merkst es nur noch nicht!")
)

/** Womit sich Konkurrenten in ihrer Vorstellung brüsten. */
object Motto {
    fun of(o: Side) = when (o) {
        Side.STURM -> "Du."
        Side.ZOMBIES -> "Langsam. Hungrig. Kein Feierabend."
        Side.ZIEGE -> "Zwei Hörner, null Gnade, viel Methan."
        Side.HOERNCHEN -> "Süß. Organisiert. Bewaffnet mit Nüssen."
        Side.SEUCHE -> "Riesiges Keimschleimmonster. Will nur kuscheln."
        Side.LAMAS -> "Günther frisst. Detlef guckt. Hüte verschwinden."
        Side.RATTEN -> "Licht aus. Auge zu. Piks."
        Side.VIREN -> "Einer. Zwei. Vier. Acht. Hatschi."
        Side.DROGEN -> "Bunt, laut und immer das Letzte."
        Side.REICHE -> "Braucht Platz für Loch 19. Deinen."
        Side.KRIEG -> "Er schlägt nie. Er erzählt nur, was der Nachbar gesagt hat."
        Side.WERWOLF -> "Vollmond, Vollbart, voll sauer."
        Side.VAMPIR -> "Trinkt nur biologisch. Also dich."
        Side.TORNADO -> "Größer. Lauter. Alpakahorn im Kopf."
        Side.MENSCHEN -> "Gelbe Weste, großer Schlüsselbund."
        Side.APOKALYPSE -> "Das Ende. Mit Ansage."
    }
}
