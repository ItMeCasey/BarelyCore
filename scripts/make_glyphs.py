"""Draws the glyph atlas: white anti-aliased icons, every one filling the same square.

Usage: python scripts/make_glyphs.py

Each icon is drawn on a 16 by 16 design grid that it fills from 0 to 16, supersampled, then scaled down to a 32 pixel
cell. In game a cell is drawn 8 GUI pixels wide, so a 12 pixel button has 2 pixels of padding on every side. This
script is the one list of glyphs: it also writes the constants in Glyph.java and the sheet in docs/GLYPHS.md.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw

CELL = 32
COLUMNS = 8
SUPER = 16  # supersampled pixels per design unit
STROKE = 2.6
OUT = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/barelycore/textures/gui/glyphs.png"
FALLBACK = OUT.with_name("glyphs_default.png")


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


def lock(p):
    p.arc(180, 360, radius=3.7, width=STROKE, center=(8, 6.1))
    p.line((4.3, 6.1), (4.3, 8.1))
    p.line((11.7, 6.1), (11.7, 8.1))
    p.rect(2.1, 7.4, 13.9, 15.8, 1.4)
    p.rect(4.5, 9.6, 11.5, 13.6, 0.7, fill=0)
    p.dot(8, 10.8, .7)
    p.line((8, 11.4), (8, 12.8), width=1.8)


def unlock(p):
    p.arc(180, 323, radius=3.7, width=STROKE, center=(8, 6.1))
    p.line((4.3, 6.1), (4.3, 8.1))
    p.rect(2.1, 7.4, 13.9, 15.8, 1.4)
    p.rect(4.5, 9.6, 11.5, 13.6, 0.7, fill=0)
    p.dot(8, 10.8, .7)
    p.line((8, 11.4), (8, 12.8), width=1.8)


def balance(p):
    p.line((8, 2), (8, 13.5), width=2)
    p.line((2, 3.5), (14, 3.5), width=2)
    p.line((5, 14.5), (11, 14.5), width=2.2)
    for x in (3, 13):
        p.poly((x - 2.8, 8), (x + 2.8, 8), (x + 1.6, 10.6), (x - 1.6, 10.6))
        p.line((x, 4), (x, 8), width=1.2)


def mirror(p):
    p.line((8, 1), (8, 15), width=1.6)
    p.poly((0.5, 13), (5.8, 3), (5.8, 13))
    p.poly((15.5, 13), (10.2, 3), (10.2, 13))


def rotate(p):
    p.arc(-90, 190)
    p.head(8.4, 1.7, 0)


def refill(p):
    p.line((8, 1.5), (8, 7.5))
    p.line((4.6, 5), (8, 8.6), (11.4, 5))
    p.line((2, 9), (2, 14.5), (14, 14.5), (14, 9))


def clear(p):
    """An eraser over a line."""
    p.poly((9.5, 1), (15, 6.5), (8.5, 13), (3, 13), (1, 11), (1, 9.5))
    p.line((5.2, 6), (10.8, 11.6), width=1.4, fill=0)
    p.line((1.5, 15), (14.5, 15), width=2)


def craft_all(p):
    for x in (1, 6.2, 11.4):
        for y in (1, 6.2, 11.4):
            p.rect(x, y, x + 3.6, y + 3.6, 0.6)


def chest(p):
    p.rect(1, 2, 15, 14.5, 2)
    p.line((1, 7), (15, 7), width=1.4, fill=0)
    p.rect(6.4, 5.4, 9.6, 10, 0.4, fill=0)
    p.rect(7.2, 6.2, 8.8, 9.2)


def storage(p):
    for y in (0.8, 6.2, 11.6):
        p.rect(1, y, 15, y + 3.8, 1)
        p.dot(4, y + 1.9, 0.9, fill=0)


def me(p):
    p.line((1.5, 13), (1.5, 3), (4.75, 8), (8, 3), (8, 13), width=1.8)
    p.line((15, 3), (10.8, 3), (10.8, 13), (15, 13), width=1.8)
    p.line((11, 8), (14, 8), width=1.8)


def dense_me(p):
    p.line((1.5, 10), (1.5, 2), (4.75, 6), (8, 2), (8, 10), width=1.8)
    p.line((15, 2), (10.8, 2), (10.8, 10), (15, 10), width=1.8)
    p.line((11, 6), (14, 6), width=1.8)
    p.line((1.5, 14.5), (15, 14.5), width=2.4)


def sort(p):
    for y, x in ((3, 14.5), (8, 10.5), (13, 6.5)):
        p.line((1.6, y), (x, y))


def search(p):
    p.arc(0, 360, radius=4.6, center=(6.6, 6.6))
    p.line((10.2, 10.2), (14.4, 14.4), width=3)


def settings(p):
    for k in range(8):
        a = math.radians(45 * k)
        p.line((8 + 3 * math.cos(a), 8 + 3 * math.sin(a)), (8 + 6.8 * math.cos(a), 8 + 6.8 * math.sin(a)), width=2.6)
    p.dot(8, 8, 5)
    p.dot(8, 8, 2.2, fill=0)


def cross(p):
    p.line((3, 3), (13, 13))
    p.line((13, 3), (3, 13))


def check(p):
    p.line((2, 8.5), (6, 12.5), (14, 3.5))


def arrow_up(p):
    p.line((8, 14.5), (8, 2))
    p.line((2.6, 7.2), (8, 1.8), (13.4, 7.2))


def arrow_down(p):
    p.line((8, 1.5), (8, 14))
    p.line((2.6, 8.8), (8, 14.2), (13.4, 8.8))


def chevron_left(p):
    p.line((10.5, 2), (4.5, 8), (10.5, 14))


def chevron_right(p):
    p.line((5.5, 2), (11.5, 8), (5.5, 14))


def chevron_up(p):
    p.line((2, 10.5), (8, 4.5), (14, 10.5))


def chevron_down(p):
    p.line((2, 5.5), (8, 11.5), (14, 5.5))


def play(p):
    p.poly((3, 1.5), (14.5, 8), (3, 14.5))


def pause(p):
    p.rect(2.5, 1.5, 6.5, 14.5, 0.6)
    p.rect(9.5, 1.5, 13.5, 14.5, 0.6)


def stop(p):
    p.rect(2.5, 2.5, 13.5, 13.5, 1)


def sync(p):
    p.arc(200, 330)
    p.arc(20, 150)
    p.head(13.6, 5.2, 70, 3.4)
    p.head(2.4, 10.8, 250, 3.4)


def filter_(p):
    p.poly((0.8, 1.5), (15.2, 1.5), (9.6, 8), (9.6, 14.5), (6.4, 12.5), (6.4, 8))


def tag(p):
    p.poly((1, 1), (8.5, 1), (15, 7.5), (7.5, 15), (1, 8.5))
    p.dot(4.6, 4.6, 1.5, fill=0)


def encode(p):
    """A written sheet: a page with lines on it."""
    p.rect(2.5, 0.5, 13.5, 15.5, 1)
    for y in (4, 7.5, 11):
        p.line((5, y), (11, y), width=1.4, fill=0)


def grid(p):
    for x in (1.5, 9.5):
        for y in (1.5, 9.5):
            p.rect(x, y, x + 5, y + 5, 0.8)


def list_(p):
    for y in (3, 8, 13):
        p.dot(2.4, y, 1.5)
        p.line((6, y), (14.5, y), width=2.2)


def height(p):
    p.line((8, 3), (8, 13), width=2)
    p.head(8, 3, -90)
    p.head(8, 13, 90)


def power(p):
    p.arc(-55, 235, radius=6.2)
    p.line((8, 0.8), (8, 7.5), width=3)


def eye(p):
    p.line((1, 8), (4.5, 4), (8, 3), (11.5, 4), (15, 8), (11.5, 12), (8, 13), (4.5, 12), (1, 8), width=1.8)
    p.dot(8, 8, 2.8)


def cube(p):
    p.line((8, 1), (14.5, 4.5), (14.5, 11.5), (8, 15), (1.5, 11.5), (1.5, 4.5), (8, 1), width=1.8)
    p.line((1.5, 4.5), (8, 8), (14.5, 4.5), width=1.8)
    p.line((8, 8), (8, 15), width=1.8)


def dust(p):
    for x, y, r in ((8, 3.4, 2.2), (3.4, 8.4, 2), (12.4, 8.8, 2.4), (7.4, 11.8, 2.8), (8.4, 7.2, 1.4)):
        p.poly((x, y - r), (x + r, y), (x, y + r), (x - r, y))


def signal_on(p):
    for x, top in ((2.5, 11), (8, 7), (13.5, 2)):
        p.line((x, 14), (x, top), width=3)


def signal_off(p):
    for x, top in ((2.5, 11), (8, 7), (13.5, 2)):
        p.line((x, 14), (x, top), width=1.2)
    p.line((1.5, 1.5), (14.5, 12), width=1.8)


def info(p):
    p.arc(0, 360, radius=6.8, width=1.8)
    p.dot(8, 4.8, 1.4)
    p.line((8, 7.8), (8, 11.6), width=2.4)


def warning(p):
    p.poly((8, 0.8), (15.6, 14.6), (0.4, 14.6))
    p.line((8, 5.6), (8, 9.4), width=2, fill=0)
    p.dot(8, 12.2, 1.1, fill=0)


def edit(p):
    p.poly((11, 0.8), (15.2, 5), (6, 14.2), (1.8, 10))
    p.poly((1.2, 11.2), (4.8, 14.8), (0.6, 15.4))


def save(p):
    p.poly((1, 1), (11.5, 1), (15, 4.5), (15, 15), (1, 15))
    p.rect(4, 2.5, 10.5, 6, fill=0)
    p.rect(3.5, 8.5, 12.5, 13.5, fill=0)


def star(p):
    pts = []
    for k in range(10):
        a = math.radians(-90 + 36 * k)
        r = 7.6 if k % 2 == 0 else 3.3
        pts.append((8 + r * math.cos(a), 8.4 + r * math.sin(a)))
    p.poly(*pts)


def pin(p):
    p.rect(4.5, 1, 11.5, 3.4, 0.6)
    p.rect(5.8, 3, 10.2, 8)
    p.poly((3, 10), (5, 7.6), (11, 7.6), (13, 10))
    p.line((8, 10), (8, 15), width=1.6)


def sun(p):
    p.dot(8, 8, 3.6)
    for k in range(8):
        a = math.radians(45 * k)
        p.line((8 + 5.6 * math.cos(a), 8 + 5.6 * math.sin(a)), (8 + 7 * math.cos(a), 8 + 7 * math.sin(a)), width=1.8)


def sun_half(p):
    """The sun on the horizon."""
    p.d.pieslice((3.5 * SUPER, 6 * SUPER, 12.5 * SUPER, 15 * SUPER), 180, 360, fill=255)
    for k in range(180, 361, 45):
        a = math.radians(k)
        p.line((8 + 6.2 * math.cos(a), 10.5 + 6.2 * math.sin(a)), (8 + 7.2 * math.cos(a), 10.5 + 7.2 * math.sin(a)), width=1.8)
    p.line((1, 13), (15, 13), width=2)


def moon(p):
    p.dot(8, 8, 6.8)
    p.dot(11.4, 5.4, 5.6, fill=0)


def moon_half(p):
    """The moon on the horizon."""
    p.dot(8, 6.6, 5.6)
    p.dot(10.8, 4.4, 4.6, fill=0)
    p.line((1, 14), (15, 14), width=2)


def cloud(p):
    p.dot(4.6, 10, 3.6)
    p.dot(8.4, 7.4, 4.4)
    p.dot(12, 10.2, 3.4)
    p.rect(4.6, 9, 12, 13.6)


def rain(p):
    p.dot(4.6, 6.6, 3)
    p.dot(8.4, 4.6, 3.8)
    p.dot(11.8, 6.8, 2.8)
    p.rect(4.6, 6, 11.8, 9.6)
    for x in (4, 8, 12):
        p.line((x + 0.6, 11.6), (x - 0.6, 14.8), width=1.6)


def air(p):
    """Lungs: a windpipe splitting into two lobes."""
    p.line((8, 1.6), (8, 7.2))
    p.line((8, 6.6), (5.2, 8.4))
    p.line((8, 6.6), (10.8, 8.4))
    p.d.pieslice((1.2*SUPER, 5.6*SUPER, 7.4*SUPER, 15*SUPER), 0, 360, fill=255)
    p.d.pieslice((8.6*SUPER, 5.6*SUPER, 14.8*SUPER, 15*SUPER), 0, 360, fill=255)
    p.rect(3.2, 6, 7, 12)
    p.rect(9, 6, 12.8, 12)

def heat(p):
    """A flame with an inner cut."""
    p.poly((8, 0.8), (11.2, 5.2), (13, 9), (12.4, 12.2), (10, 14.8), (8, 15.4), (6, 14.8), (3.6, 12.2), (3, 9), (4.4, 6.2), (6.2, 7.4), (6.6, 4.4))
    p.dot(8, 11.6, 2.4, fill=0)
    p.poly((8, 8.6), (9.6, 11), (8, 14), (6.4, 11), fill=0)

def pressure(p):
    """A gauge dial with a needle and tick marks."""
    p.arc(150, 390, radius=6.4)
    for k in (180, 225, 270, 315, 360):
        a = math.radians(k)
        p.line((8 + 4.4*math.cos(a), 9 + 4.4*math.sin(a)), (8 + 5.6*math.cos(a), 9 + 5.6*math.sin(a)), width=1.4)
    p.line((8, 9), (11, 5.4), width=2)
    p.dot(8, 9, 1.5)
    p.line((4, 14.4), (12, 14.4), width=2)

def depth(p):
    """Layered strata with a down arrow."""
    p.line((1.6, 2.2), (14.4, 2.2), width=2)
    p.line((1.6, 6), (7, 6), width=2)
    p.line((1.6, 9.8), (7, 9.8), width=2)
    p.line((1.6, 13.6), (7, 13.6), width=2)
    p.line((11.4, 4), (11.4, 14))
    p.line((8.4, 11), (11.4, 14.2), (14.4, 11))

def supply(p):
    """A filter cartridge: a capped canister with bands."""
    p.rect(4, 1.6, 12, 4, radius=1)
    p.rect(3, 4, 13, 14.6, radius=1.6)
    for y in (7, 9.6, 12.2):
        p.line((3, y), (13, y), width=1.4, fill=0)


def eye_off(p):
    """The eye with a slash through it; the slash has a gap cut out on both sides."""
    eye(p)
    p.line((2.6, 15), (13.4, 1), width=3.8, fill=0)
    p.line((2.8, 14.4), (13.2, 1.6), width=1.8)


def shirt(p):
    """A T-shirt: sleeves, a body and a neck."""
    p.line((5.6, 2), (1.2, 5.2), (3.4, 8.2), (5.2, 6.9), (5.2, 14), (10.8, 14), (10.8, 6.9), (12.6, 8.2),
           (14.8, 5.2), (10.4, 2), width=1.8)
    p.line((5.6, 2), (8, 4.2), (10.4, 2), width=1.8)


def helmet(p):
    """A knight's helmet from the front: a dome, a visor slit and a nose guard."""
    p.arc(180, 360, radius=6, width=1.8, center=(8, 8.6))
    p.line((2, 8.6), (2, 14), (14, 14), (14, 8.6), width=1.8)
    p.line((4.4, 9.4), (11.6, 9.4), width=1.8)
    p.line((8, 9.4), (8, 14), width=1.8)


