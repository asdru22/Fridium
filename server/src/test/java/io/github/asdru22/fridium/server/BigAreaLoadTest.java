package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.rtc.WireSize;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.route.RoomRequest;
import io.github.asdru22.fridium.server.route.Route;
import io.github.asdru22.fridium.server.start.HeroStart;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the biggest areas cost: bytes over the line and time on the server's tick thread. Prints what it measures.
 */
class BigAreaLoadTest {
    private static final int MOBS = 50, FULL_SIZE = 10;
    /**
     * Areas built for each depth measured; raise it for better numbers.
     */
    private static final int BUILDS = 20;
    private static final RoomCatalog CATALOG = RoomCatalog.ofRun(Map.of());

    /**
     * A match for two in a full-size area of {@code seed}, with {@link #MOBS} mobs, all of them after a hero.
     */
    private static Match crowded(RecordingOutbox outbox, long seed) {
        var route = Route.of(seed, Depths.areaFrom(seed, FULL_SIZE));
        var level = CATALOG.build(RoomRequest.of(route.spine(), route, seed), null).level();
        var players = new IntMap<Player>();
        var record = new GameRecord();
        var match = new Match(Place.room(route.spine(), level, route), new LevelState(seed), new PartySize(2), outbox,
            new SplittableRandom(seed), record);
        for (int connection : outbox.connections()) {
            var kind = HeroClass.values()[connection];
            players.put(connection, new Player("pc" + connection, "p" + connection, HeroSheet.of(HeroStart.basic(kind))));
            record.join(connection, "pc" + connection, "p" + connection, kind, 0);
            match.arrive(connection, players.get(connection), RoomId.spine(route.depth() - 1));
        }
        var markers = level.markers(MarkerKind.MOB);
        for (int i = markers.size(); i < MOBS; i++) {
            var beside = markers.get(i % markers.size());
            EnemySpawner.spawn(match.world(), Enemies.ORC, beside.f(), beside.g());
        }
        int[] turn = {1};
        match.world().each(AggroComponent.class, aggro -> {
            aggro.target = players.get(turn[0] = 3 - turn[0]).hero;
            aggro.left = Float.MAX_VALUE;
        });
        return match;
    }

    private static void play(Match match, int tick) {
        for (int connection : match.connections()) {
            var input = new Protocol.Input();
            input.seq = tick;
            input.moveF = tick / 30 % 2 == 0 ? 1 : -1;
            input.attacks = tick % 20 == 0 ? 1 : 0;
            Asks.input(match, connection, input);
        }
        // Nobody dies, so the fight stays as big.
        match.world().each(HealthComponent.class, health -> health.set(health.max()));
        match.tick(Network.TICK);
    }

    @Test
    void aSnapshotOfFiftyMobsFitsInOnePart() {
        for (long seed = 0; seed < 4; seed++) {
            var outbox = new RecordingOutbox(1, 2);
            var match = crowded(outbox, seed);
            int biggest = 0, ticks = 900;
            long total = 0, snapshots = 0;
            var nanos = new long[ticks];
            for (int tick = 0; tick < ticks; tick++) {
                outbox.clear();
                long start = System.nanoTime();
                play(match, tick);
                nanos[tick] = System.nanoTime() - start;
                for (var snapshot : outbox.to(1, Protocol.Snapshot.class)) {
                    int size = WireSize.of(snapshot);
                    biggest = Math.max(biggest, size);
                    total += size;
                    snapshots++;
                    assertTrue(snapshot.entities.length >= MOBS, "entities " + snapshot.entities.length);
                }
            }
            var late = Arrays.copyOfRange(nanos, 300, ticks);
            Arrays.sort(late);
            System.out.printf("seed %d: snapshot %d bytes on average, %d at most, %d KB/s a client; tick %.2f ms median, "
                    + "%.2f ms 99%%, %.2f ms worst%n", seed, total / snapshots, biggest,
                total / snapshots * Network.TICK_RATE / Network.SNAPSHOT_EVERY / 1024, late[late.length / 2] / 1e6,
                late[late.length * 99 / 100] / 1e6, late[late.length - 1] / 1e6);
            assertTrue(biggest < WireSize.PART, "snapshot of " + biggest);
        }
    }

    /**
     * Measures what crossing the door costs the tick it happens in.
     */
    @Test
    void aLevelFitsInOneMessage() {
        for (int depth : new int[]{1, FULL_SIZE}) {
            double worst = 0, sum = 0, worstMatch = 0, sumMatch = 0;
            String of = "";
            int data = 0;
            for (long seed = 0; seed < BUILDS; seed++) {
                var route = Route.of(seed, Depths.areaFrom(seed, depth));
                var request = RoomRequest.of(route.spine(), route, seed);
                long start = System.nanoTime();
                var level = CATALOG.build(request, null).level();
                double ms = (System.nanoTime() - start) / 1e6;
                sum += ms;
                if (ms > worst) of = request.zone().terrain().id() + " of seed " + seed;
                worst = Math.max(worst, ms);
                start = System.nanoTime();
                new Match(Place.room(route.spine(), level, route), new LevelState(seed), new PartySize(2),
                    new RecordingOutbox(1, 2), new SplittableRandom(seed), new GameRecord());
                data = Math.max(data, LevelFormat.writeCompact(level).length());
                ms = (System.nanoTime() - start) / 1e6;
                sumMatch += ms;
                worstMatch = Math.max(worstMatch, ms);
            }
            System.out.printf("depth %d: build %.1f ms on average, %.1f worst (%s); match and JSON %.1f, %.1f; level %d KB%n",
                depth, sum / BUILDS, worst, of, sumMatch / BUILDS, worstMatch, data / 1024);
            assertTrue(data < Network.OBJECT_BUFFER / 2, "level of " + data);
        }
    }
}
