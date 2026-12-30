package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: the one colour each {@link BlockState} of {@link Blocks} has seen from afar, as on the minimap: the average
 * of its sprite's top face, so a new block needs no colour of its own.
 */
public final class BlockColors {
    /**
     * Half the size of a tile's top face, in pixels.
     */
    private static final int HALF_WIDTH = 8, HALF_HEIGHT = 4;

    private final Map<BlockState, Color> colors = new HashMap<>();

    public BlockColors(TileSprites tiles) {
        // Blocks share the atlas's few pages, each read back once.
        var pages = new HashMap<Texture, Pixmap>();
        for (var block : Blocks.states()) {
            var sprite = tiles.sprite(block);
            colors.put(block, topFace(sprite, pages.computeIfAbsent(sprite.getTexture(), BlockColors::pixels)));
        }
        pages.values().forEach(Pixmap::dispose);
    }

    /**
     * The colour of {@code block}; never change it in place.
     *
     * @throws IllegalArgumentException if {@code block} is not one of {@link Blocks}
     */
    public Color of(BlockState block) {
        var color = colors.get(block);
        if (color == null) throw new IllegalArgumentException("No colour for " + block.id());
        return color;
    }

    /**
     * A copy of {@code texture}'s pixels, the caller's to dispose.
     */
    private static Pixmap pixels(Texture texture) {
        var data = texture.getTextureData();
        if (!data.isPrepared()) data.prepare();
        var page = data.consumePixmap();
        if (data.disposePixmap()) return page;
        var copy = new Pixmap(page.getWidth(), page.getHeight(), page.getFormat());
        copy.drawPixmap(page, 0, 0);
        return copy;
    }

    /**
     * The average of the opaque pixels in the top face's diamond, which starts at the sprite's highest drawn row: the
     * packer trimmed the empty ones above it.
     */
    private static Color topFace(AtlasRegion sprite, Pixmap page) {
        var sum = new Color(0, 0, 0, 0);
        var pixel = new Color();
        int count = 0;
        for (int y = 0; y < Math.min(2 * HALF_HEIGHT, sprite.getRegionHeight()); y++) {
            for (int x = 0; x < sprite.getRegionWidth(); x++) {
                float dx = Math.abs(x + sprite.offsetX + 0.5f - HALF_WIDTH) / HALF_WIDTH;
                float dy = Math.abs(y + 0.5f - HALF_HEIGHT) / HALF_HEIGHT;
                if (dx + dy > 1) continue;
                Color.rgba8888ToColor(pixel, page.getPixel(sprite.getRegionX() + x, sprite.getRegionY() + y));
                if (pixel.a < 0.5f) continue;
                sum.r += pixel.r;
                sum.g += pixel.g;
                sum.b += pixel.b;
                count++;
            }
        }
        return count == 0 ? new Color(Color.GRAY) : new Color(sum.r / count, sum.g / count, sum.b / count, 1);
    }
}
