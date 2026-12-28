#!/usr/bin/env python3
"""Duo Music v7 launch poster, 1080x1350, premium liquid-glass style."""
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H = 1080, 1350
BLACK = "/usr/share/fonts/truetype/noto/NotoSans-Black.ttf"
BOLD = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
REG = "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf"
MED = "/usr/share/fonts/truetype/noto/NotoSans-Medium.ttf"

def font(path, size):
    return ImageFont.truetype(path, size)

# --- background: dark navy with rich pink/violet/blue glow, no specks ---
img = Image.new("RGB", (W, H), (10, 8, 26))
glow = Image.new("RGB", (W, H), (0, 0, 0))
gd = ImageDraw.Draw(glow)
for cx, cy, r, col in [
    (120, 60, 560, (120, 30, 90)),      # pink top-left
    (980, 180, 620, (70, 30, 150)),     # violet top-right
    (540, 700, 700, (40, 20, 110)),     # violet centre
    (80, 1320, 600, (20, 60, 140)),     # blue bottom-left
    (1020, 1280, 560, (140, 40, 110)),  # pink bottom-right
]:
    gd.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
glow = glow.filter(ImageFilter.GaussianBlur(190))
from PIL import ImageChops
img = ImageChops.screen(img, glow)
# gentle vertical darkening at the very bottom for the credit line
shade = Image.new("L", (1, H), 0)
for y in range(H):
    shade.putpixel((0, y), int(90 * max(0, (y - H * 0.78) / (H * 0.22))))
shade = shade.resize((W, H))
img = Image.composite(Image.new("RGB", (W, H), (6, 5, 18)), img, shade)

draw = ImageDraw.Draw(img, "RGBA")

def centre_text(y, text, fnt, fill, shadow=(0, 0, 0, 160), dy=4):
    w = draw.textlength(text, font=fnt)
    x = (W - w) / 2
    if shadow:
        draw.text((x, y + dy), text, font=fnt, fill=shadow)
    draw.text((x, y), text, font=fnt, fill=fill)
    return y + fnt.size

def gradient_text(y, text, fnt, colours):
    w = int(draw.textlength(text, font=fnt))
    h = int(fnt.size * 1.35)
    mask = Image.new("L", (w, h), 0)
    md = ImageDraw.Draw(mask)
    md.text((0, 0), text, font=fnt, fill=255)
    grad = Image.new("RGB", (w, h))
    gp = grad.load()
    stops = colours
    for x in range(w):
        t = x / max(1, w - 1) * (len(stops) - 1)
        i = min(int(t), len(stops) - 2)
        f = t - i
        gp[x, 0] = tuple(int(stops[i][c] + (stops[i + 1][c] - stops[i][c]) * f)
                         for c in range(3))
    for yy in range(1, h):
        for x in range(w):
            gp[x, yy] = gp[x, 0]
    # soft shadow first
    sh = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sh.putalpha(mask.point(lambda a: int(a * 0.55)))
    sh = sh.filter(ImageFilter.GaussianBlur(7))
    img.paste(sh, ((W - w) // 2, y + 7), sh)
    img.paste(grad, ((W - w) // 2, y), mask)
    return y + h

# --- logo, large centre-top, with soft coloured under-glow ---
logo = Image.open("DuoMusic-logo-v6.png").convert("RGBA")
LS = 430
logo = logo.resize((LS, LS), Image.LANCZOS)
lx, ly = (W - LS) // 2, 92
halo = Image.new("RGBA", (W, H), (0, 0, 0, 0))
hd = ImageDraw.Draw(halo)
hd.ellipse([lx - 60, ly + LS - 90, lx + LS + 60, ly + LS + 90],
           fill=(150, 60, 220, 85))
halo = halo.filter(ImageFilter.GaussianBlur(55))
img.paste(halo, (0, 0), halo)
shadow = Image.new("RGBA", (LS, LS), (0, 0, 0, 0))
shadow.putalpha(logo.split()[3].point(lambda a: int(a * 0.32)))
shadow = shadow.filter(ImageFilter.GaussianBlur(34))
img.paste(shadow, (lx, ly + 26), shadow)
img.paste(logo, (lx, ly), logo)
draw = ImageDraw.Draw(img, "RGBA")

y = ly + LS + 38
y = gradient_text(y, "Duo Music", font(BLACK, 128),
                  [(255, 92, 160), (167, 110, 255), (77, 168, 255)])
draw = ImageDraw.Draw(img, "RGBA")
y += 6
# version pill (liquid glass capsule)
pill = "VERSION 7.0"
pf = font(BOLD, 34)
pw = draw.textlength(pill, font=pf) + 72
px, py = (W - pw) / 2, y
draw.rounded_rectangle([px, py + 8, px + pw, py + 74], 33, fill=(120, 60, 220, 90))
draw.rounded_rectangle([px, py, px + pw, py + 66], 33, fill=(24, 18, 48, 225),
                       outline=(255, 255, 255, 120), width=2)
draw.line([px + 34, py + 5, px + pw - 34, py + 5], fill=(255, 255, 255, 170), width=3)
draw.text(((W - draw.textlength(pill, font=pf)) / 2, py + 13), pill,
          font=pf, fill=(255, 255, 255, 255))
y = py + 66 + 40
y = centre_text(y, "Free and open-source", font(BOLD, 52), (255, 255, 255, 255))
y = centre_text(y + 8, "offline music player", font(BOLD, 52), (255, 255, 255, 255))
y += 34
# feature chips, two rows of glass capsules
chips = ["Liquid Glass UI", "7 Languages", "Equalizer", "Playlists"]
cf = font(MED, 35)
rows = [chips[:2], chips[2:]]
for row in rows:
    widths = [draw.textlength(c, font=cf) + 64 for c in row]
    total = sum(widths) + 22
    x = (W - total) / 2
    for c, cw in zip(row, widths):
        draw.rounded_rectangle([x, y + 7, x + cw, y + 77], 35, fill=(90, 50, 200, 80))
        draw.rounded_rectangle([x, y, x + cw, y + 70], 35, fill=(20, 16, 44, 215),
                               outline=(255, 255, 255, 105), width=2)
        draw.line([x + 30, y + 5, x + cw - 30, y + 5], fill=(255, 255, 255, 150), width=3)
        draw.text((x + (cw - draw.textlength(c, font=cf)) / 2, y + 14), c,
                  font=cf, fill=(240, 242, 255, 255))
        x += cw + 22
    y += 92
y += 18
centre_text(y, "by ShaHin RaHman", font(BOLD, 40), (255, 255, 255, 255))
centre_text(y + 56, "@creativewithshahin", font(MED, 34), (196, 200, 230, 255))

img.save("DuoMusic-v7-poster.png")
print("poster", img.size)
