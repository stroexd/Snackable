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

Ein Ziel (Bibliothek) – keine Navigation Bar, **keine Einstellungen** (es gibt nichts einzustellen; Hell/Dunkel folgt dem System). Bibliothek ist Start; alles andere ist Stack mit Top-App-Bar + System-Back (Predictive Back an). Edge-to-edge mit Insets (Status, Navigation, IME). Teilen aus TikTok/YouTube/Instagram speichert seit Sprint 7 sofort (Toast, kein Screen von Snackable, Auflage A2). **Snack-Feed** (§4.7) ist ein Stack-Screen, `Screen.Feed`. Man erreicht ihn über die Pille in der Bibliothek. System-Back und der Zurück-Pfeil führen zur Bibliothek. Kommt man zurück (aus der Bibliothek, aus „Im Original öffnen“ oder nach einem App-Wechsel), steht der Feed am selben Video (AC 4). Die Position (Video-ID und Index) liegt im ViewModel und übersteht Drehen und den Weg Bibliothek ↔ Feed. Nach einem Prozesstod startet die App wie immer in der Bibliothek.

## 4. Screens

Je Screen genau **eine** primäre Aktion (Filled Button oder FAB). Alles andere Tonal/Text/Icon.

### 4.1 Bibliothek
Oben → unten:
1. Wortmarke „snackable.“ (Punkt in primary), darunter Suchfeld als Pille (weiß, 1-dp-Rand `outlineVariant`), Platzhalter „Rezepte und Zutaten durchsuchen“, darunter Filter-Pillen „Alle {n}“ / „Favoriten“ (nur mit Rezepten). Das Feld bekommt **beim Start keinen Fokus** (auch nicht bei Tastatur-/D-Pad-Start: der erste Fensterfokus liegt auf dem Inhaltsrahmen), die Tastatur erscheint erst auf Tipp.
2. Raster, Kacheln mindestens 160 dp breit (`Sizes.tileMinWidth`): hochkant 2 Spalten, quer und auf Tablets mehr; 1 Spalte bei < 360 dp Breite oder fontScale ≥ 1.5. Abstand 12. Kachel = Ecke 24: oben 156 dp Pastellfläche des Rezepts mit rundem Foto-Sticker (136 dp, −4°), Favorit als Herz auf weißer Scheibe oben rechts; darunter weiß, Padding 12: Name `titleMedium` (max. 2 Zeilen, Ellipse; Umbruch `LineBreak.Heading` + `Hyphens.Auto`, also nur zwischen Wörtern, nach Bindestrichen oder an Silbengrenzen mit Trennstrich – nie mitten im Wort ohne Trennstrich), Meta `bodySmall onSurfaceVariant`: „TikTok · 25 Min“. Ganze Kachel klickbar.
3. Sortierung: zuletzt hinzugefügt zuerst.

**Einstieg „Snack-Feed“**: In der Zeile der Wortmarke steht rechts die **Outlined-Pille „Snack-Feed“**. Maße, Farben, Rand, Abstände und die Regel ab fontScale 1.5 sind die der Pille aus Sprint 7: 40 dp hoch, 48-dp-Touchbereich, Rand 1 dp `outline`, Icon 18 dp und Text `labelLarge` in `primary`, Padding 12/16, Abstand 8.
- **Icon:** neues `ic_snack_feed.xml`, ein Hochkant-Bildschirm (abgerundetes 9:16-Rechteck, Strich 2 dp) mit Play-Dreieck. Es ist selbst gezeichnet, besteht aus 3 Pfaden (wie das Kamera-Icon in Sprint 2) und kommt ohne Icon-Paket aus. Pfad wie in `gen.js` (`P.feed`, evenodd). `ic_explore.xml` entfällt.
  Warum dieses Icon: Es zeigt genau das, was passiert, nämlich Kurzvideos im Hochformat. Der Kompass stand für „Suchen im Browser“, das es nicht mehr gibt. „Play“ allein ist im Detail schon „Kochen“ (Abschnitt 4.3). Ein Querformat-Symbol wie `smart_display` widerspräche dem 9:16-Player.
- Die Pille bleibt **sekundär**. FAB „Rezept hinzufügen“ bleibt die einzige Primäraktion.
Warum hier: Die Bibliothek hat keine Top-App-Bar, und die Wortmarkenzeile hat rechts freien Platz. Dort ist der Einstieg ohne Scrollen sichtbar, hoch wie quer, auch im Leerzustand, und kollidiert nicht mit dem FAB. Ein zweiter FAB oder ein Speed-Dial würde die Regel „eine Primäraktion“ brechen. Ein Hinweis nur im Leerzustand wäre bei gefüllter Bibliothek nicht mehr auffindbar. Das Suchsymbol scheidet aus, weil es direkt darunter schon für die lokale Suche steht. Deshalb der Kompass.
Ab fontScale ≥ 1.5 (dieselbe Schwelle wie „einspaltig“) rutscht die Pille in eine eigene Zeile unter die Wortmarke, linksbündig, 8 dp Abstand.

