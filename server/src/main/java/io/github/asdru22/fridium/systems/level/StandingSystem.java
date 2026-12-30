package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.BlockEvents;

/**
 * Server side: tells the blocks under the feet of everyone alive that they are stood on
 * ({@link io.github.asdru22.fridium.content.blocks.behaviour.StoodOn}), every tick. Add it after
 * {@link io.github.asdru22.fridium.systems.physics.PhysicsSystem}, which says where everyone is.
 */
public final class StandingSystem implements GameSystem {
    private final BlockEvents blocks;
    private final HitResolver hits;

    public StandingSystem(BlockEvents blocks, HitResolver hits) {
        this.blocks = blocks;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(HealthComponent.class, TransformComponent.class, (who, health, at) -> {
            if (Combat.alive(who)) blocks.stoodOn(world, hits, who, at.pos);
        });
    }
}
