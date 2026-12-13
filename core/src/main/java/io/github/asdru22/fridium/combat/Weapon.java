package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.stats.Equippable;

/**
 * An equippable that decides the shape of its attacks. How far they reach and how hard they push come from its
 * stats ({@link io.github.asdru22.fridium.stats.Stat#RANGE}, {@link io.github.asdru22.fridium.stats.Stat#KNOCKBACK}),
 * so other items and effects can change them too.
 */
public interface Weapon extends Equippable {
    AttackShape shape();
}
