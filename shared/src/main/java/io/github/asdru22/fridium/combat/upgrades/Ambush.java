package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Stunning;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * A hook that pulls leaves a trap where its hero took off, which stuns the first foe to step on it for {@code stun}
 * seconds and is gone after {@code waits} seconds, and stuns foes within {@code reach} of where the hero lands as
 * long. One in the middle of a rush or slam is not stunned.
 */
public record Ambush(float stun, ReachShape reach, float waits) implements HookUpgrade {
    /**
     * How near the middle of the trap a foe steps on it.
     */
    private static final ReachShape TRAP = new Sphere(0.6f);
    /**
     * Seconds the circle of the landing shows.
     */
    private static final float FLASH = 0.3f;

    @Override
    public void tookOff(World world, Ground level, Entity self, Vector3 from) {
        AreaFlash.spawn(world, from, TRAP.width(), AreaLook.TRAP, waits)
            .addComponent(TrapComponent.class, new TrapComponent(self, TRAP, Effects.STUNNED, stun));
    }

    @Override
    public void landed(World world, Entity self, Vector3 at) {
        AreaFlash.spawn(world, at, reach.width(), AreaLook.TRAP, FLASH);
        var middle = HitboxComponent.middle(self, at);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (foe != self && Combat.alive(foe) && !HitResolver.allied(self, foe)
                && reach.reaches(HitboxComponent.of(foe).gap(middle, t.pos))) Stunning.stun(foe, Effects.STUNNED, stun);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("stun", (double) stun, "radius", (double) reach.width(), "waits", (double) waits);
    }
}
