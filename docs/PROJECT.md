# Snackable – Projektplan (MVP)

## Stand (Dezember 2026)

**Fertig:** US1–US9 implementiert; Offline-Parser (DE/EN) mit Originalzeile je Zutat; JSON-LD-Rezeptseiten aus der Beschreibung; YouTube-Untertitel; Fotos lokal (mittiges Quadrat, max. 720 px, WebP; YouTube Shorts aus dem Original-Hochformat) inkl. Migration und „Foto ändern“; KI, API-Key und Einstellungen entfernt. Unit-, Robolectric- und Roborazzi-Tests grün; CI (`.github/workflows/ci.yml`) baut, testet und lintet.

**Sprint 3 (06.12.2026): Echte Links.** Ziel: Import mit echten Videos statt nur Fixtures prüfen und reparieren, was dabei bricht.
- Live-Prüfung `LiveLinksTest` (nur von Hand, nicht in CI): `SNACK_LIVE=$PWD/docs/live-links.txt ./gradlew testDebugUnitTest --tests '*LiveLinksTest*'` → `app/build/live-report.md` (nicht versioniert, fremder Text).
- Befund: TikTok lieferte bei 6 von 6 Links nichts, weil die oEmbed-API keine Beschreibung mehr hergibt. Jetzt aus dem JSON der Videoseite (`parseTiktokPage`).
- Web-Beschreibungen von TikTok kommen ohne Zeilenumbrüche (Listen mit „ - “, „* “, „▫️“, doppelten Leerzeichen): `unflatten` setzt sie vor Aufzählungen und Abschnittsköpfen wieder ein. Lange Beschreibungszeilen als Titel werden auf die erste Phrase gekürzt; beginnt die Beschreibung mit „Zutaten:“, heißt das Rezept „Rezept von {Creator}“.
- Weitere Funde: Dezimalkomma in Inline-Listen („1,5 kg“), „(Für 2 Portionen)“ kein Zutat, „Anleitungen“ als Kopf, Zubereitung als Fließtext direkt nach der Liste.
- „Rezept hinzufügen“ startet mit leerem Linkfeld (vorher stand der letzte Link noch drin).
- Instagram: Einfache HTTP-Abrufe bekommen nur die Login-Seite, ein echter Browser ohne Login dagegen die vollständigen Vorschau-Tags (`og:description` mit der Beschreibung). Deshalb lädt die App den Beitrag bei Bedarf in einer unsichtbaren WebView (`BrowserMeta.kt`), liest nur `og:description`/`og:image` und löscht danach Cookies, Cache und Seitenspeicher. Kein Login, keine neue Abhängigkeit, meist ca. 2,5 s (Abbruch nach 15 s). Klappt auch das nicht, bleibt der manuelle Weg (US4) mit „Original öffnen“ und „Einfügen“. Fremde Bot-Kennungen werden nicht vorgetäuscht.
- Ergebnis: YouTube 10/10 verfügbare Videos mit Rezept (3 Links sind gelöscht und zeigen die richtige Meldung), TikTok 6/6 (vorher 0/6).

**Sprint 4 (06.12.2026): Kochmodus ohne Scrollen.** Ziel: „Ich will als Nutzer nicht in der Kochansicht scrollen müssen.“ Gemessen (TEST, Robolectric, ohne Systemleisten): ohne Scrollen passen hochkant ~290 Zeichen, quer ~150 (auf dem Gerät mit Leisten eher ~250 / ~100), bei 200 % Schrift quer nur 75; echte Prosa-Schritte haben bis 370+ Zeichen. Freigegebene Lösung (DESIGN, Mockups vom Nutzer freigegeben): Schrift 30 → min. 24 sp, dann Teilen an Satzgrenzen („Teil 1 von 2“), Querformat mit Seitenspalte (DESIGN.md §4.4).

| ID | Rolle | Aufgabe | Akzeptanz |
|---|---|---|---|
| D1 | DESIGN | Spec §4.4/§6, Mockups hoch/quer, hell/dunkel, 100/200 % | erledigt, freigegeben |
| C1 | CODE | Teilungslogik als reine Funktion (ohne `android.*`): Satzgrenzen, Abkürzungen, Wortgrenzen-Fallback, Wortlaut bleibt | Unit-Tests grün |
| C2 | CODE | `CookScreen.kt`: Seiten aus Schritten, autoSize 30→24 sp, „Teil x von y“, Weiter/Zurück/Fertig über Seiten, Ziffernzeile einzeilig | kein vertikaler Scroll-Knoten mehr |
| C3 | CODE | Querformat mit Seitenspalte 176 dp; Textbreite höchstens `contentMaxWidth` | Screenshot quer |
| C4 | CODE | TalkBack: Fortschritt + Text als `liveRegion` | Semantik-Test |
| T1 | TEST | `CookFitTest`: 550/800-Zeichen-Schritt hoch/quer × fs 1.0/1.3/2.0 und 360×640 → nie scrollen, Text vollständig, Buttons sichtbar; mit simulierten Systemleisten | grün |
| T2 | TEST | Roborazzi `cook_long*` hoch/quer, hell/dunkel, 200 %; bestehende Kochmodus-Screenshots nur mit begründetem Diff | Bilder angesehen |
| T3 | Nutzer | Gerätecheck nach UI-DoD (§5) mit einem langen Rezept | **offen** (Merge auf Wunsch des Nutzers vorher) |

Ergebnis: C1–C4, T1, T2 erledigt; 115 Tests grün, Lint ohne Befund, CI grün, Release-APK 1 371 038 Byte (+16 KB). Details in RETRO.md.

**Backlog (aus Sprint-4-Prüfung, ergänzt in Sprint 5):**
- F1: Versehentliches Zurück im Kochmodus → nächstes „Kochen“ startet wieder bei Schritt 1 (`MainActivity.kt` BackHandler, `CookScreen.kt` Pager-State).
- F2: Prozesstod (z. B. beim Wechsel zum Originalvideo) → Kochmodus und Schritt weg; Navigationsstapel im ViewModel ist nicht gesichert (`SnackableViewModel.kt`).
- Zutatenliste im Kochmodus abrufbar (nur als Liste, keine geratene Zuordnung zum Schritt).
- Hinweis, dass Mengen im Schritttext für die Original-Portionen gelten (Kochmodus kennt den Portionsregler nicht).
- Timer aus Zeitangaben im Text: nur auf Nutzerwunsch (Benachrichtigung, Alarm-Berechtigung – Scope-Frage, derzeit Out of Scope).
- Tests: `createEmptyComposeRule` veraltet → v2-API mit StandardTestDispatcher (ändert Test-Timing, eigener Schritt).
- ~~Deaktivierter Knopf „Rezept laden“ unter 3:1~~ → Sprint 6 (C4).

**Sprint 5 (06.12.2026): Plattform auf Stand.** Ziel: aktuelle Plattform und Bibliotheken, Abläufe unverändert, CI grün. Drei Schritte, jeder erst nach grüner CI.
- Versionen: Gradle 8.14.3 → 9.9.3, AGP 8.13.2 → 9.5.3 (Kotlin eingebaut, Plugin `org.jetbrains.kotlin.android` entfällt; das Compose-Plugin hebt den Kotlin-Gradle-Plugin auf 2.5.0), Kotlin 2.2.21 → 2.5.0, targetSdk 35 → 36, compileSdk 35 → 37.2, Compose-BOM 2025.06.01 → 2026.12.00 (ui 1.13.1, material3 1.5.0), activity-compose 1.10.1 → 1.13.0, lifecycle 2.9.1 → 2.11.1. Robolectric 4.18.1 und Roborazzi 1.81.0 waren schon aktuell; Robolectric-Tests laufen mit `@Config(sdk = [36])`.
- compileSdk 37.2 statt 36: Compose ab 1.12, material3 1.5, lifecycle 2.11 und core 1.19 verlangen in ihren AAR-Metadaten compileSdk 37 (Compose 1.13.1 sogar 37.1). targetSdk bleibt bei 36 (Laufzeitverhalten), CI installiert Platform 37.2 und Build-Tools 37.
- `material-icons-core` steht jetzt ausdrücklich in den Abhängigkeiten: Seit material3 1.4 kommt es nicht mehr transitiv mit. Gleiche Bibliothek (1.7.8) wie vorher.
- Release-APK 1 371 038 → 1 534 204 Byte (+163 KB, fast nur Compose runtime/foundation/ui im Dex). Nutzerentscheidung: alle Bibliotheken aktuell, Budget neu ≤ 1,55 MB.
- Optik durch material3 1.5 (Nutzerentscheidung, übernommen): Outlined-Felder ~1 dp höher (im Bearbeiten-Screen summiert ~6 dp). Chip-Rahmen per Hand auf `outline` (material3 1.5 nimmt `outlineVariant`, 1,24:1 – unter „Controls ≥ 3:1“, DESIGN.md §2.1); gemessen wieder 4,1:1 hell / 4,7:1 dunkel. Alle anderen Screenshots optisch gleich.
- Kotlin-2.5-Warnungen „Unused return value of runCatching“ behoben (Ergebnis bewusst mit `val _ =` verworfen).
- Ergebnis: 115 Tests grün, Lint ohne Befund, CI grün.

