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
     * Closest {@link #rise} treats a target as, in tiles. It is the height difference over the time to the target, so a
     * target right beside the shooter would launch the projectile nearly straight up or down.
     */
    private static final float MIN_DISTANCE = 1;

    private Launch() {
    }

    /**
     * Where a projectile shot along {@code dir}, a unit vector, by a shooter with its feet at {@code feet} starts.
     */
    public static Vector3 start(Vector3 feet, Vector2 dir) {
        return new Vector3(feet.x + dir.x * AHEAD, feet.y + dir.y * AHEAD, feet.z + HEIGHT);
    }

    /**
     * Upward speed, in tiles per second, of a projectile flying from {@link #start} at {@code speed} along the floor for
     * up to {@code range} tiles.
     * <p>
     * Aimed at a point on a floor, it passes that as high above it as it would on flat ground and flies on: shot at the
     * very point, it would stick in the grass at someone's feet and hit nobody behind them. Aimed at the side of a block or
     * at a creature, it flies exactly there, however high.
     *
     * @param gravity what pulls it down, in tiles per second squared
     * @param flat    its upward speed on flat ground
     */
    public static float rise(Vector3 feet, AimComponent aim, float speed, float range, float gravity, float flat) {
        float distance = Vector2.dst(feet.x, feet.y, aim.target.x, aim.target.y);
        float toTarget = Math.min(Math.max(distance, MIN_DISTANCE), range) - AHEAD;
        if (toTarget <= 0) return flat;
        float seconds = toTarget / speed;
        if (aim.onFloor) return flat + (aim.target.z - feet.z) / seconds;
        return (aim.target.z - feet.z - HEIGHT) / seconds + gravity * seconds / 2;
    }

    /**
     * The velocity that takes a projectile without gravity from {@code from} straight to {@code target}, such as the
     * middle of a creature's hitbox, at {@code speed} tiles per second; zero if it is there already.
     */
    public static Vector3 straightAt(Vector3 from, Vector3 target, float speed) {
        return new Vector3(target).sub(from).nor().scl(speed);
    }
}
