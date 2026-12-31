package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: the one way a level changes while it is played, for whatever makes it, such as a boss that runs into a
 * pillar. Each {@link io.github.asdru22.fridium.server.Match} has one, for its systems to hold.
 * <p>
 * A tile may open up, as when a pillar falls, or rise: whoever stands there is lifted onto what appeared
 * ({@link Collision#lift}), on the server and in the prediction of a client that hears of it later. Only a change that
 * would leave somebody on the tile with nowhere to stand, such as a barrier or a hole, is refused, as it would trap
 * them. That says nothing of what is not there to be seen: a grave whose player is away, or a door the party comes in by.
 */
public final class LevelChanger {
    private final Level level;
    private final NavGrids nav;
    private final Listener listener;

    /**
     * Changes {@code level} and {@code nav}, made of it, and tells {@code listener} of each change.
     */
    public LevelChanger(Level level, NavGrids nav, Listener listener) {
        this.level = level;
        this.nav = nav;
        this.listener = listener;
    }

    /**
     * Makes a tile of the level {@code world} plays on what {@code change} says, from now on in this tick. Who stood on
     * it falls, as off an edge, or is lifted; what cannot fall, such as a chest or a grave, is put on the new floor, as
     * are arrows that stuck in it. Mobs on their way find the new way within half a second. Returns whether the tile
     * changed: false if it is so already, or if the change was refused, as it would trap somebody or is outside the
     * level. Safe while iterating {@code world}: it spawns and despawns nothing.
     *
     * @throws IllegalArgumentException if the blocks do not stack
     */
    public boolean change(World world, TileChange change) {
        int f = change.f(), g = change.g();
        if (!level.inside(f, g) || !level.differs(change)) return false;
        var there = occupants(world, f, g);
        var before = new TileChange(f, g, level.column(f, g));
        // Only those who had room: one already in a wall is not trapped by this.
        there.removeIf(who -> !who.fits(level));
        level.change(change);
        for (var who : there) {
            if (who.fits(level) || Collision.lift(level, who.body, new Vector3(who.pos))) continue;
            level.change(before);
            return false;
        }
        for (var who : there) Collision.lift(level, who.body, who.pos);
        nav.update(f, g);
        settle(world, f, g);
        listener.changed(change);
        return true;
    }

    /**
     * The actors whose footprint touches tile (f, g): all that physics moves but projectiles.
     */
    private static List<Occupant> occupants(World world, int f, int g) {
        var there = new ArrayList<Occupant>();
        world.eachEntity(TransformComponent.class, VelocityComponent.class, (e, t, v) -> {
            if (e.hasComponent(ProjectileComponent.class)) return;
            var body = HitboxComponent.of(e);
            if (Ground.reaches(t.pos.x - f, t.pos.y - g, body.radius(), 0.5f)) there.add(new Occupant(t.pos, body));
        });
        return there;
    }

    /**
     * An actor on a tile that changes, {@code pos} being where it is and not a copy.
     */
    private record Occupant(Vector3 pos, Hitbox body) {
        boolean fits(Level level) {
            return Collision.fits(level, body, pos.x, pos.y, pos.z, Collision.STEP_UP);
        }
    }

    /**
     * Puts what has no velocity, so physics never moves it, on the floor of tile (f, g): down on it, or on top of what
     * appeared around it. An arrow stuck in the side of what was there is just outside the tile, so those around it
     * come down too.
     */
    private void settle(World world, int f, int g) {
        world.eachEntity(TransformComponent.class, (e, t) -> {
            if (e.hasComponent(VelocityComponent.class)) return;
            int tf = Ground.tile(t.pos.x), tg = Ground.tile(t.pos.y);
            int reach = e.hasComponent(ProjectileComponent.class) ? 1 : 0;
            if (Math.abs(tf - f) > reach || Math.abs(tg - g) > reach) return;
            // A little higher, as the top of the very block it stands on is no block it is in.
            float over = level.blockTopAt(t.pos.x, t.pos.y, t.pos.z + 2 * Collision.EPSILON);
            float floor = Float.isFinite(over) ? over : level.floorAt(t.pos.x, t.pos.y, t.pos.z + Collision.EPSILON);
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
