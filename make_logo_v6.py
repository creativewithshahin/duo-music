#!/usr/bin/env python3
"""Generate Duo Music v6 logo assets from ShaHin's supplied logo image.
Source: assets/logo-source.png (dark navy rounded square, gradient D + note).
Design is kept exact; only cropping/masking/resizing is done."""
import os
from PIL import Image, ImageDraw

SRC = "assets/logo-source.png"
NAVY = (20, 16, 46, 255)

def load():
    im = Image.open(SRC).convert("RGB")
    # trim near-white border around the rounded square
    gray = im.convert("L")
    bbox = gray.point(lambda v: 0 if v > 242 else 255).getbbox()
    if bbox:
        im = im.crop(bbox)
    # make square
    s = max(im.size)
    sq = Image.new("RGB", (s, s), NAVY[:3])
    sq.paste(im, ((s - im.size[0]) // 2, (s - im.size[1]) // 2))
    return sq

def rounded(im, radius_ratio=0.225):
    s = im.size[0]
    mask = Image.new("L", (s, s), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * radius_ratio), fill=255)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out

def main():
    base = load()
    logo = rounded(base.resize((1024, 1024), Image.LANCZOS))
    logo.save("DuoMusic-logo-v6.png")
    os.makedirs("assets", exist_ok=True)
    os.makedirs("res/drawable-nodpi", exist_ok=True)
    logo.resize((512, 512), Image.LANCZOS).save("assets/logo.png")
    logo.resize((512, 512), Image.LANCZOS).save("res/drawable-nodpi/logo.png")
    # adaptive icon foreground: logo scaled into safe zone on transparency
    fg = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
    inner = logo.resize((300, 300), Image.LANCZOS)
    fg.paste(inner, (66, 66), inner)
    fg.save("res/drawable-nodpi/ic_launcher_foreground.png")
    # legacy launcher mipmaps (full-bleed navy square, launcher masks it)
    full = base.resize((512, 512), Image.LANCZOS).convert("RGBA")
    for folder, size in [("mipmap-mdpi", 48), ("mipmap-hdpi", 72),
                         ("mipmap-xhdpi", 96), ("mipmap-xxhdpi", 144),
                         ("mipmap-xxxhdpi", 192)]:
        os.makedirs(f"res/{folder}", exist_ok=True)
        icon = full.resize((size, size), Image.LANCZOS)
        icon.save(f"res/{folder}/ic_launcher.png")
        icon.save(f"res/{folder}/ic_launcher_round.png")
    print("logo assets generated")

if __name__ == "__main__":
    main()
