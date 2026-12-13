package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

public final class Chestplate implements Item {
    private static final Source source = new Source.Item("Chestplate");

    @Override
    public String id() {
        return "chestplate";
    }

    @Override
    public String name() {
        return "Iron Chestplate";
    }

    @Override
    public ItemType type() {
        return ItemType.CHESTPLATE;
    }

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.DEFENSE, 4, source),
            StatNode.flat(Stat.MAX_HEALTH, 25, source)
        );
    }
}
