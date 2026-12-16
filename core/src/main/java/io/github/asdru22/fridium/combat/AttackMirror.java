package io.github.asdru22.fridium.combat;

import java.util.Optional;

/**
 * The client's guess of its own hero's {@link AttackClock}, to show when the next attack is ready. A cue only: the
 * server decides, so a little drift from it does not matter.
 */
public final class AttackMirror {
    private final AttackClock clock = new AttackClock();
    /**
     * Seconds the running cooldown lasts in all.
     */
    private float duration;

    public void tick(float delta) {
        clock.tick(delta);
    }

    /**
     * An attack click was sent: starts {@code cooldown} (seconds, from {@link Combat#cooldown}) if the last one is
     * over. Like the server, drops a click made during a cooldown, and any click of a hero that cannot attack.
     */
    public void click(Optional<Float> cooldown) {
        clock.pressed = true;
        if (clock.ready() && cooldown.isPresent()) clock.timer = duration = cooldown.get();
        clock.pressed = false;
    }

    /**
     * How much of the cooldown has passed, from 0 to 1; 1 when an attack is ready.
     */
    public float readiness() {
        return clock.timer <= 0 ? 1 : 1 - clock.timer / duration;
    }
}
