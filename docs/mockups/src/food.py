"""Freigestellte Essens-Illustrationen (Draufsicht), viewBox 0 0 200 200, transparenter Grund."""
import math, random

def _leaf(x, y, r, rot, c="#3F8F3A"):
    return f'<ellipse cx="{x}" cy="{y}" rx="{r}" ry="{r*.55}" transform="rotate({rot} {x} {y})" fill="{c}"/><path d="M{x-r*.8} {y}h{r*1.6}" stroke="#2E6B2A" stroke-width="1" transform="rotate({rot} {x} {y})"/>'

def feta_pasta():
    rnd = random.Random(3); s = []
    s.append('<circle cx="100" cy="104" r="92" fill="#000" opacity=".12"/><circle cx="100" cy="100" r="92" fill="#F3EEE4"/><circle cx="100" cy="100" r="78" fill="#E9E1D2"/>')
    for _ in range(46):  # Penne
        a = rnd.uniform(0, 6.28); d = rnd.uniform(0, 62); x = 100 + d*math.cos(a); y = 100 + d*math.sin(a); r = rnd.uniform(0, 180)
        s.append(f'<rect x="{x-11}" y="{y-4.5}" width="22" height="9" rx="2" transform="rotate({r} {x} {y})" fill="#F0B04A" stroke="#D18F2C" stroke-width="1.2"/>')
    for x, y in [(70, 72), (128, 78), (138, 120), (82, 132), (104, 58), (60, 108), (118, 146)]:
        s.append(f'<circle cx="{x}" cy="{y}" r="11" fill="#D8341F"/><circle cx="{x-3}" cy="{y-4}" r="3" fill="#F2826F"/>')
    s.append('<path d="M84 88l30-4 6 26-30 6z" fill="#FBF8F0" stroke="#E5DCC8" stroke-width="2"/><path d="M90 96l20-3M92 106l22-3" stroke="#EDE5D2" stroke-width="2"/>')
    s += [_leaf(118, 94, 9, 30), _leaf(66, 90, 8, -40), _leaf(100, 140, 9, 70)]
    return "".join(s)

def noodles():
    rnd = random.Random(7); s = ['<circle cx="100" cy="104" r="92" fill="#000" opacity=".12"/><circle cx="100" cy="100" r="92" fill="#1F2A44"/><circle cx="100" cy="100" r="76" fill="#C8752B"/>']
    for i in range(16):
        y = 48 + i*6.6; s.append(f'<path d="M{40+rnd.uniform(0,10)} {y} q20 -12 40 0 t40 0 t40 0" stroke="#F4D38C" stroke-width="5" fill="none" stroke-linecap="round"/>')
    s.append('<g fill="#7FB241">' + "".join(f'<circle cx="{x}" cy="{y}" r="5"/>' for x, y in [(70, 70), (130, 80), (90, 130), (125, 125), (60, 110)]) + '</g>')
    s.append('<g fill="#E9D7B0">' + "".join(f'<ellipse cx="{x}" cy="{y}" rx="5" ry="3.5"/>' for x, y in [(100, 72), (112, 104), (80, 98), (140, 104), (98, 150)]) + '</g>')
    s.append('<path d="M168 20L96 92M182 30L106 98" stroke="#B88A52" stroke-width="6" stroke-linecap="round"/>')
    return "".join(s)

def banana_bread():
    s = ['<ellipse cx="100" cy="150" rx="86" ry="14" fill="#000" opacity=".12"/>',
         '<path d="M22 70q0-22 22-22h112q22 0 22 22v62q0 16-16 16H38q-16 0-16-16z" fill="#7A4521"/>',
         '<path d="M30 70q4-26 70-26t70 26q-6 14-70 14T30 70z" fill="#A9652E"/>',
         '<path d="M70 50q30-8 60 0" stroke="#E9C46A" stroke-width="10" stroke-linecap="round" fill="none"/>',
         '<path d="M150 84v52M50 84v52" stroke="#5C3317" stroke-width="2"/>',
         '<path d="M160 60q14-30 30-24-6 22-30 24z" fill="#F2D24B" stroke="#C9A626" stroke-width="2"/>']
    return "".join(s)

def dal():
    rnd = random.Random(5); s = ['<circle cx="100" cy="104" r="92" fill="#000" opacity=".12"/><circle cx="100" cy="100" r="92" fill="#2B6E73"/><circle cx="100" cy="100" r="76" fill="#E8A21F"/>']
    for _ in range(60):
        x = rnd.uniform(40, 160); y = rnd.uniform(40, 160)
        if (x-100)**2 + (y-100)**2 < 70**2: s.append(f'<circle cx="{x}" cy="{y}" r="2.2" fill="#F6C55A"/>')
    s.append('<path d="M80 92q20-16 40 0" stroke="#FFF6E5" stroke-width="7" fill="none" stroke-linecap="round"/>')
    s += [_leaf(86, 120, 7, 20, "#4C9A3F"), _leaf(118, 116, 7, -30, "#4C9A3F"), _leaf(104, 70, 7, 80, "#4C9A3F")]
    s.append('<circle cx="134" cy="88" r="4" fill="#B23A1F"/><circle cx="72" cy="80" r="4" fill="#B23A1F"/>')
    return "".join(s)

def shakshuka():
    s = ['<circle cx="100" cy="104" r="92" fill="#000" opacity=".12"/><circle cx="100" cy="100" r="92" fill="#2B2B2B"/><circle cx="100" cy="100" r="80" fill="#C0331C"/>']
    for x, y in [(74, 76), (128, 80), (100, 128)]:
        s.append(f'<ellipse cx="{x}" cy="{y}" rx="22" ry="19" fill="#FBF7EE"/><circle cx="{x+2}" cy="{y+1}" r="9" fill="#F5B21A"/>')
    s += [_leaf(60, 116, 6, 10), _leaf(140, 120, 6, -40), _leaf(104, 60, 6, 60)]
    s.append('<path d="M178 92h20" stroke="#2B2B2B" stroke-width="14" stroke-linecap="round"/>')
    return "".join(s)

def pancakes():
    s = ['<ellipse cx="100" cy="160" rx="80" ry="14" fill="#000" opacity=".12"/>']
    for i in range(5):
        y = 140 - i*16; s.append(f'<ellipse cx="100" cy="{y+6}" rx="70" ry="18" fill="#C98A3D"/><ellipse cx="100" cy="{y}" rx="70" ry="18" fill="#E9B567"/>')
    s.append('<path d="M60 70q40 20 80 0v14q-40 20-80 0z" fill="#8A4B12" opacity=".85"/><rect x="88" y="56" width="24" height="14" rx="3" fill="#FFF4C2"/>')
    s += ['<circle cx="70" cy="58" r="7" fill="#3A4FA3"/><circle cx="132" cy="62" r="7" fill="#3A4FA3"/><circle cx="118" cy="50" r="6" fill="#3A4FA3"/>']
    return "".join(s)

FOODS = {"feta": feta_pasta, "noodles": noodles, "bread": banana_bread, "dal": dal, "shak": shakshuka, "pancakes": pancakes}

def food(name, cls="food"):
    return f'<svg class="{cls}" viewBox="0 0 200 200">{FOODS[name]()}</svg>'
