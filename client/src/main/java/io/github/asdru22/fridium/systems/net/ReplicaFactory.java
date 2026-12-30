package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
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
 * snapshots.
 */
final class ReplicaFactory {
    private final Map<NetKind, ReplicaVisuals> visuals = new EnumMap<>(NetKind.class);

    ReplicaFactory(ClientSprites sprites, RandomGenerator rng) {
        var actors = new ActorVisuals(sprites.characters());
        visuals.put(NetKind.HERO, new HeroVisuals(actors));
        visuals.put(NetKind.ACTOR, new CreatureVisuals(actors));
        visuals.put(NetKind.PROJECTILE, new ProjectileVisuals(sprites.projectiles(), rng));
        visuals.put(NetKind.AREA, new AreaVisuals());
        visuals.put(NetKind.ITEM, new ItemVisuals(sprites.inventory()));
        visuals.put(NetKind.CHEST, new ChestVisuals(sprites.props()));
        visuals.put(NetKind.DOOR, new DoorVisuals(sprites.props(), sprites.ui()));
        visuals.put(NetKind.TOTEM, new TotemVisuals(sprites.props()));
        visuals.put(NetKind.COIN, new CoinVisuals(sprites.props()));
        visuals.put(NetKind.GRAVE, new GraveVisuals(sprites.props(), sprites.ui()));
        visuals.put(NetKind.NPC, new NpcVisuals(sprites.characters()));
        visuals.put(NetKind.CAMPFIRE, new CampfireVisuals(sprites.props(), sprites.ui()));
        visuals.put(NetKind.KEG, new KegVisuals(sprites.props()));
        for (var kind : NetKind.values())
            if (!visuals.containsKey(kind)) throw new IllegalStateException("No replica visuals for " + kind);
    }

    /**
     * Spawns the replica of {@code s}; {@code heroId} is the network id of the client's own hero.
     */
    Entity spawn(World world, Protocol.EntityState s, int heroId) {
        var e = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(s.f, s.g, s.h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(ReplicaComponent.class, new ReplicaComponent(s.id, s.kind, s.attackSeq));
        visuals.get(s.kind).build(world, e, s, s.id == heroId);
        return e;
    }

    /**
     * What is heard as a {@code kind} appears, or null.
     */
    SoundRef arrival(NetKind kind) {
        return visuals.get(kind).arrival();
    }

    /**
     * What is heard as a {@code kind} is gone, or null.
     */
    SoundRef departure(NetKind kind) {
        return visuals.get(kind).departure();
    }
}
