"""Draws the built-in GUI themes: python scripts/make_themes.py [theme ...]

Writes assets/barelycore/themes/<id>.json and the textures it names under textures/gui/theme/<id>/. Every texture is made
here from code, one pixel per GUI pixel. The file format is in docs/THEMES.md.
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/barelycore"
KEYS = "panel border button slot slot_border text text_muted hover accent track".split()


def rgb(value, alpha=255):
    if isinstance(value, tuple):
        return value
    h = value.lstrip("#")
    if len(h) == 8:
        return tuple(int(h[i:i + 2], 16) for i in (2, 4, 6)) + (int(h[:2], 16),)
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    t = max(0, min(1, t))
    return tuple(round(x + (y - x) * t) for x, y in zip(rgb(a), rgb(b)))


class Pic:
    def __init__(self, w, h, color=(0, 0, 0, 0)):
        self.w, self.h, self.im = w, h, Image.new("RGBA", (w, h), rgb(color))

    def fill(self, x, y, w, h, c):
        c = rgb(c)
        for j in range(max(0, y), min(self.h, y + h)):
            for i in range(max(0, x), min(self.w, x + w)):
                self.im.putpixel((i, j), c)

    def px(self, x, y, c):
        self.fill(x, y, 1, 1, c)

    def box(self, x, y, w, h, c):
        self.fill(x, y, w, 1, c), self.fill(x, y + h - 1, w, 1, c), self.fill(x, y, 1, h, c), self.fill(x + w - 1, y, 1, h, c)

    def edge(self, c, inset=0):
        self.box(inset, inset, self.w - 2 * inset, self.h - 2 * inset, c)

    def bevel(self, light, dark, inset=0):
        i, w, h = inset, self.w, self.h
        self.fill(i, i, w - 2 * i - 1, 1, light), self.fill(i, i, 1, h - 2 * i - 1, light)
        self.fill(i + 1, h - 1 - i, w - 2 * i - 1, 1, dark), self.fill(w - 1 - i, i + 1, 1, h - 2 * i - 1, dark)

    def noise(self, r, amount, grain=1):
        for j in range(0, self.h, grain):
            for i in range(0, self.w, grain):
                d = r.randint(-amount, amount)
                for y in range(j, min(self.h, j + grain)):
                    for x in range(i, min(self.w, i + grain)):
                        p = self.im.getpixel((x, y))
                        self.im.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in p[:3]) + (p[3],))

    def corners(self, c=(0, 0, 0, 0)):
        for x in (0, self.w - 1):
            for y in (0, self.h - 1):
                self.im.putpixel((x, y), rgb(c))


class Theme:
    def __init__(self, id, name, base, colors, **extra):
        self.id, self.name, self.base, self.extra = id, name, base, extra
        self.c = dict(zip(KEYS, colors.split()))
        self.r = random.Random(id)
        self.parts, self.effects, self.pics = {}, [], {}

    def tex(self, name, pic):
        self.pics[name] = pic
        return f"barelycore:textures/gui/theme/{self.id}/{name}.png"

    def part(self, name, pic, border=0, fill="tile"):
        self.parts[name] = {"texture": self.tex(name, pic), "border": border, "fill": fill}

    def effect(self, type, pic=None, name=None, **keys):
        entry = {"type": type}
        if pic is not None:
            entry["texture"] = self.tex(name, pic)
        self.effects.append({**entry, **keys})

    def solid(self, key):
        return rgb("#FF" + self.c[key][-6:])

    # ------------------------------------------------ the usual shapes, from the theme's own colors
    def controls(self, slot=None, button=None, field=None, round_radio=True):
        s = self.solid
        button = button or self.flat_button
        for state in ("", "_hovered", "_selected"):
            self.part("button" + state, button(16, 16, state[1:]), 4)
        self.part("slot", slot() if slot else self.flat_slot())
        self.part("field", field(16, 16) if field else self.flat_field(16, 16), 2)
        pop = Pic(16, 16, s("button")); pop.edge(s("accent")); self.part("popup", pop, 2)
        self.scroll(), self.marks(button, round_radio), self.bars()

    def flat_button(self, w, h, state):
        p = Pic(w, h, self.solid("button"))
        if state == "hovered":
            p = Pic(w, h, mix(self.solid("button"), self.solid("text"), .16))
        p.edge(self.solid("accent" if state == "selected" else "border"))
        return p

    def flat_slot(self):
        p = Pic(18, 18, self.c["slot"]); p.edge(self.solid("slot_border")); return p

    def flat_field(self, w, h):
        p = Pic(w, h, self.c["slot"]); p.edge(self.solid("slot_border")); return p

    def scroll(self, track=None, thumb=None):
        s = self.solid
        p = Pic(4, 12, track or s("track")); self.part("scroll_track", p, [0, 2, 0, 2])
        for name, c in (("scroll_thumb", thumb or s("text_muted")), ("scroll_thumb_selected", s("accent"))):
            p = Pic(4, 12, c); p.bevel(mix(c, "#ffffff", .35), mix(c, "#000000", .35)); self.part(name, p, 2)

    def marks(self, button, round_radio=True):
        s = self.solid
        box = button(12, 12, ""); self.part("checkbox", box, 4)
        mark = Pic(12, 12)
        for x, y in ((3, 6), (4, 7), (5, 8), (6, 7), (7, 6), (8, 5), (9, 4), (3, 5), (4, 6), (5, 7), (6, 6), (7, 5), (8, 4), (9, 3)):
            mark.px(x, y, s("accent"))
        self.part("check", mark)
        for state in ("", "_hovered"):
            p = Pic(12, 12)
            for y in range(12):
                for x in range(12):
                    d = math.hypot(x - 5.5, y - 5.5) if round_radio else (abs(x - 5.5) + abs(y - 5.5)) * .87
                    if d <= 5.9:
                        c = s("border") if d > 4.7 else s("button")
                        p.px(x, y, mix(c, s("text"), .3) if state and d > 4.7 else c)
            self.part("radio" + state, p)
        dot = Pic(12, 12)
        for y in range(12):
            for x in range(12):
                if (math.hypot(x - 5.5, y - 5.5) if round_radio else (abs(x - 5.5) + abs(y - 5.5)) * .87) <= 2.9:
                    dot.px(x, y, s("accent"))
        self.part("radio_dot", dot)
        for name, c in (("knob", s("accent")), ("knob_off", s("text_muted"))):
            p = Pic(8, 8, c); p.bevel(mix(c, "#ffffff", .4), mix(c, "#000000", .4)); self.part(name, p)

    def bars(self, track=None, fill=None):
        self.part("bar", track or Pic(8, 8, self.solid("track")))
        self.part("bar_fill", fill or Pic(8, 8, self.solid("accent")))

    def save(self):
        folder = ASSETS / "textures/gui/theme" / self.id
        folder.mkdir(parents=True, exist_ok=True)
        for old in folder.glob("*.png"):
            if old.stem not in self.pics: old.unlink()
        for name, pic in self.pics.items():
            pic.im.save(folder / f"{name}.png", optimize=True)
        data = {"id": self.id, "name": self.name, "base": self.base, "colors": self.c, "sprites": self.parts}
        if self.effects: data["effects"] = self.effects
        (ASSETS / "themes").mkdir(exist_ok=True)
        text = json.dumps({**data, **self.extra}, indent=2)
        (ASSETS / "themes" / f"{self.id}.json").write_text(text + "\n", encoding="utf-8", newline="\n")


def beveled(light, dark, line, face=None):
    def make(theme):
        def button(w, h, state):
            c = rgb(face or theme.solid("button"))
            if state == "hovered": c = mix(c, theme.solid("text"), .16)
            p = Pic(w, h, c); p.edge(line); p.bevel(light, dark, 1)
            if state == "selected": p.edge(theme.solid("accent"))
            return p
        return button
    return make


# ---------------------------------------------------------------------------------------------- the themes
def blueprint():
    t = Theme("blueprint", "Blueprint", "dark",
              "#1F4E8C #6E9BD1 #2A5D9F #1A4279 #8FB6E3 #F3F8FF #BBD3F0 #30FFFFFF #FFD75E #3A6BAA", intro="draw")
    p = Pic(46, 46, t.c["panel"])
    for i in range(3, 43):
        k = i - 3
        if k % 4 == 1:
            for j in range(3, 43):
                strong = k % 20 == 1
                p.px(i, j, mix(t.c["panel"], "#ffffff", .10 if strong else .035))
    for j in range(3, 43):
        k = j - 3
        if k % 4 == 1: p.fill(3, j, 40, 1, mix(t.c["panel"], "#ffffff", .10 if k % 20 == 1 else .035))
    p.edge(t.solid("text")); p.edge(t.solid("border"), 2)
    t.part("panel", p, 3)

    def slot():
        q = Pic(18, 18, t.c["slot"])
        for i in range(18):
            c = t.solid("slot_border") if i % 3 == 0 else t.solid("panel")
            for a, b in ((i, 0), (i, 17), (0, i), (17, i)): q.px(a, b, c)
        for a in (0, 1, 16, 17):
            for b in (0, 17): q.px(a, b, t.solid("text")), q.px(b, a, t.solid("text"))
        return q
    t.controls(slot)
    fill = Pic(6, 6, mix(t.c["panel"], t.c["accent"], .35))
    for y in range(6):
        for x in range(6):
            if (x + y) % 3: fill.px(x, y, t.solid("accent"))
    t.bars(fill=fill)
    return t


def copper_age():
    t = Theme("copper_age", "Copper Age", "dark",
              "#94513A #6B3828 #A8644A #4A281E #2B1510 #FFF6EC #FFE0CC #30FFFFFF #8CF0CC #6E3B2B")
    p = Pic(80, 80, t.c["panel"])
    for y in range(80):
        for x in range(80):
            s = math.sin((x - 8) * 2 * math.pi / 64 + math.sin((y - 8) * 2 * math.pi / 64)) * 6
            p.px(x, y, tuple(max(0, min(255, int(v + s + t.r.randint(-3, 3)))) for v in rgb(t.c["panel"])[:3]) + (255,))
    p.bevel("#f0b08a", "#5a2f20"); p.bevel("#d98c66", "#7c4330", 1)
    for a in (4, 73):
        for b in (4, 73): p.fill(a, b, 3, 3, "#6b3828"), p.fill(a, b, 2, 2, "#f0b590")
    t.part("panel", p, 8)

    def patina(w, h, cx, cy, reach):
        q = Pic(w, h)
        for y in range(h):
            for x in range(w):
                n = math.sin(x * .31 + y * .17) * 5 + math.sin(x * .09 - y * .23) * 6 + t.r.uniform(-7, 7)
                a = (reach + n - math.hypot(x - cx, y - cy)) / 9
                if a > .3: q.px(x, y, mix("#5a8f74", "#3f8472", a)[:3] + (200 if a > .8 else 120,))
        return q
    for name, args, at in (("patina_bottom", (84, 84, 84, 84, 74), "bottom_right"), ("patina_top", (34, 34, 34, 0, 24), "top_right"),
                           ("patina_left", (46, 46, 0, 46, 38), "bottom_left")):
        t.effect("decal", patina(*args), name, anchor=at, min_width=60 if name == "patina_left" else 130)
    # The rest of the plate turns over two weeks of use.
    q = Pic(96, 96)
    for y in range(96):
        for x in range(96):
            a, b = x * 2 * math.pi / 96, y * 2 * math.pi / 96
            n = math.sin(a * 2 + math.sin(b * 3)) + math.sin(b * 2 + math.sin(a)) + t.r.uniform(-.5, .5)
            if n > .75: q.px(x, y, rgb("#3f8472", 170 if n > 1.1 else 100))
    t.effect("glow", q, "patina_age", source="age", min=0, max=.85, fill="tile")
    t.controls(lambda: (lambda s: (s.bevel("#2b1510", "#d08c68"), s)[1])(Pic(18, 18, t.c["slot"])),
               beveled("#e2a07c", "#6d3826", "#4a2419")(t))
    return t


def deep_dark():
    t = Theme("deep_dark", "Deep Dark", "dark",
              "#0B1E26 #1C6670 #12323C #050D12 #114049 #DDFBFA #86B9BE #2229DFEB #29DFEB #15333C", intro="warm")
    p, glow = Pic(152, 152, t.c["panel"]), Pic(152, 152)
    p.noise(t.r, 3)
    for n in range(44):
        side = n % 4
        x, y = [(t.r.randrange(152), 0), (t.r.randrange(152), 151), (0, t.r.randrange(152)), (151, t.r.randrange(152))][side]
        dx, dy = [(0, 1), (0, -1), (1, 0), (-1, 0)][side]
        for s in range(t.r.randint(8, 24) if side else 5):
            if not (0 <= x < 152 and 0 <= y < 152): break
            p.px(x, y, "#0d4a55" if s > 5 else "#11707a")
            glow.px(x, y, rgb("#29dfeb", 90))
            if t.r.random() < .1: p.px(x, y, "#2fb7b4"), glow.px(x, y, "#b8fffa")
            if t.r.random() < .5: x, y = x + dx, y + dy
            else:
                k = t.r.choice((-1, 1)); x += k * (dy != 0); y += k * (dx != 0)
    for i in range(152):
        for k in range(t.r.choice((1, 2, 2, 3))): p.px(i, k, "#0f5b66" if k else "#17a0a3"), p.px(i, 151 - k, "#0f5b66")
    t.part("panel", p, 28)
    t.effect("glow", glow, "veins", border=28, period=3600, min=.05, max=.9)
    t.effect("rings", colors=["#E029DFEB", "#A01FA9B5", "#60137A85"])

    def slot():
        q = Pic(18, 18); q.fill(1, 1, 16, 16, t.c["slot"])
        for a in (1, 16):
            for b in (1, 16): q.px(a, b, t.solid("border"))
        q.fill(1, 17, 16, 1, t.solid("slot_border")); return q
    t.controls(slot)
    return t


def spellbook():
    t = Theme("spellbook", "Spellbook", "light",
              "#EBD9AE #8A6236 #DCC48F #D8C08C #8A6236 #3A2114 #6E4A2C #30FFFFFF #7A3FA0 #C2A56F")
    p = Pic(80, 80, "#5b2f22"); p.noise(t.r, 5); p.bevel("#8a5138", "#2f150f")
    p.fill(3, 3, 74, 74, mix(t.c["panel"], "#5b3a20", .30)); p.fill(4, 4, 72, 72, mix(t.c["panel"], "#5b3a20", .14))
    for y in range(5, 75):
        for x in range(5, 75):
            e = min(x - 5, y - 5, 74 - x, 74 - y)
            p.px(x, y, mix(t.c["panel"], "#a8743c", max(0, .22 - e * .022) + t.r.uniform(0, .05)))
    for a in (0, 71):
        for b in (0, 71):
            cap = Pic(9, 9, "#c99a3a"); cap.bevel("#f5d780", "#7c5517"); cap.fill(3, 3, 3, 3, "#8e2f3c"); cap.px(3, 3, "#e0788a")
            p.im.paste(cap.im, (a, b))
    t.part("panel", p, 16)
    # Lines of made-up runes at the foot of the page.
    q = Pic(64, 7)
    for i in range(10):
        x = i * 6 + 2
        for _ in range(3):
            a, b = t.r.randint(0, 3), t.r.randint(0, 5)
            q.fill(x + a, b, *(t.r.choice(((1, 3), (3, 1), (1, 2)))), mix(t.c["panel"], "#7a3fa0", .32))
    t.effect("decal", q, "runes", anchor="bottom", y=-6, min_width=150, min_height=150)
    t.effect("sparks", colors=["#7A3FA0", "#A052D6", "#C77DF2"], count=9, period=1500, size=1)

    def slot():
        s = Pic(18, 18, t.c["slot"]); s.edge(t.solid("slot_border")); s.corners(); return s
    t.controls(slot)
    return t


def screen(t, line, corner):
    p = Pic(48, 48)
    for y in range(48):
        for x in range(48):
            e = min(x, y, 47 - x, 47 - y)
            c = mix(mix(t.c["panel"], "#000000", .45), t.c["panel"], e / 16)
            p.px(x, y, mix(c, "#000000", .30) if y % 2 else c)
    if line:
        p.edge(line)
        for a in (0, 1):
            for b in (0, 1):
                X, Y = a * 41, b * 41
                p.fill(X, b * 46, 7, 2, corner), p.fill(a * 46, Y, 2, 7, corner)
    return p


def blocks(t, gap):
    a, b = Pic(5, 8, t.solid("track")), Pic(5, 8, t.solid("accent"))
    if gap: a.fill(4, 0, 1, 8, t.solid("panel")), b.fill(4, 0, 1, 8, t.solid("panel"))
    return a, b


def terminal():
    t = Theme("terminal", "Terminal", "dark",
              "#1B1003 #8A5A12 #2B1A05 #0C0701 #A56C17 #FFC04D #D1923A #30FFB000 #FFB000 #3A2407", intro="warm",
              title={"typed": True, "cursor": True})
    t.part("panel", screen(t, t.solid("border"), t.solid("accent")), 16)

    def slot():
        q = Pic(18, 18); q.fill(1, 1, 16, 16, t.c["slot"])
        for i in range(1, 5):
            for a, b in ((i, 1), (17 - i, 1), (i, 16), (17 - i, 16), (1, i), (16, i), (1, 17 - i), (16, 17 - i)):
                q.px(a, b, t.solid("slot_border"))
        return q
    t.controls(slot, round_radio=False)
    t.bars(*blocks(t, True))
    return t


def green_crt():
    t = Theme("green_crt", "Green CRT", "dark",
              "#06190B #1F7A35 #0A2B12 #020A04 #2A8F44 #7DFF9B #43C765 #303CFF6A #3CFF6A #15501F", intro="warm",
              title={"cursor": True})
    p = Pic(72, 72, "#c9bfa2"); p.noise(t.r, 3); p.bevel("#efe8d2", "#7d745b"); p.bevel("#ddd4ba", "#978d72", 1)
    p.box(4, 4, 64, 60, "#5e573f")
    inside = screen(t, None, None)
    for y in range(58):
        for x in range(62):
            e = min(x, y, 61 - x, 57 - y)
            c = mix("#020a04", "#07200d", e / 16)
            p.px(5 + x, 5 + y, mix(c, "#000000", .35) if y % 2 else c)
    for a, b in ((5, 5), (66, 5), (5, 62), (66, 62)): p.px(a, b, "#5e573f")
    t.part("panel", p, [21, 21, 21, 25])
    vents = Pic(23, 3)
    for k in range(5): vents.fill(k * 5, 0, 3, 3, "#8d8468")
    t.effect("decal", vents, "vents", anchor="bottom_left", x=10, y=-3)
    led = Pic(5, 4)
    led.fill(0, 0, 5, 2, "#3cff6a"), led.px(0, 0, "#d8ffe0"), led.fill(0, 2, 5, 2, "#1c8a3a")
    t.effect("frames", led, "led", anchor="bottom_right", x=-9, y=-3, frames=2, period=2400)

    def slot():
        q = Pic(18, 18, t.c["slot"])
        for i in range(18):
            for a, b in ((i, 0), (17, i), (17 - i, 17), (0, 17 - i)):
                q.px(a, b, t.solid("slot_border") if i % 2 == 0 else t.c["slot"])
        return q

    def button(w, h, state):
        q = Pic(w, h, "#176b2c" if state == "selected" else "#124a20" if state else t.c["button"])
        q.edge(t.solid("accent" if state == "selected" else "border")); return q
    t.controls(slot, button, round_radio=False)
    shade = Pic(2, 2, t.c["slot"]); shade.px(0, 0, t.solid("track")), shade.px(1, 1, t.solid("track"))
    t.bars(shade)
    return t


def circuit_board():
    t = Theme("circuit_board", "Circuit Board", "dark",
              "#12402B #2C7A50 #1B2620 #101713 #C9CFC6 #F0FFF3 #A9D3B5 #28FFFFFF #F2C14E #1D3326")
    n, b = 144, 24
    p, glow = Pic(n, n, t.c["panel"]), Pic(n, n)
    p.noise(t.r, 2)
    trace = mix(t.c["panel"], "#58b06a", .33)

    def run(points, pads=False):
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            steps = max(abs(x1 - x0), abs(y1 - y0)) or 1
            for k in range(steps + 1):
                x, y = x0 + round((x1 - x0) * k / steps), y0 + round((y1 - y0) * k / steps)
                p.px(x, y, trace), glow.px(x, y, rgb("#8dffb0", 150))
        for x, y in points[:1] + points[-1:] if pads else ():
            p.fill(x - 1, y - 1, 3, 3, "#d9b04c"), p.px(x, y, "#10160f")
    m = n - 1 - b  # traces that cross the repeating middle leave it where they came in
    for k in range(5):
        run([(b + 8 + k * 3, 22), (b + 8 + k * 3, 50 - k * 3 + 12), (b + 34 + k * 3, 88 - k * 3), (b + 34 + k * 3, n - 9)])
        run([(6, b + 60 + k * 3), (b + 20 - k * 3, b + 60 + k * 3), (b + 40 - k * 3, b + 80 + k * 3), (n - 7, b + 80 + k * 3 - 0)])
    run([(b + 62, b + 10), (b + 78, b + 10), (b + 86, b + 18), (b + 86, b + 36)], True)
    run([(b + 70, b + 24), (b + 70, b + 40), (b + 60, b + 50)], True)
    p.edge(t.solid("border"))
    for i in range(6):
        p.fill(b + 4 + i * 16, n - 5, 8, 5, "#d9b04c"), p.fill(b + 4 + i * 16, n - 5, 8, 1, "#f7dc8d")
    t.part("panel", p, b)
    t.effect("glow", glow, "current", border=b, source="progress", min=0, max=.75)

    def slot():
        q = Pic(18, 18); q.fill(1, 1, 16, 16, t.c["slot"])
        for i in range(2, 16, 3): q.fill(i, 0, 2, 1, t.solid("slot_border")), q.fill(i, 17, 2, 1, t.solid("slot_border"))
        q.px(2, 2, t.solid("text_muted")); return q
    t.controls(slot)
    for name, on in (("arrow", False), ("arrow_fill", True)):
        q = Pic(4, 14)
        q.fill(0, 4, 3, 5, "#0c130e"); q.fill(0, 5, 2, 3, "#5dff7a" if on else "#24412c")
        if on: q.px(0, 5, "#e0ffe6")
        t.part(name, q)
    return t


GLASS = ["#d8434e", "#f0963a", "#f5d04a", "#4fae5b", "#3aa6c9", "#4361c2", "#8d4fc0", "#d765a4"]


def stained_glass():
    t = Theme("stained_glass", "Stained Glass", "dark",
              "#CD1C1A30 #15131C #3A3658 #2D2A45 #15131C #FFFFFF #D3CEEA #30FFFFFF #F5D04A #35314F")
    lead = "#15131c"
    n = 118
    p, light = Pic(n, n, t.c["panel"]), Pic(n, n)

    def pane(x, y, w, h, c):
        for j in range(h):
            for i in range(w):
                p.px(x + i, y + j, mix(mix(c, "#ffffff", max(0, .30 - (i + j) * .025)), "#000000", max(0, (j - h + 4) * .05)))
                light.px(x + i, y + j, rgb("#fff6d8", 120))
        p.box(x - 1, y - 1, w + 2, h + 2, lead)
    # 8 panes of 13 pixels repeat along each side.
    p.fill(0, 0, n, 7, lead), p.fill(0, n - 7, n, 7, lead), p.fill(0, 0, 7, n, lead), p.fill(n - 7, 0, 7, n, lead)
    for k in range(8):
        a = 7 + k * 13
        pane(a + 1, 1, 12, 5, GLASS[(k * 3) % 8]), pane(a + 1, n - 6, 12, 5, GLASS[(k * 3 + 1) % 8])
        pane(1, a + 1, 5, 12, GLASS[(k * 3 + 2) % 8]), pane(n - 6, a + 1, 5, 12, GLASS[(k * 5 + 4) % 8])
    for k, (a, b) in enumerate(((1, 1), (n - 6, 1), (1, n - 6), (n - 6, n - 6))): pane(a, b, 5, 5, GLASS[k * 2])
    p.edge(lead)
    t.part("panel", p, 7)
    t.effect("glow", light, "daylight", border=7, source="daylight", min=0, max=.7)
    night = Pic(n, n)
    for y in range(n):
        for x in range(n):
            if light.im.getpixel((x, y))[3]: night.px(x, y, rgb("#07061a", 150))
    t.effect("glow", night, "night", border=7, source="daylight", min=.8, max=0)
    rose = Pic(49, 25)
    for y in range(25):
        for x in range(-24, 25):
            d, a = math.hypot(x, y), math.degrees(math.atan2(y, x)) % 360
            if d > 24: continue
            line = abs((a + 22.5) % 45 - 22.5) * math.pi / 180 * d < .7 or abs(d - 23.5) < .8 or abs(d - 16) < .6
            rose.px(x + 24, y, lead if line else mix(GLASS[(int(a // 45) + (3 if d > 16 else 0)) % 8], "#ffffff", max(0, (12 - x - y) * .008)))
    t.effect("decal", rose, "rose", anchor="top", x=22, y=1, min_width=170, min_height=150)

    def slot():
        q = Pic(18, 18, "#1AFFFFFF"); q.edge(lead)
        for k in range(5): q.px(2 + k, 6 - k, rgb("#ffffff", 90))
        return q

    def field(w, h):
        q = Pic(w, h, "#D0211E38"); q.edge(lead); return q
    t.controls(slot, field=field)
    fill, back = Pic(64, 8, lead), Pic(8, 8, t.solid("track"))
    back.fill(7, 0, 1, 8, lead)
    for k in range(8): fill.fill(k * 8, 0, 7, 8, GLASS[k]), fill.fill(k * 8, 0, 7, 1, mix(GLASS[k], "#ffffff", .35))
    t.bars(back, fill)
    return t


def planks(p, r, base, dark):
    for y in range(p.h):
        for x in range(p.w):
            p.px(x, y, mix(base, dark, (.10 if y % 4 == 3 else 0) + r.uniform(0, .12)))


def cherry_grove():
    t = Theme("cherry_grove", "Cherry Grove", "light",
              "#FBE6EA #C98698 #F6CDD7 #F0CBD4 #CF98A7 #5A2A38 #85505F #40FFFFFF #C2386F #E3B5C0")
    p = Pic(48, 48); planks(p, t.r, "#e6b1ab", "#b86f77")
    inner = Pic(38, 38, t.c["panel"]); inner.noise(t.r, 2, 2); p.im.paste(inner.im, (5, 5))
    p.edge("#7d3f4d"); p.box(4, 4, 40, 40, "#d99fae"); p.corners()
    t.part("panel", p, 8)
    q = Pic(66, 16)
    for i in range(56): q.fill(64 - i, round(2 + 2 * math.sin(i * .16) + i * .05), 1, 2 if i < 32 else 1, "#5a3038")
    for _ in range(150):
        i = t.r.random() ** 1.2 * 60
        x, y = 63 - int(i), 1 + int(max(0, t.r.uniform(-1, 9) * (1 - i / 85)))
        q.fill(x, y, 2, 2, t.r.choice(("#f7a8c4", "#f28bb0", "#fdd3e1", "#e0709a"))), q.px(x, y, "#fff0f5")
    t.effect("decal", q, "bough", anchor="top_right", x=-33, y=4, min_width=150, min_height=100)
    t.effect("fall", colors=["#F7A8C4", "#F28BB0", "#E986AA"], count=16, size=2, speed_y=11, speed_x=5)

    def slot():
        s = Pic(18, 18, t.c["slot"]); s.bevel(t.solid("slot_border"), "#fff6f8"); s.corners(); return s

    def button(w, h, state):
        b = t.flat_button(w, h, state); b.fill(1, 1, w - 2, 1, mix(t.c["button"], "#ffffff", .5)); b.corners(); return b

    def field(w, h):
        f = t.flat_field(w, h); f.corners(); return f
    t.controls(slot, button, field)
    return t


def bricks(p, r, face, line, light):
    for y in range(p.h):
        for x in range(p.w):
            row = y // 5
            mortar = y % 5 == 4 or (x + (5 if row % 2 else 0)) % 10 == 9
            p.px(x, y, line if mortar else mix(face, light, (.5 if y % 5 == 0 else 0) + r.uniform(0, .3)))


def end_void():
    t = Theme("end_void", "End Void", "dark",
              "#130C22 #7A63A8 #2A1D44 #07040D #4B3A70 #F6F2FF #B9A9DC #22FFFFFF #E58CFF #33264F")
    p = Pic(52, 52); bricks(p, t.r, "#dfe2a6", "#a9a878", "#f4f7c4")
    p.fill(6, 6, 40, 40, t.c["panel"]); p.edge("#5f5d3c"); p.box(5, 5, 42, 42, "#0a0612")
    t.part("panel", p, 6)
    for name, count, colors, parallax in (("stars_far", 30, ("#2c6f7c", "#4b3b8c", "#35568c"), .02), ("stars_near", 14, ("#7fe6cf", "#d58cf0", "#ffffff"), .06)):
        q = Pic(64, 64)
        for _ in range(count): q.px(t.r.randrange(64), t.r.randrange(64), t.r.choice(colors))
        t.effect("drift", q, name, parallax=parallax, speed_y=1.5 if parallax < .05 else 3)
    eye = Pic(10, 10, "#2c5a50"); eye.edge("#17332d"); eye.fill(3, 3, 4, 4, "#5fd6b4"); eye.fill(4, 3, 2, 4, "#0d2a24")
    t.effect("decal", eye, "eye", anchor="bottom_left", min_height=60)
    t.effect("decal", eye, "eye", anchor="bottom_right", min_height=60)
    t.controls()
    for name, on in (("arrow", False), ("arrow_fill", True)):
        q = Pic(12, 14)
        for x in range(12):
            v = round(6.5 + 4.5 * math.sin(x * math.pi / 6)); w = 13 - v
            q.fill(x, v, 1, 2, "#e58cff" if on else t.solid("track")), q.fill(x, w, 1, 2, "#58e6c0" if on else t.solid("track"))
        t.part(name, q)
    return t


def blackstone_forge():
    t = Theme("blackstone_forge", "Blackstone Forge", "dark",
              "#2C262E #5D5560 #453C46 #17121A #5A4F58 #FFF1E0 #C9B6AE #28FFFFFF #FF8A2A #3A3038")
    w, h, low = 104, 72, 34
    p, glow = Pic(w, h), Pic(w, h)
    for y in range(h):
        for x in range(w):
            row = y // 8
            mortar = y % 8 == 7 or (x + (8 if row % 2 else 0)) % 16 == 15
            p.px(x, y, mix(t.c["panel"], "#17121a" if mortar else "#3a333d", .45 if mortar else t.r.uniform(0, .5)))
    for y in range(16):
        c = mix("#2C262E", "#ff6a1a", .30 * (1 - y / 16)); p_y = h - 1 - y
        for x in range(w): p.px(x, p_y, mix(p.im.getpixel((x, p_y)), c, .7)), glow.px(x, p_y, rgb("#ff7a1f", max(0, 110 - y * 7)))
    for k in range(6):
        x, y = 8 + k * 16 + t.r.randint(-3, 3), h - 4
        for s in range(t.r.randint(10, 28)):
            if y < h - low: break
            c = mix("#ffd34f", "#8a2208", s / 20)
            p.px(x, y, mix(c, "#2C262E", .35)), glow.px(x, y, mix(c, "#fff0a0", .3))
            y -= t.r.choice((0, 1, 1)); x = max(5, min(w - 6, x + t.r.choice((-1, 0, 0, 1))))
    p.fill(0, 0, w, 5, "#2a232b")
    for _ in range(70):
        x, y = t.r.randrange(w), t.r.randrange(5); p.fill(x, y, 2, 1, t.r.choice(("#f2b52f", "#c5851b", "#ffe07a", "#453c46")))
    p.bevel("#5d5560", "#120e14"); p.fill(0, 5, w, 1, "#0f0b10")
    for x in range(w): p.fill(x, h - 3, 1, 3, t.r.choice(("#e8541a", "#e8541a", "#ff9430", "#ffd34f")))
    t.part("panel", p, [4, 8, 4, low])
    t.effect("glow", glow, "heat", border=[4, 8, 4, low], source="energy", min=.05, max=1)

    def slot():
        s = Pic(18, 18, t.c["slot"]); s.bevel("#0a070b", "#5a4f58"); return s
    t.controls(slot, beveled("#7b6f7a", "#2a232b", "#0f0b10")(t))
    heat = Pic(32, 14)
    cold = Pic(32, 14)
    for y in range(3, 12):
        for x in range(32):
            c = mix("#fff0b0", "#e8481a", x / 31); heat.px(x, y, mix(c, "#000000", .25) if y > 9 else c)
            cold.px(x, y, t.solid("track") if y < 10 else mix(t.c["track"], "#000000", .3))
    t.part("arrow", cold, fill="stretch"), t.part("arrow_fill", heat, fill="stretch")
    fill = Pic(32, 8)
    for x in range(32): fill.fill(x, 0, 1, 8, mix("#ffd34f", "#e8541a", x / 31))
    t.bars(fill=fill); t.parts["bar_fill"]["fill"] = "stretch"
    return t


def neon_80s():
    t = Theme("neon_80s", "80's Neon", "dark",
              "#1B0833 #C02FB0 #2B0F4A #0D0320 #25B9D6 #F4FBFF #C9A6EE #30FFFFFF #FF5FD0 #40205F", intro="flicker")
    p = Pic(24, 96)
    for y in range(96): p.fill(0, y, 24, 1, mix("#120524", "#4a1060", (y / 95) ** 2))
    p.edge("#ff3fc4"); p.edge("#ffc2ee", 1); p.edge("#8a1f86", 2)
    t.part("panel", p, 3, "stretch")
    stars = Pic(96, 96)
    for _ in range(26): stars.px(t.r.randrange(96), t.r.randrange(96), rgb("#ffffff", t.r.randint(50, 200)))
    t.effect("decal", stars, "stars", anchor="top_left", x=3, y=3), t.effect("decal", stars, "stars", anchor="top_right", x=-3, y=3)
    sun = Pic(42, 21)
    for y in range(21):
        up = 20 - y
        if up < 13 and up % 4 == 1: continue
        half = int(math.sqrt(400 - up * up)); sun.fill(21 - half, y, 2 * half, 1, mix("#ffd23f", "#ff2e97", y / 20))
    t.effect("decal", sun, "sun", anchor="bottom", y=-45, min_height=90)
    # The floor comes closer in eight frames; it is as wide as the widest panels.
    fw, fh, frames = 420, 42, 8
    floor = Pic(fw, fh * frames)
    for f in range(frames):
        for y in range(fh):
            floor.fill(0, f * fh + y, fw, 1, mix("#1a0533", "#0a0218", y / fh))
        for y in range(fh):
            d = y / fh
            for k in range(-44, 45):
                floor.px(fw // 2 + round(k * (5 + 26 * d)), f * fh + y, mix("#7a1a8c", "#ff3fc4", d))
        for k in range(9):
            z = 1.45 ** (k + f / frames)
            y = int(1.5 * (z - 1) / .45)
            if y < fh: floor.fill(0, f * fh + y, fw, 1, mix("#7a1a8c", "#ff3fc4", y / fh))
        floor.fill(0, f * fh, fw, 1, "#a02aa8")
    t.effect("frames", floor, "floor", anchor="bottom", y=-3, frames=frames, period=1600, min_height=90)
    rim = Pic(24, 24); rim.edge("#ff3fc4"), rim.edge("#ffffff", 1), rim.edge("#ff3fc4", 2)
    t.effect("glow", rim, "rim", border=3, period=2600, min=.25, max=.8)

    def slot():
        s = Pic(18, 18, t.c["slot"]); s.edge(t.solid("slot_border")); s.corners("#b8fbff"); return s
    t.controls(slot)
    fill = Pic(32, 8)
    for x in range(32):
        c = mix("#25e8ff", "#ff3fc4", x / 31); fill.fill(x, 0, 1, 8, c), fill.px(x, 1, mix(c, "#ffffff", .8))
    t.bars(fill=fill); t.parts["bar_fill"]["fill"] = "stretch"
    return t


THEMES = [blueprint, copper_age, deep_dark, spellbook, terminal, circuit_board, stained_glass, cherry_grove, end_void,
          blackstone_forge, neon_80s, green_crt]

if __name__ == "__main__":
    wanted = sys.argv[1:]
    for make in THEMES:
        if not wanted or make.__name__ in wanted:
            theme = make(); theme.save(); print(theme.id, len(theme.pics), "textures")
