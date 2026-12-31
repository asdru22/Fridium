package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Strength;

/**
 * Summons a pet of {@code def} at the caster's side, on the caster's team. A caster has one pet of each kind, more with
 * {@link io.github.asdru22.fridium.stats.Stat#PET_COUNT}: summoning one too many sends the oldest away.
 *
 * @param id       unique, sent over the network
 * @param baseCost mana it takes
 * @param def      the pet it summons
 */
public record SummonAbility(String id, double baseCost, PetDef def) implements Ability {
    @Override
    public double manaCost(StatsComponent stats) {
        return baseCost;
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        var at = caster.getComponent(TransformComponent.class);
        if (at.isEmpty()) return;
        var pos = at.get().pos;
        PetSpawner.replace(world, def, caster, new Strength(Combat.strength(caster).damage(), 1), pos.x, pos.y, pos.z);
    }
}