**Sprint 6 (06.12.2026): Rezepttext nachträglich einfügen.** Ziel (Nutzer): „Nachdem ich ein Rezept ohne Zutaten oder Schritte gespeichert habe, den kopierten Text im Nachhinein parsen lassen.“ Nutzerentscheidungen: nur Leeres füllen (vorhandene Zutaten/Schritte werden nie ersetzt, Einstieg nur, wenn etwas fehlt); „Original öffnen“ für alle Plattformen; Gerätecheck Sprint 4+5+6 in einem Durchgang. DESIGN-Spec und Mockups freigegeben (DESIGN.md §4.2a, §4.3), alle offenen Punkte wie empfohlen.

| ID | Rolle | Aufgabe | Akzeptanz |
|---|---|---|---|
| D1 | DESIGN | Spec §4.2a/§4.3/§7, Mockups 7 Zustände hoch/quer, hell/dunkel | erledigt, freigegeben |
| C1 | CODE | `fillFrom(existing, parsed, pasted): Recipe` in `data/` als reine Funktion: fehlende Zutaten/Schritte füllen, Portionen/Zeit/`websiteUrl` nur wenn leer, `rawText` + Leerzeile + Text; Rest bleibt | Unit-Tests grün |
| C2 | CODE | `Screen.Fill(id)`: Einfügen/Lädt/Vorschau/Fehler (Teilfall-Fehler), Bausteine mit Hinzufügen geteilt; Abbrechen ändert nichts; Snackbar „{n} Zutaten und {m} Schritte ergänzt“ | Flow-Tests |
| C3 | CODE | Rezept: Block „Kein Rezept erkannt.“ bzw. „Keine Schritte/Zutaten erkannt.“ mit Einstiegen; Umbenennung „… selbst eintragen“; Manuell: „Original öffnen“ für alle, Buttons fest unten | Screenshots |
| C4 | CODE | Kontrast: primary hell `#D03812` (4,7:1 auf Creme), deaktivierte Filled Buttons Text 55 % (3,6 / 4,8) | Messung in DESIGN.md §2.1 |
| T1 | TEST | `fillFrom`-Tests inkl. Gegenprobe (vorhandene Daten bleiben bytegleich) | grün |
| T2 | TEST | Flows: beides leer → füllen; nur Schritte; Teilfall-Fehler; Abbrechen; zweimal hintereinander; nach Neustart erhalten | grün |
| T3 | TEST | Roborazzi für alle neuen Zustände; bestehende Diffs (Farbe, Manuell) begründet | Bilder angesehen |
| T4 | Nutzer | Gerätecheck Sprint 4+5+6 (UI-DoD), inkl. Snackbar vs. Kochen-FAB | offen |

Ergebnis: C1–C4, T1–T3 erledigt. 155 Tests grün (+40; 14 absichtlich falsche Varianten des Produktcodes machen je mindestens einen Test rot), Lint ohne Befund, 25 neue Screenshots; bestehende Screenshots nur im Farbton geändert, dazu „Rezept laden“ deaktiviert kräftiger. TEST fand und PM behob: Snackbars verschwanden nach wenigen Frames statt nach ~4 s (schon seit „Rezept gespeichert“ – der Effekt setzte seinen eigenen Schlüssel zurück, bevor er zeigte); Rezept leer quer: „Rezepttext einfügen“ lag unter der Falz → in die Bar wie „Kochen“. Release-APK 1 550 588 Byte (+16 KB: ~10 KB Dex, Rest 16-KB-Ausrichtung der unkomprimierten `libandroidx.graphics.path.so`). Nutzerentscheidung: Budget ≤ 1,6 MB.

**Vision „Snack-Feed“ (Nutzer, 07.12.2026):** „Ich möchte Instagram, YouTube Shorts oder TikTok gar nicht mehr öffnen, sondern auf die Kurzvideos mit Essensbezug direkt in Snackable zugreifen und scrollen können wie in diesen Apps, und sofort per Klick das Rezept speichern.“ Der Nutzer stellt keine Rückfragen-Runden mehr: offene Punkte entscheidet ein unabhängiger Entscheider-Agent (`docs/vision/entscheidungen.md`), Recherche in `docs/vision/youtube.md` und `docs/vision/tiktok_instagram_markt.md`.
- Befund: Fremde Kurzvideos in der App *abspielen* geht offiziell (YouTube IFrame, TikTok `player/v1`, Instagram oEmbed ohne Token). Einen Entdecken-Feed nach Thema gibt es ohne Backend/Key bei keiner Plattform; ein In-App-Feed fremder TikTok-/Instagram-Videos ginge nur mit Regelbruch (Scraping). Daher: Entdecken im echten Browser (Custom Tab) mit „Rezept speichern“-Knopf, plus eigener Feed der gespeicherten Rezepte.
- Roadmap: **S7** Entdecken + Sofort speichern (+ Embed-Spike im Debug-Build) → **Gerätetest 1** (S4–S7) → **S8** Mein Snack-Feed → Gerätetest 2. **S9** YouTube-Entdecken-Feed mit Data-API-Key: Backlog, nur wenn der Nutzer von sich aus einen Key als Build-Secret liefert (Quota 100 Suchen/Tag gesamt, 30-Tage-Refresh, Policy „core experience“).
- Vor einem Store-Release Pflicht: Rechtsprüfung der heutigen Abrufwege (Instagram `og:description` per unsichtbarer WebView, YouTube Watch-Seite/`timedtext`).

**Sprint 7 (07.12.2026): Entdecken + Sofort speichern.** Ziel: Kurzvideos im echten Browser durchscrollen und mit einem Tipp speichern, ohne Snackable oder den Browser zu verlassen.

| ID | Rolle | Aufgabe | Akzeptanz |
|---|---|---|---|
| D1 | DESIGN | Spec + Mockups: Entdecken-Screen (Suchfeld „Rezept“, drei Plattform-Knöpfe), Bibliothek-Kachel „Lädt…“ / „Ohne Rezept“, Toast-Texte | Entscheider gibt frei |
| C1 | CODE-A | Sofort-Speichern: Eintrag mit Link sofort dauerhaft, Laden danach im App-Prozess; nach Prozesstod wieder aufnehmen; kanonische Video-ID, „Schon gespeichert“; Einstieg per Custom-Tab-Aktion und Teilen (Toast, kein Screen) | Unit-/Robolectric-Tests |
| C2 | CODE-B | Entdecken-Screen, Custom Tab per Intent-Extras (ohne `androidx.browser`), Aktionsknopf „Rezept speichern“, Kachel-Zustände, Debug-Screen „Embed-Spike“ (YouTube/TikTok/Instagram je ein Embed) | Screenshots |
| T1 | TEST | AC 1–6 aus `docs/vision/entscheidungen.md` §4 S7, Roborazzi, APK ≤ 1,6 MB, keine neue Abhängigkeit | grün |
| T2 | Nutzer | Gerätetest 1: Checkliste S4–S7 + Spike (siehe `docs/DEVICE_CHECK.md`) | offen |

