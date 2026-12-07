# Entscheidung „Snack-Feed“ (ENTSCHEIDER, 07.12.2026)

Grundlage: Spike 8 (`bericht.md`, Messungen headless), Kuration (`creators.json`, `notizen.md`), `docs/vision/*.md`, Branch `claude/sprint-7-entdecken`. Der Nutzer hat Sprint 7 (Entdecken im Custom Tab) abgelehnt. Gefordert ist ein Feed **in der App, ohne Anmeldung**.

## 1. Weg je Plattform: offizielle Player plus kuratierte Creator-Liste

Der Feed besteht ausschließlich aus **offiziellen Embed-Playern**. Woher die Video-IDs kommen, ist je Plattform unterschiedlich gelöst.

- **YouTube ✔**: Für jeden kuratierten Kanal lädt die App einen unsichtbaren IFrame-Player mit `list=UUSH…`. `getPlaylist()` (dokumentierte Player-API, kein Key) liefert die IDs; die App nimmt höchstens die 30 neuesten pro Kanal. Abgespielt wird im IFrame-Player, geladen per `loadDataWithBaseURL("https://app.snackable", …)`. **Grauzone:** Das Präfix `UUSH` ist nicht dokumentiert, die App liest aber nur eine Playlist über die offizielle API aus. Schlägt UUSH fehl, wird der Kanal 24 h übersprungen. Auf `UU` wird bewusst nicht ausgewichen, weil darin auch Langvideos stecken.
- **TikTok ✔/~**: Pro Creator lädt die App das öffentlich ausgelieferte offizielle Creator-Embed `tiktok.com/embed/@handle` und liest aus `__FRONTITY_CONNECT_STATE__` **nur die Felder `id`**. Abgespielt wird ausschließlich in `player/v1/<id>` mit postMessage-Steuerung. **Begründung für die Erlaubnis:** Das Dokument ist offiziell und ohne Cookie und Login abrufbar, es wird keine Signatur nachgebaut, `playAddr` wird nie benutzt (also kein Download und kein Rehosting), und das Volumen liegt in der Größenordnung eines Nutzers, der ein Creator-Embed ansieht. **Grenzen:**
  - höchstens 1 Abruf pro Creator in 24 h, Ergebnis im Cache (Datei),
  - immer nur ein Abruf gleichzeitig, mindestens 2 s Abstand,
  - App-eigener User-Agent, keine fremde Kennung,
  - kein Retry: Bei 4xx, 429, Captcha oder fehlendem Feld ruht TikTok für 24 h,
  - `desc`, Zahlen und `playAddr` werden verworfen; das Rezept kommt wie bisher über den Speicherweg.
  
  Bricht die Struktur, verschwinden die TikTok-Einträge still aus dem Feed. YouTube läuft weiter, und das Debug-Log notiert den Ausfall. Restrisiko: TikTok-Terms („automated extraction“) und Developer Terms III.3(p). Das wird vor einem Store-Release rechtlich geprüft.
- **Instagram ✘ im Feed (vorerst)**: Für eine ID-Liste ohne Login gibt es keinen tragfähigen Weg:
  - Das Profil-Embed ist undokumentiert und client-gerendert. Die Shortcodes ließen sich nur durch DOM-Auslesen bekommen, und Instagram verbietet ausdrücklich „collecting information in an automated way“.
  - Ein Tipp im Profil-Embed führt auf `/accounts/login`.
  - Instagram drosselt mit 429.
  - Die Creator-Liste ist ungeprüft.
  
  Instagram bleibt über **Teilen → Sofort speichern** angebunden. Der Gerätetest misst im Debug-Spike, ob das Profil-Embed auf einer Privat-IP Reels inline abspielt. Erst danach wird neu entschieden.

**Verworfen:**
- **(a) Eingebettete WebView der Mobil-Websites.** TikTok und Instagram scheitern messbar (kein Wischen, Login-Wände, keine Essensinhalte, unzuverlässige URL). YouTube ginge technisch, aber der Feed liefe nach dem ersten Short über den Algorithmus und hätte keinen Essensbezug mehr. Dazu kommen das Play-Policy-Risiko „WebView fremder Seiten“ und Login-Hinweise.
- **(b) TikTok-Creator-Karussell nur anzeigen.** Dann wäre „Rezept speichern“ nicht möglich.
- **(c) Data-API-Key.** Siehe S9 im Backlog.
- **(d) Feed nur aus gespeicherten Videos.** Das erfüllt nicht „Entdecken“.

**Fetch.kt** (Watch-Seite für die YouTube-Beschreibung) bleibt unverändert. Der Abruf läuft nur einmal pro bewusstem Speichern. Die Rechtsprüfung vor dem Store-Release bleibt Pflicht (RETRO bzw. PROJECT). **Google Play:** Die offiziellen Player sind keine „WebView-App fremder Seiten“, und der Kernwert liegt im eigenen Teil (Rezept speichern und Kochmodus). Das Restrisiko aus YouTube III.I.1 („browse experience“) ist benannt.

## 2. Feed-Form

