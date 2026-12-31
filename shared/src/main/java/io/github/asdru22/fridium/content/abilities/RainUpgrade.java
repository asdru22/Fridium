package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.List;

/**
 * Something a skill adds to Arrow Rain ({@link ArrowRainAbility}) or Rain Shots ({@link Abilities#RAIN_SHOTS}), which drops
 * a small rain where each shot stops, or Heavy Arrow ({@link HeavyArrowAbility}), a rain of one. The hooks after
 * {@link #striking} are about arrows that stay
 * ({@link io.github.asdru22.fridium.combat.KeptArrows}), so about Rain Shots alone. Server side.
 */
public interface RainUpgrade extends AbilityUpgrade {
    /**
     * The rain upgrades {@code hero} has; none for one without abilities.
     */
    static List<RainUpgrade> of(Entity hero) {
        return hero.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(RainUpgrade.class)).orElse(List.of());
    }

    /**
     * The last arrow of a rain of {@code self}, who may have died since, is down. It fell within {@code reach} of
     * {@code at}. Called outside {@link World} iteration.
     */
    default void landed(World world, Entity self, Vector3 at, ReachShape reach) {
    }

    /**
     * {@code hit}, which an arrow of a rain of {@code self} around {@code middle} is about to deal to {@code foe}, as it
     * goes on: changed, or as it is. Called during {@link World} iteration, so it may not spawn anything.
     */
    default Hit striking(World world, Entity self, Entity foe, Vector3 middle, Hit hit) {
        return hit;
    }

    /**
     * {@code foe} took the hit of an arrow of {@code self} shot or dropped during Rain Shots. Called during
     * {@link World} iteration, so it may not spawn anything.
     */
    default void stuck(Entity self, Entity foe) {
    }

    /**
     * The arrows of {@code self} in {@code foe}, which may have died of the last one, burst and are gone. Called outside
     * {@link World} iteration.
     */
    default void burst(World world, HitResolver hits, Entity self, Entity foe) {
    }

    /**
     * {@code self}, alive, stands on {@code arrow}, one of its own that lies in the ground. Called every tick while it
     * does, during {@link World} iteration.
     */
    default void walkedOver(Entity self, ProjectileComponent arrow) {
    }

    /**
     * Rain Shots of {@code self}, still alive, is over. Called outside {@link World} iteration.
     */
    default void ended(World world, Entity self) {
    }
}
