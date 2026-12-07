# Spike 8: Kurzvideos in der App ohne Login (Stand 07.12.2026, headless Chromium)

**Messvorbehalt:** Die IP dieser Umgebung ist bei Google gesperrt. `youtube.com/watch` und `m.youtube.com/watch` antworten mit 302 auf `google.com/sorry`, auch per curl. Daher endet **jede** YouTube-Wiedergabe hier mit Fehler 150 („This content isn’t available“), auch das Google-Demovideo `M7lc1UVf-VE`. Die YouTube-Wiedergabe ist damit **ungeprüft**, ebenso der heutige Weg zur Beschreibung (`Fetch.kt`). Auch Instagram drosselt teils (429). Skripte, Logs und Screenshots liegen in diesem Ordner (`wv*.js`, `yt*.js`, `tt*.js`, `ig.js`, `emb*.js`, `webview*_*.png`).

## A. Eingebetteter Browser (eigene WebView mit Mobil-Website, Leiste „Rezept speichern“ darunter)
Test mit 412×915, Touch, WebView-UA (`; wv`), mit und ohne `X-Requested-With: app.snackable` und zum Vergleich mit dem Chrome-Mobile-UA. **Zwischen WebView-UA, Chrome-UA und dem Header gab es keinen messbaren Unterschied.**

| Plattform | Gemessen | Bewertung |
|---|---|---|
| YouTube | `m.youtube.com/results?search_query=rezept+shorts` zeigt Treffer ohne Login. Ein Tipp öffnet `/shorts/YmMJJ2Pzga4`. Jeder Touch-Swipe ändert `location.href` per pushState: `…/OEkQLGVvGMk` → `…/Hfp8ZgkN85M` → `…/3NP7g52Jemo`. `webView.url` liefert also das aktuelle Short. Die Wiedergabe blieb wegen der IP-Sperre bei t=0 („Melde dich an … kein Bot“). | **~ technisch der beste Kandidat.** Wiedergabe nur auf dem Gerät prüfbar. |
| TikTok | `/foryou`: „Seite nicht verfügbar“. `/tag/rezept`: „Es ist etwas schiefgelaufen“. `/search?q=rezept`: leer. `/@chefkoch`: Kopfzeile ja, Videoraster mit Fehler, dazu ein Modal „TikTok öffnen / Jetzt nicht“. Eine Einzelvideo-Seite `/@chefkoch/video/7713955869783772438` hat ein Bottom-Sheet „Jetzt ansehen“, der Link „Weiter im Web“ schließt es. Danach **spielt das Video mit Ton** (t 1 → 27 s). Ein Swipe führt **nicht** zum nächsten Video, sondern zu einem Raster „Vielleicht gefällt dir“. Die URL bleibt gleich. „App öffnen“-Banner gibt es überall. | **✘ als Feed.** Ohne Login gibt es kein Wischen, nur Einzelseiten. Möglicher Einfluss der Datacenter-IP. |
| Instagram | `/reels/` **spielt ohne Login** (stumm, Autoplay). Ein Modal „Sieh dir dieses Reel in der App an“ lässt sich mit X schließen, danach ist Wischen möglich. Die Inhalte sind allgemein, nicht zum Thema Essen. Die URL war einmal `/reels/DgiPWbTttle/`, danach blieb sie `/reels/`, ist also **nicht verlässlich**. `/explore/tags/rezepte/` leitet auf `/popular/rezepte/` um (SEO-Seite, Login-Hinweis). `/chefkoch/reels/` liefert 429 und dann `/accounts/login`. `/reel/<code>/` zeigt eine Seite ohne CSS und ohne Video. | **✘** (kein Essensbezug, URL unzuverlässig, Login-Wände) |

