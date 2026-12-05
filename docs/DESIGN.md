# Snackable – Design

## 1. Richtung

**„Küchenzettel“: warmes Papier, dunkle Tinte, ein Rosmarin-Grün, Rezeptnamen in Serifenschrift – eine ruhige Rezeptkarte statt eines weiteren Feeds.**

Warum: Snackable holt Rezepte *aus* lauten, bunten Kurzvideos. Die App ist der Gegenpol – der Ort, an dem man in Ruhe kocht. Die Farbe liefern die Thumbnails (Essen ist warm: Orange, Braun, Rot); die Oberfläche bleibt neutral-warm, damit Fotos leuchten und Bedienelemente nicht mit ihnen konkurrieren. Der Akzent ist bewusst *kühl-grün*: er bleibt neben warmem Essen unterscheidbar und trägt „erledigt / aktiv“ semantisch von selbst.

Modus (impeccable): **Operate**. Struktur, Navigation und Controls sind Standard-Material-3. Die Welt steuert nur vier Dinge bei: Typo (Serife für Namen), Palette (Papier/Tinte/Rosmarin), Dichte (ruhig, großzügig) und **eine Signatur: die Mengenspalte** – Zutaten wie im Kochbuch gesetzt, Menge rechtsbündig in Tabellenziffern, Name daneben; beim Skalieren der Portionen rollen nur die Zahlen.

Versprechen in der Oberfläche: **„Snackable erfindet nichts – jede Zutat steht so im Original.“** Es gibt keine KI und daher nichts zu konfigurieren; Vertrauen entsteht durch Belege (Originalzeilen, Originaltext, Quell-Links), nicht durch Behauptungen.

Nicht-Ziele (Anti-Slop): keine Verläufe, kein Lila, keine Funkel-/„KI“-Icons, kein Glas/Blur, keine Emoji als UI, keine Kicker über Überschriften, keine Karten-in-Karten, keine Schattenstapel.

## 2. Tokens

Quelle der Wahrheit im Code: `app/src/main/java/app/snackable/ui/theme/Theme.kt`. Screens nutzen nur `MaterialTheme`-Rollen und `Spacing`/`Sizes`/`Durations` – kein Hex, keine freien dp/sp.

### 2.1 Farbe

Ein Akzent (`primary`), zwei Neutralebenen (Papier + Tonstufen), Fehlerrot nur mit Icon + Text. `secondary`/`tertiary` sind absichtlich neutral (kein zweiter Akzent).

| Rolle | Hell | Dunkel |
|---|---|---|
| surface / background | `#FBF8F2` Papier | `#16130F` warmes Fast-Schwarz |
| onSurface | `#1F1C17` Tinte | `#ECE6DB` |
| onSurfaceVariant | `#575047` | `#C4BCAF` |
| surfaceContainerLowest / Low / – / High / Highest | `#FFFFFF` `#F5F1E9` `#EFEBE2` `#E9E5DB` `#E4DFD5` | `#110F0C` `#1E1B17` `#23201B` `#2D2A24` `#38342D` |
| primary / onPrimary | `#2E6A40` / `#FFFFFF` | `#96D4A2` / `#00391A` |
| primaryContainer / onPrimaryContainer | `#C8E8CC` / `#0B3A1C` | `#1C5130` / `#B4F0BE` |
| secondaryContainer / on… (Tonal-Buttons, Chips) | `#E8E2D6` / `#2A261F` | `#4A453C` / `#E8E2D6` |
| outline / outlineVariant | `#857D71` / `#D7D0C4` | `#8F877B` / `#4A453C` |
| error / onError | `#B3261E` / `#FFFFFF` | `#F2B8B5` / `#601410` |
| errorContainer / on… | `#F9DEDC` / `#410E0B` | `#8C1D18` / `#F9DEDC` |
| inverseSurface / inverseOnSurface (Snackbar) | `#34302A` / `#F7F0E6` | `#ECE6DB` / `#34302A` |

Geprüfte Kontraste (WCAG 2.x, berechnet):

