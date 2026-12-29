package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.render.WireLineComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;

/**
 * Where an electric wire runs, a closed one back to its first corner, from the server's {@link WireComponent} to the client's {@link WireLineComponent}.
 */
final class WireField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(WireComponent.class).ifPresent(wire -> {
            var points = new ArrayList<>(wire.corners);
            if (wire.closed) points.add(wire.corners.getFirst());
            s.wire = new float[3 * points.size()];
            int i = 0;
            for (var point : points) {
                s.wire[i++] = point.x;
                s.wire[i++] = point.y;
                s.wire[i++] = point.z;
            }
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.wire == null) return;
        var corners = new ArrayList<Vector3>();
        for (int i = 0; i < b.wire.length; i += 3) corners.add(new Vector3(b.wire[i], b.wire[i + 1], b.wire[i + 2]));
        e.getOrAdd(WireLineComponent.class, WireLineComponent::new).corners = corners;
    }
}
