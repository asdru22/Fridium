package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * How actors move through a {@link Ground}, shared by the server's physics and the client's prediction so both agree.
 * Actors are boxes {@link #RADIUS} tiles from their position on each side and {@link #HEIGHT} tall. They walk up a
 * step of at most {@link #STEP_UP} blocks without jumping, fall off higher edges, never enter a tile without a floor for
 * them, and walk under floating blocks when there is room for them, bumping their heads when jumping there.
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
     * {@link Ground#tile} on an axis of {@code size} tiles. What is outside the level counts as the tile right beside
     * it, all of them being alike, so no coordinate however far makes a loop over tiles long or endless.
     */
    private static int tile(float coordinate, int size) {
        return Math.clamp(Ground.tile(coordinate), -1, size);
    }

    /**
     * Height an actor at (f, g) with its feet at {@code h} stands at: the highest floor under its footprint, no higher
     * than {@code h} plus a step it walks up. Inside blocks, as when it appeared there, the highest top under it
     * instead, so it rises out.
     */
    public static float ground(Ground level, float f, float g, float h) {
        float ground = highestFloor(level, f, g, h + STEP_UP + EPSILON);
        if (Float.isNaN(ground)) ground = highestFloor(level, f, g, Float.POSITIVE_INFINITY);
        return Float.isNaN(ground) ? Ground.FLOOR_H : ground;
    }

    /**
     * Height of the highest floor under an actor's footprint at (f, g), at or below height {@code h}, whatever its other
     * tiles are like; NaN for none.
     */
    private static float highestFloor(Ground level, float f, float g, float h) {
        float highest = Float.NEGATIVE_INFINITY;
        int f0 = tile(f - RADIUS, level.width()), f1 = tile(f + RADIUS, level.width());
        int g0 = tile(g - RADIUS, level.height()), g1 = tile(g + RADIUS, level.height());
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                float floor = level.floor(tf, tg, f, g, RADIUS, h);
                if (floor > highest) highest = floor;
            }
        }
        return highest == Float.NEGATIVE_INFINITY ? Float.NaN : highest;
    }

    /**
     * Height of the highest {@link Ground#top ground} under an actor's footprint at (f, g), whatever floats over it: for
     * aiming at a spot, and for what comes down there. Tiles nobody ever stands on are left out.
     */
    public static float highestGround(Ground level, float f, float g) {
        float highest = Float.NEGATIVE_INFINITY;
        int f0 = tile(f - RADIUS, level.width()), f1 = tile(f + RADIUS, level.width());
        int g0 = tile(g - RADIUS, level.height()), g1 = tile(g + RADIUS, level.height());
        for (int tf = f0; tf <= f1; tf++)
            for (int tg = g0; tg <= g1; tg++)
                if (!level.closed(tf, tg)) highest = Math.max(highest, level.top(tf, tg));
        return highest == Float.NEGATIVE_INFINITY ? Ground.FLOOR_H : highest;
    }

    /**
     * Height of the lowest place an actor has room to stand at (f, g): under a bridge or a tree rather than on it. NaN
     * if there is none.
     */
    public static float stand(Ground level, float f, float g) {
        return stand(level, f, g, Float.NEGATIVE_INFINITY);
    }

    /**
     * {@link #stand(Ground, float, float)}, no lower than height {@code from}.
     */
    private static float stand(Ground level, float f, float g, float from) {
        float lowest = Float.NaN;
        // From the top down, floor by floor.
        for (float h = highestFloor(level, f, g, Float.POSITIVE_INFINITY); h >= from; h = highestFloor(level, f, g, h - 2 * EPSILON))
            if (fits(level, f, g, h, 0)) lowest = h;
        return lowest;
    }

    /**
     * Lifts an actor out of the blocks it is in, as when one appeared where it stands: onto the lowest place over it
     * with room for it. Whether it had to, and could; one in no block, or with nowhere to go, stays.
     */
    public static boolean lift(Ground level, Vector3 pos) {
        if (fits(level, pos.x, pos.y, pos.z, STEP_UP)) return false;
        float up = stand(level, pos.x, pos.y, pos.z);
        if (Float.isNaN(up)) return false;
        pos.z = up;
        return true;
    }

    public static boolean onGround(Ground level, Vector3 pos) {
        return pos.z <= ground(level, pos.x, pos.y, pos.z) + EPSILON;
    }

    /**
     * True if an actor with its feet at height h fits at (f, g): a floor on every tile under its footprint, none
     * higher than {@code stepUp} blocks over its feet, and room for its {@link #HEIGHT} above where it would stand.
     */
    public static boolean fits(Ground level, float f, float g, float h, float stepUp) {
        float floor = flooring(level, f, g, h + stepUp + EPSILON, RADIUS);
        if (Float.isNaN(floor)) return false;
        float stand = Math.max(h, floor);
        return headroom(level, f, g, stand, RADIUS) >= stand + HEIGHT - EPSILON;
    }

    /**
     * Height a walker coming from height {@code h} stands at on (f, g), {@code half} tiles kept free to each side of it:
     * at most {@code climb} blocks higher, however much lower. NaN where it does not {@link #fits fit}.
     */
    public static float step(Ground level, float f, float g, float h, float climb, float half) {
        float floor = flooring(level, f, g, h + climb + EPSILON, half);
        return headroom(level, f, g, floor, half) >= floor + HEIGHT - EPSILON ? floor : Float.NaN;
    }

    /**
     * Height of the highest floor at or below height {@code h} under the square {@code half} tiles to each side of
     * (f, g); NaN if one of its tiles has none.
     */
    private static float flooring(Ground level, float f, float g, float h, float half) {
        int f0 = tile(f - half, level.width()), f1 = tile(f + half, level.width());
        int g0 = tile(g - half, level.height()), g1 = tile(g + half, level.height());
        float highest = Float.NEGATIVE_INFINITY;
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                float floor = level.floor(tf, tg, f, g, half, h);
                if (Float.isNaN(floor)) return Float.NaN;
                highest = Math.max(highest, floor);
            }
        }
        return highest;
    }

    /**
     * Height of the lowest block bottom over an actor's footprint at (f, g) with its feet at {@code h}.
     */
    public static float headroom(Ground level, float f, float g, float h) {
        return headroom(level, f, g, h, RADIUS);
    }

    private static float headroom(Ground level, float f, float g, float h, float half) {
        float ceiling = Float.POSITIVE_INFINITY;
        int f0 = tile(f - half, level.width()), f1 = tile(f + half, level.width());
        int g0 = tile(g - half, level.height()), g1 = tile(g + half, level.height());
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                ceiling = Math.min(ceiling, level.ceiling(tf, tg, f, g, half, h + EPSILON));
            }
        }
        return ceiling;
    }

    /**
     * Moves an actor by (df, dg) tiles, one axis at a time so it slides along walls. Returns a bit set of the axes that
     * were blocked: 1 for f, 2 for g. Climbs steps of up to {@link #STEP_UP}.
     */
    public static int slide(Ground level, Vector3 pos, float df, float dg) {
        return slide(level, pos, df, dg, STEP_UP);
    }

    /**
     * {@link #slide(Ground, Vector3, float, float)}, climbing steps of up to {@code stepUp} blocks.
     */
    public static int slide(Ground level, Vector3 pos, float df, float dg, float stepUp) {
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
     * rise, and hitting a wall stops movement along that axis. One that a block appeared around is {@link #lift lifted} first: here,
     * so that the client's prediction does it as the server does. Gravity is up to the caller, before this.
     */
    public static void move(Ground level, Vector3 pos, Vector3 vel, float dt, boolean falls) {
        if (lift(level, pos)) vel.z = Math.max(vel.z, 0);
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