def ring(p):
    """A band with a stone on top."""
    p.arc(0, 360, radius=4.6, width=1.9, center=(8, 10.2))
    p.poly((8, 0.8), (10.8, 3.6), (8, 6.4), (5.2, 3.6))


def necklace(p):
    """A chain with a pendant."""
    p.arc(22, 158, radius=7.4, width=1.8, center=(8, 2.6))
    p.poly((8, 10.6), (10.4, 12.8), (8, 15.2), (5.6, 12.8))


def backpack(p):
    """A pack with a handle and a pocket."""
    p.rect(3, 3.4, 13, 15.2, 3)
    p.rect(4.9, 5.3, 11.1, 13.3, 1.4, fill=0)
    p.arc(180, 360, radius=2.4, width=1.8, center=(8, 3.4))
    p.line((5.8, 10.6), (10.2, 10.6), width=1.8)


def belt(p):
    """A strap with a buckle."""
    p.rect(0.4, 5.4, 15.6, 10.6, 1)
    p.rect(2.2, 7.2, 13.8, 8.8, 0.5, fill=0)
    p.rect(5.2, 3.6, 10.8, 12.4, 1.6)
    p.rect(6.9, 5.3, 9.1, 10.7, 0.5, fill=0)


def bracelet(p):
    """A thick band with a bead."""
    p.arc(0, 360, radius=5.2, width=2.6, center=(8, 8))
    p.dot(8, 2.8, 1.9)


