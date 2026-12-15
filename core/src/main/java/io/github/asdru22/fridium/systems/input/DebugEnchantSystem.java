package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;

/**
 * Client side, for playtests: F1 to F4 enchant the worn weapon, helmet, chestplate and boots with a test enchantment,
 * one level higher on each press, through {@link Protocol.DebugEnchant}. Only a playtest server acts on it; until an
 * NPC offers enchanting, this is how to try enchantments in game. With shift, F3 puts thorns on the chestplate and F4
 * protection on the boots, to try {@link Enchantments#compatible incompatible} enchantments on one item.
 */
public final class DebugEnchantSystem implements GameSystem {
    /**
     * {@code key} enchants {@code slot} with {@code enchant}, or {@code shifted} with shift held.
     */
    private record Binding(int key, EquipSlot slot, EnchantmentDef enchant, EnchantmentDef shifted) {
    }

    private static final List<Binding> BINDINGS = List.of(
        new Binding(Keys.F1, EquipSlot.WEAPON, Enchantments.LEECH, Enchantments.LEECH),
        new Binding(Keys.F2, EquipSlot.HELMET, Enchantments.GROWTH, Enchantments.GROWTH),
        new Binding(Keys.F3, EquipSlot.CHESTPLATE, Enchantments.PROTECTION, Enchantments.THORNS),
        new Binding(Keys.F4, EquipSlot.BOOTS, Enchantments.THORNS, Enchantments.PROTECTION));

    private final GameClient client;

    private static boolean shift() {
        return Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT);
    }

    public DebugEnchantSystem(GameClient client) {
        this.client = client;
    }

    @Override
    public void update(World world, float delta) {
        for (var binding : BINDINGS) {
            if (!Gdx.input.isKeyJustPressed(binding.key)) continue;
            var message = new Protocol.DebugEnchant();
            message.cell = InventoryComponent.slotCell(binding.slot);
            message.enchant = (shift() ? binding.shifted : binding.enchant).id();
            client.send(message);
        }
    }
}
