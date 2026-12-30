package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * A piece of an electric wire between two pegs, from {@code start} to {@code end} of the way from {@code from} to
 * {@code to}, 0 to 1: a jagged line of pixels that jumps to another shape many times a second, with a glow around it.
 * Its first and last piece have a peg at their end.
 */
record WireDraw(Vector3 from, Vector3 to, float start, float end, float depth) implements WorldDrawable {
    /**
     * The wire, the glow around it, and the pegs it hangs from with their outline. In the game they were in {@code Palette}.
     */
    private static final Color WIRE = new Color(0.93f, 1f, 1f, 1f);
    private static final Color WIRE_GLOW = new Color(0.25f, 0.65f, 1f, 0.5f);
    private static final Color WIRE_PEG = new Color(0.62f, 0.66f, 0.76f, 1f);
    private static final Color WIRE_PEG_EDGE = new Color(0.16f, 0.17f, 0.24f, 1f);
    /**
     * Blocks over the ground the wire hangs.
     */
    static final float HEIGHT = 0.4f;
    /**
     * Shapes a second.
     */
    private static final int FLICKER = 14;
    /**
     * Pixels between two bends, and how far a bend is off the straight line at most.
     */
    private static final int BEND = 4, OFF = 2;

    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var screen = p.toScreen(from);
        float x = p.snap(screen.x + Iso.SPRITE_CENTER), y = p.snap(screen.y + Iso.FEET);
        screen = p.toScreen(to);
        int dx = Math.round(screen.x + Iso.SPRITE_CENTER - x), dy = Math.round(screen.y + Iso.FEET - y);
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        boolean flat = Math.abs(dx) >= Math.abs(dy);
        int shape = (int) (p.time * FLICKER);
        // Counted along the whole wire, so the pieces join without a gap. The glow first, or it would lie over the wire.
        int first = Math.round(steps * start), last = Math.round(steps * end);
        for (boolean glow : new boolean[]{true, false}) {
            for (int i = first; i < last; i++) {
                int before = off(Math.max(0, i - 1), steps, shape), now = off(i, steps, shape);
                // From where the last pixel was, so a steep bend has no hole.
                int low = Math.min(now, before < now ? before + 1 : before > now ? before - 1 : now);
                int high = Math.max(now, before < now ? before + 1 : before > now ? before - 1 : now);
                if (glow) {
                    low--;
                    high++;
                }
                float px = x + Math.round((float) dx * i / steps), py = y + Math.round((float) dy * i / steps);
                p.fill(flat ? px : px + low, flat ? py + low : py, flat ? 1 : high - low + 1, flat ? high - low + 1 : 1,
                    glow ? WIRE_GLOW : WIRE);
            }
        }
        if (start <= 0) peg(p, x, y);
        if (end >= 1) peg(p, x + dx, y + dy);
        p.batch.setColor(Color.WHITE);
    }

    /**
     * The peg that holds an end of the wire at (x, y), down to the ground.
     */
    private static void peg(WorldPainter p, float x, float y) {
        int height = Math.round(HEIGHT * 2 * Iso.UNIT);
        p.fill(x - 1, y - height - 1, 3, height + 3, WIRE_PEG_EDGE);
        p.fill(x, y - height, 1, height + 1, WIRE_PEG);
        p.fill(x, y + 1, 1, 1, WIRE);
    }

    /**
     * How many pixels off the straight line pixel {@code i} of {@code steps} is, in {@code shape}.
     */
    static int off(int i, int steps, int shape) {
        int bend = i / BEND;
        float along = (float) (i % BEND) / BEND;
        return Math.round(bend(bend, steps, shape) * (1 - along) + bend(bend + 1, steps, shape) * along);
    }

    /**
     * How far off bend number {@code bend} is; none at both ends, where the pegs hold the wire.
     */
    private static int bend(int bend, int steps, int shape) {
        if (bend == 0 || bend * BEND >= steps) return 0;
        // Any numbers that mix well: neighbours, and one shape and the next, must not look alike.
        int mixed = (bend * 0x9E3779B9) ^ (shape * 0x85EBCA6B);
        mixed = (mixed ^ (mixed >>> 15)) * 0xC2B2AE35;
        return Math.floorMod(mixed ^ (mixed >>> 13), 2 * OFF + 1) - OFF;
    }
}
