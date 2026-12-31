package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Server side: tells each client of the props it may see ({@link VisibilityComponent}) that are in no snapshot
 * ({@link NetKindComponent#settled}): once, and again only when something about one changed. Remembers what each client
 * was told last, so nothing that changes a prop has to say so. {@link SnapshotSystem} runs it, as it shares its ids and
 * ticks.
 */
final class PropSender {
    private final Outbox outbox;
    /**
     * What each client was told last, by connection id and then network id. None for a client that has nothing yet.
     */
    private final Map<Integer, Map<Integer, Told>> told = new HashMap<>();

    PropSender(Outbox outbox) {
        this.outbox = outbox;
    }

    /**
     * The client of {@code connection} has no props any more, as it starts on a new level.
     */
    void forget(int connection) {
        told.remove(connection);
    }

    /**
     * Sends each client what is new to it, stamped with {@code tick}. Every prop must have its {@link NetIdComponent}.
     */
    void send(World world, int tick) {
        var props = new ArrayList<Prop>();
        world.eachEntity(NetIdComponent.class, NetKindComponent.class, (e, id, kind) -> {
            if (!kind.settled()) return;
            e.getComponent(TransformComponent.class).ifPresent(t -> props.add(new Prop(id.id(), Told.of(e, kind, t),
                e.getComponent(VisibilityComponent.class).map(VisibilityComponent::visibleTo).orElse(c -> true))));
        });
        var connections = IntStream.of(outbox.connections()).boxed().collect(Collectors.toSet());
        told.keySet().retainAll(connections);
        for (int connection : connections) send(connection, props, tick);
    }

    private void send(int connection, List<Prop> props, int tick) {
        boolean first = !told.containsKey(connection);
        var before = told.getOrDefault(connection, Map.of());
        var now = new HashMap<Integer, Told>();
        for (var prop : props) {
            if (!prop.visibleTo.test(connection)) continue;
            now.put(prop.id, prop.state);
            if (!prop.state.equals(before.get(prop.id)))
                outbox.toOne(connection, prop.state.message(prop.id, tick, first));
        }
        for (int id : gone(before, now)) {
            var message = new Protocol.PropGone();
            message.tick = tick;
            message.id = id;
            outbox.toOne(connection, message);
        }
        told.put(connection, now);
    }

    private static Set<Integer> gone(Map<Integer, Told> before, Map<Integer, Told> now) {
        return before.keySet().stream().filter(id -> !now.containsKey(id)).collect(Collectors.toSet());
    }

    /**
     * A prop as it is this tick, and which clients may see it.
     */
    private record Prop(int id, Told state, IntPredicate visibleTo) {
    }

    /**
     * All a client is told of a prop ({@link Protocol.PropState}), to compare with what it was told before.
     *
     * @param waiting who a door waits for; null for anything else
     * @param area    the circle around it; null without one
     */
    private record Told(String prop, String names, float f, float g, float h, byte facing, List<String> waiting,
                        boolean shut, AreaComponent area) {
        static Told of(Entity e, NetKindComponent kind, TransformComponent t) {
            var door = e.getComponent(DoorComponent.class);
            return new Told(kind.look(), kind.names(), t.pos.x, t.pos.y, t.pos.z,
                e.getComponent(FacingComponent.class).map(f -> (byte) f.direction.ordinal()).orElse((byte) 0),
                door.map(d -> d.waiting).orElse(null), door.map(d -> d.shut).orElse(false),
                e.getComponent(AreaComponent.class).orElse(null));
        }

        Protocol.PropState message(int id, int tick, boolean standing) {
            var m = new Protocol.PropState();
            m.tick = tick;
            m.standing = standing;
            m.id = id;
            m.prop = prop;
            m.names = names;
            m.f = f;
            m.g = g;
            m.h = h;
            m.facing = facing;
            if (waiting != null) m.waiting = waiting.toArray(String[]::new);
            m.shut = shut;
            if (area != null) {
                m.radius = area.radius();
                m.areaOutline = area.look().outline();
                m.areaFill = area.look().fill();
                m.areaPulse = area.look().pulse();
            }
            return m;
        }
    }
}
