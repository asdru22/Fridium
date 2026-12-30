package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.render.WireLineComponent;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WireFieldTest {
    private final World world = new World();

    private WireLineComponent sent(List<Vector3> corners, boolean closed) {
        var wire = new WireComponent(world.spawn(), null, corners, closed, 6, List.of());
        var replica = world.spawn();
        WireField.read(replica, WireField.write(world.spawn().addComponent(WireComponent.class, wire)));
        return replica.getComponent(WireLineComponent.class).orElseThrow();
    }

    @Test
    void aWireRunsWhereTheServerSays() {
        var corners = List.of(new Vector3(1, 2, 1), new Vector3(4, 2, 1.5f));
        assertEquals(corners, sent(corners, false).corners);
    }

    @Test
    void whatIsNoWireStaysNone() {
        var none = WireField.write(world.spawn());
        assertNull(none);
        var replica = world.spawn();
        WireField.read(replica, none);
        assertFalse(replica.hasComponent(WireLineComponent.class));
    }

    @Test
    void aFieldComesBackToItsFirstCorner() {
        var corners = List.of(new Vector3(1, 2, 1), new Vector3(4, 2, 1), new Vector3(3, 5, 1));
        for (boolean closed : new boolean[]{true, false}) {
            var line = sent(corners, closed);
            assertEquals(closed, line.closed());
            assertEquals(closed ? 4 : 3, line.corners.size());
            assertEquals(corners, line.corners.subList(0, 3));
        }
    }
}
