# Snackable – Projektplan (MVP)

## 1. Vision & Zielgruppe

Snackable macht aus Koch-Videos von YouTube Shorts, TikTok und Instagram ein sauberes, gespeichertes Rezept: Link teilen, Rezept prüfen, nachkochen.
Zielgruppe: Hobbyköchinnen und -köche, die Rezepte in Kurzvideos finden und sie später ohne Suchen, Pausieren und Zurückspulen kochen wollen.

Leitlinie "ponytail": kleinste vollständige Lösung, keine Features auf Vorrat, so wenige Abhängigkeiten und Dateien wie möglich.

## 2. MVP User Stories (Given/When/Then)

**US1 – Link einfügen.** Als Nutzer füge ich einen Link ein, um ein Rezept anzulegen.
- Given der Add-Screen, When ich einen YouTube-Shorts-, youtu.be-, TikTok- (inkl. `vm.`/`vt.`) oder Instagram-Reel/Post-Link einfüge und "Rezept holen" tippe, Then sehe ich einen Ladezustand und danach das extrahierte Rezept als Vorschau mit "Speichern".
- Given ein Link, der zu keiner Plattform passt, When ich "Rezept holen" tippe, Then erscheint "Dieser Link wird nicht unterstützt" und es wird nichts geladen.
- Given kein Netz, When ich lade, Then erscheint eine verständliche Fehlermeldung mit "Erneut versuchen".

**US2 – Teilen aus anderen Apps.** Als Nutzer teile ich ein Video aus TikTok/Instagram/YouTube direkt an Snackable.
- Given Snackable ist installiert, When ich im Share-Sheet einer anderen App "Snackable" wähle (`ACTION_SEND`, `text/plain`), Then öffnet sich der Add-Screen mit dem erkannten Link und startet automatisch.
- Given der geteilte Text enthält Link plus Begleittext ("Schau mal https://vm.tiktok.com/xyz"), Then wird nur die erste URL verwendet.

**US3 – Rezept-Extraktion.**
- Given ein API-Key ist in den Einstellungen hinterlegt, When eine Quelle geladen ist, Then wird das Rezept per Claude extrahiert (Titel, Portionen, Gesamtzeit, Zutaten mit Menge/Einheit/Name, Schritte, Tags).
- Given kein Key ODER der Claude-Aufruf schlägt fehl (Netz, 4xx/5xx, `stop_reason` ≠ `end_turn`, ungültiges JSON), Then wird der Offline-Parser verwendet und das Ergebnis trotzdem angezeigt.
- Given die Beschreibung enthält kein Rezept, Then wird ein Rezept mit Titel und leerer Zutaten-/Schrittliste plus Hinweis "Kein Rezept erkannt – bitte bearbeiten" angezeigt; der Rohtext ist sichtbar.
- Given jedes gespeicherte Rezept, Then ist der vollständige Quelltext (Titel, Beschreibung, ggf. Transkript) im Detail unter "Originaltext" aufklappbar.

**US4 – Instagram blockiert.**
- Given Instagram liefert keine `og:description` (Login-Wall, 429), When ich lade, Then erscheint "Instagram hat den Text nicht freigegeben. Bitte Beschreibung kopieren und hier einfügen." mit Textfeld; nach Einfügen läuft die Extraktion normal weiter (Link bleibt als Quelle gespeichert).

**US5 – Bibliothek.**
- Given gespeicherte Rezepte, When ich die App öffne, Then sehe ich eine Liste (Thumbnail, Titel, Plattform-Label), neueste zuerst, Favoriten-Stern sichtbar.
- When ich im Suchfeld "nudel" tippe, Then sehe ich nur Rezepte, deren Titel oder Zutaten "nudel" enthalten (Groß-/Kleinschreibung egal).
- When ich den Filter "Favoriten" aktiviere, Then sehe ich nur Favoriten.
- Given keine Rezepte, Then erscheint ein leerer Zustand mit Hinweis "Link teilen oder einfügen".

