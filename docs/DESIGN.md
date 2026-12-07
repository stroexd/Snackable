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

**Kontraste Sprint 7** (WCAG 2.x, berechnet mit `contrast.js` aus Theme.kt; nach der Umsetzung aus den Screenshots nachzumessen, Retro S5-3):
| Paar | Hell | Dunkel |
|---|---|---|
| „Ohne Rezept“-Marke: onSurface auf surfaceContainerLow | 17.6 | 14.7 |
| Marke: Fläche auf Pastell (min. über 6 Töne; nicht nötig, der Text trägt) | 1.16 | 1.12 |
| Lädt-Kachel: gestrichelter Kreis onSurfaceVariant 60 % auf Pastell (min., dekorativ, der Text trägt) | 2.46 | 3.37 |
| Lädt-Kachel: Meta onSurfaceVariant auf Karte | 7.0 | 7.9 |
| Pille „Entdecken“: primary (Text/Icon) auf surface | 4.69 | 7.28 |
| Pille „Entdecken“: Rand outline auf surface (Control ≥ 3) | 4.11 | 4.65 |
| Plattform-Knöpfe: onSecondaryContainer auf secondaryContainer | 14.6 | 11.9 |
| Plattform-Knöpfe: Fläche auf surface (der Text trägt, wie alle Tonal-Buttons) | 1.15 | 1.37 |
| Plattform-Knopf deaktiviert: onSurface 55 % auf 10-%-Fläche (12 %) | 3.67 (3.60) | 4.94 (4.78) |
| Suchfeld fokussiert: Rand + Label primary auf Karte | 4.93 | 6.57 |
| Suchfeld: Label/Icon onSurfaceVariant auf Karte | 7.0 | 7.9 |
| Schrittnummern: primary auf surface | 4.69 | 7.28 |
| Schritttext + Inline-Icons: onSurface auf surface | 16.7 | 16.2 |
| Instagram-Hinweis: onSurfaceVariant auf surface | 6.6 | 8.8 |
| Spinner (Kachel, Detail): primary auf surface / auf Pastell (min.) | 4.69 / ≥ 3.8* | 7.28 / ≥ 5.4* |
| Custom-Tab-Toolbar: Chrome-Icon #1F1F1F bzw. #E3E3E3 (Annahme) auf surface | 15.7 | 14.6 |

\* Spinner auf Pastell: hell primary #D03812 auf den sechs Tönen 3.80–4.24 (min. #FFD9D9), dunkel #FF7A55 5.47–5.87 (min. #3A2721). Alle liegen über 3 (Control).
Alle Textpaare ≥ 4.5, Controls ≥ 3. Unter 3 liegen nur Flächen ohne Informationsgehalt, die Text oder Rand tragen. Nach der Umsetzung aus den Roborazzi-Screenshots nachmessen (Retro S5-3), besonders die deaktivierten Tonal-Knöpfe: material3 kann die Tonal-Fläche anders als die Filled-Fläche zeichnen.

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

Ein Ziel (Bibliothek) – keine Navigation Bar, **keine Einstellungen** (es gibt nichts einzustellen; Hell/Dunkel folgt dem System). Bibliothek ist Start; alles andere ist Stack mit Top-App-Bar + System-Back (Predictive Back an). Edge-to-edge mit Insets (Status, Navigation, IME). Teilen aus TikTok/YouTube/Instagram speichert seit Sprint 7 sofort (Toast, kein Screen von Snackable, Auflage A2). **Entdecken** (§4.7) ist ein Stack-Screen, erreichbar über die Pille in der Bibliothek.

## 4. Screens

Je Screen genau **eine** primäre Aktion (Filled Button oder FAB). Alles andere Tonal/Text/Icon.

