package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.IntArray;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Item;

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
            Item.spawnFor(world, item, f, g, at.z, connectionId);
        }
    }
}
