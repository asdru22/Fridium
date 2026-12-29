package io.github.asdru22.fridium.components.control;

import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Marks a player-controlled entity, which enemies with {@link ChaseAIComponent} hunt. On the server every hero has it;
 * on a client only the client's own hero does, which the HUD shows.
 */
public record PlayerComponent() implements Component {
}
