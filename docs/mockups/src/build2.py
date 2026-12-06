#!/usr/bin/env python3
"""Runde 2: drei laute Richtungen (nach Recherche gehypter Koch-Apps). Aufruf: python3 build2.py [d e f]"""
import pathlib, subprocess, sys
from build import ICON
from food import food

ROOT = pathlib.Path(__file__).parent; OUT = ROOT.parent / "runde2"
W, H = 412, 892
ICON.update({
 "heart": '<path d="M12 20s-7-4.4-7-10a4 4 0 017-2.6A4 4 0 0119 10c0 5.6-7 10-7 10z"/>',
 "share": '<path d="M12 4v11M8 8l4-4 4 4M6 13v6h12v-6"/>',
 "timer": '<circle cx="12" cy="13" r="7"/><path d="M12 13V9M10 3h4"/>',
 "list": '<path d="M9 7h11M9 12h11M9 17h11"/><circle cx="5" cy="7" r=".8"/><circle cx="5" cy="12" r=".8"/><circle cx="5" cy="17" r=".8"/>',
 "video": '<rect x="3" y="6" width="13" height="12" rx="2"/><path d="M16 10l5-3v10l-5-3"/>',
 "up": '<path d="M12 19V5M6 11l6-6 6 6"/>',
})
def ic(n, c="ic"):
    return f'<svg class="{c}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">{ICON[n]}</svg>'
SB = '<div class="sb"><span>9:41</span><i></i><span>●●● ▮</span></div>'
ING = [("200 g", "Pasta", "#F0B04A"), ("100 g", "Feta", "#F6F1E4"), ("250 g", "Kirschtomaten", "#D8341F"),
       ("1 ½ EL", "Olivenöl", "#C9B23A"), ("1 Bund", "Basilikum", "#3F8F3A"), ("", "Salz, Pfeffer", "#8A8A8A")]

BASE = """*{box-sizing:border-box;margin:0;padding:0}html,body{width:412px;height:892px;overflow:hidden}
body{-webkit-font-smoothing:antialiased}.phone{position:relative;width:412px;height:892px;overflow:hidden}
svg{display:block}.ic{width:22px;height:22px;flex:none}button{font:inherit;color:inherit;border:0;background:none}
.sb{display:flex;align-items:center;height:34px;padding:0 24px;font:600 14px/1 system-ui;position:relative;z-index:5}.sb i{flex:1}
.row{display:flex;align-items:center}.grow{flex:1}"""

