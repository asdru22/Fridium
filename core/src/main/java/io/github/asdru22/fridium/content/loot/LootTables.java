package io.github.asdru22.fridium.content.loot;

import java.util.List;
import java.util.Map;

import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.Boots;
import io.github.asdru22.fridium.content.items.Chestplates;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.MageWeapons;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.items.RougeWeapons;

/**
 * Every loot table in the game, one constant each. Small tables come first so bigger ones can hold them.
 */
public final class LootTables {
    /**
     * The id of {@link #CHEST}, the table of a chest marker that names none.
     */
    public static final String CHEST_ID = "chest";

    public static final LootTable WEAPONS = LootTable.builder()
        .item(2, PaladinWeapons.DULL_SWORD)
        .item(1, PaladinWeapons.SPEAR)
        .item(2, ArcherWeapons.BOW)
        .item(2, MageWeapons.CROOKED_STAFF)
        .item(2, RougeWeapons.DAGGERS)
        .build();

    public static final LootTable ARMOR = LootTable.builder()
        .item(1, Helmets.IRON_HELMET)
        .item(1, Chestplates.IRON_CHESTPLATE)
        .item(1, Boots.IRON_BOOTS)
        .item(1, Boots.LEATHER_BOOTS)
        .build();

    /**
     * Usually nothing; otherwise a weapon or a piece of armor, armor twice as often.
     */
    public static final LootTable ORC = LootTable.builder()
        .nothing(7)
        .table(1, WEAPONS)
        .table(2, ARMOR)
        .build();

    /**
     * Two rolls: gear, or sometimes an artefact.
     */
    public static final LootTable CHEST = LootTable.builder()
        .rolls(2)
        .table(3, WEAPONS)
        .table(3, ARMOR)
        .item(1, Artefacts.AMULET)
        .item(1, Artefacts.STORM_ORB)
        .item(1, Artefacts.MENDING_CHARM)
        .item(1, Artefacts.SHIELD_AMULET)
        .build();

    /**
     * Every table by the id maps name it with.
     */
    private static final Map<String, LootTable> BY_ID =
        Map.of("weapons", WEAPONS, "armor", ARMOR, "orc", ORC, CHEST_ID, CHEST);

    /**
     * The table maps call {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static LootTable get(String id) {
        var table = BY_ID.get(id);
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

    private LootTables() {
    }
}
