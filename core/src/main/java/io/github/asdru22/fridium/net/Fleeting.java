package io.github.asdru22.fridium.net;

/**
 * A {@link Protocol} message the next one of its kind replaces, so losing one does no harm: over the internet it is
 * never sent again, as that would only hold up newer ones. Those that arrive do so in order, and on the right side of
 * every {@link Milestone}.
 */
public interface Fleeting {
}
