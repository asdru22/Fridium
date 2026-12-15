package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Client side: the lines of an item's tooltip, top to bottom: its name, its type, one line per stat modifier,
 * and a warning when the player's hero cannot equip it. {@link InventorySystem} draws them.
 */
public final class ItemTooltip {
    private ItemTooltip() {
    }

    public static List<Line> of(ItemDef itemDef, HeroClass hero) {
        var lines = new ArrayList<Line>();
        var type = itemDef.type();
        lines.add(new Line(itemDef.name().toUpperCase(Locale.ROOT), RarityLooks.color(itemDef.rarity())));
        lines.add(new Line(type.displayName.toUpperCase(Locale.ROOT), Palette.LOCKED));
        for (var m : itemDef.stats().modifiers()) lines.add(new Line(describe(m), Palette.READY));
        if (!hero.canUse(type)) lines.add(new Line(hero.name() + " CANNOT USE", Palette.DENIED));
        return lines;
    }

    /**
     * Such as {@code +7 RANGE}, {@code +40% DAMAGE} or {@code X1.5 DAMAGE}.
     */
    static String describe(StatNode.Modifier m) {
        var stat = m.stat().name().replace('_', ' ');
        return switch (m.type()) {
            case FLAT -> signed(m.value()) + " " + stat;
            case PERCENT -> signed(m.value() * 100) + "% " + stat;
            case MULTIPLIER -> "X" + number(m.value()) + " " + stat;
        };
    }

    private static String signed(double v) {
        return (v < 0 ? "-" : "+") + number(Math.abs(v));
    }

    /**
     * Whole numbers without a decimal point, others with at most two decimals.
     */
    private static String number(double v) {
        if (v == Math.rint(v)) return Long.toString((long) v);
        var s = String.format(Locale.ROOT, "%.2f", v);
        return s.endsWith("0") ? s.substring(0, s.length() - 1) : s;
    }

    public record Line(String text, Color color) {
    }
}
