package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;

import java.util.Set;

/**
 * Runs the command lines a player types ({@link Commands}), answers its client, and tells the rest of the match what
 * they changed. Whether a player may use commands is for {@link Matches} to say. Tick thread only.
 */
final class CommandRequests {
    private final Commands commands;
    private final Roster roster;
    private final NpcServices npcs;
    private final GameRecord record;
    private final Outbox outbox;

    CommandRequests(Commands commands, Roster roster, NpcServices npcs, GameRecord record, Outbox outbox) {
        this.commands = commands;
        this.roster = roster;
        this.npcs = npcs;
        this.record = record;
        this.outbox = outbox;
    }

    /**
     * Adds what this message does, by connection id.
     */
    void listen(MessageHandlers<Integer> handlers) {
        handlers.on(Protocol.Command.class, (id, m) -> run(id, m.line));
    }

    private void run(int connection, String line) {
        roster.player(connection).ifPresent(player -> {
            Log.info("Server", player.name + " typed /" + line);
            outbox.toOne(connection, commands.run(line, new Caller(connection, player)));
        });
    }

    /**
     * The player who typed the line.
     */
    private final class Caller implements Commands.Caller {
        private final int connection;
        private final Player player;

        private Caller(int connection, Player player) {
            this.connection = connection;
            this.player = player;
        }

        @Override
        public Player player() {
            return player;
        }

        @Override
        public Entity body() {
            return roster.body(player).orElse(null);
        }

        @Override
        public void changed(Set<HeroSheet.Part> parts) {
            roster.changed(connection, player, parts);
            if (parts.contains(HeroSheet.Part.INVENTORY))
                roster.body(player).ifPresent(hero -> npcs.bagGrew(connection, hero));
            if (parts.contains(HeroSheet.Part.PROGRESS)) record.level(connection, player.sheet.progress().level());
        }
    }
}