### 4.1 Bibliothek
Oben → unten:
1. Wortmarke „snackable.“ (Punkt in primary), darunter Suchfeld als Pille (weiß, 1-dp-Rand `outlineVariant`), Platzhalter „Rezepte und Zutaten durchsuchen“, darunter Filter-Pillen „Alle {n}“ / „Favoriten“ (nur mit Rezepten). Das Feld bekommt **beim Start keinen Fokus** (auch nicht bei Tastatur-/D-Pad-Start: der erste Fensterfokus liegt auf dem Inhaltsrahmen), die Tastatur erscheint erst auf Tipp.
2. Raster, Kacheln mindestens 160 dp breit (`Sizes.tileMinWidth`): hochkant 2 Spalten, quer und auf Tablets mehr; 1 Spalte bei < 360 dp Breite oder fontScale ≥ 1.5. Abstand 12. Kachel = Ecke 24: oben 156 dp Pastellfläche des Rezepts mit rundem Foto-Sticker (136 dp, −4°), Favorit als Herz auf weißer Scheibe oben rechts; darunter weiß, Padding 12: Name `titleMedium` (max. 2 Zeilen, Ellipse; Umbruch `LineBreak.Heading` + `Hyphens.Auto`, also nur zwischen Wörtern, nach Bindestrichen oder an Silbengrenzen mit Trennstrich – nie mitten im Wort ohne Trennstrich), Meta `bodySmall onSurfaceVariant`: „TikTok · 25 Min“. Ganze Kachel klickbar.
3. Sortierung: zuletzt hinzugefügt zuerst.

**Einstieg „Entdecken“** (Sprint 7, Auflage der Freigabe): In der Zeile der Wortmarke steht rechts eine **Outlined-Pille „Entdecken“**: 40 dp hoch mit 48-dp-Touchbereich, Rand 1 dp `outline`, Icon Kompass 18 dp und Text `labelLarge`, beide in `primary`. Padding 12 links und 16 rechts, Abstand 8 zwischen Icon und Text. Die Pille ist **sekundär**, der FAB „Rezept hinzufügen“ bleibt die einzige Primäraktion. Sie führt zu §4.7 (Stack-Screen über der Bibliothek).
Warum hier: Die Bibliothek hat keine Top-App-Bar, und die Wortmarkenzeile hat rechts freien Platz. Dort ist der Einstieg ohne Scrollen sichtbar, hoch wie quer, auch im Leerzustand, und kollidiert nicht mit dem FAB. Ein zweiter FAB oder ein Speed-Dial würde die Regel „eine Primäraktion“ brechen. Ein Hinweis nur im Leerzustand wäre bei gefüllter Bibliothek nicht mehr auffindbar. Das Suchsymbol scheidet aus, weil es direkt darunter schon für die lokale Suche steht. Deshalb der Kompass.
Ab fontScale ≥ 1.5 (dieselbe Schwelle wie „einspaltig“) rutscht die Pille in eine eigene Zeile unter die Wortmarke, linksbündig, 8 dp Abstand.

**Primär:** Extended FAB „Rezept hinzufügen“ (Icon Plus), `primary`/`onPrimary` wie alle FABs (2.1). Kollabiert beim Scrollen zum normalen FAB.
**Kachel-Zustände** (zusätzlich zu Punkt 2; Sprint 7, Quick-Save):
- **Lädt** (Eintrag gespeichert, Laden läuft). Pastellfläche: ein leerer Sticker-Platz, also ein gestrichelter Kreis 136 dp (2 dp, Strich 10/8 wie im Leerzustand, Farbe `onSurfaceVariant` 60 %), in der Mitte `CircularProgressIndicator` 24 dp in `primary`. Name = Platzhaltertitel „TikTok-Video“ / „YouTube-Video“ / „Instagram-Video“, Meta `bodySmall onSurfaceVariant` „Rezept wird geladen…“. Die Kachel ist klickbar und öffnet das Rezept im Zustand „lädt“ (§4.3). Steht ganz oben, weil sie zuletzt hinzugefügt wurde. Warum der Spinner trotz „Laden: kein Spinner“: Jene Regel gilt für das Laden der *Liste* (Skelett). Hier lädt *ein* Eintrag, und quer liegt die Meta-Zeile ungescrollt unter der Falz (Mockup `a_bibliothek_quer_*`). Der Kreis allein sähe nach „kein Bild“ aus.
- **Ohne Rezept** (Laden fertig, weder Zutaten noch Schritte, auch nach Fehler oder Prozesstod). Oben links auf der Pastellfläche liegt eine **Marke**: Pille 24 dp hoch, Fläche `surfaceContainerLow`, Text „Ohne Rezept“ `bodySmall` 600 `onSurface`, Padding 10 horizontal, 8 dp vom Rand. Sie ist das Gegenstück zur Favoriten-Scheibe oben rechts. Kein Sticker, also keine Neigung und kein Schatten, denn ein Sticker bedeutet „Beleg“. Foto und Titel wie gewohnt, falls geladen. Sonst bleibt der Platzhaltertitel und es erscheint „Kein Vorschaubild“. Meta unverändert („Instagram“, „TikTok · 25 Min“).
  Nur „Schritte fehlen“ oder nur „Zutaten fehlen“ bekommen **keine** Marke. Die Marke gilt nur, wenn beides fehlt, damit sie zu „Kein Rezept erkannt.“ im Detail passt. Auch alte Einträge, bei denen beides fehlt, bekommen sie.
