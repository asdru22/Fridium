package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Something an entity does when a hit lands, beyond stats: heal on hit, hurt back, and so on. Held by its
 * {@link io.github.asdru22.fridium.components.combat.PerksComponent}, built from what it wears
 * ({@link io.github.asdru22.fridium.stats.Loadout}). Server side: only {@link HitResolver} calls the hooks, after the
 * hit dealt its damage, never for a dodged one. Each hook gets the resolver, so a perk that deals a hit lands it the
 * same way as any other. As {@link DescriptionArgs}, it gives the numbers the description of what holds it (an
 * enchantment, a set) names; none unless it overrides {@link #args}.
 */
public interface Perk extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * {@code self} landed {@code landed} on {@code target}.
     */
    default void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
    }

    /**
     * {@code self} took {@code landed} from {@code attacker}, which may be null for a hit nobody dealt.
     */
    default void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
    }

    /**
     * A hit by {@code self} killed {@code victim}. Called after {@link #onHit}.
     */
    default void onKill(HitResolver hits, Entity self, Entity victim) {
    }
}