**Sprint 7 abgelehnt (Nutzer, 07.12.2026):** „Es muss in der App ohne Anmeldung funktionieren.“ Custom Tab entfällt. Spike (`docs/vision/spike_feed.md`) und Entscheidung (`docs/vision/entscheidung_feed.md`): In-App-**Snack-Feed** aus offiziellen Playern und einer kuratierten Liste deutscher Koch-Creator (`docs/vision/creators_kuration.json`): YouTube über die IFrame-API (Shorts-Playlist `UUSH…` → `getPlaylist()`, ohne Key), TikTok über das öffentliche Creator-Embed (nur Video-IDs, streng begrenzt) + Player `player/v1`; Instagram vorerst nicht im Feed (kein erlaubter Weg zur Videoliste ohne Login), bleibt über Teilen. Sprint 7 (Sofort-Speichern, Teilen mit Toast, lädt/Ohne Rezept) bleibt Basis; ein gemeinsamer Merge nach Gerätetest 1 (Sprints 4–8).

**Sprint 8 (07.12.2026): Snack-Feed.** Akzeptanzkriterien: `docs/vision/entscheidung_feed.md` §5.

| ID | Rolle | Aufgabe | Akzeptanz |
|---|---|---|---|
| D1 | DESIGN | Spec + Mockups Feed (hoch/quer, hell/dunkel, Fehlerkarten, Leiste unter dem Player) | Entscheider gibt frei |
| C1 | CODE-A | Feed-Daten: `assets/creators.json`, YouTube-Playlist über unsichtbaren IFrame-Player, TikTok-Embed-Leser mit Grenzen, Cache, Reihenfolge, Nachladen | Unit-/Robolectric-Tests |
| C2 | CODE-B | Feed-UI: vertikaler Pager mit ≤ 3 WebView-Playern, nur einer spielt, Leiste „Rezept speichern“, Ton, Fehlerkarten; Custom Tab/Entdecken entfernen | Screenshots |
| T1 | TEST | AC 1–10, Gegenproben, Abrufgrenzen | grün |
| T2 | Nutzer | Gerätetest 1 (Sprints 4–8), `docs/DEVICE_CHECK.md` | offen |

**Sprint 8b (07.12.2026): Gerätetest-1-Korrekturen.** Nutzerbefund nach Gerätetest 1: kein Video spielte, die ersten Seiten kamen nur von zwei Creators, Wischen ging nur mit viel Kraft, wenige Videos, „Vergiss Instagram nicht!“. Triage, Bewertung von ab1c1f1 und Entwurf b7493b5, Instagram-Entscheidung und Akzeptanzkriterien: `docs/vision/entscheidung_feed.md` §6 (AC §6.5). Kurz: TikTok spielte nicht, weil `player/v1` mit `autoplay=0` nie bereit meldet (gemessen); YouTube ist ungeklärt (Gerätedaten fehlen → Feed-Log); die Wischgeste hing an der mitrutschenden Seite; die YouTube-Liste kam seriell über einen unsichtbaren Player und der Start veröffentlichte nach zwei Creators. Instagram kommt über **kuratierte Reel-Listen im APK** und das offizielle Reel-Embed (Tipp zum Abspielen) in den Feed. Der Gerätetest 1 lief noch ohne ab1c1f1.

| ID | Rolle | Aufgabe | Dateien (Besitz) | Abhängig von | Akzeptanz |
|---|---|---|---|---|---|
| P1 | PM | Triage, Entscheidungen, Plan | `docs/vision/entscheidung_feed.md` §6, dieser Abschnitt | – | erledigt |
| K1 | PM (Kurator) | Instagram-Reels kuratieren: mindestens 8 Creator aus `docs/vision/creators_kuration.json` (Einschätzung „ja“), je 5–10 Reels, zusammen mindestens 50, nur Reels mit Zutatenliste in der Caption. Jedes Reel im Browser angesehen, in Menschen-Tempo, keine Skripte gegen Profil-Embeds. Start: die 4 gemessenen Reels von @chefkoch (`Dgpzt0RRZ1K`, `DgpG6nzg1m4`, `Dgm6YBlRlGj`, `DgiLEtUhU61`) prüfen. | Instagram-Einträge in `assets/creators.json` (nur Inhalt, Format von C3), `docs/vision/kuration_notizen.md` | C3 | Liste vollständig, je Reel Creator + Datum der Prüfung in den Notizen |
| D1 | DESIGN | Wischgefühl: Schwellen (Startwert 15 % Höhe oder 120 dp/s, mit Richtungsprüfung) bestätigen oder ändern; Geste gilt im ganzen Feed inkl. Leiste; §4.7 „Pager und Wiedergabe“ anpassen | `docs/DESIGN.md` §4.7 | – | Entscheider gibt frei; blockiert C5 nicht |
| D2 | DESIGN | Instagram-Seite: Bühne mit Reel-Embed (helle Karte auf dunkler Bühne, Lage, kein Beschnitt), Hinweis „Tippen zum Abspielen“ **in der Leiste**, Stumm-Knopf bei Instagram (wirkt nicht), Plattformzeile „Instagram · @handle“, Texte „Feed gerade nicht verfügbar“/„Alles gesehen“ mit drei Plattformen, TalkBack; Mockups hoch/quer, hell/dunkel | `docs/DESIGN.md` §4.7, `docs/mockups/` | – | Entscheider gibt frei |
| D3 | DESIGN | Ladezustand mit Poster (Skalierung 9:16, Spinner und „Video lädt…“ ab 1 s auf dem Poster; das Poster ist kein Player, Grundregel bleibt) und **eine** Karte nach 15 s bzw. bei Player-Fehler, deren Text beides abdeckt, mit „Erneut versuchen“ und „Im Original öffnen“ (quer ohne Pille); Mockups | `docs/DESIGN.md` §4.7, `docs/mockups/` | – | Entscheider gibt frei |
| C1 | CODE-A | YouTube-Liste per RSS (Vorlage b7493b5 Teil b, neu umgesetzt): `RssYoutubePlaylistSource`, nur `yt:videoId`, höchstens 4 Abrufe gleichzeitig, Cache 12 h, Fehler → Kanal ruht 24 h; unsichtbaren Player, `playlistHtml` und `release()` entfernen | `FeedWeb.kt`, `FeedSources.kt`, `SnackableApp.kt`, `test/…/feed/*` | – | AC 6.5-4 |
| C2 | CODE-A | Start und Vielfalt (6.4 Nr. 1): alle YouTube-Kanäle und Instagram beim Start, TikTok im Hintergrund mit unveränderten Grenzen, Fensterregel 5 Seiten, Einmischen hinter aktuelle+nächste Seite | `FeedRepository.kt`, `data/Feed.kt`, Tests | C1 (gleicher Agent) | AC 6.5-2, 6.5-3 |
| C3 | CODE-A | Instagram-Daten: `creators.json` `{"platform":"instagram","name","handle","reels":[…]}`, `parseCreators`, `instagramFeedItem` (`url = https://www.instagram.com/reel/<code>/`, `creatorHandle = "@handle"`), Round-Robin über drei Plattformen, kein Netzabruf für Instagram; Startwert die 4 Reels aus K1 | `data/Feed.kt`, `FeedRepository.kt`, `assets/creators.json`, Tests | – | AC 6.5-6 (Datenteil) |
| C4 | CODE-A | Poster: `FeedItem.posterUrl: String? = null`; YouTube `https://i.ytimg.com/vi/<id>/oardefault.jpg`, TikTok `coverUrl` aus dem Embed-JSON, im 24-h-Cache mitgespeichert; sonst bleiben alle Felder außer `id` verworfen | `data/Feed.kt`, `extract/TiktokEmbed.kt`, `FeedSources.kt`, Tests | – | Unit-Tests; Grundlage für C7 |
| C5 | CODE-B | Wischgeste am `VerticalPager` statt an der Bühne (Vorlage b7493b5 Teil a, neu umgesetzt), Schwellen aus D1 als Konstanten; Robolectric-Regressionstest, der auf dem alten Stand rot ist | `ui/FeedScreen.kt`, `test/…/ui/FeedTest.kt` | – | AC 6.5-1 |
| C6 | CODE-B | Instagram in der UI nach D2: Plattformzeile, Tipp-Hinweis, Stumm-Knopf, Texte, TalkBack, Screenshots | `ui/FeedScreen.kt`, `test/…/ui/FeedFlowTest.kt`, `FeedScreenshotTest.kt`, `FeedFakes.kt` | D2 | Screenshots angesehen, AC 6.5-6 (UI-Teil) |
| C7 | CODE-B | Poster im Ladezustand und Karte nach D3 („Erneut versuchen“ = `attempt++`) | `ui/FeedScreen.kt`, UI-Tests | D3, C4 | AC 6.5-8 |
| C8 | CODE-C | Instagram-Player: `instagramPlayerHtml(code)` mit iframe `/reel/<code>/embed/`; Ready = erste postMessage von `https://www.instagram.com` mit `type` `MEASURE`; `play()`/`setMuted()` wirkungslos; `pause()` lädt das Embed neu, aber nur, wenn die Seite vorher aktuell war (`play()` kam) | `ui/FeedPlayer.kt`, neu `test/…/ui/FeedPlayerTest.kt` | – | AC 6.5-6 (Player-Teil), AC §5-3 |
| C9 | CODE-C | Navigation der Hauptseite: Hosts von YouTube, TikTok, Instagram per `ACTION_VIEW` außerhalb öffnen, alles andere verwerfen; Rest von ab1c1f1 bleibt; `READY_TIMEOUT_MS = 15_000` | `ui/FeedPlayer.kt` | – | AC 6.5-7 |
| C10 | CODE-C | Feed-Log: **zuerst** (Welle 0) neue Datei `FeedLog.kt` mit `object FeedLog { fun add(line: String); fun lines(): List<String> }` (Ringpuffer 300, zusätzlich `Log.i`), damit A und C dagegen bauen; dann Player-Ereignisse mit ms (Ladebeginn, Ready, Fehlercode, Timeout) und Tab „Feed-Log“ mit „Log kopieren“ im Embed-Spike. CODE-A verdrahtet in C1 `log = FeedLog::add` und loggt je Quelle Anzahl und Dauer | `FeedLog.kt` (neu), `ui/FeedPlayer.kt`, `src/debug/…/spike/EmbedSpikeActivity.kt` | – | AC 6.5-9 |
| T1 | TEST | Regressionstests je Befund prüfen bzw. ergänzen (AC 6.5-1 bis 9), Gegenproben: je AC mindestens eine absichtlich falsche Variante, die rot wird (u. a. Geste wieder an der Bühne, `autoplay=0`, Instagram-Pause ohne Neuladen, YouTube-Liste seriell) | Tests | C1–C10 | grün |
| T2 | TEST | Chromium-Messung mit den von der App erzeugten Seiten wiederholen (`playerHtml` für TikTok: Ready-Quote über alle 17 Creator; Instagram: Ready-Zeit und Tipp; RSS 17/17) und im Ergebnis berichten | – | C1, C8 | Zahlen im Ergebnis |
| T3 | TEST | DoD: Lint, `verifyRoborazziDebug`, Release-APK ≤ 1 650 000 Byte mit Byte-Effekt, keine neue Abhängigkeit | – | alle | grün |
| T4 | TEST | `docs/DEVICE_CHECK.md` um Abschnitt „Gerätetest 2“ (G1–G9 unten) ergänzen, Debug-APK bauen und ausliefern | `docs/DEVICE_CHECK.md` | T1–T3 | Nutzer hat APK |
| T5 | Nutzer | Gerätetest 2 | – | T4 | offen |