**Regeln (Wortlaut geprüft für YouTube, sonst aus der Vorrecherche):** Keine der Plattformen verbietet in den AGB ausdrücklich, die Website in einer WebView anzuzeigen. Das Verbot „automated means“ (YouTube: „access the Service using any automated means (such as robots, botnets or scrapers)“, Instagram: „collecting information in an automated way“) trifft eine von Menschen bediente Wiedergabe nicht, solange die App kein DOM ausliest. Das Lesen von `webView.url` ist unkritisch. **Das größere Risiko ist Google Play:** Die Spam-/Minimum-Functionality-Policy verbietet Apps, deren Hauptzweck WebViews fremder Websites ohne Erlaubnis ist. Bei Snackable bleibt die WebView ein Zusatz, ein Restrisiko besteht trotzdem. Bekannte Sperren für WebViews betreffen den **Login**: Google-OAuth `disallowed_useragent` und Facebook Login. Die Wiedergabe ist davon nicht betroffen. `X-Requested-With` hatte im Test keine Wirkung. Android WebView sendet diesen Header seit 2023 ohnehin nur noch an freigegebene Origins. Die YouTube Developer Policies (kein Overlay usw.) gelten für den Embed-Player und nicht für die Website. Die Werbung läuft auf der Website normal.

## B. Offizielle Embeds

**1. YouTube IFrame-API mit Playlist (✔ Liste, ~ UUSH undokumentiert).** `getPlaylist()` liefert ohne Key die Video-IDs:

| Kanal (ID) | UUSH (Shorts) | UULF (lange) | UU (alle) |
|---|---|---|---|
| Chefkoch `UC0OcMVmcGhW0pf5diXEgheA` | 200 / 1,7 s | 200 / 1,5 s | 200 / 0,8 s |
| Felicitas Then `UC3LdGhl7Poqqxk7k6GM-sSw` | 92 / 1,0 s | 200 | 200 |
| LECKER `UCZ1JJhJqY3x6UJaXWEkQDrA` | Fehler 150 nach 0,4 s (vermutlich keine Shorts-Liste) | 127 | 127 |

Die **Obergrenze liegt bei 200 IDs**. UU ist die Mischung aus UUSH und UULF in derselben Reihenfolge, also vermutlich die neuesten zuerst (nicht gegen Daten geprüft). Bei `cueVideoById` in drei Playern (360×640) lagen `onReady` nach ca. 630 ms und Thumbnail plus Titel (z. B. „Der perfekte Pfannkuchen“, 29 s) vor. `playVideo` führte zu den Zuständen 3 und dann zu **Fehler 150** (IP-Sperre, siehe Vorbehalt). Code:
```js
new YT.Player(el,{playerVars:{listType:'playlist',list:'UUSH'+channelId.slice(2)},
 events:{onReady:()=>poll(()=>p.getPlaylist())}})   // Seite mit Origin https://app.snackable
```

**2. Beschreibung:** `Fetch.kt` lädt `youtube.com/watch?v=ID&hl=de` mit dem Consent-Cookie und liest `ytInitialPlayerResponse.videoDetails.shortDescription`, dazu Untertitel über `captionTracks`. Das ist hier **nicht prüfbar** (302 auf `/sorry`). Das ist Scraping und keine API. oEmbed ohne Key funktioniert (Titel, Autor), liefert aber keine Beschreibung.

**3. TikTok**
- (b) **Player v1 ✔ vollständig gemessen.** `player/v1/<id>?autoplay=1&muted=1` spielt ohne Login. Nach außen gesendet werden `onPlayerReady`, `onStateChange` (3 → 1, nach `pause` 2), `onMute`, `onVolumeChange` und `onCurrentTime` (alle 0,5 s). Die Befehle `play`, `pause`, `unMute` und `mute` wirken (Video pausiert bzw. spielt mit Ton weiter):
  ```js
  iframe.contentWindow.postMessage({'x-tiktok-player':true,type:'pause'},'*')
  ```
- (a) **Creator-Embed:** `embed.js` mit Blockquote ist **hier kaputt**: Das nachgeladene `ttwstatic.com/…/embed_lib_v1.0.15.js` liefert 404 (JSON) und wird von ORB geblockt. Ein **direkter iframe auf `tiktok.com/embed/@chefkoch` funktioniert:** Profilkopf, ein horizontales Karussell mit 13 Videos, das erste spielt stumm inline, die übrigen sind vorgeladen. Nach außen meldet er **nur die Höhe** (`{"height":455}`), nicht welches Video gewählt ist. Die IDs liegen im ausgelieferten HTML (curl, ohne Cookie) im Inline-JSON `<script id="__FRONTITY_CONNECT_STATE__">` unter `source.data["/embed/@chefkoch"].videoList`: 13 Einträge mit `id`, **vollständigem `desc` samt Zutatenliste**, `playCount` und signierten `playAddr`. Bewertung: **~ Grauzone.** Das Dokument ist öffentlich und offiziell, aber diese Struktur ist ein undokumentierter interner Zustand. Sie automatisiert auszulesen, ist faktisch Scraping (TikTok-Terms verbieten automatisierte Datenextraktion). Die `playAddr` dürfen nicht benutzt werden (Rehosting).
- (c) **oEmbed ✔:** Ein Video liefert einen `player/v1`-iframe (325×578). Ein Profil liefert die Creator-Blockquote.

