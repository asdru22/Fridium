package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * A dash that crosses the area of a totem of its hero's gives back {@code share} of the mana paid for it (0.5 for half),
 * once per dash. A free leap gives nothing back.
 */
public record DomeRush(double share) implements DashUpgrade {
    @Override
    public void moving(World world, Entity self, DashComponent dash, Vector3 at) {
        if (dash.paid <= 0 || !inOwnTotem(world, self, at)) return;
        self.getComponent(ManaComponent.class).ifPresent(mana -> mana.restore(dash.paid * share));
        dash.paid = 0;
    }

    private static boolean inOwnTotem(World world, Entity self, Vector3 at) {
        return world.find(TotemComponent.class, TransformComponent.class, (e, totem, t) -> Combat.alive(e)
            && Credit.sameHero(totem.owner, self)
            && totem.reach.reaches(HitboxComponent.of(self).gap(HitboxComponent.middle(e, t.pos), at))).isPresent();
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("share", share * 100);
    }
}
