package com.itmecasey.barelycore.internal;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import com.itmecasey.barelycore.internal.theme.ThemeEffect;
import com.itmecasey.barelycore.internal.theme.ThemeImage;
import com.itmecasey.barelycore.internal.theme.ThemeLook;
import com.itmecasey.barelycore.internal.theme.ThemePart;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

/** Draws the textures and effects of the chosen theme. Every method that returns false drew nothing. */
public final class ThemeArt {
    private static final int WHITE = 0xFFFFFF;
    private static final int TYPED = 35;
    private static final int BLINK = 530;

    private record PartKey(ThemePart part, int width, int height) {
    }

    private record PanelKey(String theme, int width, int height) {
    }

    private static final Map<String, ThemeImage> IMAGES = new HashMap<>();

    private ThemeArt() {
    }

    static void clear() {
        IMAGES.clear();
        PanelTextures.clear();
    }

    private static ThemeLook look() {
        return AppearanceStore.get().vanilla() ? ThemeLook.NONE : ThemeStore.look();
    }

    /** The pixels of a texture; one that cannot be read is reported once and shows as nothing. */
    private static ThemeImage image(String texture) {
        return IMAGES.computeIfAbsent(texture, name -> {
            try {
                return Canvases.image(name);
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("barelycore").warn("Could not read the theme texture {}", name, e);
                return ThemeImage.blank(1, 1);
            }
        });
    }

    private static String path(ThemePart part, int width, int height) {
        return PanelTextures.path(new PartKey(part, width, height), width, height,
                () -> part.fit(image(part.texture()), width, height).pixels());
    }

    private static void draw(Canvas canvas, ThemePart part, int x, int y, int width, int height, int tint) {
        canvas.texture("barelycore", path(part, width, height), x, y, 0, 0, width, height, width, height, tint);
    }

    /** Draws the first of these parts the theme has. */
    public static boolean draw(Canvas canvas, int x, int y, int width, int height, String... names) {
        ThemePart part = look().part(names);
        if (part == null) {
            return false;
        }
        if (width > 0 && height > 0) {
            draw(canvas, part, x, y, width, height, 0xFFFFFFFF);
        }
        return true;
    }

    /** Draws a piece of a part that is fitted to {@code width} by {@code height}, such as the done end of a bar. */
    public static boolean piece(Canvas canvas, String name, int x, int y, int width, int height, int left, int top,
                                int pieceWidth, int pieceHeight) {
        ThemePart part = look().part(name);
        if (part == null) {
            return false;
        }
        if (pieceWidth > 0 && pieceHeight > 0) {
            canvas.texture("barelycore", path(part, width, height), x + left, y + top, left, top, pieceWidth, pieceHeight,
                    width, height, 0xFFFFFFFF);
        }
        return true;
    }

