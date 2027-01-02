#!/usr/bin/env python3
"""Draws the 70 wallpapers of 0.8.22, 35 for the black page and 35 for the white one, with the tools of walls.py.

Here the part where text changes ink is worked out from the colours, in the order they are painted: bright on the black
page, dark on the white one. Needs shapely. Run it from the repository's folder:
python3 tools/walls_more.py [folder for a preview] [names]
"""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from shapely.geometry import LineString, MultiPolygon, Polygon
from shapely.geometry.polygon import orient
from shapely.ops import unary_union
from walls import Art, TAU, leaf, markup, oval, ribbon, smooth

pi, sin, cos = math.pi, math.sin, math.cos


def light(c):
    v = [int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)] if len(c) == 7 else [int(x * 2, 16) / 255 for x in c[1:]]
    v = [x / 12.92 if x <= .03928 else ((x + .055) / 1.055) ** 2.4 for x in v]
    return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]


class Page(Art):
    """[white] is the page it is drawn for."""
    def __init__(self, w, h, k, white):
        super().__init__(w, h, k); self.white, self.seen, self.hold = white, [], []

    def thin(self, p, closed=True):
        if len(p) < 8: return p
        q = list(LineString(list(p) + ([p[0]] if closed else [])).simplify(.13).coords)
        return q[:-1] if closed else q

    def fill(self, p, colour, alpha=1, edge=None):
        p = self.thin(p); self.marks.append(('P', colour, 'none', 1, alpha, 0, self.d(p)))
        if alpha >= .6 and len(p) > 2:
            s = Polygon(p).buffer(0)
            for c in self.hold: s = s.intersection(c)
            if not s.is_empty: self.seen.append((s, light(colour) > .24))

    def line(self, p, colour, width=1.4, alpha=1): super().line(self.thin(p, False), colour, width, alpha)
    def clip(self, p): super().clip(self.thin(p)); self.hold.append(Polygon(p).buffer(0))
    def end(self): super().end(); self.hold.pop()

    def turned(self):
        """The part of the page that needs the other ink, as one path."""
        out, run, kind = Polygon(), [], None
        def put(out, run, kind):
            u = unary_union(run); return out.union(u) if kind != self.white else out.difference(u)
        for s, bright in self.seen:
            if bright != kind and run: out = put(out, run, kind); run = []
            kind = bright; run.append(s)
        if run: out = put(out, run, kind)
        # Slivers and specks would only make letters flicker.
        out = out.buffer(-.8).buffer(1.6).buffer(-.8).simplify(.35)
        parts = [g for g in getattr(out, 'geoms', [out]) if isinstance(g, Polygon) and g.area > 60]
        path = ''
        for g in parts:
            g = orient(g, 1); path += self.d(list(g.exterior.coords)[:-1])
            for i in g.interiors:
                if Polygon(i).area > 60: path += self.d(list(i.coords)[:-1])
        return path


def at(x, y, s=1.0, turn=0.0, flip=1):
    c, n = cos(turn) * s, sin(turn) * s
    return lambda p: [(x + flip * u * c - v * n, y + flip * u * n + v * c) for u, v in p]


def box(x, y, w, h, r=0):
    """From its upper left corner, with round corners."""
    if not r: return [(x, y), (x + w, y), (x + w, y + h), (x, y + h)]
    return [(cx + r * cos(t), cy + r * sin(t)) for cx, cy, a in ((x + w - r, y + r, -pi / 2), (x + w - r, y + h - r, 0), (x + r, y + h - r, pi / 2), (x + r, y + r, pi)) for t in (a + pi / 2 * i / 7 for i in range(8))]


def arc(x, y, r, a, b, n=40, ry=None): return [(x + r * cos(a + (b - a) * i / n), y + (ry or r) * sin(a + (b - a) * i / n)) for i in range(n + 1)]
def slice_(x, y, r0, r1, a, b, n=40): return arc(x, y, r1, a, b, n) + (arc(x, y, r0, a, b, n)[::-1] if r0 else [(x, y)])
def land(*pts): return smooth([(-620, pts[0][1])] + list(pts) + [(500, pts[-1][1])], False) + [(500, 1040), (-620, 1040)]
def both(half): return half + [(-x, y) for x, y in half[::-1] if x]


def sea(level, high=6, step=34, shift=0):
    return [(-620, 1040)] + [(v, level + high * sin((v + shift) / step) + high * .4 * sin((v + shift) / step * 2.3)) for v in range(-620, 490, 10)] + [(490, 1040)]


def pine(a, x, y, h, c, d=None):
    for i in range(4):
        t = i / 4; w = h * (.13 + .1 * i); top = y - h + h * .2 * i; low = top + h * .36
        a.fill([(x, top), (x + w, low), (x - w, low)], c)
        if d: a.fill([(x, top), (x + w, low), (x + w * .1, low)], d)
    a.fill(box(x - h * .025, y - h * .07, h * .05, h * .09), d or c)


# ---------- the black page ----------

def saturn(a):
    a.stars(21, 34, 900)
    x, y, r, t = 276, 664, 116, -.42; put = at(x, y, 1, t)
    rings = ((262, '#7a5a3c'), (246, '#c99a62'), (212, '#f0cf9a'), (184, '#9a7048'), (172, '#e3b67c'))
    def half(low):
        for o, c in rings:
            a.fill(put(arc(0, 0, o, 0 if low else pi, pi if low else TAU, ry=o * .27) + arc(0, 0, 152, pi if low else TAU, 0 if low else pi, ry=152 * .27)), c)
    half(False); ball = oval(x, y, r, n=90); a.fill(ball, '#f4c987'); a.clip(ball)
    for v, h, c in ((-92, 24, '#e2a765'), (-48, 20, '#ffe0ac'), (-14, 30, '#d9945a'), (34, 22, '#f9d79c'), (70, 40, '#cf8a52')):
        a.fill(put(smooth([(-140, v + 20), (0, v + 38), (140, v + 20), (140, v + 20 + h), (0, v + 38 + h), (-140, v + 20 + h)], n=5)), c)
    a.fill(oval(x, y, r * 1.5, n=80) + [(x + 183, y)] + oval(x - 34, y - 26, r * 1.02, n=80)[::-1], '#a5663c')
    a.end(); half(True)
    a.fill(oval(112, 838, 13), '#d9cbb8'); a.fill(oval(384, 470, 8), '#b98a5c')


def lighthouse(a):
    a.stars(22, 40, 760)
    a.fill([(300, 560), (-640, 330), (-640, 560), (300, 576)], '#3b3210'); a.fill([(300, 562), (-640, 395), (-640, 500), (300, 574)], '#6e5c17')
    a.fill([(300, 562), (620, 500), (620, 610), (300, 576)], '#6e5c17')
    a.fill(sea(872, 5, 40), '#0b2a42'); a.fill(sea(908, 5, 46, 90), '#0a1f33')
    a.fill(smooth([(150, 960), (176, 900), (214, 884), (236, 850), (284, 838), (330, 846), (372, 832), (420, 850), (560, 846), (560, 1060), (150, 1060)]), '#22313d')
    a.fill(smooth([(214, 966), (250, 902), (300, 880), (350, 892), (420, 872), (560, 890), (560, 1060), (214, 1060)]), '#16212b')
    tower = [(272, 602), (328, 602), (346, 852), (254, 852)]; a.fill(tower, '#f3ede1'); a.clip(tower)
    for v in (640, 728, 816): a.fill([(240, v), (360, v - 12), (360, v + 30), (240, v + 42)], '#d8392b')
    a.fill([(310, 590), (360, 590), (360, 860), (322, 860)], '#000', .18); a.end()
    a.fill(box(260, 592, 80, 11, 3), '#2b3a47'); a.fill(box(276, 548, 48, 46), '#ffe27a'); a.fill(box(286, 556, 28, 32, 6), '#fff8d8')
    for v in (276, 292, 308, 324): a.line([(v, 548), (v, 594)], '#2b3a47', 2.6)
    a.fill([(268, 548), (332, 548), (316, 524), (284, 524)], '#d8392b'); a.fill(oval(300, 520, 6), '#d8392b'); a.line([(300, 516), (300, 500)], '#d8392b', 2.4)
    a.fill(box(290, 810, 22, 42, 9), '#2b3a47'); a.fill(box(293, 690, 14, 22, 6), '#2b3a47')


def lantern(a):
    a.stars(23, 26, 820)
    def one(x, y, s, t, glow=1):
        put = at(x, y, s, t); body = put(smooth(both([(0, -74), (40, -70), (58, -44), (56, 10), (44, 58), (0, 62)]), n=7))
        a.fill(body, '#ff8a2a'); a.clip(body)
        a.fill(put(oval(0, 62, 62, 88)), '#ffb13d'); a.fill(put(oval(0, 70, 42, 62)), '#ffd873'); a.fill(put(oval(0, 74, 22, 36)), '#fff3c4')
        for u in (-30, 0, 30): a.line(put(smooth([(u * .7, -76), (u * 1.3, -30), (u, 64)], False)), '#d9601a', 1.6 * s)
        a.end(); a.fill(put(oval(0, 61, 44, 7)), '#8a3a10')
    for x, y, s, t in ((64, 872, .24, .1), (150, 800, .34, -.1), (372, 438, .3, .12), (108, 700, .2, 0), (206, 905, .22, .06), (232, 520, .2, -.08)): one(x, y, s, t)
    one(196, 656, .62, -.1); one(318, 630, 1.25, .08); one(376, 846, .82, -.06)


