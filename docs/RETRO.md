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
| 4 | Debug-Build mit `applicationIdSuffix ".debug"`, damit Test- und Alltagsversion nebeneinander laufen und nie wieder Daten verloren gehen. | erledigt (Sprint 2) |
| 5 | Geräte-Einstellungen, die ich für Tests ändere (Dunkelmodus, Drehung), vorher auslesen und danach zurückstellen. | ab sofort |
| 6 | Auf dem Gerät nur über den UI-Baum tippen (`uiautomator`-Koordinaten), nie geschätzt. | ab sofort |
| 7 | Abweichungen vom freigegebenen Mockup vorher ansagen, nicht im Nachgang. | ab sofort |
| 8 | Roborazzi-Screenshot im Querformat ergänzen (`+land`), damit wenigstens das Layout im Test sichtbar wird. | erledigt (Sprint 2) |
| 9 | `RecipeScreen.kt` aufteilen; Bearbeiten-Bildschirm nach den Formregeln gestalten. | erledigt (Sprint 2) |
| 10 | `docs/mockups/` entweder ignorieren oder löschen. | erledigt (ignoriert, Generator-Quellen versioniert) |

## Sprint 2: Maßnahmen aus Sprint 1 + Fotos (06.12.2026)

**Ziel:** Die offenen Maßnahmen abarbeiten. Dazu zwei Wünsche aus dem Sprint: Vorschaubilder sehen schlecht aus („passen nicht richtig ins Format, Auflösung nicht gut“) und am Ende vom Kochen soll man natürlich ein Foto vom eigenen Essen hinterlegen können.

| Ergebnis | |
|---|---|
| Debug-Kennung | `app.snackable.debug` („Snackable Debug“) läuft neben der Alltags-App |
| `RecipeScreen.kt` | 400 → 291 Zeilen; Hero, Kopf, Portionsregler, Zutatenzeile in `RecipeParts.kt` |
| Bearbeiten | nach Formregeln: Outlined-Pillen, Sticker auf Pastell, „Speichern“ als Pille |
| Querformat im Test | Roborazzi `+land` für Bibliothek, Rezept, Kochmodus, Abschluss |
| Vorschaubilder | Ursache: YouTube liefert für Shorts ein 16:9-Bild mit schwarzen Rändern, dazu nur 480 px gespeichert. Jetzt `oardefault` (1080 × 1920 Original) |
| Datenhaltung Fotos | Nur gespeichert, was sichtbar ist: mittiges Quadrat, max. 720 px (größter Sticker ≈ 700 px bei 3x), WebP statt JPEG, ohne Metadaten. Echtes Bild 118 → 53 KB. Kamera-Original (mehrere MB, mit Standort) wird sofort gelöscht, Cache-Reste beim Start. Vorher blieb z. B. die Add-Vorschau doppelt im Cache liegen |
| Eigenes Foto | Abschluss-Seite im Kochmodus: „Foto machen“ (Kamera) oder Galerie, sofort Rezeptbild |
| DoD | 79 Tests grün, Lint ohne Befund, Release 1,35 MB; Gerät hoch + beide Querlagen mit Bild-im-Bild und 3-Tasten-Leiste geprüft, Drehung zurück auf automatisch |

**Ponytail-Check:** keine neue Abhängigkeit (FileProvider kommt aus androidx.core, das schon drin ist; Kamera-Icon als 3 Pfade statt des 10-MB-Icon-Pakets), keine Berechtigung. Eine neue Datei `RecipeParts.kt` (Retro-Maßnahme 9, `RecipeScreen.kt` war zu groß); die Abschluss-Seite stand zuerst in eigener Datei und ist zurück nach `CookScreen.kt` gewandert. Grenzfall: „Aus der Galerie wählen“ neben der Kamera. Bleibt, weil es zugleich der Weg ohne Kamera-App ist und Fotos oft schon mit der normalen Kamera gemacht wurden.
**Bewusst nicht:** generierte Bilder in der App. Die Mockup-Fotos waren besser, aber Snackable erfindet nichts; das bessere Bild soll das eigene sein.
**Offen:** Dunkelmodus auf dem Handy steht noch auf „an“ (Ausgangswert aus Sprint 1 unbekannt); Bild-im-Bild liegt im Querformat über Text der Abschluss-Seite, nicht über Knöpfen.

