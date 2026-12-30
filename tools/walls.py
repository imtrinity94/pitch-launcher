#!/usr/bin/env python3
"""Draws the 0.8.12 wallpapers: files for the app (assets/walls/*.txt) and for the website (site/walls/*.svg, *.json).

Everything is drawn in the cover screen's frame, 411 by 960, and kept in its lower right corner. The inner screen
shows the same drawing at the lower right of 780 by 866, so anything that touches an edge runs well past it.
Run it from the repository's folder: python3 tools/walls.py [folder for a preview]
"""
import json, math, os, random, sys

TAU = math.tau


def area(p):
    return sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(p, p[1:] + p[:1])) / 2


def smooth(p, closed=True, n=9):
    """A soft curve through the points."""
    out, c = [], len(p)
    for i in range(c if closed else c - 1):
        q = [p[(i + j) % c] if closed else p[min(max(i + j, 0), c - 1)] for j in (-1, 0, 1, 2)]
        for s in range(n):
            t = s / n
            out.append(tuple(.5 * (2 * q[1][d] + (q[2][d] - q[0][d]) * t + (2 * q[0][d] - 5 * q[1][d] + 4 * q[2][d] - q[3][d]) * t * t + (3 * q[1][d] - q[0][d] - 3 * q[2][d] + q[3][d]) * t ** 3) for d in (0, 1)))
    return out if closed else out + [p[-1]]


def oval(x, y, a, b=None, turn=0, n=56):
    b = b or a; c, s = math.cos(turn), math.sin(turn)
    return [(x + a * math.cos(t) * c - b * math.sin(t) * s, y + a * math.cos(t) * s + b * math.sin(t) * c) for t in (TAU * i / n for i in range(n))]


def ribbon(mid, wide):
    """A band along the line [mid], as wide as [wide] says at each part of the way."""
    left, right = [], []
    for i, (x, y) in enumerate(mid):
        a, b = mid[max(i - 1, 0)], mid[min(i + 1, len(mid) - 1)]
        d = math.hypot(b[0] - a[0], b[1] - a[1]) or 1
        w = wide(i / (len(mid) - 1)) / 2; nx, ny = -(b[1] - a[1]) / d * w, (b[0] - a[0]) / d * w
        left.append((x + nx, y + ny)); right.append((x - nx, y - ny))
    return left + right[::-1]


def leaf(x, y, long, wide, turn, bend=0.0):
    mid = []
    for i in range(17):
        t = i / 16; u = turn + bend * t
        mid.append((x + math.cos(u) * long * t, y + math.sin(u) * long * t))
    return ribbon(mid, lambda t: wide * math.sin(math.pi * t ** .8) ** 1.0)


class Art:
    def __init__(self, w, h, k):
        self.w, self.h, self.k, self.marks, self.edge = w, h, k, [], []

    def d(self, p, closed=True):
        q = [(self.w - (411 - x) * self.k, self.h - (960 - y) * self.k) for x, y in p]
        return 'M' + 'L'.join('%g,%g' % (round(x, 1), round(y, 1)) for x, y in q) + ('Z' if closed else '')

    def fill(self, p, colour, alpha=1, edge=False):
        self.marks.append(('P', colour, 'none', 1, alpha, 0, self.d(p)))
        if edge: self.ink(p)

    def ink(self, p):
        """Text over this part is printed in the other ink. All parts turn the same way, so they add up."""
        self.edge.append(self.d(p if area(p) > 0 else p[::-1]))

    def line(self, p, colour, width=1.4, alpha=1):
        self.marks.append(('P', 'none', colour, round(width * self.k, 2), alpha, 1, self.d(p, False)))

    def clip(self, p): self.marks.append(('C', self.d(p)))
    def end(self): self.marks.append(('E',))

    def stars(self, seed, n=26, low=560):
        r = random.Random(seed)
        for _ in range(n): self.fill(oval(r.uniform(-330, 405), r.uniform(120, low), r.choice((.6, .8, 1.2)), n=8), '#fff', r.choice((.35, .5, .8)))


