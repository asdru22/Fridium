package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * What a hit does to the foes around whoever it hit. A {@link Perk} hears of the hit without the world, so it leaves
 * one in the target's {@link io.github.asdru22.fridium.components.combat.AftermathComponent}, and
 * {@link io.github.asdru22.fridium.systems.combat.AftermathSystem} finds those around it later in the same tick.
 */
public interface Aftermath {
    /**
     * Whose hit it was: its foes are reached.
     */
    Entity by();

    /**
     * How far from the middle of whoever was hit it reaches.
     */
    ReachShape area();

    /**
     * Reaches {@code foe}, which stands at {@code at}; whoever was hit stands at {@code center} and is not reached
     * itself. May not spawn anything, as the world is being iterated.
     */
    void reach(HitResolver hits, Entity foe, Vector3 at, Vector3 center);
}
