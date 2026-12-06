#!/usr/bin/env python3
"""Snackable-Mockups: HTML je Screen/Richtung/Modus -> PNG via headless Chromium.

Aufruf: python3 build.py [richtung ...]   (Richtung = CSS-Datei in themes/)
"""
import pathlib, subprocess, sys

ROOT = pathlib.Path(__file__).parent
OUT = ROOT.parent
W, H = 412, 892

PLATE = """<svg viewBox="0 0 400 260" preserveAspectRatio="xMidYMid slice"><rect width="400" height="260" fill="#8B5A3C"/>
<circle cx="200" cy="140" r="150" fill="#F1E6D0"/><circle cx="140" cy="100" r="34" fill="#C8321F"/><circle cx="250" cy="85" r="34" fill="#C8321F"/>
<circle cx="285" cy="170" r="34" fill="#C8321F"/><circle cx="130" cy="195" r="34" fill="#C8321F"/><circle cx="205" cy="200" r="34" fill="#C8321F"/>
<rect x="170" y="120" width="60" height="40" rx="6" fill="#FAF7EE" stroke="#E6DCC4"/><circle cx="215" cy="140" r="12" fill="#3E7D3A"/></svg>"""
NOODLE = """<svg viewBox="0 0 400 260" preserveAspectRatio="xMidYMid slice"><rect width="400" height="260" fill="#2F3B35"/>
<circle cx="200" cy="130" r="120" fill="#E9E2D3"/><circle cx="200" cy="130" r="95" fill="#E3A23B"/>
<path d="M130 120q30-30 60 0t60 0M125 145q35-28 75 0t70 0M140 170q30-25 60 0t50 0" stroke="#F6D58A" stroke-width="9" fill="none" stroke-linecap="round"/>
<circle cx="170" cy="100" r="10" fill="#4F8A3B"/><circle cx="240" cy="160" r="10" fill="#4F8A3B"/><circle cx="215" cy="95" r="7" fill="#B83A26"/></svg>"""
BREAD = """<svg viewBox="0 0 400 260" preserveAspectRatio="xMidYMid slice"><rect width="400" height="260" fill="#D9CBB5"/>
<rect x="70" y="80" width="260" height="120" rx="30" fill="#8A5428"/><rect x="85" y="95" width="230" height="40" rx="18" fill="#A86A33"/>
<path d="M120 110l25 20M180 108l25 20M240 110l25 20" stroke="#6D3F1C" stroke-width="7" stroke-linecap="round"/></svg>"""

ICON = {  # Outlined, 24px, 1.75 Strich
 "back": '<path d="M15 5l-7 7 7 7"/>',
 "star": '<path d="M12 4l2.4 5 5.4.6-4 3.7 1.1 5.4L12 16l-4.9 2.7 1.1-5.4-4-3.7 5.4-.6z"/>',
 "more": '<circle cx="12" cy="5.5" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="12" cy="18.5" r="1"/>',
 "search": '<circle cx="11" cy="11" r="6"/><path d="M20 20l-4.5-4.5"/>',
 "plus": '<path d="M12 5v14M5 12h14"/>',
 "minus": '<path d="M5 12h14"/>',
 "close": '<path d="M6 6l12 12M18 6L6 18"/>',
 "trash": '<path d="M5 7h14M10 7V5h4v2M7 7l1 12h8l1-12"/>',
 "link": '<path d="M10 14a4 4 0 005.7 0l3-3a4 4 0 00-5.7-5.7l-1 1M14 10a4 4 0 00-5.7 0l-3 3a4 4 0 005.7 5.7l1-1"/>',
 "play": '<path d="M8 5l11 7-11 7z"/>',
 "check": '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
 "photo": '<rect x="4" y="5" width="16" height="14" rx="2"/><circle cx="9" cy="10" r="1.6"/><path d="M20 16l-5-5-8 8"/>',
 "doc": '<path d="M7 3h7l4 4v14H7z"/><path d="M14 3v4h4"/>',
}

