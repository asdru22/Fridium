package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.PlayerIds;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Server side: when a mob with {@link LootComponent} starts dying, rolls its table and coins for every connected
 * player, each on their own, and drops the result for that player only. Who dealt the damage does not matter. Add it after
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, which marks the mob dying, and before snapshots.
 */
public final class MobLootSystem implements GameSystem {
    private final SplittableRandom rng;
    /**
     * Whose each drop is, by the connection of the hero it is rolled for.
     */
    private final PlayerIds ids;
    private final List<Drop> drops = new ArrayList<>();

    public MobLootSystem(SplittableRandom rng, PlayerIds ids) {
        this.rng = rng;
        this.ids = ids;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(LootComponent.class, TransformComponent.class, (mob, loot, at) -> {
            if (loot.dropped || !mob.hasComponent(DyingComponent.class)) return;
            loot.dropped = true;
            drops.add(new Drop(loot.table, loot.coins, new Vector3(at.pos)));
        });
        // Spawning while iterating the world is not allowed.
        for (var drop : drops) LootDrops.dropForEveryone(world, rng, drop.table, drop.coins, drop.at, ids);
        drops.clear();
    }

    private record Drop(LootTable table, CoinDrop coins, Vector3 at) {
    }
}
