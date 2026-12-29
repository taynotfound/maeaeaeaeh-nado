#!/usr/bin/env python3
"""Baut alle Sounds des Spiels nach app/src/main/res/raw (braucht numpy + ffmpeg).

Die Ziegen sind echt: "Herd of goats bleating" von stephan (pdsounds.org), gemeinfrei.
Alles andere ist synthetisch.
"""
import pathlib
import subprocess
import numpy as np

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE.parent / "app/src/main/res/raw"
SR = 44100
rng = np.random.default_rng(7)


def t(d): return np.arange(int(d * SR)) / SR


def band(x, lo, hi):
    f = np.fft.rfft(x, axis=0)
    q = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(q, 1)) ** 6) / (1 + (q / hi) ** 6)
    return np.fft.irfft(f * (g if x.ndim == 1 else g[:, None]), len(x), axis=0)


def noise(d, lo, hi):
    x = band(rng.standard_normal(int(d * SR)), lo, hi)
    return x / np.abs(x).max()


def fade(x, a=.008, b=.03):
    n, m = int(a * SR), int(b * SR)
    x = x.copy()
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m)
    return x


def norm(x, p=.89): return x / np.abs(x).max() * p


def sweep(d, f0, f1, curve=1.0):
    u = np.linspace(0, 1, int(d * SR)) ** curve
    return np.sin(2 * np.pi * np.cumsum(f0 + (f1 - f0) * u) / SR)


def pitch(x, r): return np.interp(np.arange(0, len(x) - 1, r), np.arange(len(x)), x)


def mix(d, *parts):
    y = np.zeros(int(d * SR))
    for at, x, g in parts:
        i = int(at * SR)
        x = x[: len(y) - i]
        y[i:i + len(x)] += x * g
    return y


def save(name, x, rate="96k"):
    x = np.clip(x, -1, 1).astype("<f4")
    ch = 1 if x.ndim == 1 else 2
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", str(ch), "-i", "-",
                    "-map_metadata", "-1", "-c:a", "libvorbis", "-b:a", rate, str(OUT / f"{name}.ogg")],
                   input=x.tobytes(), check=True)


def goats():
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(HERE / "ziegenherde_pd.ogg"), "-ac", "1", "-ar", str(SR),
                          "-f", "f32le", "-"], capture_output=True, check=True).stdout
    herd = np.frombuffer(raw, "<f4").astype(float)
    cut = lambda a, b: norm(fade(band(herd[int(a * SR):int(b * SR)], 260, 9000)))
    loud, natural, high = cut(4.32, 4.98), cut(21.25, 21.9), cut(39.2, 40.1)

    def laugh(src, n, r0, r1, gap):
        """Zerhackt einen Meckerer in 'mä-hä-hä-hä' mit fallender Tonhoehe."""
        parts, at = [(0, pitch(src, r0), 1.0)], len(src) / r0 / SR * .82
        ha = src[int(.18 * SR):int(.18 * SR) + int(.17 * SR)]
        for k in range(n):
            r = r0 + (r1 - r0) * k / max(1, n - 1)
            h = fade(pitch(ha, r * (1.05 if k % 2 else 1)), .012, .06)
            parts.append((at, h, 1.0 - .45 * k / n))
            at += gap * (1 + .35 * k / n)
        return norm(np.tanh(1.5 * mix(at + .3, *parts)))

    big = laugh(loud, 9, 1.08, .8, .15)
    save("goat_laugh", norm(mix(3.4, (0, big, 1), (.95, pitch(natural, 1.15), .55), (1.55, laugh(high, 4, 1.0, .85, .16), .4))))
    save("goat_short", laugh(loud, 4, 1.25, 1.05, .12))
    save("goat_short2", norm(mix(1.3, (0, natural, 1), (.5, pitch(natural, .9), .8))))


