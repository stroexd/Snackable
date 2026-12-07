# Snackable – Design

## 1. Richtung

**„Snack-Sticker“: warme Creme, ein Tomatenrot, Essensfotos als runde Sticker auf Pastellkacheln, und was wörtlich im Original steht, klebt als kleiner Mengen-Sticker an der Zutat.**

Warum: Gehypte Koch-Apps (Mob, ReciMe, Kitchen Stories, Crouton …) sind fotogetrieben, kräftig und verspielt; die frühere ruhige Papier-Richtung („Küchenzettel“) war dagegen zu streng. Snackable übernimmt die Wärme, aber mit eigener Signatur: **der Sticker als Beleg.** Ein Sticker sagt „das steht so im Video“; was von Hand ergänzt wurde, bleibt schlicht. Damit wird das Versprechen der App sichtbar, ohne Erklärtext.

Modus (impeccable): **Operate** mit Persönlichkeit. Struktur, Navigation und Controls bleiben Material 3. Die Welt steuert bei: Typo (Unbounded für Namen und Titel), Palette (Creme/Tomate + sechs Pastelltöne pro Rezept), Formen (zwei Regeln, 2.4) und **die Signatur: Sticker** – Foto-Sticker (runder Zuschnitt, weißer Stanzrand, leicht schräg), Mengen-Sticker (Beleg) und der Beleg-Sticker „Steht so im Original“ am Hero.

Versprechen in der Oberfläche: **„Snackable erfindet nichts – jede Zutat steht so im Original.“** Es gibt keine KI und daher nichts zu konfigurieren; Vertrauen entsteht durch Belege (Originalzeilen, Originaltext, Quell-Links), nicht durch Behauptungen.

Nicht-Ziele (Anti-Slop): keine Verläufe, kein Lila als Akzent, keine Funkel-/„KI“-Icons, kein Glas/Blur, keine Emoji als UI, keine Kicker über Überschriften, keine Karten-in-Karten, keine Handschrift-Gimmicks, keine Deko-Chips ohne Funktion.

## 2. Tokens

Quelle der Wahrheit im Code: `app/src/main/java/app/snackable/ui/theme/Theme.kt`. Screens nutzen nur `MaterialTheme`-Rollen und `Spacing`/`Sizes`/`Durations` – kein Hex, keine freien dp/sp.

### 2.1 Farbe

Ein Akzent (`primary`, Tomate), Creme als Seite, Weiß (dunkel: warmes Braun) als Karte. `secondary`/`tertiary` sind neutral. Dazu außerhalb von M3 (`MaterialTheme.snack`): sechs Pastelltöne für Kacheln/Hero (pro Rezept fest über die ID), die Stanzrand-Farbe der Sticker, der Kochmodus-Grund und eine leichte Abdunklung der Fotos im Dunkelmodus.

| Rolle | Hell | Dunkel |
|---|---|---|
| surface / background | `#FFF8F1` Creme | `#17110D` warmes Fast-Schwarz |
| onSurface | `#23160F` | `#F7EDE6` |
| onSurfaceVariant | `#6B5547` | `#C2AE9F` |
| surfaceContainerLow (Karten, Kacheltext, Scheiben) | `#FFFFFF` | `#241B16` |
| primary / onPrimary | `#D03812` / `#FFFFFF` (Sprint 6, vorher `#D63A14`: 4,46 auf Creme) | `#FF7A55` / `#2A0E04` |
| secondaryContainer / on… (Tonal-Buttons, Chips, Stepper) | `#FBE6D9` / `#23160F` | `#3A2A21` / `#F7EDE6` |
| outlineVariant (Ränder Suche, Sticker, Zitat) | `#EEDFD2` | `#3A2C24` |
| Pastell 1–6 (`snack.tiles`) | `#FFE0CF` `#D8E7FF` `#FFEDB8` `#D5EFCB` `#FFD9D9` `#E9E2F5` | `#3A2721` `#1E2737` `#2F2718` `#1D2B21` `#382024` `#282433` |
| Stanzrand (`snack.die`) | `#FFFFFF` | `#E6D9CE` |
| Kochmodus-Grund (`snack.cook`) | `#FFEDB8` | `#2F2718` |

Dunkelmodus fühlt sich nativ an, nicht „alles schwarz“: dieselben Farbtöne, nur tief und gedämpft; Fotos bekommen 14 % Schleier, damit sie nicht grell leuchten; der Akzent wird heller (Tomate → Lachs), statt nur invertiert.

Geprüfte Kontraste (WCAG 2.x, berechnet):

| Paar | Hell | Dunkel |
|---|---|---|
| onPrimary auf primary (FAB, Filled Button, Beleg-Sticker) | 4.9 | 7.0 |
| onSurfaceVariant auf surface / auf Karte | 6.6 / 7.0 | 8.8 / 7.9 |
| onSurfaceVariant auf Kochmodus-Grund | 6.0 | 6.9 |
| onSecondaryContainer auf secondaryContainer | 14.6 | 11.9 |
| primary auf surface (Text-Buttons, Schrittnummern) | 4.7 | 7.3 |
| Text deaktivierter Filled Button (onSurface 55 % auf der deaktivierten Fläche, material3 1.5 zeichnet sie mit ≈ 10 % onSurface; aus Screenshots gemessen) | 3.65 | 4.89 |
| primary auf Kochmodus-Grund (96-sp-Ziffer, groß) | 4.2 | 5.7 |
| Chip-Rahmen (outline) auf surface (nicht gewählter Filter-Chip; ausdrücklich gesetzt, material3 1.5 nähme outlineVariant mit 1.2) | 4.1 | 4.7 |

