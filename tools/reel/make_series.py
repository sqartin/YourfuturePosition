#!/usr/bin/env python3
"""Tanıtım videosu serisi: 7 kısa video (1080x1920, 30 fps, H.264), her biri farklı biçimde.

Önce sahneler ve yazılardaki rakamlar kaydedilir:
    gradle :app:recordPaparazziDebug --tests '*ReelSeries*'
Sonra:
    python3 tools/reel/make_series.py                  # hepsi: store/reel/seri/*.mp4 + kapaklar
    python3 tools/reel/make_series.py 3 5              # yalnızca 3. ve 5. video
    python3 tools/reel/make_series.py --preview 3 1 4.5  # 3. videonun 1. ve 4,5. saniyelerindeki kareler
    python3 tools/reel/make_series.py --prepare        # yalnızca sahne karelerini diske yaz

Yazılardaki yüzdeler ve tutarlar elle yazılmaz; app/build/reel-series/data.json dosyasından,
yani uygulamanın kendi hesabından gelir. Yazılar ve ekranda işaretlenen satırlar Instagram'ın güvenli
alanında durur (üstte 240 pikselden sonra, altta 1500 pikselden önce); sahneler bunun için kaydırılır.
"""
import json
import subprocess
import sys
from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, str(Path(__file__).resolve().parent))
from frames import ROOT, VIDEOS, load_scene  # noqa: E402
from make_reel import (  # noqa: E402
    BRAND, FPS, H, MINT, W, WHITE, Tap, ease_in_out, ease_out, font, rounded_mask, text_block, wrap,
)

OUT = ROOT / "store/reel/seri"
BUILD = ROOT / "app/build/reel-series"
TEST = "ReelSeriesRecordingTest"
SHADOW = 60
INK = (28, 28, 30)
# Sonuç listesindeki satır noktalarının renkleri (açık tema; yurt dışı koyu temada).
DOT_KAMU, DOT_ISSIZ, DOT_YURTDISI_DARK = (37, 125, 224), (236, 70, 71), (226, 77, 139)


@dataclass(frozen=True)
class Theme:
    bg: tuple
    ink: tuple        # başlık
    sub: tuple        # ikincil yazı
    accent: tuple     # vurgu
    on_accent: tuple
    shadow: tuple
    bezel: tuple


GREEN = Theme(BRAND, WHITE, MINT, WHITE, BRAND, (0, 40, 30), (18, 18, 20))
PALE = Theme((225, 242, 236), INK, BRAND, BRAND, WHITE, (70, 120, 104), (18, 18, 20))  # uygulamanın açık yeşili
NIGHT = Theme((18, 20, 19), WHITE, (161, 161, 166), (60, 203, 154), (0, 36, 26), (0, 0, 0), (58, 58, 60))

F_SUB = font("medium", 44)
F_SMALL = font("medium", 30)


def tl(text):
    """Figtree'de ₺ işareti yok; yazılarda "TL" kullanılır."""
    return text.replace("₺", "TL")


def clamp(x):
    return min(max(x, 0.0), 1.0)


def paste(canvas, img, x, y, alpha=1.0):
    """RGBA katmanı tuvale koyar; tuvalin dışına taşan kısmı keser."""
    if alpha <= 0.003:
        return
    x, y = int(round(x)), int(round(y))
    x0, y0 = max(x, 0), max(y, 0)
    x1, y1 = min(x + img.width, canvas.width), min(y + img.height, canvas.height)
    if x1 <= x0 or y1 <= y0:
        return
    if (x0, y0, x1, y1) != (x, y, x + img.width, y + img.height):
        img = img.crop((x0 - x, y0 - y, x1 - x, y1 - y))
    if alpha < 0.997:
        img = img.copy()
        img.putalpha(img.getchannel("A").point(lambda v: int(v * alpha)))
    canvas.alpha_composite(img, (x0, y0))


def fade(t, start, end, fin=0.3, fout=0.2):
    """[start, end) aralığında görünür: (saydamlık, giriş ilerlemesi)."""
    if not (start <= t < end):
        return 0.0, 0.0
    a_in = ease_out((t - start) / fin) if fin > 0 else 1.0
    a_out = 1 - ease_out((t - (end - fout)) / fout) if t > end - fout else 1.0
    return min(a_in, a_out), a_in


# ---------------------------------------------------------------- sahneler