**Parallel ohne Dateiüberschneidung:** Welle 0: C10 legt nur `FeedLog.kt` an (ein kleiner Commit). Welle 1 parallel: CODE-A (C1–C4: Daten- und Quellendateien), CODE-B (C5: nur `ui/FeedScreen.kt` + `FeedTest.kt`), CODE-C (C8–C10: `ui/FeedPlayer.kt`, `FeedLog.kt`, Debug-Spike), DESIGN (D1–D3, nur Doku/Mockups). Welle 2: CODE-B C6 nach D2, C7 nach D3 und C4; K1 nach C3. Welle 3: TEST. Die Schnittstelle `PlayerSurface`/`FeedPlayer` bleibt unverändert; Instagram nutzt das vorhandene `Platform.INSTAGRAM`. DESIGN braucht nur D2 und D3 vor der UI; D1 ist eine Bestätigung.

**Gerätetest 2 (auf dem Gerät erneut zu prüfen, Debug-APK mit Feed-Log):**
- G1 YouTube: Spielt es von selbst mit Ton? Bei 10 Videos: wie viele spielen, wie viele Karten, Ready-Zeiten und Fehlercodes laut Feed-Log.
- G2 TikTok: Spielt es nach dem Wischen mit Ton (wirkt `unMute` ohne Tipp)? Bleiben die Nachbarn stumm? Wie oft kommt die Karte?
- G3 Instagram: Erscheinen Instagram-Seiten? Startet ein Tipp das Reel mit Ton? Stoppt der Ton beim Wegwischen sofort? Nie ein Login-Bildschirm auf der Bühne? Öffnet ein Tipp auf das Profil die Instagram-App oder den Browser? Speichern: Wie viele Reels bekommen ein Rezept?
- G4 Wischen: Blättern ein leichter Wisch über etwa ein Sechstel des Bildschirms und ein kurzer schneller Flick? Auch auf der Leiste? Gehen Tipp (Pause/Play) und das Ziehen der TikTok-Fortschrittsleiste weiter?
- G5 Vielfalt: Wie viele verschiedene Creator unter den ersten 10 Seiten, alle drei Plattformen unter den ersten 6?
- G6 Menge: 3 Minuten wischen: erscheint „Alles gesehen“?
- G7 Laden: Erscheint das Poster sofort? Wie oft steht „Video lädt…“ länger als 3 s?
- G8 „Log kopieren“ im Embed-Spike (Tab „Feed-Log“) und den Text mitschicken.
- G9 Die Punkte 23–33f aus Gerätetest 1, soweit nicht oben enthalten.

**Offen:**
- Instagram-Weg über die WebView mit mehreren echten Reels auf dem Gerät nachmessen (Trefferquote, Dauer); der Live-Lauf `LiveLinksTest` kann ihn nicht prüfen, weil er ohne Android läuft.
- linktr.ee-/Link-Sammlungen als Zwischenschritt zur Rezeptseite auflösen (derzeit bewusst ausgefiltert, siehe Out of Scope).
- Rezepte, die nur im Video gesprochen werden, fehlen ohne YouTube-Untertitel.

## 1. Vision & Zielgruppe

Snackable macht aus Koch-Videos von YouTube Shorts, TikTok und Instagram ein sauberes, gespeichertes Rezept: Link teilen, Rezept prüfen, nachkochen.
**Produktversprechen: „Snackable erfindet nichts – jede Zutat steht so im Original.“** Die App ist KI-unabhängig: kein LLM, kein API-Schlüssel, keine Einstellungen; Daten kommen nur aus Beschreibung/Untertiteln des Videos oder von der verlinkten Rezeptseite des Creators.
Zielgruppe: Hobbyköchinnen und -köche, die Rezepte in Kurzvideos finden und sie später ohne Suchen, Pausieren und Zurückspulen kochen wollen.

Leitlinie "ponytail": kleinste vollständige Lösung, keine Features auf Vorrat, so wenige Abhängigkeiten und Dateien wie möglich.

## 2. MVP User Stories (Given/When/Then)

