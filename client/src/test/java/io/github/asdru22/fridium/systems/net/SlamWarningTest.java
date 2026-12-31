package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.GroundSlam;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.combat.SlamSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * How long before a slam lands a client that draws mobs late shows its area.
 */
class SlamWarningTest {
    private static final float WARNING = 1;

    @Test
    void theAreaIsDrawnAsLongAsTheSlamSaysAlsoWithALostSnapshot() {
        for (int offset = 0; offset < Network.SNAPSHOT_EVERY; offset++)
            for (boolean lose : new boolean[]{false, true})
                assertTrue(seenFor(offset, lose) >= WARNING * Network.TICK_RATE, "after " + offset + " ticks, " + lose);
    }

    /**
     * Ticks the area is drawn before the slam hurts someone on the server.
     */
    private static int seenFor(int offset, boolean lose) {
        var level = Level.parse("P......");
        var outbox = new RecordingOutbox(1);
        var world = new World()
            .addSystem(new ChaseSystem(new NavGrids(level)))
            .addSystem(new SlamSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))))
            .addSystem(new SnapshotSystem(outbox));
        var mob = EnemySpawner.spawn(world, Enemies.ORC, 1, 0);
        new GroundSlam(new Slam(3, HitArea.blow(new Sphere(4.5f)), WARNING, 1, 0, 0)).give(mob);
        var slam = mob.getComponent(SlamComponent.class).orElseThrow();
        var health = new HealthComponent(100);
        var timeline = new SnapshotTimeline(Network.REMOTE_DELAY);
        int seen = -1;
        boolean lost = !lose;
        for (int tick = 0; tick < 300; tick++) {
            if (tick == 20 + offset) world.spawn()
                .addComponent(TransformComponent.class, new TransformComponent(3, 0, Level.FLOOR_H))
                .addComponent(HealthComponent.class, health)
                .addComponent(PlayerComponent.class, new PlayerComponent())
                .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
            world.update(Network.TICK);
            if (health.current() < health.max()) return tick - seen;
            for (var s : outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class)) {
                if (!lost && slamming(s)) lost = true;
                else timeline.add(s);
            }
            outbox.clear();
            timeline.advance(Network.TICK);
            if (seen < 0 && slamming(timeline.to())) seen = tick;
        }
        throw new AssertionError("never landed, " + slam.windupLeft);
    }

    private static boolean slamming(Protocol.Snapshot s) {
        for (var e : s.entities) if (e.slamRadius > 0) return true;
        return false;
    }
}
