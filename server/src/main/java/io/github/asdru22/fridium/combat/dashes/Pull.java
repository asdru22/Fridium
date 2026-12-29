package io.github.asdru22.fridium.combat.dashes;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.DashHits;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Hits nobody, neither on the way nor where the dash ends: there it tells the {@link HookUpgrade}s of whom the hook
 * pulled.
 */
public record Pull() implements DashHits {
    @Override
    public void ended(World world, HitResolver hits, Entity self, DashComponent dash, Vector3 at) {
        for (var upgrade : HookUpgrade.of(self)) upgrade.landed(world, self, at);
    }
}
