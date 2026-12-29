package io.github.asdru22.fridium.combat.spawn;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.HopComponent;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;

/**
 * Server side: turns a {@link PetDef} into a pet of {@code owner}, on the owner's team: it chases foes near it, strikes
 * them in melee, as hard as the level of the weapon its owner wore when it came makes it, and follows its owner
 * otherwise. It drops no loot. Same {@link Creature} body as an enemy, so clients
 * draw it like one, with a health bar in its team's colour.
 */
public final class PetSpawner {
    /**
     * Pets hop the same steps as enemies, so they keep up with an owner who jumps a block.
     */
    private static final float HOP_SPEED = 9, MAX_STEP = 1;
    /**
     * Tiles from a foe where a pet stops to strike.
     */
    private static final float STOP_DISTANCE = 0.8f;
    /**
     * Tiles past its aggro range a foe must get before the pet gives up on it.
     */
    private static final float LOSE_MARGIN = 2;

    private PetSpawner() {
    }

    /**
     * Spawns {@code def} at {@code f}, {@code g}, {@code h} for {@code owner}, with the health it is defined with. Call
     * outside {@link World} iteration.
     */
    public static Entity spawn(World world, PetDef def, Entity owner, float f, float g, float h) {
        return spawn(world, def, owner, new Strength(Combat.strength(owner).damage(), 1), f, g, h);
    }

    /**
     * Like {@link #spawn}, in place of the pet of that kind {@code owner} already has: an owner has at most one of each.
     *
     * @param strength what its damage and its health are multiplied by
     */
    public static Entity replace(World world, PetDef def, Entity owner, Strength strength, float f, float g, float h) {
        world.eachEntity(FollowOwnerComponent.class, (pet, follow) -> {
            if (follow.owner() == owner && follow.def() == def) world.despawn(pet);
        });
        return spawn(world, def, owner, strength, f, g, h);
    }

    private static Entity spawn(World world, PetDef def, Entity owner, Strength strength, float f, float g, float h) {
        var stats = def.stats().newStats();
        stats.with(Stat.DAMAGE, stats.value(Stat.DAMAGE) * strength.damage())
            .with(Stat.MAX_HEALTH, stats.value(Stat.MAX_HEALTH) * strength.heal());
        var pet = Creature.spawn(world, def.look(), stats, new EffectsComponent(), FacingComponent.Direction.DOWN_RIGHT,
                f, g, h)
            .addComponent(HopComponent.class, new HopComponent(HOP_SPEED, MAX_STEP))
            .addComponent(ChaseAIComponent.class, new ChaseAIComponent(def.speed(), def.aggroRange(),
                Math.min(def.aggroRange() + LOSE_MARGIN, def.leash()), STOP_DISTANCE))
            .addComponent(FollowOwnerComponent.class, new FollowOwnerComponent(owner, def, def.leash()))
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
            .addComponent(StrikeComponent.class, new StrikeComponent(def.strike()));
        owner.getComponent(TeamComponent.class).ifPresent(team -> pet.addComponent(TeamComponent.class, team));
        return pet;
    }
}
