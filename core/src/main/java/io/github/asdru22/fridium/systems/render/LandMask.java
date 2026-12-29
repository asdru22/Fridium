package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.content.level.Level;

/**
 * Where a {@link Level} has ground to see ({@link Level#highestDrawn}), as a texture for shaders that cut things off
 * where the map ends: one texel per tile, opaque over ground and clear elsewhere. A ring of clear texels surrounds the
 * grid and the texture repeats its edge, so everywhere past the grid reads as clear too. Made anew when
 * a tile changes.
 */
final class LandMask implements Disposable {
    /**
     * Clear texels around the grid.
     */
    private static final int BORDER = 1;

    private final Texture texture;

    LandMask(Level level) {
        var pixmap = new Pixmap(level.width() + 2 * BORDER, level.height() + 2 * BORDER, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        for (int f = 0; f < level.width(); f++) {
            for (int g = 0; g < level.height(); g++) {
                if (level.highestDrawn(f, g) != null) pixmap.drawPixel(f + BORDER, g + BORDER);
            }
        }
        // Clamped to its edge and unfiltered, as textures are by default.
        texture = new Texture(pixmap);
        pixmap.dispose();
    }

    /**
     * Texture coordinate, along u, of world coordinate {@code f}.
     */
    float u(float f) {
        return at(f, texture.getWidth());
    }

    /**
     * Texture coordinate, along v, of world coordinate {@code g}: the first row is g = 0.
     */
    float v(float g) {
        return at(g, texture.getHeight());
    }

    /**
     * Tiles are centred on whole coordinates, texels on halves.
     */
    private static float at(float coordinate, int size) {
        return (coordinate + 0.5f + BORDER) / size;
    }

    /**
     * Binds the texture to texture unit 0.
     */
    void bind() {
        texture.bind(0);
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
