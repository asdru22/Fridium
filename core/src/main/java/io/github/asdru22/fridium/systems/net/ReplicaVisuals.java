package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Client side: what a replica of one {@link NetKind} is drawn with. {@link ReplicaFactory} holds one per kind, so a new
 * kind is a new class and a line there.
 */
interface ReplicaVisuals {
    /**
     * Adds to the new replica {@code e} of {@code s} the components that draw it; {@code own} is true for the client's
     * own hero. May spawn effects in {@code world}.
     */
    void build(World world, Entity e, Protocol.EntityState s, boolean own);
}
