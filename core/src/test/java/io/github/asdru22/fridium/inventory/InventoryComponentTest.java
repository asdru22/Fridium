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
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.launch.Presets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventoryComponentTest {
    /**
     * The maxed preset's items, plus a bow, which a warrior can only carry.
     */
    private static InventoryComponent maxed(HeroClass hero) {
        var inventory = Presets.MAXED.startFor(hero).newInventory();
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
        var warrior = maxed(HeroClass.WARRIOR);
        assertSame(WarriorWeapons.DULL_SWORD, warrior.equipped(EquipSlot.WEAPON).def());
        assertSame(Artefacts.AMULET, warrior.equipped(EquipSlot.ARTEFACT).def());
        assertSame(Helmets.IRON_HELMET, warrior.equipped(EquipSlot.HELMET).def());
        assertTrue(bagCellOf(warrior, WarriorWeapons.SPEAR) >= 0);
        assertTrue(bagCellOf(warrior, ArcherWeapons.BOW) >= 0);
    }

    @Test
    void warriorCannotEquipBow() {
        var warrior = maxed(HeroClass.WARRIOR);
        int bow = bagCellOf(warrior, ArcherWeapons.BOW);
        assertFalse(warrior.canMove(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertFalse(warrior.move(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertSame(WarriorWeapons.DULL_SWORD, warrior.equipped(EquipSlot.WEAPON).def());
    }

    @Test
    void itemOnlyFitsItsOwnSlot() {
        var warrior = maxed(HeroClass.WARRIOR);
        int spear = bagCellOf(warrior, WarriorWeapons.SPEAR);
        assertFalse(warrior.canMove(spear, InventoryComponent.slotCell(EquipSlot.HELMET)));
        // Swapping the equipped sword with a bag item that cannot go in its slot is refused too.
        int helmetSlot = InventoryComponent.slotCell(EquipSlot.HELMET);
        assertFalse(warrior.canMove(InventoryComponent.slotCell(EquipSlot.WEAPON), helmetSlot));
    }

    @Test
    void swappingWeaponMovesStats() {
        var warrior = maxed(HeroClass.WARRIOR);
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
        var warrior = maxed(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        stats.setEquipment(warrior.loadout());
        assertTrue(warrior.move(InventoryComponent.slotCell(EquipSlot.WEAPON), warrior.firstFree()));
        stats.setEquipment(warrior.loadout());
        assertEquals(0, stats.value(Stat.RANGE), 1e-9);
        assertNull(warrior.weapon());
    }

    @Test
    void heroFollowsEquipmentChanges() {
        var world = new World();
        var inventory = maxed(HeroClass.WARRIOR);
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
        var inventory = maxed(HeroClass.WARRIOR);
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
        var inventory = maxed(HeroClass.WARRIOR);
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
        var inventory = maxed(HeroClass.WARRIOR);
        var hero = warrior(new World(), inventory);
        assertTrue(hero.getComponent(PerksComponent.class).orElseThrow().perks.isEmpty());

        assertTrue(inventory.enchant(InventoryComponent.slotCell(EquipSlot.WEAPON), new Enchant(Enchantments.LEECH, 1)));
        Hero.equipmentChanged(hero);

        assertEquals(1, hero.getComponent(PerksComponent.class).orElseThrow().perks.size());
    }

    @Test
    void enchantingRefusesEmptyCellsAndFullOrIncompatibleItems() {
        var inventory = maxed(HeroClass.WARRIOR);
        int chest = InventoryComponent.slotCell(EquipSlot.CHESTPLATE);
        assertFalse(inventory.enchant(inventory.firstFree(), new Enchant(Enchantments.GROWTH, 1)));

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.PROTECTION, 1)));
        var before = inventory.get(chest);
        assertFalse(inventory.enchant(chest, new Enchant(Enchantments.THORNS, 1)));
        assertSame(before, inventory.get(chest));

        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.GROWTH, 1)));
        assertTrue(inventory.enchant(chest, new Enchant(Enchantments.LEECH, 1)));
        assertFalse(inventory.enchant(chest, new Enchant(new EnchantmentDef("test_fourth", "Fourth", 1, "",
            level -> List.of(), level -> List.of()), 1)));
        assertEquals(3, inventory.get(chest).enchants().size());
    }

    @Test
    void syncRoundTrips() {
        var server = maxed(HeroClass.ARCHER);
        var client = new InventoryComponent(HeroClass.ARCHER);
        client.sync(server.data());
        for (int i = 0; i < InventoryComponent.CELLS; i++) assertEquals(server.get(i), client.get(i));
        assertSame(ArcherWeapons.BOW, client.equipped(EquipSlot.WEAPON).def());
    }
}
