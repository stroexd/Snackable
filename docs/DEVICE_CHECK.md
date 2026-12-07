# Gerätetest 1 (Sprints 4–7)

Gesammelter Gerätecheck nach UI-DoD (PROJECT.md §5) für alles, was Robolectric nicht sehen kann. Grundlage: Retro-Maßnahmen S5-4 und S6-5, Entscheidungen `docs/vision/entscheidungen.md` §4, Design-Freigabe Sprint 7 (Punkt 9).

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

## E. Entdecken + Sofort speichern (Sprint 7)
14. Bibliothek → „Entdecken“ → „Auf TikTok suchen“: Öffnet sich die Suche **im Browser innerhalb von Snackable** (Custom Tab) – auch wenn die TikTok-App installiert ist? Dasselbe für YouTube und Instagram. Springt irgendwo die Plattform-App auf: welche, wann?
15. Findest du den Knopf „Rezept speichern“ in der Browser-Leiste **ohne** „So geht's“ zu lesen? Steht „Rezept speichern“ auch im ⋮-Menü?
16. Durch Videos scrollen (TikTok-Suche, YouTube Shorts, Instagram-Reels), bei einem Video „Rezept speichern“ tippen: Toast „In Snackable gespeichert“ (hell und dunkel lesbar), der Browser bleibt offen. Wurde **das gerade sichtbare** Video gespeichert (nicht das vorige)?
17. Auf einer Suchseite (kein Video offen) speichern: „Öffne zuerst ein Video“.
18. Dasselbe Video zweimal speichern: „Schon gespeichert“.
19. Zurück in Snackable: Kachel zeigt erst „Rezept wird geladen…“, dann das fertige Rezept bzw. die Marke „Ohne Rezept“. Bleibt eine Kachel dauerhaft auf „lädt“?
20. Instagram: Klappt Speichern auch, wenn du nur im Browser angemeldet bist? Wie viele der gespeicherten Reels bekommen ein Rezept?
21. Aus der TikTok-/Instagram-/YouTube-App über „Teilen“ → Snackable: nur ein Toast, du bleibst in der App, das Rezept steht danach in der Bibliothek. Teilen von etwas ohne Video-Link: „Kein Video von TikTok, Instagram oder YouTube“.
22. Entdecken-Screen quer mit offener Tastatur.

## F. Embed-Spike (nur Debug, entscheidet Sprint 8)
Symbol „Embed-Spike“ öffnen, je Tab (YouTube, TikTok, Instagram):
23. Spielt das Video? Mit Ton? Lässt es sich mit den Knöpfen starten/pausieren?
24. Fehler oder „Video nicht verfügbar“? Text der Statuszeile notieren.
25. „Log kopieren“ und den Text mitschicken.