- **Ein gemischter vertikaler Feed**: ein Video pro Bildschirm (Pager), darunter eine Leiste mit Creator, Plattform, **„Rezept speichern“** (wird zu „Gespeichert“ bzw. „Schon gespeichert“), „Im Original öffnen“ und Stumm-Schalter. Über dem Player liegt nichts. Verworfen: Tabs je Plattform, weil sie vom Wischen wie in den Apps abweichen, Instagram fehlt und zwei halbleere Listen entstehen.
- **Reihenfolge:**
  - Pro Creator gilt „neueste zuerst“.
  - Die Creator kommen im Round-Robin in einer pro Tag gemischten Reihenfolge, YouTube und TikTok im Wechsel, nie zweimal derselbe Creator hintereinander.
  - Schon gespeicherte Videos (kanonischer Schlüssel) werden ausgelassen.
  - Gesehene IDs (lokal, höchstens 2 000) rücken beim nächsten Öffnen ans Ende.
- **Nachladen:** Beim Start werden die Quellen von 3 YouTube- und 3 TikTok-Creatorn geladen. Liegen weniger als 5 ungesehene Einträge vor dem aktuellen, folgt der nächste Creator. Die Caches gelten für YouTube 12 h und für TikTok 24 h.
- **Player:** höchstens 3 WebViews (voriger, aktueller, nächster Eintrag). Nur der Eintrag, der zu mehr als 50 % sichtbar ist, spielt. Beim Verlassen des Screens oder der App pausiert die Wiedergabe, es gibt keine Hintergrund-Wiedergabe.
- **Ton:** an, wie in den Original-Apps (Entscheidung 5). Der Stumm-Schalter gilt für die ganze Sitzung.
- **Fehler:**
  - Player-Fehler (101, 150, 153 bzw. `onPlayerError`): Statt des Players erscheint die Karte „Video nicht verfügbar“ mit „Im Original öffnen“, Wischen geht weiter.
  - Offline: „Keine Verbindung“ mit „Erneut versuchen“, die Bibliothek bleibt nutzbar.
  - Alle Quellen ausgefallen: „Feed gerade nicht verfügbar“ mit dem Hinweis auf das Teilen-Menü.

## 3. Was aus Sprint 7 wird

**Bleibt:**
- `RecipeStore.quickSave` (sofort, dauerhaft, Doppelt-Schutz, kanonische ID)
- `QuickSave.kt` (Teilen mit Toast)
- die Kachel-Zustände „lädt“ und „Ohne Rezept“
- `startLoad`/`finish` samt Robustheitstests

Der Feed ruft für YouTube `quickSave("https://www.youtube.com/shorts/$id")` und für TikTok `quickSave("https://www.tiktok.com/@$handle/video/$id")` auf.

**Entfällt:**
- `CustomTab.kt`, `Discover.kt`, `ui/DiscoverScreen.kt`, `DiscoverUrlTest`, `DiscoverTest`, die Discover-Screenshots und `ic_explore`
- der Einstieg „Entdecken“, der zu „Snack-Feed“ wird
- die Punkte E14–17 und E22 in `DEVICE_CHECK.md`

**Debug-Spike:** Die Tabs YouTube und TikTok werden entfernt, weil der Feed sie ersetzt. Der Tab Instagram bleibt und bekommt zusätzlich das Profil-Embed (`/chefkoch/embed/`) als Messpunkt.

**Branch:** Der Feed wird auf `claude/sprint-7-entdecken` weitergebaut. Danach folgt **ein gemeinsamer Merge nach dem Gerätetest 1** (S4–S8). Sprint 7 ging nie nach main. Ein getrennter Merge hätte den abgelehnten Custom Tab ausgeliefert.

## 4. Kuratierte Liste

`assets/creators.json` im APK, Felder nur `platform`, `name`, `handle` bzw. `channelId` und `playlist`. Aktualisiert wird per App-Update, ein Backend gibt es nicht.

- **YouTube: 17 Creator**, alle mit „ja“ und aktiv. Fitnesskoch Tim fällt weg (1 Short in 30 Tagen).
- **TikTok: 17 Creator**, alle mit „ja“.
- **Instagram: 0 Creator**, weil die Liste ungeprüft ist und es keinen ID-Weg gibt.

Creator mit „teils“ kommen nicht in den Start-Feed, damit nicht jedes zweite Speichern „Ohne Rezept“ ergibt. Sie bleiben in `notizen.md` als Reserve.

## 5. Akzeptanzkriterien Sprint „Snack-Feed“

