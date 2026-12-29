package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Outbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The players of one {@link Match}, for everything in it that deals with one of them: finds the player of a connection
 * and its hero, and passes on what changed on its {@link HeroSheet}. Who comes and goes is for the match to say. Tick
 * thread only.
 */
final class Roster implements Customers {
    /**
     * By connection id, dead or alive; the match adds and removes them.
     */
    private final IntMap<Player> players;
    private final World world;
    private final Outbox outbox;

    Roster(IntMap<Player> players, World world, Outbox outbox) {
        this.players = players;
        this.world = world;
        this.outbox = outbox;
    }

    /**
     * Every player in the match, dead or alive.
     */
    List<Player> all() {
        var all = new ArrayList<Player>();
        for (var player : players.values()) all.add(player);
        return all;
    }

    /**
     * The player of {@code connection}, if it is in this match.
     */
    Optional<Player> player(int connection) {
        return Optional.ofNullable(players.get(connection));
    }

    /**
     * The player of {@code connection} if its hero is in the world, dying or not: after a death, until a respawn, there
     * is no hero to change.
     */
    Optional<Player> withBody(int connection) {
        return player(connection).filter(player -> body(player).isPresent());
    }

    @Override
    public Optional<Player> living(int connection) {
        return withBody(connection).filter(player -> !player.hero.hasComponent(DyingComponent.class));
    }

    /**
     * The player's hero if it is in the world; empty after a death, until a respawn.
     */
    Optional<Entity> body(Player player) {
        return Optional.ofNullable(player.hero).filter(world::contains);
    }

    /**
     * The id of the player on {@code connection}, null if none in this match is.
     */
    String uid(int connection) {
        var player = players.get(connection);
        return player == null ? null : player.uid;
    }

    /**
     * The hero the player of {@code connection}, who is in this match, plays, dead or alive.
     */
    HeroDef heroOf(int connection) {
        return Heroes.of(players.get(connection).sheet.kind());
    }

    /**
     * Brings the player's body, if it has one, in line with the {@code changed} parts of its sheet, then sends them.
     */
    @Override
    public void changed(int connection, Player player, Set<HeroSheet.Part> changed) {
        body(player).ifPresent(body -> player.sheet.refresh(body, changed));
        send(connection, player, changed);
    }

    /**
     * Sends the client of {@code connection} the state of each {@code changed} part of its player's {@link HeroSheet}.
     */
    void send(int connection, Player player, Set<HeroSheet.Part> changed) {
        for (var message : SheetMessages.of(player.sheet, changed)) outbox.toOne(connection, message);
    }
}