def effects():
    # Tentakel-Klatscher: Knall, nasser Koerper, Nachtropfen
    d = t(1.1)
    slap = noise(1.1, 300, 7000) * np.exp(-d * 45) + .9 * sweep(1.1, 160, 45, .4) * np.exp(-d * 9)
    wet = noise(1.1, 250, 1500) * np.exp(-d * 7) * (.5 + .5 * np.sin(2 * np.pi * (31 - 14 * d) * d))
    drip = [(.55 + .13 * k, sweep(.05, 500 + 90 * k, 1200) * np.exp(-t(.05) * 50), .3) for k in range(4)]
    save("splat", norm(np.tanh(1.6 * mix(1.1, (0, slap, 1), (.03, wet, .8), *drip))))

    # Fliege: schmalbandiger Saegezahn, der stereo um den Kopf kreist und sich zwischendurch hinsetzt
    n = 7 * SR
    d = np.arange(n) / SR
    wob = np.interp(d, np.linspace(0, 7, 36), rng.uniform(-1, 1, 36))
    ph = np.cumsum(205 + 28 * wob + 6 * np.sin(2 * np.pi * 9 * d)) / SR
    buzz = sum(np.sin(2 * np.pi * k * ph) / k ** .8 for k in range(1, 22))
    near = np.clip(.45 + .55 * np.interp(d, np.linspace(0, 7, 22), rng.uniform(-.6, 1, 22)), .08, 1)
    sit = np.interp(d, [0, .15, 2.6, 2.68, 3.15, 3.2, 5.3, 5.36, 5.7, 5.76, 6.8, 7], [0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0])
    pan = .5 + .45 * np.interp(d, np.linspace(0, 7, 15), rng.uniform(-1, 1, 15))
    f = band(buzz, 300, 5200) * near * sit
    save("fly", norm(np.stack([f * np.sqrt(1 - pan), f * np.sqrt(pan)], 1), .7))

    # Gehirn: Druckaufbau, PLOPP, Glibber
    d = t(.42)
    pop = mix(.42, (0, sweep(.09, 300, 900) * np.linspace(.1, .5, int(.09 * SR)), 1),
              (.09, sweep(.08, 1300, 160, .5) * np.exp(-t(.08) * 25), 1.2),
              (.1, noise(.3, 400, 2400) * np.exp(-t(.3) * 14) * (.5 + .5 * np.sign(np.sin(2 * np.pi * 38 * t(.3)))), .6))
    save("brain", norm(fade(pop)))

    d = t(.75)
    crunch = noise(.75, 60, 1500) * np.exp(-d * 6) + .8 * sweep(.75, 90, 32) * np.exp(-d * 5)
    bricks = [(rng.uniform(.02, .5), noise(.05, 500, 4500) * np.exp(-t(.05) * 70), rng.uniform(.2, .7)) for _ in range(16)]
    save("crunch", norm(np.tanh(1.5 * mix(.8, (0, crunch, 1), *bricks))))
    save("small", norm(fade(noise(.2, 300, 3800) * np.exp(-t(.2) * 24))))

    bite = lambda: noise(.09, 700, 6500) * np.exp(-t(.09) * 50) + .6 * sweep(.09, 260, 90) * np.exp(-t(.09) * 30)
    save("chomp", norm(mix(.42, (0, bite(), 1), (.13, bite(), .9), (.26, bite(), .8))))

    d = t(.5)
    save("squid", norm(fade((noise(.5, 200, 1700) * (.5 + .5 * np.sin(2 * np.pi * 26 * d)) + .7 * sweep(.5, 120, 420, 2) * np.sin(np.pi * d / .5)) * np.exp(-d * 4))))

    # Kinder: Lotusfloete rauf und wieder runter
    d = t(.85)
    f = 520 + 900 * np.sin(np.pi * d / .85) ** 1.4 + 18 * np.sin(2 * np.pi * 6.5 * d)
    ph = 2 * np.pi * np.cumsum(f) / SR
    save("kids", norm(fade((np.sin(ph) + .2 * np.sin(2 * ph) + .06 * noise(.85, 900, 5000)) * (.4 + .6 * np.sin(np.pi * d / .85)), .02, .1), .7))

    # Schockstarre: Glas/Eis
    ice = [(k * .035, np.sin(2 * np.pi * fq * t(.7)) * np.exp(-t(.7) * 8), .5) for k, fq in enumerate([2093, 2637, 3136, 3951, 5274])]
    save("freeze", norm(mix(.9, *ice), .6))
    d = t(.8)
    save("splash", norm(fade(noise(.8, 250, 4200) * np.exp(-d * 6) + .8 * sweep(.8, 220, 70) * np.exp(-d * 12))))
    save("tire", norm(fade(mix(.4, (0, sweep(.18, 170, 85) * np.exp(-t(.18) * 18), 1), (.17, sweep(.18, 210, 110) * np.exp(-t(.18) * 20), .7)))))
    save("gust", norm(fade(noise(.45, 400, 3000) * np.sin(np.pi * t(.45) / .45) ** 2), .5))
    save("click", norm(fade(sweep(.05, 900, 500) * np.exp(-t(.05) * 60), .001, .01), .5))
    save("nope", norm(fade(np.sign(sweep(.22, 150, 95)) * np.exp(-t(.22) * 9)), .35))
    ka = lambda fq: (np.sin(2 * np.pi * fq * t(.5)) + .4 * np.sin(2 * np.pi * fq * 2.76 * t(.5))) * np.exp(-t(.5) * 11)
    save("buy", norm(mix(.7, (0, noise(.04, 1500, 7000), .5), (.05, ka(1318), 1), (.14, ka(1975), 1)), .65))

    # Windschleife, nahtlos ueberblendet
    d, x = 6.0, .5
    w = noise(d + x, 90, 700) + .35 * noise(d + x, 500, 2300)
    w *= 1 + .35 * np.sin(2 * np.pi * np.arange(len(w)) / SR / 3.0)
    k = int(x * SR)
    r = np.linspace(0, 1, k)
    w[:k] = w[:k] * np.sqrt(r) + w[-k:] * np.sqrt(1 - r)
    save("wind", norm(w[:-k], .7), "64k")


