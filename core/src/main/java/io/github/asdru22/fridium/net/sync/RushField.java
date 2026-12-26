package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.render.RushLaneComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * The rush a mob announced: where it stops, how wide it hits and how far it is wound up, from the server's
 * {@link RushComponent} to the client's {@link RushLaneComponent}. Sent whole in every snapshot until it is over, so a
 * lost one changes nothing. The lane starts at the mob itself, wherever it is drawn.
 */
final class RushField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(RushComponent.class).filter(RushComponent::announced).ifPresent(rush -> {
            s.rushF = rush.end.x;
            s.rushG = rush.end.y;
            s.rushH = rush.end.z;
            s.rushWidth = rush.rush.halfWidth();
            s.rushCharge = rush.phase == RushComponent.Phase.RUNNING ? 1 : 1 - Math.max(0, rush.windupLeft) / rush.windup;
            s.dashDust |= rush.dust;
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.rushWidth <= 0) {
            e.removeComponent(RushLaneComponent.class);
            return;
        }
        var lane = e.getOrAdd(RushLaneComponent.class, RushLaneComponent::new);
        lane.end.set(b.rushF, b.rushG, b.rushH);
        lane.halfWidth = b.rushWidth;
        // 0 in a state without a rush, so it fills smoothly from its first one on.
        lane.charge = a.rushCharge + (b.rushCharge - a.rushCharge) * alpha;
    }
}
