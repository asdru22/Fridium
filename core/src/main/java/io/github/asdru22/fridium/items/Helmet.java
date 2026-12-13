package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

public final class Helmet implements Item {
    private static final Source source = new Source.Item("Helmet");

    @Override
    public String id() {
        return "helmet";
    }

    @Override
    public String name() {
        return "Iron Helmet";
    }

    @Override
    public ItemType type() {
        return ItemType.HELMET;
    }

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.DEFENSE, 2, source),
            StatNode.flat(Stat.MAX_HEALTH, 10, source)
        );
    }
}
