package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.random.RandomGenerator;

/**
 * Client side: the {@code STONE} look, a round grey pebble, the same from every angle. It chips where it
 * strikes, so one slung from up close, in the air for only a few frames, still shows.
 */
public final class StoneLook implements ProjectileLook {
    private static final Color BODY = new Color(0.55f, 0.56f, 0.6f, 1f);
    private static final Color SHINE = new Color(0.8f, 0.82f, 0.86f, 1f);
    private static final Color SHADE = new Color(0.3f, 0.3f, 0.34f, 1f);

    /**
     * The colours of its chips.
     */
    private static final Color[] CHIPS = {BODY, SHINE, SHADE};

    @Override
    public void draw(Pixmap pixmap, int x0, int y0, int size, float dx, float dy) {
        int x = x0 + size / 2 - 1, y = y0 + size / 2 - 2;
        pixmap.setColor(BODY);
        pixmap.fillRectangle(x, y, 3, 3);
        pixmap.setColor(SHINE);
        pixmap.drawPixel(x, y);
        pixmap.setColor(SHADE);
        pixmap.drawPixel(x + 2, y + 2);
    }

    @Override
    public void launched(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_STONE_LAUNCH, pos);
    }

    @Override
    public void impact(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        WorldSound.play(world, Sounds.PROJECTILE_STONE_IMPACT, pos);
        Sparks.impact(world, pos, dir, CHIPS, rng);
    }
}
