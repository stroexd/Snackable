# Snackable – Marktrecherche (Stand 2026-12-05)

Frage: Gibt es das schon? Wenn ja: Was können die anderen nicht, das aber sehr nötig ist?

**Kurzantwort:** Ja, den Markt gibt es, und er ist voll. "Link teilen → Rezept" ist 2026 kein
Alleinstellungsmerkmal mehr (so schreibt es selbst ein Anbieter-Blog, Pluck, Okt. 2026). Mindestens
15 Apps machen das, viele auch auf Android. Die meisten lesen Caption, Audio und teils Bild aus.
Die Lücke liegt nicht beim Import, sondern beim **Vertrauen in das Ergebnis**. Kein Wettbewerber
prüft für den Nutzer sichtbar und ohne Netz nach, ob jede Menge wirklich im Original steht.

Methodik: Websuche (Standard + Extended). Direkter Seitenabruf war in dieser Umgebung blockiert,
deshalb stützen sich alle Angaben auf Suchergebnisse. Viele Quellen sind Anbieter-Blogs, die ihr
eigenes Produkt vorne sehen. Preise und Limits schwanken je nach Quelle und Region. "k.A." heißt:
nicht belegt gefunden.

## 1. Wettbewerber

| App | Android | Social-Quellen | Extraktion | Preis / Free-Limit | Konto/Offline | Auffällige Kritik |
|---|---|---|---|---|---|---|
| **ReciMe** | ja (1 Mio.+ Installs) | IG, TikTok, FB, YouTube, Pinterest | Caption → Audio → Suche nach Creator-Website | Free 5 Importe/Woche, Premium ca. 39,99 $/Jahr (auch 59,99 $ gelistet) | k.A. | Genauigkeit sinkt, wenn das Rezept nur im Video vorkommt (WhistleOut). Import fehlgeschlagen, falscher Titel, Kernschritt fehlt (Android-Police-Test). "teuer" |
| **Honeydew** | ja | TikTok, YouTube, IG/FB Reels | Audio-Transkript | Social-Import nur mit Plus: 6,99 $/Monat bzw. 39,99 $/Jahr | k.A. | keine unabhängigen Tests gefunden |
| **Flavorish** | ja + Web | IG, FB, TikTok, YouTube, auch gesprochene Rezepte | Caption + Audio | Free 5 Social-Importe (Quellen widersprechen sich), 4,99 $/Monat bzw. 49,99 $/Jahr | k.A. | im Test am zuverlässigsten, ließ aber den wichtigsten Schritt aus |
| **Samsung Food** (ex Whisk) | ja | TikTok, IG, Web | KI, "auch wenn das Rezept nicht ausgeschrieben ist" | Basis gratis | k.A. | keine Belege, wie gut reine Video-Posts klappen |
| **Recipe Keeper / MyRecipes** | ja | IG, TikTok (seit Ende 2024) | meist nur Caption | MyRecipes+ 6,99 $/Monat bzw. 39,99 $/Jahr | lokal + Sync | ohne Caption kein Ergebnis |
| **Deglaze** | ja | IG, TikTok inkl. Foto-Posts | k.A. | Free mit Wochenlimit, Pro | k.A. | Selbsttest des Anbieters (Nov. 2026) |
| **Flav / Flav+** | k.A. | TikTok (Audio), Rest per Caption | Audio nur bei TikTok; nicht gesagte Mengen als "(estimate)" markiert | 10 KI-Importe/Monat, Flav+ 1 Video gratis | k.A. | – |
| **Pestle** | **nein** (nur Apple) | TikTok (seit 11/2024), IG | k.A. | 15 Rezepte gratis, 2,99 $/Monat, 24,99 $/Jahr oder Lifetime | k.A. | – |
| **Paprika** | ja | **keine** (nur Webseiten; laut Pluck ist TikTok-Import in Beta) | – | Einmalkauf | lokal + Sync | kein Social-Import |
| **Clemi, CookingGuru, Recipe Extractor** | Web/App | TikTok, IG, YT | Caption → Audio → Bildschirmtext | Freemium | k.A. | – |
| **ChefExtract** | ja | IG u. a. | KI | Free: 5 Extraktionen **pro Jahr** | k.A. | – |
| **Aldenté** | ja | TikTok, IG, Web | k.A. | laut eigener Angabe gratis ohne Limit | k.A. | Eigenangabe, nicht geprüft |
| **DACH:** Let Me Cook, Rezeptfabrik, Yumtastic, Myron, CookNest | teils | IG, TikTok, YT | Caption + Transkript (KI) | k.A. | k.A. | Yumtastic und Myron kennzeichnen geschätzte Werte als Schätzung |
| Mela, Crouton | nein (Apple) | keinen Social-Video-Import gefunden | – | Einmalkauf | lokal | – |

