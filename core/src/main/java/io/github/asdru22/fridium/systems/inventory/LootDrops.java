package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.PlayerIds;
import io.github.asdru22.fridium.stats.Stat;

import java.util.SplittableRandom;

/**
 * Server side: rolls a loot table, and coins, for a player and drops what they got at a point, visible and pickable by
 * that player only, by its id ({@link PlayerIds}), so it stays theirs on a new connection. Spawns entities, so call it outside a query over the world.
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
    /**
     * Most tiles from the drop point dropped coins land.
     */
    private static final float COIN_HOP = 0.5f;

    private LootDrops() {
    }

    /**
     * One separate roll for every connected player, whether or not they helped, each the player's own by its id in
     * {@code ids}.
     */
    static void dropForEveryone(World world, SplittableRandom rng, LootTable table, CoinDrop coins, Vector3 at,
                                PlayerIds ids) {
        var connections = new IntArray();
        var luck = new FloatArray();
        world.eachEntity(ClientConnectionComponent.class, (hero, c) -> {
            connections.add(c.connectionId());
            luck.add(Combat.stat(hero, Stat.LUCK));
        });
        for (int i = 0; i < connections.size; i++) {
            var owner = ids.of(connections.get(i));
            if (owner == null) continue;
            dropFor(world, rng, table, luck.get(i), at, owner, ids);
            coinsFor(world, rng, coins, at, owner, ids);
        }
    }

    /**
     * One pile of the coins rolled for the player, hopping off {@code at} in a random direction; none if the roll is 0.
     */
    static void coinsFor(World world, SplittableRandom rng, CoinDrop coins, Vector3 at, String owner, PlayerIds ids) {
        int amount = coins.roll(rng);
        if (amount <= 0) return;
        double angle = rng.nextDouble() * Math.PI * 2;
        float distance = (float) rng.nextDouble() * COIN_HOP;
        Coin.popOutFor(world, amount, at, (float) Math.cos(angle) * distance, (float) Math.sin(angle) * distance,
            owner, ids);
    }

    /**
     * Drops the player's roll of {@code table}, which their {@code luck} ({@link Stat#LUCK}) moves.
     */
    static void dropFor(World world, SplittableRandom rng, LootTable table, double luck, Vector3 at, String owner,
                        PlayerIds ids) {
        for (var item : table.roll(rng, luck)) {
            float f = at.x + (float) (rng.nextDouble() * 2 - 1) * SCATTER;
            float g = at.y + (float) (rng.nextDouble() * 2 - 1) * SCATTER;
            Item.spawnFor(world, ItemInstance.plain(item), f, g, at.z, owner, ids);
        }
    }

    /**
     * As {@link #dropFor}, but the items pop up out of {@code at} and land around it, each in its own direction.
     */
    static void popFor(World world, SplittableRandom rng, LootTable table, double luck, Vector3 at, String owner,
                       PlayerIds ids) {
        for (var item : table.roll(rng, luck)) {
            double angle = rng.nextDouble() * Math.PI * 2;
            float distance = POP_MIN + (float) rng.nextDouble() * (POP_MAX - POP_MIN);
            Item.popOutFor(world, ItemInstance.plain(item), at, (float) Math.cos(angle) * distance, (float) Math.sin(angle) * distance,
                owner, ids);
        }
    }
}
