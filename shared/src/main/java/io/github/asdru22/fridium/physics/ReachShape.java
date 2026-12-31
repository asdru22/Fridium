package io.github.asdru22.fridium.physics;

/**
 * The space an effect reaches around its middle. Exact for a {@link Hitbox}: it is a circle times a height, so the
 * point of it nearest along the floor and the one nearest in height are the same one.
 */
public sealed interface ReachShape permits ReachShape.Sphere, ReachShape.Oval {
    /**
     * Whether it reaches a body, or a point, that is {@code gap} away from its middle.
     */
    boolean reaches(Gap gap);

    /**
     * Tiles it reaches along the floor: what a circle on the ground shows, and a description says.
     */
    float width();

    /**
     * One {@code times} as large, in every direction.
     */
    ReachShape scaled(float times);

    /**
     * As far up and down as along the floor.
     *
     * @param radius tiles from its middle
     */
    record Sphere(float radius) implements ReachShape {
        public Sphere {
            if (!(radius > 0)) throw new IllegalArgumentException("A reach must be positive, got " + radius);
        }

        @Override
        public boolean reaches(Gap gap) {
            return gap.length() <= radius;
        }

        @Override
        public float width() {
            return radius;
        }

        @Override
        public Sphere scaled(float times) {
            return new Sphere(radius * times);
        }
    }

    /**
     * Lower, or higher, than it is wide.
     *
     * @param width  tiles it reaches along the floor
     * @param height tiles it reaches up and down; infinite where height does not count
     */
    record Oval(float width, float height) implements ReachShape {
        public Oval {
            if (!(width > 0 && height > 0))
                throw new IllegalArgumentException("A reach must be positive, got " + width + " by " + height);
        }

        @Override
        public boolean reaches(Gap gap) {
            float floor = gap.floor() / width, up = gap.up() / height;
            return floor * floor + up * up <= 1;
        }

        @Override
        public Oval scaled(float times) {
            return new Oval(width * times, height * times);
        }
    }
}