| Paar | Hell | Dunkel |
|---|---|---|
| onSurface auf surface | 16.0 | 14.9 |
| onSurface auf surfaceContainerHighest | 12.8 | 10.0 |
| onSurfaceVariant auf surface / auf Highest | 7.5 / 6.0 | 9.8 / 6.6 |
| primary auf surface (Links, Zustände) | 6.1 | 10.8 |
| onPrimary auf primary (FAB, Filled Button) | 6.5 | 7.7 |
| onPrimaryContainer auf primaryContainer | 9.7 | 7.1 |
| onSecondaryContainer auf secondaryContainer | 11.7 | 7.4 |
| error auf surface / onError auf error | 6.2 / 6.5 | 10.8 / 7.7 |
| inverseOnSurface auf inverseSurface | 11.6 | 10.6 |
| outline auf surface (Feldrahmen, ≥ 3:1 für UI) | 3.8 | 5.2 |

Alle Text-Paare ≥ 4.5:1, Controls ≥ 3:1. Abgehakte Zutaten nutzen `onSurfaceVariant` (7.5:1) + Durchstreichung – nie nur blasser.

**Dynamic Color: aus.** Begründung: (1) Die Palette ist auf Essensfotos abgestimmt – Wallpaper-Farben (oft Orange/Rot/Lila) würden mit Thumbnails kollidieren oder Lila einschleusen. (2) Der Akzent trägt Bedeutung (abgehakt, skaliert, aktiv); eine zufällige Hue schwächt das. (3) Kleine App, eine Identität – Wiedererkennung schlägt Personalisierung. Hell/Dunkel folgt trotzdem dem System.

### 2.2 Typo

Zwei Familien, beide systemseitig (keine Abhängigkeit): **Serif** (= Noto Serif) nur für Rezeptnamen, Screen-/Abschnittstitel und die Schrittnummer im Kochmodus; **Sans** (= Roboto/Systemschrift) für alles, was man bedient oder liest. Eine Download-Schrift (z. B. Fraunces) wurde geprüft und verworfen: zusätzliche Abhängigkeit + Zertifikats-Ressourcen, kein klarer Gewinn in einer Operate-App. Alle Größen in `sp`.

| Rolle | Familie | Größe / Zeilenhöhe | Gewicht | Einsatz |
|---|---|---|---|---|
| displayLarge | Serif | 57 / 64 | 400 | Kochmodus-Schrittnummer (`cookStepNumber`, tnum) |
| displaySmall | Sans | 34 / 44 | 400 | Kochmodus-Schritttext (`cookStep`) |
| headlineMedium | Serif | 28 / 36 | 500 | Rezepttitel im Detail |
| headlineSmall | Serif | 24 / 32 | 500 | Leerzustand-Überschrift |
| titleLarge | Serif | 20 / 28 | 500 | Top-App-Bar, Abschnittstitel, Kartentitel |
| titleMedium | Sans | 16 / 24 | 600 | Fehlertitel (Hinzufügen) |
| bodyLarge | Sans | 16 / 24 | 400 | Fließtext, Zutaten, Schritte |
| `ingredientAmount` | Sans | 16 / 24 | 600, tnum | Mengenspalte |
| bodyMedium | Sans | 14 / 20 | 400 | Meta in Karten, Hilfetexte |
| labelLarge | Sans | 16 / 24 | 500 | Buttons (M3: 14 → hier 16 für Küchenabstand) |
| labelMedium | Sans | 14 / 20 | 500 | Chips |

Regel: höchstens **drei Schriftgrößen pro Screen-Inhalt** (Bibliothek 20/16/14, Detail 28/20/16, Kochmodus 57/34/16). Satzanfang groß, keine Versalien-Labels. Schritttext max. ~65 Zeichen/Zeile → auf Tablets `Sizes.contentMaxWidth` (640 dp).

### 2.3 Abstände (dp, 4er-Raster)

`Spacing`: **4 · 8 · 12 · 16 · 24 · 32 · 48 · 64**. Seitenrand 16 (Kochmodus 24). Innerhalb einer Gruppe 4–8, zwischen Gruppen 16–24, über Abschnittstiteln 32, darunter 12 (mehr Luft über als unter einer Überschrift). Listen enden mit 64 dp Abstand, damit der FAB nie die letzte Zeile verdeckt. Keine anderen Werte.

### 2.4 Formen

extraSmall 4 (Felder) · small 8 (Chips, Snackbar) · medium 12 (Thumbnails, Menüs) · large 16 (Rezeptkarten, FAB) · extraLarge 28 (Sheets, Dialoge). Buttons: M3-Pill. Detail-Hero: randlos, ohne Ecken.

