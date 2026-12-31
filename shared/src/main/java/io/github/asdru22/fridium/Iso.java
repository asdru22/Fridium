package io.github.asdru22.fridium;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Projection from isometric world space (f, g, h in tiles) to screen pixels.
 * Matches the sprites: tiles are 16x8 pixels on top and 8 pixels tall.
 */
public final class Iso {
    // Half the height of a tile's top face, in pixels
    public static final float UNIT = 4;
    // Sprites are 16x16 pixels, anchored at their bottom-left corner
    public static final float SPRITE_CENTER = 8;
    // Pixels from an actor's position up to where its feet are drawn, since sprites have empty rows below them
    public static final float FEET = 3;
    // The visible body of a 16x16 sprite, in pixels from its bottom-left corner: for the cursor hovering or locking on
    // to an actor, and for bars covering one
    public static final float BODY_LEFT = 2, BODY_RIGHT = 14, BODY_BOTTOM = 0, BODY_TOP = 15;

    private Iso() {
    }

    public static Vector2 toScreen(Vector3 pos, Vector2 out) {
        return out.set(screenX(pos.x, pos.y), screenY(pos.x, pos.y, pos.z));
    }

    // Screen x in pixels of world point (f, g): also the screen x of an f, g vector
    public static float screenX(float f, float g) {
        return (f - g) * 2 * UNIT;
    }

    // Screen y in pixels of world point (f, g, h): also the screen y of an f, g, h vector
    public static float screenY(float f, float g, float h) {
        return (f + g) * UNIT + h * 2 * UNIT;
    }

    // Whether (x, y), in pixels from a sprite's bottom-left corner, is on the sprite's body
    public static boolean onBody(float x, float y) {
        return x >= BODY_LEFT && x <= BODY_RIGHT && y >= BODY_BOTTOM && y <= BODY_TOP;
    }

    // The same for a sprite drawn size times as large, around its feet
    public static boolean onBody(float x, float y, float size) {
        return onBody(SPRITE_CENTER + (x - SPRITE_CENTER) / size, FEET + (y - FEET) / size);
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

    /*
     * Rounds a position in game pixels to the nearest real screen pixel. With the game drawn at 3x, this moves in
     * steps of 1/3 of a game pixel, which keeps movement smooth while sprites stay crisp.
     */
    public static float snap(float v, float scale) {
        return Math.round(v * scale) / scale;
    }

    // screen pixels per game pixel of the world, for a viewport with uniform scaling, its camera's zoom included
    public static float scale(Viewport viewport) {
        float zoom = viewport.getCamera() instanceof OrthographicCamera camera ? camera.zoom : 1;
        return viewportScale(viewport) / zoom;
    }

    /**
     * The size nearest to {@code size}, in game pixels per font pixel, that draws font pixels as whole screen pixels, at
     * least one, so text in the world stays crisp. {@code scale} is {@link #scale}.
     */
    public static float textSize(float size, float scale) {
        return Math.max(1, Math.round(size * scale)) / scale;
    }

    // screen pixels per game pixel at no zoom
    public static float viewportScale(Viewport viewport) {
        return viewport.getScreenWidth() / viewport.getWorldWidth();
    }

    /**
     * Screen pixels per game pixel for HUD and windows: {@link #viewportScale} rounded to a whole number, at least 1,
     * so UI pixels stay crisp at any window size. Zooming the world leaves it alone.
     */
    public static int uiScale(Viewport viewport) {
        return Math.max(1, Math.round(viewportScale(viewport)));
    }

    // Higher means closer to the camera, so drawn later
    public static float depth(Vector3 pos) {
        return depth(pos.x, pos.y, pos.z);
    }

    // Higher means closer to the camera, so drawn later
    public static float depth(float f, float g, float h) {
        return h * 3 - f - g + (f - g) / 2048f;
    }
}
