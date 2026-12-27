package io.github.asdru22.fridium.combat;

/**
 * The client's guess of its own hero's {@link AttackClock}, to show when the next attack is ready. It starts with the
 * click, and is put right once the server's {@link #answer} to that click arrives. A cue only: the server decides.
 */
public final class AttackMirror {
    private final AttackClock clock = new AttackClock();
    /**
     * Seconds the running cooldown lasts in all.
     */
    private float duration;
    /**
     * The seq of the input with the click that started it, 0 before the first.
     */
    private int input;

    public void tick(float delta) {
        clock.tick(delta);
    }

    /**
     * An attack click was sent with input {@code seq}: starts {@code cooldown} (seconds, from {@link Combat#cooldown})
     * if the last one is over. Like the server, drops a click made during a cooldown. Not to be called for a hero that cannot attack.
     */
    public void click(float cooldown, int seq) {
        clock.pressed = true;
        if (clock.ready()) {
            clock.timer = duration = cooldown;
            input = seq;
        }
        clock.pressed = false;
    }

    /**
     * The server applied every input up to {@code applied}, and the latest attack started with input {@code started}
     * and makes the next wait {@code wait} seconds in all: shorter than guessed after a hit with some weapons, and none
     * after some kills. A click it knows of that started no attack was refused, so nothing cools down here either. Says
     * nothing about a click it did not get yet.
     */
    public void answer(int applied, int started, float wait) {
        if (applied < input) return;
        if (started > input) {
            // One that was thought impossible here, such as without mana where none is needed.
            input = started;
            clock.timer = duration = wait;
        } else if (started == input) {
            clock.timer = Math.max(0, clock.timer + wait - duration);
            duration = wait;
        } else clock.timer = 0;
    }

    /**
     * How much of the cooldown has passed, from 0 to 1; 1 when an attack is ready.
     */
    public float readiness() {
        return clock.timer <= 0 ? 1 : 1 - clock.timer / duration;
    }
}
