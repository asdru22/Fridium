package io.github.asdru22.fridium.content.terrain;

/**
 * How uneven the edge of the land is inside the map's straight bounds.
 *
 * @param inset most tiles the edge comes in from the bounds, 0 for a straight edge
 * @param size  tiles from one bay to the next, about
 */
public record Outline(int inset, double size) {
    public Outline {
        if (inset < 0 || !(size > 0)) throw new IllegalArgumentException("outline inset " + inset + ", size " + size);
    }
}
