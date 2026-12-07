# Snackable

**Snackable erfindet nichts – jede Zutat steht so im Original.**

Android-App, die aus Koch-Kurzvideos (YouTube Shorts, TikTok, Instagram) ein gespeichertes Rezept macht: Link teilen, prüfen, nachkochen. Ohne KI, ohne Konto.

| Bibliothek | Rezept mit Originalzeilen | Kochmodus | Dunkel |
|---|---|---|---|
| <img src="docs/screenshots/library_light.png" width="200"> | <img src="docs/screenshots/recipe_photo_light.png" width="200"> | <img src="docs/screenshots/cook_light.png" width="200"> | <img src="docs/screenshots/recipe_dark.png" width="200"> |

## Was die App macht

- **Snack-Feed** – Kochvideos von YouTube und TikTok in der App durchwischen (offizielle Player, ohne Anmeldung) und mit „Rezept speichern“ sofort speichern; das Rezept lädt im Hintergrund.
- **Link teilen oder einfügen** – Teilen aus YouTube, TikTok oder Instagram speichert mit einem Tipp, ohne die App zu verlassen; oder Link in Snackable einfügen.
- **Fertig kochen, Foto machen** – am Ende des Kochmodus wird ein Foto vom eigenen Teller das Rezeptbild.
- **Rezeptseite folgen** – verlinkt die Beschreibung eine Webseite („Rezept auf meinem Blog“), übernimmt Snackable deren schema.org-`Recipe` (JSON-LD) exakt.
- **Offline-Parser** – sonst werden Zutaten und Schritte aus Titel, Beschreibung und ggf. YouTube-Untertiteln erkannt (DE/EN). Nur was wörtlich dasteht.
- **Text nachträglich einfügen** – fehlen einem gespeicherten Rezept Zutaten oder Schritte, den kopierten Text einfügen: Snackable ergänzt nur, was fehlt.
- **Originalzeilen** – zu jeder Zutat lässt sich die Quellzeile einblenden; der komplette Originaltext bleibt gespeichert.
- **Portionen skalieren, abhaken, Kochmodus** – ein Schritt pro Bildschirm, Display bleibt an.
- **Fotos bleiben** – das Vorschaubild wird beim Speichern lokal abgelegt (CDN-Links laufen ab); eigenes Foto per Photo-Picker.
- **Bearbeiten, Favoriten, Suche.**

## Bauen

Voraussetzungen: JDK 17+ (CI nutzt 21), Android SDK mit Platform 37.2 zum Kompilieren (targetSdk 36; `local.properties` → `sdk.dir=…` oder `ANDROID_HOME`).

```sh
./gradlew testDebugUnitTest      # Unit-, Robolectric- und GUI-Tests
./gradlew recordRoborazziDebug   # Screenshots neu nach docs/screenshots/
./gradlew lintDebug              # Android Lint (Ausnahmen mit Begründung in app/lint.xml)
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk (signiert, wenn ein Key gesetzt ist)
```

Release-APK (R8): **≈ 1,55 MB** (davon ≈ 270 KB gebündelte Schriften). CI: `.github/workflows/ci.yml` (Tests, Release-Build, Lint, APK als Artefakt).

## Release signieren

Der Key gehört nie ins Repo (`*.jks` ist ignoriert). Einmalig erzeugen und **sicher aufbewahren** – ohne ihn lassen sich installierte Apps nicht mehr aktualisieren:

```sh
keytool -genkeypair -keystore snackable-release.jks -alias snackable \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Snackable"
```

Lokal: in `~/.gradle/gradle.properties` (nicht im Projekt) eintragen:

```properties
SNACKABLE_KEYSTORE=/absoluter/pfad/snackable-release.jks
SNACKABLE_KEYSTORE_PASSWORD=…
SNACKABLE_KEY_ALIAS=snackable
SNACKABLE_KEY_PASSWORD=…
```

CI: unter *Settings → Secrets and variables → Actions* die Secrets `SNACKABLE_KEYSTORE_BASE64` (`base64 -w0 snackable-release.jks`), `SNACKABLE_KEYSTORE_PASSWORD`, `SNACKABLE_KEY_ALIAS` und `SNACKABLE_KEY_PASSWORD` anlegen. Ohne Key/Secrets entsteht eine unsignierte APK.