def charm(p):
    """A four leaf clover."""
    for x, y in ((8, 4.2), (8, 11.8), (4.2, 8), (11.8, 8)):
        p.dot(x, y, 3.1)
    p.dot(8, 8, 2.4)


def cape(p):
    """A cloak from the shoulders, with a wavy hem and a clasp."""
    p.line((4.2, 2), (11.8, 2), (14.2, 14), (11.5, 12.6), (8.8, 14), (6, 12.6), (3.4, 14), (1.8, 14), (4.2, 2), width=1.8)
    p.dot(8, 3.8, 1.3)


def accessory(p):
    """A cut gem, for a slot with no icon of its own."""
    p.line((8, 1.4), (14.4, 6), (8, 14.6), (1.6, 6), (8, 1.4), width=1.8)
    p.line((1.6, 6), (14.4, 6), width=1.8)


def leggings(p):
    """Trousers: a waistband and two legs."""
    p.line((3, 1.6), (13, 1.6), (14, 14.4), (9.6, 14.4), (8, 7), (6.4, 14.4), (2, 14.4), (3, 1.6), width=1.8)
    p.line((3.2, 4.4), (12.8, 4.4), width=1.8)


def boots(p):
    """A pair of boots from the front, toes turned out."""
    p.line((2.6, 4.4), (6.6, 4.4), (6.6, 14.2), (1, 14.2), (1, 11), (2.6, 9.8), (2.6, 4.4), width=1.8)
    p.line((13.4, 4.4), (9.4, 4.4), (9.4, 14.2), (15, 14.2), (15, 11), (13.4, 9.8), (13.4, 4.4), width=1.8)