def ic(name, cls="ic"):
    return f'<svg class="{cls}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round">{ICON[name]}</svg>'

THEME = "a"
COPY = {
 "progress": {"a": "Markiere, was im Original steht · 4 Zutaten", "b": "Bon wird gedruckt · 4 Posten", "c": "Lege die Karte an · 4 Zutaten"},
 "nothing": {"a": "Nichts zum Markieren gefunden.", "b": "Storno: kein Rezept im Text gefunden.", "c": "Keine Zutaten im Text gefunden."},
 "fix": {"a": "Snackable markiert dann nur, was dasteht.", "b": "Snackable übernimmt dann nur, was dasteht.", "c": "Snackable übernimmt dann nur, was dasteht."},
 "go": {"a": "Markieren", "b": "Übernehmen", "c": "Übernehmen"},
 "empty": {"a": "Markiert wird nur, was im Original steht.", "b": "Auf den Bon kommt nur, was im Original steht.", "c": "Auf die Karte kommt nur, was im Original steht."},
}
def T(k): return COPY[k][THEME[0]]

def m(t):  # Signatur: belegte Stelle
    return f'<span class="sig">{t}</span>'

def appbar(title, left="back", right=()):
    l = f'<button class="iconbtn" aria-label="Zurück">{ic(left)}</button>' if left else ""
    r = "".join(f'<button class="iconbtn">{ic(x)}</button>' for x in right)
    return f'<header class="appbar">{l}<h1 class="t-title">{title}</h1><div class="grow"></div>{r}</header>'

def statusbar():
    return '<div class="status"><span>9:41</span><span class="grow"></span><span>▾ ▴ ▮</span></div>'

# ---------------------------------------------------------------- Screens
def library():
    cards = [
        ("Cremige Feta-Pasta", "TikTok · 25 Min", PLATE, True, None),
        ("Bananenbrot ohne Zucker", "YouTube · 60 Min", BREAD, False, None),
        ("Erdnuss-Nudeln in 10 Minuten", "Instagram", None, False,
         f"Du brauchst nur {m('250 g Mie-Nudeln')}, {m('3 EL Erdnussbutter')} und {m('2 EL Sojasauce')} …"),
        ("Linsen-Dal", "YouTube · 35 Min", NOODLE, True, None),
    ]
    rows = ""
    for t, meta, img, fav, quote in cards:
        thumb = f'<div class="thumb">{img}</div>' if img else f'<div class="thumb quote">{quote}</div>'
        star = f'<span class="fav">{ic("star")}</span>' if fav else ""
        mins = meta.split("· ")[-1].replace(" Min","′") if "Min" in meta else "–"
        rows += f'<article class="card"><span class="tab">{mins}</span>{thumb}<div class="cardtext"><h2 class="t-name">{t}</h2><p class="t-meta">{meta}</p></div>{star}</article>'
    return f"""{statusbar()}
<header class="appbar"><h1 class="t-title brand">Snack{m('able')}</h1><div class="grow"></div></header>
<div class="pad"><label class="field search">{ic("search")}<span class="ph">Rezepte und Zutaten suchen</span></label>
<div class="chips"><span class="chip on">{ic("check","ic s")}Alle</span><span class="chip">{ic("star","ic s")}Favoriten</span></div></div>
<main class="list">{rows}</main>
<button class="fab">{ic("plus")}Rezept hinzufügen</button>"""

def add_loading():
    src = f"""<p class="src-l">Cremige Feta-Pasta 🍅 nur 5 Zutaten!!</p>
<p class="src-l">Zutaten für 2:</p>
<p class="src-l">- {m('200g Pasta')}</p><p class="src-l">- {m('100g Feta')} 🧀</p>
<p class="src-l">- {m('250 g Kirschtomaten')}</p><p class="src-l">- <span class="sig run">1 ½ EL Olivenöl</span></p>
<p class="src-l dim">- Salz, Pfeffer</p><p class="src-l dim">Feta und Tomaten in eine Form geben …</p>
<p class="src-l dim">#lecker #pasta #fyp</p>"""
    return f"""{statusbar()}{appbar("Rezept hinzufügen", "close")}
<div class="pad"><label class="field filled">{ic("link")}<span>vm.tiktok.com/ZGe7k3Pq</span></label></div>
<div class="pad"><p class="t-meta progress"><span class="bar"><i style="width:62%"></i></span>{T('progress')}</p>
<section class="source">{src}</section></div>
<div class="bottom"><button class="btn text">Abbrechen</button><div class="grow"></div><button class="btn primary" disabled>Speichern</button></div>"""

