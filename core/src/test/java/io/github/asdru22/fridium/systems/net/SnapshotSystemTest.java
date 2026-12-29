package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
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
        mine.addComponent(VisibilityComponent.class, new VisibilityComponent(id -> id == ONE));
        world.update(0);

        assertTrue(outbox.to(RecordingOutbox.ALL).isEmpty());
        assertEquals(Set.of(id(shared), id(mine)), ids(outbox.to(ONE, Protocol.Snapshot.class).getFirst()));
        assertEquals(Set.of(id(shared)), ids(outbox.to(TWO, Protocol.Snapshot.class).getFirst()));
    }

    @Test
    void aHitIsSentToEveryoneOnce() {
        var taken = new HitsTakenComponent();
        taken.add(null, new Hit(7, true, Hit.Kind.MELEE));
        var e = networked().addComponent(HitsTakenComponent.class, taken);
        world.update(0);
        world.update(0);

        for (int connection : outbox.connections()) {
            var events = outbox.to(connection, Protocol.HitEvent.class);
            assertEquals(1, events.size());
            assertEquals(id(e), events.getFirst().targetId);
            assertEquals(7, events.getFirst().amount);
            assertTrue(events.getFirst().crit);
            assertEquals(Hit.Result.LANDED, events.getFirst().result);
            assertFalse(events.getFirst().yours, "nobody's hit on nobody's entity");
        }
    }

    private Entity hero(int connection) {
        return networked().addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
    }

    private boolean hitIsOf(int connection) {
        return outbox.to(connection, Protocol.HitEvent.class).getFirst().yours;
    }

    private float healShownTo(int connection) {
        return outbox.to(connection, Protocol.HealEvent.class).getFirst().amount;
    }

    @Test
    void aHitIsOnlyItsDealersToSee() {
        var taken = new HitsTakenComponent();
        taken.add(hero(ONE), new Hit(7, false, Hit.Kind.MELEE));
        networked().addComponent(HitsTakenComponent.class, taken);
        world.update(0);

        assertTrue(hitIsOf(ONE));
        assertFalse(hitIsOf(TWO));
    }

    @Test
    void aHitOnAHeroIsOnlyItsPlayersToSee() {
        var taken = new HitsTakenComponent();
        taken.add(networked(), new Hit(7, false, Hit.Kind.MELEE));
        hero(TWO).addComponent(HitsTakenComponent.class, taken);
        world.update(0);

        assertFalse(hitIsOf(ONE));
        assertTrue(hitIsOf(TWO));
    }

    @Test
    void theHealedSeesAllOfAHealAndTheHealerItsPart() {
        var taken = new HealsTakenComponent();
        hero(TWO).addComponent(HealsTakenComponent.class, taken);
        taken.add(hero(ONE), 5);
        taken.add(null, 3);
        world.update(0);

        assertEquals(5, healShownTo(ONE));
        assertEquals(8, healShownTo(TWO));
    }

    @Test
    void aHealBetweenOthersShowsNoNumber() {
        var taken = new HealsTakenComponent();
        var healed = hero(TWO).addComponent(HealsTakenComponent.class, taken);
        taken.add(healed, 5);
        world.update(0);

        assertEquals(0, healShownTo(ONE));
        assertEquals(5, healShownTo(TWO));
    }

    @Test
    void aBlockedHitIsSentAsOne() {
        var taken = new HitsTakenComponent();
        taken.add(null, new Hit(7, true, Hit.Kind.MELEE).block());
        networked().addComponent(HitsTakenComponent.class, taken);
        world.update(0);

        var event = outbox.to(ONE, Protocol.HitEvent.class).getFirst();
        assertEquals(Hit.Result.BLOCKED, event.result);
        assertEquals(0, event.amount);
    }

    @Test
    void aCastResultReachesOnlyTheCaster() {
        var input = new PlayerInputComponent();
        input.results.add(new Protocol.CastResult());
        networked()
            .addComponent(PlayerInputComponent.class, input)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(TWO));
        world.update(0);

        assertEquals(1, outbox.to(TWO, Protocol.CastResult.class).size());
        assertTrue(outbox.to(ONE, Protocol.CastResult.class).isEmpty());
        assertTrue(outbox.to(RecordingOutbox.ALL, Protocol.CastResult.class).isEmpty());
    }

    @Test
    void snapshotsComeEveryFewTicksEachStampedWithItsOwn() {
        networked();
        for (int i = 0; i <= Network.SNAPSHOT_EVERY; i++) world.update(0);
        var sent = outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class);
        assertEquals(2, sent.size());
        assertEquals(sent.get(0).tick + Network.SNAPSHOT_EVERY, sent.get(1).tick);
    }
}
