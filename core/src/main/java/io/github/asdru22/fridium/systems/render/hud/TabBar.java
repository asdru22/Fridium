package io.github.asdru22.fridium.systems.render.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Client side: how a window's tab titles are written so that they fit beside its close button, in game pixels. Long
 * titles, as in some languages, first get less padding; what is still too wide is cut short with a dot, the widest
 * title first.
 *
 * @param titles the titles as they are written
 * @param pad    padding on each side of a title
 */
record TabBar(List<String> titles, int pad) {
    /**
     * Padding beside a title while there is room, and the least it gets.
     */
    static final int PAD = 4, MIN_PAD = 2;
    /**
     * Between one tab and the next.
     */
    static final int GAP = 3;

    /**
     * {@code titles}, each as wide as {@code width} says, fit into {@code room}.
     */
    static TabBar fit(List<String> titles, ToIntFunction<String> width, int room) {
        for (int pad = PAD; pad > MIN_PAD; pad--) if (width(titles, width, pad) <= room) return new TabBar(titles, pad);
        var cut = new ArrayList<>(titles);
        while (width(cut, width, MIN_PAD) > room) {
            int widest = -1;
            for (int i = 0; i < cut.size(); i++) {
                if (letters(cut.get(i)) > 1
                    && (widest < 0 || width.applyAsInt(cut.get(i)) > width.applyAsInt(cut.get(widest)))) widest = i;
            }
            if (widest < 0) break;
            var title = cut.get(widest);
            cut.set(widest, title.substring(0, letters(title) - 1).stripTrailing() + ".");
        }
        return new TabBar(cut, MIN_PAD);
    }

    /**
     * How long {@code title} is without the dot of a cut.
     */
    private static int letters(String title) {
        return title.endsWith(".") ? title.length() - 1 : title.length();
    }

    private static int width(List<String> titles, ToIntFunction<String> width, int pad) {
        return titles.stream().mapToInt(width).sum() + titles.size() * 2 * pad + (titles.size() - 1) * GAP;
    }
}
