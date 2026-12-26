package io.github.asdru22.fridium.systems.audio;

import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.WorldSound;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * Client side: a fanfare when the player's level goes up on the HUD ({@link LevelWatch}). Add it after the systems that move that XP and before {@link SoundSystem}.
 */
public final class LevelUpSoundSystem implements GameSystem {
    private final LevelWatch watch;

    public LevelUpSoundSystem(LevelWatch watch) {
        this.watch = watch;
    }

    @Override
    public void update(World world, float delta) {
        if (watch.gained() > 0) world.firstWith(CameraTargetComponent.class, TransformComponent.class)
            .ifPresent(t -> WorldSound.play(world, Sounds.LOOT_LEVEL_UP, t.pos));
    }
}