Alle Text-Paare ≥ 4.5:1 (große Schrift ≥ 3:1), Controls ≥ 3:1. Abgehakte Zutaten: 50 % Deckkraft + Durchstreichung – nie nur blasser.

**Dynamic Color: aus.** Begründung: (1) Die Palette ist auf Essensfotos abgestimmt – Wallpaper-Farben (oft Orange/Rot/Lila) würden mit Thumbnails kollidieren oder Lila einschleusen. (2) Der Akzent trägt Bedeutung (abgehakt, skaliert, aktiv); eine zufällige Hue schwächt das. (3) Kleine App, eine Identität – Wiedererkennung schlägt Personalisierung. Hell/Dunkel folgt trotzdem dem System.

### 2.2 Typo

Zwei Familien, beide **OFL, im APK gebündelt** (`res/font`, statische Schnitte, Latin-Subset, zusammen ≈ 270 KB; Lizenzen in `docs/fonts/`): **Unbounded** (700/800) nur für Wortmarke, Rezepttitel, Abschnittstitel und die Kochmodus-Ziffer; **Instrument Sans** (400/600/700) für alles, was man liest oder bedient. Originalzeilen-Zitate in der Systemmonospace. Alle Größen in `sp`.

| Stil | Familie | Größe/Zeile | Gewicht | Einsatz |
|---|---|---|---|---|
| displayLarge | Unbounded | 96 / 96 | 800 | Kochmodus-Ziffer (`cookStepNumber`, tnum) |
| displaySmall | Instrument Sans | 30 / 40 | 600 | Kochmodus-Schritttext (`cookStep`: 30 → min. 24 sp, Zeilenhöhe 1,333 em, §4.4) |
| headlineMedium | Unbounded | 26 / 30 | 800 | Rezepttitel, Leerzustand |
| headlineSmall | Unbounded | 24 / 28 | 800 | Wortmarke „snackable.“ |
| titleLarge | Unbounded | 18 / 24 | 700 | Top-App-Bar, Abschnittstitel, Vorschau-Titel |
| titleMedium | Instrument Sans | 16 / 21 | 600 | Rezeptname auf der Kachel |
| bodyLarge / Medium / Small | Instrument Sans | 16 / 14 / 13 | 400 | Text, Meta |
| labelLarge | Instrument Sans | 16 / 24 | 600 | Buttons |
| `ingredientAmount` | Instrument Sans | 16 | 700, tnum | Mengen (Sticker und schlicht) |
| `sourceQuote` | Monospace | 13 | 400 | Originalzeile |

Regel: höchstens **drei Schriftgrößen pro Screen-Inhalt** (Bibliothek 24/16/13, Detail 26/18/16, Kochmodus 96/30/14). Satzanfang groß, keine Versalien-Labels. Schritttext max. ~65 Zeichen/Zeile → auf Tablets `Sizes.contentMaxWidth` (640 dp).

### 2.3 Abstände (dp, 4er-Raster)

`Spacing`: **4 · 8 · 12 · 16 · 24 · 32 · 48 · 64**. Seitenrand 16 (Kochmodus 24). Innerhalb einer Gruppe 4–8, zwischen Gruppen 16–24, über Abschnittstiteln 32, darunter 12 (mehr Luft über als unter einer Überschrift). Listen enden mit 64 dp Abstand, damit der FAB nie die letzte Zeile verdeckt. Keine anderen Werte.

### 2.4 Formen

Zwei Regeln, überall gleich:
1. **Alles Drückbare ist eine Pille** (`Pill` = `CircleShape`): Buttons, Extended FAB, Chips, Stepper, Icon-Scheiben, Suchfeld, Link-Feld, Mengen- und Beleg-Sticker.
2. **Alles Inhaltstragende hat 24-dp-Ecken** (`shapes.medium/large`): Kacheln, Vorschau-Karte, Fehlerfläche, Zitat, Menüs. Der Hero hat 24 dp nur unten.

Wo die Hauptaktion sitzt: auf **Scroll-Screens** (Bibliothek, Rezept) schwebt ein Extended FAB unten rechts; auf **Entscheidungs-Screens** (Hinzufügen-Ergebnis, Kochmodus) sitzen zwei Pillen fest unten nebeneinander (`BottomButtons`). Eine Aktion, ein Name: „Rezept hinzufügen“ heißt überall so.

### 2.5 Ebenen

Tonal statt Rahmen. Stufen: `surface` (Creme) → `surfaceContainerLow` (weiße Karten, Kachel-Textteil, Scheiben). Feine Ränder nur `outlineVariant` (Suchfeld, Sticker, Zitat). **Schatten nur auf:** FAB, Foto-Sticker (6 dp), Mengen-/Beleg-Sticker (1–2 dp) und Dialogen – die Sticker sollen kleben, nicht schweben.

## 3. Navigation

Ein Ziel (Bibliothek) – keine Navigation Bar, **keine Einstellungen** (es gibt nichts einzustellen; Hell/Dunkel folgt dem System). Bibliothek ist Start; alles andere ist Stack mit Top-App-Bar + System-Back (Predictive Back an). Edge-to-edge mit Insets (Status, Navigation, IME). Teilen-Intent aus TikTok/YouTube/Instagram öffnet direkt **Hinzufügen** mit vorbefülltem Link und startet sofort.

