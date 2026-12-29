package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;

import java.util.Arrays;

/**
 * The foot of one half of a guard's wall, an arc on the floor around the guard's holder, cut into columns one game
 * pixel wide so the wall keeps the world's pixel grid. The wall is split where it passes the holder's side: the near
 * half stands between it and the camera, the far half behind it.
 */
final class GuardWallShape {
    /**
     * Tiles from the holder's middle to the wall: just outside its body.
     */
    static final float RADIUS = 0.8f;
    /**
     * Columns to either side of the holder's middle that a wall all around it reaches: a floor circle of radius r is
     * r * √2 tiles wide each way on screen.
     */
    static final int REACH = MathUtils.ceil(RADIUS * (float) Math.sqrt(2) * 2 * Iso.UNIT);
    /**
     * Degrees between the points the arc is traced with, under a pixel apart.
     */
    private static final float STEP = 2;
    private static final int NONE = Integer.MAX_VALUE;

    /**
     * Lowest and highest pixel of the foot in each column, from column -{@link #REACH} on.
     */
    private final int[] low = new int[2 * REACH + 1], high = new int[2 * REACH + 1];

    /**
     * Traces the half of the wall that is {@code near} the camera, or the far one.
     *
     * @param dir where the guard points, in the view's f and g axes
     * @param arc degrees the wall spans around {@code dir}
     */
    GuardWallShape(Vector2 dir, float arc, boolean near) {
        Arrays.fill(low, NONE);
        Arrays.fill(high, -NONE);
        float middle = dir.angleDeg();
        int steps = Math.max(1, MathUtils.ceil(arc / STEP));
        for (int i = 0; i <= steps; i++) {
            float angle = middle - arc / 2 + arc * i / steps;
            float f = MathUtils.cosDeg(angle) * RADIUS, g = MathUtils.sinDeg(angle) * RADIUS;
            float y = Iso.screenY(f, g, 0);
            if (y < 0 != near) continue;
            int column = MathUtils.floor(Iso.screenX(f, g)) + REACH, row = Math.round(y);
            low[column] = Math.min(low[column], row);
            high[column] = Math.max(high[column], row);
        }
    }

    /**
     * Calls {@code out} for each column this half of the wall stands in, from left to right.
     */
    void each(Column out) {
        for (int i = 0; i < low.length; i++) if (low[i] != NONE) out.at(i - REACH, low[i], high[i]);
    }

    /**
     * One column: its left edge and the lowest and highest pixel of the wall's foot in it, in game pixels from the
     * holder's feet.
     */
    interface Column {
        void at(int x, int low, int high);
    }
}
