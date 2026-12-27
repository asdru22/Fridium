package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;

import java.util.EnumMap;
import java.util.Map;

/**
 * Projectile frames drawn at load time, since the sprite atlas has none: each {@link ProjectileLook} in {@code LOOKS} drawn in
 * {@link #DIRECTIONS} screen angles, so a flying projectile can point along its velocity and stay pixel-crisp. Each
 * frame is 16x16 with the projectile's middle at its centre; the region's offset puts that centre {@link Iso#FEET}
 * pixels above the entity's position, where an actor standing on the same spot has its feet, so an arrow drawn over a
 * target's feet is one that hits it.
 */
public final class ProjectileSprites implements Disposable {
    private final com.badlogic.gdx.math.Vector2 screen = new com.badlogic.gdx.math.Vector2();
    public static final int DIRECTIONS = 32;
    private static final int SIZE = 16;
    /**
     * Every look, by the {@link ProjectileStyle} that names it. Add new ones here: the constructor refuses to load
     * without one for each style.
     */
    static final Map<ProjectileStyle, ProjectileLook> LOOKS = new EnumMap<>(Map.of(
        ProjectileStyle.ARROW, new ArrowLook(),
        ProjectileStyle.LIGHT_BEAM, new LightBeamLook(),
        ProjectileStyle.SUNBEAM, LightBeamLook.sun(),
        ProjectileStyle.STORM, LightBeamLook.storm(),
        ProjectileStyle.FIREBALL, new FireballLook(),
        ProjectileStyle.STONE, new StoneLook()));

    private final Texture texture;
    private final Map<ProjectileStyle, AtlasRegion[]> frames = new EnumMap<>(ProjectileStyle.class);

    public ProjectileSprites() {
        for (var style : ProjectileStyle.values())
            if (!LOOKS.containsKey(style)) throw new IllegalStateException("No projectile look for " + style);
        var names = ProjectileStyle.values();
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
     * The look of {@code style}.
     */
    public ProjectileLook look(ProjectileStyle style) {
        return LOOKS.get(style);
    }

    /**
     * The frame of a {@code style} projectile pointing closest to {@code (dx, dy)}, a direction in screen pixels.
     */
    public AtlasRegion pointing(ProjectileStyle style, float dx, float dy) {
        var regions = frames.get(style);
        int d = Math.round(MathUtils.atan2(dy, dx) / MathUtils.PI2 * DIRECTIONS);
        return regions[Math.floorMod(d, DIRECTIONS)];
    }

    /**
     * The frame of a {@code style} projectile pointing closest to how {@code vel}, a velocity in tiles per second, looks on
     * screen in {@code view}.
     */
    public AtlasRegion pointingAlong(ProjectileStyle style, Vector3 vel, IsoView view) {
        view.screenDir(vel.x, vel.y, vel.z, screen);
        return pointing(style, screen.x, screen.y);
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
