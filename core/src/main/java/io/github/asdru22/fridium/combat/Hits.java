package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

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
        world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
            if (resolver.canHit(attacker, target)) visit.accept(target, t);
        });
    }

    /**
     * The first entity {@code attacker} may hit now that {@code inShape} accepts.
     */
    public static Optional<Entity> first(World world, HitResolver resolver, Entity attacker,
                                         BiPredicate<Entity, TransformComponent> inShape) {
        return world.find(HealthComponent.class, TransformComponent.class,
            (target, health, t) -> resolver.canHit(attacker, target) && inShape.test(target, t));
    }
}
