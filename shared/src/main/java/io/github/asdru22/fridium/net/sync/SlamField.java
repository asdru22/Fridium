package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.render.SlamAreaComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * The slam a mob announced: how far it reaches and how far it is wound up, from the server's {@link SlamComponent} to the
 * client's {@link SlamAreaComponent}. Sent whole in every snapshot until it is over, so a lost one changes nothing. Where
 * there is cover, clients see from their own level.
 */
final class SlamField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(SlamComponent.class).filter(SlamComponent::announced).ifPresent(slam -> {
            s.slamRadius = slam.slam.reach().width();
            s.slamCharge = 1 - slam.windupLeft / slam.windup;
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.slamRadius <= 0) {
            e.removeComponent(SlamAreaComponent.class);
            return;
        }
        var area = e.getOrAdd(SlamAreaComponent.class, SlamAreaComponent::new);
        area.radius = b.slamRadius;
        // 0 in a state without a slam, so it fills smoothly from its first one on.
        area.charge = a.slamCharge + (b.slamCharge - a.slamCharge) * alpha;
    }
}
