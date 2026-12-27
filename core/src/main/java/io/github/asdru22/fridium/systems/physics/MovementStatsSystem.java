package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Server side: copies {@link Stat#MOVE_SPEED} into each {@link WasdMovementComponent} and {@link Stat#JUMP_STRENGTH}
 * and {@link Stat#AIR_JUMPS} into each {@link JumpComponent}, so items, skills and effects that change them take hold
 * the same tick.
 * {@link io.github.asdru22.fridium.physics.Movement} reads the components, never the stats, because the client's
 * prediction has only the components. Add it before {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem}.
 */
public final class MovementStatsSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(StatsComponent.class, WasdMovementComponent.class,
            (e, stats, walk) -> walk.speed = Combat.stat(e, Stat.MOVE_SPEED));
        world.eachEntity(StatsComponent.class, JumpComponent.class,
            (e, stats, jump) -> {
                jump.speed = Combat.stat(e, Stat.JUMP_STRENGTH);
                jump.airJumps = Math.round(Combat.stat(e, Stat.AIR_JUMPS));
            });
    }
}
