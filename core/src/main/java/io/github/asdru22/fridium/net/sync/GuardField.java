package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.GuardComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.render.GuardWallComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * A raised guard: how wide it blocks and where it points, from the server's {@link GuardComponent} and
 * {@link AimComponent} to the client's {@link GuardWallComponent}.
 */
final class GuardField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        var guard = e.getComponent(GuardComponent.class);
        var aim = e.getComponent(AimComponent.class);
        if (guard.isEmpty() || aim.isEmpty()) return;
        s.guardArc = guard.get().arc();
        s.guardF = aim.get().dir.x;
        s.guardG = aim.get().dir.y;
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.guardArc <= 0) {
            e.removeComponent(GuardWallComponent.class);
            return;
        }
        var wall = e.getOrAdd(GuardWallComponent.class, GuardWallComponent::new);
        wall.arc = b.guardArc;
        wall.dir.set(b.guardF, b.guardG);
        if (a.guardArc <= 0) return;
        float f = a.guardF + (b.guardF - a.guardF) * alpha, g = a.guardG + (b.guardG - a.guardG) * alpha;
        // Turned right around between two ticks: halfway there is no direction, so keep the newer one.
        if (f * f + g * g > 0.01f) wall.dir.set(f, g).nor();
    }
}
