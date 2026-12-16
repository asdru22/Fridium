package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.combat.DerivedStats;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: the rows of a hero's stat sheet, for the character window. First what the stats add up to
 * ({@link DerivedStats}), then every {@link Stat} that is not 0, so a stat nothing grants stays out of the way.
 */
public final class StatLines {
    private StatLines() {
    }

    public static List<Row> of(StatsComponent stats) {
        var rows = new ArrayList<Row>();
        rows.add(new Row(Text.get(Txt.WINDOW_DPS), ItemTooltip.number(DerivedStats.damagePerSecond(stats)), Palette.GOLD));
        rows.add(new Row(Text.get(Txt.WINDOW_TRUE_HP), ItemTooltip.number(DerivedStats.effectiveHealth(stats)), Palette.GOLD));
        for (var stat : Stat.values()) {
            double value = stats.value(stat);
            if (value != 0) rows.add(new Row(Text.stat(stat), ItemTooltip.number(value), Palette.DETAIL));
        }
        return rows;
    }

    /**
     * A stat's name, drawn in {@code color}, and its value.
     */
    public record Row(String label, String value, Color color) {
    }
}