def prepare(name):
    """Sahnenin birleştirilmiş karelerini bir kez diske yazar (bellek dolmasın diye)."""
    folder = BUILD / "frames" / name
    src = VIDEOS / f"com.yourfutureposition.snap_{TEST}_{name}_t00_v.png"
    stamp = folder / ".stamp"
    if not stamp.exists() or stamp.stat().st_mtime < src.stat().st_mtime:
        folder.mkdir(parents=True, exist_ok=True)
        for old in folder.glob("*.png"):
            old.unlink()
        for i, fr in enumerate(load_scene(name, TEST)):
            fr.save(folder / f"{i:04d}.png", compress_level=1)
        stamp.touch()
    return sorted(folder.glob("*.png"))


@lru_cache(maxsize=12)
def _load(path):
    return Image.open(path).convert("RGBA")


class Clip:
    """Bir sahnenin videodaki yeri: [at] anında sahnenin [start]. saniyesinden başlar."""

    def __init__(self, name, at, start=0.0):
        self.files, self.at, self.start = prepare(name), at, start

    def index(self, t):
        i = int(round((t - self.at + self.start) * FPS))
        return min(max(i, int(self.start * FPS)), len(self.files) - 1)

    def frame(self, t):
        return _load(self.files[self.index(t)])


# ---------------------------------------------------------------- yazı ve telefon

class Cap:
    """Üstteki yazı. hook=True ise küçük satır üstte, büyük satır altta."""

    def __init__(self, start, end, title, sub=None, theme=GREEN, hook=False, instant=False, size=None,
                 area=(258, 560)):
        self.start, self.end, self.instant, self.area = start, end, instant, area
        f = font("bold", size or (92 if hook else 84))
        if hook:
            parts = [(sub, F_SUB, theme.sub, 0), (title, f, theme.ink, 14)]
        else:
            parts = [(title, f, theme.ink, 0)] + ([(sub, F_SUB, theme.sub, 18)] if sub else [])
        self.img = text_block(parts, width=960)

    def draw(self, canvas, t):
        alpha, a_in = fade(t, self.start, self.end, fin=0 if self.instant else 0.32)
        if alpha <= 0:
            return
        top, bottom = self.area
        dy = (1 - a_in) * 36 - (1 - alpha if a_in >= 1 else 0) * 14
        paste(canvas, self.img, 0, top + (bottom - top - self.img.height) / 2 + dy, alpha)


class Ring:
    """Ekrandaki bir satırı çerçeveyle işaretler (720x1480 ekran koordinatı)."""

    def __init__(self, start, end, box, color):
        self.start, self.end, self.box, self.color = start, end, box, color

    def draw(self, screen, t):
        alpha, _ = fade(t, self.start, self.end, fin=0.25, fout=0.25)
        if alpha <= 0:
            return
        ov = Image.new("RGBA", screen.size, (0, 0, 0, 0))
        ImageDraw.Draw(ov).rounded_rectangle(self.box, radius=22, outline=self.color + (int(255 * alpha),), width=6)
        screen.alpha_composite(ov)


class RowRing:
    """Sonuç listesinde noktası [dot] renginde olan satırı çerçeveler. Yıl değişip satır yer
    değiştirince çerçeve de peşinden kayar (son 6 karenin ortalaması). Kaydırma sırasında kullanma."""

    def __init__(self, start, end, clip, dot, color):
        self.start, self.end, self.clip, self.dot, self.color = start, end, clip, dot, color
        self.found = {}

    def row_y(self, i):
        if i not in self.found:
            col = np.asarray(_load(self.clip.files[i]).crop((77, 0, 78, 1480)).convert("RGB"), dtype=int)[:, 0]
            ys = np.nonzero(np.abs(col - self.dot).sum(axis=1) < 60)[0]
            runs = np.split(ys, np.nonzero(np.diff(ys) > 1)[0] + 1) if len(ys) else []
            dots = [r for r in runs if 10 <= len(r) <= 24]  # dağılım çubuğu daha kalın, nokta değil
            self.found[i] = float(dots[0].mean()) if dots else None
        return self.found[i]

    def draw(self, screen, t):
        alpha, _ = fade(t, self.start, self.end, fin=0.25, fout=0.25)
        if alpha <= 0:
            return
        i = self.clip.index(t)
        ys = [y for y in map(self.row_y, range(max(i - 5, 0), i + 1)) if y is not None]
        if not ys:
            return
        y = sum(ys) / len(ys)
        ov = Image.new("RGBA", screen.size, (0, 0, 0, 0))
        ImageDraw.Draw(ov).rounded_rectangle((40, y - 44, 680, y + 44), radius=22,
                                             outline=self.color + (int(255 * alpha),), width=6)
        screen.alpha_composite(ov)


