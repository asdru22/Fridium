package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

public final class Boots implements Item {
    private static final Source source = new Source.Item("Boots");

    @Override
    public String id() {
        return "boots";
    }

    @Override
    public String name() {
        return "Leather Boots";
    }

    @Override
    public ItemType type() {
        return ItemType.BOOTS;
    }

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.DEFENSE, 1, source),
            StatNode.flat(Stat.DODGE_CHANCE, 0.05, source)
        );
    }
}