### 2.5 Ebenen

Tonal statt Rahmen und Schatten. Stufen: `surface` (Seite) → `surfaceContainerLow` (Karten) → `surfaceContainerHigh` (Suchleiste, Stepper) → `surfaceContainerHighest` (Eingabefelder gefüllt). **Schatten nur auf zwei Dingen:** FAB (M3 Level 3) und modale Sheets/Dialoge. Trennlinien nur `outlineVariant` und nur zwischen Zutaten/Schritten, wenn Abstand allein nicht reicht – Standard ist: keine.

## 3. Navigation

Ein Ziel (Bibliothek) – keine Navigation Bar, **keine Einstellungen** (es gibt nichts einzustellen; Hell/Dunkel folgt dem System). Bibliothek ist Start; alles andere ist Stack mit Top-App-Bar + System-Back (Predictive Back an). Edge-to-edge mit Insets (Status, Navigation, IME). Teilen-Intent aus TikTok/YouTube/Instagram öffnet direkt **Hinzufügen** mit vorbefülltem Link und startet sofort.

## 4. Screens

Je Screen genau **eine** primäre Aktion (Filled Button oder FAB). Alles andere Tonal/Text/Icon.

### 4.1 Bibliothek
Oben → unten:
1. M3 `SearchBar` (surfaceContainerHigh), Platzhalter „Rezepte durchsuchen“, kein trailing Icon. Kein großer Titel – die Suche *ist* der Kopf. Das Feld bekommt **beim Start keinen Fokus** (auch nicht bei Tastatur-/D-Pad-Start: der erste Fensterfokus liegt auf dem Inhaltsrahmen), die Tastatur erscheint erst auf Tipp.
2. Raster, 2 Spalten (1 Spalte bei < 360 dp Breite oder fontScale ≥ 1.5), Abstand 12. Karte = `surfaceContainerLow`, Ecke 16: Thumbnail 4:5 oben (Reels sind hochkant; Mitte-Zuschnitt), darunter Padding 12: Titel `titleLarge` (max. 2 Zeilen, Ellipse; Umbruch `LineBreak.Heading` + `Hyphens.Auto`, also nur zwischen Wörtern, nach Bindestrichen oder an Silbengrenzen mit Trennstrich – nie mitten im Wort ohne Trennstrich), Meta `bodyMedium onSurfaceVariant`: „25 Min · TikTok“. Ganze Karte klickbar.
3. Sortierung: zuletzt hinzugefügt zuerst.

**Primär:** Extended FAB „Rezept hinzufügen“ (Icon Plus), `primary`/`onPrimary` wie alle FABs (2.1). Kollabiert beim Scrollen zum normalen FAB.
**Ohne Foto:** der „Küchenzettel“-Platzhalter (4.3), kein Plattformname, kein Buchstabe, kein Emoji.
**Leer:** Oben 48 dp, linksbündig mit Seitenrand: `headlineSmall` „Noch keine Rezepte“ · `bodyLarge` „Teile ein Kochvideo aus TikTok, Instagram oder YouTube mit Snackable – oder füge den Link hier ein.“ · darunter drei kurze Zeilen als Anleitung: „1. Im Video auf Teilen tippen“ / „2. Snackable wählen“ / „3. Rezept prüfen und speichern“. FAB bleibt die Aktion. Keine Illustration.
**Suche ohne Treffer:** „Kein Rezept zu „{query}““ + Text-Button „Suche löschen“.
**Laden:** Skelett-Karten in Kartengeometrie (surfaceContainerHigh), kein Spinner.

### 4.2 Hinzufügen
Top-App-Bar „Rezept hinzufügen“, Schließen-Icon. Ein Screen mit vier Zuständen (Crossfade 250 ms):

