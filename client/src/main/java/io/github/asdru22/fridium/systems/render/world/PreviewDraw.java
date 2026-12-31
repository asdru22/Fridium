package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.VisualComponent;

import java.util.List;

/**
 * An area, or what of it is on one tile, flat on the ground at height {@code h}, such as what a weapon would hit: each of
 * {@code parts} a triangle fan from its first corner, f, g pairs in tiles, in {@code tint} at opacity {@code alpha}.
 * Depth only matters when it is raised.
 */
record PreviewDraw(List<float[]> parts, float h, Color tint, float alpha, float depth) implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        float color = Color.toFloatBits(tint.r, tint.g, tint.b, alpha);
        for (var part : parts) fan(p, part, color);
    }

    private void fan(WorldPainter p, float[] poly, float color) {
        int n = poly.length / 2;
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
