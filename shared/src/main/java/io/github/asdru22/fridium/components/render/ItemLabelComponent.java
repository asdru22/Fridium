package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.Rarity;

/**
 * Client side, beside a {@link HoverTargetComponent} on an item, a coin pile or an NPC: the name
 * {@link io.github.asdru22.fridium.systems.render.hud.PropHoverSystem} shows above it while the cursor is over it.
 * Doors, chests and graves have none: their look says what they are.
 *
 * @param name   shown above it
 * @param rarity colours the name; null for white, such as coins
 */
public record ItemLabelComponent(String name, Rarity rarity) implements Component {
    public ItemLabelComponent(String name) {
        this(name, null);
    }
}
