package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.Level;

/**
 * A big area of the run.
 *
 * @param npc a free tile near the way from the entrance to the exit, for someone who stands there and trades. Nothing
 *            else is on it or right beside it, and no marker says where it is yet
 */
public record BigArea(Level level, Spot npc) {
}
