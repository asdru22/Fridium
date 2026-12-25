package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.random.RandomGenerator;

/**
 * Client side: the {@code "arrow"} look, a short line of pixels from fletching to tip.
 */
public final class ArrowLook implements ProjectileLook {
    /**
     * Arrow length in game pixels, from fletching to tip.
     */
    private static final int LENGTH = 7;
    private static final Color SHAFT = new Color(0.55f, 0.38f, 0.24f, 1f);
    private static final Color TIP = new Color(0.78f, 0.8f, 0.84f, 1f);
    private static final Color FLETCHING = new Color(0.95f, 0.91f, 0.82f, 1f);

    @Override
    public void draw(Pixmap pixmap, int x0, int y0, int size, float dx, float dy) {
        for (int i = 0; i < LENGTH; i++) {
            float along = i - (LENGTH - 1) / 2f;
            pixmap.setColor(i == 0 ? FLETCHING : i == LENGTH - 1 ? TIP : SHAFT);
            // Pixmap rows grow downward, screen y grows upward.
            pixmap.drawPixel(x0 + size / 2 + Math.round(dx * along), y0 + size / 2 - 1 - Math.round(dy * along));
        }
    }

    @Override
    public void launched(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_ARROW_LAUNCH, pos);
    }

    @Override
    public void impact(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_ARROW_IMPACT, pos);
    }
}