## 4. Screens

Je Screen genau **eine** primäre Aktion (Filled Button oder FAB). Alles andere Tonal/Text/Icon.

### 4.1 Bibliothek
Oben → unten:
1. Wortmarke „snackable.“ (Punkt in primary), darunter Suchfeld als Pille (weiß, 1-dp-Rand `outlineVariant`), Platzhalter „Rezepte und Zutaten durchsuchen“, darunter Filter-Pillen „Alle {n}“ / „Favoriten“ (nur mit Rezepten). Das Feld bekommt **beim Start keinen Fokus** (auch nicht bei Tastatur-/D-Pad-Start: der erste Fensterfokus liegt auf dem Inhaltsrahmen), die Tastatur erscheint erst auf Tipp.
2. Raster, Kacheln mindestens 160 dp breit (`Sizes.tileMinWidth`): hochkant 2 Spalten, quer und auf Tablets mehr; 1 Spalte bei < 360 dp Breite oder fontScale ≥ 1.5. Abstand 12. Kachel = Ecke 24: oben 156 dp Pastellfläche des Rezepts mit rundem Foto-Sticker (136 dp, −4°), Favorit als Herz auf weißer Scheibe oben rechts; darunter weiß, Padding 12: Name `titleMedium` (max. 2 Zeilen, Ellipse; Umbruch `LineBreak.Heading` + `Hyphens.Auto`, also nur zwischen Wörtern, nach Bindestrichen oder an Silbengrenzen mit Trennstrich – nie mitten im Wort ohne Trennstrich), Meta `bodySmall onSurfaceVariant`: „TikTok · 25 Min“. Ganze Kachel klickbar.
3. Sortierung: zuletzt hinzugefügt zuerst.

**Primär:** Extended FAB „Rezept hinzufügen“ (Icon Plus), `primary`/`onPrimary` wie alle FABs (2.1). Kollabiert beim Scrollen zum normalen FAB.
**Ohne Foto:** nur die Pastellfläche mit „Kein Vorschaubild“ (`bodySmall onSurfaceVariant`), kein Buchstabe, kein Emoji.
**Leer:** zwei gestrichelte Kreise als leere Sticker-Plätze, darunter `headlineMedium` „Noch keine Rezepte“ · `bodyLarge onSurfaceVariant` „Teile ein Kochvideo aus TikTok, Instagram oder YouTube mit Snackable oder füge den Link hier ein. Übernommen wird nur, was in der Beschreibung steht.“ FAB bleibt die Aktion.
**Suche ohne Treffer:** „Kein Rezept zu „{query}““ + Text-Button „Suche löschen“.
**Laden:** Skelett-Karten in Kartengeometrie (surfaceContainerHigh), kein Spinner.

### 4.2 Hinzufügen
Top-App-Bar „Rezept hinzufügen“ (im Ergebnis „Rezept gefunden“), Schließen-Icon. Ein Screen mit vier Zuständen (Crossfade 250 ms):

- **Eingabe:** Outlined-Feld als Pille „Link zum Video“, Supporting-Text „TikTok, Instagram Reels oder YouTube Shorts“, trailing Text-Button „Einfügen“ (liest Zwischenablage nur auf Tipp). **Primär:** Filled Button „Rezept laden“ (volle Breite, deaktiviert bis gültige URL). Ungültig: „Das ist kein Link von TikTok, Instagram oder YouTube.“
- **Lädt:** Drei Zeilen, je Icon-Slot 24 + Text `bodyLarge`: „Link öffnen“, „Beschreibung lesen“, „Rezept erkennen“. Aktiv = `CircularProgressIndicator` 24 dp in primary; fertig = Häkchen primary; offen = onSurfaceVariant. Darunter Text-Button „Abbrechen“. Keine Prozentzahl.
- **Ergebnis:** weiße Karte (Ecke 24): links 120 dp Pastellfläche mit Foto-Sticker, rechts Titel `titleLarge`, Plattform, „8 Zutaten · 6 Schritte“. Darunter „Mit Sticker markiert ist, was wörtlich in der Beschreibung steht.“ und die ersten 4 Zutaten (belegte Mengen als Sticker), dann „und {n} weitere“. Kam das Rezept von der verlinkten Webseite: Hinweis „Zutaten und Schritte von {host} – so wie dort veröffentlicht.“ **Fest unten:** Tonal „Bearbeiten“ + **Primär** „Speichern“ (breiter). Speichern → Detail, Snackbar „Rezept gespeichert“.
- **Fehler:** errorContainer-Fläche (Ecke 24, Padding 16) mit Warn-Icon + Titel + Erklärung. **Primär wechselt zu:** „Beschreibung manuell einfügen“. Sekundär Text: „Erneut versuchen“ – direkt unter dem Filled Button, ohne zusätzlichen Gruppenabstand (der 48-dp-Touchbereich des Text-Buttons ist Abstand genug). Texte:
  - Kein Rezept gefunden: „In der Beschreibung steht kein Rezept.“ / „Manchmal steht es nur im Video oder in einem Kommentar. Kopiere den Text und füge ihn hier ein.“
  - Nicht erreichbar/privat: „Das Video konnte nicht geladen werden.“ / „Es ist vielleicht privat oder gelöscht. Prüfe den Link oder füge die Beschreibung selbst ein.“
  - Offline: „Keine Internetverbindung.“ / „Verbinde dich und versuche es erneut.“
  - Kein Rezept, aber Text da: zusätzlich Text-Button „Kein Rezept erkannt – trotzdem speichern und bearbeiten“ (→ Bearbeiten).
