package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.BiConsumer;

/**
 * Finding who an attack can hit, shared by melee swings, dashes and projectiles. A target is any entity with
 * {@link HealthComponent} and {@link TransformComponent} that the {@link HitResolver} lets the attacker hit: allies are
 * never found, so arrows fly through them and swings and splashes leave them be.
 */
public final class Hits {
    private Hits() {
    }

    /**
     * Calls {@code visit} with every entity {@code attacker} may hit now and its transform.
     */
    public static void eachTarget(World world, HitResolver resolver, Entity attacker,
                                  BiConsumer<Entity, TransformComponent> visit) {
        eachTarget(world, resolver, attacker, attacker, visit);
    }

    /**
     * {@link #eachTarget(World, HitResolver, Entity, BiConsumer)} for hits whose invulnerability frames count for
     * {@code source} ({@link HitResolver#canHit(Entity, Entity, Entity)}).
     */
    public static void eachTarget(World world, HitResolver resolver, Entity attacker, Entity source,
                                  BiConsumer<Entity, TransformComponent> visit) {
        world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
            if (resolver.canHit(attacker, source, target)) visit.accept(target, t);
        });
    }
}
