package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Server side: an electric wire near the ground that hurts the foes of its owner who touch it, on an entity of its own
 * with a {@link io.github.asdru22.fridium.components.physics.TransformComponent} at its middle.
 * {@link io.github.asdru22.fridium.systems.ability.WireSystem} runs it.
 */
public final class WireComponent implements Component {
    public final Entity owner;
    /**
     * What it deals to a foe each time.
     */
    public final Hit hit;
    /**
     * The points on the ground it runs between, in order, with nothing in its way.
     */
    public final List<Vector3> corners;
    /**
     * Seconds until it is gone.
     */
    public float left;
    /**
     * Seconds until it hurts a foe again, for each it hurt a moment ago, whether that one still touches it or not.
     */
    public final Map<Entity, Float> waits = new HashMap<>();

    public WireComponent(Entity owner, Hit hit, List<Vector3> corners, float seconds) {
        this.owner = owner;
        this.hit = hit;
        this.corners = corners;
        this.left = seconds;
    }
}
