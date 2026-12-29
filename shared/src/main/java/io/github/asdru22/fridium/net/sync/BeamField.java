package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.render.BeamLineComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Where the endless Light Beam a hero holds stops, and how strong it is, from the server's {@link BeamComponent} to the
 * client's {@link BeamLineComponent}. It starts at the hero itself, wherever that is drawn.
 */
final class BeamField implements StateField {
    private static final int STRENGTH = 3;

    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(BeamComponent.class).filter(beam -> beam.end != null).ifPresent(beam ->
            s.beam = new float[]{beam.end.x, beam.end.y, beam.end.z, 1 + beam.charge.full + beam.charge.over});
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.beam == null) {
            e.removeComponent(BeamLineComponent.class);
            return;
        }
        var from = a.beam == null ? b.beam : a.beam;
        var line = e.getOrAdd(BeamLineComponent.class, BeamLineComponent::new);
        line.end.set(from[0], from[1], from[2]).lerp(new Vector3(b.beam[0], b.beam[1], b.beam[2]), alpha);
        line.strength = MathUtils.lerp(from[STRENGTH], b.beam[STRENGTH], alpha);
    }
}
