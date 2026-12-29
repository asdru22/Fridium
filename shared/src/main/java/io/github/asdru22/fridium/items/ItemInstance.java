package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.stats.StatGiver;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * One item a player holds or that lies in the world: what it is, how strong a copy, and what was done to it since, such as its
 * enchantments and what an enchanter offers for it. Immutable: changing it means a new instance in its place, which is
 * how its offers go with it wherever it goes. Two items are equal if nothing tells them apart: plain ones of the same
 * {@link ItemDef} and level are, until an enchanter saw one, as its offers are its own. What only asks which item it is, such as
 * wearing one twice or a set, compares {@link #def}.
 *
 * @param def      what item it is
 * @param level    the depth it dropped at, or the one a blacksmith {@link #raised raised} it to, from 1: its damage and
 *                 health grow with it ({@link ItemGrowth}), and so do the
 *                 enchantments on it that give fixed amounts
 * @param enchants at most {@link #MAX_ENCHANTS}, each a different enchantment, in the order they were applied
 * @param offers   what an enchanter sells for it, or null while none saw it: unlike {@link Offers} with nothing left,
 *                 it will get some
 */
public record ItemInstance(ItemDef def, int level, List<Enchant> enchants, Offers offers) implements StatGiver {
    /**
     * Different enchantments one item can hold.
     */
    public static final int MAX_ENCHANTS = 3;

    public ItemInstance {
        if (def == null) throw new IllegalArgumentException("No item");
        if (level < 1) throw new IllegalArgumentException(def.id() + ": level " + level + " below 1");
        enchants = List.copyOf(enchants);
        if (enchants.size() > MAX_ENCHANTS) throw new IllegalArgumentException(def.id() + ": too many enchantments");
    }

    /**
     * {@code def} at {@code level} as loot, chests, merchants and starting kits give it: no enchantment, and never seen by
     * an enchanter.
     *
     * @throws IllegalArgumentException for a level below 1
     */
    public static ItemInstance plain(ItemDef def, int level) {
        return new ItemInstance(def, level, List.of(), null);
    }

    /**
     * A {@link #plain(ItemDef, int) plain} item of level 1, such as a new hero's weapon.
     */
    public static ItemInstance plain(ItemDef def) {
        return plain(def, 1);
    }

    /**
     * Whether {@link #withEnchant} accepts {@code enchantment}: the item already has it, or is of a kind that can hold
     * it ({@link EnchantmentDef#fits}), has room for another and holds none it is incompatible with
     * ({@link Enchantments#compatible}).
     */
    public boolean canEnchant(EnchantmentDef enchantment) {
        if (level(enchantment) > 0) return true;
        return enchantment.fits(def.type()) && enchants.size() < MAX_ENCHANTS && conflict(enchantment) == null;
    }

    /**
     * Whether {@code enchant} would make this item better: it can take it, and has none of it or a lower level.
     */
    private boolean improvedBy(Enchant enchant) {
        return canEnchant(enchant.def()) && enchant.level() > level(enchant.def());
    }

    /**
     * This item as an enchanter saw it: with offers rolled from {@code seed}, or as it is if it has had offers since an
     * earlier visit, even with nothing left among them.
     */
    public ItemInstance seen(long seed) {
        return offers != null ? this : new ItemInstance(def, level, enchants, OfferRoll.of(this, seed));
    }

    /**
     * Its offer number {@code index}, from 0, if {@code ticket} is that of its offers now ({@link Offers#ticket}):
     * empty for one made to another item or before the last purchase.
     */
    public Optional<Enchant> offer(int index, int ticket) {
        if (offers == null || offers.ticket() != ticket || index < 0 || index >= offers.list().size())
            return Optional.empty();
        return Optional.of(offers.list().get(index)).filter(this::improvedBy);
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
     * the enchantment's {@link EnchantmentDef#maxLevel}. An item an enchanter saw gets new offers, as the old ones
     * were for the item as it was.
     *
     * @throws IllegalStateException if the item is of a kind that cannot hold it, already holds {@link #MAX_ENCHANTS}
     *                               others, or one incompatible with it: check {@link #canEnchant}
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
        var enchanted = new ItemInstance(def, level, next, null);
        return offers == null ? enchanted : enchanted.seen(offers.next());
    }

    /**
     * This item brought up to {@code to}, as a blacksmith does. It keeps its enchantments, which grow with it, and what an
     * enchanter offers for it, none included: raising it never makes other offers.
     *
     * @throws IllegalArgumentException if it has that level or a higher one already: an item never goes down
     */
    public ItemInstance raised(int to) {
        if (to <= level) throw new IllegalArgumentException(def.id() + ": level " + level + " is not below " + to);
        return new ItemInstance(def, to, enchants, offers);
    }

    /**
     * Whether {@code data}, from a client, is this item as {@link #toData} tells it: what the player saw is still what is
     * here. Nothing but a twin no player could tell from it is taken for it. Any nonsense, null included, is not.
     */
    public boolean shownAs(Protocol.ItemData data) {
        var now = toData();
        return data != null && now.id.equals(data.id) && now.level == data.level && now.ticket == data.ticket
            && Arrays.equals(now.enchants, data.enchants) && Arrays.equals(now.levels, data.levels)
            && Arrays.equals(now.offers, data.offers) && Arrays.equals(now.offerLevels, data.offerLevels);
    }

    /**
     * Same as its {@link ItemDef}: one item per slot, so its modifiers are removed together on unequip.
     */
    @Override
    public Source source() {
        return def.source();
    }

    /**
     * What it gives at its level, without its enchantments.
     */
    @Override
    public StatNode stats() {
        return def.stats(level);
    }

    /**
     * What it does at its level, for an artefact ({@link ItemDef#description}).
     */
    public Description description() {
        return def.description(level);
    }

    /**
     * What is sent over the network for it: everything but {@link Offers#next}, which would tell its owner what comes
     * after a purchase. A save keeps that too ({@link io.github.asdru22.fridium.server.save.SavedItem}).
     */
    public Protocol.ItemData toData() {
        var data = new Protocol.ItemData();
        data.id = def.id();
        data.level = level;
        data.enchants = new String[enchants.size()];
        data.levels = new int[enchants.size()];
        for (int i = 0; i < enchants.size(); i++) {
            data.enchants[i] = enchants.get(i).def().id();
            data.levels[i] = enchants.get(i).level();
        }
        if (offers == null) return data;
        data.offers = offers.list().stream().map(e -> e.def().id()).toArray(String[]::new);
        data.offerLevels = offers.list().stream().mapToInt(Enchant::level).toArray();
        data.ticket = offers.ticket();
        return data;
    }

    /**
     * The item {@code data} describes, or null for null (an empty cell): a client's copy, which can show offers but not
     * roll the next.
     *
     * @throws IllegalArgumentException for an unknown item or enchantment id, or a level below 1
     */
    public static ItemInstance of(Protocol.ItemData data) {
        if (data == null) return null;
        var offers = data.offers == null ? null : new Offers(enchants(data.offers, data.offerLevels), data.ticket, 0);
        return new ItemInstance(Items.get(data.id), data.level, enchants(data.enchants, data.levels), offers);
    }

    /**
     * The enchantment of each of {@code ids}, at the level at the same index; none for null.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static List<Enchant> enchants(String[] ids, int[] levels) {
        var enchants = new ArrayList<Enchant>();
        if (ids != null)
            for (int i = 0; i < ids.length; i++) enchants.add(new Enchant(Enchantments.get(ids[i]), levels[i]));
        return enchants;
    }
}