**Primär:** Extended FAB „Rezept hinzufügen“ (Icon Plus), `primary`/`onPrimary` wie alle FABs (2.1). Kollabiert beim Scrollen zum normalen FAB.
**Kachel-Zustände** (zusätzlich zu Punkt 2; Sprint 7, Quick-Save):
- **Lädt** (Eintrag gespeichert, Laden läuft). Pastellfläche: ein leerer Sticker-Platz, also ein gestrichelter Kreis 136 dp (2 dp, Strich 10/8 wie im Leerzustand, Farbe `onSurfaceVariant` 60 %), in der Mitte `CircularProgressIndicator` 24 dp in `primary`. Name = Platzhaltertitel „TikTok-Video“ / „YouTube-Video“ / „Instagram-Video“, Meta `bodySmall onSurfaceVariant` „Rezept wird geladen…“. Die Kachel ist klickbar und öffnet das Rezept im Zustand „lädt“ (§4.3). Steht ganz oben, weil sie zuletzt hinzugefügt wurde. Warum der Spinner trotz „Laden: kein Spinner“: Jene Regel gilt für das Laden der *Liste* (Skelett). Hier lädt *ein* Eintrag, und quer liegt die Meta-Zeile ungescrollt unter der Falz (Mockup `a_bibliothek_quer_*`). Der Kreis allein sähe nach „kein Bild“ aus.
- **Ohne Rezept** (Laden fertig, weder Zutaten noch Schritte, auch nach Fehler oder Prozesstod). Oben links auf der Pastellfläche liegt eine **Marke**: Pille 24 dp hoch, Fläche `surfaceContainerLow`, Text „Ohne Rezept“ `bodySmall` 600 `onSurface`, Padding 10 horizontal, 8 dp vom Rand. Sie ist das Gegenstück zur Favoriten-Scheibe oben rechts. Kein Sticker, also keine Neigung und kein Schatten, denn ein Sticker bedeutet „Beleg“. Foto und Titel wie gewohnt, falls geladen. Sonst bleibt der Platzhaltertitel und es erscheint „Kein Vorschaubild“. Meta unverändert („Instagram“, „TikTok · 25 Min“).
  Nur „Schritte fehlen“ oder nur „Zutaten fehlen“ bekommen **keine** Marke. Die Marke gilt nur, wenn beides fehlt, damit sie zu „Kein Rezept erkannt.“ im Detail passt. Auch alte Einträge, bei denen beides fehlt, bekommen sie.
- **Filter-Chip „Ohne Rezept“: nicht in S7** (siehe offene Punkte, Nr. 3).

**Ohne Foto:** nur die Pastellfläche mit „Kein Vorschaubild“ (`bodySmall onSurfaceVariant`), kein Buchstabe, kein Emoji.
**Leer:** zwei gestrichelte Kreise als leere Sticker-Plätze, darunter `headlineMedium` „Noch keine Rezepte“ · `bodyLarge onSurfaceVariant` „Schau Kochvideos im Snack-Feed und speichere Rezepte mit einem Tipp. Oder teile ein Video aus TikTok, Instagram oder YouTube mit Snackable oder füge den Link hier ein. Übernommen wird nur, was in der Beschreibung steht.“ FAB und die Pille „Snack-Feed“ bleiben sichtbar. Ein im Feed gespeichertes Video erscheint beim Zurückkehren als Lädt-Kachel ganz oben.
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

**Kontraste Sprint 8** (WCAG 2.x, berechnet mit `contrast.js` aus Theme.kt; aus den Roborazzi-Screenshots `feed_*` nachzumessen, Retro S5-3)
| Paar | Hell | Dunkel |
|---|---|---|
| Pille „Snack-Feed“: primary (Text/Icon) auf surface | 4.69 | 7.28 |
| Pille „Snack-Feed“: Rand outline auf surface (Control ≥ 3) | 4.11 | 4.65 |
| Zurück/Titel onSurface auf surface | 16.72 | 16.22 |
| Bühnenkante: `snack.stage` #17110D gegen surface (hell sichtbar, dunkel bewusst randlos) | 17.77 | 1.00 |
| Leiste: Creator onSurface auf surface | 16.72 | 16.22 |
| Leiste: Plattform/Handle onSurfaceVariant auf surface | 6.62 | 8.77 |
| „Rezept speichern“ (Filled): onPrimary auf primary | 4.93 | 7.02 |
| „Rezept speichern“: Fläche primary gegen surface (Control ≥ 3) | 4.69 | 7.28 |
| „Gespeichert“/„Schon gespeichert“ (Tonal): onSecondaryContainer auf secondaryContainer | 14.60 | 11.88 |
| „Gespeichert“: Fläche secondaryContainer gegen surface (Text trägt) | 1.15 | 1.37 |
| „Rezept speichern“ deaktiviert: onSurface 55 % auf 10-%- / 12-%-Fläche | 3.67 / 3.60 | 4.94 / 4.78 |
| Icon-Knöpfe Stumm/Original: onSurface auf surface | 16.72 | 16.22 |
| Stumm an: Icon onSecondaryContainer auf Scheibe secondaryContainer | 14.60 | 11.88 |
| Stumm an: Scheibe gegen surface (Zustand trägt das Icon, nicht die Farbe) | 1.15 | 1.37 |
| Quer: Text-Button „Im Original öffnen“ primary auf surface | 4.69 | 7.28 |
| Skelett: surfaceContainerHigh auf surface (dekorativ) | 1.12 | 1.28 |
| Bühne (immer dunkles Schema): Titel #F7EDE6 auf stage | 16.22 | 16.22 |
| Bühne: Text/Icon #C2AE9F auf stage | 8.77 | 8.77 |
| Bühne: Spinner #FF7A55 auf stage (Control ≥ 3) | 7.28 | 7.28 |
| Bühne: Tonal-Text #F7EDE6 auf #3A2A21 | 11.88 | 11.88 |
| Bühne: Tonal-Fläche gegen stage (Text trägt) | 1.37 | 1.37 |
| Ganzseite: Titel onSurface / Text onSurfaceVariant auf surface | 16.72 / 6.62 | 16.22 / 8.77 |
| Ganzseite: „Zur Bibliothek“ onPrimary auf primary | 4.93 | 7.02 |

Alle Textpaare liegen bei ≥ 4,5, alle Controls bei ≥ 3. Unter 3 liegen nur Flächen, die Text oder Icon tragen, sowie dekorative Skelette. Das Chrome des Players (weiß auf Video) gehört der Plattform und ist nicht Teil der Prüfung.

### 4.6 Einstellungen
Entfällt (Runde 2): ohne KI gibt es keinen Schlüssel und nichts einzustellen. Version steht in den System-App-Infos.

### 4.7 Snack-Feed

Ein Stack-Screen über der Bibliothek, `Screen.Feed`. Er bietet einen vertikalen Pager mit einem Video pro Bildschirm, gemischt aus YouTube und TikTok, ohne Anmeldung. Er besteht aus zwei Teilen: der **Bühne** mit dem offiziellen Player und der **Leiste** mit Zurück, Creator, Plattform und Aktionen. **Hochkant gibt es keine Top-Bar** (Freigabe A1): Der Player reicht bis zum Rand, der Titel „Snack-Feed“ bleibt für TalkBack als `paneTitle` erhalten.

