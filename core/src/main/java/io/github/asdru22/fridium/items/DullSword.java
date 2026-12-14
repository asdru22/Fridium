package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/**
 * A 120-degree sweep.
 */
public final class DullSword implements Item, Weapon {
    private static final AttackShape shape = new AttackShape.Arc(120);

    @Override
    public String id() {
        return "dull_sword";
    }

    @Override
    public String name() {
        return "Dull Sword";
    }

    @Override
    public ItemType type() {
        return ItemType.SWORD;
    }

    @Override
    public StatNode stats() {
        return StatNode.of(
            StatNode.flat(Stat.RANGE, 1.5, source()),
            StatNode.flat(Stat.KNOCKBACK, 0.4, source()),
            // A swing every 0.83 s.
            StatNode.flat(Stat.ATTACK_SPEED, 1.2, source())
        );
    }

    @Override
    public AttackShape shape() {
        return shape;
    }
}
