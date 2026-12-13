package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.abilities.DashAbility;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.Amulet;
import io.github.asdru22.fridium.items.Sword;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;

/**
 * A player character that swings a sword on left click. Casts {@link DashAbility} with right, right, right.
 */
public final class Warrior {
    private Warrior() {
    }

    public static Entity spawn(World world, float f, float g) {
        var stats = new StatsComponent()
            .with(Stat.MAX_HEALTH, 100)
            .with(Stat.DAMAGE, 10)
            .with(Stat.CRIT_CHANCE, 0.2)
            .with(Stat.CRIT_MULTIPLIER, 2)
            .with(Stat.MAX_MANA, 100)
            .with(Stat.MANA_REGEN, 5);
        stats.equip(new Amulet());
        // The weapon decides the attack's shape; its stats set the range, knockback and attack speed.
        var sword = new Sword();
        stats.equip(sword);
        return Hero.spawn(world, NetKind.WARRIOR, stats, new AttackerComponent(Hit.Kind.MELEE), f, g)
            // For a pierce, use new Spear() here and in the stats above.
            .addComponent(MeleeAttackComponent.class, new MeleeAttackComponent(sword))
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent().bind("RRR", new DashAbility()));
    }
}
