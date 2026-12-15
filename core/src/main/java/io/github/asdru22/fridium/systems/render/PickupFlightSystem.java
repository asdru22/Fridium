package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.PickupFlightComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: an item the own hero picked up hops up, then homes in on the hero, faster and faster, and vanishes when
 * it reaches it. Only a look: the server already put the item in the bag. Add it before {@link RenderSystem}.
 */
public final class PickupFlightSystem implements GameSystem {
    /**
     * Upward speed it takes off with, in tiles per second.
     */
    private static final float HOP = 5;
    /**
     * How fast its speed toward the hero grows, in tiles per second squared.
     */
    private static final float ACCEL = 40;
    /**
     * How quickly, per second, its velocity turns toward the hero; higher is a tighter curve.
     */
    private static final float STEER = 8;
    /**
     * Tiles above the hero's feet it flies to: about the middle of the body.
     */
    private static final float AIM_H = 0.8f;
    /**
     * Tiles from that point at which it counts as caught.
     */
    private static final float CATCH = 0.25f;
    /**
     * Seconds after which it vanishes even if it has not arrived, so none is left behind.
     */
    private static final float MAX_TIME = 1.5f;

    private final Vector3 aim = new Vector3();
    private final Vector3 want = new Vector3();

    @Override
    public void update(World world, float delta) {
        world.eachEntity(PickupFlightComponent.class, TransformComponent.class, (e, flight, t) -> {
            var vel = e.getOrAdd(VelocityComponent.class, VelocityComponent::new);
            if (flight.age == 0) vel.v.set(0, 0, HOP);
            flight.age += delta;
            var hero = flight.hero.getComponent(TransformComponent.class);
            if (!world.contains(flight.hero) || hero.isEmpty() || flight.age > MAX_TIME) {
                world.despawn(e);
                return;
            }
            aim.set(hero.get().pos).add(0, 0, AIM_H).sub(t.pos);
            float distance = aim.len();
            float speed = ACCEL * flight.age;
            if (distance <= Math.max(CATCH, speed * delta)) {
                world.despawn(e);
                return;
            }
            want.set(aim).scl(speed / distance);
            vel.v.lerp(want, Math.min(1, STEER * delta));
            t.pos.mulAdd(vel.v, delta);
        });
    }
}
