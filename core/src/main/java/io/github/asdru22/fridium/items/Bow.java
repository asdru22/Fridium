package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * Shoots arrows: {@link Stat#RANGE} is how far they fly, {@link Stat#KNOCKBACK} how hard they push and
 * {@link Stat#ATTACK_SPEED} how many are shot per second.
 */
public final class Bow implements Item {
    private static final Source source = new Source.Item("Bow");

    @Override
    public String id() {
        return "bow";
    }

    @Override
    public String name() {
        return "Bow";
    }

    @Override
    public ItemType type() {
        return ItemType.BOW;
    }

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.RANGE, 7, source),
            StatNode.flat(Stat.KNOCKBACK, 0.2, source),
            StatNode.flat(Stat.ATTACK_SPEED, 1.2, source)
        );
    }
}