## Aufbau

```
app/src/main/java/app/snackable/
  MainActivity.kt         Theme, Screen-Umschaltung
  SnackableApp.kt         Application: ein RecipeStore und der Feed für App, Teilen und Snack-Feed
  RecipeStore.kt          JSON-Datei-Store, Sofort-Speichern, Laden im Hintergrund, Wiederaufnahme
  QuickSave.kt            Teilen (ShareActivity ohne UI)
  FeedRepository.kt, FeedSources.kt, FeedWeb.kt  Snack-Feed: Daten (Creator-Liste, Video-IDs, Mischung, Cache)
  BrowserMeta.kt          Instagram-Beschreibung über eine unsichtbare WebView
  SnackableViewModel.kt   Navigation, Add-Flow, Speichern, Fotos
  data/Recipe.kt          Modell + JSON (org.json)
  extract/                Links, HTTP + Plattform-Parser, Heuristik, JSON-LD
  ui/FeedScreen.kt, FeedPlayer.kt  Snack-Feed: Pager, Bühne, Leiste; Player (WebView) hinter einem kleinen Interface
  ui/                     Compose-Screens, gemeinsame Bausteine (Kit.kt), Foto-Store, Theme
app/src/test/             JVM-Tests + Fixtures, Robolectric/Roborazzi, Live-Prüfung (von Hand)
docs/                     Plan, Design, Recherche, Retros, Screenshots, Mockup-Generator
```

Abhängigkeiten: nur Compose (BOM), activity-compose, lifecycle-viewmodel-compose. Versionen in `gradle/libs.versions.toml`.

## Datenschutz

Kein Konto, kein Tracking, keine Analytics. Rezepte und Fotos liegen nur auf dem Gerät (`filesDir`, kein Cloud-Backup). Netzwerk nur, um den geteilten Link, die darin verlinkte Rezeptseite und das Vorschaubild zu laden, und für den Snack-Feed: Die Videos spielen in den offiziellen Playern von YouTube und TikTok (eigene WebViews, ohne Anmeldung; die Plattformen sehen diese Wiedergabe wie in jedem eingebetteten Player), die Video-Listen der kuratierten Creator werden zwischengespeichert, gesehene Video-IDs bleiben lokal. Berechtigungen: `INTERNET` und `ACCESS_NETWORK_STATE` (nur um „offline“ zu erkennen).

## Grenzen

- Rezepte, die nur im Video gesprochen oder eingeblendet werden, fehlen – außer YouTube liefert Untertitel.
- Scraping kann brechen, wenn Plattformen ihr Markup ändern (Parser sind gegen Fixtures getestet, Fix ist meist klein).
- Instagram gibt den Text nur echten Browsern frei: Snackable lädt den Beitrag dafür kurz unsichtbar (ohne Login, ohne bleibende Cookies). Klappt das nicht, „Original öffnen“ und die Beschreibung einfügen – auch nachträglich im gespeicherten Rezept.
- Link-Sammlungen (linktr.ee u. ä.) werden nicht aufgelöst.

## Mehr

- [docs/PROJECT.md](docs/PROJECT.md) – Stand, User Stories, Architektur, Testplan
- [docs/DESIGN.md](docs/DESIGN.md) – Gestaltung, Screens, Barrierefreiheit
- [docs/RESEARCH.md](docs/RESEARCH.md) – Markt und Wettbewerb
- [docs/RETRO.md](docs/RETRO.md) – Retros und Maßnahmen je Sprint

## Live-Prüfung mit echten Links

Nur von Hand, nicht in CI (fremde Inhalte, Netz):

```sh
SNACK_LIVE=$PWD/docs/live-links.txt ./gradlew testDebugUnitTest --tests '*LiveLinksTest*'
```

Bericht: `app/build/live-report.md`. Nach jeder Änderung in `extract/` wiederholen und mit dem letzten Bericht vergleichen.
