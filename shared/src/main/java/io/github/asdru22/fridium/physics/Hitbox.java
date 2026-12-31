package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * The body of a creature: an upright cylinder, its feet at the entity's position. What reaches it is measured to its
 * nearest point, the same up and down as along the floor. It is also what fits through a gap ({@link Collision}).
 *
 * @param radius tiles from its middle to its side
 * @param height tiles from its feet to its top
 */
public record Hitbox(float radius, float height) {
    /**
     * Heroes, pets and mobs of normal size.
     */
    public static final Hitbox ACTOR = new Hitbox(0.35f, 1);
    /**
     * What lies around, such as items and coins: nothing hits it, but it falls and lands like a body.
     */
    public static final Hitbox THING = new Hitbox(0.25f, 1);

    /**
     * That of a creature {@code times} as large.
     */
    public Hitbox scaled(float times) {
        return new Hitbox(radius * times, height * times);
    }

    /**
     * The middle of this body standing at {@code feet}: where its own attacks are measured from.
     */
    public Vector3 middle(Vector3 feet) {
        return new Vector3(feet.x, feet.y, feet.z + height / 2);
    }

    /**
     * What is between {@code point} and the nearest point of this body standing at {@code feet}.
     */
    public Gap gap(Vector3 point, Vector3 feet) {
        float floor = Math.max(0, Vector2.dst(point.x, point.y, feet.x, feet.y) - radius);
        float up = Math.max(0, Math.max(feet.z - point.z, point.z - feet.z - height));
        return new Gap(floor, up);
    }

    /**
     * How far along the straight line from {@code from} to {@code to}, from 0 to 1, it enters this body standing at
     * {@code feet}: 0 for one that starts inside, NaN for one that misses.
     */
    public float entered(Vector3 from, Vector3 to, Vector3 feet) {
        // The part of the line that is as high as the body, then of that the part over its circle on the floor.
        double in = 0, out = 1;
        double bottom = feet.z - from.z, top = bottom + height, up = to.z - from.z;
        if (up == 0) {
            if (bottom > 0 || top < 0) return Float.NaN;
        } else {
            in = Math.max(in, Math.min(bottom / up, top / up));
            out = Math.min(out, Math.max(bottom / up, top / up));
        }
        double df = to.x - from.x, dg = to.y - from.y, f = from.x - feet.x, g = from.y - feet.y;
        double length2 = df * df + dg * dg, toward = f * df + g * dg;
        double outside = f * f + g * g - (double) radius * radius;
        if (length2 == 0) {
            if (outside > 0) return Float.NaN;
        } else {
            double root = toward * toward - length2 * outside;
            if (root < 0) return Float.NaN;
            root = Math.sqrt(root);
            in = Math.max(in, (-toward - root) / length2);
            out = Math.min(out, (-toward + root) / length2);
        }
        return in <= out ? (float) in : Float.NaN;
    }
}