- **Manuell:** Outlined-Pille „Original öffnen“ (alle Plattformen), mehrzeiliges Feld „Rezepttext“ (min. 8 Zeilen hoch / 3 quer), Hilfe „Zutaten und Schritte reichen – Formatierung egal.“. **Fest unten** (gleicher Baustein wie 4.2a): Tonal „Einfügen“ + **Primär** „Rezept erkennen“ → Ergebnis.
  - Instagram (auch die unsichtbare WebView bekam keinen Text): direkt dieser Zustand, oben der Hinweis „Instagram hat die Beschreibung nicht herausgegeben. Öffne das Original, kopiere die Beschreibung und füge sie hier ein.“; „Original öffnen“ öffnet den Beitrag in der Instagram-App bzw. im Browser. Ein Tipp hin, ein Tipp zurück zum Einfügen.

### 4.2a Rezepttext nachträglich einfügen
Gleicher Screen-Baukasten wie Hinzufügen (§4.2): Top-App-Bar mit Schließen-Icon, Zustände per Crossfade 250 ms, Inhalt scrollt, Insets wie dort. Eigener Stack-Eintrag `Screen.Fill(id)` über dem Rezept. Schließen-Icon und System-Back brechen ab: **am Rezept ändert sich nichts**, kein Dialog.

Was erkannt wird: `recipeFrom` wie beim Hinzufügen (inkl. Rezeptseiten-Links im Text). Was übernommen wird:
- fehlen Zutaten → alle erkannten Zutaten (mit Originalzeilen → Mengen-Sticker); fehlen Schritte → alle erkannten Schritte;
- Portionen und Zeit nur, wenn sie bisher leer sind;
- Titel, Foto, Quelle, Favorit, Tags bleiben; vorhandene Zutaten/Schritte werden nie ersetzt;
- der eingefügte Text wird an „Originaltext“ (`rawText`) angehängt (Leerzeile davor, kein Zusatztext).

Zustände:

1. **Einfügen** – Titel „Rezepttext einfügen“.
   `bodyLarge`: „In „{Titel}“ fehlen Zutaten und Schritte. Kopiere sie aus dem Original und füge sie hier ein.“ (nur Schritte: „In „{Titel}“ fehlen die Schritte. …“; nur Zutaten: „… fehlen die Zutaten. …“)
   Outlined-Pille „Original öffnen“ (volle Breite; öffnet `sourceUrl`, Instagram über `instagramOpenUrl`).
   Feld „Rezepttext“ wie Manuell (Ecke 24, weiß, min. 8 Zeilen hoch / 3 Zeilen quer), leer vorbelegt, Supporting-Text „Zutaten und Schritte reichen – Formatierung egal.“
   **Fest unten** (`BottomButtons`, hebt sich mit der Tastatur): Tonal „Einfügen“ (liest Zwischenablage nur auf Tipp) + **Primär** „Rezept erkennen“ (breiter; deaktiviert, solange das Feld leer ist oder nur Leerraum enthält).
2. **Lädt** – eine Zeile wie §4.2 Lädt: Spinner 24 dp + „Rezept erkennen“, darunter Text-Button „Abbrechen“ (→ Einfügen, Text bleibt). Meist nur ein Blitzen; sichtbar, wenn eine Rezeptseite geladen wird.
3. **Vorschau** – Titel „Das wird ergänzt“. Weiße Karte wie Hinzufügen-Ergebnis (Pastell = Farbe *dieses* Rezepts, vorhandenes Foto als Sticker; ohne Foto nur Text): Titel `titleLarge`, Plattform, dann
   - beides fehlte: „8 Zutaten · 6 Schritte“; wurden Portionen/Zeit gefüllt, Zeile „2 Portionen · 15 Min“ (nur die gefüllten Werte). Darunter „Mit Sticker markiert ist, was wörtlich in deinem Text steht.“ (nur wenn Originalzeilen da), die ersten 4 Zutaten (`AmountRow`), „und {n} weitere“.
   - nur Schritte fehlten: „6 Schritte werden ergänzt, Zutaten bleiben“; darunter die ersten 3 Schritte (Nummer `titleLarge` primary, Text `bodyLarge`), „und {n} weitere“, dann „Deine {n} Zutaten bleiben, wie sie sind – Zutaten aus dem Text werden nicht übernommen.“ (zweiter Halbsatz nur, wenn der Text Zutaten enthielt).
   - nur Zutaten fehlten: „8 Zutaten werden ergänzt, Schritte bleiben“; Zutatenvorschau wie oben; „Deine {n} Schritte bleiben, wie sie sind – Schritte aus dem Text werden nicht übernommen.“
   - Kam es von einer Rezeptseite: zusätzlich der Hinweis aus §4.2 „Zutaten und Schritte von {host} – so wie dort veröffentlicht.“
   - Abschluss `bodyMedium onSurfaceVariant`: „Titel, Foto und Link bleiben. Dein Text kommt zum Originaltext dazu.“
   **Fest unten:** Tonal „Text ändern“ (→ Einfügen, Text bleibt) + **Primär** „Übernehmen“ → zurück zum Rezept, Snackbar „{was} ergänzt“: „8 Zutaten und 6 Schritte ergänzt“ / „6 Schritte ergänzt“ / „8 Zutaten ergänzt“.
