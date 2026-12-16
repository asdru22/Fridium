package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * A player in a started game: its name from the {@link Room}, the {@link HeroSheet} of the hero it plays, which
 * outlives each body and each {@link Match}, and that hero's body in the current match, null before it entered one.
 */
final class Player {
    final String name;
    final HeroSheet sheet;
    Entity hero;

    Player(String name, HeroSheet sheet) {
        this.name = name;
        this.sheet = sheet;
    }
}