def drama():
    # Donner: Riss, dann langes Grollen
    d = t(2.2)
    thunder = noise(2.2, 900, 8000) * np.exp(-d * 26) + 1.3 * noise(2.2, 35, 260) * np.exp(-d * 2.1) * (.6 + .4 * np.sin(2 * np.pi * 5.3 * d + 2 * np.sin(9 * d)))
    save("thunder", norm(fade(np.tanh(1.8 * thunder), .002, .4)))
    # Stufenaufstieg: Sog nach oben, dann Blech-Akkord
    brass = lambda f, l: np.tanh(1.4 * sum(np.sin(2 * np.pi * f * k * t(l)) / k for k in range(1, 9))) * np.exp(-t(l) * 3.2)
    rise = (noise(.32, 500, 5000) + sweep(.32, 180, 900)) * np.linspace(0, 1, int(.32 * SR)) ** 2
    save("stage", norm(fade(mix(1.35, (0, rise, .6), *[(.3 + .09 * k, fade(brass(f, .95 - .09 * k), .008, .1), .45) for k, f in enumerate([220, 277.2, 329.6, 440])]), .01, .1)))
    pl = lambda f: (np.sin(2 * np.pi * f * t(.22)) + .3 * np.sin(2 * np.pi * f * 3 * t(.22))) * np.exp(-t(.22) * 20)
    save("pling", norm(fade(pl(880), .002, .03), .6))
    # Maehlstrom: Riesenziege im Donner
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(HERE / "ziegenherde_pd.ogg"), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    herd = np.frombuffer(raw, "<f4").astype(float)
    g = norm(fade(band(herd[int(4.32 * SR):int(4.98 * SR)], 260, 9000)))
    save("rage", norm(np.tanh(1.7 * mix(2.4, (0, thunder, .6), (.05, pitch(g, .52), 1), (.07, pitch(g, .78), .6)))))


