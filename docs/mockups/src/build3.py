#!/usr/bin/env python3
"""Runde 3: D/E/F überarbeitet nach M3 Expressive, Android-Qualität, WCAG 2.2, Laws of UX und Anti-KI-Checkliste.
Aufruf: python3 build3.py [d e f]   -> ../runde3/<richtung>/<screen>_<hell|dunkel>.png"""
import pathlib, subprocess, sys, itertools
from food import FOODS

ROOT = pathlib.Path(__file__).parent; OUT = ROOT.parent / "runde3"
W, H = 412, 892
_ids = itertools.count()

def food(name, cls="food"):
    i = next(_ids)  # feines Korn, damit die Flächen nicht nach Vektor-Clipart aussehen
    return (f'<svg class="{cls}" viewBox="0 0 200 200"><defs><filter id="g{i}" x="0" y="0" width="100%" height="100%">'
            f'<feTurbulence type="fractalNoise" baseFrequency="1.1" numOctaves="2" seed="{i}" result="n"/>'
            f'<feColorMatrix in="n" type="saturate" values="0" result="m"/><feComposite in="m" in2="SourceAlpha" operator="in" result="c"/>'
            f'<feBlend in="SourceGraphic" in2="c" mode="multiply"/></filter></defs><g filter="url(#g{i})">{FOODS[name]()}</g></svg>')

def ms(n, fill=False, cls=""):
    return f'<span class="ms {cls}" style="font-variation-settings:\'FILL\' {1 if fill else 0},\'wght\' 500">{n}</span>'

STATUS = f'<div class="sb"><span>9:41</span><i></i>{ms("signal_cellular_4_bar", True)}{ms("wifi", True)}{ms("battery_5_bar", True)}</div>'
GEST = '<div class="gest"></div>'
LIB = [("feta", "Cremige Feta-Pasta", "TikTok", "@pastaqueen", "25 Min", "0:42"),
       ("noodles", "Erdnuss-Nudeln in 10 Minuten", "Instagram", "@nudelnmitnina", "10 Min", "0:29"),
       ("dal", "Linsen-Dal wie bei Oma Priya", "YouTube", "@daldaily", "35 Min", "1:12"),
       ("bread", "Bananenbrot ohne Zucker", "YouTube", "@backenmitben", "60 Min", "0:58"),
       ("shak", "Shakshuka", "TikTok", "@sundayeggs", "20 Min", "0:37"),
       (None, "Ofen-Gnocchi mit Paprika", "Instagram", "@ofenfrisch", "", "0:45")]
# Menge, Name, belegt?, Originalzeile
ING = [("200 g", "Pasta", True, "- 200g Pasta"), ("100 g", "Feta", True, "- 100g Feta 🧀"),
       ("250 g", "Kirschtomaten", True, "- 250 g Kirschtomaten"), ("1 ½ EL", "Olivenöl", True, "- 1 ½ EL Olivenöl"),
       ("1 Bund", "Basilikum", False, ""), ("", "Salz, Pfeffer", True, "- Salz, Pfeffer")]

BASE = """*{box-sizing:border-box;margin:0;padding:0}html,body{width:412px;height:892px;overflow:hidden}
body{-webkit-font-smoothing:antialiased;background:var(--bg);color:var(--ink)}.phone{position:relative;width:412px;height:892px;overflow:hidden;background:var(--bg)}
svg{display:block}button{font:inherit;color:inherit;border:0;background:none;cursor:pointer}
.ms{font-family:'Material Symbols Rounded';font-size:24px;line-height:1;display:inline-block;font-style:normal;-webkit-font-feature-settings:'liga';flex:none}
.sb{display:flex;align-items:center;gap:4px;height:36px;padding:0 20px 0 26px;font:500 14px/1 'Inter Tight',sans-serif;position:relative;z-index:9;color:var(--sbc,var(--ink))}
.sb .ms{font-size:17px}.sb i{flex:1}
.gest{position:absolute;left:50%;bottom:8px;width:108px;height:4px;border-radius:2px;background:var(--ink);opacity:.45;transform:translateX(-50%);z-index:9}
.row{display:flex;align-items:center}.grow{flex:1}
.iconbtn{width:48px;height:48px;border-radius:24px;display:grid;place-items:center;color:var(--ink)}
.efab{position:absolute;right:16px;bottom:40px;height:56px;padding:0 20px 0 16px;border-radius:28px;display:flex;align-items:center;gap:12px;background:var(--acc);color:var(--onacc);font:var(--btnf);z-index:8}
.bgroup{position:absolute;left:16px;right:16px;bottom:36px;display:flex;gap:8px;z-index:8}
.bgroup button{height:56px;border-radius:28px;font:var(--btnf);display:flex;align-items:center;justify-content:center;gap:8px}
.bgroup .t{background:var(--tonal);color:var(--ink);flex:1}.bgroup .f{background:var(--acc);color:var(--onacc);flex:1.6}
.bgroup.big button{height:72px;border-radius:36px;font-size:19px}
"""

