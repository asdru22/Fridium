package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.IntArray;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.SplittableRandom;

/**
 * Server side: rolls a loot table for a player and drops what they got at a point, visible and pickable by that
 * player only. Spawns entities, so call it outside a query over the world.
 */
final class LootDrops {
    /**
     * Tiles, in each direction, items are scattered from the drop point, so one drop is not a single stack.
     */
    private static final float SCATTER = 0.3f;
    /**
     * Least and most tiles from the chest an item popping out of it lands.
     */
    private static final float POP_MIN = 0.6f, POP_MAX = 1.1f;

    private LootDrops() {
    }

    /**
     * One separate roll for every connected player, whether or not they helped.
     */
    static void dropForEveryone(World world, SplittableRandom rng, LootTable table, Vector3 at) {
        var connections = new IntArray();
        world.each(ClientConnectionComponent.class, c -> connections.add(c.connectionId()));
        for (int i = 0; i < connections.size; i++) dropFor(world, rng, table, at, connections.get(i));
    }

    static void dropFor(World world, SplittableRandom rng, LootTable table, Vector3 at, int connectionId) {
        for (var item : table.roll(rng)) {
            float f = at.x + (float) (rng.nextDouble() * 2 - 1) * SCATTER;
            float g = at.y + (float) (rng.nextDouble() * 2 - 1) * SCATTER;
            Item.spawnFor(world, ItemInstance.plain(item), f, g, at.z, connectionId);
        }
    }

    /**
     * As {@link #dropFor}, but the items pop up out of {@code at} and land around it, each in its own direction.
     */
    static void popFor(World world, SplittableRandom rng, LootTable table, Vector3 at, int connectionId) {
        for (var item : table.roll(rng)) {
            double angle = rng.nextDouble() * Math.PI * 2;
            float distance = POP_MIN + (float) rng.nextDouble() * (POP_MAX - POP_MIN);
            Item.popOutFor(world, ItemInstance.plain(item), at, (float) Math.cos(angle) * distance, (float) Math.sin(angle) * distance,
                connectionId);
        }
    }
}