1. Given die Bibliothek, When ich „Snack-Feed“ tippe, Then sehe ich ohne Anmeldung ein Video pro Bildschirmhöhe, vertikal wischbar, gemischt aus YouTube und TikTok, nie zweimal derselbe Creator hintereinander.
2. Given ein Video im Feed, When ich „Rezept speichern“ tippe, Then ist es sofort gespeichert (Toast „In Snackable gespeichert“, die Leiste zeigt „Gespeichert“), und der Feed bleibt am selben Video. Ein zweiter Tipp ergibt „Schon gespeichert“.
3. Given ich wische, Then spielt nur das Video, das zu mehr als 50 % sichtbar ist. Es gibt höchstens 3 WebViews und höchstens einen spielenden Player (Test über die Steuer-Aufrufe).
4. Given ich verlasse den Feed oder die App, Then pausiert die Wiedergabe. Bei der Rückkehr steht der Feed am selben Video.
5. Given der Stumm-Schalter ist an, Then bleiben alle folgenden Videos der Sitzung stumm.
6. Given ein Player meldet einen Fehler, Then erscheint „Video nicht verfügbar“ mit „Im Original öffnen“, und Wischen geht weiter.
7. Given die TikTok-Embed-Seite liefert 4xx, 429 oder kein `__FRONTITY_CONNECT_STATE__`, Then fehlen TikTok-Einträge, YouTube läuft weiter, und für 24 h folgt kein weiterer TikTok-Abruf (Test mit Fake-HTTP, Zählung der Abrufe). Given der Cache ist jünger als 24 h, Then gibt es keinen Abruf.
8. Given offline, Then erscheint „Keine Verbindung“ mit „Erneut versuchen“, und es gibt keinen Absturz und keine leere schwarze Seite.
9. Given ein Video ist schon gespeichert, Then erscheint es nicht im Feed.
10. DoD: Tests, Lint, `verifyRoborazziDebug` grün, APK ≤ 1 650 000 Byte (Sprint 8 angehoben, s. APK-Budget Sprint 8), keine neue Abhängigkeit, Custom-Tab- und Discover-Code entfernt.

**Gerätetest (zwingend, in der Cloud nicht prüfbar):**
- YouTube-Wiedergabe im IFrame mit Ton und Autoplay (Fehler 150 oder 153?), `getPlaylist` mit UUSH auf einer Privat-IP, Ruckeln beim Wischen
- TikTok `player/v1` mit Ton, Pause beim Wischen, Domain-Limits nach ca. 50 Videos, App-Banner
- Speichern bei beiden Plattformen inklusive Rezepterkennung, Quote „Ohne Rezept“
- Pause bei App-Wechsel und Bildschirm aus, Akku und Wärme nach 10 Minuten, hoch und quer
- Debug-Spike Instagram: Spielt das Profil-Embed inline ohne Login?
- bisherige Punkte S4–S7 ohne E14–17 und E22

### APK-Budget Sprint 8

**Entscheidung (PM, unabhängig):** Das Budget für die Release-APK wird auf **≤ 1 650 000 Byte** angehoben (CI: `.github/workflows/ci.yml` Zeilen 55/56, `docs/PROJECT.md`, AC 10 oben entsprechend). Option (b) entfällt, Option (a) gilt.

**Begründung:**
- Der Feed ist die Kernvision des Nutzers. Ihn zu beschneiden, um 22 KB zu sparen, wäre der falsche Tausch. Die Kürzungen (Farbanimation, Custom Actions, VelocityTracker) brächten nur wenige KB und kosten Bedienqualität.
- Die Mehrkosten sind unvermeidbar: `AndroidView` zieht viewinterop, Pointer-Interop, Accessibility-Delegate und Pooling-Container nach (ca. 30–40 KB). Ohne WebView-Player gibt es keinen Feed. R8-Optionen bringen laut Dex-Vergleich nichts.
- „Ponytail“ bleibt gewahrt: keine neue Abhängigkeit, Custom Tab und Entdecken sind schon entfernt. Es wird die Grenze verschoben, nicht der Code aufgebläht.
- Die Grenze bleibt hart (kein „ca.“), nur die Zahl ändert sich. Das Budget wurde schon einmal aus gutem Grund angehoben (Sprint 6, vom Nutzer entschieden); dies ist die zweite, begründete Anhebung.

**Zahlen:** Ist-Stand mit Feed-UI 1 622 226 Byte. Neues Budget 1 650 000 Byte. Luft für Sprint 9: **27 774 Byte** (ca. 27 KB, gut 1,7 %).

**Auflage für Sprint 9:** Die Luft ist knapp. Jede Funktion mit nennenswertem Dex-Zuwachs muss ihren Byte-Effekt im Ergebnis nennen. Wird die Luft aufgebraucht, wird zuerst gekürzt (ungenutzter Code, Schriftschnitte) und erst dann eine Anhebung vorgeschlagen. Eine Anhebung bleibt Nutzerentscheidung, sofern sie nicht wieder durch eine Kernfunktion erzwungen wird.

## 6. Gerätetest 1 – Triage und Entscheidungen Sprint 8b (PM, 07.12.2026)

**Nutzerbefund** (Bildschirmvideo 25 s): (1) Kein Video spielte. YouTube-Seiten zeigten nur „Video lädt…“ (je 1–3 s angesehen), TikTok „Video lädt…“, einmal nach ~2 s „Video nicht verfügbar“. Speichern ging (4 Rezepte, teils mit Bild). (2) Die ersten ~12 Seiten kamen nur von Fitnesskoch Tim (TikTok) und Staupitopia Zuckerfrei (YouTube) im Wechsel. (3) „Beim Wischen nach oben muss ich sehr dolle wischen und es waren nur wenige Videos.“ (4) „Vergiss Instagram nicht!“ Damit ist „Instagram ✘ im Feed (vorerst)“ aus §1 und §4 **vom Nutzer verworfen**.

