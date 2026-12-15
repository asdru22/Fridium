package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.HopComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Server side: turns a {@link PetDef} into a pet of {@code owner}, on the owner's team: it chases foes near it, strikes
 * them in melee and follows its owner otherwise. It drops no loot. Clients draw it like an enemy, from the strip named
 * in its {@link NetKindComponent}, with a health bar in its team's colour.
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
     * Spawns {@code def} at {@code f}, {@code g}, {@code h} for {@code owner}. Call outside {@link World} iteration.
     */
    public static Entity spawn(World world, PetDef def, Entity owner, float f, float g, float h) {
        var stats = def.newStats();
        var pet = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(Hero.GRAVITY))
            .addComponent(HopComponent.class, new HopComponent(HOP_SPEED, MAX_STEP))
            .addComponent(ChaseAIComponent.class, new ChaseAIComponent(def.speed(), def.aggroRange(),
                Math.min(def.aggroRange() + LOSE_MARGIN, def.leash()), STOP_DISTANCE))
            .addComponent(FollowOwnerComponent.class, new FollowOwnerComponent(owner, def, def.leash()))
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_RIGHT))
            .addComponent(StatsComponent.class, stats)
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
            .addComponent(StrikeComponent.class, new StrikeComponent(def.strike()))
            .addComponent(HealthComponent.class, new HealthComponent(stats.value(Stat.MAX_HEALTH)))
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ACTOR, def.look().name()));
        owner.getComponent(TeamComponent.class).ifPresent(team -> pet.addComponent(TeamComponent.class, team));
        return pet;
    }
}