def battery(p):
    """A cell standing up: a terminal on top and two bars of charge."""
    p.rect(3.2, 2.6, 12.8, 15.6, 2)
    p.rect(5, 4.4, 11, 13.8, 0.8, fill=0)
    p.rect(5.8, 0.4, 10.2, 3.2, 0.8)
    p.rect(6.3, 6.2, 9.7, 8.4, 0.4)
    p.rect(6.3, 9.7, 9.7, 11.9, 0.4)


# The atlas, in cell order: names are part of the API, so append new ones and never reorder.
def graph(p):
    p.line((3, 8), (12.8, 2.9), width=1.8)
    p.line((3, 8), (12.8, 13.1), width=1.8)
    p.dot(3.1, 8, 3.1)
    p.dot(12.9, 3.1, 3.1)
    p.dot(12.9, 12.9, 3.1)


def team(p):
    p.dot(11.6, 4.6, 2.6)
    p.rect(8.4, 8.4, 16, 14.2, radius=3)
    p.dot(5.6, 4.4, 4.4, fill=0)
    p.dot(5.6, 4.4, 3.4)
    p.rect(0, 8, 11.6, 16, radius=4, fill=0)
    p.rect(0, 9, 10.8, 15.4, radius=3.6)
    p.rect(0, 12.6, 10.8, 15.4)


