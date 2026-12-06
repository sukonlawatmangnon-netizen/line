#!/usr/bin/env python3
"""Procedural sound + music generator (numpy + soundfile)."""
import os, json
import numpy as np
import soundfile as sf

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "forgottengreat")
SND = os.path.join(OUT, "sounds")
os.makedirs(SND, exist_ok=True)
SR = 22050
rng = np.random.default_rng(42)


def T(d, sr=SR):
    return np.arange(int(d * sr)) / sr


def lp(x, tau):
    """one pole low-pass by FIR exponential kernel (tau in samples)"""
    n = int(min(len(x), tau * 5))
    k = np.exp(-np.arange(max(n, 2)) / tau)
    k /= k.sum()
    return np.convolve(x, k)[:len(x)]


def hp(x, tau):
    return x - lp(x, tau)


def env(n, a, d, sr=SR, curve=3.0):
    t = np.arange(n) / sr
    e = np.minimum(1, t / max(a, 1e-4)) * np.exp(-curve * t / max(d, 1e-4))
    return e


def sweep(f0, f1, d, sr=SR, curve=1.0):
    t = T(d, sr)
    k = (t / d) ** curve
    f = f0 + (f1 - f0) * k
    return np.sin(2 * np.pi * np.cumsum(f) / sr)


def saw(f, d, sr=SR, harm=10):
    t = T(d, sr)
    f = f * np.ones_like(t) if np.isscalar(f) else f
    ph = 2 * np.pi * np.cumsum(f) / sr
    return sum(np.sin(ph * h) / h for h in range(1, harm + 1)) * 0.6


def reverb(x, sr=SR, mix=0.3, taps=((0.07, .5), (0.13, .4), (0.21, .33), (0.34, .25), (0.5, .18))):
    y = x.copy()
    for d, g in taps:
        s = int(d * sr)
        y[s:] += x[:-s] * g * mix * 2
    return y


def norm(x, peak=0.92):
    m = np.max(np.abs(x)) + 1e-9
    return x / m * peak


def fade(x, a=0.01, b=0.05, sr=SR):
    n = len(x)
    ia, ib = int(a * sr), int(b * sr)
    x = x.copy()
    x[:ia] *= np.linspace(0, 1, ia)
    x[n - ib:] *= np.linspace(1, 0, ib)
    return x


def write(name, x, sr=SR, q=0.4):
    sf.write(os.path.join(SND, name + ".ogg"), norm(x).astype(np.float32), sr, format="OGG", subtype="VORBIS")


# --------------------------------------------------------------------- SFX
def roar():
    d = 2.8
    n = int(d * SR)
    t = T(d)
    f = 75 - 35 * (t / d) + 6 * np.sin(2 * np.pi * 5 * t)
    body = np.tanh(2.6 * saw(f, d, harm=14))
    noise = lp(rng.standard_normal(n), 6) * (0.6 + 0.4 * np.sin(2 * np.pi * 3 * t))
    x = (body * 0.8 + noise * 1.2) * env(n, 0.25, 1.9, curve=1.6)
    return reverb(x)


def stomp():
    d = 1.2
    n = int(d * SR)
    x = sweep(110, 28, d, curve=0.5) * env(n, 0.003, 0.35, curve=4)
    x += lp(rng.standard_normal(n), 14) * env(n, 0.002, 0.5, curve=5) * 1.4
    x += np.sin(2 * np.pi * 42 * T(d)) * env(n, 0.01, 0.8, curve=3) * 0.7
    return reverb(np.tanh(x * 1.6), mix=0.2)


def wave():
    d = 2.6
    n = int(d * SR)
    t = T(d)
    x = sweep(70, 22, d, curve=0.6) * env(n, 0.04, 1.4, curve=2.2) * 1.2
    sw = lp(rng.standard_normal(n), 25) * np.sin(np.pi * t / d) ** 2
    x += sw * 1.5
    return reverb(np.tanh(x * 1.4))


def zap():
    d = 0.7
    n = int(d * SR)
    x = sweep(2400, 260, d, curve=0.4) * env(n, 0.002, 0.18, curve=3)
    x += hp(rng.standard_normal(n), 3) * env(n, 0.001, 0.12, curve=5) * 0.7
    x += sweep(500, 90, d, curve=0.3) * env(n, 0.004, 0.3, curve=3) * 0.7
    return reverb(x, mix=0.15)


def slash():
    d = 0.8
    n = int(d * SR)
    t = T(d)
    nz = hp(rng.standard_normal(n), 5)
    nz = lp(nz, 3) * np.sin(np.pi * np.clip(t / 0.5, 0, 1)) ** 2 * np.exp(-2 * t)
    ring = (np.sin(2 * np.pi * 1210 * t) + 0.6 * np.sin(2 * np.pi * 1830 * t)) * env(n, 0.001, 0.25, curve=5) * 0.25
    return reverb(nz * 1.5 + ring, mix=0.12)


