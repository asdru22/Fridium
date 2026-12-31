package io.github.asdru22.fridium.content.pets;

import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.combat.strikes.MeleeBlow;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;

/**
 * Every pet in the game. Add a new one here to make it known to both server and clients.
 */
public final class Pets {
    /**
     * Declared before the constants: each registers itself here as {@link PetBuilder#register} builds it.
     */
    static final Registry<String, PetDef> REGISTRY = new Registry<>("pet", PetDef::id);

    /**
     * Quick and fragile: walks faster than a hero, bites a body within 0.85 tiles after a short wind-up, goes after foes within
     * 5 tiles and is brought back past 10.
     */
    public static final PetDef WOLF = PetDef.builder("wolf")
        .look(Sprites.CHARACTERS_WOLF)
        .sounds(ActorSounds.creature(Sounds.ATTACK_ORC))
        .stat(Stat.MAX_HEALTH, 40)
        .stat(Stat.DAMAGE, 6)
        .stat(Stat.DEFENSE, 2)
        .speed(4.5f)
        .strike(new Strike(0.85f, 0.2f, 0.9f, 0.3f, new MeleeBlow()))
        .aggroRange(5)
        .leash(10)
        .register();

    /**
     * As strong as the {@link #WOLF}, but it scratches.
     */
    public static final PetDef SIAMESE_CAT = PetDef.builder("siamese_cat")
        .look(Sprites.CHARACTERS_SIAMESE_CAT)
        .sounds(ActorSounds.creature(Sounds.ATTACK_DAGGERS))
        .stat(Stat.MAX_HEALTH, 40)
        .stat(Stat.DAMAGE, 6)
        .stat(Stat.DEFENSE, 2)
        .speed(4.5f)
        .strike(new Strike(0.85f, 0.2f, 0.9f, 0.3f, new MeleeBlow()))
        .aggroRange(5)
        .leash(10)
        .register();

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