def moon(a):
    a.stars(4)
    disc = oval(330, 640, 196, n=120); a.fill(disc, '#e9e4d8', edge=True); a.clip(disc)
    a.fill(oval(382, 690, 200), '#dcd5c5'); a.fill(oval(420, 735, 196), '#cfc6b3')
    for x, y, r in ((236, 560, 30), (300, 520, 17), (352, 585, 40), (218, 660, 19), (290, 668, 27), (384, 500, 15), (330, 752, 33), (250, 742, 15), (398, 690, 24), (196, 604, 8), (284, 596, 8), (268, 795, 11)):
        a.fill(oval(x, y, r, r * .94), '#bdb39d'); a.fill(oval(x + r * .13, y + r * .15, r * .84, r * .78), '#d3cbb9')
    a.end()


def aurora(a):
    a.stars(9, 30, 520)
    base = [(-520, 900), (-300, 850), (-120, 842), (20, 822), (130, 760), (196, 668), (262, 616), (340, 560), (430, 430), (520, 380)]
    tall = ((150, '#0c5c4a'), (112, '#17a673'), (74, '#46dd97'), (40, '#a5f5c5'))
    low = smooth(base, False)
    for up, c in tall:
        top = [(x + 14 * math.sin(i / 5.0), y - up * (.72 + .28 * math.sin(i / 3.7 + up / 40)) * (.5 + max(0, min(1, x / 411)) * .75)) for i, (x, y) in enumerate(low)]
        a.fill(low + top[::-1], c, edge=c == '#46dd97')
    second = smooth([(x + 60, y + 104) for x, y in base], False)
    for up, c in ((74, '#3d2a78'), (46, '#7d5be0'), (22, '#c3adff')):
        a.fill(second + [(x, y - up * (.75 + .25 * math.sin(i / 4.1))) for i, (x, y) in enumerate(second)][::-1], c, edge=c == '#7d5be0')
    r = random.Random(2)
    ground = [(-560, 1000), (-560, 925)]
    x = -560
    while x < 470:
        h = r.uniform(26, 74) + max(0, x - 200) * .22; w = h * .32; y = 938 - max(0, x - 60) * .06
        ground += [(x, y), (x + w * .28, y - h * .3), (x + w * .18, y - h * .32), (x + w * .5, y - h), (x + w * .82, y - h * .32), (x + w * .72, y - h * .3), (x + w, y)]
        x += w * r.uniform(.8, 1.5)
    a.fill(ground + [(480, 1000)], '#05120f')


def jelly(a):
    a.stars(3, 16, 620)
    for i in range(9):
        x = 216 + i * 21
        a.line(smooth([(x + (i - 4) * 1.5 * j / 2 + 13 * math.sin(j * 1.05 + i * .7), 612 + j * (30 + (i * 7 % 5) * 5)) for j in range(9)], False), ('#7a3fd1', '#c55bd8', '#ff8fc7')[i % 3], 2.2)
    for i in range(4):
        x = 252 + i * 34
        a.fill(ribbon(smooth([(x + 16 * math.sin(j * .95 + i), 600 + j * 27) for j in range(9)], False), lambda t: 25 * (1 - t) ** .7 * (1 + .25 * math.sin(t * 44)) + 1), ('#ff9fd0', '#ffc2e0')[i % 2], edge=True)
    hem = [(182 + i * 236 / 48, 606 + 9 * math.sin(i / 48 * TAU * 6)) for i in range(49)]
    dome = [(300 + 118 * math.cos(t), 606 - 164 * math.sin(t) ** .82) for t in (math.pi * i / 40 for i in range(1, 40))]
    bell = hem + dome; a.fill(bell, '#ff74b8', edge=True); a.clip(bell)
    a.fill([(300 + (x - 300) * .78, 606 + (y - 606) * .84) for x, y in bell], '#ff95ca')
    for i in range(-4, 5): a.line(smooth([(300 + i * 6, 446), (300 + i * 21, 500), (300 + i * 28, 612)], False), '#e0509b', 1.4)
    a.fill(oval(258, 505, 15, 27, .5), '#ffd3ea')
    a.end()


