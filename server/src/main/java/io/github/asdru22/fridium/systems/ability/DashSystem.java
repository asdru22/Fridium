package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.DashHits;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives {@link DashComponent}s: overrides the horizontal velocity with the dash's, and runs its {@link DashHits} and the
 * dasher's {@link DashUpgrade}s. Removes the
 * component when the dash ends, or when the dasher dies, so a dead body neither slides on nor hits. Add it after {@link PlayerInputSystem}, so movement input does not steer the dash, and
 * before {@link PhysicsSystem}, which moves the entity. Marks every tick of the dash that the entity is on the floor as
 * {@link DashComponent#dust}; clients see it in snapshots and kick up the dust themselves.
 */
public final class DashSystem implements GameSystem {
    private final Level level;
    private final HitResolver hits;
    /**
     * Dashes that moved or ended this tick, whose hits land after iterating: a landing spawns an entity.
     */
    private final List<Dash> moving = new ArrayList<>(), ended = new ArrayList<>();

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
                if (Combat.alive(e)) ended.add(new Dash(e, dash, at.pos));
                return;
            }
            dash.remaining -= delta;
            vel.ifPresent(v -> v.v.set(dash.dir.x * dash.speed, dash.dir.y * dash.speed, v.v.z));
            // Checked every tick, so a dash through the air leaves no dust until it touches down.
            dash.dust = Collision.onGround(level, HitboxComponent.of(e), at.pos);
            moving.add(new Dash(e, dash, at.pos));
        });
        for (var d : moving) {
            d.dash.hits.moving(world, hits, d.self, d.dash, d.at);
            for (var upgrade : DashUpgrade.of(d.self)) upgrade.moving(world, d.self, d.dash, d.at);
        }
        for (var d : ended) d.dash.hits.ended(world, hits, d.self, d.dash, d.at);
        moving.clear();
        ended.clear();
    }

    private record Dash(Entity self, DashComponent dash, Vector3 at) {
    }
}
