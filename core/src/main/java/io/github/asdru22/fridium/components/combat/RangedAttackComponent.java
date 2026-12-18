package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.content.items.ItemDef;

/**
 * Shoots on left click toward the entity's {@link io.github.asdru22.fridium.components.control.AimComponent}, at most as
 * often as its {@link io.github.asdru22.fridium.stats.Stat#ATTACK_SPEED} allows. What it shoots comes from
 * {@code weapon}; how far and how fast it flies, its knockback and its damage come from the entity's
 * {@link StatsComponent} (equip the weapon there too), and the hit kind from its {@link AttackerComponent}. A hero's
 * weapon follows its inventory: {@link io.github.asdru22.fridium.entities.Hero#equipmentChanged} sets it, as for
 * {@link MeleeAttackComponent}.
 */
public final class RangedAttackComponent implements ControlComponent {
    /**
     * A weapon with a {@link ItemDef#projectile}; null when unarmed: no attack.
     */
    public ItemDef weapon;
    /**
     * The cooldown and the click waiting for it.
     */
    public final AttackClock clock = new AttackClock();

    public RangedAttackComponent(ItemDef weapon) {
        this.weapon = weapon;
    }
}