def koi(a):
    for x, y, r in ((318, 660, 250), (318, 660, 205), (150, 868, 74), (150, 868, 46), (388, 432, 40)):
        a.line(oval(x, y, r, r * .92, n=90) + [(x + r, y)], '#12384a', 1.6)
    def fish(at, size, bend, colours, seed):
        x0, y0, turn = at; c, s = math.cos(turn), math.sin(turn)
        def put(p): return [(x0 + (x * c - y * s) * size, y0 + (x * s + y * c) * size) for x, y in p]
        mid = [(200 * (i / 40) ** 1.5, bend * math.sin((i / 40) ** 1.5 * 3.6)) for i in range(41)]
        wide = lambda t: 68 * max(0, math.sin(math.pi * t ** .62)) ** .6 * (1 - .3 * t) + 13 * t
        body = ribbon(mid, wide); ex, ey = mid[-1]
        for sg in (1, -1): a.fill(put(leaf(50, sg * 14 + bend * .75, 84, 34, sg * .95, sg * -.4)), colours[2], edge=True)
        for sg in (1, -1): a.fill(put(leaf(116, sg * 9 + bend * .85, 54, 20, sg * .75, sg * -.3)), colours[2], edge=True)
        for sg in (.42, -.42): a.fill(put(leaf(ex - 14, ey + bend * .1, 92, 40, sg - bend / 60, sg * .8)), colours[2], edge=True)
        a.fill(put(body), colours[0], edge=True); a.clip(put(body))
        r = random.Random(seed)
        for px, py, pr in ((34, 6, 27), (88, -12, 32), (140, 14, 25), (182, 0, 16)):
            yy = bend * math.sin(px / 200 * 3.6)
            a.fill(put(smooth([(px + pr * r.uniform(.8, 1.3) * math.cos(t), yy + py + pr * r.uniform(.6, 1) * math.sin(t)) for t in (TAU * i / 8 for i in range(8))])), colours[1])
        a.end()
        a.line(put(smooth([(x, y) for x, y in mid[12:35:3]], False)), colours[3], 2)
        for sg in (1, -1): a.fill(put(oval(20, sg * 17 + bend * .3, 3.6)), '#101418')
    fish((222, 500, 1.02), 1.16, 22, ('#fff1e2', '#ff6a2b', '#ffd2b0', '#e2541a'), 5)
    fish((398, 838, 3.5), .8, -18, ('#ffb03a', '#ff7a1f', '#ffd592', '#e2681a'), 8)


def comet(a):
    a.stars(12, 44, 900)
    hx, hy = 214, 742
    def tail(spread, lean):
        # Widest just behind the head, then nearly straight to the corner far outside.
        return ribbon([(hx - 20 + 34 * i + lean * i, hy + 22 - 37 * i - lean * i * i * .06) for i in range(0, 17)], lambda t: spread * (min(1, t * 9) ** .5) * (1 + 1.5 * t) + .1)
    for spread, lean, c, e in ((104, 0, '#142c54', 0), (80, 0, '#2563b8', 0), (57, 0, '#58abef', 1), (33, 0, '#c4e8ff', 1)):
        a.fill(tail(spread, lean), c, edge=bool(e))
    r = random.Random(6)
    for i in range(20):
        d = r.uniform(120, 420); o = r.uniform(-46, 46); x, y = hx + d * .68 + o * .75, hy - d * .73 + o * .7
        a.line([(x, y), (x + 26, y - 28)], '#e6f6ff', 1.3, .8)
    a.fill(oval(hx, hy, 29), '#ffffff', edge=True); a.fill(oval(hx + 5, hy - 4, 19), '#fff0c2')


def citrus(a):
    x, y = 352, 690
    a.fill(oval(x, y, 204, n=120), '#ff8a1e', edge=True); a.fill(oval(x, y, 190, n=120), '#ffe9c4')
    for i in range(10):
        t = TAU * i / 10 + .16; g = .255
        seg = [(x + 18 * math.cos(t), y + 18 * math.sin(t))] + [(x + r * math.cos(t + s * g), y + r * math.sin(t + s * g)) for r, s in ((90, -.86), (160, -1), (176, -.8), (179, 0), (176, .8), (160, 1), (90, .86))]
        seg = smooth(seg, n=6); a.fill(seg, '#ffa62e'); a.clip(seg)
        r = random.Random(i)
        for _ in range(15):
            u, d = t + r.uniform(-.23, .23), r.uniform(46, 158); a.fill(leaf(x + d * math.cos(u), y + d * math.sin(u), r.uniform(16, 27), 6, u), ('#ffc161', '#ff9216')[_ % 2])
        a.end()
    a.fill(oval(x, y, 10), '#ffe9c4')
    for px, py, t in ((118, 812, 2.3), (92, 868, 2.0), (150, 878, 1.8)): a.fill(leaf(px, py, 21, 11, t + math.pi), '#ffa62e', edge=True)