4. **Fehler** – Titel „Rezepttext einfügen“; es ist der Einfügen-Zustand mit errorContainer-Fläche (Ecke 24, Padding 16, Warn-Icon) statt des Einleitungssatzes, Text bleibt im Feld, Buttons wie Einfügen.
   - Nichts erkannt: „Im Text steht kein Rezept.“ / „Kopiere die Beschreibung oder den Kommentar, in dem Zutaten oder Schritte stehen. Am Rezept hat sich nichts geändert.“
   - Nur Schritte fehlen, Text liefert keine: „Im Text stehen keine Schritte.“ / „Deine Zutaten bleiben, wie sie sind. Füge einen Text mit der Zubereitung ein.“
   - Nur Zutaten fehlen, Text liefert keine: „Im Text stehen keine Zutaten.“ / „Deine Schritte bleiben, wie sie sind. Füge einen Text mit den Zutaten ein.“
   Die Fläche verschwindet, sobald der Text geändert wird.

**Hinzufügen → Manuell (Nutzerentscheidung):** die Outlined-Pille heißt für alle Plattformen „Original öffnen“ und steht immer über dem Feld (bisher „Beitrag öffnen“ nur bei Instagram). Instagram-Hinweis: „Instagram hat die Beschreibung nicht herausgegeben. Öffne das Original, kopiere die Beschreibung und füge sie hier ein.“ Manuell übernimmt die festen Buttons unten aus 4.2a (ein Baustein für beide).

**TalkBack:** Block-Titel „Kein Rezept erkannt.“ ist Heading. Fehlerfläche `liveRegion = Polite` (wird beim Erscheinen vorgelesen), ebenso die Lädt-Zeile. Vorschau-Karte mit zusammengeführter Semantik („Scharfe Erdnuss-Nudeln, Instagram, 8 Zutaten, 6 Schritte“). Deaktiviertes „Rezept erkennen“ wird als „deaktiviert“ gelesen. Nach „Übernehmen“ wird die Snackbar vorgelesen; der Fokus liegt wieder auf dem Rezept. „Original öffnen“ verlässt die App (System kündigt den App-Wechsel an).

### 4.3 Rezept
1. Hero: Pastellfläche des Rezepts (276 dp + Statusleiste, unten 24 dp Ecken) mit großem Foto-Sticker (232 dp, −6°). Haben Zutaten Originalzeilen, klebt unten rechts über der Kante der Beleg-Sticker „Steht so im Original“ (Pille, primary, −3°). Darüber Zurück, Favorit (Herz) und Mehr-Menü auf weißen Scheiben (48 dp). Beim Scrollen wird die Bar `surface` und zeigt den Titel.
2. Titel `headlineMedium` (16 Rand, 28 oben).
3. Meta `bodyLarge onSurfaceVariant`: „TikTok · 25 Min · 5 von 6 Zutaten belegt“. Fehlt ein Wert, entfällt er samt Trenner.
4. Abschnitt „Zutaten“ (`titleLarge`) – in derselben Zeile rechts der **Portionen-Stepper**: eine Pille (`secondaryContainer`) mit zwei weißen runden Buttons „−“/„+“ und „4 Portionen“ dazwischen. Darunter bei Abweichung Text-Button „Original: 2“ zum Zurücksetzen.
5. Zutatenliste: Zeilen min. 48 dp, ganze Zeile toggelt (Abhaken bleibt Tipp). Aufbau: Checkbox · Mengenspalte (min. 72 dp, wächst mit Schrift) · 12 · Name `bodyLarge`. Menge mit Originalzeile = **Mengen-Sticker** (weiße Pille, Rand, −2°); ohne = schlicht `onSurfaceVariant`, und hinter dem Namen „von Hand ergänzt“ (nur wenn das Rezept überhaupt Originalzeilen hat). Abgehakt: 50 % Deckkraft, Name durchgestrichen. Mengen ohne Zahl („etwas Salz“): Spalte leer, Name trägt alles. Mengen als Brüche/Dezimal mit deutschem Komma („1,5 EL“, „½ TL“).
   **Originalzeilen:** unter der Liste Text-Button „Originalzeilen zeigen“ / „Originalzeilen ausblenden“ (nur wenn Zutaten eine Quellzeile haben). Eingeblendet steht unter der Zeile, bündig mit dem Namen, ein Zitat-Kasten (Ecke 24, weiß, Rand): die exakte Originalzeile in Monospace, in „…“, darunter „Originalzeile aus {Plattform}“. Warum so: ein Schalter statt Info-Icon pro Zeile (kein Rauschen, ein 48-dp-Ziel statt vieler), kein Long-Press (nicht auffindbar, für TalkBack schwer); die Zeile gehört zur zusammengeführten Semantik der Zutat und wird mit vorgelesen.
6. Abschnitt „Zubereitung“: nummerierte Schritte, Nummer `titleLarge` Unbounded in primary, links in 32-dp-Spalte; Text `bodyLarge`; 16 zwischen Schritten.
7. Text-Buttons untereinander: „Originalvideo öffnen“ · „Rezeptseite öffnen“ (nur wenn von einer Webseite) · „Originaltext“. Nur 8 dp über dem ersten (der 48-dp-Touchbereich ist Abstand genug; vorher wirkten 16 dp Schritt-Abstand + 16 dp Padding wie eine Lücke), dann 64 dp Luft. Kein `FlowRow` (≈ 8 KB APK für drei Links).

