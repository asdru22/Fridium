package io.github.asdru22.fridium.random;

import java.util.List;
import java.util.SplittableRandom;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Entries picked at random, each with chance weight / total weight. The weights are relative and need not add up to
 * anything in particular: 1, 1, 2 and 50, 50, 100 pick alike. Spawn pools and loot tables both roll through it, so the
 * weight rules (at least one entry, each weight at least 1) live in one place.
 * <p>
 * An entry may also have a quality: with luck, its weight becomes {@code floor(weight + quality * luck)} (never below
 * 0), so luck makes entries with positive quality likelier and entries with negative quality rarer.
 */
public final class Weighted<T> {
    private final List<T> entries;
    private final int[] weights;
    private final double[] qualities;
    private final int total;

    /**
     * An entry list without quality: luck changes nothing.
     *
     * @param weightOf each entry's relative chance, at least 1
     */
    public Weighted(List<T> entries, ToIntFunction<? super T> weightOf) {
        this(entries, weightOf, entry -> 0);
    }

    /**
     * @param weightOf  each entry's relative chance, at least 1
     * @param qualityOf how much each point of luck adds to that entry's weight; negative lowers it
     */
    public Weighted(List<T> entries, ToIntFunction<? super T> weightOf, ToDoubleFunction<? super T> qualityOf) {
        if (entries.isEmpty()) throw new IllegalArgumentException("Nothing to pick from");
        this.entries = List.copyOf(entries);
        weights = new int[this.entries.size()];
        qualities = new double[weights.length];
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            int weight = weightOf.applyAsInt(this.entries.get(i));
            if (weight < 1) throw new IllegalArgumentException("Weight must be at least 1, was " + weight);
            weights[i] = weight;
            qualities[i] = qualityOf.applyAsDouble(this.entries.get(i));
            sum += weight;
        }
        total = sum;
    }

    public List<T> entries() {
        return entries;
    }

    /**
     * One entry, picked by weight, with no luck.
     */
    public T pick(SplittableRandom rng) {
        return pick(rng, 0);
    }

    /**
     * One entry, picked by weight after luck has moved each entry's weight by its quality. If luck would leave every
     * entry at weight 0, the plain weights are used instead.
     */
    public T pick(SplittableRandom rng, double luck) {
        if (luck == 0) return entries.get(index(rng, weights, total));
        var effective = new int[weights.length];
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            effective[i] = (int) Math.max(0, Math.floor(weights[i] + qualities[i] * luck));
            sum += effective[i];
        }
        if (sum == 0) return entries.get(index(rng, weights, total));
        return entries.get(index(rng, effective, sum));
    }

    private static int index(SplittableRandom rng, int[] weights, int total) {
        int at = rng.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            at -= weights[i];
            if (at < 0) return i;
        }
        throw new IllegalStateException("Weights add up to more than their total");
    }
}
