package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.entities.BlockColors;
import io.github.asdru22.fridium.render.MinimapLayout;

/**
 * The ground of the minimap: a picture of a whole {@link Level}, one pixel per tile, placed as a {@link MinimapLayout}
 * says, so it is made anew when the view turns. A tile has the colour of its highest drawn block, lighter the higher
 * one stands on it, so hills show; a hole, or an invisible wall over nothing, is empty.
 */
final class MinimapTexture implements Disposable {
    /**
     * How much lighter a tile gets per block it is raised, and at most.
     */
    private static final float RAISED = 0.1f, MOST_RAISED = 0.4f;

    private final Texture texture;

    MinimapTexture(Level level, BlockColors colors, MinimapLayout layout) {
        var pixmap = new Pixmap(layout.columns(), layout.rows(), Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        var color = new Color();
        for (int f = 0; f < level.width(); f++) {
            for (int g = 0; g < level.height(); g++) {
                var block = highestDrawn(level, f, g);
                if (block == null) continue;
                color.set(colors.of(block));
                // Trees and walls keep their colour: their height is not one to climb.
                float light = level.solid(f, g) ? 1 : 1 + Math.clamp(level.blocks(f, g) * RAISED, 0, MOST_RAISED);
                color.r *= light;
                color.g *= light;
                color.b *= light;
                pixmap.setColor(color.clamp());
                // Pixmap rows go down, map rows up.
                pixmap.drawPixel((int) layout.column(f, g), layout.rows() - 1 - (int) layout.row(f, g));
            }
        }
        texture = new Texture(pixmap);
        pixmap.dispose();
    }

    private static BlockDef highestDrawn(Level level, int f, int g) {
        for (var block : level.column(f, g).reversed()) if (!block.hidden()) return block;
        return null;
    }

    Texture texture() {
        return texture;
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