Bühne und Leiste bilden zusammen eine Pager-Seite und gleiten gemeinsam, wie in den Original-Apps. **Wischen geht auch auf dem Video selbst** (A2, siehe „Pager und Wiedergabe“).

### Grundregel: Über dem Player liegt nichts
Nichts von Snackable wird über die Fläche des Players gezeichnet: kein Text, kein Knopf, kein Verlauf, kein Scrim, kein Fortschrittsbalken, kein Toast und keine Snackbar. Auch Ecken werden **nicht abgerundet oder beschnitten**, damit kein Teil der Player-Steuerung (z. B. das TikTok-Vollbild-Symbol unten rechts) abgeschnitten wird. Die Bühne ist ein scharfkantiges Rechteck. Die Formregel 2.4 („Inhalt = 24-dp-Ecken“) gilt hier bewusst nicht, weil die Fläche fremden Inhalt zeigt (Ausnahme in §7). Das Chrome des Players (YouTube-Titelzeile, Logo, TikTok-Steuerleiste) gehört dem Player und bleibt, wie es ist.

### Bühne
- Rechteck im Format **9:16**, Farbe `snack.stage` = `#17110D` (warmes Fast-Schwarz, gleich `surface` dunkel). Sie ist **in hell und dunkel gleich**, denn sie steht für den Bildschirm des Videos. So blitzt es beim Wischen zwischen Player (schwarz) und Platzhalter nicht hell auf. Die WebView setzt in ihrem eigenen HTML `body{background:#17110D;margin:0}`.
- Alles, was Snackable *auf* der Bühne zeigt, wenn noch kein Player da ist (lädt, Fehler, offline), nutzt das **dunkle Farbschema** (`MaterialTheme(colorScheme = DarkColors)` lokal um den Bühneninhalt): Text `#F7EDE6` und `#C2AE9F`, Spinner `#FF7A55`, Tonal `#3A2A21`.
- Im Dunkelmodus ist die Bühne gleich `surface`, eine Kante ist also nicht zu sehen. Das ist gewollt, das Video setzt die Kante.

### Geometrie hoch (Referenz 412 × 915 dp, Status 32, 3-Tasten-Leiste 48; Freigabe A1)
| Teil | Höhe | Inhalt |
|---|---|---|
| Statusleiste | 32 | Inset, Symbole in `onSurface`, Grund `surface` |
| Bühne | Rest = **723** | volle Breite 412 (siehe Regel) |
| Leiste | **112** | 4 oben · Zeile A 48 · 4 · Zeile B 48 · 8 unten, Rand 16 links/rechts |
| Navigationsleiste | 48 | Inset |

**Regel (alle Größen):** `bühneH = verfügbareHöhe − Leiste` (die Leiste wird gemessen, sie wächst mit der Schrift), `bühneB = min(Breite, bühneH · 9/16)`. Bleiben links und rechts zusammen **weniger als 16 dp** übrig, nimmt die Bühne die **volle Breite** ein, und der Player gleicht den Rest von höchstens 1 % selbst mit Letterbox aus (Referenz: 407 → 412 × 723 statt 380 × 675, +15 % Fläche; mit Gesten-Navigation 412 × ~732). Bleibt mehr Rand, ist `bühneH = bühneB · 16/9`, und der Rest verteilt sich gleich ober- und unterhalb der Bühne. Die Leiste klebt immer direkt unter der Bühne. Bei 200 % Schrift wird die Leiste rund 170 dp hoch, die Bühne etwa 344 × 613. Kleiner wird nichts, es gibt kein Scrollen.

**Leiste, Zeile A (48):**
- ganz links **Zurück** (Icon-Button 48, „Zurück“; ersetzt die frühere Top-Bar), dann der Creator-Block (`weight 1`): Name `titleMedium` `onSurface`, **einzeilig mit Ellipse**, darunter `bodySmall onSurfaceVariant` „YouTube“ bzw. „TikTok · @handle“.
- rechts zwei Icon-Buttons (48, Icon 24 `onSurface`): **Stumm** (`volume_up` / `volume_off`) und **Im Original öffnen** (`open_in_new`). Der Endabstand beträgt 8, damit das letzte Icon optisch bündig mit dem Knopf darunter abschließt.
- Plattform nur als Wort, ohne Logo und ohne Markenfarbe (Regel aus Sprint 7).

**Leiste, Zeile B (48):** „Rezept speichern“ über die volle Breite, Pille 48 dp hoch (`Sizes.feedButton`; 48 statt 56, weil jede 8 dp den Player 4,5 dp breiter machen), Icon 18 + 8 + `labelLarge`.

### Geometrie quer (915 × 412 dp, Status 24, 3-Tasten-Leiste rechts 48)
- Die **Bühne** nimmt die volle Höhe unter der Statusleiste ein: 388 → **218 × 388**. Es gibt keinen Rand oben oder unten, damit der Player so groß wie möglich wird. Die Displayecken treffen ihn nicht, weil er waagerecht innen liegt.
- Rechts neben der Bühne folgt im Abstand 24 die **Spalte** mit 320 dp (`Sizes.feedRail`). Bühne und Spalte stehen **zusammen waagerecht zentriert** (auf 915 dp: links 152 frei). Ist die Navigationsleiste links (Drehung 270°), gilt dieselbe Rechnung im verbleibenden Bereich.
- Die Spalte von oben nach unten:
  1. Zeile 48: Zurück + „Snack-Feed“ (Heading). Sie steht oben in der Spalte jeder Seite (nie über der Bühne).
  2. flexibler Leerraum.
  3. Creator-Block, Name **höchstens 2 Zeilen** mit Ellipse.
  4. 16 Abstand.
  5. „Rezept speichern“ über die volle Spaltenbreite, 48.
  6. 8 Abstand.
  7. Zeile 48: Text-Button mit Icon **„Im Original öffnen“** (`primary`, links) und Stumm-Icon-Button (rechts).
  8. 12 unten.

  Quer ist Platz, deshalb trägt „Im Original öffnen“ hier eine Beschriftung.
