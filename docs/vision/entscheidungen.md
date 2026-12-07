# Entscheidungen (ENTSCHEIDER, 07.12.2026)

## 1. Die sechs offenen Fragen

1. **Reihenfolge: zuerst S7, dann der Gerätetest, dann S8.** S7 liefert den Kern der Vision („nicht mehr in die Apps, sofort speichern“) und füllt die Bibliothek, aus der S8 seinen Feed baut. Verworfen: S7 und S8 vor einem gemeinsamen Gerätetest. Dann stünden vier Sprints UI ungeprüft da, und S8 hinge an Embed-Annahmen, die hier niemand prüfen kann.
2. **Speichern ohne Vorschau, im Hintergrund.** Ein Tipp legt sofort einen Eintrag mit dem Link an (geht nie verloren), ein Toast meldet „In Snackable gespeichert“, der Tab bleibt offen. Das Rezept wird danach nachgeladen. „Erfindet nichts“ bleibt gewahrt, denn der Parser übernimmt nur Wörtliches, und die Prüfung findet im Rezept statt. Verworfen: Vorschau-Screen, weil er den Tab verlässt und das Scrollen unterbricht.
3. **Einstiege: ein Suchfeld (vorbelegt „Rezept“) und drei Plattform-Knöpfe**, die die Suchseite der Plattform im Custom Tab öffnen: YouTube `m.youtube.com/results?search_query=…+shorts`, TikTok `tiktok.com/search?q=…`, Instagram `instagram.com/explore/tags/…/`. Für Instagram ist ein Login im Browser nötig, das ist erlaubt. Verworfen: kuratierte Themen-Kacheln, weil sie Pflegeaufwand ohne Mehrwert bringen (Leitlinie „ponytail“).
4. **S9 kommt in den Backlog** (siehe Abschnitt 3).
5. **Nur das sichtbare Video spielt (mehr als 50 % im Bild), die anderen stehen pausiert oder sind nicht geladen. Der Ton ist an wie in den Original-Apps.** Ein globaler Stumm-Schalter liegt *unter* dem Player und gilt für die Sitzung. Beim Verlassen des Screens oder der App pausiert das Video, es gibt keine Hintergrund-Wiedergabe. Instagram läuft ohne Autoplay (Antippen im Embed), weil es nicht von außen steuerbar ist. Verworfen: stummer Start, weil er von der Vision „wie in diesen Apps“ abweicht.
6. **Gespeichert wird immer, notfalls mit der Markierung „Ohne Rezept“ in der Bibliothek.** Das Rezept zeigt dann den Block aus Sprint 6 („Kein Rezept erkannt“ mit „Rezepttext einfügen“). Verworfen: verwerfen oder nachfragen, weil der Nutzer sonst Videos verliert.

## 2. Prüfung des Entwurfs

**Fehlt bzw. wird ergänzt:**
- **Regelkonflikt RETRO S6-5:** Laut dieser Maßnahme kommt vor dem nächsten UI-Sprint der Gerätecheck S4–6. Entscheidung: S7 hält seine UI minimal (ein Einstieg, ein Screen), und der Gerätecheck S4–6 wird mit S7 gebündelt. **S8 startet nicht vor diesem Gerätetest.**
- **Teilen-Menü nutzt denselben Sofort-Speichern-Weg** (Recherche D4): Teilen aus der TikTok-, Instagram- oder YouTube-App speichert per Toast, ohne die Original-App zu verlassen. Gleicher Code wie der Aktionsknopf, großer Hebel für die Vision. „Rezept hinzufügen“ in der App bleibt mit Vorschau.
- **Doppelt-Schutz:** Wird dieselbe Video-ID erneut gespeichert, erscheint „Schon gespeichert“ statt eines zweiten Eintrags. Das ist eng gefasst, keine allgemeine Duplikaterkennung.
- **Kanonische Video-ID speichern** (aufgelöste `vm.`/`vt.`-Links, Instagram-Shortcode). S8 braucht sie.
- **Keine neue Abhängigkeit:** Custom Tab per Intent-Extras ohne `androidx.browser`, Hintergrundarbeit mit Plattform-Mitteln, kein WorkManager und keine Benachrichtigungs-Berechtigung. Ohne Custom-Tab-Browser öffnet der normale Browser. APK-Budget bleibt ≤ 1 600 000 Byte. Wird es knapp, stoppen und melden (S4-3).
- **Embed-Spike in S7 (nur Debug-Build):** ein Testscreen mit je einem YouTube-, TikTok- und Instagram-Embed in der WebView (Referer, Autoplay, Pause, Fehler-Callbacks). So beantwortet *ein* Gerätetest auch die offenen Punkte von S8.
- **Ehrlicher Hinweis an den Nutzer:** Ein In-App-*Entdecken*-Feed aus TikTok- und Instagram-Videos ist ohne Regelbruch nicht machbar. Snackable bietet Entdecken im echten Browser plus einen eigenen Feed der gespeicherten Rezepte. Scraping, WebView-Login und AccessibilityService bleiben ausgeschlossen.

