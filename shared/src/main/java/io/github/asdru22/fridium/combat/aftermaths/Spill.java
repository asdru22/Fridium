package io.github.asdru22.fridium.combat.aftermaths;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Aftermath;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * Lands {@code hit} on foes, without a push. It ignores invulnerability frames and grants none
 * ({@link HitResolver#followUp}): those around were often just hit by the same splash.
 */
public record Spill(Entity by, Hit hit, ReachShape area) implements Aftermath {
    @Override
    public void reach(HitResolver hits, Entity foe, Vector3 at, Vector3 center) {
        hits.followUp(by, foe, hit, new Vector2(at.x - center.x, at.y - center.y), 0);
    }
}
