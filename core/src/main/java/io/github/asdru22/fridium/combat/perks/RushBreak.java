package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A hit from behind that a hero lands itself interrupts its holder's rush while it winds up
 * ({@link RushComponent#interrupt}). Hits by pets and totems do not, nor do those from the front, those from no side,
 * such as thorns, and those dodged or blocked.
 */
public record RushBreak() implements Perk {
    /**
     * Only notes the side: the hit may still be blocked, and {@link #onHurt} is not told the side.
     */
    @Override
    public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        self.getComponent(RushComponent.class)
            .ifPresent(rush -> rush.hitFromBehind = !away.isZero() && !HitArc.fromFront(self, away));
        return hit;
    }

    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        // The attacker itself, not whom its hit counts for: a projectile lands with its shooter, a pet with itself.
        if (attacker == null || !attacker.hasComponent(PlayerComponent.class)) return;
        self.getComponent(RushComponent.class).filter(rush -> rush.hitFromBehind).ifPresent(RushComponent::interrupt);
    }
}
