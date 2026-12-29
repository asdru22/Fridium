package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.List;

/**
 * Something a skill adds to Tripwire, whatever version of it the hero casts ({@link TripwireAbility}). A wire keeps those
 * its owner had as it was strung. One for the Electric Field alone asks {@link WireComponent#closed}: a field with a
 * side blocked is only a wire. Server side.
 */
public interface WireUpgrade extends AbilityUpgrade {
    /**
     * The wire upgrades {@code hero} has; none for one without abilities.
     */
    static List<WireUpgrade> of(Entity hero) {
        return hero.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(WireUpgrade.class)).orElse(List.of());
    }

    /**
     * {@code wire} is up. Called every tick, before it hurts anyone, outside {@link World} iteration.
     */
    default void tick(World world, Level level, WireComponent wire, float delta) {
    }

    /**
     * {@code hit}, which {@code wire} is about to deal to {@code foe}, as it goes on: changed, or as it is.
     */
    default Hit striking(WireComponent wire, Entity foe, Hit hit) {
        return hit;
    }

    /**
     * {@code projectile}, still in flight as {@code shot} says, goes over {@code wire} or through the inside of a closed
     * one: anyone's, foes' too. Called every tick while it does, during {@link World} iteration.
     */
    default void crossed(WireComponent wire, Entity projectile, ProjectileComponent shot) {
    }

    /**
     * {@code foe}, which touched {@code wire} or was inside, died, whatever killed it. It may be the last moment of
     * {@code wire}, which can still be extended.
     */
    default void died(WireComponent wire, Entity foe) {
    }

    /**
     * The time of {@code wire} is up; not called for one that another took the place of, or whose owner died or left.
     * Called outside {@link World} iteration.
     */
    default void ended(World world, HitResolver hits, WireComponent wire) {
    }
}
