package io.github.asdru22.fridium.systems.audio;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.WorldSound;
import io.github.asdru22.fridium.sounds.SoundRef;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class SoundSystemTest {
    private static final SoundRef SOUND = new SoundRef("test/sound", List.of("test/sound"));
    private static final float DT = 1 / 60f;

    private record Played(float volume, float pan) {
    }

    private final List<Played> played = new ArrayList<>();
    private final IsoView view = new IsoView(0, 0);
    private long now;
    private final World world = new World().addSystem(new SoundSystem(new SoundBoard(
        (file, volume, pitch, pan) -> played.add(new Played(volume, pan)), new SplittableRandom(1), () -> now += 1000, () -> 1),
        view));

    private Entity listenAt(float f, float g) {
        return world.spawn().addComponent(TransformComponent.class, new TransformComponent(f, g, 0))
            .addComponent(CameraTargetComponent.class, new CameraTargetComponent());
    }

    private Played hear(float f, float g) {
        played.clear();
        WorldSound.play(world, SOUND, new Vector3(f, g, 0));
        world.update(DT);
        return played.isEmpty() ? null : played.getFirst();
    }

    @Test
    void playsOnceAndGoes() {
        listenAt(0, 0);
        assertEquals(new Played(1, 0), hear(0, 0));
        assertTrue(world.first(SoundComponent.class).isEmpty());
        world.update(DT);
        assertEquals(1, played.size());
    }

    @Test
    void fadesWithDistanceToSilence() {
        listenAt(5, 5);
        assertEquals(1, hear(5 + SoundSystem.NEAR, 5).volume());
        float middle = hear(5 + (SoundSystem.NEAR + SoundSystem.FAR) / 2, 5).volume();
        assertEquals(0.5f, middle, 1e-4f);
        assertNull(hear(5 + SoundSystem.FAR, 5));
    }

    @Test
    void comesFromItsSideOfTheScreenAsTheViewIsTurned() {
        listenAt(0, 0);
        float one = hear(4, -4).pan(), other = hear(-4, 4).pan();
        assertTrue(Math.abs(one) > 0.1f && Math.abs(one) <= SoundSystem.MAX_PAN);
        assertEquals(-one, other, 1e-4f);

        view.turn(2);
        view.update(1);
        assertEquals(other, hear(4, -4).pan(), 1e-4f);
    }

    @Test
    void theNearestPlayWhenThereAreTooMany() {
        var frozen = new World().addSystem(new SoundSystem(new SoundBoard(
            (file, volume, pitch, pan) -> played.add(new Played(volume, pan)), new SplittableRandom(1), () -> 0, () -> 1), view));
        frozen.spawn().addComponent(TransformComponent.class, new TransformComponent(0, 0, 0))
            .addComponent(CameraTargetComponent.class, new CameraTargetComponent());
        for (int f = 12; f >= 0; f -= 4) WorldSound.play(frozen, SOUND, new Vector3(f, 0, 0));
        frozen.update(DT);
        assertEquals(1, played.getFirst().volume());
        assertTrue(played.size() < 4);
    }

    @Test
    void listensWhereItLastDidOnceNobodyIsFollowed() {
        assertNull(hear(0, 0), "nobody was followed yet");
        var hero = listenAt(5, 5);
        world.update(DT);
        world.despawn(hero);
        world.removeDespawned();
        assertEquals(1, hear(5, 5).volume());
    }
}
