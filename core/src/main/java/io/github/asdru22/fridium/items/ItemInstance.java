package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.ArrayList;
import java.util.List;

/**
 * One item a player holds or that lies in the world: what it is, and what was done to it since, such as its
 * enchantments. Immutable: changing it means a new instance in its place. Two plain items of the same {@link ItemDef}
 * are equal.
 *
 * @param def      what item it is
 * @param enchants at most {@link #MAX_ENCHANTS}, each a different enchantment, in the order they were applied
 */
public record ItemInstance(ItemDef def, List<Enchant> enchants) implements Equippable {
    /**
     * Different enchantments one item can hold.
     */
    public static final int MAX_ENCHANTS = 3;

    public ItemInstance {
        if (def == null) throw new IllegalArgumentException("No item");
        enchants = List.copyOf(enchants);
        if (enchants.size() > MAX_ENCHANTS) throw new IllegalArgumentException(def.id() + ": too many enchantments");
    }

    /**
     * {@code def} as loot, chests and starting kits give it: no enchantment.
     */
    public static ItemInstance plain(ItemDef def) {
        return new ItemInstance(def, List.of());
    }

    /**
     * Whether {@link #withEnchant} accepts {@code enchantment}: the item already has it, or has room for another and
     * holds none it is incompatible with ({@link Enchantments#compatible}).
     */
    public boolean canEnchant(EnchantmentDef enchantment) {
        if (level(enchantment) > 0) return true;
        return enchants.size() < MAX_ENCHANTS && conflict(enchantment) == null;
    }

    /**
     * The enchantment on this item that {@code enchantment} cannot share it with, or null if there is none: for telling
     * the player why enchanting was refused.
     */
    public EnchantmentDef conflict(EnchantmentDef enchantment) {
        for (var e : enchants) if (!Enchantments.compatible(e.def(), enchantment)) return e.def();
        return null;
    }

    /**
     * The level of {@code enchantment} on this item, 0 without it.
     */
    public int level(EnchantmentDef enchantment) {
        for (var e : enchants) if (e.def() == enchantment) return e.level();
        return 0;
    }

    /**
     * This item with {@code enchant} added, or in place of the same enchantment at another level. The level is capped at
     * the enchantment's {@link EnchantmentDef#maxLevel}.
     *
     * @throws IllegalStateException if the item already holds {@link #MAX_ENCHANTS} others, or one incompatible with it:
     *                               check {@link #canEnchant}
     */
    public ItemInstance withEnchant(Enchant enchant) {
        if (!canEnchant(enchant.def())) throw new IllegalStateException(def.id() + " cannot take " + enchant.def().id());
        var capped = new Enchant(enchant.def(), Math.min(enchant.level(), enchant.def().maxLevel()));
        var next = new ArrayList<Enchant>(enchants.size() + 1);
        boolean replaced = false;
        for (var e : enchants) {
            if (e.def() == capped.def()) {
                next.add(capped);
                replaced = true;
            } else next.add(e);
        }
        if (!replaced) next.add(capped);
        return new ItemInstance(def, next);
    }

    /**
     * Same as its {@link ItemDef}: one item per slot, so its modifiers are removed together on unequip.
     */
    @Override
    public Source source() {
        return def.source();
    }

    @Override
    public StatNode stats() {
        return def.stats();
    }

    /**
     * What is sent over the network for it.
     */
    public Protocol.ItemData toData() {
        var data = new Protocol.ItemData();
        data.id = def.id();
        data.enchants = new String[enchants.size()];
        data.levels = new int[enchants.size()];
        for (int i = 0; i < enchants.size(); i++) {
            data.enchants[i] = enchants.get(i).def().id();
            data.levels[i] = enchants.get(i).level();
        }
        return data;
    }

    /**
     * The item {@code data} describes, or null for null (an empty cell).
     *
     * @throws IllegalArgumentException for an unknown item or enchantment id
     */
    public static ItemInstance of(Protocol.ItemData data) {
        if (data == null) return null;
        var enchants = new ArrayList<Enchant>();
        if (data.enchants != null) {
            for (int i = 0; i < data.enchants.length; i++)
                enchants.add(new Enchant(Enchantments.get(data.enchants[i]), data.levels[i]));
        }
        return new ItemInstance(Items.get(data.id), enchants);
    }
}
