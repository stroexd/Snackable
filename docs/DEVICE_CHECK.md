# Gerätetest (Sprints 4–8b)

Gesammelter Gerätecheck nach UI-DoD (PROJECT.md §5) für alles, was Robolectric nicht sehen kann. Grundlage: Retro-Maßnahmen S5-4 und S6-5, Entscheidungen `docs/vision/entscheidungen.md` §4, Design-Freigabe Sprint 7 (Punkt 9), `docs/vision/entscheidung_feed.md` §5 und die Freigabe Sprint 8 (A1–A4).

**Installation:** Die Test-APK ist ein Debug-Build (`app.snackable.debug`, Name „Snackable“ mit Endung „-debug“ in den App-Infos). Sie installiert sich **neben** einer vorhandenen Snackable-App, deren Rezepte bleiben unberührt; die Debug-App startet mit leerer Bibliothek. Zusätzlich erscheint ein zweites Symbol „Embed-Spike“ (nur im Debug-Build).

So meldest du: Nummer + ✔ / ✘ + ein Satz (bei ✘ gern ein Screenshot). Was du nicht prüfen kannst, lass leer.

## A. Grundlagen (jede Prüfung einmal hell, einmal dunkel)
1. Hoch und quer (beide Richtungen): nichts unter Status-/Navigationsleiste oder in der Kamera-Aussparung, keine Hauptaktion verdeckt.
2. Gesten- und 3-Tasten-Navigation: Zurück (auch die Vorschau-Animation beim Zurück-Wischen) führt überall einen Schritt zurück.
3. Mit einem Bild-im-Bild-Fenster (z. B. YouTube) im Vordergrund bleibt alles bedienbar.
4. Schriftgröße 200 % (Einstellungen → Anzeige): Texte abgeschnitten?

## B. Kochmodus (Sprint 4)
5. Rezept mit langem Schritt: im Kochmodus nie scrollen, langer Schritt wird zu „Teil 1 von 2“, Text vollständig – hoch, quer, bei 200 %.
6. Display bleibt im Kochmodus an.
7. „Fertig“ → „Foto machen“ (Kamera) und „Aus der Galerie wählen“: Foto ersetzt das Rezeptbild.

## C. Plattform-Update (Sprint 5)
8. Tastatur: Felder in „Rezept hinzufügen“ und „Bearbeiten“ bleiben über der Tastatur sichtbar.
9. Ausgegrautes „Rezept laden“ (leeres Feld) ist gut als „noch nicht bereit“ lesbar.

## D. Rezepttext einfügen (Sprint 6)
10. Rezept ohne Zutaten/Schritte → „Rezepttext einfügen“ → Text einfügen → Vorschau → „Übernehmen“: Snackbar bleibt ~4 s stehen und liegt nicht auf „Kochen“.
11. Einfügen-Screen mit offener Tastatur, hoch und quer: „Rezept erkennen“ bleibt sichtbar.
12. Rezept ohne Zutaten und Schritte **quer**: „Rezepttext einfügen“ steht oben in der Leiste.
13. TalkBack auf dem Einfügen-Screen: Fehlermeldung und Laden werden vorgelesen.

## E. Sofort speichern per Teilen (Sprint 7)
18. Dasselbe Video zweimal speichern: „Schon gespeichert“.
19. Zurück in Snackable: Kachel zeigt erst „Rezept wird geladen…“, dann das fertige Rezept bzw. die Marke „Ohne Rezept“. Bleibt eine Kachel dauerhaft auf „lädt“?
20. Instagram: Klappt Speichern auch, wenn du nur im Browser angemeldet bist? Wie viele der gespeicherten Reels bekommen ein Rezept?
21. Aus der TikTok-/Instagram-/YouTube-App über „Teilen“ → Snackable: nur ein Toast, du bleibst in der App, das Rezept steht danach in der Bibliothek. Teilen von etwas ohne Video-Link: „Kein Video von TikTok, Instagram oder YouTube“.

