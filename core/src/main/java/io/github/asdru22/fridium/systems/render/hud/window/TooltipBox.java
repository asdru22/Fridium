package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.systems.render.hud.TextWrap;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: a box of {@link ItemTooltip.Line}s beside the mouse, for item and effect tooltips in the character
 * window. Lines too long for {@link #MAX_WIDTH} wrap. Flipped to the mouse's left when it would leave the window, and moved to stay inside it. Sizes are in game
 * pixels.
 */
public final class TooltipBox {
    /**
     * Game pixels from one text line's top to the next's; also how far one wheel click scrolls.
     */
    public static final int LINE = PixelFont.HEIGHT + 3;
    private static final int PAD = 6;
    /**
     * Widest a box's text gets, in game pixels, before it wraps.
     */
    private static final int MAX_WIDTH = 140;

    private final GamePixels canvas;

    public TooltipBox(GamePixels canvas) {
        this.canvas = canvas;
    }

    /**
     * Draws {@code lines} outlined in {@code outline}. One taller than the window starts at its top, scrolled up by
     * {@code scroll} game pixels. Returns how many game pixels it is taller than the window, 0 when it fits: the most it
     * scrolls.
     */
    public int draw(List<ItemTooltip.Line> lines, Color outline, int scroll) {
        var kit = canvas.kit();
        int size = canvas.unit(), width = canvas.width(), height = canvas.height();
        lines = wrap(lines, Math.min(MAX_WIDTH, width - 2 * PAD - 2));
        int w = 0;
        int h = 0;
        for (var line : lines) {
            int slant = line.italic() ? PixelFont.SLANT : 0;
            w = Math.max(w, Math.round((kit.font().width(line.text()) + slant) * scale(line)));
            h += lineHeight(line);
        }
        w += 2 * PAD;
        h += -(LINE - PixelFont.HEIGHT) + 2 * PAD;
        int mouseX = Math.round(canvas.mouseX()), mouseY = Math.round(canvas.mouseY());
        int x = mouseX + 8, y = mouseY - h - 4;
        if (x + w > width) x = mouseX - 8 - w;
        x = Math.max(1, x);
        // A one game pixel border stays inside the window on every side.
        int overflow = Math.max(0, h - (height - 2));
        if (overflow > 0) y = height - 1 - h + Math.clamp(scroll, 0, overflow);
        else y = Math.clamp(y, 1, height - 1 - h);
        canvas.framed(x, y, w, h, Palette.PANEL, outline);
        int top = y + h - PAD;
        for (var line : lines) {
            float left = (x + PAD) * size, baseline = (top - textHeight(line)) * size, pixel = size * scale(line);
            if (line.italic()) kit.italic(line.text(), left, baseline, pixel, line.color(), 1);
            else kit.text(line.text(), left, baseline, pixel, line.color(), 1);
            top -= lineHeight(line);
        }
        return overflow;
    }

    /**
     * {@code lines} with each one wider than {@code maxWidth} game pixels broken into several of its own look.
     */
    private List<ItemTooltip.Line> wrap(List<ItemTooltip.Line> lines, int maxWidth) {
        var font = canvas.kit().font();
        var wrapped = new ArrayList<ItemTooltip.Line>();
        for (var line : lines) {
            int room = (int) (maxWidth / scale(line)) - (line.italic() ? PixelFont.SLANT : 0);
            // One that fits stays whole: wrapping would drop an empty line.
            if (font.width(line.text()) <= room) wrapped.add(line);
            else for (var text : TextWrap.lines(font, line.text(), room))
                wrapped.add(new ItemTooltip.Line(text, line.color(), line.scale(), line.italic()));
        }
        return wrapped;
    }

    /**
     * {@code line}'s scale, rounded so that its font pixels are whole screen pixels.
     */
    private float scale(ItemTooltip.Line line) {
        return Math.round(canvas.scale() * line.scale()) / (float) canvas.scale();
    }

    /**
     * Game pixels {@code line} takes, the gap below it included: taller for a scaled line.
     */
    private int lineHeight(ItemTooltip.Line line) {
        return textHeight(line) + (LINE - PixelFont.HEIGHT);
    }

    /**
     * Height of {@code line}'s letters in whole game pixels.
     */
    private int textHeight(ItemTooltip.Line line) {
        return Math.round(PixelFont.HEIGHT * scale(line));
    }
}
