package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

public final class Amulet implements Equippable {
    private static final Source source = new Source.Item("Amulet");

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.MAX_HEALTH, 30, source),
            StatNode.percent(Stat.DAMAGE, -10, source)
        );
    }
}