**US6 – Rezeptdetail.**
- Given ein Rezept mit 2 Portionen und "200 g Mehl", When ich auf 4 Portionen stelle, Then zeigt die Zutat "400 g Mehl"; Zutaten ohne Zahlmenge ("Salz") bleiben unverändert.
- When ich eine Zutat antippe, Then wird sie abgehakt (durchgestrichen); der Zustand gilt nur für diesen Screen-Besuch.
- Then sehe ich die nummerierten Schritte, den Quell-Link (öffnet die Original-App/Browser), Favorit-Toggle, "Bearbeiten", "Löschen" (mit Bestätigung) und "Kochen".

**US7 – Kochmodus.**
- When ich "Kochen" tippe, Then sehe ich einen Schritt in großer Schrift, "Schritt 2 von 6", Weiter/Zurück; der Bildschirm bleibt an, solange der Modus offen ist.

**US8 – Bearbeiten.**
- When ich Titel, Portionen, Zutaten (eine pro Zeile) oder Schritte (einer pro Zeile) ändere und speichere, Then sind die Änderungen nach App-Neustart erhalten; Zutatenzeilen werden mit demselben Zeilenparser wie der Offline-Parser in Menge/Einheit/Name zerlegt.

**US9 – Einstellungen.**
- When ich einen Anthropic-API-Key eintrage und speichere, Then wird er für künftige Extraktionen genutzt; "Key entfernen" schaltet auf Offline-Parser zurück. Der Key wird maskiert angezeigt.

## 3. Out of Scope (MVP)

- Spracherkennung/Bilderkennung aus dem Video selbst (Audio-Transkription, OCR von Einblendungen). Wir nutzen nur Titel, Beschreibung und – falls vorhanden – YouTube-Untertitel.
- Login bei Plattformen, private Inhalte, Video-Download/Speicherung.
- Weitere Plattformen (Pinterest, Facebook, Webseiten-Rezepte, Chefkoch).
- Konten, Cloud-Sync, Backup/Export/Import, Teilen von Rezepten.
- Einkaufsliste, Wochenplaner, Nährwerte, Einheiten-Umrechnung (Cup → g), Übersetzung.
- Fotos hinzufügen, Kategorien/Ordner, Tag-Filter in der UI (Tags werden nur gespeichert/angezeigt), Bewertungen, Kommentare.
- Persistenter Abhak-Status, Timer im Kochmodus, Sprachsteuerung.
- Duplikaterkennung, Grid-Ansicht, Tablet-Layout, Widgets, Dark-Mode-Feintuning (M3-Standard reicht).
- Eigener Backend-Server / Proxy für den API-Key; Streaming der Claude-Antwort.
- DI-Framework, Retrofit/OkHttp, Multi-Modul-Gradle, Repository-/UseCase-Schichten.

## 4. Architektur

- Kotlin, Jetpack Compose, Material 3 (dynamic color), eine `MainActivity`, `navigation-compose`, Coroutines, **ein** `SnackableViewModel` (AndroidViewModel, hält DB, Prefs, Lade-State).
- Abhängigkeiten (komplett): Compose BOM + material3, activity-compose, navigation-compose, lifecycle-viewmodel-compose, Room (runtime, ktx, compiler via KSP), kotlinx-serialization-json, Coil (compose). Tests: JUnit4. Nichts weiter.
- HTTP: `HttpURLConnection` auf `Dispatchers.IO`, Timeouts 15 s (Claude: 60 s), Desktop-Browser-User-Agent für HTML-Seiten. Redirects manuell folgen (max. 5), da `instanceFollowRedirects` keine Protokoll-/Host-Wechsel zuverlässig abdeckt.
- **API-Key-Speicherung: plain `SharedPreferences`** (`settings`, MODE_PRIVATE) + `android:allowBackup="false"`. Begründung: Plattform-API, null Abhängigkeiten; App-private Dateien sind per Sandbox geschützt. `EncryptedSharedPreferences` (security-crypto) ist deprecated und bringt Keystore-Fehlerfälle, DataStore ist eine zusätzliche Abhängigkeit ohne Sicherheitsgewinn. Code-Kommentar: `shortcut: Key liegt unverschlüsselt im App-Sandbox, upgrade auf Keystore falls Root-/Backup-Schutz gefordert`.
- **Trennung für Testbarkeit:** alles in `extract/` ist reines Kotlin/JVM (kein `android.*`), Parse-Funktionen nehmen Strings (HTML/JSON) und sind vom Netzwerk getrennt.

