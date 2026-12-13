package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * A 120-degree sweep.
 */
public final class Sword implements Item, Weapon {
    private static final Source source = new Source.Item("Sword");
    private static final AttackShape shape = new AttackShape.Arc(120);

    @Override
    public String id() {
        return "sword";
    }

    @Override
    public String name() {
        return "Sword";
    }

    @Override
    public ItemType type() {
        return ItemType.SWORD;
    }

    @Override
    public Source source() {
        return source;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.RANGE, 1.5, source),
            StatNode.flat(Stat.KNOCKBACK, 0.4, source),
            // A swing every 0.83 s.
            StatNode.flat(Stat.ATTACK_SPEED, 1.2, source)
        );
    }

    @Override
    public AttackShape shape() {
        return shape;
    }
}
