package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.LinkLinesComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LinkEndsSystemTest {
    private final World world = new World().addSystem(new LinkEndsSystem());

    private Entity replica(int id, float f) {
        return world.spawn()
            .addComponent(ReplicaComponent.class, new ReplicaComponent(id, NetKind.ACTOR, null, 0))
            .addComponent(TransformComponent.class, new TransformComponent(f, 1, 1));
    }

    @Test
    void linesEndWhereTheLinkedReplicasAreDrawn() {
        var lines = new LinkLinesComponent();
        lines.to = new int[]{5, 9};
        replica(4, 1).addComponent(LinkLinesComponent.class, lines);
        var other = replica(5, 2);
        world.update(0.1f);
        // 9 is not here yet, so it has no line.
        assertEquals(List.of(new Vector3(2, 1, 1)), lines.ends);

        other.getComponent(TransformComponent.class).orElseThrow().pos.x = 3;
        world.update(0.1f);
        assertEquals(List.of(new Vector3(3, 1, 1)), lines.ends);
    }
}
