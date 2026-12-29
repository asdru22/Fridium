package io.github.asdru22.fridium.inventory;

import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.systems.inventory.ChestSystem;
import io.github.asdru22.fridium.systems.inventory.MobLootSystem;
import io.github.asdru22.fridium.systems.inventory.LootRolls;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.items.ItemInstance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class LootVisibilityTest {
    private static final LootTable BOW = LootTable.builder().item(1, TestItems.BOW).build();
    private static final int ITEM_ID = 7;
    private final PickupSystem pickups = new PickupSystem((connection, item) -> { });
    private final ChestSystem chests = new ChestSystem(LootRolls.shared(new SplittableRandom(1)), PlayerIds.byConnection(),
        connection -> Heroes.of(HeroClass.PALADIN), LootPlace.NO_ROOM,
        (connection, chest) -> { });
    /**
     * Every player in the game, with a body or not.
     */
    private int[] connected = {1, 2};
    private final World world = new World()
        .addSystem(new MobLootSystem(new SplittableRandom(1), () -> connected, PlayerIds.byConnection(),
            connection -> Heroes.of(HeroClass.PALADIN), LootPlace.NO_ROOM))
        .addSystem(chests)
        .addSystem(pickups);
    private Entity lastHero;

    private InventoryComponent hero(int connection, float f, float g) {
        var inventory = new InventoryComponent(HeroClass.ARCHER);
        lastHero = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, 1))
            .addComponent(InventoryComponent.class, inventory)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
        return inventory;
    }

    private static int bows(InventoryComponent inventory) {
        return TestItems.inBag(inventory, TestItems.BOW);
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
        var heroA = lastHero;
        var b = hero(2, 0.1f, 0);
        var heroB = lastHero;
        Item.spawnFor(world, ItemInstance.plain(TestItems.BOW), 0, 0, 1, "2", PlayerIds.byConnection()).addComponent(NetIdComponent.class, new NetIdComponent(ITEM_ID));
        world.update(1f);
        pickups.request(heroA, ITEM_ID);
        world.update(0.1f);
        assertEquals(0, bows(a));
        pickups.request(heroB, ITEM_ID);
        world.update(0.1f);
        assertEquals(1, bows(b));
    }

    @Test
    void publicItemGoesToAnyHero() {
        var a = hero(1, 0, 0);
        Item.spawn(world, ItemInstance.plain(TestItems.BOW), 0, 0).addComponent(NetIdComponent.class, new NetIdComponent(ITEM_ID));
        world.update(1f);
        pickups.request(lastHero, ITEM_ID);
        world.update(0.1f);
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
    void aPlayerWaitingToBeRevivedGetsMobLootToo() {
        hero(1, 9, 9);
        connected = new int[]{1, 3};
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(0, 0, 1))
            .addComponent(LootComponent.class, new LootComponent(BOW))
            .addComponent(DyingComponent.class, new DyingComponent());
        world.update(0.01f);
        assertEquals(1, drops(1));
        assertEquals(1, drops(3), "no body, but in the game");
    }

    @Test
    void eachPlayerOpensAChestOnce() {
        hero(1, 0, 0);
        var near = lastHero;
        hero(2, 5, 5);
        var far = lastHero;
        Entity chest = Chest.spawn(world, BOW, 0, 0).addComponent(NetIdComponent.class, new NetIdComponent(ITEM_ID));
        world.update(1f);
        assertEquals(0, drops(1), "walking up does not open it");
        chests.request(far, ITEM_ID);
        world.update(1f);
        assertEquals(0, drops(2), "out of reach");
        chests.request(near, ITEM_ID);
        world.update(1f);
        chests.request(near, ITEM_ID);
        world.update(1f);
        assertEquals(1, drops(1));
        assertEquals(0, drops(2));
        var visibility = chest.getComponent(VisibilityComponent.class).orElseThrow();
        assertFalse(visibility.visibleTo().test(1), "gone for the opener");
        assertTrue(visibility.visibleTo().test(2), "still there for the others");
    }
}
