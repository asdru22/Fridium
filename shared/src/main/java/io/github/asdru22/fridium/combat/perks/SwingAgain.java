package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.FollowUpComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A kill by its holder makes its next attack ready as soon as that can do something: once the strikes left of this one
 * are made, which a new attack would replace, and those they hit can be hit again
 * ({@link Combat#INVULNERABILITY}). An attack any sooner would be wasted, with a whole wait after it.
 */
public record SwingAgain() implements Perk {
    /**
     * Seconds the next attack waits after the last strike of a killing one: the invulnerability of those it hit, and less
     * than a tick more, as rounding could otherwise end this wait a tick before that.
     */
    public static final float WAIT = Combat.INVULNERABILITY + 0.005f;

    @Override
    public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
        float left = self.getComponent(FollowUpComponent.class).map(FollowUpComponent::left).orElse(0f);
        Combat.clock(self).ifPresent(clock ->
            clock.changeWait(Math.min(clock.wait, clock.idle + left + WAIT)));
    }
}
