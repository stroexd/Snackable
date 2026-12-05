# Snackable

**Snackable erfindet nichts – jede Zutat steht so im Original.**

Android-App, die aus Koch-Kurzvideos (YouTube Shorts, TikTok, Instagram) ein gespeichertes Rezept macht: Link teilen, prüfen, nachkochen. Ohne KI, ohne Konto.

| Bibliothek | Rezept mit Originalzeilen | Kochmodus | Dunkel |
|---|---|---|---|
| <img src="docs/screenshots/library_light.png" width="200"> | <img src="docs/screenshots/recipe_photo_light.png" width="200"> | <img src="docs/screenshots/cook_light.png" width="200"> | <img src="docs/screenshots/recipe_dark.png" width="200"> |

## Was die App macht

- **Link teilen oder einfügen** – aus dem Share-Sheet von YouTube, TikTok, Instagram oder per Zwischenablage.
- **Rezeptseite folgen** – verlinkt die Beschreibung eine Webseite („Rezept auf meinem Blog“), übernimmt Snackable deren schema.org-`Recipe` (JSON-LD) exakt.
- **Offline-Parser** – sonst werden Zutaten und Schritte aus Titel, Beschreibung und ggf. YouTube-Untertiteln erkannt (DE/EN). Nur was wörtlich dasteht.
- **Originalzeilen** – zu jeder Zutat lässt sich die Quellzeile einblenden; der komplette Originaltext bleibt gespeichert.
- **Portionen skalieren, abhaken, Kochmodus** – ein Schritt pro Bildschirm, Display bleibt an.
- **Fotos bleiben** – das Vorschaubild wird beim Speichern lokal abgelegt (CDN-Links laufen ab); eigenes Foto per Photo-Picker.
- **Bearbeiten, Favoriten, Suche.**

## Bauen

Voraussetzungen: JDK 17+ (CI nutzt 21), Android SDK mit Platform 35 (`local.properties` → `sdk.dir=…` oder `ANDROID_HOME`).

```sh
./gradlew testDebugUnitTest      # Unit-, Robolectric- und GUI-Tests
./gradlew recordRoborazziDebug   # Screenshots neu nach docs/screenshots/
./gradlew lintDebug              # Android Lint (Ausnahmen mit Begründung in app/lint.xml)
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release-unsigned.apk
```

Release-APK (R8, unsigniert): **1 155 626 Bytes (≈ 1,1 MB)**. CI: `.github/workflows/ci.yml` (Tests, Release-Build, Lint, APK als Artefakt).

## Aufbau

```
app/src/main/java/app/snackable/
  MainActivity.kt         Share-Intent, Theme, Screen-Umschaltung
  SnackableViewModel.kt   Navigation, Add-Flow, Speichern, Fotos
  data/Recipe.kt          Modell + JSON-Datei-Store (org.json)
  extract/                Links, HTTP + Plattform-Parser, Heuristik, JSON-LD
  ui/                     Compose-Screens, Thumbnail-Store, Theme
app/src/test/             JVM-Tests + Fixtures, Robolectric/Roborazzi
docs/                     Plan, Design, Recherche, Screenshots
```

Abhängigkeiten: nur Compose (BOM), activity-compose, lifecycle-viewmodel-compose. Versionen in `gradle/libs.versions.toml`.

## Datenschutz

Kein Konto, kein Tracking, keine Analytics. Rezepte und Fotos liegen nur auf dem Gerät (`filesDir`, kein Cloud-Backup). Netzwerk nur, um den geteilten Link, die darin verlinkte Rezeptseite und das Vorschaubild zu laden.

## Grenzen

- Rezepte, die nur im Video gesprochen oder eingeblendet werden, fehlen – außer YouTube liefert Untertitel.
- Scraping kann brechen, wenn Plattformen ihr Markup ändern (Parser sind gegen Fixtures getestet, Fix ist meist klein).
- Instagram gibt den Text ohne Login oft nicht frei → Beschreibung manuell einfügen.
- Link-Sammlungen (linktr.ee u. ä.) werden nicht aufgelöst.

## Mehr

- [docs/PROJECT.md](docs/PROJECT.md) – Stand, User Stories, Architektur, Testplan
- [docs/DESIGN.md](docs/DESIGN.md) – Gestaltung, Screens, Barrierefreiheit
- [docs/RESEARCH.md](docs/RESEARCH.md) – Markt und Wettbewerb
