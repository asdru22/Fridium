package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Stunning;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;

/**
 * Server side: springs each {@link TrapComponent} on the first foe that steps on it and can be stunned
 * ({@link Stunning#stun}): one in the middle of a rush passes, and the trap stays for it. Add it after
 * {@link io.github.asdru22.fridium.systems.physics.PhysicsSystem}, which moves them there.
 */
public final class TrapSystem implements GameSystem {
    /**
     * Tiles a foe's feet may be over or under a trap: more than a mob hops, less than a floor above or below.
     */
    private static final float HEIGHT = 1.5f;

    private final HitResolver hits;

    public TrapSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(TrapComponent.class, TransformComponent.class, (e, trap, at) -> {
            var caught = world.find(HealthComponent.class, TransformComponent.class, (foe, health, t) ->
                hits.canFollowUp(trap.owner(), foe) && Reach.within(at.pos, t.pos, trap.radius(), HEIGHT)
                    && Stunning.stun(foe, trap.stun(), trap.seconds()));
            if (caught.isPresent()) world.despawn(e);
        });
    }
}
