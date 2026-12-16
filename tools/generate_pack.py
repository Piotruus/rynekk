#!/usr/bin/env python3
"""Generuje resource pack GUI rynku (tło, banner, cyfry) do folderu resourcepack/ i zipa.
Uruchom: python3 tools/generate_pack.py   (wymaga: pip install pillow)"""
import json, os, zipfile
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
PACK = os.path.join(ROOT, "resourcepack")
FONT_DIR = os.path.join(PACK, "assets/minecraft/textures/font")
JSON_DIR = os.path.join(PACK, "assets/minecraft/font")
os.makedirs(FONT_DIR, exist_ok=True)
os.makedirs(JSON_DIR, exist_ok=True)

# ---- paleta
OUT = (12, 26, 34, 255)
GOLD = (232, 176, 74, 255)
GOLD_D = (150, 102, 34, 255)
GOLD_L = (255, 222, 140, 255)
TEAL = (31, 111, 120, 255)
TEAL_D = (18, 70, 80, 255)
TEAL_L = (62, 152, 160, 255)
CELL = (15, 54, 62, 255)
CELL_D = (7, 30, 36, 255)
CELL_L = (44, 124, 132, 255)
CREAM = (232, 218, 176, 255)
TXT = (255, 236, 176, 255)

FONT = None
for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf",
          "DejaVuSansMono-Bold.ttf"):
    if os.path.exists(p):
        FONT = ImageFont.truetype(p, 9)
        break
if FONT is None:
    FONT = ImageFont.load_default()


def text(d, xy, s, fill, font=FONT):
    d.fontmode = "1"
    d.text(xy, s, fill=fill, font=font)


def text_w(s, font=FONT):
    return int(font.getlength(s))


def cell(d, x, y, kind="n"):
    """Slot 18x18 (item w środku 16x16 od x+1,y+1)."""
    if kind == "g":      # przycisk (złota ramka)
        d.rectangle([x, y, x + 17, y + 17], fill=GOLD_D)
        d.rectangle([x + 1, y + 1, x + 16, y + 16], fill=GOLD)
        d.rectangle([x + 2, y + 2, x + 15, y + 15], fill=TEAL_D)
        d.rectangle([x + 3, y + 3, x + 14, y + 14], fill=CELL)
        d.line([x + 1, y + 1, x + 16, y + 1], fill=GOLD_L)
    elif kind == "d":    # przyciemniony
        d.rectangle([x, y, x + 17, y + 17], fill=CELL_D)
        d.rectangle([x + 1, y + 1, x + 16, y + 16], fill=TEAL_D)
    else:
        d.rectangle([x, y, x + 17, y + 17], fill=CELL_L)
        d.rectangle([x, y, x + 16, y + 16], fill=CELL_D)
        d.rectangle([x + 1, y + 1, x + 16, y + 16], fill=CELL)


