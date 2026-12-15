package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Server side: a living hero walking up to a chest opens it for their player, once: that player's own roll of the
 * chest's table drops beside it, for them only, and the chest disappears from their view ({@link
 * io.github.asdru22.fridium.entities.Chest}). Other players still see it and open it for their own roll.
 */
public final class ChestSystem implements GameSystem {
    /**
     * Tiles, horizontally, within which a hero opens a chest.
     */
    public static final float RADIUS = 1f;
    /**
     * Tiles, vertically, within which a hero opens a chest.
     */
    public static final float REACH_H = 1f;

    private final SplittableRandom rng;
    private final List<Opening> openings = new ArrayList<>();

    public ChestSystem(SplittableRandom rng) {
        this.rng = rng;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ChestComponent.class, TransformComponent.class, (chest, contents, at) ->
            world.eachEntity(ClientConnectionComponent.class, TransformComponent.class, (hero, connection, t) -> {
                int id = connection.connectionId();
                if (contents.openedBy.contains(id) || hero.hasComponent(DyingComponent.class)) return;
                float df = t.pos.x - at.pos.x, dg = t.pos.y - at.pos.y;
                if (df * df + dg * dg > RADIUS * RADIUS || Math.abs(t.pos.z - at.pos.z) > REACH_H) return;
                contents.openedBy.add(id);
                openings.add(new Opening(contents.table, new Vector3(at.pos), id));
            }));
        // Spawning while iterating the world is not allowed.
        for (var o : openings) LootDrops.dropFor(world, rng, o.table, o.at, o.connectionId);
        openings.clear();
    }

    private record Opening(LootTable table, Vector3 at, int connectionId) {
    }
}
