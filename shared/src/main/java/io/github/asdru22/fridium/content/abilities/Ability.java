package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;

import java.util.Map;
import java.util.Optional;

/**
 * Something a character casts with a click combo, paying its {@link #price} in mana, then waiting out its
 * {@link #cooldown()}. As {@link DescriptionArgs}, it gives the numbers its skill's description names (none unless it
 * overrides {@link #args}); the skill adds mana cost and cooldown.
 */
public interface Ability extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * Unique; what the server sends, so the client names the ability itself.
     */
    String id();

    /**
     * Mana it takes from a caster with {@code stats}, as its description says. What a cast really takes is its
     * {@link #price}.
     */
    double manaCost(StatsComponent stats);

    /**
     * Mana {@code caster} pays to cast it now: {@link #manaCost}, unless something about the caster beyond its stats
     * makes this cast cheaper. 0 for a free one. Server side, asked once per cast, right before paying.
     */
    default double price(Entity caster) {
        return manaCost(caster.getComponent(StatsComponent.class).orElseGet(StatsComponent::new));
    }

    /**
     * Why {@code caster} cannot cast it at {@code target} now, such as {@link Outcome#NO_TARGET}; empty if it can. Asked
     * before paying, so a refused cast takes no mana and starts no cooldown. Mana and cooldown are the caller's to
     * check. Called outside {@link World} iteration, with the same {@code target} as {@link #cast}.
     */
    default Optional<Outcome> refuse(World world, Entity caster, Vector3 target) {
        return Optional.empty();
    }

    /**
     * Seconds before it can be cast again, before {@link io.github.asdru22.fridium.stats.Stat#COOLDOWN_REDUCTION};
     * 0 for none. Counted under its {@link #id} in the caster's
     * {@link io.github.asdru22.fridium.combat.Cooldowns}.
     */
    default float cooldown() {
        return 0;
    }

    /**
     * Casts the ability. {@code target} is the point under the cursor: of the surface there, or the middle of the
     * creature. Called outside
     * {@link World} iteration, so it may spawn entities.
     */
    void cast(World world, Entity caster, Vector3 target);

    /**
     * {@code self} forgets this ability: ends what a cast left on it or on a foe, such as a charge or an effect. What it
     * brought into the world goes without this ({@code Belongings}). Its upgrades are still there. Called outside
     * {@link World} iteration.
     */
    default void forgotten(Entity self) {
    }
}