def plate(d, x0, y0, x1, y1, label=None, fill=CELL_D, fg=TXT, center=True):
    d.rectangle([x0, y0, x1, y1], fill=OUT)
    d.rectangle([x0 + 1, y0 + 1, x1 - 1, y1 - 1], fill=GOLD)
    d.rectangle([x0 + 2, y0 + 2, x1 - 1, y1 - 1], fill=GOLD_D)
    d.rectangle([x0 + 2, y0 + 2, x1 - 2, y1 - 2], fill=fill)
    d.line([x0 + 2, y0 + 2, x1 - 2, y0 + 2], fill=TEAL_D)
    if label:
        w = text_w(label)
        tx = x0 + ((x1 - x0 - w) // 2 if center else 6)
        ty = y0 + ((y1 - y0 - 8) // 2) - 1
        text(d, (tx + 1, ty + 1), label, OUT)
        text(d, (tx, ty), label, fg)


# ================= tło GUI (256x256, GUI 176x222 w lewym górnym rogu)
gui = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
d = ImageDraw.Draw(gui)
W, H = 176, 222
d.rectangle([0, 0, W - 1, H - 1], fill=OUT)
d.rectangle([1, 1, W - 2, H - 2], fill=GOLD_D)
d.rectangle([2, 2, W - 3, H - 3], fill=GOLD)
d.rectangle([3, 3, W - 4, H - 4], fill=OUT)
d.rectangle([4, 4, W - 5, H - 5], fill=TEAL)
# delikatna faktura (szachownica 2px)
for yy in range(4, H - 4):
    for xx in range(4, W - 4):
        if ((xx // 2) + (yy // 2)) % 2 == 0:
            gui.putpixel((xx, yy), TEAL_D if (xx + yy) % 7 == 0 else (34, 116, 125, 255))
# górna ozdobna belka pod sloty i szyny
d.rectangle([4, 4, W - 5, 6], fill=TEAL_L)
# narożniki
for cx, cy in ((3, 3), (W - 4, 3), (3, H - 4), (W - 4, H - 4)):
    d.ellipse([cx - 3, cy - 3, cx + 3, cy + 3], fill=GOLD_D)
    d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], fill=GOLD)
    gui.putpixel((cx - 1, cy - 1), GOLD_L)

# sloty skrzyni: x = 7 + 18c, y = 17 + 18r
for r in range(6):
    for c in range(9):
        x, y = 7 + 18 * c, 17 + 18 * r
        if r < 4 and c <= 6:
            cell(d, x, y, "n")                 # oferty
        elif r < 4 and c == 7:
            cell(d, x, y, "g")                 # ikony przycisków
        elif r < 4 and c == 8:
            cell(d, x, y, "d")                 # pod etykietą
        elif r == 4:
            cell(d, x, y, "d")
        else:  # r == 5
            if c <= 3 or c in (4, 5) or c >= 7:
                cell(d, x, y, "g")             # kategorie, odśwież, wyjście, strzałki
            else:
                cell(d, x, y, "d")

# etykiety przycisków (wychodzą poza ramkę)
labels = ["TWOJE OFERTY", "SORTOWANIE", "FILTROWANIE", "WYSZUKIWANIE"]
for i, lab in enumerate(labels):
    y = 17 + 18 * i
    plate(d, 153, y + 2, 252, y + 15, lab)

# rząd 4: KATEGORIE + STRONA
plate(d, 7, 17 + 72 + 1, 77, 17 + 72 + 16, "KATEGORIE")
plate(d, 81, 17 + 72 + 1, 168, 17 + 72 + 16, "STRONA", center=False)

# etykieta na "Inventory" (jasna, bo napis klienta jest ciemnoszary)
d.rectangle([6, 126, 66, 137], fill=GOLD_D)
d.rectangle([7, 127, 65, 136], fill=CREAM)

# ekwipunek gracza
for r in range(3):
    for c in range(9):
        cell(d, 7 + 18 * c, 139 + 18 * r, "n")
for c in range(9):
    cell(d, 7 + 18 * c, 197, "n")

gui.save(os.path.join(FONT_DIR, "rynek_gui.png"))

# ================= banner RYNEK (256x64)
BH = 44
ban = Image.new("RGBA", (256, 64), (0, 0, 0, 0))
bd = ImageDraw.Draw(ban)
bx0, bx1 = 17, 159
# belka z szachownicą na górze
bd.rectangle([bx0 + 14, 0, bx1 - 14, 9], fill=OUT)
bd.rectangle([bx0 + 15, 1, bx1 - 15, 8], fill=GOLD)
for i, xx in enumerate(range(bx0 + 17, bx1 - 16, 6)):
    bd.rectangle([xx, 3, xx + 2, 6], fill=TEAL if i % 2 == 0 else TEAL_D)
# główna tablica
bd.rectangle([bx0, 9, bx1, BH - 1], fill=OUT)
bd.rectangle([bx0 + 1, 10, bx1 - 1, BH - 2], fill=GOLD_D)
bd.rectangle([bx0 + 2, 11, bx1 - 2, BH - 3], fill=GOLD)
bd.rectangle([bx0 + 3, 12, bx1 - 3, BH - 4], fill=OUT)
bd.rectangle([bx0 + 4, 13, bx1 - 4, BH - 5], fill=TEAL)
bd.line([bx0 + 4, 13, bx1 - 4, 13], fill=TEAL_L)
# duży napis (render 1x -> powiększenie x2 dla pikselowego looku)
big = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf", 14) \
    if os.path.exists("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf") else FONT
tmp = Image.new("RGBA", (80, 20), (0, 0, 0, 0))
td = ImageDraw.Draw(tmp)
td.fontmode = "1"
td.text((1, 1), "RYNEK", fill=(255, 255, 255, 255), font=big)
bbox = tmp.getbbox()
tmp = tmp.crop(bbox)
tmp = tmp.resize((tmp.width * 2, tmp.height * 2), Image.NEAREST)
tx = (bx0 + bx1) // 2 - tmp.width // 2
ty = 13 + (BH - 5 - 13 - tmp.height) // 2 + 1
shadow = Image.new("RGBA", tmp.size, OUT)
ban.paste(shadow, (tx + 2, ty + 2), tmp)
gold_txt = Image.new("RGBA", tmp.size, GOLD_L)
ban.paste(gold_txt, (tx, ty), tmp)
ban.save(os.path.join(FONT_DIR, "rynek_banner.png"))

# ================= cyfry 5x7: 0-9 i '/'
PAT = {
 "0": [".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."],
 "1": ["..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."],
 "2": [".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"],
 "3": [".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."],
 "4": ["...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."],
 "5": ["#####", "#....", "####.", "....#", "....#", "#...#", ".###."],
 "6": [".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."],
 "7": ["#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."],
 "8": [".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."],
 "9": [".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."],
 "/": ["....#", "....#", "...#.", "..#..", ".#...", "#....", "#...."],
}
order = "0123456789/"
dig = Image.new("RGBA", (5 * len(order), 7), (0, 0, 0, 0))
for i, ch in enumerate(order):
    for yy, row in enumerate(PAT[ch]):
        for xx, v in enumerate(row):
            if v == "#":
                dig.putpixel((i * 5 + xx, yy), GOLD_L)
dig.save(os.path.join(FONT_DIR, "rynek_digits.png"))


# ================= font json (szerokości liczone z alfa, tak jak robi to Minecraft)
def adv(img, cell_w=None):
    a = img.split()[3]
    w = cell_w or img.width
    cell_img = a.crop((0, 0, w, img.height))
    bb = cell_img.getbbox()
    return (bb[2] if bb else 0) + 1


frame_adv = adv(gui)
banner_adv = adv(ban)
DIGITS_X = 124            # gdzie zaczynają się cyfry strony (x w GUI)
DIGITS_Y = 17 + 72 + 6    # górna krawędź cyfr
cfg = {"providers": [
    {"type": "space", "advances": {
        "\uF001": -8,
        "\uF002": -frame_adv,
        "\uF003": DIGITS_X - banner_adv}},
    {"type": "bitmap", "file": "minecraft:font/rynek_gui.png", "ascent": 13, "height": 256, "chars": ["\uE000"]},
    {"type": "bitmap", "file": "minecraft:font/rynek_banner.png", "ascent": BH - 6 + 7, "height": 64, "chars": ["\uE001"]},
    {"type": "bitmap", "file": "minecraft:font/rynek_digits.png", "ascent": 13 - DIGITS_Y, "height": 7,
     "chars": ["".join(chr(0xE010 + i) for i in range(11))]},
]}
with open(os.path.join(JSON_DIR, "default.json"), "w", encoding="utf-8") as f:
    json.dump(cfg, f, indent=2)

with open(os.path.join(PACK, "pack.mcmeta"), "w", encoding="utf-8") as f:
    json.dump({"pack": {"pack_format": 34, "description": "Rynek GUI",
                        "supported_formats": {"min_inclusive": 15, "max_inclusive": 99}}}, f, indent=2)

# podgląd (3x)
prev = Image.new("RGBA", (256, 300), (40, 44, 52, 255))
prev.alpha_composite(gui, (0, 44))
prev.alpha_composite(ban, (0, 44 - (BH - 6)))
for i, ch in enumerate("1/29"):
    idx = order.index(ch)
    x = DIGITS_X + sum((5 if c != "1" else 4) + 1 for c in "1/29"[:i])
    prev.alpha_composite(dig.crop((idx * 5, 0, idx * 5 + 5, 7)), (x, 44 + DIGITS_Y))
prev = prev.resize((prev.width * 3, prev.height * 3), Image.NEAREST)
prev.save(os.path.join(ROOT, "preview.png"))

# zip packa
zp = os.path.join(ROOT, "Rynek-ResourcePack.zip")
with zipfile.ZipFile(zp, "w", zipfile.ZIP_DEFLATED) as z:
    for dp, _, fs in os.walk(PACK):
        for fn in fs:
            full = os.path.join(dp, fn)
            z.write(full, os.path.relpath(full, PACK))
print("frame_adv", frame_adv, "banner_adv", banner_adv)
