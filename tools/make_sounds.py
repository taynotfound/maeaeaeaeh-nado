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


def nonsense():
    """Alles, wofuer man sich im Studio schaemt."""
    def glide(f0, d): return np.interp(t(d), np.linspace(0, d, len(f0)), f0)

    def throat(f0, d, forms, rough=0.0, vib=0.0, harm=1.0):
        """Saegezahn durch Formanten."""
        x = t(d)
        f = glide(f0, d) * (1 + vib * np.sin(2 * np.pi * 6 * x))
        if rough:
            f = f * (1 + rough * norm(band(rng.standard_normal(len(x)), 8, 70), 1))
        src = 2 * ((np.cumsum(f) / SR) % 1) - 1 + .05 * rng.standard_normal(len(x))
        spec = np.fft.rfft(src * harm)
        q = np.fft.rfftfreq(len(x), 1 / SR)
        g = sum(a / (1 + ((q - c) / w) ** 2) for c, w, a in forms)
        return norm(fade(np.fft.irfft(spec * g, len(x)), .02, .08))

    def env(d, a, r): return np.interp(t(d), [0, a, d - r, d], [0, 1, .85, 0])
    MU = [(300, 90, 1), (700, 120, .5), (2300, 300, .12)]
    AH = [(780, 100, 1), (1250, 130, .7), (2700, 250, .3)]
    save("moo", throat([110, 135, 150, 148, 140, 118], 1.35, MU, .02) * env(1.35, .18, .3), "80k")
    save("moo2", throat([150, 190, 200, 170, 120], .9, [(450, 110, 1), (900, 150, .7), (2300, 300, .2)], .04) * env(.9, .06, .2), "80k")
    save("sheep", throat([330, 340, 325, 300], .8, AH, 0, .07) * (.65 + .35 * np.sin(2 * np.pi * 11 * t(.8))), "80k")
    save("oma", throat([300, 520, 610, 560, 380, 300], .8, [(420, 90, 1), (900, 120, .6), (2600, 200, .25)], .02, .05), "80k")
    save("bonk", norm(fade(mix(.35, (0, sweep(.3, 420, 210) * np.exp(-t(.3) * 16), 1), (0, sweep(.3, 1130, 900) * np.exp(-t(.3) * 26), .5), (0, noise(.02, 800, 6000), .5)), .001, .05)), "80k")
    d = t(.42)
    ph = 2 * np.pi * np.cumsum(glide([82, 78, 77, 74], .42)) / SR
    save("tuba", norm(fade(np.tanh(2.4 * (np.sin(ph) + .6 * np.sin(2 * ph) + .4 * np.sin(3 * ph) + .2 * np.sin(5 * ph))) * env(.42, .03, .18), .01, .05)), "80k")

    def fart(d, f0, wob):
        x = t(d)
        f = glide(f0, d) * (1 + wob * norm(band(rng.standard_normal(len(x)), 3, 28), 1))
        p = (np.cumsum(f) / SR) % 1
        flap = np.exp(-p * 7) * np.sin(2 * np.pi * p * 4.5)
        return norm(fade(np.tanh(2.2 * band(flap + .22 * rng.standard_normal(len(x)) * np.exp(-p * 5), 70, 1700)) * env(d, .02, .12), .005, .06))
    save("fart", fart(.75, [95, 120, 105, 80, 62], .25), "80k")
    save("fart2", fart(.5, [150, 230, 310, 420], .15), "80k")
    save("burp", throat([95, 120, 105, 88, 70], .7, [(560, 130, 1), (1000, 160, .8), (2400, 300, .2)], .32) * env(.7, .03, .2), "80k")
    save("hiccup", norm(mix(.3, (0, throat([380, 720], .13, AH), 1), (.13, noise(.03, 500, 3000), .3))), "64k")
    x = t(.6)
    save("boing", norm(fade(np.sin(2 * np.pi * np.cumsum(210 + 120 * np.exp(-x * 4) * np.sin(2 * np.pi * 13 * x) + 140 * x) / SR) * np.exp(-x * 5) + .4 * np.sin(2 * np.pi * np.cumsum(430 + 240 * np.exp(-x * 4) * np.sin(2 * np.pi * 13 * x)) / SR) * np.exp(-x * 8), .002, .05)), "80k")
    sq = lambda f, d: np.tanh(3 * np.sin(2 * np.pi * f * t(d)))
    save("honk", norm(fade(mix(.5, (0, fade(sq(392, .13) + sq(494, .13)), 1), (.18, fade(sq(392, .3) + sq(494, .3)), 1)), .004, .04), .55), "80k")
    save("alarm", norm(fade(np.tanh(2 * np.sin(2 * np.pi * np.cumsum(850 + 450 * sum(np.sign(np.sin(2 * np.pi * 7 * t(1.1) * k)) / k for k in (1,)) * .5) / SR)) * np.interp(t(1.1), [0, .8, 1.1], [1, .8, 0]), .004, .05), .4), "80k")
    save("kaching", norm(mix(.8, (0, noise(.05, 1500, 8000) * np.exp(-t(.05) * 50), .7), (.09, noise(.04, 1500, 8000), .5), *[(.12, np.sin(2 * np.pi * f * t(.65)) * np.exp(-t(.65) * k), g) for f, k, g in ((2093, 7, 1), (3136, 8, .6), (5274, 12, .3))]), .55), "80k")
    save("duck", norm(mix(.42, (0, throat([900, 1350, 1150], .16, [(1500, 300, 1), (3000, 500, .7)]), 1), (.19, throat([800, 1050, 700], .2, [(1300, 300, 1), (2800, 500, .7)]), .7)), .7), "80k")
    save("noot", throat([330, 345, 340, 300], .42, [(420, 80, 1), (1100, 120, .5), (2500, 200, .3)], .02) * env(.42, .02, .08), "80k")

    def brass(f0, d, g=1.0):
        q = 2 * np.pi * np.cumsum(glide(f0, d)) / SR
        return fade(np.tanh(1.8 * sum(np.sin(k * q) / k ** .8 for k in range(1, 9)) * .5) * env(d, .04, .08), .01, .05) * g
    save("trombone", norm(mix(2.1, (0, brass([233, 233], .34), 1), (.38, brass([220, 220], .34), 1), (.76, brass([208, 208], .34), 1), (1.14, brass(list(196 * (1 + .045 * np.sin(np.linspace(0, 34, 60))) * np.linspace(1, .9, 60)), .92), 1)), .7), "80k")
    x = t(.8)
    save("slide", norm(fade(np.sin(2 * np.pi * np.cumsum(np.interp(x, [0, .4, .8], [500, 1700, 420])) / SR) + .06 * noise(.8, 900, 5000), .02, .1), .45), "80k")
    crowd = np.zeros(int(1.3 * SR))
    for _ in range(14):
        f = rng.uniform(140, 420)
        v = throat([f * .9, f * 1.25, f * 1.1, f * .8], rng.uniform(.8, 1.1), AH if rng.random() < .5 else [(480, 100, 1), (900, 140, .7), (2600, 250, .3)], .01)
        i = int(rng.uniform(0, .18) * SR)
        crowd[i:i + len(v)] += v[:len(crowd) - i]
    save("crowd", norm(fade(crowd, .05, .15), .7), "80k")
    tom = lambda f: sweep(.25, f * 1.4, f) * np.exp(-t(.25) * 13)
    save("drum", norm(mix(1.5, (0, tom(190), 1), (.13, tom(130), 1), (.34, tom(75), 1), (.34, noise(1.1, 3500, 14000) * np.exp(-t(1.1) * 5), .5))), "80k")
    bub = lambda f: sweep(.11, f, f * 2.3, 2) * np.sin(np.pi * t(.11) / .11)
    save("blubb", norm(mix(.55, (0, bub(280), 1), (.12, bub(380), .8), (.21, bub(240), 1), (.36, bub(460), .7))), "80k")
    save("bell", norm(fade(sum(np.sin(2 * np.pi * 620 * r * t(1.0)) * np.exp(-t(1.0) * k) * g for r, k, g in ((1, 5, 1), (1.51, 7, .7), (2.32, 10, .5), (3.7, 16, .3))), .001, .05), .6), "80k")
    kick = lambda: sweep(.18, 150, 48) * np.exp(-t(.18) * 14)
    hat = lambda: noise(.05, 6000, 14000) * np.exp(-t(.05) * 60)
    clap = lambda: noise(.12, 900, 5000) * np.exp(-t(.12) * 28)
    b = 60 / 122
    disco = np.zeros(int(14 * b * SR) + SR)

    def add(at, y, g):
        i = int(at * b * SR)
        disco[i:i + len(y)] += y * g
    roots = [45, 45, 41, 43, 45, 45, 41]
    for q in range(14):
        add(q, kick(), 1.1); add(q + .5, hat(), .35)
        if q % 2: add(q, clap(), .55)
        n = 440 * 2 ** ((roots[q // 2] - 69) / 12)
        for h in range(4):
            y = np.tanh(2 * np.sin(2 * np.pi * n * (2 if h % 2 else 1) * t(.2 * b))) * np.exp(-t(.2 * b) * 9)
            add(q + h * .25, fade(y, .003, .02), .38)
        for f in (4, 4 * 1.189, 6):
            add(q + .5, fade(np.sign(np.sin(2 * np.pi * n * f * t(.22 * b))) * .3, .004, .03), .16)
    save("disco", norm(np.tanh(1.2 * disco[:int(14.2 * b * SR)]), .8), "80k")
    save("boss", norm(np.tanh(1.4 * mix(2.2, (0, brass([98, 98], .3), 1), (.34, brass([98, 98], .3), 1), (.68, brass([98, 98], .3), 1), (1.02, brass([78, 77, 74], 1.1), 1.2), *[(k * .34, kick(), 1.2) for k in range(4)], (1.02, noise(1.1, 60, 500) * np.exp(-t(1.1) * 3), .8)))), "80k")
    save("boss_hit", norm(mix(.45, (0, throat([260, 330, 210], .3, AH, .06), 1), (0, sweep(.2, 190, 70) * np.exp(-t(.2) * 14), 1), (0, noise(.05, 400, 4000), .4))), "80k")
    boom = noise(1.6, 40, 420) * np.exp(-t(1.6) * 3.2) + .8 * sweep(1.6, 95, 28) * np.exp(-t(1.6) * 3)
    fall = np.sin(2 * np.pi * np.cumsum(np.interp(t(1.0), [0, 1], [1500, 260])) / SR)
    save("boss_dead", norm(np.tanh(1.5 * mix(2.9, (0, throat([420, 520, 300, 160], .8, AH, .08), .8), (.2, fall, .35), (1.15, boom, 1.4)))), "80k")


def outbreak():
    """Konkurrenz und kaputte Leitungen."""
    n = int(.5 * SR)
    gate = np.repeat(rng.random(50) > .42, n // 50 + 1)[:n]
    save("zap", norm(fade((np.sign(sweep(.5, 110, 95)) * .5 + noise(.5, 1500, 9000)[:n]) * gate * np.exp(-t(.5) * 4))))
    save("hiss", norm(fade(noise(1.2, 2500, 11000) * (.7 + .3 * np.sin(2 * np.pi * 7 * t(1.2))), .05, .5), .5))
    x = t(1.5)
    save("boom", norm(fade(np.tanh(3 * (sweep(1.5, 120, 28, .4) * np.exp(-x * 3.4) + noise(1.5, 30, 1800) * np.exp(-x * 4.5))), .002, .3)))
    # Stimmen: Saegezahn durch zwei Formanten
    def voice(d, f, forms, rough=0.0):
        ph = np.cumsum(f * (1 + rough * band(rng.standard_normal(int(d * SR)), 5, 40) * 6)) / SR
        saw = 2 * (ph % 1) - 1
        return norm(sum(band(saw, a, b) * g for a, b, g in forms))
    x = t(1.2)
    save("zombie", norm(fade(voice(1.2, 78 - 18 * x + 5 * np.sin(2 * np.pi * 5 * x), [(250, 700, 1), (900, 1300, .5)], .05) + .15 * noise(1.2, 300, 2500), .15, .4)))
    y = np.zeros(int(.75 * SR))
    for k in range(7):
        s = fade(sweep(.055, 3400 + 500 * (k % 3), 2100, .7) + .3 * noise(.055, 2500, 8000)[:int(.055 * SR)], .004, .03)
        i = int((.02 + k * .095) * SR); y[i:i + len(s)] += s
    save("squirrel", norm(y, .7))
    x = t(1.5)
    f = (92 - 22 * x) * (1 + .09 * np.sign(np.sin(2 * np.pi * 9 * x)))
    d = voice(1.5, f, [(400, 900, 1), (1500, 2300, .6)], .03) + .6 * voice(1.5, f / 2, [(80, 400, 1)])
    save("demon", norm(fade(np.tanh(2 * mix(1.5, (0, d, 1), (.16, d, .4), (.31, d, .22))), .03, .5)))
    save("cough", norm(mix(.62, (0, fade(noise(.2, 350, 2600) * np.exp(-t(.2) * 14), .004), 1), (.27, fade(noise(.3, 300, 2200) * np.exp(-t(.3) * 11), .004), .8), (0, fade(sweep(.12, 260, 150)), .4), (.27, fade(sweep(.14, 230, 130)), .35))))
    save("dna", norm(mix(.6, *[(k * .06, fade(sweep(.22, q, q) * np.exp(-t(.22) * 14)), 1) for k, q in enumerate((523, 659, 784, 1047, 1319))]), .7))
    x = t(1.1)
    save("tape", norm(mix(1.3, (0, fade(noise(.05, 200, 3000), .002, .02), 1), (.1, fade(noise(.06, 150, 2000), .002, .03), .9), (.2, fade(sweep(1.1, 60, 420, .5) * .5 + .25 * noise(1.1, 1200, 5000) * (.6 + .4 * np.sin(2 * np.pi * 22 * x)), .1, .25), .7))))


def cinema():
    """Vorstellungen, Weltuntergaenge und die Vorgeschichte."""
    def voice(d, f, forms):
        saw = 2 * ((np.cumsum(f * np.ones(int(d * SR))) / SR) % 1) - 1
        return norm(sum(band(saw, a, b) * g for a, b, g in forms))
    ping = lambda q, d=.9, k=5: (np.sin(2 * np.pi * q * t(d)) + .35 * np.sin(2 * np.pi * q * 2.76 * t(d)) * np.exp(-t(d) * 9)) * np.exp(-t(d) * k)
    x = t(.9)
    save("lama", norm(fade(voice(.9, 330 + 130 * np.sin(np.pi * x / .9) + 22 * np.sin(2 * np.pi * 11 * x), [(500, 1100, 1), (1700, 2600, .6)]) * (.75 + .25 * np.sin(2 * np.pi * 23 * x)), .03, .25)))
    save("needle", norm(mix(.5, *[(k * .07, fade(ping(3100 + 260 * (k % 2), .12, 40), .001), 1) for k in range(5)], (0, noise(.4, 5000, 12000) * np.exp(-t(.4) * 14), .3)), .7))
    x = t(1.5)
    save("horn", norm(mix(1.6, *[(a, fade(np.tanh(2 * sum(np.sin(2 * np.pi * q * k * t(l)) / k for k in range(1, 7))), .03, .08), 1) for a, q, l in ((0, 196, .22), (.24, 196, .12), (.38, 262, .22), (.62, 330, .85))])))
    x = t(2.1)
    f = np.interp(x, [0, .5, 1.3, 2.1], [240, 560, 530, 300]) * (1 + .012 * np.sin(2 * np.pi * 5.5 * x))
    q = 2 * np.pi * np.cumsum(f) / SR
    save("howl", norm(fade(np.sin(q) + .4 * np.sin(2 * q) + .15 * np.sin(3 * q) + .04 * noise(2.1, 600, 3000), .15, .6)))
    x = t(2.6)
    save("doom", norm(fade(np.tanh(2.6 * (sweep(2.6, 74, 31, .5) * np.exp(-x * 1.3) + .5 * np.sin(2 * np.pi * 46.5 * x) * np.exp(-x * 1.1) + .35 * noise(2.6, 40, 700) * np.exp(-x * 2.6))), .002, .7)))
    save("hammer", norm(mix(.8, *[(a, fade(ping(920, .18, 26) + noise(.18, 900, 6000) * np.exp(-t(.18) * 60), .001), g) for a, g in ((0, .8), (.22, .9), (.44, 1))]), .7))
    save("glitter", norm(mix(2.2, *[(k * .075, ping(1046.5 * 2 ** (n / 12), .9, 6), .5 + .5 * rng.random()) for k, n in enumerate((0, 4, 7, 12, 9, 16, 12, 19, 16, 24, 19, 28, 24, 31))]), .6))
    # Gruselteppich: reibende Saegen, rueckwaerts atmend, dazu ein Herz
    n = 7.2; x = t(n); y = np.zeros(len(x))
    for q in (55, 58.3, 82.4, 87.6, 116.8):
        y += band(2 * ((q * x + .35 * np.sin(2 * np.pi * .23 * x * q / 55)) % 1) - 1, 60, 900) * (.5 + .5 * np.sin(2 * np.pi * x * q / 320))
    y = norm(y) * np.linspace(.35, 1, len(x)) + .5 * norm(band(rng.standard_normal(len(x)), 1800, 2600)) * (x / n) ** 3
    y += .35 * np.sin(2 * np.pi * np.cumsum(900 + 700 * (x / n) ** 2 + 30 * np.sin(2 * np.pi * 6 * x)) / SR) * (x / n) ** 2
    beat = lambda: fade(sweep(.22, 70, 38) * np.exp(-t(.22) * 12), .004)
    at = [.2]
    while at[-1] < n - .8: at.append(at[-1] + 1.15 - .75 * at[-1] / n)
    save("creep", norm(fade(np.tanh(1.5 * mix(n, (0, y, .55), *[(a + o, beat(), 1.1) for a in at for o in (0, .2)])), .3, .1)))
    # Spieluhr, eine Taste klemmt
    notes = (76, 79, 84, 83, 79, 76, 74, 77, 81, 79, 76, 72, 74, 71, 72, 76, 79, 84, 88, 86, 84, 81, 77, 78, 79, 76, 72, 71)
    save("musicbox", norm(mix(9, *[(.05 + k * .3 + .02 * rng.random(), ping(440 * 2 ** ((m - 69 + (.42 if k % 9 == 7 else 0)) / 12), 1.4, 3.2), .6 + .3 * (k % 4 == 0)) for k, m in enumerate(notes)]), .6))
    save("giggle", norm(mix(.95, *[(k * .125, fade(voice(.1, np.linspace(780 - 28 * k, 620 - 26 * k, int(.1 * SR)), [(700, 1500, 1), (2600, 3800, .5)]), .012, .05), 1 - .08 * k) for k in range(6)]), .75))
    save("pop", norm(fade(sweep(.12, 380, 1250, .6) * np.exp(-t(.12) * 22), .002, .03), .8))
    save("flip", norm(fade(noise(.5, 900, 7000) * np.sin(np.pi * np.minimum(1, t(.5) / .5)) ** 2 * (.7 + .3 * np.sin(2 * np.pi * 34 * t(.5))), .03, .1), .55))


def music2():
    """Zweites Stueck: Dur-Marsch fuer Kazoo, Tuba und Waschbrett. 16 Takte, Schleife."""
    beat = 60 / 126
    total = int(round(32 * beat * SR))
    y = np.zeros(total)
    hz = lambda m: 440 * 2 ** ((m - 69) / 12)

    def put(at, x, g):
        np.add.at(y, (int(at * beat * SR) + np.arange(len(x))) % total, x * g)

    def tuba(m):
        d = t(.75 * beat)
        q = 2 * np.pi * hz(m) * d
        return fade(np.tanh(1.8 * (np.sin(q) + .5 * np.sin(2 * q) + .3 * np.sin(3 * q))) * np.exp(-d * 3), .012, .05)

    def kazoo(m, l):
        d = t(l * beat)
        q = np.cumsum(hz(m) * (1 + .012 * np.sin(2 * np.pi * 6 * d))) / SR
        x = np.tanh(3 * (2 * (q % 1) - 1)) + .3 * np.sin(2 * np.pi * q * 2)
        return fade(norm(band(x, 350, 3200), .5), .02, .04)

    chords = "C C F F G G C C Am Am D D G G C C".split()
    notes = {"C": (48, 43, (60, 64, 67)), "F": (41, 48, (60, 65, 69)), "G": (43, 50, (59, 62, 67)), "Am": (45, 40, (60, 64, 69)), "D": (50, 45, (62, 66, 69))}
    for bar, c in enumerate(chords):
        lo, hi, tri = notes[c]
        put(bar * 2, tuba(lo), .5)
        put(bar * 2 + 1, tuba(hi), .45)
        for off in (.5, 1.5):
            for m in tri:
                d = t(.22 * beat)
                put(bar * 2 + off, fade(np.sin(2 * np.pi * hz(m) * d) + .4 * np.sin(6 * np.pi * hz(m) * d), .004, .03), .11)
        for off in np.arange(0, 2, .25):
            put(bar * 2 + off, noise(.04, 2500, 9000) * np.exp(-t(.04) * 90), .09 if off % .5 else .15)
    mel = [(67, .5), (67, .5), (72, 1), (76, .5), (74, .5), (72, 1), (69, .5), (72, .5), (77, 1), (76, .5), (74, .5), (72, 1),
           (74, .5), (71, .5), (67, 1), (74, .5), (77, .5), (76, .5), (74, .5), (72, .5), (76, .5), (79, 1), (72, 1), (0, 1),
           (81, .5), (80, .5), (81, .5), (76, .5), (72, 1), (69, 1), (78, .5), (77, .5), (78, .5), (74, .5), (69, 1), (66, 1),
           (67, .5), (71, .5), (74, .5), (77, .5), (79, .5), (77, .5), (74, .5), (71, .5), (72, 1), (67, .5), (67, .5), (72, 1), (0, 1)]
    assert sum(l for _, l in mel) == 32, sum(l for _, l in mel)
    at = 0
    for m, l in mel:
        if m:
            put(at, kazoo(m, l * .88), .42)
        at += l
    save("music2", norm(y, .75), "80k")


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
    nonsense()
    outbreak()
    cinema()
    music2()
