package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.List;

/**
 * Something a skill adds to Light Beam ({@link LightBeamAbility}) or Charged Shot ({@link ChargedShotAbility}). Server
 * side.
 */
public interface BeamUpgrade extends AbilityUpgrade {
    /**
     * The beam upgrades {@code hero} has; none for one without abilities.
     */
    static List<BeamUpgrade> of(Entity hero) {
        return hero.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(BeamUpgrade.class)).orElse(List.of());
    }

    /**
     * {@code price}, the mana {@code self} pays to cast it now, as it goes on: changed, or as it is.
     */
    default double price(Entity self, double price) {
        return price;
    }

    /**
     * {@code self} just cast it.
     */
    default void cast(Entity self) {
    }

    /**
     * {@code hit}, which {@code self} is about to deal with a charge ({@link ChargedShotAbility}), as it goes on: changed,
     * or as it is.
     */
    default Hit charged(Entity self, Hit hit) {
        return hit;
    }

    /**
     * How strong {@link io.github.asdru22.fridium.content.effects.Effects#CHARGING} is on {@code self}, 1 as defined, of
     * the {@code power} it would have: changed, or as it is.
     */
    default float slowed(Entity self, float power) {
        return power;
    }

    /**
     * {@code charge} of {@code self} is full, and still held. Called every tick while it is, for {@code delta} seconds;
     * mana spent on it is told to {@code record}. Whether the charge goes on: false loses it.
     */
    default boolean pastFull(Entity self, ChargeComponent charge, float delta, CombatRecord record) {
        return true;
    }

    /**
     * {@code self} cast a Charged Shot, whose {@code charge} is about to begin. Whether this took it for something else, so
     * that there is none to shoot.
     */
    default boolean began(Entity self, ChargeComponent charge) {
        return false;
    }

    /**
     * {@code foe} took the hit of a beam of {@code self}. Called during {@link World} iteration, so it may not spawn
     * anything.
     */
    default void struck(Entity self, Entity foe) {
    }
}