# =================================================================== D  Snack-Sticker
D_CSS = """
body{--bg:#FFF6EC;--ink:#1F140F;--ink2:#6E5A4E;--acc:#FF4A1C;--peach:#FFD8C2;--butter:#FFE7A0;--mint:#CBEBBE;--sky:#CFE2FF;
 background:var(--bg);color:var(--ink);font:500 15px/1.4 "Inter Tight",sans-serif}
h1,h2,h3,.big{font-family:"Unbounded",sans-serif;letter-spacing:-.02em}
.stk{filter:drop-shadow(3px 0 0 #fff) drop-shadow(-3px 0 0 #fff) drop-shadow(0 3px 0 #fff) drop-shadow(0 -3px 0 #fff) drop-shadow(0 8px 10px rgba(80,30,0,.22))}
.wm{font:800 26px/1 "Unbounded";display:flex;align-items:center;gap:8px}.wm b{width:14px;height:14px;border-radius:50%;background:var(--acc);display:inline-block}
.hdr{padding:10px 20px 0}.hello{font:600 15px/1.3 "Inter Tight";color:var(--ink2);margin:14px 0 4px}
.search{margin:14px 20px 0;height:52px;border-radius:26px;background:#fff;display:flex;align-items:center;gap:10px;padding:0 18px;color:var(--ink2);box-shadow:0 2px 0 #F1DFCC}
.chips{display:flex;gap:8px;padding:14px 20px}.chip{height:36px;padding:0 16px;border-radius:18px;background:#fff;font-weight:700;font-size:14px;display:flex;align-items:center}
.chip.on{background:var(--ink);color:#fff}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:14px;padding:6px 20px}
.tile{border-radius:28px;padding:10px 12px 14px;position:relative;height:236px;display:flex;flex-direction:column}
.tile .food{width:150px;height:150px;margin:-2px auto 4px}.tile h3{font:700 15px/1.2 "Unbounded";margin-top:auto}.tile p{font-size:12.5px;color:var(--ink2);margin-top:4px;font-weight:600}
.badge{position:absolute;top:12px;left:12px;background:#fff;border-radius:10px;padding:3px 8px;font:800 11px/1.4 "Inter Tight";transform:rotate(-6deg);z-index:2}
.fab{position:absolute;left:50%;transform:translateX(-50%);bottom:26px;height:60px;padding:0 26px;border-radius:30px;background:var(--acc);color:#fff;font:800 16px "Inter Tight";display:flex;align-items:center;gap:10px;box-shadow:0 10px 22px rgba(255,74,28,.35)}
.top{background:var(--peach);height:330px;border-radius:0 0 40px 40px;position:relative}
.top .food{width:250px;height:250px;position:absolute;left:80px;top:62px;transform:rotate(-8deg)}
.cbtn{width:46px;height:46px;border-radius:23px;background:#fff;display:grid;place-items:center}
.topbar{position:absolute;top:44px;left:16px;right:16px;display:flex;gap:10px;z-index:3}
.proof{position:absolute;right:18px;bottom:-16px;background:var(--acc);color:#fff;border-radius:14px;padding:8px 12px;font:800 13px/1.2 "Inter Tight";transform:rotate(4deg);z-index:3}
.title{padding:30px 22px 0}.title h1{font-size:25px;line-height:1.15}.meta{display:flex;gap:8px;margin-top:12px;flex-wrap:wrap}
.meta span{background:#fff;border-radius:12px;padding:6px 10px;font-weight:700;font-size:13px}
.sec{display:flex;align-items:center;padding:22px 22px 10px}.sec h2{font-size:18px}.step{display:flex;align-items:center;gap:6px;background:#fff;border-radius:20px;padding:4px}
.step b{width:32px;height:32px;border-radius:16px;background:var(--bg);display:grid;place-items:center;font-size:18px}.step span{font-weight:800;padding:0 4px}
.stickers{display:grid;grid-template-columns:1fr 1fr 1fr;gap:12px;padding:4px 22px}
.st{background:#fff;border-radius:18px;padding:10px 8px;text-align:center;position:relative}
.st:nth-child(odd){transform:rotate(-2deg)}.st:nth-child(even){transform:rotate(2deg)}
.st i{display:block;width:34px;height:34px;border-radius:50%;margin:0 auto 6px;border:3px solid #fff;box-shadow:0 0 0 1px #0001}
.st b{display:block;font:800 16px/1.1 "Unbounded"}.st small{display:block;font-weight:600;font-size:12.5px;color:var(--ink2);margin-top:2px}
.st:has(.bubble){z-index:6}.st.done{opacity:.45}.st.done b{text-decoration:line-through}
.bubble{position:absolute;z-index:4;left:8px;right:-70px;top:86px;background:var(--ink);color:#fff;border-radius:14px;padding:9px 11px;font:500 12px/1.35 "JetBrains Mono";transform:rotate(-1deg);text-align:left}
.bubble::before{content:"";position:absolute;top:-7px;left:40px;border:8px solid transparent;border-top:0;border-bottom-color:var(--ink)}
.bubble em{font:700 11px "Inter Tight";color:#FFB59E;font-style:normal;display:block;margin-top:4px}
/* Laden */
.vid{margin:10px 20px;border-radius:28px;background:var(--sky);height:250px;position:relative}
.vid .food{width:210px;height:210px;position:absolute;left:80px;top:22px}
.scan{position:absolute;left:16px;bottom:16px;background:#fff;border-radius:14px;padding:8px 12px;font-weight:800;font-size:13px}
.pop{padding:10px 20px 0}.pop h2{font-size:18px;margin-bottom:12px}
.ghost{border:2.5px dashed #E8C9B4;background:transparent!important;color:var(--ink2)}
/* Kochen */
.cook{background:var(--butter);position:absolute;inset:0}
.cnum{font:900 110px/1 "Unbounded";color:var(--acc);padding:24px 22px 0;transform:rotate(-4deg);display:inline-block}
.cnum small{font-size:28px;color:var(--ink)}
.ctext{padding:18px 22px;font:800 30px/1.3 "Inter Tight"}
.amt{background:#fff;border-radius:12px;padding:0 8px;display:inline-block;transform:rotate(-2deg);box-shadow:0 3px 0 #E9CF7E}
.mini{display:flex;gap:10px;padding:4px 22px}.mini .st{width:104px}
.cbar{position:absolute;left:20px;right:20px;bottom:28px;display:flex;gap:12px}
.cbar button{height:64px;border-radius:32px;font:800 17px "Inter Tight";flex:1}.cbar .b1{background:#fff}.cbar .b2{background:var(--ink);color:#fff;flex:1.6}
/* Leer */
.pile{position:relative;height:330px;margin-top:30px}.pile .food{position:absolute;width:150px;height:150px}
.etext{padding:0 30px;text-align:center}.etext h1{font-size:26px;line-height:1.15}.etext p{margin-top:12px;color:var(--ink2);font-weight:600}
"""

def d_library():
    tiles = [("feta", "Cremige Feta-Pasta", "TikTok · 25 Min", "peach", "TikTok", -6),
             ("noodles", "Erdnuss-Nudeln", "Reels · 10 Min", "sky", "Reels", 5),
             ("dal", "Linsen-Dal", "Shorts · 35 Min", "butter", "Shorts", -4),
             ("bread", "Bananenbrot", "Shorts · 60 Min", "mint", "Shorts", 3)]
    g = "".join(f'<div class="tile" style="background:var(--{c})"><span class="badge">{b}</span>'
                f'<div class="stk" style="transform:rotate({r}deg)">{food(f)}</div><h3>{t}</h3><p>{m}</p></div>' for f, t, m, c, b, r in tiles)
    return f"""{SB}<div class="hdr"><div class="wm">snackable<b></b></div><p class="hello">Was kochst du heute?</p></div>
<div class="search">{ic("search")}Rezept oder Zutat suchen</div>
<div class="chips"><span class="chip on">Alle 12</span><span class="chip">♥ Favoriten</span><span class="chip">TikTok</span><span class="chip">Reels</span></div>
<div class="grid">{g}</div><button class="fab">{ic("plus")}Video einfügen</button>"""

