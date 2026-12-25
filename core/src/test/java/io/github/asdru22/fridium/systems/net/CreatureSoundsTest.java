package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.pets.Pets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CreatureSoundsTest {
    /**
     * Clients only get a creature's look, so two that share one cannot sound different.
     */
    @Test
    void everyCreatureIsFoundByItsLook() {
        for (var enemy : Enemies.all()) assertEquals(enemy.sounds(), CreatureSounds.of(enemy.look().name()), enemy.id());
        for (var pet : Pets.all()) assertEquals(pet.sounds(), CreatureSounds.of(pet.look().name()), pet.id());
        assertThrows(IllegalArgumentException.class, () -> CreatureSounds.of("characters/nobody"));
    }
}
