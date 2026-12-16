package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Comparator;
import java.util.Optional;

/**
 * The game's own sprites, {@code sprites.atlas}: packed at build time by the {@code packSprites} Gradle task from one
 * PNG per sprite under {@code sprites/}, so a new sprite is a new file, looked up by the {@link SpriteRef} the build generates for it,
 * such as {@code Sprites.BLOCKS_GRASS_BLOCK}. Animation frames end in {@code _N} and are looked up together with {@link #frames}.
 * Sprites have no outline, which the renderer's shader adds; the packer leaves empty pixels between them so the outline
 * never reaches a neighbour. A sprite nobody drew yet shows {@code missing}, at the root of {@code sprites/}.
 */
public final class SpriteAtlas implements Disposable {
    private static final String FILE = "sprites.atlas";

    private final TextureAtlas atlas = new TextureAtlas(FILE);
    private final AtlasRegion missing = Optional.ofNullable(atlas.findRegion("missing_item"))
        .orElseThrow(() -> new IllegalArgumentException("No sprite missing in " + FILE));

    private AtlasRegion region(String name) {
        return Optional.ofNullable(atlas.findRegion(name)).orElse(missing);
    }

    /**
     * The sprite {@code ref} names, or {@link #missing} if the atlas has none, as for {@code Sprites.MISSING} itself.
     */
    public AtlasRegion region(SpriteRef ref) {
        return region(ref.name());
    }

    /**
     * The frames {@code ref} names, in index order, or {@link #missing} as the only frame if there are none.
     */
    public Array<AtlasRegion> frames(SpriteRef ref) {
        return frames(ref.name());
    }

    /**
     * The frames of the strip {@code ref} names, left to right, each {@code frameWidth} pixels wide and as high as the
     * strip; {@link #missing} as the only frame if there is none.
     */
    public Array<AtlasRegion> strip(SpriteRef ref, int frameWidth) {
        var strip = region(ref);
        var frames = new Array<AtlasRegion>();
        if (strip == missing) {
            frames.add(missing);
            return frames;
        }
        for (int x = 0; x + frameWidth <= strip.getRegionWidth(); x += frameWidth)
            frames.add(new AtlasRegion(strip.getTexture(), strip.getRegionX() + x, strip.getRegionY(), frameWidth,
                strip.getRegionHeight()));
        return frames;
    }

    /**
     * The placeholder drawn in place of any sprite that does not exist.
     */
    public AtlasRegion missing() {
        return missing;
    }

    /**
     * The sprite {@code ref} names, if the atlas has one.
     */
    public Optional<AtlasRegion> find(SpriteRef ref) {
        return Optional.ofNullable(atlas.findRegion(ref.name()));
    }

    private Array<AtlasRegion> frames(String name) {
        var frames = atlas.findRegions(name);
        if (frames.isEmpty()) frames.add(missing);
        frames.sort(Comparator.comparingInt(frame -> frame.index));
        return frames;
    }

    @Override
    public void dispose() {
        atlas.dispose();
    }
}
