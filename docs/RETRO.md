# Snackable - Retros

## Sprint 1: Redesign „Snack-Sticker“ (06.12.2026)

**Ziel:** Ein Look, der überall einheitlich ist, sich einprägt, nicht nach KI aussieht und einen natürlichen Dunkelmodus hat.
**Ergebnis:** Richtung D gebaut, committet (`e1cb019`), CI grün, auf dem Pixel 9 Pro hell/dunkel, hoch/quer und mit Bild-im-Bild geprüft. Danach noch 4 Fehler nur auf dem echten Gerät gefunden und behoben (noch nicht committet).

| Kennzahl | Wert |
|---|---|
| Design-Runden bis zur Entscheidung | 3 (6 Richtungen verworfen) |
| Tests | 71, alle grün, aber 0 der Gerätefehler gefunden |
| Fehler erst auf dem Gerät gefunden | 5 (FAB unter 3-Tasten-Leiste, Knöpfe unter seitlicher Leiste, Kacheln in der Kamera-Aussparung, Kochen-FAB über Portionsregler, Kochen-Knopf unter Bild-im-Bild) |
| APK (Release) | 1,16 → 1,34 MB (+180 KB, fast nur Schriften) |
| Lint | keine Befunde, aber erst nach dem Commit laufen lassen |

### Was gut lief
- **Recherche vor Entwurf.** Erst nach dem Blick auf gehypte Koch-Apps kam eine Richtung, die gefiel. Die Papier-Richtungen davor waren aus dem Bauch und zu streng.
- **Echte Bilder statt Beschreibung.** Mockups als Screenshots haben schnelle, klare Entscheidungen ermöglicht („gefällt mir nicht“, „tendiere zu D“).
- **Die Signatur hat eine Funktion.** Der Mengen-Sticker zeigt, was wörtlich im Original steht. Das ist Deko mit Aussage, kein Effekt.
- **Formregeln statt Einzelfälle.** Zwei Regeln (Pille / 24 dp) haben die Frage „warum sehen die Buttons verschieden aus“ dauerhaft beantwortet.
- **Gerät früh angebunden.** Kabelloses adb hat in Minuten Fehler gezeigt, die keine der 71 Tests sehen konnte.

### Was schlecht lief (und warum)
1. **Fehler auf dem Gerät statt vorher.** Robolectric rendert ohne echte Navigationsleiste, ohne Kamera-Aussparung und nur hochkant. Ich habe „Tests grün“ als „fertig“ gelesen. Ursache: kein Gerätecheck in der Definition of Done für UI.
2. **Querformat nie mitgedacht.** Weder Mockups noch Spec noch Code hatten eine Antwort auf 320 dp Höhe. Ursache: Mockups nur im Format 412 × 892.
3. **DoD nicht eingehalten.** `lintDebug` und `assembleRelease` gehören laut `PROJECT.md` dazu, liefen aber erst nach Commit und Push. Ging gut, war Glück.
4. **Daten verloren.** Die alte App musste für die Debug-Version weg, damit sind die Rezepte auf dem Handy gelöscht. Mit Zustimmung, aber vermeidbar: eine Debug-Kennung (`.debug`) hätte beide nebeneinander laufen lassen.
5. **Handy-Einstellungen verstellt.** Dunkelmodus per adb umgeschaltet, ohne den Ausgangswert zu notieren und zurückzustellen.
6. **Ungenaue Gerätebedienung.** Ein Fehltipp plus zweimal „Zurück“ hat die App geschlossen; ein Tipp landete im Bild-im-Bild-Fenster. Ursache: Koordinaten geraten statt aus dem UI-Baum gelesen.
7. **Kleinkram mit Folgekosten.** Lizenzdatei erst in den falschen Ordner kopiert; Zitat-Kasten zuerst im Namen statt unter der Zeile; harte Schriftgröße im Kochmodus gegen die eigene Regel; dreimal dieselbe Höhenabfrage kopiert.

