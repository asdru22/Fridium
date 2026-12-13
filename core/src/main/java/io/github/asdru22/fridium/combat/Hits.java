package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 * Finding who an attack can hit and landing hits on them, shared by melee swings, dashes, arrows and enemies. A target
 * is any entity with {@link HealthComponent} and {@link TransformComponent} that is not the attacker, not dead and not
 * {@link Combat#invulnerable}. {@link Combat#land} only changes components, so hits land while iterating; a target hit
 * once is invulnerable for the rest of the iteration.
 */
public final class Hits {
    private Hits() {
    }

    /**
     * Whether {@code attacker} may hit {@code target} now.
     */
    public static boolean hittable(Entity attacker, Entity target) {
        return target != attacker
            && target.getComponent(HealthComponent.class).map(h -> !h.isDead()).orElse(false)
            && !Combat.invulnerable(target);
    }

    /**
     * Calls {@code visit} with every entity {@code attacker} may hit now and its transform.
     */
    public static void eachTarget(World world, Entity attacker, BiConsumer<Entity, TransformComponent> visit) {
        world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
            if (hittable(attacker, target)) visit.accept(target, t);
        });
    }

    /**
     * The first entity {@code attacker} may hit now that {@code inShape} accepts.
     */
    public static Optional<Entity> first(World world, Entity attacker, BiPredicate<Entity, TransformComponent> inShape) {
        return world.find(HealthComponent.class, TransformComponent.class,
            (target, health, t) -> hittable(attacker, target) && inShape.test(target, t));
    }

    /**
     * Lands {@code hit} on {@code target} through {@link Combat#land}, pushing it {@code knockback} tiles along
     * {@code away}, and logs it under {@code source}, such as "melee" or "arrow".
     */
    public static void land(String source, Entity target, Hit hit, Vector2 away, float knockback) {
        Combat.land(target, hit, away, knockback);
        target.getComponent(HealthComponent.class).ifPresent(health -> Gdx.app.log("Combat",
            "%s hit %.1f%s, target health %.1f"
                .formatted(source, hit.amount(), hit.crit() ? " (crit)" : "", health.current())));
    }
}
