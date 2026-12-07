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