### Dateilayout

```
app/src/main/java/app/snackable/
  MainActivity.kt          Intent (ACTION_SEND) lesen, Theme, NavHost (library, add?url=, recipe/{id}, cook/{id}, edit/{id}, settings)
  SnackableViewModel.kt    Add-Flow (fetch -> extract -> preview -> save), Suche, CRUD, Settings
  data/Recipe.kt           @Entity Recipe, @Serializable Ingredient, TypeConverters (JSON via kotlinx)
  data/Db.kt               @Dao RecipeDao, @Database AppDatabase (Singleton)
  extract/Links.kt         firstUrl(text), detectPlatform(url), youtubeId(url)
  extract/Fetch.kt         httpGet/httpPost, fetchSource(url): SourceText; parseYoutubePage, parseTiktokOembed, parseInstagramMeta, decodeHtmlEntities
  extract/Heuristic.kt     parseRecipe(source): Recipe-Draft; parseIngredientLine(line)
  extract/Claude.kt        buildRequestJson, parseResponse, extractWithClaude(key, source)
  ui/LibraryScreen.kt  ui/AddScreen.kt  ui/RecipeScreen.kt  ui/CookScreen.kt  ui/EditScreen.kt  ui/SettingsScreen.kt
app/src/test/java/app/snackable/extract/  LinksTest, FetchParseTest, HeuristicTest, ClaudeTest
app/src/test/resources/fixtures/           *.html, *.json, *.txt
```

### Datenmodell (eine Tabelle)

```kotlin
enum class Platform { YOUTUBE, TIKTOK, INSTAGRAM }
@Serializable data class Ingredient(val amount: Double?, val unit: String, val name: String)
@Entity data class Recipe(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String, val servings: Int?, val totalMinutes: Int?,
  val ingredients: List<Ingredient>,   // TypeConverter -> JSON-Text
  val steps: List<String>,             // TypeConverter -> JSON-Text
  val tags: List<String>,              // TypeConverter -> JSON-Text
  val sourceUrl: String, val platform: Platform, val thumbnailUrl: String?,
  val rawText: String,                 // Titel + Beschreibung + Transkript, nie verwerfen
  val favorite: Boolean = false, val createdAt: Long)
data class SourceText(val platform: Platform, val url: String, val title: String,
  val description: String, val transcript: String?, val thumbnailUrl: String?, val author: String?)
```
Begründung eine Tabelle: Zutaten/Schritte werden immer als Ganzes gelesen/geschrieben; Suche per `LIKE` auf `title` und `ingredients`-JSON reicht. `amount` als `Double?`, Anzeige ohne unnötige Nachkommastellen, Brüche ("1/2", "½", "1 ½") parst der Heuristik-Parser.

### Quellen
- **YouTube:** `/shorts/ID`, `youtu.be/ID`, `watch?v=ID` → `https://www.youtube.com/watch?v=ID`. Cookie `CONSENT=YES+1` mitsenden (EU-Consent-Seite). `ytInitialPlayerResponse = {...};` per Klammerzählung (String-/Escape-bewusst) ausschneiden → `videoDetails.title`, `videoDetails.shortDescription`, `videoDetails.thumbnail.thumbnails.last().url`. Transkript: erste `captions...captionTracks[]` (bevorzugt `de`, sonst `en`, sonst erste) → `baseUrl&fmt=json3` → `events[].segs[].utf8` verketten; Fehler hier sind still (Transkript = null).
- **TikTok:** Kurzlinks (`vm.`/`vt.`) per Redirect auflösen, dann `https://www.tiktok.com/oembed?url=<urlencoded>` → `title` (= Caption), `thumbnail_url`, `author_name`.
- **Instagram:** `/reel/`, `/reels/`, `/p/` Seite laden, `og:title`, `og:description`, `og:image` lesen, HTML-Entities dekodieren, Präfix `"123 likes, 4 comments - user on Date: "` bzw. deutsches Pendant entfernen und umschließende Anführungszeichen strippen. Fehlt `og:description` → `NeedsManualText` → US4.

