#!/usr/bin/env python3
"""Instagram Reels / TikTok / YouTube Shorts tanıtım videosu (1080x1920, 30 fps, H.264).

Önce uygulamanın gerçek animasyonları kaydedilir:
    gradle :app:recordPaparazziDebug --tests '*ReelRecordingTest*'
Sonra:
    python3 tools/reel/make_reel.py        # store/reel/gelecek-pozisyonum-reels.mp4 + kapak
    python3 tools/reel/make_reel.py --preview 2.0 9.8 14   # yalnızca o saniyelerin karelerini çiz

Yazılar Instagram'ın güvenli alanında durur: üstte 240 pikselden sonra, sağ kenardaki
düğmelerden ve alttaki açıklama yazısından uzakta.
"""
import math
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
from frames import ROOT, load_scene  # noqa: E402

OUT = ROOT / "store/reel"
FONTS = ROOT / "app/src/main/res/font"
W, H, FPS = 1080, 1920, 30

BRAND = (11, 122, 92)       # uygulamanın yeşili
WHITE = (255, 255, 255)
MINT = (200, 236, 221)      # yeşil üstünde ikincil yazı
BEZEL_C = (18, 18, 20)

# Telefon: ekran 720x1480 kayıt, 0.86 ölçekle
SCALE = 0.86
SW, SH = 720, 1480
PW, PH = round(SW * SCALE), round(SH * SCALE)
BEZEL = 14
PHONE_W, PHONE_H = PW + 2 * BEZEL, PH + 2 * BEZEL
PHONE_X = (W - PHONE_W) // 2
PHONE_Y = 600
SHADOW = 60  # gölge payı

HOOK = "5 yıl sonra ne iş yapıyor olacaksın?"
HOOK_SUB = "Tercih yapmadan önce bak:"

# Sahne zamanları (saniye)
S1_AT = 1.2


def font(name, size):
    return ImageFont.truetype(str(FONTS / f"figtree_{name}.ttf"), size)


F_TITLE = font("bold", 84)
F_HOOK = font("bold", 92)
F_SUB = font("medium", 44)
F_SMALL = font("medium", 30)


def ease_out(x):  # EaseOutQuint
    x = min(max(x, 0.0), 1.0)
    return 1 - (1 - x) ** 5


def ease_in_out(x):
    x = min(max(x, 0.0), 1.0)
    return 4 * x ** 3 if x < 0.5 else 1 - (-2 * x + 2) ** 3 / 2


def lerp(a, b, x):
    return a + (b - a) * x


# ---------------------------------------------------------------- yazı katmanları