**Muster:** (1) Social-Import fast immer hinter Paywall oder Limit, typisch 40–60 $/Jahr. (2) Die
Extraktion läuft auf den Servern der Anbieter, der Nutzer kann sie nicht nachprüfen. (3) Der
Trend 2026 ist Audio/Vision, also immer mehr KI-Schätzung. (4) Unsicherheit wird höchstens als
"Schätzung" angezeigt, und diese Markierung setzt die KI selbst.

## 2. Gap-Analyse

| Bedarf | Belege | Abdeckung durch Wettbewerber | Passt zu Snackable? |
|---|---|---|---|
| **Fehlende oder erfundene Mengen und Zutaten erkennen** | Importer lassen "häufig Mengen weg, erfinden Zutaten, verwechseln Lebensmittel" (trend-seeker). Ein Nutzer: von 6 Rezepten "only 1 was fully useable". ReciMe schafft bei reinen Video-Rezepten ca. 90 % (WhistleOut). Fehlende Schritte und falsche Titel (Android Police). Cronometer-Forum: Import immer gegenprüfen. Mehrere GitHub-Issues fordern "flag, don't invent" | **schwach**: Flav, Yumtastic und Myron lassen die KI ihre Schätzungen selbst markieren. Niemand prüft deterministisch gegen den Quelltext | **sehr gut**: `rawText` wird schon gespeichert, die Prüfung ist reines Kotlin |
| Rezept nur gesprochen oder als Einblendung | Laut Anbieter-Daten nannten 92 % der gescheiterten TikTok-Importe das Rezept nirgends ausgeschrieben (Culinair/Lupita). Ein großer Teil der Wettbewerber transkribiert Audio | **gut** (Honeydew, ReciMe, Flavorish, Clemi …) | teilweise: YouTube-Untertitel sind schon eingeplant, Audio-Download ist Out of Scope |
| "Rezept im Bio/Link/Kommentar" | Viele Guides raten: "Link öffnen und die Webseite importieren", dort gibt es fast immer strukturierte Daten | mittel (ReciMe, RecipePT folgen Links) | gut: schema.org-JSON-LD-Parser ohne neue Abhängigkeit |
| Kein Abo, kein Konto, Daten bleiben lokal | Free-Tiers mit 10–20 Rezepten oder Wochenlimit, "irgendwann trifft man auf jede Paywall" (trypeel, Aldenté) | **schwach**: fast alle Abo, Server-Extraktion | Snackable ist das schon von der Architektur her (BYOK, Room, kein Backend) → Positionierung, kein Feature |
| Video gelöscht → Rezept weg | Gelöschte TikToks lassen sich nicht wiederherstellen (Dexerto) | alle Importer speichern Text | schon gelöst (`rawText` nie verwerfen) |
| Metrisch (Cup → g), Deutsch | Nutzer verlangen zutatenspezifische Dichten (Converter-Reviews, ckbk) | US-Apps schwach, DACH-Apps k.A. | später, laut PROJECT.md Out of Scope |
| Einkaufsliste, Nährwerte, Planer | Standard bei ReciMe, Honeydew, Samsung | gut | bewusst Out of Scope (ponytail) |

## 3. Empfehlung

