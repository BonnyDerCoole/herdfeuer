"""Generates all Herdfeuer textures and the mod icon deterministically.

Usage: python tools/generate_textures.py   (requires Pillow)
"""
import random
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/herdfeuer'
TEX = ROOT / 'textures'
BLOCK = TEX / 'block'
ITEM = TEX / 'item'
ENTITY = TEX / 'entity'
for d in (BLOCK, ITEM, ENTITY):
    d.mkdir(parents=True, exist_ok=True)


def save(img, path):
    img.save(path)


def mix(c1, c2, f):
    return tuple(int(c1[i] + (c2[i] - c1[i]) * f) for i in range(3))


def tex_ore():
    rnd = random.Random(11)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-8, 10) + (7 if (x // 3 + y // 3) % 2 == 0 else -3)
            px[x, y] = (42 + v, 44 + v, 51 + v, 255)
    for (x, y) in [(2, 2), (3, 3), (4, 3), (5, 4), (11, 2), (12, 3), (13, 4), (2, 12), (3, 13), (8, 14), (9, 14), (13, 11), (14, 12)]:
        px[x, y] = (25, 26, 32, 255)
    clusters = [(3, 4, 1), (10, 3, 2), (12, 9, 1), (5, 10, 2), (8, 7, 1), (7, 13, 1)]
    for (cx, cy, size) in clusters:
        offsets = [(0, 0, 'c'), (1, 0, 'b'), (0, 1, 'b'), (-1, 0, 'a'), (0, -1, 'a'), (1, 1, 'a')]
        if size >= 2:
            offsets += [(2, 1, 'b'), (1, 2, 'a'), (-1, 1, 'a'), (0, 2, 'a')]
        for dx, dy, k in offsets:
            x, y = cx + dx, cy + dy
            if 0 <= x < 16 and 0 <= y < 16:
                col = {'c': (255, 240, 180, 255), 'b': (255, 170, 70, 255), 'a': (214, 104, 30, 255)}[k]
                px[x, y] = col
        for dx, dy in [(-2, 0), (2, 0), (0, -2), (0, 2), (-1, -1), (1, -1), (-1, 1), (1, 1)]:
            x, y = cx + dx, cy + dy
            if 0 <= x < 16 and 0 <= y < 16 and rnd.random() < 0.45 and px[x, y][0] < 120:
                px[x, y] = (96 + rnd.randint(0, 20), 46 + rnd.randint(0, 10), 22, 255)
    save(img, BLOCK / 'glutkristall_erz.png')


def tex_glutstein():
    rnd = random.Random(23)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-7, 9)
            mortar = (y % 5 == 4) or ((x + (y // 5) * 5) % 7 == 6)
            if mortar:
                v -= 14
            px[x, y] = (58 + v, 48 + v, 42 + v, 255)
    cracks = [
        [(1, 3), (2, 4), (3, 4), (4, 5), (5, 5), (5, 6), (6, 7), (7, 7), (8, 8), (9, 8), (10, 9), (11, 9), (12, 10), (13, 10), (14, 11)],
        [(8, 8), (8, 9), (9, 10), (9, 11), (10, 12), (10, 13), (11, 14)],
        [(4, 5), (4, 6), (3, 7), (3, 8), (2, 9), (2, 10)],
        [(11, 3), (10, 4), (10, 5), (9, 6), (8, 6), (7, 7)],
        [(14, 11), (14, 12), (13, 13)],
    ]
    for path in cracks:
        for i, (x, y) in enumerate(path):
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = (255, 190, 80, 255) if i % 3 == 0 else (255, 132, 40, 255)
            for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                xx, yy = x + dx, y + dy
                if 0 <= xx < 16 and 0 <= yy < 16 and px[xx, yy][0] < 100:
                    r, g, b, a = px[xx, yy]
                    px[xx, yy] = (min(255, r + 70), g + 22, b, 255)
    save(img, BLOCK / 'glutstein.png')


def tex_glutglas():
    rnd = random.Random(31)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = (146, 78, 26, 240)
                continue
            a = 118 + rnd.randint(-18, 18)
            col = [255, 168 + rnd.randint(-15, 20), 64 + rnd.randint(-10, 22), a]
            if (x + y) % 7 == 0 or (x - y) % 9 == 0:
                col = [255, 224, 140, 190]
            if (x + y) % 11 == 3:
                col = [210, 112, 36, 150]
            px[x, y] = tuple(col)
    for (x, y) in [(1, 1), (2, 1), (1, 2), (14, 14), (13, 14), (14, 13)]:
        px[x, y] = (255, 196, 96, 220)
    save(img, BLOCK / 'glutglas.png')


def tex_brazier_side(on):
    rnd = random.Random(41 if on else 42)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-8, 8)
            if y in (0, 1, 14, 15):
                v -= 16
            if x in (0, 15):
                v -= 10
            r, g, b = 62 + v, 56 + v, 54 + v
            if on and y >= 8:
                r += 18
                g += 7
            px[x, y] = (max(0, r), max(0, g), max(0, b), 255)
    for x in range(16):
        px[x, 2] = (36, 31, 31, 255)
        px[x, 13] = (36, 31, 31, 255)
    pattern = [2, 3, 4, 3, 2, 1, 2, 3, 4, 3, 2, 1, 2, 3, 4, 3]
    for x in range(16):
        h = pattern[x]
        for y in range(8 - h // 2, 8 - h // 2 + h):
            if on:
                if h >= 4 and 6 <= x <= 9:
                    col = (255, 236, 150, 255)
                elif h >= 3:
                    col = (255, 168, 64, 255)
                else:
                    col = (228, 104, 32, 255)
            else:
                col = (86, 44, 30, 255) if h >= 3 else (62, 38, 28, 255)
            px[x, y] = col
    if on:
        for (x, y) in [(2, 6), (13, 10), (4, 11), (11, 5), (7, 12)]:
            px[x, y] = (255, 150, 50, 255)
    save(img, BLOCK / ('herdfeuer_side_on.png' if on else 'herdfeuer_side_off.png'))


def tex_brazier_top(on):
    rnd = random.Random(51 if on else 52)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.sqrt(dx * dx + dy * dy)
            if d > 7.6:
                px[x, y] = (0, 0, 0, 0)
                continue
            if d > 6.1:
                v = rnd.randint(-8, 8)
                px[x, y] = (58 + v, 52 + v, 50 + v, 255)
            elif d > 4.9:
                px[x, y] = (32, 26, 25, 255)
            else:
                n = rnd.random()
                if on:
                    heat = max(0.0, 1.0 - d / 5.2)
                    if n < 0.18:
                        px[x, y] = (64, 22, 12, 255)
                    elif n < 0.42:
                        px[x, y] = (196 + int(40 * heat), 70 + int(50 * heat), 18, 255)
                    elif n < 0.74:
                        px[x, y] = (244, 118 + int(60 * heat), 34, 255)
                    else:
                        px[x, y] = (255, 208 + int(30 * heat), 102 + int(60 * heat), 255)
                else:
                    v = int(28 + n * 34)
                    px[x, y] = (v + 8, v + 2, v, 255)
                    if n > 0.9:
                        px[x, y] = (96, 38, 22, 255)
    for (x, y) in [(2, 7), (3, 4), (7, 1), (12, 3), (14, 7), (13, 11), (10, 14), (5, 13)]:
        px[x, y] = (255, 150, 60, 255) if on else (78, 68, 62, 255)
    save(img, BLOCK / ('herdfeuer_top_on.png' if on else 'herdfeuer_top_off.png'))


def tex_embers(on):
    rnd = random.Random(61 if on else 62)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = rnd.random()
            if on:
                cell = (x // 2 + y // 2) % 3
                if n < 0.14:
                    px[x, y] = (58, 20, 10, 255)
                elif n < 0.36:
                    px[x, y] = (178 + cell * 10, 54, 14, 255)
                elif n < 0.7:
                    px[x, y] = (244, 112, 28, 255)
                else:
                    px[x, y] = (255, 206, 96, 255)
            else:
                v = int(20 + n * 28)
                px[x, y] = (v + 6, v + 2, v, 255)
                if n > 0.92:
                    px[x, y] = (74, 32, 22, 255)
    save(img, BLOCK / ('herdfeuer_embers_on.png' if on else 'herdfeuer_embers_off.png'))


def tex_wegstein_side():
    rnd = random.Random(71)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-8, 8)
            if y % 5 == 4 or x in (0, 15):
                v -= 12
            px[x, y] = (88 + v, 92 + v, 99 + v, 255)
    for y in range(2, 13):
        w = 2 if 4 <= y <= 11 else 1
        for x in range(8 - w, 8 + w):
            if 0 <= x < 16:
                px[x, y] = (255, 226, 130, 255) if w == 1 else (255, 176, 70, 255)
    for (x, y) in [(6, 7), (5, 8), (6, 8), (9, 8), (10, 9), (7, 3), (8, 2)]:
        px[x, y] = (255, 148, 52, 255)
    for (x, y) in [(3, 6), (3, 9), (12, 6), (12, 9), (4, 11), (11, 11)]:
        px[x, y] = (170, 120, 64, 255)
    save(img, BLOCK / 'wegstein_side.png')


def tex_wegstein_top():
    rnd = random.Random(72)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = rnd.randint(-8, 8)
            inner = 4 <= x <= 11 and 4 <= y <= 11
            ring = 3 <= x <= 12 and 3 <= y <= 12 and not inner
            if inner:
                px[x, y] = (255, 190 + rnd.randint(0, 30), 80 + rnd.randint(0, 30), 255)
            elif ring:
                px[x, y] = (48 + v, 42 + v, 40 + v, 255)
            else:
                px[x, y] = (88 + v, 92 + v, 99 + v, 255)
    save(img, BLOCK / 'wegstein_top.png')


def tex_wegstein_crystal():
    rnd = random.Random(73)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            band = (x + y) % 8
            n = rnd.randint(-10, 10)
            cols = [(255, 236, 150, 255), (255, 236, 150, 255), (255, 188, 80, 255), (255, 188, 80, 255),
                    (244, 132, 44, 255), (244, 132, 44, 255), (206, 82, 24, 255), (150, 52, 16, 255)]
            col = cols[band]
            px[x, y] = (max(0, min(255, col[0] + n)), max(0, min(255, col[1] + n)), max(0, min(255, col[2] + n)), 255)
    for i in range(16):
        for (x, y) in [(i, 15 - i), (i, (15 - i + 5) % 16)]:
            px[x, y] = (255, 226, 140, 255)
    save(img, BLOCK / 'wegstein_crystal.png')


S = 4


def down(img, size=16):
    return img.resize((size, size), Image.LANCZOS)


def P(pts):
    return [(x * S, y * S) for x, y in pts]


def tex_item_crystal():
    big = Image.new('RGBA', (16 * S, 16 * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    main = [(7.5, 1.2), (11.2, 4.4), (12.4, 8.2), (9.6, 13.0), (6.4, 14.4), (3.2, 10.4), (3.4, 5.2)]
    d.polygon(P(main), fill=(226, 104, 28, 255))
    d.line(P(main + [main[0]]), fill=(84, 34, 16, 255), width=int(1.1 * S))
    light = [(7.5, 2.2), (9.9, 5.0), (7.8, 9.2), (4.8, 5.6)]
    d.polygon(P(light), fill=(255, 208, 104, 255))
    bright = [(7.5, 2.4), (8.9, 4.8), (7.6, 6.8), (5.9, 5.0)]
    d.polygon(P(bright), fill=(255, 240, 170, 255))
    dark = [(7.6, 6.8), (10.6, 5.2), (11.5, 8.0), (9.4, 12.2), (7.4, 13.4)]
    d.polygon(P(dark), fill=(186, 72, 20, 255))
    d.line(P([(7.5, 2.4), (7.8, 9.0), (7.4, 13.4)]), fill=(255, 226, 150, 200), width=int(0.5 * S))
    d.line(P([(13.0, 2.0), (13.0, 3.6)]), fill=(255, 246, 200, 255), width=int(0.6 * S))
    d.line(P([(12.2, 2.8), (13.8, 2.8)]), fill=(255, 246, 200, 255), width=int(0.6 * S))
    save(down(big), ITEM / 'glutkristall.png')


def tex_item_core():
    N = 16 * S
    big = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    px = big.load()
    rnd = random.Random(81)
    cx = cy = (N - 1) / 2.0
    radius = N * 0.40
    stops = [(0.0, (255, 244, 190)), (0.22, (255, 216, 120)), (0.42, (255, 158, 56)), (0.62, (232, 92, 26)), (0.82, (150, 44, 16)), (0.95, (82, 28, 14))]

    def grad(t):
        for i in range(len(stops) - 1):
            t0, c0 = stops[i]
            t1, c1 = stops[i + 1]
            if t <= t1:
                f = max(0.0, min(1.0, (t - t0) / max(1e-6, t1 - t0)))
                return tuple(int(c0[k] + (c1[k] - c0[k]) * f) for k in range(3))
        return stops[-1][1]

    for y in range(N):
        for x in range(N):
            dx, dy = (x - cx) / radius, (y - cy) / radius
            d = math.sqrt(dx * dx + dy * dy)
            ang = math.atan2(dy, dx)
            rr = 1.0 - (0.045 * math.sin(ang * 5 + 1.2) + 0.03 * math.sin(ang * 9 + 0.4))
            if d <= rr:
                t = max(0.0, min(1.0, d / rr))
                hl = math.sqrt((dx + 0.28) ** 2 + (dy + 0.32) ** 2)
                if hl < 0.34 and rnd.random() > 0.08:
                    t *= max(0.25, hl / 0.34)
                t = max(0.0, min(0.999, t + rnd.uniform(-0.035, 0.035)))
                c = grad(t)
                px[x, y] = (c[0], c[1], c[2], 255)
    d = ImageDraw.Draw(big)
    for pts in [[(0.36, 0.34), (0.46, 0.48), (0.40, 0.62)], [(0.64, 0.32), (0.57, 0.47), (0.66, 0.60)], [(0.50, 0.66), (0.54, 0.78)]]:
        d.line([(x * N, y * N) for x, y in pts], fill=(96, 34, 16, 220), width=int(0.42 * S))
    save(down(big), ITEM / 'glutkern.png')


def tex_item_amulet():
    N = 16 * S
    big = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    for pts in [[(2.0, 2.2), (3.2, 4.8), (5.2, 6.6), (7.2, 7.3)], [(14.0, 2.2), (12.8, 4.8), (10.8, 6.6), (8.8, 7.3)]]:
        d.line(P(pts), fill=(52, 34, 18, 255), width=int(1.25 * S))
        d.line(P(pts), fill=(220, 176, 96, 255), width=int(0.65 * S))
    d.ellipse([6.6 * S, 6.2 * S, 9.4 * S, 8.4 * S], fill=(52, 34, 18, 255))
    d.ellipse([7.0 * S, 6.5 * S, 9.0 * S, 8.1 * S], fill=(236, 192, 108, 255))
    for rr, col in [(4.9, (70, 24, 12, 255)), (4.3, (150, 48, 18, 255)), (3.6, (236, 104, 32, 255)), (2.8, (255, 168, 64, 255)), (1.9, (255, 222, 130, 255)), (1.0, (255, 246, 200, 255))]:
        d.ellipse([(8 - rr) * S, (10.8 - rr) * S, (8 + rr) * S, (10.8 + rr) * S], fill=col)
    d.ellipse([6.0 * S, 8.4 * S, 7.6 * S, 9.8 * S], fill=(255, 250, 224, 230))
    for (x, y) in [(12.6, 10.6), (13.4, 12.0), (2.8, 11.4)]:
        d.rectangle([x * S, y * S, x * S + 0.6 * S, y * S + 0.6 * S], fill=(255, 214, 120, 255))
    save(down(big), ITEM / 'glutamulett.png')


def tex_spawn_egg():
    N = 16 * S
    big = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    egg = [(8.0, 1.2), (11.6, 3.2), (13.0, 7.4), (12.2, 11.4), (9.6, 14.2), (6.4, 14.2), (3.8, 11.4), (3.0, 7.4), (4.4, 3.2)]
    d.polygon(P(egg), fill=(46, 34, 32, 255))
    d.line(P(egg + [egg[0]]), fill=(24, 16, 16, 255), width=int(0.9 * S))
    for (x, y, rx, ry, col) in [(6.0, 6.2, 1.6, 1.9, (255, 150, 54, 255)), (10.2, 8.6, 1.4, 1.7, (238, 104, 32, 255)),
                                (6.8, 11.2, 1.5, 1.3, (255, 186, 80, 255)), (10.4, 4.4, 0.9, 0.9, (214, 80, 28, 255)),
                                (5.0, 8.8, 0.5, 0.5, (255, 220, 130, 255))]:
        d.ellipse([(x - rx) * S, (y - ry) * S, (x + rx) * S, (y + ry) * S], fill=col)
    for (x, y) in [(5.4, 5.4), (9.8, 7.8), (6.2, 10.6)]:
        d.ellipse([(x - 0.45) * S, (y - 0.45) * S, (x + 0.45) * S, (y + 0.45) * S], fill=(255, 238, 170, 255))
    d.arc([4.0 * S, 2.4 * S, 12.0 * S, 12.0 * S], 190, 255, fill=(96, 78, 72, 220), width=int(0.55 * S))
    save(down(big), ITEM / 'aschengeist_spawn_egg.png')


def tex_entity():
    rnd = random.Random(77)
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = img.load()
    dark = (32, 25, 23)
    ash = (66, 54, 50)
    ember = (255, 132, 42)
    hot = (255, 224, 130)
    crust = (118, 44, 22)

    def ash_pixel(glow=0.0):
        f = rnd.random()
        c = mix(dark, ash, 0.25 + 0.65 * f)
        if glow > 0:
            g = max(0.0, min(1.0, glow + rnd.uniform(-0.12, 0.12)))
            if g > 0.35:
                hc = mix(ember, hot, max(0.0, g - 0.55) * 1.6) if g > 0.55 else mix(crust, ember, g)
                c = mix(c, hc, min(1.0, (g - 0.25) * 1.5))
        return (c[0], c[1], c[2], 255)

    # head 8x8x8 at uv(0,0): region 32x16
    for y in range(0, 16):
        for x in range(0, 32):
            px[x, y] = ash_pixel(0.22 if (x + y * 3) % 13 == 0 else 0.0)
    for y in range(8, 16):
        for x in range(8, 16):
            px[x, y] = ash_pixel(0.0)
    for x in range(8, 16):
        px[x, 8] = mix(dark, ash, 0.15) + (255,)
        px[x, 9] = mix(dark, ash, 0.25) + (255,)
    for (x, y) in [(9, 10), (10, 10), (9, 11), (10, 11), (13, 10), (14, 10), (13, 11), (14, 11)]:
        px[x, y] = hot + (255,)
    for (x, y) in [(9, 12), (10, 12), (13, 12), (14, 12)]:
        px[x, y] = (196, 84, 28, 255)
    for x in range(11, 13):
        px[x, 13] = ember + (255,)

    # body 6x8x4 at uv(32,0): region 20x12
    for y in range(0, 12):
        for x in range(32, 52):
            glow = max(0.0, (y - 4) / 8.0) * 0.85
            if x in (41, 42, 43) and y >= 3:
                glow += 0.35
            px[x, y] = ash_pixel(glow)
    for y in range(5, 11):
        px[42, y] = mix(ember, hot, (y - 5) / 10.0) + (255,)
    for (x, y) in [(40, 7), (41, 8), (43, 6), (44, 8), (39, 9), (45, 10)]:
        px[x, y] = ember + (255,)

    # rods: 8x8 regions at x = 0,8,16,24,32,40, y=16..23
    for i in range(6):
        u = (i % 4) * 8
        for yy in range(8):
            for xx in range(8):
                glow = max(0.0, (yy - 3) / 4.0) * 0.95
                c = ash_pixel(glow)
                if xx in (0, 7) and yy in (0, 7):
                    c = (0, 0, 0, 0)
                px[u + xx, 16 + yy] = c
        for xx in (2, 3, 4, 5):
            px[u + xx, 22] = hot + (255,)
            px[u + xx, 23] = ember + (255,)

    # tail 3x6x3 at uv(48,16): region 12x9
    for yy in range(9):
        for xx in range(12):
            f = yy / 8.0
            if xx in (0, 11) and yy < 3:
                continue
            if yy >= 7 and xx in (1, 2, 9, 10):
                continue
            px[48 + xx, 16 + yy] = ash_pixel(0.15 + 0.85 * f)
    save(img, ENTITY / 'aschengeist.png')


def tex_icon():
    N = 128 * 4
    bg = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(bg)
    for y in range(N):
        f = y / (N - 1)
        c = mix((36, 22, 16), (12, 9, 9), f)
        d.line([(0, y), (N, y)], fill=c + (255,))
    mask = Image.new('L', (N, N), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, N - 1, N - 1], radius=int(N * 0.16), fill=255)
    bg.putalpha(mask)
    glow = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([N * 0.24, N * 0.12, N * 0.76, N * 0.72], fill=(255, 120, 30, 110))
    glow = glow.filter(ImageFilter.GaussianBlur(N * 0.07))
    bg.alpha_composite(Image.composite(glow, Image.new('RGBA', (N, N), (0, 0, 0, 0)), mask))
    d = ImageDraw.Draw(bg)
    d.rounded_rectangle([N * 0.025, N * 0.025, N * 0.975, N * 0.975], radius=int(N * 0.14), outline=(196, 112, 44, 255), width=int(N * 0.018))
    d.rounded_rectangle([N * 0.06, N * 0.06, N * 0.94, N * 0.94], radius=int(N * 0.12), outline=(255, 190, 96, 70), width=int(N * 0.008))
    bowl = [(0.24, 0.62), (0.76, 0.62), (0.67, 0.80), (0.33, 0.80)]
    d.polygon([(x * N, y * N) for x, y in bowl], fill=(64, 58, 56, 255))
    d.line([(x * N, y * N) for x, y in bowl + [bowl[0]]], fill=(24, 20, 20, 255), width=int(N * 0.016))
    for fx in (0.40, 0.50, 0.60):
        d.polygon([(fx * N, 0.66 * N), ((fx + 0.025) * N, 0.70 * N), (fx * N, 0.74 * N), ((fx - 0.025) * N, 0.70 * N)], fill=(255, 178, 72, 255))
    d.rounded_rectangle([N * 0.205, N * 0.585, N * 0.795, N * 0.645], radius=int(N * 0.03), fill=(48, 42, 40, 255), outline=(22, 18, 18, 255), width=int(N * 0.012))
    for fx in (0.33, 0.60):
        d.rounded_rectangle([fx * N, N * 0.79, (fx + 0.07) * N, N * 0.875], radius=int(N * 0.015), fill=(46, 40, 38, 255), outline=(20, 16, 16, 255), width=int(N * 0.01))

    def flame(points, fill):
        d.polygon([(x * N, y * N) for x, y in points], fill=fill)

    flame([(0.50, 0.10), (0.65, 0.30), (0.70, 0.46), (0.64, 0.60), (0.50, 0.635), (0.36, 0.60), (0.30, 0.46), (0.35, 0.32), (0.42, 0.38), (0.43, 0.24)], (210, 62, 22, 255))
    flame([(0.50, 0.20), (0.60, 0.36), (0.625, 0.48), (0.585, 0.585), (0.50, 0.61), (0.415, 0.585), (0.375, 0.48), (0.41, 0.38), (0.45, 0.45), (0.46, 0.32)], (255, 128, 36, 255))
    flame([(0.50, 0.33), (0.565, 0.44), (0.575, 0.52), (0.545, 0.585), (0.50, 0.60), (0.455, 0.585), (0.425, 0.52), (0.455, 0.44), (0.48, 0.49)], (255, 206, 96, 255))
    flame([(0.50, 0.45), (0.535, 0.51), (0.54, 0.56), (0.50, 0.595), (0.46, 0.56), (0.465, 0.51)], (255, 246, 204, 255))
    rnd = random.Random(99)
    for _ in range(16):
        fx = rnd.uniform(0.2, 0.8)
        fy = rnd.uniform(0.08, 0.5)
        r = rnd.uniform(0.006, 0.014)
        d.ellipse([(fx - r) * N, (fy - r) * N, (fx + r) * N, (fy + r) * N], fill=(255, 210 + rnd.randint(0, 40), 120, 255))
    bg.resize((128, 128), Image.LANCZOS).save(ROOT / 'icon.png')


if __name__ == '__main__':
    tex_ore()
    tex_glutstein()
    tex_glutglas()
    for on in (False, True):
        tex_brazier_side(on)
        tex_brazier_top(on)
        tex_embers(on)
    tex_wegstein_side()
    tex_wegstein_top()
    tex_wegstein_crystal()
    tex_item_crystal()
    tex_item_core()
    tex_item_amulet()
    tex_spawn_egg()
    tex_entity()
    tex_icon()
    print('Herdfeuer textures generated.')
