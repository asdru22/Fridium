package io.github.asdru22.fridium.content.terrain;

/**
 * How uneven the edge of the land is.
 *
 * @param inset tiles from the deepest bay to the furthest point of the edge, 0 for a smooth edge
 * @param size  tiles from one bay to the next, about
 */
public record Outline(int inset, double size) {
    public Outline {
        if (inset < 0 || !(size > 0)) throw new IllegalArgumentException("outline inset " + inset + ", size " + size);
    }
}
