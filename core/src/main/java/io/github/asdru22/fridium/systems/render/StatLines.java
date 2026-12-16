package io.github.asdru22.fridium.systems.render;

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
        rows.add(new Row("DPS", ItemTooltip.number(DerivedStats.damagePerSecond(stats)), Palette.GOLD));
        rows.add(new Row("TRUE HP", ItemTooltip.number(DerivedStats.effectiveHealth(stats)), Palette.GOLD));
        for (var stat : Stat.values()) {
            double value = stats.value(stat);
            if (value != 0) rows.add(new Row(label(stat), ItemTooltip.number(value), Palette.DETAIL));
        }
        return rows;
    }

    /**
     * {@code MAX_HEALTH} as "MAX HEALTH".
     */
    public static String label(Stat stat) {
        return stat.name().replace('_', ' ');
    }

    /**
     * A stat's name, drawn in {@code color}, and its value.
     */
    public record Row(String label, String value, Color color) {
    }
}
