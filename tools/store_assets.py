#!/usr/bin/env python3
"""Play Store görselleri: store/ klasörüne yazar.

1. Ekran görüntüleri: StoreScreenshotTest'in çizdiği 540x960'lık dört parçayı
   1080x1920'lik tek görüntüde birleştirir.
       gradle :app:recordPaparazziDebug --tests '*StoreScreenshotTest*'
2. Uygulama simgesi (512x512) ve öne çıkan görsel (1024x500).

Çalıştırma: python3 tools/store_assets.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SNAPS = ROOT / "app/src/test/snapshots/images"
FONTS = ROOT / "app/src/main/res/font"
OUT = ROOT / "store"

BRAND = (11, 122, 92)  # #0B7A5C, uygulamanın ana rengi
WHITE = (255, 255, 255)
SS = 4  # kenar yumuşatma için büyük çizip küçültme katsayısı

# ic_launcher_foreground.xml ile aynı sütunlar (108'lik tuvalde x0, x1, üst y; taban 72).
BARS = [(33.5, 43.5, 58), (48.5, 58.5, 47), (63.5, 73.5, 36)]
BASE, RADIUS = 72, 2.5


def stitch():
    out = OUT / "screenshots"
    out.mkdir(parents=True, exist_ok=True)
    names = sorted({p.name.rsplit("_t", 1)[0] for p in SNAPS.glob("*StoreScreenshotTest_*_t00.png")})
    if not names:
        print("Parça yok: önce StoreScreenshotTest'i kaydet.")
    for n in names:
        tiles = {(x, y): Image.open(SNAPS / f"{n}_t{x}{y}.png").convert("RGB") for x in (0, 1) for y in (0, 1)}
        w, h = tiles[0, 0].size
        img = Image.new("RGB", (w * 2, h * 2))
        for (x, y), t in tiles.items():
            img.paste(t, (x * w, y * h))
        dest = out / (n.split("StoreScreenshotTest_")[1] + ".png")
        img.save(dest, optimize=True)
        print(dest.relative_to(ROOT), img.size)


def draw_bars(d: ImageDraw.ImageDraw, ox: float, oy: float, scale: float, color):
    """Sütunları (108'lik tuval koordinatlarında) ölçekleyip çizer."""
    r = RADIUS * scale
    for x0, x1, top in BARS:
        box = [ox + x0 * scale, oy + top * scale, ox + x1 * scale, oy + BASE * scale]
        d.rounded_rectangle(box, radius=r, fill=color, corners=(True, True, False, False))


def icon():
    size = 512
    big = Image.new("RGB", (size * SS, size * SS), BRAND)
    # Uyarlanabilir simgenin görünen alanı 108'lik tuvalin ortadaki 72'liği (18..90).
    scale = size * SS / 72
    draw_bars(ImageDraw.Draw(big), -18 * scale, -18 * scale, scale, WHITE)
    img = big.resize((size, size), Image.LANCZOS)
    img.save(OUT / "icon-512.png", optimize=True)
    print("store/icon-512.png", img.size)


def feature():
    w, h = 1024, 500
    big = Image.new("RGB", (w * SS, h * SS), BRAND)
    d = ImageDraw.Draw(big)
    # Solda sütunlar
    scale = 5.2 * SS
    draw_bars(d, (96 - 33.5 * 5.2) * SS, (h / 2 - 54 * 5.2) * SS, scale, WHITE)
    # Sağda yazı
    bold = ImageFont.truetype(str(FONTS / "figtree_bold.ttf"), 64 * SS)
    reg = ImageFont.truetype(str(FONTS / "figtree_regular.ttf"), 30 * SS)
    x = 340 * SS
    d.text((x, 168 * SS), "Gelecek Pozisyonum", font=bold, fill=WHITE)
    sub = (216, 240, 231)
    d.text((x, 262 * SS), "Bölümünü seç, mezun olunca", font=reg, fill=sub)
    d.text((x, 302 * SS), "nerede çalışabileceğini gör.", font=reg, fill=sub)
    img = big.resize((w, h), Image.LANCZOS)
    img.save(OUT / "feature-graphic.png", optimize=True)
    print("store/feature-graphic.png", img.size)


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    stitch()
    icon()
    feature()
