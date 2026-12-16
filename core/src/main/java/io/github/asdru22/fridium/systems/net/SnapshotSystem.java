package io.github.asdru22.fridium.systems.net;

import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.ImpactComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.stats.Stat;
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
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * Server side: tells clients what happened this tick. Gives a {@link NetIdComponent} to every new entity with a
 * {@link NetKindComponent}, sends each hit in a {@link HitsTakenComponent} and heal in a {@link HealsTakenComponent} to every
 * client and each combo result to its player, and every {@link Network#SNAPSHOT_EVERY} ticks sends a {@link Protocol.Snapshot} of all networked entities,
 * each client only those its {@link VisibilityComponent} lets it see.
 * Add it last, so snapshots show the finished tick.
 */
public final class SnapshotSystem implements GameSystem {
    private final Server server;
    /**
     * The networked entities of this tick's snapshot, each with who may see it.
     */
    private final List<Sent> sent = new ArrayList<>();
    private int tick;
    private int nextId = 1;

    public SnapshotSystem(Server server) {
        this.server = server;
    }

    private static Protocol.EntityState state(Entity e, NetIdComponent id, NetKindComponent kind, TransformComponent t) {
        var s = new Protocol.EntityState();
        s.id = id.id();
        s.kind = kind.kind();
        s.look = kind.look();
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
        e.getComponent(HealthComponent.class).ifPresent(h -> {
            s.health = (float) h.current();
            s.maxHealth = (float) h.max();
        });
        e.getComponent(io.github.asdru22.fridium.components.combat.LevelComponent.class).ifPresent(l -> s.level = l.level);
        e.getComponent(ManaComponent.class).ifPresent(m -> {
            s.mana = (float) m.current();
            s.maxMana = (float) m.max();
        });
        e.getComponent(TeamComponent.class).ifPresent(team -> s.team = team.team());
        s.dying = e.hasComponent(DyingComponent.class);
        e.getComponent(DashComponent.class).ifPresent(d -> {
            s.dashing = true;
            s.dashDust = d.dust;
        });
        e.getComponent(PlayerInputComponent.class).ifPresent(in -> s.inputSeq = in.seq);
        e.getComponent(AnimatorComponent.class).ifPresent(a -> s.attackSeq = a.seq());
        e.getComponent(ArrowRainComponent.class).ifPresent(r -> s.radius = r.radius);
        e.getComponent(TotemComponent.class).ifPresent(totem -> {
            s.radius = totem.def.radius();
            s.lifeLeft = totem.lifeLeft;
            s.lifetime = totem.def.lifetime();
        });
        if (e.hasComponent(MeleeAttackComponent.class)) s.reach = Combat.stat(e, Stat.RANGE);
        e.getComponent(EffectsComponent.class).map(EffectsComponent::active).filter(a -> !a.isEmpty()).ifPresent(active -> {
            s.effects = active.stream().map(a -> a.def.id()).toArray(String[]::new);
            s.effectProgress = new float[active.size()];
            for (int i = 0; i < s.effectProgress.length; i++) s.effectProgress[i] = active.get(i).progress();
        });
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

        world.each(HitsTakenComponent.class, NetIdComponent.class, (taken, id) -> {
            for (var hit : taken.hits) {
                var event = new Protocol.HitEvent();
                event.tick = tick;
                event.targetId = id.id();
                event.amount = (float) hit.amount();
                event.crit = hit.crit();
                event.kind = hit.hitKind();
                event.dodged = hit.dodged();
                server.sendToAllTCP(event);
            }
            taken.hits.clear();
        });

        world.each(HealsTakenComponent.class, NetIdComponent.class, (taken, id) -> {
            if (taken.amount == 0) return;
            var event = new Protocol.HealEvent();
            event.tick = tick;
            event.targetId = id.id();
            event.amount = (float) taken.amount;
            server.sendToAllTCP(event);
            taken.amount = 0;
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
            server.sendToAllTCP(event);
            world.despawn(e);
        });

        world.each(PlayerInputComponent.class, ClientConnectionComponent.class, (in, connection) -> {
            for (var result : in.results) server.sendToTCP(connection.connectionId(), result);
            in.results.clear();
        });

        if (tick % Network.SNAPSHOT_EVERY != 0) return;
        world.eachEntity(NetIdComponent.class, NetKindComponent.class, (e, id, kind) ->
            e.getComponent(TransformComponent.class).ifPresent(t -> sent.add(new Sent(state(e, id, kind, t),
                e.getComponent(VisibilityComponent.class).map(VisibilityComponent::visibleTo).orElse(null)))));
        if (sent.stream().allMatch(Sent::isPublic)) {
            server.sendToAllTCP(snapshot(s -> true));
        } else {
            // Loot rolled for one player is never sent to the others, so their clients cannot show or learn of it.
            for (var connection : server.getConnections()) {
                int connectionId = connection.getID();
                server.sendToTCP(connectionId, snapshot(s -> s.visibleTo(connectionId)));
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
