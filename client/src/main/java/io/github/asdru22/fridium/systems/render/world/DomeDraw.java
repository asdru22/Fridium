package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * One half of a dome, rasterized by {@link DomeRaster} into {@code texture}, drawn with its bottom-left corner at
 * ({@code x}, {@code y}) game pixels and its colours' opacity times {@code alpha}. The far half sorts behind what stands
 * inside the dome, the near half in front of it.
 */
record DomeDraw(Texture texture, float x, float y, float alpha, float depth) implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        p.batch.setColor(1, 1, 1, alpha);
        int w = texture.getWidth(), h = texture.getHeight();
        // Frame buffers are stored bottom row first.
        p.batch.draw(texture, p.snap(x), p.snap(y), w, h, 0, 0, w, h, false, true);
        p.batch.setColor(Color.WHITE);
    }
}
