# YouTube Shorts in Snackable: was ist erlaubt, was geht technisch (Stand 07.12.2026)

Grundlage: YouTube Developer Policies (zuletzt aktualisiert 06.11.2026), Policy-Guide (14.09.2026), Required Minimum Functionality (RMF), Data-API-Doku und Revision History, eigene Live-Tests vom 07.12.2026. Das ist keine Rechtsberatung.

## 1. Abspielen (IFrame/Embed in der WebView)
- ✔ `youtube.com/embed/ID` funktioniert auch für Shorts. Das oEmbed eines Shorts liefert ein Hochformat-iframe (113×200). Eine offizielle Shorts-Embed-Doku gibt es nicht. Empfohlen ist die IFrame Player API in einer Android-`WebView` (RMF nennt „`WebView` or `CustomTabs`“).
- ✘ **Referer ist Pflicht:** „In WebView integrations … `HTTP Referer` is empty by default“. Er muss gesetzt werden, z. B. per `loadDataWithBaseURL` und `baseUrl` = App-ID: „the domain name must be your application identifier“. Ohne Referer blockiert YouTube die Wiedergabe mit Fehler 153 (YouTube-Hilfe 171780).
- ✘ Mindestgröße: „viewport that is at least 200px by 200px“.
- ✘ Autoplay erst, wenn der Player sichtbar ist: „must not initiate an automatic playback until the player is visible and more than half of the player is visible“. Außerdem gilt: „must not have more than one YouTube player that automatically plays content simultaneously“. Im Feed darf also nur der aktuelle Player laufen, vorgeladene Player müssen pausiert sein.
- ✘ Keine Overlays: „must not display overlays, frames, or other visual elements in front of any part of a YouTube embedded player“. Ausnahme laut Guide: Overlays für Einwilligung und Steuerung (Mute, Play usw.), solange sie die Player-UI nicht stören. **Ein „Rezept speichern“-Button gehört deshalb neben oder unter den Player, nicht darüber.**
- ✘ Den Player nicht verändern („modify, build upon, or block any portion or functionality of a YouTube player“). Keine Werbung blocken (III.I.5). Keine Links oder Related-Videos ausblenden. Links müssen in der YouTube-App öffnen.
- ✘ Keine Hintergrundwiedergabe (III.I.9: „background player“). Kein Download und kein Offline-Cache der Videos (III.E.1).
- ✘ Pro eingebettetem Video den Made-for-Kids-Status prüfen und Tracking für solche Videos abschalten.
- ✘ Nicht einbettbare Videos: `status.embeddable=false` aus `videos.list`, oder Suche mit `videoEmbeddable=true`. Laut Doku können Videos trotzdem blockiert sein („due to platform policies or third-party claims“). Deshalb `onError` des Players abfangen (Codes 101/150) und das Video überspringen.
- ~ **Eigener vertikaler Swipe-Feed:** Kein Verbot speziell für Feeds oder Shorts. Entscheidend ist III.I.1: „must not mimic or replicate YouTube's core user experiences … unless they add significant independent value“. Dazu das Beispiel „must not recreate the browse experience … without adding significant independent value“. Der Guide nennt „mass aggregate embedded videos, creating an identical copy of YouTube“. Ein reiner Shorts-Klon ist also riskant. Ein thematisch kuratierter Koch-Feed mit eigenem Mehrwert (Rezept-Extraktion, Einkaufsliste) ist vertretbar, aber Auslegungssache. Einen YouTube-Look sollte man vermeiden. Der Guide empfiehlt im Zweifel ein „API Compliance Audit“.

## 2. Entdecken (woher die Videos kommen)
- **Data API v3, neue Quota (seit 01.06.2026 granular):** `search.list` hat ein eigenes Kontingent: „default quota allocation of 100 search.list calls … and 10,000 units per day combined for all other endpoints“. Weil der Key in der App steckt, gelten **100 Suchen pro Tag für alle Nutzer zusammen**. Damit ist eine Live-Suche pro Nutzer ✘ nicht praktikabel. `videos.list` und `playlistItems.list` kosten 1 Einheit, `videos.list` fragt bis zu 50 IDs pro Aufruf ab.
- Parameter `videoDuration` (`short`/`medium`/`long`), `videoCategoryId`, `relevanceLanguage`, `regionCode` und `videoEmbeddable` gibt es. Die Doku nennt für `short` keine Grenze mehr (früher „<4 min“). Eine Shorts-Kennzeichnung gibt es in der API **nicht**.
- **Shorts erkennen:** Laut YouTube-Hilfe sind Videos ab 15.10.2024 Shorts, wenn sie „square or vertical aspect ratio up to three minutes“ haben. Mögliche Heuristiken: `contentDetails.duration` ≤ 180 s plus Hochformat. Andere Wege sind ✘ inoffiziell:
  - `GET /shorts/ID` liefert 200 für ein Short und 303 auf `/watch` für ein normales Video (im Test bestätigt), ist aber Scraping-nah.
  - Die Uploads-Playlist `UUSH…` statt `UC…` (getestet, Titel „Short videos“) ist undokumentiert.
  - Im RSS-Feed zeigt `link rel=alternate` auf `/shorts/`.
