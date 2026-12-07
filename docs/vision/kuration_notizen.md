# Kuration Koch-Creator – Notizen (Stand 2026-12-07)

## Methode
- **YouTube:** Für jeden Handle wurde die Kanalseite per curl geladen (`-L` ist nötig, weil `/@handle` per 303 umleitet). `externalId` liefert die UC-ID, `vanityChannelUrl` den kanonischen Handle.
  - Die Shorts-Playlist `UUSH…` wurde geprüft. **Wichtig:** `playlist?list=UUSH…` gibt **immer HTTP 200** zurück, auch für eine erfundene ID. Der Statuscode allein beweist also nichts. Als Existenzbeleg gilt deshalb: Die Playlist-Seite enthält Video-IDs **und** `feeds/videos.xml?playlist_id=UUSH…` liefert 200 (bei nicht existierenden Playlists kommt 404).
  - Die Stichprobe der Beschreibungen kommt aus dem UUSH-Feed (`media:description` der neuesten 15 Shorts). Die Watch- und Shorts-Seiten liefern von dieser IP aus `LOGIN_REQUIRED` oder 429, `shortDescription` war dort also nicht lesbar.
  - Heuristik „Rezept in Beschreibung“: mindestens 5 Punkte aus Mengenangaben (g, ml, EL, TL, Stück …), plus 3 Punkte für die Wörter „Zutaten“ oder „Zubereitung“. Einstufung: ab 2/3 der Stichprobe **ja**, ab 1/3 **teils**, darunter **nein**. Einzelne Beschreibungen wurden von Hand gegengelesen (z. B. Chefkoch, Henssler, Staupitopia, ricoimmerfit, Emmi, Einfach Backen): Sie enthalten tatsächlich vollständige Zutatenlisten, meist auch Schritte.
- **TikTok:** Geprüft wurde `tiktok.com/embed/@handle`. Bei 200 enthält die Seite JSON mit `userInfo` und `videoList` (Beschreibungen der letzten ca. 10–13 Videos). Bei nicht existierenden Profilen kommt 400. Das Datum wurde aus der Video-ID abgeleitet (`id >> 32` = Unix-Zeit). Dieselbe Heuristik wie bei YouTube.
- **Instagram:** Siehe Einschränkung unten.

## Einschränkung Instagram
- `instagram.com/<handle>/embed/` liefert **für jeden Handle 200**, auch für frei erfundene. Die Seite ist eine client-gerenderte Fehlerseite (`httpErrorPage`), auch bei echten Profilen. Die Profilseite leitet ohne Login per 302 zum Login um, WebFetch bekommt 429. Einen inoffiziellen API-Zugriff (`web_profile_info`) habe ich nicht genutzt.
- Deshalb gilt als Existenznachweis: Der IG-Handle ist **auf dem eigenen, per HTTP geprüften YouTube-Kanal des Creators verlinkt** (Header- und Link-Bereich der Kanalseite, ausgelesen per curl). Zusätzlich lieferte `embed/` jeweils 200.
- IG-Captions sind ohne Login nicht lesbar. `recipeInDescription` steht deshalb auf `unbekannt`. `recipeInDescriptionProxy` gibt die Einstufung desselben Creators auf YouTube oder TikTok an.
- Es sind nur 23 Instagram-Einträge. Bei weiteren Kandidaten fehlte eine eindeutige Verlinkung von YouTube.

