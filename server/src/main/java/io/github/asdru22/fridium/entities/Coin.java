package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.StopsOnLandingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * Server side: a pile of coins lying in the world, usually for one player, taken by walking over it
 * ({@link io.github.asdru22.fridium.systems.inventory.CoinPickupSystem}).
 */
public final class Coin {
    /**
     * Fall acceleration of dropped coins, in tiles per second squared.
     */
    private static final float GRAVITY = 30;
    /**
     * Upward speed, in tiles per second, coins pop up with when they drop.
     */
    private static final float POP_SPEED = 5;
    /**
     * Seconds after it appears before a hero may take it, so it is seen landing.
     */
    private static final float PICKUP_DELAY = 0.4f;

    private Coin() {
    }

    /**
     * {@code amount} coins for one player: only the client of the player with id {@code playerId} ({@code ids} says
     * which it is now) is sent them, and only its hero takes them. They pop up out of {@code from} and land {@code df},
     * {@code dg} tiles away, if the floor there is level with {@code from}.
     */
    public static Entity popOutFor(World world, int amount, Vector3 from, float df, float dg, String playerId,
                                   PlayerIds ids) {
        float airTime = 2 * POP_SPEED / GRAVITY;
        var pile = Item.owned(spawn(world, amount, from.x, from.y, from.z), playerId, ids);
        pile.getComponent(VelocityComponent.class).orElseThrow().v.set(df / airTime, dg / airTime, POP_SPEED);
        return pile;
    }

    /**
     * {@code amount} coins lying at {@code f}, {@code g}, {@code h} in tile space for anyone, falling if there is no
     * floor under them.
     */
    public static Entity spawn(World world, int amount, float f, float g, float h) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.THING))
            .addComponent(StopsOnLandingComponent.class, new StopsOnLandingComponent())
            .addComponent(CoinComponent.class, new CoinComponent(amount, PICKUP_DELAY))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.COIN, null));
    }
}
