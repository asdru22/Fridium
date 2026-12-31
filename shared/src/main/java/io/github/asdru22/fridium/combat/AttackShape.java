package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/**
 * The area an attack covers, on the horizontal plane, relative to the attacker. Every target inside is hit. How high a
 * target is counts toward how far it is, but not toward where.
 * The {@link Weapon} picks the shape; how far it reaches comes from the attacker's
 * {@link io.github.asdru22.fridium.stats.Stat#RANGE}. Add a record here for each new shape.
 */
public sealed interface AttackShape permits AttackShape.Arc, AttackShape.Line {

    /**
     * @param offset target position minus attacker position on the floor, in tiles
     * @param up     tiles from the middle of the attacker up or down to the target's body, 0 if it is level with it
     * @param aim    unit vector of the attack direction
     * @param range  how far the attack reaches, in tiles
     * @param radius tiles from the middle of the target to its side; it is hit if any part of it is inside the shape
     */
    boolean hits(Vector2 offset, float up, Vector2 aim, float range, float radius);

    /**
     * The area this shape covers as a polygon, for clients to show a swing. Pure math, so the server can link
     * to it. A triangle fan from vertex 0 fills it, also for an arc wider than 180 degrees.
     *
     * @param aim   unit vector of the attack direction
     * @param range how far the attack reaches, in tiles
     * @return f, g pairs in tiles, relative to the attacker
     */
    float[] outline(Vector2 aim, float range);

    /**
     * A sweep: everything within {@code range} tiles and {@code degrees} wide, centred on the aim.
     */
    record Arc(float degrees) implements AttackShape {
        /**
         * Straight edges along the curve of an arc: enough to look round at melee sizes.
         */
        private static final int SEGMENTS = 12;

        @Override
        public float[] outline(Vector2 aim, float range) {
            float centre = aim.angleRad();
            float half = degrees * MathUtils.degRad / 2;
            var points = new float[2 * (SEGMENTS + 2)]; // vertex 0 stays at the attacker
            for (int i = 0; i <= SEGMENTS; i++) {
                float angle = centre - half + 2 * half * i / SEGMENTS;
                points[2 * i + 2] = MathUtils.cos(angle) * range;
                points[2 * i + 3] = MathUtils.sin(angle) * range;
            }
            return points;
        }

        @Override
        public boolean hits(Vector2 offset, float up, Vector2 aim, float range, float radius) {
            float dist = offset.len();
            if (Math.hypot(Math.max(0, dist - radius), up) > range) return false;
            if (dist <= radius) return true; // overlapping the attacker
            float angle = (float) Math.acos(MathUtils.clamp(offset.dot(aim) / dist, -1f, 1f));
            // The target's own width widens the arc a little at short distances.
            float slack = (float) Math.asin(radius / dist);
            return angle <= degrees * MathUtils.degRad / 2 + slack;
        }
    }

    /**
     * A pierce: everything in a straight band {@code range} tiles long and {@code width} tiles wide.
     */
    record Line(float width) implements AttackShape {
        @Override
        public float[] outline(Vector2 aim, float range) {
            float px = -aim.y * width / 2, py = aim.x * width / 2;
            float ex = aim.x * range, ey = aim.y * range;
            return new float[]{px, py, ex + px, ey + py, ex - px, ey - py, -px, -py};
        }

        @Override
        public boolean hits(Vector2 offset, float up, Vector2 aim, float range, float radius) {
            float along = offset.dot(aim);
            float across = Math.abs(offset.crs(aim));
            return along >= -radius && Math.hypot(Math.max(0, along - radius), up) <= range && across <= width / 2 + radius;
        }
    }
}
