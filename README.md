# Määääh-Nado

Ein Tornado verwüstet die Welt, Ort für Ort, und ist damit leider nicht allein. Natives Android-Spiel in Kotlin, ohne Engine und ohne Bild- oder Modelldateien: Stadt, Ziegen und Sturm sind 3D-Modelle, die der Code beim Start selbst baut (OpenGL ES 3).

## Es war einmal

Eine Bilderbuchgeschichte zum Umblättern erzählt, wie ein Alpaka mit Stockhorn alle überlebte, von einem Turm erschlagen wurde und wie sein letzter Pups, von einem Schmetterling angeschubst, zum Sturm wurde. Sie läuft beim ersten Start und danach auf Knopfdruck.

## Spielprinzip

- Daumen aufs Display, ziehen, Häuser zerlegen. Die **Puste** sinkt ständig, Abriss füllt sie wieder auf.
- Der Sturm wächst in jedem Ort von F1 bis F4. Bei jeder Stufe suchst du dir eines von drei Extras aus, das nur für diesen Ort gilt.
- Schneller Abriss gibt eine **Kette**. Genug Abriss löst den **Mählstrom** aus: sechs Sekunden Blitze, doppelte Kraft und keine Puste-Sorgen.
- Pro Ort gibt es drei Ziegentaler: gewonnen, Kette geschafft, Ziegenwunsch erfüllt (zum Beispiel acht Autos, sie parken auf der Wiese).
- Die Leute reden mit, der Liveticker kommentiert, und wer beim Abriss auf dem Klo saß, liest weiter.
- **Ziel:** mehr Menschen erwischen als jeder Rivale. Ist genug von der Stadt leer, wird abgerechnet. Vorn: Eine Ziege lacht dich an. Überholt oder Puste leer: Ein abgerissener Tentakel klatscht auf den Bildschirm, und eine Fliege interessiert sich dafür.
- Ab dem zweiten Ort bläst der Wetterdienst mit kalter Luft zurück.
- Der Sturm zieht **18-mal um die Welt**, von der Steinzeit bis 2999, insgesamt 136 Orte. Ausgewählt wird auf einer Weltkarte mit Zeitstrahl. Atlantis, die Weihnachtswelt und Velthar sind eigene Kontinente, dazu kommen Mond, Hölle und Schlaraffenland. Länder gibt es absichtlich nicht.
- Jede Reise endet bei einem **Endgegner**, von Zeus bis zum Ordnungsamt. Wer erscheint, wechselt. Zum Schluss ist Velthar dran, die Welt, in der die Götter wohnen. Erst wenn er weg ist, lacht die Ziege.
- Zwischendurch passiert **Unbestelltes**: Kuhregen, Disco, Pizza, Schlussverkauf, Riesenwuchs und Bohneneintopf.

- Jede Region hat ihren eigenen **Weltuntergang**. Erst ein verzerrtes Gruselvideo, dann stellen sich die Anführer vor: sehr niedlich, sehr beunruhigend. Hat er begonnen, gibt es ohne Absage keinen Sieg.
- Jede Stadt hat echte **Wahrzeichen**. Die Städte leben von allein: Höfe liefern Korn an Speicher, Karren bringen es zum Markt, versorgte Häuser wachsen, Leute ziehen zu, Ruinen werden wieder aufgebaut.
- Orte **erinnern sich**: Wer wiederkommt, findet Zelte, Gerüste, ein Denkmal und Leute mit langem Gedächtnis.
- Jede Kultur hat ihr eigenes **Höllentor**. Zustopfen macht dich kurz zum Feuertornado.
- Moderne Städte haben Zoo und Rummel, alte haben Ställe und Vieh.
- Menschen wehren sich mit allem, was die Epoche hergibt.
- Jede Gegend und jede Epoche baut und kleidet sich anders: Zechenhaus und Grubenhelm in Bottrop, Hanok und Hanbok in Seoul, Insula und Toga im alten Rom, Platte und Vokuhila in Berlin 1989.

## Rivalen

Jeder neue Konkurrent bekommt beim ersten Auftritt drei Sekunden Vorstellungsvideo (antippen überspringt), und der Sturm flucht dazu.