class Device:
    """Telefon (ya da kırpılmış ekran kartı): gölge + gövde + ekran."""

    def __init__(self, theme, scale=0.86, bezel=14, crop=1480, outer=66, inner=52, body=None):
        self.crop, self.bezel = crop, bezel
        self.pw, self.ph = round(720 * scale), round(crop * scale)
        self.w, self.h = self.pw + 2 * bezel, self.ph + 2 * bezel
        lw, lh = self.w + 2 * SHADOW, self.h + 2 * SHADOW
        layer = Image.new("RGBA", (lw, lh), (0, 0, 0, 0))
        sh = Image.new("L", (lw, lh), 0)
        ImageDraw.Draw(sh).rounded_rectangle(
            [SHADOW, SHADOW + 24, SHADOW + self.w, SHADOW + self.h + 24], radius=outer + 4, fill=95)
        layer.paste(theme.shadow + (255,), (0, 0), sh.filter(ImageFilter.GaussianBlur(28)))
        layer.paste(Image.new("RGBA", (self.w, self.h), (body or theme.bezel) + (255,)), (SHADOW, SHADOW),
                    rounded_mask((self.w, self.h), outer))
        self.base = layer
        self.mask = rounded_mask((self.pw, self.ph), inner)

    def draw(self, canvas, screen, x, y, t=0.0, overlays=()):
        if y - SHADOW >= canvas.height:
            return
        if overlays:
            screen = screen.copy()
            for o in overlays:
                o.draw(screen, t)
        if self.crop != screen.height:
            screen = screen.crop((0, 0, 720, self.crop))
        layer = self.base.copy()
        layer.paste(screen.resize((self.pw, self.ph), Image.LANCZOS), (SHADOW + self.bezel, SHADOW + self.bezel), self.mask)
        paste(canvas, layer, x - SHADOW, y - SHADOW)


def slide_in(t, at, dist=1500, dur=0.8):
    return dist if t < at else (1 - ease_out((t - at) / dur)) * dist


def slide_out(t, at, dist=1500, dur=0.5):
    return clamp((t - at) / dur) ** 3 * dist


def icon_tile(tile, bars, size=210):
    s = 4
    img = Image.new("RGBA", (size * s, size * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, size * s - 1, size * s - 1], radius=int(size * s * 0.23), fill=tile)
    k = size * s / 72  # ic_launcher_foreground: 108'lik tuvalin ortadaki 72'liği
    for x0, x1, top in [(33.5, 43.5, 58), (48.5, 58.5, 47), (63.5, 73.5, 36)]:
        d.rounded_rectangle([(x0 - 18) * k, (top - 18) * k, (x1 - 18) * k, (72 - 18) * k],
                            radius=2.5 * k, fill=bars, corners=(True, True, False, False))
    return img.resize((size, size), Image.LANCZOS)


