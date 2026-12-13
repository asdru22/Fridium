package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

public final class Amulet implements Item {
    private static final Source source = new Source.Item("Amulet");

    @Override
    public String id() {
        return "amulet";
    }

    @Override
    public String name() {
        return "Amulet";
    }

    @Override
    public ItemType type() {
        return ItemType.AMULET;
    }

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.MAX_HEALTH, 30, source),
            StatNode.percent(Stat.DAMAGE, 40, source)
        );
    }
}
