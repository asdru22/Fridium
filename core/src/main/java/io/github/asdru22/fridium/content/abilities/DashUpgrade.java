package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.List;

/**
 * Something a skill adds to Dash, whatever version of it the hero casts ({@link DashAbility}, {@link LeapAbility}).
 * Server side.
 */
public interface DashUpgrade extends AbilityUpgrade {
    /**
     * The dash upgrades {@code hero} has; none for one without abilities.
     */
    static List<DashUpgrade> of(Entity hero) {
        return hero.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(DashUpgrade.class)).orElse(List.of());
    }

    /**
     * {@code hit}, which every foe hit by the dash {@code self} is casting will take, as it goes on: changed, or as it is.
     * Called once per cast, after the stats of {@code self} had their say.
     */
    default Hit charged(Entity self, Hit hit) {
        return hit;
    }

    /**
     * {@code hit}, which the dash of {@code self} is about to deal to {@code target}, as it goes on: changed, or as it is.
     */
    default Hit striking(Entity self, Entity target, Hit hit) {
        return hit;
    }

    /**
     * {@code self} is dashing and now {@code at}. Called every tick of the dash, outside {@link World} iteration.
     */
    default void moving(World world, Entity self, DashComponent dash, Vector3 at) {
    }

    /**
     * How the leap {@code self} is casting lands, about to be {@code impact}. A dash that does not leap has none.
     */
    default LeapAbility.Impact landing(LeapAbility.Impact impact) {
        return impact;
    }

    /**
     * {@code self} landed from a leap, and the foes around have been hit. Called outside {@link World} iteration.
     *
     * @param reached whom it leapt to, ally or foe, who may have died or left since; null for a spot on the floor
     * @param kills   how many foes the landing killed
     */
    default void landed(World world, Entity self, Entity reached, int kills) {
    }
}