def balloon(a):
    def one(x, y, s, cs, rope, edge):
        def side(u): return [(x + u * s * w, y + s * h) for w, h in ((0, -118), (44, -108), (82, -76), (98, -28), (92, 18), (68, 62), (40, 100), (24, 124))]
        right, left = smooth(side(1), False), smooth(side(-1), False); shape = right + left[::-1]
        a.fill(shape, cs[0], edge=edge)
        for n, (i, o) in enumerate(((.78, .44), (.14, -.14), (-.44, -.78))): a.fill(smooth(side(i), False) + smooth(side(o), False)[::-1], cs[1 + n % 2])
        band = [p for p in right if y + s * 30 <= p[1] <= y + s * 52]; other = [p for p in left if y + s * 30 <= p[1] <= y + s * 52]
        if band and other: a.fill(band + other[::-1], cs[3])
        for u in (-1, -.35, .35, 1): a.line([(x + u * 24 * s, y + 124 * s), (x + u * 15 * s, y + 156 * s)], rope, 1.6 * s)
        b = [(x - 17 * s, y + 156 * s), (x + 17 * s, y + 156 * s), (x + 13 * s, y + 182 * s), (x - 13 * s, y + 182 * s)]
        a.fill(b, '#5a3a22', edge=edge); a.line([b[0], b[1]], '#2f1d10', 3 * s)
    for pts, c in (([(-560, 900), (-300, 872), (-90, 900), (60, 884), (190, 906), (320, 872), (440, 850), (470, 1000), (-560, 1000)], '#dbe7ee'), ([(-560, 946), (-200, 922), (20, 938), (150, 922), (280, 934), (440, 896), (470, 1000), (-560, 1000)], '#b7cfdc')): a.fill(smooth(pts), c)
    one(142, 784, .3, ('#2b5d8a', '#1d456b', '#2b5d8a', '#e3a93b'), '#4a4a4a', False)
    one(300, 580, 1.12, ('#b3261e', '#8c1a17', '#1c3f66', '#d98a1f'), '#4a3a30', True)


def bamboo(a):
    for x, w, c, d, lean in ((376, 34, '#2f6b3a', '#1c4726', .05), (300, 26, '#3b7d45', '#24572f', -.03), (238, 17, '#4f9157', '#2f6b3a', .06)):
        top = {376: 330, 300: 452, 238: 566}[x]; y = 1000.0; i = 0
        while y > top:
            h = 74 + 9 * i; y2 = max(top, y - h); m = lambda v: x + (960 - v) * lean
            p = [(m(y) - w * .53, y - 1), (m(y) - w * .46, y - 8), (m(y2) - w * .46, y2 + 7), (m(y2) - w * .53, y2 + 2), (m(y2) + w * .53, y2 + 2), (m(y2) + w * .46, y2 + 7), (m(y) + w * .46, y - 8), (m(y) + w * .53, y - 1)]
            a.fill(p, c, edge=True); a.fill([(m(y) + w * .16, y - 8), (m(y2) + w * .16, y2 + 7), (m(y2) + w * .46, y2 + 7), (m(y) + w * .46, y - 8)], d)
            a.line([(m(y2) - w * .52, y2), (m(y2) + w * .52, y2)], '#12331b', 2.4); y = y2; i += 1
    for x, y, t, n in ((302, 566, 2.55, 4), (392, 452, 2.75, 4), (249, 668, 2.75, 3), (296, 742, .5, 3), (404, 640, 2.6, 3)):
        e = (x + 26 * math.cos(t), y + 26 * math.sin(t) - 10); a.line(smooth([(x, y), ((x + e[0]) / 2, (y + e[1]) / 2 - 5), e], False), '#1c4726', 2.2)
        for i in range(n):
            u = t + (i - (n - 1) / 2) * .46 + (.24 if math.cos(t) < 0 else -.1); l = leaf(*e, 74 - 7 * abs(i - 1), 15, u, -.28 if math.cos(t) < 0 else .28)
            a.fill(l, ('#1f5a2d', '#2f7a3d')[i % 2], edge=True)


