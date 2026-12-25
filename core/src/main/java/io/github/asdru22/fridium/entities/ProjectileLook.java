package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * Client side: how one kind of projectile looks, named by a {@link ProjectileStyle}. {@link ProjectileSprites} asks it to
 * draw one frame per screen angle, and the replica asks it for any effect or sound when the projectile appears. A new
 * look is a new implementation registered in {@link ProjectileSprites}, with no change to the code that draws
 * projectiles.
 */
public interface ProjectileLook {
    /**
     * Draws the projectile pointing along {@code (dx, dy)}, a unit direction on screen (y up), into the
     * {@code size}x{@code size} frame whose top-left corner is {@code (x0, y0)} in {@code pixmap}, with its middle at
     * the frame's pixel {@code (size / 2, size / 2 - 1)} counted from the top-left.
     */
    void draw(Pixmap pixmap, int x0, int y0, int size, float dx, float dy);

    /**
     * Plays whatever shows the projectile leaving its shooter, such as a flash of particles and a sound, at
     * {@code pos}, flying along {@code dir}, its unit vector on the f and g axes. Nothing by default. Called outside iteration.
     */
    default void launched(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
    }

    /**
     * Plays whatever shows the projectile, and lets it be heard, striking a target, the ground or a wall at {@code pos}, where it was then,
     * flying along {@code dir}, its unit vector on the f and g axes. Nothing by default. Called outside iteration.
     */
    default void impact(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
    }
}
