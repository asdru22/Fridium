package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * What makes one {@link HeroClass} its own character: data only, built into an entity by
 * {@link io.github.asdru22.fridium.entities.Hero#spawn}. Everything every hero shares, such as walking and aiming, is
 * there, not here.
 *
 * @param heroClass  the class a player picks to get it
 * @param look       the strip of {@code characters/} clients draw it with
 * @param cursor     the {@code ui/} sprite its player aims with, centred on the mouse
 * @param weapons    the kinds of weapon it may equip; armor and amulets suit every hero
 * @param weaponSlot the silhouette its inventory shows in the empty weapon slot
 * @param starterWeapon the weapon a new hero wears in a basic start, plain; one of {@code weapons}
 * @param stats      starting stats before items and skills; {@link #of} adds what every hero has alike
 * @param attackKind kind of hit its basic attack lands
 * @param attack     adds the component that makes its left click attack, given the hero and its inventory, whose weapon
 *                   it may read
 */
public record HeroDef(HeroClass heroClass, SpriteRef look, SpriteRef cursor, Set<ItemType> weapons, SpriteRef weaponSlot,
                      ItemDef starterWeapon, Map<Stat, Double> stats, Hit.Kind attackKind,
                      BiConsumer<Entity, InventoryComponent> attack) {
    public HeroDef {
        if (!weapons.contains(starterWeapon.type()))
            throw new IllegalArgumentException(heroClass + " cannot use its starter weapon " + starterWeapon.id());
    }

    /**
     * Every hero's {@link Stat#COIN_PICKUP_RANGE} before items: about twice the footprint on the floor.
     */
    private static final double COIN_PICKUP_RANGE = 2 * (Collision.RADIUS + 0.2f);
    /**
     * {@link Stat#MOVE_SPEED} before items of a hero whose stats set none, in tiles per second.
     */
    public static final float MOVE_SPEED = 4;
    /**
     * Every hero's {@link Stat#JUMP_STRENGTH} before items, in tiles per second upward.
     */
    public static final float JUMP_STRENGTH = 9;

    /**
     * A hero that registers itself in {@link Heroes}, so only call it for a constant there.
     */
    static HeroDef of(HeroClass heroClass, SpriteRef look, SpriteRef cursor, Set<ItemType> weapons, SpriteRef weaponSlot,
                      ItemDef starterWeapon, Map<Stat, Double> stats, Hit.Kind attackKind,
                      BiConsumer<Entity, InventoryComponent> attack) {
        var all = new EnumMap<Stat, Double>(Stat.class);
        all.put(Stat.COIN_PICKUP_RANGE, COIN_PICKUP_RANGE);
        all.put(Stat.MOVE_SPEED, (double) MOVE_SPEED);
        all.put(Stat.JUMP_STRENGTH, (double) JUMP_STRENGTH);
        all.putAll(stats);
        return Heroes.REGISTRY.register(new HeroDef(heroClass, look, cursor, Set.copyOf(weapons), weaponSlot, starterWeapon, all,
            attackKind, attack));
    }

    /**
     * Whether this hero may equip items of {@code type}. Any item can still be carried in the bag.
     */
    public boolean canUse(ItemType type) {
        return !type.fits(EquipSlot.WEAPON) || weapons.contains(type);
    }

    /**
     * The silhouette this hero's inventory shows in its empty {@code slot}: shared for armor, its own for the weapon.
     */
    public SpriteRef emptySlot(EquipSlot slot) {
        return slot == EquipSlot.WEAPON ? weaponSlot : slot.empty;
    }

    /**
     * A fresh {@link StatsComponent} with {@link #stats}: stats belong to one hero, so each spawn gets its own.
     */
    public StatsComponent newStats() {
        var result = new StatsComponent();
        stats.forEach(result::with);
        return result;
    }
}
