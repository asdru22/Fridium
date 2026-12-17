package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.Boots;
import io.github.asdru22.fridium.content.items.Chestplates;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.WarriorWeapons;

/**
 * Every loot table in the game, one constant each. Small tables come first so bigger ones can hold them.
 */
public final class LootTables {
    public static final LootTable WEAPONS = LootTable.builder()
        .item(2, WarriorWeapons.DULL_SWORD)
        .item(1, WarriorWeapons.SPEAR)
        .item(2, ArcherWeapons.BOW)
        .build();

    public static final LootTable ARMOR = LootTable.builder()
        .item(1, Helmets.IRON_HELMET)
        .item(1, Chestplates.IRON_CHESTPLATE)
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

    private LootTables() {
    }
}
