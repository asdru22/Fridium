package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.Optional;

/**
 * The weapon a hero wore as it began something that is lost once it wears another one.
 */
public record HeldWeapon(Optional<ItemInstance> item) {
    /**
     * That of {@code hero} now; none for one without an inventory.
     */
    public static HeldWeapon of(Entity hero) {
        return new HeldWeapon(hero.getComponent(InventoryComponent.class)
            .flatMap(items -> items.equipped(EquipSlot.WEAPON)));
    }

    /**
     * Whether {@code hero} still wears it.
     */
    public boolean still(Entity hero) {
        return equals(of(hero));
    }
}