## Auffälligkeiten
- **Handles unterscheiden sich je Plattform:** Einfach Backen heißt auf YouTube @einfachbacken, auf TikTok @einfachbacken.de (@einfachbacken auf TikTok ist ein fremdes Mini-Profil). Leckerschmecker heißt auf TikTok und IG @leckerschmecker.me. Henssler: YouTube @hensslers, TikTok und IG @hensslersschnellenummer. Muhi & Noemi: YouTube @MuhiNoemi, sonst @mokka.ccino. realfoodbro auf YouTube: @-realfoodbro-. Sally: TikTok @sallyswelt_official (@sallyswelt ist fremd oder inaktiv).
- **Kanäle mit Shorts-Tab, aber ohne UUSH-Feed (404):** LECKER (@LECKERde), essen&trinken, Simply Yummy, KochDichTürkisch, Airfryer Hähnchen. Für eine UUSH-basierte Übernahme sind sie derzeit nicht nutzbar und wurden nicht aufgenommen.
- **Nur Link statt Rezept („nein“), nicht aufgenommen:** EDEKA, Kaufland, Lidl, Thermomix Deutschland (verweist auf Cookidoo), Betty Bossi, CALLEkocht (Fließtext ohne Mengen), Backen mit Christina, Marcel Paa (YouTube), Kikis Kitchen (YouTube 4/15, TikTok 0/13), 030 BBQ, betelsfoodfeast (Food-Tests), Eat this! (nur Kurzbeschreibung), KochMalSchnell (Link).
- **Inaktiv oder kaum aktiv, nicht aufgenommen:** Einfach Tasty (letztes Video 08/2026, sonst sehr gut: 13/15), Philipp Steuer YouTube (09/2026; als IG-Eintrag enthalten), Jannik kocht (12/2025), Thermitwins, Bianca Zapatka (YouTube/TikTok), Felicitas Then.
- **Nicht deutsch:** ElaVegan und Airfryer Frau (Beschreibungen englisch), fitgreenmind (überwiegend englisch, 3/10).
- **Grenzfälle in der Liste:** Fitnesskoch Tim auf YouTube (nur 1 Short in 30 Tagen, auf TikTok aktiv). Mrs Flury und Marcel Paa sind Schweizer Creator (Hochdeutsch, CH-Begriffe wie „Guetzli“). Mama Balkan bringt Balkanküche, teils mit Verweis auf das Langvideo.
- **Werbung:** Viele Beschreibungen beginnen mit „Anzeige“ oder „Werbung“ (OptiGriller, Henssler, Sally, Foodwerk). Das Rezept steht trotzdem meist darunter.
- **Drittanbieter-Listen** (Heepsy, iqfluence, Modash) sind stark verrauscht: viele Mukbang-, Test- oder Comedy-Accounts ohne Rezepte (z. B. theschnuggs, sternekochemanuel.1, einfacherezepte.6, basnaskueche0). Sie wurden nur als Kandidatenquelle genutzt.

## K1 Instagram-Reels (Sprint 8b, Stand 2026-12-07)

**Ergebnis:** 8 Creator, 45 Reels (zuerst 50, 5 nach TEST-Befund entfernt, siehe Ausschlüsse) in `app/src/main/assets/creators.json` (je Creator neueste zuerst; das Datum folgt aus der Shortcode-ID).

**Methode (wie ein Mensch kuratiert, kein Auslesen von Profilen):**
- **Finden:** Websuche nach „<Anzeigename> on Instagram“. Treffer sind meist Pinterest-Pins, die ein Reel gespeichert haben. Die öffentliche Pin-Seite nennt das Quell-Reel (`instagram.com/reel/<code>/`). Dazu kommen: eine einzelne Websuche (DuckDuckGo, HTML-Version) nach Reels von @mrsflury, ein Reel, das Mrs Flury auf ihrer Rezeptseite einbettet (mrsflury.com, „Gebrannte Mandeln“), und die 4 gemessenen Chefkoch-Reels aus §6.3. DuckDuckGo zeigte ab der dritten Anfrage eine Bot-Abfrage. Ich habe sie nicht umgangen und die Suchmaschine danach nicht mehr benutzt.
- **Ohne Ertrag:** Sitemaps der Creator-Websites (Emmi, Staupitopia, Einfach Malene, Hier kocht Alex, VeganeWunder, Sally, Sandra, Einfach Backen, Leckerschmecker, Foodwerk): je 30 neueste Rezeptseiten, keine eingebetteten Reels. Bei Mrs Flury war es 1 von 120 Seiten. Link-in-Bio-Seiten (oetker.de/insta, mrsflury.com/insta-2b1, lnk.bio/leckerschmecker, ZauberTopf „Insta-Favorites“) enthalten keine Reel-Links.
- **Prüfen:** Jedes Kandidaten-Reel habe ich einzeln über das offizielle Embed `https://www.instagram.com/reel/<code>/embed/captioned/` in Chromium ohne Login geöffnet, mit 6–9 s Abstand. Die Variante `captioned` ist nur zum Lesen der Caption da. Die App nutzt `/embed/`. Aufgenommen wurde ein Reel nur, wenn alle vier Bedingungen erfüllt sind: das Embed lädt ohne Login, der Inhaber im Embed ist der eingetragene Handle, es ist ein Video (Tonzeile oder Play-Knopf im Embed) und es zeigt Essen bzw. ein Rezept.
- **Zutatenliste in der Caption:** bei 40 von 45 Reels. Ausnahme ist Leckerschmecker (5 Reels): Die Caption verlinkt das Rezept auf leckerschmecker.me, die Videos zeigen das Rezept vollständig. Sie wurden aufgenommen, weil sonst nur 7 Creator zusammenkämen. Beim Speichern ist dort eher „Ohne Rezept“ zu erwarten (G3 in Gerätetest 2 beobachten).

