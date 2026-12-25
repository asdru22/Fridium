package io.github.asdru22.fridium.components.audio;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.sounds.SoundRef;

/**
 * Client side: a sound to play once, coming from {@code pos}, in tiles.
 */
public record SoundComponent(SoundRef sound, Vector3 pos) implements Component {
}