# ============================================================ D  Snack-Sticker
D = dict(css="""
.light{--bg:#FFF8F1;--sur:#FFFFFF;--ink:#23160F;--ink2:#6B5547;--line:#EEDFD2;--acc:#D63A14;--onacc:#FFFFFF;--tonal:#FBE6D9;
 --t1:#FFE0CF;--t2:#D8E7FF;--t3:#FFEDB8;--t4:#D5EFCB;--t5:#FFD9D9;--t6:#E9E2F5;--die:#FFFFFF}
.dark{--bg:#17110D;--sur:#241B16;--ink:#F7EDE6;--ink2:#C2AE9F;--line:#3A2C24;--acc:#FF7A55;--onacc:#2A0E04;--tonal:#3A2A21;
 --t1:#3A2721;--t2:#1E2737;--t3:#2F2718;--t4:#1D2B21;--t5:#382024;--t6:#282433;--die:#E6D9CE}
.dark .food{filter:brightness(.86) saturate(.92)}
body{font:400 16px/1.45 'Instrument Sans',sans-serif;--btnf:600 16px/1 'Instrument Sans',sans-serif}
.h1{font:800 26px/1.12 'Unbounded',sans-serif;letter-spacing:-.025em}.h2{font:700 18px/1.2 'Unbounded',sans-serif;letter-spacing:-.02em}
.wm{font:800 24px/1 'Unbounded',sans-serif;letter-spacing:-.03em}.wm b{color:var(--acc)}
.meta{color:var(--ink2);font-size:14px}
.die{filter:drop-shadow(2.5px 0 0 var(--die)) drop-shadow(-2.5px 0 0 var(--die)) drop-shadow(0 2.5px 0 var(--die)) drop-shadow(0 -2.5px 0 var(--die)) drop-shadow(0 6px 8px rgba(60,20,0,.22))}
.top{display:flex;align-items:center;height:64px;padding:0 4px 0 20px}
.search{margin:0 16px;height:56px;border-radius:28px;background:var(--sur);display:flex;align-items:center;gap:12px;padding:0 20px;color:var(--ink2);border:1px solid var(--line)}
.chips{display:flex;gap:8px;padding:12px 16px}.chip{height:32px;padding:0 14px;border-radius:8px;border:1px solid var(--line);font-weight:600;font-size:14px;display:flex;align-items:center;gap:6px}
.chip.on{background:var(--tonal);border-color:transparent}.chip .ms{font-size:18px}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:12px;padding:4px 16px}
.tile{border-radius:24px;overflow:hidden}.tile .pic{height:148px;position:relative}.tile .pic .food{position:absolute;width:150px;height:150px;left:14px;top:4px}
.tile .tx{padding:10px 12px 14px;background:var(--sur)}.tile b{display:block;font-weight:600;font-size:15px;line-height:1.25}.tile small{color:var(--ink2);font-size:13px}
.fav{position:absolute;top:8px;right:8px;width:32px;height:32px;border-radius:16px;background:var(--sur);display:grid;place-items:center;color:var(--acc)}.fav .ms{font-size:18px}
.nopic{display:grid;place-items:center;color:var(--ink2);height:100%;font-size:13px;text-align:center}.nopic .ms{font-size:32px;display:block;margin:0 auto 4px}
.hero{height:300px;position:relative;border-radius:0 0 32px 32px}.hero .food{position:absolute;width:236px;height:236px;left:88px;top:52px;transform:rotate(-6deg)}
.hbar{position:absolute;top:36px;left:4px;right:4px;display:flex;z-index:3}.hbar .iconbtn{background:var(--sur);margin:0 4px}
.proof{position:absolute;right:16px;bottom:-14px;z-index:3;display:flex;align-items:center;gap:6px;background:var(--acc);color:var(--onacc);border-radius:12px;padding:7px 12px 7px 9px;font:700 14px 'Instrument Sans';transform:rotate(-3deg)}
.proof .ms{font-size:18px}
.pad{padding:0 20px}.sec{display:flex;align-items:center;padding:24px 20px 8px}
.stp{display:flex;align-items:center;gap:4px;background:var(--tonal);border-radius:24px;padding:4px}.stp .iconbtn{width:40px;height:40px;background:var(--sur)}.stp span{font-weight:600;padding:0 6px}
.ing{display:grid;grid-template-columns:40px 84px 1fr;align-items:center;min-height:52px;padding:0 20px}
.cbx{width:20px;height:20px;border-radius:6px;border:2px solid var(--ink2)}.cbx.on{background:var(--ink);border-color:var(--ink)}
.stk{justify-self:start;background:var(--sur);border-radius:8px;padding:2px 8px;font-weight:700;font-variant-numeric:tabular-nums;transform:rotate(-2deg);
 box-shadow:0 0 0 1px var(--line),0 2px 3px rgba(60,20,0,.12)}
.plain{font-weight:700;color:var(--ink2);padding-left:8px}
.ing.done .n,.ing.done .stk{opacity:.5}.ing.done .n{text-decoration:line-through}
.byhand{color:var(--ink2);font-size:13px;margin-left:8px}
.quote{margin:2px 20px 8px 60px;background:var(--sur);border:1px solid var(--line);border-radius:16px;padding:10px 12px;font:400 14px/1.5 'JetBrains Mono',monospace}
.quote small{display:block;font:500 12.5px 'Instrument Sans';color:var(--ink2);margin-top:4px}
.add-card{margin:4px 16px 0;border-radius:24px;overflow:hidden;display:flex;background:var(--sur)}.add-card .pic{width:120px;height:150px;position:relative;flex:none}
.add-card .pic .food{position:absolute;width:140px;height:140px;left:-10px;top:5px}.add-card .tx{padding:16px}
.cook{position:absolute;inset:0;background:var(--t3)}
.cnum{font:800 96px/1 'Unbounded';color:var(--acc);padding:16px 24px 0;letter-spacing:-.04em}.cnum small{font-size:24px;color:var(--ink2);letter-spacing:0}
.ctx{padding:16px 24px 0;font:600 30px/1.32 'Instrument Sans';letter-spacing:-.01em}.ctx .stk{font-size:28px;padding:0 8px;display:inline-block}
.orig{margin:20px 24px 0;font-size:14px;color:var(--ink2)}.orig q{font-family:'JetBrains Mono',monospace;font-size:13px;color:var(--ink)}
.empty{padding:40px 24px 0}.empty .ill{height:230px;position:relative;margin-bottom:24px}
.slot{position:absolute;border:2.5px dashed var(--line);border-radius:50%}
""")

