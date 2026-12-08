#!/usr/bin/env python3
"""Play Store görselleri: store/ klasörüne yazar.

1. Ekran görüntüleri: StoreScreenshotTest'in çizdiği 540x960'lık dört parçayı
   1080x1920'lik tek görüntüde birleştirir.
       gradle :app:recordPaparazziDebug --tests '*StoreScreenshotTest*'
2. Aynı ekranların üstüne kısa yazı eklenmiş halleri (store/screenshots-yazili/).
3. Uygulama simgesi (512x512) ve öne çıkan görsel (1024x500).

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


# Yazılı ekran görüntüleri: üstte kısa yazı, altta uygulamanın gerçek ekranı.
CAPTIONS = {
    "s1_age": "Mezun olunca nerede çalışırsın?",
    "s2_stage": "Sınava hazırlanan, okuyan ve mezun olan herkes için",
    "s3_horizon": "1 ile 10 yıl sonrasına bak",
    "s4_search": "202 üniversite, kısaltmayla bul",
    "s5_department": "Bölümleri taban puanlarıyla gör",
    "s6_result": "Mezunlar nerede çalışıyor, yüzdesiyle gör",
    "s7_timeline": "Yıllara göre nasıl değişiyor?",
    "s8_salary": "Hangi işte ne kadar kazanılıyor?",
}


def wrap(d: ImageDraw.ImageDraw, text: str, font, width: int) -> list[str]:
    lines, cur = [], ""
    for word in text.split():
        trial = f"{cur} {word}".strip()
        if d.textlength(trial, font=font) <= width or not cur:
            cur = trial
        else:
            lines.append(cur)
            cur = word
    return lines + [cur]


def rounded(img: Image.Image, radius: int, bottom: bool = True) -> Image.Image:
    """Köşeleri yuvarlatılmış (saydam) kopya."""
    mask = Image.new("L", (img.width * SS, img.height * SS), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        [0, 0, mask.width - 1, mask.height - 1], radius=radius * SS, fill=255,
        corners=(True, True, bottom, bottom),
    )
    out = img.convert("RGBA")
    out.putalpha(mask.resize(img.size, Image.LANCZOS))
    return out


def captioned():
    src = OUT / "screenshots"
    out = OUT / "screenshots-yazili"
    out.mkdir(parents=True, exist_ok=True)
    W, H = 1080, 1920
    font = ImageFont.truetype(str(FONTS / "figtree_bold.ttf"), 76)
    line_h = 92
    caption_top, caption_h = 96, 2 * line_h  # her yazı iki satırlık alana ortalanır
    screen_w = 880
    screen_top = caption_top + caption_h + 72
    for name, text in CAPTIONS.items():
        shot = Image.open(src / f"{name}.png").convert("RGB")
        img = Image.new("RGB", (W, H), BRAND)
        d = ImageDraw.Draw(img)
        lines = wrap(d, text, font, 900)
        y = caption_top + (caption_h - len(lines) * line_h) // 2
        for line in lines:
            d.text((W / 2, y), line, font=font, fill=WHITE, anchor="ma")
            y += line_h
        screen = shot.resize((screen_w, round(shot.height * screen_w / shot.width)), Image.LANCZOS)
        screen = rounded(screen, 44, bottom=False)  # alttan taşar
        img.paste(screen, ((W - screen_w) // 2, screen_top), screen)
        dest = out / f"{name}.png"
        img.save(dest, optimize=True)
        print(dest.relative_to(ROOT), img.size)


def feature():
    """Öne çıkan görsel: solda ad ve tek cümle, sağda sonuç ekranı."""
    w, h = 1024, 500
    img = Image.new("RGB", (w, h), BRAND)
    d = ImageDraw.Draw(img)
    bold = ImageFont.truetype(str(FONTS / "figtree_bold.ttf"), 58)
    reg = ImageFont.truetype(str(FONTS / "figtree_regular.ttf"), 30)
    x = 64
    d.text((x, 150), "Gelecek", font=bold, fill=WHITE)
    d.text((x, 214), "Pozisyonum", font=bold, fill=WHITE)
    sub = (216, 240, 231)
    d.text((x, 306), "Mezun olunca nerede çalışırsın,", font=reg, fill=sub)
    d.text((x, 346), "ne kazanırsın? 7.259 bölüm için tahmin.", font=reg, fill=sub)
    shot = Image.open(OUT / "screenshots" / "s6_result.png").convert("RGB")
    sw = 330
    screen = shot.resize((sw, round(shot.height * sw / shot.width)), Image.LANCZOS)
    screen = rounded(screen, 22, bottom=False)
    img.paste(screen, (w - sw - 64, 52), screen)
    img.save(OUT / "feature-graphic.png", optimize=True)
    print("store/feature-graphic.png", img.size)


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    stitch()
    captioned()
    icon()
    feature()
