package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Server side: when a mob with {@link LootComponent} starts dying, rolls its table and coins for every connected
 * player, each on their own, and drops the result for that player only. Who dealt the damage does not matter. Add it after
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, which marks the mob dying, and before snapshots.
 */
public final class MobLootSystem implements GameSystem {
    private final SplittableRandom rng;
    /**
     * The connection of every player to roll for, one with no body included, as it may wait to be revived.
     */
    private final Supplier<int[]> connections;
    /**
     * Whose each drop is, by the connection of the player it is rolled for.
     */
    private final PlayerIds ids;
    /**
     * The hero the player of each connection plays, body or not: its class decides what it finds more often.
     */
    private final IntFunction<HeroDef> heroes;
    /**
     * Where the mobs die.
     */
    private final LootPlace place;
    private final List<Drop> drops = new ArrayList<>();

    public MobLootSystem(SplittableRandom rng, Supplier<int[]> connections, PlayerIds ids,
                         IntFunction<HeroDef> heroes, LootPlace place) {
        this.rng = rng;
        this.connections = connections;
        this.ids = ids;
        this.heroes = heroes;
        this.place = place;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(LootComponent.class, TransformComponent.class, (mob, loot, at) -> {
            if (loot.dropped || !mob.hasComponent(DyingComponent.class)) return;
            loot.dropped = true;
            drops.add(new Drop(loot.table, loot.coins, new Vector3(at.pos)));
        });
        // Spawning while iterating the world is not allowed.
        for (var drop : drops)
            LootDrops.dropForEveryone(world, rng, drop.table, drop.coins, drop.at, connections.get(), ids,
                heroes, place);
        drops.clear();
    }

    private record Drop(LootTable table, CoinDrop coins, Vector3 at) {
    }
}
