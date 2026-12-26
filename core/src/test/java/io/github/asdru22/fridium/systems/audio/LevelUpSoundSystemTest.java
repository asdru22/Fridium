package io.github.asdru22.fridium.systems.audio;

import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LevelUpSoundSystemTest {
    private final ProgressViewComponent progress = new ProgressViewComponent();
    private final XpCounterComponent xp = new XpCounterComponent();
    private final World world = new World().addSystem(new LevelUpSoundSystem(new LevelWatch(progress, xp)));

    LevelUpSoundSystemTest() {
        world.spawn().addComponent(CameraTargetComponent.class, new CameraTargetComponent())
            .addComponent(TransformComponent.class, new TransformComponent(0, 0, 0));
    }

    /**
     * Sounds played in all, one frame later.
     */
    private int played() {
        world.update(1 / 60f);
        var count = new int[1];
        world.each(SoundComponent.class, s -> count[0]++);
        return count[0];
    }

    @Test
    void theLevelTheHeroComesWithIsSilent() {
        assertEquals(0, played());
        progress.known = true;
        progress.level = 7;
        assertEquals(0, played());
    }

    @Test
    void aLevelIsHeardOnceItsXpHasLanded() {
        progress.known = true;
        progress.level = 1;
        played();
        progress.level = 2;
        progress.xp = 3;
        xp.launched(10);
        assertEquals(0, played());
        xp.landed(10);
        assertEquals(1, played());
        assertEquals(1, played());
    }
}
