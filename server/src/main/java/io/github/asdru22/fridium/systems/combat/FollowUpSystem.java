package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.FollowUpComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * Makes the strikes of a {@link FollowUpComponent} after the first, one every {@link Combo#interval}. Each rolls its own
 * crit, deals its {@link Combo#share} of the attack's damage and ignores invulnerability frames. A target farther than
 * the attack reaches and its strikes so far pushed it, or behind a wall by now, is missed.
 */
public final class FollowUpSystem implements GameSystem {
    private final RandomGenerator rng;
    private final HitResolver hits;
    private final Vector2 offset = new Vector2();

    public FollowUpSystem(RandomGenerator rng, HitResolver hits) {
        this.rng = rng;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(FollowUpComponent.class, TransformComponent.class, (attacker, followUp, at) -> {
            var combo = followUp.combo;
            if (followUp.next >= combo.strikes() || (followUp.timer -= delta) > 0) return;
            float range = followUp.range + followUp.knockback * followUp.next;
            var middle = HitboxComponent.middle(attacker, at.pos);
            boolean crits = combo.crits(followUp.next);
            double share = combo.share(followUp.next++);
            followUp.timer += combo.interval();
            for (var target : followUp.targets) {
                if (followUp.attack == null || !hits.canFollowUp(attacker, target)) continue;
                target.getComponent(TransformComponent.class).ifPresent(t -> {
                    if (HitboxComponent.of(target).gap(middle, t.pos).length() > range
                        || !followUp.throughWalls && !hits.open(middle, target, t.pos)) return;
                    offset.set(t.pos.x - at.pos.x, t.pos.y - at.pos.y);
                    var away = offset.isZero() ? followUp.dir : offset;
                    hits.followUp(attacker, target, followUp.attack.roll(rng, crits).scaled(share), away,
                        followUp.knockback);
                });
            }
            if (followUp.next >= combo.strikes()) followUp.targets.clear();
        });
    }
}
