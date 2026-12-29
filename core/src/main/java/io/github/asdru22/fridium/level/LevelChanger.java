package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Server side: the one way a level changes while it is played, for whatever makes it, such as a boss that runs into a
 * pillar. Each {@link io.github.asdru22.fridium.server.Match} has one, for its systems to hold.
 * <p>
 * A level in play only ever opens up ({@link io.github.asdru22.fridium.content.level.Column#opens}): a pillar may fall
 * and a hill may sink, but a tile that would rise, or close, is refused, whether anyone is on it or not. It would bury
 * who stands there, and also what is not there to be seen: a grave whose player is away, the home a mob walks back to,
 * the door a party comes in by. So nobody is ever inside a block after a change, on the server or on a client that
 * hears of it later.
 */
public final class LevelChanger {
    private final Level level;
    private final NavGrid nav;
    private final Listener listener;

    /**
     * Changes {@code level} and {@code nav}, made of it, and tells {@code listener} of each change.
     */
    public LevelChanger(Level level, NavGrid nav, Listener listener) {
        this.level = level;
        this.nav = nav;
        this.listener = listener;
    }

    /**
     * Makes a tile of the level {@code world} plays on what {@code change} says, from now on in this tick. Who stood on
     * it falls, as off an edge; what cannot fall, such as a chest or a grave, is put down on the new floor, as are
     * arrows that stuck in it. Mobs on their way find the new way within half a second. Returns whether the tile
     * changed: false if it is so already, or if the change was refused, as it does not open the tile or is outside the
     * level. Safe while iterating {@code world}: it spawns and despawns nothing.
     *
     * @throws IllegalArgumentException if the blocks do not stack
     */
    public boolean change(World world, TileChange change) {
        if (!level.opens(change) || !level.differs(change)) return false;
        level.change(change);
        nav.update(level, change.f(), change.g());
        settle(world, change.f(), change.g());
        listener.changed(change);
        return true;
    }

    /**
     * Puts what has no velocity, so physics never moves it, down on the floor of tile (f, g). An arrow stuck in the side
     * of what was there is just outside the tile, so those around it come down too.
     */
    private void settle(World world, int f, int g) {
        world.eachEntity(TransformComponent.class, (e, t) -> {
            if (e.hasComponent(VelocityComponent.class)) return;
            int tf = Ground.tile(t.pos.x), tg = Ground.tile(t.pos.y);
            int reach = e.hasComponent(ProjectileComponent.class) ? 1 : 0;
            if (Math.abs(tf - f) > reach || Math.abs(tg - g) > reach) return;
            float floor = level.floor(tf, tg, t.pos.z + Collision.EPSILON);
            if (!Float.isNaN(floor)) t.pos.z = floor;
        });
    }

    /**
     * Told of every change once it is made: keeps it for the save and tells the clients.
     */
    @FunctionalInterface
    public interface Listener {
        void changed(TileChange change);
    }
}