def d_library():
    tiles = ""
    for i, (f, t, p, c, m, d) in enumerate(LIB):
        pic = f'<div class="die">{food(f)}</div>' if f else f'<div class="nopic">{ms("movie")}Kein Vorschaubild</div>'
        fav = f'<span class="fav">{ms("favorite", True)}</span>' if i in (0, 2) else ""
        tiles += f'<div class="tile"><div class="pic" style="background:var(--t{i+1})">{pic}{fav}</div><div class="tx"><b>{t}</b><small>{p} · {m or "ohne Zeit"}</small></div></div>'
    return f"""{STATUS}<div class="top"><span class="wm">snackable<b>.</b></span><i class="grow"></i><button class="iconbtn">{ms("more_vert")}</button></div>
<div class="search">{ms("search")}Rezepte und Zutaten durchsuchen</div>
<div class="chips"><span class="chip on">{ms("check")}Alle 12</span><span class="chip">Favoriten</span></div>
<div class="grid">{tiles}</div><button class="efab">{ms("add")}Rezept hinzufügen</button>{GEST}"""

def d_ing_rows(quote_at=1):
    r = ""
    for i, (q, n, ok, src) in enumerate(ING):
        done = " done" if i == 0 else ""
        amt = f'<span class="stk">{q}</span>' if (ok and q) else (f'<span class="plain">{q}</span>' if q else "<span></span>")
        hand = '<span class="byhand">von Hand ergänzt</span>' if not ok else ""
        r += f'<div class="ing{done}"><span class="cbx{" on" if done else ""}"></span>{amt}<span class="n">{n}{hand}</span></div>'
        if i == quote_at:
            r += f'<div class="quote">„{src}“<small>Zeile 4 der TikTok-Beschreibung</small></div>'
    return r

def d_recipe():
    return f"""<div class="hero" style="background:var(--t1)">{STATUS}<div class="hbar"><button class="iconbtn">{ms("arrow_back")}</button><i class="grow"></i>
<button class="iconbtn">{ms("favorite", True)}</button><button class="iconbtn">{ms("more_vert")}</button></div>
<div class="die">{food("feta")}</div><span class="proof">{ms("verified", True)}Steht so im Video</span></div>
<div class="pad" style="padding-top:28px"><h1 class="h1">Cremige Feta-Pasta</h1><p class="meta" style="margin-top:6px">TikTok · @pastaqueen · 25 Min · 5 von 6 Zutaten belegt</p></div>
<div class="sec"><h2 class="h2">Zutaten</h2><i class="grow"></i><div class="stp"><button class="iconbtn">{ms("remove")}</button><span>2 Portionen</span><button class="iconbtn">{ms("add")}</button></div></div>
{d_ing_rows()}<button class="efab">{ms("skillet")}Kochen</button>{GEST}"""

def d_add():
    rows = ""
    for q, n, ok, s in ING[:4]:
        rows += f'<div class="ing" style="grid-template-columns:84px 1fr"><span class="stk">{q}</span><span>{n}</span></div>'
    return f"""{STATUS}<div class="top" style="padding-left:4px"><button class="iconbtn">{ms("close")}</button><span class="h2" style="margin-left:8px">Rezept gefunden</span></div>
<div class="add-card"><div class="pic" style="background:var(--t1)"><div class="die">{food("feta")}</div></div><div class="tx"><b style="font:700 17px/1.25 'Unbounded'">Cremige Feta-Pasta</b>
<p class="meta" style="margin-top:6px">TikTok · @pastaqueen</p><p class="meta">6 Zutaten · 3 Schritte</p></div></div>
<p class="pad meta" style="margin:16px 0 4px">Mit Sticker markiert ist, was wörtlich in der Beschreibung steht.</p>{rows}
<p class="pad meta" style="margin-top:6px">und 2 weitere</p>
<div class="bgroup"><button class="t">{ms("edit")}Bearbeiten</button><button class="f">Speichern</button></div>{GEST}"""

def d_cook():
    return f"""<div class="cook">{STATUS}<div class="top" style="padding-left:4px"><button class="iconbtn">{ms("close")}</button><span style="font-weight:600;margin-left:8px">Cremige Feta-Pasta</span><i class="grow"></i>
<button class="iconbtn" style="width:auto;padding:0 14px;gap:6px;display:flex;background:var(--sur);height:40px;margin-right:12px">{ms("timer")}<b>25:00</b></button></div>
<div class="cnum">2<small> von 3</small></div>
<p class="ctx"><span class="stk">25 Min</span> bei <span class="stk">200 °C</span> backen, bis die Tomaten aufplatzen.</p>
<p class="orig">Im Original: <q>25 Min bei 200 Grad backen bis die Tomaten aufplatzen 🔥</q></p>
<div class="bgroup big"><button class="t" style="background:var(--sur)">Zurück</button><button class="f">Weiter</button></div>{GEST}</div>"""

def d_empty():
    return f"""{STATUS}<div class="top"><span class="wm">snackable<b>.</b></span></div>
<div class="empty"><div class="ill"><span class="slot" style="width:150px;height:150px;left:0;top:30px"></span><span class="slot" style="width:110px;height:110px;left:250px;top:0"></span>
<div class="die" style="position:absolute;left:120px;top:40px;width:170px;transform:rotate(-5deg)">{food("pancakes")}</div></div>
<h1 class="h1">Noch keine Rezepte</h1><p style="margin-top:10px;color:var(--ink2)">Teile ein Kochvideo aus TikTok, Instagram oder YouTube mit Snackable oder füge den Link hier ein. Übernommen wird nur, was in der Beschreibung steht.</p></div>
<button class="efab">{ms("add")}Rezept hinzufügen</button>{GEST}"""

D["screens"] = {"1_bibliothek": d_library, "2_hinzufuegen": d_add, "3_rezept": d_recipe, "4_kochmodus": d_cook, "5_leer": d_empty}

