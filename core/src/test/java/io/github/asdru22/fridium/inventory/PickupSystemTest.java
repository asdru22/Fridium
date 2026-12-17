package io.github.asdru22.fridium.inventory;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class PickupSystemTest {
    private static final int ITEM_ID = 7;
    private final PickupSystem pickups = new PickupSystem((connection, item) -> { });
    private final World world = new World().addSystem(pickups);

    private Entity hero(float f, float g, InventoryComponent inventory) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, 0))
            .addComponent(InventoryComponent.class, inventory);
    }

    private Entity drop(float f, float g) {
        return Item.spawn(world, ItemInstance.plain(TestItems.BOW), f, g).addComponent(NetIdComponent.class, new NetIdComponent(ITEM_ID));
    }

    private static int count(InventoryComponent inventory) {
        int n = 0;
        for (int i = 0; i < InventoryComponent.BAG; i++) if (inventory.get(i) != null && inventory.get(i).def() == TestItems.BOW) n++;
        return n;
    }

    private static InventoryComponent empty() {
        return new InventoryComponent(HeroClass.ARCHER);
    }

    @Test
    void walkingOverItemDoesNotTakeIt() {
        var inventory = empty();
        hero(0, 0, inventory);
        var drop = drop(0, 0);
        world.update(1f);
        assertTrue(world.contains(drop));
        assertEquals(0, count(inventory));
    }

    @Test
    void clickTakesItemAfterDelay() {
        var inventory = empty();
        var hero = hero(0, 0, inventory);
        var drop = drop(0.2f, 0);
        pickups.request(hero, ITEM_ID);
        world.update(0.1f);
        assertTrue(world.contains(drop), "delay not over");
        pickups.request(hero, ITEM_ID);
        world.update(0.5f);
        assertFalse(world.contains(drop));
        assertEquals(1, count(inventory));
    }

    @Test
    void pickedUpItemKeepsItsEnchantments() {
        var inventory = empty();
        var hero = hero(0, 0, inventory);
        var enchanted = ItemInstance.plain(TestItems.BOW).withEnchant(new Enchant(Enchantments.PROTECTION, 2));
        Item.spawn(world, enchanted, 0, 0).addComponent(NetIdComponent.class, new NetIdComponent(ITEM_ID));
        world.update(1f);
        pickups.request(hero, ITEM_ID);
        world.update(0.1f);
        assertEquals(enchanted, inventory.get(inventory.firstFree() - 1));
    }

    @Test
    void twoHeroesClickingShareNothing() {
        var a = empty();
        var b = empty();
        var heroA = hero(0, 0, a);
        var heroB = hero(0.1f, 0, b);
        drop(0.05f, 0);
        world.update(1f);
        pickups.request(heroA, ITEM_ID);
        pickups.request(heroB, ITEM_ID);
        world.update(0.1f);
        assertEquals(1, count(a) + count(b));
    }

    @Test
    void farHeroCannotTakeItem() {
        var inventory = empty();
        var hero = hero(5, 5, inventory);
        var drop = drop(0, 0);
        world.update(1f);
        pickups.request(hero, ITEM_ID);
        world.update(0.1f);
        assertTrue(world.contains(drop));
        assertEquals(0, count(inventory));
    }

    @Test
    void fullBagLeavesItemOnFloor() {
        var full = empty();
        while (full.store(ItemInstance.plain(TestItems.BOW))) {
            // fill
        }
        var hero = hero(0, 0, full);
        var drop = drop(0, 0);
        world.update(1f);
        pickups.request(hero, ITEM_ID);
        world.update(0.1f);
        assertTrue(world.contains(drop));
    }
}