def city(a):
    a.stars(24, 22, 560); r = random.Random(5)
    a.fill(oval(318, 560, 62), '#f6e7b8'); a.fill(oval(342, 548, 54), '#000')
    def row(base, hs, w0, col, lit, seed):
        r = random.Random(seed); x = -600
        while x < 440:
            w = r.uniform(*w0); rise = max(0, min(1, (x + 60) / 420)); h = r.uniform(*hs) * (.45 + .75 * rise); y = base - h
            a.fill(box(x, y, w, 1040 - y), col); k = r.random()
            if k < .25: a.fill([(x + w * .25, y), (x + w * .5, y - w * .6), (x + w * .75, y)], col)
            elif k < .45: a.line([(x + w / 2, y), (x + w / 2, y - 34)], col, 3)
            elif k < .65: a.fill(box(x + w * .2, y - 12, w * .6, 13), col)
            n = int((w - 8) // 11)
            for j in range(int((1040 - y - 16) // 17)):
                for i in range(n):
                    if r.random() < lit and x + w > -400 and y + 12 + j * 17 < 965: a.fill(box(x + (w - n * 11 + 5) / 2 + i * 11, y + 12 + j * 17, 6, 9), r.choice(('#ffd36b', '#ffe9ae', '#ff9f4a', '#8fd0ff')))
            x += w + r.choice((0, 0, 5))
    row(940, (150, 330), (38, 70), '#1a2440', .34, 3); row(965, (80, 200), (46, 84), '#0e1529', .3, 8)


def owl(a):
    a.stars(25, 24, 860); a.fill(oval(322, 630, 205, n=90), '#1d2b4a')
    put = at(306, 660)
    a.fill(put(smooth(both([(0, -150), (46, -140), (92, -172), (98, -96), (116, -20), (112, 76), (72, 148), (0, 170)]))), '#8a5a34')
    a.fill(put(smooth(both([(0, -20), (56, -8), (74, 50), (56, 120), (0, 148)]))), '#e8c795')
    for j in range(6):
        for i in range(-3 + j % 2, 4):
            u = i * 21 - (j % 2) * 10.5; v = 8 + j * 21
            if abs(u) < 62 - abs(v - 60) * .3: a.fill(put(arc(u, v, 9, 0, pi, 10)), '#b47b45')
    for s in (1, -1):
        w = at(306, 660, 1, 0, s)
        a.fill(w(smooth([(84, -74), (128, -6), (134, 84), (96, 158), (78, 96), (66, 10)])), '#5f3a1f')
        for i in range(4): a.line(w(smooth([(84 + i * 6, -10 + i * 30), (104 + i * 4, 10 + i * 30), (122 - i * 3, -4 + i * 30)], False)), '#8a5a34', 3)
        a.fill(w(smooth([(0, -118), (52, -140), (94, -96), (78, -40), (34, -26), (0, -62)])), '#f2dcb4')
        a.fill(w(oval(44, -84, 36)), '#ffb020'); a.fill(w(oval(44, -84, 23)), '#15100a'); a.fill(w(oval(50, -92, 7.5)), '#fff')
        for i in range(3): a.fill(w(oval(26 + i * 15, 172, 8, 14)), '#f0a030')
    a.fill(put([(0, -40), (13, -70), (0, -82), (-13, -70)]), '#f0a030')
    a.fill(ribbon(smooth([(40, 812), (160, 836), (300, 840), (430, 818), (560, 800)], False), lambda t: 15 + 16 * t), '#4a2e1b')
    for x, y, t in ((96, 826, -2.3), (150, 838, .9), (74, 820, 2.2), (196, 838, -1.2)): a.fill(leaf(x, y, 46, 19, t, .3), '#2f7a4d'); 


def volcano(a):
    a.stars(26, 20, 520); r = random.Random(4)
    for x, y, q in ((300, 560, 46), (340, 520, 56), (286, 496, 50), (352, 446, 66), (404, 486, 60), (318, 430, 40), (420, 400, 60)): a.fill(oval(x, y, q), '#3a2c3e')
    for x, y, q in ((318, 548, 30), (356, 500, 38), (306, 486, 32), (376, 440, 44)): a.fill(oval(x, y, q), '#59425a')
    for i in range(13):
        u = (i - 6) * .13; n = 120 + r.uniform(-20, 60); pts = [(304 + sin(u) * n * t * 1.5, 640 - n * 1.5 * t + 110 * t * t * (1 + abs(u) * 2)) for t in (j / 12 for j in range(13))]
        a.line(pts, ('#ff6a1f', '#ffb03a', '#ffe07a')[i % 3], 4 if i % 2 else 2.6); a.fill(oval(*pts[-1], 4.5), '#ffb03a')
    cone = smooth([(-620, 1000), (-200, 968), (40, 926), (160, 838), (232, 720), (268, 640)], False) + smooth([(340, 640), (376, 722), (440, 830), (560, 900)], False) + [(560, 1040), (-620, 1040)]
    a.fill(cone, '#3d2433'); a.clip(cone); a.fill([(310, 630), (600, 630), (600, 1040), (360, 1040), (344, 860), (300, 760)], '#2a1826')
    for pts, w in (([(300, 640), (290, 700), (306, 760), (270, 830), (284, 900), (236, 980), (240, 1040)], 26), ([(322, 640), (338, 716), (326, 780), (360, 850), (352, 930), (392, 1040)], 20), ([(284, 640), (262, 700), (232, 760), (214, 830), (170, 900)], 12)):
        m = smooth(pts, False); a.fill(ribbon(m, lambda t: w * (.6 + .7 * t)), '#ff5a1c'); a.fill(ribbon(m, lambda t: w * .45 * (.6 + .7 * t)), '#ffc04a')
    a.end(); a.fill(oval(304, 640, 38, 9), '#ffc04a'); a.fill(oval(304, 641, 26, 5), '#fff0b0')


def tent(a):
    a.stars(27, 60, 800)
    a.fill(land((-300, 800), (-80, 850), (80, 790), (200, 830), (320, 760), (420, 790)), '#101f2e')
    for x, y, h in ((-20, 890, 120), (24, 880, 90), (72, 886, 150), (118, 880, 104), (396, 880, 300), (352, 876, 190), (424, 890, 220), (-90, 894, 140), (-160, 890, 110), (-250, 890, 160), (-340, 890, 120), (-430, 890, 150)): pine(a, x, y, h, '#12382f', '#0c2822')
    a.fill(land((-200, 888), (60, 880), (240, 872), (420, 880)), '#0a1a16')
    a.fill([(238, 700), (352, 880), (404, 866), (262, 694)], '#b8491c'); a.fill([(238, 700), (120, 886), (352, 886)], '#ff9b3c')
    a.fill([(238, 712), (150, 886), (322, 886)], '#ffc35c'); a.fill([(238, 740), (196, 886), (280, 886)], '#fff0b8')
    a.fill(smooth([(238, 740), (226, 800), (196, 886), (180, 886), (206, 820)]), '#e8742a'); a.fill(smooth([(238, 740), (250, 800), (280, 886), (296, 886), (270, 820)]), '#e8742a')
    a.line([(238, 704), (230, 686)], '#7a3415', 4); a.line([(238, 704), (246, 686)], '#7a3415', 4)
    a.line([(150, 838), (88, 896)], '#7a5a3c', 1.4)
    for i in (-1, 1): a.fill(at(100, 926, 1, i * .2)(box(-22, -3, 44, 8, 3)), '#5b3a20')
    for s, c in ((1, '#ff6a1f'), (.68, '#ffb03a'), (.36, '#fff0b0')): a.fill(at(100, 924, s)(smooth([(0, -64), (10, -38), (20, -44), (24, -12), (12, 0), (-12, 0), (-24, -14), (-16, -36), (-8, -30)])), c)


def rocket(a):
    a.stars(28, 46, 700); put = at(318, 590, 1, .3)
    for s, c in ((1.25, '#ff5a1c'), (.95, '#ffa02e'), (.6, '#ffe48a')): a.fill(at(282, 708, s, .3)(smooth([(-22, -6), (22, -6), (30, 40), (14, 90), (0, 150), (-14, 90), (-30, 40)])), c)
    r = random.Random(2)
    for lay, col in ((0, '#3a4458'), (1, '#6b7890'), (2, '#aab6ca')):
        for i in range(26 - lay * 3): 
            x = -600 + i * (44 + lay * 6); rise = max(0, 1 - abs(x - 238) / 190); q = r.uniform(30, 48) + 24 * rise - lay * 5
            a.fill(oval(x, 956 + lay * 20 - 74 * rise, q, n=26), col)
    a.fill(put(smooth([(-38, 52), (-84, 96), (-84, 146), (-34, 116)], n=6)), '#c92f2a'); a.fill(put(smooth([(38, 52), (84, 96), (84, 146), (34, 116)], n=6)), '#94201f')
    hull = put(smooth(both([(0, -170), (26, -128), (46, -66), (48, 20), (32, 118)]), n=8)); a.fill(hull, '#f1f3f7'); a.clip(hull)
    a.fill(put([(14, -180), (70, -180), (70, 130), (20, 130), (26, 0)]), '#c5ccd9'); a.fill(put(box(-60, -180, 120, 70)), '#e0362f'); a.fill(put([(14, -180), (70, -180), (70, -110), (21, -110)]), '#a82523')
    a.fill(put(box(-60, 84, 120, 14)), '#e0362f'); a.end()
    a.fill(put(oval(0, -48, 25)), '#2c3a52'); a.fill(put(oval(0, -48, 18)), '#58b4f0'); a.fill(put(oval(-6, -54, 6)), '#d8f0ff'); a.fill(put(oval(0, 18, 14)), '#2c3a52'); a.fill(put(oval(0, 18, 9)), '#58b4f0')
    a.fill(put(box(-24, 116, 48, 14, 3)), '#3a4458'); a.fill(put(smooth([(-6, 40), (6, 40), (7, 120), (0, 146), (-7, 120)], n=5)), '#c92f2a')


def astronaut(a):
    a.stars(29, 40, 900); put = at(306, 690)
    a.fill(smooth([(96, 1060), (116, 940), (180, 872), (306, 850), (440, 872), (500, 940), (520, 1060)]), '#d5dbe6'); a.fill(smooth([(330, 1060), (350, 900), (440, 876), (500, 940), (520, 1060)]), '#aeb8c9')
    a.fill(put(oval(0, 0, 176, 168, n=90)), '#eef1f6'); a.fill(put(oval(0, 0, 176, 168, n=90) + [(176, 0)] + oval(-26, -18, 166, 156, n=90)[::-1]), '#b9c3d4')
    for s in (1, -1): a.fill(at(306, 690, 1, 0, s)(box(158, -42, 30, 84, 10)), '#e0702a')
    a.fill(put(box(-132, -104, 264, 206, 92)), '#2a3346'); v = put(box(-120, -93, 240, 184, 82)); a.fill(v, '#1b2f63'); a.clip(v)
    a.fill(put(oval(54, 92, 150)), '#2f7fd1'); a.fill(put(smooth([(-20, 20), (40, -30), (70, -10), (62, 30), (20, 50), (-10, 92), (-40, 60)])), '#3fae6a'); a.fill(put(smooth([(80, 30), (120, 10), (150, 60), (110, 92), (82, 70)])), '#3fae6a')
    a.fill(put(smooth([(-60, 78), (0, 64), (60, 74), (120, 50), (140, 70), (60, 92), (-20, 86)])), '#f1f6fb')
    r = random.Random(3)
    for _ in range(16): a.fill(put(oval(r.uniform(-110, 110), r.uniform(-90, -20), r.choice((1, 1.6)), n=8)), '#fff')
    a.end(); a.line(put(arc(0, 0, 108, pi * 1.02, pi * 1.33, ry=78)), '#dff0ff', 9); a.line(put(arc(0, 0, 108, pi * 1.38, pi * 1.43, ry=78)), '#dff0ff', 9)
    a.fill(box(206, 842, 200, 26, 13), '#8d99ae'); a.fill(box(196, 920, 66, 40, 6), '#1f4fa8'); a.fill(box(330, 926, 20, 20, 10), '#e0362f'); a.fill(box(358, 926, 20, 20, 10), '#ffb03a')


def fireworks(a):
    def burst(x, y, r, n, cs, seed):
        g = random.Random(seed)
        for j, (k, c) in enumerate(((1, cs[0]), (.72, cs[1]), (.42, cs[2]))):
            for i in range(n):
                t = TAU * (i + j * .5) / n; d = r * k * g.uniform(.93, 1.04); ex, ey = x + d * cos(t), y + d * sin(t) + r * .1 * k
                a.fill(ribbon([(x + (ex - x) * (.3 + .7 * u), y + (ey - y) * (.3 + .7 * u) - r * .06 * sin(pi * u)) for u in (q / 5 for q in range(6))], lambda u: .6 + r * .024 * u * u), c)
                a.fill(oval(ex, ey, r * .024 + .6, n=10), c)
    burst(296, 604, 172, 30, ('#ff4f7b', '#ff9a3c', '#ffe48a'), 1); burst(384, 838, 106, 24, ('#3fa8ff', '#7fe0ff', '#ffffff'), 2); burst(120, 806, 74, 20, ('#4ade80', '#b6f26a', '#fff3b0'), 3)
    for x, y, h in ((296, 790, 170), (120, 890, 80), (384, 946, 60)): a.line(smooth([(x - 10, y + h), (x - 6, y + h / 2), (x, y)], False), '#6b5a3c', 1.8)
    r = random.Random(8)
    for _ in range(40): a.fill(oval(r.uniform(40, 410), r.uniform(440, 940), r.choice((1, 1.6)), n=8), r.choice(('#ffb03a', '#ff7a9a', '#7fe0ff')))


def lotus(a):
    a.fill(oval(300, 866, 250, 42), '#0f3a33'); a.fill(oval(300, 860, 226, 32), '#17604c')
    for x, y, r in ((62, 912, 70), (20, 842, 46)): a.fill([(x + (px - x), y + (py - y) * .3) for px, py in slice_(x, y, 0, r, -.5, TAU - .9)], '#14503f')
    for w in (290, 340): a.line(oval(300, 884, w, w * .16, n=90), '#123a46', 1.5)
    def petal(t, long, wide, c, d, y=812):
        put = at(302, y, 1, t); a.fill(put(smooth(both([(0, 0), (wide * .7, -long * .25), (wide, -long * .58), (wide * .4, -long * .88), (0, -long)]), n=6)), c); a.fill(put(smooth([(0, -4), (wide * .5, -long * .4), (0, -long * .92), (-wide * .5, -long * .4)], n=6)), d)
    for t in (-1.28, 1.28): petal(t, 196, 42, '#b83a78', '#cc5590', 826)
    for t in (-.96, .96): petal(t, 222, 48, '#cf4c8c', '#e06ba3', 826)
    for t in (-.58, .58, -.2, .2): petal(t, 246, 52, '#dd639d', '#ec86b5')
    for t in (-.78, .78): petal(t, 196, 48, '#ec86b5', '#f5a8cb', 826)
    for t in (-.4, .4): petal(t, 206, 50, '#f29cc2', '#fac0d9', 828)
    petal(0, 206, 52, '#f9bdd7', '#ffdcea', 830)
    for t in (-.9, .9): petal(t, 116, 36, '#fac0d9', '#ffe1ee', 838)
    for t in (-.34, .34): petal(t, 106, 36, '#ffdcea', '#fff1f7', 842)


def feather(a):
    m = smooth([(150, 980), (196, 880), (240, 770), (282, 640), (306, 520)], False); r = random.Random(5); n = len(m)
    for i in range(6, n - 1, 1):
        t = i / n; x, y = m[i]; d = math.atan2(m[i + 1][1] - y, m[i + 1][0] - x)
        for s in (1, -1):
            long = 42 + 120 * sin(pi * min(1, t * .9)) ** 1.1 * (.9 + .2 * r.random())
            a.fill(leaf(x, y, long, 7.5, d + s * (1.02 - .45 * t), -s * .5), ('#0f7a5a', '#17a673', '#2cc98a', '#0c5f6b')[(i + (s > 0)) % 4])
    a.fill(ribbon(m, lambda t: 6 - 4 * t), '#d9c58a')
    put = at(310, 560, 1, .2)
    for rx, ry, oy, c in ((104, 124, 0, '#0c8f74'), (90, 106, 4, '#c9a53a'), (78, 92, 8, '#1fb58a'), (62, 72, 14, '#1289c9')): a.fill(put(oval(0, oy, rx, ry, n=70)), c)
    a.fill(put(smooth([(0, 62), (40, 44), (46, 6), (26, -22), (0, -6), (-26, -22), (-46, 6), (-40, 44)])), '#1a2a86'); a.fill(put(oval(0, 26, 20, 18)), '#0b1440')


def vinyl(a):
    x, y = 330, 680
    a.fill(oval(x, y, 236, n=120), '#1d1d21'); a.line(oval(x, y, 235, n=120) + [(x + 235, y)], '#3a3a42', 2)
    for r in range(104, 230, 9): a.line(oval(x, y, r, n=90) + [(x + r, y)], '#2c2c33' if r % 27 else '#47474f', 1.3)
    for t in (-2.5, .64):
        for w, c in ((.2, '#2c2c34'), (.11, '#3e3e48'), (.045, '#5c5c68')): a.fill(slice_(x, y, 92, 228, t - w, t + w, 12), c)
    a.fill(oval(x, y, 88, n=80), '#ff5a3c'); a.fill(slice_(x, y, 0, 88, 0, pi), '#f5b642'); a.fill(slice_(x, y, 0, 60, 0, pi), '#ff8a3c'); a.fill(slice_(x, y, 0, 34, 0, pi), '#ff5a3c')
    a.fill(oval(x, y, 9), '#000')
    a.line(smooth([(404, 470), (396, 560), (350, 620), (262, 668), (226, 690)], False), '#c9ced8', 7); a.fill(at(222, 692, 1, -.5)(box(-22, -9, 40, 18, 4)), '#eef1f6'); a.fill(oval(405, 468, 26), '#8d95a5'); a.fill(oval(405, 468, 15), '#d7dbe4')


def orbits(a):
    a.stars(30, 30, 900); x, y = 430, 980
    for r in (150, 215, 290, 372, 462, 556): a.line(arc(x, y, r, -pi, -pi / 2 + .1, 60), '#39404f', 1.3)
    for r, c in ((112, '#ff8a1f'), (96, '#ffb33c'), (78, '#ffd970')): a.fill(oval(x, y, r, n=70), c)
    def ball(r, t, q, c, d):
        px, py = x + r * cos(t), y + r * sin(t); b = oval(px, py, q, n=44); a.fill(b, c); a.clip(b); a.fill(oval(px, py, q * 1.6) + [(px + q * 1.6, py)] + oval(px + q * .3, py + q * .3, q, n=40)[::-1], d); a.end(); return px, py
    ball(150, -2.5, 9, '#c9b8a5', '#9a8b7a'); ball(215, -1.9, 15, '#f0c07a', '#c48f4c')
    px, py = ball(290, -2.75, 18, '#3f9be8', '#2568ad'); a.fill(oval(px - 26, py - 16, 4), '#d8dbe2')
    ball(372, -2.1, 13, '#e0603a', '#a83e22')
    px, py = x + 462 * cos(-2.62), y + 462 * sin(-2.62); b = oval(px, py, 42, n=60); a.fill(b, '#e8b98a'); a.clip(b)
    for v, c in ((-26, '#c98a5c'), (-4, '#f7dcb8'), (14, '#b87448')): a.fill(box(px - 50, py + v, 100, 11), c)
    a.fill(oval(px + 14, py + 20, 9, 5), '#d8502c'); a.end()
    px, py = x + 556 * cos(-1.86), y + 556 * sin(-1.86); put = at(px, py, 1, -.4)
    a.fill(put(arc(0, 0, 58, pi, TAU, ry=15) + arc(0, 0, 40, TAU, pi, ry=9)), '#a8845a'); a.fill(oval(px, py, 30, n=50), '#f0d9a0'); a.fill(put(arc(0, 0, 58, 0, pi, ry=15) + arc(0, 0, 40, pi, 0, ry=9)), '#d9b988')


def dandelion(a):
    x, y = 300, 620
    a.fill(ribbon(smooth([(x, y), (292, 760), (266, 880), (250, 1020)], False), lambda t: 6 + 3 * t), '#4f8a4a')
    def seed(x, y, t, s, c='#eef2f7'):
        put = at(x, y, s, t); a.line(put([(0, 0), (0, -58)]), '#aab4c2', 1.3 * s); a.fill(put(oval(0, 2, 2.6, 7)), '#9a6a3c')
        for i in range(9): u = -pi / 2 + (i - 4) * .3; a.line(put([(0, -58), (34 * cos(u), -58 + 34 * sin(u))]), c, 1.2 * s); a.fill(put(oval(34 * cos(u), -58 + 34 * sin(u), 2, n=8)), c)
    for k, n, s in ((18, 9, .9), (14, 15, 1.15), (12, 22, 1.42)):
        for i in range(n):
            t = TAU * i / n + k
            if not (n == 22 and -1.75 < math.atan2(-cos(t), sin(t)) + 0 < -.95): seed(x + k * sin(t), y - k * cos(t), t, s, '#dfe6ee' if s < 1.2 else '#ffffff')
    a.fill(oval(x, y, 20), '#7a5a34'); a.fill(oval(x - 3, y - 3, 13), '#a37b48')
    for px, py, t, s in ((182, 792, -.9, .62), (110, 708, -.6, .5), (372, 414, .5, .7), (84, 872, -1.1, .55), (196, 886, -.5, .42), (236, 436, -.2, .5)): seed(px, py, t, s)


def mushroom(a):
    a.stars(31, 12, 560); r = random.Random(3)
    a.fill(land((-300, 940), (40, 926), (240, 900), (420, 910)), '#0d2a22')
    def one(x, y, s, lean, c, seed):
        g = random.Random(seed); foot = smooth([(x, y), (x + lean * .4, y + 90 * s), (x + lean, 1000)], False)
        a.fill(ribbon(foot, lambda t: (26 + 26 * t * t) * s), '#d9f5e6'); a.fill(ribbon([(px + 6 * s, py) for px, py in foot], lambda t: (9 + 10 * t) * s), '#a9dcc6')
        put = at(x, y, s, lean * -.002); a.fill(put(oval(0, 2, 108, 24)), c[3])
        for i in range(-7, 8): a.line(put([(i * 4, 4), (i * 14.4, 2 + 21 * math.sqrt(max(0, 1 - (i / 7.5) ** 2)))]), c[0], 1.5 * s)
        cap = put(smooth([(-112, 4), (-104, -50), (-58, -104), (0, -122), (58, -104), (104, -50), (112, 4), (60, -12), (0, -16), (-60, -12)])); a.fill(cap, c[1]); a.clip(cap)
        a.fill(put(smooth([(30, -130), (110, -60), (120, 10), (70, -10), (72, -60)])), c[0]); 
        for u, v, q in ((-50, -66, 15), (-4, -92, 11), (26, -50, 18), (-78, -26, 10), (70, -34, 11), (-24, -34, 9), (58, -82, 9)): a.fill(put(oval(u, v, q, q * .8)), c[2])
        a.end()
    one(146, 812, .44, -12, ('#0f8f9a', '#22c3c9', '#d4fffb', '#8fe9e6'), 1); one(384, 742, .74, 20, ('#6a3fd1', '#9468f0', '#e9dcff', '#cbb2ff'), 2); one(270, 656, 1.12, -14, ('#0f8f9a', '#2bd0d0', '#dcfffb', '#9aeeea'), 3)
    for x, h, t in ((60, 60, -.3), (80, 84, .1), (200, 50, .3), (330, 70, -.2), (396, 90, .25), (108, 46, .5)): a.fill(leaf(x, 950, h, 13, -pi / 2 + t, t), '#1f6b4a')
    for _ in range(22): a.fill(oval(r.uniform(60, 405), r.uniform(440, 880), r.choice((1.4, 2, 2.8)), n=10), '#9ff5e6')


def turtle(a):
    for x, y, q in ((96, 610, 9), (112, 574, 6), (88, 548, 4), (182, 876, 8), (204, 848, 5), (388, 470, 7), (372, 444, 4)): a.line(oval(x, y, q, n=24) + [(x + q, y)], '#3aa6c9', 1.6)
    put = at(300, 690, 1.06, -2.25)
    for s in (1, -1):
        w = lambda p, s=s: put([(x, y * s) for x, y in p])
        a.fill(w(smooth([(64, 62), (104, 130), (92, 204), (58, 234), (44, 190), (34, 130), (20, 84)])), '#2f9a72'); a.fill(w(smooth([(-84, 62), (-118, 104), (-156, 124), (-150, 90), (-118, 44)])), '#2f9a72')
        for u, v, q in ((70, 110, 11), (78, 146, 12), (70, 180, 10), (54, 206, 7), (-112, 84, 9), (-134, 102, 6)): a.fill(w(oval(u, v, q, q * .8)), '#7fd6a4')
    a.fill(put(smooth([(100, -24), (150, -34), (186, -20), (194, 0), (186, 20), (150, 34), (100, 24)])), '#2f9a72')
    for u, v, q in ((136, -12, 9), (136, 12, 9), (158, 0, 9), (120, 0, 7)): a.fill(put(oval(u, v, q, q * .8)), '#7fd6a4')
    for s in (1, -1): a.fill(put(oval(172, 19 * s, 5)), '#08120f')
    a.fill(put([(-128, 0), (-150, -10), (-166, 0), (-150, 10)]), '#2f9a72')
    shell = put(smooth([(118, 0), (100, 62), (40, 98), (-40, 94), (-104, 54), (-134, 0), (-104, -54), (-40, -94), (40, -98), (100, -62)])); a.fill(shell, '#8a5a2c'); 
    inner = put(smooth([(u * .88 - 1, v * .86) for u, v in ((118, 0), (100, 62), (40, 98), (-40, 94), (-104, 54), (-134, 0), (-104, -54), (-40, -94), (40, -98), (100, -62))])); a.fill(inner, '#3d2410'); a.clip(inner)
    hexa = lambda u, v, q, k=1: [(u + q * cos(TAU * i / 6), v + q * k * sin(TAU * i / 6)) for i in range(6)]
    for u in (-92, -32, 28, 88): a.fill(put(hexa(u, 0, 33, 1)), '#d99a4a'); a.fill(put(hexa(u, 0, 18, 1)), '#f0bf72')
    for s in (1, -1):
        for u in (-62, -2, 58, -122, 118): a.fill(put(hexa(u, 60 * s, 33, 1.05)), '#c08038'); a.fill(put(hexa(u, 56 * s, 16, 1)), '#dba55a')
    a.end()


def manta(a):
    for i, (x, y, q) in enumerate(((120, 470, 3), (90, 560, 2), (240, 440, 2.4), (60, 760, 3), (130, 880, 2), (386, 900, 3), (348, 930, 2), (200, 920, 2.6))): a.fill(oval(x, y, q, n=12), '#2b6f94')
    put = at(300, 640, 1.06, .5)
    a.line(put(smooth([(0, 110), (8, 180), (-10, 250), (6, 330)], False)), '#3d6f9c', 4.5)
    for s in (1, -1):
        w = at(300, 640, 1.06, .5, s); a.fill(w(smooth([(14, -84), (30, -128), (44, -122), (40, -78)])), '#5b93c2')
        a.fill(w(smooth([(0, -92), (48, -84), (110, -66), (190, -4), (246, 78), (190, 54), (126, 52), (74, 84), (34, 118), (0, 122)])), ('#2f6a9c', '#24547f')[s > 0])
        a.fill(w(smooth([(0, -60), (52, -50), (104, -20), (140, 22), (88, 26), (48, 62), (0, 84)])), ('#4f8fc4', '#3f7cb0')[s > 0])
        for i in range(4): a.line(w(smooth([(20 + i * 2, -18 + i * 15), (36, -14 + i * 15), (50 - i * 2, -20 + i * 15)], False)), '#17395a', 3)
        for u, v, q in ((88, -14, 6), (110, 12, 4), (74, 14, 4.5), (66, -30, 3.5), (150, 22, 4), (172, 36, 3)): a.fill(w(oval(u, v, q)), '#d6ecfb')
        a.fill(w(oval(48, -84, 5)), '#08131f')


def angler(a):
    r = random.Random(9)
    for _ in range(26): a.fill(oval(r.uniform(20, 400), r.uniform(430, 940), r.choice((1, 1.6, 2.2)), n=8), '#1d5a78')
    for q, c in ((86, '#0d2a2c'), (60, '#17494a'), (38, '#2a8079')): a.fill(oval(126, 560, q), c)
    a.line(smooth([(300, 606), (270, 510), (196, 486), (134, 540)], False), '#3c5578', 6); a.fill(oval(126, 560, 21), '#8ff5dc'); a.fill(oval(122, 555, 11), '#f2fffb')
    a.fill(smooth([(440, 560), (520, 500), (560, 700), (520, 900), (440, 820)]), '#22344f')
    body = smooth([(150, 640), (200, 606), (290, 586), (400, 600), (500, 660), (510, 760), (430, 850), (310, 880), (210, 850), (168, 800), (226, 742)]); a.fill(body, '#2c4568'); a.clip(body)
    a.fill(smooth([(300, 900), (380, 830), (420, 740), (400, 640), (540, 600), (560, 900)]), '#22365a')
    for u, v, q in ((330, 630, 8), (372, 654, 11), (348, 690, 6), (300, 618, 5), (396, 700, 8)): a.fill(oval(u, v, q), '#3d5c86')
    a.end(); mouth = smooth([(152, 644), (232, 694), (300, 742), (262, 800), (176, 806), (196, 742)]); a.fill(mouth, '#0a0f1c')
    for x, y, h, t in ((170, 656, 34, .1), (194, 670, 44, .05), (220, 686, 36, 0), (246, 702, 42, -.1), (270, 720, 30, -.2)): a.fill(at(x, y, 1, t)([(-7, 0), (7, 0), (0, h)]), '#eef6f4')
    for x, y, h, t in ((186, 806, 42, .15), (210, 810, 50, .05), (236, 806, 42, 0), (260, 796, 34, -.1)): a.fill(at(x, y, 1, t)([(-7, 0), (7, 0), (0, -h)]), '#eef6f4')
    a.fill(oval(286, 660, 25), '#dff7f0'); a.fill(oval(280, 657, 11), '#0a0f1c'); a.fill(oval(276, 652, 4), '#fff')
    a.fill(smooth([(352, 760), (420, 742), (452, 790), (408, 826), (360, 802)]), '#3d5c86')
    for i in range(4): a.line([(364 + i * 4, 768 + i * 10), (424 - i * 2, 760 + i * 18)], '#22365a', 2)


def kiwi(a):
    x, y = 340, 692; r = random.Random(2)
    edge = lambda q: [(x + (q + 2.4 * sin(t * 9) + 1.6 * sin(t * 17)) * cos(t), y + (q + 2.4 * sin(t * 9)) * .96 * sin(t)) for t in (TAU * i / 120 for i in range(120))]
    a.fill(edge(206), '#7a5226'); a.fill(edge(195), '#b5d94c'); a.fill(edge(184), '#7cc135')
    for i in range(44): t = TAU * i / 44; a.fill(leaf(x + 62 * cos(t), y + 60 * sin(t), 108 + 12 * (i % 2), 9, t), ('#95d145', '#6bb02c')[i % 2])
    for i in range(34):
        t = TAU * i / 34 + .05; d = 92 + 18 * (i % 3) + r.uniform(-5, 5); a.fill(at(x + d * cos(t), y + d * .96 * sin(t), 1, t)(smooth([(-9, 0), (2, -5), (10, 0), (2, 5)], n=5)), '#1c1a12')
    a.fill([(x + (58 + 10 * sin(t * 12)) * cos(t), y + (52 + 9 * sin(t * 12)) * sin(t)) for t in (TAU * i / 90 for i in range(90))], '#f1f3c0')


def melon(a):
    put = at(322, 610, 1, .34); R = 268; f, t = pi * .2, pi * .8
    for q, c in ((R, '#1c6b38'), (R - 14, '#3fa553'), (R - 24, '#e8f5c8'), (R - 36, '#ff4f5e')): a.fill(put(slice_(0, -60, 0, q, f, t)), c)
    a.clip(put(slice_(0, -60, 0, R - 36, f, t))); a.fill(put(slice_(0, -60, 0, 150, f, t)), '#ff6673'); a.fill(put(slice_(0, -60, 0, 84, f, t)), '#ff808a'); a.end()
    for d, n in ((206, 7), (164, 6), (120, 4), (78, 2)):
        for i in range(n): u = f + (t - f) * (i + .5) / n; a.fill(at(*put([(d * cos(u), -60 + d * sin(u))])[0], 1, .34 + u - pi / 2)(smooth([(0, -11), (6, 2), (0, 9), (-6, 2)], n=5)), '#1a1214')
    a.fill(put(oval(22, -60, 17)), '#000')
    for x, y, t in ((118, 560, .5), (92, 690, -.3), (150, 470, 1.1)): a.fill(at(x, y, 1, t)(smooth([(0, -11), (6, 2), (0, 9), (-6, 2)], n=5)), '#4a3a3e')
    for x, y, q in ((176, 520, 8), (130, 624, 6), (76, 760, 5)): a.fill(oval(x, y, q, q * 1.2), '#ff6673')


def crystal(a):
    a.stars(33, 14, 620)
    def one(x, y, w, h, t, c):
        put = at(x, y, 1, t); a.fill(put([(-w, 0), (-w, -h), (-w * .1, -h - w * 1.3), (-w * .25, -h + w * .3), (-w * .3, 0)]), c[1]); a.fill(put([(-w * .3, 0), (-w * .25, -h + w * .3), (w * .45, -h + w * .1), (w * .5, 0)]), c[0]); a.fill(put([(w * .5, 0), (w * .45, -h + w * .1), (w, -h - w * .2), (w, 0)]), c[2])
        a.fill(put([(-w * .25, -h + w * .3), (-w * .1, -h - w * 1.3), (w * .45, -h + w * .1)]), c[3]); a.fill(put([(w * .45, -h + w * .1), (-w * .1, -h - w * 1.3), (w, -h - w * .2)]), c[1])
        a.fill(put([(-w * .82, -h * .1), (-w * .82, -h * .92), (-w * .66, -h * .86), (-w * .66, -h * .22)]), c[3])
    V = ('#8f5cf0', '#b795ff', '#5a2fb8', '#e2d2ff'); B = ('#3f8ff0', '#8cc4ff', '#1f58ad', '#d9efff'); P = ('#e0509b', '#ff94c8', '#a02a68', '#ffd9ec')
    one(212, 900, 24, 120, -.72, B); one(420, 900, 30, 210, .5, B); one(246, 900, 32, 210, -.38, P); one(376, 900, 40, 290, .2, P); one(306, 910, 52, 330, -.06, V); one(196, 920, 20, 70, -1.0, V); one(262, 926, 26, 110, -.24, B); one(352, 930, 30, 130, .22, V); one(418, 930, 24, 90, .5, P)
    a.fill([(110, 1040), (130, 930), (180, 892), (236, 912), (290, 886), (350, 906), (410, 880), (560, 900), (560, 1040)], '#2a2638'); a.fill([(160, 1040), (196, 950), (262, 930), (330, 950), (400, 924), (560, 940), (560, 1040)], '#1d1a29')


def fan(a):
    x, y, R = 352, 880, 372; f, t = pi * 1.01, pi * 1.66
    a.fill(slice_(x, y, 128, R, f, t), '#b8242a'); a.clip(slice_(x, y, 128, R, f, t))
    a.fill(oval(x - 170, y - 236, 78, n=60), '#ffd98a')
    for j, col in enumerate(('#14305c', '#1a4277', '#1f4f8f', '#2f68ab', '#3a7cc4', '#5a98d8')):
        d = 262 - j * 25; n = 8; R1 = d * (t - f) / n / 2
        for i in range(-1, n + 2):
            u = f + (t - f) * (i + j % 2 * .5) / n; px, py = x + d * cos(u), y + d * sin(u)
            for q, c in ((1, '#f6ead0'), (.88, col), (.64, '#f6ead0'), (.52, col), (.28, '#f6ead0')): a.fill(oval(px, py, q * R1, n=22), c)
    for i in range(0, 15, 2): a.fill(slice_(x, y, 120, 400, f + (t - f) * i / 15, f + (t - f) * (i + 1) / 15, 6), '#000', .13)
    a.end(); a.line(arc(x, y, R - 3, f, t), '#ffd98a', 6)
    for i in range(16): u = f + (t - f) * i / 15; a.fill(ribbon([(x, y), (x + 130 * cos(u), y + 130 * sin(u))], lambda k: 9 + 3 * k), ('#8a5a2c', '#b47b45')[i % 2])
    a.fill(oval(x, y, 12), '#ffd98a'); a.line(smooth([(x, y + 8), (x - 16, y + 40), (x - 6, y + 100)], False), '#ffd98a', 3)


def crane(a):
    a.stars(34, 16, 560)
    for x, y, s in ((104, 812, .34), (176, 900, .22)):
        p = at(x, y, s); a.fill(p([(0, 0), (-120, -150), (-40, 40)]), '#8f2a3c'); a.fill(p([(0, 0), (110, -160), (40, 40)]), '#c23a50'); a.fill(p([(-60, 20), (0, 0), (60, 20), (0, 70)]), '#e8566c'); a.fill(p([(-60, 20), (-150, 50), (-20, 50)]), '#c23a50'); a.fill(p([(60, 20), (150, -40), (20, 50)]), '#8f2a3c')
    p = at(296, 700, 1.28, -.06)
    a.fill(p([(26, 30), (150, -60), (168, -78), (60, 62)]), '#c8ccd8'); a.fill(p([(26, 30), (150, -60), (44, 70)]), '#9aa1b5')
    a.fill(p([(-20, 30), (-116, -70), (-44, 68)]), '#e7eaf2'); a.fill(p([(-20, 30), (-116, -70), (-102, -66), (4, 40)]), '#b4bacb'); a.fill(p([(-116, -70), (-150, -42), (-106, -56)]), '#e0483c')
    a.fill(p([(6, 20), (74, -190), (70, 40)]), '#8d95ab'); a.fill(p([(6, 20), (74, -190), (22, 4)]), '#b4bacb')
    a.fill(p([(-44, 68), (10, 6), (62, 62), (8, 104)]), '#ccd1de'); a.fill(p([(10, 6), (62, 62), (8, 104)]), '#a7aec2')
    a.fill(p([(-30, 44), (-62, -196), (30, 30)]), '#ffffff'); a.fill(p([(6, 34), (-62, -196), (30, 30)]), '#dfe3ec'); a.fill(p([(-30, 44), (30, 30), (4, 82)]), '#f1f3f8')
    for q in ([(-62, -196), (-4, 46)], [(74, -190), (40, 30)]): a.line(p(q), '#8d95ab', 1.2)


def sunset(a):
    a.stars(35, 30, 520); x, y, r = 292, 660, 190
    disc = oval(x, y, r, n=120); a.clip(disc)
    for i, c in enumerate(('#ffe06a', '#ffcb55', '#ffb04c', '#ff934c', '#ff7452', '#ff5562', '#f23f74', '#d6348a')): a.fill(box(x - r - 9, y - r + i * r / 4, 2 * r + 18, r / 4 + 1), c)
    for i in range(7): v = y + 6 + i * 27; a.fill(box(x - r - 9, v, 2 * r + 18, 3 + i * 2.6), '#000')
    a.end()
    a.fill(sea(850, 3, 30), '#2a1446')
    for i in range(7): w = 190 - i * 20; a.fill(oval(x + 8 * sin(i * 2), 866 + i * 15, w, 3.4 + i * .5), ('#ff5562', '#f23f74', '#b83ab0')[i % 3])
    def palm(x0, y0, x1, y1, s):
        a.fill(ribbon(smooth([(x0, y0), (x0 + (x1 - x0) * .2, y0 + (y1 - y0) * .4), (x1, y1)], False), lambda t: (17 - 8 * t) * s), '#120a20')
        for i, t in enumerate((-2.95, -2.5, -1.95, -1.3, -.7, -.15, .3, 2.75)):
            put = at(x1, y1, s, t); a.fill(put(smooth([(0, -5), (50, -22), (104, -6), (146, 40), (104, 12), (52, 2), (0, 6)] if cos(t) > 0 else [(0, 5), (50, 22), (104, 6), (146, -40), (104, -12), (52, -2), (0, -6)])), '#120a20')
    palm(430, 1000, 356, 590, 1); palm(330, 1000, 400, 700, .7)
    a.fill(land((-200, 990), (120, 980), (300, 936), (420, 916)), '#120a20')


def island(a):
    a.stars(36, 50, 800); a.fill(oval(300, 600, 96, n=80), '#f3ead0'); 
    for px, py, q in ((270, 570, 15), (326, 622, 20), (300, 660, 10), (344, 564, 10)): a.fill(oval(px, py, q), '#ddd0ae')
    a.fill(sea(820, 3, 36), '#0d3350')
    for i in range(9): w = (70, 96, 60, 84, 46, 70, 36, 52, 26)[i]; a.fill(oval(300 + 9 * sin(i * 1.7), 832 + i * 13, w, 2.8), '#e6dcb6')
    a.fill(smooth([(96, 834), (150, 800), (224, 782), (290, 792), (336, 834)]), '#e6c98a'); a.fill(smooth([(160, 834), (220, 806), (290, 804), (336, 834)]), '#b8935a')
    a.fill([(v, 833 + 2 * sin(v / 9)) for v in range(84, 350, 6)] + [(350, 846), (84, 846)], '#124a6e')
    def palm(pts, s, c, d):
        m = smooth(pts, False); a.fill(ribbon(m, lambda t: (15 - 6 * t) * s), '#6b4526')
        for i in range(4, len(m) - 2, 4): a.line([(m[i][0] - 6 * s, m[i][1]), (m[i][0] + 6 * s, m[i][1] - 2)], '#42280f', 1.8)
        x1, y1 = m[-1]
        for i, t in enumerate((-2.9, -2.35, -1.8, -1.2, -.6, -.05, .4, 2.7)):
            put = at(x1, y1, s, t); q = [(0, -5), (40, -20), (84, -6), (118, 34), (84, 12), (42, 4), (0, 6)]; a.fill(put(smooth(q if cos(t) > 0 else [(u, -v) for u, v in q])), (c, d)[i % 2])
        for u, v in ((-7, 7), (6, 9), (0, 14)): a.fill(oval(x1 + u * s, y1 + v * s, 7 * s), '#8a5a2c')
    palm([(214, 800), (206, 720), (176, 640), (150, 590)], 1, '#1f8a55', '#2fae6a'); palm([(238, 796), (254, 740), (286, 700)], .72, '#187045', '#2fae6a')


def galaxy(a):
    r = random.Random(11); x, y, t0 = 288, 664, -.5; c0, s0 = cos(t0), sin(t0)
    a.stars(37, 30, 940)
    def put(d, t): u, v = d * cos(t), d * sin(t) * .5; return x + u * c0 - v * s0, y + u * s0 + v * c0
    for arm in range(2):
        for k, wide, c in ((0, 62, '#1b1747'), (1, 42, '#35298a'), (2, 24, '#6a4fd0')):
            m = [put(26 + 250 * u, arm * pi + u * 4.4) for u in (i / 60 for i in range(61))]; a.fill(ribbon(m, lambda u: wide * (1 - u) ** .5 * (.55 + .8 * u) + 1), c)
    for q, c in ((84, '#4b36a8'), (62, '#a05ad0'), (42, '#ff9a6a'), (25, '#ffd98a'), (12, '#fffbe8')): a.fill([put(q, TAU * i / 50) for i in range(50)], c)
    for i in range(330):
        u = r.random() ** .8; arm = r.randrange(2); px, py = put(30 + 250 * u + r.gauss(0, 13), arm * pi + u * 4.4 + r.gauss(0, .13)); a.fill(oval(px, py, r.choice((.8, 1.1, 1.7, 2.4)), n=7), r.choice(('#ffffff', '#bfd4ff', '#ffb8e0', '#ffe2a8', '#9ab0ff')))


def chilli(a):
    def one(x, y, s, t, c, flip=1):
        put = at(x, y, s, t, flip); m = smooth([(0, 0), (16, 70), (10, 150), (-30, 226), (-96, 276)], False)
        a.fill(put(ribbon(m, lambda u: 74 * (1 - u) ** .62 * min(1, .55 + u * 5))), c[0]); a.fill(put(ribbon([(px + 11 - 10 * i / len(m), py + 4) for i, (px, py) in enumerate(m)], lambda u: 26 * (1 - u) ** .7 * min(1, .3 + u * 5))), c[1])
        a.fill(put(smooth([(-15, 34), (-4, 84), (-10, 140), (-18, 140), (-20, 84)], n=5)), c[2])
        a.fill(put(smooth([(-34, 10), (-20, -14), (0, -20), (22, -14), (36, 10), (20, 20), (8, 12), (-6, 22), (-20, 12)])), '#3f8f3a'); a.fill(put(ribbon(smooth([(0, -12), (6, -40), (28, -66)], False), lambda u: 13 - 3 * u)), '#2c6b2a')
    one(392, 496, 1.15, .34, ('#c41f1f', '#8f1216', '#ff7a6a')); one(262, 560, 1.28, .1, ('#e62e24', '#b01a1a', '#ff9a86')); one(330, 690, .86, -.5, ('#f59a1f', '#c97312', '#ffd68a')); 


def coffee(a):
    x, y = 316, 690
    a.fill(oval(x, y, 224, n=110), '#e9e4da'); a.fill(oval(x + 6, y + 8, 206, n=110), '#cfc7b8'); a.fill(oval(x, y, 196, n=110), '#f6f2ea')
    a.fill(at(x, y, 1, 2.5)(smooth([(140, -26), (206, -30), (220, 0), (206, 30), (140, 26), (140, 12), (190, 14), (200, 0), (190, -14), (140, -12)])), '#3a6ea8')
    a.fill(oval(x, y, 156, n=100), '#3a6ea8'); a.fill(oval(x, y, 142, n=100), '#2c5688'); c = oval(x, y, 134, n=100); a.fill(c, '#7a4520'); a.clip(c); a.fill(oval(x, y, 124, n=90), '#a5642e')
    def heart(s, oy, col): a.fill(at(x, y + oy, s, .5)(smooth(both([(0, 90), (44, 52), (84, 4), (78, -46), (38, -62), (0, -34)]), n=7)), col)
    for s, o, col in ((1.14, 0, '#f3e0c2'), (.96, 3, '#a5642e'), (.8, 5, '#f3e0c2'), (.63, 7, '#a5642e'), (.47, 9, '#f3e0c2'), (.3, 10, '#a5642e'), (.17, 11, '#f3e0c2')): heart(s, o, col)
    a.end()
    for px, py, t in ((74, 590, .6), (98, 520, -.4), (60, 840, 1.1), (120, 904, .2)):
        p = at(px, py, 1, t); a.fill(p(oval(0, 0, 15, 22)), '#7a4520'); a.line(p(smooth([(0, -20), (-5, -7), (5, 7), (0, 20)], False)), '#2f190a', 3)


def ramen(a):
    x, y = 318, 690
    a.fill(oval(x, y, 214, n=110), '#b8242a'); a.fill(oval(x, y, 204, n=110), '#e0483c')
    for i in range(28): t = TAU * i / 28; a.fill(at(x + 193 * cos(t), y + 193 * sin(t), 1, t)(box(-5, -9, 10, 18)), '#f6ead0')
    c = oval(x, y, 180, n=110); a.fill(c, '#d98a35'); a.clip(c); a.fill(oval(x, y, 168, n=100), '#eaa64a'); r = random.Random(4)
    for i in range(19):
        o = -120 + i * 13; m = smooth([(x - 190 + j * 42, y + o + 17 * sin(j * 1.05 + i * .22)) for j in range(10)], False); a.line(m, ('#ffe7a8', '#f7d27e')[i % 2], 7)
    a.fill(smooth([(x + 20, y - 190), (x + 110, y - 170), (x + 196, y - 90), (x + 200, y - 10), (x + 96, y - 26), (x + 30, y - 90)]), '#1d3a2c'); a.fill(smooth([(x + 50, y - 176), (x + 120, y - 150), (x + 180, y - 70), (x + 110, y - 50), (x + 54, y - 100)]), '#2c5440')
    for px, py, t in ((x - 92, y - 78, .5), (x - 20, y - 112, -.3)):
        p = at(px, py, 1, t); a.fill(p(oval(0, 0, 52, 60)), '#fffaf0'); a.fill(p(oval(2, 6, 29)), '#ff9a1f'); a.fill(p(oval(-5, -1, 12)), '#ffc35c')
    p = at(x + 74, y + 62, 1, .3); a.fill(p([(52 * (1 + .1 * cos(t * 12)) * cos(t), 52 * (1 + .1 * cos(t * 12)) * sin(t)) for t in (TAU * i / 96 for i in range(96))]), '#fff6f6'); a.line(p([((4 + 4.6 * t) * cos(t), (4 + 4.6 * t) * sin(t)) for t in (i * .25 for i in range(31))]), '#f06a98', 7)
    for k in (0, 1, 2): a.fill(at(x - 96 + k * 40, y + 84 + k * 14, 1, -.2)(box(-34, -40, 68, 80, 26)), ('#c9805a', '#b86e4a', '#c9805a')[k]); a.fill(at(x - 96 + k * 40, y + 84 + k * 14, 1, -.2)(box(-25, -31, 50, 62, 20)), '#efc0a0')
    for _ in range(22): a.fill(oval(r.uniform(x - 120, x + 130), r.uniform(y - 30, y + 140), 7, n=18), '#3fa553')
    a.end()
    for o in (0, 24): a.fill(ribbon([(40 + o, 430), (250 + o * .9, 1010)], lambda t: 9 + 4 * t), ('#3b2314', '#5b3a20')[o > 0])


def honey(a):
    s = 46; r = random.Random(6)
    hexa = lambda x, y, q: [(x + q * cos(TAU * (i + .5) / 6), y + q * sin(TAU * (i + .5) / 6)) for i in range(6)]
    for j in range(-1, 9):
        for i in range(-1, 8):
            x = 430 - i * s * 1.732 + (j % 2) * s * .866; y = 1000 - j * s * 1.5; k = (430 - x) * .95 + (1000 - y) * .8
            if k > 560 + 50 * sin(i * 2 + j): continue
            v = r.random(); a.fill(hexa(x, y, s * .99), '#c9780f'); a.fill(hexa(x, y, s * .86), '#7a4207' if v < .24 else '#ffb31f')
            if v >= .24: a.fill(hexa(x, y - 3, s * .66), '#ffc94a' if v < .7 else '#ffa30f'); a.fill([(x - 20, y - 12), (x - 6, y - 24), (x - 2, y - 19), (x - 15, y - 7)], '#fff0b0')
            else: a.fill(hexa(x, y + 5, s * .66), '#532b03')
    def bee(x, y, q, t):
        p = at(x, y, q, t); a.fill(p(oval(-6, -24, 14, 28, -.5)), '#dcecf7'); a.fill(p(oval(14, -24, 13, 26, .3)), '#f4fbff'); b = p(oval(0, 0, 32, 20)); a.fill(b, '#ffc62e'); a.clip(b)
        for u in (-16, 0, 16): a.fill(p(box(u - 4, -24, 8, 48)), '#1f1508')
        a.end(); a.fill(p(oval(34, -2, 13)), '#1f1508'); a.fill(p(oval(38, -5, 3.4)), '#fff'); a.line(p(smooth([(40, -12), (48, -22), (56, -22)], False)), '#8a6a2c', 2)
    bee(176, 560, 1.15, -.3); bee(92, 742, .8, .2)


def diya(a):
    for x, y, q, c in ((296, 560, 190, '#170b04'), (296, 580, 136, '#2b1407'), (296, 596, 92, '#4a230b')): a.fill(oval(x, y, q, n=70), c)
    for k, c in ((1, '#ff7a1f'), (.76, '#ffad33'), (.5, '#ffe07a'), (.26, '#fffbe0')): a.fill(at(296, 700, k)(smooth([(0, -210), (26, -140), (46, -70), (34, -14), (0, 0), (-34, -14), (-46, -70), (-18, -130)])), c)
    a.fill(ribbon(smooth([(296, 704), (292, 724), (270, 744)], False), lambda t: 9), '#3a2413')
    bowl = smooth([(96, 742), (180, 756), (300, 762), (430, 752), (500, 742), (470, 820), (400, 872), (300, 890), (200, 872), (128, 810)]); a.fill(bowl, '#b8491c'); a.clip(bowl)
    a.fill(smooth([(320, 760), (500, 740), (480, 830), (400, 890), (300, 894), (360, 830)]), '#8f3412')
    for i in range(15): u = 120 + i * 26; a.fill(oval(u, 806 + 14 * sin(pi * i / 14), 7), '#ffd98a'); a.fill([(u - 11, 830 + 14 * sin(pi * i / 14)), (u + 11, 830 + 14 * sin(pi * i / 14)), (u, 850 + 14 * sin(pi * i / 14))], '#ffad33')
    a.end(); a.fill(oval(300, 744, 204, 22), '#e0702a'); a.fill(oval(300, 746, 182, 15), '#5a2408'); a.fill(oval(290, 746, 120, 9), '#c98a1f')
    for x, y, q in ((70, 920, 1), (150, 934, .9), (236, 942, 1), (326, 940, .95), (400, 926, 1)):
        for i in range(9): t = TAU * i / 9; a.fill(at(x, y, q)(leaf(0, 0, 25, 15, t)), ('#ff9a1f', '#ffb93c')[i % 2])
        a.fill(oval(x, y, 7 * q), '#c95a0f')


def rangoli(a):
    x, y = 330, 690
    def ring(n, d, long, wide, c, off=0, bend=0):
        for i in range(n): t = TAU * (i + off) / n; a.fill(leaf(x + d * cos(t), y + d * sin(t), long, wide, t, bend), c)
    def dots(n, d, q, c, off=0):
        for i in range(n): t = TAU * (i + off) / n; a.fill(oval(x + d * cos(t), y + d * sin(t), q, n=16), c)
    ring(16, 148, 96, 58, '#d6246e'); ring(16, 150, 76, 40, '#ff6fae'); ring(16, 152, 52, 20, '#ffd1e4'); dots(16, 232, 6, '#ffd24a', .5); dots(16, 254, 4, '#3fd0c9')
    a.fill(oval(x, y, 158, n=90), '#ffb31f'); dots(32, 149, 4.6, '#b8242a'); a.fill(oval(x, y, 139, n=90), '#0f8f8a')
    ring(12, 66, 78, 44, '#ffffff'); ring(12, 68, 62, 30, '#ff7a1f'); ring(12, 92, 30, 12, '#ffe07a'); dots(12, 124, 6, '#ffe07a', .5)
    a.fill(oval(x, y, 72, n=70), '#5a2fb8'); dots(20, 63, 4, '#ffffff'); ring(8, 8, 46, 30, '#ffd24a'); ring(8, 10, 34, 18, '#ff6fae', .5); a.fill(oval(x, y, 15), '#fff6d8'); a.fill(oval(x, y, 7), '#d6246e')


def cassette(a):
    p = at(292, 660, 1, -.24); a.fill(p(box(-196, -124, 392, 252, 20)), '#2b2f3f'); a.fill(p(box(-184, -112, 368, 228, 14)), '#3a4056')
    a.fill(p(box(-160, -96, 320, 164, 12)), '#f6ead0')
    for i, c in enumerate(('#e0362f', '#ff7a2b', '#ffb93c', '#2fae8a', '#2f6fc0')): a.fill(p(box(-160, -40 + i * 16, 320, 16.5)), c)
    for v in (-78, -60): a.line(p([(-132, v), (132, v)]), '#b0a48a', 1.8)
    a.fill(p(box(-98, -34, 196, 68, 34)), '#1b1e29'); a.fill(p(box(-32, -20, 64, 40, 4)), '#4a5068')
    for u, q in ((-62, 17), (62, 17)):
        c = p([(u, 0)])[0]; a.fill(oval(*c, 25), '#f1f3f7'); a.fill(oval(*c, 15), '#1b1e29')
        for i in range(6): t = TAU * i / 6; a.fill(at(*c, 1, t)(box(8, -2.6, 9, 5.2)), '#f1f3f7')
    a.fill(p([(-118, 116), (-100, 74), (100, 74), (118, 116)]), '#2b2f3f')
    for u in (-70, -28, 28, 70): a.fill(p(oval(u, 98, 7)), '#12141c')
    for u in (-174, 174):
        for v in (-102, 106): a.fill(p(oval(u, v, 5)), '#8d95ab')
    a.line(smooth([p([(-44, 126)])[0], (270, 850), (196, 858), (150, 900), (210, 940), (270, 912), (232, 876), (110, 880), (40, 930), (-40, 920)], False), '#8a5a34', 4)


def bulb(a):
    for q, c in ((210, '#171204'), (172, '#2b2208'), (140, '#463709')): a.fill(oval(300, 610, q, n=80), c)
    glass = smooth(both([(0, -128), (66, -112), (112, -62), (116, 4), (84, 66), (54, 112), (46, 146)]), n=9); p = at(300, 622); a.fill(p(glass), '#ffd24a'); a.clip(p(glass)); a.fill(p(smooth([(40, -140), (130, -60), (130, 30), (70, 110), (60, 160), (30, 160), (52, 84), (82, 20), (82, -50)])), '#f5b21f'); a.end()
    a.fill(p(smooth([(-76, -54), (-52, -92), (-20, -106), (-30, -92), (-56, -66), (-70, -30)])), '#fff3c0')
    a.line(p([(-20, 146), (-26, 40), (-44, 0)]), '#8a5a12', 3.4); a.line(p([(20, 146), (26, 40), (44, 0)]), '#8a5a12', 3.4)
    a.line(p(smooth([(-44, 0), (-30, -26), (-18, 4), (-6, -26), (6, 4), (18, -26), (30, 4), (44, 0)], False)), '#ffffff', 5)
    for i in range(4): a.fill(at(300, 774 + i * 17, 1, -.05)(box(-50 + i * 1.5, 0, 100 - i * 3, 13, 6)), ('#b9c0cd', '#8d95a5')[i % 2])
    a.fill([(268, 842), (332, 842), (318, 862), (282, 862)], '#4a5060')
    for i in range(11):
        t = pi + pi * i / 10
        a.fill(ribbon([(300 + 158 * cos(t), 606 + 158 * sin(t)), (300 + (190 + 14 * (i % 2)) * cos(t), 606 + (190 + 14 * (i % 2)) * sin(t))], lambda u: 7), '#ffd24a')


BLACK = dict(saturn=('Saturn', '#f4c987', saturn), lighthouse=('Lighthouse', '#d8392b', lighthouse), lantern=('Lanterns', '#ff8a2a', lantern), city=('City', '#ffd36b', city), owl=('Owl', '#8a5a34', owl),
    volcano=('Volcano', '#ff5a1c', volcano), tent=('Camp', '#ff9b3c', tent), rocket=('Rocket', '#e0362f', rocket), astronaut=('Astronaut', '#2f7fd1', astronaut), fireworks=('Fireworks', '#ff4f7b', fireworks),
    lotus=('Lotus', '#ec86b5', lotus), feather=('Peacock', '#1fb58a', feather), vinyl=('Vinyl', '#ff5a3c', vinyl), orbits=('Orbits', '#ffb33c', orbits), dandelion=('Dandelion', '#eef2f7', dandelion),
    mushroom=('Mushrooms', '#2bd0d0', mushroom), turtle=('Turtle', '#2f9a72', turtle), manta=('Manta', '#4f8fc4', manta), angler=('Deep sea', '#8ff5dc', angler), kiwi=('Kiwi', '#7cc135', kiwi),
    melon=('Melon', '#ff4f5e', melon), crystal=('Crystal', '#8f5cf0', crystal), fan=('Fan', '#b8242a', fan), crane=('Paper crane', '#dfe3ec', crane), sunset=('Sunset', '#ff7452', sunset),
    island=('Island', '#2fae6a', island), galaxy=('Galaxy', '#a05ad0', galaxy), chilli=('Chilli', '#e62e24', chilli), coffee=('Coffee', '#a5642e', coffee), ramen=('Ramen', '#eaa64a', ramen),
    honey=('Honey', '#ffb31f', honey), diya=('Diya', '#ffad33', diya), rangoli=('Rangoli', '#d6246e', rangoli), cassette=('Cassette', '#ff7a2b', cassette), bulb=('Bulb', '#ffd24a', bulb))
# ---------- the white page ----------

def flamingo(a):
    x, y = 292, 610
    for s, d in ((8, '#b5305f'), (0, '#d9487a')): a.fill(ribbon(smooth([(300 + s * 3, 680), (306 + s * 3, 780), (298 + s * 3, 880), (304 + s * 3, 1010)], False), lambda t: 8), d) if s == 0 else a.fill(ribbon(smooth([(340, 680), (372, 760), (318, 800), (306, 812)], False), lambda t: 8), d)
    a.fill(oval(300, 790, 8), '#b5305f')
    neck = smooth([(244, 650), (206, 620), (196, 570), (222, 520), (250, 480), (244, 436), (210, 420), (182, 436)], False); a.fill(ribbon(neck, lambda t: 40 - 20 * min(1, t * 1.5)), '#e85a8c')
    a.fill(smooth([(226, 660), (250, 590), (320, 566), (400, 590), (470, 640), (430, 690), (340, 716), (260, 706)]), '#e85a8c')
    a.fill(smooth([(272, 626), (330, 590), (410, 606), (500, 680), (430, 690), (360, 690), (300, 676)]), '#d1417a')
    for i in range(4): a.fill(leaf(310 + i * 18, 630 + i * 10, 120 - i * 10, 28, .22 + i * .08, .1), ('#b5305f', '#f07aa4')[i % 2])
    a.fill(oval(196, 434, 23, 19), '#e85a8c'); a.fill(smooth([(180, 424), (160, 430), (148, 452), (150, 474), (162, 462), (176, 452)]), '#f6c3a4'); a.fill(smooth([(154, 446), (148, 458), (150, 476), (164, 462), (166, 450)]), '#2a1a22')
    a.fill(oval(194, 430, 4.4), '#2a1a22'); a.fill(oval(195.5, 428.5, 1.5, n=8), '#fff')
    a.fill(sea(910, 3, 30), '#8fc9d6'); a.fill(sea(936, 3, 40, 60), '#3c93ab')
    for w, v in ((60, 912), (90, 926)): a.line(oval(304, v, w, 6, n=50) + [(304 + w, v)], '#ffffff', 1.6)


def sail(a):
    a.fill(oval(128, 560, 48), '#f29a4a')
    a.fill([(308, 420), (308, 800), (120, 800)], '#c8352b'); a.fill([(308, 420), (308, 800), (250, 800), (270, 600)], '#a12420')
    for k in (.36, .62): a.line([(308 - 188 * k, 420 + 380 * k), (308, 420 + 380 * k + 8)], '#7d1a18', 1.6)
    a.fill(smooth([(326, 440), (400, 560), (440, 690), (446, 800), (326, 800)], n=7), '#1f4a73'); a.fill([(326, 560), (370, 640), (326, 650)], '#f0b13c')
    a.line([(316, 404), (316, 836)], '#5a3a22', 7); a.fill([(316, 404), (276, 414), (316, 424)], '#f0b13c')
    a.fill(smooth([(108, 822), (300, 832), (500, 818), (470, 880), (400, 920), (190, 920), (140, 880)], n=7), '#6b3b1e'); a.clip(smooth([(108, 822), (300, 832), (500, 818), (470, 880), (400, 920), (190, 920), (140, 880)], n=7)); a.fill(box(60, 806, 480, 34), '#8a5230'); a.end()
    a.fill(sea(880, 8, 38), '#2f84a8'); a.fill(sea(906, 7, 44, 100), '#1c6288'); a.fill(sea(934, 6, 50, 30), '#124866')


def fuji(a):
    a.fill(oval(178, 560, 66), '#d8382c')
    m = smooth([(-620, 1000), (-200, 930), (40, 850), (170, 740), (262, 610), (306, 562)], False) + smooth([(362, 560), (420, 640), (480, 740), (600, 860)], False) + [(600, 1040), (-620, 1040)]
    a.fill(m, '#27476e'); a.clip(m); a.fill([(340, 540), (700, 540), (700, 1040), (420, 1040), (400, 800)], '#1b3454')
    a.fill([(200, 500), (520, 500), (520, 760), (452, 700), (430, 742), (400, 672), (378, 720), (350, 660), (322, 730), (300, 680), (268, 742), (248, 690), (214, 720)], '#eef3f8'); a.fill([(340, 500), (520, 500), (520, 760), (452, 700), (430, 742), (400, 672), (378, 720), (364, 640)], '#cbd8e6'); a.end()
    for x, y, w in ((96, 726, 120), (290, 800, 190), (30, 840, 150)):
        for dx, dy, k in ((0, 0, 1), (34, 14, .8), (-30, 28, .7)): a.fill(box(x + dx - w * k / 2, y + dy, w * k, 13, 6.5), '#ffffff' if y > 760 else '#d6dfea')
    a.fill(land((-300, 920), (60, 900), (240, 930), (420, 900)), '#2f6b4a')
    for x, h in ((40, 60), (80, 82), (118, 56), (330, 90), (372, 120), (404, 90), (-60, 80), (-140, 70), (-260, 90), (-380, 70)): pine(a, x, 940, h, '#1c4a34', '#143a28')
    a.fill(land((-300, 944), (100, 936), (420, 940)), '#143a28')


def sakura(a):
    a.fill(ribbon(smooth([(520, 470), (420, 540), (340, 560), (250, 640), (170, 660), (90, 730)], False), lambda t: 24 * (1 - t) + 4), '#4a2c2a'); a.fill(ribbon(smooth([(330, 566), (350, 650), (320, 740), (340, 830)], False), lambda t: 14 * (1 - t) + 3), '#4a2c2a'); a.fill(ribbon(smooth([(250, 640), (230, 560), (190, 510)], False), lambda t: 9 * (1 - t) + 2), '#4a2c2a')
    def bloom(x, y, s, t, c=('#e8709c', '#f4a3c0')):
        for i in range(5):
            p = at(x, y, s, t + TAU * i / 5); a.fill(p(smooth([(0, 0), (16, -16), (19, -38), (7, -50), (0, -43), (-7, -50), (-19, -38), (-16, -16)], n=6)), c[0]); a.fill(p(smooth([(0, 0), (8, -18), (8, -34), (0, -37), (-8, -34), (-8, -18)], n=5)), c[1])
        for i in range(10): u = TAU * i / 10 + .2; a.line([(x, y), (x + 19 * s * cos(u), y + 19 * s * sin(u))], '#b02a5c', 1.2); a.fill(oval(x + 20 * s * cos(u), y + 20 * s * sin(u), 2.1 * s, n=8), '#f0b13c')
        a.fill(oval(x, y, 5 * s), '#b02a5c')
    for x, y, s, t in ((360, 560, 1.2, .2), (252, 622, 1.25, .6), (396, 650, .9, 1), (330, 700, 1.1, .1), (162, 664, .95, .4), (190, 512, .9, .9), (338, 838, 1, .3), (300, 530, .8, .5)): bloom(x, y, s, t)
    for x, y in ((92, 730), (120, 700), (276, 560), (352, 766), (212, 560)): a.fill(oval(x, y, 9, 11), '#d14f82')
    for x, y, t in ((120, 830, .4), (210, 780, 1.2), (236, 900, 2), (70, 900, .8), (160, 930, 2.6)): a.fill(leaf(x, y, 22, 13, t, .3), '#f4a3c0')


def monstera(a):
    def one(x, y, s, t, c, d):
        p = at(x, y, s, t); half = []
        out = [(0, 0), (44, 34), (96, 26), (132, -24), (140, -90), (116, -160), (66, -222), (0, -262)]
        edge = smooth(out, False, 12)
        a.fill(p(edge + [(-u, v) for u, v in edge[::-1]]), c)
        a.clip(p(edge + [(-u, v) for u, v in edge[::-1]])); a.fill(p([(0, -270), (160, -270), (160, 60), (0, 60)]), d)
        for u, sg in ((1, 1), (-1, -1)):
            for v in (-26, -72, -116, -160, -200): a.line(p(smooth([(0, v + 40), (sg * 60, v + 8), (sg * 150, v - 30)], False)), '#8fd0a0', 1.5 * s)
        a.end()
        for sg in (1, -1):
            for v, l in ((-8, 92), (-56, 100), (-102, 92), (-146, 70)): a.fill(p(smooth([(sg * 46, v), (sg * 100, v - 26), (sg * 170, v - 60), (sg * 176, v - 36), (sg * 104, v - 6)], n=5)), '#ffffff')
            for v in (-36, -84, -128): a.fill(p(oval(sg * 25, v, 10, 5, -sg * .5)), '#ffffff')
        a.line(p([(0, 10), (0, -250)]), '#8fd0a0', 3 * s)
    a.line(smooth([(330, 760), (360, 880), (350, 1010)], False), '#1b5a38', 9); a.line(smooth([(206, 880), (250, 940), (280, 1020)], False), '#1b5a38', 7)
    one(300, 742, 1.16, -.2, '#1f6b42', '#185635'); one(236, 912, .68, -.9, '#2f8a55', '#246f43')


def giraffe(a):
    p = lambda q: q
    neck = smooth([(262, 1020), (270, 900), (262, 760), (250, 640), (252, 560)], False) + smooth([(318, 560), (338, 660), (376, 780), (440, 900), (500, 1020)], False)
    a.fill(smooth([(316, 560), (346, 660), (384, 780), (448, 900), (470, 900), (400, 770), (360, 650), (334, 556)]), '#7a3d16'); a.fill(neck, '#e3a04a'); a.clip(neck); r = random.Random(12)
    for j in range(12):
        for i in range(7):
            x, y = 246 + i * 46 + (j % 2) * 23 + r.uniform(-5, 5), 590 + j * 40 + r.uniform(-4, 4); a.fill([(x + (21 + r.uniform(-3, 2)) * cos(TAU * k / 6 + .3), y + (19 + r.uniform(-3, 2)) * sin(TAU * k / 6 + .3)) for k in range(6)], '#a35a22')
    a.end()
    for s in (-1, 1): a.fill(ribbon([(262 + s * 20 + 10, 470), (258 + s * 26 + 12, 412)], lambda t: 11), '#c17f33'); a.fill(oval(258 + s * 27 + 12, 410, 10), '#5a2c10')
    for s in (1, -1): a.fill(at(272, 500, 1, 0, s)(smooth([(40, -10), (84, -36), (100, -18), (70, 12), (44, 14)])), '#c17f33')
    a.fill(smooth([(222, 490), (246, 462), (300, 462), (326, 492), (322, 560), (300, 628), (272, 646), (238, 632), (220, 560)]), '#e3a04a'); a.fill(smooth([(226, 600), (272, 580), (312, 600), (302, 646), (272, 662), (236, 648)]), '#f3d3a0')
    for s in (1, -1): a.fill(oval(272 + s * 15, 618, 5, 7), '#7a3d16'); a.fill(oval(272 + s * 35, 518, 11, 13), '#2a1508'); a.fill(oval(272 + s * 35 + 3, 513, 3.4), '#fff')
    a.line(smooth([(252, 642), (272, 648), (292, 642)], False), '#7a3d16', 2.4); a.fill(smooth([(262, 480), (284, 480), (290, 530), (272, 560), (256, 530)]), '#a35a22')
    a.line(smooth([(290, 644), (330, 668), (360, 660)], False), '#2f7a3d', 3.4)
    for x, y, t in ((326, 666, .6), (346, 664, -.8), (360, 660, .1)): a.fill(leaf(x, y, 34, 15, t, .2), '#2f7a3d')


def elephant(a):
    p = at(318, 660)
    a.fill(smooth([(180, 1060), (196, 860), (240, 780), (400, 760), (560, 800), (600, 1060)]), '#4c6078')
    for s in (-1, 1): a.fill(at(318, 660, 1, 0, s)(smooth([(50, -116), (120, -150), (184, -110), (196, -20), (160, 70), (104, 104), (64, 50)])), '#566c86'); a.fill(at(318, 660, 1, 0, s)(smooth([(76, -86), (124, -112), (164, -80), (170, -14), (140, 48), (104, 66), (80, 20)])), '#c98a94')
    a.fill(p(smooth([(-84, -70), (-60, -136), (0, -158), (60, -136), (84, -70), (80, 20), (50, 92), (34, 170), (26, 240), (-6, 290), (-60, 300), (-72, 270), (-40, 256), (-28, 220), (-36, 150), (-50, 92), (-80, 20)])), '#6b829e')
    for i in range(8): w = 42 - i * 1.6; a.line(p(smooth([(-w + 2, 84 + i * 20), (0, 92 + i * 20), (w - 2, 84 + i * 20)], False)), '#4c6078', 2)
    for s in (-1, 1): a.fill(p(smooth([(s * 48, 84), (s * 62, 90), (s * 76, 150), (s * 62, 196), (s * 58, 150)], n=6)), '#f0e6d2'); a.fill(p(oval(s * 50, -20, 8, 10)), '#16202c'); a.fill(p(oval(s * 50 + 2, -24, 2.6)), '#fff'); a.line(p(smooth([(s * 34, -36), (s * 50, -42), (s * 64, -32)], False)), '#4c6078', 2.4)
    for q, c in ((1, '#c8352b'), (.72, '#f0b13c'), (.44, '#1f7a6a')): a.fill(p([(0, -158 + 8), (46 * q, -104), (0, -104 + 62 * q), (-46 * q, -104)]), c)


def penguin(a):
    a.fill(land((-300, 920), (60, 900), (240, 894), (420, 906)), '#c9dff0'); a.fill(land((-300, 946), (160, 930), (420, 940)), '#9cc3de')
    def one(x, y, s, big):
        p = at(x, y, s)
        for u in (-1, 1): a.fill(p(oval(u * 34, 250, 34, 12)), '#e88a1f'); a.fill(at(x, y, s, 0, u)(smooth([(84, 20), (128, 90), (130, 176), (112, 190), (92, 120)])), '#16222f' if big else '#8f9bab')
        a.fill(p(smooth(both([(0, -130), (48, -116), (68, -64), (78, -6), (108, 90), (100, 196), (58, 248), (0, 254)]))), '#1f2e3f' if big else '#aab5c3')
        a.fill(p(smooth(both([(0, 0), (54, 20), (78, 100), (72, 190), (40, 236), (0, 240)]))), '#f7f4ea' if big else '#e4e9ef')
        if big:
            for u in (-1, 1): a.fill(at(x, y, s, 0, u)(smooth([(44, -76), (64, -44), (60, -4), (34, 14), (16, 0), (40, -30)])), '#f0a42c')
        else: a.fill(p(smooth(both([(0, -130), (48, -116), (66, -66), (50, -14), (0, -6)]))), '#1f2e3f'); [a.fill(p(oval(u * 24, -62, 24, 28)), '#ffffff') for u in (-1, 1)]
        for u in (-1, 1): a.fill(p(oval(u * 24, -74, 7)), '#ffffff' if big else '#16222f'); a.fill(p(oval(u * 24, -74, 3.6)), '#0a1118' if big else '#fff')
        a.fill(p([(-13, -56), (13, -56), (0, -28)]), '#e88a1f')
    one(318, 664, 1.0, True); one(150, 822, .42, False)


def pagoda(a):
    a.fill(oval(316, 560, 120, n=80), '#f3b27a')
    a.fill(land((-300, 900), (20, 880), (200, 850), (420, 856)), '#8fb59a')
    x = 312; y = 866
    a.fill(box(x - 120, 850, 240, 24), '#8d8478'); w = 92
    for i in range(5):
        h = 62 - i * 4; a.fill(box(x - w * .78, y - h - 8, w * 1.56, h), '#b3261e')
        for k in range(-2, 3): a.fill(box(x + k * w * .33 - 4, y - h - 8, 8, h), '#7d1713')
        a.fill(box(x - w * .78, y - h + 8, w * 1.56, 6), '#f0b13c'); ty = y - h - 8
        a.fill(smooth([(x - w * 1.5, ty + 8), (x - w * 1.1, ty - 6), (x - w * .62, ty - 26)], False) + smooth([(x + w * .62, ty - 26), (x + w * 1.1, ty - 6), (x + w * 1.5, ty + 8)], False) + [(x + w * 1.2, ty + 10), (x - w * 1.2, ty + 10)], '#24384a'); a.line([(x - w * 1.2, ty + 10), (x + w * 1.2, ty + 10)], '#5b7488', 3)
        y = ty - 18; w *= .87
    a.line([(x, y - 2), (x, y - 72)], '#8a6a1f', 5)
    for k in range(4): a.fill(oval(x, y - 16 - k * 13, 11 - k * 1.8, 3), '#c9962c')
    for cx, cy, q in ((118, 842, 46), (160, 816, 40), (80, 872, 40), (194, 850, 34), (150, 862, 44)): a.fill(oval(cx, cy, q), '#d9607f')
    for cx, cy, q in ((112, 830, 26), (162, 806, 22), (190, 842, 16)): a.fill(oval(cx, cy, q), '#f09ab0')
    a.fill(land((-300, 920), (60, 904), (240, 890), (420, 900)), '#3f7a56'); a.fill(land((-300, 950), (160, 930), (420, 936)), '#2b5c40')


def bicycle(a):
    def wheel(x, y):
        a.line(oval(x, y, 98, n=80) + [(x + 98, y)], '#22303c', 9); a.line(oval(x, y, 89, n=80) + [(x + 89, y)], '#b98a5c', 3)
        for i in range(18): t = TAU * i / 18; a.line([(x + 8 * cos(t + .9), y + 8 * sin(t + .9)), (x + 88 * cos(t), y + 88 * sin(t))], '#8d99a5', 1)
        a.fill(oval(x, y, 10), '#22303c')
    wheel(130, 826); wheel(372, 826)
    F = '#1f8a7a'
    for q in ([(130, 826), (232, 826)], [(130, 826), (196, 690)], [(232, 826), (186, 660)], [(232, 826), (330, 690)], [(196, 690), (328, 680)]): a.line(q, F, 8.5)
    a.line(smooth([(320, 640), (334, 704), (352, 780), (372, 826)], False), F, 8.5); a.line(smooth([(320, 642), (316, 616), (352, 600), (386, 610), (384, 632)], False), '#22303c', 6); a.line([(372, 618), (388, 634)], '#8a5230', 10)
    a.line([(186, 660), (180, 640)], '#8d99a5', 6); a.fill(smooth([(138, 632), (176, 624), (214, 632), (220, 640), (190, 646), (150, 650)]), '#8a5230')
    a.line(oval(232, 826, 26, n=40) + [(258, 826)], '#22303c', 4); a.line([(130, 818), (232, 800)], '#22303c', 2); a.line([(130, 834), (232, 852)], '#22303c', 2); a.line([(232, 826), (254, 862)], '#22303c', 5); a.fill(box(242, 860, 28, 7, 3), '#22303c')
    a.fill([(336, 624), (436, 624), (424, 700), (348, 700)], '#c9935a')
    for i in range(4): a.line([(338 + i, 638 + i * 16), (434 - i, 638 + i * 16)], '#8a5a2c', 2)
    for x, y, q, c in ((350, 600, 20, '#d9487a'), (384, 584, 24, '#e8a92c'), (416, 602, 20, '#7a4fc0'), (366, 574, 15, '#c8352b')):
        for i in range(7): t = TAU * i / 7; a.fill(at(x, y, q / 20)(leaf(3 * cos(t), 3 * sin(t), 19, 12, t)), c)
        a.fill(oval(x, y, q * .3), '#5a3a14')
    for x, y, t in ((336, 618, -2.6), (400, 616, -.6), (366, 612, -1.9), (430, 616, -.3)): a.fill(leaf(x, y, 34, 14, t), '#2f7a4a')
    a.fill([(-620, 932), (500, 932), (500, 936), (-620, 936)], '#b9c4cd')


def teapot(a):
    p = at(312, 720)
    a.line(p(smooth([(-64, -96), (-60, -196), (20, -222), (96, -190), (92, -96)], False)), '#5a3a22', 13)
    a.fill(p(smooth([(-120, 20), (-170, -6), (-196, -66), (-222, -92), (-200, -106), (-164, -84), (-136, -44), (-96, -30)])), '#1c5a78')
    b = p(smooth(both([(0, -104), (72, -96), (128, -40), (134, 30), (96, 92), (0, 104)]))); a.fill(b, '#24708f'); a.clip(b)
    for k in range(3): a.fill(p([(-160, 170)] + [(v, 26 + k * 26 + 9 * sin(v / 17 + k * 1.6)) for v in range(-160, 164, 6)] + [(160, 170)]), ('#3f9ab8', '#1c5a78', '#123f57')[k])
    a.fill(p(oval(52, -38, 27)), '#f0b13c'); a.end()
    a.fill(p(smooth([(-70, -96), (-44, -122), (0, -130), (44, -122), (70, -96), (0, -88)])), '#123f57'); a.fill(p(oval(0, -138, 13)), '#f0b13c')
    for x, y, s in ((92, 868, 1), (196, 884, .8)):
        q = at(x, y, s); a.fill(q(smooth([(-48, -34), (48, -34), (40, 20), (20, 42), (-20, 42), (-40, 20)], n=6)), '#24708f'); a.fill(q(oval(0, -34, 47, 10)), '#123f57'); a.fill(q(oval(0, -32, 39, 7)), '#b5762a')
        a.line(q(smooth([(-8, -58), (-18, -82), (2, -104), (-8, -130)], False)), '#a9b7c0', 3.4); a.line(q(smooth([(14, -58), (6, -78), (22, -96), (14, -116)], False)), '#a9b7c0', 3.4)


def pines(a):
    a.fill(oval(160, 600, 60), '#f0a765')
    for pts, c in ((((-300, 760), (-80, 720), (60, 770), (200, 690), (300, 720), (420, 650)), '#c3d8dd'), (((-300, 820), (-40, 800), (120, 830), (260, 770), (420, 750)), '#8fb5bd')): a.fill(land(*pts), c)
    r = random.Random(7); x = -600
    while x < 430: h = r.uniform(70, 130) + max(0, x - 120) * .28; pine(a, x, 900, h, '#4d8288', '#417277'); x += h * .34
    a.fill(land((-300, 890), (420, 880)), '#4d8288'); x = -600
    while x < 430: h = r.uniform(110, 170) + max(0, x - 60) * .5; pine(a, x, 966, h, '#1d4f4c', '#153e3c'); x += h * .42
    a.fill(land((-300, 950), (420, 940)), '#153e3c')
    for x, y, s in ((226, 540, 1), (262, 520, .8), (286, 548, .7)): a.line([(x - 14 * s, y - 6 * s), (x - 5 * s, y - 8 * s), (x, y), (x + 5 * s, y - 8 * s), (x + 14 * s, y - 6 * s)], '#22303c', 2.4)


def lavender(a):
    r = random.Random(4)
    for x, top, lean, s in ((96, 790, -26, .7), (404, 590, 26, 1.05), (156, 690, -22, .9), (360, 500, 14, 1.2), (222, 600, -16, 1.1), (290, 540, 2, 1.25), (330, 680, 12, 1)):
        m = smooth([(x, top), (x - lean * .2, top + 130), (286 + (x - 286) * .35, 1000)], False); a.line(m, '#4f8452', 4 * s)
        n = int(11 * s)
        for i in range(n):
            px, py = m[0][0] - lean * .0012 * i * 14, top + i * 15 * s; w = (12 + 12 * sin(pi * (i + 1) / (n + 1))) * s
            for u in (-1, 1): a.fill(leaf(px, py + 10 * s, w * 1.5, 13 * s, -pi / 2 + u * (.95 + .2 * r.random())), ('#6a45b0', '#8460cc', '#5a3797')[(i + (u > 0)) % 3])
            a.fill(oval(px, py, 6 * s, 9 * s, n=18), '#9f80de')
        a.fill(leaf(px, py + 26, 90 * s, 11 * s, pi / 2 + (.5 if x % 4 else -.5), .2), '#6a9f62')


def sunflower(a):
    a.fill(ribbon(smooth([(310, 640), (322, 800), (300, 1020)], False), lambda t: 15), '#3f7a35')
    a.fill(leaf(312, 880, 190, 92, pi + .42, .3), '#3f7a35'); a.fill(leaf(316, 830, 150, 74, -.3, .3), '#2f6229'); a.line(smooth([(308, 878), (236, 836), (170, 778)], False), '#2f6229', 2)
    x, y = 306, 620
    for n, l, w, c, o, d in ((20, 176, 44, '#c97a0c', .5, 50), (20, 170, 42, '#e89a14', 0, 50), (16, 138, 38, '#f5b82e', .3, 50)):
        for i in range(n): t = TAU * (i + o) / n; a.fill(leaf(x + d * cos(t), y + d * sin(t), l - 50, w, t), c)
    a.fill(oval(x, y, 84, n=70), '#4a2a10'); a.fill(oval(x, y, 74, n=70), '#6b3f18')
    for i in range(190): t = i * 2.39996; d = 5.2 * math.sqrt(i); a.fill(oval(x + d * cos(t), y + d * sin(t), 2.5, n=7), ('#2f1808', '#a3641f')[i % 3 == 0])


def strawberry(a):
    def one(x, y, s, t):
        p = at(x, y, s, t); b = p(smooth(both([(0, -84), (70, -92), (116, -46), (104, 30), (58, 104), (0, 142)]))); a.fill(b, '#d42a33'); a.clip(b); a.fill(p(smooth([(40, -110), (140, -90), (140, 60), (40, 160), (10, 150), (70, 80), (88, 0), (74, -60)])), '#ad1c2a')
        for j in range(7):
            for i in range(-3, 4):
                u, v = i * 36 + (j % 2) * 18, -56 + j * 30; a.fill(p(smooth([(u, v - 8), (u + 4.6, v + 3), (u, v + 7), (u - 4.6, v + 3)], n=4)), '#f5c95a')
        a.end()
        for i in range(7): a.fill(at(*p([(0, -84)])[0], s, t)(leaf(0, 0, 76 - 10 * (i % 2), 28, pi * .02 + i * pi * .96 / 6, .15 if i < 3 else -.15)), ('#2f7a3d', '#3f9a4c')[i % 2])
        a.fill(p(ribbon(smooth([(0, -84), (-4, -120), (-26, -150)], False), lambda u: 9)), '#2f7a3d')
    one(372, 560, .86, .3); one(266, 700, 1.24, -.16)
    f = at(118, 840, .9)
    for i in range(5): a.fill(f(leaf(0, 0, 46, 40, TAU * i / 5 - .3)), '#f3c6d0'); 
    a.fill(f(oval(0, 0, 13)), '#e8a92c')


def toucan(a):
    a.fill(ribbon(smooth([(60, 850), (200, 836), (330, 856), (520, 820)], False), lambda t: 20 + 8 * t), '#6b4526')
    a.fill(smooth([(330, 800), (372, 800), (420, 960), (396, 1010), (366, 960)]), '#14202b')
    a.fill(smooth([(262, 500), (320, 490), (370, 540), (406, 640), (404, 750), (360, 836), (300, 838), (254, 780), (236, 690), (244, 600), (226, 560), (232, 520)]), '#1b2a38')
    a.fill(smooth([(240, 556), (276, 540), (312, 570), (308, 640), (270, 690), (240, 660), (238, 600)]), '#f6e3a8'); a.fill(smooth([(246, 664), (276, 690), (300, 664), (292, 700), (262, 706)]), '#c8352b')
    a.fill(smooth([(330, 610), (384, 640), (412, 740), (396, 850), (350, 790), (322, 700)]), '#0f1a24')
    bk = smooth([(246, 502), (190, 470), (120, 478), (76, 524), (64, 580), (84, 572), (120, 562), (190, 560), (246, 554)]); a.fill(bk, '#f0941f'); a.clip(bk); a.fill(smooth([(250, 536), (180, 534), (110, 540), (60, 590), (120, 590), (250, 570)]), '#c96a12'); a.fill(oval(72, 562, 32), '#1b2a38'); a.fill(smooth([(250, 496), (190, 462), (130, 466), (170, 484), (246, 514)]), '#f5c33c'); a.end()
    a.fill(oval(276, 530, 22), '#2f9ac0'); a.fill(oval(276, 530, 12), '#0a1118'); a.fill(oval(280, 526, 4), '#fff')
    for x in (292, 330): a.fill(box(x - 9, 832, 8, 26, 4), '#5b7488'); a.fill(box(x + 3, 832, 8, 26, 4), '#5b7488')
    for x, y, t in ((96, 842, -2.4), (150, 838, 2.2), (120, 840, -.9), (440, 830, -2)): a.fill(leaf(x, y, 62, 27, t, .2), '#2f7a4a')


def fox(a):
    a.fill(land((-300, 930), (60, 920), (240, 900), (420, 906)), '#d9e5ea')
    t = smooth([(390, 900), (470, 840), (500, 740), (470, 650), (420, 620), (430, 690), (400, 760), (350, 830)]); a.fill(t, '#c9581c'); a.clip(t); a.fill(smooth([(400, 600), (520, 600), (520, 720), (450, 700), (420, 730), (400, 690)]), '#f6ead8'); a.end()
    a.fill(smooth([(u + 300, v) for u, v in both([(0, 640), (70, 690), (106, 790), (118, 890), (70, 920), (0, 922)])]), '#d9671f')
    a.fill(smooth([(u + 300, v) for u, v in both([(0, 690), (44, 700), (56, 780), (34, 860), (0, 880)])]), '#f6ead8')
    for s in (1, -1):
        p = at(300, 590, 1, 0, s); a.fill(p(box(8, 250, 36, 80, 16)), '#4a2414'); a.fill(p([(34, -70), (106, -164), (126, -30)]), '#d9671f'); a.fill(p([(62, -72), (100, -134), (110, -46)]), '#4a2414')
    p = at(300, 590); a.fill(p(smooth(both([(0, -92), (62, -86), (124, -36), (140, 24), (84, 62), (34, 110), (0, 122)]))), '#e0742a')
    for s in (1, -1): q = at(300, 590, 1, 0, s); a.fill(q(smooth([(4, 40), (40, 8), (96, 0), (138, 26), (84, 62), (34, 110), (2, 122)])), '#f6ead8'); a.fill(q(oval(56, -8, 12, 14)), '#1f120a'); a.fill(q(oval(60, -13, 4)), '#fff')
    a.fill(p(smooth([(-18, 90), (0, 84), (18, 90), (8, 108), (0, 112), (-8, 108)])), '#1f120a')
    for x, y, h in ((60, 930, 60), (82, 934, 84), (100, 930, 52), (404, 930, 50)): a.fill(leaf(x, y, h, 12, -pi / 2 + (x - 80) * .01, .1), '#7f9fa8')


def hummingbird(a):
    a.fill(smooth([(330, 470), (420, 400), (520, 380), (480, 470), (400, 540), (340, 560)]), '#1b6f7c')
    for i in range(5): a.fill(leaf(318, 560, 190 - i * 18, 34, -.95 + i * .2, .2), ('#1f8a8a', '#176a74')[i % 2])
    for i in range(4): a.fill(leaf(322, 690, 150 - i * 14, 28, 1.0 + i * .2, .1), ('#1f4f8f', '#17396b')[i % 2])
    a.fill(smooth([(190, 500), (232, 484), (268, 506), (290, 560), (330, 620), (356, 700), (330, 740), (276, 700), (238, 630), (214, 560), (194, 536)]), '#1f9a6a')
    a.fill(smooth([(204, 548), (226, 560), (250, 630), (290, 700), (330, 738), (276, 706), (236, 640)]), '#d9ead0'); a.fill(smooth([(196, 536), (232, 530), (256, 566), (246, 612), (224, 590)]), '#c8266a')
    for i in range(5): a.fill(leaf(290, 570, 200 - i * 20, 36, -1.35 + i * .2, .25), ('#26a59a', '#1b7f88', '#2fbfa8')[i % 3])
    a.fill(ribbon(smooth([(200, 514), (150, 528), (92, 566)], False), lambda t: 7 * (1 - t) + 1.6), '#22303c'); a.fill(oval(222, 510, 7), '#0a1118'); a.fill(oval(224, 508, 2.3, n=10), '#fff')
    a.fill(ribbon(smooth([(60, 700), (80, 820), (150, 1010)], False), lambda t: 7), '#2f7a4a')
    for i in range(5): a.fill(leaf(62, 690, 96, 46, -1.5 + (i - 2) * .55, .1), ('#d9366a', '#b8245a')[i % 2])
    a.fill(oval(64, 676, 15), '#f0b13c'); a.fill(leaf(92, 850, 110, 44, -.5, .3), '#2f7a4a'); a.fill(leaf(108, 900, 90, 38, 2.6, .3), '#3f9a5c')


def lemon(a):
    a.fill(ribbon(smooth([(520, 440), (410, 500), (300, 520), (200, 580)], False), lambda t: 13 - 8 * t), '#5a4322')
    for x, y, l, w, t in ((400, 502, 150, 62, 2.5), (360, 510, 130, 54, -2.2), (260, 536, 130, 54, 2.9), (214, 572, 110, 46, 2.1), (310, 520, 120, 50, -1.2), (420, 500, 120, 52, 1.1)): a.fill(leaf(x, y, l, w, t, .2), ('#2f7a3d', '#1f5f30')[int(x) % 4 == 0]); a.line([(x, y), (x + l * .8 * cos(t + .1), y + l * .8 * sin(t + .1))], '#8fc08a', 1.4)
    def one(x, y, s, t):
        p = at(x, y, s, t); b = p(smooth(both([(0, -104), (16, -92), (58, -70), (82, -10), (72, 46), (34, 86), (18, 104), (0, 118)]))); a.fill(b, '#f2bd1d'); a.clip(b); a.fill(p(smooth([(30, -100), (100, -60), (100, 60), (40, 130), (10, 120), (52, 50), (62, -20)])), '#d99a0c'); r = random.Random(int(x))
        for _ in range(22): a.fill(p(oval(r.uniform(-70, 60), r.uniform(-70, 80), 1.8, n=7)), '#c98a08')
        a.end(); a.fill(p(oval(-34, -26, 9, 22, .3)), '#fbe08a')
    a.line([(330, 522), (322, 570)], '#5a4322', 5); a.line([(214, 574), (190, 626)], '#5a4322', 4); one(320, 672, 1.18, .1); one(176, 706, .84, .25)
    x, y = 388, 852; a.fill(oval(x, y, 92, n=70), '#f2bd1d'); a.fill(oval(x, y, 82, n=70), '#fdf3cf')
    for i in range(9): t = TAU * i / 9; a.fill(smooth([(x + 10 * cos(t), y + 10 * sin(t)), (x + 70 * cos(t - .26), y + 70 * sin(t - .26)), (x + 76 * cos(t), y + 76 * sin(t)), (x + 70 * cos(t + .26), y + 70 * sin(t + .26))], n=5), '#f5cb3c')


def umbrella(a):
    r = random.Random(3)
    for _ in range(34):
        x, y = r.uniform(30, 410), r.uniform(450, 900)
        if not (130 < x and 520 < y < 940) or y < 560 - abs(x - 300) * -.1 and y < 520: a.line([(x, y), (x - 6, y + 22)], '#8fb5cf', 2.4)
    p = at(296, 690, 1, .18); R = 190
    cs = ('#a81f2c', '#d4343f', '#b8283a', '#d4343f', '#a81f2c'); xs = [-190, -128, -48, 48, 128, 190]
    for i in range(5):
        l, q = xs[i], xs[i + 1]; side = lambda x: smooth([(0, -150), (x * .62, -112), (x * .93, -50), (x, 12)], False)
        a.fill(p(side(l) + arc((l + q) / 2, 12, (q - l) / 2, pi, TAU, 14, ry=17) + side(q)[::-1]), cs[i])
    a.line(p([(0, -150), (0, -176)]), '#3a2a20', 6); a.line(p(smooth([(0, -2), (0, 180), (4, 214), (28, 226), (48, 208), (48, 190)], False)), '#3a2a20', 9)
    a.fill(oval(250, 944, 170, 12), '#bcd3e2'); a.fill(oval(360, 920, 60, 6), '#bcd3e2')


def kite(a):
    put = at(286, 620, 1.1, .36); T, B, L, R = (0, -160), (0, 190), (-118, -30), (118, -30); C = (0, -30)
    for q, c in (((T, L, C), '#d8382c'), ((T, R, C), '#f0a42c'), ((B, L, C), '#1f6fa8'), ((B, R, C), '#1f8a6a')): a.fill(put(q), c)
    for q in ((T, B), (L, R)): a.line(put(q), '#3a2a20', 3)
    m = smooth([put([B])[0], (230, 860), (170, 850), (150, 900), (80, 890), (20, 940)], False); a.line(m, '#3a2a20', 2)
    for i, c in ((12, '#d8382c'), (22, '#f0a42c'), (32, '#1f6fa8'), (41, '#1f8a6a')):
        x, y = m[min(i, len(m) - 1)]; a.fill([(x, y), (x - 24, y - 13), (x - 24, y + 11)], c); a.fill([(x, y), (x + 24, y - 11), (x + 24, y + 13)], c)
    a.line(smooth([put([C])[0], (380, 760), (420, 900), (520, 1010)], False), '#8d99a5', 1.6)
    for x, y, s in ((110, 560, 1), (390, 430, .7)):
        for dx, dy, q in ((0, 0, 20), (24, -8, 26), (52, 0, 20), (26, 6, 24)): a.fill(oval(x + dx * s, y + dy * s, q * s), '#d3e2ec')


def paperboat(a):
    a.fill(sea(826, 7, 40), '#a9d3e2')
    def boat(x, y, s, t, c):
        p = at(x, y, s, t); a.fill(p([(0, -130), (-66, 10), (66, 10)]), c[0]); a.fill(p([(0, -130), (0, 10), (66, 10)]), c[1]); a.fill(p([(-150, -34), (-60, -6), (0, 14), (0, 70), (-84, 70)]), c[2]); a.fill(p([(150, -34), (60, -6), (0, 14), (0, 70), (84, 70)]), c[1]); a.fill(p([(-60, -6), (0, -30), (60, -6), (0, 14)]), c[3])
    boat(118, 812, .42, -.08, ('#f0b13c', '#c98412', '#e09a20', '#f6cf7c')); boat(294, 766, 1.25, .07, ('#e0503c', '#b0301f', '#cc402c', '#f08a72'))
    a.fill(sea(852, 8, 38, 70), '#4fa3c0'); a.fill(sea(886, 7, 44, 20), '#2a7c9f'); a.fill(sea(922, 6, 50, 90), '#185a7a')


def windmill(a):
    x, y = 296, 620
    a.fill([(x - 46, 640), (x + 46, 640), (x + 76, 880), (x - 76, 880)], '#8a4a2c'); a.fill([(x + 8, 640), (x + 46, 640), (x + 76, 880), (x + 20, 880)], '#6b361e'); a.fill(smooth([(x - 54, 642), (x - 44, 594), (x, 566), (x + 44, 594), (x + 54, 642)], n=6), '#24384a')
    a.fill(box(x - 88, 790, 176, 12, 3), '#24384a'); a.fill(box(x - 15, 832, 30, 48, 14), '#24384a'); a.fill(box(x - 9, 720, 18, 26, 4), '#f5d98a'); 
    for i in range(4):
        p = at(x, y, 1, .42 + i * pi / 2); a.line(p([(0, 0), (0, -196)]), '#3a2a20', 6); a.fill(p([(4, -46), (44, -46), (44, -190), (4, -190)]), '#f3e6c8')
        for v in range(-190, -45, 24): a.line(p([(4, v), (44, v)]), '#8a5230', 2)
        for u in (4, 24, 44): a.line(p([(u, -46), (u, -190)]), '#8a5230', 2)
    a.fill(oval(x, y, 11), '#3a2a20')
    a.fill(land((-300, 886), (60, 880), (240, 866), (420, 876)), '#4a8a4a')
    for j, c in enumerate(('#d8382c', '#f0a42c', '#c2367a', '#d8382c')):
        yy = 894 + j * 19; a.fill(land((-300, yy), (60, yy - 4), (240, yy - 8), (420, yy - 2)), ('#3c7a40', '#326a38', '#2a5c30', '#224e28')[j])
        for i in range(52): a.fill(oval(-580 + i * 20 + j * 7, yy - 3 + 2 * sin(i), 6 + j * .9, 8 + j, n=14), c)


def olive(a):
    m = smooth([(520, 400), (410, 480), (320, 590), (260, 710), (190, 820), (110, 900)], False); a.fill(ribbon(m, lambda t: 11 - 7 * t), '#6b5230'); n = len(m)
    for k, i in enumerate(range(5, n, 3)):
        x, y = m[i]; d = math.atan2(m[min(i + 1, n - 1)][1] - m[i - 1][1], m[min(i + 1, n - 1)][0] - m[i - 1][0])
        for s in (1, -1): a.fill(leaf(x, y, 104 - k * 2.6, 25, d + s * (.72 + .1 * (k % 2)), -s * .2), ('#55733c', '#7f9a5a', '#3f5c2e')[(k + (s > 0)) % 3])
    a.fill(leaf(110, 900, 66, 20, 2.5), '#7f9a5a')
    for x, y, t, c in ((330, 690, .3, '#3c2a4a'), (232, 690, -.2, '#66803a'), (372, 612, .5, '#66803a'), (262, 810, .2, '#3c2a4a'), (290, 560, -.4, '#3c2a4a')): a.line([(x, y - 30), (x + 12, y - 58)], '#6b5230', 3); p = at(x, y, 1, t); a.fill(p(oval(0, 0, 24, 33)), c); a.fill(p(oval(-8, -10, 5, 10, .2)), '#a9a0b8' if c[1] == '3' else '#b5c98a')


def maple(a):
    half = [(0, -170), (22, -120), (46, -132), (38, -70), (78, -104), (88, -80), (134, -88), (116, -52), (132, -38), (70, 14), (78, 36), (10, 30)]
    def one(x, y, s, t, c, d, v):
        p = at(x, y, s, t); a.fill(p(half + [(-u, w) for u, w in half[::-1][:-1]]), c); a.fill(p(half + [(0, 30)]), d)
        for q in ((0, -150), (100, -74), (-100, -74), (62, 26), (-62, 26)): a.line(p([(0, 26), q]), v, 2.4 * s)
        a.line(p(smooth([(0, 26), (4, 74), (-10, 120)], False)), v, 5 * s)
    one(372, 470, .56, .5, '#e89a1f', '#cc7f10', '#8a4a0c'); one(290, 680, 1.28, -.3, '#cf3a1f', '#ad2a16', '#6b1508'); one(118, 850, .5, -.9, '#e0701f', '#c05812', '#8a3a0c'); one(392, 880, .62, .8, '#b8242a', '#961a20', '#5c0e12')


def swan(a):
    a.fill(sea(850, 4, 40), '#a3cfd8')
    a.fill(smooth([(160, 800), (196, 760), (270, 744), (350, 730), (440, 680), (520, 660), (500, 760), (430, 850), (300, 880), (200, 868)]), '#c9d3e0')
    a.fill(ribbon(smooth([(196, 830), (166, 760), (196, 680), (232, 620), (224, 556), (180, 540), (150, 566)], False), lambda t: 54 - 30 * min(1, t * 1.3)), '#dfe6ee')
    for i in range(6): a.fill(leaf(230 + i * 16, 836 - i * 6, 230 - i * 14, 62, -.5 + i * .07, .12), ('#9fb0c6', '#b9c6d6', '#8598b2')[i % 3])
    a.fill(oval(168, 556, 25, 20, -.5), '#dfe6ee'); a.fill(smooth([(154, 552), (126, 582), (112, 604), (136, 600), (160, 578)]), '#e0701f'); a.fill(smooth([(160, 544), (146, 560), (152, 574), (166, 562)]), '#16222f'); a.fill(oval(172, 550, 3.6), '#16222f')
    a.fill(sea(872, 4, 36, 60), '#4f9fb5'); a.fill(sea(906, 4, 44), '#2b7a92')
    for w in (100, 150, 200): a.line(oval(300, 886, w, w * .1, n=60)[:31], '#d6ecf1', 1.8)
    for x, y, s in ((84, 914, 1), (170, 938, .8)):
        a.fill([(x + (u - x), y + (v - y) * .3) for u, v in slice_(x, y, 0, 46 * s, -.3, TAU - .8)], '#2f7a4a')
    for i in range(7): a.fill(leaf(84, 908, 32, 15, -pi / 2 + (i - 3) * .42), ('#d9487a', '#f08aac')[i % 2])


def rickshaw(a):
    a.fill([(-620, 912), (500, 912), (500, 920), (-620, 920)], '#9aa5ae')
    body = smooth([(104, 850), (110, 790), (140, 756), (170, 748)], False, 6) + [(206, 748), (222, 830), (300, 830), (300, 746), (520, 746), (520, 876), (110, 876)]
    a.fill(body, '#1f7a4a'); a.fill([(300, 800), (520, 800), (520, 816), (300, 816)], '#f0b13c'); a.fill([(110, 850), (520, 850), (520, 876), (110, 876)], '#155c36')
    a.fill(smooth([(168, 626), (200, 582), (300, 566), (420, 566), (520, 590)], False) + [(520, 640), (164, 640)], '#f0b424'); a.fill([(166, 628), (520, 628), (520, 642), (162, 642)], '#c98a10')
    a.line([(176, 640), (150, 752)], '#22303c', 6); a.line([(300, 640), (300, 750)], '#22303c', 6); a.fill([(182, 644), (292, 644), (292, 740), (160, 740)], '#cfe3ec'); a.fill([(200, 644), (230, 644), (206, 740), (176, 740)], '#eaf4f8')
    a.fill([(316, 644), (520, 644), (520, 746), (316, 746)], '#3a2a20'); a.fill(box(336, 690, 200, 60, 12), '#a8332a')
    a.fill(oval(128, 800, 17), '#22303c'); a.fill(oval(127, 800, 12), '#fbe6a0'); a.line([(206, 748), (192, 700), (170, 690)], '#22303c', 6)
    for x in (150, 396): a.fill(oval(x, 880, 39), '#1b242c'); a.fill(oval(x, 880, 19), '#a9b4bd'); a.fill(oval(x, 880, 7), '#1b242c')
    a.fill(smooth([(98, 872), (108, 838), (150, 828), (192, 838), (202, 872), (188, 872), (150, 842), (112, 872)], n=5), '#f0b424')
    for i, c in enumerate(('#d9366a', '#f0941f', '#d9366a', '#f0941f', '#d9366a', '#f0941f')): a.fill(oval(188 + i * 21, 650 + 12 * sin(pi * i / 5), 9), c)


def mango(a):
    a.line(smooth([(480, 420), (400, 480), (330, 520)], False), '#5a4322', 9)
    for l, t in ((210, 2.7), (190, 2.1), (170, -2.7), (180, 1.2), (150, .5)): a.fill(leaf(352, 510, l, 50, t, .25), ('#2f7a3d', '#1f5f30')[int(l) % 20 == 0]); a.line([(352, 510), (352 + l * .8 * cos(t + .12), 510 + l * .8 * sin(t + .12))], '#8fc08a', 1.5)
    def one(x, y, s, t):
        p = at(x, y, s, t); b = p(smooth([(0, -130), (62, -110), (104, -40), (104, 50), (58, 128), (-14, 150), (-70, 112), (-92, 40), (-76, -50), (-44, -108)])); a.fill(b, '#eda21c'); a.clip(b); a.fill(p(smooth([(-20, -150), (120, -140), (140, 40), (90, 60), (70, -20), (20, -80)])), '#d8502c'); a.fill(p(smooth([(40, -150), (140, -140), (140, 10), (110, 0), (84, -70)])), '#b8342a'); a.fill(p(smooth([(-90, 40), (-40, 110), (40, 130), (80, 90), (60, 170), (-80, 170)])), '#c97f10'); a.end(); a.fill(p(oval(-46, -30, 10, 30, .2)), '#f8d27a')
    a.line([(332, 520), (320, 580)], '#5a4322', 5); a.line([(352, 512), (430, 600)], '#5a4322', 5); one(424, 690, .9, -.25); one(292, 724, 1.2, .2)


def guitar(a):
    p = at(286, 760, 1.06, .42)
    a.fill(p([(-15, -60), (15, -60), (12, -380), (-12, -380)]), '#4a2c1a'); a.fill(p(smooth([(-20, -376), (20, -376), (26, -410), (22, -456), (0, -464), (-22, -456), (-26, -410)], n=5)), '#2f1a0e')
    b = smooth(both([(0, -110), (52, -106), (82, -66), (72, -14), (70, 10), (108, 60), (108, 130), (62, 176), (0, 184)])); a.fill(p(b), '#8a4216'); a.fill(p([(u * .94, 36 + (v - 36) * .95) for u, v in b]), '#d98a2c'); a.clip(p([(u * .94, 36 + (v - 36) * .95) for u, v in b])); a.fill(p(smooth([(30, -130), (130, -130), (130, 200), (20, 200), (76, 120), (60, 20), (64, -50)])), '#b86c1c'); a.end()
    a.fill(p([(-15, -60), (15, -60), (15, -8), (-15, -8)]), '#4a2c1a')
    a.fill(p(oval(0, 10, 39)), '#8a4216'); a.fill(p(oval(0, 10, 32)), '#1f1008'); a.fill(p(box(-44, 110, 88, 15, 5)), '#2f1a0e')
    for i in range(6): u = -10 + i * 4; a.line(p([(u * 1.5, 116), (u * .8, -378)]), '#f3e6c8', 1.1)
    for i in range(11): v = -370 + 290 * (1 - .9 ** i) * 1.45; a.line(p([(-14, v), (14, v)]), '#c9a36a', 1.6)
    for s in (-1, 1):
        for k in range(3): a.fill(p(box(s * 30 - 6, -450 + k * 24, 12, 10, 4)), '#c9a36a')


def camera(a):
    p = at(296, 690, 1.12, -.1); a.line(smooth([(150, 640), (60, 600), (70, 480), (220, 440), (380, 470), (440, 590)], False), '#8a4a2c', 9)
    a.fill(p(smooth([(-60, -108), (-44, -142), (44, -142), (60, -108)], n=3)), '#3a4650'); a.fill(p(box(-34, -134, 68, 22, 4)), '#1b242c'); a.fill(p(box(-142, -122, 46, 18, 5)), '#8d99a5'); a.fill(p(box(92, -126, 34, 20, 5)), '#c8352b')
    a.fill(p(box(-166, -108, 332, 212, 22)), '#22303c'); a.fill(p(box(-166, -54, 332, 104)), '#b5613a'); a.fill(p(box(-166, -62, 332, 9)), '#c9d1d8'); a.fill(p(box(-166, 48, 332, 9)), '#c9d1d8')
    for q, c in ((94, '#c9d1d8'), (86, '#1b242c'), (70, '#3a4650'), (58, '#10171d'), (44, '#1f4f7a'), (28, '#2f7fb0')): a.fill(p(oval(0, 0, q, n=60)), c)
    a.fill(p(oval(-15, -17, 11)), '#d6ecf7'); a.fill(p(oval(13, 15, 5)), '#8cc4e0'); a.fill(p(box(104, -94, 44, 24, 4)), '#d6ecf7'); a.fill(p(oval(-130, -82, 9)), '#f0b13c')
    for i in range(12): a.line(p([(86 * cos(TAU * i / 12), 86 * sin(TAU * i / 12)), (77 * cos(TAU * i / 12), 77 * sin(TAU * i / 12))]), '#c9d1d8', 2)


def cat(a):
    a.fill(ribbon(smooth([(380, 870), (460, 880), (470, 790), (420, 740), (400, 690), (430, 650)], False), lambda t: 32 - 8 * t), '#2b3340')
    a.fill(smooth([(u + 290, v) for u, v in both([(0, 620), (64, 660), (112, 760), (128, 870), (92, 918), (0, 922)])]), '#38424f')
    for s in (1, -1): p = at(290, 570, 1, 0, s); a.fill(p([(26, -76), (88, -138), (106, -34)]), '#38424f'); a.fill(p([(50, -78), (82, -110), (92, -50)]), '#d98a94'); a.fill(p(oval(42, 340, 34, 19)), '#4a5665')
    p = at(290, 570); a.fill(p(smooth(both([(0, -84), (60, -78), (108, -30), (106, 32), (62, 76), (0, 88)]))), '#38424f')
    for s in (1, -1):
        q = at(290, 570, 1, 0, s); a.fill(q(oval(47, -6, 25, 23)), '#e8b92c'); a.fill(q(oval(47, -6, 8, 20)), '#0c1116'); a.fill(q(oval(51, -14, 4)), '#fff'); a.fill(q(oval(17, 42, 21, 16)), '#5b6878')
        for k in range(3): a.line(q([(30, 38 + k * 7), (118, 22 + k * 15)]), '#8d99a5', 1.4)
    a.fill(p([(-10, 24), (10, 24), (0, 36)]), '#d98a94'); a.fill(smooth([(u + 290, v) for u, v in both([(0, 672), (34, 690), (40, 750), (0, 790)])]), '#e9edf1')
    a.fill(ribbon(smooth([(212, 640), (290, 668), (368, 640)], False), lambda t: 15), '#c8352b'); a.fill(oval(290, 676, 13), '#f0b13c')
    for x, y, q in ((96, 880, 42),): a.fill(oval(x, y, q), '#c8352b'); [a.line(arc(x + d, y, q * .96, -.95, .95, ry=q * .96) if d < 0 else arc(x, y + d, q * .8, .3, pi - .3), '#8f1f1a', 2.6) for d in (-50, -34, -18, -12, 2)]
    a.line(smooth([(70, 916), (30, 926), (-30, 914), (-90, 926)], False), '#c8352b', 3)
    a.fill([(-620, 922), (500, 922), (500, 926), (-620, 926)], '#b9c4cd')


def hibiscus(a):
    x, y = 300, 660
    for l, w, t in ((240, 120, 2.5), (220, 110, .9), (220, 110, -2.4)): a.fill(leaf(x, y, l, w, t, .15), '#23663c'); a.line([(x, y), (x + l * .9 * cos(t + .1), y + l * .9 * sin(t + .1))], '#6fae7a', 2)
    for i in range(5):
        p = at(x, y, 1.02, -.4 + TAU * i / 5); b = p(smooth([(0, 6), (44, -40), (92, -100), (88, -160), (40, -186), (4, -172), (-36, -188), (-82, -158), (-88, -100), (-42, -40)])); a.fill(b, ('#d42a50', '#e23c60', '#c92348')[i % 3]); a.clip(b)
        for u in (-54, -28, 0, 28, 54): a.line(p(smooth([(0, 0), (u * .7, -80), (u * 1.3, -170)], False)), '#a81a3c', 1.7)
        a.fill(p(oval(0, 0, 44, 60)), '#8a1230'); a.end()
    m = smooth([(x, y), (x - 50, y - 34), (x - 112, y - 50), (x - 168, y - 96)], False); a.fill(ribbon(m, lambda t: 13 - 5 * t), '#f0a42c'); r = random.Random(2)
    for i in range(22): px, py = m[min(len(m) - 1, 13 + i // 2)]; u = r.uniform(0, TAU); a.line([(px, py), (px + 15 * cos(u), py + 15 * sin(u))], '#f0a42c', 1.5); a.fill(oval(px + 16 * cos(u), py + 16 * sin(u), 3.4, n=10), '#f6c83c')
    for k in range(4): a.fill(oval(x - 172 + k * 9, y - 104 - k * 5 + 8 * (k % 2), 5), '#8a1230')


def pineapple(a):
    x, y = 300, 744
    for l, w, t, c in ((210, 40, -2.3, '#2b6b3c'), (210, 40, -.84, '#2b6b3c'), (240, 44, -2.0, '#3a8550'), (240, 44, -1.14, '#3a8550'), (256, 46, -1.57, '#2b6b3c'), (180, 42, -1.84, '#4fa066'), (180, 42, -1.3, '#4fa066'), (130, 38, -2.2, '#3a8550'), (130, 38, -.94, '#3a8550'), (130, 40, -1.57, '#5cb074')): a.fill(leaf(x, y - 116, l, w, t, .2 if t > -1.5 else -.2 if t < -1.6 else 0), c)
    b = smooth([(u + x, v + y) for u, v in both([(0, -140), (74, -126), (116, -50), (118, 60), (84, 150), (0, 176)])]); a.fill(b, '#e39a1c'); a.clip(b)
    for j in range(-2, 11):
        for i in range(-4, 5):
            u, v = x + i * 44 + (j % 2) * 22, y - 130 + j * 33; a.fill([(u, v - 30), (u + 19, v), (u, v + 30), (u - 19, v)], '#f2b838' if u < x + 40 else '#d98a14'); a.fill([(u, v - 9), (u + 6, v + 4), (u - 6, v + 4)], '#8a4a0c')
    a.end()


def ladybird(a):
    b = smooth([(40, 1010), (120, 860), (240, 740), (400, 660), (560, 640), (520, 800), (420, 930), (260, 1040)]); a.fill(b, '#3a8550'); a.clip(b); a.fill(smooth([(40, 1010), (200, 880), (360, 760), (560, 640), (600, 1040), (60, 1060)]), '#2b6b3c'); a.end(); a.line(smooth([(40, 1010), (200, 880), (360, 760), (560, 640)], False), '#8fc99a', 3)
    for i in range(4): x, y = 150 + i * 70, 922 - i * 54; a.line(smooth([(x, y), (x + 10, y - 50), (x + 50, y - 84)], False), '#5cae70', 1.8); a.line(smooth([(x, y), (x + 50, y + 10), (x + 100, y - 4)], False), '#5cae70', 1.8)
    p = at(276, 660, 1.12, -.72)
    for s in (1, -1):
        for u in (-46, 2, 46): a.line(p([(u, s * 80), (u + 8, s * 124), (u + 26, s * 140)]), '#16181c', 7)
        a.line(p(smooth([(126, s * 18), (158, s * 30), (172, s * 54)], False)), '#16181c', 4); a.fill(p(oval(172, s * 56, 6)), '#16181c')
    a.fill(p(oval(104, 0, 40, 46)), '#16181c'); [a.fill(p(oval(112, s * 26, 12, 10)), '#f3f0e6') for s in (1, -1)]
    sh = p(oval(0, 0, 114, 100, n=80)); a.fill(sh, '#d4281f'); a.clip(sh); a.fill(p([(-130, 0), (130, 0), (130, 120), (-130, 120)]), '#b01c18'); a.fill(p(oval(104, 0, 30, 60)), '#16181c')
    for s in (1, -1):
        for u, v, q in ((44, 50, 19), (-16, 36, 21), (-10, 82, 15), (-70, 46, 17)): a.fill(p(oval(u, s * v, q)), '#16181c')
    a.end(); a.line(p([(-114, 0), (84, 0)]), '#16181c', 4.5); a.fill(p(oval(20, -66, 22, 7, .25)), '#f07a6a')


def hills(a):
    a.fill(oval(276, 606, 78, n=70), '#e8622c')
    def ridge(seed, base, high, c):
        r = random.Random(seed); ph = [r.uniform(0, TAU) for _ in range(4)]
        a.fill([(-620, 1040)] + [(x, base - high * (.5 * sin(x / 92 + ph[0]) + .3 * sin(x / 41 + ph[1]) + .12 * sin(x / 17 + ph[2]) + .7 * max(0, min(1, (x + 40) / 440)))) for x in range(-620, 500, 7)] + [(500, 1040)], c)
    for i, c in enumerate(('#f4cdb5', '#e5a594', '#c27a84', '#8f5474', '#5a3560', '#2e1f45')): ridge(20 + i, 700 + i * 50, 60 - i * 4, c)
    for x, y, s in ((150, 560, 1), (182, 540, .75), (120, 536, .6)): a.line([(x - 15 * s, y - 7 * s), (x - 5 * s, y - 9 * s), (x, y), (x + 5 * s, y - 9 * s), (x + 15 * s, y - 7 * s)], '#3a2a40', 2.6)


WHITE = dict(flamingo=('Flamingo', '#e85a8c', flamingo), sail=('Sailboat', '#c8352b', sail), fuji=('Fuji', '#27476e', fuji), sakura=('Blossom', '#e8709c', sakura), monstera=('Monstera', '#1f6b42', monstera),
    giraffe=('Giraffe', '#e3a04a', giraffe), elephant=('Elephant', '#6b829e', elephant), penguin=('Penguins', '#1f2e3f', penguin), pagoda=('Pagoda', '#b3261e', pagoda), bicycle=('Bicycle', '#1f8a7a', bicycle),
    teapot=('Tea', '#24708f', teapot), pines=('Pines', '#1d4f4c', pines), lavender=('Lavender', '#8460cc', lavender), sunflower=('Sunflower', '#e89a14', sunflower), strawberry=('Strawberry', '#d42a33', strawberry),
    toucan=('Toucan', '#f0941f', toucan), fox=('Fox', '#e0742a', fox), hummingbird=('Hummingbird', '#1f9a6a', hummingbird), lemon=('Lemons', '#f2bd1d', lemon),
    umbrella=('Umbrella', '#d4343f', umbrella), kite=('Kite', '#1f6fa8', kite), paperboat=('Paper boats', '#e0503c', paperboat), windmill=('Windmill', '#8a4a2c', windmill), olive=('Olives', '#55733c', olive),
    maple=('Maple', '#cf3a1f', maple), swan=('Swan', '#9fb0c6', swan), rickshaw=('Rickshaw', '#f0b424', rickshaw), mango=('Mango', '#eda21c', mango), guitar=('Guitar', '#d98a2c', guitar),
    camera=('Camera', '#b5613a', camera), cat=('Cat', '#38424f', cat), hibiscus=('Hibiscus', '#d42a50', hibiscus), pineapple=('Pineapple', '#e39a1c', pineapple),
    ladybird=('Ladybird', '#d4281f', ladybird), hills=('Hills', '#c27a84', hills))


if __name__ == '__main__':
    only = sys.argv[2:]; total = 0
    for name, (label, tint, draw) in {**BLACK, **WHITE}.items():
        if only and name not in only: continue
        for size, w, h, k in (('cover', 411, 960, 1), ('inner', 780, 866, .98)):
            a = Page(w, h, k, name in WHITE); draw(a); edge = a.turned()
            lines = ['S|%d|%d' % (w, h), 'R|' + edge] + ['P|%s|%s|%g|%g|%d|0|0|%s' % m[1:] if m[0] == 'P' else '|'.join(m) for m in a.marks]
            text = '\n'.join(lines) + '\n'; total += len(text); body = markup(a.marks, name + size[0])
            svg = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %d %d"><rect width="%d" height="%d" fill="%s"/>%s</svg>' % (w, h, w, h, '#fff' if name in WHITE else '#000', body)
            if len(sys.argv) > 1 and sys.argv[1] != '-':
                open(os.path.join(sys.argv[1], '%s_%s.svg' % (name, size)), 'w').write(svg.replace('</svg>', '<path d="%s" fill="none" stroke="#f0f" stroke-width="1.5" class="e"/></svg>' % edge))
            if len(sys.argv) > 1 and sys.argv[1] != '-' and not os.environ.get('KEEP'): continue
            open('app/src/main/assets/walls/%s_%s.txt' % (name, size), 'w').write(text)
            json.dump(dict(back=body, front='', bright=edge), open('site/walls/%s_%s.json' % (name, size), 'w'), separators=(',', ':'))
            if size == 'cover': open('site/walls/%s.svg' % name, 'w').write(svg)
    print(total // 1024, 'KB')
