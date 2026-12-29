package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Attacks on left click toward the entity's {@link io.github.asdru22.fridium.components.control.AimComponent}, at most as often as its {@link io.github.asdru22.fridium.stats.Stat#ATTACK_SPEED}
 * allows. Every entity
 * with {@link HealthComponent} inside the weapon's shape is hit. The shape comes from {@code weapon}; its reach, the knockback
 * and the damage come from the entity's {@link StatsComponent} (equip the weapon there too), and the hit kind from its
 * {@link AttackerComponent}. A hero's weapon follows its inventory: {@link io.github.asdru22.fridium.entities.Hero#equipmentChanged}
 * sets it.
 */
public final class MeleeAttackComponent implements ControlComponent {
    /**
     * A weapon with a {@link ItemDef#shape}; null when unarmed: no attack.
     */
    public ItemDef weapon;
    /**
     * The cooldown and the click waiting for it.
     */
    public final AttackClock clock = new AttackClock();

    public MeleeAttackComponent(ItemDef weapon) {
        this.weapon = weapon;
    }
}