def morpho(a):
    cx, cy, turn = 318, 628, -.38; c, s = math.cos(turn), math.sin(turn)
    def put(p, u=1): return [(cx + (u * x * c - y * s), cy + (u * x * s + y * c)) for x, y in p]
    upper = [(6, -14), (30, -78), (84, -150), (150, -178), (172, -158), (160, -96), (128, -34), (70, 4), (14, 8)]
    lower = [(8, 4), (64, 6), (122, 26), (142, 74), (118, 124), (86, 138), (52, 116), (22, 60)]
    small = lambda p, k, ox, oy: [(ox + (x - ox) * k, oy + (y - oy) * k) for x, y in p]
    for u in (-1, 1):
        for w, o in ((lower, (30, 34)), (upper, (40, -44))):
            shape = put(smooth(w), u); a.fill(shape, '#0b1730', edge=True); a.clip(shape)
            a.fill(put(smooth(small(w, .84, *o)), u), '#1450b8'); a.fill(put(smooth(small(w, .62, *o)), u), '#1f6fe0'); a.fill(put(smooth(small(w, .34, *o)), u), '#3f8ff0')
            for x, y in w[2:7]: a.line(put([(6, 0), (x, y)], u), '#0b1730', 1.6)
            a.end()
        for x, y, r in ((150, -160, 4), (158, -138, 3), (152, -114, 3), (134, 74, 3.4), (126, 98, 3.4), (128, 50, 3)): a.fill(put(oval(x, y, r, n=14), u), '#dcebff')
        a.line(put(smooth([(2, -36), (12, -72), (34, -100)], False), u), '#0b1730', 2.2); a.fill(put(oval(35, -102, 3.4, n=14), u), '#0b1730')
    a.fill(put(oval(0, 8, 7.5, 50)), '#0b1730', edge=True); a.fill(put(oval(0, -42, 8)), '#0b1730', edge=True)


def whale(a):
    x, y = 288, 560
    half = [(0, 26), (26, -4), (64, -34), (112, -46), (150, -22), (166, 14), (128, 14), (92, 34), (56, 66), (34, 110), (38, 190), (62, 300), (0, 330)]
    tail = [(x + u, y + v) for u, v in smooth(half, False)] + [(x - u, y + v) for u, v in smooth(half, False)][::-1]
    c, s = math.cos(.1), math.sin(.1); tail = [(x + (p - x) * c - (q - 860) * s, 860 + (p - x) * s + (q - 860) * c) for p, q in tail]
    a.fill(tail, '#14304d', edge=True); a.clip(tail)
    a.fill([(p + 40, q + 26) for p, q in tail], '#0d2238')
    for i in range(-2, 3): a.line(smooth([(x + 46 + i * 9, 620), (x + 26 + i * 8, 700), (x + 8 + i * 13, 860)], False), '#2f5479', 1.5)
    a.end()
    def sea(level, high, step, shift):
        return [(-600, 1010)] + [(v, level + high * math.sin((v + shift) / step) + high * .4 * math.sin((v + shift) / step * 2.3)) for v in range(-600, 480, 8)] + [(480, 1010)]
    a.fill(sea(812, 9, 34, 0), '#8fc1d8')
    for i, (px, py, r) in enumerate(((206, 800, 7), (190, 780, 5), (222, 776, 4), (352, 792, 7), (374, 772, 5), (338, 768, 4), (176, 804, 5), (392, 796, 6))): a.fill(oval(px, py, r, n=20), '#8fc1d8')
    a.fill(sea(846, 9, 40, 60), '#2f79a3', edge=True); a.fill(sea(884, 8, 46, 130), '#1a5880', edge=True); a.fill(sea(924, 7, 52, 20), '#123f61', edge=True)


def cactus(a):
    a.fill(oval(196, 610, 46), '#f2a65a')
    a.fill(smooth([(-600, 900), (-300, 884), (-60, 902), (120, 872), (300, 890), (470, 862), (520, 1040), (-600, 1040)]), '#eec39a')
    def arm(mid, w, ribs=4):
        mid = smooth(mid, False); n = len(mid) - 1
        round_ = lambda t: w * min(1, math.sqrt(max(0, 1 - max(0, 1 - (1 - t) * n * 8 / w) ** 2)) + .02)
        p = ribbon(mid, round_); a.fill(p, '#246b45', edge=True); a.clip(p)
        for i in range(ribs):
            o = (i + .5) / ribs - .5
            for d, col, wd in ((0, '#174b30', 2.2), (w / ribs * .42, '#3f8f60', 1.4)):
                l = []
                for j, (px, py) in enumerate(mid):
                    q, r = mid[max(j - 1, 0)], mid[min(j + 1, n)]; h = math.hypot(r[0] - q[0], r[1] - q[1]) or 1; f = o * w + d
                    l.append((px - (r[1] - q[1]) / h * f, py + (r[0] - q[0]) / h * f))
                a.line(l, col, wd)
        a.end()
    arm([(312, 780), (262, 776), (236, 742), (234, 690), (236, 640)], 42)
    arm([(330, 716), (388, 710), (412, 676), (412, 620), (410, 560)], 44)
    arm([(324, 1010), (322, 880), (325, 740), (322, 600), (324, 470)], 72, 6)
    for px, py in ((324, 470), (300, 480), (236, 641), (350, 484)):
        for i in range(5): a.fill(leaf(px, py + 2, 17, 10, -math.pi / 2 + (i - 2) * .55), '#c2255c')
    a.fill(smooth([(-600, 950), (-200, 938), (60, 944), (240, 922), (420, 930), (520, 916), (520, 1040), (-600, 1040)]), '#a4502c', edge=True)