### Extraktion
1. **Claude** (nur mit Key): `POST https://api.anthropic.com/v1/messages`, Header `x-api-key`, `anthropic-version: 2026-10-21` (aktuelle API-Version; 2023-06-01 wäre veraltet, für uns ohne Unterschied, da wir kein `temperature` senden), `content-type: application/json`. Body: `model: "claude-sonnet-5-5"`, `max_tokens: 8000`, `output_config: {effort: "low", format: {type: "json_schema", schema: …}}` (strukturierte Ausgabe statt Prompt-Bitten um JSON), System-Prompt: "Extrahiere das Rezept aus Video-Titel/Beschreibung/Transkript. Erfinde nichts. Sprache des Originals beibehalten." Kein `thinking`-Feld (Sonnet 5.5 lehnt `disabled` ab), kein Prefill. Antwort: erster `text`-Block → `Json.decodeFromString`. Bei `stop_reason` `refusal`/`max_tokens`, HTTP-Fehler oder Parse-Fehler → Stufe 2. Schema-Felder: `title, servings, totalMinutes, ingredients[{amount, unit, name}], steps[], tags[]` (alle required, Zahlen nullable).
2. **Heuristik** (DE + EN): Abschnitte über Überschriften (`Zutaten`, `Ingredients`, `Du brauchst`, `Zubereitung`, `Anleitung`, `Steps`, `Instructions`, `Method`, `Directions`), Zeilen mit Bullet (`-`, `•`, `*`, `▪`, Emoji am Zeilenanfang) oder führender Menge (`200 g`, `2 EL`, `1/2 cup`, `½`) → Zutat; nummerierte Zeilen (`1.`, `1)`, `Schritt 1`, `1️⃣`) → Schritt. Hashtags → `tags` (ohne `#`), aus Zutaten/Schritten entfernt. Titel = Plattform-Titel ohne Hashtags/Emojis-Ballast. Portionen aus "für 4 Personen"/"Serves 4"/"4 Portionen".

## 5. Work Breakdown

Reihenfolge: D1 → (C1 ∥ T1) → C2 → C3 → C4 → T2 → C5 → C6 → T3. TEST darf parallel zu CODE Fixtures und Tests gegen die Signaturen aus Abschnitt 4 schreiben.

| ID | Rolle | Aufgabe | Abhängig von |
|----|-------|---------|--------------|
| D1 | DESIGN | Screen-Spec (Text/ASCII-Wireframes) für alle 6 Screens inkl. Lade-, Fehler-, Leer- und Manuell-einfügen-Zustand; alle deutschen UI-Strings in `strings.xml`-Liste; Kochmodus-Typografie (mind. 28 sp); Touch-Targets ≥ 48 dp, contentDescriptions | – |
| C1 | CODE | Gradle-Projekt (Version Catalog, KSP, Serialization-Plugin), Manifest (INTERNET, Share-Intent-Filter `text/plain`, `allowBackup=false`), leere NavHost-Shell | – |
| T1 | TEST | Fixtures anlegen (Abschnitt 7), Testgerüst JUnit4, Testnamen + erwartete Werte | D1 (Texte), Signaturen |
| C2 | CODE | `extract/Links.kt`, `extract/Heuristic.kt` | C1 |
| C3 | CODE | `extract/Fetch.kt` (Parser + HTTP), `extract/Claude.kt` | C2 |
| C4 | CODE | `data/` (Entity, Converter, DAO, DB), ViewModel Add-Flow | C3 |
| T2 | TEST | Unit-Tests für Links, Heuristik, Fetch-Parser, Claude-Request/Response laufen grün; Bugs an CODE | C2, C3, T1 |
| C5 | CODE | UI: Library, Add (inkl. Share-Intent, Manuell-Text), Detail (Skalierer, Abhaken), Kochmodus (`keepScreenOn`), Edit, Settings | C4, D1 |
| C6 | CODE | YouTube-Transkript (best effort) | C3 |
| T3 | TEST | Manueller Smoke-Test auf Emulator (API 26 + 35) mit je 2 echten öffentlichen Links pro Plattform, Share aus Browser, Ergebnisprotokoll in PR-Beschreibung | C5 |