def palette(p):
    p.dot(8, 8, 8)
    p.dot(12.4, 12.6, 2.6, fill=0)
    p.poly((11.4, 14.6), (16, 10.2), (16, 16), (11.4, 16), fill=0)
    for x, y in ((3.9, 8.6), (5.9, 4.3), (10.3, 3.9), (12.9, 7.4)):
        p.dot(x, y, 1.5, fill=0)


def gift(p):
    p.arc(150, 390, radius=2.1, width=1.7, center=(5.4, 3))
    p.arc(150, 390, radius=2.1, width=1.7, center=(10.6, 3))
    p.rect(0.4, 4.4, 15.6, 8, radius=0.8)
    p.rect(1.6, 9, 14.4, 16, radius=0.8)
    p.rect(7.2, 4.4, 8.8, 16, fill=0)


def hud(p):
    p.rect(0, 1, 16, 15, radius=1.6)
    p.rect(1.9, 2.9, 14.1, 13.1, fill=0)
    p.rect(8, 4.4, 12.6, 6.1)
    p.rect(8, 7.2, 12.6, 8.9)


def expand(p):
    for a, b, c in (((0, 5.4), (0, 0), (5.4, 0)), ((10.6, 0), (16, 0), (16, 5.4)),
                    ((16, 10.6), (16, 16), (10.6, 16)), ((5.4, 16), (0, 16), (0, 10.6))):
        q = [(min(max(x, 1.3), 14.7), min(max(y, 1.3), 14.7)) for x, y in (a, b, c)]
        p.line(*q)
        p.dot(*q[1], STROKE / 2)


def undo(p):
    p.line((3, 5.2), (10, 5.2), width=2.4)
    p.arc(-90, 90, radius=4.4, width=2.4, center=(10, 9.6))
    p.line((10, 14), (4.6, 14), width=2.4)
    p.poly((0, 5.2), (5.4, 0.4), (5.4, 10))


def redo(p):
    p.line((13, 5.2), (6, 5.2), width=2.4)
    p.arc(90, 270, radius=4.4, width=2.4, center=(6, 9.6))
    p.line((6, 14), (11.4, 14), width=2.4)
    p.poly((16, 5.2), (10.6, 0.4), (10.6, 10))


def picture(p):
    p.rect(0, 1.4, 16, 14.6, radius=1.6)
    p.rect(1.9, 3.3, 14.1, 12.7, fill=0)
    p.dot(5, 6.2, 1.5)
    p.poly((2.6, 12.1), (6.2, 8.4), (8, 10.2), (11, 6.4), (13.5, 9.6), (13.5, 12.1))


def paste(p):
    p.rect(1.6, 1.6, 14.4, 16, radius=1.6)
    p.rect(3.5, 3.6, 12.5, 14.1, fill=0)
    p.rect(4.6, 0, 11.4, 4.8, radius=1)
    p.rect(5.2, 6.8, 10.8, 8.4)
    p.rect(5.2, 10, 10.8, 11.6)


def _chain(p):
    """Two links along the rising diagonal."""
    for cx, cy in ((5, 11), (11, 5)):
        a = math.radians(-45)
        pts = []
        for i in range(49):
            t = 2 * math.pi * i / 48
            x, y = 4.2 * math.copysign(abs(math.cos(t)) ** 0.7, math.cos(t)), 2.7 * math.copysign(abs(math.sin(t)) ** 0.7, math.sin(t))
            pts.append((cx + x * math.cos(a) - y * math.sin(a), cy + x * math.sin(a) + y * math.cos(a)))
        p.line(*pts, width=2)


def link(p):
    _chain(p)


def unlink(p):
    _chain(p)
    p.line((1.2, 1.2), (14.8, 14.8), width=5, fill=0)
    p.line((1.4, 1.4), (14.6, 14.6), width=2.2)


def book(p):
    p.poly((0, 2.2), (4.6, 1.6), (7.3, 3), (7.3, 14.8), (4.6, 13.4), (0, 14))
    p.poly((16, 2.2), (11.4, 1.6), (8.7, 3), (8.7, 14.8), (11.4, 13.4), (16, 14))
    for y in (5.2, 8.2):
        p.line((2, y), (5.2, y + 0.3), width=1.2, fill=0)
        p.line((14, y), (10.8, y + 0.3), width=1.2, fill=0)


def trophy(p):
    p.arc(60, 300, radius=2.6, width=1.7, center=(3.7, 4.8))
    p.arc(-120, 120, radius=2.6, width=1.7, center=(12.3, 4.8))
    p.rect(3.4, 0, 12.6, 5.4)
    p.dot(8, 5.4, 4.6)
    p.rect(6.9, 9, 9.1, 13.4)
    p.rect(3.6, 13, 12.4, 16, radius=0.8)


