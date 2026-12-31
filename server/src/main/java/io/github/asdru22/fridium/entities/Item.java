package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.content.level.Level;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.OwnerComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.StopsOnLandingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * Server side: an item lying in the world, for {@link io.github.asdru22.fridium.systems.inventory.PickupSystem}.
 */
public final class Item {
    /**
     * Fall acceleration of a dropped item, in tiles per second squared.
     */
    private static final float GRAVITY = 30;
    /**
     * Seconds after it appears before a hero may take it, so a dropped item is not grabbed back at once.
     */
    private static final float PICKUP_DELAY = 0.5f;
    /**
     * Upward speed, in tiles per second, of an item popping out of a chest.
     */
    private static final float POP_SPEED = 7;
    /**
     * Seconds a popped item is in the air before it lands back at the height it left from.
     */
    private static final float POP_TIME = 2 * POP_SPEED / GRAVITY;

    private Item() {
    }

    /**
     * A public item: every client sees it and any hero may take it, like one a player dropped for others.
     */
    public static Entity spawn(World world, ItemInstance item, float f, float g) {
        return spawn(world, item, f, g, Level.FLOOR_H);
    }

    /**
     * Loot for one player: only the client of the player with id {@code playerId} ({@code ids} says which it is now) is
     * sent it, and only its hero may take it.
     */
    public static Entity spawnFor(World world, ItemInstance item, float f, float g, float h, String playerId,
                                  PlayerIds ids) {
        return owned(spawn(world, item, f, g, h), playerId, ids);
    }

    /**
     * Loot for one player, as {@link #spawnFor}, thrown up out of {@code from} in an arc that lands {@code df},
     * {@code dg} tiles away, if the floor there is level with {@code from}.
     */
    public static Entity popOutFor(World world, ItemInstance item, Vector3 from, float df, float dg, String playerId,
                                   PlayerIds ids) {
        return thrown(spawnFor(world, item, from.x, from.y, from.z, playerId, ids), df, dg);
    }

    /**
     * Makes {@code drop} the player's with id {@code playerId} alone: its {@link OwnerComponent}, and a
     * {@link VisibilityComponent} that follows the player to whatever connection {@code ids} says it plays on.
     */
    public static Entity owned(Entity drop, String playerId, PlayerIds ids) {
        return drop.addComponent(OwnerComponent.class, new OwnerComponent(playerId))
            .addComponent(VisibilityComponent.class, VisibilityComponent.ownedBy(playerId, ids));
    }

    /**
     * A public item a hero drops for others, thrown from {@code from} to land {@code df}, {@code dg} tiles away, if the
     * floor there is level with {@code from}. It starts at {@code from} rather than where it lands, so walls stop it
     * instead of it appearing inside one.
     */
    public static Entity toss(World world, ItemInstance item, Vector3 from, float df, float dg) {
        return thrown(spawn(world, item, from.x, from.y, from.z), df, dg);
    }

    private static Entity thrown(Entity drop, float df, float dg) {
        drop.getComponent(VelocityComponent.class).orElseThrow().v.set(df / POP_TIME, dg / POP_TIME, POP_SPEED);
        return drop;
    }

    /**
     * A public item at {@code f}, {@code g}, {@code h} in tile space, falling if there is no floor under it.
     */
    public static Entity spawn(World world, ItemInstance item, float f, float g, float h) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.THING))
            .addComponent(StopsOnLandingComponent.class, new StopsOnLandingComponent())
            .addComponent(ItemComponent.class, new ItemComponent(item, PICKUP_DELAY))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ITEM, item.def().id()));
    }
}