**Primär:** Extended FAB „Kochen“ (Icon „play“ – kein Funkeln), Pille, `primary`/`onPrimary`. Menü: „Bearbeiten“, „Teilen“, „Löschen“ (Löschen → Dialog „Rezept löschen?“ / „„{Titel}“ wird endgültig entfernt.“ / „Löschen“ · „Abbrechen“). Abhak-Status ist sitzungsweise und wird beim Verlassen nicht gespeichert.
**Fehlende Daten:** kein Bild → Hero schrumpft auf 80 dp Pastell (+ Statusleiste), ohne Sticker. Fehlen Zutaten oder Schritte, bietet das Rezept an, den kopierten Text nachträglich einzulesen (§4.2a). Drei Fälle:

- **Beides fehlt** → die Abschnitte „Zutaten“ und „Zubereitung“ (samt Portionen-Stepper) entfallen; an ihrer Stelle ein Block (Rand 16, oben 32, höchstens `contentMaxWidth` breit):
  `titleLarge` „Kein Rezept erkannt.“ (Heading) · 12 · `bodyLarge onSurfaceVariant` „Füge den kopierten Text ein. Snackable übernimmt Zutaten und Schritte daraus – Titel, Foto und Link bleiben.“ · 16 · **Primär** Filled Button „Rezepttext einfügen“ (volle Breite, 56 dp) · direkt darunter Text-Button „Selbst eintragen“ (→ Bearbeiten). Danach wie immer „Originalvideo öffnen“ / „Rezeptseite öffnen“ / „Originaltext“.
  Primäraktionen: Ohne Schritte gibt es keinen „Kochen“-FAB (hoch) und keinen „Kochen“-Button in der Bar (quer) → genau **eine** Primäraktion: „Rezepttext einfügen“. **Quer** (niedriger Screen) steht sie wie „Kochen“ als Filled Button in der Bar neben Zurück, weil sie unter dem Hero sonst unter der Falz läge (TEST Sprint 6); im Block bleibt dann ein Text-Button „Rezepttext einfügen“.
- **Nur Schritte fehlen** → unter „Zubereitung“: `bodyLarge` „Keine Schritte erkannt.“, darunter Text-Buttons untereinander: „Rezepttext einfügen“ (→ §4.2a) · „Schritte selbst eintragen“ (→ Bearbeiten; bisher „Schritte ergänzen“). Kein FAB → dieser Zustand hat **keine** Primäraktion (Ausnahme, §7).
- **Nur Zutaten fehlen** → unter „Zutaten“ (ohne Portionen-Stepper, es gibt nichts zu skalieren): `bodyLarge` „Keine Zutaten erkannt.“, darunter Text-Buttons „Rezepttext einfügen“ · „Zutaten selbst eintragen“. „Originalzeilen zeigen“ entfällt. FAB „Kochen“ bleibt die Primäraktion.

Die Text-Buttons tragen das Objekt im Namen („Schritte selbst eintragen“), weil TalkBack sie auch einzeln vorliest.

### 4.4 Kochmodus
Vollbild auf Kochmodus-Grund (`snack.cook`, warmes Gelb / tiefes Oliv), `FLAG_KEEP_SCREEN_ON`, Systemleisten bleiben. Gutter 24.
**Regel: Der Schritttext scrollt nie** – nicht hochkant, nicht quer, nicht bei 200 % Schrift (Sprint 4, Nutzerwunsch: beim Kochen hat man keine Hand zum Scrollen frei).
1. Kopf: Schließen-Icon links, daneben der Rezeptname (`titleSmall`, einzeilig).
2. **Die Ziffer ist der Fortschritt:** „2“ in `cookStepNumber` (96 sp, primary) + „von 7“ (`titleLarge onSurfaceVariant`), die Ziffer bleibt die Schrittnummer des Rezepts. Ist der Schritt geteilt (5.), darunter eine zweite Zeile „Teil 1 von 2“ im selben Stil; ungeteilte Schritte haben keine. Die Ziffernzeile bricht nie um („101 von 105“ bleibt einzeilig, notfalls kleiner). TalkBack: „Schritt 3 von 7, Teil 1 von 2“. Kein Fortschrittsbalken.
3. Mitte: Schritttext `cookStep` = Instrument Sans 600, **max. 30 sp, min. 24 sp** (`Sizes.cookStepMax/Min`), Zeilenhöhe 1,333 em (wächst mit der Größe mit), `Hyphens.Auto`, `LineBreak.Paragraph`, Farbe `onSurface`. Jede Seite nimmt die größte Größe, die passt (`BasicText` mit `TextAutoSize.StepBased(24.sp, 30.sp, 0.25.sp)`). Warum 24 sp: x-Höhe ≈ 1,9 mm, aus ~75 cm Kochabstand noch lesbar; kleiner wird geteilt, nicht geschrumpft.
4. Fuß (fest): zwei Pillen, je halbe Breite, 72 dp hoch, Abstand 12: weiß „Zurück“ (nur auf der allerersten Seite **ausgeblendet**, Platz bleibt leer) · **Primär** „Weiter“ → nächste Seite; „Fertig“ erst auf der letzten Seite des letzten Schritts.
5. **Teilen:** Passt ein Schritt auch mit 24 sp nicht ins Textfeld (gemessen mit `rememberTextMeasurer` im tatsächlichen Platz), wird er auf mehrere Pager-Seiten verteilt:
   - Grenzen: Satzende (`.` `!` `?`, dann Leerraum und Großbuchstabe) oder Zeilenumbruch. Kein Satzende nach Abkürzungen (`ca.` `z. B.` `bzw.` `evtl.` `ggf.` `usw.` `Min.` `Std.` `EL.` `TL.` `Nr.`) oder nach Ziffer + Punkt.
   - So wenige Seiten wie möglich, Sätze in Reihenfolge, die längste Seite möglichst kurz.
   - Passt ein einzelner Satz nicht, Teilung an der letzten passenden Wortgrenze (bevorzugt nach Komma/Semikolon), nie im Wort.
   - Kein Zeichen wird ergänzt oder gestrichen: die Seiten zusammen ergeben den Schritt (bis auf Leerraum). Snackable erfindet nichts.
