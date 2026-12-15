package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.enemies.EnemyDef;

import java.util.List;
import java.util.SplittableRandom;

/**
 * The mobs a {@link MarkerKind#MOB} marker may spawn, each with chance weight / total weight. Belongs to one level,
 * which names it, so markers share pools: making a level's orcs tougher is one change to its pool.
 */
public final class SpawnPool {
    private final String name;
    private final List<Entry> entries;
    private final int totalWeight;

    public SpawnPool(String name, List<Entry> entries) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("A spawn pool needs a name");
        if (entries.isEmpty()) throw new IllegalArgumentException("Spawn pool " + name + " has no mob");
        this.name = name;
        this.entries = List.copyOf(entries);
        int total = 0;
        for (var entry : entries) total += entry.weight();
        totalWeight = total;
    }

    public String name() {
        return name;
    }

    public List<Entry> entries() {
        return entries;
    }

    /**
     * One mob, picked by weight.
     */
    public EnemyDef roll(SplittableRandom rng) {
        int at = rng.nextInt(totalWeight);
        for (var entry : entries) {
            at -= entry.weight();
            if (at < 0) return entry.enemy();
        }
        throw new IllegalStateException("Weights add up to more than their total");
    }

    /**
     * {@code enemy} with relative chance {@code weight}, at least 1.
     */
    public record Entry(EnemyDef enemy, int weight) {
        public Entry {
            if (weight < 1) throw new IllegalArgumentException("Spawn weight must be at least 1");
        }
    }
}
