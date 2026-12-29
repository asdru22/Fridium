package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.random.Weighted;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Consumer;

/**
 * What a mob or chest may give a player: weighted {@link Entry entries}, each an item, one of a
 * {@link LootPool}, nothing, or another table. A
 * {@link #roll} picks {@link #rolls} entries, each with chance weight / total weight, and a table entry is rolled in
 * turn, so tables compose: a "gear" table of weight 2 beside a sword of weight 1 gives gear twice as often as the
 * sword, and which gear is up to the nested table. Weights are relative, as in Minecraft: they need not add up to 100,
 * and 50, 50, 100 is the same table as 1, 1, 2.
 * <p>
 * An entry may have a quality: each point of luck raises its weight by that much (see {@link Weighted}), so a luck stat
 * can pull better loot up and "nothing" down. Luck is passed on into nested tables. Tables are immutable and an entry
 * can only name a table that already exists, so they never loop. Data only, built once in {@link LootTables}.
 */
public final class LootTable {
    private final int rolls;
    private final Weighted<Entry> entries;

    private LootTable(int rolls, List<Entry> entries) {
        if (rolls < 1) throw new IllegalArgumentException("A loot table rolls at least once");
        if (entries.isEmpty()) throw new IllegalArgumentException("A loot table needs an entry");
        this.rolls = rolls;
        this.entries = new Weighted<>(entries, Entry::weight, Entry::quality);
    }

    public static Builder builder() {
        return new Builder();
    }

    public int rolls() {
        return rolls;
    }

    /**
     * This table, but picking {@code rolls} entries each time.
     */
    public LootTable rolling(int rolls) {
        return new LootTable(rolls, entries());
    }

    public List<Entry> entries() {
        return entries.entries();
    }

    /**
     * The items one drop of this table gives {@code finder}; empty when every roll hit nothing.
     */
    public List<ItemDef> roll(SplittableRandom rng, Finder finder) {
        var items = new ArrayList<ItemDef>();
        rollInto(rng, finder, items::add);
        return items;
    }

    /**
     * Rolls {@link #rolls} times, giving every item found to {@code out}.
     */
    void rollInto(SplittableRandom rng, Finder finder, Consumer<ItemDef> out) {
        for (int i = 0; i < rolls; i++) entries.pick(rng, finder.luck()).give(rng, finder, out);
    }

    /**
     * One weighted possibility of a table. Each kind of entry decides what it gives.
     */
    public interface Entry {
        /**
         * Relative chance among the entries of its table, at least 1.
         */
        int weight();

        /**
         * Added to {@link #weight} for each point of luck; 0 means luck does not matter, negative means luck makes it
         * rarer.
         */
        double quality();

        void give(SplittableRandom rng, Finder finder, Consumer<ItemDef> out);
    }

    /**
     * Gives {@code item}.
     */
    public record ItemEntry(int weight, double quality, ItemDef item) implements Entry {
        @Override
        public void give(SplittableRandom rng, Finder finder, Consumer<ItemDef> out) {
            out.accept(item);
        }
    }

    /**
     * Rolls {@code table}, so one entry can stand for many items.
     */
    public record TableEntry(int weight, double quality, LootTable table) implements Entry {
        @Override
        public void give(SplittableRandom rng, Finder finder, Consumer<ItemDef> out) {
            table.rollInto(rng, finder, out);
        }
    }

    /**
     * Gives an item of {@code pool}, its rarity by {@code odds}.
     */
    public record PoolEntry(int weight, double quality, LootPool pool, RarityOdds odds) implements Entry {
        @Override
        public void give(SplittableRandom rng, Finder finder, Consumer<ItemDef> out) {
            pool.roll(odds, finder, rng).ifPresent(out);
        }
    }

    /**
     * Gives nothing: makes a drop rarer without another table.
     */
    public record NothingEntry(int weight, double quality) implements Entry {
        @Override
        public void give(SplittableRandom rng, Finder finder, Consumer<ItemDef> out) {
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
            return item(weight, 0, item);
        }

        public Builder item(int weight, double quality, ItemDef item) {
            entries.add(new ItemEntry(weight, quality, item));
            return this;
        }

        public Builder table(int weight, LootTable table) {
            return table(weight, 0, table);
        }

        public Builder table(int weight, double quality, LootTable table) {
            entries.add(new TableEntry(weight, quality, table));
            return this;
        }

        public Builder pool(int weight, LootPool pool, RarityOdds odds) {
            entries.add(new PoolEntry(weight, 0, pool, odds));
            return this;
        }

        public Builder nothing(int weight) {
            return nothing(weight, 0);
        }

        public Builder nothing(int weight, double quality) {
            entries.add(new NothingEntry(weight, quality));
            return this;
        }

        public LootTable build() {
            return new LootTable(rolls, entries);
        }
    }
}