- **Filter-Chip „Ohne Rezept“: nicht in S7** (siehe offene Punkte, Nr. 3).

**Ohne Foto:** nur die Pastellfläche mit „Kein Vorschaubild“ (`bodySmall onSurfaceVariant`), kein Buchstabe, kein Emoji.
**Leer:** zwei gestrichelte Kreise als leere Sticker-Plätze, darunter `headlineMedium` „Noch keine Rezepte“ · `bodyLarge onSurfaceVariant` „Entdecke Kochvideos im Browser und speichere sie mit einem Tipp. Oder teile ein Video aus TikTok, Instagram oder YouTube mit Snackable oder füge den Link hier ein. Übernommen wird nur, was in der Beschreibung steht.“ (Auflage A4: „einfügen“ bleibt, weil das Einfügen im Hinzufügen-Screen weiter geht.) FAB und die Pille „Entdecken“ bleiben sichtbar.
**Platzhaltertitel** sind durchsuchbar wie normale Titel, es gibt keine Sonderregel.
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


**Zustand „lädt“ (Sprint 7, Quick-Save):**
- Hero: wie „kein Bild“, also 80 dp Pastell plus Statusleiste, ohne Sticker. Scheiben: Zurück, Favorit, Mehr.
- Titel `headlineMedium` = Platzhaltertitel („TikTok-Video“), Meta `bodyLarge onSurfaceVariant` = nur die Plattform.
- Block (Rand 16, oben 32, höchstens `contentMaxWidth`): Zeile aus Spinner 24 dp `primary`, 12 Abstand, `bodyLarge onSurface` „Rezept wird geladen…“. Darunter 8, dann `bodyLarge onSurfaceVariant` „Das dauert meist nur ein paar Sekunden. Du kannst die App solange verlassen.“
- Dann ein Text-Button „Originalvideo öffnen“ (8 oben). „Originaltext“ entfällt, weil noch keiner da ist.
- **Keine Primäraktion** (kein „Kochen“, kein „Rezepttext einfügen“). Das ist eine Ausnahme wie „nur Schritte fehlen“ (§7).
- Menü: nur „Teilen“ und „Löschen“. „Bearbeiten“ ist ausgeblendet, solange geladen wird, damit Laden und Bearbeiten nicht gegeneinander schreiben (Freigabe Nr. 6).
- Ist das Laden fertig, wechselt der Inhalt per Crossfade 250 ms in den normalen Zustand bzw. in „Ohne Rezept“. Es gibt keine Snackbar und keinen Fokuswechsel.
- Quer gibt es nichts Besonderes, denn ohne Foto ist der Hero nur 80 dp hoch und der Block liegt ungescrollt sichtbar (Mockup `c_rezept_laedt_quer_*`).

**Ohne Rezept:** Das ist genau der Sprint-6-Fall „Beides fehlt“ (Block „Kein Rezept erkannt.“, Primär „Rezepttext einfügen“, quer in der Bar). Es gibt nichts Neues. Bei einem Platzhaltertitel lautet §4.2a entsprechend „In „TikTok-Video“ fehlen Zutaten und Schritte. …“. Das ist akzeptiert, der Titel lässt sich über „Bearbeiten“ ändern.
---
**Ohne Rezept:** Das ist genau der Sprint-6-Fall „Beides fehlt“ (Block „Kein Rezept erkannt.“, Primär „Rezepttext einfügen“, quer in der Bar), neu ist nur die Marke auf der Kachel (§4.1). Bei einem Platzhaltertitel lautet §4.2a „In „TikTok-Video“ fehlen Zutaten und Schritte. …“. Das ist akzeptiert, der Titel lässt sich über „Bearbeiten“ ändern.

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

### 4.7 Entdecken

Stack-Screen über der Bibliothek, `Screen.Discover` (Wechsel wie alle Screens: Crossfade). Top-App-Bar mit Zurück-Pfeil, Titel „Entdecken“ (`titleLarge`). Der Inhalt scrollt, Insets wie §4.2 (Status, Navigation, IME).

