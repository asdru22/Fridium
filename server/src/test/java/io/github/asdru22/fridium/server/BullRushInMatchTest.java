package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A brute in a match rushes at a party of two and at a player alone.
 */
class BullRushInMatchTest {
    private static final int ANN = 1;
    private final RecordingOutbox outbox = new RecordingOutbox(ANN);

    /**
     * How many ticks of the first 5 seconds a snapshot showed a rush, with a brute 4 tiles from the hero.
     */
    private int announced(PartySize size) {
        var room = new Room(1);
        assertTrue(room.join(ANN, "ann-pc", "Ann").isEmpty());
        room.pick(ANN, HeroClass.PALADIN);
        assertTrue(room.start(ANN));
        var party = Party.fresh(room, null, new MemorySaveStore(), "game", 7, () -> 1000);
        party.bind(ANN);
        var id = RoomId.spine(1);
        var match = new Match(Place.room(id, Level.parse("..........", "P.........", ".........."), party.route(1)),
            party.levelState(id), size, outbox, new SplittableRandom(1), party.record());
        match.enter(ANN, party.players().get(ANN));
        party.players().get(ANN).hero.getComponent(AimComponent.class).orElseThrow().target.set(4, 1, Level.FLOOR_H);
        var command = new Protocol.Command();
        command.line = "summon orc_brute";
        match.handle(ANN, command);
        assertTrue(match.world().first(RushComponent.class).isPresent());

        outbox.clear();
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        int shown = 0;
        for (var s : outbox.to(ANN, Protocol.Snapshot.class))
            for (var e : s.entities) if (e.rushWidth > 0) shown++;
        return shown;
    }

    @Test
    void itRushesAtAPartyOfTwoAndAtOneAlone() {
        // Over a second of warning and half a second's run, in every other tick's snapshot.
        for (var size : new PartySize[]{new PartySize(2), PartySize.SOLO})
            assertEquals((1 + 0.5) * Network.TICK_RATE / Network.SNAPSHOT_EVERY, announced(size), 10, size.toString());
    }
}
