package io.github.asdru22.fridium.components.audio;

import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: what a replica sounds like when it attacks, is hit and dies.
 */
public record ActorSoundsComponent(ActorSounds sounds) implements Component {
}