## Sprint 3: Echte Links (06.12.2026, selbst geplant)

**Planung:** Offene Punkte gesichtet (PROJECT.md „Offen“, Retro-Rest). Gewählt wurde T3, weil der Import der Kern der App ist und bisher nur gegen selbstgebaute Fixtures getestet war. Bewusst nicht: SDK-Update (eigenes Risiko), Link-Sammlungen (Out of Scope), neue Funktionen.

| Kennzahl | Vorher | Nachher |
|---|---|---|
| TikTok mit Rezept | 0 von 6 | 6 von 6 |
| YouTube mit Rezept | 10 von 10 verfügbaren | 10 von 10 (Schritte bei 2 Videos dazu) |
| Tests | 79 | 83 (+ Live-Prüfung von Hand) |

**Was gut lief:** Ein einziger Live-Lauf hat einen Totalausfall gezeigt, den 79 grüne Tests nicht sehen konnten. Die Fixtures waren aus der Erinnerung gebaut, nicht aus echten Antworten.
**Was schlecht lief:** Der TikTok-Ausfall war vermutlich schon länger da und ist niemandem aufgefallen. Ein Zwischenstand der Heuristik hat zwei Rezepte verschlechtert (Zutaten wurden zu Schritten); erst der zweite Live-Lauf hat das gezeigt.
**Maßnahmen:**
| # | Maßnahme | Status |
|---|---|---|
| 1 | Nach jeder Änderung an `extract/` den Live-Lauf wiederholen und mit dem letzten Bericht vergleichen. | ab sofort |
| 2 | Neue Fixtures nur nach echten Antworten bauen (Struktur nachbilden, keinen fremden Text kopieren). | ab sofort |
| 3 | Instagram live prüfen, sobald öffentliche Reel-Links vorliegen. | erledigt: Login-Wand, nur manueller Weg (jetzt mit „Beitrag öffnen“ und „Einfügen“) |

**Nachtrag nach dem Test durch den Nutzer:** Instagram ging nicht, und der alte Link stand beim nächsten „Rezept hinzufügen“ noch im Feld. Beides hätte ich finden können: Instagram stand als offen in der Liste, und das Linkfeld nach einem Import ist Teil des normalen Ablaufs. Lehre: Gerätecheck heißt auch, den Ablauf zweimal hintereinander zu machen, nicht nur einmal.

**Nachtrag CI:** Der Sprint-3-Commit (`4eb7c35`) war in CI rot: Robolectric brach die ganze Test-JVM ab, weil ein Hintergrund-Thread (Foto-I/O) als Erster die native Grafik anfasste. Lokal lief es durch, deshalb fiel es erst nach dem Push auf. Gefixt in `3718681` (`UiKit.kt`: Grafik vor dem Start auf dem Test-Thread laden). Lehre: „DoD lokal grün“ reicht nicht, der Sprint ist erst fertig, wenn die CI grün ist.
**Maßnahme 4 (neu):** Nach jedem Push den CI-Lauf abwarten; rot heißt: zuerst reparieren, nichts anderes. Ab sofort.

**Nachtrag Instagram („muss in einem Guss funktionieren“, Teil der DoD):** Erst als unlösbar gemeldet (Login-Wand), dann nach Nachfrage doch gelöst: Ein echter Browser ohne Login bekommt die Beschreibung, nur nachgebaute Abrufe nicht. Die App nutzt dafür eine unsichtbare WebView. Lehre: Bevor ich „geht nicht“ sage, prüfe ich, was ein normaler Nutzer im Browser ohne Login sieht. Das war der Maßstab, nicht curl.

