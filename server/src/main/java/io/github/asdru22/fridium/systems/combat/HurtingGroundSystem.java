package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.HitWaits;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Server side: runs {@link HurtingGroundComponent}s: each hurts every foe in it as it enters and again and again while it
 * stays, without a push. Those that share their {@link HitWaits} hurt it as a single one. Its invulnerability frames count for it alone, so it shields no foe from its owner's arrows.
 */
public final class HurtingGroundSystem implements GameSystem {
    private final HitResolver hits;
    /**
     * Those of all the ground there is, each once however many share it.
     */
    private final Set<HitWaits> waits = Collections.newSetFromMap(new IdentityHashMap<>());

    public HurtingGroundSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.each(HurtingGroundComponent.class, ground -> waits.add(ground.waits));
        for (var each : waits) each.pass(delta);
        waits.clear();
        world.eachEntity(HurtingGroundComponent.class, TransformComponent.class,
            (e, ground, t) -> hurt(world, e, ground, t.pos));
    }

    private void hurt(World world, Entity e, HurtingGroundComponent ground, Vector3 at) {
        Hits.eachTarget(world, hits, ground.owner, e, (foe, t) -> {
            if (!ground.waits.over(foe) || !ground.reach.reaches(HitboxComponent.of(foe).gap(at, t.pos))) return;
            hits.land(ground.owner, e, foe, ground.hit, new Vector2(), 0);
            ground.waits.start(foe, ground.every);
        });
        hits.strikeBlocks(world, ground.owner, StruckArea.around(at, ground.reach));
    }
}
