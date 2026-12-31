package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * How actors move through a {@link Ground}, shared by the server's physics and the client's prediction so both agree.
 * An actor is as large as its {@link Hitbox}: a circle on the floor, so it gets round an outer corner it slides along,
 * and as tall as that. Actors walk up a step of at most {@link #STEP_UP} blocks without jumping, fall off higher edges,
 * never enter a tile without a floor for them, and walk under floating blocks when there is room for them, bumping their
 * heads when jumping there.
 */
public final class Collision {
    /**
     * Blocks an actor climbs on its own: a half block. Higher steps, like a full block, take a jump.
     */
    public static final float STEP_UP = 0.5f;
    /**
     * How far above the ground, in tiles, still counts as standing on it.
     */
    public static final float EPSILON = 1e-3f;
    /**
     * Ways aside looked at to get round a corner, evenly up to as far as the actor moves.
     */
    private static final int ASIDE = 4;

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
     * Whether the footprint of {@code body} at (f, g) touches tile ({@code tf}, {@code tg}), one of the square around it.
     * A tile at a corner of that square may be out of its reach: every loop over the square asks this, or whoever passes
     * such a corner is stopped by nothing one can see. What is outside the level goes on without end, as in {@link #tile}.
     */
    static boolean touches(Ground level, Hitbox body, float f, float g, int tf, int tg) {
        return Ground.reaches(Math.clamp(f, -1f, level.width()) - tf, Math.clamp(g, -1f, level.height()) - tg,
            body.radius(), 0.5f);
    }

    /**
     * Height an actor at (f, g) with its feet at {@code h} stands at: the highest floor under its footprint, no higher
     * than {@code h} plus a step it walks up. Inside blocks, as when it appeared there, the highest top under it
     * instead, so it rises out.
     */
    public static float ground(Ground level, Hitbox body, float f, float g, float h) {
        float ground = highestFloor(level, body, f, g, h + STEP_UP + EPSILON);
        if (Float.isNaN(ground)) ground = highestFloor(level, body, f, g, Float.POSITIVE_INFINITY);
        return Float.isNaN(ground) ? Ground.FLOOR_H : ground;
    }

    /**
     * Height of the highest floor under an actor's footprint at (f, g), at or below height {@code h}, whatever its other
     * tiles are like; NaN for none.
     */
    private static float highestFloor(Ground level, Hitbox body, float f, float g, float h) {
        float highest = Float.NEGATIVE_INFINITY;
        int f0 = tile(f - body.radius(), level.width()), f1 = tile(f + body.radius(), level.width());
        int g0 = tile(g - body.radius(), level.height()), g1 = tile(g + body.radius(), level.height());
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (!touches(level, body, f, g, tf, tg)) continue;
                float floor = level.floor(tf, tg, f, g, body.radius(), h);
                if (floor > highest) highest = floor;
            }
        }
        return highest == Float.NEGATIVE_INFINITY ? Float.NaN : highest;
    }

    /**
     * Height of the highest {@link Ground#top ground} under an actor's footprint at (f, g), whatever floats over it: for
     * aiming at a spot, and for what comes down there. Tiles nobody ever stands on are left out.
     */
    public static float highestGround(Ground level, Hitbox body, float f, float g) {
        float highest = Float.NEGATIVE_INFINITY;
        int f0 = tile(f - body.radius(), level.width()), f1 = tile(f + body.radius(), level.width());
        int g0 = tile(g - body.radius(), level.height()), g1 = tile(g + body.radius(), level.height());
        for (int tf = f0; tf <= f1; tf++)
            for (int tg = g0; tg <= g1; tg++)
                if (touches(level, body, f, g, tf, tg) && !level.closed(tf, tg))
                    highest = Math.max(highest, level.top(tf, tg));
        return highest == Float.NEGATIVE_INFINITY ? Ground.FLOOR_H : highest;
    }

    /**
     * Height of the lowest place an actor has room to stand at (f, g): under a bridge or a tree rather than on it. NaN
     * if there is none.
     */
    public static float stand(Ground level, Hitbox body, float f, float g) {
        return stand(level, body, f, g, Float.NEGATIVE_INFINITY);
    }

    /**
     * {@link #stand(Ground, Hitbox, float, float)}, no lower than height {@code from}.
     */
    private static float stand(Ground level, Hitbox body, float f, float g, float from) {
        float lowest = Float.NaN;
        // From the top down, floor by floor.
        for (float h = highestFloor(level, body, f, g, Float.POSITIVE_INFINITY); h >= from; h = highestFloor(level, body, f, g, h - 2 * EPSILON))
            if (fits(level, body, f, g, h, 0)) lowest = h;
        return lowest;
    }

    /**
     * Lifts an actor out of the blocks it is in, as when one appeared where it stands: onto the lowest place over it
     * with room for it. Whether it had to, and could; one in no block, or with nowhere to go, stays.
     */
    public static boolean lift(Ground level, Hitbox body, Vector3 pos) {
        if (fits(level, body, pos.x, pos.y, pos.z, STEP_UP)) return false;
        float up = stand(level, body, pos.x, pos.y, pos.z);
        if (Float.isNaN(up)) return false;
        pos.z = up;
        return true;
    }

    public static boolean onGround(Ground level, Hitbox body, Vector3 pos) {
        return pos.z <= ground(level, body, pos.x, pos.y, pos.z) + EPSILON;
    }

    /**
     * True if an actor with its feet at height h fits at (f, g): a floor on every tile under its footprint, none
     * higher than {@code stepUp} blocks over its feet, and room for its height above where it would stand.
     */
    public static boolean fits(Ground level, Hitbox body, float f, float g, float h, float stepUp) {
        float floor = flooring(level, body, f, g, h + stepUp + EPSILON);
        if (Float.isNaN(floor)) return false;
        float stand = Math.max(h, floor);
        return headroom(level, body, f, g, stand) >= stand + body.height() - EPSILON;
    }

    /**
     * Height a walker coming from height {@code h} stands at on (f, g): at most {@code climb} blocks higher, however
     * much lower. NaN where it does not {@link #fits fit}.
     */
    public static float step(Ground level, Hitbox body, float f, float g, float h, float climb) {
        float floor = flooring(level, body, f, g, h + climb + EPSILON);
        return headroom(level, body, f, g, floor) >= floor + body.height() - EPSILON ? floor : Float.NaN;
    }

    /**
     * Height of the highest floor at or below height {@code h} under an actor's footprint at (f, g); NaN if one of the
     * tiles it touches has none.
     */
    private static float flooring(Ground level, Hitbox body, float f, float g, float h) {
        int f0 = tile(f - body.radius(), level.width()), f1 = tile(f + body.radius(), level.width());
        int g0 = tile(g - body.radius(), level.height()), g1 = tile(g + body.radius(), level.height());
        float highest = Float.NEGATIVE_INFINITY;
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (!touches(level, body, f, g, tf, tg)) continue;
                float floor = level.floor(tf, tg, f, g, body.radius(), h);
                if (Float.isNaN(floor)) return Float.NaN;
                highest = Math.max(highest, floor);
            }
        }
        return highest;
    }

    /**
     * Height of the lowest block bottom over an actor's footprint at (f, g) with its feet at {@code h}.
     */
    public static float headroom(Ground level, Hitbox body, float f, float g, float h) {
        float ceiling = Float.POSITIVE_INFINITY;
        int f0 = tile(f - body.radius(), level.width()), f1 = tile(f + body.radius(), level.width());
        int g0 = tile(g - body.radius(), level.height()), g1 = tile(g + body.radius(), level.height());
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (!touches(level, body, f, g, tf, tg)) continue;
                ceiling = Math.min(ceiling, level.ceiling(tf, tg, f, g, body.radius(), h + EPSILON));
            }
        }
        return ceiling;
    }

    /**
     * Moves an actor by (df, dg) tiles, one axis at a time so it slides along walls. One that only brushes a corner is
     * pushed aside by it, at most as far as it moves, and so gets round it. Returns a bit set of the axes that were
     * blocked: 1 for f, 2 for g. Climbs steps of up to {@link #STEP_UP}.
     */
    public static int slide(Ground level, Hitbox body, Vector3 pos, float df, float dg) {
        return slide(level, body, pos, df, dg, STEP_UP);
    }

    /**
     * {@link #slide(Ground, Hitbox, Vector3, float, float)}, climbing steps of up to {@code stepUp} blocks.
     */
    public static int slide(Ground level, Hitbox body, Vector3 pos, float df, float dg, float stepUp) {
        int blocked = 0;
        if (df != 0) {
            float aside = aside(level, body, pos, df, 0, stepUp);
            if (Float.isNaN(aside)) blocked |= 1;
            else pos.add(df, aside, 0);
        }
        if (dg != 0) {
            float aside = aside(level, body, pos, 0, dg, stepUp);
            if (Float.isNaN(aside)) blocked |= 2;
            else pos.add(aside, dg, 0);
        }
        return blocked;
    }

    /**
     * How far along the other axis an actor has to give way to move by (df, dg), one of them 0: not at all where it fits,
     * NaN if nothing helps. Without this a round body stops dead at a corner that is a hair in its way: the wall beside
     * it holds it on one axis, the corner on the other.
     */
    private static float aside(Ground level, Hitbox body, Vector3 pos, float df, float dg, float stepUp) {
        float f = pos.x + df, g = pos.y + dg;
        if (fits(level, body, f, g, pos.z, stepUp)) return 0;
        for (int i = 1; i <= ASIDE; i++) {
            for (int side = -1; side <= 1; side += 2) {
                float aside = side * Math.abs(df + dg) * i / ASIDE;
                if (df != 0 ? fits(level, body, f, g + aside, pos.z, stepUp)
                    : fits(level, body, f + aside, g, pos.z, stepUp)) return aside;
            }
        }
        return Float.NaN;
    }

    /**
     * Moves an actor by its velocity for {@code dt} seconds, climbing low steps. One rising, as in a jump, climbs none:
     * it clears a step before moving over it, so it lands on top instead of being lifted onto it. One that {@code falls} drops off edges
     * under its own velocity; one that does not sticks to the ground. Landing stops a fall, a block overhead stops a
     * rise, and hitting a wall stops movement along that axis. One that a block appeared around is {@link #lift lifted} first: here,
     * so that the client's prediction does it as the server does. Gravity is up to the caller, before this.
     */
    public static void move(Ground level, Hitbox body, Vector3 pos, Vector3 vel, float dt, boolean falls) {
        if (lift(level, body, pos)) vel.z = Math.max(vel.z, 0);
        int blocked = slide(level, body, pos, vel.x * dt, vel.y * dt, vel.z > 0 ? 0 : STEP_UP);
        if ((blocked & 1) != 0) vel.x = 0;
        if ((blocked & 2) != 0) vel.y = 0;
        float before = pos.z;
        float ceiling = headroom(level, body, pos.x, pos.y, before);
        pos.z += vel.z * dt;
        if (pos.z + body.height() > ceiling) {
            pos.z = Math.max(before, ceiling - body.height());
            vel.z = Math.min(vel.z, 0);
        }
        // From the higher of the two heights, so a fall through a floor in one tick still lands on it.
        float ground = ground(level, body, pos.x, pos.y, Math.max(before, pos.z));
        if (!falls || pos.z <= ground) {
            pos.z = ground;
            vel.z = Math.max(vel.z, 0);
        }
    }
}