    /** A pressable box: {@code <kind>}, {@code <kind>_hovered} and {@code <kind>_selected}, or the button's. */
    public static boolean control(Canvas canvas, String kind, int x, int y, int width, int height, boolean hovered,
                                  boolean selected) {
        ThemeLook look = look();
        String own = look.part(kind) != null ? kind : "button";
        ThemePart plain = look.part(own);
        if (plain == null) {
            return false;
        }
        ThemePart state = selected ? look.part(own + "_selected") : null;
        ThemePart over = hovered && state == null ? look.part(own + "_hovered", own + "_highlighted") : null;
        draw(canvas, state != null ? state : over != null ? over : plain, x, y, width, height, 0xFFFFFFFF);
        if (hovered && over == null) {
            canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, canvas.color(Color.HOVER));
        }
        if (selected && state == null) {
            canvas.outline(x, y, width, height, canvas.color(Color.ACCENT));
        }
        return true;
    }

    /** A whole panel with its effects. */
    public static boolean panel(Canvas canvas, int x, int y, int width, int height) {
        ThemeLook look = look();
        ThemePart part = look.part("panel");
        if (part == null || width <= 0 || height <= 0) {
            return false;
        }
        String path = PanelTextures.path(new PanelKey(ThemeStore.current().id(), width, height), width, height,
                () -> panelImage(width, height).pixels());
        canvas.texture("barelycore", path, x, y, 0, 0, width, height, width, height, 0xFFFFFFFF);
        boolean moving = AppearanceStore.get().motion();
        canvas.enableScissor(x, y, x + width, y + height);
        for (ThemeEffect effect : look.effects()) {
            if (effect.type() != ThemeEffect.Type.DECAL && effect.fits(width, height)) {
                effect(canvas, part, effect, x, y, width, height, moving);
            }
        }
        if (moving) {
            intro(canvas, look.intro(), x, y, width, height);
        }
        canvas.disableScissor();
        return true;
    }

    /** A finished panel as a picture, without the parts that move. */
    static ThemeImage panelImage(int width, int height) {
        ThemeLook look = look();
        ThemePart part = look.part("panel");
        ThemeImage out;
        if (part == null) {
            out = ThemeImage.filled(width, height, ThemeStore.current().color(Color.PANEL));
        } else {
            out = part.fit(image(part.texture()), width, height);
            for (ThemeEffect effect : look.effects()) {
                if (effect.type() == ThemeEffect.Type.DECAL && effect.fits(width, height)) {
                    if (effect.at() == null) {
                        out.put(effect.part().fit(image(effect.part().texture()), width, height), 0, 0);
                    } else {
                        ThemeImage picture = image(effect.part().texture());
                        out.put(picture, effect.at().left(width, picture.width()) + effect.x(),
                                effect.at().top(height, picture.height()) + effect.y());
                    }
                }
            }
        }
        AppearanceStore.get().shade(out.pixels(), width, height);
        if (part == null) {
            out.put(ThemeImage.filled(width, 2, ThemeStore.current().color(Color.ACCENT)), 0, 0);
        }
        return out;
    }

    static ThemeImage slotImage() {
        ThemePart part = look().part("slot");
        if (part != null) {
            return part.fit(image(part.texture()), 18, 18);
        }
        ThemeImage out = ThemeImage.blank(18, 18);
        out.put(ThemeImage.filled(16, 16, ThemeStore.current().color(Color.SLOT)), 1, 1);
        return out;
    }

    static ThemeImage fieldImage(int width, int height) {
        ThemePart part = look().part("field");
        return part != null ? part.fit(image(part.texture()), width, height)
                : ThemeImage.filled(width, height, ThemeStore.current().color(Color.SLOT));
    }

    static ThemeImage buttonImage(int width, int height, boolean hovered) {
        ThemePart plain = look().part("button");
        ThemePart over = hovered ? look().part("button_hovered", "button_highlighted") : null;
        ThemeImage out;
        if (plain != null) {
            ThemePart part = over != null ? over : plain;
            out = part.fit(image(part.texture()), width, height);
        } else {
            out = ThemeImage.filled(width, height, ThemeStore.current().color(Color.BORDER));
            out.put(ThemeImage.filled(width - 2, height - 2, ThemeStore.current().color(Color.BUTTON)), 1, 1);
        }
        if (hovered && over == null) {
            out.put(ThemeImage.filled(width - 2, height - 2, ThemeStore.current().color(Color.HOVER)), 1, 1);
        }
        return out;
    }

    private static void effect(Canvas canvas, ThemePart panel, ThemeEffect effect, int x, int y, int width, int height,
                               boolean moving) {
        long now = moving ? ThemeMotion.now() : 0;
        switch (effect.type()) {
            case GLOW -> {
                double strength = switch (effect.source()) {
                    case TIME -> moving ? 0.5 - 0.5 * Math.cos(2 * Math.PI * (now % effect.period()) / effect.period()) : 0.5;
                    case ENERGY -> ThemeMotion.energy();
                    case PROGRESS -> ThemeMotion.progress();
                    case DAYLIGHT -> ThemeMotion.daylight();
                    case AGE -> ThemeStore.age();
                };
                int tint = tint(effect.min() + (effect.max() - effect.min()) * strength);
                if (effect.at() == null) {
                    draw(canvas, effect.part(), x, y, width, height, tint);
                } else {
                    picture(canvas, effect, x, y, width, height, 1, 0, tint);
                }
            }
            case FRAMES -> {
                // A picture wider than the panel stays inside the frame.
                boolean wide = image(effect.part().texture()).width() > width - panel.left() - panel.right();
                if (wide) {
                    clip(canvas, x + panel.left(), y, x + width - panel.right(), y + height);
                }
                picture(canvas, effect, x, y, width, height, effect.frames(),
                        (int) (now % effect.period() * effect.frames() / effect.period()), tint(1));
                if (wide) {
                    clip(canvas, x, y, x + width, y + height);
                }
            }
            case DRIFT -> {
                int left = x + panel.left();
                int top = y + panel.top();
                int right = x + width - panel.right();
                int bottom = y + height - panel.bottom();
                if (right <= left || bottom <= top) {
                    return;
                }
                ThemeImage tile = image(effect.part().texture());
                double shiftX = now / 1000.0 * effect.speedX();
                double shiftY = now / 1000.0 * effect.speedY();
                if (moving) {
                    shiftX -= (Canvases.pointerX() - x - width / 2.0) * effect.parallax();
                    shiftY -= (Canvases.pointerY() - y - height / 2.0) * effect.parallax();
                }
                int startX = left - tile.width() + Math.floorMod((int) Math.floor(shiftX), tile.width());
                int startY = top - tile.height() + Math.floorMod((int) Math.floor(shiftY), tile.height());
                clip(canvas, left, top, right, bottom);
                for (int tileY = startY; tileY < bottom; tileY += tile.height()) {
                    for (int tileX = startX; tileX < right; tileX += tile.width()) {
                        draw(canvas, effect.part(), tileX, tileY, tile.width(), tile.height(), tint(effect.max()));
                    }
                }
                clip(canvas, x, y, x + width, y + height);
            }
            case FALL -> {
                if (!moving) {
                    return;
                }
                // Every petal is a function of the time, so nothing has to be remembered between frames.
                int count = Math.max(1, effect.count() * width * height / 40_000);
                for (int i = 0; i < count; i++) {
                    int hash = i * 0x9E3779B1 ^ i * 0x85EBCA77 >>> 7;
                    double fall = now / 1000.0 * effect.speedY() * (0.7 + (hash >>> 8 & 63) / 100.0) + (hash >>> 14 & 1023);
                    int py = y - 4 + (int) (fall % (height + 8));
                    double sway = Math.sin(now / 900.0 + i * 1.7) * 5 + fall * effect.speedX() / Math.max(1, effect.speedY());
                    int px = x + Math.floorMod((hash >>> 3) + (int) sway, width);
                    square(canvas, px, py, effect.size(), effect.colors().get(i % effect.colors().size()), 1);
                }
            }
            case SPARKS -> {
                if (!moving || ThemeMotion.progress() <= 0) {
                    return;
                }
                for (int i = 0; i < effect.count(); i++) {
                    // From a circle around the end of the arrow, in to it.
                    double age = (now / (double) effect.period() + i / (double) effect.count()) % 1;
                    double angle = i * 2.39996 + (long) (now / (double) effect.period() + i / (double) effect.count());
                    double away = 24 * (1 - age);
                    square(canvas, ThemeMotion.endX() + 12 + (int) Math.round(Math.cos(angle) * away),
                            ThemeMotion.endY() + (int) Math.round(Math.sin(angle) * away), effect.size(),
                            effect.colors().get(i % effect.colors().size()), Math.sin(age * Math.PI));
                }
            }
            case RINGS -> {
                double age = ThemeMotion.rings();
                if (!moving || age < 0) {
                    return;
                }
                for (int ring = 0; ring < effect.colors().size(); ring++) {
                    double radius = 8 + age * 34 - ring * 6;
                    if (radius < 6) {
                        continue;
                    }
                    int points = (int) (radius * 5);
                    for (int i = 0; i < points; i++) {
                        double angle = 2 * Math.PI * i / points;
                        square(canvas, ThemeMotion.endX() + 12 + (int) Math.round(Math.cos(angle) * radius),
                                ThemeMotion.endY() + (int) Math.round(Math.sin(angle) * radius), 1,
                                effect.colors().get(ring), 1 - age);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Swaps the clip of the panel for another; 1.19.2 cannot nest them. */
    private static void clip(Canvas canvas, int left, int top, int right, int bottom) {
        canvas.disableScissor();
        canvas.enableScissor(left, top, right, bottom);
    }

    /** One frame of a picture at its anchor. */
    private static void picture(Canvas canvas, ThemeEffect effect, int x, int y, int width, int height, int frames,
                                int frame, int tint) {
        ThemeImage image = image(effect.part().texture());
        int tall = image.height() / frames;
        canvas.texture("barelycore", path(effect.part(), image.width(), image.height()),
                x + (effect.at() == null ? 0 : effect.at().left(width, image.width())) + effect.x(),
                y + (effect.at() == null ? 0 : effect.at().top(height, tall)) + effect.y(), 0, frame * tall,
                image.width(), tall, image.width(), image.height(), tint);
    }

    private static void square(Canvas canvas, int x, int y, int size, int color, double strength) {
        int alpha = (int) ((color >>> 24) * Math.max(0, Math.min(1, strength)) * AppearanceStore.get().opacity() / 100);
        // Older versions draw a color that is nearly clear as a solid one.
        if (alpha > 3) {
            canvas.fill(x, y, x + size, y + size, alpha << 24 | color & WHITE);
        }
    }

    private static int tint(double strength) {
        return (int) (Math.max(0, Math.min(1, strength)) * 255 * AppearanceStore.get().opacity() / 100) << 24 | WHITE;
    }

    private static void intro(Canvas canvas, ThemeLook.Intro intro, int x, int y, int width, int height) {
        long since = ThemeMotion.sinceOpen();
        switch (intro) {
            case DRAW -> {
                int edge = (int) (width * since / 400);
                if (edge < width) {
                    canvas.fill(x + edge, y, x + width, y + height, canvas.color(Color.PANEL));
                    canvas.fill(x + edge, y, x + edge + 1, y + height, canvas.color(Color.TEXT));
                }
            }
            case WARM -> {
                if (since < 450) {
                    canvas.fill(x, y, x + width, y + height, (int) (230 * (1 - since / 450.0)) + 4 << 24);
                }
            }
            case FLICKER -> {
                // Two dips only, well below what bothers people sensitive to flashes.
                int dark = since < 120 ? 0xB0 : since < 220 ? 0x20 : since < 330 ? 0x80 : 0;
                if (dark != 0) {
                    canvas.fill(x, y, x + width, y + height, dark << 24);
                }
            }
            default -> {
            }
        }
    }

    /** The title of a screen, typed in or with a cursor after it when the theme says so. */
    public static void title(Canvas canvas, Component title, int x, int y) {
        ThemeLook look = look();
        int color = canvas.color(Color.TEXT);
        Component shown = title;
        if (AppearanceStore.get().motion() && look.typedTitle()) {
            String text = title.getString();
            int letters = (int) Math.min(text.length(), ThemeMotion.sinceOpen() / TYPED);
            if (letters < text.length()) {
                shown = Component.literal(text.substring(0, letters));
            }
        }
        canvas.text(shown, x, y, color);
        if (look.titleCursor() && (!AppearanceStore.get().motion() || ThemeMotion.sinceOpen() / BLINK % 2 == 0)) {
            int left = x + canvas.textWidth(shown) + 1;
            canvas.fill(left, y - 1, left + 5, y + 8, canvas.color(Color.ACCENT));
        }
    }
}
