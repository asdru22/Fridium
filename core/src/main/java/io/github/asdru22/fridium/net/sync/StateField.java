package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * One value a snapshot carries from a server component to the matching client component, both halves in one class:
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem} calls {@link #write} and
 * {@link io.github.asdru22.fridium.systems.net.NetSyncSystem} calls {@link #read} for every field in
 * {@link StateFields#ALL}. A new synced value is a field of {@link Protocol.EntityState}, one class here and one entry
 * in that list. Position, facing and the per-tick events (attacks, death, dash dust) stay in those systems: prediction
 * and effects in the world decide how they are read.
 */
public interface StateField {
    /**
     * Server side: copies {@code e}'s value into {@code s}; leaves {@code s} alone if {@code e} has none.
     */
    void write(Entity e, Protocol.EntityState s);

    /**
     * Client side: sets replica {@code e} from the drawn state {@code b}, or between the older state {@code a} and
     * {@code b}, {@code alpha} of the way, for a value that should move smoothly.
     */
    void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha);
}