def d_recipe():
    st = ""
    for i, (q, n, c) in enumerate(ING):
        bub = '<div class="bubble">„- 100g Feta 🧀“<em>TikTok-Beschreibung, Zeile 4</em></div>' if i == 1 else ""
        st += f'<div class="st{" done" if i == 0 else ""}"><i style="background:{c}"></i><b>{q or "nach"}</b><small>{n if q else "Geschmack"}</small>{bub}</div>'
    return f"""<div class="top">{SB}<div class="topbar"><span class="cbtn">{ic("back")}</span><i class="grow"></i><span class="cbtn">{ic("heart")}</span><span class="cbtn">{ic("share")}</span></div>
<div class="stk">{food("feta")}</div><span class="proof">✓ Steht so im Video</span></div>
<div class="title"><h1>Cremige Feta-Pasta</h1><div class="meta"><span>⏱ 25 Min</span><span>TikTok · @pastaqueen</span><span>6/6 belegt</span></div></div>
<div class="sec"><h2>Zutaten</h2><i class="grow"></i><div class="step"><b>−</b><span>2 Port.</span><b>+</b></div></div>
<div class="stickers">{st}</div><button class="fab">{ic("play")}Los geht's</button>"""

def d_add():
    st = "".join(f'<div class="st{"" if i < 4 else " ghost"}"><i style="background:{c if i < 4 else "transparent"}"></i><b>{q if i < 4 else "…"}</b><small>{n if i < 4 else "suche"}</small></div>'
                 for i, (q, n, c) in enumerate(ING))
    return f"""{SB}<div class="hdr row"><span class="cbtn">{ic("close")}</span><i class="grow"></i></div>
<div class="vid"><span class="badge">TikTok</span><div class="stk">{food("feta")}</div><span class="scan">✂︎ Schneide Zutaten aus …</span></div>
<div class="pop"><h2>Cremige Feta-Pasta</h2></div><div class="stickers">{st}</div>
<button class="fab" style="background:var(--ink);box-shadow:none;opacity:.25">Ins Album kleben</button>"""

def d_cook():
    mini = "".join(f'<div class="st"><i style="background:{c}"></i><b>{q}</b><small>{n}</small></div>' for q, n, c in ING[1:3])
    return f"""<div class="cook">{SB}<div class="hdr row"><span class="cbtn">{ic("close")}</span><i class="grow"></i><span class="cbtn">{ic("timer")}</span></div>
<span class="cnum">2<small>/3</small></span>
<p class="ctext"><span class="amt">25 Min</span> bei <span class="amt">200 °C</span> backen, bis die Tomaten aufplatzen.</p>
<div class="mini">{mini}<div class="st" style="background:var(--acc);color:#fff;width:120px;transform:rotate(5deg)"><b style="font-size:20px;margin-top:6px">25:00</b><small style="color:#fff">▶ Timer starten</small></div></div>
<div class="cbar"><button class="b1">Zurück</button><button class="b2">Weiter →</button></div></div>"""

def d_empty():
    pile = "".join(f'<div class="stk" style="position:absolute;left:{x}px;top:{y}px;transform:rotate({r}deg);opacity:{o}">{food(f)}</div>'
                   for f, x, y, r, o in [("bread", 30, 10, -12, .35), ("noodles", 220, 0, 10, .35), ("pancakes", 40, 170, 8, .35), ("shak", 220, 160, -6, .35), ("feta", 120, 70, -4, 1)])
    return f"""{SB}<div class="hdr"><div class="wm">snackable<b></b></div></div><div class="pile">{pile}</div>
<div class="etext"><h1>Dein Album ist noch leer</h1><p>Teile ein Koch-Video aus TikTok, Instagram oder YouTube. Wir schneiden nur aus, was wirklich drinsteht.</p></div>
<button class="fab">{ic("plus")}Video einfügen</button>"""