Messungen PM (headless Chromium/Playwright mit WebView-UA, Seite unter `https://app.snackable.debug/` wie `loadDataWithBaseURL`; curl). Vorbehalt wie im Spike: YouTube-Wiedergabe ist hier wegen der IP-Sperre nicht prüfbar (Fehler 150).

### 6.1 Triage

| # | Befund | Ursache (Beleg) | Sicherheit |
|---|---|---|---|
| 1a | TikTok bleibt bei „Video lädt…“ | `player/v1` mit `autoplay=0` sendet **nie** `onPlayerReady` (gemessen: 0 Ereignisse in 8 s). Mit `autoplay=1&muted=1`: Ready nach 1,7 s einzeln, 2,4–6,9 s bei 6 gleichzeitigen Playern; **80 von 81** Videos aus 7 Creator-Embeds ready. Die Seite wartet auf Ready und zeigt bis dahin den Ladezustand. | gemessen |
| 1b | Ein TikTok „Video nicht verfügbar“ nach ~2 s | `onPlayerError` `{"errorCode":1001,"errorType":"INVALID_VIDEO"}` nach 1,7 s, auch mit `autoplay=0` (1 von 81, @einfachmaleneblog). Im Embed-JSON nicht vorher erkennbar (gleiche Felder wie spielbare Videos). Die Fehlerkarte ist das richtige Verhalten. | gemessen |
| 1c | YouTube bleibt bei „Video lädt…“ | **Nicht belegbar.** In Chromium kommt `onReady` nach 1,1–1,5 s (dann Fehler 150 wegen IP-Sperre, also keine Endlos-Ladung). Wahrscheinlich: auf dem Gerät langsamer als die 1–3 s, die der Nutzer blieb, weil gleichzeitig 3 Feed-WebViews und der unsichtbare Playlist-Player (seriell, bis 10 s je Kanal) laden. Ein Player-Fehler (150/153) hätte die Fehlerkarte gezeigt, nicht „Video lädt…“. Es fehlt jede Gerätemessung (Ready-Zeit, Fehlercode) → **Diagnose-Log im Debug-Build ist Pflicht** (C10). | Hypothese |
| 2 | Erste ~12 Seiten nur zwei Creator | `start()` veröffentlicht nach dem **ersten** Creator je Plattform; die Liste wächst nur hinten. Die übrigen Start-Creator kamen über den seriellen unsichtbaren YouTube-Player erst Sekunden später und landeten **hinter** ~40 Videos der ersten beiden (30 YouTube + 10 TikTok im Wechsel). | Code-Analyse, sicher |
| 3a | „Sehr dolle wischen“ | `pagerDragOnStage` hängt per `pointerInput` an der Bühne, die beim Wischen mitrutscht. Compose misst `positionChange()` in lokalen Koordinaten: Hat die Seite sich nach dem letzten Ereignis um die Fingerstrecke verschoben, ist das nächste lokale Delta ≈ 0. Die Seite folgt dem Finger nur etwa zur Hälfte, und der `VelocityTracker` sieht eine viel zu kleine Geschwindigkeit. Geblättert wird dann praktisch nur über `currentPage` (> 50 % Strecke). | Code-Analyse, sicher |
| 3b | „Nur wenige Videos“ | Mehrere Ursachen zusammen: (i) 3a, in 25 s schafft man wenige Seiten; (ii) 2, wenig Abwechslung; (iii) die YouTube-Liste kommt aus einem unsichtbaren, nicht angehängten WebView-Player, seriell mit 10 s Timeout je Kanal und `MAX_MISSES = 4`. Auf dem Gerät vermutlich langsam oder abgebrochen. RSS (gemessen: alle 17 Kanäle je 15 IDs in 0,08–0,61 s) ersetzt diesen Weg. | (i)/(ii) sicher, (iii) Hypothese |
| 4 | Instagram fehlt | Bewusste Entscheidung §1, vom Nutzer verworfen. Neuer Weg siehe 6.3. | – |

### 6.2 Bewertung Commit ab1c1f1 (Koordinator, allein) und Entwurf b7493b5

