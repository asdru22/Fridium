package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.SoundRef;

/**
 * Client-side sounds that come from a place in the world, as {@link SoundComponent} entities that
 * {@link io.github.asdru22.fridium.systems.audio.SoundSystem} plays the same frame.
 */
public final class WorldSound {
    private WorldSound() {
    }

    /**
     * Plays {@code sound} once from {@code pos}, in tiles. Spawns an entity: call outside iteration.
     */
    public static void play(World world, SoundRef sound, Vector3 pos) {
        world.spawn().addComponent(SoundComponent.class, new SoundComponent(sound, new Vector3(pos)));
    }

    /**
     * Plays {@code sound}, nothing if null, once from where {@code e} is. Spawns an entity: call outside iteration.
     */
    public static void playAt(World world, SoundRef sound, Entity e) {
        if (sound == null) return;
        e.getComponent(TransformComponent.class).ifPresent(t -> play(world, sound, t.pos));
    }
}