| Seite | Was sie tut | Was dagegen hilft |
| --- | --- | --- |
| Zombies | Beißen Menschen, die dann mitlaufen. Beißen Eichhörnchen, die dann Zombieeichhörnchen sind. | Einsaugen, überrollen |
| Eichhörnchen | Wollen die Weltherrschaft. Nagen Strommasten durch und werfen Nüsse. Nachwuchs braucht Bäume. | Einsaugen, Parks abräumen |
| Dämonenziege | Beschwört vor Häusern und zündet sie an. Im Dunkeln schneller. | Berühren verbannt sie eine Weile |
| Rotzilla (Keimschleimmonster) | Springt von Haus zu Haus. Ohne Wasser und Strom schneller. Kranke kosten dich Puste. | Kranke Häuser zuerst abreißen |
| Hut-Lamas | Günther frisst heimlich und sammelt Hüte. Detlef darf es nicht sehen. | Einsaugen |
| Nadelratten | Piksen im Dunkeln | Einsaugen, Strom anlassen |
| Killerviren | Teilen sich nach fast jedem Opfer | Wasser wäscht sie ab |
| Partypillen | Wer mitfeiert, kippt um | Einsaugen |
| Schnösel | Kaufen Häuser samt Bewohnern | Enteignen gibt Schrott |
| Krieg | Hetzt Nachbarn aufeinander, bis beide wegziehen | Streithähne einsaugen |
| Werwölfe | Jagen, wer draußen ist. Manche Opfer jaulen danach mit. | Einsaugen |
| Vampire | Besuchen Häuser, im Dunkeln schneller | Einsaugen, Strom anlassen |
| Mähstrom | Ein zweiter Tornado, der dir die Häuser wegfrisst und dich wegschubst | Abstand halten, schneller sein |

Zombies im Sturm essen weiter. Die Dämonenziege lenkt Tiere.

In jedem Ort hat einer davon Heimvorteil.

## Leitungen

Jeder Block hängt an Strom, Wasser und Gas, und jeder Anschluss am nächsten Richtung Werk. Fällt einer aus, ist alles dahinter tot.

- **Strom:** Gerissene Kabel funken. Häuser werden dunkel. Ohne Strom am Wasserturm steht nach acht Sekunden die Pumpe.
- **Wasser:** Gebrochene Rohre überschwemmen die Straße, Funken in der Pfütze treffen alle darin. Ohne Wasser löscht niemand Brände.
- **Gas:** Lecks explodieren bei Funken oder Feuer, manchmal die Leitung entlang. Ohne Gas bleibt die Küche kalt, und die Leute gehen vor die Tür.

## Forschung und Filmschurken

Erbgut gibt es für Siege, Filmschurken und die Spiralen in der Stadt. Damit wächst der Forschungsbaum: 47 Knoten in sechs Reitern, auch mitten im Einsatz über die Pause.

105 Schurken aus bekannten Trash- und Monsterfilmen treten als Stargäste auf und helfen ihrer Seite. Eingesaugt laufen sie über, landen in der Videothek und schalten einen Knoten frei. Liste und Regeln stehen in `Films.kt`.

## DLCs

Zwölf Stück, alle kostenlos und von Anfang an dabei. Jede Figur steuert sich anders und hat vier eigene Fähigkeiten zum Ausbauen: Werwolf und Vampir im Wechsel, Zombies, Dämonenziege, Eichhörnchen, Rotzilla, Lamas, Ratten, Viren, Pillen, Schnösel und Krieg.

**Die Menschen schlagen zurück** dreht den Spieß um: Hausmeisterin Helga bringt die Leute in den Keller und pustet den Mähstrom mit dem Ventilator aus der Stadt, bevor er mehr Leute hat als sie.

## Waffen

| Upgrade | Wirkung |
| --- | --- |
| Kinder | Werden eingesaugt und ausgespuckt. Menschen fallen in Schockstarre, Ziegen lachen und spenden Puste. Den Kindern gefällt es. |
| Autoreifen | Rollen los und lassen Gehirne platzen |
| Haie | Suchen sich Häuser und beißen sie auf |
| Tintenfische | Ohrfeigen alles im Umkreis, Tinte legt den Wetterdienst lahm |
| Dixi-Klos | Flächenschaden |
| Omas | Steigen aus und hauen mit der Handtasche auf Häuser |
| Kühe | Fliegen erst, landen dann |
| Blaskapelle | Uff. Ta. Alles im Umkreis wackelt. |
| Dicke Luft, Rückenwind, Raucherlunge | Größe und Kraft, Tempo, Puste |