- Rechnung im ungünstigsten Fall (langer Name in 2 Zeilen): 48 + 42 + 18 + 16 + 48 + 8 + 48 + 12 = 240 ≤ 388 ✔. Bei 200 % Schrift wird es etwa 330, das passt noch. Darüber scrollt **nur die Spalte**, die Bühne bleibt. Mit der Zeile Zurück 48 + 42 + 18 + 16 + 48 + 8 + 48 + 12 ist die Spalte höchstens 240 hoch, bei 200 % Schrift rund 330.
- Pager quer: Eine Seite ist Bühne + Spalteninhalt (ohne die Zurück-Zeile). Gewischt wird vertikal wie hoch.

### Pager und Wiedergabe (Sicht DESIGN; Technik siehe Entscheidung §2)
- `VerticalPager`, eine Seite pro Bildschirm, Einrasten mit Fling (eine Seite pro Wisch), kein Vorschau-Anschnitt der nächsten Seite, `beyondViewportPageCount = 1` (≤ 3 WebViews).
- Es spielt nur die Seite, die zu mehr als 50 % sichtbar ist. Beim Verlassen des Feeds, beim Seitenwechsel und bei `ON_PAUSE` (App im Hintergrund, Bildschirm aus) pausiert die Wiedergabe. Nur der vorige, aktuelle und nächste Eintrag haben eine WebView (höchstens 3, auch mitten im Wisch). Eine Pause-Anzeige von Snackable gibt es nicht, der Player zeigt seine eigene.
- Ton ist **an** (Entscheidung 5). Der Stumm-Schalter gilt für die Sitzung (Prozess) und wird sofort per Player-API auf alle ≤ 3 Player angewendet.
- Ein Tipp auf den Player gehört dem Player (Pause/Play über seine eigene UI). Snackable fängt keine Tipps auf der Bühne ab.
- **Wischen auf der Bühne (A2, Pflicht):** Der Pager fängt vertikale Drags auf der Bühne ab, sobald der Touch-Slop überschritten ist und die Bewegung überwiegend vertikal ist (`PointerEventPass.Initial`, also vor der WebView). Taps und horizontale Gesten (TikTok-Seek, YouTube-Steuerung) bleiben beim Player. Die Geste ist unsichtbar und zeichnet nichts über den Player. Im Gerätetest wird gemessen, *wie gut* das klappt, nicht *ob*.
- **TalkBack:** Bei aktiver Touch-Exploration startet nichts von selbst, der Player startet über seine eigene Play-Taste. Eine zuvor gestartete Seite pausiert beim Wegwischen trotzdem.

### Knopf „Rezept speichern“ – Zustände
| Zustand | Aussehen | Wann |
|---|---|---|
| **Rezept speichern** | Filled `primary`/`onPrimary`, Icon `bookmark_add` (`ic_save_recipe`) | Video noch nicht gespeichert |
| **Gespeichert** | Tonal `secondaryContainer`/`onSecondaryContainer`, Icon `check` | `quickSave` → `SAVED` |
| **Schon gespeichert** | wie „Gespeichert“ | `quickSave` → `ALREADY_SAVED` (z. B. zweiter Tipp oder inzwischen über Teilen gespeichert) |
| deaktiviert | Text/Icon `onSurface` 55 % auf `onSurface` 12 % (wie `PrimaryButton`) | Bühne zeigt „Keine Verbindung“ (Freigabe 3) |
| Skelett | Pille `surfaceContainerHigh` ohne Text, nicht fokussierbar | Feed lädt, noch kein Video |

- Jeder Tipp ruft `FeedRepository.saveFromFeed(item)` (= `quickSave(url)`) auf und zeigt das Ergebnis. Es gibt keinen eigenen Zustandsautomaten: Der erste Tipp ergibt „Gespeichert“, jeder weitere „Schon gespeichert“ (AC 2). Der Knopf bleibt **aktiviert**, damit TalkBack nicht „deaktiviert“ vorliest, obwohl nichts kaputt ist. Ein Video, das schon vorher in der Bibliothek stand, zeigt gleich „Schon gespeichert“.
- Der Zustand hängt **an der Video-ID**: Wischt man weg und wieder zurück, steht dort weiter „Gespeichert“. Die Quelle der Wahrheit ist die Bibliothek (kanonischer Schlüssel); wird das Rezept gelöscht, steht dort wieder „Rezept speichern“.
- Bei `FAILED` bleibt „Rezept speichern“, dazu erscheint der Toast „Speichern fehlgeschlagen – ist der Speicher voll?“. **Das ist die einzige benannte Ausnahme (A3), bei der etwas über der Leiste liegen kann:** Der Fall ist selten, die Systemanzeige ist kurz und liegt über dem Knopf, nicht über dem Player.
- Der Feed bleibt nach dem Speichern **am selben Video**. Es gibt kein Weiterblättern und keinen Screenwechsel.
- Wechsel Filled → Tonal: die Farben laufen in 150 ms, das Icon wechselt sofort, Breite unverändert; der Text bleibt ein Knoten (Live-Region).

### Zustände
Seiten-Zustände betreffen ein Video und liegen auf der Bühne. Die Leiste ist sichtbar, weil Creator und ID bekannt sind. Feed-Zustände betreffen den ganzen Feed und ersetzen Bühne und Leiste. **Ganzseiten-Zustände (Nr. 4 und 7–9) tragen oben Zurück + „Snack-Feed“ (48) als Teil ihrer Seite.**