**4. Instagram**
- (a) **Profil-Embed `/chefkoch/embed/`:** zeigt 6 Kacheln. Ein Tipp führt auf `/accounts/login`. Im gerenderten Dokument stehen ca. 13 Shortcodes (`DgpG6nzg1m4`, `is_video`, Caption), per curl mit anderem UA dagegen nicht. **Nicht dokumentiert** (die Meta-Doku kennt nur Post-oEmbed) → ~/✘.
- (b) **oEmbed ohne Token ✔:** `graph.facebook.com/v22.0/instagram_oembed?url=…/reel/DgpG6nzg1m4/` liefert eine Blockquote. Der iframe `reel/<code>/embed/captioned/` zeigt die **volle Caption** („Der perfekte Pfannkuchen …“) und **spielt nach einem Tipp inline mit Ton** (t 0 → 5,7 s), ohne Login. Nach außen kommen nur `LOADING`, `MEASURE` und `MOUNTED`, eine Steuerung ist nicht möglich. Die Caption darf laut Meta-Regel nicht in den Parser.

## C. Gesamtbewertung und Ablauf

| Weg | YouTube | TikTok | Instagram |
|---|---|---|---|
| WebView-Website | ~ (URL-Tracking belegt, Wiedergabe auf Gerät prüfen; Play-Policy-Risiko) | ✘ Feed (nur Einzelvideo) | ✘ |
| Embed-Feed | ✔ Player, ~ Liste über UUSH | ✔ Player v1; Liste nur ~ (Embed-JSON) | ✔ Einzel-Reel (Tipp); Liste ~/✘ |

**Empfehlung:**
1. **YouTube:** Kuratierte Kanalliste (Konstante im Code) → unsichtbarer IFrame-Player je Kanal → `getPlaylist()` mit UUSH (200 IDs) → vertikaler Pager mit IFrame-Playern (Base-URL `https://app.snackable` per `loadDataWithBaseURL`). Erreicht ein Player `onStateChange` 1, ist die ID bekannt, und „Rezept speichern“ ruft `quickSave("https://www.youtube.com/shorts/$id")`. Als Alternative mit echtem Shorts-Gefühl: die WebView auf `m.youtube.com/shorts/…` mit `webView.url` (pushState belegt). Für beide gilt: **Gerätetest zwingend**, weil die Wiedergabe hier nicht prüfbar war.
2. **TikTok:** Feed nur aus Video-IDs, die die App schon kennt (gespeicherte Rezepte, Teilen-Menü), abgespielt mit Player v1 plus postMessage. Den Creator-Embed-iframe nur als Stöbern-Ansicht anzeigen, ohne die ID auszulesen. Speichern geht dort nicht, nur „Im Original öffnen“. Das JSON-Lesen erst nach bewusster Entscheidung (Grauzone).
3. **Instagram:** Captioned-Embed pro bekanntem Shortcode, kein Autoplay, Speichern über die Shortcode-URL.

**Performance und Risiken:** Höchstens 3 Player im DOM (vorher, aktuell, nächstes), nur einer spielt. Der TikTok-Creator-Embed lädt allein 13 Videoelemente vor und ist entsprechend schwer. Weitere Risiken: UUSH und die Embed-JSONs können jederzeit wegfallen. Beim WebView-Weg kommen die Play-Policy „WebView fremder Seiten“ und App-Banner bzw. Login-Wände hinzu, die die Plattformen jederzeit verschärfen können.

Quellen: developers.google.com/youtube/iframe_api_reference · youtube.com/t/terms · developers.tiktok.com/doc/embed-player · developers.tiktok.com/doc/embed-creator-profiles · developers.facebook.com/docs/instagram-platform/oembed · support.google.com/googleplay/android-developer/answer/9899034 (Spam/Minimum Functionality, WebView-Apps; Wortlaut nicht live geprüft)