## Sprint 4: Kochmodus ohne Scrollen (06.12.2026)

**Ziel (Nutzerwunsch):** „Ich will als Nutzer nicht in der Kochansicht scrollen müssen.“ Vom Nutzer vor das Plattform-Update gezogen (jetzt Sprint 5), weil es den Kern der App trifft und das Update keine Frist hat.
**Arbeitsweise:** erstmals als Team mit Rollen-Agenten: PM (Sprintplan), DESIGN (Recherche anderer Apps, Spec, Mockups), TEST (Messung vorher, Fehlersuche, dauerhafte Tests), CODE (Umsetzung); der Koordinator führt zusammen, prüft und merged.

| Kennzahl | Vorher | Nachher |
|---|---|---|
| Schritt ohne Scrollen, hochkant (Robolectric) | bis ~290 Zeichen | beliebig lang (verkleinern bis 24 sp, dann teilen) |
| Querformat | ~150 Zeichen, Ziffer gestaucht | Seitenspalte, ~240–360 Zeichen pro Seite |
| TalkBack nach „Weiter“ | sagt nichts | „Schritt 3 von 7, Teil 1 von 2“ + Text |
| Tests | 85 | 115 |
| Release-APK | 1 354 654 Byte | 1 371 038 Byte (+16 KB, keine neue Abhängigkeit) |

### Was gut lief
- **Erst messen, dann bauen.** Die eigene Schätzung („~280 Zeichen passen“) war zu optimistisch; TEST hat gemessen (quer real nur ~100) und dabei sieben Befunde gefunden, zwei davon echte Ablauffehler (F1, F2 – im Backlog).
- **Recherche + Mockup vor Code** (Lehre aus Sprint 1): Der Nutzer hat eine Lösung freigegeben, die alle Fälle abdeckt (hoch, quer, 200 %), bevor eine Zeile Code entstand.
- **Rollen parallel:** DESIGN und TEST liefen gleichzeitig, CODE startete mit fertiger Spec und Messwerten.
- **Gegenproben:** TEST hat die neuen Tests absichtlich mit kaputtem Code laufen lassen (rot wie erwartet). Der Drehfehler, den CODE fand, ist damit dauerhaft abgesichert.
- **Retro-Maßnahme S3-4 eingehalten:** jeder Merge erst nach grüner CI.

### Was schlecht lief (und warum)
1. **Veraltete Übergabe.** Die Sitzung startete mit einer Zusammenfassung aus der Zeit vor Sprint 1 und hat zuerst eine Design-Recherche wiederholt, die längst erledigt war. Ursache: Zusammenfassung geglaubt statt Repo gelesen.
2. **Merge vor dem Gerätecheck (T3 offen).** Auf Wunsch des Nutzers bewusst so; die UI-DoD aus Sprint 1 ist damit für diesen Sprint noch nicht erfüllt.
3. **Abweichung erst im Nachgang gemeldet** (Retro-Maßnahme S1-7): „Teil x von y“ gleitet hochkant mit dem Text, statt stehen zu bleiben. Gute Begründung, aber nicht vorher angesagt, weil der CODE-Agent nicht zurückfragen konnte.
4. **Viele Mini-Seiten bei großer Schrift.** Bei 360×640 und 200 % wird ein 800-Zeichen-Schritt in 14 Teile zerlegt, manche mit 2 Zeilen. Spec-konform, aber womöglich mühsam.
5. **Umgebung:** Maven Central drosselte mit HTTP 429; der erste lokale Build brauchte mehrere Anläufe, die YouTube-Live-Messung fiel aus.

