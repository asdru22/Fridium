package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.stats.Stat;

/**
 * How far an entity's melee attacks reach, in tiles, for the swing preview.
 */
final class ReachField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        if (e.hasComponent(MeleeAttackComponent.class)) s.reach = Combat.stat(e, Stat.RANGE);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        e.getComponent(ReplicaComponent.class).ifPresent(replica -> replica.reach = b.reach);
    }
}
