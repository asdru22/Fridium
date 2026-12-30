package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.HitWaits;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Each blast leaves the ground it reached burning for {@code seconds}: it deals {@code damage}, grown as any ability's, to
 * each foe on it every {@code every} seconds. A foe where several of one hero's overlap is hurt as by a single one.
 */
public record ScorchedEarth(double damage, float every, float seconds) implements KegUpgrade {
    @Override
    public void blown(World world, KegBlast blast, float reach) {
        var owner = blast.keg().owner;
        var ground = new HurtingGroundComponent(owner, Combat.abilityHit(owner, damage), reach, every,
            waits(world, owner));
        AreaFlash.spawn(world, blast.at().x, blast.at().y, reach, AreaLook.BURNING, seconds)
            .addComponent(HurtingGroundComponent.class, ground)
            .getComponent(TransformComponent.class).ifPresent(t -> t.pos.z = blast.at().z);
    }

    /**
     * Those of the ground of {@code owner} that burns already; new ones if none does.
     */
    private static HitWaits waits(World world, Entity owner) {
        return world.find(HurtingGroundComponent.class, AreaComponent.class, (e, ground, area) ->
                area.look() == AreaLook.BURNING && Credit.sameHero(ground.owner, owner))
            .flatMap(e -> e.getComponent(HurtingGroundComponent.class)).map(ground -> ground.waits)
            .orElseGet(HitWaits::new);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(damage), "every", (double) every, "seconds", (double) seconds);
    }
}
