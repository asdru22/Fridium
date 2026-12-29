package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Whom a dash hits, and when: each one it passes, or all those around where it lands. Held by its {@link DashComponent},
 * one instance per dash, so it may keep count of whom it hit. Implementations are in {@code combat/dashes/}. Server side:
 * {@link io.github.asdru22.fridium.systems.ability.DashSystem} calls the hooks outside {@link World} iteration, so they
 * may spawn entities.
 */
public interface DashHits {
    /**
     * {@code self}, now {@code at}, is about to move on. Called every tick of the dash, the first included.
     */
    default void moving(World world, HitResolver hits, Entity self, DashComponent dash, Vector3 at) {
    }

    /**
     * The dash of {@code self}, still alive, is over and it stands {@code at}. {@code self} has no {@link DashComponent}
     * any more.
     */
    default void ended(World world, HitResolver hits, Entity self, DashComponent dash, Vector3 at) {
    }
}
