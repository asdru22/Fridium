package io.github.asdru22.fridium.inventory;

import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.systems.inventory.ChestSystem;
import io.github.asdru22.fridium.systems.inventory.MobLootSystem;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class LootVisibilityTest {
    private static final LootTable BOW = LootTable.builder().item(1, ArcherWeapons.BOW).build();
    private final World world = new World()
        .addSystem(new MobLootSystem(new SplittableRandom(1)))
        .addSystem(new ChestSystem(new SplittableRandom(1)))
        .addSystem(new PickupSystem(new Server()));

    private InventoryComponent hero(int connection, float f, float g) {
        var inventory = new InventoryComponent(HeroClass.ARCHER);
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, 1))
            .addComponent(InventoryComponent.class, inventory)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
        return inventory;
    }

    private static int bows(InventoryComponent inventory) {
        int n = 0;
        for (int i = 0; i < InventoryComponent.BAG; i++) if (inventory.get(i) == ArcherWeapons.BOW) n++;
        return n;
    }

    private long drops(int connection) {
        long[] n = {0};
        world.eachEntity(VisibilityComponent.class, (e, v) -> {
            if (v.visibleTo().test(connection) && e.hasComponent(io.github.asdru22.fridium.components.inventory.ItemComponent.class)) n[0]++;
        });
        return n[0];
    }

    @Test
    void lootForOnePlayerIsNotTakenByAnother() {
        var a = hero(1, 0, 0);
        var b = hero(2, 0.1f, 0);
        Item.spawnFor(world, ArcherWeapons.BOW, 0, 0, 1, 2);
        world.update(1f);
        assertEquals(0, bows(a));
        assertEquals(1, bows(b));
    }

    @Test
    void publicItemGoesToAnyHero() {
        var a = hero(1, 0, 0);
        Item.spawn(world, ArcherWeapons.BOW, 0, 0);
        world.update(1f);
        assertEquals(1, bows(a));
    }

    @Test
    void deadMobDropsAnIndependentRollForEveryPlayerOnce() {
        hero(1, 9, 9);
        hero(2, 9, 9);
        var mob = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(0, 0, 1))
            .addComponent(LootComponent.class, new LootComponent(BOW));
        world.update(0.01f);
        assertEquals(0, drops(1), "alive mob drops nothing");
        mob.addComponent(DyingComponent.class, new DyingComponent());
        world.update(0.01f);
        world.update(0.01f);
        assertEquals(1, drops(1));
        assertEquals(1, drops(2));
        assertEquals(0, drops(3));
    }

    @Test
    void eachPlayerOpensAChestOnce() {
        var a = hero(1, 0, 0);
        var b = hero(2, 5, 5);
        Entity chest = Chest.spawn(world, BOW, 0, 0);
        world.update(1f);
        world.update(1f);
        assertEquals(1, bows(a));
        assertEquals(0, bows(b));
        var visibility = chest.getComponent(VisibilityComponent.class).orElseThrow();
        assertFalse(visibility.visibleTo().test(1), "gone for the opener");
        assertTrue(visibility.visibleTo().test(2), "still there for the others");
    }
}
