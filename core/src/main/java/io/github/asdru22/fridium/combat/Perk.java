package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Something an entity does about a hit, beyond stats: hit harder, block, heal on hit, hurt back, and so on. Held by its
 * {@link io.github.asdru22.fridium.components.combat.PerksComponent}, built from what it wears
 * ({@link io.github.asdru22.fridium.stats.Loadout}) or added for a while. Server side: only {@link HitResolver} calls
 * the hooks. {@link #outgoing}, {@link #incoming} and {@link #survives} have a say before the damage is dealt; the
 * others, named {@code on...}, answer what happened. Those get the resolver, so a perk that deals a hit lands it the
 * same way as any other, or leaves an {@link Aftermath} for those around the target; {@link #onHit}, {@link #onHurt}
 * and {@link #onKill} never run for a dodged or blocked hit. As {@link DescriptionArgs}, it gives the numbers the
 * description of what holds it (an enchantment, a set) names; none unless it overrides {@link #args}.
 */
public interface Perk extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * {@code hit}, which {@code self} is about to deal to {@code target}, as it goes on: changed, or as it is. Called
     * first of all, so the target may still dodge or block it. Damage is before the target's defense.
     */
    default Hit outgoing(Entity self, Entity target, Hit hit) {
        return hit;
    }

    /**
     * {@code hit}, which {@code self} did not dodge, as it goes on: changed, as it is, or {@link Hit#block blocked}, and
     * then no other perk is asked. Damage is before {@code self}'s defense.
     *
     * @param attacker null for a hit nobody dealt
     * @param away     the way the hit pushes, on the f and g axes, so it comes from the opposite side; may be zero
     */
    default Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        return hit;
    }

    /**
     * Whether {@code self} stays at 1 health though {@code fatal} would kill it. Asked only then, and no other perk is
     * asked once one says yes, so a perk with a limited number of rescues can count this as one.
     *
     * @param attacker null for a hit nobody dealt
     */
    default boolean survives(Entity self, Entity attacker, Hit fatal) {
        return false;
    }

    /**
     * {@code self} blocked {@code blocked} from {@code attacker}, which may be null for a hit nobody dealt.
     *
     * @param blocked the hit as it would have gone on, so its damage is what was kept off, before defense
     */
    default void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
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
     * {@code killing}, a hit by {@code self}, killed {@code victim}. Called after {@link #onHit}.
     *
     * @param excess damage of {@code killing} beyond the health {@code victim} had left
     */
    default void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
    }
}
