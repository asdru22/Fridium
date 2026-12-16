package io.github.asdru22.fridium.inventory;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.content.items.Boots;
import io.github.asdru22.fridium.content.items.Chestplates;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.HeroPreset;
import io.github.asdru22.fridium.server.SkillPick;
import io.github.asdru22.fridium.server.save.HeroSheetData;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class InventoryComponentTest {
    /**
     * A kit of this test's own, so tuning the launch presets does not break it. A warrior wears the sword and carries
     * the spear and the bow; an archer wears the bow.
     */
    private static final HeroPreset KIT = new HeroPreset(LevelCurve.MAX_LEVEL, 0, 0, SkillPick.NONE, 0,
        Stream.of(ArcherWeapons.BOW, WarriorWeapons.DULL_SWORD, WarriorWeapons.SPEAR, Helmets.IRON_HELMET,
            Chestplates.IRON_CHESTPLATE, Boots.LEATHER_BOOTS, Artefacts.AMULET).map(ItemInstance::plain).toList(),
        List.of());

    private static InventoryComponent kit(HeroClass hero) {
        var inventory = KIT.startFor(hero).newInventory();
        if (hero == HeroClass.WARRIOR) inventory.store(ItemInstance.plain(ArcherWeapons.BOW));
        return inventory;
    }

    private static int bagCellOf(InventoryComponent inventory, ItemDef wanted) {
        for (int i = 0; i < InventoryComponent.BAG; i++) {
            var item = inventory.get(i);
            if (item != null && item.def() == wanted) return i;
        }
        return -1;
    }

    @Test
    void starterEquipsUsableItemsAndBagsTheRest() {
        var warrior = kit(HeroClass.WARRIOR);
        assertSame(WarriorWeapons.DULL_SWORD, warrior.equipped(EquipSlot.WEAPON).def());
        assertSame(Artefacts.AMULET, warrior.equipped(EquipSlot.ARTEFACT_1).def());
        assertSame(Helmets.IRON_HELMET, warrior.equipped(EquipSlot.HELMET).def());
        assertTrue(bagCellOf(warrior, WarriorWeapons.SPEAR) >= 0);
        assertTrue(bagCellOf(warrior, ArcherWeapons.BOW) >= 0);
    }

    @Test
    void warriorCannotEquipBow() {
        var warrior = kit(HeroClass.WARRIOR);
        int bow = bagCellOf(warrior, ArcherWeapons.BOW);
        assertFalse(warrior.canMove(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertFalse(warrior.move(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertSame(WarriorWeapons.DULL_SWORD, warrior.equipped(EquipSlot.WEAPON).def());
    }

    @Test
    void itemOnlyFitsItsOwnSlot() {
        var warrior = kit(HeroClass.WARRIOR);
        int spear = bagCellOf(warrior, WarriorWeapons.SPEAR);
        assertFalse(warrior.canMove(spear, InventoryComponent.slotCell(EquipSlot.HELMET)));
        // Swapping the equipped sword with a bag item that cannot go in its slot is refused too.
        int helmetSlot = InventoryComponent.slotCell(EquipSlot.HELMET);
        assertFalse(warrior.canMove(InventoryComponent.slotCell(EquipSlot.WEAPON), helmetSlot));
    }

    @Test
    void swappingWeaponMovesStats() {
        var warrior = kit(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        stats.setEquipment(warrior.loadout());
        assertEquals(1.5, stats.value(Stat.RANGE), 1e-9);
        int spear = bagCellOf(warrior, WarriorWeapons.SPEAR);
        assertTrue(warrior.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        stats.setEquipment(warrior.loadout());
        assertEquals(3, stats.value(Stat.RANGE), 1e-9);
        assertSame(WarriorWeapons.SPEAR, warrior.weapon());
        assertSame(WarriorWeapons.DULL_SWORD, warrior.get(spear).def());
    }

    @Test
    void unequippingIntoBagRemovesStats() {
        var warrior = kit(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        stats.setEquipment(warrior.loadout());
        assertTrue(warrior.move(InventoryComponent.slotCell(EquipSlot.WEAPON), warrior.firstFree()));
        stats.setEquipment(warrior.loadout());
        assertEquals(0, stats.value(Stat.RANGE), 1e-9);
        assertNull(warrior.weapon());
    }

    @Test
    void liftedWornItemCountsForNothing() {
        var warrior = kit(HeroClass.WARRIOR);
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.WARRIOR), 0);
        double worn = Hero.stats(Heroes.WARRIOR, skills, warrior).value(Stat.MAX_HEALTH);
        int chest = InventoryComponent.slotCell(EquipSlot.CHESTPLATE);

        assertEquals(worn - 25, Hero.stats(Heroes.WARRIOR, skills, warrior, chest).value(Stat.MAX_HEALTH), 1e-9);
        // Lifting a bag item changes nothing, and nothing moves in the inventory itself.
        assertEquals(worn, Hero.stats(Heroes.WARRIOR, skills, warrior, bagCellOf(warrior, WarriorWeapons.SPEAR))
            .value(Stat.MAX_HEALTH), 1e-9);
        assertSame(Chestplates.IRON_CHESTPLATE, warrior.equipped(EquipSlot.CHESTPLATE).def());
    }

    @Test
    void heroFollowsEquipmentChanges() {
        var world = new World();
        var inventory = kit(HeroClass.WARRIOR);
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.WARRIOR), 0);
        var hero = Hero.spawn(world, Heroes.WARRIOR, 1, 1, skills, inventory);
        var health = hero.getComponent(HealthComponent.class).orElseThrow();
        double before = health.max();

        // Taking the chestplate off lowers the maximum health; equipping the spear changes the melee weapon.
        assertTrue(inventory.move(InventoryComponent.slotCell(EquipSlot.CHESTPLATE), inventory.firstFree()));
        int spear = bagCellOf(inventory, WarriorWeapons.SPEAR);
        assertTrue(inventory.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        Hero.equipmentChanged(hero);

        assertEquals(before - 25, health.max(), 1e-9);
        assertSame(WarriorWeapons.SPEAR, hero.getComponent(MeleeAttackComponent.class).orElseThrow().weapon);
    }

    private static Entity warrior(World world, InventoryComponent inventory) {
        return Hero.spawn(world, Heroes.WARRIOR, 1, 1, new SkillsComponent(SkillTrees.of(HeroClass.WARRIOR), 0),
            inventory);
    }

    @Test
    void enchantingAWornChestplateRaisesDefenseAtOnce() {
        var inventory = kit(HeroClass.WARRIOR);
        var hero = warrior(new World(), inventory);
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        double before = stats.value(Stat.DEFENSE);

        assertTrue(inventory.enchant(InventoryComponent.slotCell(EquipSlot.CHESTPLATE), new Enchant(Enchantments.PROTECTION, 2)));
        Hero.equipmentChanged(hero);

        assertEquals(before + 10, stats.value(Stat.DEFENSE), 1e-9);
        assertEquals(2, inventory.equipped(EquipSlot.CHESTPLATE).level(Enchantments.PROTECTION));
    }

    @Test
    void enchantingABagItemCountsOnlyOnceWorn() {
        var inventory = kit(HeroClass.WARRIOR);
        var hero = warrior(new World(), inventory);
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        int spear = bagCellOf(inventory, WarriorWeapons.SPEAR);
        double before = stats.value(Stat.MAX_HEALTH);

        assertTrue(inventory.enchant(spear, new Enchant(Enchantments.GROWTH, 1)));
        Hero.equipmentChanged(hero);
        assertEquals(before, stats.value(Stat.MAX_HEALTH), 1e-9);

        assertTrue(inventory.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        Hero.equipmentChanged(hero);
        assertEquals(before + 10, stats.value(Stat.MAX_HEALTH), 1e-9);
    }

    @Test
    void enchantingWornItemGivesPerks() {
        var inventory = kit(HeroClass.WARRIOR);
        var hero = warrior(new World(), inventory);
        assertTrue(hero.getComponent(PerksComponent.class).orElseThrow().perks.isEmpty());

        assertTrue(inventory.enchant(InventoryComponent.slotCell(EquipSlot.WEAPON), new Enchant(Enchantments.LEECH, 1)));
        Hero.equipmentChanged(hero);

        assertEquals(1, hero.getComponent(PerksComponent.class).orElseThrow().perks.size());
    }

    @Test
    void enchantingRefusesEmptyCellsAndFullOrIncompatibleItems() {
        var inventory = kit(HeroClass.WARRIOR);
        int chest = InventoryComponent.slotCell(EquipSlot.CHESTPLATE);
        assertFalse(inventory.enchant(inventory.firstFree(), new Enchant(Enchantments.GROWTH, 1)));

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.PROTECTION, 1)));
        var before = inventory.get(chest);
        assertFalse(inventory.enchant(chest, new Enchant(Enchantments.THORNS, 1)));
        assertSame(before, inventory.get(chest));

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.GROWTH, 1)));
        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.LEECH, 1)));
        assertFalse(inventory.enchant(chest, new Enchant(new EnchantmentDef("test_fourth", 1,
            level -> List.of(), level -> List.of()), 1)));
        assertEquals(3, inventory.get(chest).enchants().size());
    }

    @Test
    void syncRoundTrips() {
        var server = kit(HeroClass.ARCHER);
        var client = new InventoryComponent(HeroClass.ARCHER);
        client.sync(server.data());
        for (int i = 0; i < InventoryComponent.CELLS; i++) assertEquals(server.get(i), client.get(i));
        assertSame(ArcherWeapons.BOW, client.equipped(EquipSlot.WEAPON).def());
    }

    private static final int ARTEFACT_1 = InventoryComponent.slotCell(EquipSlot.ARTEFACT_1);
    private static final int ARTEFACT_2 = InventoryComponent.slotCell(EquipSlot.ARTEFACT_2);
    private static final int SLOT_2_LEVEL = LevelRewards.levelOf(LevelRewards.Reward.ARTEFACT_SLOT_2);

    @Test
    void theSameArtefactIsNeverWornTwice() {
        var warrior = kit(HeroClass.WARRIOR);
        assertTrue(warrior.store(ItemInstance.plain(Artefacts.AMULET)));
        int second = bagCellOf(warrior, Artefacts.AMULET);
        assertFalse(warrior.canMove(second, ARTEFACT_2));
        assertFalse(warrior.move(second, ARTEFACT_2));
        assertNull(warrior.equipped(EquipSlot.ARTEFACT_2));

        // Another artefact goes in, and the two slots may swap what they hold.
        assertTrue(warrior.store(ItemInstance.plain(Artefacts.STORM_ORB)));
        assertTrue(warrior.move(bagCellOf(warrior, Artefacts.STORM_ORB), ARTEFACT_2));
        assertTrue(warrior.move(ARTEFACT_1, ARTEFACT_2));
        assertSame(Artefacts.AMULET, warrior.equipped(EquipSlot.ARTEFACT_2).def());
        assertSame(Artefacts.STORM_ORB, warrior.equipped(EquipSlot.ARTEFACT_1).def());
        // A swap that would put the same one in both is refused too.
        assertFalse(warrior.canMove(second, ARTEFACT_1));
    }

    @Test
    void theSecondArtefactSlotOpensAtItsLevel() {
        var warrior = kit(HeroClass.WARRIOR);
        assertTrue(warrior.store(ItemInstance.plain(Artefacts.STORM_ORB)));
        int orb = bagCellOf(warrior, Artefacts.STORM_ORB);
        assertTrue(warrior.canMove(orb, ARTEFACT_2), "it fits; only the level is short");
        assertFalse(warrior.levelAllows(orb, ARTEFACT_2, SLOT_2_LEVEL - 1));
        assertTrue(warrior.levelAllows(orb, ARTEFACT_2, SLOT_2_LEVEL));
        assertTrue(warrior.levelAllows(orb, ARTEFACT_1, SLOT_2_LEVEL - 1), "the first slot is always open");
    }

    @Test
    void wearingFromTheBagPicksAnEmptyOpenSlot() {
        var warrior = kit(HeroClass.WARRIOR);
        assertTrue(warrior.store(ItemInstance.plain(Artefacts.STORM_ORB)));
        int orb = bagCellOf(warrior, Artefacts.STORM_ORB);
        assertEquals(ARTEFACT_2, warrior.wearCell(orb, SLOT_2_LEVEL));
        assertEquals(ARTEFACT_1, warrior.wearCell(orb, SLOT_2_LEVEL - 1), "below the level it swaps with the first");
    }

    @Test
    void aSavedWornArtefactLoadsIntoTheFirstSlot() {
        var data = new HeroSheetData();
        data.hero = HeroClass.WARRIOR;
        data.worn = new Protocol.ItemData[]{ItemInstance.plain(Artefacts.AMULET).toData()};
        var inventory = data.toStart().newInventory();
        assertSame(Artefacts.AMULET, inventory.equipped(EquipSlot.ARTEFACT_1).def());
        assertNull(inventory.equipped(EquipSlot.ARTEFACT_2));
    }
}
