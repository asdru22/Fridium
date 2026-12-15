package io.github.asdru22.fridium.combat;

/**
 * The cooldown and this tick's click of a player's attack. A click during the cooldown is dropped, not kept for later:
 * the player attacks only when they click with the cooldown over. {@link Combat#startAttack} reads it.
 */
public final class AttackClock {
    /**
     * Seconds until the next attack is allowed.
     */
    public float timer;
    /**
     * Whether the player clicked to attack this tick. Set anew every tick by the player's input, so it never carries over.
     */
    public boolean pressed;

    public void tick(float delta) {
        timer = Math.max(0, timer - delta);
    }

    /**
     * True when the player clicked this tick and the cooldown is over.
     */
    public boolean ready() {
        return pressed && timer <= 0;
    }
}
