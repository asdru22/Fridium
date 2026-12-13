package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Iso;

import java.util.HashMap;
import java.util.Map;

/**
 * Projectile frames drawn at load time, since the sprite atlas has none: each {@link ProjectileLook} in {@link #LOOKS} drawn in
 * {@link #DIRECTIONS} screen angles, so a flying projectile can point along its velocity and stay pixel-crisp. Each
 * frame is 16x16 with the projectile's middle at its centre; the region's offset puts that centre {@link Iso#FEET}
 * pixels above the entity's position, where an actor standing on the same spot has its feet, so an arrow drawn over a
 * target's feet is one that hits it.
 */
public final class ProjectileSprites implements Disposable {
    public static final int DIRECTIONS = 32;
    private static final int SIZE = 16;
    /**
     * Every look, by the name {@link Projectile#look} gives. Add new ones here.
     */
    private static final Map<String, ProjectileLook> LOOKS = Map.of(
        "arrow", new ArrowLook(),
        "laser", new LaserLook());

    private final Texture texture;
    private final Map<String, AtlasRegion[]> frames = new HashMap<>();

    public ProjectileSprites() {
        var names = LOOKS.keySet().toArray(String[]::new);
        var pixmap = new Pixmap(SIZE * DIRECTIONS, SIZE * names.length, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        for (int row = 0; row < names.length; row++) {
            for (int d = 0; d < DIRECTIONS; d++) {
                float angle = d * MathUtils.PI2 / DIRECTIONS;
                LOOKS.get(names[row]).draw(pixmap, d * SIZE, row * SIZE, SIZE, MathUtils.cos(angle), MathUtils.sin(angle));
            }
        }
        texture = new Texture(pixmap);
        pixmap.dispose();
        for (int row = 0; row < names.length; row++) {
            var regions = new AtlasRegion[DIRECTIONS];
            for (int d = 0; d < DIRECTIONS; d++) regions[d] = region(d * SIZE, row * SIZE);
            frames.put(names[row], regions);
        }
    }

    private AtlasRegion region(int x, int y) {
        var region = new AtlasRegion(texture, x, y, SIZE, SIZE);
        region.originalWidth = SIZE;
        region.originalHeight = SIZE;
        region.offsetY = Iso.FEET - SIZE / 2f;
        return region;
    }

    /**
     * The look named {@code look}.
     *
     * @throws IllegalArgumentException if no projectile has that look name
     */
    public ProjectileLook look(String look) {
        var found = LOOKS.get(look);
        if (found == null) throw new IllegalArgumentException("No projectile look named " + look);
        return found;
    }

    /**
     * The frame of projectile {@code look} pointing closest to {@code (dx, dy)}, a direction in screen pixels.
     *
     * @throws IllegalArgumentException if no projectile has that look name
     */
    public AtlasRegion pointing(String look, float dx, float dy) {
        var regions = frames.get(look);
        if (regions == null) throw new IllegalArgumentException("No projectile look named " + look);
        int d = Math.round(MathUtils.atan2(dy, dx) / MathUtils.PI2 * DIRECTIONS);
        return regions[Math.floorMod(d, DIRECTIONS)];
    }

    /**
     * The frame of projectile {@code look} pointing closest to how {@code vel}, a velocity in tiles per second, looks on
     * screen.
     */
    public AtlasRegion pointingAlong(String look, Vector3 vel) {
        return pointing(look, Iso.screenX(vel.x, vel.y), Iso.screenY(vel.x, vel.y, vel.z));
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
