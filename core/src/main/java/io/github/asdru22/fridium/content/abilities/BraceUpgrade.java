package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Something a skill adds to Brace, whatever version of it the hero casts ({@link BraceAbility}). The effect it gives runs
 * {@link #tick} and {@link #ended} ({@link io.github.asdru22.fridium.combat.effects.RunBraceUpgrades}). Server side.
 */
public interface BraceUpgrade extends AbilityUpgrade {
    /**
     * {@code self} just cast it, whether it was still braced or not. Called outside {@link World} iteration.
     */
    default void cast(World world, Entity self) {
    }

    /**
     * {@code self} is braced. Called every tick while it lasts, outside {@link World} iteration.
     */
    default void tick(World world, Entity self, float delta) {
    }

    /**
     * {@code self}, its guard up ({@link io.github.asdru22.fridium.combat.perks.FrontBlock}), blocked a hit. Called while
     * hits land, as {@link io.github.asdru22.fridium.combat.Perk#onBlock}: it must not spawn anything.
     *
     * @param attacker null for a hit nobody dealt
     * @param blocked  the hit as it would have gone on, before defense
     */
    default void blocked(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
    }

    /**
     * {@code self} took a hit while braced. Called while hits land, as
     * {@link io.github.asdru22.fridium.combat.Perk#onHurt}: it must not spawn anything.
     *
     * @param attacker null for a hit nobody dealt
     */
    default void hurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
    }

    /**
     * {@code self}, still alive, is no longer braced: its time ran out, or an attack ended it. Called outside
     * {@link World} iteration.
     */
    default void ended(World world, Entity self) {
    }
}
