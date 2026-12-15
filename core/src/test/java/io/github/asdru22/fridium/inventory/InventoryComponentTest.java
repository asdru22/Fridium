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
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InventoryComponentTest {
    private static int bagCellOf(InventoryComponent inventory, ItemDef wanted) {
        for (int i = 0; i < InventoryComponent.BAG; i++) {
            var item = inventory.get(i);
            if (item != null && item.def() == wanted) return i;
        }
        return -1;
    }

    @Test
    void starterEquipsUsableItemsAndBagsTheRest() {
        var warrior = InventoryComponent.starter(HeroClass.WARRIOR);
        assertSame(WarriorWeapons.DULL_SWORD, warrior.equipped(EquipSlot.WEAPON).def());
        assertSame(Artefacts.AMULET, warrior.equipped(EquipSlot.ARTEFACT).def());
        assertSame(Helmets.IRON_HELMET, warrior.equipped(EquipSlot.HELMET).def());
        assertTrue(bagCellOf(warrior, WarriorWeapons.SPEAR) >= 0);
        assertTrue(bagCellOf(warrior, ArcherWeapons.BOW) >= 0);
    }

    @Test
    void warriorCannotEquipBow() {
        var warrior = InventoryComponent.starter(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        int bow = bagCellOf(warrior, ArcherWeapons.BOW);
        assertFalse(warrior.canMove(bow, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertFalse(warrior.move(bow, InventoryComponent.slotCell(EquipSlot.WEAPON), stats));
        assertSame(WarriorWeapons.DULL_SWORD, warrior.equipped(EquipSlot.WEAPON).def());
    }

    @Test
    void itemOnlyFitsItsOwnSlot() {
        var warrior = InventoryComponent.starter(HeroClass.WARRIOR);
        int spear = bagCellOf(warrior, WarriorWeapons.SPEAR);
        assertFalse(warrior.canMove(spear, InventoryComponent.slotCell(EquipSlot.HELMET)));
        // Swapping the equipped sword with a bag item that cannot go in its slot is refused too.
        int helmetSlot = InventoryComponent.slotCell(EquipSlot.HELMET);
        assertFalse(warrior.canMove(InventoryComponent.slotCell(EquipSlot.WEAPON), helmetSlot));
    }

    @Test
    void swappingWeaponMovesStats() {
        var warrior = InventoryComponent.starter(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        warrior.apply(stats);
        assertEquals(1.5, stats.value(Stat.RANGE), 1e-9);
        int spear = bagCellOf(warrior, WarriorWeapons.SPEAR);
        assertTrue(warrior.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON), stats));
        assertEquals(3, stats.value(Stat.RANGE), 1e-9);
        assertSame(WarriorWeapons.SPEAR, warrior.weapon());
        assertSame(WarriorWeapons.DULL_SWORD, warrior.get(spear).def());
    }

    @Test
    void unequippingIntoBagRemovesStats() {
        var warrior = InventoryComponent.starter(HeroClass.WARRIOR);
        var stats = new StatsComponent();
        warrior.apply(stats);
        assertTrue(warrior.move(InventoryComponent.slotCell(EquipSlot.WEAPON), warrior.firstFree(), stats));
        assertEquals(0, stats.value(Stat.RANGE), 1e-9);
        assertNull(warrior.weapon());
    }

    @Test
    void heroFollowsEquipmentChanges() {
        var world = new World();
        var inventory = InventoryComponent.starter(HeroClass.WARRIOR);
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.WARRIOR), 0);
        var hero = Hero.spawn(world, Heroes.WARRIOR, 1, 1, skills, inventory);
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        var health = hero.getComponent(HealthComponent.class).orElseThrow();
        double before = health.max();

        // Taking the chestplate off lowers the maximum health; equipping the spear changes the melee weapon.
        assertTrue(inventory.move(InventoryComponent.slotCell(EquipSlot.CHESTPLATE), inventory.firstFree(), stats));
        int spear = bagCellOf(inventory, WarriorWeapons.SPEAR);
        assertTrue(inventory.move(spear, InventoryComponent.slotCell(EquipSlot.WEAPON), stats));
        Hero.equipmentChanged(hero);

        assertEquals(before - 25, health.max(), 1e-9);
        assertSame(WarriorWeapons.SPEAR, hero.getComponent(MeleeAttackComponent.class).orElseThrow().weapon);
    }

    @Test
    void syncRoundTrips() {
        var server = InventoryComponent.starter(HeroClass.ARCHER);
        var client = new InventoryComponent(HeroClass.ARCHER);
        client.sync(server.data());
        for (int i = 0; i < InventoryComponent.CELLS; i++) assertEquals(server.get(i), client.get(i));
        assertSame(ArcherWeapons.BOW, client.equipped(EquipSlot.WEAPON).def());
    }
}