def wrap(text, f, width):
    words, lines, cur = text.split(), [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if f.getlength(t) <= width or not cur:
            cur = t
        else:
            lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


def text_block(parts, width=920):
    """parts: [(metin, font, renk, üst boşluk)] -> ortalanmış RGBA katman."""
    rows = []
    for text, f, color, gap in parts:
        for i, line in enumerate(wrap(text, f, width)):
            asc, desc = f.getmetrics()
            rows.append((line, f, color, gap if i == 0 else 0, int((asc + desc) * 1.02)))
    h = sum(r[3] + r[4] for r in rows) + 10
    img = Image.new("RGBA", (W, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    y = 0
    for line, f, color, gap, lh in rows:
        y += gap
        d.text((W / 2, y), line, font=f, fill=color, anchor="ma")
        y += lh
    return img


class Caption:
    def __init__(self, start, end, title, sub=None, hook=False, instant=False):
        self.start, self.end, self.instant = start, end, instant
        parts = []
        if hook:
            parts.append((sub, F_SUB, MINT, 0))
            parts.append((title, F_HOOK, WHITE, 14))
        else:
            parts.append((title, F_TITLE, WHITE, 0))
            if sub:
                parts.append((sub, F_SUB, MINT, 18))
        self.img = text_block(parts)

    def draw(self, canvas, t):
        if not (self.start <= t < self.end):
            return
        a_in = 1.0 if self.instant else ease_out((t - self.start) / 0.32)
        a_out = 1 - ease_out((t - (self.end - 0.2)) / 0.2) if t > self.end - 0.2 else 1.0
        alpha = min(a_in, a_out)
        dy = (1 - a_in) * 36 - (1 - a_out) * 14
        top = 258 + (560 - 258 - self.img.height) / 2 + dy
        layer = self.img
        if alpha < 1:
            layer = layer.copy()
            layer.putalpha(layer.getchannel("A").point(lambda v: int(v * alpha)))
        canvas.alpha_composite(layer, (0, int(round(top))))


# ---------------------------------------------------------------- dokunma izleri

class Tap:
    """Ekranda parmak izi: (zaman, x, y) ya da sürükleme için noktalar listesi."""

    def __init__(self, path, lead=0.12, hold=0.14, fade=0.22):
        self.path = path  # [(t, x, y), ...] ekran koordinatı (720x1480)
        self.t0 = path[0][0] - lead
        self.t1 = path[-1][0] + hold
        self.fade = fade

    def pos(self, t):
        pts = self.path
        if t <= pts[0][0]:
            return pts[0][1:]
        for (ta, xa, ya), (tb, xb, yb) in zip(pts, pts[1:]):
            if ta <= t <= tb:
                k = ease_in_out((t - ta) / max(tb - ta, 1e-6))
                return lerp(xa, xb, k), lerp(ya, yb, k)
        return pts[-1][1:]

    def draw(self, screen, t):
        if not (self.t0 <= t <= self.t1 + self.fade):
            return
        grow = ease_out((t - self.t0) / 0.12)
        alpha = 1.0 if t <= self.t1 else 1 - (t - self.t1) / self.fade
        r = 30 + 8 * grow
        x, y = self.pos(t)
        ov = Image.new("RGBA", screen.size, (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(28, 28, 30, int(70 * alpha)),
                  outline=(255, 255, 255, int(200 * alpha)), width=3)
        screen.alpha_composite(ov)


# ---------------------------------------------------------------- telefon

def rounded_mask(size, radius, scale=4):
    w, h = size
    m = Image.new("L", (w * scale, h * scale), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, w * scale - 1, h * scale - 1], radius=radius * scale, fill=255)
    return m.resize(size, Image.LANCZOS)


def phone_base():
    """Gölge + çerçeve (ekran sonra yapıştırılır)."""
    lw, lh = PHONE_W + 2 * SHADOW, PHONE_H + 2 * SHADOW
    layer = Image.new("RGBA", (lw, lh), (0, 0, 0, 0))
    sh = Image.new("L", (lw, lh), 0)
    ImageDraw.Draw(sh).rounded_rectangle([SHADOW, SHADOW + 24, SHADOW + PHONE_W, SHADOW + PHONE_H + 24], radius=70, fill=95)
    sh = sh.filter(ImageFilter.GaussianBlur(28))
    layer.paste((0, 40, 30, 255), (0, 0), sh)
    body = Image.new("RGBA", (PHONE_W, PHONE_H), BEZEL_C + (255,))
    layer.paste(body, (SHADOW, SHADOW), rounded_mask((PHONE_W, PHONE_H), 66))
    return layer


SCREEN_MASK = rounded_mask((PW, PH), 52)


# ---------------------------------------------------------------- kapanış kartı

def app_icon(size=210):
    s = 4
    img = Image.new("RGBA", (size * s, size * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, size * s - 1, size * s - 1], radius=int(size * s * 0.23), fill=WHITE)
    k = size * s / 72  # ic_launcher_foreground: 108'lik tuvalin ortadaki 72'liği
    for x0, x1, top in [(33.5, 43.5, 58), (48.5, 58.5, 47), (63.5, 73.5, 36)]:
        d.rounded_rectangle([(x0 - 18) * k, (top - 18) * k, (x1 - 18) * k, (72 - 18) * k],
                            radius=2.5 * k, fill=BRAND, corners=(True, True, False, False))
    return img.resize((size, size), Image.LANCZOS)


class EndCard:
    def __init__(self, at):
        self.at = at
        self.items = [
            (app_icon(), 600, 0.00),
            (text_block([("Gelecek Pozisyonum", F_TITLE, WHITE, 0)]), 856, 0.10),
            (text_block([("Google Play'de ücretsiz", F_SUB, MINT, 0)]), 966, 0.20),
            (text_block([("Sonuçlar tahminidir. Resmî bir YÖK ya da ÖSYM uygulaması değildir.",
                          F_SMALL, MINT, 0)], width=820), 1130, 0.30),
        ]

    def draw(self, canvas, t):
        for img, y, delay in self.items:
            k = ease_out((t - self.at - delay) / 0.45)
            if k <= 0:
                continue
            layer = img.copy()
            layer.putalpha(layer.getchannel("A").point(lambda v: int(v * k)))
            x = (W - img.width) // 2
            canvas.alpha_composite(layer, (x, int(y + (1 - k) * 40)))


# ---------------------------------------------------------------- kurgu

def build():
    s1, s2, s3 = load_scene("s1_profile"), load_scene("s2_search"), load_scene("s3_scroll")
    s2_at = S1_AT + len(s1) / FPS
    s3_at = s2_at + len(s2) / FPS
    end_at = s3_at + len(s3) / FPS
    total = end_at + 3.4

    def slider_x(v):
        return 96 + (v - 1) / 9 * 480

    taps = [
        # 1. sahne: yaş çarkını kaydır, Devam, "Sınava hazırlanıyorum", Devam, kaydırıcı, Üniversiteni seç
        Tap([(S1_AT + 0.36, 360, 930), (S1_AT + 0.62, 360, 790)], lead=0.05),
        Tap([(S1_AT + 1.50, 360, 1399)]),
        Tap([(S1_AT + 2.30, 230, 425)]),
        Tap([(S1_AT + 3.00, 360, 1399)]),
        Tap([(S1_AT + 3.45, slider_x(3), 704), (S1_AT + 3.62, slider_x(4), 704),
             (S1_AT + 3.88, slider_x(5), 704)]),
        Tap([(S1_AT + 4.50, 360, 1399)]),
        # 2. sahne: arama kutusu, İTÜ, Bilgisayar Mühendisliği, 1 yıl, 10 yıl
        Tap([(s2_at + 0.35, 240, 233)]),
        Tap([(s2_at + 1.70, 300, 522)]),
        Tap([(s2_at + 2.90, 300, 465)]),
        Tap([(s2_at + 5.60, 64, 419)]),
        Tap([(s2_at + 6.70, 642, 419)]),
        # 3. sahne: iki kez yukarı kaydırma
        Tap([(s3_at + 0.12, 360, 1180), (s3_at + 1.40, 360, 560)], lead=0.08),
        Tap([(s3_at + 2.33, 360, 1180), (s3_at + 3.40, 360, 640)], lead=0.08),
    ]

    caps = [
        Caption(0.0, 2.6, HOOK, sub=HOOK_SUB, hook=True, instant=True),
        Caption(2.6, s2_at + 0.25, "Yaşını ve durumunu seç."),
        Caption(s2_at + 0.25, s2_at + 2.85, "Üniversiteni ara.", "itü, odtü yazman yeterli."),
        Caption(s2_at + 2.85, s2_at + 5.45, "Mezunlar nerede çalışıyor?", "Şirket, devlet, yurt dışı, işsizlik: tahmini oranlar."),
        Caption(s2_at + 5.45, s3_at, "1 ile 10 yıl sonrasını gör."),
        Caption(s3_at, end_at + 0.15, "Maaşını da gör.", "Aylık net maaş tahmini, yıl yıl."),
    ]
    end = EndCard(end_at + 0.3)
    base = phone_base()

    def screen_at(t):
        if t < s2_at:
            return s1[min(max(int((t - S1_AT) * FPS), 0), len(s1) - 1)]
        if t < s3_at:
            return s2[min(int((t - s2_at) * FPS), len(s2) - 1)]
        return s3[min(int((t - s3_at) * FPS), len(s3) - 1)]

    def phone_dy(t):
        if t < 0.8:
            return (1 - ease_out(t / 0.8)) * 1100
        if t > end_at:
            x = min((t - end_at) / 0.5, 1.0)
            return x ** 3 * 1500
        return 0.0

    def phone_scale(t):
        """Sonuç açılırken hafif yakınlaşma (telefonun üst kenarından)."""
        z_in, z_out = s2_at + 3.05, s2_at + 5.25
        if t < z_in or t > z_out + 0.45:
            return 1.0
        k = ease_out((t - z_in) / 0.5) if t < z_out else 1 - ease_in_out((t - z_out) / 0.45)
        return 1 + 0.12 * k

    def frame(t, screen=None, caps_override=None):
        canvas = Image.new("RGBA", (W, H), BRAND + (255,))
        dy = phone_dy(t)
        if dy < 1450:
            scr = (screen or screen_at(t)).convert("RGBA")
            for tp in taps:
                tp.draw(scr, t)
            scr = scr.resize((PW, PH), Image.LANCZOS)
            ph = base.copy()
            ph.paste(scr, (SHADOW + BEZEL, SHADOW + BEZEL), SCREEN_MASK)
            z = phone_scale(t)
            if z != 1.0:
                ph = ph.resize((round(ph.width * z), round(ph.height * z)), Image.BICUBIC)
            x = (W - ph.width) // 2
            y = PHONE_Y - SHADOW * z + dy
            canvas.alpha_composite(ph, (x, int(y)))
        for c in caps_override or caps:
            c.draw(canvas, t)
        end.draw(canvas, t)
        return canvas.convert("RGB")

    return frame, total, s2, s2_at


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    frame, total, s2, s2_at = build()
    args = sys.argv[1:]
    if args and args[0] == "--preview":
        for sec in map(float, args[1:]):
            p = OUT.parent.parent / "app/build/reel-preview" / f"t{sec:05.2f}.png"
            p.parent.mkdir(parents=True, exist_ok=True)
            frame(sec).save(p)
            print(p)
        return

    # Kapak: kanca yazısı + sonuç ekranı
    hook = Caption(0, 99, HOOK, sub=HOOK_SUB, hook=True, instant=True)
    frame(1.0, screen=s2[int(5.3 * FPS)], caps_override=[hook]).save(OUT / "kapak.png", optimize=True)

    n = int(round(total * FPS))
    dest = OUT / "gelecek-pozisyonum-reels.mp4"
    ff = subprocess.Popen(
        ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}",
         "-r", str(FPS), "-i", "-", "-f", "lavfi", "-i", "anullsrc=channel_layout=stereo:sample_rate=44100",
         "-shortest", "-c:v", "libx264", "-preset", "slow", "-crf", "18", "-pix_fmt", "yuv420p",
         "-profile:v", "high", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", str(dest)],
        stdin=subprocess.PIPE,
    )
    for i in range(n):
        ff.stdin.write(frame(i / FPS).tobytes())
        if i % 60 == 0:
            print(f"{i}/{n}", flush=True)
    ff.stdin.close()
    ff.wait()
    print(dest, f"{total:.1f} sn")


if __name__ == "__main__":
    main()
