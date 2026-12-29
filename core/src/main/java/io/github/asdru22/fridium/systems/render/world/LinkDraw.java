package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.render.Palette;

/**
 * A line on the ground between two linked mobs, or the piece of it on one tile, from (f0, g0) to (f1, g1) at height
 * {@code h}, two game pixels thick. Depth only matters when it is raised.
 */
record LinkDraw(float f0, float g0, float f1, float g1, float h, float depth) implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var screen = p.toScreen(f0, g0, h);
        float x = p.snap(screen.x + Iso.SPRITE_CENTER), y = p.snap(screen.y + Iso.FEET);
        screen = p.toScreen(f1, g1, h);
        int dx = Math.round(screen.x + Iso.SPRITE_CENTER - x), dy = Math.round(screen.y + Iso.FEET - y);
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        // Thick across the way it runs, so no pixel is drawn twice and shows through less.
        boolean flat = Math.abs(dx) >= Math.abs(dy);
        // The last pixel is left to the next piece, or lies under the mob at the end.
        for (int i = 0; i < steps; i++) {
            p.fill(x + Math.round((float) dx * i / steps), y + Math.round((float) dy * i / steps),
                flat ? 1 : 2, flat ? 2 : 1, Palette.LINK);
        }
        p.batch.setColor(Color.WHITE);
    }
}