## Updates

Das Spiel fragt beim Start höchstens alle sechs Stunden die GitHub-Veröffentlichungen dieses Repositorys ab. Im WLAN lädt es neue Versionen von allein, sonst per Knopf auf dem Startbildschirm. Prüfsumme, Paketname und Versionsnummer müssen stimmen, und Android nimmt nur Pakete mit demselben Signaturschlüssel. Das Repository muss dafür öffentlich sein.

Neue Version veröffentlichen: `versionCode` und `versionName` erhöhen und auf `main` pushen. `.github/workflows/release.yml` testet, baut, signiert und legt das Release an. Der Schlüssel liegt als Secret `KEYSTORE_BASE64` im Repository.

## Bauen

Braucht JDK 17 oder neuer und das Android SDK 36. Läuft ab Android 8 mit OpenGL ES 3.

    ./gradlew installDebug        # aufs Handy
    ./gradlew testDebugUnitTest   # Tests, Bilder landen in app/build/shots

Die Testbilder brauchen Mesa (`libegl1 libgles2 libegl-mesa0`), sonst fehlt darin die 3D-Szene.

Zwei Bots spielen in den Tests die ganze Kampagne durch und prüfen so die Balance. Wer an Zahlen in `Sim.kt` oder `World.kt` dreht, sollte sie laufen lassen.

## Aufbau

| Datei | Inhalt |
| --- | --- |
| `World.kt` | Kontinente, Regionen, Orte, Sprüche, Upgrades und Preise |
| `Sim.kt` | Spielregeln, frei von Android |
| `Grid.kt` | Strom, Wasser, Gas und ihre Folgen |
| `Outbreak.kt` | Rivalen und Filmschurken |
| `Films.kt`, `Tech.kt` | Schurkenliste, Forschungsbaum |
| `Tour.kt`, `Atlas.kt`, `Chronicle.kt` | Reisen, Weltkarte, Gedächtnis der Orte |
| `Dlc.kt`, `Avatar.kt`, `Craft.kt`, `Skill.kt` | DLCs, Epochen, spielbare Figuren und ihre Fähigkeiten |
| `Gate.kt`, `Talk.kt` | Höllentore, Sprüche und Rahmen je Kultur |
| `Apocalypse.kt`, `Tales.kt` | Weltuntergänge und ihre Texte |
| `Council.kt` | Stadtrat, der im Hintergrund baut |
| `Reel.kt`, `Cinema.kt`, `gl/Stage.kt` | Vorgeschichte, Vorstellungs- und Gruselvideos |
| `SelfUpdate.kt` | Selbstaktualisierung |
| `Jokes.kt` | Sprüche, Schlagzeilen, Ziegenwünsche |
| `gl/Models.kt`, `gl/Cast.kt`, `gl/Sights.kt`, `gl/Ages.kt` | 3D-Modelle, Figuren, Wahrzeichen |
| `Culture.kt`, `gl/Homes.kt`, `gl/Folk.kt` | Bauweise und Kleidung je Gegend und Epoche |
| `gl/Scene.kt` | Kamera, Animation, Schatten, Schlussbilder |
| `gl/Shaders.kt`, `gl/Geo.kt`, `gl/Gl.kt` | Shader, Geometrie-Baukasten, OpenGL-Schicht |
| `Art.kt` | Gezeichnete Symbole und Schrift |
| `Game.kt` | Bildschirme, Eingabe, Anzeige |
| `MainActivity.kt` | Ansicht, Auflösungsautomatik, Ton, Vibration, Spielstand |
| `tools/make_sounds.py` | Erzeugt alle Sounds neu (numpy, ffmpeg) |

## Fremdmaterial

- Ziegen: [Herd of goats bleating](https://commons.wikimedia.org/wiki/File:Herd_of_goats_bleating.ogg) von stephan (pdsounds.org), gemeinfrei
- Filmtitel und Jahre: Wikidata (CC0). Titel gehören ihren Rechteinhabern, das Spiel hat mit den Filmen nichts zu tun.
- Schriften: Barlow Condensed und Bowlby One, SIL Open Font License (`licenses/OFL.txt`)