| Teil von ab1c1f1 | Entscheidung | Begründung |
|---|---|---|
| TikTok `autoplay=1&muted=1` | **behalten** | Einziger gemessener Weg zu `onPlayerReady`. Nachbarseiten laufen bis Ready stumm an und werden beim Ready pausiert (`apply()`); kein Ton, kurze Last. Gerätetest prüft, ob `unMute` ohne Geste wirkt. |
| `shouldOverrideUrlLoading` = nur Hauptseite blocken | **behalten, erweitern (C9)** | Harmlos. Die Begründung im Commit trifft aber vermutlich nicht zu: Android ruft die Methode für https-iframes gar nicht auf, der alte Code blockte die Player also nicht. Neu: Navigationen der Hauptseite (Links in Embeds mit `target=_blank`, „Watch on TikTok“, YouTube-Logo, Instagram-Profil) öffnen das Original außerhalb, statt still zu verschwinden. |
| Referer = `https://<packageName>` | **behalten** | Entspricht der YouTube-Vorgabe für WebViews (App-ID als Referer). Debug sendet `app.snackable.debug`, Release `app.snackable`. |
| Drittanbieter-Cookies an | **behalten** | Die Player sind Drittanbieter-iframes; ohne Cookies steigt das Risiko von Bot-Prüfungen im Player. Auflage: im Datenschutzhinweis vor dem Store-Release nennen (YouTube, TikTok, Instagram setzen Cookies in ihren Playern). |
| 25-s-Ready-Timeout → Fehlerkarte | **ändern: 15 s** | Gemessen ist Ready nach 1–4 s (Instagram-Embed 1,2–1,9 s). 25 s Ladezustand wirkt wie „geht nicht“. Text der Karte deckt künftig auch „lädt nicht“ ab (D3). |
| Startstapel hinter aktuelle+nächste Seite mischen | **behalten als Mechanismus**, Regel ersetzt durch C2 | Richtig gedacht, kam aber zu spät, weil die YouTube-Quelle seriell langsam war. Mit RSS liegen alle YouTube-Kanäle schon beim ersten Anzeigen vor. |

**Entwurf b7493b5** (nicht freigegeben, Solo):
- (a) Geste am `VerticalPager` statt an der Seite: **übernehmen** (C5). Die Diagnose 3a stimmt. Schwellen 15 % Strecke oder 120 dp/s mit Richtungsprüfung als Startwert; DESIGN bestätigt sie (D1), der Gerätetest misst. Die Geste gilt damit auch auf der Leiste; Taps bleiben dort unberührt, weil erst nach Touch-Slop konsumiert wird.
- (b) YouTube-Liste per RSS `youtube.com/feeds/videos.xml?playlist_id=UUSH…`: **übernehmen** (C1). Gemessen: 17/17 Kanäle HTTP 200, je 15 `yt:videoId`, 0,08–0,61 s, ohne Key, ohne Cookie. Der unsichtbare Player entfällt samt `release()`. Nachteil: 15 statt bis zu 30 IDs je Kanal, also 255 YouTube-Videos statt bis zu 510; das reicht. **Bewertung:** öffentlicher Feed für Feed-Reader, kein Key, 17 Abrufe je 12 h und Gerät; `UUSH` bleibt undokumentiert (wie bisher, ~). Gelesen wird nur `yt:videoId`; Titel und Beschreibung werden verworfen.
- Die Doku-Änderungen des Entwurfs werden **nicht** übernommen; maßgeblich ist dieser Abschnitt.

Beide Teile werden **vom Team neu umgesetzt** (CODE-A, CODE-B, mit Tests von TEST), nicht per Cherry-Pick. Der Entwurf dient als Vorlage.

### 6.3 Instagram im Feed: Entscheidung

**Messungen (07.12.2026):**

| Weg | Gemessen | Bewertung |
|---|---|---|
| Reel-Embed `instagram.com/reel/<code>/embed/` als iframe in unserer Seite | 4/4 Reels von @chefkoch: lädt ohne Login und ohne Login-Hinweis, sendet `LOADING` und `MEASURE` (Höhe 1433–1965) per postMessage nach **1,2–1,9 s**. Kein Autoplay, auch nicht mit `?autoplay=1` und erlaubter Autoplay-Policy. **Ein Tipp spielt mit Ton** (nach 3 s: `paused=false`, `t≈2,7 s`, `muted=false`). Keine Steuer-API (kein Pause, kein Mute von außen). Alle Links im Embed haben `target=_blank` (Profil, Story, Reel). | **✔ Abspielen**, Tipp nötig |
| `/embed/captioned/` | wie oben, zusätzlich die volle Caption, Seite höher (bis 1965) | nicht nötig; ohne Caption passt mehr Video auf die Bühne |
| oEmbed ohne Token `graph.facebook.com/v22.0/instagram_oembed?url=…` | HTTP 200 in 0,38 s, liefert Blockquote | ✔, wird aber nicht gebraucht: die Embed-URL folgt direkt aus dem Shortcode |
| Profil-Embed `instagram.com/<handle>/embed/` per HTTP (curl, auch mit WebView-UA) | 0 von 6 Creators: Fehlerseite (`httpErrorPage`), keine Shortcodes | ✘ ohne Browser |
| Profil-Embed im Browser (Chromium) | Das Server-HTML enthält `contextJSON.graphql_media`: **6 neueste Beiträge**, davon 4 Reels (`GraphVideo`, `shortcode`, `is_video`). Kacheln führen nicht in den Feed, ein Tipp führte im Spike auf `/accounts/login`. | ~/✘, siehe unten |
| Website `instagram.com/reels/` | Spike: spielt, aber kein Essensbezug, URL unzuverlässig, Login-Modals | ✘ |

