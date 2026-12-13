package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: a projectile struck a target, the ground or a wall this tick, on its own short-lived entity.
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem} spawns it;
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem} sends it to clients, which show the projectile look's
 * impact effect, and despawns it.
 *
 * @param look name of the projectile's look, such as {@code "laser"}
 * @param pos  where the projectile was, in tiles
 * @param dir  unit vector of its flight, on the f and g axes
 */
public record ImpactComponent(String look, Vector3 pos, Vector2 dir) implements Component {
}
