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
     * A first-tier mob. Nearly always nothing; otherwise a weapon or a piece of armor, armor twice as often.
     */
    public static final LootTable ORC = mob(WEAPONS, ARMOR);

    /**
     * A first-tier chest, and the chest of a marker that names no table: one piece of gear, or sometimes an
     * artefact.
     */
    public static final LootTable CHEST = LootTable.builder()
        .table(3, WEAPONS)
        .table(3, ARMOR)
        .item(1, Artefacts.STORM_ORB)
        .item(1, Artefacts.MENDING_CHARM)
        .item(1, Artefacts.SHIELD_AMULET)
        .build();

    public static final LootTable WEAPONS_2 = LootTable.builder()
        .item(1, PaladinWeapons.SPEAR)
        .item(1, ArcherWeapons.LONGBOW)
        .item(1, MageWeapons.EMBER_STAFF)
        .item(1, RougeWeapons.FANGS)
        .build();

    public static final LootTable ARMOR_2 = LootTable.builder()
        .item(1, Helmets.CHAIN_COIF)
        .item(1, Chestplates.CHAIN_MAIL)
        .item(1, Boots.CHAIN_BOOTS)
        .build();

    public static final LootTable ORC_2 = mob(WEAPONS_2, ARMOR_2);

    public static final LootTable CHEST_2 = LootTable.builder()
        .table(3, WEAPONS_2)
        .table(3, ARMOR_2)
        .item(1, Artefacts.SENTRY_IDOL)
        .item(1, Artefacts.LIFE_SEED)
        .item(1, Artefacts.SHADOW_CLOAK)
        .build();

    /**
     * A boss's chest in the first tier's depths: two of what {@link #CHEST_2} gives one of.
     */
    public static final LootTable BOSS_CHEST_2 = CHEST_2.rolling(2);

    /**
     * The third tier's weapons: each hero's legendary one, and its rare one twice as often.
     */
    public static final LootTable WEAPONS_3 = LootTable.builder()
        .item(1, PaladinWeapons.WAR_AXE)
        .item(2, PaladinWeapons.HALBERD)
        .item(1, ArcherWeapons.COOL_BOW)
        .item(2, ArcherWeapons.RICOCHET_BOW)
        .item(1, MageWeapons.STORM_STAFF)
        .item(2, MageWeapons.SPARK_WAND)
        .item(1, RougeWeapons.WHIRL_BLADES)
        .item(2, RougeWeapons.STILETTO)
        .build();

    public static final LootTable ARMOR_3 = LootTable.builder()
        .item(1, Helmets.OBSIDIAN_HELM)
        .item(1, Chestplates.OBSIDIAN_PLATE)
        .item(1, Boots.OBSIDIAN_BOOTS)
        .build();

    public static final LootTable ORC_3 = mob(WEAPONS_3, ARMOR_3);

    public static final LootTable CHEST_3 = LootTable.builder()
        .table(3, WEAPONS_3)
        .table(3, ARMOR_3)
        .item(1, Artefacts.AMULET)
        .item(1, Artefacts.WAR_HORN)
        .item(1, Artefacts.METEOR_SHARD)
        .build();

    /**
     * A boss's chest in the second tier's depths: two of what {@link #CHEST_3} gives one of.
     */
    public static final LootTable BOSS_CHEST_3 = CHEST_3.rolling(2);

    /**
     * A boss's chest past the last tier: {@link #BOSS_CHEST_3}'s items with one more roll, its legendaries as likely as
     * its rare weapons.
     */
    public static final LootTable CHEST_PRIZE = LootTable.builder()
        .rolls(3)
        .table(3, LootTable.builder()
            .item(1, PaladinWeapons.WAR_AXE)
            .item(1, PaladinWeapons.HALBERD)
            .item(1, ArcherWeapons.COOL_BOW)
            .item(1, ArcherWeapons.RICOCHET_BOW)
            .item(1, MageWeapons.STORM_STAFF)
            .item(1, MageWeapons.SPARK_WAND)
            .item(1, RougeWeapons.WHIRL_BLADES)
            .item(1, RougeWeapons.STILETTO)
            .build())
        .table(3, ARMOR_3)
        .item(2, Artefacts.AMULET)
        .item(1, Artefacts.WAR_HORN)
        .item(1, Artefacts.METEOR_SHARD)
        .build();

    /**
     * Every table by the id maps name it with.
     */
    private static final Map<String, LootTable> BY_ID = Map.ofEntries(
        Map.entry("weapons", WEAPONS), Map.entry("armor", ARMOR), Map.entry("orc", ORC), Map.entry(CHEST_ID, CHEST),
        Map.entry("weapons_2", WEAPONS_2), Map.entry("armor_2", ARMOR_2), Map.entry("orc_2", ORC_2),
        Map.entry("chest_2", CHEST_2), Map.entry("boss_chest_2", BOSS_CHEST_2),
        Map.entry("weapons_3", WEAPONS_3), Map.entry("armor_3", ARMOR_3), Map.entry("orc_3", ORC_3),
        Map.entry("chest_3", CHEST_3), Map.entry("boss_chest_3", BOSS_CHEST_3), Map.entry("chest_prize", CHEST_PRIZE));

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

    /**
     * What a mob drops: something 6 times in 75, so 8%.
     */
    private static LootTable mob(LootTable weapons, LootTable armor) {
        return LootTable.builder().nothing(69).table(2, weapons).table(4, armor).build();
    }

    private LootTables() {
    }
}