def comedy():
    def voice(d, f0, forms, vib=9, rough=.02):
        """Saegezahn durch Formanten: klingt wie eine Zeichentrickstimme."""
        x = t(d)
        f = np.interp(x, np.linspace(0, d, len(f0)), f0) * (1 + .035 * np.sin(2 * np.pi * vib * x)) * (1 + rough * band(rng.standard_normal(len(x)), 5, 60) * 6)
        ph = np.cumsum(f) / SR
        src = 2 * (ph % 1) - 1 + .08 * rng.standard_normal(len(x))
        spec = np.fft.rfft(src); q = np.fft.rfftfreq(len(x), 1 / SR)
        g = sum(a / (1 + ((q - c) / w) ** 2) for c, w, a in forms)
        return norm(fade(np.fft.irfft(spec * g, len(x)), .015, .08))
    AH = [(780, 90, 1), (1250, 110, .7), (2700, 180, .35), (3500, 250, .15)]
    IH = [(620, 80, .8), (1900, 130, 1), (2900, 200, .5)]
    save("scream", voice(.75, [420, 640, 610, 560, 380], AH, 8), "80k")
    save("scream2", voice(.95, [520, 760, 900, 880, 700, 340], IH, 12), "80k")
    d = t(1.7)
    gurgle = noise(1.7, 180, 1400) * (.55 + .45 * np.sin(2 * np.pi * (7 + 9 * d) * d)) * np.interp(d, [0, .12, 1.0, 1.7], [0, 1, .7, 0])
    save("flush", norm(mix(1.7, (0, noise(.05, 1200, 5000) * np.exp(-t(.05) * 60), .5), (.04, gurgle, 1), (1.05, sweep(.5, 420, 90) * np.exp(-t(.5) * 5), .5))), "80k")
    bl = lambda f: np.sign(np.sin(2 * np.pi * f * t(.07))) * np.exp(-t(.07) * 18)
    save("news", norm(fade(mix(.36, (0, bl(880), 1), (.09, bl(1174), 1), (.18, bl(1568), 1)), .002, .05), .4), "64k")


def music():
    """Moll-Polka fuer Tuba, Quetschkommode und Topfdeckel. 16 Takte, Schleife."""
    beat = 60 / 138
    total = int(round(32 * beat * SR))
    y = np.zeros(total)
    hz = lambda m: 440 * 2 ** ((m - 69) / 12)

    def put(at, x, g):
        idx = (int(at * beat * SR) + np.arange(len(x))) % total
        np.add.at(y, idx, x * g)

    def tuba(m, l=.8):
        d = t(l * beat)
        q = 2 * np.pi * hz(m) * d
        return fade(np.tanh(1.6 * (np.sin(q) + .5 * np.sin(2 * q) + .25 * np.sin(3 * q))) * np.exp(-d * 3), .012, .05)

    def reed(m, l):
        d = t(l * beat)
        o = sum(sum(np.sin(2 * np.pi * hz(m) * c * k * d) / k for k in (1, 2, 3, 5, 7)) for c in (1, 1.008))
        return fade(o * (.85 + .15 * np.sin(2 * np.pi * 6 * d)), .015, .04) * .4

    chords = "Am Am E E E E Am Am Dm Dm Am Am E E Am Am".split()
    notes = {"Am": (45, 40, (57, 60, 64)), "E": (40, 47, (56, 59, 64)), "Dm": (38, 45, (57, 62, 65))}
    for bar, c in enumerate(chords):
        lo, hi, tri = notes[c]
        put(bar * 2, tuba(lo), .5)
        put(bar * 2 + 1, tuba(hi), .45)
        for off in (.5, 1.5):
            for m in tri:
                put(bar * 2 + off, reed(m, .3), .13)
            put(bar * 2 + off, noise(.06, 3500, 11000) * np.exp(-t(.06) * 60), .12)
    mel = [(76, .5), (75, .5), (76, .5), (72, .5), (69, 1), (69, 1), (71, .5), (72, .5), (71, .5), (68, .5), (64, 2),
           (71, .5), (70, .5), (71, .5), (68, .5), (64, 1), (68, 1), (69, .5), (71, .5), (72, .5), (74, .5), (76, 2),
           (77, .5), (76, .5), (77, .5), (74, .5), (69, 1), (74, 1), (76, .5), (75, .5), (76, .5), (72, .5), (69, 2),
           (68, .5), (69, .5), (71, .5), (72, .5), (74, .5), (71, .5), (68, .5), (64, .5), (69, 1), (76, 1), (69, 1), (0, 1)]
    at = 0
    for m, l in mel:
        if m:
            put(at, reed(m, l * .9), .3)
        at += l
    assert at == 32, at
    save("music", norm(y, .75), "80k")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    goats()
    effects()
    music()
    drama()
    comedy()
