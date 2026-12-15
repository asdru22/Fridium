package io.github.asdru22.fridium.content.pets;

import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;
import java.util.Map;

/**
 * Every pet in the game. Add a new one here to make it known to both server and clients.
 */
public final class Pets {
    /**
     * Declared before the constants: each registers itself here as {@link PetDef#of} builds it.
     */
    static final Registry<String, PetDef> REGISTRY = new Registry<>("pet", PetDef::id);

    /**
     * Quick and fragile: walks faster than a hero, bites within 1.2 tiles after a short wind-up, goes after foes within
     * 5 tiles and is brought back past 10.
     */
    public static final PetDef WOLF = PetDef.of("wolf", "Wolf", Sprites.MISSING_ENTITY,
        Map.of(Stat.MAX_HEALTH, 40.0, Stat.DAMAGE, 6.0, Stat.DEFENSE, 2.0), 4.5f,
        new Strike(1.2f, 0.2f, 0.9f, 0.3f), 5, 10);

    private Pets() {
    }

    /**
     * The pet with id {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static PetDef get(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<PetDef> all() {
        return REGISTRY.all();
    }
}
