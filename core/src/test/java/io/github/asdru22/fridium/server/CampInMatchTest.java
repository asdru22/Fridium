package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The mobs a room places close together are one camp, also in a room kept and built again.
 */
class CampInMatchTest {
    private static final int ANN = 1;
    /**
     * A camp of three far from the hero, and one orc further on.
     */
    private static final String[] ROOM = {
        "................................",
        "P..............O..O..........O..",
        "................O..............."};
    private final RecordingOutbox outbox = new RecordingOutbox(ANN);
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));

    /**
     * From the nearest to the hero to the furthest.
     */
    private static List<Entity> mobs(Match match) {
        var found = new ArrayList<Entity>();
        match.world().eachEntity(AggroComponent.class, (e, aggro) -> found.add(e));
        found.sort(Comparator.comparingDouble(e -> e.getComponent(TransformComponent.class).orElseThrow().pos.x));
        return found;
    }

    private static Entity target(Entity mob) {
        return mob.getComponent(AggroComponent.class).orElseThrow().target;
    }

    @Test
    void aHitWakesTheWholeCampAndTheRestSleepsOn() {
        var room = new Room(1);
        assertTrue(room.join(ANN, "ann-pc", "Ann").isEmpty());
        room.pick(ANN, HeroClass.ARCHER);
        assertTrue(room.start(ANN));
        var party = Party.fresh(room, null, new MemorySaveStore(), "game", 7, () -> 1000);
        party.bind(ANN);
        var id = RoomId.spine(1);
        var state = party.levelState(id);
        var first = new Match(Place.room(id, Level.parse(ROOM), party.route(1)), state, PartySize.SOLO, outbox,
            new SplittableRandom(1), party.record());
        first.enter(ANN, party.players().get(ANN));
        wakes(first, 3, party.players().get(ANN).hero);

        var dead = mobs(first).getFirst().getComponent(HealthComponent.class).orElseThrow();
        dead.hurt(dead.current());
        for (int i = 0; i < 2 * Network.TICK_RATE; i++) first.tick(Network.TICK);
        first.capture();
        first.leave(ANN);
        var again = new Match(Place.room(id, Level.parse(ROOM), party.route(1)), state, PartySize.SOLO, outbox,
            new SplittableRandom(1), party.record());
        again.enter(ANN, party.players().get(ANN));
        wakes(again, 2, party.players().get(ANN).hero);
    }

    private void wakes(Match match, int camp, Entity hero) {
        var mobs = mobs(match);
        assertEquals(camp + 1, mobs.size());
        for (var mob : mobs) assertNull(target(mob), "calm at first");
        hits.land(hero, mobs.getFirst(), new Hit(1, false, Hit.Kind.RANGED), new Vector2(1, 0), 0);
        for (var mob : mobs.subList(0, camp)) assertSame(hero, target(mob));
        assertNull(target(mobs.getLast()));
    }
}
