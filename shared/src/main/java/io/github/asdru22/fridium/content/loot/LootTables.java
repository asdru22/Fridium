package io.github.asdru22.fridium.content.loot;

import java.util.List;
import java.util.Map;

/**
 * Every loot table in the game, one constant each, the same at every depth: which items they give follows from the
 * {@link LootPool}s, and what the depth makes of them from the {@link LootPlace}.
 */
public final class LootTables {
    /**
     * The id of {@link #CHEST}, the table of a chest on a map that names none.
     */
    public static final String CHEST_ID = "chest";

    public static final LootTable WEAPONS = LootTable.builder()
        .pool(1, LootPool.WEAPONS, RarityOdds.ORDINARY)
        .build();
    public static final LootTable ARMOR = LootTable.builder()
        .pool(1, LootPool.ARMOR, RarityOdds.ORDINARY)
        .build();
    /**
     * A mob. Nearly always nothing; something 6 times in 75, so 8%: a weapon, or a piece of armor twice as often.
     */
    public static final LootTable MOB = LootTable.builder()
        .nothing(69)
        .table(2, WEAPONS)
        .table(4, ARMOR)
        .build();
    /**
     * A chest, and the chest of a marker that names no table: one piece of gear, or sometimes an artefact.
     */
    public static final LootTable CHEST = chest(1, RarityOdds.ORDINARY);
    /**
     * The first boss's chest: two of what {@link #CHEST} gives one of, with better odds.
     */
    public static final LootTable BOSS_CHEST = chest(2, RarityOdds.PRIZE);
    /**
     * The chest of every boss after the first: {@link #BOSS_CHEST} with one more.
     */
    public static final LootTable GREATER_BOSS_CHEST = BOSS_CHEST.rolling(3);

    /**
     * Every table by the id maps name it with.
     */
    private static final Map<String, LootTable> BY_ID = Map.of(
        "weapons", WEAPONS, "armor", ARMOR, "orc", MOB, CHEST_ID, CHEST, "boss_chest", BOSS_CHEST,
        "greater_boss_chest", GREATER_BOSS_CHEST);
    /**
     * Ids of tables that were for some depths only, which maps drawn then still name, with the one for all depths each
     * stands for now.
     */
    private static final Map<String, String> RENAMED = Map.ofEntries(
        Map.entry("weapons_2", "weapons"), Map.entry("weapons_3", "weapons"),
        Map.entry("armor_2", "armor"), Map.entry("armor_3", "armor"),
        Map.entry("orc_2", "orc"), Map.entry("orc_3", "orc"),
        Map.entry("chest_2", CHEST_ID), Map.entry("chest_3", CHEST_ID),
        Map.entry("boss_chest_2", "boss_chest"), Map.entry("boss_chest_3", "boss_chest"),
        Map.entry("chest_prize", "greater_boss_chest"));

    /**
     * The table maps call {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static LootTable get(String id) {
        var table = id == null ? null : BY_ID.get(RENAMED.getOrDefault(id, id));
        if (table == null) throw new IllegalArgumentException("Unknown loot table " + id);
        return table;
    }

    /**
     * What maps call {@code table}.
     *
     * @throws IllegalArgumentException for a table that is none of the constants here
     */
    public static String id(LootTable table) {
        return BY_ID.entrySet().stream().filter(e -> e.getValue() == table).map(Map.Entry::getKey).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Loot table without an id"));
    }

    /**
     * Every id, in alphabetical order.
     */
    public static List<String> ids() {
        return BY_ID.keySet().stream().sorted().toList();
    }

    private static LootTable chest(int rolls, RarityOdds odds) {
        return LootTable.builder()
            .rolls(rolls)
            .pool(1, LootPool.WEAPONS, odds)
            .pool(1, LootPool.ARMOR, odds)
            .pool(1, LootPool.ARTEFACTS, odds)
            .build();
    }

    private LootTables() {
    }
}
