package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: a living hero that comes within {@link #TOUCH} of a pile of coins, with no wall between them, takes it,
 * no click needed, if the pile is for its
 * player ({@link VisibilityComponent}; a pile without one is anyone's). The pile despawns and {@code taken} is told who
 * got how many, so the coins can be given and the client shown them flying to its HUD. Add it after physics, so piles
 * have moved.
 */
public final class CoinPickupSystem implements GameSystem {
    /**
     * How close a pile must be to the hero's feet to be taken: about twice the footprint on the floor, and the hero's
     * height up or down.
     */
    static final Reach.Range TOUCH = new Reach.Range(2 * (Collision.RADIUS + 0.2f), Collision.HEIGHT);

    private final Level level;
    private final Listener taken;
    /**
     * Living heroes of players this tick, refilled each update.
     */
    private final List<Entity> heroes = new ArrayList<>();

    public CoinPickupSystem(Level level, Listener taken) {
        this.level = level;
        this.taken = taken;
    }

    @Override
    public void update(World world, float delta) {
        heroes.clear();
        world.eachEntity(ClientConnectionComponent.class, TransformComponent.class, (hero, c, t) -> {
            if (!hero.hasComponent(DyingComponent.class)) heroes.add(hero);
        });
        world.eachEntity(CoinComponent.class, TransformComponent.class, (pile, coins, at) -> {
            coins.delay -= delta;
            if (coins.taken || coins.delay > 0) return;
            for (var hero : heroes) {
                int connection = hero.getComponent(ClientConnectionComponent.class).orElseThrow().connectionId();
                var feet = hero.getComponent(TransformComponent.class).orElseThrow().pos;
                if (!mayTake(pile, connection) || !Reach.within(feet, at.pos, TOUCH)
                    || !Reach.clear(level, feet, at.pos)) continue;
                coins.taken = true;
                world.despawn(pile);
                int id = pile.getComponent(NetIdComponent.class).map(NetIdComponent::id).orElse(-1);
                taken.taken(connection, id, coins.amount);
                return;
            }
        });
    }

    private static boolean mayTake(Entity pile, int connection) {
        return pile.getComponent(VisibilityComponent.class).map(v -> v.visibleTo().test(connection)).orElse(true);
    }

    @FunctionalInterface
    public interface Listener {
        /**
         * The hero of the player with {@code connectionId} took {@code amount} coins from the pile with network id
         * {@code pileId}, or -1 if no client was sent the pile yet.
         */
        void taken(int connectionId, int pileId, int amount);
    }
}
