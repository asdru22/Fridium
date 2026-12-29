package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.render.Palette;

/**
 * One half of the see-through wall of a raised guard, standing on the floor around {@code transform} over {@code arc}
 * degrees toward {@code dir}, in world f and g, {@code alpha} as opaque as usual. The half {@code near} the camera
 * sorts just after its holder and the far one just before it.
 */
record GuardWallDraw(TransformComponent transform, Vector2 dir, float arc, boolean near, float alpha, float depth)
    implements WorldDrawable {
    /**
     * Depth between the holder and each half: less than {@link ActorDepth} keeps between two actors, so no other actor
     * gets between them.
     */
    static final float BIAS = 0.0005f;
    /**
     * Height in game pixels, its bright top row included, and opacity of its foot, just under the top, and the top.
     */
    private static final int HEIGHT = 9;
    private static final float FOOT_ALPHA = 0.55f, FACE_ALPHA = 0.2f, TOP_ALPHA = 0.95f;

    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var screen = p.toScreen(transform.pos);
        // Snapped like the holder's sprite, so the two move as one.
        float x0 = p.snap(screen.x) + Iso.SPRITE_CENTER, y0 = p.snap(screen.y) + Iso.FEET;
        var color = Palette.GUARD_WALL;
        float foot = Color.toFloatBits(color.r, color.g, color.b, FOOT_ALPHA * alpha);
        float face = Color.toFloatBits(color.r, color.g, color.b, FACE_ALPHA * alpha);
        float top = Color.toFloatBits(color.r, color.g, color.b, TOP_ALPHA * alpha);
        new GuardWallShape(p.view.dirToView(dir.x, dir.y, new Vector2()), arc, near).each((x, low, high) -> {
            float rim = y0 + low + HEIGHT - 1;
            strip(p, x0 + x, y0 + low, rim, foot, face);
            // As tall as the foot is steep here, so the bright line has no gaps.
            strip(p, x0 + x, rim, y0 + high + HEIGHT, top, top);
        });
    }

    /**
     * A column one game pixel wide from {@code y0} to {@code y1}, blending from {@code bottom} to {@code top}.
     */
    private static void strip(WorldPainter p, float x, float y0, float y1, float bottom, float top) {
        p.corner(0, x, y0, bottom);
        p.corner(1, x, y1, top);
        p.corner(2, x + 1, y1, top);
        p.corner(3, x + 1, y0, bottom);
        p.drawQuad();
    }
}
