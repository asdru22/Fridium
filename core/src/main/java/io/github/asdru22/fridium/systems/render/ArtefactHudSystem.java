package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.ability.ArtefactCooldownComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.render.HudLayout;
import io.github.asdru22.fridium.render.RadialSlot;

/**
 * Client side: draws the worn artefact right of the health and mana bars, in the {@link RadialSlot} {@link HudLayout}
 * places there. An active artefact's slot is wiped over the cooldown the server reports in the own hero's
 * {@link ArtefactCooldownComponent}; a passive one shows with no wipe. Nothing while no artefact is worn.
 */
public final class ArtefactHudSystem implements GameSystem {
    private final PixelKit kit;
    private final Viewport viewport;
    /**
     * The player's items, as the server last reported them.
     */
    private final InventoryComponent inventory;
    private final InventorySprites sprites;

    public ArtefactHudSystem(PixelKit kit, Viewport viewport, InventoryComponent inventory, InventorySprites sprites) {
        this.kit = kit;
        this.viewport = viewport;
        this.inventory = inventory;
        this.sprites = sprites;
    }

    @Override
    public void update(World world, float delta) {
        var artefact = inventory.equipped(EquipSlot.ARTEFACT);
        if (artefact == null) return;
        float progress = artefact.def().activation() == null ? 0 : world.first(PlayerComponent.class)
            .flatMap(hero -> hero.getComponent(ArtefactCooldownComponent.class))
            .map(ArtefactCooldownComponent::fractionLeft).orElse(0f);
        int size = Iso.uiScale(viewport);
        var slot = new HudLayout(Gdx.graphics.getWidth() / size).artefact();
        kit.beginScreen();
        RadialSlot.draw(kit, sprites.item(artefact.def()), (slot.x() + 1) * size, (slot.y() + 1) * size, size,
            progress, 1);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }
}