**Definition of Done (gesamtes MVP)**
- `./gradlew testDebugUnitTest assembleDebug` grün, ohne neue Warnungen-Unterdrückung.
- Alle Akzeptanzkriterien aus Abschnitt 2 manuell geprüft (T3-Protokoll).
- Keine Abhängigkeit außerhalb der Liste in Abschnitt 4; keine `android.*`-Imports in `extract/`.
- Kein Absturz bei: kein Netz, ungültiger Link, ungültiger API-Key (401), Instagram-Block, leere Beschreibung.
- API-Key erscheint nie in Logs oder Fehlermeldungen.
- Jede neue nicht-triviale Logik (Parser, Skalierung, URL-Erkennung) hat mindestens einen Test.

## 6. Risiken & Gegenmaßnahmen

| Risiko | Wirkung | Gegenmaßnahme |
|--------|---------|---------------|
| Scraping bricht (YouTube ändert `ytInitialPlayerResponse`, Consent-Seite, Instagram-Markup) | Kein Text | Parser rein & getestet gegen Fixtures → schneller Fix; klare Fehlermeldung + manuelles Einfügen als universeller Fallback (auch für YouTube/TikTok anbieten, nicht nur Instagram) |
| Instagram blockt anonyme Requests (Login-Wall, 429) | Häufig kein Caption | US4 manueller Text; ehrliche Meldung; kein Login-Scraping |
| Plattform-ToS (automatisiertes Abrufen) | Rechtlich/Abmahnung, Store-Ablehnung | Nur nutzerinitiierte Einzelabrufe öffentlicher Inhalte, kein Crawling, kein Video-Download, nur Text + Thumbnail-URL, Quelle/Autor + Link immer sichtbar; private Nutzung, vor Store-Release rechtlich prüfen |
| Claude-API-Kosten | Kosten beim Nutzer | Nutzer bringt eigenen Key; Sonnet 5.5 mit `effort: low`, Eingabe auf ~20 000 Zeichen kappen (Transkript zuerst kürzen; Rohtext bleibt vollständig gespeichert); ohne Key voll nutzbar |
| LLM halluziniert Zutaten | Falsches Rezept | Prompt "Erfinde nichts", Rohtext immer sichtbar, Bearbeiten-Screen |
| Heuristik ungenau bei Fließtext-Captions | Leere/fehlerhafte Listen | Ehrlicher "Kein Rezept erkannt"-Zustand, Edit, optionaler Claude-Key; Fixtures decken typische Formate ab |
| Key im Klartext in Prefs | Auslesbar auf gerooteten Geräten | Sandbox + kein Backup; als `shortcut:` dokumentiert |
| Kurzlink-Redirects / Region | Falsche Seite | Manuelles Redirect-Folgen mit Limit, Test mit Fixture-URLs |

## 7. Testplan (TEST implementiert)

Alles JVM-Unit-Tests (`app/src/test`), keine Netzwerkzugriffe, Fixtures in `src/test/resources/fixtures/`.

**LinksTest – URL-Erkennung**
- `https://www.youtube.com/shorts/abc123XYZ_-` → YOUTUBE, id `abc123XYZ_-`; mit `?feature=share` ebenso.
- `https://youtu.be/abc123XYZ_-?si=x` → YOUTUBE; `https://m.youtube.com/watch?v=abc123XYZ_-` → YOUTUBE.
- `https://www.tiktok.com/@koch/video/7312345678901234567` → TIKTOK; `https://vm.tiktok.com/ZMabc/` und `https://vt.tiktok.com/ZSabc/` → TIKTOK.
- `https://www.instagram.com/reel/C1abc/`, `/reels/C1abc/`, `/p/C1abc/?igsh=x` → INSTAGRAM; `https://www.instagram.com/koch_profil/` → null (Profil, kein Post).
- `https://example.com/rezept`, `youtube.com` ohne ID, leerer String → null.
- `firstUrl("Schau mal 😍 https://vm.tiktok.com/ZMabc/ lecker!")` → nur die URL; Text ohne URL → null.