- **Eingabe:** Outlined-Feld „Link zum Video“, Supporting-Text „TikTok, Instagram Reels oder YouTube Shorts“, trailing Text-Button „Einfügen“ (liest Zwischenablage nur auf Tipp). **Primär:** Filled Button „Rezept laden“ (volle Breite, deaktiviert bis gültige URL). Ungültig: „Das ist kein Link von TikTok, Instagram oder YouTube.“
- **Lädt:** Drei Zeilen, je Icon-Slot 24 + Text `bodyLarge`: „Link öffnen“, „Beschreibung lesen“, „Rezept erkennen“. Aktiv = `CircularProgressIndicator` 24 dp in primary; fertig = Häkchen primary; offen = onSurfaceVariant. Darunter Text-Button „Abbrechen“. Keine Prozentzahl.
- **Ergebnis:** Zeile mit Thumbnail 56 (Ecke 12) + Titel `titleLarge` + „8 Zutaten · 6 Schritte“. Darunter die ersten 3 Zutaten in Mengenspalten-Optik als Vorschau. Kam das Rezept von der verlinkten Webseite: Hinweis `bodyMedium onSurfaceVariant` „Zutaten und Schritte von {host} – so wie dort veröffentlicht.“ **Primär:** „Speichern“. Sekundär Tonal: „Bearbeiten“. Speichern → Detail, Snackbar „Rezept gespeichert“.
- **Fehler:** errorContainer-Fläche (Ecke 12, Padding 16) mit Warn-Icon + Titel + Erklärung. **Primär wechselt zu:** „Beschreibung manuell einfügen“. Sekundär Text: „Erneut versuchen“ – direkt unter dem Filled Button, ohne zusätzlichen Gruppenabstand (der 48-dp-Touchbereich des Text-Buttons ist Abstand genug). Texte:
  - Kein Rezept gefunden: „In der Beschreibung steht kein Rezept.“ / „Manchmal steht es nur im Video oder in einem Kommentar. Kopiere den Text und füge ihn hier ein.“
  - Nicht erreichbar/privat: „Das Video konnte nicht geladen werden.“ / „Es ist vielleicht privat oder gelöscht. Prüfe den Link oder füge die Beschreibung selbst ein.“
  - Offline: „Keine Internetverbindung.“ / „Verbinde dich und versuche es erneut.“
- **Manuell:** Mehrzeiliges Feld „Rezepttext“ (min. 8 Zeilen), Hilfe „Zutaten und Schritte reichen – Formatierung egal.“ **Primär:** „Rezept erkennen“ → Ergebnis.

### 4.3 Rezept
1. Hero-Bild randlos, 280 dp hoch, unter der Statusleiste. Darüber Top-App-Bar transparent mit Zurück, Favorit + Mehr-Menü als `FilledTonalIconButton` mit **Papier-Scheibe** (`surface` / Icon `onSurface`, 48 dp) – lesbar auf jedem Foto ohne Scrim-Verlauf und klar abgesetzt vom dunkleren Platzhalter (vorher gleiche Tonstufe wie der Platzhalter → Buttons unsichtbar). Beim Scrollen wird die Bar `surface` und zeigt den Titel (`titleLarge`).
2. Titel `headlineMedium` (16 Rand, 24 oben).
3. Meta `bodyLarge onSurfaceVariant` mit 20-dp-Icons: Uhr „25 Min“ · Plattform „TikTok“ (Text, kein Fremdlogo). Fehlt ein Wert, entfällt er samt Trenner.
4. Abschnitt „Zutaten“ (`titleLarge`) – in derselben Zeile rechts der **Portionen-Stepper**: Tonal-Icon-Button „−“, Text „4 Portionen“ (`bodyLarge`, in primary *nur* wenn ≠ Original), „+“. Darunter bei Abweichung Text-Button „Original: 2“ zum Zurücksetzen.
5. Zutatenliste: Zeilen min. 48 dp, ganze Zeile toggelt (Abhaken bleibt Tipp). Aufbau: Checkbox · Mengenspalte (`ingredientAmount`, rechtsbündig, min. 72 dp, wächst mit Schrift) · 12 · Name `bodyLarge`. Abgehakt: Name + Menge `onSurfaceVariant` + durchgestrichen. Mengen ohne Zahl („etwas Salz“): Spalte leer, Name trägt alles. Mengen als Brüche/Dezimal mit deutschem Komma („1,5 EL“, „½ TL“).
   **Originalzeilen:** unter der Liste Text-Button „Originalzeilen zeigen“ / „Originalzeilen ausblenden“ (nur wenn Zutaten eine Quellzeile haben). Eingeblendet steht unter jedem Zutatennamen seine exakte Originalzeile in `bodyMedium onSurfaceVariant`, in „…“. Warum so: ein Schalter statt Info-Icon pro Zeile (kein Rauschen, ein 48-dp-Ziel statt vieler), kein Long-Press (nicht auffindbar, für TalkBack schwer); die Zeile gehört zur zusammengeführten Semantik der Zutat und wird mit vorgelesen.
