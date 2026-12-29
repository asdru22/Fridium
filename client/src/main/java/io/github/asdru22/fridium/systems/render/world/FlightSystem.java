package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.FlightComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: a {@link FlightComponent} takes off with its launch velocity, coasts for its drift time, slowing down,
 * then homes in on its target, faster and faster, and vanishes when it reaches it, such as an item the own hero picked
 * up or a speck of XP dust. Only a look: the server already gave what it shows. Add it before {@link RenderSystem}.
 */
public final class FlightSystem implements GameSystem {
    /**
     * How quickly, per second, its velocity turns toward the target; higher is a tighter curve.
     */
    private static final float STEER = 8;
    /**
     * Share of its speed lost per second while it drifts.
     */
    private static final float DRAG = 3;
    /**
     * Tiles from the target at which it counts as caught.
     */
    private static final float CATCH = 0.25f;
    /**
     * Seconds of homing after which it vanishes even if it has not arrived, so none is left behind. Long enough to
     * cross any level at the slowest acceleration used.
     */
    private static final float MAX_HOMING = 3f;

    private final Vector3 aim = new Vector3();
    private final Vector3 want = new Vector3();

    @Override
    public void update(World world, float delta) {
        world.eachEntity(FlightComponent.class, TransformComponent.class, (e, flight, t) -> {
            var vel = e.getOrAdd(VelocityComponent.class, VelocityComponent::new);
            if (flight.age == 0) vel.v.set(flight.launch);
            flight.age += delta;
            float homing = flight.age - flight.drift;
            if (homing > MAX_HOMING || !flight.target.locate(world, aim)) {
                end(world, e, flight);
                return;
            }
            if (homing <= 0) {
                vel.v.scl((float) Math.exp(-DRAG * delta));
                t.pos.mulAdd(vel.v, delta);
                return;
            }
            aim.sub(t.pos);
            float distance = aim.len();
            float speed = flight.accel * homing;
            if (distance <= Math.max(CATCH, speed * delta)) {
                end(world, e, flight);
                return;
            }
            want.set(aim).scl(speed / distance);
            vel.v.lerp(want, Math.min(1, STEER * delta));
            t.pos.mulAdd(vel.v, delta);
        });
    }

    private static void end(World world, Entity e, FlightComponent flight) {
        world.despawn(e);
        if (flight.onEnd != null) flight.onEnd.run();
    }
}
