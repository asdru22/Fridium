package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.level.CampfireComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Campfire;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PropSenderTest {
    private static final int ONE = 1;
    private static final int TWO = 2;
    private final RecordingOutbox outbox = new RecordingOutbox(ONE, TWO);
    private final SnapshotSystem snapshots = new SnapshotSystem(outbox);
    private final World world = new World().addSystem(snapshots);

    private void ticks(int count) {
        for (int i = 0; i < count; i++) world.update(Network.TICK);
    }

    private Entity chest() {
        return Chest.spawn(world, LootTables.get(LootTables.CHEST_ID), 3, 2);
    }

    private Entity door() {
        return Door.spawn(world, RoomId.spine(1), DoorLook.WOODEN, true, 4, 2, FacingComponent.Direction.DOWN_LEFT);
    }

    private static int id(Entity e) {
        return e.getComponent(NetIdComponent.class).orElseThrow().id();
    }

    private List<Protocol.PropState> states(int connection) {
        return outbox.to(connection, Protocol.PropState.class);
    }

    @Test
    void aChestThatNothingHappensToIsSentOnceAndIsInNoSnapshot() {
        var chest = chest();
        ticks(Network.TICK_RATE);
        for (int connection : outbox.connections()) {
            assertEquals(1, outbox.to(connection).size(), "nothing but the chest");
            var sent = states(connection).getFirst();
            assertEquals(id(chest), sent.id);
            assertEquals(Props.CHEST.id(), sent.prop);
            assertEquals(3, sent.f);
            assertEquals(2, sent.g);
            assertNull(sent.waiting);
            assertTrue(sent.standing);
        }
        for (var snapshot : outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class))
            assertEquals(0, snapshot.entities.length);
    }

    @Test
    void aDoorIsSentAgainOnceForEachThingThatChanges() {
        var door = door();
        ticks(5);
        assertEquals(1, states(ONE).size());
        assertEquals(FacingComponent.Direction.DOWN_LEFT.ordinal(), states(ONE).getFirst().facing);
        assertEquals(DoorLook.WOODEN.name(), states(ONE).getFirst().names);
        assertArrayEquals(new String[0], states(ONE).getFirst().waiting);

        var component = door.getComponent(DoorComponent.class).orElseThrow();
        component.shut = true;
        ticks(5);
        assertEquals(2, states(ONE).size());
        assertTrue(states(ONE).getLast().shut);
        assertEquals(6, states(ONE).getLast().tick, "the tick it locked on");
        assertFalse(states(ONE).getLast().standing);

        component.waiting = List.of("Bob");
        ticks(5);
        component.waiting = List.of("Bob");
        ticks(5);
        assertEquals(3, states(ONE).size(), "the same names are no change");
        assertArrayEquals(new String[]{"Bob"}, states(ONE).getLast().waiting);
    }

    @Test
    void aPropPutDownElsewhereIsSentAgain() {
        var chest = chest();
        ticks(3);
        chest.getComponent(TransformComponent.class).orElseThrow().pos.z = 2;
        ticks(3);
        assertEquals(2, states(ONE).size());
        assertEquals(2, states(ONE).getLast().h);
    }

    @Test
    void aChestOnePlayerOpenedGoesForThatPlayerAlone() {
        var chest = chest();
        ticks(3);
        outbox.clear();
        chest.getComponent(ChestComponent.class).orElseThrow().openedBy.add(ONE);
        ticks(5);
        var gone = outbox.to(ONE, Protocol.PropGone.class);
        assertEquals(1, gone.size());
        assertEquals(id(chest), gone.getFirst().id);
        assertEquals(4, gone.getFirst().tick);
        assertTrue(outbox.to(TWO).isEmpty());
        assertEquals(1, outbox.props(TWO, Props.CHEST).size());
    }

    @Test
    void whatIsNoLongerInTheWorldGoesForEveryone() {
        var chest = chest();
        ticks(3);
        world.despawn(chest);
        ticks(3);
        for (int connection : outbox.connections())
            assertEquals(1, outbox.to(connection, Protocol.PropGone.class).size());
    }

    @Test
    void aFireTurnsToAshesForWhoUsedItAndOnlyTheFireHasACircle() {
        var fire = Campfire.spawn(world, Set.of(), PlayerIds.byConnection(), 1, 1).getFirst();
        ticks(3);
        assertEquals(1, states(ONE).size());
        assertEquals(Props.CAMPFIRE.reach().radius(), states(ONE).getFirst().radius);
        assertEquals(AreaLook.WARMTH.fill(), states(ONE).getFirst().areaFill);
        fire.getComponent(CampfireComponent.class).orElseThrow().usedBy.add(Integer.toString(ONE));
        ticks(3);
        var ashes = outbox.props(ONE, Props.CAMPFIRE);
        assertEquals(List.of(Props.ASHES), ashes.stream().map(s -> s.names).toList());
        assertEquals(0, ashes.getFirst().radius);
        assertNull(outbox.props(TWO, Props.CAMPFIRE).getFirst().names);
    }

    @Test
    void whoComesBackIsToldOfEveryPropAgainAsStandingThere() {
        chest();
        ticks(3);
        door();
        ticks(3);
        assertEquals(List.of(true, false), states(ONE).stream().map(s -> s.standing).toList());
        outbox.clear();
        snapshots.entered(ONE);
        ticks(3);
        assertEquals(List.of(true, true), states(ONE).stream().map(s -> s.standing).toList());
        assertTrue(outbox.to(TWO).isEmpty());
    }

    /**
     * Its health drains all the time.
     */
    @Test
    void aTotemStaysInTheSnapshots() {
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(1, 1, 1))
            .addComponent(NetKindComponent.class, NetKindComponent.of(Props.TOTEM, "healing"));
        ticks(1);
        assertTrue(states(ONE).isEmpty());
        var snapshot = outbox.to(RecordingOutbox.ALL, Protocol.Snapshot.class).getFirst();
        assertEquals(List.of(Props.TOTEM.id()), Arrays.stream(snapshot.entities).map(s -> s.look).toList());
    }
}
