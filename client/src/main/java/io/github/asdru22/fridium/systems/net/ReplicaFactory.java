package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;

import java.util.EnumMap;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * Client side: builds the replica entity for a server entity: where it is, plus the visuals its {@link NetKind} needs,
 * from the {@link ReplicaVisuals} registered for that kind here. {@link NetSyncSystem} keeps the replicas in step with
 * snapshots, and {@link PropSync} those of props that are in none.
 */
final class ReplicaFactory {
    private final Map<NetKind, ReplicaVisuals> visuals = new EnumMap<>(NetKind.class);
    private final PropVisuals props;

    ReplicaFactory(ClientSprites sprites, RandomGenerator rng) {
        var actors = new ActorVisuals(sprites.characters());
        visuals.put(NetKind.HERO, new HeroVisuals(actors));
        visuals.put(NetKind.ACTOR, new CreatureVisuals(actors));
        visuals.put(NetKind.PROJECTILE, new ProjectileVisuals(sprites.projectiles(), rng));
        visuals.put(NetKind.AREA, new AreaVisuals());
        visuals.put(NetKind.ITEM, new ItemVisuals(sprites.inventory()));
        visuals.put(NetKind.PROP, props = new PropVisuals(sprites.props(), sprites.ui()));
        visuals.put(NetKind.COIN, new CoinVisuals(sprites.props()));
        for (var kind : NetKind.values())
            if (!visuals.containsKey(kind)) throw new IllegalStateException("No replica visuals for " + kind);
    }

    /**
     * Spawns the replica of {@code s}; {@code heroId} is the network id of the client's own hero.
     */
    Entity spawn(World world, Protocol.EntityState s, int heroId) {
        var e = replica(world, s.f, s.g, s.h, new ReplicaComponent(s.id, s.kind, s.look, s.attackSeq));
        visuals.get(s.kind).build(world, e, s, s.id == heroId);
        return e;
    }

    /**
     * Spawns the replica of {@code s}, as it is but for what may change of it, which {@link PropSync} sets.
     */
    Entity spawn(World world, Protocol.PropState s) {
        var e = replica(world, s.f, s.g, s.h, new ReplicaComponent(s.id, NetKind.PROP, s.prop, 0));
        props.build(e, Props.get(s.prop), s.names);
        return e;
    }

    private static Entity replica(World world, float f, float g, float h, ReplicaComponent replica) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(ReplicaComponent.class, replica);
    }

    /**
     * What is heard as a {@code kind} that looks {@code look} appears, or null.
     */
    SoundRef arrival(NetKind kind, String look) {
        return visuals.get(kind).arrival(look);
    }

    /**
     * What is heard as a {@code kind} that looked {@code look} is gone, or null.
     */
    SoundRef departure(NetKind kind, String look) {
        return visuals.get(kind).departure(look);
    }
}
