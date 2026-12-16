package io.github.asdru22.fridium.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Something a character casts with a click combo, paying {@link #manaCost()} from its mana.
 */
public interface Ability {
    /**
     * Unique; what the server sends, so the client names the ability itself.
     */
    String id();

    String name();

    double manaCost();

    /**
     * Casts the ability. {@code target} is the floor point under the cursor, on the f and g axes. Called outside
     * {@link World} iteration, so it may spawn entities.
     */
    void cast(World world, Entity caster, Vector2 target);
}