### Maßnahmen
| # | Maßnahme | Status |
|---|---|---|
| 1 | Sitzungsstart: zuerst `git log` und `docs/PROJECT.md` lesen, erst dann einer Zusammenfassung trauen. | ab sofort |
| 2 | T3 nachholen: Gerätecheck Kochmodus (langer Schritt, Drehen, 3-Tasten/Gesten, hell/dunkel, große Schrift); Dunkelmodus danach bewusst einstellen. | offen (Nutzer) |
| 3 | CODE-Aufträge enthalten: „Weicht die Umsetzung von der Spec ab, stoppen und melden statt umsetzen.“ | ab sofort |
| 4 | Backlog: Mindestfüllung pro Seite prüfen (z. B. kurze Restsätze mit der Nachbarseite zusammenlegen, wenn sie bei 24 sp passen), Entscheidung nach T3. | Backlog |

## Sprint 5: Plattform auf Stand (06.12.2026)

**Ziel:** aktuelle Werkzeuge und Bibliotheken, targetSdk 36, Abläufe unverändert, jeder Schritt erst nach grüner CI. Team: PM (Plan), CODE (drei Schritte), TEST (unabhängige Prüfung), Koordinator (Entscheidungen mit dem Nutzer, Merge).

| Kennzahl | Vorher | Nachher |
|---|---|---|
| Gradle / AGP / Kotlin | 8.14.3 / 8.13.2 / 2.2.21 | 9.9.3 / 9.5.3 / 2.5.0 |
| compileSdk / targetSdk | 35 / 35 | 37.2 / 36 |
| Compose-BOM / activity / lifecycle | 2025.06.01 / 1.10.1 / 2.9.1 | 2026.12.00 / 1.13.0 / 2.11.1 |
| Release-APK | 1 371 038 Byte | 1 534 204 Byte (+12 %, Budget per Nutzerentscheidung ≤ 1,55 MB) |
| Tests / Lint / CI | 115 / 0 / grün | 115 / 0 / viermal grün |

### Was gut lief
- **Stoppen statt improvisieren** (Retro-Maßnahme S4-3) hat zweimal gegriffen: compileSdk 37 statt 36 und fehlende Icons; dann +166 KB APK und neue Optik. Beide Male hat der Nutzer entschieden, nicht der Code.
- **Kleine Schritte mit CI dazwischen:** Schritt 1 (Werkzeuge) war für sich grün und sogar etwas kleiner; Probleme ließen sich klar Schritt 2 zuordnen.
- **Eigene Regeln als Prüfstein:** Der neue Chip-Rahmen (1,24:1) wäre mit „neue Optik übernehmen“ durchgerutscht; die Kontrastregel aus DESIGN.md §2.1 hat ihn gestoppt.
- **Unabhängige TEST-Prüfung** hat eine Änderung gefunden, die CODE nicht gemeldet hatte (deaktivierter Knopf), und eine falsche Selbstprüfung in DESIGN.md §7 aufgedeckt.

### Was schlecht lief (und warum)
1. **Plan auf Vermutung gebaut.** Der PM-Plan ging von „targetSdk 36 reicht für die Bibliotheken“ aus; tatsächlich verlangen sie compileSdk 37.1+. Ursache: Versionsanforderungen nicht vorab aus den AAR-Metadaten gelesen.
2. **Sprintziel „für den Nutzer ändert sich nichts“ nicht haltbar.** Jedes Compose-Update ab Mitte 2026 kostet ~150 KB und ändert Details der Optik. Das Ziel war zu absolut formuliert.
3. **DESIGN.md §7 war schon vorher falsch** („kein deaktivierter Button < 3:1“, real 2,30). Selbstprüfungen wurden einmal geschrieben und nie nachgemessen.
4. **Gerätecheck fehlt weiter** (Sprint 4 und jetzt 5); targetSdk 36 bringt Verhalten, das Robolectric nicht sieht (Predictive Back, Edge-to-Edge-Pflicht, elegantTextHeight).
5. **Umgebung:** Maven Central drosselt weiter (HTTP 429); Builds brauchen `--max-workers=1` und Wiederholungen.