### Entscheidungen, kritisch betrachtet
| Entscheidung | Hält sie? |
|---|---|
| Fotos rund zuschneiden | Teilweise. Bei echten Video-Bildern (9:16) landen oft Hände oder Ränder im Kreis. Beobachten; ggf. Zuschnitt näher an der Bildmitte oder abgerundetes Rechteck. |
| Unbounded für Titel | Ja, prägt den Look. Risiko: lange deutsche Titel („Das perfekte vegane Weihnachtsessen!“) brauchen viel Breite; auf Kacheln deshalb bewusst Instrument Sans. |
| Mengen-Sticker = Beleg | Ja. Aber alte Rezepte ohne Originalzeilen zeigen keine Sticker und kein „von Hand ergänzt“; das ist ehrlich, sieht aber „ärmer“ aus. |
| „Steht so im Original“ statt „im Video“ | Ja, weil Rezepte auch von Webseiten kommen. Abweichung vom Mockup hätte ich vorher sagen sollen statt nachher. |
| Navigationsleiste ohne Schleier | Ja, deckt sich mit Googles Empfehlung, solange nichts darunter scrollt. Jeder neue Bildschirm muss das einhalten. |
| Kein Timer, kein Creator-Name | Richtig (keine erfundenen Funktionen), aber Mockups haben beides versprochen. Mockups dürfen nur zeigen, was die App kann. |
| Mockups nicht ins Repo (33 MB) | Ja, aber sie liegen jetzt unversioniert herum. Entweder `.gitignore` oder löschen. |

### Code, kritisch betrachtet
- `RecipeScreen.kt` ist auf ~400 Zeilen gewachsen und mischt Hero, Zutatenzeile, Stepper und Top-Bar. Nächster Schritt: Zutatenzeile und Hero als eigene Composables nach `Kit.kt`/eigene Datei.
- `SnackColors` liegt neben `MaterialTheme` als eigenes CompositionLocal. Bewusst, aber jeder Screen muss wissen, dass es `MaterialTheme.snack` gibt. Dokumentiert in `DESIGN.md` 2.1.
- Bearbeiten-Bildschirm wurde nicht gestaltet, nur vom Theme mitgezogen (gefüllte Felder, 8-dp-Ecken). Bricht Regel 2 leicht.
- `AmountSticker` bekommt `alpha` als Parameter für das Abhaken. Funktioniert, ist aber ein Sonderweg neben `animateFloatAsState`; bei mehr Zuständen lieber `Modifier.alpha` außen.
- Inset-Behandlung war vorher pro Screen verschieden (`WindowInsets(0)`, `navigationBarsPadding`, Default). Jetzt einheitlich über `SafeBars` / `clearSides()`. Das hätte von Anfang an so sein sollen.

### Maßnahmen für Sprint 2
| # | Maßnahme | Status |
|---|---|---|
| 1 | UI-DoD: jeder sichtbare Umbau auf dem Gerät prüfen - hoch und quer, Gesten- und 3-Tasten-Navigation, hell und dunkel, mit Bild-im-Bild. Steht jetzt in `PROJECT.md` §5. | erledigt |
| 2 | Vor jedem Commit die volle DoD laufen lassen: `./gradlew testDebugUnitTest lintDebug assembleRelease`. | ab sofort |
| 3 | Mockups immer auch quer (892 × 412) und mit 3-Tasten-Leiste zeigen. | ab sofort |
| 4 | Debug-Build mit `applicationIdSuffix ".debug"`, damit Test- und Alltagsversion nebeneinander laufen und nie wieder Daten verloren gehen. | offen |
| 5 | Geräte-Einstellungen, die ich für Tests ändere (Dunkelmodus, Drehung), vorher auslesen und danach zurückstellen. | ab sofort |
| 6 | Auf dem Gerät nur über den UI-Baum tippen (`uiautomator`-Koordinaten), nie geschätzt. | ab sofort |
| 7 | Abweichungen vom freigegebenen Mockup vorher ansagen, nicht im Nachgang. | ab sofort |
| 8 | Roborazzi-Screenshot im Querformat ergänzen (`+land`), damit wenigstens das Layout im Test sichtbar wird. | offen |
| 9 | `RecipeScreen.kt` aufteilen; Bearbeiten-Bildschirm nach den Formregeln gestalten. | offen |
| 10 | `docs/mockups/` entweder ignorieren oder löschen. | offen |
