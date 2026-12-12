"""Draws the glyph atlas: white anti-aliased icons, every one filling the same square.

Usage: python scripts/make_glyphs.py

Each icon is drawn on a 16 by 16 design grid that it fills from 0 to 16, supersampled, then scaled down to a 32 pixel
cell. In game a cell is drawn 8 GUI pixels wide, so a 12 pixel button has 2 pixels of padding on every side. The order
of ICONS must match Glyph.ATLAS.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw

CELL = 32
COLUMNS = 8
SUPER = 16  # supersampled pixels per design unit
STROKE = 2.6
OUT = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/barelycore/textures/gui/glyphs.png"


class Pen:
    def __init__(self):
        self.image = Image.new("L", (16 * SUPER, 16 * SUPER), 0)
        self.d = ImageDraw.Draw(self.image)

    def _p(self, x, y):
        return x * SUPER, y * SUPER

    def line(self, *points, width=STROKE, fill=255):
        pts = [self._p(*p) for p in points]
        self.d.line(pts, fill=fill, width=round(width * SUPER), joint="curve")
        r = width * SUPER / 2
        for x, y in (pts[0], pts[-1]):
            self.d.ellipse((x - r, y - r, x + r, y + r), fill=fill)

    def poly(self, *points, fill=255):
        self.d.polygon([self._p(*p) for p in points], fill=fill)

    def dot(self, x, y, radius, fill=255):
        self.d.ellipse((*self._p(x - radius, y - radius), *self._p(x + radius, y + radius)), fill=fill)

    def rect(self, x0, y0, x1, y1, radius=0, fill=255):
        self.d.rounded_rectangle((*self._p(x0, y0), x1 * SUPER - 1, y1 * SUPER - 1), radius * SUPER, fill=fill)

    def arc(self, start, end, radius=6.4, width=STROKE, center=(8, 8)):
        """A stroke along a circle, angles clockwise from three o'clock."""
        steps = 48
        self.line(*[(center[0] + radius * math.cos(math.radians(start + (end - start) * i / steps)),
                     center[1] + radius * math.sin(math.radians(start + (end - start) * i / steps)))
                    for i in range(steps + 1)], width=width)

    def head(self, x, y, angle, size=3.6):
        """A triangle arrow head with its middle at (x, y), pointing at the angle."""
        a = math.radians(angle)
        self.poly(*[(x + size * math.cos(a + k), y + size * math.sin(a + k)) for k in (0, 2.3, -2.3)])


def arrow_left(p):
    p.line((14.5, 8), (2, 8))
    p.line((7.2, 2.6), (1.8, 8), (7.2, 13.4))


def arrow_right(p):
    p.line((1.5, 8), (14, 8))
    p.line((8.8, 2.6), (14.2, 8), (8.8, 13.4))


def menu(p):
    for y in (2.8, 8, 13.2):
        p.line((1.8, y), (14.2, y))


def plus(p):
    p.line((1.8, 8), (14.2, 8), width=3.2)
    p.line((8, 1.8), (8, 14.2), width=3.2)


def minus(p):
    p.line((1.8, 8), (14.2, 8), width=3.2)


def trash(p):
    p.line((1.4, 3.6), (14.6, 3.6), width=2.2)
    p.line((5.8, 3.4), (5.8, 1.2), (10.2, 1.2), (10.2, 3.4), width=1.8)
    p.rect(3, 6, 13, 16, 1.2)
    for x in (6, 10):
        p.line((x, 8.4), (x, 13.4), width=1.4, fill=0)


def all_off(p):
    p.arc(-55, 235)
    p.line((8, 1.3), (8, 7.5))


def copy(p):
    p.line((1.5, 10.5), (1.5, 1.5), (10.5, 1.5))
    p.rect(5, 5, 16, 16, 1.5)


def reset(p):
    p.arc(-60, 210)
    p.head(3.3, 4.4, -48)


def first_to_last(p):
    p.line((1.5, 8), (10, 8))
    p.line((6.5, 3.5), (11, 8), (6.5, 12.5))
    p.line((14.6, 1.5), (14.6, 14.5))


def last_to_first(p):
    p.line((14.5, 8), (6, 8))
    p.line((9.5, 3.5), (5, 8), (9.5, 12.5))
    p.line((1.4, 1.5), (1.4, 14.5))


def random(p):
    p.line((1.4, 3.5), (5, 3.5), (10, 12.5), (13, 12.5), width=2.2)
    p.line((1.4, 12.5), (5, 12.5), (10, 3.5), (13, 3.5), width=2.2)
    p.head(13.2, 3.5, 0, 3.2)
    p.head(13.2, 12.5, 0, 3.2)


def round_robin(p):
    p.arc(195, 320)
    p.arc(15, 140)
    p.head(12.8, 4.1, 50, 3.3)
    p.head(3.2, 11.9, 230, 3.3)


