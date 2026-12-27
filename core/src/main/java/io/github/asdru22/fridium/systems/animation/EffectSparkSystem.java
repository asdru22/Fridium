package io.github.asdru22.fridium.systems.animation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EffectSparks;
import io.github.asdru22.fridium.entities.Sparks;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Client side: lets sparks rise from everyone with an effect that throws them ({@link EffectSparks}), such as whoever
 * burns. Add it before {@link io.github.asdru22.fridium.systems.render.ParticleSystem}.
 */
public final class EffectSparkSystem implements GameSystem {
    /**
     * Seconds between two bursts.
     */
    private static final float PERIOD = 0.1f;

    private final RandomGenerator rng;
    private final List<Burst> bursts = new ArrayList<>();
    private float wait = PERIOD;

    public EffectSparkSystem(RandomGenerator rng) {
        this.rng = rng;
    }

    @Override
    public void update(World world, float delta) {
        wait -= delta;
        if (wait > 0) return;
        wait = PERIOD;
        world.each(TransformComponent.class, EffectIconsComponent.class, (at, effects) -> {
            for (int i = 0; i < effects.size(); i++) {
                var colors = EffectSparks.of(effects.effect(i));
                if (colors != null) bursts.add(new Burst(at.pos, colors));
            }
        });
        // Spawned after the loop: spawning adds to the entity list being iterated.
        for (var burst : bursts) Sparks.rise(world, burst.at, burst.colors, rng);
        bursts.clear();
    }

    private record Burst(Vector3 at, Color[] colors) {
    }
}
