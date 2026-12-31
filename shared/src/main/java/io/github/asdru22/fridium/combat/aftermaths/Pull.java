package io.github.asdru22.fridium.combat.aftermaths;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Aftermath;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * Pulls foes {@code distance} tiles toward whoever was hit, never past it. What no hit pushes, such as a boss, stays
 * where it is ({@link ImmovableComponent}).
 */
public record Pull(Entity by, ReachShape area, float distance) implements Aftermath {
    @Override
    public void reach(HitResolver hits, Entity foe, Vector3 at, Vector3 center) {
        if (foe.hasComponent(ImmovableComponent.class)) return;
        var toward = new Vector2(center.x - at.x, center.y - at.y);
        foe.getOrAdd(KnockbackComponent.class, KnockbackComponent::new).push(toward, Math.min(distance, toward.len()));
    }
}