**Hoch, von oben nach unten** (Rand 16, oben 8):
1. **Suchfeld**: `OutlinedTextField` als Pille (`snackFieldColors`), Label „Suchbegriff“, vorbelegt „Rezept“, führendes Icon Lupe (`onSurfaceVariant`), dahinter Icon-Button ✕ „Suchbegriff löschen“ (nur bei nicht leerem Feld). Einzeilig, `imeAction = Done` (schließt nur die Tastatur). **Kein Autofokus**: Die Tastatur erscheint erst auf Tipp, weil „Rezept“ meist schon passt und ein Tipp auf die Plattform reicht. Der Begriff bleibt für die Laufzeit des Prozesses erhalten (ViewModel) und startet nach einem Neustart wieder mit „Rezept“.
2. 16 Abstand, dann **drei Plattform-Knöpfe** untereinander, Tonal-Pillen (`secondaryContainer`) über die volle Breite, 56 dp hoch, Abstand 8: „Auf YouTube suchen“, „Auf TikTok suchen“, „Auf Instagram suchen“. Reihenfolge: YouTube und TikTok gehen ohne Anmeldung, Instagram nicht. Keine Plattform-Logos und keine Markenfarben.
   Ist das Feld leer oder enthält nur Leerraum, sind alle drei deaktiviert (Text `onSurface` 55 % wie `PrimaryButton`).
   **Keine Primäraktion als Filled Button.** Drei gleichrangige Ziele, und ein Filled-Knopf würde eine Plattform bevorzugen. Das ist eine Ausnahme wie in §7.
3. Direkt darunter (8, Einzug 4) `bodyMedium onSurfaceVariant`: „Instagram sucht nach #{tag} und braucht eine Anmeldung.“. `{tag}` ist live der normalisierte Hashtag (siehe unten). So sieht man vor dem Tipp, dass aus „schnelle Pasta“ „#schnellepasta“ wird.
4. 32 Abstand, Abschnitt **„So geht’s“** (`titleLarge`, Heading), 12 Abstand, drei nummerierte Schritte im Baustein der Zubereitung (Nummer `titleLarge` Unbounded `primary` in 32-dp-Spalte, Text `bodyLarge onSurface`, 16 zwischen den Schritten):
   1. „Wähle eine Plattform. Die Suche öffnet sich im Browser – scroll durch die Videos wie gewohnt.“
   2. „Gefällt dir ein Rezept, tippe oben auf [Icon Lesezeichen+] „Rezept speichern“. Du kannst sofort weiterscrollen.“
   3. „Snackable lädt das Rezept im Hintergrund. Mit [Icon ✕] kommst du zurück – deine Videos stehen in der Bibliothek.“
   Die Icons stehen inline mit 20 dp in `onSurface`, im Text als `InlineTextContent` (bzw. `appendInlineContent`). Für TalkBack ersetzt ein Alternativtext sie (siehe unten). Sie zeigen genau das Symbol, das Chrome in der Toolbar anzeigt, weil der Aktionsknopf dort *nur* als Icon erscheint.

**Quer** (`isShortScreen`): zwei Spalten. Links 400 dp mit Suchfeld, drei Knöpfen und Instagram-Hinweis. Rechts (Rest, höchstens `contentMaxWidth`) „So geht’s“. Beide Spalten oben bündig, Rand 16. So liegen Feld und alle drei Knöpfe ungescrollt sichtbar (Mockup `b_entdecken_quer_*`: 24 + 64 + 8 + 56 + 16 + 184 + 8 + 40 = 400 ≤ 412). Bei großer Schrift scrollen beide Spalten gemeinsam.

**Tastatur offen (hoch):** Feld, alle drei Knöpfe und der Hinweis bleiben über der Tastatur sichtbar (Mockup `b2_*`). „So geht’s“ wird verdeckt, das ist in Ordnung. Quer mit Tastatur ist die Lage unsicher (Vollbild-Eingabe des IME). Das gehört auf die Gerätetest-Liste, siehe `docs/DEVICE_CHECK.md`.

**Ziele** (laut Entscheidung §1.3; `{q}` = getrimmter Begriff, URL-kodiert):
- YouTube `https://m.youtube.com/results?search_query={q}+shorts`
- TikTok `https://www.tiktok.com/search?q={q}`
- Instagram `https://www.instagram.com/explore/tags/{tag}/` mit `{tag}` = Begriff in Kleinbuchstaben, ohne Leerraum, nur Buchstaben (inkl. Umlaute/ß), Ziffern und `_`. Bleibt nichts übrig, sind die Knöpfe wie bei leerem Feld deaktiviert.

