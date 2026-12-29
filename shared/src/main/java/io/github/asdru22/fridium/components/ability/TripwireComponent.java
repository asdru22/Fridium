package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.control.ControlComponent;

import java.util.Arrays;
import java.util.Objects;

/**
 * Server side: a tripwire its hero cast that is not strung yet. Its next shots each mark one end of it, where they stop
 * ({@link io.github.asdru22.fridium.combat.perks.MarkWireEnds}); once all have,
 * {@link io.github.asdru22.fridium.systems.ability.WireSystem} strings the wire and removes this.
 */
public final class TripwireComponent implements ControlComponent {
    /**
     * Where each shot stopped, in the order they were shot; null for one not shot yet or still flying.
     */
    public final Vector3[] ends;
    /**
     * How many of its shots were made.
     */
    public int shot;

    public TripwireComponent(int shots) {
        ends = new Vector3[shots];
    }

    /**
     * Whether all its shots were made, though some may still fly.
     */
    public boolean allShot() {
        return shot == ends.length;
    }

    /**
     * Whether all its shots have stopped.
     */
    public boolean allLanded() {
        return Arrays.stream(ends).allMatch(Objects::nonNull);
    }
}
