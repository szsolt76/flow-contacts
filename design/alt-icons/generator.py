import os, subprocess, math
from xml.sax.saxutils import escape

APPS = {
    "phone":    dict(name="FlowPhone",    c=(0x2B,0xB6,0x73), c2=(0x0E,0x8A,0x6A), c3=(0x7E,0xE0,0x9E)),
    "message":  dict(name="FlowMessage",  c=(0x2C,0x8C,0xF4), c2=(0x4B,0x4D,0xE0), c3=(0x8C,0xC8,0xFF)),
    "contacts": dict(name="FlowContacts", c=(0xF2,0x99,0x4A), c2=(0xE0,0x4E,0x5A), c3=(0xFF,0xD0,0x8A)),
}
GLYPH = {
    "phone": ["M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 0.55,0 1,0.45 1,1V20c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.25,1.02l-2.2,2.2z"],
    "message": ["M20,2H4C2.9,2 2,2.9 2,4v18l4,-4h14c1.1,0 2,-0.9 2,-2V4C22,2.9 21.1,2 20,2z"],
    "contacts": ["M12,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4 -4,1.79 -4,4 1.79,4 4,4z",
                 "M12,14c-2.67,0 -8,1.34 -8,4v2h16v-2c0,-2.66 -5.33,-4 -8,-4z"],
}
MSG_LINES = "M7,9.5h10v1.6H7zM7,12.6h7v1.6H7z"
FULL = "M0,0h108v108h-108z"

def hx(c, a=1.0): return "#%02X%02X%02X%02X" % (int(round(a*255)), c[0], c[1], c[2])
def svgc(c): return "#%02X%02X%02X" % c
def mix(a, b, t): return tuple(int(a[i]*(1-t)+b[i]*t) for i in range(3))
WHITE=(255,255,255); BLACK=(0,0,0)

# Rétegleíró: elemek listája. Elem: dict(d=path, fill=None|solid|grad, stroke=..., sw=..., alpha=..., g=bool (glyph-térben))
def solid(c, a=1.0): return ("solid", c, a)
def lin(x1,y1,x2,y2, stops): return ("lin", (x1,y1,x2,y2), stops)          # stops: [(off, color, alpha)]
def rad(cx,cy,r, stops): return ("rad", (cx,cy,r), stops)

GT = "translate(30,30) scale(2)"   # glyph: 24 egység -> 48dp a 108-as vásznon (biztonsági zónán belül)

