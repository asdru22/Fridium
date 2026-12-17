package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero in the lobby: its cooldowns and timed effects stand still and its mana does not refill, and
 * nothing heals it, so going back there gains nothing. Attack speed and everything that is not the hero's own go on as usual.
 */
public final class TimeStoppedComponent implements Component {
}
