package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.random.RandomGenerator;

/**
 * Client side: the {@code FIREBALL} look, a ball of fire: a yellow-white core in an orange blaze at the head, trailing a
 * red flame that thins out behind it. It throws embers ({@link Sparks} in fire colours) where it leaves its caster and
 * where it strikes.
 */
public final class FireballLook implements ProjectileLook {
    /**
     * How far ahead of the frame's middle the ball's centre sits, the ball's core and blaze radii, and how far its tail
     * trails behind the centre, in game pixels.
     */
    private static final float AHEAD = 1.5f, CORE = 1.2f, BLAZE = 2.6f, TAIL = 6f;
    private static final Color CORE_COLOR = new Color(1f, 0.96f, 0.7f, 1f);
    private static final Color BLAZE_COLOR = new Color(1f, 0.55f, 0.12f, 1f);
    private static final Color TAIL_COLOR = new Color(0.85f, 0.18f, 0.08f, 1f);
    /**
     * The colours of its embers, and of those that rise from whoever burns ({@link EffectSparks}).
     */
    static final Color[] EMBERS = {CORE_COLOR, BLAZE_COLOR, TAIL_COLOR, new Color(1f, 0.78f, 0.25f, 1f)};

    private final Color color = new Color();

    /**
     * Colours each pixel by its distance to the ball's centre, or for the tail to the line behind it, which narrows
     * from the ball's width to nothing, so every angle comes out alike.
     */
    @Override
    public void draw(Pixmap pixmap, int x0, int y0, int size, float dx, float dy) {
        // The middle pixel's centre, with pixmap y flipped to screen y.
        float cx = size / 2f + 0.5f, cy = size / 2f - 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float px = x + 0.5f - cx, py = cy - (y + 0.5f);
                // Along and across the flight, from the ball's centre.
                float along = px * dx + py * dy - AHEAD;
                float across = Math.abs(px * dy - py * dx);
                float dist = (float) Math.sqrt(along * along + across * across);
                if (dist <= CORE) color.set(CORE_COLOR);
                else if (dist <= BLAZE) color.set(BLAZE_COLOR);
                else if (along < 0 && -along <= TAIL) {
                    // 1 at the ball, 0 at the tail's tip.
                    float left = 1 + along / TAIL;
                    if (across > BLAZE * left) continue;
                    color.set(TAIL_COLOR).a = 0.3f + 0.7f * left;
                } else continue;
                pixmap.setColor(color);
                pixmap.drawPixel(x0 + x, y0 + y);
            }
        }
    }

    @Override
    public void launched(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_FIREBALL_LAUNCH, pos);
        Sparks.muzzle(world, pos, dir, EMBERS, rng);
    }

    @Override
    public void impact(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_FIREBALL_IMPACT, pos);
        Sparks.impact(world, pos, dir, EMBERS, rng);
    }
}