# ---------------------------------------------------------------- variánsok
def variant(app, v):
    A = APPS[app]; c, c2, c3 = A["c"], A["c2"], A["c3"]
    g = GLYPH[app]
    bg, fg = [], []
    def glyph(fill, **kw):
        for d in g: fg.append(dict(d=d, fill=fill, g=True, **kw))
    def lines(fill, **kw):
        if app == "message": fg.append(dict(d=MSG_LINES, fill=fill, g=True, **kw))
    if v == "klasszikus":
        bg.append(dict(d=FULL, fill=solid(c)))
        glyph(solid(WHITE)); lines(solid(c))
    elif v == "szinatmenet":
        bg.append(dict(d=FULL, fill=lin(0,0,108,108, [(0,c3,1),(0.45,c,1),(1,c2,1)])))
        glyph(solid(WHITE)); lines(solid(c))
    elif v == "sotet":
        bg.append(dict(d=FULL, fill=lin(0,0,0,108, [(0,(0x26,0x27,0x2E),1),(1,(0x0C,0x0C,0x10),1)])))
        bg.append(dict(d=FULL, fill=rad(54,40,60, [(0,c,0.22),(1,c,0)])))
        glyph(lin(0,2,0,22, [(0,c3,1),(1,c,1)])); lines(solid((0x1A,0x1B,0x21)))
    elif v == "vilagos":
        bg.append(dict(d=FULL, fill=lin(0,0,0,108, [(0,WHITE,1),(1,(0xEC,0xEE,0xF3),1)])))
        glyph(None, stroke=lin(0,2,0,22, [(0,c,1),(1,c2,1)]), sw=1.5)
        if app == "message": fg.append(dict(d=MSG_LINES, fill=solid(c), g=True))
    elif v == "uveg":
        bg.append(dict(d=FULL, fill=lin(0,0,108,108, [(0,mix(c,WHITE,0.25),1),(0.55,c,1),(1,mix(c2,(0x6E,0x4A,0xF0),0.4),1)])))
        bg.append(dict(d=FULL, fill=rad(26,22,54, [(0,WHITE,0.42),(1,WHITE,0)])))
        bg.append(dict(d=FULL, fill=rad(92,96,48, [(0,WHITE,0.22),(1,WHITE,0)])))
        # üveglap a jel mögött
        fg.append(dict(d="M38,33h32a9,9 0 0 1 9,9v24a9,9 0 0 1 -9,9h-32a9,9 0 0 1 -9,-9v-24a9,9 0 0 1 9,-9z",
                       fill=lin(0,33,0,75, [(0,WHITE,0.38),(1,WHITE,0.12)]), stroke=lin(0,33,0,75,[(0,WHITE,0.85),(1,WHITE,0.15)]), sw=1.1))
        for d in g: fg.append(dict(d=d, fill=solid(WHITE, 0.96), g=True, gt="translate(40.8,40.8) scale(1.1)"))
        if app == "message": fg.append(dict(d=MSG_LINES, fill=solid(c), g=True, gt="translate(40.8,40.8) scale(1.1)"))
    elif v == "3d":
        bg.append(dict(d=FULL, fill=lin(0,0,0,108, [(0,mix(c,WHITE,0.18),1),(1,c2,1)])))
        bg.append(dict(d="M-10,-10h128v58c-30,10 -98,10 -128,0z", fill=lin(0,-10,0,52, [(0,WHITE,0.28),(1,WHITE,0.02)])))
        for d in g: fg.append(dict(d=d, fill=solid(BLACK, 0.28), g=True, gt="translate(30,33.5) scale(2)"))
        glyph(lin(0,2,0,22, [(0,WHITE,1),(1,(0xDD,0xE6,0xEE),1)])); lines(solid(c))
    elif v == "neon":
        bg.append(dict(d=FULL, fill=lin(0,0,0,108, [(0,(0x12,0x10,0x24),1),(1,(0x06,0x06,0x0E),1)])))
        bg.append(dict(d=FULL, fill=rad(54,54,46, [(0,c,0.25),(1,c,0)])))
        glyph(None, stroke=solid(c, 0.16), sw=3.6)
        glyph(None, stroke=solid(c, 0.35), sw=2.2)
        glyph(None, stroke=solid(mix(c3,WHITE,0.4)), sw=1.0)
        if app == "message":
            fg.append(dict(d=MSG_LINES, fill=solid(mix(c3,WHITE,0.4)), g=True))
    elif v == "flow":
        bg.append(dict(d=FULL, fill=lin(0,0,108,108, [(0,c3,1),(0.5,c,1),(1,c2,1)])))
        for k, (y, a) in enumerate([(62,0.20),(74,0.16),(86,0.12)]):
            bg.append(dict(d=f"M-10,{y}C20,{y-16} 40,{y+16} 60,{y}S100,{y-16} 120,{y}V120H-10Z", fill=solid(WHITE, a)))
        glyph(solid(WHITE)); lines(solid(c))
    return bg, fg

VARIANTS = [("klasszikus","Klasszikus"),("szinatmenet","Színátmenet"),("flow","Flow hullám"),("3d","3D"),
            ("uveg","Üveg"),("sotet","Sötét"),("vilagos","Világos"),("neon","Neon")]

# ---------------------------------------------------------------- SVG
def svg_layer(elems, prefix):
    defs, body = [], []
    for i, e in enumerate(elems):
        attrs = []
        for key, paint in (("fill", e.get("fill")), ("stroke", e.get("stroke"))):
            if paint is None: attrs.append(f'{key}="none"'); continue
            if paint[0] == "solid":
                attrs.append(f'{key}="{svgc(paint[1])}"'); 
                if paint[2] < 1: attrs.append(f'{key}-opacity="{paint[2]:.3f}"')
            else:
                gid = f"{prefix}{i}{key[0]}"
                stops = "".join(f'<stop offset="{o}" stop-color="{svgc(col)}" stop-opacity="{a}"/>' for o, col, a in paint[2])
                if paint[0] == "lin":
                    x1,y1,x2,y2 = paint[1]
                    defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{stops}</linearGradient>')
                else:
                    cx,cy,r = paint[1]
                    defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{cx}" cy="{cy}" r="{r}">{stops}</radialGradient>')
                attrs.append(f'{key}="url(#{gid})"')
        if e.get("stroke") is not None:
            attrs.append(f'stroke-width="{e["sw"]}" stroke-linejoin="round" stroke-linecap="round"')
        path = f'<path d="{e["d"]}" {" ".join(attrs)}/>'
        if e.get("g"): path = f'<g transform="{e.get("gt", GT)}">{path}</g>'
        body.append(path)
    return defs, body