6. Abschnitt „Zubereitung“: nummerierte Schritte, Nummer `titleLarge` Serif in onSurfaceVariant, links in 32-dp-Spalte; Text `bodyLarge`; 16 zwischen Schritten.
7. Text-Buttons untereinander: „Originalvideo öffnen“ · „Rezeptseite öffnen“ (nur wenn von einer Webseite) · „Originaltext“. Nur 8 dp über dem ersten (der 48-dp-Touchbereich ist Abstand genug; vorher wirkten 16 dp Schritt-Abstand + 16 dp Padding wie eine Lücke), dann 64 dp Luft. Kein `FlowRow` (≈ 8 KB APK für drei Links).

**Primär:** Extended FAB „Kochmodus“ (Icon Topf/„play“ – kein Funkeln), `primary`/`onPrimary`. Menü: „Bearbeiten“, „Teilen“, „Löschen“ (Löschen → Dialog „Rezept löschen?“ / „„{Titel}“ wird endgültig entfernt.“ / „Löschen“ · „Abbrechen“). Abhak-Status ist sitzungsweise und wird beim Verlassen nicht gespeichert.
**Fehlende Daten:** kein Bild → „Küchenzettel“-Platzhalter, 160 dp (+ Statusleiste): Fläche `surfaceContainerHighest` mit waagerechten 1-dp-Linien in `outlineVariant` im 24-dp-Raster – liniertes Papier, ruhig, ohne Text/Icon/Emoji. Derselbe Platzhalter in Karten, Vorschau und Bearbeiten. Keine Schritte → „Keine Schritte erkannt.“ + Text-Button „Schritte ergänzen“ (→ Bearbeiten).

### 4.4 Kochmodus
Vollbild, `FLAG_KEEP_SCREEN_ON`, Systemleisten bleiben (Uhrzeit nützlich). Gutter 24.
1. Kopf: Schließen-Icon (48 dp) links, rechts `labelLarge` „Schritt 3 von 7“. Darunter `LinearProgressIndicator` (primary auf surfaceContainerHighest), Abstand 24.
2. Mitte (scrollbar, oben ausgerichtet): Schrittnummer `cookStepNumber` „3“ in primary, 8 darunter Schritttext `cookStep` (34 sp, onSurface). Falls Zutaten im Schritt erkannt werden: 24 Abstand, dann Zeilen in `bodyLarge` mit Mengenspalte („200 g Feta“) – optional, nur wenn zuverlässig.
3. Fuß (fest, über Navigationsleiste): zwei Buttons, je halbe Breite, 72 dp hoch, Abstand 12: Tonal „Zurück“ (auf Schritt 1 **ausgeblendet**, der Platz bleibt leer – ein deaktivierter Tonal-Button hatte im Dunkelmodus < 3:1) · **Primär** Filled „Weiter“ → letzter Schritt „Fertig“.
Wischen horizontal = `HorizontalPager`. Schritt 0 gibt es nicht – Zutaten stehen im Detail. „Fertig“ → zurück zum Detail, Snackbar „Guten Appetit!“.
Lesbarkeit aus 1 m: 34 sp ≈ 6 mm Versalhöhe auf typischem Phone; Kontrast ≥ 14:1; keine Farbinformation nötig.

