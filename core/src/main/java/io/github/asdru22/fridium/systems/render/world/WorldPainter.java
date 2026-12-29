package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.systems.render.shader.SpriteShader;

/**
 * What a {@link WorldDrawable} draws with during one {@link RenderSystem} frame: the batch and shader, the view, the
 * ground textures and the white pixel, the frame's scale and clock, and the pixel helpers several kinds of drawable
 * share. Only valid between the system's begin and end of the batch.
 */
final class WorldPainter {
    final SpriteBatch batch;
    final IsoView view;
    final GroundTextures textures;
    private final SpriteShader shader;
    /**
     * The shared white pixel, for quads and for pieces drawn one pixel at a time.
     */
    private final Texture pixel;
    private final Vector2 screen = new Vector2();
    private final Vector3 ground = new Vector3();
    private final TilePixels tilePixels;
    /**
     * One quad's four corners: x, y, colour, u, v each.
     */
    private final float[] quad = new float[20];
    /**
     * Screen pixels per game pixel this frame, for snapping to whole game pixels.
     */
    float scale;
    /**
     * Seconds since the system started, for things that pulse without an animator.
     */
    float time;

    WorldPainter(SpriteBatch batch, SpriteShader shader, IsoView view, GroundTextures textures, Texture pixel) {
        this.batch = batch;
        this.shader = shader;
        this.view = view;
        this.textures = textures;
        this.pixel = pixel;
        this.tilePixels = new TilePixels(view);
    }

    /**
     * No flash and no outline, for what is not an entity's sprite.
     */
    void plain() {
        shader.flash(0);
        shader.outline(null);
    }

    /**
     * Flashes the next sprites toward white by {@code flash} and outlines them when {@code outlined} is not null.
     */
    void sprite(float flash, Texture outlined) {
        shader.flash(flash);
        shader.outline(outlined);
    }

    /**
     * Where the world point (f, g, h) lands on screen, turned by the view. The vector is reused by the next call.
     */
    Vector2 toScreen(float f, float g, float h) {
        return view.toScreen(ground.set(f, g, h), screen);
    }

    /**
     * {@link #toScreen(float, float, float)} of {@code pos}.
     */
    Vector2 toScreen(Vector3 pos) {
        return view.toScreen(pos, screen);
    }

    /**
     * {@code v} snapped to a whole game pixel at this frame's scale.
     */
    float snap(float v) {
        return Iso.snap(v, scale);
    }

    /**
     * Sets corner {@code corner} (0-3) of the quad {@link #drawQuad} draws.
     */
    void corner(int corner, float x, float y, float color) {
        int at = corner * 5;
        quad[at] = x;
        quad[at + 1] = y;
        quad[at + 2] = color;
        quad[at + 3] = 0;
        quad[at + 4] = 0;
    }

    /**
     * Draws the quad set with {@link #corner}, each corner in its own colour.
     */
    void drawQuad() {
        batch.draw(pixel, quad, 0, quad.length);
    }

    /**
     * A plain rectangle with its lower left corner at (x, y). Leaves the batch in {@code color}.
     */
    void fill(float x, float y, float width, float height, Color color) {
        batch.setColor(color);
        batch.draw(pixel, x, y, width, height);
    }

    /**
     * The pixels of a flat texture, placed at (x, y) like the whole one, whose ground point at height {@code h} is on
     * tile ({@code tileF}, {@code tileG}). {@code mask} gives each pixel's opacity as the texture has it, so the pieces
     * on each tile add up to the whole texture. {@code lift} and {@code shift} are the y and x offsets the texture was
     * placed with from the sprite anchor.
     */
    void piece(float x, float y, int width, int height, float lift, float shift, float h, int tileF, int tileG,
               Color color, float alpha, GroundTextures.PixelMask mask) {
        float rx = width / 2f, ry = height / 2f;
        tilePixels.each(x, y, width, height, lift, shift, h, tileF, tileG, (px, py) -> {
            float opacity = mask.alpha(px, py, rx, ry);
            if (opacity <= 0) return;
            batch.setColor(color.r, color.g, color.b, alpha * opacity);
            batch.draw(pixel, snap(x + px), snap(y + py), 1, 1);
        });
    }
}