# =================================================================== E  Reel to Recipe
E_CSS = """
body{--bg:#0B0B0E;--s1:#17171C;--s2:#22222A;--ink:#F5F5F7;--ink2:#9D9DA8;--acc:#FFE14A;background:var(--bg);color:var(--ink);font:500 15px/1.4 "Inter Tight",sans-serif}
h1,h2,h3{font-family:"Space Grotesk",sans-serif;letter-spacing:-.02em}
.hdr{display:flex;align-items:center;padding:8px 18px 0;gap:10px}.wm{font:700 24px/1 "Space Grotesk";letter-spacing:-.03em}.wm b{color:var(--acc)}
.seg{display:flex;gap:6px;padding:14px 18px}.seg span{height:34px;padding:0 14px;border-radius:17px;background:var(--s1);font-weight:700;font-size:13.5px;display:flex;align-items:center;color:var(--ink2)}
.seg .on{background:var(--ink);color:#000}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:8px;padding:0 10px}
.reel{height:300px;border-radius:18px;position:relative;overflow:hidden}
.reel .food{position:absolute;width:230px;height:230px;left:-20px;top:20px}
.reel .sh{position:absolute;inset:auto 0 0 0;height:60%;background:linear-gradient(transparent,rgba(0,0,0,.85))}
.reel h3{position:absolute;left:12px;right:12px;bottom:30px;font-size:16px;line-height:1.15}
.reel p{position:absolute;left:12px;bottom:12px;font-size:12px;color:#ddd;font-weight:600}
.reel .pf{position:absolute;top:10px;left:10px;background:rgba(0,0,0,.55);padding:4px 8px;border-radius:8px;font:700 11px "Inter Tight"}
.reel .du{position:absolute;top:10px;right:10px;background:var(--acc);color:#000;padding:4px 7px;border-radius:8px;font:700 11px "Space Grotesk"}
.fab{position:absolute;right:18px;bottom:26px;width:64px;height:64px;border-radius:22px;background:var(--acc);color:#000;display:grid;place-items:center}
.fab .ic{width:28px;height:28px;stroke-width:2.5}
.hero{height:440px;position:relative;overflow:hidden;background:#3A1D14}
.hero .food{position:absolute;width:460px;height:460px;left:-24px;top:-10px}
.hero .sh{position:absolute;inset:auto 0 0 0;height:70%;background:linear-gradient(transparent,var(--bg))}
.hbar{position:absolute;top:40px;left:14px;right:14px;display:flex;gap:10px;z-index:3}
.cb{width:44px;height:44px;border-radius:22px;background:rgba(0,0,0,.45);display:grid;place-items:center;color:#fff}
.htext{position:absolute;left:20px;right:20px;bottom:18px}.htext h1{font-size:32px;line-height:1.05}
.creator{display:flex;align-items:center;gap:10px;margin-top:10px;font-weight:600;color:#ddd;font-size:14px}
.av{width:28px;height:28px;border-radius:14px;background:#E86F4A;border:2px solid #fff}
.watch{margin-left:auto;background:var(--acc);color:#000;border-radius:18px;padding:7px 12px;font:700 13px "Space Grotesk";display:flex;gap:6px;align-items:center}
.watch .ic{width:16px;height:16px}
.tabs{display:flex;margin:6px 18px 0;background:var(--s1);border-radius:14px;padding:4px}.tabs span{flex:1;text-align:center;padding:9px;border-radius:10px;font-weight:700;color:var(--ink2)}
.tabs .on{background:var(--s2);color:var(--ink)}
.prow{display:flex;align-items:center;padding:16px 20px 6px;color:var(--ink2);font-weight:600;font-size:13.5px}
.pst{display:flex;align-items:center;gap:12px;background:var(--s1);border-radius:14px;padding:4px 6px;color:var(--ink)}.pst b{width:30px;height:30px;display:grid;place-items:center;border-radius:10px;background:var(--s2);font-size:18px}
.ing{display:flex;align-items:center;gap:12px;padding:9px 20px}.ing .n{font-weight:600;font-size:16px}
.chipA{background:var(--acc);color:#000;border-radius:8px;padding:3px 8px;font:700 14px "Space Grotesk";min-width:64px;text-align:center}
.chipM{background:var(--s2);color:var(--ink2);border-radius:8px;padding:3px 8px;font:700 14px "Space Grotesk";min-width:64px;text-align:center}
.cbx{width:22px;height:22px;border-radius:7px;border:2px solid #44444F}.cbx.on{background:var(--acc);border-color:var(--acc)}
.ing.done .n{text-decoration:line-through;color:var(--ink2)}
/* Kochen */
.stories{display:flex;gap:4px;padding:6px 14px 0}.stories i{flex:1;height:3px;border-radius:2px;background:#ffffff33}.stories i.on{background:#fff}
.cookbg{position:absolute;inset:0;background:#26140E;overflow:hidden}.cookbg .food{position:absolute;width:620px;height:620px;left:-100px;top:200px;opacity:.38;filter:blur(2px)}
.cookbg .sh{position:absolute;inset:0;background:linear-gradient(rgba(0,0,0,.55),rgba(0,0,0,.2) 40%,rgba(0,0,0,.85))}
.ctop{display:flex;align-items:center;gap:10px;padding:12px 16px;position:relative}.ctop h3{font-size:15px}
.ctext{position:absolute;left:20px;right:84px;top:190px;font:700 34px/1.2 "Space Grotesk";letter-spacing:-.02em}
.ctext .chipA{font-size:30px;padding:0 8px;border-radius:10px}
.rail{position:absolute;right:12px;bottom:170px;display:flex;flex-direction:column;gap:18px;align-items:center}
.rail div{display:flex;flex-direction:column;align-items:center;gap:4px;font:700 11px "Inter Tight"}.rail span{width:52px;height:52px;border-radius:26px;background:rgba(255,255,255,.14);display:grid;place-items:center}
.at{position:absolute;left:20px;bottom:92px;background:rgba(255,255,255,.14);border-radius:14px;padding:10px 12px;font-size:13px;font-weight:600;max-width:300px}
.at b{color:var(--acc)}
.swipe{position:absolute;left:0;right:0;bottom:30px;text-align:center;color:var(--ink2);font-weight:700;font-size:13px;display:flex;flex-direction:column;align-items:center;gap:4px}
/* Laden */
.share{margin:20px 18px 0;background:var(--s1);border-radius:24px;padding:16px;display:flex;gap:14px}
.mini{width:104px;height:170px;border-radius:14px;position:relative;overflow:hidden;background:#3A1D14;flex:none}.mini .food{position:absolute;width:170px;height:170px;left:-30px;top:6px}
.ring{width:56px;height:56px;border-radius:50%;background:conic-gradient(var(--acc) 0 68%,var(--s2) 0);display:grid;place-items:center;margin-bottom:10px}.ring i{width:44px;height:44px;border-radius:50%;background:var(--s1);display:grid;place-items:center;font:700 13px "Space Grotesk";font-style:normal}
.found{padding:18px 4px}
.btnW{position:absolute;left:18px;right:18px;bottom:26px;height:58px;border-radius:18px;background:var(--acc);color:#000;font:700 17px "Space Grotesk"}
.empty{position:relative;height:420px}.empty .reel{position:absolute;width:150px;height:250px;border:2px dashed #33333C;background:transparent}
.etext{padding:0 30px;text-align:center}.etext h1{font-size:28px;line-height:1.1}.etext p{margin-top:12px;color:var(--ink2)}
"""

