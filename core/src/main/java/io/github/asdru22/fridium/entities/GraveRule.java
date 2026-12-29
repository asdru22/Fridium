package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.hold.HoldRule;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * A grave: any damage the reviver takes starts the hold over, though it goes on counting from 0 while the button stays
 * down. A dodged or blocked hit deals none, nor does one a shield absorbed whole. Needs
 * {@link io.github.asdru22.fridium.systems.hold.HoldSystem} after every system that hurts, before
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem}, which clears the hits taken.
 */
public final class GraveRule implements HoldRule {
    public static final GraveRule RULE = new GraveRule();

    private GraveRule() {
    }

    @Override
    public Step step(World world, Entity hero, Entity held) {
        return hurt(hero) ? Step.RESTART : Step.COUNT;
    }

    /**
     * Whether {@code hero} took damage this tick.
     */
    private static boolean hurt(Entity hero) {
        return hero.getComponent(HitsTakenComponent.class)
            .map(taken -> {
                for (var t : taken.hits)
                    if (t.hit().result() == Hit.Result.LANDED && t.hit().amount() > 0) return true;
                return false;
            })
            .orElse(false);
    }
}