### 4.5 Bearbeiten
Vollbild-Dialog-Muster: Top-App-Bar mit Schließen-Icon, Titel „Rezept bearbeiten“, **Primär:** Text-Button „Speichern“ in der Bar (rechts). Inhalt (gefüllte Felder, surfaceContainerHighest):
0. Zeile: Foto 56 dp (Ecke 12, sonst Platzhalter) + Text-Button „Foto ändern“ → System-Photo-Picker (`PickVisualMedia`, nur Bilder, keine Berechtigung). Das Bild wird auf 480 px verkleinert und erst mit „Speichern“ übernommen; unlesbar → Fehlertext „Das Foto konnte nicht gelesen werden.“
1. „Titel“ · Zeile mit „Zeit (Min)“ und „Portionen“ (Zahlentastatur, je halbe Breite).
2. „Zutaten“ (`titleLarge`): pro Zeile Feld „Menge“ (96 dp) + Feld „Zutat“ + Icon-Button „Zutat entfernen“. Darunter Text-Button „+ Zutat hinzufügen“ (Fokus springt ins neue Feld).
3. „Schritte“: nummerierte mehrzeilige Felder + „Entfernen“; Text-Button „+ Schritt hinzufügen“.
Zutaten behalten beim Bearbeiten ihre Originalzeile; neue Zeilen haben keine. Zurück mit Änderungen → Dialog „Änderungen verwerfen?“ / „Verwerfen“ · „Weiter bearbeiten“. Pflichtfeld Titel leer → Feldfehler „Gib dem Rezept einen Namen.“

### 4.6 Einstellungen
Entfällt (Runde 2): ohne KI gibt es keinen Schlüssel und nichts einzustellen. Version steht in den System-App-Infos.

## 5. Bewegung

Wenige, zustandsgebundene Bewegungen; 150–250 ms, M3-Easing (`EmphasizedDecelerate` rein, `EmphasizedAccelerate` raus). Keine Ladesequenzen, kein Federn.
1. **Navigation:** M3-Standard (Fade-through Bibliothek ↔ Detail; Shared-Axis X im Stack). Predictive Back.
2. **Abhaken:** Farbe + Durchstreichung 150 ms.
3. **Portionen:** jede Menge rollt vertikal (`AnimatedContent`, 250 ms, hoch beim Erhöhen, runter beim Verringern). Die Signatur.
4. **Hinzufügen:** Zustandswechsel Crossfade 250 ms; Schritt-Icon Spinner → Häkchen Crossfade 150 ms.
5. **Kochmodus:** Pager-Wisch folgt dem Finger; Fortschrittsbalken animiert 250 ms.
„Animationen entfernen“ (Animator-Scale 0) → sofortige Schnitte; Compose respektiert das, nichts selbst übersteuern.

## 6. Barrierefreiheit

- Touch-Ziele ≥ 48 × 48 dp, ≥ 8 dp Abstand; Kochmodus-Buttons 72 dp.
- Content Descriptions (deutsch) für alle Icon-Buttons: „Zurück“, „Schließen“, „Weitere Optionen“, „Eine Portion weniger“, „Eine Portion mehr“, „Zutat entfernen“, „Schritt entfernen“. Thumbnails/Hero = dekorativ (`null`), weil der Titel daneben steht.
- Zutatenzeile: `Modifier.toggleable(role = Role.Checkbox)` mit zusammengeführter Semantik → TalkBack liest „200 Gramm Feta, aktiviert“. Abschnittstitel `semantics { heading() }`.
- Stepper meldet Änderung per `liveRegion`: „4 Portionen“.
- Schrift bis 200 %: keine festen Höhen an Textcontainern; Mengenspalte nur `widthIn(min)`; ab fontScale ≥ 1.5 Bibliothek einspaltig und Zutatenmenge über dem Namen; Kochmodus scrollt den Schritttext, Buttons bleiben fix; Top-Bar-Titel einzeilig mit Ellipse. Mit 200 % testen (`adb shell settings put system font_scale 2.0`).
- Farbe nie allein: abgehakt = Checkbox + Durchstreichung; Fehler = Icon + Text.
- Dunkles Theme ist eigener Pass (Werte oben), kein Invertieren; beide Themes auf Emulator + Gerät prüfen.

## 7. Selbstprüfung (impeccable / taste)