class End:
    """Kapanış: simge, ad, "Google Play'de ücretsiz" ve uyarı."""

    def __init__(self, at, th):
        self.at = at
        on_brand = th.bg == BRAND
        self.items = [
            (icon_tile(WHITE if on_brand else BRAND, BRAND if on_brand else WHITE), 600, 0.00),
            (text_block([("Gelecek Pozisyonum", font("bold", 84), th.ink, 0)]), 856, 0.10),
            (text_block([("Google Play'de ücretsiz", F_SUB, th.sub, 0)]), 966, 0.20),
            (text_block([("Sonuçlar tahminidir. Resmî bir YÖK ya da ÖSYM uygulaması değildir.",
                          F_SMALL, th.sub, 0)], width=820), 1130, 0.30),
        ]

    def draw(self, canvas, t):
        for img, y, delay in self.items:
            k = ease_out((t - self.at - delay) / 0.45)
            if k > 0:
                paste(canvas, img, (W - img.width) // 2, y + (1 - k) * 40, k)


def year_x(v):
    """Sonuç ekranındaki yıl düğmesinin ortası (tek satırlık bölüm adında y = 336)."""
    return 68 + (v - 1) * 64.9


def slider_x(v):
    return 96 + (v - 1) / 9 * 528


YEAR_Y, SLIDER_Y, BUTTON = 336, 704, (360, 1404)
YEAR_Y_SCROLLED = YEAR_Y - 280   # liste 280 piksel yukarı kaydırılmış sahnelerde (SCROLL_LIST)


# ---------------------------------------------------------------- 1. Tıp mı, Hukuk mu? (iki ekran yan yana)

def v1(data):
    th = GREEN
    t0 = 1.3                 # sayaçlar saymaya başlar
    scroll, out = t0 + 2.9, t0 + 6.0
    clips = [Clip("tip", t0), Clip("hukuk", t0)]
    card = Device(th, scale=470 / 720, bezel=8, outer=40, inner=32, body=WHITE)
    xs = [(W - 2 * card.w - 24) // 2, (W - 2 * card.w - 24) // 2 + card.w + 24]
    word = {"KAMU": "kamuda", "SERBEST": "kendi işinde", "KURUMSAL": "kurumsal şirkette", "KOBI": "küçük işletmede"}
    f_tag = font("bold", 54)
    tags = []
    for key, x in zip(("tip", "hukuk"), xs):
        d = data[key]
        tags.append((t0 + 1.5, scroll - 0.1, f"{d['shares'][d['top']]} {word[d['top']]}", x))
        tags.append((scroll + 1.15, out + 0.15, tl(d["incomeText"]), x))
    tags = [(a, b, text_block([(s, f_tag, th.ink, 0)]), x + card.w / 2 - W / 2) for a, b, s, x in tags]
    caps = [
        Cap(0, scroll - 0.1, "Tıp mı, Hukuk mu?", "10 yıl sonra kim nerede?", th, hook=True, instant=True, area=(250, 540)),
        Cap(scroll - 0.1, out + 0.15, "Peki gelir?", "Aylık net gelir tahmini, 2026 TL'si ile.", th, area=(250, 540)),
    ]
    end = End(out + 0.3, th)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        for i, (clip, x) in enumerate(zip(clips, xs)):
            dy = slide_in(t, 0.15 + 0.15 * i) + slide_out(t, out)
            card.draw(canvas, clip.frame(t), x, 650 + dy)
        for a, b, img, dx in tags:
            alpha, a_in = fade(t, a, b)
            paste(canvas, img, dx, 562 + (1 - a_in) * 20, alpha)
        for c in caps:
            c.draw(canvas, t)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, t0 + 2.6


# ---------------------------------------------------------------- 2. Öğretmenlik: yıl yıl kamu tahmini

def v2(data):
    th = PALE
    t0 = 1.0
    clip = Clip("ogretmen", t0)
    steps = [(t0 + 4.0, 3, "3 yıl sonra"), (t0 + 5.5, 6, "6 yıl sonra"), (t0 + 7.0, 10, "10 yıl sonra")]
    out = t0 + 9.0
    phone = Device(th)
    x = (W - phone.w) // 2
    caps = [Cap(0, 2.4, "Atanabilecek misin?", "Sınıf öğretmenliği okuyorsun.", th, hook=True, instant=True)]
    times = [2.4] + [s[0] for s in steps] + [out + 0.15]
    labels = [(1, "1 yıl sonra")] + [(y, s) for _, y, s in steps]
    for (year, label), a, b in zip(labels, times, times[1:]):
        caps.append(Cap(a, b, f"Kamu tahmini: {data[f'ogretmen{year}']['shares']['KAMU']}", label, th, hook=True))
    marks = [RowRing(t0 + 2.7, out, clip, DOT_KAMU, BRAND)]  # "Devlette (kamu) çalışıyor" satırı
    marks += [Tap([(at, year_x(y), YEAR_Y_SCROLLED)]) for at, y, _ in steps]
    end = End(out + 0.3, th)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        phone.draw(canvas, clip.frame(t), x, 600 + slide_in(t, 0.0, 1100) + slide_out(t, out), t, marks)
        for c in caps:
            c.draw(canvas, t)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, 2.2


# ---------------------------------------------------------------- 3. Tahmin et (soru, üç şık, sonra cevap)

def v3(data):
    th = NIGHT
    answer = data["quiz"]["shares"]["YURTDISI"]
    options = [("A", "%7"), ("B", answer), ("C", "%37")]
    assert answer not in ("%7", "%37"), "Yanlış şıklar doğru cevapla aynı olamaz"
    count0, reveal, swap = 1.2, 4.2, 5.3   # geri sayım başlar, cevap açılır, telefon gelir
    t0 = swap + 0.5
    scroll, out = t0 + 4.6, t0 + 7.9   # maaş listesine iner; telefon çıkar
    clip = Clip("quiz", t0)
    phone = Device(th)
    px = (W - phone.w) // 2
    rings = [
        RowRing(t0 + 2.7, scroll, clip, DOT_YURTDISI_DARK, th.accent),
        Ring(scroll + 1.2, out, (40, 596, 680, 722), th.accent),   # maaş listesinde "Yurt dışı"
    ]
    label = text_block([("Tahmin et", F_SUB, th.accent, 0)])
    question = text_block([("ODTÜ Bilgisayar mezunlarının yüzde kaçı 5 yıl sonra yurt dışında?", font("bold", 68), th.ink, 0)], width=900)
    hint = text_block([("Tahminini yoruma yaz.", F_SUB, th.sub, 0)])
    ox, ow, oh = 120, 840, 150

    def option(letter, value, correct):
        img = Image.new("RGBA", (ow, oh), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.rounded_rectangle([0, 0, ow - 1, oh - 1], radius=36, fill=th.accent if correct else (44, 44, 46))
        d.text((56, oh / 2), letter, font=font("bold", 56), fill=th.on_accent if correct else th.sub, anchor="lm")
        d.text((ow / 2, oh / 2), value, font=font("bold", 76), fill=th.on_accent if correct else th.ink, anchor="mm")
        return img

    plain = [option(l, v, False) for l, v in options]
    right = [option(l, v, True) for l, v in options]
    caps = [
        Cap(swap + 0.2, scroll - 0.1, f"Uygulamanın tahmini: {answer}", "Mezuniyetten 5 yıl sonra yurt dışında olma ihtimali.", th, size=76),
        Cap(scroll - 0.1, out + 0.15, f"Ortanca maaş: {data['quiz']['salaries']['YURTDISI']}", "Yurt dışında çalışanlar için tahmin.", th, size=76),
    ]
    end = End(out + 0.3, th)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        leave = ease_in_out((t - swap) / 0.3)
        if leave < 1:  # soru ve şıklar
            a, dy = 1 - leave, -40 * leave
            paste(canvas, label, 0, 268 + dy, a)
            paste(canvas, question, 0, 348 + dy, a)
            k = ease_out((t - reveal) / 0.3)
            for i, (letter, value) in enumerate(options):
                y = 640 + i * (oh + 26) + dy
                appear = ease_out((t - 0.25 - 0.12 * i) / 0.4)
                if value == answer:
                    paste(canvas, plain[i], ox, y + (1 - appear) * 30, a * appear * (1 - k))
                    paste(canvas, right[i], ox, y, a * k)
                else:
                    paste(canvas, plain[i], ox, y + (1 - appear) * 30, a * appear * (1 - 0.65 * k))
            left = 1 - clamp((t - count0) / (reveal - count0))  # geri sayım çubuğu
            bar = Image.new("RGBA", (ow, 12), (0, 0, 0, 0))
            d = ImageDraw.Draw(bar)
            d.rounded_rectangle([0, 0, ow - 1, 11], radius=6, fill=(44, 44, 46))
            if left > 0.01:
                d.rounded_rectangle([0, 0, max(int(ow * left), 12), 11], radius=6, fill=th.accent)
            paste(canvas, bar, ox, 1200 + dy, a)
            paste(canvas, hint, 0, 1238 + dy, a)
        phone.draw(canvas, clip.frame(t), px, 600 + slide_in(t, swap) + slide_out(t, out), t, rings)
        for c in caps:
            c.draw(canvas, t)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, 3.0


# ---------------------------------------------------------------- 4. Mesajlaşma: "Psikoloji okuyup ne olacaksın?"

def bubble(text, incoming, label=None):
    f = font("semibold", 54)
    lines = wrap(text, f, 700)
    lh, px, py = 66, 36, 26
    bw = int(max(f.getlength(line) for line in lines)) + 2 * px
    bh = len(lines) * lh + 2 * py
    top = 46 if label else 0
    img = Image.new("RGBA", (bw, bh + top), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if label:
        d.text((8, 0), label, font=font("medium", 32), fill=MINT)
    d.rounded_rectangle([0, top, bw - 1, top + bh - 1], radius=34, fill=WHITE if incoming else (6, 84, 63),
                        corners=(True, True, not incoming, incoming))
    for i, line in enumerate(lines):
        d.text((px, top + py + i * lh + 4), line, font=f, fill=INK if incoming else WHITE)
    return img, (70 if incoming else W - 70 - bw)


def v4(data):
    th = GREEN
    t0 = 2.6
    turn = t0 + 1.6          # ilk iki balon gider, cevap gelir
    scroll, out = t0 + 4.6, t0 + 8.0
    clip = Clip("psikoloji", t0)
    phone = Device(th)
    px = (W - phone.w) // 2
    issiz = data["psikoloji8"]["shares"]["ISSIZ"]
    b1 = bubble("Psikoloji okuyup ne olacaksın?", True, "Teyzen")
    b2 = bubble("Dur, bakıyorum.", False)
    b3 = bubble(f"Tahmine göre işsiz kalma ihtimalim {issiz}.", False)
    b4 = bubble("Klinikte, İK'da, okulda ya da kamuda çalışabilirim.", False)
    chat = [  # (balon, başlangıç, bitiş, y)
        (b1, 0.0, turn, 262),
        (b2, 1.3, turn, 262 + b1[0].height + 18),
        (b3, turn + 0.1, out + 0.15, 262),
        (b4, scroll + 0.9, out + 0.15, 262 + b3[0].height + 18),
    ]
    rings = [RowRing(t0 + 2.7, scroll, clip, DOT_ISSIZ, BRAND)]  # "İşsiz / iş arıyor" satırı
    end = End(out + 0.3, th)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        phone.draw(canvas, clip.frame(t), px, 720 + slide_in(t, 1.9) + slide_out(t, out), t, rings)
        lift = (1 - ease_in_out((t - 1.8) / 0.8)) * 470   # sohbet ortada başlar, telefon gelince yukarı çıkar
        for (img, x), a, b, y in chat:
            alpha, a_in = fade(t, a, b, fin=0 if a == 0 else 0.3)
            paste(canvas, img, x, y + (1 - a_in) * 30 + (lift if b == turn else 0), alpha)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, 3.7


# ---------------------------------------------------------------- 5. Sıralama: 10 yıl sonra tahmini gelir

def v5(data):
    th = PALE
    rows = [("Tıp", "Hacettepe", "tip"), ("Bilgisayar Müh.", "ODTÜ", "bilgisayar"), ("Hukuk", "Ankara", "hukuk"),
            ("İşletme", "İstanbul Ü.", "isletme"), ("Sınıf Öğretmenliği", "Gazi", "ogretmenlik")]
    rows.sort(key=lambda r: -data[r[2]]["income"])
    top_income = data[rows[0][2]]["income"]
    list_out = 6.2
    p0, s0 = 6.9, 3.6        # telefon: "hizli" sahnesinin 3,6. saniyesinden (üniversite araması)
    out = p0 + 5.0
    clip = Clip("hizli", p0, start=s0)
    phone = Device(th)
    px = (W - phone.w) // 2
    taps = [Tap([(p0 + s - s0, x, y)]) for s, x, y in ((3.72, 240, 233), (4.79, 300, 520), (5.84, 300, 1055))]
    caps = [
        Cap(0, list_out, "10 yıl sonra hangi bölüm ne kazandırır?", "Aylık net gelir tahmini, 2026 TL'si ile.", th,
            instant=True, size=70),
        Cap(list_out + 0.1, out + 0.15, "Senin bölümün kaç?", "Uygulamada ara, yıl yıl gör.", th),
    ]
    f_rank, f_name, f_uni = font("bold", 60), font("bold", 48), font("medium", 34)
    x0, x1, pitch, y0 = 150, 1010, 168, 612
    track = (196, 226, 214)

    def row_layer(rank, name, uni, amount):
        img = Image.new("RGBA", (W, 130), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.text((70, 0), str(rank), font=f_rank, fill=th.sub)
        d.text((x0, 6), name, font=f_name, fill=th.ink)
        d.text((x0 + f_name.getlength(name) + 18, 20), uni, font=f_uni, fill=th.sub)
        d.text((x1, 6), amount, font=f_name, fill=th.ink, anchor="ra")
        d.rounded_rectangle([x0, 84, x1, 104], radius=10, fill=track)
        return img

    layers = [row_layer(i + 1, n, u, tl(data[k]["incomeText"])) for i, (n, u, k) in enumerate(rows)]
    shown = {i: 0.9 + (len(rows) - 1 - i) * 0.7 + (0.15 if i == 0 else 0) for i in range(len(rows))}  # sondan başa
    end = End(out + 0.3, th)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        leave = ease_in_out((t - list_out) / 0.3)
        if leave < 1:
            bars = Image.new("RGBA", (W, len(rows) * pitch), (0, 0, 0, 0))
            d = ImageDraw.Draw(bars)
            for i, (_, _, key) in enumerate(rows):
                k = ease_out((t - shown[i]) / 0.4)
                if k <= 0:
                    continue
                paste(canvas, layers[i], 0, y0 + i * pitch - 40 * leave + (1 - k) * 24, k * (1 - leave))
                grow = ease_out((t - shown[i] - 0.1) / 0.7) * data[key]["income"] / top_income
                if grow > 0.02:
                    d.rounded_rectangle([x0, i * pitch + 84, x0 + (x1 - x0) * grow, i * pitch + 104], radius=10, fill=BRAND)
            paste(canvas, bars, 0, y0 - 40 * leave, 1 - leave)
        phone.draw(canvas, clip.frame(t), px, 600 + slide_in(t, list_out) + slide_out(t, out), t, taps)
        for c in caps:
            c.draw(canvas, t)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, 5.6


# ---------------------------------------------------------------- 6. Yeni mezun: 1, 3 ve 5 yıl sonra

def v6(data):
    th = GREEN
    t0 = 2.0
    b0 = t0 + 4.95           # sonuç ekranına geçiş
    steps = [(b0 + 3.2, 3), (b0 + 4.7, 5)]
    out = b0 + 6.8
    a, b = Clip("mezunprofil", t0), Clip("mezunsonuc", b0)
    phone = Device(th)
    px = (W - phone.w) // 2
    taps = [
        Tap([(t0 + 0.7, 230, 650)]),
        Tap([(t0 + 2.2, *BUTTON)]),
        Tap([(t0 + 3.0, slider_x(4), SLIDER_Y), (t0 + 3.4, slider_x(1), SLIDER_Y)]),
        Tap([(t0 + 4.3, *BUTTON)]),
    ] + [Tap([(at, year_x(y), YEAR_Y_SCROLLED)]) for at, y in steps]
    taps.append(RowRing(b0 + 2.4, out, b, DOT_ISSIZ, BRAND))  # "İşsiz / iş arıyor" satırı
    caps = [
        Cap(0, 2.3, "1, 3 ve 5 yıl sonra neredesin?", "Yeni mezun olduysan:", th, hook=True, instant=True, size=80),
        Cap(2.3, t0 + 2.35, "“Mezun oldum”u seç."),
        Cap(t0 + 2.35, b0, "Kaç yıl sonrasına bakacağını seç.", size=72),
    ]
    times = [b0] + [s[0] for s in steps] + [out + 0.15]
    for year, start, stop in zip((1, 3, 5), times, times[1:]):
        caps.append(Cap(start, stop, f"İşsizlik tahmini: {data[f'mezun{year}']['shares']['ISSIZ']}", f"{year} yıl sonra", th,
                        hook=True, size=80))
    end = End(out + 0.3, th)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        screen = a.frame(t)
        mix = clamp((t - b0) / 0.2)
        if mix > 0:
            screen = Image.blend(screen, b.frame(t), mix) if mix < 1 else b.frame(t)
        phone.draw(canvas, screen, px, 600 + slide_in(t, 0.0, 1100) + slide_out(t, out), t, taps)
        for c in caps:
            c.draw(canvas, t)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, 2.1


# ---------------------------------------------------------------- 7. Kronometreyle baştan sona

HIZLI_TAPS = [  # (sahne saniyesi, x, y) ya da sürükleme
    [(0.30, 360, 900), (0.42, 360, 800)],
    [(1.15, *BUTTON)],
    [(1.85, *BUTTON)],
    [(2.35, slider_x(5), SLIDER_Y), (2.70, slider_x(8), SLIDER_Y)],
    [(3.30, *BUTTON)],
    [(3.72, 240, 233)],
    [(4.79, 300, 520)],
    [(5.84, 300, 1055)],
]


def v7(data):
    th = NIGHT
    t0 = 1.0
    stop, out = t0 + 7.3, t0 + 8.8   # sonuçtaki sayaç durur; telefon çıkar
    clip = Clip("hizli", t0)
    phone = Device(th)
    px = (W - phone.w) // 2
    taps = [Tap([(t0 + s, x, y) for s, x, y in path], lead=0.06 if len(path) > 1 else 0.12) for path in HIZLI_TAPS]
    top = text_block([("Tercihten önce 10 saniyeni ayır.", font("bold", 56), th.ink, 0)])
    done = text_block([("Sonuç hazır.", font("bold", 56), th.ink, 0)])
    f_num, f_unit = font("bold", 170), font("bold", 64)
    adv = max(f_num.getlength(c) for c in "0123456789")
    end = End(out + 0.3, th)

    def stopwatch(canvas, t):
        sec = min(max(t - t0, 0.0), stop - t0)
        text = f"{sec:.1f}".replace(".", ",")
        color = th.accent if t >= stop else th.ink
        widths = [adv if c.isdigit() else f_num.getlength(c) for c in text]
        total = sum(widths) + 22 + f_unit.getlength("sn")
        layer = Image.new("RGBA", (W, 200), (0, 0, 0, 0))
        d = ImageDraw.Draw(layer)
        x = (W - total) / 2
        for c, w in zip(text, widths):
            d.text((x + w / 2, 170), c, font=f_num, fill=color, anchor="ms")
            x += w
        d.text((x + 22, 170), "sn", font=f_unit, fill=color, anchor="ls")
        alpha = 1 - clamp((t - out) / 0.25)
        paste(canvas, layer, 0, 352, alpha)

    def frame(t):
        canvas = Image.new("RGBA", (W, H), th.bg + (255,))
        phone.draw(canvas, clip.frame(t), px, 600 + slide_in(t, 0.0, 1100) + slide_out(t, out), t, taps)
        k = ease_out((t - stop) / 0.3)
        gone = 1 - clamp((t - out) / 0.25)
        paste(canvas, top, 0, 262, (1 - k) * gone)
        paste(canvas, done, 0, 262, k * gone)
        stopwatch(canvas, t)
        end.draw(canvas, t)
        return canvas

    return frame, out + 3.4, stop + 0.4


VIDEOS_LIST = [
    (v1, "1-tip-mi-hukuk-mu"),
    (v2, "2-ogretmenlik-atanma"),
    (v3, "3-tahmin-et"),
    (v4, "4-psikoloji-teyze"),
    (v5, "5-gelir-siralamasi"),
    (v6, "6-yeni-mezun"),
    (v7, "7-on-saniye"),
]


def render(name, frame, total, cover_t):
    OUT.mkdir(parents=True, exist_ok=True)
    frame(cover_t).convert("RGB").save(OUT / f"{name}-kapak.png", optimize=True)
    dest = OUT / f"{name}.mp4"
    n = int(round(total * FPS))
    ff = subprocess.Popen(
        ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}",
         "-r", str(FPS), "-i", "-", "-f", "lavfi", "-i", "anullsrc=channel_layout=stereo:sample_rate=44100",
         "-shortest", "-c:v", "libx264", "-preset", "medium", "-crf", "18", "-pix_fmt", "yuv420p",
         "-profile:v", "high", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", str(dest)],
        stdin=subprocess.PIPE,
    )
    for i in range(n):
        ff.stdin.write(frame(i / FPS).convert("RGB").tobytes())
    ff.stdin.close()
    ff.wait()
    print(dest.relative_to(ROOT), f"{total:.1f} sn", flush=True)


def main():
    data = json.loads((BUILD / "data.json").read_text())
    args = sys.argv[1:]
    if args == ["--prepare"]:  # kareleri önceden yaz (videolar aynı anda kurulacaksa önce bu)
        for name in ("tip", "hukuk", "ogretmen", "quiz", "psikoloji", "mezunprofil", "mezunsonuc", "hizli"):
            print(name, len(prepare(name)))
        return
    if args and args[0] == "--preview":
        build, name = VIDEOS_LIST[int(args[1]) - 1]
        frame, total, cover_t = build(data)
        print(f"{name}: {total:.1f} sn, kapak {cover_t:.1f}")
        for sec in map(float, args[2:]):
            p = BUILD / "preview" / f"{name}-{sec:05.2f}.png"
            p.parent.mkdir(parents=True, exist_ok=True)
            frame(sec).convert("RGB").save(p)
            print(p)
        return
    for i in ([int(a) for a in args] or range(1, len(VIDEOS_LIST) + 1)):
        build, name = VIDEOS_LIST[i - 1]
        render(name, *build(data))


if __name__ == "__main__":
    main()