| Creator (Handle) | Reels | Quelle |
|---|---|---|
| chefkoch | 5 | 2 der 4 Reels aus §6.3, dazu 3 Pinterest-Pins |
| hensslersschnellenummer | 4 | Pinterest-Pins |
| dr.oetker_deutschland | 7 | Pinterest-Pins |
| mrsflury | 13 | eine Websuche (DuckDuckGo); die Reels aus Pin und mrsflury.com-Einbettung sind entfernt |
| veganewunder | 8 | Pinterest-Pins („Chris Washington on Instagram“) |
| leckerschmecker.me | 5 | Pinterest-Pins |
| fitnesskoch_tim | 2 | Pinterest-Pins („Tim Waida“) |
| zaubertopfclub | 1 | Pinterest-Pin; der IG-Handle von ZauberTopf ist `zaubertopfclub`, nicht `zaubertopf.de` wie in creators_kuration.json |

**Ausgeschlossen (mit Grund):**
- chefkoch `Dgpzt0RRZ1K`, `DgiLEtUhU61` (Start-Reels aus §6.3): Werbung für CHEFKOCH PLUS („Kommentiere ‚Weihnachten‘“), kein Rezept in der Caption.
- chefkoch `DCG9eZ3sRRV`, `DC1Ty8yvw8r`, dr.oetker_deutschland `DCMDormtGxG`, einfachbacken `B4iJOF6KJEx`: Foto-Beiträge, kein Video.
- zaubertopfclub `CYBQNVMqCHd`: Karussell, kein Reel. `CnR-UB2Khea`: Küchentipp (Salat waschen), kein Rezept.
- leckerschmecker.me `C66lkSqrAEr`: Embed meldet „Beitrag entfernt“. `C3fEzjvJQ_J`: zweites Video zum selben Rezept wie `C3xJ3ZxK7A7`. `C4BTQ0IBaxA`: weder Rezept noch Rezeptlink.
- mrsflury `DgU0lY_oeFt`, `DDSDZrNMr3J`, `Co1mZKOvvbP`, `Coc4MzpJscE`, `Cb16kMCpPN4` (TEST-Befund 07.12.): Das Embed meldet zwar „ready“, die Karte zeigt aber kein Video, und ein Tipp öffnet das Reel außerhalb. Im Feed taugen sie damit nicht. Entfernt, ohne Ersatz, weil kein sofort geprüfter Ersatz vorlag.
- mrsflury `DeHzXq1PGxH`: Repost von `DWvObPwvsoj`. `CReBqnhHnOW`: Caption ohne Zutatenliste.
- `DVqIxXfDIw9` (gefunden als Quelle bei highproteinjoe): Das Reel gehört @air_frying_kowa, nicht zur Kurationsliste.
- **Nicht gefunden:** Für Emmi kocht einfach, Einfach Backen, Staupitopia, Hier kocht Alex, highproteinjoe, Sallys Welt, Einfach Malene, Muhi & Noemi und Sandras Kochblog ergab die Suche kein öffentlich verlinktes Reel. Bei Einfach Backen gab es nur ein Foto von 2019. Für mehr Reels und Creator braucht es einen Menschen mit Instagram-Account, der Profile von Hand durchsieht (nicht automatisiert), oder die Rechtsprüfung zu §6.3 (A).

**Hinweise:** Die Verteilung ist ungleich (Mrs Flury 18, ZauberTopf 1). Der Round-Robin der App mischt pro Creator, daher kommt Mrs Flury nicht öfter, sondern nur länger. Viele Reels sind von 2024/25. Das ist unkritisch, weil Rezepte nicht veralten (§6.3). Das Embed kann einzelne Reels später sperren (Creator schaltet Einbettung ab, Löschung). Dann erscheint die Fehlerkarte, und die nächste Kuration entfernt das Reel.

**Je Reel: Creator, Datum des Reels, Datum der Prüfung im Embed**

