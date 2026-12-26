package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;

/**
 * How actors move through a {@link Level}, shared by the server's physics and the client's prediction so both agree.
 * Actors are boxes {@link #RADIUS} tiles from their position on each side and {@link #HEIGHT} tall. They walk up a
 * step of at most {@link #STEP_UP} blocks without jumping, fall off higher edges, never enter a wall, whatever its
 * height, and walk under floating blocks when there is room for them, bumping their heads when jumping there.
 */
public final class Collision {
    /**
     * Blocks an actor climbs on its own: a half block. Higher steps, like a full block, take a jump.
     */
    public static final float STEP_UP = 0.5f;
    /**
     * Half the width of an actor's footprint, in tiles.
     */
    public static final float RADIUS = 0.25f;
    /**
     * Room an actor needs above its feet, in blocks: a gap of one block under a floating one lets it through.
     */
    public static final float HEIGHT = 1;
    /**
     * How far above the ground, in tiles, still counts as standing on it.
     */
    public static final float EPSILON = 1e-3f;

    private Collision() {
    }

    /**
     * {@link Level#tile} on an axis of {@code size} tiles. What is outside the level counts as the tile right beside
     * it, all of them being alike, so no coordinate however far makes a loop over tiles long or endless.
     */
    private static int tile(float coordinate, int size) {
        return Math.clamp(Level.tile(coordinate), -1, size);
    }

    /**
     * Height an actor at (f, g) with its feet at {@code h} stands at: the highest floor under its footprint, no higher
     * than {@code h} plus a step it walks up, walls left out. Inside blocks, as when it appeared there, the highest top
     * under it instead, so it rises out.
     */
    public static float ground(Level level, float f, float g, float h) {
        float ground = Float.NEGATIVE_INFINITY, highest = Float.NEGATIVE_INFINITY;
        int f0 = tile(f - RADIUS, level.width()), f1 = tile(f + RADIUS, level.width());
        int g0 = tile(g - RADIUS, level.height()), g1 = tile(g + RADIUS, level.height());
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (level.solid(tf, tg)) continue;
                highest = Math.max(highest, level.top(tf, tg));
                float floor = level.floor(tf, tg, h + STEP_UP + EPSILON);
                if (!Float.isNaN(floor)) ground = Math.max(ground, floor);
            }
        }
        if (ground == Float.NEGATIVE_INFINITY) ground = highest;
        return ground == Float.NEGATIVE_INFINITY ? Level.FLOOR_H : ground;
    }

    /**
     * Height of the highest top under an actor's footprint at (f, g), whatever is above it: for aiming at a spot.
     */
    public static float highestGround(Level level, float f, float g) {
        return ground(level, f, g, Float.POSITIVE_INFINITY);
    }

    public static boolean onGround(Level level, Vector3 pos) {
        return pos.z <= ground(level, pos.x, pos.y, pos.z) + EPSILON;
    }

    /**
     * True if an actor with its feet at height h fits at (f, g): no wall under its footprint, a floor on every tile
     * no higher than {@code stepUp} blocks over its feet, and room for its {@link #HEIGHT} above where it would stand.
     */
    public static boolean fits(Level level, float f, float g, float h, float stepUp) {
        int f0 = tile(f - RADIUS, level.width()), f1 = tile(f + RADIUS, level.width());
        int g0 = tile(g - RADIUS, level.height()), g1 = tile(g + RADIUS, level.height());
        float stand = h;
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (level.solid(tf, tg)) return false;
                float floor = level.floor(tf, tg, h + stepUp + EPSILON);
                if (Float.isNaN(floor)) return false;
                stand = Math.max(stand, floor);
            }
        }
        return headroom(level, f, g, stand) >= stand + HEIGHT - EPSILON;
    }

    /**
     * Height of the lowest block bottom over an actor's footprint at (f, g) with its feet at {@code h}.
     */
    private static float headroom(Level level, float f, float g, float h) {
        float ceiling = Float.POSITIVE_INFINITY;
        int f0 = tile(f - RADIUS, level.width()), f1 = tile(f + RADIUS, level.width());
        int g0 = tile(g - RADIUS, level.height()), g1 = tile(g + RADIUS, level.height());
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                ceiling = Math.min(ceiling, level.ceiling(tf, tg, h + EPSILON));
            }
        }
        return ceiling;
    }

    /**
     * Moves an actor by (df, dg) tiles, one axis at a time so it slides along walls. Returns a bit set of the axes that
     * were blocked: 1 for f, 2 for g. Climbs steps of up to {@link #STEP_UP}.
     */
    public static int slide(Level level, Vector3 pos, float df, float dg) {
        return slide(level, pos, df, dg, STEP_UP);
    }

    /**
     * {@link #slide(Level, Vector3, float, float)}, climbing steps of up to {@code stepUp} blocks.
     */
    public static int slide(Level level, Vector3 pos, float df, float dg, float stepUp) {
        int blocked = 0;
        if (df != 0) {
            if (fits(level, pos.x + df, pos.y, pos.z, stepUp)) pos.x += df;
            else blocked |= 1;
        }
        if (dg != 0) {
            if (fits(level, pos.x, pos.y + dg, pos.z, stepUp)) pos.y += dg;
            else blocked |= 2;
        }
        return blocked;
    }

    /**
     * Moves an actor by its velocity for {@code dt} seconds, climbing low steps. One rising, as in a jump, climbs none:
     * it clears a step before moving over it, so it lands on top instead of being lifted onto it. One that {@code falls} drops off edges
     * under its own velocity; one that does not sticks to the ground. Landing stops a fall, a block overhead stops a
     * rise, and hitting a wall stops movement along that axis. Gravity is up to the caller, before this.
     */
    public static void move(Level level, Vector3 pos, Vector3 vel, float dt, boolean falls) {
        int blocked = slide(level, pos, vel.x * dt, vel.y * dt, vel.z > 0 ? 0 : STEP_UP);
        if ((blocked & 1) != 0) vel.x = 0;
        if ((blocked & 2) != 0) vel.y = 0;
        float before = pos.z;
        float ceiling = headroom(level, pos.x, pos.y, before);
        pos.z += vel.z * dt;
        if (pos.z + HEIGHT > ceiling) {
            pos.z = Math.max(before, ceiling - HEIGHT);
            vel.z = Math.min(vel.z, 0);
        }
        // From the higher of the two heights, so a fall through a floor in one tick still lands on it.
        float ground = ground(level, pos.x, pos.y, Math.max(before, pos.z));
        if (!falls || pos.z <= ground) {
            pos.z = ground;
            vel.z = Math.max(vel.z, 0);
        }
    }
}
