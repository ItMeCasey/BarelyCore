"""Draws the Barely Core icon, a bookshelf, as 32x32 pixel art and writes it at several sizes.

Run from the repository root: python branding/source/make_icon.py
"""
from pathlib import Path

from PIL import Image, ImageDraw

ICONS = Path(__file__).resolve().parent.parent / "icon"
BG = (24, 22, 46)
BLUE, ORANGE, ACCENT = (63, 123, 224), (233, 139, 46), (242, 179, 61)


def icon():
    """32x32: a wooden bookshelf with three rows of books."""
    im = Image.new("RGBA", (32, 32), BG)
    d = ImageDraw.Draw(im)

    def box(x0, y0, x1, y1, color):
        d.rectangle((x0, y0, x1, y1), fill=color)

    def shade(c, f):
        return tuple(min(255, int(v * f)) for v in c)

    wood, wood_hi, wood_lo, back = (150, 102, 58), (190, 138, 82), (98, 64, 36), (52, 34, 24)
    box(2, 2, 29, 29, wood)
    box(2, 2, 29, 2, wood_hi)
    box(2, 2, 2, 29, wood_hi)
    box(29, 3, 29, 29, wood_lo)
    box(3, 29, 29, 29, wood_lo)
    red, green, violet, cream = (206, 66, 61), (86, 160, 82), (132, 92, 190), (226, 214, 180)
    # Each book is (width, height, color); a gap is (width, 0, None).
    rows = [
        [(3, 7, red), (2, 6, cream), (3, 7, BLUE), (2, 5, green), (3, 7, ACCENT), (1, 0, None), (3, 6, violet), (3, 7, ORANGE)],
        [(2, 6, green), (3, 7, ORANGE), (3, 7, violet), (2, 5, red), (2, 0, None), (3, 7, BLUE), (2, 6, ACCENT), (3, 7, cream)],
        [(3, 7, ACCENT), (3, 6, BLUE), (2, 7, red), (3, 7, cream), (2, 5, violet), (3, 7, green), (1, 0, None), (3, 6, ORANGE)],
    ]
    for r, books in enumerate(rows):
        top = 4 + r * 9
        box(4, top, 27, top + 6, back)
        x = 4
        for width, height, color in books:
            if color is not None:
                right = min(27, x + width - 1)
                box(x, top + 7 - height, right, top + 6, color)
                box(x, top + 7 - height, x, top + 6, shade(color, 1.25))
                box(x, top + 9 - height, right, top + 9 - height, shade(color, 0.6))
            x += width
        box(3, top + 7, 28, top + 7, wood_hi)
        box(3, top + 8, 28, top + 8, wood_lo)
    return im


def write_icons():
    ICONS.mkdir(parents=True, exist_ok=True)
    art = icon()
    for size in (32, 64, 128, 256, 512, 1024):
        art.resize((size, size), Image.NEAREST).save(ICONS / f"icon_{size}.png", optimize=True)
    art.resize((512, 512), Image.NEAREST).save(ICONS / "barelycore_logo.png", optimize=True)
    rects = []
    for y in range(32):
        for x in range(32):
            r, g, b, a = art.getpixel((x, y))
            rects.append(f'<rect x="{x}" y="{y}" width="1.02" height="1.02" fill="#{r:02x}{g:02x}{b:02x}"/>')
    (ICONS / "icon.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" shape-rendering="crispEdges">'
                                    + "".join(rects) + "</svg>\n", encoding="utf-8")


write_icons()
