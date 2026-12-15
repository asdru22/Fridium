package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ItemDef;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Consumer;

/**
 * What a mob or chest may give a player: weighted {@link Entry entries}, each an item, nothing, or another table. A
 * {@link #roll} picks {@link #rolls} entries, each with chance weight / total weight, and a table entry is rolled in
 * turn, so tables compose: a "gear" table of weight 2 beside a sword of weight 1 gives gear twice as often as the
 * sword, and which gear is up to the nested table. Tables are immutable and an entry can only name a table that already
 * exists, so they never loop. Data only, built once in {@link LootTables}.
 */
public final class LootTable {
    private final int rolls;
    private final List<Entry> entries;
    private final int totalWeight;

    private LootTable(int rolls, List<Entry> entries) {
        if (rolls < 1) throw new IllegalArgumentException("A loot table rolls at least once");
        if (entries.isEmpty()) throw new IllegalArgumentException("A loot table needs an entry");
        this.rolls = rolls;
        this.entries = List.copyOf(entries);
        int total = 0;
        for (var entry : entries) {
            if (entry.weight() < 1) throw new IllegalArgumentException("Loot weight must be at least 1");
            total += entry.weight();
        }
        totalWeight = total;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int rolls() {
        return rolls;
    }

    public List<Entry> entries() {
        return entries;
    }

    public int totalWeight() {
        return totalWeight;
    }

    /**
     * The items one drop of this table gives; empty when every roll hit nothing.
     */
    public List<ItemDef> roll(SplittableRandom rng) {
        var items = new ArrayList<ItemDef>();
        rollInto(rng, items::add);
        return items;
    }

    /**
     * Rolls {@link #rolls} times, giving every item found to {@code out}.
     */
    void rollInto(SplittableRandom rng, Consumer<ItemDef> out) {
        for (int i = 0; i < rolls; i++) pick(rng).give(rng, out);
    }

    private Entry pick(SplittableRandom rng) {
        int at = rng.nextInt(totalWeight);
        for (var entry : entries) {
            at -= entry.weight();
            if (at < 0) return entry;
        }
        throw new IllegalStateException("Weights add up to more than their total");
    }

    /**
     * One weighted possibility of a table. Each kind of entry decides what it gives.
     */
    public interface Entry {
        /**
         * Relative chance among the entries of its table, at least 1.
         */
        int weight();

        void give(SplittableRandom rng, Consumer<ItemDef> out);
    }

    /**
     * Gives {@code item}.
     */
    public record ItemEntry(int weight, ItemDef item) implements Entry {
        @Override
        public void give(SplittableRandom rng, Consumer<ItemDef> out) {
            out.accept(item);
        }
    }

    /**
     * Rolls {@code table}, so one entry can stand for many items.
     */
    public record TableEntry(int weight, LootTable table) implements Entry {
        @Override
        public void give(SplittableRandom rng, Consumer<ItemDef> out) {
            table.rollInto(rng, out);
        }
    }

    /**
     * Gives nothing: makes a drop rarer without another table.
     */
    public record NothingEntry(int weight) implements Entry {
        @Override
        public void give(SplittableRandom rng, Consumer<ItemDef> out) {
        }
    }

    public static final class Builder {
        private final List<Entry> entries = new ArrayList<>();
        private int rolls = 1;

        private Builder() {
        }

        /**
         * How many entries each drop picks; 1 unless set.
         */
        public Builder rolls(int rolls) {
            this.rolls = rolls;
            return this;
        }

        public Builder item(int weight, ItemDef item) {
            entries.add(new ItemEntry(weight, item));
            return this;
        }

        public Builder table(int weight, LootTable table) {
            entries.add(new TableEntry(weight, table));
            return this;
        }

        public Builder nothing(int weight) {
            entries.add(new NothingEntry(weight));
            return this;
        }

        public LootTable build() {
            return new LootTable(rolls, entries);
        }
    }
}
