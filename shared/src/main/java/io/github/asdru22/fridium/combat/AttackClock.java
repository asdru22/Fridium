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
    /**
     * Seconds since the last attack started, or since the hero has this body. Counted whatever it wears.
     */
    public float idle;
    /**
     * The {@link io.github.asdru22.fridium.net.Protocol.Input#seq} the latest click came with, and that of the click the
     * latest attack started with (0 before the first), by which the player's client knows its own again.
     */
    public int press, started;
    /**
     * Seconds the latest attack makes the next one wait in all.
     */
    public float wait;
    /**
     * Mana the latest attack took, or would have if time did not stand still for the attacker.
     */
    public double mana;

    public void tick(float delta) {
        timer = Math.max(0, timer - delta);
        idle += delta;
    }

    /**
     * Starts the attack this tick's click asked for, which took {@code mana}: the next one waits {@code seconds}.
     */
    public void start(float seconds, double mana) {
        pressed = false;
        started = press;
        timer = wait = seconds;
        this.mana = mana;
        idle = 0;
    }

    /**
     * Takes this tick's click for something other than an attack; whether there was one.
     */
    public boolean take() {
        boolean clicked = pressed;
        pressed = false;
        return clicked;
    }

    /**
     * Makes the wait after the latest attack {@code seconds} in all, however much of it has passed: 0 for no wait.
     */
    public void changeWait(float seconds) {
        timer = Math.max(0, timer + seconds - wait);
        wait = seconds;
    }

    /**
     * True when the player clicked this tick and the cooldown is over.
     */
    public boolean ready() {
        return pressed && timer <= 0;
    }
}