| # | Zustand | Darstellung | Mockup |
|---|---|---|---|
| 1 | **Spielt** (normal) | Player auf der Bühne, Leiste mit „Rezept speichern“ | `b_feed_*` |
| 2 | **Gespeichert** | wie 1, Knopf Tonal „Gespeichert“ ✓. Im Mockup ist zusätzlich Stumm an: Die Scheibe `secondaryContainer` 40 dp liegt hinter `volume_off`, der Player zeigt sein eigenes Stumm-Symbol | `c_feed_gespeichert_*` |
| 3 | **Video lädt** (Player noch nicht `onReady` bzw. `onPlayerReady`) | leere Bühne mit Spinner 32 dp mittig, **kein Thumbnail** (Freigabe 2). Leiste vollständig, Speichern geht schon. Erst ab 1 s ohne Ready erscheint unter dem Spinner `bodyLarge` „Video lädt…“, damit es nicht bei jedem Wisch blitzt | (wie 4, ohne Text) |
| 4 | **Feed lädt** (noch kein Video) | Bühne mit Spinner 32 + `bodyLarge` „Videos werden geladen…“. Leiste als Skelett (Name 150 × 14, Plattform 72 × 10, Knopf-Pille, alles `surfaceContainerHigh`). Keine Icon-Buttons. Das erste Video erscheint, **sobald eine Quelle liefert**, nicht erst nach allen sechs | `f_feed_laedt_*` |
| 5 | **Video nicht verfügbar** (YouTube `onError` 100/101/150/153, TikTok `onPlayerError`) | Bühne mittig, Rand 32 (quer 16): Icon `videocam_off` 40 `onSurfaceVariant` · 12 · `titleLarge` „Video nicht verfügbar“ · 12 · `bodyLarge onSurfaceVariant` Text · 12+4 · Tonal-Pille 48 „Im Original öffnen“ (Icon `open_in_new` 18) · 12 · `bodySmall` „Wisch weiter zum nächsten Video.“. **Quer** ohne die Pille, weil die Spalte schon „Im Original öffnen“ mit Beschriftung hat. Der Hinweis lautet dann „Öffne es im Original oder wisch weiter.“. „Rezept speichern“ bleibt aktiv (Freigabe 4) | `d_video_fehler_*` |
| 6 | **Keine Verbindung** (Video bekannt, Player lädt nicht, Gerät offline) | Bühne wie 5: Icon `cloud_off` · „Keine Verbindung“ · „Das Video lädt, sobald du wieder online bist.“ · Tonal „Erneut versuchen“ (Icon `refresh`, quer ohne Icon). Kommt die Verbindung zurück, lädt die Seite **von selbst** neu. „Rezept speichern“ ist deaktiviert (Freigabe 3), „Im Original öffnen“ bleibt | `e_offline_*` |
| 7 | **Keine Verbindung, kein Video** (offline, kein Cache) | ganzseitig wie 8, Titel „Keine Verbindung“, Text „Der Snack-Feed braucht Internet. Deine Rezepte in der Bibliothek gehen auch offline.“, **Primär** Filled „Erneut versuchen“ (56, volle Breite, höchstens 400) | (Aufbau wie `g_*`) |
| 8 | **Feed gerade nicht verfügbar** (alle Quellen gescheitert, online) | Oben Zurück + „Snack-Feed“ (48). Block vertikal zentriert, Rand 16, höchstens `contentMaxWidth`: `headlineMedium` Titel · 12 · `bodyLarge onSurfaceVariant` Text · 16 · `bodyLarge onSurfaceVariant` Teilen-Hinweis · 24 · **Primär** Filled „Zur Bibliothek“ (56). **Quer** zweispaltig: links Titel + Text, rechts Hinweis + Knopf, damit alles ungescrollt passt. Kein „Erneut versuchen“ (Freigabe 5) | `g_nicht_verfuegbar_*` |
| 9 | **Ende der Liste** (letzte Pager-Seite nach dem letzten Video) | Aufbau wie 8, eigene Pager-Seite, zurückwischen geht | `h_ende_*` |

Offline gegen „nicht verfügbar“: Hat das Gerät kein validiertes Netz (`ConnectivityManager`), gilt 6 bzw. 7, sonst 5 bzw. 8. In allen Zuständen bleibt die Bibliothek mit Zurück erreichbar. Es gibt nie eine leere schwarze Seite (AC 8): Jede Bühne ohne Player zeigt Spinner oder Text.

### Rückmeldung beim Speichern
Im Feed zeigt **der Knopf** das Ergebnis, es gibt keinen Toast und keine Snackbar. Gründe:
1. Ein Toast oder eine Snackbar läge hoch über dem unteren Rand der Bühne bzw. über der Leiste und damit über dem Player oder über dem Knopf selbst. Das verletzt die Grundregel.
2. „In Snackable gespeichert“ ist *in* Snackable doppelt gemoppelt.
3. Der Zustand am Knopf bleibt sichtbar, ein Toast verschwindet.

TalkBack hört das Ergebnis trotzdem (§6). AC 2 ist entsprechend gefasst (Freigabe 1).

### Texte (final)
| Stelle | Text |
|---|---|
| Pille Bibliothek | Snack-Feed |
| Titel (quer in der Spalte, Ganzseiten-Zustände) | Snack-Feed |
| Knopf | Rezept speichern · Gespeichert · Schon gespeichert |
| Plattformzeile | YouTube · TikTok · @{handle} (z. B. „TikTok · @leakocht“) |
| Quer, Text-Button | Im Original öffnen |
| Feed lädt | Videos werden geladen… |
| Video lädt (ab 1 s) | Video lädt… |
| Fehler Titel / Text | Video nicht verfügbar / Der Creator erlaubt das Abspielen hier nicht, oder das Video wurde entfernt. |
| Fehler quer, Text | Es darf hier nicht abgespielt werden oder wurde entfernt. |
| Fehler Knopf / Hinweis | Im Original öffnen / Wisch weiter zum nächsten Video. (quer: Öffne es im Original oder wisch weiter.) |
| Offline Seite | Keine Verbindung / Das Video lädt, sobald du wieder online bist. / Erneut versuchen |
| Offline ohne Video | Keine Verbindung / Der Snack-Feed braucht Internet. Deine Rezepte in der Bibliothek gehen auch offline. / Erneut versuchen |
| Alle Quellen aus | Feed gerade nicht verfügbar / YouTube und TikTok liefern gerade keine Videos. Probier es später noch einmal. / Speichern geht trotzdem: Tippe in TikTok, Instagram oder YouTube bei einem Video auf „Teilen“ und wähle Snackable. / Zur Bibliothek |
| Ende | Alles gesehen / Neue Videos kommen, sobald die Creator welche hochladen. / Bis dahin: Tippe in TikTok, Instagram oder YouTube bei einem Video auf „Teilen“ und wähle Snackable. / Zur Bibliothek |
| Toast Fehler | Speichern fehlgeschlagen – ist der Speicher voll? |
| TalkBack (siehe §6) | Stumm · Im Original öffnen auf {Plattform} · Video {n}: {Creator}, {Plattform} · Nächstes Video · Vorheriges Video · Video lädt · Snack-Feed wird geladen · Zurück |

