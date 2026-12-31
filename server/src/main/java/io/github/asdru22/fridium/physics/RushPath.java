package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * The way of an actor that rushes straight ahead: along its line or not at all, never sliding along what it runs into,
 * as {@link Collision#slide} would. It goes down any edge, and up a ledge as high as it can climb without slowing down.
 * The way is known before the rush starts, as {@link #of} takes the very steps the rush takes later.
 *
 * @param end    where it stops
 * @param length tiles along the floor to there; shorter than asked for when something is in the way
 */
public record RushPath(Vector3 end, float length) {
    /**
     * Tiles between the spots looked at along a step, so nothing thinner than an actor is jumped over at any speed.
     */
    private static final float STEP = 0.05f;
    /**
     * Tiles kept free ahead, so rounding never has the actor touch what {@link #step} saw it clear.
     */
    private static final float MARGIN = 1e-3f;

    /**
     * Where an actor of {@code body} standing at {@code from} gets by rushing up to {@code length} tiles along {@code dir}, a unit
     * vector.
     *
     * @param stride  tiles it runs in a tick
     * @param climb   highest ledge it gets up, in blocks
     * @param gravity its fall, in tiles per second squared
     * @param falls   whether it has gravity at all
     * @param tick    seconds of a tick
     */
    public static RushPath of(Ground level, Hitbox body, Vector3 from, Vector2 dir, float length, float stride,
                              float climb, float gravity, boolean falls, float tick) {
        var pos = new Vector3(from);
        var vel = new Vector3();
        float left = length;
        while (left > 0) {
            float step = step(level, body, pos, dir, Math.min(stride, left), climb);
            if (step <= 0) break;
            velocity(vel, dir, step, tick);
            Movement.integrate(level, body, pos, vel, tick, gravity, falls);
            left = left(left, step);
        }
        return new RushPath(pos, length - left);
    }

    /**
     * Tiles still to run of {@code left} once {@code step} of them are: none when only a rounding error remains.
     */
    public static float left(float left, float step) {
        return left - step > MARGIN ? left - step : 0;
    }

    /**
     * How far, up to {@code distance} tiles, an actor at {@code pos} gets along {@code dir} in one go; 0 if it is
     * stopped. Lifts {@code pos} when a ledge is in the way that it climbs, as high as {@link Collision#move} then needs
     * to take it up. Move it with {@link #velocity} right after.
     */
    public static float step(Ground level, Hitbox body, Vector3 pos, Vector2 dir, float distance, float climb) {
        float clear = clear(level, body, pos, pos.z, dir, distance);
        if (clear >= distance || climb <= Collision.STEP_UP || !Collision.onGround(level, body, pos)) return clear;
        float raised = pos.z + climb - Collision.STEP_UP;
        if (!Collision.fits(level, body, pos.x, pos.y, raised, 0)) return clear;
        float over = clear(level, body, pos, raised, dir, distance);
        if (over <= clear) return clear;
        pos.z = raised;
        return over;
    }

    /**
     * Sets the horizontal part of {@code vel} so a tick of {@code tick} seconds moves {@code step} tiles along
     * {@code dir}.
     */
    public static void velocity(Vector3 vel, Vector2 dir, float step, float tick) {
        vel.x = dir.x * step / tick;
        vel.y = dir.y * step / tick;
    }

    /**
     * The tile that keeps an actor at {@code pos}, which {@link #step} took no further, from going on along {@code dir}:
     * the one most in its way when there are several. Null when nothing does.
     */
    public static GridPoint2 blocker(Ground level, Hitbox body, Vector3 pos, Vector2 dir, float climb) {
        float ahead = STEP + MARGIN;
        float f = pos.x + dir.x * ahead, g = pos.y + dir.y * ahead;
        GridPoint2 best = null;
        float bestDist = Float.POSITIVE_INFINITY;
        // Its front, from which the tile most in its way is nearest.
        float frontF = f + dir.x * body.radius(), frontG = g + dir.y * body.radius();
        // Both spots clear() asks for.
        for (float atG : new float[]{pos.y, g}) {
            for (int tf = Ground.tile(f - body.radius()); tf <= Ground.tile(f + body.radius()); tf++) {
                for (int tg = Ground.tile(atG - body.radius()); tg <= Ground.tile(atG + body.radius()); tg++) {
                    if (!blocks(level, body, tf, tg, f, atG, pos.z, climb)) continue;
                    float dist = Vector2.dst2(frontF, frontG, tf, tg);
                    if (dist >= bestDist) continue;
                    bestDist = dist;
                    best = new GridPoint2(tf, tg);
                }
            }
        }
        return best;
    }

    /**
     * Whether tile (tf, tg) is touched by an actor at (f, g), its feet at {@code h}, and has no place for it.
     */
    private static boolean blocks(Ground level, Hitbox body, int tf, int tg, float f, float g, float h,
                                  float climb) {
        if (!Collision.touches(level, body, f, g, tf, tg)) return false;
        float floor = level.floor(tf, tg, f, g, body.radius(), h + climb + Collision.EPSILON);
        if (Float.isNaN(floor)) return true;
        float stand = Math.max(h, floor);
        return level.ceiling(tf, tg, f, g, body.radius(), stand + Collision.EPSILON)
            < stand + body.height() - Collision.EPSILON;
    }

    /**
     * How far, up to {@code distance} tiles, an actor at {@code pos} with its feet at {@code h} gets along {@code dir}
     * before something is in the way.
     */
    private static float clear(Ground level, Hitbox body, Vector3 pos, float h, Vector2 dir, float distance) {
        float clear = 0;
        for (int i = 1; clear < distance; i++) {
            float next = Math.min(i * STEP, distance), ahead = next + MARGIN;
            float f = pos.x + dir.x * ahead, g = pos.y + dir.y * ahead;
            // The second spot is where Collision.slide stands between its two axes.
            if (!Collision.fits(level, body, f, g, h, Collision.STEP_UP)
                || !Collision.fits(level, body, f, pos.y, h, Collision.STEP_UP)) return clear;
            clear = next;
        }
        return clear;
    }
}