def energy(p):
    p.poly((9.5, 0), (2, 9), (7, 9), (5.5, 16), (14, 6.5), (8.8, 6.5), (11.5, 0))


def blacklist(p):
    p.arc(0, 360, 6.6)
    p.line((3.5, 3.5), (12.5, 12.5))


def whitelist(p):
    p.line((1.8, 8.8), (6, 13), (14.2, 3.4), width=3.2)


def fluid(p):
    p.dot(8, 10.4, 5.6)
    p.poly((8, 0), (3.2, 7.6), (12.8, 7.6))


def gas(p):
    p.dot(4.4, 10.2, 4.4)
    p.dot(8.4, 6.6, 5)
    p.dot(12, 10.4, 4)
    p.rect(4.4, 9, 12, 14.6)


def items(p):
    """A square box, a line under its top third and a notch in the middle of that line."""
    p.rect(0.5, 0.5, 15.5, 15.5, 1)
    p.rect(2.5, 2.5, 13.5, 13.5, fill=0)
    p.rect(2, 5, 14, 7)
    p.rect(6, 7, 10, 10)


def blocked(p):
    p.line((2.6, 2.6), (13.4, 13.4), width=3.2)
    p.line((13.4, 2.6), (2.6, 13.4), width=3.2)


def export(p):
    p.line((8, 10), (8, 2))
    p.line((3.8, 6), (8, 1.8), (12.2, 6))
    p.line((2, 14.5), (14, 14.5))


def import_(p):
    p.line((8, 1.5), (8, 9))
    p.line((3.8, 5.6), (8, 9.8), (12.2, 5.6))
    p.line((2, 14.5), (14, 14.5))


def off(p):
    p.arc(0, 360, 6.4)


def open_(p):
    p.line((3, 5), (14, 5))
    p.line((10.8, 1.8), (14.2, 5), (10.8, 8.2), width=2.2)
    p.line((2, 11), (13, 11))
    p.line((5.2, 7.8), (1.8, 11), (5.2, 14.2), width=2.2)


def priority_down(p):
    p.line((2.5, 3), (8, 8.5), (13.5, 3))
    p.line((2.5, 8.5), (8, 14), (13.5, 8.5))


def priority_up(p):
    p.line((2.5, 7.5), (8, 2), (13.5, 7.5))
    p.line((2.5, 13), (8, 7.5), (13.5, 13))


def redstone(p):
    """A redstone torch: a lit head with sparks on its stick."""
    p.rect(5.5, 3.5, 10.5, 8.5, 0.6)
    p.rect(6.8, 8.5, 9.2, 16)
    p.line((8, 0.6), (8, 1.4), width=1.6)
    p.line((2.2, 6), (3.2, 6), width=1.6)
    p.line((12.8, 6), (13.8, 6), width=1.6)
    p.line((3.6, 1.8), (4.3, 2.5), width=1.6)
    p.line((12.4, 1.8), (11.7, 2.5), width=1.6)


def ticks(p):
    p.arc(0, 360, 6.6)
    p.line((8, 4.6), (8, 8.2), (11, 9.6), width=2.2)


def capacity(p):
    p.line((8, 1.5), (8, 8))
    p.line((4.8, 4.8), (11.2, 4.8))
    p.line((1.4, 9), (1.4, 14.6), (14.6, 14.6), (14.6, 9))


def speed(p):
    p.line((2, 2.5), (7.5, 8), (2, 13.5))
    p.line((8.5, 2.5), (14, 8), (8.5, 13.5))


ICONS = [all_off, copy, reset, first_to_last, last_to_first, random, round_robin, energy, blacklist, whitelist, fluid,
         gas, items, blocked, export, import_, off, open_, priority_down, priority_up, redstone, ticks, capacity, speed, arrow_left, arrow_right, menu, plus, minus, trash]


def main():
    rows = (len(ICONS) + COLUMNS - 1) // COLUMNS
    alpha = Image.new("L", (COLUMNS * CELL, rows * CELL), 0)
    for i, icon in enumerate(ICONS):
        pen = Pen()
        icon(pen)
        alpha.paste(pen.image.resize((CELL, CELL), Image.BOX), (i % COLUMNS * CELL, i // COLUMNS * CELL))
    atlas = Image.new("RGBA", alpha.size, (255, 255, 255, 0))
    atlas.putalpha(alpha)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(OUT)
    # Linear filtering keeps the edges smooth when the cell is drawn smaller than 32 screen pixels.
    Path(f"{OUT}.mcmeta").write_text('{\n  "texture": {\n    "blur": true\n  }\n}\n', encoding="utf-8", newline="\n")
    print(f"{len(ICONS)} icons, {atlas.width}x{atlas.height}")


if __name__ == "__main__":
    main()
