package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.random.RandomGenerator;

/**
 * Client side: what stood on a tile of the level comes down, in dust and with a crash.
 */
public final class Collapse {
    private Collapse() {
    }

    /**
     * Shows it where {@code change} was just made to {@code level}. Spawns entities: call outside iteration.
     */
    public static void show(World world, Level level, TileChange change, RandomGenerator rng) {
        var at = new Vector3(change.f(), change.g(), level.top(change.f(), change.g()));
        Dust.collapse(world, at, rng);
        WorldSound.play(world, Sounds.COMBAT_BREAK, at);
    }
}
