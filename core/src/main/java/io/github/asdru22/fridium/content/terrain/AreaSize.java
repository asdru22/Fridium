package io.github.asdru22.fridium.content.terrain;

/**
 * How big the big areas of the run are at a depth: small at depth 1, so a run starts quickly, and as big as their
 * terrain says from depth {@link #FULL_FROM} on.
 *
 * @param growth 0 at depth 1, 1 at full size
 */
public record AreaSize(double growth) {
    /**
     * The first depth with full-size areas.
     */
    public static final int FULL_FROM = 10;
    /**
     * Share of a terrain's own size at depth 1: of its length for open land, of the halls and side rooms for a castle.
     */
    private static final double LAND = 0.7, CASTLE = 0.6;
    /**
     * Chests in a big area, open land or castle, at every depth.
     */
    public static final int CHESTS = 2;
    /**
     * Mobs on open land, at depth 1 and at full size.
     */
    private static final Span FEWEST_MOBS = new Span(15, 20), MOST_MOBS = new Span(24, 34);

    public AreaSize {
        if (!(growth >= 0 && growth <= 1)) throw new IllegalArgumentException("growth " + growth);
    }

    /**
     * The size at {@code depth}, from 1.
     */
    public static AreaSize at(int depth) {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth);
        return new AreaSize(Math.min(1, (depth - 1) / (double) (FULL_FROM - 1)));
    }

    /**
     * Share of its own length open land has. How wide it is stays the same.
     */
    public double landShare() {
        return between(LAND, 1);
    }

    /**
     * Share of its own halls and side rooms a castle has. How big each is stays the same, and mobs come by the room.
     */
    public double castleShare() {
        return between(CASTLE, 1);
    }

    /**
     * How many mobs open land has in all.
     */
    public Span mobs() {
        return new Span((int) Math.round(between(FEWEST_MOBS.min(), MOST_MOBS.min())),
            (int) Math.round(between(FEWEST_MOBS.max(), MOST_MOBS.max())));
    }

    private double between(double first, double full) {
        return first + (full - first) * growth;
    }
}