def charge():
    d = 3.0
    n = int(d * SR)
    t = T(d)
    f = 80 * (1 + 3.2 * (t / d) ** 1.6)
    x = saw(f, d, harm=8) * (0.3 + 0.7 * (t / d)) * (0.8 + 0.2 * np.sin(2 * np.pi * (4 + 8 * t / d) * t))
    x += lp(rng.standard_normal(n), 4) * (t / d) ** 2 * 0.8
    x += sweep(300, 2000, d, curve=2) * (t / d) ** 2 * 0.3
    return reverb(x * np.minimum(1, (d - t) / 0.2 + 0.0 + 1))


def transform():
    d = 5.0
    n = int(d * SR)
    t = T(d)
    x = (np.sin(2 * np.pi * 55 * t) + 0.7 * np.sin(2 * np.pi * 82.4 * t) + 0.5 * np.sin(2 * np.pi * 110.7 * t)) * np.sin(np.pi * t / d) ** 0.6
    x += sweep(200, 1400, d, curve=2.5) * (t / d) ** 3 * 0.4
    boom = sweep(90, 24, 2.0, curve=0.5) * env(int(2 * SR), 0.01, 1.2, curve=2.5)
    x[int(3.0 * SR):int(3.0 * SR) + len(boom)] += boom * 2.0
    x += lp(rng.standard_normal(n), 8) * np.sin(np.pi * t / d) ** 2 * 0.6
    return reverb(np.tanh(x), mix=0.4)


def choir(freqs, d, sr=SR, vib=5.5):
    t = T(d, sr)
    out = np.zeros_like(t)
    for i, f in enumerate(freqs):
        v = 1 + 0.006 * np.sin(2 * np.pi * (vib + i * 0.3) * t + i)
        ph = 2 * np.pi * np.cumsum(f * v) / sr
        out += sum(np.sin(ph * h + i) * a for h, a in ((1, 1), (2, .5), (3, .35), (4, .2), (5, .12)))
    return out / len(freqs)


def spirit():
    d = 2.4
    n = int(d * SR)
    x = choir([293.7, 349.2, 440, 587.3], d) * np.sin(np.pi * T(d) / d) ** 1.5
    x += lp(rng.standard_normal(n), 3) * 0.1 * np.sin(np.pi * T(d) / d)
    return reverb(x, mix=0.5)


def chime():
    d = 3.0
    n = int(d * SR)
    x = np.zeros(n)
    for k, f in enumerate((659.3, 880, 1108.7, 1318.5, 1760)):
        s = int(k * 0.11 * SR)
        m = n - s
        tt = np.arange(m) / SR
        x[s:] += (np.sin(2 * np.pi * f * tt) + 0.3 * np.sin(2 * np.pi * f * 2.01 * tt)) * np.exp(-1.6 * tt) * (0.6 / (1 + k * 0.2))
    return reverb(x, mix=0.4)


def bleat():
    d = 0.9
    n = int(d * SR)
    t = T(d)
    f = 150 + 30 * np.sin(np.pi * t / d) + 12 * np.sin(2 * np.pi * 28 * t)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = sum(np.sin(ph * h) * w for h, w in ((1, 1), (2, .8), (3, 1.0), (4, .9), (5, .6), (6, .35), (7, .2)))
    x *= (0.6 + 0.4 * np.sin(2 * np.pi * 30 * t)) * np.sin(np.pi * t / d) ** 0.7
    x += lp(rng.standard_normal(n), 3) * 0.1
    return x


# --------------------------------------------------------------------- Music
MSR = 32000


