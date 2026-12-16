package io.github.asdru22.fridium.net;

import java.util.function.ToDoubleFunction;

/**
 * A stat a {@link Protocol.GameSummary} names a leader for, and which total of a {@link Protocol.PlayerSummary} it
 * ranks by. A new award is a new constant here and its title on the client.
 */
public enum AwardKind {
    MOST_DAMAGE_DEALT(p -> p.damageDealt),
    MOST_DAMAGE_TAKEN(p -> p.damageTaken),
    MOST_DEATHS(p -> p.deaths),
    MOST_HEALING(p -> p.healed);

    private final ToDoubleFunction<Protocol.PlayerSummary> value;

    AwardKind(ToDoubleFunction<Protocol.PlayerSummary> value) {
        this.value = value;
    }

    /**
     * What {@code player} scored in this award's stat.
     */
    public double of(Protocol.PlayerSummary player) {
        return value.applyAsDouble(player);
    }
}