# ============================================================ E  Reel to Recipe
E = dict(css="""
.dark{--ckst:#fff;--bg:#0C0C0F;--s1:#18181D;--s2:#25252C;--ink:#F4F4F6;--ink2:#A3A3AE;--acc:#FFE14A;--onacc:#141414;--tonal:#25252C;--chip:#FFE14A;--line:#2C2C34}
.light{--ckst:#141414;--bg:#F5F5F2;--s1:#FFFFFF;--s2:#E9E9E5;--ink:#141414;--ink2:#5A5A63;--acc:#141414;--onacc:#FFE14A;--tonal:#E9E9E5;--chip:#FFD60A;--line:#DCDCD6}
body{font:400 16px/1.45 'IBM Plex Sans',sans-serif;--btnf:600 16px/1 'Space Grotesk',sans-serif}
.h1{font:700 30px/1.05 'Space Grotesk';letter-spacing:-.03em}.wm{font:700 24px/1 'Space Grotesk';letter-spacing:-.04em}.wm b{color:var(--chip)}
.top{display:flex;align-items:center;height:64px;padding:0 4px 0 20px}
.tabs{display:flex;border-bottom:1px solid var(--line);margin:0 0 10px}.tabs span{flex:1;text-align:center;padding:12px 0;font-weight:600;color:var(--ink2);position:relative}
.tabs .on{color:var(--ink)}.tabs .on::after{content:"";position:absolute;left:30%;right:30%;bottom:-1px;height:3px;border-radius:3px 3px 0 0;background:var(--ink)}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:6px;padding:0 8px}
.reel{height:290px;border-radius:16px;position:relative;overflow:hidden}.reel .food{position:absolute;width:240px;height:240px;left:-24px;top:16px}
.sh{position:absolute;inset:auto 0 0 0;height:62%;background:linear-gradient(transparent,rgba(0,0,0,.82))}
.reel .tt{position:absolute;left:12px;right:12px;bottom:12px;color:#fff}.reel b{display:block;font:600 15px/1.2 'Space Grotesk'}.reel small{font-size:12.5px;opacity:.85}
.pf{position:absolute;top:10px;left:10px;display:flex;align-items:center;gap:4px;color:#fff;font:600 12px 'IBM Plex Sans';background:rgba(0,0,0,.5);padding:4px 8px;border-radius:8px}
.du{position:absolute;top:10px;right:10px;color:#fff;font:600 12px 'Space Grotesk';background:rgba(0,0,0,.5);padding:4px 8px;border-radius:8px}
.nop{position:absolute;inset:0;display:grid;place-items:center;color:#fff8;font-size:13px;text-align:center}.nop .ms{font-size:36px;display:block}
.hero{height:420px;position:relative;overflow:hidden;background:#3A1D14}.hero .food{position:absolute;width:470px;height:470px;left:-30px;top:-20px}
.hero .sh{height:72%;background:linear-gradient(transparent,rgba(0,0,0,.88))}
.hbar{position:absolute;top:36px;left:4px;right:4px;display:flex;z-index:3}.hbar .iconbtn{color:#fff;background:rgba(0,0,0,.35);margin:0 4px}
.ht{position:absolute;left:20px;right:20px;bottom:18px;color:#fff}.ht .h1{font-size:32px}
.cr{display:flex;align-items:center;gap:10px;margin-top:12px;font-size:14px}.av{width:28px;height:28px;border-radius:14px;background:#E86F4A}
.vbtn{margin-left:auto;display:flex;align-items:center;gap:6px;background:rgba(255,255,255,.18);color:#fff;border-radius:20px;height:40px;padding:0 14px 0 10px;font:600 14px 'Space Grotesk'}
.leg{display:flex;align-items:center;gap:8px;padding:2px 20px 8px;color:var(--ink2);font-size:14px}.leg i{width:12px;height:12px;border-radius:3px;background:var(--chip)}
.ing{display:grid;grid-template-columns:36px 78px 1fr;align-items:center;min-height:50px;padding:0 20px}
.cbx{width:20px;height:20px;border-radius:6px;border:2px solid var(--ink2)}.cbx.on{background:var(--ink);border-color:var(--ink)}
.chipA{justify-self:start;background:var(--chip);color:#141414;border-radius:6px;padding:1px 7px;font:600 15px 'Space Grotesk'}
.chipH{justify-self:start;color:var(--ink2);font:600 15px 'Space Grotesk';padding-left:7px}
.ing.done .n{text-decoration:line-through;color:var(--ink2)}.ing.done .chipA{opacity:.55}
.hand{color:var(--ink2);font-size:13px;margin-left:8px}
.cookbg{position:absolute;inset:0;background:#26140E;overflow:hidden}.cookbg .food{position:absolute;width:640px;height:640px;left:-110px;top:220px;opacity:.42}
.cookbg .sc{position:absolute;inset:0;background:linear-gradient(rgba(0,0,0,.6),rgba(0,0,0,.25) 45%,rgba(0,0,0,.9))}
.stories{display:flex;gap:4px;padding:4px 12px 0;position:relative;z-index:3}.stories i{flex:1;height:3px;border-radius:2px;background:#ffffff40}.stories i.on{background:#fff}
.ck{position:relative;z-index:3;color:#fff}.ck .top{color:#fff}.ck .iconbtn{color:#fff}
.ctx{position:absolute;left:20px;right:88px;top:200px;font:700 34px/1.2 'Space Grotesk';letter-spacing:-.025em;color:#fff;z-index:3}.ctx .chipA{font-size:31px;padding:0 8px;border-radius:8px}
.rail{position:absolute;right:10px;bottom:190px;display:flex;flex-direction:column;gap:16px;z-index:3;color:#fff}
.rail div{display:flex;flex-direction:column;align-items:center;gap:4px;font:600 12px 'IBM Plex Sans'}.rail span.c{width:52px;height:52px;border-radius:26px;background:rgba(255,255,255,.16);display:grid;place-items:center}
.at{position:absolute;left:20px;right:20px;bottom:104px;z-index:3;color:#fff;display:flex;gap:10px;align-items:flex-start;background:rgba(255,255,255,.12);border-radius:16px;padding:12px}
.at small{display:block;font-size:13px;opacity:.8}.at b{font:600 15px 'Space Grotesk'}
.nav2{position:absolute;left:20px;right:20px;bottom:40px;z-index:3;display:flex;gap:8px}.nav2 button{height:52px;border-radius:26px;flex:1;background:rgba(255,255,255,.16);color:#fff;font:var(--btnf)}
.nav2 .f{background:var(--chip);color:#141414;flex:1.6}
.card{margin:4px 16px;background:var(--s1);border-radius:20px;padding:14px;display:flex;gap:14px}
.mini{width:92px;height:150px;border-radius:12px;position:relative;overflow:hidden;background:#3A1D14;flex:none}.mini .food{position:absolute;width:160px;height:160px;left:-34px;top:-4px}
.prog{height:4px;border-radius:2px;background:var(--s2);margin:12px 0 8px}.prog i{display:block;height:100%;width:100%;border-radius:2px;background:var(--ink)}
.emp{padding:20px 24px}
.light .cookbg{background:var(--bg)}.light .cookbg .food{opacity:.09;filter:none}.light .cookbg .sc{display:none}
.light .ck,.light .ck .top,.light .ck .iconbtn,.light .ctx,.light .rail{color:var(--ink)}
.light .rail span.c{background:var(--s2)}.light .at{background:var(--s1);color:var(--ink);box-shadow:0 0 0 1px var(--line)}
.light .nav2 button{background:var(--s2);color:var(--ink)}.light .nav2 .f{background:var(--chip);color:#141414}
.light .stories i{background:#14141422}.light .stories i.on{background:#141414}
.dark .food{filter:brightness(.9)}.stack{position:relative;height:330px}.stack .r{position:absolute;width:150px;height:260px;border-radius:16px;border:2px dashed var(--line)}
""")