**FetchParseTest – Quellen-Parser**
- `youtube_watch.html` (gekürzte echte Seite mit `ytInitialPlayerResponse`, Beschreibung enthält `}` und `\"` in Strings) → Titel, Beschreibung mit Zeilenumbrüchen, größtes Thumbnail, captionTrack-URL.
- `youtube_captions.json3` → zusammengefügtes Transkript.
- `tiktok_oembed.json` → title/thumbnail/author.
- `instagram_reel.html` mit `og:description` = `1,234 likes, 56 comments - koch on May 1, 2026: &quot;Cremige Pasta 🍝 ...&quot;` → Caption ohne Präfix, Entities (`&quot;`, `&amp;`, `&#x1F35D;`, `&#39;`) dekodiert.
- `instagram_login.html` (keine og:description) → `NeedsManualText`.

**HeuristicTest – Rezept-Parser**
- `de_caption_emojis.txt`: deutsche TikTok-Caption mit Emojis und Hashtags, z. B. "🍝 One-Pot-Pasta für 2 Personen\nZutaten:\n▪️250 g Spaghetti\n▪️1 Dose Tomaten\n▪️2 EL Olivenöl\n▪️½ TL Salz\n▪️Basilikum\nZubereitung:\n1️⃣ Alles in einen Topf…\n2️⃣ 10 Min köcheln…\n#pasta #onepot #rezept" → servings 2, 5 Zutaten (`250.0 g Spaghetti`, `1.0 Dose Tomaten`, `2.0 EL Olivenöl`, `0.5 TL Salz`, `null "" Basilikum`), 2 Schritte, tags `[pasta, onepot, rezept]`, keine Hashtags in Schritten.
- `en_caption.txt`: englische Caption, "Serves 4", Mengen `1 1/2 cups flour`, `2 tbsp butter`, `1 egg`, Schritte `1.`/`2)` → korrekte Mengen (1.5) und Einheiten.
- `yt_description_ingredients.txt`: YouTube-Beschreibung mit Intro-Text, Social-Links, "Ingredients:"-Block mit `- `-Bullets, "Instructions:"-Block, Footer mit "Subscribe…" → nur Block-Inhalte als Zutaten/Schritte, Links/Footer ignoriert.
- `no_recipe.txt`: "Bester Tag am Meer 🌊 #vlog #summer" → leere Zutaten/Schritte, tags `[vlog, summer]`, kein Absturz.
- `parseIngredientLine`-Tabelle: `"200g Mehl"`, `"1,5 l Milch"` (Komma-Dezimal), `"2-3 Zehen Knoblauch"` (Bereich → amount 2.0, Rest im Namen erhalten), `"Salz und Pfeffer"`, `"1 ½ cups sugar"`.
- Skalierung: 200 g bei 2→4 Portionen = 400 g; `null`-Menge bleibt `null`; servings `null` → Skalierer deaktiviert.

**ClaudeTest – ohne Netz**
- `buildRequestJson` enthält `model = claude-sonnet-5-5`, `output_config.format.type = json_schema`, keinen `temperature`- oder `thinking`-Schlüssel, Quelltext im User-Content.
- `claude_ok.json` (Messages-Antwort mit `text`-Block) → Recipe-Draft.
- `claude_refusal.json` (`stop_reason: refusal`), `claude_error_401.json`, Antwort mit kaputtem JSON → `null` (Aufrufer nimmt Heuristik).

**RecipeConverterTest:** Ingredient-Liste ↔ JSON-Roundtrip inkl. `amount = null` und Umlauten.