> **Stand Runde 2 (Nutzerentscheidung „Die App muss KI-unabhängig sein“):** Claude ist entfernt. Vom „Beleg-Check“ bleibt der KI-freie Kern – jede Zutat speichert ihre Originalzeile (`sourceLine`), sichtbar über „Originalzeilen zeigen“; es gibt nichts mehr zu markieren, weil nichts geschätzt wird. Runner-up 2 („Rezept-Link folgen“, JSON-LD) ist umgesetzt. Die Claude-bezogenen Abschnitte unten sind historisch.

### Primär: "Beleg-Check": jede Zutat mit Fundstelle im Original, geprüft auf dem Gerät

Jede extrahierte Zutat (und jeder Schritt) bekommt ein **Belegzitat** aus dem Quelltext. Die App
prüft **lokal und deterministisch**, ob das Zitat wirklich in `rawText` vorkommt und ob Menge und
Einheit darin stehen. Das Ergebnis:
- **belegt** (normal dargestellt): Antippen öffnet "Originaltext" und hebt die Stelle hervor.
- **nicht belegt** (Warnfarbe + "?"): Menge oder Zutat steht so nicht im Original, also KI-Schätzung
  oder Halluzination. Zeile antippen → bestätigen oder bearbeiten.
- Kopfzeile: "12 von 14 Zutaten im Original gefunden".

**Warum das:**
- (a) *Sehr notwendig:* Falsche oder fehlende Mengen sind die häufigste Klage über Importer
  (Abschnitt 2). Ein Rezept, dem man nicht traut, kocht man nicht nach. Der Kochmodus wird erst
  durch belastbare Daten wertvoll.
- (b) *Kaum bedient:* Wettbewerber lassen die KI ihre Unsicherheit selbst angeben ("estimate").
  Eine KI, die halluziniert, markiert aber nicht zuverlässig, dass sie halluziniert. Eine Prüfung
  gegen den gespeicherten Quelltext ohne Server hat nach dieser Recherche keine App. Der Trend zu
  Audio/Vision macht das Problem bei den anderen größer: mehr Schätzung, weniger Prüfbarkeit.
- (c) *Machbar und ponytail:* `rawText` und "Originaltext" gibt es schon (US3). Nötig sind ein
  Feld im JSON-Schema und eine reine Kotlin-Funktion. Keine Abhängigkeit, kein Server.
- Es passt zum Snackable-Grundsatz "Erfinde nichts" und macht ihn **nachprüfbar** statt nur zu
  einer Bitte im Prompt.

**MVP-Skizze:**
- Daten: `Ingredient(amount, unit, name, quote: String = "", ok: Boolean = false)` und `steps` unverändert (Belege
  vorerst nur für Zutaten, die sind am kritischsten). Ein Default-Wert vermeidet eine Room-Migration,
  weil die Zutaten als JSON-Text gespeichert werden und `kotlinx` den fehlenden Key mit dem Default
  füllt (`ignoreUnknownKeys`/`coerceInputValues` prüfen).
- Claude: Im JSON-Schema `ingredients[].quote` als required. Prompt-Zusatz: "quote = wörtliche,
  kürzeste Textstelle aus der Quelle, die Menge und Zutat belegt; leer, wenn nicht vorhanden. Wenn
  quote leer ist, amount = null." Mehrkosten: nur ein paar Output-Tokens pro Zutat, Input
  unverändert.
- Heuristik: Der Offline-Parser setzt `quote` = Originalzeile. Damit ist er per Konstruktion belegt.
- Prüfung `extract/Evidence.kt` (rein JVM, ca. 40 Zeilen): `verify(ing, rawText): Boolean`.
  Text normalisieren (Kleinschreibung, Whitespace zusammenziehen, `½`→`1/2`, Dezimalkomma→Punkt,
  Emoji/Bullets weg). Dann gilt: quote ⊂ rawText, **und** Menge (falls nicht null) sowie
  Namens-Stamm ⊂ quote. Der Status wird beim Anzeigen berechnet und nicht gespeichert. Wird eine
  Zeile im Edit-Screen geändert, setzt EditScreen `quote = ""` und `ok = true` (zweites Default-Feld
  `ok: Boolean = false`): vom Nutzer bestätigt, keine Warnung mehr.