**US1 – Link einfügen.** Als Nutzer füge ich einen Link ein, um ein Rezept anzulegen.
- Given der Add-Screen, When ich einen YouTube-Shorts-, youtu.be-, TikTok- (inkl. `vm.`/`vt.`) oder Instagram-Reel/Post-Link einfüge und "Rezept holen" tippe, Then sehe ich einen Ladezustand und danach das extrahierte Rezept als Vorschau mit "Speichern".
- Given ein Link, der zu keiner Plattform passt, When ich "Rezept holen" tippe, Then erscheint "Dieser Link wird nicht unterstützt" und es wird nichts geladen.
- Given kein Netz, When ich lade, Then erscheint eine verständliche Fehlermeldung mit "Erneut versuchen".

**US2 – Teilen aus anderen Apps.** Als Nutzer teile ich ein Video aus TikTok/Instagram/YouTube direkt an Snackable.
- Given Snackable ist installiert, When ich im Share-Sheet einer anderen App "Snackable" wähle (`ACTION_SEND`, `text/plain`), Then speichert Snackable den Link sofort (Toast „In Snackable gespeichert“), ich bleibe in der anderen App, und das Rezept lädt im Hintergrund (seit Sprint 7; vorher öffnete sich der Add-Screen). Ohne unterstützten Link: „Kein Video von TikTok, Instagram oder YouTube“, nichts wird gespeichert.
- Given der geteilte Text enthält Link plus Begleittext ("Schau mal https://vm.tiktok.com/xyz"), Then wird nur die erste URL verwendet.

**US3 – Rezept-Extraktion (ohne KI).**
- Given die Beschreibung verlinkt eine Nicht-Social-Webseite („Rezept im Bio/auf meinem Blog“), When die Quelle geladen ist, Then werden bis zu 2 solcher Links geladen; enthält eine Seite schema.org-`Recipe`-JSON-LD, gewinnt sie (exakte Daten des Autors: Zutaten, Schritte, Portionen, Zeit, Bild). Der Social-Link bleibt Quelle, die Webseite wird zusätzlich gespeichert („Rezeptseite öffnen“).
- Sonst erkennt der Offline-Parser das Rezept aus Titel/Beschreibung: Abschnitte, Bullets, nummerierte Zeilen, Mengen vor oder nach dem Namen („Rote Linsen 200 g“, „ca. 3 EL Öl“), bei Fließtext nur, was wörtlich dasteht („Du brauchst nur Bananen, zwei Eier …“, „mit 200 g Mehl“).
- Given die Beschreibung enthält kein Rezept, Then wird ein Rezept mit Titel und leerer Zutaten-/Schrittliste plus Hinweis „Kein Rezept erkannt – bitte bearbeiten“ angezeigt; der Rohtext ist sichtbar.
- Given jedes gespeicherte Rezept, Then ist der vollständige Quelltext (Titel, Beschreibung, ggf. Transkript) im Detail unter "Originaltext" aufklappbar.
- **Original-Stelle:** Jede erkannte Zutat behält die exakte Quellzeile (`sourceLine`). Im Detail blendet „Originalzeilen zeigen“ unter jeder Zutat ihre Originalzeile ein.

**US4 – Instagram blockiert.**
- Given Instagram liefert keine `og:description` (Login-Wall, 429), When ich lade, Then lädt die App den Beitrag einmal unsichtbar wie ein Browser ohne Login (Sprint 3) und liest dort die Beschreibung. Liefert auch das nichts, erscheint „Instagram hat die Beschreibung nicht herausgegeben. Öffne das Original, kopiere die Beschreibung und füge sie hier ein.“ mit „Original öffnen“ (seit Sprint 6 für alle Plattformen), Textfeld und „Einfügen“; nach Einfügen läuft die Extraktion normal weiter (Link bleibt als Quelle gespeichert).

**US5 – Bibliothek.**
- Given gespeicherte Rezepte, When ich die App öffne, Then sehe ich eine Liste (Thumbnail, Titel, Plattform-Label), neueste zuerst, Favoriten-Stern sichtbar.
- When ich im Suchfeld "nudel" tippe, Then sehe ich nur Rezepte, deren Titel oder Zutaten "nudel" enthalten (Groß-/Kleinschreibung egal).
- When ich den Filter "Favoriten" aktiviere, Then sehe ich nur Favoriten.
- Given keine Rezepte, Then erscheint ein leerer Zustand mit Hinweis "Link teilen oder einfügen".

**US6 – Rezeptdetail.**
- Given ein Rezept mit 2 Portionen und "200 g Mehl", When ich auf 4 Portionen stelle, Then zeigt die Zutat "400 g Mehl"; Zutaten ohne Zahlmenge ("Salz") bleiben unverändert.
- When ich eine Zutat antippe, Then wird sie abgehakt (durchgestrichen); der Zustand gilt nur für diesen Screen-Besuch.
- Then sehe ich die nummerierten Schritte, den Quell-Link (öffnet die Original-App/Browser), Favorit-Toggle, "Bearbeiten", "Löschen" (mit Bestätigung) und "Kochen".

**US7 – Kochmodus.**
- When ich "Kochen" tippe, Then sehe ich einen Schritt in großer Schrift, "Schritt 2 von 6", Weiter/Zurück; der Bildschirm bleibt an, solange der Modus offen ist.
- When ich nach dem letzten Schritt „Fertig“ tippe, Then sehe ich „Guten Appetit!“ und kann mit „Foto machen“ (System-Kamera, keine Berechtigung) oder „Aus der Galerie wählen“ ein Foto meines Essens hinterlegen; es ersetzt sofort das Rezeptbild. „Fertig“ ohne Foto bleibt ein Tipp.

**US8 – Bearbeiten.**
- When ich Titel, Portionen, Zutaten (eine pro Zeile) oder Schritte (einer pro Zeile) ändere und speichere, Then sind die Änderungen nach App-Neustart erhalten; Zutatenzeilen werden mit demselben Zeilenparser wie der Offline-Parser in Menge/Einheit/Name zerlegt.

**US9 – Fotos bleiben.**
- Given ein Rezept mit Thumbnail-URL, When ich speichere, Then wird das Bild einmal geladen, als mittiges Quadrat (max. 720 px, WebP q80, ohne Metadaten; bei YouTube Shorts zuerst `oardefault`, das 9:16-Original statt des 16:9-Bilds mit schwarzen Rändern) verkleinert und unter `filesDir/thumbs/<id>.webp` abgelegt; angezeigt wird nur diese Datei (CDN-Links von TikTok/Instagram laufen ab). Alte Rezepte ohne Datei werden beim ersten Anzeigen migriert. Löschen entfernt die Datei.
- When ich im Bearbeiten-Screen „Foto ändern“ tippe, Then öffnet der System-Photo-Picker (`PickVisualMedia`, keine Berechtigung); das Bild ersetzt nach „Speichern“ das Foto.
- Given kein Foto, Then zeigt die App einen ruhigen „Küchenzettel“-Platzhalter (DESIGN 4.3).

**US10 – Rezepttext nachträglich einfügen.** (Sprint 6)
- Given ein gespeichertes Rezept ohne Zutaten und ohne Schritte, When ich im Rezept „Rezepttext einfügen“ tippe, den kopierten Text einfüge und „Rezept erkennen“ tippe, Then sehe ich „Das wird ergänzt“ und nach „Übernehmen“ Zutaten (mit Originalzeilen) und Schritte im Rezept; Titel, Foto, Quelle, Favorit bleiben; der Text steht zusätzlich unter „Originaltext“.
- Given ein Rezept mit Zutaten, aber ohne Schritte, Then werden nur die Schritte übernommen, die Zutaten bleiben unverändert (umgekehrt genauso). Liefert der Text das Fehlende nicht, erscheint „Im Text stehen keine Schritte.“ bzw. „… keine Zutaten.“ und am Rezept ändert sich nichts.
- Given Zutaten und Schritte sind da, Then gibt es den Einstieg nicht. Abbrechen oder Zurück ändert nichts.

## 3. Out of Scope (MVP)

