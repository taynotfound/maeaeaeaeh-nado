# Määääh-Nado

Ein Tornado verwüstet die Welt, Ort für Ort, und ist damit leider nicht allein. Natives Android-Spiel in Kotlin, ohne Engine und ohne Bild- oder Modelldateien: Stadt, Ziegen und Sturm sind 3D-Modelle, die der Code beim Start selbst baut (OpenGL ES 3).

## Spielprinzip

- Daumen aufs Display, ziehen, Häuser zerlegen. Die **Puste** sinkt ständig, Abriss füllt sie wieder auf.
- Der Sturm wächst in jedem Ort von F1 bis F4. Bei jeder Stufe suchst du dir eines von drei Extras aus, das nur für diesen Ort gilt.
- Schneller Abriss gibt eine **Kette**. Genug Abriss löst den **Mählstrom** aus: sechs Sekunden Blitze, doppelte Kraft und keine Puste-Sorgen.
- Pro Ort gibt es drei Ziegentaler: gewonnen, Kette geschafft, Ziegenwunsch erfüllt (zum Beispiel acht Autos, sie parken auf der Wiese).
- Die Leute reden mit, der Liveticker kommentiert, und wer beim Abriss auf dem Klo saß, liest weiter.
- **Ziel:** mehr Menschen erwischen als jeder Rivale. Ist genug von der Stadt leer, wird abgerechnet. Vorn: Eine Ziege lacht dich an. Überholt oder Puste leer: Ein abgerissener Tentakel klatscht auf den Bildschirm, und eine Fliege interessiert sich dafür.
- Ab dem zweiten Ort bläst der Wetterdienst mit kalter Luft zurück.
- Die Welt besteht aus 11 Kontinenten, 22 Regionen und 66 Orten. Vier davon stehen in keinem Atlas: Atlantis, Mond, Hölle, Schlaraffenland. Länder gibt es absichtlich nicht.
- Den letzten Ort jedes Kontinents verteidigt ein **Endgegner**, vom Ordnungsamt bis zur Waschmaschine im Schleudergang. Erst wenn er weg ist, lacht die Ziege.
- Zwischendurch passiert **Unbestelltes**: Kuhregen, Disco, Pizza, Schlussverkauf, Riesenwuchs und Bohneneintopf.

## Rivalen

| Seite | Was sie tut | Was dagegen hilft |
| --- | --- | --- |
| Zombies | Beißen Menschen, die dann mitlaufen. Beißen Eichhörnchen, die dann Zombieeichhörnchen sind. | Einsaugen, überrollen |
| Eichhörnchen | Wollen die Weltherrschaft. Nagen Strommasten durch und werfen Nüsse. Nachwuchs braucht Bäume. | Einsaugen, Parks abräumen |
| Dämonenziege | Beschwört vor Häusern und zündet sie an. Im Dunkeln schneller. | Berühren verbannt sie eine Weile |
| Seuche | Springt von Haus zu Haus. Ohne Wasser und Strom schneller. Kranke kosten dich Puste. | Kranke Häuser zuerst abreißen |

In jedem Ort hat einer davon Heimvorteil.

## Leitungen

Jeder Block hängt an Strom, Wasser und Gas, und jeder Anschluss am nächsten Richtung Werk. Fällt einer aus, ist alles dahinter tot.

- **Strom:** Gerissene Kabel funken. Häuser werden dunkel. Ohne Strom am Wasserturm steht nach acht Sekunden die Pumpe.
- **Wasser:** Gebrochene Rohre überschwemmen die Straße, Funken in der Pfütze treffen alle darin. Ohne Wasser löscht niemand Brände.
- **Gas:** Lecks explodieren bei Funken oder Feuer, manchmal die Leitung entlang. Ohne Gas bleibt die Küche kalt, und die Leute gehen vor die Tür.

## Forschung und Filmschurken

Erbgut gibt es für Siege, Filmschurken und die Spiralen in der Stadt. Damit wächst der Forschungsbaum: 44 Knoten in sechs Reitern, auch mitten im Einsatz über die Pause.

Zwanzig Schurken aus bekannten Trash- und Monsterfilmen treten als Stargäste auf und helfen ihrer Seite. Eingesaugt laufen sie über, landen in der Videothek und schalten einen Knoten frei. Liste und Regeln stehen in `Films.kt`.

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
| `SelfUpdate.kt` | Selbstaktualisierung |
| `Jokes.kt` | Sprüche, Schlagzeilen, Ziegenwünsche |
| `gl/Models.kt` | Alle 3D-Modelle |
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
