package io.github.asdru22.fridium.systems.audio;

import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.WorldSound;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * Client side: a fanfare when the player's level goes up on the HUD, which is once the XP that did it has flown into the
 * hero. Add it after the systems that move that XP and before {@link SoundSystem}.
 */
public final class LevelUpSoundSystem implements GameSystem {
    private final ProgressViewComponent progress;
    private final XpCounterComponent xp;
    /**
     * The level last shown; negative before the server's first report, which is no level up.
     */
    private int level = -1;

    public LevelUpSoundSystem(ProgressViewComponent progress, XpCounterComponent xp) {
        this.progress = progress;
        this.xp = xp;
    }

    @Override
    public void update(World world, float delta) {
        if (!progress.known) return;
        int shown = xp.shown(progress).level();
        boolean up = level >= 0 && shown > level;
        level = shown;
        if (up) world.firstWith(CameraTargetComponent.class, TransformComponent.class)
            .ifPresent(t -> WorldSound.play(world, Sounds.LOOT_LEVEL_UP, t.pos));
    }
}