### Custom Tab (Browser-UI, nur diese Vorgaben)
Intent `ACTION_VIEW` mit den Custom-Tab-Extras ohne `androidx.browser` und gesetztem Browser-Paket (AC 1: nicht die Plattform-App).
- **Toolbar-Farbe** = `surface` (hell `#FFF8F1`, dunkel `#17110D`), per Farbschema-Parametern für hell/dunkel (`COLOR_SCHEME_SYSTEM` + `COLOR_SCHEME_PARAMS` für LIGHT/DARK). Gleicher Wert als Farbe der Navigationsleiste. Chrome wählt Icon- und Textfarbe selbst. Die Creme-Luminanz von 0,95 und die dunkle von 0,006 liegen weit weg von der Umschaltschwelle, die Wahl ist also eindeutig. Entscheidung (Freigabe Nr. 1): `surface`, nicht Tomate, denn bei Lachs wäre die Icon-Farbe unsicher und eine schreiende Leiste über jedem Video widerspricht „wie gewohnt scrollen“.
- **Aktionsknopf**: Icon „bookmark_add“ (Material Symbols, Apache 2.0, Outline), als Vektor in `res/drawable/ic_save_recipe.xml` und zur Laufzeit als **Bitmap 24 × 24 dp** (× Dichte) gezeichnet (Freigabe Nr. 2: Lesezeichen+, weil Herz und Plus in der App schon belegt sind), einfarbig schwarz auf transparentem Grund, mit `TINT_ACTION_BUTTON = true`, damit Chrome es passend zur Toolbar einfärbt. **Beschreibung „Rezept speichern“** (Long-Press-Tooltip und TalkBack). Der PendingIntent ist ein expliziter Broadcast (`PendingIntent.getBroadcast`, mutable, Auflage A2): kein Screen, der Tab bleibt offen. Chrome liefert die aktuelle URL mit.
- **URL-Leiste nicht ausblenden** (`ENABLE_URLBAR_HIDING = false`), sonst verschwindet der Knopf beim Scrollen.
- Titel anzeigen (`TITLE_VISIBILITY = SHOW_PAGE_TITLE`), damit man sieht, welches Video gespeichert würde. Schließen-✕ bleibt Standard und führt zurück zu „Entdecken“.
- **Menüeintrag „Rezept speichern“** mit demselben PendingIntent (Auflage A3): der einzige *beschriftete* Weg, falls das Icon nicht erkannt wird oder der Browser den Knopf nicht zeigt. Kein Warmup, keine Session (null-Binder unter `EXTRA_SESSION`, nur als Kennzeichen eines Custom Tabs).
- Ohne Custom-Tab-Browser öffnet der normale Browser. Dann gibt es keinen Knopf, Speichern geht nur über „Teilen“ (Entscheidung §2). Ein Hinweis in der UI entfällt.

### Toasts (System-Toast, `Toast.LENGTH_SHORT`, final)
| Anlass | Text |
|---|---|
| Video gespeichert (Aktionsknopf oder Teilen) | **In Snackable gespeichert** |
| Dieselbe Video-ID existiert schon (auch während sie noch lädt) | **Schon gespeichert** |
| Aktionsknopf auf einer Seite ohne Video (URL ist kein von Snackable erkanntes Video, Auflage A1) | **Öffne zuerst ein Video** |
| Teilen ohne unterstützten Link | **Kein Video von TikTok, Instagram oder YouTube** |

Kein Punkt am Ende (Toast = kurze Meldung, wie „Rezept gespeichert“). „Ist ein Video“ heißt `detectPlatform(url) != null` (Links.kt): YouTube `/watch?v=`, `/shorts/`, `youtu.be`, TikTok `/@…/video/…`, `vm.`/`vt.`, Instagram `/p/`, `/reel/`, `/reels/`. Android ab 12 zeigt das App-Icon neben dem Text, deshalb steht „Snackable“ nur in der ersten Meldung. Die Darstellung übernimmt das System.

