"""Foldable screenshots for Google Play, from the phone screenshots the store kit renders (n7-glyph-ui/store/render.py).

Google Play wants, from April 2027, three of them: unfolded inner screen 1:1, unfolded inner screen 4:3 and folded outer
screen 10:16. They cannot be uploaded through the API: Play Console -> Store listings -> Default listing ->
"Foldable screenshots", by hand.

    python store/make_foldable.py        (from the project root, after render.py)  ->  store/foldable/1..3.png

The phone pictures have a pure black ground, so they are laid side by side on black with no seam. The 1:1 frame adds the
app as it looks on the unfolded screen (store/screens/app_unfolded.png: Fold_37 emulator, wm size 2076x2152, debug build
with a made-up song).
"""
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "app/src/main/play/listings/en-US/graphics/phone-screenshots"
UNFOLDED = ROOT / "store/screens/app_unfolded.png"
OUT = ROOT / "store/foldable"  # kept in git: uploaded by hand
RIM = (58, 58, 58)  # the kit's lens rim on screens


def shot(n: int) -> Image.Image:
    return Image.open(SHOTS / f"{n}.png").convert("RGB")


def screen(path: Path, width: int) -> Image.Image:
    """A real screenshot in the kit's plain rounded frame: radius 56 at phone scale, a 2 px rim."""
    src = Image.open(path).convert("RGB")
    src = src.resize((width, round(src.height * width / src.width)), Image.LANCZOS)
    r = round(56 * width / 800)
    out = Image.new("RGB", (src.width + 4, src.height + 4), (0, 0, 0))
    mask = Image.new("L", out.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, out.width - 1, out.height - 1], r + 2, fill=255)
    rim = Image.new("RGB", out.size, RIM)
    out.paste(rim, (0, 0), mask)
    inner = Image.new("L", src.size, 0)
    ImageDraw.Draw(inner).rounded_rectangle([0, 0, src.width - 1, src.height - 1], r, fill=255)
    out.paste(src, (2, 2), inner)
    return out


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    # 1:1, unfolded: "SING ALONG" and the app itself in two columns on the inner screen
    a = Image.new("RGB", (2160, 2160), (0, 0, 0))
    a.paste(shot(1), (0, 240))  # the phone photo runs off the bottom, as in the phone picture
    s = screen(UNFOLDED, 960)
    a.paste(s, (1080 + (1080 - s.width) // 2, (2160 - s.height) // 2))
    # 4:3, unfolded: the widget on any phone and the scenes that dance
    b = Image.new("RGB", (2560, 1920), (0, 0, 0))
    gap = (2560 - 2 * 1080) // 3
    b.paste(shot(2), (gap, 0))
    b.paste(shot(3), (2 * gap + 1080, 0))
    # 10:16, folded outer screen: the first picture with black at the sides
    c = Image.new("RGB", (1200, 1920), (0, 0, 0))
    c.paste(shot(1), (60, 0))
    for i, im in enumerate((a, b, c), 1):
        path = OUT / f"{i}.png"
        im.save(path, optimize=True)
        mb = path.stat().st_size / 2**20
        assert 960 <= min(im.size) and max(im.size) <= 3840 and mb < 8, (path, im.size, mb)
        print(f"wrote {path.relative_to(ROOT)} {im.width}x{im.height} {mb:.1f} MB")


if __name__ == "__main__":
    main()
