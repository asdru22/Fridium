package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: runs {@link HurtingGroundComponent}s: each hurts every foe in it as it enters and again and again while it
 * stays, without a push. Its invulnerability frames count for it alone, so it shields no foe from its owner's arrows.
 */
public final class HurtingGroundSystem implements GameSystem {
    private final HitResolver hits;

    public HurtingGroundSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(HurtingGroundComponent.class, TransformComponent.class,
            (e, ground, t) -> hurt(world, e, ground, t.pos, delta));
    }

    private void hurt(World world, Entity e, HurtingGroundComponent ground, Vector3 at, float delta) {
        ground.waits.pass(delta);
        Hits.eachTarget(world, hits, ground.owner, e, (foe, t) -> {
            if (!ground.waits.over(foe) || Vector2.dst(at.x, at.y, t.pos.x, t.pos.y) > ground.radius) return;
            hits.land(ground.owner, e, foe, ground.hit, new Vector2(), 0);
            ground.waits.start(foe, ground.every);
        });
    }
}
