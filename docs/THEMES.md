# Barely Core GUI Themes & Vanilla Restyle

## Custom Themes (`#70`)

Resource packs can override built-in themes (`light`, `medium`, `dark`) or define new themes under:

```
assets/barelycore/themes/<id>.json
```

### Schema

| Field | Type | Required | Description |
|---|---|:---:|---|
| `id` | string | no | Theme identifier (lowercase). Defaults to filename without `.json`. |
| `name` | string | no | Display name shown in theme pickers. Falls back to `gui.barelycore.theme.<id>`. |
| `base` | string | no | Base palette to inherit unspecified colors from: `"light"`, `"medium"`, or `"dark"`. |
| `colors` | object | no | Map of `Theme.Color` keys to `#RRGGBB` or `#AARRGGBB` hex strings. |
| `sprites` | object | no | Optional map of sprite slot keys (e.g. `button`, `button_highlighted`, `slider`) to texture resource IDs. |

The legacy flat format (`{"panel": "#1A1830", "accent": "#F2B33D"}` without a `colors` wrapper) is still supported.

### Color keys

`panel`, `border`, `button`, `slot`, `slot_border`, `text`, `text_muted`, `hover`, `accent`, `track`.

### Example

See [docs/examples/midnight.json](examples/midnight.json):

```json
{
  "id": "midnight",
  "name": "Midnight Indigo",
  "base": "dark",
  "colors": {
    "panel": "#2E2A46",
    "border": "#544E7C",
    "accent": "#F2B33D"
  },
  "sprites": {
    "button": "barelycore:textures/gui/vanilla/widget/button.png",
    "button_highlighted": "barelycore:textures/gui/vanilla/widget/button_highlighted.png"
  }
}
```

## Vanilla GUI Restyle Sprites (`#38`)

Barely Core ships its flat indigo/gold widget sprites (`#2e2a46` indigo, `#544e7c` edge, `#f2b33d` gold highlight) inside:

- `assets/barelycore/textures/gui/vanilla/widget/` (`button`, `button_highlighted`, `button_disabled`, `slider`, `slider_handle`, `slider_handle_highlighted` + `.png.mcmeta`)
- `resourcepacks/barelycore_vanilla_restyle/` (optional pack layout overriding `assets/minecraft/textures/gui/sprites/widget/`).
