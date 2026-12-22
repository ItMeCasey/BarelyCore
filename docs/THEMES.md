# Barely Core GUI Themes

## Adding a theme

A theme is one JSON file plus its textures. Core finds every file at

```
assets/barelycore/themes/<id>.json
```

in resource packs and in mods, so a mod can ship one in its own jar. Themes are drawn by the client only, which is why they are read from `assets` and not from a world's `data`: they work on any server, and F3+T loads changes. A file named `light`, `medium` or `dark` changes that color mode.

Core's own twelve themes are made this way: `blueprint`, `copper_age`, `deep_dark`, `spellbook`, `terminal`, `circuit_board`, `stained_glass`, `cherry_grove`, `end_void`, `blackstone_forge`, `neon_80s`, `green_crt`. Copy one as a start. `scripts/make_themes.py` draws them.

## File

| Field | Type | Description |
|---|---|---|
| `id` | string | Lowercase id. Defaults to the filename. |
| `name` | string | Name in the theme list. Falls back to `gui.barelycore.theme.<id>`. |
| `base` | string | Where missing colors come from: `light`, `medium` or `dark` (default). |
| `colors` | object | Color keys to `#RRGGBB` or `#AARRGGBB`. |
| `sprites` | object | Textures for the parts of the GUI. A part without one is drawn flat in the theme's colors. |
| `effects` | array | Pictures and movement on panels. |
| `intro` | string | How panels appear: `none`, `draw`, `warm` or `flicker`. |
| `title` | object | `typed` types the title in; `cursor` puts a blinking cursor after it. |

Every field is optional. A file with only colors, or the old flat form (`{"panel": "#1A1830"}`), still works.

**Colors:** `panel`, `border`, `button`, `slot`, `slot_border`, `text`, `text_muted`, `hover`, `accent`, `track`.

## Sprites

A sprite is a texture id, or an object:

```json
"button": { "texture": "mypack:textures/gui/button.png", "border": 4, "fill": "tile" }
```

`border` is how many pixels keep their size on each side: one number, or `[left, top, right, bottom]`. The rest repeats (`tile`, the default) or stretches (`stretch`). A plain texture id has no border and stretches. One texture pixel is one GUI pixel.

| Part | Used for |
|---|---|
| `panel` | Screens, side panels, dialogs |
| `slot` | Item slots, 18x18 |
| `button`, `button_hovered`, `button_selected` | Every button |
| `tab`, `dropdown`, `slider`, `switch`, `checkbox`, `radio` | Those controls, each also with `_hovered` and `_selected`; the button's when missing |
| `check`, `radio_dot` | The marks, 12x12 |
| `knob`, `knob_off` | Slider and switch knobs, 8x8 |
| `popup` | The open list of a dropdown |
| `field` | Text fields, lists, number boxes, gauges |
| `scroll_track`, `scroll_thumb`, `scroll_thumb_selected` | Scroll bars, 4 wide |
| `bar`, `bar_fill` | Progress bars and slider tracks |
| `arrow`, `arrow_fill` | Progress arrows |

## Effects

Each effect has a `type`. `min_width` and `min_height` leave it off smaller panels. Pictures take `texture`, `border` and `fill` like a sprite and cover the panel, or sit at an `anchor` (`top_left`, `top`, `top_right`, `left`, `center`, `right`, `bottom_left`, `bottom`, `bottom_right`) moved by `x` and `y`.

| Type | What it does | Settings |
|---|---|---|
| `decal` | A fixed picture | |
| `glow` | A picture whose strength goes from `min` to `max` | `source`: `time` (one round per `period` ms), `energy`, `progress`, `daylight`, `age` (two weeks of using the theme) |
| `drift` | A repeating picture that slides | `speed_x`, `speed_y` in pixels per second, `parallax` against the pointer |
| `frames` | An animated picture, frames one under the other | `anchor`, `frames`, `period` |
| `fall` | Falling squares | `colors`, `count`, `size`, `speed_x`, `speed_y` |
| `sparks` | Sparks drawn to the end of a running progress arrow | `colors`, `count`, `size`, `period` |
| `rings` | Rings from a progress arrow that has just finished | `colors`, one ring each |

The **Motion** box in Barely GUI turns movement off. Opacity, noise, gradient and accent apply to every theme.

## Example

A colors-only theme: [examples/midnight.json](examples/midnight.json).

## Restyle Vanilla

The **Restyle Vanilla** box in Barely GUI puts the chosen theme on Minecraft's own screens: container backgrounds with their slots and arrows, the recipe book, creative tabs, buttons and sliders. It uses the theme's `panel`, `slot`, `field` and `button` parts and its colors, so a theme needs nothing extra. Dark gray labels take the theme's text color. Buttons are darkened when needed, because their text is always white.

Core repaints the loaded texture in memory when it is first drawn (`VanillaRestyle`, `VanillaArt`). No copy of a Minecraft texture is shipped. A container texture that a resource pack has drawn in other colors is left as it is. Moving effects are not drawn on vanilla screens, and the Vanilla style turns the restyle off.
