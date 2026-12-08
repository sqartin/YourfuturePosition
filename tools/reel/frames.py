"""ReelRecordingTest'in çizdiği dört parçalık hareketli PNG'leri 720x1480'lik karelere birleştirir."""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
VIDEOS = ROOT / "app/src/test/snapshots/videos"


def load_scene(scene: str, test: str = "ReelRecordingTest") -> list[Image.Image]:
    tiles = {}
    for tx in (0, 1):
        for ty in (0, 1):
            im = Image.open(VIDEOS / f"com.yourfutureposition.snap_{test}_{scene}_t{tx}{ty}_v.png")
            frames = []
            for i in range(im.n_frames):
                im.seek(i)
                frames.append(im.convert("RGB"))
            tiles[tx, ty] = frames
    n = min(len(f) for f in tiles.values())
    w, h = tiles[0, 0][0].size
    out = []
    for i in range(n):
        fr = Image.new("RGB", (w * 2, h * 2))
        for (tx, ty), frames in tiles.items():
            fr.paste(frames[i], (tx * w, ty * h))
        out.append(fr)
    return out
