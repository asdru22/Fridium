package io.github.asdru22.fridium.content.terrain;

/**
 * How much of one thing, an obstacle or a decoration, terrain grows, and how it clusters. It grows in patches, such as
 * groves, whose places noise decides: they cover {@code cover / density} of the map.
 *
 * @param cover   share of the land's tiles that get one, about, 0 to 1
 * @param density share of a patch's tiles that get one, {@code cover} to 1: higher makes fewer, thicker patches
 * @param patch   tiles across a patch, about
 */
public record Scatter<T>(T kind, double cover, double density, double patch) {
    public Scatter {
        if (kind == null) throw new IllegalArgumentException("Nothing to scatter");
        if (!(cover > 0 && cover <= density && density <= 1))
            throw new IllegalArgumentException("cover " + cover + " and density " + density + " of " + kind);
        if (!(patch > 0)) throw new IllegalArgumentException("patches of " + patch + " tiles of " + kind);
    }

    /**
     * {@code kind} all over the map with no patches, on {@code cover} of its tiles.
     */
    public static <T> Scatter<T> even(T kind, double cover) {
        return new Scatter<>(kind, cover, cover, 1);
    }
}