### Maßnahmen
| # | Maßnahme | Status |
|---|---|---|
| 1 | Bibliotheks-Updates: vorher `minCompileSdk` und transitive Änderungen aus den AAR-/POM-Metadaten lesen, dann planen. | ab sofort |
| 2 | Update-Sprints mit Budget statt „nichts ändert sich“: APK-Grenze und erlaubte Optik-Abweichungen vorher festlegen. | ab sofort |
| 3 | Kontraste der DESIGN-Selbstprüfung (§2.1, §7) bei jedem UI- oder Bibliotheks-Update aus den Screenshots nachmessen. | ab sofort |
| 4 | Gerätecheck Sprints 4 + 5 gesammelt mit Sprint 6 (Liste: Predictive Back, Edge-to-Edge/IME, Zeilenhöhe Kochmodus bei 200 %, Querformat, Teilen/Video/Instagram/Kamera, deaktivierter „Rezept laden“). | offen (Nutzer) |
| 5 | Sporadische CI-Fehler: Ursache messen (Debugger, Logs), nicht nur Symptom abfangen; Fix mehrfach laufen lassen. | ab sofort |

**Nachtrag CI-Absturz:** Der Retro-Commit (reine Doku) war in CI rot – derselbe Robolectric-Abbruch wie in Sprint 3 („JniConstants: Class not found: java/nio/FloatBuffer“), diesmal im Migrationstest. Ursache per gdb gemessen: Robolectrics native Grafik hat zwei einmalige Einrichtungen; Sprint 3 hatte nur die erste (erstes Bitmap) auf den Test-Thread vorgezogen. Die zweite (Klassensuche von `JniConstants`) startet erst beim ersten `BitmapFactory.decodeFile` – in der App auf `Dispatchers.IO` (`Thumb.kt`). Fix nur im Testcode (`UiKit.kt` `warmUpNativeGraphics()`, aus `clearStore()` und `launch()`), danach lokal 3× und in CI zweimal grün. Lehre: Der Sprint-3-Fix war eine Vermutung („Hintergrund-Thread fasst Bitmap an“), nicht gemessen; ein sporadischer Fehler gilt erst als behoben, wenn die Ursache belegt ist.


## Sprint 6: Rezepttext nachträglich einfügen (06./07.12.2026, selbst geplant)

**Ziel (Nutzer):** Nachdem ein Rezept ohne Zutaten oder Schritte gespeichert ist, den kopierten Text im Nachhinein parsen lassen. Nutzerentscheidungen vorab: nur Leeres füllen, „Original öffnen“ für alle Plattformen, Gerätecheck Sprint 4–6 gesammelt. Team: PM (Plan, drei Vorab-Fragen), DESIGN (Spec + 28 Mockups, acht offene Punkte ausdrücklich gemeldet), CODE (C1–C4), TEST (T1–T3), Koordinator (Freigaben, Nacharbeit, Merge).

| Kennzahl | Vorher | Nachher |
|---|---|---|
| Tests (davon übersprungen) | 115 (1) | 155 (1) |
| Screenshots | 16 Tests | 30 Tests, 25 neue Bilder |
| Release-APK | 1 534 204 Byte | 1 550 588 Byte (Budget per Nutzerentscheidung ≤ 1,6 MB) |
| Kontrast Text-Buttons (primary auf Creme) | 4,46 | 4,69 |
| Kontrast deaktivierter Filled Button (hell / dunkel) | 2,30 / 3,08 | 3,65 / 4,89 |