def e_library():
    tiles = [("feta", "Cremige Feta-Pasta", "@pastaqueen · 25 Min", "#4A2215", "TikTok", "0:42"),
             ("noodles", "Erdnuss-Nudeln in 10 Min", "@noodleboy · Reels", "#1B2440", "Reels", "0:29"),
             ("shak", "Shakshuka für zwei", "@sundayeggs · Shorts", "#3B1212", "Shorts", "0:58"),
             ("dal", "Linsen-Dal", "@daldaily · Shorts", "#14363A", "Shorts", "1:12")]
    g = "".join(f'<div class="reel" style="background:{bg}">{food(f)}<div class="sh"></div><span class="pf">{p}</span><span class="du">{d}</span><h3>{t}</h3><p>{m}</p></div>'
                for f, t, m, bg, p, d in tiles)
    return f"""{SB}<div class="hdr"><span class="wm">snackable<b>.</b></span><i class="grow"></i>{ic("search")}</div>
<div class="seg"><span class="on">Alle</span><span>♥ Favoriten</span><span>TikTok</span><span>Reels</span><span>Shorts</span></div>
<div class="grid">{g}</div><button class="fab">{ic("plus")}</button>"""

def e_recipe():
    rows = ""
    for i, (q, n, c) in enumerate(ING[:5]):
        rows += f'<div class="ing{" done" if i == 0 else ""}"><span class="cbx{" on" if i == 0 else ""}"></span><span class="chipA">{q}</span><span class="n">{n}</span></div>'
    return f"""<div class="hero">{food("feta")}<div class="sh"></div>
<div class="hbar" style="top:44px"><span class="cb">{ic("back")}</span><i class="grow"></i><span class="cb">{ic("heart")}</span><span class="cb">{ic("share")}</span></div>
<div class="htext"><h1>Cremige<br>Feta-Pasta</h1><div class="creator"><span class="av"></span>@pastaqueen · TikTok<span class="watch">{ic("play")}0:42</span></div></div></div>
<div class="tabs"><span class="on">Zutaten</span><span>Schritte · 3</span></div>
<div class="prow"><span style="background:var(--acc);width:10px;height:10px;border-radius:3px;margin-right:8px"></span>= steht so im Video · 6/6<i class="grow"></i><div class="pst"><b>−</b>2<b>+</b></div></div>
{rows}<button class="btnW" style="left:auto;width:170px">▶ Kochen</button>"""

def e_cook():
    return f"""<div class="cookbg">{food("feta")}<div class="sh"></div></div>
{SB}<div class="stories"><i class="on"></i><i class="on"></i><i></i></div>
<div class="ctop">{ic("close")}<h3>Cremige Feta-Pasta · Schritt 2/3</h3></div>
<p class="ctext"><span class="chipA">25 Min</span> bei <span class="chipA">200 °C</span> backen, bis die Tomaten aufplatzen.</p>
<div class="rail"><div><span>{ic("timer")}</span>25:00</div><div><span>{ic("list")}</span>Zutaten</div><div><span>{ic("video")}</span>Video</div></div>
<div class="at">▶ Im Video bei <b>0:18</b> · „25 Min bei 200 Grad backen bis die Tomaten aufplatzen“</div>
<div class="swipe">{ic("up")}Wischen für Schritt 3</div>"""

