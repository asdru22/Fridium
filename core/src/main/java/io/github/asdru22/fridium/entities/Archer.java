package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.abilities.LightBeamAbility;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;

/**
 * A player character that shoots arrows toward the mouse on left click. Frailer than the {@link Warrior}. Casts
 * {@link ArrowRainAbility} with right, right, right and {@link LightBeamAbility} with
 * right, left, left, once the skill tree unlocks them.
 */
public final class Archer {
    private Archer() {
    }

    /**
     * Spawns an archer with the starting items.
     */
    public static Entity spawn(World world, float f, float g, SkillsComponent skills) {
        return spawn(world, f, g, skills, InventoryComponent.starter(HeroClass.ARCHER));
    }

    /**
     * Spawns an archer with the skills the player has unlocked so far and their items. It casts nothing until its
     * skills grant it, and cannot shoot without a bow equipped.
     */
    public static Entity spawn(World world, float f, float g, SkillsComponent skills, InventoryComponent inventory) {
        var stats = new StatsComponent()
            .with(Stat.MAX_HEALTH, 70)
            .with(Stat.DAMAGE, 8)
            .with(Stat.CRIT_CHANCE, 0.3)
            .with(Stat.CRIT_MULTIPLIER, 2)
            .with(Stat.MAX_MANA, 100)
            .with(Stat.MANA_REGEN, 5);
        // The bow's stats set how far arrows fly, how hard they push and how fast they are shot.
        inventory.apply(stats);
        var abilities = new AbilitiesComponent();
        skills.apply(stats, abilities);
        return Hero.spawn(world, "archer", stats, inventory, new AttackerComponent(Hit.Kind.RANGED), f, g)
            // Arrows fly at 16 tiles per second.
            .addComponent(RangedAttackComponent.class, new RangedAttackComponent(16))
            .addComponent(AbilitiesComponent.class, abilities)
            .addComponent(SkillsComponent.class, skills);
    }
}
