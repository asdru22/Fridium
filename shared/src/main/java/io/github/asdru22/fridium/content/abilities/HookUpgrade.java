package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Ground;

import java.util.List;

/**
 * Something a skill adds to Grappling Hook ({@link HookAbility}). Server side.
 */
public interface HookUpgrade extends AbilityUpgrade {
    /**
     * The hook upgrades {@code hero} has; none for one without abilities.
     */
    static List<HookUpgrade> of(Entity hero) {
        return hero.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(HookUpgrade.class)).orElse(List.of());
    }

    /**
     * How many blocks higher than where its hero stands the block it holds may be for the pull to end on top of it; 0 to
     * be pulled up against it.
     */
    default float climb() {
        return 0;
    }

    /**
     * The hook got where it was thrown and is about to pull {@code self} away from {@code from}, in {@code level}. Never
     * called for one that comes back without pulling. Called outside {@link World} iteration.
     */
    default void tookOff(World world, Ground level, Entity self, Vector3 from) {
    }

    /**
     * The pull of {@code self}, still alive, is over and it stands {@code at}, short of the hook if something stopped
     * it. Called outside {@link World} iteration.
     */
    default void landed(World world, Entity self, Vector3 at) {
    }
}
