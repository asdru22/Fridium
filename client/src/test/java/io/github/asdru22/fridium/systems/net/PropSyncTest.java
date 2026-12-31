package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PropSyncTest {
    private static final int ID = 7;
    private final World world = new World();
    private final PropSync props = new PropSync((world, s) -> world.spawn()
        .addComponent(TransformComponent.class, new TransformComponent(s.f, s.g, s.h))
        .addComponent(ReplicaComponent.class, new ReplicaComponent(s.id, NetKind.PROP, s.prop, 0))
        .addComponent(DoorStateComponent.class, new DoorStateComponent()));

    private static Protocol.PropState state(PropDef prop, int tick, boolean standing) {
        var s = new Protocol.PropState();
        s.id = ID;
        s.prop = prop.id();
        s.tick = tick;
        s.standing = standing;
        s.waiting = new String[0];
        return s;
    }

    private static Protocol.PropGone gone(int tick) {
        var m = new Protocol.PropGone();
        m.id = ID;
        m.tick = tick;
        return m;
    }

    private List<Entity> drawn() {
        var drawn = new ArrayList<Entity>();
        world.eachEntity(ReplicaComponent.class, (e, r) -> drawn.add(e));
        return drawn;
    }

    private int sounds() {
        var sounds = new ArrayList<SoundComponent>();
        world.each(SoundComponent.class, sounds::add);
        return sounds.size();
    }

    @Test
    void whatStoodThereIsDrawnAtOnceInSilence() {
        props.received(world, state(Props.KEG, 40, true));
        assertEquals(1, drawn().size());
        props.show(world, 37);
        props.show(world, 41);
        assertEquals(1, drawn().size());
        assertEquals(0, sounds());
    }

    @Test
    void whatComesIsDrawnAndHeardOnceAtItsTick() {
        props.received(world, state(Props.KEG, 40, false));
        props.show(world, 39.9f);
        assertTrue(drawn().isEmpty());
        props.show(world, 40);
        assertEquals(1, drawn().size());
        assertEquals(1, sounds());
        props.received(world, state(Props.KEG, 41, false));
        props.show(world, 41);
        assertEquals(1, drawn().size());
        assertEquals(1, sounds(), "a change is no arrival");
    }

    @Test
    void whatGoesIsHeardOnceWhenItsTickIsDrawn() {
        props.received(world, state(Props.CHEST, 1, true));
        props.received(world, gone(50));
        props.show(world, 49);
        assertEquals(1, drawn().size());
        assertEquals(0, sounds());
        props.show(world, 50);
        world.removeDespawned();
        assertTrue(drawn().isEmpty());
        assertEquals(1, sounds());
        props.received(world, gone(51));
        props.show(world, 51);
        assertEquals(1, sounds(), "gone already");
    }

    @Test
    void aChangeReachesTheSameReplicaAtItsTick() {
        props.received(world, state(Props.DOOR, 1, true));
        var replica = drawn().getFirst();
        var door = replica.getComponent(DoorStateComponent.class).orElseThrow();
        var changed = state(Props.DOOR, 20, false);
        changed.shut = true;
        changed.waiting = new String[]{"Bob"};
        changed.h = 3;
        changed.radius = 2;
        props.received(world, changed);
        props.show(world, 19);
        assertFalse(door.locked());
        props.show(world, 20);
        assertEquals(List.of(replica), drawn());
        assertTrue(door.shut);
        assertEquals(List.of("Bob"), door.waiting);
        assertEquals(3, replica.getComponent(TransformComponent.class).orElseThrow().pos.z);
        assertEquals(2, replica.getComponent(AreaIndicatorComponent.class).orElseThrow().area.radius);

        props.received(world, state(Props.DOOR, 21, false));
        props.show(world, 21);
        assertFalse(door.locked());
        assertFalse(replica.hasComponent(AreaIndicatorComponent.class));
    }
}