def e_add():
    f = "".join(f'<div class="ing" style="padding:7px 0"><span class="{"chipA" if i < 4 else "chipM"}">{q if i < 4 else "…"}</span><span class="n" style="{"" if i < 4 else "color:var(--ink2)"}">{n if i < 4 else "sucht weiter"}</span></div>' for i, (q, n, c) in enumerate(ING[:5]))
    return f"""{SB}<div class="hdr">{ic("close")}<i class="grow"></i></div>
<h1 style="padding:16px 18px 0;font-size:28px">Rezept aus<br>dem Video</h1>
<div class="share"><div class="mini">{food("feta")}</div><div><div class="ring"><i>68%</i></div><h3 style="font-size:17px">Cremige Feta-Pasta</h3><p style="color:var(--ink2);font-size:13px;margin-top:4px">TikTok · @pastaqueen<br>Lese die Beschreibung …</p></div></div>
<div style="padding:0 22px" class="found"><p style="color:var(--ink2);font-weight:700;font-size:13px;margin-bottom:6px">GEFUNDEN, WÖRTLICH</p>{f}</div>
<button class="btnW" style="opacity:.3">Speichern</button>"""

def e_empty():
    r = "".join(f'<div class="reel" style="left:{x}px;top:{y}px;transform:rotate({a}deg)"></div>' for x, y, a in [(40, 90, -10), (220, 80, 9)])
    return f"""{SB}<div class="hdr"><span class="wm">snackable<b>.</b></span></div>
<div class="empty">{r}<div class="reel" style="left:130px;top:50px;background:#4A2215;border:0">{food("feta")}<div class="sh"></div><span class="du">0:42</span><h3>Dein erstes Rezept?</h3></div></div>
<div class="etext"><h1>Teile ein Video.<br>Wir machen ein Rezept draus.</h1><p>TikTok, Reels oder Shorts. Nur was wirklich drinsteht, ohne KI.</p></div>
<button class="fab">{ic("plus")}</button>"""

# =================================================================== F  Frech und hell
F_CSS = """
body{--ink:#111;--ink2:#555;--g:#2FBF71;--t:#FF5A36;--m:#FFC233;--s:#3D8BFD;--bg:#FFFFFF;background:var(--bg);color:var(--ink);font:500 15px/1.4 "Inter Tight",sans-serif}
.big{font-family:"Bricolage Grotesque",sans-serif;font-weight:800;letter-spacing:-.035em}
.hand{font:700 22px/1.1 "Caveat",cursive}
.block{background:var(--m);padding:0 20px 22px;border-radius:0 0 34px 34px}
.wm{font:800 52px/0.9 "Bricolage Grotesque";letter-spacing:-.05em;padding-top:14px}
.sub{display:flex;align-items:center;justify-content:space-between;margin-top:6px}
.search{margin-top:16px;height:54px;border-radius:18px;background:#fff;display:flex;align-items:center;gap:10px;padding:0 16px;color:var(--ink2);border:2.5px solid var(--ink)}
.h{display:flex;align-items:baseline;padding:22px 20px 10px}.h h2{font:800 22px "Bricolage Grotesque";letter-spacing:-.03em}.h span{margin-left:auto;font-weight:700;font-size:14px;text-decoration:underline}
.car{display:flex;gap:12px;padding:0 20px;overflow:hidden}
.card{flex:none;width:200px;height:250px;border-radius:26px;position:relative;padding:14px;color:#fff;border:2.5px solid var(--ink);overflow:hidden}
.card .food{position:absolute;width:190px;height:190px;right:-40px;top:-14px}.card h3{position:absolute;left:14px;right:14px;bottom:30px;font:800 21px/1.05 "Bricolage Grotesque";letter-spacing:-.03em}
.card p{position:absolute;left:14px;bottom:12px;font-size:12.5px;font-weight:700;opacity:.9}
.list .it{display:flex;align-items:center;gap:12px;padding:8px 20px}.list .th{width:58px;height:58px;border-radius:16px;border:2px solid var(--ink);overflow:hidden;position:relative}
.list .th .food{position:absolute;width:80px;height:80px;left:-11px;top:-11px}.list b{font:800 16px "Bricolage Grotesque";display:block}.list small{color:var(--ink2);font-weight:600}
.fab{position:absolute;left:20px;right:20px;bottom:24px;height:62px;border-radius:20px;background:var(--ink);color:#fff;font:800 18px "Bricolage Grotesque";display:flex;align-items:center;justify-content:center;gap:10px;box-shadow:5px 5px 0 var(--t)}
.top{background:var(--t);height:380px;border-radius:0 0 34px 34px;position:relative;color:#fff;overflow:hidden}
.top .food{position:absolute;width:300px;height:300px;right:-70px;top:40px}
.tb{display:flex;gap:10px;padding:6px 16px;position:relative;z-index:3}.cb{width:46px;height:46px;border-radius:16px;background:#fff;color:var(--ink);display:grid;place-items:center;border:2.5px solid var(--ink)}
.top h1{position:absolute;left:20px;bottom:56px;font-size:46px;line-height:.92;width:250px}
.top .m{position:absolute;left:20px;bottom:22px;font-weight:700;font-size:14px}
.stamp{position:absolute;right:16px;bottom:20px;border:3px solid #fff;border-radius:12px;padding:5px 9px;font:800 13px/1.1 "Bricolage Grotesque";transform:rotate(-10deg);text-transform:uppercase;text-align:center;background:var(--ink)}
.portions{display:flex;align-items:center;gap:10px;margin-left:auto}.portions b{width:36px;height:36px;border-radius:12px;border:2.5px solid var(--ink);display:grid;place-items:center;font-size:18px}
.ing{display:flex;align-items:center;gap:12px;padding:9px 20px;font-size:16.5px}.ing .q{font:800 16.5px "Bricolage Grotesque";min-width:66px}
.rc{width:26px;height:26px;border-radius:50%;border:2.5px solid var(--ink)}.rc.on{background:var(--g);box-shadow:inset 0 0 0 4px #fff}
.ing.done span:last-child{text-decoration:line-through;color:var(--ink2)}
.note{position:absolute;color:var(--s);transform:rotate(-4deg)}
.cook{position:absolute;inset:0;background:var(--g);color:#fff}
.cn{font:800 160px/0.8 "Bricolage Grotesque";letter-spacing:-.06em;padding:34px 20px 0;color:var(--ink)}
.cn small{font-size:40px;color:#fff;letter-spacing:0}
.ct{padding:22px 20px;font:800 32px/1.15 "Bricolage Grotesque";letter-spacing:-.03em}
.ct u{text-decoration:none;background:#fff;color:var(--ink);border-radius:10px;padding:0 8px}
.timer{margin:6px 20px;display:inline-flex;align-items:center;gap:10px;background:var(--ink);border-radius:18px;padding:12px 16px;font:800 20px "Bricolage Grotesque"}
.cbar{position:absolute;left:20px;right:20px;bottom:26px;display:flex;gap:12px}
.cbar button{height:66px;border-radius:20px;font:800 19px "Bricolage Grotesque";border:2.5px solid var(--ink)}.cbar .b1{background:transparent;color:var(--ink);flex:1}.cbar .b2{background:#fff;color:var(--ink);flex:1.7;box-shadow:5px 5px 0 var(--ink)}
.addb{background:var(--s);color:#fff;border-radius:0 0 34px 34px;padding:0 20px 26px}
.addb h1{font-size:40px;line-height:.95;padding-top:16px}
.chk{padding:10px 20px}.chk div{display:flex;align-items:center;gap:12px;padding:10px 0;font-size:17px;font-weight:700;border-bottom:2px dashed #E5E5E5}
.chk .ok{width:30px;height:30px;border-radius:50%;background:var(--g);color:#fff;display:grid;place-items:center;font-weight:900}
.chk .wait{width:30px;height:30px;border-radius:50%;border:3px solid #E5E5E5;border-top-color:var(--ink)}
"""

