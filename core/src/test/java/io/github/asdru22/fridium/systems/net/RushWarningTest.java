package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.level.LevelChanger;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.combat.RushSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * How long a player of a friend's game sees a rush's line before it runs on the server, where heroes are hit.
 */
class RushWarningTest {
    @Test
    void theLineIsDrawnAFullSecondBeforeTheMobRuns() {
        // Wherever between two snapshots it starts.
        for (int offset = 0; offset < Network.SNAPSHOT_EVERY; offset++) {
            assertTrue(seenFor(offset, false) >= Network.TICK_RATE, "after " + offset + " ticks");
        }
    }

    @Test
    void alsoWhenTheFirstSnapshotWithTheLineIsLost() {
        assertTrue(seenFor(0, true) >= Network.TICK_RATE);
    }

    /**
     * Ticks the line is drawn before the mob first moves on the server.
     */
    private static int seenFor(int offset, boolean lose) {
        var level = Level.parse("P...........");
        var hits = new HitResolver(new SplittableRandom(1));
        var outbox = new RecordingOutbox(1);
        var nav = NavGrid.of(level);
        var world = new World()
            .addSystem(new ChaseSystem(nav))
            .addSystem(new RushSystem(new SplittableRandom(1), level, hits,
                new LevelChanger(level, nav, change -> {
                })))
            .addSystem(new PhysicsSystem(level))
            .addSystem(new SnapshotSystem(outbox));
        var brute = EnemySpawner.spawn(world, Enemies.ORC_BRUTE, 1, 0, MobGrowth.NONE, LootTiers.FIRST, true);
        var timeline = new SnapshotTimeline(Network.REMOTE_DELAY);
        int seen = -1;
        boolean lost = !lose;
        for (int tick = 0; tick < 300; tick++) {
            if (tick == 20 + offset) hero(world);
            world.update(Network.TICK);
            if (pos(brute) > 1) return tick - seen;
            for (var s : outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class)) {
                if (!lost && rushing(s)) lost = true;
                else timeline.add(s);
            }
            outbox.clear();
            timeline.advance(Network.TICK);
            if (seen < 0 && rushing(timeline.to())) seen = tick;
        }
        throw new AssertionError("never ran");
    }

    private static boolean rushing(Protocol.Snapshot s) {
        for (var e : s.entities) if (e.rushWidth > 0) return true;
        return false;
    }

    private static void hero(World world) {
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(5, 0, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private static float pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos.x;
    }
}
