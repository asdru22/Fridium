package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.random.RandomGenerator;

/**
 * Client side: the {@code LIGHT_BEAM} look, a bolt of light: a white-hot core inside a cyan glow, which thins out toward
 * the tail, and the same bolt in other colours. It bursts into {@link Sparks} where it leaves its shooter and where it strikes.
 */
public final class LightBeamLook implements ProjectileLook {
    /**
     * Half the bolt's length, and how far from its middle line the core and the glow reach, in game pixels.
     */
    private static final float HALF = 5.5f, CORE = 0.6f, GLOW = 1.5f;
    public static final Color CORE_COLOR = new Color(0.92f, 1f, 1f, 1f);
    public static final Color GLOW_COLOR = new Color(0.3f, 0.85f, 1f, 1f);
    /**
     * The colours of its {@link Sparks}.
     */
    public static final Color[] SPARKS = {CORE_COLOR, GLOW_COLOR, new Color(0.55f, 0.95f, 1f, 1f)};

    private final Color core, glow;
    private final Color[] sparks;
    private final Color color = new Color();

    /**
     * The cyan one.
     */
    public LightBeamLook() {
        this(CORE_COLOR, GLOW_COLOR, SPARKS);
    }

    private LightBeamLook(Color core, Color glow, Color[] sparks) {
        this.core = core;
        this.glow = glow;
        this.sparks = sparks;
    }

    /**
     * The {@code SUNBEAM} look: a white-gold core inside a golden glow.
     */
    public static LightBeamLook sun() {
        var core = new Color(1f, 0.99f, 0.86f, 1f);
        var glow = new Color(1f, 0.8f, 0.2f, 1f);
        return new LightBeamLook(core, glow, new Color[]{core, glow, new Color(1f, 0.92f, 0.5f, 1f)});
    }

    /**
     * The {@code STORM} look: a pale core inside a violet glow.
     */
    public static LightBeamLook storm() {
        var core = new Color(0.96f, 0.93f, 1f, 1f);
        var glow = new Color(0.62f, 0.4f, 1f, 1f);
        return new LightBeamLook(core, glow, new Color[]{core, glow, new Color(0.55f, 0.75f, 1f, 1f)});
    }

    /**
     * Colours each pixel by its distance to the bolt's middle line, so every angle comes out as thick.
     */
    @Override
    public void draw(Pixmap pixmap, int x0, int y0, int size, float dx, float dy) {
        // The middle pixel's centre, with pixmap y flipped to screen y.
        float cx = size / 2f + 0.5f, cy = size / 2f - 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float px = x + 0.5f - cx, py = cy - (y + 0.5f);
                float along = px * dx + py * dy;
                float across = Math.abs(px * dy - py * dx);
                // Distance past either end of the bolt, rounding its ends off.
                float beyond = Math.max(0, Math.abs(along) - HALF);
                float dist = (float) Math.sqrt(beyond * beyond + across * across);
                // 0 at the tail, 1 at the head.
                float head = Math.clamp((along + HALF) / (2 * HALF), 0f, 1f);
                if (dist <= CORE && head > 0.2f) color.set(core);
                else if (dist <= GLOW) color.set(glow).a = 0.35f + 0.65f * head;
                else continue;
                pixmap.setColor(color);
                pixmap.drawPixel(x0 + x, y0 + y);
            }
        }
    }

    @Override
    public void launched(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_BEAM_LAUNCH, pos);
        Sparks.muzzle(world, pos, dir, sparks, rng);
    }

    @Override
    public void impact(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_BEAM_IMPACT, pos);
        Sparks.impact(world, pos, dir, sparks, rng);
    }
}