def e_library():
    g = ""
    bgs = ["#4A2215", "#1B2440", "#14363A", "#3A2A12", "#3B1212", "#2A2A30"]
    for i, (f, t, p, c, m, d) in enumerate(LIB[:4]):
        g += (f'<div class="reel" style="background:{bgs[i]}">{food(f)}<div class="sh"></div><span class="pf">{p}</span><span class="du">{d}</span>'
              f'<div class="tt"><b>{t}</b><small>{c}{" · " + m if m else ""}</small></div></div>')
    return f"""{STATUS}<div class="top"><span class="wm">snackable<b>.</b></span><i class="grow"></i><button class="iconbtn">{ms("search")}</button><button class="iconbtn">{ms("more_vert")}</button></div>
<div class="tabs"><span class="on">Alle 12</span><span>Favoriten</span></div><div class="grid">{g}</div>
<button class="efab">{ms("add")}Rezept hinzufügen</button>{GEST}"""

def e_rows():
    r = ""
    for i, (q, n, ok, s) in enumerate(ING):
        chip = f'<span class="chipA">{q}</span>' if (ok and q) else (f'<span class="chipH">{q}</span>' if q else "<span></span>")
        r += f'<div class="ing{" done" if i == 0 else ""}"><span class="cbx{" on" if i == 0 else ""}"></span>{chip}<span class="n">{n}{"<span class=hand>von Hand</span>" if not ok else ""}</span></div>'
    return r

def e_recipe():
    return f"""<div class="hero">{food("feta")}<div class="sh"></div><div style="position:relative;z-index:4;--sbc:#fff">{STATUS}</div>
<div class="hbar"><button class="iconbtn">{ms("arrow_back")}</button><i class="grow"></i><button class="iconbtn">{ms("favorite", True)}</button><button class="iconbtn">{ms("more_vert")}</button></div>
<div class="ht"><h1 class="h1">Cremige<br>Feta-Pasta</h1><div class="cr"><span class="av"></span>@pastaqueen · TikTok<span class="vbtn">{ms("play_arrow", True)}Video 0:42</span></div></div></div>
<div class="tabs"><span class="on">Zutaten · 6</span><span>Schritte · 3</span></div>
<div class="leg"><i></i>Steht wörtlich in der Beschreibung (5 von 6)</div>{e_rows()}
<button class="efab" style="background:var(--chip);color:#141414">{ms("skillet")}Kochen</button>{GEST}"""

def e_cook():
    return f"""<div class="cookbg">{food("feta")}<div class="sc"></div></div><div class="ck" style="--sbc:var(--ckst)">{STATUS}
<div class="stories"><i class="on"></i><i class="on"></i><i></i></div>
<div class="top" style="padding-left:4px"><button class="iconbtn">{ms("close")}</button><span style="font:600 15px 'Space Grotesk'">Schritt 2 von 3</span></div></div>
<p class="ctx"><span class="chipA">25 Min</span> bei <span class="chipA">200 °C</span> backen, bis die Tomaten aufplatzen.</p>
<div class="rail"><div><span class="c">{ms("timer")}</span>25:00</div><div><span class="c">{ms("format_list_bulleted")}</span>Zutaten</div></div>
<div class="at">{ms("play_circle", True)}<div><b>Im Video bei 0:18</b><small>„25 Min bei 200 Grad backen bis die Tomaten aufplatzen“</small></div></div>
<div class="nav2"><button>Zurück</button><button class="f">Weiter</button></div><div class="gest" style="background:var(--ckst)"></div>"""