def f_library():
    cards = [("feta", "Cremige Feta-Pasta", "TikTok · 25 Min", "var(--t)"), ("noodles", "Erdnuss-Nudeln", "Reels · 10 Min", "var(--s)"), ("dal", "Linsen-Dal", "Shorts · 35 Min", "var(--g)")]
    c = "".join(f'<div class="card" style="background:{bg}">{food(f)}<h3>{t}</h3><p>{m}</p></div>' for f, t, m, bg in cards)
    l = "".join(f'<div class="it"><div class="th" style="background:{bg}">{food(f)}</div><div><b>{t}</b><small>{m}</small></div></div>'
                for f, t, m, bg in [("bread", "Bananenbrot ohne Zucker", "YouTube · 60 Min", "#FFE7A0"), ("shak", "Shakshuka für zwei", "Shorts · 20 Min", "#FFD3C7")])
    return f"""<div class="block">{SB}<div class="wm big">snackable</div><div class="sub"><span class="hand">Hunger? Wir auch.</span><span style="font-weight:800">12 Rezepte</span></div>
<div class="search">{ic("search")}Feta, Nudeln, irgendwas …</div></div>
<div class="h"><h2>Frisch geklaut</h2><span>Alle</span></div><div class="car">{c}</div>
<div class="h"><h2>Mehr aus deiner Sammlung</h2></div><div class="list">{l}</div>
<button class="fab">{ic("plus")}Video rein, Rezept raus</button>"""

def f_recipe():
    r = "".join(f'<div class="ing{" done" if i == 0 else ""}"><span class="rc{" on" if i == 0 else ""}"></span><span class="q">{q}</span><span>{n}</span></div>' for i, (q, n, c) in enumerate(ING[:5]))
    return f"""<div class="top">{SB}<div class="tb"><span class="cb">{ic("back")}</span><i class="grow"></i><span class="cb">{ic("heart")}</span></div>
{food("feta")}<h1 class="big">Cremige Feta-Pasta</h1><p class="m">TikTok · @pastaqueen · 25 Min</p><span class="stamp">Steht so<br>im Video ✓</span></div>
<div class="h"><h2>Zutaten</h2><div class="portions"><b>−</b><span style="font-weight:800">2</span><b>+</b></div></div>{r}
<span class="note hand" style="left:205px;top:498px">steht wörtlich so<br>in Zeile 4. Ehrlich.</span>
<button class="fab">{ic("play")}Ab an den Herd</button>"""

