package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.combat.DerivedStats;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatGroup;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Client side: what a hero's stat sheet says, for the character window. The {@link #summary} is what the stats add up
 * to ({@link DerivedStats}). The {@link #columns} list every {@link Stat} that is not 0, so a stat nothing grants stays
 * out of the way: one column per {@link StatGroup} that has any. With only basic stats, those are spread over two or
 * three columns; stats every hero has ({@link #EVERY_HERO}) do not count against that.
 */
public record StatLines(List<Row> summary, List<List<Row>> columns) {
    /**
     * Rows a column of split basic stats aims not to pass, while there are fewer than three.
     */
    private static final int SPLIT_ROWS = 4;

    /**
     * Stats outside the basic group that are never 0 on any hero, so they would keep the basic ones from ever being
     * spread.
     */
    private static final Set<Stat> EVERY_HERO = EnumSet.of(Stat.COIN_PICKUP_RANGE, Stat.JUMP_STRENGTH);

    public static StatLines of(StatsComponent stats) {
        var summary = List.of(
            new Row(Text.get(Txt.WINDOW_DPS), Numbers.compact(DerivedStats.damagePerSecond(stats))),
            new Row(Text.get(Txt.WINDOW_TRUE_HP), Numbers.compact(DerivedStats.effectiveHealth(stats))));
        var columns = new ArrayList<List<Row>>();
        boolean hasBasic = false, onlyBasic = true;
        for (var group : StatGroup.values()) {
            var rows = new ArrayList<Row>();
            for (var stat : Stat.values()) {
                double value = stats.value(stat);
                if (stat.group() != group || value == 0) continue;
                rows.add(new Row(Text.stat(stat), Numbers.compact(value)));
                hasBasic |= group == StatGroup.BASIC;
                onlyBasic &= group == StatGroup.BASIC || EVERY_HERO.contains(stat);
            }
            if (rows.isEmpty()) continue;
            columns.add(rows);
        }
        // Basic is the first group, so its column is the first.
        if (hasBasic && onlyBasic) {
            var basic = columns.removeFirst();
            columns.addAll(0, split(basic));
        }
        return new StatLines(summary, columns);
    }

    private static List<List<Row>> split(List<Row> rows) {
        int count = Math.clamp((rows.size() + SPLIT_ROWS - 1) / SPLIT_ROWS, 2, 3);
        int perColumn = (rows.size() + count - 1) / count;
        var columns = new ArrayList<List<Row>>();
        for (int i = 0; i < rows.size(); i += perColumn)
            columns.add(rows.subList(i, Math.min(i + perColumn, rows.size())));
        return columns;
    }

    /**
     * A stat's name and its value.
     */
    public record Row(String label, String value) {
    }
}
