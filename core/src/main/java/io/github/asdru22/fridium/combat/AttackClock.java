package io.github.asdru22.fridium.combat;

/**
 * The cooldown and the waiting click of a player's attack. A click during the cooldown stays {@link #queued} and is
 * acted on when the cooldown ends, so clicking early is never lost. {@link Combat#startAttack} reads and resets it.
 */
public final class AttackClock {
    /**
     * Seconds until the next attack is allowed.
     */
    public float timer;
    /**
     * A click not yet acted on: it attacks as soon as the timer runs out. Holds one click at most.
     */
    public boolean queued;

    public void tick(float delta) {
        timer = Math.max(0, timer - delta);
    }

    /**
     * True when a click is waiting and the cooldown is over.
     */
    public boolean ready() {
        return queued && timer <= 0;
    }
}