6. **Quer** (`isShortScreen`): links eine Spalte von 176 dp (`Sizes.cookRail`): oben Schließen, darunter Ziffer (96 sp) und „von 7“ / „Teil 1 von 2“ untereinander. Rechts der Text (oben und rechts 24 dp Rand, höchstens `contentMaxWidth` breit). Fuß über die ganze Breite wie hochkant. Quer kein Rezeptname. `cookStepNumberCompact` entfällt.
7. Drehen oder Schriftgröße ändern: Seiten werden neu berechnet; man bleibt im selben Schritt, auf der Seite mit dem ersten Satz der vorherigen Seite.
8. TalkBack: Fortschritt und Seitentext sind `liveRegion = Polite` und werden nach Weiter/Zurück vorgelesen.
Wischen horizontal = `HorizontalPager` (über alle Seiten). „Fertig“ → **Abschluss-Seite** (gleicher Grund, Ziffer weg): gestrichelter Kreis mit Kamera (200 dp, quer 120 dp neben dem Text), „Guten Appetit!“ (`headlineMedium`), „Wie ist es geworden? Ein Foto von deinem Teller wird das Bild dieses Rezepts.“, Text-Button „Aus der Galerie wählen“. Fuß wie oben: weiß „Fertig“ · **Primär** „Foto machen“ (System-Kamera per `TakePicture`, keine Kamera-Berechtigung; ohne Kamera-App → Galerie). Das Foto wird sofort das Rezeptbild (kein Speichern nötig) und erscheint als Sticker; danach weiß „Neues Foto“ · **Primär** „Fertig“. Warum hier: das Essen steht gerade auf dem Tisch, also ist das der natürliche Moment für ein eigenes Foto statt des Video-Bilds.

### 4.5 Bearbeiten
Vollbild-Dialog-Muster: Top-App-Bar mit Schließen-Icon, Titel „Rezept bearbeiten“, **Primär:** Pillen-Button „Speichern“ in der Bar (rechts). Inhalt: Outlined-Felder auf Weiß (`snackFieldColors`), einzeilige als Pille, Schritte mit Ecke 24 (Formregeln 2.4):
0. Pastellfläche des Rezepts (Ecke 24) mit Foto-Sticker 72 dp + Tonal-Pille „Foto ändern“ → System-Photo-Picker (`PickVisualMedia`, nur Bilder, keine Berechtigung). Das Bild wird als mittiges Quadrat (max. 720 px, WebP) gespeichert und erst mit „Speichern“ übernommen; unlesbar → Fehlertext „Das Foto konnte nicht gelesen werden.“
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
5. **Kochmodus:** Pager-Wisch folgt dem Finger; die Ziffer springt mit.
„Animationen entfernen“ (Animator-Scale 0) → sofortige Schnitte; Compose respektiert das, nichts selbst übersteuern.

## 6. Barrierefreiheit

- Touch-Ziele ≥ 48 × 48 dp, ≥ 8 dp Abstand; Kochmodus-Buttons 72 dp.
- Content Descriptions (deutsch) für alle Icon-Buttons: „Zurück“, „Schließen“, „Weitere Optionen“, „Eine Portion weniger“, „Eine Portion mehr“, „Zutat entfernen“, „Schritt entfernen“. Thumbnails/Hero = dekorativ (`null`), weil der Titel daneben steht.
- Zutatenzeile: `Modifier.toggleable(role = Role.Checkbox)` mit zusammengeführter Semantik → TalkBack liest „200 Gramm Feta, aktiviert“. Abschnittstitel `semantics { heading() }`.
- Stepper meldet Änderung per `liveRegion`: „4 Portionen“.
- Schrift bis 200 %: keine festen Höhen an Textcontainern; Mengenspalte nur `widthIn(min)`; ab fontScale ≥ 1.5 Bibliothek einspaltig und Zutatenmenge über dem Namen; Kochmodus scrollt nie: verkleinert bis 24 sp, dann teilt er an Satzgrenzen (4.4), Buttons bleiben fix; Top-Bar-Titel einzeilig mit Ellipse. Mit 200 % testen (`adb shell settings put system font_scale 2.0`).
- Farbe nie allein: abgehakt = Checkbox + Durchstreichung; Fehler = Icon + Text.
- Dunkles Theme ist eigener Pass (Werte oben), kein Invertieren; beide Themes auf Emulator + Gerät prüfen.

## 7. Selbstprüfung (impeccable / taste)