def f_add():
    return f"""<div class="addb">{SB}<div class="tb" style="padding:6px 0"><span class="cb">{ic("close")}</span></div>
<h1 class="big">Moment,<br>wir lesen mit …</h1><p class="hand" style="margin-top:10px">Dauert kürzer als ein Reel.</p></div>
<div class="chk"><div><span class="ok">✓</span>TikTok-Link geöffnet</div><div><span class="ok">✓</span>Beschreibung gelesen</div>
<div><span class="ok">✓</span>5 Zutaten gefunden, wörtlich</div><div><span class="wait"></span>Schritte suchen …</div></div>
<div class="list"><div class="it"><div class="th" style="background:#FFD3C7">{food("feta")}</div><div><b>Cremige Feta-Pasta</b><small>@pastaqueen · 0:42</small></div></div></div>
<span class="hand" style="position:absolute;left:24px;bottom:110px;color:var(--ink2)">Nix erfunden, nix dazugedichtet.</span>
<button class="fab" style="opacity:.25;box-shadow:none">Speichern</button>"""

def f_cook():
    return f"""<div class="cook">{SB}<div class="tb"><span class="cb">{ic("close")}</span><i class="grow"></i><span style="font-weight:800;align-self:center">Cremige Feta-Pasta</span></div>
<div class="cn">2<small>/3</small></div><p class="ct"><u>25 Min</u> bei <u>200 °C</u> backen, bis die Tomaten aufplatzen.</p>
<span class="timer">{ic("timer")}25:00 starten</span>
<div class="cbar"><button class="b1">Zurück</button><button class="b2">Weiter →</button></div></div>"""

def f_empty():
    return f"""<div class="block" style="padding-bottom:30px">{SB}<div class="wm big">snackable</div></div>
<div style="position:relative;height:330px"><svg viewBox="0 0 200 200" style="position:absolute;width:250px;left:80px;top:30px"><circle cx="100" cy="104" r="88" fill="#000" opacity=".08"/><circle cx="100" cy="100" r="88" fill="#fff" stroke="#111" stroke-width="4"/><circle cx="100" cy="100" r="62" fill="none" stroke="#111" stroke-width="2" stroke-dasharray="6 8"/></svg>
<span class="hand" style="position:absolute;left:40px;top:40px;transform:rotate(-8deg);font-size:26px">leer.</span><span class="hand" style="position:absolute;right:28px;bottom:20px;transform:rotate(6deg);color:var(--t)">noch!</span></div>
<div style="padding:0 24px"><h1 class="big" style="font-size:34px;line-height:1">Noch nix hier.</h1><p style="margin-top:10px;color:var(--ink2);font-size:16px">Teil uns ein Koch-Video aus TikTok, Reels oder Shorts. Wir übernehmen nur, was drinsteht.</p></div>
<button class="fab">{ic("plus")}Erstes Video rein</button>"""

DIRS = {
 "d_snack_sticker": (D_CSS, {"1_bibliothek": d_library, "2_hinzufuegen": d_add, "3_rezept": d_recipe, "4_kochmodus": d_cook, "5_leer": d_empty}),
 "e_reel_to_recipe": (E_CSS, {"1_bibliothek": e_library, "2_hinzufuegen": e_add, "3_rezept": e_recipe, "4_kochmodus": e_cook, "5_leer": e_empty}),
 "f_frech_und_hell": (F_CSS, {"1_bibliothek": f_library, "2_hinzufuegen": f_add, "3_rezept": f_recipe, "4_kochmodus": f_cook, "5_leer": f_empty}),
}

def main(sel):
    tmp = ROOT / "html2"; tmp.mkdir(exist_ok=True); OUT.mkdir(exist_ok=True)
    from PIL import Image
    for key, (css, screens) in DIRS.items():
        if sel and key[0] not in sel: continue
        od = OUT / key; od.mkdir(exist_ok=True); pngs = []
        for name, fn in screens.items():
            f = tmp / f"{key}_{name}.html"
            f.write_text(f'<!doctype html><html><head><meta charset="utf-8"><link rel="stylesheet" href="../fonts.css"><style>{BASE}{css}</style></head><body><div class="phone">{fn()}</div></body></html>')
            png = od / f"{name}.png"; pngs.append(png)
            subprocess.run(["chromium", "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--window-size={W},{H}", "--force-device-scale-factor=2",
                            "--virtual-time-budget=4000", "--allow-file-access-from-files", f"--screenshot={png}", f.as_uri()], capture_output=True)
        ims = [Image.open(p).resize((W, H)) for p in pngs]
        c = Image.new("RGB", (len(ims)*W + 12*(len(ims)-1), H), "#777")
        for i, im in enumerate(ims): c.paste(im, (i*(W+12), 0))
        c.save(OUT / f"uebersicht_{key}.png"); print(key, "ok")

if __name__ == "__main__":
    main(sys.argv[1:])