def note(buf, t0, f, d, amp, sr=MSR, kind="pad", vib=0.0):
    s = int(t0 * sr)
    n = int(d * sr)
    if s >= len(buf):
        return
    n = min(n, len(buf) - s)
    t = np.arange(n) / sr
    if kind == "pad":
        e = np.minimum(1, t / 0.6) * np.minimum(1, (d - t) / 0.8 + 0.001).clip(0, 1)
        w = np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * f * 2.003 * t) + 0.25 * np.sin(2 * np.pi * f * 3 * t) + 0.5 * np.sin(2 * np.pi * f * 0.997 * t)
    elif kind == "pluck":
        e = np.exp(-4.5 * t) * np.minimum(1, t / 0.004)
        w = np.sin(2 * np.pi * f * t) + 0.45 * np.sin(2 * np.pi * f * 2 * t) * np.exp(-3 * t) + 0.2 * np.sin(2 * np.pi * f * 3 * t)
    elif kind == "piano":
        e = np.exp(-2.2 * t) * np.minimum(1, t / 0.003)
        w = np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * f * 2 * t) * np.exp(-2 * t) + 0.25 * np.sin(2 * np.pi * f * 3 * t) * np.exp(-3 * t) + 0.1 * np.sin(2 * np.pi * f * 4 * t)
    elif kind == "voice":
        e = np.minimum(1, t / 0.35) * np.clip((d - t) / 0.5, 0, 1)
        v = 1 + 0.007 * np.sin(2 * np.pi * 5.3 * t + f)
        ph = 2 * np.pi * np.cumsum(f * v) / sr
        w = sum(np.sin(ph * h) * a for h, a in ((1, 1), (2, .6), (3, .5), (4, .3), (5, .2), (6, .1)))
    elif kind == "brass":
        e = np.minimum(1, t / 0.25) * np.clip((d - t) / 0.4, 0, 1)
        ph = 2 * np.pi * f * t
        w = np.tanh(1.8 * sum(np.sin(ph * h) / h for h in range(1, 9)))
    elif kind == "bell":
        e = np.exp(-1.3 * t) * np.minimum(1, t / 0.002)
        w = np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * f * 2.76 * t) * np.exp(-2 * t) + 0.3 * np.sin(2 * np.pi * f * 5.4 * t) * np.exp(-3 * t)
    else:
        e = np.ones(n); w = np.sin(2 * np.pi * f * t)
    buf[s:s + n] += w * e * amp


def drum(buf, t0, amp, f0=110, f1=32, d=0.9, sr=MSR, noise=0.5):
    s = int(t0 * sr)
    n = min(int(d * sr), len(buf) - s)
    if n <= 0:
        return
    t = np.arange(n) / sr
    f = f1 + (f0 - f1) * np.exp(-t * 14)
    body = np.sin(2 * np.pi * np.cumsum(f) / sr) * np.exp(-t * 4.5)
    nz = lp(rng.standard_normal(n), 10) * np.exp(-t * 14) * noise
    buf[s:s + n] += (body + nz) * amp


def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def music_finish(x, sr=MSR, rv=0.35):
    x = reverb(x, sr, rv, taps=((0.09, .5), (0.17, .4), (0.29, .32), (0.47, .25), (0.71, .18), (1.0, .12)))
    x = np.tanh(x * 0.9)
    x = fade(x, 1.2, 1.6, sr)
    return norm(x, 0.85)


def theme1():
    bpm, dur = 66, 48.0
    buf = np.zeros(int(dur * MSR))
    beat = 60 / bpm
    D = [50, 53, 57]  # D3 F3 A3
    for bar in range(int(dur / (beat * 4))):
        t0 = bar * beat * 4
        root = [38, 38, 34, 36][bar % 4]
        for m in (root, root + 12):
            note(buf, t0, hz(m), beat * 4.2, 0.22, kind="pad")
        for m in (root + 19, root + 22, root + 26):
            note(buf, t0, hz(m), beat * 4.2, 0.09, kind="pad")
        for b in range(4):
            if b in (0, 2):
                drum(buf, t0 + b * beat, 0.9 if b == 0 else 0.6, 100, 34, 0.8)
        # march pluck motif
        for i, off in enumerate((0, 3, 7, 3, 0, 7, 10, 7)):
            note(buf, t0 + i * beat / 2, hz(root + 24 + off), 0.6, 0.12, kind="pluck")
        if bar % 4 == 3:
            for m in (62, 65, 69, 74):
                note(buf, t0, hz(m), beat * 4, 0.07, kind="voice")
    return music_finish(buf)


def theme2():
    bpm, dur = 112, 48.0
    buf = np.zeros(int(dur * MSR))
    beat = 60 / bpm
    prog = [38, 41, 36, 43]
    for bar in range(int(dur / (beat * 4))):
        t0 = bar * beat * 4
        root = prog[bar % 4]
        for m in (root, root + 12, root + 19):
            note(buf, t0, hz(m), beat * 4.1, 0.2, kind="brass" if bar % 2 else "pad")
        for m in (root + 24, root + 27, root + 31):
            note(buf, t0, hz(m), beat * 4.1, 0.08, kind="voice")
        for b in range(8):
            tb = t0 + b * beat / 2
            if b % 4 == 0:
                drum(buf, tb, 1.0, 120, 36, 0.7)
            elif b % 2 == 1:
                drum(buf, tb, 0.25, 220, 90, 0.25, noise=1.2)
            elif b == 6:
                drum(buf, tb, 0.7, 90, 50, 0.5)
        arp = (0, 7, 12, 15, 19, 15, 12, 7)
        for i in range(16):
            note(buf, t0 + i * beat / 4, hz(root + 24 + arp[i % 8] + (12 if i % 8 == 4 else 0)), 0.3, 0.075, kind="pluck")
        if bar % 4 in (2, 3):
            for i, m in enumerate((74, 72, 69, 67)[::1 if bar % 4 == 2 else -1]):
                note(buf, t0 + i * beat, hz(m), beat * 0.95, 0.12, kind="voice")
    return music_finish(buf, rv=0.4)