- Spracherkennung/Bilderkennung aus dem Video selbst (Audio-Transkription, OCR von Einblendungen). Wir nutzen nur Titel, Beschreibung und – falls vorhanden – YouTube-Untertitel.
- Login bei Plattformen, private Inhalte, Video-Download/Speicherung.
- Weitere Plattformen (Pinterest, Facebook, Chefkoch). Webseiten nur als Folge-Link aus der Beschreibung (US3), nicht als eigene Quelle.
- Jede Form von KI/LLM-Extraktion (bewusst entfernt: Produktversprechen „erfindet nichts“).
- Konten, Cloud-Sync, Backup/Export/Import, Teilen von Rezepten.
- Einkaufsliste, Wochenplaner, Nährwerte, Einheiten-Umrechnung (Cup → g), Übersetzung.
- Mehrere Fotos, Kategorien/Ordner, Tag-Filter in der UI (Tags werden nur gespeichert/angezeigt), Bewertungen, Kommentare.
- Persistenter Abhak-Status, Timer im Kochmodus, Sprachsteuerung.
- Duplikaterkennung, Tablet-Layout, Widgets.
- Eigener Backend-Server; linktr.ee-artige Link-Sammlungen auflösen.
- DI-Framework, Retrofit/OkHttp, Multi-Modul-Gradle, Repository-/UseCase-Schichten.

## 4. Architektur

> **Nachträgliche Nutzeranforderung (überschreibt den ursprünglichen Plan):** „Die App soll so klein und performant wie möglich sein.“ Deshalb kein Room/KSP, kein kotlinx-serialization, kein Coil, kein navigation-compose. Seit Runde 2 auch keine KI mehr (Claude-Client, API-Key und Einstellungen entfernt).

- Kotlin, Jetpack Compose, Material 3 (feste Palette, siehe DESIGN.md), eine `MainActivity`, Coroutines, **ein** `SnackableViewModel` (AndroidViewModel: Rezeptliste, Add-Flow, Back-Stack).
- **Navigation:** versiegelte `Screen`-Klasse + Back-Stack-Liste im ViewModel, `BackHandler`. Kein navigation-compose.
- **Speicher:** alle Rezepte als eine Datei `filesDir/recipes.json` (platform `org.json`), beim Start einmal auf `Dispatchers.IO` geladen → `StateFlow<List<Recipe>?>` (null = lädt). Jede Änderung schreibt die ganze Datei atomar (Temp-Datei + `rename`) auf IO, per Mutex in Aufrufreihenfolge. Unlesbare Datei wird beiseitegelegt (`recipes.json.broken-…`), nie überschrieben. `shortcut: whole-file rewrite, fine up to a few thousand recipes; move to SQLite beyond that`.
- **Bilder:** eigener Mini-Store (`ui/Thumb.kt`): `LruCache` (1/8 Heap) → `filesDir/thumbs/<id>.webp` (beim Speichern einmal geladen, `inSampleSize`, EXIF-Drehung, mittiges Quadrat auf max. 720 px, WebP q80; alle Fotos erscheinen nur als runde Sticker, mehr wird nicht gebraucht. Alte `.jpg` werden beim ersten Anzeigen umgewandelt) → Netz nur, wenn die Datei fehlt (Migration). Der Pfad ergibt sich aus der Rezept-ID und wird nicht gespeichert. Add-Vorschau: `cacheDir/preview-<hash>.webp`, wird beim Speichern verschoben. „Foto ändern“ schreibt nach `cacheDir/pending.webp`, erst „Speichern“ übernimmt. Kamera-Originale (`cacheDir/camera/`, mehrere MB, mit Standort) werden direkt nach dem Verkleinern gelöscht; beim App-Start räumt `clearPhotoScratch` Vorschauen, Pending und Kamera-Reste weg.
- Abhängigkeiten (komplett): Compose BOM (ui, foundation, material3, ui-tooling-preview; ui-tooling nur debug), activity-compose, lifecycle-viewmodel-compose. Icons aus material-icons-core (seit material3 1.4 nicht mehr transitiv, daher ausdrücklich; nicht mehr gepflegt, Ersatz durch eigene Vektoren wäre der nächste Schritt). Tests: JUnit4, `org.json:json` (JVM-Ersatz für die Android-Stubs), Robolectric, Compose-UI-Test, Roborazzi (Screenshots nach `docs/screenshots/`). Nichts weiter.
- Release: R8 (`isMinifyEnabled`, `isShrinkResources`, `proguard-android-optimize.txt`), ein adaptives Vektor-Icon, nur `INTERNET` und `ACCESS_NETWORK_STATE` (Sprint 8, Feed offline erkennen), `allowBackup="false"`. Release-APK (unsigniert) ≈ 1,62 MB, Budget ≤ 1,65 MB (Sprint 8, `docs/vision/entscheidung_feed.md`; davon ≈ 270 KB Schriften).
- HTTP: `HttpURLConnection` auf `Dispatchers.IO`, Timeouts 15 s, Desktop-Chrome-User-Agent + `Accept-Language: de-DE` für HTML-Seiten. Redirects manuell folgen (max. 5).
- Kein API-Key mehr: ein evtl. aus früheren Builds gespeicherter Schlüssel (`SharedPreferences` „settings“) wird beim Start gelöscht.
- **Trennung für Testbarkeit:** `extract/` und `data/` sind reines Kotlin/JVM (kein `android.*`), Parse-Funktionen nehmen Strings (HTML/JSON) und sind vom Netzwerk getrennt.

### Dateilayout

```
app/src/main/java/app/snackable/
  MainActivity.kt          Share-Intent (ACTION_SEND) lesen, Theme, Screen-Umschaltung, Snackbar
  BrowserMeta.kt           Instagram: Beitrag in unsichtbarer WebView laden, og:description/og:image lesen, Spuren löschen
  SnackableViewModel.kt    Screen/Back-Stack, Add-Flow (fetch -> Rezeptseite/Heuristik -> preview -> save), CRUD, Fotos
  data/Recipe.kt           Platform, Ingredient, Recipe, Source; org.json (de)serialisierung; loadRecipes/saveRecipes; formatAmount, scaled
  extract/Links.kt         firstUrl, detectPlatform, youtubeId, instagramOpenUrl
  extract/Fetch.kt         http, fetchSource; parseYoutubePage, parseCaptionsJson3, parseTiktokPage, parseInstagramMeta, instagramSource, metaTags, stripInstagramPrefix, decodeHtmlEntities
  extract/Heuristic.kt     parseRecipe(source), parseIngredientLine(line), unflatten, cleanTitle, hashtags; Fließtext-Fallback
  extract/JsonLd.kt        recipeFrom(source), recipeLinks(text), parseJsonLdRecipe(html, source, pageUrl), minutes(iso)
  ui/theme/Theme.kt        Farben, Schriften, Formen, Spacing/Sizes/Durations (DESIGN.md §2)
  ui/Kit.kt                gemeinsame Bausteine: Sticker, Wortmarke, BottomButtons, PrimaryButton, Feldfarben, Insets
  ui/Thumb.kt              Foto-Store (siehe „Bilder“)
  ui/LibraryScreen.kt  ui/AddScreen.kt  ui/FillScreen.kt  ui/RecipeScreen.kt (+ RecipeParts.kt)  ui/CookScreen.kt  ui/EditScreen.kt
  ui/StepPages.kt          Kochmodus: Schritt an Satzgrenzen auf Seiten teilen (reines Kotlin, Messung als Funktion übergeben)
app/src/test/java/app/snackable/extract/   Unit-Tests der Parser (+ live/LiveLinksTest, nur von Hand)
app/src/test/java/app/snackable/ui/        Robolectric-Abläufe, Roborazzi-Screenshots, Foto-Mathematik
```

### Datenmodell (eine JSON-Datei)