def e_add():
    r = "".join(f'<div class="ing" style="grid-template-columns:78px 1fr"><span class="chipA">{q}</span><span>{n}</span></div>' for q, n, ok, s in ING[:4])
    return f"""{STATUS}<div class="top" style="padding-left:4px"><button class="iconbtn">{ms("close")}</button><span style="font:600 18px 'Space Grotesk';margin-left:8px">Aus dem Video</span></div>
<div class="card"><div class="mini">{food("feta")}</div><div style="flex:1"><b style="font:600 18px/1.2 'Space Grotesk'">Cremige Feta-Pasta</b><p style="color:var(--ink2);font-size:14px;margin-top:4px">@pastaqueen · TikTok</p>
<div class="prog"><i></i></div><p style="font-size:14px">6 Zutaten und 3 Schritte gefunden</p></div></div>
<div class="leg" style="padding-top:14px"><i></i>Gelb markiert: steht wörtlich in der Beschreibung</div>{r}
<p style="padding:4px 20px;color:var(--ink2);font-size:14px">und 2 weitere</p>
<div class="bgroup"><button class="t">Bearbeiten</button><button class="f" style="background:var(--chip);color:#141414">Speichern</button></div>{GEST}"""

def e_empty():
    return f"""{STATUS}<div class="top"><span class="wm">snackable<b>.</b></span></div>
<div class="emp"><div class="stack"><span class="r" style="left:10px;top:40px;transform:rotate(-8deg)"></span><span class="r" style="left:200px;top:30px;transform:rotate(7deg)"></span>
<div class="reel" style="position:absolute;left:100px;top:10px;width:160px;height:280px;background:#4A2215">{food("shak")}<div class="sh"></div><span class="pf">TikTok</span><span class="du">0:37</span></div></div>
<h1 class="h1" style="margin-top:10px">Noch keine Rezepte</h1><p style="margin-top:10px;color:var(--ink2)">In TikTok, Instagram oder YouTube auf „Teilen“ tippen und Snackable wählen. Oder den Link hier einfügen.</p></div>
<button class="efab">{ms("add")}Rezept hinzufügen</button>{GEST}"""

E["screens"] = {"1_bibliothek": e_library, "2_hinzufuegen": e_add, "3_rezept": e_recipe, "4_kochmodus": e_cook, "5_leer": e_empty}

# ============================================================ F  Frech und hell
F = dict(css="""
.light{--bg:#FFFFFF;--sur:#F4F2EE;--ink:#121212;--ink2:#555250;--line:#E4E1DC;--acc:#121212;--onacc:#FFFFFF;--tonal:#F4F2EE;
 --m:#FFC233;--t:#F2552E;--s:#2F7CF6;--g:#1E8F4E;--onm:#121212;--ont:#FFFFFF;--ons:#FFFFFF;--ong:#FFFFFF;--srch:#FFFFFF;--cnum:#121212;--chipbg:#FFFFFF;--chipfg:#121212;--tmr:#121212;--tmrf:#FFFFFF;--okb:#1E8F4E;--okf:#FFFFFF;--stb:#121212;--stf:#FFFFFF}
.dark{--bg:#121212;--sur:#1E1E1E;--ink:#F2F0EC;--ink2:#B5B1AB;--line:#2E2E2E;--acc:#F2F0EC;--onacc:#121212;--tonal:#262626;
 --m:#3B2E0C;--t:#4A1D12;--s:#0E2547;--g:#0F2D1C;--onm:#FFD66B;--ont:#FFB59F;--ons:#AFC9FF;--ong:#9BE3B6;--srch:#1E1E1E;--cnum:#9BE3B6;--chipbg:#9BE3B6;--chipfg:#0F2D1C;--tmr:rgba(255,255,255,.1);--tmrf:#E8F7EE;--okb:#5FD08F;--okf:#0F2D1C;--stb:#FFB59F;--stf:#4A1D12}
.dark .food{filter:brightness(.86) saturate(.9)}
body{font:400 16px/1.45 'Atkinson Hyperlegible Next',sans-serif;--btnf:700 17px/1 'Atkinson Hyperlegible Next',sans-serif}
.big{font-family:'Bricolage Grotesque';font-weight:800;letter-spacing:-.04em}
.blk{border-radius:0 0 32px 32px;padding:0 20px 22px}
.wm{font:800 54px/.9 'Bricolage Grotesque';letter-spacing:-.055em;padding-top:12px;color:inherit}
.search{margin-top:16px;height:56px;border-radius:28px;background:var(--srch);display:flex;align-items:center;gap:10px;padding:0 18px;color:var(--ink2)}
.h{display:flex;align-items:baseline;padding:22px 20px 12px}.h h2{font:800 22px 'Bricolage Grotesque';letter-spacing:-.03em}.h a{margin-left:auto;font-weight:700;font-size:15px;color:var(--ink)}
.car{display:flex;gap:10px;padding:0 20px}
.cc{flex:none;width:196px;height:240px;border-radius:28px;position:relative;overflow:hidden}.cc:nth-child(2){width:150px}.cc:nth-child(3){width:60px}
.cc .food{position:absolute;width:190px;height:190px;right:-44px;top:-18px}.cc b{position:absolute;left:16px;right:16px;bottom:34px;font:800 21px/1.05 'Bricolage Grotesque';letter-spacing:-.03em}
.cc small{position:absolute;left:16px;bottom:14px;font-size:13px;font-weight:700}
.it{display:flex;align-items:center;gap:14px;padding:8px 20px;min-height:72px}.th{width:56px;height:56px;border-radius:16px;overflow:hidden;position:relative;flex:none}
.th .food{position:absolute;width:76px;height:76px;left:-10px;top:-10px}.it b{display:block;font-weight:700}.it small{color:var(--ink2);font-size:14px}
.top{display:flex;align-items:center;height:64px;padding:0 4px}
.rbk{height:372px;position:relative;overflow:hidden;color:var(--ont)}.rbk .food{position:absolute;width:300px;height:300px;right:-74px;top:44px}
.rbk h1{position:absolute;left:20px;bottom:58px;font-size:44px;line-height:.93;width:250px}.rbk .m{position:absolute;left:20px;bottom:24px;font-weight:700;font-size:14px}
.rbk .iconbtn{color:var(--ont)}.rbk .top{position:relative;z-index:3}.rbk .iconbtn{background:rgba(0,0,0,.18)}
.stamp{position:absolute;right:16px;bottom:18px;border:2.5px solid currentColor;border-radius:10px;padding:5px 9px;font:800 12.5px/1.15 'Bricolage Grotesque';transform:rotate(-9deg);text-transform:uppercase;text-align:center;letter-spacing:.02em;background:var(--stb);color:var(--stf);border-color:var(--stb);z-index:3}
.stp{display:flex;align-items:center;gap:6px;margin-left:auto}.stp .iconbtn{width:40px;height:40px;border:2px solid var(--ink)}.stp b{min-width:20px;text-align:center}
.ing{display:grid;grid-template-columns:40px 92px 1fr;align-items:center;min-height:50px;padding:0 20px;font-size:17px}.ing .q{white-space:nowrap}
.ing .q{font:800 17px 'Bricolage Grotesque';font-variant-numeric:tabular-nums}.ing .q.qh{color:var(--ink2);font-weight:600}
.rc{width:24px;height:24px;border-radius:50%;border:2px solid var(--ink)}.rc.on{background:var(--okb);border-color:var(--okb)}
.ing.done .n{text-decoration:line-through;color:var(--ink2)}.hand{font-size:13.5px;color:var(--ink2);margin-left:8px}
.qt{margin:0 20px 6px 60px;border-left:3px solid var(--t);padding:2px 0 2px 12px;font-size:14.5px;color:var(--ink2)}.qt q{color:var(--ink);font-weight:700}
.cook{position:absolute;inset:0;background:var(--g);color:var(--ong)}.cook .iconbtn{color:var(--ong)}
.cn{font:800 150px/.8 'Bricolage Grotesque';letter-spacing:-.06em;padding:34px 20px 0;color:var(--cnum)}.cn small{font-size:34px;color:var(--ong);letter-spacing:0}
.ctx{padding:22px 20px 0;font:800 31px/1.17 'Bricolage Grotesque';letter-spacing:-.03em}
.ctx u{text-decoration:none;background:var(--chipbg);color:var(--chipfg);border-radius:10px;padding:0 7px}
.tmr{margin:24px 20px 0;display:inline-flex;align-items:center;gap:10px;background:var(--tmr);color:var(--tmrf);border-radius:28px;height:56px;padding:0 20px;font:700 18px 'Atkinson Hyperlegible Next'}
.chk{padding:6px 20px}.chk div{display:flex;align-items:center;gap:14px;min-height:56px;font-size:17px;font-weight:700;border-bottom:1px solid var(--line)}
.ok{width:28px;height:28px;border-radius:50%;background:var(--okb);color:var(--okf);display:grid;place-items:center}.ok .ms{font-size:20px}
.wait{width:28px;height:28px;border-radius:50%;border:3px solid var(--line);border-top-color:var(--ink)}
""")

