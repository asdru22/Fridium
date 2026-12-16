package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.SwingPreviewComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * A weapon's area flat on the floor: a triangle fan from its first corner, in white. Always on the floor, so it never
 * sorts among actors.
 */
record PreviewDraw(SwingPreviewComponent preview) implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.FLOOR;
    }

    @Override
    public float depth() {
        return 0;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var poly = preview.polygon();
        float h = preview.h();
        int n = poly.length / 2;
        float color = Color.toFloatBits(1f, 1f, 1f, preview.alpha());
        var screen = p.toScreen(poly[0], poly[1], h);
        float ax = screen.x + Iso.SPRITE_CENTER, ay = screen.y + Iso.FEET;
        for (int i = 2; i < n; i++) {
            screen = p.toScreen(poly[2 * i - 2], poly[2 * i - 1], h);
            float bx = screen.x + Iso.SPRITE_CENTER, by = screen.y + Iso.FEET;
            screen = p.toScreen(poly[2 * i], poly[2 * i + 1], h);
            float cx = screen.x + Iso.SPRITE_CENTER, cy = screen.y + Iso.FEET;
            p.corner(0, ax, ay, color);
            p.corner(1, bx, by, color);
            p.corner(2, cx, cy, color);
            p.corner(3, cx, cy, color); // a triangle as a quad: the last corner repeats
            p.drawQuad();
        }
    }
}
