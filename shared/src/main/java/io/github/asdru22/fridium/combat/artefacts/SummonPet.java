package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.ai.CalledByComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Calls a pet of {@code def} to its wearer's side, in place of the one of that kind it had, unless its
 * {@link Stat#PET_COUNT} lets it have more. It stays until it dies, its wearer dies or leaves, or the artefact is taken
 * off ({@link CalledByComponent}). Bites as hard as the wearer's weapon makes it, and has the more health the higher the
 * artefact's level.
 */
public record SummonPet(PetDef def) implements ArtefactAction {
    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t ->
            PetSpawner.replace(use.world(), def, use.user(), use.strength(), t.pos.x, t.pos.y, t.pos.z)
                .addComponent(CalledByComponent.class, new CalledByComponent(use.id())));
    }

    /**
     * {@code damage} of its bite and its {@code health}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        var pet = def.stats().newStats();
        return Map.of("damage", pet.value(Stat.DAMAGE) * strength.damage(),
            "health", pet.value(Stat.MAX_HEALTH) * strength.heal());
    }
}
