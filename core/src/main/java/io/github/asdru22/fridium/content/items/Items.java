package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.content.items.Item.Bonus;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every item in the game, as a constant each, and by {@link Item#id} for what arrives over the network. Add a new item
 * here to make it known to both server and clients.
 */
public final class Items {
    private static final Map<String, Item> BY_ID = new LinkedHashMap<>();

    /**
     * A 120-degree sweep.
     */
    public static final Item DULL_SWORD = register(
        Item.of("dull_sword", "Dull Sword", Sprites.ITEMS_DULL_SWORD, ItemType.SWORD,
            Bonus.flat(Stat.RANGE, 1.5),
            Bonus.flat(Stat.KNOCKBACK, 0.4),
            Bonus.flat(Stat.ATTACK_SPEED, 1.1))
            .withShape(new AttackShape.Arc(120)));
    /**
     * A narrow, long pierce that pushes harder than the {@link #DULL_SWORD}, and is faster: a thrust every 0.4 s.
     */
    public static final Item SPEAR = register(
        Item.of("spear", "Spear", Sprites.MISSING, ItemType.SPEAR,
            Bonus.flat(Stat.RANGE, 3),
            Bonus.flat(Stat.KNOCKBACK, 0.8),
            Bonus.flat(Stat.ATTACK_SPEED, 2.5))
            .withShape(new AttackShape.Line(0.6f)));
    /**
     * Shoots arrows: {@link Stat#RANGE} is how far they fly, {@link Stat#KNOCKBACK} how hard they push and
     * {@link Stat#ATTACK_SPEED} how many are shot per second.
     */
    public static final Item BOW = register(
        Item.of("bow", "Bow", Sprites.MISSING, ItemType.BOW,
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.KNOCKBACK, 0.2),
            Bonus.flat(Stat.ATTACK_SPEED, 1.2)));
    public static final Item HELMET = register(
        Item.of("helmet", "Iron Helmet", Sprites.MISSING, ItemType.HELMET,
            Bonus.flat(Stat.DEFENSE, 2),
            Bonus.flat(Stat.MAX_HEALTH, 10)));
    public static final Item CHESTPLATE = register(
        Item.of("chestplate", "Iron Chestplate", Sprites.MISSING, ItemType.CHESTPLATE,
            Bonus.flat(Stat.DEFENSE, 4),
            Bonus.flat(Stat.MAX_HEALTH, 25)));
    public static final Item BOOTS = register(
        Item.of("boots", "Leather Boots", Sprites.MISSING, ItemType.BOOTS,
            Bonus.flat(Stat.DEFENSE, 1),
            Bonus.flat(Stat.DODGE_CHANCE, 0.05)));
    public static final Item AMULET = register(
        Item.of("amulet", "Amulet", Sprites.MISSING, ItemType.AMULET,
            Bonus.flat(Stat.MAX_HEALTH, 30),
            Bonus.percent(Stat.DAMAGE, 40)));

    private Items() {
    }

    private static Item register(Item item) {
        if (BY_ID.put(item.id(), item) != null) throw new IllegalStateException("Duplicate item id " + item.id());
        return item;
    }

    /**
     * The item with {@code id}, for the network and saved data, where an id is all there is; code names items by their
     * constants above. Null for null.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static Item get(String id) {
        if (id == null) return null;
        var item = BY_ID.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown item " + id);
        return item;
    }

    public static Collection<Item> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
