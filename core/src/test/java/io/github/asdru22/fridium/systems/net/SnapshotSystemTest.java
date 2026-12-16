package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotSystemTest {
    private static final int ONE = 1;
    private static final int TWO = 2;
    private final RecordingOutbox outbox = new RecordingOutbox(ONE, TWO);
    private final World world = new World().addSystem(new SnapshotSystem(outbox));

    private Entity networked() {
        var e = world.spawn();
        e.addComponent(TransformComponent.class, new TransformComponent(1, 1, 0));
        e.addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ACTOR, "look"));
        return e;
    }

    private static int id(Entity e) {
        return e.getComponent(NetIdComponent.class).orElseThrow().id();
    }

    private static Set<Integer> ids(Protocol.Snapshot snapshot) {
        return Arrays.stream(snapshot.entities).map(s -> s.id).collect(Collectors.toSet());
    }

    @Test
    void everyoneGetsOneSnapshotWhileEverythingIsPublic() {
        networked();
        world.update(0);
        assertEquals(1, outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class).size());
        assertTrue(outbox.to(ONE).isEmpty());
        assertTrue(outbox.to(TWO).isEmpty());
    }

    @Test
    void anEntityForOnePlayerReachesOnlyThatPlayer() {
        var shared = networked();
        var mine = networked();
        mine.addComponent(VisibilityComponent.class, VisibilityComponent.only(ONE));
        world.update(0);

        assertTrue(outbox.to(RecordingOutbox.ALL).isEmpty());
        assertEquals(Set.of(id(shared), id(mine)), ids(outbox.to(ONE, Protocol.Snapshot.class).getFirst()));
        assertEquals(Set.of(id(shared)), ids(outbox.to(TWO, Protocol.Snapshot.class).getFirst()));
    }

    @Test
    void eachSnapshotIsStampedWithItsOwnTick() {
        networked();
        world.update(0);
        world.update(0);
        var sent = outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class);
        assertEquals(2, sent.size());
        assertEquals(sent.get(0).tick + 1, sent.get(1).tick);
    }
}
