#!/usr/bin/env python3
"""Procedural texture generator for The Forgotten Great One (needs numpy only)."""
import math, os, struct, zlib
import numpy as np

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "forgottengreat", "textures")


def save(path, img):
    img = np.clip(img, 0, 255).astype(np.uint8)
    h, w, _ = img.shape
    raw = b"".join(b"\x00" + img[y].tobytes() for y in range(h))

    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    open(full, "wb").write(png)


def canvas(w, h, rgba=(0, 0, 0, 0)):
    a = np.zeros((h, w, 4), dtype=np.float32)
    a[:, :] = rgba
    return a


def fur(w, h, base, seed, contrast=0.55, streak=3):
    rng = np.random.default_rng(seed)
    n = rng.random((h, w))
    s = sum(np.roll(n, i, axis=0) for i in range(streak)) / streak
    lf = np.kron(rng.random((max(1, h // 12 + 1), max(1, w // 12 + 1))), np.ones((12, 12)))[:h, :w]
    v = 0.55 * s + 0.3 * lf + 0.15 * n
    k = (1 - contrast / 2) + contrast * v
    img = np.zeros((h, w, 4), dtype=np.float32)
    for c in range(3):
        img[:, :, c] = base[c] * k
    img[:, :, 3] = 255
    return img


def fill(img, x, y, w, h, fn):
    for j in range(h):
        for i in range(w):
            if 0 <= y + j < img.shape[0] and 0 <= x + i < img.shape[1]:
                c = fn(i, j)
                if c is not None:
                    img[y + j, x + i] = c


def px(img, x, y, c):
    if 0 <= y < img.shape[0] and 0 <= x < img.shape[1]:
        img[y, x] = c if len(c) == 4 else (*c, 255)


def rect(img, x, y, w, h, c):
    for j in range(h):
        for i in range(w):
            px(img, x + i, y + j, c)


def ellipse(img, cx, cy, rx, ry, c, glow=None):
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            if ((x - cx) / max(rx, .1)) ** 2 + ((y - cy) / max(ry, .1)) ** 2 <= 1.0:
                px(img, x, y, c)


def region(img, x, y, w, h, base, seed, kind="noise"):
    rng = np.random.default_rng(seed)
    for j in range(h):
        for i in range(w):
            n = rng.random()
            k = 0.82 + 0.3 * n
            if kind == "bone":
                k *= 0.9 + 0.12 * math.sin(i * 0.9) * (1 if (i // 3) % 2 else -1)
            elif kind == "wood":
                k *= 0.85 + 0.2 * math.sin(j * 0.55 + n) 
                if j % 16 == 0: k *= 0.6
            elif kind == "metal":
                if i % 12 == 0 or j % 12 == 0: k *= 0.62
                if (i % 12 == 1 or j % 12 == 1): k *= 1.2
            elif kind == "stone":
                if rng.random() < 0.04: k *= 0.6
                k *= 0.9 + 0.2 * math.sin((i + j) * 0.2)
            img[y + j, x + i] = (min(255, base[0] * k), min(255, base[1] * k), min(255, base[2] * k), 255)


def rune(img, glow, x, y, w, h, dark, bright):
    for j in range(h):
        for i in range(w):
            lit = ((i + j) % 7 < 2) or ((i - j) % 11 == 0) or i % 9 == 0 or j % 10 == 0
            c = bright if lit else dark
            img[y + j, x + i] = (*c, 255)
            if glow is not None:
                glow[y + j, x + i] = (*bright, 255) if lit else (0, 0, 0, 255)


# ---------------------------------------------------------------- entities
def grey_sheep():
    img = fur(64, 32, (92, 90, 96), 3, 0.5)
    # face (head box 6x6x8 at 0,0 -> front at 8,8)
    rect(img, 8, 8, 6, 6, (70, 66, 72, 255))
    rect(img, 9, 12, 4, 2, (112, 100, 96, 255))
    for ex in (9, 12):
        px(img, ex, 10, (250, 220, 120, 255)); px(img, ex, 11, (30, 24, 20, 255))
    px(img, 10, 13, (30, 26, 28, 255)); px(img, 11, 13, (30, 26, 28, 255))
    px(img, 8, 8, (50, 48, 52, 255))
    save("entity/grey_sheep.png", img)

    sp = fur(64, 32, (150, 215, 255), 7, 0.35)
    sp[:, :, 3] = 175
    rect(sp, 8, 8, 6, 6, (190, 235, 255, 210))
    for ex in (9, 12):
        px(sp, ex, 10, (255, 255, 255, 255)); px(sp, ex, 11, (255, 255, 255, 255))
    save("entity/spirit_sheep.png", sp)


def common_regions(img, glow, size, seed, bone_col, skin_col, metal_col, metal_kind, rune_dark, rune_bright):
    region(img, 192, 0, 64, 64, bone_col, seed + 1, "bone")
    region(img, 192, 64, 64, 64, skin_col, seed + 2)
    region(img, 192, 128, 64, 64, metal_col, seed + 3, metal_kind)
    rune(img, glow, 186, 192, 70, 64, rune_dark, rune_bright)
    # face region base (dark fur)
    fill(img, 0, 200, 70, 32, lambda i, j: None)


def golem():
    img = fur(256, 256, (112, 112, 120), 11, 0.6)
    glow = canvas(256, 256, (0, 0, 0, 255))
    common_regions(img, glow, 256, 100, (225, 214, 190), (44, 42, 50), (178, 134, 52), "metal", (46, 28, 10), (255, 188, 60))
    # face front: head box 10x10x10 at (0,200): front at (10,210)
    region(img, 0, 200, 40, 20, (58, 56, 62), 21)
    rect(img, 10, 210, 10, 10, (54, 52, 58, 255))
    rect(img, 10, 210, 10, 2, (36, 34, 40, 255))
    for ex in (12, 17):
        rect(img, ex, 213, 2, 2, (255, 176, 40, 255))
        rect(glow, ex, 213, 2, 2, (255, 176, 40, 255))
    rect(img, 13, 218, 4, 1, (20, 12, 12, 255))
    save("entity/forgotten_1.png", img)
    save("entity/forgotten_1_glow.png", glow)


def guardian():
    img = fur(256, 256, (96, 104, 130), 31, 0.7)
    glow = canvas(256, 256, (0, 0, 0, 255))
    common_regions(img, glow, 256, 200, (232, 236, 240), (34, 36, 48), (150, 172, 196), "metal", (8, 30, 50), (90, 225, 255))
    # head box 14x14x16 at (0,200): footprint 60x30 ; front at (16,216) 14x14
    region(img, 0, 200, 60, 30, (46, 50, 66), 41)
    fx, fy = 16, 216
    rect(img, fx, fy, 14, 14, (36, 38, 50, 255))
    for i in range(14):  # fur streaks on forehead
        if i % 3 == 0:
            rect(img, fx + i, fy, 1, 4, (62, 66, 84, 255))
    # brow ridges (angry slant)
    for i in range(5):
        px(img, fx + 1 + i, fy + 3 + (4 - i) // 3, (16, 16, 22, 255))
        px(img, fx + 12 - i, fy + 3 + (4 - i) // 3, (16, 16, 22, 255))
    eyeL = [(2, 5), (3, 5), (4, 5), (3, 6), (4, 6), (5, 6)]
    eyeR = [(11, 5), (10, 5), (9, 5), (10, 6), (9, 6), (8, 6)]
    for (ex, ey) in eyeL + eyeR:
        px(img, fx + ex, fy + ey, (190, 245, 255, 255)); px(glow, fx + ex, fy + ey, (120, 235, 255, 255))
    for (ex, ey) in [(4, 6), (9, 6)]:
        px(img, fx + ex, fy + ey, (10, 30, 50, 255)); px(glow, fx + ex, fy + ey, (30, 90, 130, 255))
    rect(img, fx + 6, fy + 9, 2, 2, (14, 14, 20, 255))
    rect(img, fx + 3, fy + 12, 8, 1, (12, 8, 10, 255))
    for ex in (3, 10):
        rect(img, fx + ex, fy + 12, 1, 2, (235, 232, 220, 255))
    save("entity/forgotten_2.png", img)
    save("entity/forgotten_2_glow.png", glow)


def colossus():
    S = 512
    img = fur(S, S, (70, 86, 108), 51, 0.85, 4)
    glow = canvas(S, S, (0, 0, 0, 255))
    region(img, 384, 0, 128, 128, (98, 104, 112), 61, "stone")
    region(img, 384, 128, 128, 128, (86, 62, 42), 62, "wood")
    region(img, 384, 256, 128, 128, (226, 218, 196), 63, "bone")
    region(img, 384, 384, 128, 128, (58, 62, 70), 64, "metal")
    # darker belly tones: make lower rows slightly darker in fur zone for depth
    # face region: box 56x44x28 at (0,360) -> footprint 168 x 72, front at (28,388) 56x44
    rng = np.random.default_rng(77)
    region(img, 0, 360, 170, 74, (34, 42, 54), 71)
    fx, fy, fw, fh = 28, 388, 56, 44
    for j in range(fh):
        for i in range(fw):
            n = rng.random()
            streak = 0.8 + 0.35 * (math.sin(i * 1.7 + n) * 0.5 + 0.5)
            edge = 1.0 + 0.35 * max(0.0, (abs(i - fw / 2) - fw * 0.36) / (fw * 0.14))
            c = np.array((30, 38, 50)) * streak * edge
            img[fy + j, fx + i] = (*np.clip(c, 0, 255), 255)
    # nose
    ellipse(img, fx + 27, fy + 21, 4, 3, (12, 15, 20, 255))
    px(img, fx + 25, fy + 21, (4, 6, 8, 255)); px(img, fx + 29, fy + 21, (4, 6, 8, 255))
    for i in range(10):  # brow wrinkles
        px(img, fx + 6 + i, fy + 7 - i // 4, (16, 20, 28, 255))
        px(img, fx + 40 + i, fy + 11 - i // 4, (16, 20, 28, 255))

    def eye(cx, cy, rx, ry):
        ellipse(img, fx + cx, fy + cy, rx + 1, ry + 1, (14, 12, 6, 255))
        ellipse(img, fx + cx, fy + cy, rx, ry, (228, 198, 72, 255))
        ellipse(glow, fx + cx, fy + cy, rx, ry, (236, 204, 70, 255))
        for k in range(-ry, ry + 1):  # vertical slit pupil
            px(img, fx + cx, fy + cy + k, (24, 18, 6, 255)); px(glow, fx + cx, fy + cy + k, (60, 40, 8, 255))
            if abs(k) < ry - 1:
                px(img, fx + cx - 1, fy + cy + k, (60, 48, 14, 255))

    eye(14, 13, 5, 3)
    eye(35, 19, 5, 3)
    eye(47, 12, 3, 2)
    eye(46, 22, 3, 2)
    # grin
    teeth = (222, 216, 190, 255)
    for i in range(4, 53):
        t = (i - 28) / 24.0
        yc = 35 - 11 * t * t
        hh = 6 * math.sqrt(max(0.0, 1 - t * t)) + 1
        for j in range(int(yc - hh), int(yc + hh) + 1):
            px(img, fx + i, fy + j, (9, 6, 8, 255))
        if i % 4 in (0, 1):
            L = 3 + (i // 4) % 2
            for k in range(L):
                px(img, fx + i, fy + int(yc - hh) + 1 + k, teeth)
        if i % 4 in (2, 3) and i % 8 < 6:
            for k in range(3):
                px(img, fx + i, fy + int(yc + hh) - k, teeth)
    save("entity/forgotten_3.png", img)
    save("entity/forgotten_3_glow.png", glow)


# ---------------------------------------------------------------- armour
def armor_layers():
    for name, base, trim, dark, accent in (
        ("future", (222, 232, 242), (64, 224, 255), (60, 70, 92), (255, 255, 255)),
        ("hero", (206, 154, 44), (150, 28, 34), (84, 52, 18), (255, 236, 160)),
    ):
        for layer in (1, 2):
            img = fur(64, 32, base, 5 + layer, 0.25, 1)
            for y in range(32):
                for x in range(64):
                    if x % 8 == 0 or y % 8 == 0:
                        img[y, x, :3] = np.array(dark) * 1.0
                    elif y % 8 == 3:
                        img[y, x, :3] = trim
                    elif (x + y) % 11 == 0:
                        img[y, x, :3] = accent
            # visor / face slit on helmet front (head front is at 8..16 , 8..16)
            if layer == 1:
                rect(img, 8, 11, 8, 2, trim if name == "future" else (40, 12, 14, 255))
                rect(img, 8, 8, 8, 1, accent + (255,))
            save(f"models/armor/{name}_layer_{layer}.png", img)


# ---------------------------------------------------------------- items (32x32)
def line(img, x0, y0, x1, y1, c, w=1):
    n = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for k in range(n + 1):
        t = k / n
        x = x0 + (x1 - x0) * t
        y = y0 + (y1 - y0) * t
        for dx in range(-(w // 2), w // 2 + 1):
            for dy in range(-(w // 2), w // 2 + 1):
                px(img, int(round(x)) + dx, int(round(y)) + dy, c)


def poly(img, pts, fn):
    ys = [p[1] for p in pts]
    for y in range(int(min(ys)), int(max(ys)) + 1):
        xs = []
        for i in range(len(pts)):
            (xa, ya), (xb, yb) = pts[i], pts[(i + 1) % len(pts)]
            if (ya <= y < yb) or (yb <= y < ya):
                xs.append(xa + (y - ya) * (xb - xa) / (yb - ya))
        xs.sort()
        for a, b in zip(xs[0::2], xs[1::2]):
            for x in range(int(math.floor(a)), int(math.ceil(b))):
                c = fn(x, y)
                if c is not None:
                    px(img, x, y, c)


def sword(name, blade_hi, blade_lo, edge, guard, handle, gem, aura, wings=False):
    img = canvas(32, 32)
    # diagonal axis from (5,27) handle to (29,3) tip
    ax, ay = 24.0, -24.0
    L = math.hypot(ax, ay)
    ux, uy = ax / L, ay / L
    nx, ny = -uy, ux  # normal

    def P(t, o):
        return (5 + ux * t + nx * o, 27 + uy * t + ny * o)

    # aura glow behind blade
    for t in range(10, 36):
        for o in range(-5, 6):
            x, y = P(t, o)
            a = max(0, 90 - abs(o) * 16)
            px(img, int(round(x)), int(round(y)), (*aura, a))
    # blade
    pts = [P(11, -2.4), P(33, -0.2), P(35, 0.0), P(33, 1.2), P(11, 2.4)]
    def bladefn(x, y):
        o = (x - 5) * nx + (y - 27) * ny
        t = (x - 5) * ux + (y - 27) * uy
        if abs(o) < 0.5:
            return (*edge, 255)
        k = (o + 2.6) / 5.2
        return (int(blade_lo[0] + (blade_hi[0] - blade_lo[0]) * k), int(blade_lo[1] + (blade_hi[1] - blade_lo[1]) * k), int(blade_lo[2] + (blade_hi[2] - blade_lo[2]) * k), 255)
    poly(img, pts, bladefn)
    # edge outline
    line(img, *P(11, 2.6), *P(33, 1.3), (*blade_lo, 255), 1)
    # guard
    g0, g1 = P(10, -6.5), P(10, 6.5)
    line(img, g0[0], g0[1], g1[0], g1[1], (*guard, 255), 2)
    if wings:
        for s in (-1, 1):
            a = P(9, s * 6); b = P(5, s * 9); c = P(12, s * 9.5)
            poly(img, [a, b, c], lambda x, y: (*guard, 255))
    # handle
    h0, h1 = P(1, 0), P(9, 0)
    line(img, h0[0], h0[1], h1[0], h1[1], (*handle, 255), 2)
    px(img, int(P(0, 0)[0]), int(P(0, 0)[1]), (*guard, 255))
    # gem
    gx, gy = P(10, 0)
    ellipse(img, gx, gy, 1.8, 1.8, (*gem, 255))
    px(img, int(gx), int(gy), (255, 255, 255, 255))
    save(f"item/{name}.png", img)


def bow(name, pull):
    img = canvas(32, 32)
    pts = []
    for k in range(0, 61):
        t = math.radians(k * 90 / 60)
        pts.append((27 - 24 * math.cos(t), 27 - 24 * math.sin(t)))
    for i, (x, y) in enumerate(pts):
        t = i / 60
        thick = 1.2 + 1.6 * math.sin(math.pi * t)
        for dx in range(-3, 4):
            for dy in range(-3, 4):
                d = math.hypot(dx, dy)
                if d <= thick:
                    shade = 1 - d / (thick + 0.5) * 0.5
                    c = (int(236 * shade), int(206 * shade), int(120 * shade), 255) if (dx + dy) < 1 else (int(150 * shade), int(110 * shade), int(50 * shade), 255)
                    px(img, int(round(x)) + dx, int(round(y)) + dy, c)
    # crystal ornaments along limb
    for t in (0.18, 0.5, 0.82):
        x, y = pts[int(t * 60)]
        ellipse(img, x, y, 1.3, 1.3, (110, 235, 255, 255))
        px(img, int(x), int(y), (255, 255, 255, 255))
    # string
    sx, sy = 3, 27
    ex, ey = 27, 3
    mx, my = 15 + pull * 4, 15 + pull * 4
    line(img, sx + 1, sy - 1, mx, my, (235, 245, 255, 255), 1)
    line(img, mx, my, ex - 1, ey + 1, (235, 245, 255, 255), 1)
    if pull > 0:
        # glowing arrow
        line(img, mx, my, mx - 14 + pull * 0, my - 14, (120, 235, 255, 255), 1)
        line(img, mx, my, mx - 12, my - 12, (255, 255, 255, 255), 1)
    save(f"item/{name}.png", img)


def helmet(name, base, trim, glow, crest):
    img = canvas(32, 32)
    ellipse(img, 16, 15, 11, 11, (*base, 255))
    rect(img, 5, 15, 22, 11, (*base, 255))
    rect(img, 9, 18, 14, 4, (14, 14, 20, 255))  # visor
    rect(img, 10, 19, 12, 2, (*glow, 255))
    rect(img, 15, 4, 2, 14, (*trim, 255))
    for i in range(5):
        poly(img, [(16 - 2 + i * 0, 4 - i * 0), (16, 4 - 3 - i), (18, 4)], lambda x, y: (*crest, 255)) if i == 0 else None
    rect(img, 5, 26, 22, 2, (*trim, 255))
    rect(img, 5, 15, 2, 12, (*trim, 255)); rect(img, 25, 15, 2, 12, (*trim, 255))
    save(f"item/{name}.png", img)


def chest(name, base, trim, glow):
    img = canvas(32, 32)
    rect(img, 8, 6, 16, 22, (*base, 255))
    rect(img, 2, 5, 8, 9, (*base, 255)); rect(img, 22, 5, 8, 9, (*base, 255))
    rect(img, 2, 5, 8, 2, (*trim, 255)); rect(img, 22, 5, 8, 2, (*trim, 255))
    rect(img, 11, 3, 10, 3, (*trim, 255))
    rect(img, 8, 24, 16, 4, (*trim, 255))
    rect(img, 14, 10, 4, 8, (*glow, 255))
    rect(img, 15, 11, 2, 6, (255, 255, 255, 255))
    rect(img, 10, 8, 2, 14, (*trim, 255)); rect(img, 20, 8, 2, 14, (*trim, 255))
    save(f"item/{name}.png", img)


def legs(name, base, trim, glow):
    img = canvas(32, 32)
    rect(img, 7, 4, 18, 8, (*base, 255))
    rect(img, 7, 12, 8, 17, (*base, 255)); rect(img, 17, 12, 8, 17, (*base, 255))
    rect(img, 7, 4, 18, 2, (*trim, 255))
    rect(img, 14, 6, 4, 4, (*glow, 255))
    rect(img, 7, 20, 8, 2, (*trim, 255)); rect(img, 17, 20, 8, 2, (*trim, 255))
    save(f"item/{name}.png", img)


def boots(name, base, trim, glow):
    img = canvas(32, 32)
    for x0 in (4, 18):
        rect(img, x0, 8, 10, 14, (*base, 255))
        rect(img, x0 - 2, 20, 14, 8, (*base, 255))
        rect(img, x0 - 2, 26, 14, 2, (*trim, 255))
        rect(img, x0, 8, 10, 2, (*trim, 255))
        rect(img, x0 + 4, 14, 2, 4, (*glow, 255))
    save(f"item/{name}.png", img)


def items():
    sword("judgment", (150, 80, 255), (24, 10, 48), (235, 200, 255), (60, 40, 90), (28, 20, 40), (190, 120, 255), (150, 80, 255))
    sword("chosen_sword", (255, 246, 190), (214, 160, 40), (255, 255, 255), (232, 190, 70), (110, 70, 30), (110, 235, 255), (255, 214, 90), wings=True)
    bow("chosen_bow", 0)
    bow("chosen_bow_pulling_0", 0.3)
    bow("chosen_bow_pulling_1", 0.7)
    bow("chosen_bow_pulling_2", 1.0)
    fut = ((226, 236, 246), (70, 130, 170), (70, 232, 255), (150, 230, 255))
    hero = ((210, 160, 48), (150, 30, 36), (255, 214, 90), (255, 240, 170))
    for pre, (b, t, g, c) in (("future", fut), ("hero", hero)):
        helmet(f"{pre}_helmet", b, t, g, c)
        chest(f"{pre}_chestplate", b, t, g)
        legs(f"{pre}_leggings", b, t, g)
        boots(f"{pre}_boots", b, t, g)


if __name__ == "__main__":
    grey_sheep()
    golem()
    guardian()
    colossus()
    armor_layers()
    items()
    print("textures done")
