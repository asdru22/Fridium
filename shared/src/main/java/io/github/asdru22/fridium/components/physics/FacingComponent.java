package io.github.asdru22.fridium.components.physics;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.ecs.Component;

/**
 * The screen direction an entity looks in. {@link io.github.asdru22.fridium.systems.physics.FacingSystem} updates it.
 */
public final class FacingComponent implements Component {
    public Direction direction;

    public FacingComponent(Direction direction) {
        this.direction = direction;
    }

    /**
     * Turns toward {@code dir}, a vector on the f and g axes, such as an aim or a dash; a zero vector keeps the direction.
     */
    public void faceWorld(Vector2 dir) {
        direction = direction.towardWorld(dir.x, dir.y);
    }

    /**
     * The four diagonal directions on screen. The sprites only have front-facing (down-right) and rear-facing (up-right)
     * frames; the left-facing directions draw those frames mirrored.
     */
    public enum Direction {
        DOWN_LEFT(false, false, -1, 0),
        DOWN_RIGHT(false, true, 0, -1),
        UP_LEFT(true, false, 0, 1),
        UP_RIGHT(true, true, 1, 0);

        /**
         * {@link #values()} makes a new array on every call, so keep one.
         */
        private static final Direction[] VALUES = values();
        /**
         * Screen pixels per second (or per unit of vector) below which a screen axis counts as still.
         */
        private static final float EPSILON = 1e-2f;

        public final boolean back;
        public final boolean right;
        /**
         * The world axis that looks this way on screen without a turned view, on the f and g axes.
         */
        public final int worldF, worldG;

        Direction(boolean back, boolean right, int worldF, int worldG) {
            this.back = back;
            this.right = right;
            this.worldF = worldF;
            this.worldG = worldG;
        }

        static Direction of(boolean back, boolean right) {
            return back ? (right ? UP_RIGHT : UP_LEFT) : (right ? DOWN_RIGHT : DOWN_LEFT);
        }

        /**
         * The direction with this {@link #ordinal()}, as sent in snapshots.
         */
        public static Direction of(int ordinal) {
            return VALUES[ordinal];
        }

        private static float clean(float v) {
            return Math.abs(v) < EPSILON ? 0 : v;
        }

        /**
         * The direction this one becomes once turned {@code quarters} quarter turns on the floor, the way a view turned
         * that far shows it: each turn takes world (f, g) to (-g, f).
         */
        public Direction turned(int quarters) {
            int f = worldF, g = worldG;
            for (int i = 0; i < Math.floorMod(quarters, 4); i++) {
                int turned = -g;
                g = f;
                f = turned;
            }
            for (var d : VALUES) if (d.worldF == f && d.worldG == g) return d;
            throw new IllegalStateException("No direction along " + f + ", " + g);
        }

        /**
         * True when the sprite frames must be mirrored to look this way.
         */
        public boolean flip() {
            return !right;
        }

        /**
         * The direction for a movement or aim of (f, g) on the floor, through {@link Iso}. Near-zero screen axes count
         * as zero, so float noise does not flip the direction; with both zero the current direction is kept.
         */
        public Direction towardWorld(float f, float g) {
            float screenX = clean(Iso.screenX(f, g));
            float screenY = clean(Iso.screenY(f, g, 0));
            return screenX == 0 && screenY == 0 ? this : toward(screenX, screenY);
        }

        /**
         * The direction for a movement on screen. When the movement is straight along one screen axis, the other
         * half of the current direction is kept, so walking straight up does not snap between left and right.
         */
        public Direction toward(float screenX, float screenY) {
            boolean newBack = screenY > 0 || (screenY == 0 && back);
            boolean newRight = screenX > 0 || (screenX == 0 && right);
            return of(newBack, newRight);
        }
    }
}
