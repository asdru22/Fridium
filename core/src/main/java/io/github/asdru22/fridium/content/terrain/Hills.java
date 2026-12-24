package io.github.asdru22.fridium.content.terrain;

/**
 * How high the land rises and how it climbs there. Next tiles never differ by more than a block, so every hill can be
 * climbed.
 *
 * @param size   tiles from one hill to the next, about
 * @param flat   share of the land at floor height, 0 to 1; paths and the slopes down to them make it a little more
 * @param max    most blocks a hill rises above the floor, a multiple of 0.5
 * @param ledges share of the land whose hills climb in whole blocks, which take a jump, 0 to 1; elsewhere they climb
 *               in half blocks, which are walked up
 */
public record Hills(double size, double flat, float max, double ledges) {
    public Hills {
        if (!(size > 0)) throw new IllegalArgumentException("hills of size " + size);
        if (!(flat >= 0 && flat <= 1) || !(ledges >= 0 && ledges <= 1))
            throw new IllegalArgumentException("hills flat " + flat + ", ledges " + ledges);
        if (!(max >= 0) || max * 2 != Math.rint(max * 2)) throw new IllegalArgumentException("hills up to " + max);
    }
}
