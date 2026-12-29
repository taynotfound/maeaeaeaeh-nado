# Mähnado

Ein Tornado verwüstet die Welt, Ort für Ort. Natives Android-Spiel in Kotlin, ohne Engine und ohne Bild- oder Modelldateien: Stadt, Ziegen und Sturm sind 3D-Modelle, die der Code beim Start selbst baut (OpenGL ES 3).

## Spielprinzip

- Daumen aufs Display, ziehen, Häuser zerlegen. Die **Puste** sinkt ständig, Abriss füllt sie wieder auf.
- Der Sturm wächst in jedem Ort von F1 bis F4. Bei jeder Stufe suchst du dir eines von drei Extras aus, das nur für diesen Ort gilt.
- Schneller Abriss gibt eine **Kette**. Genug Abriss löst den **Mählstrom** aus: sechs Sekunden Blitze, doppelte Kraft und keine Puste-Sorgen.
- Pro Ort gibt es drei Ziegentaler: gewonnen, Kette geschafft, Ziegenwunsch erfüllt (zum Beispiel acht Autos, sie parken auf der Wiese).
- Die Leute reden mit, der Liveticker kommentiert, und wer beim Abriss auf dem Klo saß, liest weiter.
- Ziel-Verwüstung erreicht: Eine Ziege lacht dich an. Puste leer: Ein abgerissener Tentakel klatscht auf den Bildschirm, und eine Fliege interessiert sich dafür.
- Ab dem zweiten Ort bläst der Wetterdienst mit kalter Luft zurück.
- Die Welt besteht aus 11 Kontinenten, 22 Regionen und 66 Orten. Vier davon stehen in keinem Atlas: Atlantis, Mond, Hölle, Schlaraffenland. Länder gibt es absichtlich nicht.
- Den letzten Ort jedes Kontinents verteidigt ein **Endgegner**, vom Ordnungsamt bis zur Waschmaschine im Schleudergang. Erst wenn er weg ist, lacht die Ziege.
- Zwischendurch passiert **Unbestelltes**: Kuhregen, Disco, Pizza, Schlussverkauf, Riesenwuchs und Bohneneintopf.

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
- Schriften: Barlow Condensed und Bowlby One, SIL Open Font License (`licenses/OFL.txt`)