def theme3():
    bpm, dur = 54, 56.0
    buf = np.zeros(int(dur * MSR))
    beat = 60 / bpm
    nb = int(dur / (beat * 4))
    for bar in range(nb):
        t0 = bar * beat * 4
        root = [26, 26, 25, 24][bar % 4]  # very low D, D, C#, C
        note(buf, t0, hz(root), beat * 4.1, 0.34, kind="brass")
        note(buf, t0, hz(root + 12), beat * 4.1, 0.2, kind="pad")
        for m in (root + 24, root + 27, root + 30, root + 31):  # dissonant cluster
            note(buf, t0, hz(m), beat * 4.2, 0.07, kind="pad")
        drum(buf, t0, 1.3, 70, 24, 1.6, noise=0.8)
        drum(buf, t0 + beat * 2, 1.0, 70, 24, 1.4, noise=0.8)
        drum(buf, t0 + beat * 3.5, 0.5, 90, 30, 0.9)
        # haunting motif, sung
        motif = (62, 65, 64, 60) if bar % 2 == 0 else (62, 67, 65, 63)
        for i, m in enumerate(motif):
            note(buf, t0 + i * beat, hz(m), beat * 1.1, 0.13, kind="voice")
            note(buf, t0 + i * beat, hz(m - 12), beat * 1.1, 0.09, kind="voice")
        note(buf, t0 + beat * 2, hz(86 + (bar % 3)), 2.5, 0.05, kind="bell")
    wind = lp(rng.standard_normal(len(buf)), 40)
    wind *= 0.5 + 0.5 * np.sin(np.arange(len(buf)) / MSR * 0.35)
    buf += wind * 0.9
    return music_finish(buf, rv=0.6)


def ending():
    bpm, dur = 72, 64.0
    buf = np.zeros(int(dur * MSR))
    beat = 60 / bpm
    prog = [(50, [62, 66, 69]), (47, [62, 66, 71]), (43, [62, 67, 71]), (45, [64, 69, 73])]
    for bar in range(int(dur / (beat * 4))):
        t0 = bar * beat * 4
        root, tri = prog[bar % 4]
        note(buf, t0, hz(root), beat * 4.1, 0.2, kind="pad")
        for m in tri:
            note(buf, t0, hz(m), beat * 4.1, 0.08, kind="pad")
        for i in range(8):
            m = tri[i % 3] + 12 * (1 + (i // 3 % 2))
            note(buf, t0 + i * beat / 2, hz(m), 2.0, 0.12 if bar >= 1 else 0.09, kind="piano")
        if bar >= 4:
            melody = [(81, 0), (79, 1), (78, 2), (74, 3)] if bar % 2 == 0 else [(76, 0), (78, 1), (81, 2), (83, 3)]
            for m, i in melody:
                note(buf, t0 + i * beat, hz(m), beat * 1.1, 0.1, kind="voice")
        if bar >= 8:
            note(buf, t0, hz(root + 36), 3.0, 0.07, kind="bell")
        if bar >= 8 and bar % 2 == 0:
            drum(buf, t0, 0.5, 90, 34, 1.0, noise=0.3)
    return music_finish(buf, rv=0.5)


if __name__ == "__main__":
    for name, fn in (("roar", roar), ("stomp", stomp), ("wave", wave), ("zap", zap), ("slash", slash), ("charge", charge),
                     ("transform", transform), ("spirit", spirit), ("chime", chime), ("bleat", bleat)):
        write(name, fade(fn()))
        print("sfx", name)
    for name, fn in (("theme1", theme1), ("theme2", theme2), ("theme3", theme3), ("ending", ending)):
        sf.write(os.path.join(SND, name + ".ogg"), fn().astype(np.float32), MSR, format="OGG", subtype="VORBIS")
        print("music", name)
    sounds = {}
    for n in ("roar", "stomp", "wave", "zap", "slash", "charge", "transform", "spirit", "chime", "bleat"):
        sounds[n] = {"sounds": [{"name": "forgottengreat:" + n}]}
    for n in ("theme1", "theme2", "theme3", "ending"):
        sounds[n] = {"sounds": [{"name": "forgottengreat:" + n, "stream": True}]}
    json.dump(sounds, open(os.path.join(OUT, "sounds.json"), "w"), indent=2)
