package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: how something held for a while, such as a charge or a beam, takes mana all the time. While its hero's time
 * stands still ({@link TimeStop}, in the lobby) it takes none, as none would refill, but is over after
 * {@link #STOPPED_SECONDS}.
 */
public final class ManaDrain {
    /**
     * Seconds something held lasts where it takes no mana.
     */
    public static final float STOPPED_SECONDS = 5;

    private ManaDrain() {
    }

    /**
     * Whether {@code hero} may still hold what it has held for {@code seconds}.
     */
    public static boolean holds(Entity hero, float seconds) {
        return !TimeStop.stopped(hero) || seconds < STOPPED_SECONDS;
    }

    /**
     * Takes {@code amount} mana from {@code hero}, telling {@code record}; false, taking nothing, if it has less.
     */
    public static boolean take(Entity hero, double amount, CombatRecord record) {
        if (TimeStop.stopped(hero)) return true;
        if (!hero.getComponent(ManaComponent.class).map(mana -> mana.spend(amount)).orElse(false)) return false;
        Credit.ownerOf(hero).ifPresent(owner -> record.manaSpent(owner, amount));
        return true;
    }
}
