package io.github.asdru22.fridium.systems.render;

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
     * whole on its own line.
     */
    public static List<String> lines(PixelFont font, String text, int maxWidth) {
        var lines = new ArrayList<String>();
        var line = new StringBuilder();
        for (var word : text.split(" ")) {
            if (!line.isEmpty() && font.width(line + " " + word) > maxWidth) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }
}