### Toasts (System-Toast, `Toast.LENGTH_SHORT`, final)
| Anlass | Text |
|---|---|
| Video über Teilen gespeichert | **In Snackable gespeichert** |
| Teilen: dieselbe Video-ID existiert schon (auch während sie noch lädt) | **Schon gespeichert** |
| Teilen ohne unterstützten Link | **Kein Video von TikTok, Instagram oder YouTube** |
| Speichern fehlgeschlagen (Teilen **und** Feed, `QuickSaveResult.FAILED`) | **Speichern fehlgeschlagen – ist der Speicher voll?** |

„Öffne zuerst ein Video“ entfällt, weil es keinen Custom Tab mehr gibt. **Im Feed gibt es beim Speichern keinen Toast.** Die Rückmeldung zeigt der Knopf selbst (§4.7, Freigabe 1). Nur der seltene Fehler `FAILED` erscheint als Toast.

Kein Punkt am Ende. „Ist ein Video“ heißt `detectPlatform(url) != null` (Links.kt). Android ab 12 zeigt das App-Icon neben dem Text, deshalb steht „Snackable“ nur in der ersten Meldung.

### Debug-only „Embed-Spike“ (kein Mockup, nur Debug-Build)
- Nur im Debug-Build: eigene Activity in `src/debug` mit eigenem Launcher-Eintrag „Embed-Spike“. Kein Einstieg in der App-UI, keine Wirkung auf Release und APK-Budget.
- Die Tabs YouTube und TikTok entfallen (der Feed ersetzt sie). Es bleibt Instagram: Top-App-Bar „Embed-Spike“, darunter ein Segmented Button **„Reel“ · „Profil“**.
  - **Reel:** oEmbed ohne Token wie bisher (Feld „Reel- oder Post-Link“).
  - **Profil:** das Profil-Embed `https://www.instagram.com/<handle>/embed/` (Feld „Profil-Handle“, vorbelegt `chefkoch`) als Messpunkt: spielt es Reels inline ohne Login, oder führt ein Tipp auf `/accounts/login`?
- Je Ansicht: Feld, „Laden“, WebView 9:16 (höchstens 60 % der Höhe; quer links), Statuszeile (Monospace), Log der letzten 10 Ereignisse und „Log kopieren“.

## 5. Bewegung

Wenige, zustandsgebundene Bewegungen; 150–250 ms, M3-Easing (`EmphasizedDecelerate` rein, `EmphasizedAccelerate` raus). Keine Ladesequenzen, kein Federn.
1. **Navigation:** M3-Standard (Fade-through Bibliothek ↔ Detail; Shared-Axis X im Stack). Predictive Back.
2. **Abhaken:** Farbe + Durchstreichung 150 ms.
3. **Portionen:** jede Menge rollt vertikal (`AnimatedContent`, 250 ms, hoch beim Erhöhen, runter beim Verringern). Die Signatur.
4. **Hinzufügen:** Zustandswechsel Crossfade 250 ms; Schritt-Icon Spinner → Häkchen Crossfade 150 ms.
5. **Kochmodus:** Pager-Wisch folgt dem Finger; die Ziffer springt mit.
6. **Snack-Feed:** Der Pager folgt dem Finger und rastet mit M3-Standard-Fling ein. Der Wechsel des Speichern-Knopfs (Filled → Tonal, Icon) dauert 150 ms als Crossfade. Ein Zustandswechsel auf der Bühne (lädt → Player, lädt → Fehler) ist ein Crossfade von 150 ms. Der Player selbst wird nicht animiert. Bei Animator-Scale 0 gibt es harte Schnitte, das Wischen bleibt fingergeführt.
„Animationen entfernen“ (Animator-Scale 0) → sofortige Schnitte; Compose respektiert das, nichts selbst übersteuern.

## 6. Barrierefreiheit

- Touch-Ziele ≥ 48 × 48 dp, ≥ 8 dp Abstand; Kochmodus-Buttons 72 dp.
- Content Descriptions (deutsch) für alle Icon-Buttons: „Zurück“, „Schließen“, „Weitere Optionen“, „Eine Portion weniger“, „Eine Portion mehr“, „Zutat entfernen“, „Schritt entfernen“. Thumbnails/Hero = dekorativ (`null`), weil der Titel daneben steht.
- Zutatenzeile: `Modifier.toggleable(role = Role.Checkbox)` mit zusammengeführter Semantik → TalkBack liest „200 Gramm Feta, aktiviert“. Abschnittstitel `semantics { heading() }`.
- Stepper meldet Änderung per `liveRegion`: „4 Portionen“.
- Schrift bis 200 %: keine festen Höhen an Textcontainern; Mengenspalte nur `widthIn(min)`; ab fontScale ≥ 1.5 Bibliothek einspaltig und Zutatenmenge über dem Namen; Kochmodus scrollt nie: verkleinert bis 24 sp, dann teilt er an Satzgrenzen (4.4), Buttons bleiben fix; Top-Bar-Titel einzeilig mit Ellipse. Mit 200 % testen (`adb shell settings put system font_scale 2.0`).
- Farbe nie allein: abgehakt = Checkbox + Durchstreichung; Fehler = Icon + Text.
- Dunkles Theme ist eigener Pass (Werte oben), kein Invertieren; beide Themes auf Emulator + Gerät prüfen.

**Sprint 7 (Quick-Save):**
- Kachel lädt, zusammengeführt: „TikTok-Video, Rezept wird geladen“. Der Spinner ist dekorativ, sein Zustand steckt im Text. Kachel „Ohne Rezept“: „Knusprige Ofen-Kichererbsen …, Instagram, ohne Rezept“. Die Marke liegt in der zusammengeführten Semantik der Kachel, nicht als eigenes Fokusziel.
- Detail lädt: die Zeile „Rezept wird geladen…“ ist `liveRegion = Polite`. Beim Wechsel nach dem Laden gibt es keine Ansage und keinen Fokusraub.
- Schrift 200 %: Knöpfe ohne feste Höhe (min. 56), Text bricht um. Wortmarke und Pille stehen ab 1.5 untereinander. Die Marke „Ohne Rezept“ darf umbrechen.

