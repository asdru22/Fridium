package io.github.asdru22.fridium.systems.audio;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.WorldSound;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: lets jumps, and landings from a height, be heard. Add it after
 * {@link io.github.asdru22.fridium.systems.animation.SquishSystem}, which sees them, and before {@link SoundSystem}.
 */
public final class MovementSoundSystem implements GameSystem {
    /**
     * Where someone jumped or landed this frame, played after iterating.
     */
    private final List<Vector3> jumps = new ArrayList<>(), landings = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        world.each(TransformComponent.class, SquishComponent.class, (t, s) -> {
            if (s.jumped) jumps.add(t.pos);
            if (s.landed) landings.add(t.pos);
        });
        for (var at : jumps) WorldSound.play(world, Sounds.MOVEMENT_JUMP, at);
        for (var at : landings) WorldSound.play(world, Sounds.MOVEMENT_LAND, at);
        jumps.clear();
        landings.clear();
    }
}
