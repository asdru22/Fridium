package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;

/**
 * Client side: what a replica of one {@link NetKind} is drawn with, and what is heard as it comes and goes. {@link ReplicaFactory} holds one per kind, so a new
 * kind is a new class and a line there.
 */
interface ReplicaVisuals {
    /**
     * Adds to the new replica {@code e} of {@code s} the components that draw it; {@code own} is true for the client's
     * own hero. May spawn effects in {@code world}.
     */
    void build(World world, Entity e, Protocol.EntityState s, boolean own);

    /**
     * Heard where one that looks {@code look} ({@link Protocol.EntityState#look}) appears during play, not for those
     * already there when the level starts; null for nothing.
     */
    default SoundRef arrival(String look) {
        return null;
    }

    /**
     * Heard where one that looked {@code look} was when it is gone from this client's view, unless the client takes it
     * away itself, as an item picked up; null for nothing.
     */
    default SoundRef departure(String look) {
        return null;
    }
}
