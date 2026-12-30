package io.github.asdru22.fridium.content.terrain;

/**
 * The vases and spikes of a castle.
 *
 * @param hallVases vases along the walls of a hall
 * @param sideVases vases along the walls of a side room
 * @param spiked    chance that a side room has a patch of spikes, 0 to 1
 * @param spikes    tiles of such a patch
 */
public record Fittings(Span hallVases, Span sideVases, double spiked, Span spikes) {
    /**
     * A bare castle.
     */
    public static final Fittings NONE = new Fittings(new Span(0, 0), new Span(0, 0), 0, new Span(0, 0));

    public Fittings {
        if (!(spiked >= 0 && spiked <= 1)) throw new IllegalArgumentException("chance of spikes " + spiked);
    }
}
