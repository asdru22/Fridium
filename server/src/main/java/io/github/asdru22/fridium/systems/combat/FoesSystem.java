package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.components.combat.FoesComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: collects the living once a tick, for every hero's {@link FoesComponent}, so a hit only measures distances.
 * Add it after {@link EffectRuleSystem}, which hides and shows them, and before what lands hits.
 */
public final class FoesSystem implements GameSystem {
    private final Targeting targets = new Targeting();
    private final FoesComponent foes = new FoesComponent(targets);

    @Override
    public void update(World world, float delta) {
        targets.refresh(world);
        world.eachEntity(InventoryComponent.class, (hero, inventory) -> hero.addComponent(FoesComponent.class, foes));
    }
}
