package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.spawn.TotemSpawner;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Plants a totem of {@code def} at its wearer's feet, on the wearer's team, like
 * {@link io.github.asdru22.fridium.content.abilities.TotemAbility}, but the wearer's totem stats do not improve it: only
 * the level of the artefact, and of the wearer's weapon, does. Its
 * description names the totem's numbers ({@link TotemDef#args}).
 */
public record PlantTotem(TotemDef def) implements ArtefactAction {
    @Override
    public void use(Use use) {
        TotemSpawner.plant(use.world(), def, use.user(), use.id(), TotemBoost.plain(use.strength()));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        return def.args(stats, TotemBoost.plain(strength));
    }
}
