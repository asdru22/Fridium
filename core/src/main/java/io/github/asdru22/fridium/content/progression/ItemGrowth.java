package io.github.asdru22.fridium.content.progression;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.Map;

/**
 * What an item's level, the depth it dropped at, makes of its numbers. The one place the growth of items is tuned: each
 * level multiplies the one before. Damage grows more slowly than the health of mobs ({@link MobGrowth}), as skills make
 * heroes stronger too; health faster than their damage, as a hero's own never grows. Whatever is neither damage nor
 * health is the same at every level.
 */
public final class ItemGrowth {
    private static final double DAMAGE = 1.08, HEALTH = 1.10;
    /**
     * What each level multiplies a flat bonus to these stats by; no other stat of an item grows.
     */
    private static final Map<Stat, Double> PER_LEVEL = Map.of(Stat.DAMAGE, DAMAGE, Stat.MAX_HEALTH, HEALTH);

    private ItemGrowth() {
    }

    /**
     * What damage is multiplied by at {@code level}, from 1, where it is as defined.
     */
    public static double damage(int level) {
        return at(DAMAGE, level);
    }

    /**
     * What health, and what heals, is multiplied by at {@code level}, from 1, where it is as defined.
     */
    public static double health(int level) {
        return at(HEALTH, level);
    }

    /**
     * {@code bonus}, defined by an item, as one of {@code level} gives it. A percent or a multiplier never grows: it
     * already is a share of something that does.
     */
    public static Bonus grown(Bonus bonus, int level) {
        var rate = bonus.type() == StatNode.Type.FLAT ? PER_LEVEL.get(bonus.stat()) : null;
        return rate == null ? bonus : bonus.scaled(at(rate, level));
    }

    private static double at(double rate, int level) {
        if (level < 1) throw new IllegalArgumentException("item level " + level + " below 1");
        return Math.pow(rate, level - 1);
    }
}
