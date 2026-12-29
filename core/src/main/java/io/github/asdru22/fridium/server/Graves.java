package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Tombstone;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The dead of one {@link Match}: where each hero fell ({@link Grave}), the grave standing there, and every way back.
 * Tick thread only.
 */
final class Graves {
    /**
     * Gives a player a new hero in the match, at the next of the points given.
     */
    interface Bodies {
        void spawn(int connection, Player player, Array<Vector2> at);
    }

    private final World world;
    private final Level level;
    private final RoomId room;
    private final IntMap<Player> players;
    private final Bodies bodies;
    /**
     * The grave standing for each dead player in the match whose hero died in this room ({@link #place}).
     */
    private final Map<Player, Entity> tombstones = new IdentityHashMap<>();
    /**
     * Graves held long enough this tick, whose heroes come back once the systems are done ({@link #reviveHeld}).
     */
    private final List<Entity> held = new ArrayList<>();
    /**
     * Whether a hero died for good or came back since {@link #takeChanged} last asked.
     */
    private boolean changed;

    /**
     * The graves of {@code room} (null on a level that is no room), in {@code world}, for the players of
     * {@code players}, the match's.
     */
    Graves(World world, Level level, RoomId room, IntMap<Player> players, Bodies bodies) {
        this.world = world;
        this.level = level;
        this.room = room;
        this.players = players;
        this.bodies = bodies;
    }

    /**
     * The hero of {@code player} is dying: it gets a grave where it is.
     */
    void fell(Player player) {
        changed = true;
        if (player.hero == null) return;
        player.hero.getComponent(TransformComponent.class)
            .ifPresent(t -> player.grave = new Grave(room, t.pos.x, t.pos.y, t.pos.z));
    }

    /**
     * Keeps a grave standing for each player in the match whose hero died in this room and whose body is gone, and
     * none for anyone else: a player who left, or one brought back.
     */
    void place() {
        var it = tombstones.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (players.containsValue(entry.getKey(), true) && diedHere(entry.getKey())) continue;
            world.despawn(entry.getValue());
            it.remove();
        }
        for (var player : players.values()) {
            if (!diedHere(player) || tombstones.containsKey(player) || hasBody(player)) continue;
            var grave = player.grave;
            tombstones.put(player, Grounding.ground(level, Tombstone.spawn(world, player.name, grave.f(), grave.g()),
                grave.h()));
        }
    }

    /**
     * {@code tombstone} was held long enough.
     */
    void held(Entity tombstone) {
        held.add(tombstone);
    }

    /**
     * Brings back the hero of each grave {@link #held} this tick, at its grave, with {@link Tombstone#HEALTH} of its max
     * health; the grave goes.
     */
    void reviveHeld() {
        for (var tombstone : held) {
            for (var entry : players) {
                var player = entry.value;
                if (tombstones.get(player) != tombstone) continue;
                var grave = player.grave;
                var at = Array.with(new Vector2(grave.f(), grave.g()));
                tombstones.remove(player);
                world.despawn(tombstone);
                revive(entry.key, player, at, Tombstone.HEALTH);
                Grounding.ground(level, player.hero, grave.h());
                break;
            }
        }
        held.clear();
    }

    /**
     * Brings the dead hero of {@code player}, on {@code connection}, back at the next of {@code at}, with
     * {@code healthShare} of its max health: its player has no grave any more.
     */
    void revive(int connection, Player player, Array<Vector2> at, double healthShare) {
        player.grave = null;
        player.respawning = false;
        // A hero back from death starts afresh: no cooldowns or effects from before.
        player.vitals = null;
        bodies.spawn(connection, player, at);
        player.hero.getComponent(HealthComponent.class).ifPresent(h -> h.set(h.max() * healthShare));
        changed = true;
        Log.info("Server", player.name + " was revived");
    }

    /**
     * Whether a hero died for good or came back since the last call; forgets it.
     */
    boolean takeChanged() {
        boolean taken = changed;
        changed = false;
        return taken;
    }

    private boolean hasBody(Player player) {
        return player.hero != null && world.contains(player.hero);
    }

    /**
     * Whether the player's hero is dead and fell in this room.
     */
    private boolean diedHere(Player player) {
        return player.dead() && Objects.equals(player.grave.room(), room);
    }
}