| Check | Ergebnis |
|---|---|
| Eine primäre Aktion je Screen | Bibliothek FAB · Hinzufügen je Zustand ein Filled Button · Detail FAB · Kochmodus „Weiter“ · Bearbeiten „Speichern“ ✔ |
| ≤ 3 Schriftgrößen je Ansicht | ✔ (gefixt: Bibliothek ohne Großtitel; Meta im Detail auf 16 statt 14; Buttons 16) |
| Spacing nur aus Skala | ✔ – einzige Ausnahmen sind Komponentengrößen in `Sizes` (72/56/96/280), keine Abstände |
| Ein Akzent, abgeleitete Stufen | ✔ secondary/tertiary neutral |
| Kontrast AA | ✔ Tabelle 2.1, hell + dunkel |
| Rahmen nur als letztes Mittel | ✔ Tonstufen; Outline nur an Feldern |
| Schatten ≤ 2 Ebenen | ✔ FAB, modale Flächen |
| Kein Kicker/Eyebrow, keine Karten-Raster aus Icon+Titel+Text | ✔ (gefixt: Leerzustand ohne Illustration, Anleitung als Text) |
| Kein Emoji/Sparkle/Lila/Glas/Verlauf | ✔ (gefixt: Hero-Bar ohne Scrim-Verlauf, Tonal-Buttons stattdessen) |
| Leer/Lade/Fehler-Zustände | ✔ je Screen; kein Foto = Küchenzettel-Platzhalter |
| Disabled-Kontrast | ✔ kein deaktivierter Button mit < 3:1 sichtbar (Kochmodus „Zurück“ auf Schritt 1 ausgeblendet) |
| Systemschrift als Display? | Bewusst: Operate-App, Serif nur für Namen; Download-Font verworfen (2.2) |

## 8. README-Hero (stageshow-Spezifikation, noch nicht bauen)

**Medium:** Standbild, PNG @2x, zwei Varianten (hell/dunkel) per `<picture>` mit `prefers-color-scheme`, mittig im README, angezeigt mit `width="520"`.
**Bühne:** 520 × 520 Design-px, transparent (die GitHub-Seite ist der Grund – keine Platte, kein Farbfeld), `overflow: hidden`.
**Layout:** „Phone gepinnt von oben“ + ein Satellit. Hero = `Phone frame="android"` (Pixel, 412 dp Screen) auf 0,8 skaliert (≈ 330 px breit), links bei 150, oben Gutter 40, läuft unten ~35 % aus der Bühne (Crop fällt in die Zubereitung – nur Füllinhalt wird angeschnitten). Ein Gutter: 40 px an jeder sichtbaren Kante. Flach, frontal, keine Neigung. Statusleiste kommt vom Phone, nicht gezeichnet.
**Screen im Phone (fidelity realistic, Light- bzw. Dark-Tokens aus 2.1, Systemschriften):** Rezept-Detail exakt nach 4.3 – Hero-Foto, Titel „Cremige Feta-Pasta“, Meta „25 Min · TikTok“, „Zutaten“ + Stepper „4 Portionen“ (in primary, also skaliert), fünf Zutatenzeilen: „400 g Pasta“, „200 g Feta“ (abgehakt), „500 g Kirschtomaten“, „2 Zehen Knoblauch“, „3 EL Olivenöl“; danach „Zubereitung“ mit Schritt 1 als Text, angeschnitten. Extended FAB „Kochmodus“ sichtbar unten rechts innerhalb des Crops. Echte Wörter: Titel, Meta, Portionen, Zutaten, FAB (≈ 7 Strings); der Schritttext darf Bars sein.
**Satellit:** eine kleine Karte (220 × ~88, Ecke 16, `--ss-shadow-satellite`, surface) straddelt die linke Phone-Kante, halb außen, auf Höhe des unteren Hero-Fotos – sie deckt nur Foto, keinen Text. Inhalt: Link-Icon + „vm.tiktok.com/…“ (Rest als Bar), darunter Häkchen in primary + „Rezept erkannt“. Erzählt: Link rein → Rezept raus. Kein Plattformlogo, keine Fantasie-Marke.
**Bild:** echtes eigenes Foto der Pasta (4:3, warm, Tageslicht) – vom Nutzer zu liefern; kein generiertes Bild, kein Stock mit Wasserzeichen.
**Bau:** Gold-Beispiel `phone-touch` (Phone-Crop) + `static-card` (Satellit) kopieren, auf Snackable-Tokens umstellen, Standbild mit `node scripts/film.mjs … --still` filmen, `framing:`/`cut by the crop:`-Zeilen auf null bringen, neben das Gold-Still halten. Ausgabe: `docs/hero-light.png`, `docs/hero-dark.png`.
**Verboten im Hero:** Funkeln, Lila, Verläufe, Platte hinter dem Phone, zweites Phone, Marketing-Text im Bild.