def f_library():
    cols = ["var(--t);color:var(--ont)", "var(--s);color:var(--ons)", "var(--g);color:var(--ong)"]
    c = "".join(f'<div class="cc" style="background:{cols[i]}">{food(f)}<b>{t if i < 2 else ""}</b><small>{(p + " · " + m) if i < 2 else ""}</small></div>' for i, (f, t, p, cr, m, d) in enumerate(LIB[:3]))
    lst = "".join(f'<div class="it"><div class="th" style="background:{bg}">{food(f) if f else ""}</div><div><b>{t}</b><small>{p} · {cr}</small></div></div>'
                  for (f, t, p, cr, m, d), bg in zip(LIB[3:5], ["var(--m)", "var(--t)"]))
    return f"""<div class="blk" style="background:var(--m);--sbc:var(--onm);color:var(--onm)">{STATUS}<div class="row"><div class="wm big">snackable</div><i class="grow"></i></div>
<p style="font-weight:700;margin-top:8px">12 Rezepte, alle aus Videos</p><div class="search">{ms("search")}Feta, Nudeln, Dal …</div></div>
<div class="h"><h2>Zuletzt gespeichert</h2><a>Alle</a></div><div class="car">{c}</div>
<div class="h"><h2>Weitere Rezepte</h2></div>{lst}
<button class="efab">{ms("add")}Rezept hinzufügen</button>{GEST}"""

def f_recipe():
    r = ""
    for i, (q, n, ok, s) in enumerate(ING[:5]):
        r += f'<div class="ing{" done" if i == 0 else ""}"><span class="rc{" on" if i == 0 else ""}"></span><span class="q{"" if ok else " qh"}">{q}</span><span class="n">{n}{"<span class=hand>von Hand</span>" if not ok else ""}</span></div>'
        if i == 1: r += f'<p class="qt">Im Original, Zeile 4: <q>{s}</q></p>'
    return f"""<div class="rbk" style="background:var(--t);--sbc:var(--ont)">{STATUS}<div class="top"><button class="iconbtn">{ms("arrow_back")}</button><i class="grow"></i>
<button class="iconbtn">{ms("favorite", True)}</button><button class="iconbtn">{ms("more_vert")}</button></div>
{food("feta")}<h1 class="big">Cremige Feta-Pasta</h1><p class="m">TikTok · @pastaqueen · 25 Min</p><span class="stamp">Steht so<br>im Video</span></div>
<div class="h" style="align-items:center"><h2>Zutaten</h2><div class="stp"><button class="iconbtn">{ms("remove")}</button><b>2</b><button class="iconbtn">{ms("add")}</button></div></div>{r}
<button class="efab">{ms("skillet")}Kochen</button>{GEST}"""