### Was gut lief
- **Mockups vor Code** mit allen Zuständen, hoch/quer, hell/dunkel; DESIGN hat Lücken und Abweichungen vom PM-Plan als nummerierte Fragen gemeldet statt still zu entscheiden – der Nutzer konnte mit einem Wort freigeben.
- **Gegenproben mit Absicht:** TEST hat 14 falsche Varianten in den Produktcode eingebaut (Ersetzen statt Füllen, Schließen übernimmt doch, „0 Schritte“ …); jede machte mindestens einen Test rot.
- **Unabhängiges TEST fand einen alten Fehler:** Snackbars verschwanden seit ihrer Einführung nach wenigen Frames („Rezept gespeichert“ eingeschlossen). Ursache gemessen (der Effekt setzte seinen eigenen Schlüssel zurück), Fix eine Zeile.
- **Kontrast-Schulden mitgenommen:** Text-Buttons und deaktivierte Buttons liegen jetzt über den eigenen Grenzen; Werte aus Screenshots nachgemessen (Retro-Maßnahme S5-3).
- **Gemeinsame Bausteine:** Hinzufügen und Einfügen teilen Feld, Buttons, Karte, Fehlerfläche, Laden – der neue Screen kostet ~10 KB Dex.

### Was schlecht lief (und warum)
1. **Screenshots wurden nie verglichen.** Weder `testDebugUnitTest` (lokale DoD) noch CI rufen `verifyRoborazziDebug` auf; die Screenshot-Tests nehmen nur auf. „Screenshots geprüft“ hieß bisher: neu aufgenommen und angesehen. Eine unbemerkte Änderung wäre durchgerutscht.
2. **Snackbar-Fehler seit Sprint 1 unentdeckt:** Kein Test prüfte, ob eine Meldung sichtbar *bleibt*; Robolectrics Uhr spult Wartezeiten ab, daher sah jeder Ablauf grün aus. Auf dem Gerät wäre es beim (immer noch offenen) Gerätecheck aufgefallen.
3. **Mockup zeigte den gutmütigen Fall:** „Rezept leer“ quer war ohne Foto bzw. gescrollt gezeichnet; mit Foto lag die einzige Primäraktion unter der Falz. Erst die Robolectric-Screenshots zeigten es.
4. **APK-Budget zu knapp gesetzt:** 1,55 MB ließ 16 KB Luft – genau eine Stufe der 16-KB-Ausrichtung der unkomprimierten Native-Lib. 10 KB Code reichten, um 588 Byte drüber zu liegen. Außerdem prüfte nichts das Budget automatisch.
5. **Doku-Annahme statt Messung:** DESIGN.md nannte für die deaktivierte Fläche 12 % onSurface, material3 1.5 zeichnet ≈ 10 %.
6. **Gerätecheck jetzt für drei Sprints offen** (T3 Sprint 4, Maßnahme S5-4, T4 Sprint 6).

### Maßnahmen
| # | Maßnahme | Status |
|---|---|---|
| 1 | CI vergleicht Screenshots (`verifyRoborazziDebug`, Diff-Bilder als Artefakt) und prüft das APK-Budget (≤ 1 600 000 Byte); lokale DoD: `testDebugUnitTest lintDebug assembleRelease verifyRoborazziDebug`. | umgesetzt (Sprint 6) |
| 2 | Meldungen (Snackbar, liveRegion) mit angehaltener Testuhr prüfen: sichtbar nach dem Auslösen *und* noch nach z. B. 1 s. | umgesetzt für Snackbar (`FillFlowsTest.snackbarStaysReadable`) |
| 3 | Mockups für quer immer im ungünstigsten Fall: mit Foto, langem Titel, ungescrollt, 3-Tasten-Leiste. | ab sofort (DESIGN) |
| 4 | Größen-Budgets mit mindestens einer 16-KB-Stufe Luft festlegen. | ab sofort (PM) |
| 5 | Gerätecheck Sprint 4–6 vor dem nächsten UI-Sprint (Liste S5-4, dazu: Snackbar über „Kochen“, Einfügen-Screen mit Tastatur hoch/quer, TalkBack auf dem Einfügen-Screen, Rezept leer quer). | offen (Nutzer) |
