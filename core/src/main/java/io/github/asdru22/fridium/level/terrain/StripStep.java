package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.random.Noise;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Decides which tiles are land: a long strip around a middle line that swings from side to side, never back, with noise
 * cutting into its edge, and round pockets off it, each joined to it by a short neck. Leaves one piece of land, all of
 * it connected.
 */
final class StripStep {
    /**
     * How far the middle line turns off its main direction as it swings, in radians: below a right angle, so it never
     * meets itself.
     */
    private static final double SWING_MIN = Math.toRadians(60), SWING_MAX = Math.toRadians(80);
    /**
     * Length of a whole swing, left, right and back, in widths of the strip.
     */
    private static final double SWING_LENGTH_MIN = 4, SWING_LENGTH_MAX = 5;
    /**
     * How far apart the ends of the middle line are, at least, as a share of its length: a strip bent further would bring
     * its exit back beside its entrance.
     */
    private static final double SPREAD = 0.6;
    /**
     * Tiles from one point of the middle line to the next.
     */
    private static final double STEP = 0.5;
    /**
     * Tiles across a pocket from its middle, at least and at most: room for a chest or a door with a camp before it.
     */
    private static final double POCKET_MIN = 6, POCKET_MAX = 7.5;
    /**
     * Tiles between a pocket and the strip or another pocket, at least, and half the width of the neck that bridges them.
     */
    private static final double GAP = 2.5, NECK = 2.5;
    /**
     * Rolls for a place for one pocket before the strip is given up, and strips before the land is.
     */
    private static final int POCKET_TRIES = 60, TRIES = 500;
    /**
     * Stretches the noise, which seldom gets near -1 or 1, so bays do reach the whole inset.
     */
    private static final double CONTRAST = 1.6;

    private final TerrainDef terrain;
    private final SplittableRandom rng;
    /**
     * Tiles from the middle line to the edge, at most.
     */
    private final double reach;
    /**
     * The points of the middle line, and the way it goes at each, in radians.
     */
    private final double[] f, g, heading;
    private final List<Pocket> pockets = new ArrayList<>();

    private StripStep(TerrainDef terrain, SplittableRandom rng) {
        this.terrain = terrain;
        this.rng = rng;
        reach = (terrain.width() + terrain.outline().inset()) / 2.0;
        // The ends are round, half the width beyond the middle line.
        int points = (int) Math.round((terrain.length() - terrain.width()) / STEP) + 1;
        f = new double[points];
        g = new double[points];
        heading = new double[points];
        double ahead = rng.nextDouble(2 * Math.PI), swing = rng.nextDouble(SWING_MIN, SWING_MAX);
        double length = rng.nextDouble(SWING_LENGTH_MIN, SWING_LENGTH_MAX) * terrain.width();
        double phase = rng.nextDouble(2 * Math.PI);
        for (int i = 0; i < points; i++) {
            heading[i] = ahead + swing * Math.sin(phase + 2 * Math.PI * i * STEP / length);
            if (i == 0) continue;
            f[i] = f[i - 1] + STEP * Math.cos(heading[i]);
            g[i] = g[i - 1] + STEP * Math.sin(heading[i]);
        }
    }

    /**
     * The land of {@code terrain}, with {@code pockets} pockets off it.
     *
     * @throws IllegalStateException if the pockets do not fit beside it
     */
    static Strip run(TerrainDef terrain, int pockets, long seed) {
        var rng = new SplittableRandom(Seeds.of(seed, "shape"));
        for (int i = 0; i < TRIES; i++) {
            var step = new StripStep(terrain, rng);
            if (step.spread() && step.growPockets(pockets)) return step.carve(new Noise(Seeds.of(seed, "edge")));
        }
        throw new IllegalStateException("No room for " + pockets + " pockets on terrain " + terrain.id());
    }

    private boolean spread() {
        int last = f.length - 1;
        return Math.hypot(f[last] - f[0], g[last] - g[0]) >= SPREAD * last * STEP;
    }

    private boolean growPockets(int count) {
        for (int i = 0; i < count; i++) {
            boolean grown = false;
            for (int t = 0; t < POCKET_TRIES && !grown; t++) grown = growPocket();
            if (!grown) return false;
        }
        return true;
    }