def question(p):
    p.arc(180, 405, radius=4, width=2.8, center=(8, 5.4))
    p.line((10.8, 8.2), (8, 10.6), width=2.8)
    p.dot(8, 14.4, 1.6)


def flag(p):
    p.line((2.6, 1.2), (2.6, 14.8), width=2.2)
    p.poly((3, 1), (14.6, 1), (11.6, 5), (14.6, 9), (3, 9))


def select(p):
    for a in (0.9, 6.2, 11.5):
        for k in (1, 15):
            p.rect(a, k - 0.95, a + 3.6, k + 0.95)
            p.rect(k - 0.95, a, k + 0.95, a + 3.6)


def move(p):
    p.line((8, 3), (8, 13), width=2)
    p.line((3, 8), (13, 8), width=2)
    for x, y, a in ((8, 2.6, -90), (8, 13.4, 90), (2.6, 8, 180), (13.4, 8, 0)):
        p.head(x, y, a, size=2.9)


def resize(p):
    p.line((4, 12), (12, 4), width=2.3)
    p.poly((8.6, 0.6), (15.4, 0.6), (15.4, 7.4))
    p.poly((7.4, 15.4), (0.6, 15.4), (0.6, 8.6))


def shapes(p):
    p.poly((8, 0), (12.2, 7), (3.8, 7))
    p.dot(3.8, 12.2, 3.7)
    p.rect(9, 8.8, 15.8, 15.6, radius=0.7)


def to_front(p):
    p.rect(0, 0, 8.6, 8.6, radius=1)
    p.rect(1.7, 1.7, 6.9, 6.9, fill=0)
    p.rect(7.4, 7.4, 16, 16, radius=1)
    p.rect(7.4, 7.4, 16, 16, radius=1)
    p.rect(3.8, 3.8, 13.4, 13.4, radius=1.2, fill=0)
    p.rect(4.9, 4.9, 12.3, 12.3, radius=1)


def to_back(p):
    p.rect(3.6, 3.6, 12.4, 12.4, radius=1)
    p.rect(5.4, 5.4, 10.6, 10.6, fill=0)
    p.rect(0, 0, 8, 8, radius=1.2, fill=0)
    p.rect(8, 8, 16, 16, radius=1.2, fill=0)
    p.rect(0, 0, 6.8, 6.8, radius=1)
    p.rect(9.2, 9.2, 16, 16, radius=1)


def person(p):
    p.dot(8, 4.2, 4.2)
    p.rect(1, 9.4, 15, 20, radius=5)


def anvil(p):
    p.rect(4.4, 1.6, 16, 6.2, radius=0.6)
    p.poly((0, 2.4), (5, 2.4), (5, 6.6))
    p.poly((5.4, 6), (15, 6), (12.4, 9), (12.4, 11.4), (7, 11.4), (7, 9))
    p.rect(3.6, 11.2, 15.6, 14.8, radius=0.6)


def person_add(p):
    p.dot(6, 4.2, 3.8)
    p.rect(0, 9, 12, 20, radius=4.4)
    p.line((13, 3), (13, 9), width=1.9)
    p.line((10, 6), (15.6, 6), width=1.9)


def leave(p):
    p.line((8.4, 1.2), (1.2, 1.2), (1.2, 14.8), (8.4, 14.8), width=2.2)
    p.dot(1.2, 1.2, 1.1)
    p.dot(1.2, 14.8, 1.1)
    p.line((5.6, 8), (12, 8), width=2.2)
    p.poly((16, 8), (10.8, 3.6), (10.8, 12.4))


def crown(p):
    p.poly((0.8, 4.2), (4.6, 7.6), (8, 1.8), (11.4, 7.6), (15.2, 4.2), (13.8, 11.6), (2.2, 11.6))
    for x, y in ((1.2, 3.8), (8, 1.8), (14.8, 3.8)):
        p.dot(x, y, 1.2)
    p.rect(2.2, 12.8, 13.8, 15, radius=0.6)


def folder(p):
    p.rect(0, 1.6, 7.6, 7, radius=1.4)
    p.rect(0, 3.8, 16, 14.6, radius=1.4)
    p.rect(1.8, 6, 14.2, 7.1, fill=0)


def globe(p):
    p.arc(0, 360, radius=7, width=1.7)
    for sign in (1, -1):
        p.line(*[(8 + sign * 3.1 * math.cos(math.radians(t)), 8 + 7 * math.sin(math.radians(t))) for t in range(-90, 91, 6)], width=1.4)
    p.line((1.4, 5.6), (14.6, 5.6), width=1.4)
    p.line((1.4, 10.4), (14.6, 10.4), width=1.4)


def bell(p):
    p.dot(8, 1.4, 1.4)
    p.dot(8, 6.2, 4.8)
    p.rect(3.2, 6, 12.8, 11)
    p.poly((3.2, 9), (12.8, 9), (15.4, 12.8), (0.6, 12.8))
    p.rect(5.8, 13.6, 10.2, 14.4)
    p.dot(8, 14, 2)
    p.rect(5, 11, 11, 12.8)


