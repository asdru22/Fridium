package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Stunning;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: springs each {@link TrapComponent} on the first foe that steps on it and can be stunned
 * ({@link Stunning#stun}): one in the middle of a rush passes, and the trap stays for it. Add it after
 * {@link io.github.asdru22.fridium.systems.physics.PhysicsSystem}, which moves them there.
 */
public final class TrapSystem implements GameSystem {

    private final HitResolver hits;

    public TrapSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(TrapComponent.class, TransformComponent.class, (e, trap, at) -> {
            var caught = world.find(HealthComponent.class, TransformComponent.class, (foe, health, t) ->
                hits.canFollowUp(trap.owner(), foe) && trap.reach().reaches(HitboxComponent.of(foe).gap(at.pos, t.pos))
                    && Stunning.stun(foe, trap.stun(), trap.seconds()));
            if (caught.isPresent()) world.despawn(e);
        });
    }
}
