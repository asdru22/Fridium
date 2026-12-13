package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.ecs.Component;

/** Marks the player-controlled entity, the one enemies with {@link ChaseAI} hunt. */
public record Player() implements Component {
}
