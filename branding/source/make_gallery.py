"""The 1600x900 gallery sheets: two in-game captures filling each sheet, a title and a line under each.

Run from the repository root: python branding/source/make_gallery.py
Captures are in branding/source/shots, taken at 1920x1080 and shown at full size.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
OUT = HERE.parent / "banners"
GOLD, TEAL = (242, 179, 61), (78, 214, 200)
TEXT, BG = (244, 242, 255), (21, 19, 33)
W, H = 780, 786

# sheet: [(capture, center of the screen in it, title, line)]
SHEETS = {
    "gallery_machine": [
        ("light", (834, 540), "Side setup", "Each face shows the block next to it. The border color says what it does."),
        ("light_list", (978, 540), "Lists and slots", "A scrolling list, check boxes and switches, with upgrade slots on the side."),
    ],
    "gallery_themes": [
        ("medium", (834, 540), "Medium", "The gradient button beside the screen changes the color mode."),
        ("dark", (834, 540), "Dark", "The same screen in the dark colors."),
    ],
    "gallery_controls": [
        ("dark_dropdown", (939, 540), "Controls", "Buttons, a text box, a slider, a number box, a drop-down and color swatches."),
        ("light_storage", (939, 540), "Storage", "An item grid with counts, two fluid filters and a log of moves."),
    ],
    "gallery_popups": [
        ("medium_config", (900, 540), "Plain screens", "A settings screen with no inventory."),
        ("dark_confirm", (939, 540), "Confirm box", "A yes or no question over the screen."),
    ],
}


def font(size, name="bahnschrift.ttf"):
    return ImageFont.truetype("C:/Windows/Fonts/" + name, size)


def grid():
    im = Image.new("RGB", (1600, 900), BG)
    d = ImageDraw.Draw(im)
    for x in range(0, 1600, 32):
        d.line((x, 0, x, 900), fill=(31, 29, 45))
    for y in range(0, 900, 32):
        d.line((0, y, 1600, y), fill=(31, 29, 45))
    return im


def sheet(panels):
    im = grid()
    d = ImageDraw.Draw(im)
    for n, (name, (cx, cy), title, line) in enumerate(panels):
        shot = Image.open(HERE / "shots" / f"{name}.png").convert("RGB")
        x, y, color = 10 + n * (W + 20), 10, (GOLD, TEAL)[n]
        im.paste(shot.crop((cx - W // 2, cy - H // 2, cx + W // 2, cy + H // 2)), (x, y))
        d.rectangle((x - 3, y - 3, x + W + 2, y + H + 2), outline=color, width=3)
        d.text((x, y + H + 14), title, font=font(34), fill=color)
        d.text((x, y + H + 60), line, font=font(22), fill=TEXT)
    return im


OUT.mkdir(parents=True, exist_ok=True)
for key, panels in SHEETS.items():
    sheet(panels).save(OUT / f"{key}.png", optimize=True)
    print("wrote", key)
