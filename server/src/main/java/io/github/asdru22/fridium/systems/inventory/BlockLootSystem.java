package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.BlockEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Supplier;

/**
 * Server side: drops the coins of the blocks that broke this tick, such as vases, for every connected player, each
 * rolled on their own and for that player only, as {@link MobLootSystem} does those of mobs. Add it after everything
 * that attacks, and before snapshots.
 */
public final class BlockLootSystem implements GameSystem, BlockEvents.Drops {
    private final SplittableRandom rng;
    private final Supplier<int[]> connections;
    private final PlayerIds ids;
    private final List<Drop> drops = new ArrayList<>();

    /**
     * Rolls for the player on each of {@code connections}, whose each drop is by its id in {@code ids}.
     */
    public BlockLootSystem(SplittableRandom rng, Supplier<int[]> connections, PlayerIds ids) {
        this.rng = rng;
        this.connections = connections;
        this.ids = ids;
    }

    @Override
    public void coins(CoinDrop coins, Vector3 at) {
        drops.add(new Drop(coins, at));
    }

    @Override
    public void update(World world, float delta) {
        for (var drop : drops) for (int connection : connections.get()) {
            var owner = ids.of(connection);
            if (owner != null) LootDrops.coinsFor(world, rng, drop.coins, drop.at, owner, ids);
        }
        drops.clear();
    }

    private record Drop(CoinDrop coins, Vector3 at) {
    }
}
