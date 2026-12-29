package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.looks.LightBeamLook;

/**
 * A piece of the endless Light Beam a hero holds, from {@code start} to {@code end} of the way from {@code from} to
 * {@code to}, 0 to 1: a white-hot core in a glow that shivers, both thicker the stronger it is. Its first and last piece
 * have a flare at their end.
 */
record HeldBeamDraw(Vector3 from, Vector3 to, float start, float end, float strength, float depth)
    implements WorldDrawable {
    /**
     * Pixels the core gets thicker as the beam gets fully charged, and again overcharged, and the thickest it gets.
     */
    private static final float GROWTH = 2;
    private static final int THICKEST = 5;
    /**
     * Pixels of glow on each side of the core, and one more where it shivers.
     */
    private static final int GLOW = 1;
    /**
     * Times a second the glow shivers, and pixels between two places it is thicker.
     */
    private static final int SHIVERS = 20, WAVE = 7;
    private static final Color HALO = new Color(LightBeamLook.GLOW_COLOR.r, LightBeamLook.GLOW_COLOR.g,
        LightBeamLook.GLOW_COLOR.b, 0.55f);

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
        int core = core(strength), low = -(core / 2), time = (int) (p.time * SHIVERS);
        // Counted along the whole beam, so the pieces join without a gap. The glow first, or it would lie over the core.
        int first = Math.round(steps * start), last = Math.round(steps * end);
        for (boolean glow : new boolean[]{true, false}) {
            for (int i = first; i < last; i++) {
                int around = !glow ? 0 : Math.floorMod(i - time * 2, WAVE) < 2 ? GLOW + 1 : GLOW;
                float px = x + Math.round((float) dx * i / steps), py = y + Math.round((float) dy * i / steps);
                int thick = core + 2 * around;
                p.fill(flat ? px : px + low - around, flat ? py + low - around : py, flat ? 1 : thick, flat ? thick : 1,
                    glow ? HALO : LightBeamLook.CORE_COLOR);
            }
        }
        if (start <= 0) flare(p, x, y, core);
        if (end >= 1) flare(p, x + dx, y + dy, core);
        p.batch.setColor(Color.WHITE);
    }

    /**
     * Pixels the core of a beam of {@code strength}, 1 as it begins, is thick.
     */
    static int core(float strength) {
        return Math.clamp(1 + Math.round((strength - 1) * GROWTH), 1, THICKEST);
    }

    private static void flare(WorldPainter p, float x, float y, int core) {
        int reach = core / 2 + 2;
        p.fill(x - reach, y - reach + 1, 2 * reach + 1, 2 * reach - 1, HALO);
        p.fill(x - reach + 1, y - reach, 2 * reach - 1, 2 * reach + 1, HALO);
        p.fill(x - reach + 1, y - reach + 1, 2 * reach - 1, 2 * reach - 1, LightBeamLook.CORE_COLOR);
    }
}