**Woher kommen Reel-IDs?** Es gibt ohne Login keinen dokumentierten Weg, die Reels eines Creators aufzulisten. Zwei Wege wurden abgewogen:
- **(A) Profil-Embed zur Laufzeit auslesen** (Analogie zu TikTok): Nur mit unsichtbarer WebView, die das Server-HTML lädt und das eingebettete JSON liest; per HTTP kommt nur die Fehlerseite, und Browser-Header nachzuahmen, um das zu umgehen, kommt nicht in Frage. Ergebnis nur 4 Reels je Creator. Instagram verbietet ausdrücklich „collecting information in an automated way without our express permission“, Meta setzt das aktiv durch. Gegenüber TikTok ist das Risiko höher und der Ertrag kleiner. **Verworfen für 8b**, Option nach der Rechtsprüfung vor dem Store-Release (Hinweis für die Prüfung: Meta v. Bright Data, N.D. Cal. 2024, zur Reichweite der Meta-Terms bei Abrufen ohne Login).
- **(B) Kuratierte Reel-Liste im APK** ✔ **Entscheidung.** `assets/creators.json` bekommt Instagram-Creator mit einer Liste von Reel-Shortcodes. Die Liste wird **von Menschen kuratiert** (K1): Reel im Browser ansehen, Rezept in der Caption prüfen, Shortcode eintragen. Die App ruft **keine** Liste ab; sie lädt nur das offizielle Embed der höchstens 3 nahen Seiten. Aktualisiert wird per App-Update. Kochrezepte veralten nicht, das Fehlen neuer Reels ist daher vertretbar. **K1-Format (umgesetzt in 2754980):** Ein Instagram-Eintrag in `creators.json` lautet `{"platform":"instagram","name":"Anzeigename","handle":"chefkoch","reels":["Dgpzt0RRZ1K", …]}`. Der Handle steht ohne @, `reels` sind die Shortcodes aus `instagram.com/reel/<code>/`, neueste zuerst. Die Liste wird von Hand gepflegt. Ungültige Codes, Duplikate und Einträge ohne Reels ignoriert die App. Stand K1: 8 Creator, 50 Reels, Quellen und Ausschlüsse in `kuration_notizen.md`.

**Begründung:** Das ist der dokumentierte Zweck von Instagram-Embeds (öffentliche Beiträge einbetten, „front-end view“). Es gibt kein Scraping durch die App, keinen Login, kein Overlay. Instagram ist damit **sofort** im Feed, wie vom Nutzer gefordert, ohne neues Rechtsrisiko. Vorteil gegenüber (A): mehr Reels je Creator (nicht nur die 6 neuesten Beiträge) und nur solche mit Rezept in der Caption (weniger „Ohne Rezept“).

**Regeln für Instagram im Feed:**
- Abspielen nur im offiziellen Embed `https://www.instagram.com/reel/<code>/embed/` (ohne Caption) als iframe, gleiche Seitenhülle wie YouTube/TikTok (`loadDataWithBaseURL(embedBase)`).
- **Bereit** = erste postMessage von `https://www.instagram.com` mit `type` `MEASURE` (Fallback 15-s-Timeout → Karte).
- **Kein Autoplay**, kein simulierter Tipp, kein Zugriff in das Instagram-Frame. Der Nutzer startet mit einem Tipp (DESIGN zeigt den Hinweis in der Leiste, nicht über dem Player).
- **Pause = Neuladen:** Es gibt keine Steuer-API. Verlässt eine Instagram-Seite den Status „aktuell“, nachdem sie aktuell war, lädt die App das Embed neu. So läuft nie Ton weiter (Entscheidung §2 „nur einer spielt“ bleibt wahr). Nachbarseiten, die nie aktuell waren, werden nicht neu geladen.
- **Stumm-Schalter** wirkt bei Instagram nicht (keine API); DESIGN legt die Darstellung fest (D2).
- **Speichern:** `quickSave("https://www.instagram.com/reel/<code>/")`, kanonischer Schlüssel `instagram:<code>` (vorhanden). Das Rezept kommt wie beim Teilen über den bisherigen Instagram-Weg; Caption-Daten aus Embed oder oEmbed gehen **nie** in den Parser.
- **Links im Embed** (`target=_blank`) öffnen das Original außerhalb (C9).
- **Reihenfolge:** Round-Robin über alle drei Plattformen (YouTube, TikTok, Instagram), sonst gelten §2 und 6.4.
- Embeds, die der Creator abgeschaltet hat oder die gelöscht sind, enden in der Fehlerkarte; die Kuration entfernt sie beim nächsten Update.

### 6.4 Weitere Entscheidungen Sprint 8b

