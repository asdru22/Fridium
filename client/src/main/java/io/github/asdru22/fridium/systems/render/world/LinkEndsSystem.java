package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.LinkLinesComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: finds where the other end of each {@link LinkLinesComponent} line is drawn this frame, by the ids the
 * server sent. {@link RenderSystem} draws the lines, so add this before it.
 */
public final class LinkEndsSystem implements GameSystem {
    private final IntMap<Vector3> positions = new IntMap<>();

    @Override
    public void update(World world, float delta) {
        if (world.first(LinkLinesComponent.class).isEmpty()) return;
        positions.clear();
        world.each(ReplicaComponent.class, TransformComponent.class, (r, t) -> positions.put(r.id, t.pos));
        world.each(LinkLinesComponent.class, lines -> {
            lines.ends.clear();
            for (int id : lines.to) {
                var end = positions.get(id);
                if (end != null) lines.ends.add(end);
            }
        });
    }
}