    /**
     * Adds a pocket beside a point of the middle line, if nothing else is too near.
     */
    private boolean growPocket() {
        int at = rng.nextInt(f.length);
        double radius = rng.nextDouble(POCKET_MIN, POCKET_MAX), away = reach + GAP + radius;
        double toward = heading[at] + (rng.nextBoolean() ? 1 : -1) * Math.PI / 2;
        double pf = f[at] + away * Math.cos(toward), pg = g[at] + away * Math.sin(toward);
        for (int i = 0; i < f.length; i++) if (Math.hypot(f[i] - pf, g[i] - pg) < away - 1e-6) return false;
        for (var other : pockets)
            if (Math.hypot(other.f - pf, other.g - pg) < other.radius + radius + GAP) return false;
        pockets.add(new Pocket(pf, pg, radius, f[at], g[at]));
        return true;
    }

    private Strip carve(Noise noise) {
        double f0 = Double.POSITIVE_INFINITY, g0 = f0, f1 = Double.NEGATIVE_INFINITY, g1 = f1;
        for (int i = 0; i < f.length; i++) {
            f0 = Math.min(f0, f[i] - reach);
            f1 = Math.max(f1, f[i] + reach);
            g0 = Math.min(g0, g[i] - reach);
            g1 = Math.max(g1, g[i] + reach);
        }
        for (var pocket : pockets) {
            f0 = Math.min(f0, pocket.f - pocket.radius);
            f1 = Math.max(f1, pocket.f + pocket.radius);
            g0 = Math.min(g0, pocket.g - pocket.radius);
            g1 = Math.max(g1, pocket.g + pocket.radius);
        }
        // The outermost tiles are never land.
        int left = (int) Math.ceil(f0) - 1, low = (int) Math.ceil(g0) - 1;
        var plan = new TerrainPlan((int) Math.floor(f1) - left + 2, (int) Math.floor(g1) - low + 2);
        for (int tile = 0; tile < plan.size(); tile++) carve(plan, tile, plan.f(tile) + left, plan.g(tile) + low, noise);
        keepLargest(plan);
        int last = f.length - 1;
        return new Strip(plan, new Strip.End(f[0] - left, g[0] - low, heading[0] + Math.PI, 0),
            new Strip.End(f[last] - left, g[last] - low, heading[last], last * STEP));
    }

    /**
     * Decides whether {@code tile}, at (tf, tg) of the middle line's plane, is land.
     */
    private void carve(TerrainPlan plan, int tile, double tf, double tg, Noise noise) {
        int nearest = 0;
        double off = Double.POSITIVE_INFINITY;
        for (int i = 0; i < f.length; i++) {
            double distance = Math.hypot(f[i] - tf, g[i] - tg);
            if (distance >= off) continue;
            off = distance;
            nearest = i;
        }
        plan.along[tile] = nearest * STEP;
        plan.off[tile] = off;
        double size = terrain.outline().size();
        double cut = terrain.outline().inset()
            * Math.clamp(0.5 + CONTRAST / 2 * noise.at(plan.f(tile) / size, plan.g(tile) / size, 2), 0, 1);
        plan.land[tile] = off <= reach - cut;
        for (int i = 0; i < pockets.size() && !plan.land[tile]; i++) {
            if (!pockets.get(i).contains(tf, tg, cut / 2)) continue;
            plan.land[tile] = true;
            plan.pocket[tile] = i + 1;
        }
    }

    /**
     * Drops every piece of land but the largest.
     */
    private static void keepLargest(TerrainPlan plan) {
        var piece = new int[plan.size()];
        int pieces = 0, largest = 0, most = 0;
        for (int start = 0; start < plan.size(); start++) {
            if (!plan.land[start] || piece[start] != 0) continue;
            int number = ++pieces, tiles = 0;
            piece[start] = number;
            var next = new ArrayDeque<>(Arrays.asList(start));
            while (!next.isEmpty()) {
                int tile = next.poll();
                tiles++;
                for (int d = 0; d < 4; d++) {
                    int n = plan.neighbor(tile, d);
                    if (n < 0 || piece[n] != 0) continue;
                    piece[n] = number;
                    next.add(n);
                }
            }
            if (tiles > most) {
                most = tiles;
                largest = number;
            }
        }
        for (int i = 0; i < plan.size(); i++) plan.land[i] &= piece[i] == largest;
    }

    /**
     * Round land around (f, g), and the neck from there to (fromF, fromG) on the middle line.
     */
    private record Pocket(double f, double g, double radius, double fromF, double fromG) {
        /**
         * Whether it holds (tf, tg), its round part {@code cut} smaller.
         */
        boolean contains(double tf, double tg, double cut) {
            if (Math.hypot(tf - f, tg - g) <= radius - cut) return true;
            double df = fromF - f, dg = fromG - g;
            double t = Math.clamp(((tf - f) * df + (tg - g) * dg) / (df * df + dg * dg), 0, 1);
            return Math.hypot(tf - f - t * df, tg - g - t * dg) <= NECK;
        }
    }
}