def _speaker(p):
    p.rect(0, 5.2, 4, 10.8, radius=0.6)
    p.poly((2.8, 5.4), (8, 1), (8, 15), (2.8, 10.6))


def sound_on(p):
    _speaker(p)
    p.arc(-45, 45, radius=3.6, width=1.7, center=(8.4, 8))
    p.arc(-48, 48, radius=6.7, width=1.7, center=(8.4, 8))


def sound_off(p):
    _speaker(p)
    p.line((10.8, 5.8), (15.1, 10.2), width=1.9)
    p.line((15.1, 5.8), (10.8, 10.2), width=1.9)


def open_external(p):
    p.line((7, 2.8), (1.3, 2.8), (1.3, 14.7), (13.2, 14.7), (13.2, 9), width=2)
    p.dot(1.3, 2.8, 1)
    p.dot(1.3, 14.7, 1)
    p.dot(13.2, 14.7, 1)
    p.line((6.6, 9.4), (13, 3), width=2.2)
    p.poly((9, 0), (16, 0), (16, 7))


def history(p):
    p.arc(-150, 150, radius=6.4, width=2)
    p.head(2.2, 4.4, 130, size=3.2)
    p.line((8, 4.6), (8, 8.4), (10.8, 10), width=1.8)


def home(p):
    p.line((1.2, 8), (8, 1.4), (14.8, 8), width=2.2)
    p.poly((3, 8.4), (8, 3.8), (13, 8.4), (13, 15.6), (3, 15.6))
    p.rect(6.5, 10.4, 9.5, 15.7, fill=0)


def key(p):
    p.dot(4.6, 11.4, 4.6)
    p.dot(4.2, 11.8, 1.7, fill=0)
    p.line((7, 9), (14.6, 1.4), width=2.3)
    p.line((11, 5), (13.6, 7.6), width=2.1)
    p.line((13.8, 2.2), (15, 3.4), width=2.1)


ICONS = [
    ("action_all_off", all_off), ("action_copy", copy), ("action_reset", reset),
    ("dist_first_to_last", first_to_last), ("dist_last_to_first", last_to_first), ("dist_random", random),
    ("dist_round_robin", round_robin), ("energy", energy), ("filter_blacklist", blacklist),
    ("filter_whitelist", whitelist), ("fluid", fluid), ("gas", gas), ("items", items), ("mode_blocked", blocked),
    ("mode_export", export), ("mode_import", import_), ("mode_off", off), ("mode_open", open_),
    ("priority_down", priority_down), ("priority_up", priority_up), ("redstone", redstone), ("ticks", ticks),
    ("upgrade_capacity", capacity), ("upgrade_speed", speed), ("arrow_left", arrow_left),
    ("arrow_right", arrow_right), ("menu", menu), ("plus", plus), ("minus", minus), ("trash", trash),
    ("lock", lock), ("unlock", unlock),
    ("balance", balance), ("mirror", mirror), ("rotate", rotate), ("refill", refill), ("clear", clear),
    ("craft_all", craft_all), ("chest", chest), ("storage", storage), ("me", me), ("dense_me", dense_me),
    ("sort", sort), ("search", search), ("settings", settings), ("cross", cross), ("check", check),
    ("arrow_up", arrow_up), ("arrow_down", arrow_down), ("chevron_left", chevron_left),
    ("chevron_right", chevron_right), ("chevron_up", chevron_up), ("chevron_down", chevron_down),
    ("play", play), ("pause", pause), ("stop", stop), ("sync", sync), ("filter", filter_), ("tag", tag),
    ("encode", encode), ("grid", grid), ("list", list_), ("height", height), ("power", power),
    ("eye", eye), ("cube", cube), ("dust", dust), ("signal_on", signal_on), ("signal_off", signal_off),
    ("info", info), ("warning", warning), ("edit", edit), ("save", save), ("star", star), ("pin", pin),
    ("sun", sun), ("sun_half", sun_half), ("moon", moon), ("moon_half", moon_half), ("cloud", cloud),
    ("rain", rain),
    ("air", air), ("heat", heat), ("pressure", pressure), ("depth", depth), ("supply", supply),
    ("eye_off", eye_off),
    ("shirt", shirt),
    ("helmet", helmet),
    ("ring", ring),
    ("necklace", necklace),
    ("backpack", backpack),
    ("belt", belt),
    ("bracelet", bracelet),
    ("charm", charm),
    ("cape", cape),
    ("accessory", accessory),
    ("leggings", leggings),
    ("boots", boots),
    ("battery", battery),
    ("graph", graph),
    ("team", team),
    ("palette", palette),
    ("gift", gift),
    ("hud", hud),
    ("expand", expand),
    ("undo", undo),
    ("redo", redo),
    ("image", picture),
    ("paste", paste),
    ("link", link),
    ("unlink", unlink),
    ("book", book),
    ("trophy", trophy),
    ("question", question),
    ("flag", flag),
    ("select", select),
    ("move", move),
    ("resize", resize),
    ("shapes", shapes),
    ("to_front", to_front),
    ("to_back", to_back),
    ("person", person),
    ("person_add", person_add),
    ("leave", leave),
    ("crown", crown),
    ("folder", folder),
    ("globe", globe),
    ("bell", bell),
    ("sound_on", sound_on),
    ("sound_off", sound_off),
    ("open_external", open_external),
    ("history", history),
    ("home", home),
    ("key", key),
    ("anvil", anvil),
]

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "common/src/main/java/com/itmecasey/barelycore/api/gui/Glyph.java"
BEGIN = "    // BEGIN GENERATED by scripts/make_glyphs.py\n"
END = "    // END GENERATED\n"


