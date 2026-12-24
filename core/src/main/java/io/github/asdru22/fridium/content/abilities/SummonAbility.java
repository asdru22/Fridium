package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.PetSpawner;

/**
 * Summons a pet of {@code def} at the caster's side, on the caster's team. A caster has at most one pet of each kind:
 * summoning again sends the old one away.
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
    public void cast(World world, Entity caster, Vector2 target) {
        var at = caster.getComponent(TransformComponent.class);
        if (at.isEmpty()) return;
        world.eachEntity(FollowOwnerComponent.class, (pet, follow) -> {
            if (follow.owner() == caster && follow.def() == def) world.despawn(pet);
        });
        var pos = at.get().pos;
        PetSpawner.spawn(world, def, caster, pos.x, pos.y, pos.z);
    }
}
