package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.render.Palette;

/**
 * A piece of a grappling hook's rope, two game pixels thick, from {@code from} to {@code to} of the way between the
 * hero's hand and the hook, 0 to 1. The last piece has the hook at its end, its claws turned back along the rope.
 */
record HookDraw(Vector3 hand, Vector3 head, float from, float to, float depth) implements WorldDrawable {
    /**
     * The hook's pixels when it points right and when it points up and right, x and y from its tip. Two drawn shapes,
     * mirrored and turned to the nearest of eight directions, as one turned freely would fall apart into single pixels.
     */
    private static final int[][] STRAIGHT = {{0, 0}, {-1, 0}, {-2, 0}, {-3, 0}, {-1, 1}, {-2, 2}, {-3, 2}, {-1, -1},
        {-2, -2}, {-3, -2}};
    private static final int[][] DIAGONAL = {{0, 0}, {-1, -1}, {-2, -2}, {-1, 0}, {-2, 0}, {-3, -1}, {0, -1}, {0, -2},
        {-1, -3}};
    /**
     * Pixels of rope between two darker ones, for its strands.
     */
    private static final int STRAND = 3;

    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var screen = p.toScreen(hand);
        float x = p.snap(screen.x + Iso.SPRITE_CENTER), y = p.snap(screen.y + Iso.FEET);
        screen = p.toScreen(head);
        int dx = Math.round(screen.x + Iso.SPRITE_CENTER - x), dy = Math.round(screen.y + Iso.FEET - y);
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        boolean flat = Math.abs(dx) >= Math.abs(dy);
        // Counted along the whole rope, so the pieces join without a gap.
        for (int i = Math.round(steps * from); i < Math.round(steps * to); i++) {
            float px = x + Math.round((float) dx * i / steps), py = y + Math.round((float) dy * i / steps);
            p.fill(px, py, 1, 1, i % STRAND == 0 ? Palette.ROPE_SHADE : Palette.ROPE);
            p.fill(flat ? px : px + 1, flat ? py - 1 : py, 1, 1, Palette.ROPE_SHADE);
        }
        if (to >= 1) hook(p, x + dx, y + dy, dx, dy);
        p.batch.setColor(Color.WHITE);
    }

    /**
     * The hook with its tip at (x, y), at the end of a rope that runs (dx, dy) pixels, outlined like the characters.
     */
    private static void hook(WorldPainter p, float x, float y, int dx, int dy) {
        int eighth = Math.floorMod(Math.round(MathUtils.atan2(dy, dx) / (MathUtils.PI / 4)), 8);
        var shape = eighth % 2 == 0 ? STRAIGHT : DIAGONAL;
        // Both shapes point into the first quarter; each further one turns them left once.
        int turns = eighth / 2;
        for (var pixel : shape) {
            float px = x + turnedX(pixel, turns), py = y + turnedY(pixel, turns);
            p.fill(px - 1, py, 3, 1, Palette.HOOK_SHADE);
            p.fill(px, py - 1, 1, 3, Palette.HOOK_SHADE);
        }
        for (var pixel : shape) p.fill(x + turnedX(pixel, turns), y + turnedY(pixel, turns), 1, 1, Palette.HOOK);
    }

    private static int turnedX(int[] pixel, int turns) {
        return switch (turns) {
            case 0 -> pixel[0];
            case 1 -> -pixel[1];
            case 2 -> -pixel[0];
            default -> pixel[1];
        };
    }

    private static int turnedY(int[] pixel, int turns) {
        return turnedX(pixel, (turns + 3) % 4);
    }
}
