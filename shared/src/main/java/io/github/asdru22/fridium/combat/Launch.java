package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.control.AimComponent;

/**
 * Where projectiles leave their shooter and how they are pointed at a target higher or lower than it: shared by
 * weapons, abilities, artefacts, totems and enemies, so all of them hit what they are aimed at.
 */
public final class Launch {
    /**
     * Tiles above the shooter's feet that projectiles leave from.
     */
    public static final float HEIGHT = 0.6f;
    /**
     * How far ahead of the shooter, along the aim, projectiles start, in tiles. Starting on the shooter's own spot would
     * tie their draw depth, putting the projectile in front even when shot away from the camera.
     */
    public static final float AHEAD = 0.35f;
    /**
     * Tiles above a target's feet that shots at a creature aim at.
     */
    private static final float AIM_HEIGHT = 0.4f;
    /**
     * Closest {@link #tilt} treats a target as, in tiles. The tilt is the height difference over the time to the target,
     * so a target right beside the shooter would launch the projectile nearly straight up or down.
     */
    private static final float MIN_TILT_DISTANCE = 1;

    private Launch() {
    }

    /**
     * Where a projectile shot along {@code dir}, a unit vector, by a shooter with its feet at {@code feet} starts.
     */
    public static Vector3 start(Vector3 feet, Vector2 dir) {
        return new Vector3(feet.x + dir.x * AHEAD, feet.y + dir.y * AHEAD, feet.z + HEIGHT);
    }

    /**
     * Upward speed, in tiles per second, to add to a projectile flying at {@code speed} along the floor for up to
     * {@code range} tiles from {@link #start}, so it passes the point {@code aim} is at as high above the ground there as
     * it would on flat ground, instead of flying over it or into it.
     */
    public static float tilt(Vector3 feet, AimComponent aim, float speed, float range) {
        float distance = Vector2.dst(feet.x, feet.y, aim.target.x, aim.target.y);
        float toTarget = Math.min(Math.max(distance, MIN_TILT_DISTANCE), range) - AHEAD;
        return toTarget > 0 ? (aim.ground - feet.z) / (toTarget / speed) : 0;
    }

    /**
     * The velocity that takes a projectile without gravity from {@code from} straight to the middle of a creature with
     * its feet at {@code target}, at {@code speed} tiles per second; zero if it is there already.
     */
    public static Vector3 straightAt(Vector3 from, Vector3 target, float speed) {
        return new Vector3(target.x, target.y, target.z + AIM_HEIGHT).sub(from).nor().scl(speed);
    }
}
