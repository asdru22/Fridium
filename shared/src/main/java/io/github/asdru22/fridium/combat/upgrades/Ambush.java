package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Stunning;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Reach;

import java.util.Map;

/**
 * A hook that pulls leaves a trap where its hero took off, which stuns the first foe to step on it for {@code stun}
 * seconds and is gone after {@code waits} seconds, and stuns foes within {@code radius} tiles of where the hero lands as
 * long. One in the middle of a rush or slam is not stunned.
 */
public record Ambush(float stun, float radius, float waits) implements HookUpgrade {
    /**
     * Tiles from the middle of the trap at which a foe steps on it.
     */
    private static final float TRAP = 0.6f;
    /**
     * Seconds the circle of the landing shows.
     */
    private static final float FLASH = 0.3f;
    /**
     * Tiles above or below the hero the landing reaches.
     */
    private static final float HEIGHT = 1.5f;

    @Override
    public void tookOff(World world, Ground level, Entity self, Vector3 from) {
        var trap = AreaFlash.spawn(world, from.x, from.y, TRAP, AreaLook.TRAP, waits)
            .addComponent(TrapComponent.class, new TrapComponent(self, TRAP, Effects.STUNNED, stun));
        // On the floor it stood on, which may be a raised one.
        trap.getComponent(TransformComponent.class).ifPresent(t -> t.pos.z = from.z);
    }

    @Override
    public void landed(World world, Entity self, Vector3 at) {
        AreaFlash.spawn(world, at.x, at.y, radius, AreaLook.TRAP, FLASH)
            .getComponent(TransformComponent.class).ifPresent(t -> t.pos.z = at.z);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (foe != self && Combat.alive(foe) && !HitResolver.allied(self, foe)
                && Reach.within(at, t.pos, radius, HEIGHT)) Stunning.stun(foe, Effects.STUNNED, stun);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("stun", (double) stun, "radius", (double) radius, "waits", (double) waits);
    }
}