def f_add():
    return f"""<div class="blk" style="background:var(--s);color:var(--ons);--sbc:var(--ons)">{STATUS}<div class="top" style="margin-left:-20px"><button class="iconbtn" style="color:var(--ons)">{ms("close")}</button></div>
<h1 class="big" style="font-size:40px;line-height:.95">Wir lesen<br>die Beschreibung</h1><p style="margin-top:10px;font-weight:700">Übernommen wird nur, was dort steht.</p></div>
<div class="chk"><div><span class="ok">{ms("check")}</span>TikTok-Link geöffnet</div><div><span class="ok">{ms("check")}</span>Beschreibung gelesen</div>
<div><span class="ok">{ms("check")}</span>6 Zutaten gefunden</div><div><span class="wait"></span>Schritte erkennen</div></div>
<div class="it"><div class="th" style="background:var(--t)">{food("feta")}</div><div><b>Cremige Feta-Pasta</b><small>@pastaqueen · Video 0:42</small></div></div>
<div class="bgroup"><button class="t">Abbrechen</button></div>{GEST}"""

def f_cook():
    return f"""<div class="cook" style="--sbc:var(--ong)">{STATUS}<div class="top"><button class="iconbtn">{ms("close")}</button><span style="font-weight:700">Cremige Feta-Pasta</span></div>
<div class="cn">2<small> / 3</small></div><p class="ctx"><u>25 Min</u> bei <u>200 °C</u> backen, bis die Tomaten aufplatzen.</p>
<span class="tmr">{ms("timer")}Timer 25:00 starten</span>
<div class="bgroup big"><button class="t" style="background:rgba(0,0,0,.2);color:var(--ong)">Zurück</button><button class="f" style="background:var(--chipbg);color:var(--chipfg)">Weiter</button></div>
<div class="gest" style="background:var(--ong)"></div></div>"""

def f_empty():
    return f"""<div class="blk" style="background:var(--m);padding-bottom:26px;--sbc:var(--onm);color:var(--onm)">{STATUS}<div class="wm big">snackable</div></div>
<div style="position:relative;height:300px"><svg viewBox="0 0 200 200" style="position:absolute;width:230px;left:90px;top:30px"><circle cx="100" cy="100" r="88" fill="var(--sur)"/><circle cx="100" cy="100" r="62" fill="none" stroke="var(--line)" stroke-width="3"/></svg>
<svg viewBox="0 0 40 120" style="position:absolute;width:26px;left:50px;top:70px"><path d="M8 4v40M20 4v40M32 4v40M8 44q12 14 24 0M20 50v66" stroke="var(--ink2)" stroke-width="5" fill="none" stroke-linecap="round"/></svg></div>
<div style="padding:0 24px"><h1 class="big" style="font-size:36px;line-height:1">Noch nix auf dem Teller.</h1><p style="margin-top:12px;color:var(--ink2)">Teile ein Kochvideo aus TikTok, Instagram oder YouTube mit Snackable. Wir übernehmen nur, was in der Beschreibung steht.</p></div>
<button class="efab">{ms("add")}Rezept hinzufügen</button>{GEST}"""

F["screens"] = {"1_bibliothek": f_library, "2_hinzufuegen": f_add, "3_rezept": f_recipe, "4_kochmodus": f_cook, "5_leer": f_empty}

SHAPE = """/* Regel 1: alles Drückbare ist eine Pille. Regel 2: alles Inhaltstragende hat 24-dp-Ecken. */
.efab,.bgroup button,.chip,.stk,.proof,.chipA,.pf,.du,.vbtn,.nav2 button,.ctx u,.tmr,.iconbtn,.stp,.ctx .stk{border-radius:999px!important}
.tile,.add-card,.quote,.reel,.card,.mini,.at,.cc,.th,.search,.stack .r,.add-card .pic{border-radius:24px!important}
.hero,.blk{border-radius:0 0 24px 24px!important}.e-hero{border-radius:0!important}
.leg i{border-radius:50%!important}.add-card .pic{border-radius:24px 0 0 24px!important}
"""

DIRS = {"d_snack_sticker": D, "e_reel_to_recipe": E, "f_frech_und_hell": F}

def main(sel):
    from PIL import Image
    tmp = ROOT / "html3"; tmp.mkdir(exist_ok=True); OUT.mkdir(exist_ok=True)
    for key, d in DIRS.items():
        if sel and key[0] not in sel: continue
        od = OUT / key; od.mkdir(exist_ok=True)
        for mode in ("hell", "dunkel"):
            pngs = []
            for name, fn in d["screens"].items():
                f = tmp / f"{key}_{name}_{mode}.html"
                f.write_text(f'<!doctype html><html lang="de"><head><meta charset="utf-8"><link rel="stylesheet" href="../fonts.css"><link rel="stylesheet" href="../ms.css">'
                             f'<style>{BASE}{d["css"]}{SHAPE}</style></head><body class="{"light" if mode == "hell" else "dark"}"><div class="phone">{fn()}</div></body></html>')
                png = od / f"{name}_{mode}.png"; pngs.append(png)
                subprocess.run(["chromium", "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--window-size={W},{H}", "--force-device-scale-factor=2",
                                "--virtual-time-budget=5000", "--allow-file-access-from-files", f"--screenshot={png}", f.as_uri()], capture_output=True)
            ims = [Image.open(p).resize((W, H)) for p in pngs]
            c = Image.new("RGB", (len(ims)*W + 12*(len(ims)-1), H), "#777")
            for i, im in enumerate(ims): c.paste(im, (i*(W+12), 0))
            c.save(OUT / f"uebersicht_{key}_{mode}.png")
        print(key, "ok")

if __name__ == "__main__":
    main(sys.argv[1:])
