package io.github.asdru22.fridium.level.terrain;

/**
 * Open land as {@link StripStep} lays it out: long and winding, from one end to the other.
 */
record Strip(TerrainPlan plan, End first, End last) {
    /**
     * An end of the strip's middle line, on (f, g) of the plan. The land goes on around it, half the strip's width.
     *
     * @param out   the way out of the land there, in radians from +f toward +g
     * @param along where on the middle line it is, as {@link TerrainPlan#along}
     */
    record End(double f, double g, double out, double along) {
        /**
         * How far beyond the end {@code tile} is, going out.
         */
        double beyond(TerrainPlan plan, int tile) {
            return (plan.f(tile) - f) * Math.cos(out) + (plan.g(tile) - g) * Math.sin(out);
        }

        /**
         * The direction of {@link TerrainPlan#DF} nearest to the way out.
         */
        int way() {
            int best = 0;
            for (int d = 1; d < 4; d++) if (toward(d) > toward(best)) best = d;
            return best;
        }

        private double toward(int d) {
            return TerrainPlan.DF[d] * Math.cos(out) + TerrainPlan.DG[d] * Math.sin(out);
        }
    }
}