def add_error():
    return f"""{statusbar()}{appbar("Rezept hinzufügen", "close")}
<div class="pad"><label class="field filled">{ic("link")}<span>instagram.com/reel/C9x…</span></label></div>
<div class="pad"><section class="source empty"><p class="src-l">„Instagram hat den Text nicht freigegeben.“</p>
<p class="src-l dim">{T('nothing')} Kopiere die Beschreibung aus Instagram und füge sie hier ein - {T('fix')}</p></section>
<label class="field filled tall"><span class="ph">Beschreibung einfügen</span></label></div>
<div class="bottom"><button class="btn text">Erneut versuchen</button><div class="grow"></div><button class="btn primary">{T('go')}</button></div>"""

def recipe(open_line=True):
    ings = [("200 g", "Pasta", "- 200g Pasta"), ("100 g", "Feta", "- 100g Feta 🧀"),
            ("250 g", "Kirschtomaten", "- 250 g Kirschtomaten"), ("1 ½ EL", "Olivenöl", "- 1 ½ EL Olivenöl"),
            ("", "Salz, Pfeffer", "- Salz, Pfeffer")]
    rows = ""
    for i, (q, n, s) in enumerate(ings):
        qq = m(q) if q else ""
        orig = f'<p class="orig">{ic("doc","ic s")}Original: „{m(s[2:].replace(" 🧀",""))}“ <span class="t-meta">· TikTok-Beschreibung, Zeile {i+3}</span></p>' if (open_line and i == 1) else ""
        done = " done" if i == 0 else ""
        rows += f'<li class="ing{done}"><span class="box">{ic("check","ic s") if done else ""}</span><span class="q">{qq}</span><span class="n">{n}</span>{orig}</li>'
    steps = [f"Feta und {m('250 g')} Tomaten in eine Form geben, mit {m('1 ½ EL')} Öl beträufeln.",
             f"{m('25 Minuten')} bei {m('200 °C')} backen.", f"Mit der Pasta mischen und servieren."]
    st = "".join(f'<li><span class="num">{i+1}</span><span>{s}</span></li>' for i, s in enumerate(steps))
    return f"""<div class="hero">{PLATE}<div class="herobar"><button class="iconbtn disc">{ic("back")}</button><div class="grow"></div>
<button class="iconbtn disc">{ic("star")}</button><button class="iconbtn disc">{ic("more")}</button></div></div>
<div class="pad"><h1 class="t-display">Cremige Feta-Pasta</h1><p class="t-meta">TikTok · @pastaqueen · 25 Min · 5 von 5 Zutaten belegt</p></div>
<div class="pad sect"><h2 class="t-head">Zutaten</h2><div class="grow"></div><div class="stepper"><button class="iconbtn tonal">{ic("minus")}</button><span>2 Portionen</span><button class="iconbtn tonal">{ic("plus")}</button></div></div>
<ul class="ings">{rows}</ul>
<div class="pad sect"><h2 class="t-head">Zubereitung</h2></div><ol class="steps">{st}</ol>
<button class="fab">{ic("play")}Kochen</button>"""

