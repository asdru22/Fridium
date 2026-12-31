package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.ImpactComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.sync.StateFields;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * Server side: tells clients what happened this tick. Gives a {@link NetIdComponent} to every new entity with a
 * {@link NetKindComponent}, sends each hit in a {@link HitsTakenComponent} and heal in a {@link HealsTakenComponent} to every
 * client, telling each whether its player has a part in it, and each combo result to its player, and every {@link Network#SNAPSHOT_EVERY} ticks sends a {@link Protocol.Snapshot} of all networked entities,
 * each client only those its {@link VisibilityComponent} lets it see. Props that seldom change are in no snapshot:
 * {@link PropSender} tells of them, just before.
 * Add it last, so snapshots show the finished tick.
 */
public final class SnapshotSystem implements GameSystem {
    private final Outbox outbox;
    /**
     * The networked entities of this tick's snapshot, each with who may see it.
     */
    private final List<Sent> sent = new ArrayList<>();
    private final PropSender props;
    private int tick;
    private int nextId = 1;

    public SnapshotSystem(Outbox outbox) {
        this.outbox = outbox;
        props = new PropSender(outbox);
    }

    private static Protocol.EntityState state(Entity e, NetIdComponent id, NetKindComponent kind, TransformComponent t) {
        var s = new Protocol.EntityState();
        s.id = id.id();
        s.kind = kind.kind();
        s.look = kind.look();
        s.names = kind.names();
        s.scale = kind.scale();
        s.f = t.pos.x;
        s.g = t.pos.y;
        s.h = t.pos.z;
        e.getComponent(VelocityComponent.class).ifPresent(v -> {
            s.vf = v.v.x;
            s.vg = v.v.y;
            s.vh = v.v.z;
        });
        e.getComponent(FacingComponent.class).ifPresent(f -> s.facing = (byte) f.direction.ordinal());
        e.getComponent(TeamComponent.class).ifPresent(team -> s.team = team.team());
        s.dying = e.hasComponent(DyingComponent.class);
        e.getComponent(DashComponent.class).ifPresent(d -> {
            s.dashLeft = d.timeLeft(Network.TICK);
            s.dashDust = d.dust;
            // Not what a block left of it: the dash pushes on, and goes over the block once it is high enough.
            if (s.dashLeft > 0) {
                s.vf = d.dir.x * d.speed;
                s.vg = d.dir.y * d.speed;
            }
        });
        e.getComponent(PlayerInputComponent.class).ifPresent(in -> s.inputSeq = in.seq);
        e.getComponent(AnimatorComponent.class).ifPresent(a -> s.attackSeq = a.seq());
        for (var field : StateFields.ALL) field.write(e, s);
        return s;
    }

    /**
     * Names {@code e} for the network and returns its id. Gives the entity a {@link NetIdComponent}.
     */
    public int assignId(Entity e) {
        int id = nextId++;
        e.addComponent(NetIdComponent.class, new NetIdComponent(id));
        return id;
    }

    /**
     * The client of {@code connection} was just sent the level, with nothing standing in it: the next update tells it of
     * every prop again.
     */
    public void entered(int connection) {
        props.forget(connection);
    }

    /**
     * The tick being run, as this system stamps it on what it sends when it runs, last in the tick. For messages other
     * systems send during the tick, so clients show them at the same moment as the snapshot.
     */
    public int tick() {
        return tick + 1;
    }

    @Override
    public void update(World world, float delta) {
        tick++;
        world.eachEntity(NetKindComponent.class, (e, k) -> {
            if (!e.hasComponent(NetIdComponent.class)) assignId(e);
        });
        // First, so that over TCP a client has the props before it draws its first snapshot.
        props.send(world, tick);
        sendEvents(world);
        // From the first tick on, so a new level shows at once.
        if ((tick - 1) % Network.SNAPSHOT_EVERY == 0) sendSnapshot(world);
    }

    /**
     * Sends this tick's hits, heals and impacts to everyone and each combo result to its player, then forgets them.
     */
    private void sendEvents(World world) {
        world.eachEntity(HitsTakenComponent.class, NetIdComponent.class, (e, taken, id) -> {
            var owner = Credit.ownerOf(e);
            for (var t : taken.hits) {
                for (int connection : outbox.connections())
                    outbox.toOne(connection, hitEvent(id.id(), t.hit(), is(owner, connection) || is(t.dealer(), connection)));
            }
            taken.hits.clear();
        });

        world.eachEntity(HealsTakenComponent.class, NetIdComponent.class, (e, taken, id) -> {
            if (taken.amount == 0) return;
            var owner = Credit.ownerOf(e);
            for (int connection : outbox.connections()) {
                var event = new Protocol.HealEvent();
                event.tick = tick;
                event.targetId = id.id();
                event.amount = (float) (is(owner, connection) ? taken.amount : taken.healedBy(connection));
                outbox.toOne(connection, event);
            }
            taken.clear();
        });

        world.eachEntity(ImpactComponent.class, (e, impact) -> {
            var event = new Protocol.Impact();
            event.tick = tick;
            event.look = impact.style().name();
            event.f = impact.pos().x;
            event.g = impact.pos().y;
            event.h = impact.pos().z;
            event.df = impact.dir().x;
            event.dg = impact.dir().y;
            outbox.toAll(event);
            world.despawn(e);
        });

        world.each(PlayerInputComponent.class, ClientConnectionComponent.class, (in, connection) -> {
            for (var result : in.results) outbox.toOne(connection.connectionId(), result);
            in.results.clear();
        });
    }

    private Protocol.HitEvent hitEvent(int targetId, Hit hit, boolean yours) {
        var event = new Protocol.HitEvent();
        event.tick = tick;
        event.targetId = targetId;
        event.amount = (float) hit.amount();
        event.crit = hit.crit();
        event.kind = hit.hitKind();
        event.result = hit.result();
        event.yours = yours;
        return event;
    }

    private static boolean is(OptionalInt player, int connection) {
        return player.isPresent() && player.getAsInt() == connection;
    }

    /**
     * Sends the state of every networked entity {@link PropSender} does not tell of, each client only those it may see.
     */
    private void sendSnapshot(World world) {
        world.eachEntity(NetIdComponent.class, NetKindComponent.class, (e, id, kind) -> {
            if (kind.settled()) return;
            e.getComponent(TransformComponent.class).ifPresent(t -> sent.add(new Sent(state(e, id, kind, t),
                e.getComponent(VisibilityComponent.class).map(VisibilityComponent::visibleTo).orElse(null))));
        });
        if (sent.stream().allMatch(Sent::isPublic)) {
            outbox.toAll(snapshot(s -> true));
        } else {
            // Loot rolled for one player is never sent to the others, so their clients cannot show or learn of it.
            for (int connectionId : outbox.connections()) {
                outbox.toOne(connectionId, snapshot(s -> s.visibleTo(connectionId)));
            }
        }
        sent.clear();
    }

    private Protocol.Snapshot snapshot(Predicate<Sent> include) {
        var snapshot = new Protocol.Snapshot();
        snapshot.tick = tick;
        snapshot.entities = sent.stream().filter(include).map(Sent::state).toArray(Protocol.EntityState[]::new);
        return snapshot;
    }

    /**
     * One entity's state in this tick's snapshot, and who may see it: the clients {@code filter} accepts, or everyone
     * when it is null ({@link VisibilityComponent}).
     */
    private record Sent(Protocol.EntityState state, IntPredicate filter) {
        boolean isPublic() {
            return filter == null;
        }

        boolean visibleTo(int connectionId) {
            return filter == null || filter.test(connectionId);
        }
    }
}
