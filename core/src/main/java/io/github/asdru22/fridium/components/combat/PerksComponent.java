package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.ecs.Component;

import java.util.List;

/**
 * Server side: what an entity does when its hits land or it is hit, beyond stats; {@link io.github.asdru22.fridium.combat.HitResolver}
 * runs them. A hero's come from its {@link io.github.asdru22.fridium.stats.Loadout}, replaced whole when its
 * equipment changes.
 */
public final class PerksComponent implements Component {
    public List<Perk> perks;

    public PerksComponent(List<Perk> perks) {
        this.perks = List.copyOf(perks);
    }
}