**Riskant, bleibt mit Auflagen:** S8 als Feed nur *gespeicherter* Rezepte mit Rezeptkarte darunter ist eigener Mehrwert (YouTube III.I.1, TikTok III.3(p)). Kein Look der Original-Apps, nie etwas über dem Player. Die Rechtsprüfung der heutigen Abrufwege bleibt Pflicht vor einem Store-Release.

**Erster Gerätetest: zwingend nach S7.** Hier gibt es kein `/dev/kvm`. Unter `/opt/android-sdk` liegen weder `emulator` noch `system-images`, ein Emulator-Test ist also nicht möglich. Custom Tab, App Links, Toasts aus dem Hintergrund, die Instagram-WebView und Embeds lassen sich nur auf dem Gerät prüfen. Der Nutzer erhält dann ein Debug-APK mit S4–S7 und dem Spike sowie eine Checkliste (Liste S5-4/S6-5 plus S7-Punkte). Ein zweiter Gerätetest ist nach S8 zwingend.

## 3. S9: Backlog
Begründung: Der Key kann nur vom Nutzer kommen. Ihn zu verlangen, wäre eine Rückfrage. Außerdem bricht ein Key das Versprechen „kein API-Key“, die Quota liegt bei 100 Suchen pro Tag für alle Nutzer, es gilt Refresh-Pflicht nach 30 Tagen, das Policy-Risiko „core experience“ bleibt, und der Key darf nicht ins öffentliche Repo. Wieder aufnehmen nur, wenn der Nutzer von sich aus einen Key als Build-Secret liefert. RSS bleibt ausgeschlossen.

## 4. Akzeptanzkriterien

**S7 „Entdecken + Sofort speichern“**
1. Given die Bibliothek, When ich „Entdecken“ tippe, „Rezept“ stehen lasse und „TikTok“ wähle, Then öffnet sich `tiktok.com/search?q=Rezept` in einem Custom Tab mit dem Aktionsknopf „Rezept speichern“, und zwar nicht in der TikTok-App (Intent mit Browser-Paket; Robolectric prüft den Intent).
2. Given ein Custom Tab zeigt ein Video (`/shorts/`, `/video/`, `/reel/`), When ich „Rezept speichern“ tippe, Then ist der Eintrag sofort und dauerhaft gespeichert, ein Toast „In Snackable gespeichert“ erscheint, und der Tab bleibt offen.
3. Given die URL zeigt kein Video (z. B. die Suchseite), When ich speichere, Then erscheint der Toast „Öffne zuerst ein Video“, und nichts wird gespeichert.
4. Given das Laden schlägt fehl oder es wird kein Rezept erkannt, Then steht der Eintrag mit Titel bzw. Link und der Markierung „Ohne Rezept“ in der Bibliothek, und im Rezept gibt es „Rezepttext einfügen“. Das gilt auch nach einem Prozesstod während des Ladens.
5. Given dieselbe Video-ID ist schon gespeichert (auch über einen `vm.`-Kurzlink), When ich erneut speichere oder teile, Then erscheint „Schon gespeichert“, und die Bibliothek bleibt unverändert.
6. Given ich teile aus einer anderen App an Snackable, Then wird ohne sichtbaren Screen-Wechsel gespeichert (Toast), und ich bleibe in der Original-App. DoD: Tests, Lint, Roborazzi und APK ≤ 1,6 MB sind grün, keine neue Abhängigkeit.

**Gerätetest (Nutzer, nach S7):** Checkliste S4–S6. Dazu: Custom Tab je Plattform mit und ohne installierte App, Aktionsknopf-URL beim Scrollen durch Shorts und Reels, Toast, Instagram im Hintergrund und Spike-Ergebnisse je Plattform.

**S8 „Mein Snack-Feed“** (Start nur nach dem Gerätetest; Ansatz je Plattform laut Spike-Ergebnis)
1. Given Rezepte mit Video, When ich den Feed öffne, Then sehe ich ein Video pro Bildschirmhöhe, vertikal wischbar, neueste zuerst. Darunter liegt die Rezeptkarte (Titel, Anzahl der Zutaten, „Rezept öffnen“, „Kochen“). Über dem Player liegt nichts.
2. Given ich wische weiter, Then spielt nur das Video, das zu mehr als 50 % sichtbar ist. Das vorige pausiert, höchstens ein Player läuft (Test über die Steuer-Aufrufe).
3. Given ich verlasse den Feed oder die App, Then pausiert die Wiedergabe. Bei der Rückkehr steht der Feed am selben Video.
4. Given ein YouTube-Embed, Then wird es mit gesetztem Referer (App-ID) geladen. Given die Fehler 101, 150 oder 153 bzw. `onPlayerError` bei TikTok, Then erscheint statt des Players „Im Original öffnen“, und die Rezeptkarte bleibt.
5. Given ich tippe den Stumm-Schalter, Then bleiben alle folgenden Videos der Sitzung stumm.
6. Given ein Rezept „Ohne Rezept“, Then zeigt die Karte „Rezepttext einfügen“ statt „Kochen“. DoD wie S7, danach Gerätetest 2.