- UI: In RecipeScreen ein kleines Warn-Icon pro Zeile plus Zähler. Antippen klappt "Originaltext"
  auf und hebt die Stelle hervor (`AnnotatedString`, kein neues Lib).
- Datenschutz: Nichts verlässt das Gerät, was nicht ohnehin an Claude geht. Die Prüfung läuft
  offline.
- APK-Größe: ca. 0 (wenige KB Code, keine Abhängigkeit). Laufzeit: Stringsuche über ≤ 20 000
  Zeichen, im Mikrosekundenbereich.

**Akzeptanzkriterien:**
1. Given Caption "200 g Mehl, 2 Eier", When Claude "250 g Mehl" mit Zitat "200 g Mehl" liefert,
   Then ist die Zeile als *nicht belegt* markiert.
2. Given Claude erfindet "1 TL Backpulver" (nicht im Text), Then ist die Zeile markiert und der
   Zähler zeigt z. B. "2 von 3 belegt".
3. Given "½ TL Salz" im Original und Claude liefert amount 0.5 / "TL" / "Salz", Then gilt die Zeile
   als belegt (Normalisierung von Bruch und Dezimal).
4. Given der Offline-Parser hat extrahiert, Then sind alle Zutaten belegt.
5. When ich eine markierte Zeile antippe, Then klappt "Originaltext" auf und die Zitatstelle ist
   hervorgehoben bzw. es erscheint "Nicht im Original gefunden".
6. When ich eine markierte Zutat bearbeite und speichere, Then verschwindet die Markierung.
7. Alte Rezepte ohne `quote` laden ohne Absturz und ohne Migration.
8. `EvidenceTest` mit ≥ 6 Fällen (Bruch, Komma, Emoji-Bullet, Groß/klein, fehlendes Zitat,
   Mengenabweichung) läuft grün. Keine neue Abhängigkeit, APK-Delta < 20 KB.

### Runner-up 1: Gesprochene Rezepte über Plattform-Untertitel (ohne Server, ohne Audio-Download)
Das ist die größte Lücke von Caption-only-Apps, und die Wettbewerber schließen sie mit
serverseitiger Transkription. Snackable kann denselben Effekt erreichen, wenn es die
**vorhandenen Untertitel** nutzt: YouTube-Transkript ist schon C6. Bei TikTok liefern viele Videos
Auto-Untertitel (WebVTT-Links im eingebetteten Seiten-JSON). *Vor Umsetzung verifizieren*, ob das
ohne Login abrufbar ist. Kosten 0 KB APK, Text fließt automatisch in den Beleg-Check.

### Runner-up 2: "Rezept-Link folgen" (Bio/Caption → Creator-Webseite)
Steht in der Caption eine Nicht-Video-URL oder "Rezept auf meinem Blog", dann diese Seite laden
und schema.org `Recipe`-JSON-LD parsen. Das ist exakt, braucht keine KI und kostet nichts. Laut
mehreren Guides ist das der zuverlässigste Weg bei "recipe in bio". Benötigt eine Lockerung von
"Weitere Plattformen/Webseiten: Out of Scope", aber nur als Folge-Link, nicht als eigene Quelle.

**Positionierung (kein Feature, aber Marketing):** "Kein Konto, kein Abo, deine Rezepte bleiben auf
dem Handy." Fast alle Wettbewerber verlangen 40–60 $/Jahr für Social-Import. Snackable ist ohne
Key voll nutzbar und kostet mit eigenem Key nur API-Cents.

## 4. Quellen

