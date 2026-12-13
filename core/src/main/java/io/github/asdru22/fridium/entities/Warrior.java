package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.abilities.DashAbility;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;

/**
 * A player character that swings a sword on left click. Casts {@link DashAbility} with right, right, right.
 */
public final class Warrior {
    private Warrior() {
    }

    /**
     * Spawns a warrior with the starting items.
     */
    public static Entity spawn(World world, float f, float g, SkillsComponent skills) {
        return spawn(world, f, g, skills, InventoryComponent.starter(HeroClass.WARRIOR));
    }

    /**
     * Spawns a warrior with the skills the player has unlocked so far and their items. It casts nothing until its
     * skills grant it, and cannot attack without a weapon equipped.
     */
    public static Entity spawn(World world, float f, float g, SkillsComponent skills, InventoryComponent inventory) {
        var stats = new StatsComponent()
            .with(Stat.MAX_HEALTH, 100)
            .with(Stat.DAMAGE, 10)
            .with(Stat.CRIT_CHANCE, 0.2)
            .with(Stat.CRIT_MULTIPLIER, 2)
            .with(Stat.MAX_MANA, 100)
            .with(Stat.MANA_REGEN, 5);
        // The weapon decides the attack's shape; its stats set the range, knockback and attack speed.
        inventory.apply(stats);
        var abilities = new AbilitiesComponent();
        skills.apply(stats, abilities);
        return Hero.spawn(world, "warrior", stats, inventory, new AttackerComponent(Hit.Kind.MELEE), f, g)
            .addComponent(MeleeAttackComponent.class, new MeleeAttackComponent(inventory.weapon()))
            .addComponent(AbilitiesComponent.class, abilities)
            .addComponent(SkillsComponent.class, skills);
    }
}
