package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Iso;

/**
 * Arrow frames drawn at load time, since the atlas has none: a short line of pixels in {@link #DIRECTIONS} screen
 * angles, so a flying arrow can point along its velocity and stay pixel-crisp. Each frame is 16x16 with the arrow's
 * middle at its centre; the region's offset puts that centre {@link Iso#FEET} pixels above the entity's position, where an
 * actor standing on the same spot has its feet, so an arrow drawn over a target's feet is one that hits it.
 */
public final class ArrowSprites implements Disposable {
    public static final int DIRECTIONS = 32;
    private static final int SIZE = 16;
    /**
     * Arrow length in game pixels, from fletching to tip.
     */
    private static final int LENGTH = 7;
    private static final Color SHAFT = new Color(0.55f, 0.38f, 0.24f, 1f);
    private static final Color TIP = new Color(0.78f, 0.8f, 0.84f, 1f);
    private static final Color FLETCHING = new Color(0.95f, 0.91f, 0.82f, 1f);

    private final Texture texture;
    private final AtlasRegion[] regions = new AtlasRegion[DIRECTIONS];

    public ArrowSprites() {
        var pixmap = new Pixmap(SIZE * DIRECTIONS, SIZE, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        for (int d = 0; d < DIRECTIONS; d++) {
            float angle = d * MathUtils.PI2 / DIRECTIONS;
            float dx = MathUtils.cos(angle), dy = MathUtils.sin(angle);
            for (int i = 0; i < LENGTH; i++) {
                float along = i - (LENGTH - 1) / 2f;
                pixmap.setColor(i == 0 ? FLETCHING : i == LENGTH - 1 ? TIP : SHAFT);
                // Pixmap rows grow downward, screen y grows upward.
                pixmap.drawPixel(d * SIZE + SIZE / 2 + Math.round(dx * along), SIZE / 2 - 1 - Math.round(dy * along));
            }
        }
        texture = new Texture(pixmap);
        pixmap.dispose();
        for (int d = 0; d < DIRECTIONS; d++) {
            var region = new AtlasRegion(texture, d * SIZE, 0, SIZE, SIZE);
            region.originalWidth = SIZE;
            region.originalHeight = SIZE;
            region.offsetY = Iso.FEET - SIZE / 2f;
            regions[d] = region;
        }
    }

    /**
     * The frame pointing closest to {@code (dx, dy)}, a direction in screen pixels.
     */
    public AtlasRegion pointing(float dx, float dy) {
        int d = Math.round(MathUtils.atan2(dy, dx) / MathUtils.PI2 * DIRECTIONS);
        return regions[Math.floorMod(d, DIRECTIONS)];
    }

    /**
     * The frame pointing closest to how {@code vel}, a velocity in tiles per second, looks on screen.
     */
    public AtlasRegion pointingAlong(Vector3 vel) {
        return pointing(Iso.screenX(vel.x, vel.y), Iso.screenY(vel.x, vel.y, vel.z));
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