- Deglaze Vergleich (Nov. 2026): https://www.deglaze.app/compare/best-apps-to-save-recipes-from-instagram-tiktok
- Aldenté Blog 2026: https://aldente.kitchen/blog/best-recipe-apps-saving-tiktok-instagram-2026/
- Honeydew Guide (Aug. 2026): https://honeydewcook.com/guides/best-recipe-apps
- Honeydew App Store: https://apps.apple.com/us/app/-/id6714449541
- pntrypal 2026: https://pntrypal.com/blog/best-apps-to-save-recipes-from-social-media
- mealclip (Free-Apps): https://mealclip.com/guides/free-apps-to-get-recipes-from-videos
- ChefExtract: https://www.chefextract.com/en/blog/best-app-for-saving-instagram-recipes-2026
- Pluck Android 2026: https://pluckrecipes.com/blog/best-recipe-app-for-android/
- Pluck Marktüberblick 2026: https://pluckrecipes.com/blog/recipe-app-market-2026/
- Pluck 17 Apps: https://pluckrecipes.com/best-recipe-app/
- ReciBites TikTok 2026: https://recibites.app/blog/best-apps-to-save-recipes-from-tiktok
- WhistleOut ReciMe Review: https://www.whistleout.com/CellPhones/Apps/recime-app-review
- Plan to Eat ReciMe Review: https://www.plantoeat.com/blog/2025/01/recime-app-review-pros-and-cons/
- ReciMe Play Store: https://play.google.com/store/apps/details?id=com.recime.app
- ReciMe App Store (Reviews/Preise): https://apps.apple.com/us/app/recime-recipes-meal-planner/id1593779280
- Android Police Test (4 Apps): https://www.androidpolice.com/i-tried-viral-recipe-apps-clear-winner/
- Flavorish Preise: https://www.toolbit.ai/ai-tool/flavorish
- Flav (Audio nur TikTok, "estimate"): https://flav.app/guides/free-way-to-save-tiktok-recipes
- Clemi: https://clemiapp.com/import/tiktok
- CookingGuru: https://cooking.guru/tiktok-recipe-extractor
- Recipe Extractor: https://recipeextractor.com/
- Meally (nur Caption): https://meallyapp.com/recipe-extractor
- TechCrunch Pestle TikTok: https://techcrunch.com/2024/11/25/pestle-recipe-app-can-now-save-dishes-from-tiktok
- Samsung Food (WRDW): https://www.wrdw.com/2025/07/07/what-tech-app-day-samsung-food/
- Samsung Food Launch: https://news.samsung.com/ca/samsung-announces-global-launch-of-samsung-food-an-ai-powered-personalized-food-and-recipe-service
- Source-Faithful Importer (Klagen, "1 of 6"): https://trend-seeker.app/ideas/source-faithful-recipe-importer
- GitHub "flag, don't invent": https://github.com/MercuryManDan/recipe-box/issues/6
- GitHub Faithful-Modus: https://github.com/stefan-meindl/Simmer/issues/98
- Cronometer Forum (Import prüfen): https://forums.cronometer.com/discussion/comment/20563
- Culinair – warum TikTok-Importe scheitern: https://culinair.app/blog/why-recipe-apps-fail-on-tiktok-videos
- Lupita TikTok-Import (92 %): https://lupita-app.com/guides/how-to-import-recipe-from-tiktok/
- RecipePT (Caption + Link, kein IG-Audio): https://recipept.com/blog/recipe-app-imports-instagram/
- MySousChef – 7 Fixes: https://mysouschef.app/blog/why-wont-my-tiktok-or-youtube-recipe-import/
- Aldenté IG (Kommentare einfügen): https://aldente.kitchen/blog/how-to-save-recipes-from-instagram/
- Myron (Schätzungen markiert): https://www.myron.app/en/rezept-import
- ScreenApp ("not specified"): https://screenapp.io/features/video-to-recipe
- Yumtastic: https://yumtastic.app/
- Let Me Cook: https://letmecook.it/
- Rezeptfabrik: https://rezeptfabrik.app/
- CookNest: https://cooknest.app/en/features/import
- trypeel (Free-Caps/Paywall): https://trypeel.app/blog/best-free-recipe-saver-app-iphone
- Resurfy IG-Test 2026: https://resurfy.com/guides/best-apps-to-save-recipes-from-instagram/
- Dexerto (gelöschte TikToks): https://dexerto.com/entertainment/can-you-recover-deleted-tiktok-videos-2083777
- ckbk Einheiten-Umrechnung: https://app.ckbk.com/features/new-feature-automated-unit-conversion