### Debug-only „Embed-Spike“ (kein Mockup, nur Debug-Build)
- Nur im Debug-Build: eigene Activity in `src/debug` mit eigenem Launcher-Eintrag „Embed-Spike“. Kein Einstieg in der App-UI, dadurch keine Wirkung auf Release und APK-Budget.
- Top-App-Bar „Embed-Spike“, darunter `PrimaryTabRow` mit drei Tabs **YouTube · TikTok · Instagram**. Es lebt immer nur eine WebView (der aktive Tab), passend zu „höchstens ein Player“ in S8.
- Je Tab, von oben nach unten (Rand 16, Abstand 8):
  1. Feld „Video-ID oder Link“, vorbelegt mit einer festen Test-ID je Plattform.
  2. Zeile mit kleinen Knöpfen (Tonal, 40 dp): „Laden“ · „Play“ · „Pause“ · „Stumm“. Bei Instagram nur „Laden“, weil es nicht von außen steuerbar ist.
  3. WebView im Format 9:16, Breite = Inhaltsbreite, höchstens 60 % der Bildschirmhöhe (quer: links WebView, rechts Steuerung und Log).
  4. **Statuszeile** `bodyMedium` Monospace: „Zustand: playing · Fehler: – · Referer: https://app.snackable…“ (YouTube: `onStateChange`/`onError`-Codes; TikTok: `onPlayerReady`/`onStateChange`/`onPlayerError`; Instagram: „oEmbed geladen“ / HTTP-Fehler).
  5. Log der letzten 10 Ereignisse mit Uhrzeit (Monospace 13 sp), darunter Text-Button „Log kopieren“ (für den Gerätetest-Bericht).
- Optik: Standard-M3 mit Snackable-Theme, keine Sticker, keine eigene Gestaltung. Keine TalkBack- und Kontrastpflicht über das Theme hinaus.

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

**Sprint 7 (Entdecken, Quick-Save):**
- Pille „Entdecken“: Rolle Button, Name „Entdecken“ (das Icon ist dekorativ, `null`).
- Kachel lädt, zusammengeführt: „TikTok-Video, Rezept wird geladen“. Der Spinner ist dekorativ, sein Zustand steckt im Text. Kachel „Ohne Rezept“: „Knusprige Ofen-Kichererbsen …, Instagram, ohne Rezept“. Die Marke liegt in der zusammengeführten Semantik der Kachel, nicht als eigenes Fokusziel. Favorit wie bisher.
- Entdecken (§4.7): Top-Bar-Titel ist Heading. „So geht’s“ ist Heading. Schritte werden je als ein Knoten mit Nummer gelesen („1, Wähle eine Plattform …“). Die Inline-Icons haben Alternativtexte: „Lesezeichen-Symbol“ in Schritt 2, „Schließen-Symbol“ in Schritt 3. Deaktivierte Plattform-Knöpfe werden als „deaktiviert“ gelesen. Der Instagram-Hinweis folgt direkt auf den Instagram-Knopf in der Lesereihenfolge.
- Plattform-Knöpfe verlassen die App, das System kündigt den Wechsel an. Es gibt keinen eigenen Hinweis.
- Detail lädt: die Zeile „Rezept wird geladen…“ ist `liveRegion = Polite`. Beim Wechsel nach dem Laden gibt es keine Ansage und keinen Fokusraub, der Fokus bleibt, wo er war.
- Aktionsknopf im Custom Tab: Chrome liest die Beschreibung „Rezept speichern“. Toasts liest TalkBack automatisch vor.
- Schrift 200 %: Knöpfe ohne feste Höhe (min. 56), Text bricht um. Wortmarke und Pille stehen ab 1.5 untereinander. Die Marke „Ohne Rezept“ darf umbrechen und wächst nach unten (keine feste Höhe, min. 24).

## 7. Selbstprüfung (impeccable / taste)

