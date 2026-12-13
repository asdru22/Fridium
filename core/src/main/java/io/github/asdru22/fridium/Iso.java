package io.github.asdru22.fridium;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Projection from isometric world space (f, g, h in tiles) to screen pixels.
 * Matches the atlas: tiles are 16x8 pixels on top and 8 pixels tall.
 */
public final class Iso {
    // Half the height of a tile's top face, in pixels
    public static final float UNIT = 4;
    // Sprites are 16x16 pixels, anchored at their bottom-left corner
    public static final float SPRITE_CENTER = 8;
    // Pixels from an actor's position up to where its feet are drawn, since sprites have empty rows below them
    public static final float FEET = 3;

    private Iso() {
    }

    public static Vector2 toScreen(Vector3 pos, Vector2 out) {
        return out.set((pos.x - pos.y) * 2 * UNIT, (pos.x + pos.y) * UNIT + pos.z * 2 * UNIT);
    }

    // Inverse of toScreen for a direction on the floor: turns a screen-space vector into f and g
    public static Vector2 screenToWorldDir(float dx, float dy, Vector2 out) {
        float fMinusG = dx / (2 * UNIT);
        float fPlusG = dy / UNIT;
        return out.set((fPlusG + fMinusG) / 2, (fPlusG - fMinusG) / 2);
    }

    // Inverse of toScreen for a point at height h: turns a screen position into f and g
    public static Vector2 screenToWorld(float x, float y, float h, Vector2 out) {
        return screenToWorldDir(x, y - h * 2 * UNIT, out);
    }

    // Inverse of screenToWorldDir: the screen direction of an f, g vector, not to scale
    public static Vector2 worldToScreenDir(Vector2 dir, Vector2 out) {
        return out.set(dir.x - dir.y, dir.x + dir.y);
    }

    /*
     * Rounds a position in game pixels to the nearest real screen pixel. With the game drawn at 3x, this moves in
     * steps of 1/3 of a game pixel, which keeps movement smooth while sprites stay crisp.
     */
    public static float snap(float v, float scale) {
        return Math.round(v * scale) / scale;
    }

    // screen pixels per game pixel for a viewport with uniform scaling
    public static float scale(Viewport viewport) {
        return viewport.getScreenWidth() / viewport.getWorldWidth();
    }

    // Higher means closer to the camera, so drawn later
    public static float depth(Vector3 pos) {
        return pos.z * 3 - pos.x - pos.y + (pos.x - pos.y) / 2048f;
    }
}