def svg_doc(defs, body, mask=None):
    m = ""
    if mask:
        defs = defs + [f'<clipPath id="clip"><path d="{mask}"/></clipPath>']
        body = [f'<g clip-path="url(#clip)">' + "".join(body) + "</g>"]
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108"><defs>{"".join(defs)}</defs>{"".join(body)}</svg>'

# ---------------------------------------------------------------- Android vector
def av_paint(key, paint):
    attr = "android:fillColor" if key == "fill" else "android:strokeColor"
    if paint[0] == "solid":
        return f' {attr}="{hx(paint[1], paint[2])}"', ""
    items = "".join(f'\n                <item android:offset="{o}" android:color="{hx(col, a)}"/>' for o, col, a in paint[2])
    if paint[0] == "lin":
        x1,y1,x2,y2 = paint[1]
        gr = f'<gradient android:type="linear" android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}">'
    else:
        cx,cy,r = paint[1]
        gr = f'<gradient android:type="radial" android:centerX="{cx}" android:centerY="{cy}" android:gradientRadius="{r}">'
    return "", f'\n        <aapt:attr name="{attr}">\n            {gr}{items}\n            </gradient>\n        </aapt:attr>'

def parse_gt(gt):
    import re
    t = re.findall(r"translate\(([-\d.]+),([-\d.]+)\) scale\(([-\d.]+)\)", gt)[0]
    return t

def av_layer(elems, comment):
    out = []
    for e in elems:
        inline, child = "", ""
        if e.get("fill") is not None:
            a, ch = av_paint("fill", e["fill"]); inline += a; child += ch
        if e.get("stroke") is not None:
            a, ch = av_paint("stroke", e["stroke"]); inline += a; child += ch
            inline += f' android:strokeWidth="{e["sw"]}" android:strokeLineJoin="round" android:strokeLineCap="round"'
        p = f'    <path android:pathData="{e["d"]}"{inline}>{child}\n    </path>' if child else f'    <path android:pathData="{e["d"]}"{inline} />'
        if e.get("g"):
            tx, ty, s = parse_gt(e.get("gt", GT))
            p = f'    <group android:translateX="{tx}" android:translateY="{ty}" android:scaleX="{s}" android:scaleY="{s}">\n    ' + p.replace("\n", "\n    ") + "\n    </group>"
        out.append(p)
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            f'<!-- {comment} -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="108dp" android:height="108dp"\n'
            '    android:viewportWidth="108" android:viewportHeight="108">\n' + "\n".join(out) + "\n</vector>\n")

# ---------------------------------------------------------------- maszkok (előnézethez)
def squircle(n=5.0, s=108, inset=0):
    pts = []
    r = s/2 - inset
    for i in range(0, 361, 3):
        t = math.radians(i); co, si = math.cos(t), math.sin(t)
        x = s/2 + r * (abs(co) ** (2/n)) * (1 if co >= 0 else -1)
        y = s/2 + r * (abs(si) ** (2/n)) * (1 if si >= 0 else -1)
        pts.append(f"{x:.2f},{y:.2f}")
    return "M" + " L".join(pts) + "Z"
MASKS = {"squircle": squircle(), "circle": "M54,0A54,54 0 1 1 53.99,0Z"}

if __name__ == "__main__":
    os.makedirs("out", exist_ok=True)
    for app in APPS:
        for v, label in VARIANTS:
            bg, fg = variant(app, v)
            d = f"out/{app}/{v}"; os.makedirs(d, exist_ok=True)
            open(f"{d}/ic_launcher_background.xml", "w").write(av_layer(bg, f"{APPS[app]['name']} · {label} – háttér"))
            open(f"{d}/ic_launcher_foreground.xml", "w").write(av_layer(fg, f"{APPS[app]['name']} · {label} – előtér"))
            db, bb = svg_layer(bg, "b"); df, bf = svg_layer(fg, "f")
            open(f"{d}/icon.svg", "w").write(svg_doc(db + df, bb + bf))
            open(f"/tmp/{app}_{v}.svg", "w").write(svg_doc(db + df, bb + bf))
            subprocess.run(["rsvg-convert", "-w", "432", "-h", "432", f"/tmp/{app}_{v}.svg", "-o", f"/tmp/{app}_{v}.png"], check=True)
    print("ok")