1. **Startmenge und Vielfalt:** Beim Start lädt die App die RSS-Feeds **aller** YouTube-Kanäle (höchstens 4 gleichzeitig, 12-h-Cache), die Instagram-Liste kommt aus dem APK, TikTok folgt wie bisher Creator für Creator im Hintergrund (Grenzen aus §1 unverändert: 1 Abruf je Creator in 24 h, 2 s Abstand, kein Retry). Das erste Video erscheint, sobald YouTube oder Instagram etwas hat. **Regel:** Unter 5 aufeinanderfolgenden Seiten kommt kein Creator zweimal vor, sobald mindestens 5 Creator Videos geliefert haben; die ersten 6 Seiten enthalten jede Plattform, die Videos hat. Neue TikTok-Creator werden hinter die aktuelle und nächste Seite eingemischt (Mechanismus aus ab1c1f1).
2. **Poster statt leerer Bühne:** Bis der Player bereit ist, zeigt die Bühne das Vorschaubild des Videos (Entscheidung zu `DEVICE_CHECK` 32: ja). YouTube: `https://i.ytimg.com/vi/<id>/oardefault.jpg` (9:16, wie US9), ohne Extra-Abruf in der Liste. TikTok: `coverUrl` aus demselben Creator-Embed, das ohnehin geladen wird (Ablauf gemessen ~47 h, Cache 24 h). Das erweitert §1 („nur `id`“) um genau dieses Feld, nur zur Anzeige im Ladezustand, nie gespeichert als Rezeptbild, kein Download des Videos. Instagram: kein Poster, das Embed zeigt nach 1–2 s sein eigenes Standbild.
3. **Ready-Timeout 15 s** (statt 25 s), danach eine Karte, die „nicht verfügbar“ und „lädt gerade nicht“ abdeckt, mit „Erneut versuchen“ (D3). Kein automatisches Überspringen: Der Nutzer soll sehen, dass ein Video fehlt (1 von 81 bei TikTok).
4. **Diagnose im Debug-Build:** Feed-Log (Ringpuffer 300 Zeilen): je Quelle Anzahl IDs und Dauer, je Seite Plattform, ID, Ladebeginn, Ready in ms oder Fehlercode/Timeout. Im Embed-Spike als Tab „Feed-Log“ mit „Log kopieren“. Im Release nur `Log.i`, keine UI. Grund: Befund 1c ist ohne Gerätedaten nicht zu klären.
5. **Texte:** Wo bisher „YouTube und TikTok“ steht (Feed nicht verfügbar), stehen jetzt alle drei Plattformen. Die Plattformzeile heißt „Instagram · @handle“.
6. **Kuration:** Fitnesskoch Tim bleibt bei TikTok (Embed liefert 10 Videos); dass er im Befund so oft kam, lag an der Startlogik (Befund 2), nicht an der Liste. Keine Änderung an den YouTube- und TikTok-Listen in 8b.

### 6.5 Akzeptanzkriterien Sprint 8b (ergänzen §5, ersetzen dort „YouTube und TikTok“ durch alle drei Plattformen)

1. **Wischen:** Given eine Video-Seite, When ich auf dem Video oder der Leiste senkrecht über mindestens 15 % der Feed-Höhe wische oder schneller als 120 dp/s in eine Richtung flicke, Then blättert genau eine Seite in diese Richtung. When ich langsam weniger als 15 % wische und loslasse, Then springt die Seite zurück. Taps und waagerechte Gesten (TikTok-Seek) erreichen weiter den Player. (Robolectric: Wisch 20 % langsam und Flick 10 % schnell blättern, 10 % langsam nicht; der Test ist auf dem Stand vor 8b rot.)
2. **Menge:** Given online und leerer Cache, When der Feed startet, Then enthält er nach dem Laden der YouTube-Feeds Videos aller 17 YouTube-Kanäle (je höchstens 15) und aller kuratierten Instagram-Creator; TikTok-Creator kommen im Hintergrund dazu, mit unveränderten Abrufgrenzen (Test mit Fake-HTTP zählt Abrufe und Abstände).
3. **Vielfalt:** Given mindestens 5 Creator haben Videos geliefert, Then kommt in keinem Fenster aus 5 aufeinanderfolgenden Seiten ein Creator doppelt vor, und unter den ersten 6 Seiten ist jede Plattform mit Videos vertreten.
4. **YouTube-Liste:** Given die RSS-Antwort eines Kanals, Then liest die App nur `yt:videoId` (11 Zeichen, neueste zuerst); es gibt keinen unsichtbaren Player mehr. Given HTTP-Fehler, Timeout oder 0 IDs, Then ruht der Kanal 24 h, die anderen laufen weiter. Given der Cache ist jünger als 12 h, Then gibt es keinen Abruf.
5. **TikTok spielt:** Given eine TikTok-Seite wird aktuell, Then lädt `player/v1` mit `autoplay=1&muted=1`; beim Ready gelten Ton (Sitzung) und Play für die aktuelle Seite, Pause für Nachbarn (Test über die erzeugte Seite und die Steuer-Aufrufe).
6. **Instagram:** Given `creators.json` mit Instagram-Reels, When ich wische, Then erscheinen Instagram-Seiten im Wechsel mit YouTube und TikTok, die Bühne zeigt das offizielle Reel-Embed, ein Tipp spielt es. When ich wegwische, nachdem die Seite aktuell war, Then wird das Embed neu geladen (kein Ton mehr). When ich „Rezept speichern“ tippe, Then ruft die App `quickSave("https://www.instagram.com/reel/<code>/")` auf, und die Leiste zeigt „Gespeichert“. Die Feed-Quellen machen **keinen** HTTP-Abruf zu instagram.com (Test).
7. **Links:** Given ein Player, When eine Navigation der Hauptseite ausgelöst wird (Link mit `target=_blank`, Logo), Then öffnet die App die URL per `ACTION_VIEW` außerhalb, wenn sie zu YouTube, TikTok oder Instagram gehört, sonst passiert nichts; die Bühne zeigt nie eine fremde Seite.
8. **Laden:** Given ein YouTube- oder TikTok-Video ist noch nicht bereit, Then zeigt die Bühne sofort sein Poster (fehlt es, die bisherige leere Bühne), ab 1 s zusätzlich „Video lädt…“. Given 15 s ohne Ready, Then erscheint die Karte aus D3 mit „Erneut versuchen“ und „Im Original öffnen“; „Erneut versuchen“ lädt den Player neu.
9. **Diagnose:** Given Debug-Build, Then enthält das Feed-Log je Quelle und je Seite die Einträge aus 6.4 Nr. 4, und der Embed-Spike kann es kopieren. Given Release-Build, Then gibt es dafür keine UI.
10. **DoD:** alle bisherigen AC aus §5 grün (AC 3: Instagram startet nie von selbst, zählt also nie als zweiter spielender Player), Tests, Lint, `verifyRoborazziDebug`, Release-APK ≤ 1 650 000 Byte, keine neue Abhängigkeit, unsichtbarer YouTube-Player entfernt.

