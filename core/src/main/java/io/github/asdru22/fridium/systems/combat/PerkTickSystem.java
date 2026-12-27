package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: calls {@link Perk#tick} of every living entity's perks. Add it before the systems that attack, so what a
 * perk gets ready counts in the same tick.
 */
public final class PerkTickSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(PerksComponent.class, (e, perks) -> {
            if (Combat.alive(e)) for (var perk : perks.all()) perk.tick(e);
        });
    }
}
