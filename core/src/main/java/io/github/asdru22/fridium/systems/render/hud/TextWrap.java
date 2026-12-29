package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.render.PixelFont;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: breaks text into lines that fit a width in {@link PixelFont} pixels, for descriptions in windows and
 * tooltips.
 */
public final class TextWrap {
    private TextWrap() {
    }

    /**
     * {@code text} broken into lines at most {@code maxWidth} font pixels wide, at spaces. A word wider than that stays
     * whole on its own line. Leading spaces indent every line.
     */
    public static List<String> lines(PixelFont font, String text, int maxWidth) {
        var lines = new ArrayList<String>();
        var rest = text.stripLeading();
        var indent = text.substring(0, text.length() - rest.length());
        var line = new StringBuilder();
        for (var word : rest.split(" ")) {
            if (!line.isEmpty() && font.width(indent + line + " " + word) > maxWidth) {
                lines.add(indent + line);
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) lines.add(indent + line);
        return lines;
    }
}