**Sprint 8 (Snack-Feed; ersetzt die Entdecken- und Custom-Tab-Punkte aus Sprint 7):**
- **Pille „Snack-Feed“**: Rolle Button, Name „Snack-Feed“, das Icon ist dekorativ (`null`).
- **Titel** „Snack-Feed“ ist Heading (quer in der Spalte, in Ganzseiten-Zuständen oben; hochkant auf Player-Seiten als `paneTitle`). Zurück hat die Beschreibung „Zurück“.
- **Lesereihenfolge je Seite** (hoch = sichtbare Ordnung):
  1. **Zurück** (Hochkant: erstes Element der Leiste, A1).
  2. Creator-Block, zusammengeführt: „Video 3: Pfannenglück, YouTube“. Nummer = Pager-Index + 1, ohne Gesamtzahl, weil die Liste nachlädt.
  3. Player (WebView, ihre eigene Semantik, nicht zusammengeführt).
  4. Stumm.
  5. Im Original öffnen.
  6. Rezept speichern.

  Quer: Zurück → Creator → Player → Rezept speichern → Im Original öffnen → Stumm. Nur die aktuelle Seite ist für TalkBack sichtbar, die vorgeladenen Nachbarn nicht.
- **Seitenwechsel ansagen:** Ist eine neue Seite eingerastet, wird der Creator-Block vorgelesen (`liveRegion = Polite` auf dem Block, Inhalt wechselt mit der Seite). Der Fokus springt nicht.
- **Wischen ohne Geste:** Der Creator-Block bietet die **benutzerdefinierten Aktionen** „Nächstes Video“ und „Vorheriges Video“ (`customActions`, animiertes `scrollToPage`). Die Pager-Scroll-Aktionen von Compose bleiben zusätzlich erhalten. Auf der Ende-Seite gibt es nur „Vorheriges Video“.
- **Rezept speichern:** Rolle Button. Name = sichtbarer Text, also „Rezept speichern“, „Gespeichert“ oder „Schon gespeichert“. Der Text-Knoten hat `liveRegion = Polite`, so liest TalkBack nach dem Tipp das Ergebnis vor. Damit ersetzt er den Toast. Deaktiviert (offline) wird er als „deaktiviert“ gelesen. Das Skelett ist nicht fokussierbar.
- **Stumm:** `Modifier.toggleable(role = Role.Switch)`, Name „Stumm“, Zustand an/aus vom System. Das Icon ist dekorativ. Der Zustand ist nie nur Farbe: Das Icon wechselt zwischen `volume_up` und `volume_off`, die Scheibe kommt dazu.
- **Im Original öffnen:** Name „Im Original öffnen auf YouTube“ bzw. „… auf TikTok“, weil das Icon allein mehrdeutig ist. Verlässt die App, das System kündigt den Wechsel an. (Der geplante Long-Press-Tooltip ist nicht gebaut; die Beschriftung steht in der Beschreibung.)
- **Bühnen-Zustände:**
  - „Video lädt“ ist ein Knoten mit dem Namen „Video lädt“, ohne Live-Region (sonst plappert es bei jedem Wisch).
  - „Feed lädt“: „Snack-Feed wird geladen“ mit `liveRegion = Polite`.
  - Fehler- und Offline-Block: Titel ist Heading, Block `liveRegion = Polite`. Er wird nur angesagt, wenn er auf der *aktuellen* Seite erscheint.
- **Ganzseiten-Zustände:** Titel ist Heading, Text normal, Knopf Button.
- **Autoplay mit TalkBack:** Bei aktiver Touch-Exploration gibt es kein Autoplay (Freigabe 6); der Player startet über seine eigene Play-Taste.
- **Schrift 200 %:** Die Leiste hat keine festen Höhen (Zeile A `heightIn(min = 48)`, Knopf `heightIn(min = 48)`, Text bricht im Knopf um). Der Creator-Name bleibt hoch einzeilig mit Ellipse, der volle Name steht in der TalkBack-Beschreibung. Die Bühne schrumpft und bleibt 9:16. Quer scrollt nur die Spalte.
- **Touch-Ziele:** alle ≥ 48 dp, Abstand zwischen Stumm und Original 0 (je 48 dp breit, die Icons stehen 24 dp auseinander) wie in M3-App-Bars.

## 7. Selbstprüfung (impeccable / taste)