| Check | Ergebnis |
|---|---|
| Eine primäre Aktion je Screen | Bibliothek FAB · Hinzufügen je Zustand ein Filled Button · Detail FAB · Kochmodus „Weiter“ · Bearbeiten „Speichern“ · Rezepttext einfügen „Rezept erkennen“ bzw. „Übernehmen“ ✔ – **Ausnahmen (Sprint 7):** Entdecken hat drei gleichrangige Tonal-Knöpfe und keinen Filled (kein Plattform-Vorzug); Rezept „lädt“ hat keine Primäraktion; die Pille „Entdecken“ in der Bibliothek ist Outlined, der FAB bleibt die einzige Primäraktion. **Ausnahme:** Rezept ohne Schritte, aber mit Zutaten hat keine Primäraktion (Kochen geht nicht, Ergänzen ist Nebensache); ohne Zutaten und Schritte ist „Rezepttext einfügen“ Filled. |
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
| Sprint 7: ≤ 3 Schriftgrößen | Bibliothek 24/16/13 (Marke 13) ✔ · Entdecken 18/16/14 (Feld-Label 12 sp ist M3-Standard, toleriert) ✔ · Detail lädt 26/16 ✔ |
| Sprint 7: Spacing, Logo, Emoji | Marke: Padding 10 wie der Kacheltext, 24 dp Höhe als Komponentengröße; keine Logos, Markenfarben oder Emoji, Plattformen nur als Wort ✔ |
| Sprint 7: Sticker = Beleg | ✔ Die Marke „Ohne Rezept“ ist bewusst kein Sticker (flach, ungeneigt) |
| Sprint 7: quer im ungünstigsten Fall (S6-3) | Bibliothek: Marke und Spinner liegen auf der Bildfläche über der Falz ✔ · Entdecken: Feld und alle drei Knöpfe ungescrollt ✔ · Detail lädt: Block sichtbar ✔. Offen: Entdecken quer mit Tastatur (Gerätetest) |

## 8. README-Hero (stageshow-Spezifikation, noch nicht bauen)

**Medium:** Standbild, PNG @2x, zwei Varianten (hell/dunkel) per `<picture>` mit `prefers-color-scheme`, mittig im README, angezeigt mit `width="520"`.
**Bühne:** 520 × 520 Design-px, transparent (die GitHub-Seite ist der Grund – keine Platte, kein Farbfeld), `overflow: hidden`.
**Layout:** „Phone gepinnt von oben“ + ein Satellit. Hero = `Phone frame="android"` (Pixel, 412 dp Screen) auf 0,8 skaliert (≈ 330 px breit), links bei 150, oben Gutter 40, läuft unten ~35 % aus der Bühne (Crop fällt in die Zubereitung – nur Füllinhalt wird angeschnitten). Ein Gutter: 40 px an jeder sichtbaren Kante. Flach, frontal, keine Neigung. Statusleiste kommt vom Phone, nicht gezeichnet.
**Screen im Phone (fidelity realistic, Light- bzw. Dark-Tokens aus 2.1, Schriften aus 2.2):** Rezept-Detail exakt nach 4.3 – Pastell-Hero mit Foto-Sticker, Titel „Cremige Feta-Pasta“, Meta „TikTok · 25 Min“, „Zutaten“ + Stepper „4 Portionen“, fünf Zutatenzeilen: „400 g Pasta“, „200 g Feta“ (abgehakt), „500 g Kirschtomaten“, „2 Zehen Knoblauch“, „3 EL Olivenöl“; danach „Zubereitung“ mit Schritt 1 als Text, angeschnitten. Extended FAB „Kochen“ sichtbar unten rechts innerhalb des Crops. Echte Wörter: Titel, Meta, Portionen, Zutaten, FAB (≈ 7 Strings); der Schritttext darf Bars sein.
**Satellit:** eine kleine Karte (220 × ~88, Ecke 24, `--ss-shadow-satellite`, surface) straddelt die linke Phone-Kante, halb außen, auf Höhe des unteren Hero-Fotos – sie deckt nur Foto, keinen Text. Inhalt: Link-Icon + „vm.tiktok.com/…“ (Rest als Bar), darunter Häkchen in primary + „Rezept erkannt“. Erzählt: Link rein → Rezept raus. Kein Plattformlogo, keine Fantasie-Marke.
**Bild:** echtes eigenes Foto der Pasta (4:3, warm, Tageslicht) – vom Nutzer zu liefern; kein generiertes Bild, kein Stock mit Wasserzeichen.
**Bau:** Gold-Beispiel `phone-touch` (Phone-Crop) + `static-card` (Satellit) kopieren, auf Snackable-Tokens umstellen, Standbild mit `node scripts/film.mjs … --still` filmen, `framing:`/`cut by the crop:`-Zeilen auf null bringen, neben das Gold-Still halten. Ausgabe: `docs/hero-light.png`, `docs/hero-dark.png`.
**Verboten im Hero:** Funkeln, Lila, Verläufe, Platte hinter dem Phone, zweites Phone, Marketing-Text im Bild.
