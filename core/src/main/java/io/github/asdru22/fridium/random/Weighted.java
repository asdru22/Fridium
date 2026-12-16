package io.github.asdru22.fridium.random;

import java.util.List;
import java.util.SplittableRandom;
import java.util.function.ToIntFunction;

/**
 * Entries picked at random, each with chance weight / total weight. Spawn pools and loot tables both roll through it,
 * so the weight rules (at least one entry, each weight at least 1) live in one place.
 */
public final class Weighted<T> {
    private final List<T> entries;
    private final int[] weights;
    private final int total;

    /**
     * @param weightOf each entry's relative chance, at least 1
     */
    public Weighted(List<T> entries, ToIntFunction<? super T> weightOf) {
        if (entries.isEmpty()) throw new IllegalArgumentException("Nothing to pick from");
        this.entries = List.copyOf(entries);
        weights = new int[this.entries.size()];
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            int weight = weightOf.applyAsInt(this.entries.get(i));
            if (weight < 1) throw new IllegalArgumentException("Weight must be at least 1, was " + weight);
            weights[i] = weight;
            sum += weight;
        }
        total = sum;
    }

    public List<T> entries() {
        return entries;
    }

    /**
     * One entry, picked by weight.
     */
    public T pick(SplittableRandom rng) {
        int at = rng.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            at -= weights[i];
            if (at < 0) return entries.get(i);
        }
        throw new IllegalStateException("Weights add up to more than their total");
    }
}
