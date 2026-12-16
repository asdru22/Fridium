package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.Arrays;
import java.util.List;

/**
 * Client side: a hero's stat sheet ({@link StatLines}) in {@link #COLUMNS} columns, filled top to bottom, then left to
 * right: names on the left of each column, values on the right. Sizes are in game pixels. Call {@link #set} before
 * asking its width or drawing it.
 */
public final class StatsPanel {
    private static final int COLUMNS = 2;
    /**
     * The most rows one column can have: every stat and the two figures summing them up.
     */
    private static final int MAX_ROWS = (Stat.values().length + 2 + COLUMNS - 1) / COLUMNS;
    /**
     * Game pixels between columns, and the least between a stat's name and its value.
     */
    private static final int COLUMN_GAP = 10, VALUE_GAP = 6;
    /**
     * Game pixels from one line's top to the next's.
     */
    private static final int LINE = PixelFont.HEIGHT + 3;

    private final GamePixels canvas;
    private final PixelFont font;
    private List<StatLines.Row> rows = List.of();
    private int perColumn = 1;
    private final int[] widths = new int[COLUMNS];

    public StatsPanel(GamePixels canvas) {
        this.canvas = canvas;
        this.font = canvas.kit().font();
    }

    /**
     * Shows {@code stats} from now on, and sizes the columns for their rows: sized by the rows shown, since every
     * stat's longest name side by side would not fit the smallest window.
     */
    public void set(StatsComponent stats) {
        rows = StatLines.of(stats);
        perColumn = Math.max(1, (rows.size() + COLUMNS - 1) / COLUMNS);
        Arrays.fill(widths, 0);
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.get(i);
            int w = font.width(row.label()) + VALUE_GAP + font.width(row.value());
            widths[i / perColumn] = Math.max(widths[i / perColumn], w);
        }
    }

    public int width() {
        int width = (COLUMNS - 1) * COLUMN_GAP;
        for (int w : widths) width += w;
        return width;
    }

    /**
     * Height with every stat shown, kept even when fewer are, so what sits around the panel does not move as items do.
     */
    public static int height() {
        return MAX_ROWS * LINE - (LINE - PixelFont.HEIGHT);
    }

    /**
     * Draws the panel with its top-left corner at {@code left}, {@code top}.
     */
    public void draw(int left, int top) {
        int x = left;
        for (int i = 0; i < rows.size(); i++) {
            int column = i / perColumn;
            if (i > 0 && i % perColumn == 0) x += widths[column - 1] + COLUMN_GAP;
            var row = rows.get(i);
            int baseline = top - (i % perColumn) * LINE - PixelFont.HEIGHT;
            canvas.text(row.label(), x, baseline, row.color());
            canvas.text(row.value(), x + widths[column] - font.width(row.value()), baseline, Color.WHITE);
        }
    }
}
