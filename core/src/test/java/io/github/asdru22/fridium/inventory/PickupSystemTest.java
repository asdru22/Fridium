package io.github.asdru22.fridium.inventory;

import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PickupSystemTest {
    private final World world = new World().addSystem(new PickupSystem(new Server()));

    private InventoryComponent hero(float f, float g, InventoryComponent inventory) {
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, 0))
            .addComponent(InventoryComponent.class, inventory);
        return inventory;
    }

    private static int count(InventoryComponent inventory) {
        int n = 0;
        for (int i = 0; i < InventoryComponent.BAG; i++) if (inventory.get(i) == ArcherWeapons.BOW) n++;
        return n;
    }

    private static InventoryComponent empty() {
        return new InventoryComponent(HeroClass.ARCHER);
    }

    private static boolean live(World world, Entity e) {
        return world.contains(e);
    }

    @Test
    void heroInRangeTakesItemAfterDelay() {
        var inventory = hero(0, 0, empty());
        var drop = Item.spawn(world, ArcherWeapons.BOW, 0.2f, 0);
        world.update(0.1f);
        assertTrue(live(world, drop), "delay not over");
        assertEquals(0, count(inventory));
        world.update(0.5f);
        assertFalse(live(world, drop));
        assertEquals(1, count(inventory));
    }

    @Test
    void twoHeroesInRangeShareNothing() {
        var a = hero(0, 0, empty());
        var b = hero(0.1f, 0, empty());
        Item.spawn(world, ArcherWeapons.BOW, 0.05f, 0);
        world.update(1f);
        assertEquals(1, count(a) + count(b));
    }

    @Test
    void farHeroIgnoresItem() {
        var inventory = hero(5, 5, empty());
        var drop = Item.spawn(world, ArcherWeapons.BOW, 0, 0);
        world.update(1f);
        assertTrue(live(world, drop));
        assertEquals(0, count(inventory));
    }

    @Test
    void fullBagLeavesItemOnFloor() {
        var full = empty();
        while (full.store(ArcherWeapons.BOW)) {
            // fill
        }
        hero(0, 0, full);
        var drop = Item.spawn(world, ArcherWeapons.BOW, 0, 0);
        world.update(1f);
        assertTrue(live(world, drop));
    }
}
