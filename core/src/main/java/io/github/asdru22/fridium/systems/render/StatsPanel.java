package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.List;

/**
 * Client side: draws a hero's stat sheet ({@link StatLines}): the summary figures side by side on top, under them the
 * columns, names on the left of each, values on the right. A column there is no width for goes under the others. Sizes
 * are in game pixels. Call {@link #set} before drawing it.
 */
public final class StatsPanel {
    /**
     * Game pixels between columns, and the least between a stat's name and its value.
     */
    private static final int COLUMN_GAP = 10, VALUE_GAP = 6;
    /**
     * Game pixels from one line's top to the next's.
     */
    private static final int LINE = PixelFont.HEIGHT + 3;
    /**
     * Game pixels from the summary's line to the columns' first.
     */
    private static final int COLUMNS_TOP = LINE + 4;

    private final GamePixels canvas;
    private final PixelFont font;
    private StatLines lines = new StatLines(List.of(), List.of());

    public StatsPanel(GamePixels canvas) {
        this.canvas = canvas;
        this.font = canvas.kit().font();
    }

    /**
     * Shows {@code stats} from now on.
     */
    public void set(StatsComponent stats) {
        lines = StatLines.of(stats);
    }

    /**
     * Draws the panel centred on {@code width} pixels from {@code left}, its top at {@code top}.
     */
    public void draw(int left, int top, int width) {
        int summary = -COLUMN_GAP;
        for (var row : lines.summary()) summary += width(row) + COLUMN_GAP;
        int x = left + Math.max(0, (width - summary) / 2);
        for (var row : lines.summary()) {
            draw(row, x, top - PixelFont.HEIGHT, width(row), Palette.GOLD);
            x += width(row) + COLUMN_GAP;
        }

        var columns = lines.columns();
        int y = top - COLUMNS_TOP;
        for (int first = 0, end; first < columns.size(); first = end) {
            // As many columns as fit side by side, at least one.
            int used = width(columns.get(first)), tallest = columns.get(first).size();
            for (end = first + 1; end < columns.size(); end++) {
                int more = used + COLUMN_GAP + width(columns.get(end));
                if (more > width) break;
                used = more;
                tallest = Math.max(tallest, columns.get(end).size());
            }
            x = left + Math.max(0, (width - used) / 2);
            for (var column : columns.subList(first, end)) {
                int w = width(column), baseline = y - PixelFont.HEIGHT;
                for (var row : column) {
                    draw(row, x, baseline, w, Palette.DETAIL);
                    baseline -= LINE;
                }
                x += w + COLUMN_GAP;
            }
            y -= tallest * LINE + COLUMNS_TOP - LINE;
        }
    }

    private void draw(StatLines.Row row, int x, int baseline, int width, Color color) {
        canvas.text(row.label(), x, baseline, color);
        canvas.text(row.value(), x + width - font.width(row.value()), baseline, Color.WHITE);
    }

    private int width(StatLines.Row row) {
        return font.width(row.label()) + VALUE_GAP + font.width(row.value());
    }

    private int width(List<StatLines.Row> column) {
        int width = 0;
        for (var row : column) width = Math.max(width, width(row));
        return width;
    }
}
