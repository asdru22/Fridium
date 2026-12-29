package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * A floating block's shadow, {@code mask} tinted black on the top of tile (f, g) at height {@code surface}.
 */
record FloatShadowDraw(int f, int g, float surface, Texture mask, float alpha, float depth) implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var screen = p.toScreen(f, g, surface);
        p.batch.setColor(0, 0, 0, alpha);
        p.batch.draw(mask, p.snap(screen.x), p.snap(screen.y));
        p.batch.setColor(Color.WHITE);
    }
}