## F. Snack-Feed (Sprint 8)
Bibliothek → Pille „Snack-Feed“. Jeweils hell/dunkel, hoch und quer.
23. YouTube-Video im Feed: spielt es im Player **mit Ton und von selbst**? Oder erscheint Fehler 150/153 („Video nicht verfügbar“)? Wie oft von 10 Videos? Lädt die Videoliste (Creator, `getPlaylist` mit UUSH) auf deinem Netz?
24. TikTok-Video: spielt es mit Ton? Pausiert es beim Wegwischen? Erscheinen nach ca. 50 Videos Domain-Limits oder Fehlerkarten? Stört ein App-Banner?
25. **Wischen auf dem Video selbst** (A2): Geht Hoch- und Runterwischen mitten auf YouTube- und auf TikTok-Videos zuverlässig auf das nächste/vorige? Bleiben ein Tipp (Pause/Play) und das Seitwärtsziehen der TikTok-Fortschrittsleiste beim Player? Ruckelt es beim Wischen?
26. Kollidiert die TikTok-Steuerleiste unten (Fortschritt, Vollbild-Symbol) mit der Leiste darunter? Hat der YouTube-Player trotz `fs=0` noch ein Vollbild-Symbol, das nichts tut?
27. Hochkant: reicht der Player bis zum Rand (kein Top-Balken), Leiste und „Rezept speichern“ voll sichtbar mit Gesten- und 3-Tasten-Navigation? Quer: Bühne links, Spalte rechts, ohne Anschnitt an Rundungen oder Kamera-Aussparung (beide Querlagen)?
28. „Rezept speichern“: Knopf wird sofort „Gespeichert“ (kein Toast), der Feed bleibt am Video; zweiter Tipp „Schon gespeichert“. Zurück zur Bibliothek: Lädt-Kachel oben, danach Rezept bzw. „Ohne Rezept“. Quote „Ohne Rezept“ bei YouTube und TikTok notieren.
29. Pausiert die Wiedergabe beim Wechsel in eine andere App, bei Bildschirm aus und beim Zurück zur Bibliothek? Bei Rückkehr steht der Feed am selben Video? Läuft nie Ton im Hintergrund?
30. Stumm-Schalter: gilt für die folgenden Videos der Sitzung, Zustand hell/dunkel erkennbar?
31. Flugmodus: Feed öffnen → „Keine Verbindung“ mit „Erneut versuchen“. Mitten im Feed Flugmodus an: Seite zeigt „Keine Verbindung“, „Rezept speichern“ ausgegraut; Flugmodus aus: lädt von selbst. Video nicht verfügbar → „Im Original öffnen“ öffnet das Video.
32. Akku und Wärme nach 10 Minuten Feed – und nachdem die App mit offenem Feed 30 min im Hintergrund lag? Wie lange bleibt die Bühne leer, bis der Player bereit ist (Entscheidung Thumbnail ja/nein)?
33. TalkBack: Ansage des neuen Videos beim Seitenwechsel, Aktionen „Nächstes/Vorheriges Video“, „Gespeichert“ wird vorgelesen, kein Autoplay (Player über seine Play-Taste starten).

33a. Langsames Netz: Erscheint der Feed nach spätestens ca. 20 s, statt dauerhaft „Videos werden geladen…“ zu zeigen?
33b. WLAN mit Anmeldeseite (Hotel, Bahn), noch nicht angemeldet: zeigt der Feed „Keine Verbindung“? Nach Anmeldung + „Erneut versuchen“ kommen auch TikTok-Videos?
33c. 10× schnell hintereinander wischen: nie doppelter Ton, nichts hängt?
33d. Video lädt noch (Spinner), sofort Home drücken: startet es im Hintergrund **nicht** mit Ton?
33e. Drehen, während ein Video spielt: kein doppelter Ton, Feed bleibt am selben Video?
33f. Feed bei 200 % Schrift, hoch und quer: Leiste wächst, Bühne bleibt ohne Anschnitt?

## G. Embed-Spike (nur Debug)
Symbol „Embed-Spike“ öffnen (nur noch Instagram, Ansicht „Reel“ und „Profil“):
34. Reel: lädt das oEmbed, spielt das Reel nach einem Tipp?
35. Profil (`chefkoch`): Spielt das Profil-Embed Reels **inline ohne Login**, oder führt ein Tipp auf `/accounts/login`? Statuszeile notieren.
36. „Log kopieren“ und den Text mitschicken.