```kotlin
enum class Platform { YOUTUBE, TIKTOK, INSTAGRAM }
data class Ingredient(val amount: Double?, val unit: String, val name: String,
  val sourceLine: String = "")         // exakte Originalzeile; "" = unbekannt/von Hand
data class Recipe(
  val id: Long = 0, val title: String, val servings: Int?, val totalMinutes: Int?,
  val ingredients: List<Ingredient>, val steps: List<String>, val tags: List<String>,
  val sourceUrl: String, val platform: Platform, val thumbnailUrl: String?,
  val rawText: String,                 // Titel + Beschreibung + Transkript, nie verwerfen
  val favorite: Boolean = false, val createdAt: Long = 0,
  val websiteUrl: String? = null)      // Rezeptseite, falls die Daten von dort (JSON-LD) stammen
data class Source(val platform: Platform, val url: String, val title: String,
  val description: String, val transcript: String?, val thumbnailUrl: String?, val author: String?)
```
Neue Felder sind optional im JSON (alte Dateien laden unverändert). Suche: in-memory auf Titel und Zutatennamen. `amount` als `Double?`, Anzeige mit deutschem Komma und Brüchen („1 ½“).

### Quellen
- **YouTube:** `/shorts/ID`, `youtu.be/ID`, `watch?v=ID` → `https://www.youtube.com/watch?v=ID`. Cookie `CONSENT=YES+1` mitsenden (EU-Consent-Seite). `ytInitialPlayerResponse = {...};` per Klammerzählung (String-/Escape-bewusst) ausschneiden → `videoDetails.title`, `videoDetails.shortDescription`, `videoDetails.thumbnail.thumbnails.last().url`. Transkript: erste `captions...captionTracks[]` (bevorzugt `de`, sonst `en`, sonst erste) → `baseUrl&fmt=json3` → `events[].segs[].utf8` verketten; Fehler hier sind still (Transkript = null).
- **TikTok:** Kurzlinks (`vm.`/`vt.`) per Redirect auflösen, Videoseite laden, JSON aus `<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">` → `__DEFAULT_SCOPE__.webapp.video-detail.itemInfo.itemStruct`: `desc` (= Caption, Zeilenumbrüche fehlen, `unflatten` setzt sie wieder), `video.cover`, `author.nickname`. Die oEmbed-API liefert seit 2026 keine Beschreibung mehr (Sprint 3).
- **Instagram:** `/reel/`, `/reels/`, `/p/` Seite laden, `og:title`, `og:description`, `og:image` lesen, HTML-Entities dekodieren, Präfix `"123 likes, 4 comments - user on Date: "` bzw. deutsches Pendant entfernen und umschließende Anführungszeichen strippen. Fehlt `og:description` → `NeedsManualText` → US4.

### Extraktion
1. **Rezeptseite** („Rezept im Bio“): `recipeLinks` nimmt bis zu 2 URLs aus der Beschreibung, die nicht zu Social/Shop/Link-Sammlungen gehören (YouTube, TikTok, Instagram, Facebook, X, Pinterest, linktr.ee, Amazon …); Zeilen mit „Rezept/recipe/blog“ zuerst. Seite laden, `<script type="application/ld+json">` parsen (Objekt, Array, `@graph`, verschachtelt), erstes `@type: Recipe`: `name`, `recipeIngredient` (je Zeile `parseIngredientLine`, `sourceLine` = Originalstring), `recipeInstructions` (String mit `<br>`, Strings, `HowToStep`, `HowToSection`), `recipeYield` (Zahl/String/Array), `totalTime` bzw. `prepTime + cookTime` (ISO-8601), `image` (String/Array/`ImageObject`). Fehler/kein Recipe → Stufe 2.
2. **Heuristik** (DE + EN): Abschnitte über Überschriften (`Zutaten`, `Ingredients`, `Du brauchst`, `Zubereitung`, `Anleitung`, `Steps`, `Instructions`, `Method`, `Directions`), Zeilen mit Bullet (`-`, `•`, `*`, `▪`, Emoji am Zeilenanfang) oder führender Menge (`200 g`, `2 EL`, `1/2 cup`, `½`, `ca. 3 EL`, `zwei`) → Zutat; Menge nach dem Namen (`Rote Linsen 200 g`, nicht `Mehl Type 405`); nummerierte Zeilen (`1.`, `1)`, `Schritt 1`, `1️⃣`) → Schritt, außer unter „Zutaten“ mit Menge bzw. fortlaufender Zutaten-Nummerierung. Emoji am Namensende werden entfernt. Hashtags → `tags` (ohne `#`). Titel = Plattform-Titel ohne Hashtags/Emojis-Ballast. Portionen aus "für 4 Personen"/"Serves 4"/"4 Portionen".
3. **Fließtext** (nur wenn 2. nichts findet): Satz mit „Du brauchst/ihr braucht/you need“ → aufgezählte Dinge; Mengen-Erwähnungen „200 g Mehl“, „350 ml lauwarmem Wasser“, „2 Eiern“ (ohne Einheit nur großgeschriebene Nomen; „Grad/Min/Std.“ nie); Sätze mit Kochverb → Schritte, aber nur wenn es auch eine Zutat gibt. Quelle jeder Zutat = der Satz.

## 5. Work Breakdown

Reihenfolge: D1 → (C1 ∥ T1) → C2 → C3 → C4 → T2 → C5 → C6 → T3. TEST darf parallel zu CODE Fixtures und Tests gegen die Signaturen aus Abschnitt 4 schreiben.

| ID | Rolle | Aufgabe | Abhängig von |
|----|-------|---------|--------------|
| D1 | DESIGN | Screen-Spec (Text/ASCII-Wireframes) für alle 6 Screens inkl. Lade-, Fehler-, Leer- und Manuell-einfügen-Zustand; alle deutschen UI-Strings in `strings.xml`-Liste; Kochmodus-Typografie (mind. 28 sp); Touch-Targets ≥ 48 dp, contentDescriptions | – |
| C1 | CODE | Gradle-Projekt (Version Catalog), Manifest (INTERNET, Share-Intent-Filter `text/plain`, `allowBackup=false`), Screen-Shell | – |
| T1 | TEST | Fixtures anlegen (Abschnitt 7), Testgerüst JUnit4, Testnamen + erwartete Werte | D1 (Texte), Signaturen |
| C2 | CODE | `extract/Links.kt`, `extract/Heuristic.kt` | C1 |
| C3 | CODE | `extract/Fetch.kt` (Parser + HTTP), `extract/JsonLd.kt` | C2 |
| C4 | CODE | `data/` (Modell, JSON-Datei-Store), ViewModel Add-Flow | C3 |
| T2 | TEST | Unit-Tests für Links, Heuristik, Fetch-Parser, JSON-LD laufen grün; Bugs an CODE | C2, C3, T1 |
| C5 | CODE | UI: Library, Add (inkl. Share-Intent, Manuell-Text), Detail (Skalierer, Abhaken), Kochmodus (`keepScreenOn`), Edit (inkl. „Foto ändern“) | C4, D1 |
| C6 | CODE | YouTube-Transkript (best effort) | C3 |
| T3 | TEST | Manueller Smoke-Test auf Emulator (API 26 + 35) mit je 2 echten öffentlichen Links pro Plattform, Share aus Browser, Ergebnisprotokoll in PR-Beschreibung | C5 |

**Definition of Done (gesamtes MVP)**
- `./gradlew testDebugUnitTest assembleRelease lintDebug` grün (auch in CI); bewusst ignorierte Lint-Checks stehen mit Begründung in `app/lint.xml`.
- Alle Akzeptanzkriterien aus Abschnitt 2 manuell geprüft (T3-Protokoll).
- Keine Abhängigkeit außerhalb der Liste in Abschnitt 4; keine `android.*`-Imports in `extract/`.
- Kein Absturz bei: kein Netz, ungültiger Link, Instagram-Block, leere Beschreibung, Rezeptseite ohne/mit kaputtem JSON-LD.
- Jede neue nicht-triviale Logik (Parser, Skalierung, URL-Erkennung) hat mindestens einen Test.

**Definition of Done (jede sichtbare UI-Änderung)** - seit Retro Sprint 1, siehe `docs/RETRO.md`
- Vor dem Commit: `./gradlew testDebugUnitTest lintDebug assembleRelease verifyRoborazziDebug` grün (Screenshots neu aufgenommen, Abweichungen angesehen und begründet); CI prüft dasselbe und das APK-Budget (seit Retro Sprint 6).
- Auf einem echten Gerät geprüft: hoch und quer (beide Richtungen), Gesten- und 3-Tasten-Navigation, hell und dunkel, mit einem Bild-im-Bild-Fenster im Vordergrund. Nichts liegt unter System-Leisten oder in der Kamera-Aussparung, keine Hauptaktion ist verdeckt.
- Testweise geänderte Geräte-Einstellungen sind zurückgestellt.

