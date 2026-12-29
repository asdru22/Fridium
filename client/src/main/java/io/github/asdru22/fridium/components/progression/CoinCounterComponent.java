package io.github.asdru22.fridium.components.progression;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the coin counter on the HUD. The server's count ({@link ProgressViewComponent#coins}) already holds
 * coins still flying up to it, so the counter shows that count minus the coins in flight, and ticks up as each lands.
 */
public final class CoinCounterComponent implements Component {
    /**
     * Middle of the counter's icon, in screen pixels with the origin at the window's bottom-left corner, where coins fly
     * to. Set by the system that draws the counter each frame.
     */
    public final Vector2 icon = new Vector2();
    /**
     * Coins taken that have not reached the counter yet.
     */
    public int inFlight;
    /**
     * Counts coins that reached the counter, so the counter can tell one landed.
     */
    public int landings;

    /**
     * Coins on their way to the counter: not shown yet.
     */
    public void launched(int amount) {
        inFlight += amount;
    }

    /**
     * Coins that reached the counter, or vanished on the way: shown from now on.
     */
    public void landed(int amount) {
        inFlight = Math.max(0, inFlight - amount);
        landings++;
    }

    /**
     * What the counter shows of the server's {@code coins}.
     */
    public int shown(int coins) {
        return Math.max(0, coins - inFlight);
    }
}