## H. Gerätetest 2 (Sprint 8b)

Nach Gerätetest 1 geändert: TikTok startet jetzt stumm und schaltet beim Bereit den Ton ein, YouTube-Listen kommen schneller, alle Creator gleich am Anfang, leichteres Wischen, Instagram ist im Feed, ein Vorschaubild statt leerer Bühne. Bitte die **neue Debug-APK** installieren (über die alte drüber). Zum Zählen hilft das Feed-Log (H10).

37. **YouTube (G1):** Spielt ein YouTube-Video von selbst und mit Ton? Bei 10 YouTube-Videos: wie viele spielen, wie oft kommt die Karte „Video spielt nicht“?
38. **TikTok (G2):** Spielt es nach dem Wischen von selbst **mit Ton** (ohne Tippen)? Sind die Nachbarvideos still? Wie oft kommt die Karte „Video spielt nicht“?
39. **Instagram (G3):** Kommen Instagram-Seiten (unten steht „Instagram · @chefkoch“ und „Tippe aufs Video zum Abspielen“)? Startet ein Tipp aufs Video das Reel mit Ton? Hört der Ton beim Wegwischen **sofort** auf? Erscheint auf der Bühne nie eine Anmeldeseite? Tipp auf den Profilnamen in der Instagram-Karte: öffnet sich die Instagram-App oder der Browser (nicht die Seite in Snackable)? „Rezept speichern“ bei 4 Reels: wie viele bekommen ein Rezept?
40. **Wischen (G4):** Blättert ein leichter Wisch über etwa ein Sechstel des Bildschirms? Ein kurzer, schneller Flick? Auch, wenn du auf der Leiste unten (Name, „Rezept speichern“) anfängst – ohne dass dabei gespeichert wird? Geht ein Tipp (Pause/Play) weiter, und das Seitwärtsziehen der TikTok-Fortschrittsleiste?
41. **Vielfalt (G5):** Wie viele verschiedene Creator auf den ersten 10 Seiten? Sind unter den ersten 6 Seiten YouTube, TikTok und Instagram?
42. **Menge (G6):** 3 Minuten zügig wischen: erscheint „Alles gesehen“?
43. **Laden (G7):** Ist sofort ein Vorschaubild da (bei YouTube und TikTok; Instagram hat keins)? Wie oft steht „Video lädt…“ länger als 3 s? Nach „Video spielt nicht“ → „Erneut versuchen“: lädt es dann?
44. **Rest aus Gerätetest 1 (G9):** Punkte 23–33f oben noch einmal, soweit nicht schon in 37–43 enthalten (vor allem 26, 27, 29, 31, 33, 33c–33f).
43a. **Start (6.5-2a):** Feed öffnen und die Sekunden zählen, bis das erste Video (oder Vorschaubild) erscheint: höchstens etwa 4 s, auch im langsamen Mobilnetz? Kommen später noch neue Creator dazu, ohne dass sich die gerade sichtbare Seite ändert?
43b. **Instagram von Mrs Flury:** 5 ihrer Reels spielten im Browser-Test nicht in der Karte, ein Tipp öffnete sie bei Instagram. Auf dem Handy auch (dann öffnet sich die Instagram-App oder der Browser)? Passiert das auch bei Reels anderer Creator? Wie viele?
45. **Feed-Log kopieren und mitschicken (G8)** – direkt nach dem Feed-Test, die Snackable-App dazwischen **nicht** aus der Liste der letzten Apps wegwischen (sonst ist das Log leer):
    1. Home-Taste, dann das Symbol **„Embed-Spike“** öffnen (zweites Symbol, nur in der Debug-App).
    2. Unter dem Video-Fenster auf den Reiter **„Feed-Log“** tippen (falls nicht sichtbar: etwas nach unten scrollen).
    3. **„Log kopieren“** tippen.
    4. Den Text in deine Nachricht einfügen (lange tippen → „Einfügen“) und mitschicken. Er enthält nur, welche Videos wie schnell geladen haben, Fehlercodes und Ladezeiten der Listen, keine persönlichen Daten.