def tulip(a):
    def one(x, y, s, lean, cs, foot):
        mid = smooth([(x, y + 40 * s), (x + lean * .3, y + 160), (x + lean, 1010)], False)
        a.fill(ribbon(mid, lambda t: 7.5 * s + 3), '#24603a', edge=True)
        a.fill(leaf(x + lean, 985, foot, 46 * s, -2.02, .5), '#1f5a35', edge=True); a.fill(leaf(x + lean, 985, foot * .82, 40 * s, -1.1, -.42), '#2f7748', edge=True)
        def put(p, u=1): return [(x + u * px * s, y + py * s) for px, py in p]
        for u in (1, -1): a.fill(put(smooth([(4, 62), (52, 40), (68, -12), (58, -84), (30, -46), (6, 0)]), u), cs[0], edge=True)
        a.fill(put(smooth([(0, 64), (34, 40), (38, -14), (0, -92), (-38, -14), (-34, 40)])), cs[1], edge=True)
        for o in (-15, 0, 15): a.line(put(smooth([(o * .4, 52), (o, 0), (o * .5, -58)], False)), cs[0], 1.5)
    one(214, 742, .72, 26, ('#7a2350', '#a03468'), 170)
    one(392, 628, .9, -30, ('#8c1f45', '#b8325c'), 250)
    one(302, 560, 1.12, 10, ('#4f1f78', '#6d329c'), 290)


BLACK = dict(moon=moon, aurora=aurora, jelly=jelly, koi=koi, comet=comet, citrus=citrus)
WHITE = dict(balloon=balloon, bamboo=bamboo, morpho=morpho, whale=whale, cactus=cactus, tulip=tulip)


def markup(marks, key):
    out, n = [], 0
    for m in marks:
        if m[0] == 'P':
            _, f, l, w, al, r, d = m
            out.append('<path fill="%s"' % f + (' stroke="%s" stroke-width="%g"' % (l, w) if l != 'none' else '') + (' stroke-linecap="round"' if r else '') + (' opacity="%g"' % al if al != 1 else '') + ' d="%s"/>' % d)
        elif m[0] == 'C': n += 1; out.append('<clipPath id="%s%d"><path d="%s"/></clipPath><g clip-path="url(#%s%d)">' % (key, n, m[1], key, n))
        else: out.append('</g>')
    return ''.join(out)


if __name__ == '__main__':
    for name, draw in {**BLACK, **WHITE}.items():
        for size, w, h, k in (('cover', 411, 960, 1), ('inner', 780, 866, .98)):
            a = Art(w, h, k); draw(a); edge = ''.join(a.edge)
            lines = ['S|%d|%d' % (w, h), 'R|' + edge] + ['P|%s|%s|%g|%g|%d|0|0|%s' % m[1:] if m[0] == 'P' else '|'.join(m) for m in a.marks]
            open('app/src/main/assets/walls/%s_%s.txt' % (name, size), 'w').write('\n'.join(lines) + '\n')
            body = markup(a.marks, name + size[0])
            json.dump(dict(back=body, front='', bright=edge), open('site/walls/%s_%s.json' % (name, size), 'w'), separators=(',', ':'))
            svg = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 %d %d"><rect width="%d" height="%d" fill="%s"/>%s</svg>' % (w, h, w, h, '#000' if name in BLACK else '#fff', body)
            if size == 'cover': open('site/walls/%s.svg' % name, 'w').write(svg)
            if len(sys.argv) > 1: open(os.path.join(sys.argv[1], '%s_%s.svg' % (name, size)), 'w').write(svg)
