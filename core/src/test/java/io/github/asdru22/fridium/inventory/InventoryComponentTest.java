package io.github.asdru22.fridium.inventory;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.content.items.ItemDef;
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
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.HeroPreset;
import io.github.asdru22.fridium.server.SkillPick;
import io.github.asdru22.fridium.server.save.HeroSheetData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class InventoryComponentTest {
    /**
     * A kit of this test's own, so tuning the launch presets does not break it. A warrior wears the sword and carries
     * the spear and the bow; an archer wears the bow.
     */
    private static final HeroPreset KIT = new HeroPreset(LevelCurve.MAX_LEVEL, 0, 0, SkillPick.NONE, 0,
        Stream.of(TestItems.BOW, TestItems.SWORD, TestItems.SPEAR, TestItems.HELMET,
            TestItems.CHESTPLATE, TestItems.BOOTS, TestItems.AMULET).map(ItemInstance::plain).toList(),
        List.of());

    private static InventoryComponent kit(HeroClass hero) {
        var inventory = KIT.startFor(hero).newInventory();
        if (hero == HeroClass.WARRIOR) inventory.store(ItemInstance.plain(TestItems.BOW));
        return inventory;
    }

    private static int bagCellOf(InventoryComponent inventory, ItemDef wanted) {
        for (int i = 0; i < InventoryComponent.BAG; i++) {
            if (inventory.get(i).filter(item -> item.def() == wanted).isPresent()) return i;
        }
        return -1;
    }

    @Test
    void starterEquipsUsableItemsAndBagsTheRest() {
        var warrior = kit(HeroClass.WARRIOR);
        assertSame(TestItems.SWORD, warrior.equipped(EquipSlot.WEAPON).orElseThrow().def());
        assertSame(TestItems.AMULET, warrior.equipped(EquipSlot.ARTEFACT_1).orElseThrow().def());
        assertSame(TestItems.HELMET, warrior.equipped(EquipSlot.HELMET).orElseThrow().def());
        assertTrue(bagCellOf(warrior, TestItems.SPEAR) >= 0);
        assertTrue(bagCellOf(warrior, TestItems.BOW) >= 0);
    }

    @Test
    void warriorCannotEquipBow() {
        var warrior = kit(HeroClass.WARRIOR);
        int bow = bagCellOf(warrior, TestItems.BOW);
        assertFalse(warrior.canMove(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertFalse(warrior.move(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertSame(TestItems.SWORD, warrior.equipped(EquipSlot.WEAPON).orElseThrow().def());
    }

    @Test
    void itemOnlyFitsItsOwnSlot() {
        var warrior = kit(HeroClass.WARRIOR);
        int spear = bagCellOf(warrior, TestItems.SPEAR);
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
        int spear = bagCellOf(warrior, TestItems.SPEAR);
        assertTrue(warrior.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        stats.setEquipment(warrior.loadout());
        assertEquals(3, stats.value(Stat.RANGE), 1e-9);
        assertSame(TestItems.SPEAR, warrior.meleeWeapon().orElseThrow());
        assertSame(TestItems.SWORD, warrior.get(spear).orElseThrow().def());
    }

    @Test
    void unequippingIntoBagRemovesStats() {
        var warrior = kit(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        stats.setEquipment(warrior.loadout());
        assertTrue(warrior.move(InventoryComponent.slotCell(EquipSlot.WEAPON), warrior.firstFree()));
        stats.setEquipment(warrior.loadout());
        assertEquals(0, stats.value(Stat.RANGE), 1e-9);
        assertTrue(warrior.meleeWeapon().isEmpty());
    }

    @Test
    void aBowIsARangedWeaponNotAMeleeOne() {
        var archer = kit(HeroClass.ARCHER);
        assertSame(TestItems.BOW, archer.rangedWeapon().orElseThrow());
        assertTrue(archer.meleeWeapon().isEmpty());
        assertTrue(kit(HeroClass.WARRIOR).rangedWeapon().isEmpty(), "a sword does not shoot");
    }

    @Test
    void liftedWornItemCountsForNothing() {
        var warrior = kit(HeroClass.WARRIOR);
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.WARRIOR), 0);
        double worn = Hero.stats(Heroes.WARRIOR, skills, warrior).value(Stat.MAX_HEALTH);
        int chest = InventoryComponent.slotCell(EquipSlot.CHESTPLATE);

        assertEquals(worn - 25, Hero.stats(Heroes.WARRIOR, skills, warrior, chest).value(Stat.MAX_HEALTH), 1e-9);
        // Lifting a bag item changes nothing, and nothing moves in the inventory itself.
        assertEquals(worn, Hero.stats(Heroes.WARRIOR, skills, warrior, bagCellOf(warrior, TestItems.SPEAR))
            .value(Stat.MAX_HEALTH), 1e-9);
        assertSame(TestItems.CHESTPLATE, warrior.equipped(EquipSlot.CHESTPLATE).orElseThrow().def());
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
        int spear = bagCellOf(inventory, TestItems.SPEAR);
        assertTrue(inventory.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        Hero.equipmentChanged(hero);

        assertEquals(before - 25, health.max(), 1e-9);
        assertSame(TestItems.SPEAR, hero.getComponent(MeleeAttackComponent.class).orElseThrow().weapon);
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
        assertEquals(2, inventory.equipped(EquipSlot.CHESTPLATE).orElseThrow().level(Enchantments.PROTECTION));
    }

    @Test
    void enchantingABagItemCountsOnlyOnceWorn() {
        var inventory = kit(HeroClass.WARRIOR);
        var hero = warrior(new World(), inventory);
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        int spear = bagCellOf(inventory, TestItems.SPEAR);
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
        var before = inventory.get(chest).orElseThrow();
        assertFalse(inventory.enchant(chest, new Enchant(Enchantments.THORNS, 1)));
        assertSame(before, inventory.get(chest).orElseThrow());

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.GROWTH, 1)));
        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.LEECH, 1)));
        assertFalse(inventory.enchant(chest, new Enchant(new EnchantmentDef("test_fourth", 1,
            level -> List.of(), level -> List.of()), 1)));
        assertEquals(3, inventory.get(chest).orElseThrow().enchants().size());
    }

    @Test
    void syncRoundTrips() {
        var server = kit(HeroClass.ARCHER);
        var client = new InventoryComponent(HeroClass.ARCHER);
        client.sync(server.data());
        for (int i = 0; i < InventoryComponent.CELLS; i++) assertEquals(server.get(i), client.get(i));
        assertSame(TestItems.BOW, client.equipped(EquipSlot.WEAPON).orElseThrow().def());
    }

    private static final int ARTEFACT_1 = InventoryComponent.slotCell(EquipSlot.ARTEFACT_1);
    private static final int ARTEFACT_2 = InventoryComponent.slotCell(EquipSlot.ARTEFACT_2);
    private static final int SLOT_2_LEVEL = LevelRewards.levelOf(LevelRewards.Reward.ARTEFACT_SLOT_2);

    @Test
    void theSameArtefactIsNeverWornTwice() {
        var warrior = kit(HeroClass.WARRIOR);
        assertTrue(warrior.store(ItemInstance.plain(TestItems.AMULET)));
        int second = bagCellOf(warrior, TestItems.AMULET);
        assertFalse(warrior.canMove(second, ARTEFACT_2));
        assertFalse(warrior.move(second, ARTEFACT_2));
        assertTrue(warrior.equipped(EquipSlot.ARTEFACT_2).isEmpty());

        // Another artefact goes in, and the two slots may swap what they hold.
        assertTrue(warrior.store(ItemInstance.plain(TestItems.ORB)));
        assertTrue(warrior.move(bagCellOf(warrior, TestItems.ORB), ARTEFACT_2));
        assertTrue(warrior.move(ARTEFACT_1, ARTEFACT_2));
        assertSame(TestItems.AMULET, warrior.equipped(EquipSlot.ARTEFACT_2).orElseThrow().def());
        assertSame(TestItems.ORB, warrior.equipped(EquipSlot.ARTEFACT_1).orElseThrow().def());
        // A swap that would put the same one in both is refused too.
        assertFalse(warrior.canMove(second, ARTEFACT_1));
    }

    @Test
    void theSecondArtefactSlotOpensAtItsLevel() {
        var warrior = kit(HeroClass.WARRIOR);
        assertTrue(warrior.store(ItemInstance.plain(TestItems.ORB)));
        int orb = bagCellOf(warrior, TestItems.ORB);
        assertTrue(warrior.canMove(orb, ARTEFACT_2), "it fits; only the level is short");
        assertFalse(warrior.levelAllows(orb, ARTEFACT_2, SLOT_2_LEVEL - 1));
        assertTrue(warrior.levelAllows(orb, ARTEFACT_2, SLOT_2_LEVEL));
        assertTrue(warrior.levelAllows(orb, ARTEFACT_1, SLOT_2_LEVEL - 1), "the first slot is always open");
    }

    @Test
    void wearingFromTheBagPicksAnEmptyOpenSlot() {
        var warrior = kit(HeroClass.WARRIOR);
        assertTrue(warrior.store(ItemInstance.plain(TestItems.ORB)));
        int orb = bagCellOf(warrior, TestItems.ORB);
        assertEquals(ARTEFACT_2, warrior.wearCell(orb, SLOT_2_LEVEL));
        assertEquals(ARTEFACT_1, warrior.wearCell(orb, SLOT_2_LEVEL - 1), "below the level it swaps with the first");
    }

    @Test
    void aSavedWornArtefactLoadsIntoTheFirstSlot() {
        var data = new HeroSheetData();
        data.hero = HeroClass.WARRIOR;
        data.worn = new Protocol.ItemData[]{ItemInstance.plain(TestItems.AMULET).toData()};
        var inventory = data.toStart().newInventory();
        assertSame(TestItems.AMULET, inventory.equipped(EquipSlot.ARTEFACT_1).orElseThrow().def());
        assertTrue(inventory.equipped(EquipSlot.ARTEFACT_2).isEmpty());
    }
}
