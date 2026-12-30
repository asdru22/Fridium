package io.github.asdru22.fridium.combat;

/**
 * Server side: one cast that placed kegs, shared by all of them
 * ({@link io.github.asdru22.fridium.components.ability.KegComponent#cast}).
 */
public final class KegCast {
    /**
     * The {@link Cooldowns} id of the ability that was cast.
     */
    public final String ability;
    /**
     * Seconds its kegs took off that cooldown so far ({@link io.github.asdru22.fridium.combat.upgrades.Salvage}).
     */
    public float saved;

    public KegCast(String ability) {
        this.ability = ability;
    }
}
