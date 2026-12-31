package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.AreaFlashComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Gap;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Where a rain of arrows fell the ground is full of thorns for {@code seconds}: it deals {@code damage}, grown as any
 * ability's, to each foe on it every {@code every} seconds. A small rain on thorns that already reach as far, as those of
 * Rain Shots often are, makes these stay instead of adding more on top. Other hurting ground, such as that burning after a
 * blast, is none of its business.
 */
public record ThornyGround(double damage, float every, float seconds) implements RainUpgrade {
    @Override
    public void landed(World world, Entity self, Vector3 at, ReachShape reach) {
        var there = world.find(HurtingGroundComponent.class, TransformComponent.class, (e, ground, t) ->
            ground.reach.width() >= reach.width() && Credit.sameHero(ground.owner, self) && thorns(e)
                && reach.reaches(Gap.between(at, t.pos)));
        if (there.isPresent()) {
            there.get().getComponent(AreaFlashComponent.class).ifPresent(shown -> shown.left = seconds);
            return;
        }
        AreaFlash.spawn(world, at, reach.width(), AreaLook.THORNS, seconds).addComponent(HurtingGroundComponent.class,
            new HurtingGroundComponent(self, Combat.abilityHit(self, damage), reach, every));
    }

    private static boolean thorns(Entity ground) {
        return ground.getComponent(AreaComponent.class).filter(area -> area.look() == AreaLook.THORNS).isPresent();
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(damage), "every", (double) every, "seconds", (double) seconds);
    }
}
