package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.render.WireLineComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;

/**
 * Where an electric wire runs, a closed one back to its first corner, from the server's {@link WireComponent} to the
 * client's {@link WireLineComponent}. In the game it was a {@link StateField}, and what is passed here from one side to
 * the other was the field {@code wire} of the message.
 */
final class WireField {
    private WireField() {
    }

    /**
     * The f, g and h of each point {@code e} runs through, one after the other; null for anything but a wire.
     */
    static float[] write(Entity e) {
        return e.getComponent(WireComponent.class).map(wire -> {
            var points = new ArrayList<>(wire.corners);
            if (wire.closed) points.add(wire.corners.getFirst());
            var sent = new float[3 * points.size()];
            int i = 0;
            for (var point : points) {
                sent[i++] = point.x;
                sent[i++] = point.y;
                sent[i++] = point.z;
            }
            return sent;
        }).orElse(null);
    }

    /**
     * Makes the replica {@code e} the wire that was {@code sent}, if any.
     */
    static void read(Entity e, float[] sent) {
        if (sent == null) return;
        var corners = new ArrayList<Vector3>();
        for (int i = 0; i < sent.length; i += 3) corners.add(new Vector3(sent[i], sent[i + 1], sent[i + 2]));
        e.getOrAdd(WireLineComponent.class, WireLineComponent::new).corners = corners;
    }
}
