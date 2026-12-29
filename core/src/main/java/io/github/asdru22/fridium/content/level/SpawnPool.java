package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.random.Weighted;

import java.util.List;
import java.util.SplittableRandom;

/**
 * The mobs a {@link MarkerKind#MOB} marker may spawn, each with chance weight / total weight. Belongs to one level,
 * which names it, so markers share pools: making a level's orcs tougher is one change to its pool.
 */
public final class SpawnPool {
    private final String name;
    private final Weighted<Entry> entries;

    public SpawnPool(String name, List<Entry> entries) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("A spawn pool needs a name");
        if (entries.isEmpty()) throw new IllegalArgumentException("Spawn pool " + name + " has no mob");
        this.name = name;
        this.entries = new Weighted<>(entries, Entry::weight);
    }

    /**
     * A pool of {@code enemy} alone, named by its id, for a marker that must spawn that one.
     */
    public static SpawnPool only(EnemyDef enemy) {
        return new SpawnPool(enemy.id(), List.of(new Entry(enemy, 1)));
    }

    public String name() {
        return name;
    }

    public List<Entry> entries() {
        return entries.entries();
    }

    /**
     * One mob, picked by weight.
     */
    public EnemyDef roll(SplittableRandom rng) {
        return entries.pick(rng).enemy();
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
