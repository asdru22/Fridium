package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.NetKind;

/**
 * Client side: marks a copy of a server entity, which {@link io.github.asdru22.fridium.systems.net.NetSyncSystem} moves to
 * match the snapshots. The mutable fields remember what was last seen, to react once to changes.
 */
public final class ReplicaComponent implements Component {
    public final int id;
    public final NetKind kind;
    /**
     * The last attack counter seen; a new one plays the attack animation.
     */
    public int attackSeq;
    /**
     * Whether the entity was already seen dying.
     */
    public boolean dying;
    /**
     * How far its weapon's attacks reach, in tiles; 0 if it swings none.
     */
    public float reach;

    public ReplicaComponent(int id, NetKind kind, int attackSeq) {
        this.id = id;
        this.kind = kind;
        this.attackSeq = attackSeq;
    }
}
