package io.github.asdru22.fridium.systems.ai;

import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.components.ai.CalledByComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;

/**
 * Server side: a pet called by an artefact ({@link CalledByComponent}) dies once its owner wears that artefact in no
 * slot, through {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, so nobody calls a pet and then wears
 * something else in the artefact's place. Add it beside {@link LeashSystem}, which sees to the other ways it ends.
 */
public final class CalledPetSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(CalledByComponent.class, FollowOwnerComponent.class, (pet, called, follow) -> {
            if (pet.hasComponent(DyingComponent.class) || wears(follow.owner(), called.artefact())) return;
            pet.getComponent(HealthComponent.class).ifPresent(h -> h.set(0));
        });
    }

    private static boolean wears(Entity owner, String artefact) {
        var inventory = owner.getComponent(InventoryComponent.class).orElse(null);
        if (inventory == null) return false;
        for (var slot : EquipSlot.ARTEFACTS)
            if (inventory.equipped(slot).filter(worn -> Cooldowns.artefact(worn.def().id()).equals(artefact)).isPresent())
                return true;
        return false;
    }
}
