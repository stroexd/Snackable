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