| Check | Ergebnis |
|---|---|
| Eine primäre Aktion je Screen | Bibliothek FAB · Hinzufügen je Zustand ein Filled Button · Detail FAB · Kochmodus „Weiter“ · Bearbeiten „Speichern“ · Rezepttext einfügen „Rezept erkennen“ bzw. „Übernehmen“ ✔ – **Ausnahme:** Rezept ohne Schritte, aber mit Zutaten hat keine Primäraktion (Kochen geht nicht, Ergänzen ist Nebensache); ohne Zutaten und Schritte ist „Rezepttext einfügen“ Filled. |
| ≤ 3 Schriftgrößen je Ansicht | ✔ (gefixt: Bibliothek ohne Großtitel; Meta im Detail auf 16 statt 14; Buttons 16) |
| Spacing nur aus Skala | ✔ – einzige Ausnahmen sind Komponentengrößen in `Sizes` (72/56/96/280), keine Abstände |
| Ein Akzent, abgeleitete Stufen | ✔ secondary/tertiary neutral |
| Kontrast AA | ✔ Tabelle 2.1, hell + dunkel |
| Rahmen nur als letztes Mittel | ✔ Tonstufen; Outline nur an Feldern |
| Schatten ≤ 2 Ebenen | ✔ FAB, modale Flächen |
| Kein Kicker/Eyebrow, keine Karten-Raster aus Icon+Titel+Text | ✔ (gefixt: Leerzustand ohne Illustration, Anleitung als Text) |
| Kein Emoji/Sparkle/Lila/Glas/Verlauf | ✔ (gefixt: Hero-Bar ohne Scrim-Verlauf, Tonal-Buttons stattdessen) |
| Leer/Lade/Fehler-Zustände | ✔ je Screen; kein Foto = Pastellfläche ohne Sticker |
| Disabled-Kontrast | ✔ seit Sprint 6: deaktivierte Filled Buttons mit Text onSurface 55 % (3,6 hell / 4,8 dunkel statt 2,3 / 3,1 nach Messung DESIGN). Kochmodus „Zurück“ auf der ersten Seite bleibt ausgeblendet. |
| Eigene Display-Schrift? | Ja: Unbounded gebündelt (OFL, Latin-Subset, keine Abhängigkeit), nur für Namen/Titel (2.2) |

## 8. README-Hero (stageshow-Spezifikation, noch nicht bauen)

**Medium:** Standbild, PNG @2x, zwei Varianten (hell/dunkel) per `<picture>` mit `prefers-color-scheme`, mittig im README, angezeigt mit `width="520"`.
**Bühne:** 520 × 520 Design-px, transparent (die GitHub-Seite ist der Grund – keine Platte, kein Farbfeld), `overflow: hidden`.
**Layout:** „Phone gepinnt von oben“ + ein Satellit. Hero = `Phone frame="android"` (Pixel, 412 dp Screen) auf 0,8 skaliert (≈ 330 px breit), links bei 150, oben Gutter 40, läuft unten ~35 % aus der Bühne (Crop fällt in die Zubereitung – nur Füllinhalt wird angeschnitten). Ein Gutter: 40 px an jeder sichtbaren Kante. Flach, frontal, keine Neigung. Statusleiste kommt vom Phone, nicht gezeichnet.
**Screen im Phone (fidelity realistic, Light- bzw. Dark-Tokens aus 2.1, Schriften aus 2.2):** Rezept-Detail exakt nach 4.3 – Pastell-Hero mit Foto-Sticker, Titel „Cremige Feta-Pasta“, Meta „TikTok · 25 Min“, „Zutaten“ + Stepper „4 Portionen“, fünf Zutatenzeilen: „400 g Pasta“, „200 g Feta“ (abgehakt), „500 g Kirschtomaten“, „2 Zehen Knoblauch“, „3 EL Olivenöl“; danach „Zubereitung“ mit Schritt 1 als Text, angeschnitten. Extended FAB „Kochen“ sichtbar unten rechts innerhalb des Crops. Echte Wörter: Titel, Meta, Portionen, Zutaten, FAB (≈ 7 Strings); der Schritttext darf Bars sein.
**Satellit:** eine kleine Karte (220 × ~88, Ecke 24, `--ss-shadow-satellite`, surface) straddelt die linke Phone-Kante, halb außen, auf Höhe des unteren Hero-Fotos – sie deckt nur Foto, keinen Text. Inhalt: Link-Icon + „vm.tiktok.com/…“ (Rest als Bar), darunter Häkchen in primary + „Rezept erkannt“. Erzählt: Link rein → Rezept raus. Kein Plattformlogo, keine Fantasie-Marke.
**Bild:** echtes eigenes Foto der Pasta (4:3, warm, Tageslicht) – vom Nutzer zu liefern; kein generiertes Bild, kein Stock mit Wasserzeichen.
**Bau:** Gold-Beispiel `phone-touch` (Phone-Crop) + `static-card` (Satellit) kopieren, auf Snackable-Tokens umstellen, Standbild mit `node scripts/film.mjs … --still` filmen, `framing:`/`cut by the crop:`-Zeilen auf null bringen, neben das Gold-Still halten. Ausgabe: `docs/hero-light.png`, `docs/hero-dark.png`.
**Verboten im Hero:** Funkeln, Lila, Verläufe, Platte hinter dem Phone, zweites Phone, Marketing-Text im Bild.
