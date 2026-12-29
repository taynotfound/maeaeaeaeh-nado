# Mähnado

Ein Tornado verwüstet die Welt, Ort für Ort. Natives Android-Spiel in Kotlin, ohne Engine und ohne Bilddateien: Alles wird live auf ein Canvas gezeichnet.

## Spielprinzip

- Daumen aufs Display, ziehen, Häuser zerlegen. Die **Puste** sinkt ständig, Abriss füllt sie wieder auf.
- Der Sturm wächst in jedem Ort von F1 bis F4. Bei jeder Stufe suchst du dir eines von drei Extras aus, das nur für diesen Ort gilt.
- Schneller Abriss gibt eine **Kette**. Genug Abriss löst den **Mählstrom** aus: sechs Sekunden Blitze, doppelte Kraft und keine Puste-Sorgen.
- Pro Ort gibt es drei Ziegentaler: gewonnen, Kette geschafft, halbe Puste übrig.
- Ziel-Verwüstung erreicht: Eine Ziege lacht dich an. Puste leer: Ein abgerissener Tentakel klatscht auf den Bildschirm, und eine Fliege interessiert sich dafür.
- Ab dem zweiten Ort bläst der Wetterdienst mit kalter Luft zurück.
- Die Welt besteht aus 7 Kontinenten, 14 Regionen und 42 Orten. Länder gibt es absichtlich nicht.

| Upgrade | Wirkung |
| --- | --- |
| Kinder | Werden eingesaugt und ausgespuckt. Menschen fallen in Schockstarre, Ziegen lachen und spenden Puste. Den Kindern gefällt es. |
| Autoreifen | Rollen los und lassen Gehirne platzen |
| Haie | Suchen sich Häuser und beißen sie auf |
| Tintenfische | Ohrfeigen alles im Umkreis, Tinte legt den Wetterdienst lahm |
| Dixi-Klos | Flächenschaden |
| Dicke Luft, Rückenwind, Raucherlunge | Größe und Kraft, Tempo, Puste |

## Bauen

Braucht JDK 17 oder neuer und das Android SDK 36. Läuft ab Android 8.

    ./gradlew installDebug        # aufs Handy
    ./gradlew testDebugUnitTest   # Tests, Bilder landen in app/build/shots

Zwei Bots spielen in den Tests die ganze Kampagne durch und prüfen so die Balance. Wer an Zahlen in `Sim.kt` oder `World.kt` dreht, sollte sie laufen lassen.

## Aufbau

| Datei | Inhalt |
| --- | --- |
| `World.kt` | Kontinente, Regionen, Orte, Sprüche, Upgrades und Preise |
| `Sim.kt` | Spielregeln, frei von Android |
| `Art.kt` | Alle Zeichnungen |
| `Game.kt` | Bildschirme, Eingabe, Kamera |
| `MainActivity.kt` | Render-Thread, Ton, Vibration, Spielstand |
| `tools/make_sounds.py` | Erzeugt alle Sounds neu (numpy, ffmpeg) |

## Fremdmaterial

- Ziegen: [Herd of goats bleating](https://commons.wikimedia.org/wiki/File:Herd_of_goats_bleating.ogg) von stephan (pdsounds.org), gemeinfrei
- Schriften: Barlow Condensed und Bowlby One, SIL Open Font License (`licenses/OFL.txt`)
