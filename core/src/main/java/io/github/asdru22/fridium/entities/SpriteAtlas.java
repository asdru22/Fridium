package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

import java.util.Comparator;
import java.util.Optional;

/**
 * The game's own sprites, {@code sprites.atlas}: packed at build time by the {@code packSprites} Gradle task from one
 * PNG per sprite under {@code sprites/}, so a new sprite is a new file, looked up by its path without the extension,
 * such as {@code blocks/grass}. Animation frames end in {@code _N} and are looked up together with {@link #frames}.
 * Sprites have no outline, which the renderer's shader adds; the packer leaves empty pixels between them so the outline
 * never reaches a neighbour.
 */
public final class SpriteAtlas implements Disposable {
    private static final String FILE = "sprites.atlas";

    private final TextureAtlas atlas = new TextureAtlas(FILE);

    /**
     * The sprite called {@code name}.
     *
     * @throws IllegalArgumentException if there is none
     */
    public AtlasRegion region(String name) {
        return find(name).orElseThrow(() -> new IllegalArgumentException("No sprite " + name + " in " + FILE));
    }

    /**
     * The sprite called {@code name}, if there is one.
     */
    public Optional<AtlasRegion> find(String name) {
        return Optional.ofNullable(atlas.findRegion(name));
    }

    /**
     * The frames called {@code name}, in index order.
     *
     * @throws IllegalArgumentException if there are none
     */
    public Array<AtlasRegion> frames(String name) {
        var frames = atlas.findRegions(name);
        if (frames.isEmpty()) throw new IllegalArgumentException("No frames " + name + " in " + FILE);
        frames.sort(Comparator.comparingInt(frame -> frame.index));
        return frames;
    }

    @Override
    public void dispose() {
        atlas.dispose();
    }
}