def cook():
    return f"""{statusbar()}{appbar("Cremige Feta-Pasta", "close")}
<div class="pad"><div class="segs"><i class="on"></i><i class="on"></i><i></i></div><p class="t-meta">Schritt 2 von 3</p></div>
<div class="pad cookstep"><p class="cooknum">02</p><p class="t-cook">{m('25 Minuten')} bei {m('200 °C')} backen, bis die Tomaten aufplatzen.</p>
<p class="t-meta">Dabei: {m('100 g')} Feta · {m('250 g')} Kirschtomaten</p>
<section class="source"><p class="t-meta">Im Original, TikTok-Beschreibung:</p><p class="src-l">„{m('25 Min')} bei {m('200 Grad')} backen bis die Tomaten aufplatzen 🔥“</p></section>
<p class="t-meta next">Als Nächstes: 3 · Mit der Pasta mischen und servieren.</p></div>
<div class="bottom big"><button class="btn tonal">Zurück</button><div class="grow"></div><button class="btn primary">Weiter</button></div>"""

def edit():
    lines = [(True, "200 g Pasta"), (True, "100 g Feta"), (False, "300 g Kirschtomaten"), (True, "1 ½ EL Olivenöl"), (True, "Salz, Pfeffer")]
    li = "".join(f'<li class="eline{"" if ok else " own"}">{m(t) if ok else t}{"" if ok else "<span class=t-meta> · selbst geändert</span>"}</li>' for ok, t in lines)
    return f"""{statusbar()}{appbar("Bearbeiten", "close")}
<div class="pad"><div class="editphoto">{PLATE}<button class="btn tonal sm">{ic("photo","ic s")}Foto ändern</button></div>
<label class="field filled"><span class="lbl">Titel</span><span>Cremige Feta-Pasta</span></label>
<label class="field filled"><span class="lbl">Portionen</span><span>2</span></label>
<p class="t-head small">Zutaten</p><ul class="elines">{li}</ul>
<button class="btn text">{ic("plus","ic s")}Zutat hinzufügen</button></div>
<div class="bottom"><button class="btn text">Verwerfen</button><div class="grow"></div><button class="btn primary">Speichern</button></div>"""

def empty():
    return f"""{statusbar()}<header class="appbar"><h1 class="t-title brand">Snack{m('able')}</h1></header>
<div class="emptystate"><section class="source sample"><p class="src-l">Zutaten:</p><p class="src-l">- {m('200 g Mehl')}</p><p class="src-l dim">- eine Prise Liebe 💛</p></section>
<h2 class="t-head">Noch keine Rezepte</h2><p class="t-body">Teile ein Koch-Video aus TikTok, YouTube oder Instagram an Snackable. {T('empty')}</p></div>
<button class="fab">{ic("plus")}Rezept hinzufügen</button>"""

SCREENS = {"1_bibliothek": library, "2_hinzufuegen_laden": add_loading, "3_rezept": recipe,
           "4_kochmodus": cook, "5_bearbeiten": edit, "6_leer": empty, "7_fehler": add_error}

def page(theme, body, dark):
    return f"""<!doctype html><html><head><meta charset="utf-8"><link rel="stylesheet" href="../fonts.css">
<link rel="stylesheet" href="../base.css"><link rel="stylesheet" href="../themes/{theme}.css"></head>
<body class="{'dark' if dark else 'light'}"><div class="phone">{body}</div></body></html>"""

def main(themes):
    tmp = ROOT / "html"; tmp.mkdir(exist_ok=True)
    global THEME
    for th in themes:
        THEME = th
        outdir = OUT / th; outdir.mkdir(exist_ok=True)
        for name, fn in SCREENS.items():
            for dark in (False, True):
                f = tmp / f"{th}_{name}_{'dunkel' if dark else 'hell'}.html"
                f.write_text(page(th, fn(), dark))
                png = outdir / f"{name}_{'dunkel' if dark else 'hell'}.png"
                subprocess.run(["chromium", "--headless=new", "--disable-gpu", "--hide-scrollbars",
                                f"--window-size={W},{H}", "--force-device-scale-factor=2",
                                "--virtual-time-budget=4000", "--allow-file-access-from-files",
                                f"--screenshot={png}", f.as_uri()], capture_output=True)
        print(th, "ok")

if __name__ == "__main__":
    main(sys.argv[1:] or [p.stem for p in (ROOT / "themes").glob("*.css")])