def write_java():
    names = [name for name, _ in ICONS]
    constants = "".join(f'    public static final Glyph {n.upper()} = core("{n}");\n' for n in names)
    listed = ",\n            ".join(", ".join(f'"{n}"' for n in names[i:i + 6]) for i in range(0, len(names), 6))
    block = (BEGIN + constants + "\n    /** The names in the atlas, in cell order. */\n"
             f"    public static final java.util.List<String> ATLAS = java.util.List.of(\n            {listed});\n" + END)
    text = JAVA.read_text(encoding="utf-8")
    start, end = text.index(BEGIN), text.index(END) + len(END)
    JAVA.write_text(text[:start] + block + text[end:], encoding="utf-8", newline="\n")


def write_sheet(cells):
    """A labeled picture of every glyph, and the page that shows it, so nobody has to guess what exists."""
    width, row_height, columns = 150, 56, 6
    rows = (len(ICONS) + columns - 1) // columns
    sheet = Image.new("RGB", (columns * width, rows * row_height), (48, 48, 52))
    draw = ImageDraw.Draw(sheet)
    for i, ((name, _), cell) in enumerate(zip(ICONS, cells)):
        x, y = i % columns * width, i // columns * row_height
        sheet.paste((255, 255, 255), (x + (width - CELL) // 2, y + 6), cell)
        draw.text((x + width // 2, y + 42), name.upper(), fill=(200, 200, 205), anchor="ma")
    sheet.save(ROOT / "docs/glyphs.png")
    table = "".join(f"| `Glyph.{name.upper()}` | {i} |\n" for i, (name, _) in enumerate(ICONS))
    (ROOT / "docs/GLYPHS.md").write_text(
        "# Glyphs\n\nGenerated by `scripts/make_glyphs.py`. **Use these before drawing a new icon.** If one is missing "
        "and another mod could use it, add it to that script and run it; only an icon that means something in one mod "
        "alone belongs in that mod, at `assets/<modid>/textures/gui/glyph/<name>.png` with `new Glyph(modid, name)`.\n\n"
        "```java\ncanvas.glyphIn(Glyph.ROTATE, x, y, 12, 12, color);\nGlyphButton.plain(x, y, 12, Glyph.SORT, "
        "() -> false, this::sort, name);\nGlyph byName = Glyph.named(\"sort\");\n```\n\n![Every glyph](glyphs.png)\n\n"
        "A resource pack changes one icon with a square picture at `assets/barelycore/textures/gui/glyph/<name>.png`, or many with its "
        "own copy of `assets/barelycore/textures/gui/glyphs.png`; icons its copy does not have keep Core's look. Draw them white: the "
        "theme colors them.\n\n"
        "| Constant | Cell |\n| --- | --- |\n" + table, encoding="utf-8", newline="\n")


def main():
    rows = (len(ICONS) + COLUMNS - 1) // COLUMNS
    alpha = Image.new("L", (COLUMNS * CELL, rows * CELL), 0)
    cells = []
    for i, (_, icon) in enumerate(ICONS):
        pen = Pen()
        icon(pen)
        cell = pen.image.resize((CELL, CELL), Image.BOX)
        cells.append(cell)
        alpha.paste(cell, (i % COLUMNS * CELL, i // COLUMNS * CELL))
    atlas = Image.new("RGBA", alpha.size, (255, 255, 255, 0))
    atlas.putalpha(alpha)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(OUT)
    # Drawn for icons that a resource pack's older copy of the atlas does not have.
    atlas.save(FALLBACK)
    # Linear filtering keeps the edges smooth when the cell is drawn smaller than 32 screen pixels.
    Path(f"{OUT}.mcmeta").write_text('{\n  "texture": {\n    "blur": true\n  }\n}\n', encoding="utf-8", newline="\n")
    Path(f"{FALLBACK}.mcmeta").write_text('{\n  "texture": {\n    "blur": true\n  }\n}\n', encoding="utf-8", newline="\n")
    write_java()
    write_sheet(cells)
    print(f"{len(ICONS)} icons, {atlas.width}x{atlas.height}")


if __name__ == "__main__":
    main()