### 6.6 Bewertung der Abweichungen von CODE-A (2754980) (PM, 07.12.2026)

**(a) TikTok lädt nach dem Start nacheinander alle 17 Creator** (2 s Abstand, 1 Abruf je Creator in 24 h, bei 4xx Ruhe), bisher waren es 3 je Start und dann nach Bedarf (§1 „Nachladen“). **Entscheidung: begrenzen.** Die Grenzen aus §1 hält die Abweichung zwar ein, aber sie lädt auf Vorrat. Wer 10 Seiten wischt, löst 17 Embed-Abrufe aus statt 3. Das kostet Datenvolumen und Akku und vergrößert unseren Fußabdruck bei TikTok (Grauzone, §1), ohne Nutzen: Beim Start liegen schon rund 250 YouTube- und 50 Instagram-Videos bereit. Die Vielfalt-Regel (6.4 Nr. 1) braucht nur, dass TikTok früh vertreten ist. **Auftrag an CODE-A:** Nach dem Start lädt die App im Hintergrund höchstens **3** TikTok-Creator, wie bisher nacheinander mit 2 s Abstand. Den nächsten Creator lädt sie erst, wenn hinter der aktuellen Seite weniger als **5 ungesehene TikTok-Einträge** liegen. Die Grenzen bleiben unverändert: 1 Abruf je Creator in 24 h, kein Retry, Ruhe bei 4xx/429. Geht die App in den Hintergrund, endet das Nachladen. Test mit Fake-HTTP: Nach dem Start gibt es genau 3 Abrufe, nach dem Verbrauch der TikTok-Einträge einen weiteren, die Abstände sind ≥ 2 s. AC 6.5-2 gilt mit dieser Präzisierung.

**(b) Der Start wartet auf alle YouTube-RSS-Feeds** (4 parallel, gemessen ~2 s). Hängt ein Kanal, hält er den Start bis zum HTTP-Timeout (10/15 s) auf, einen Zeitdeckel gibt es nicht. **Entscheidung: Deckel.** Gerätetest 1 hatte schon „lädt…“ als Hauptbefund. Ein einziger langsamer Kanal darf den ersten Eindruck nicht kosten. **Auftrag an CODE-A:** `begin()` veröffentlicht den Feed, sobald alle YouTube-Kanäle geantwortet haben, **spätestens nach 4 s** ab Start der Abrufe, und zwar mit dem, was bis dahin da ist, plus der Instagram-Liste aus dem APK. Später eintreffende Kanäle laufen weiter und werden mit dem vorhandenen `publish()` hinter aktueller und nächster Seite eingemischt. Ihr Ergebnis landet wie bisher im 12-h-Cache. Kanäle, die beim HTTP-Timeout scheitern, ruhen 24 h (unverändert). Die Variante „≥ 3 Kanäle“ entfällt: Instagram liefert immer sofort 8 Creator, eine Mindestzahl an YouTube-Kanälen bringt daher nichts. Ist nach 4 s gar nichts da (kein YouTube und kein Instagram), gilt das bisherige Verhalten (TikTok `untilSome`, dann „Feed gerade nicht verfügbar“). Test: Ein Fake-Kanal hängt 15 s. Der Feed ist nach ≤ 4 s (virtuelle Zeit) `Ready`, und die Videos des späten Kanals erscheinen erst hinter Seite aktuell+1. Neue AC **6.5-2a**: „Given ein YouTube-Feed antwortet nicht, Then erscheint der Feed spätestens 4 s nach dem Start.“

**(c)** Der Satz zum K1-Format steht in §6.3, Abschnitt „(B) Kuratierte Reel-Liste“.

**Hinweis K1:** Die beiden Chefkoch-Start-Reels `Dgpzt0RRZ1K` und `DgiLEtUhU61` sind aus der Liste entfernt (Werbung für CHEFKOCH PLUS, kein Rezept). Der Asset-Test in `FeedMixTest` prüft jetzt die K1-Mindestmengen (≥ 8 Creator, ≥ 50 Reels, keine Duplikate) statt der 4 Start-Reels.
