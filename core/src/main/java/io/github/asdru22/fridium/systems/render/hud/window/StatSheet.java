package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.HorizontalGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.hud.StatLines;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.List;
import java.util.function.Supplier;

/**
 * Client side: a hero's stat sheet ({@link StatLines}): the summary figures side by side on top, under them the columns,
 * names on the left of each, values on the right. What there is no width for goes under the others. Sizes are in font
 * pixels.
 */
final class StatSheet extends Table {
    /**
     * Between columns, the least between a stat's name and its value, and between what stands one above the other.
     */
    private static final int COLUMN_GAP = 10, VALUE_GAP = 6, ROW_GAP = 4;

    private final UiSkin skin;
    private final Supplier<StatLines> lines;
    /**
     * What it was last filled from.
     */
    private StatLines shown;

    /**
     * Shows {@code lines}, asked every frame.
     */
    StatSheet(UiSkin skin, Supplier<StatLines> lines) {
        this.skin = skin;
        this.lines = lines;
        top();
    }

    @Override
    public void act(float delta) {
        var now = lines.get();
        if (!now.equals(shown)) {
            shown = now;
            fill();
        }
        super.act(delta);
    }

    private void fill() {
        clearChildren();
        var summary = sideBySide();
        for (var row : shown.summary()) summary.addActor(column(List.of(row), Palette.GOLD));
        add(summary).growX().spaceBottom(ROW_GAP).row();
        var columns = sideBySide();
        for (var rows : shown.columns()) columns.addActor(column(rows, Palette.DETAIL));
        add(columns).growX();
    }

    private static HorizontalGroup sideBySide() {
        return new HorizontalGroup().wrap().center().rowTop().space(COLUMN_GAP).wrapSpace(ROW_GAP);
    }

    private Table column(List<StatLines.Row> rows, Color color) {
        var column = new Table();
        for (var row : rows) {
            column.add(new WindowText(skin, color, row::label)).left().expandX().spaceRight(VALUE_GAP);
            column.add(new WindowText(skin, Color.WHITE, row::value)).right().row();
        }
        return column;
    }
}
