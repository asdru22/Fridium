package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.List;

/**
 * Something a skill adds to Powder Keg, whatever version of it the hero casts ({@link KegAbility}). A keg keeps those its
 * owner had as it was placed. Server side.
 */
public interface KegUpgrade extends AbilityUpgrade {
    /**
     * The keg upgrades {@code hero} has; none for one without abilities.
     */
    static List<KegUpgrade> of(Entity hero) {
        return hero.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(KegUpgrade.class)).orElse(List.of());
    }

    /**
     * How many more casts of kegs can stand at once, on top of the first.
     */
    default int sets() {
        return 0;
    }

    /**
     * Whether the blast of a keg sets off its owner's other kegs in its reach.
     */
    default boolean chains() {
        return false;
    }

    /**
     * How far {@code blast} reaches foes, where it would reach {@code reach}. Which kegs it sets off stays the same.
     */
    default ReachShape reaching(KegBlast blast, ReachShape reach) {
        return reach;
    }

    /**
     * {@code hit}, which {@code blast} is about to deal to each foe in its reach, as it goes on: changed, or as it is.
     */
    default Hit striking(KegBlast blast, Hit hit) {
        return hit;
    }

    /**
     * {@code blast} killed {@code foe}. Called during {@link World} iteration.
     */
    default void killed(KegBlast blast, Entity foe) {
    }

    /**
     * {@code blast} hurt everyone within {@code reach}. Called outside {@link World} iteration, so it may spawn
     * entities.
     */
    default void blown(World world, KegBlast blast, ReachShape reach) {
    }
}