- **API-Key in der App:** Üblich und technisch nötig ohne Backend. Mit Android-Restriktion (Paketname + SHA-1) bleibt er extrahierbar, und Missbrauch belastet das eigene Kontingent. Die Policy verbietet: „embed your API Credentials in open source projects“. Bei öffentlichem Repo muss der Key per Build-Secret rein und darf nicht im Code stehen. Außerdem gilt ein API-Projekt pro API-Client.
- **RSS ohne Key** (`/feeds/videos.xml?channel_id=…` bzw. `playlist_id=UUSH…`): funktioniert noch (getestet). Der Feed liefert die letzten 15 Einträge mit Titel, Thumbnail, Datum und **`media:description` in voller Länge** (im Test bis ca. 2.000 Zeichen). Das ist aber ✘/~ **heikel:** Die robots.txt von YouTube enthält `Disallow: /feeds/videos.xml`. Die YouTube-AGB verbieten Zugriff „using any automated means … except … public search engines … or with YouTube's prior written permission“. Als API-Client gilt außerdem III.I.14 (Daten nur über API Services beziehen) und III.E.6 (kein Scraping). RSS gehört nicht zu den dokumentierten API Services. Die gelegentliche Abfrage durch einen Feedreader ist gelebte Praxis, eine Grundlage für ein Produkt ist es nicht.

## 3. Rezept aus dem Feed speichern
- ✔ `snippet.description` über `videos.list` lesen ist normale Nutzung (ohne Login sind das Non-Authorized Data).
- ✘ **Speicherdauer:** „may temporarily store limited amounts of Non-Authorized Data … not longer than 30 calendar days … must either delete or refresh“. Daten müssen möglichst aktuell gehalten werden (III.E.4.e). Titel, Beschreibung und Thumbnail-URL dürfen also **nicht dauerhaft unverändert** liegen bleiben.
- Praktikabel: Die App prüft gespeicherte Video-IDs alle ≤ 30 Tage per `videos.list` (50 IDs = 1 Einheit). Gelöschte oder private Videos führen zum Löschen der API-Daten.
- ~ Ob ein vom Parser **abgeleitetes Rezept** (Zutaten/Schritte, ggf. vom Nutzer bearbeitet) noch „API Data“ ist, sagt die Policy nicht. III.E.4.h („create new or derived data or metrics“) zielt nach dem Guide auf Metriken. Konservativ: Bei Abruf über die API das Rezept als nutzereigene Notiz behandeln (Nutzer bestätigt/bearbeitet), die Original-Beschreibung nicht dauerhaft speichern und den Refresh/Delete-Zyklus einhalten.
- Hinweis zum Ist-Stand: Liest Snackable die Beschreibung heute direkt von der Watch-Seite oder Untertitel über `timedtext`, ist das außerhalb der API Scraping (`/timedtext_video` steht ebenfalls in robots.txt). Das sollte getrennt bewertet werden.

## 4. Beispiele im Play Store
- **ShortsCurator** (`com.shortscurator.app`, 50+ Downloads, Update 29.07.2026) hat einen vertikalen Shorts-Feed in 17 Kategorien und schreibt: „uses the official YouTube Data API v3 to fetch publicly available Shorts“.
- **ShortFlow** (`com.shortflow.app`, 100+ Downloads, Update 03.11.2026) baut einen Shorts-Feed aus gewählten Themen und Creators.
- Beide sind sehr klein. Ihre Existenz belegt **keine** Policy-Konformität. Ein großer, etablierter Vertreter mit eingebettetem Shorts-Swipe-Feed wurde nicht gefunden.

## Empfehlung für Snackable
1. **Data API mit Key statt RSS.** RSS widerspricht robots.txt und AGB und ist als Produktbasis zu riskant.
2. **Kuratierte Kanalliste statt Suche.** Eine fest eingebaute oder per App-Update gepflegte Liste deutscher Koch-Kanäle. Abruf der Shorts über `playlistItems.list` (UUSH-Playlist; undokumentiert, Fallback ist die UU-Playlist plus Dauerfilter), dann `videos.list` für Dauer, `embeddable`, `madeForKids` und Beschreibung. Das kostet nur wenige Einheiten pro Nutzer und Tag, `search.list` höchstens sparsam.
3. **Player regelkonform:** IFrame API, Referer = Paketname, nur ein aktiver Player, Speichern-Button außerhalb des Players, kein Hintergrund-Play, Fehler 101/150/153 überspringen.
4. **Speichern:** Rezept plus Video-ID speichern und API-Felder alle 30 Tage per `videos.list` auffrischen oder bei Löschung entfernen.
5. **Mehrwert klar machen:** Koch- und Rezept-Fokus, kein YouTube-Klon-Design. Vor einem breiten Release ein API Compliance Audit beantragen. Der Key kommt nicht ins Repo.

**Offen:** ob ein Swipe-Feed als „core user experience“ gewertet wird; ob ein geparstes Rezept unter die 30-Tage-Regel fällt; ob die UUSH-Playlists stabil bleiben.

## Quellen
- https://developers.google.com/youtube/terms/developer-policies
- https://developers.google.com/youtube/terms/developer-policies-guide
- https://developers.google.com/youtube/terms/required-minimum-functionality
- https://developers.google.com/youtube/v3/determine_quota_cost
- https://developers.google.com/youtube/v3/revision_history (01.06.2026 granulare Quota)
- https://developers.google.com/youtube/v3/docs/search/list , https://developers.google.com/youtube/v3/docs/videos
- https://support.google.com/youtube/answer/171780 (Embedding, Fehler 153)
- https://support.google.com/youtube/answer/15424877 (3-Minuten-Shorts)
- https://www.youtube.com/t/terms , https://www.youtube.com/robots.txt
- https://play.google.com/store/apps/details?id=com.shortscurator.app , https://play.google.com/store/apps/details?id=com.shortflow.app
