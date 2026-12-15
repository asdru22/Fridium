package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

/**
 * Drives {@link DashComponent}s: overrides the horizontal velocity with the dash's, and hits each living entity with
 * {@link HealthComponent} within {@link #HIT_RADIUS} tiles once per dash, allies aside, through {@link HitResolver#land}. Removes the
 * component when the dash ends, or when the dasher dies, so a dead body neither slides on nor hits. Add it after {@link PlayerInputSystem}, so movement input does not steer the dash, and
 * before {@link PhysicsSystem}, which moves the entity. Marks every tick of the dash that the entity is on the floor as
 * {@link DashComponent#dust}; clients see it in snapshots and kick up the dust themselves.
 */
public final class DashSystem implements GameSystem {
    /**
     * How close a target must come to the dasher to be hit, in tiles.
     */
    private static final float HIT_RADIUS = 0.6f;

    private final Level level;
    private final HitResolver hits;

    public DashSystem(Level level, HitResolver hits) {
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(DashComponent.class, TransformComponent.class, (e, dash, at) -> {
            var vel = e.getComponent(VelocityComponent.class);
            if (dash.remaining <= 0 || !Combat.alive(e)) {
                vel.ifPresent(v -> v.v.set(0, 0, v.v.z));
                e.removeComponent(DashComponent.class);
                return;
            }
            dash.remaining -= delta;
            vel.ifPresent(v -> v.v.set(dash.dir.x * dash.speed, dash.dir.y * dash.speed, v.v.z));
            // Checked every tick, so a dash through the air leaves no dust until it touches down.
            dash.dust = Collision.onGround(level, at.pos);

            Hits.eachTarget(world, hits, e, (target, t) -> {
                if (dash.struck.contains(target)) return;
                if (Vector2.dst(at.pos.x, at.pos.y, t.pos.x, t.pos.y) > HIT_RADIUS) return;
                dash.struck.add(target);
                hits.land(e, target, dash.hit, dash.dir, dash.knockback);
            });
        });
    }
}