| Check | Ergebnis |
|---|---|
| Eine primäre Aktion je Screen | Bibliothek FAB · Hinzufügen je Zustand ein Filled Button · Detail FAB · Kochmodus „Weiter“ · Bearbeiten „Speichern“ · Rezepttext einfügen „Rezept erkennen“ bzw. „Übernehmen“ ✔ – **Ausnahmen:** Rezept „lädt“ hat keine Primäraktion; die Pille „Snack-Feed“ in der Bibliothek ist Outlined, der FAB bleibt die einzige Primäraktion; Snack-Feed siehe unten. **Ausnahme:** Rezept ohne Schritte, aber mit Zutaten hat keine Primäraktion (Kochen geht nicht, Ergänzen ist Nebensache); ohne Zutaten und Schritte ist „Rezepttext einfügen“ Filled. |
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
| Sprint 7: ≤ 3 Schriftgrößen | Bibliothek 24/16/13 (Marke 13) ✔ · Detail lädt 26/16 ✔ |
| Sprint 7: Spacing, Logo, Emoji | Marke: Padding 10 wie der Kacheltext, 24 dp Höhe als Komponentengröße; keine Logos, Markenfarben oder Emoji, Plattformen nur als Wort ✔ |
| Sprint 7: Sticker = Beleg | ✔ Die Marke „Ohne Rezept“ ist bewusst kein Sticker (flach, ungeneigt) |
| Sprint 7: quer im ungünstigsten Fall (S6-3) | Bibliothek: Marke und Spinner liegen auf der Bildfläche über der Falz ✔ · Detail lädt: Block sichtbar ✔ |
| Sprint 8: Eine primäre Aktion je Screen | Feed: „Rezept speichern“ (Filled) ✔. Bühnen-Knöpfe „Im Original öffnen“ und „Erneut versuchen“ sind Tonal. Bei „Gespeichert“ ist der Knopf Tonal, dann gibt es auf der Seite **keine** Primäraktion (Ausnahme wie „Rezept lädt“: erledigt ist erledigt). Ganzseitige Zustände: genau ein Filled („Zur Bibliothek“ bzw. „Erneut versuchen“). Die Bibliothek behält den FAB als einzige Primäraktion, die Pille ist Outlined ✔ |
| Sprint 8: ≤ 3 Schriftgrößen | Feed 18 / 16 / 13 (Bühnentitel 18, Name/Knopf/Bühnentext 16, Plattform/Hinweis 13) ✔ · Ganzseite 26 / 18 / 16 ✔ |
| Sprint 8: Spacing nur aus Skala | 4 · 8 · 12 · 16 · 24 · 32 ✔. Neue Komponentengrößen in `Sizes`: `feedButton` 48, `feedRail` 320, Zeile Zurück + Titel 48. Die Bühnengröße wird berechnet, kein Token |
| Sprint 8: Formen | Alles Drückbare ist eine Pille ✔. **Ausnahme:** Die Bühne ist ein scharfkantiges Rechteck (fremder Inhalt, nichts darf beschnitten werden) |
| Sprint 8: Über dem Player nichts | ✔ geprüft in allen 32 Mockups: Kein Element von Snackable überlappt die Bühne, solange ein Player läuft. Zustände ohne Player ersetzen ihn, sie liegen nicht darüber |
| Sprint 8: Kein Verlauf/Glas/Logo/Emoji | ✔ Plattform nur als Wort. Das angedeutete YouTube-/TikTok-Chrome in den Mockups ist Teil des fremden Players, nicht Snackable-UI |
| Sprint 8: Leer/Lade/Fehler | ✔ 9 Zustände (Tabelle §4.7), keine schwarze Leerseite |
| Sprint 8: Quer im ungünstigsten Fall (S6-3) | 3-Tasten-Leiste, Name 2-zeilig mit Ellipse, ungescrollt: Bühne 218 × 388 voll sichtbar, Speichern, Original und Stumm über der Falz ✔. Ganzseiten-Zustände zweispaltig, ungescrollt ✔. Fehler quer: die Bühne ist nur 218 breit, deshalb ohne doppelten Knopf ✔ (`gen.js` prüft Überlauf automatisch: 0 Befunde) |
| Sprint 8: Disabled-Kontrast | „Rezept speichern“ offline 3,60 hell / 4,78 dunkel (wie `PrimaryButton`, deaktivierter Text ist von WCAG ausgenommen) |
| Sprint 8: Ausnahme Toast | Der Toast „Speichern fehlgeschlagen …“ (`FAILED`) ist die einzige Stelle, an der etwas über der Leiste liegen kann (A3) ✔ |

## 8. README-Hero (stageshow-Spezifikation, noch nicht bauen)

**Medium:** Standbild, PNG @2x, zwei Varianten (hell/dunkel) per `<picture>` mit `prefers-color-scheme`, mittig im README, angezeigt mit `width="520"`.
**Bühne:** 520 × 520 Design-px, transparent (die GitHub-Seite ist der Grund – keine Platte, kein Farbfeld), `overflow: hidden`.
**Layout:** „Phone gepinnt von oben“ + ein Satellit. Hero = `Phone frame="android"` (Pixel, 412 dp Screen) auf 0,8 skaliert (≈ 330 px breit), links bei 150, oben Gutter 40, läuft unten ~35 % aus der Bühne (Crop fällt in die Zubereitung – nur Füllinhalt wird angeschnitten). Ein Gutter: 40 px an jeder sichtbaren Kante. Flach, frontal, keine Neigung. Statusleiste kommt vom Phone, nicht gezeichnet.
**Screen im Phone (fidelity realistic, Light- bzw. Dark-Tokens aus 2.1, Schriften aus 2.2):** Rezept-Detail exakt nach 4.3 – Pastell-Hero mit Foto-Sticker, Titel „Cremige Feta-Pasta“, Meta „TikTok · 25 Min“, „Zutaten“ + Stepper „4 Portionen“, fünf Zutatenzeilen: „400 g Pasta“, „200 g Feta“ (abgehakt), „500 g Kirschtomaten“, „2 Zehen Knoblauch“, „3 EL Olivenöl“; danach „Zubereitung“ mit Schritt 1 als Text, angeschnitten. Extended FAB „Kochen“ sichtbar unten rechts innerhalb des Crops. Echte Wörter: Titel, Meta, Portionen, Zutaten, FAB (≈ 7 Strings); der Schritttext darf Bars sein.
**Satellit:** eine kleine Karte (220 × ~88, Ecke 24, `--ss-shadow-satellite`, surface) straddelt die linke Phone-Kante, halb außen, auf Höhe des unteren Hero-Fotos – sie deckt nur Foto, keinen Text. Inhalt: Link-Icon + „vm.tiktok.com/…“ (Rest als Bar), darunter Häkchen in primary + „Rezept erkannt“. Erzählt: Link rein → Rezept raus. Kein Plattformlogo, keine Fantasie-Marke.
**Bild:** echtes eigenes Foto der Pasta (4:3, warm, Tageslicht) – vom Nutzer zu liefern; kein generiertes Bild, kein Stock mit Wasserzeichen.
**Bau:** Gold-Beispiel `phone-touch` (Phone-Crop) + `static-card` (Satellit) kopieren, auf Snackable-Tokens umstellen, Standbild mit `node scripts/film.mjs … --still` filmen, `framing:`/`cut by the crop:`-Zeilen auf null bringen, neben das Gold-Still halten. Ausgabe: `docs/hero-light.png`, `docs/hero-dark.png`.
**Verboten im Hero:** Funkeln, Lila, Verläufe, Platte hinter dem Phone, zweites Phone, Marketing-Text im Bild.