## 6. Risiken & Gegenmaßnahmen

| Risiko | Wirkung | Gegenmaßnahme |
|--------|---------|---------------|
| Scraping bricht (YouTube ändert `ytInitialPlayerResponse`, Consent-Seite, Instagram-Markup) | Kein Text | Parser rein & getestet gegen Fixtures → schneller Fix; klare Fehlermeldung + manuelles Einfügen als universeller Fallback (auch für YouTube/TikTok anbieten, nicht nur Instagram) |
| Instagram blockt anonyme Requests (Login-Wall, 429) | Häufig kein Caption | US4 manueller Text; ehrliche Meldung; kein Login-Scraping |
| Plattform-ToS (automatisiertes Abrufen) | Rechtlich/Abmahnung, Store-Ablehnung | Nur nutzerinitiierte Einzelabrufe öffentlicher Inhalte, kein Crawling, kein Video-Download, nur Text + Thumbnail-URL, Quelle/Autor + Link immer sichtbar; private Nutzung, vor Store-Release rechtlich prüfen |
| Heuristik ungenau bei Fließtext-Captions | Leere/lückenhafte Listen | Nur Wörtliches übernehmen (nie raten), Originalzeile je Zutat sichtbar, ehrlicher "Kein Rezept erkannt"-Zustand, Edit; Fixtures decken typische Formate ab |
| Verlinkte Rezeptseite langsam/blockiert | Längeres Laden (max. 2 Seiten × 15 s) | Fehler still → Heuristik; nur Nicht-Social-Links, max. 2 |
| Thumbnail-CDN-Links laufen ab | Leere Bilder in der Bibliothek | Bild beim Speichern lokal ablegen; alte Rezepte beim ersten Anzeigen migrieren |
| Kurzlink-Redirects / Region | Falsche Seite | Manuelles Redirect-Folgen mit Limit, Test mit Fixture-URLs |

## 7. Testplan (TEST implementiert)

Alles JVM-Unit-Tests (`app/src/test`), keine Netzwerkzugriffe, Fixtures in `src/test/resources/fixtures/`.

**LinksTest – URL-Erkennung**
- `https://www.youtube.com/shorts/abc123XYZ_-` → YOUTUBE, id `abc123XYZ_-`; mit `?feature=share` ebenso.
- `https://youtu.be/abc123XYZ_-?si=x` → YOUTUBE; `https://m.youtube.com/watch?v=abc123XYZ_-` → YOUTUBE.
- `https://www.tiktok.com/@koch/video/7312345678901234567` → TIKTOK; `https://vm.tiktok.com/ZMabc/` und `https://vt.tiktok.com/ZSabc/` → TIKTOK.
- `https://www.instagram.com/reel/C1abc/`, `/reels/C1abc/`, `/p/C1abc/?igsh=x` → INSTAGRAM; `https://www.instagram.com/koch_profil/` → null (Profil, kein Post).
- `https://example.com/rezept`, `youtube.com` ohne ID, leerer String → null.
- `firstUrl("Schau mal 😍 https://vm.tiktok.com/ZMabc/ lecker!")` → nur die URL; Text ohne URL → null.

**FetchParseTest – Quellen-Parser**
- `youtube_watch.html` (gekürzte echte Seite mit `ytInitialPlayerResponse`, Beschreibung enthält `}` und `\"` in Strings) → Titel, Beschreibung mit Zeilenumbrüchen, größtes Thumbnail, captionTrack-URL.
- `youtube_captions.json3` → zusammengefügtes Transkript.
- `tiktok_page.html` (Struktur einer echten Videoseite, eigener Text) → Caption, Cover, Creator; fehlendes JSON/gelöschtes Video → Fehler.
- `instagram_reel.html` mit `og:description` = `1,234 likes, 56 comments - koch on May 1, 2026: &quot;Cremige Pasta 🍝 ...&quot;` → Caption ohne Präfix, Entities (`&quot;`, `&amp;`, `&#x1F35D;`, `&#39;`) dekodiert.
- `instagram_login.html` (keine og:description) → `NeedsManualText`.

**HeuristicTest – Rezept-Parser**
- `de_caption_emojis.txt`: deutsche TikTok-Caption mit Emojis und Hashtags, z. B. "🍝 One-Pot-Pasta für 2 Personen\nZutaten:\n▪️250 g Spaghetti\n▪️1 Dose Tomaten\n▪️2 EL Olivenöl\n▪️½ TL Salz\n▪️Basilikum\nZubereitung:\n1️⃣ Alles in einen Topf…\n2️⃣ 10 Min köcheln…\n#pasta #onepot #rezept" → servings 2, 5 Zutaten (`250.0 g Spaghetti`, `1.0 Dose Tomaten`, `2.0 EL Olivenöl`, `0.5 TL Salz`, `null "" Basilikum`), 2 Schritte, tags `[pasta, onepot, rezept]`, keine Hashtags in Schritten.
- `en_caption.txt`: englische Caption, "Serves 4", Mengen `1 1/2 cups flour`, `2 tbsp butter`, `1 egg`, Schritte `1.`/`2)` → korrekte Mengen (1.5) und Einheiten.
- `yt_description_ingredients.txt`: YouTube-Beschreibung mit Intro-Text, Social-Links, "Ingredients:"-Block mit `- `-Bullets, "Instructions:"-Block, Footer mit "Subscribe…" → nur Block-Inhalte als Zutaten/Schritte, Links/Footer ignoriert.
- `no_recipe.txt`: "Bester Tag am Meer 🌊 #vlog #summer" → leere Zutaten/Schritte, tags `[vlog, summer]`, kein Absturz.
- `parseIngredientLine`-Tabelle: `"200g Mehl"`, `"1,5 l Milch"` (Komma-Dezimal), `"2-3 Zehen Knoblauch"` (Bereich → amount 2.0, Rest im Namen erhalten), `"Salz und Pfeffer"`, `"1 ½ cups sugar"`.
- Skalierung: 200 g bei 2→4 Portionen = 400 g; `null`-Menge bleibt `null`; servings `null` → Skalierer deaktiviert.

**JsonLdTest – ohne Netz**
- `website_recipe.html` (`@graph`, `@type`-Array, `HowToSection`/`HowToStep`, `recipeYield`-Array, `PT1H5M`, `ImageObject`, Entities) → alle Felder, `sourceLine` = Originalstring, Social-URL bleibt `sourceUrl`, `websiteUrl` gesetzt.
- `website_recipe_plain.html` (Top-Level-Array, Instructions als String mit `<br>`, prep+cook, Bild-Array); `website_no_recipe.html` (kein Recipe, kaputtes JSON) → `null`.
- `recipeLinks`: Social/Amazon/linktr.ee raus, „Rezept“-Zeile zuerst, max. 2; `minutes` ISO-8601.

**GUI (Robolectric, `ui/FlowsTest.kt`) und Screenshots (Roborazzi → `docs/screenshots/`)** – u. a. keine Einstellungen, Suchfeld ohne Startfokus (auch im Nicht-Touch-Modus), Originalzeilen ein-/ausblenden, „Foto ändern“ startet den Photo-Picker, Thumbnail-Migration und alte JPEGs → mittiges 720-px-Quadrat als WebP, Start räumt Foto-Reste weg, Teilen speichert sofort (`QuickSaveTest`, `QuickSaveRobustnessTest`), Touch-Ziele ≥ 48 dp, Löschen entfernt das Foto.

**RecipeTest:** Mengenformat („1 ½“, „0,4“), Skalierung, `saveRecipes`/`loadRecipes`-Roundtrip (atomar) inkl. `amount = null`, Umlauten, `sourceLine`, `websiteUrl`; altes JSON ohne die neuen Felder lädt.
