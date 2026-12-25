package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: what each enemy and pet sounds like, by the look the server names it with, the only thing a client knows
 * a creature by.
 */
final class CreatureSounds {
    private static final Map<String, ActorSounds> BY_LOOK = new HashMap<>();

    static {
        for (var enemy : Enemies.all()) put(enemy.look(), enemy.sounds());
        for (var pet : Pets.all()) put(pet.look(), pet.sounds());
    }

    private CreatureSounds() {
    }

    private static void put(SpriteRef look, ActorSounds sounds) {
        var other = BY_LOOK.putIfAbsent(look.name(), sounds);
        if (other != null && !other.equals(sounds))
            throw new IllegalStateException("Creatures that look like " + look.name() + " must sound alike");
    }

    /**
     * @throws IllegalArgumentException for a look no creature has
     */
    static ActorSounds of(String look) {
        var sounds = BY_LOOK.get(look);
        if (sounds == null) throw new IllegalArgumentException("No creature looks like " + look);
        return sounds;
    }
}
