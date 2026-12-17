package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a grave: holding the button on it brings back the hero who died there
 * ({@link io.github.asdru22.fridium.systems.level.ReviveSystem}). Whose it is the match knows, which spawned it.
 */
public final class TombstoneComponent implements Component {
}