| Handle | Reel | Reel vom | geprüft |
|---|---|---|---|
| chefkoch | `DgpG6nzg1m4` | 2026-12-07 | 2026-12-07 |
| chefkoch | `Dgm6YBlRlGj` | 2026-12-06 | 2026-12-07 |
| chefkoch | `DGXvgFrN-hY` | 2025-02-22 | 2026-12-07 |
| chefkoch | `C7Wh_wAo931` | 2024-05-24 | 2026-12-07 |
| chefkoch | `C3sUDKRohMp` | 2024-02-23 | 2026-12-07 |
| hensslersschnellenummer | `DKrDUvDvUBc` | 2025-06-09 | 2026-12-07 |
| hensslersschnellenummer | `DGxmpxct2b0` | 2025-03-04 | 2026-12-07 |
| hensslersschnellenummer | `C-mg9sypbGj` | 2024-08-13 | 2026-12-07 |
| hensslersschnellenummer | `C1wMR0gtD90` | 2024-01-06 | 2026-12-07 |
| dr.oetker_deutschland | `DCYZTsut6nR` | 2024-11-15 | 2026-12-07 |
| dr.oetker_deutschland | `DA7srZds0yJ` | 2024-10-10 | 2026-12-07 |
| dr.oetker_deutschland | `DAYFC3bMjvL` | 2024-09-26 | 2026-12-07 |
| dr.oetker_deutschland | `C_uqjXGMKKr` | 2024-09-10 | 2026-12-07 |
| dr.oetker_deutschland | `C_KnboBMriv` | 2024-08-27 | 2026-12-07 |
| dr.oetker_deutschland | `C_AiCYgMsVN` | 2024-08-23 | 2026-12-07 |
| dr.oetker_deutschland | `C-4l4klMbES` | 2024-08-20 | 2026-12-07 |
| mrsflury | `DeofG-nMY1k` | 2026-10-18 | 2026-12-07 |
| mrsflury | `DdgJYwGMc1t` | 2026-09-20 | 2026-12-07 |
| mrsflury | `Dc1UJSVMREw` | 2026-09-03 | 2026-12-07 |
| mrsflury | `DaVkGS9shbQ` | 2026-07-03 | 2026-12-07 |
| mrsflury | `DYPZHCJsx74` | 2026-05-12 | 2026-12-07 |
| mrsflury | `DYG3521MSBJ` | 2026-05-09 | 2026-12-07 |
| mrsflury | `DW5iIw5h39w` | 2026-04-09 | 2026-12-07 |
| mrsflury | `DWvObPwvsoj` | 2026-04-05 | 2026-12-07 |
| mrsflury | `DKIApO9MYw3` | 2025-05-26 | 2026-12-07 |
| mrsflury | `DJXEIVoMi9Z` | 2025-05-07 | 2026-12-07 |
| mrsflury | `DHMLSOOMp6o` | 2025-03-14 | 2026-12-07 |
| mrsflury | `DFSvyecMZbh` | 2025-01-26 | 2026-12-07 |
| mrsflury | `DBwfSHzMW57` | 2024-10-30 | 2026-12-07 |
| veganewunder | `DIqR3FEq7q8` | 2025-04-20 | 2026-12-07 |
| veganewunder | `C-PlHAXKEGs` | 2024-08-04 | 2026-12-07 |
| veganewunder | `C9Mh7XsqsYn` | 2024-07-09 | 2026-12-07 |
| veganewunder | `C0WRFovKTFr` | 2023-12-02 | 2026-12-07 |
| veganewunder | `Cz5yzC4sUCL` | 2023-11-21 | 2026-12-07 |
| veganewunder | `CmgaoQYgjac` | 2022-12-23 | 2026-12-07 |
| veganewunder | `CjptyCbK4Da` | 2022-10-13 | 2026-12-07 |
| veganewunder | `CJ023kAKjG-` | 2021-01-09 | 2026-12-07 |
| leckerschmecker.me | `C8FQqkosfrV` | 2024-06-11 | 2026-12-07 |
| leckerschmecker.me | `C6RY1cSMlY3` | 2024-04-27 | 2026-12-07 |
| leckerschmecker.me | `C6Eg3GfPTOj` | 2024-04-22 | 2026-12-07 |
| leckerschmecker.me | `C3xJ3ZxK7A7` | 2024-02-25 | 2026-12-07 |
| leckerschmecker.me | `C2xeo1QCSKd` | 2024-01-31 | 2026-12-07 |
| fitnesskoch_tim | `C9xYgjKs7Hn` | 2024-07-23 | 2026-12-07 |
| fitnesskoch_tim | `C64MS34stiV` | 2024-05-12 | 2026-12-07 |
| zaubertopfclub | `DMdMt53NY5t` | 2025-07-23 | 2026-12-07 |
