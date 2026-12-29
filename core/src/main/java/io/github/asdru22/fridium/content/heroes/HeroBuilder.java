package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.BaseStats;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Builds a {@link HeroDef}, started by {@link HeroDef#builder}. Every part must be set but the stats, which start with
 * what every hero has alike ({@link HeroDef#COIN_PICKUP_RANGE}, {@link HeroDef#MOVE_SPEED},
 * {@link HeroDef#JUMP_STRENGTH}); {@link #stat} sets more or overrides them.
 */
final class HeroBuilder {
    private final HeroClass heroClass;
    private SpriteRef look;
    private SpriteRef cursor;
    private Set<ItemType> weapons;
    private SpriteRef weaponSlot;
    private ItemDef starterWeapon;
    private final Map<Stat, Double> stats = new EnumMap<>(Stat.class);
    private Hit.Kind attackKind;
    private ActorSounds sounds;
    private BiConsumer<Entity, InventoryComponent> attack;

    HeroBuilder(HeroClass heroClass) {
        this.heroClass = heroClass;
        stats.put(Stat.COIN_PICKUP_RANGE, HeroDef.COIN_PICKUP_RANGE);
        stats.put(Stat.MOVE_SPEED, (double) HeroDef.MOVE_SPEED);
        stats.put(Stat.JUMP_STRENGTH, (double) HeroDef.JUMP_STRENGTH);
    }

    HeroBuilder look(SpriteRef look) {
        this.look = look;
        return this;
    }

    HeroBuilder cursor(SpriteRef cursor) {
        this.cursor = cursor;
        return this;
    }

    /**
     * The kinds of weapon it may equip.
     */
    HeroBuilder weapons(ItemType... weapons) {
        this.weapons = Set.of(weapons);
        return this;
    }

    HeroBuilder weaponSlot(SpriteRef weaponSlot) {
        this.weaponSlot = weaponSlot;
        return this;
    }

    HeroBuilder starterWeapon(ItemDef starterWeapon) {
        this.starterWeapon = starterWeapon;
        return this;
    }

    /**
     * Sets the base value of {@code stat}.
     */
    HeroBuilder stat(Stat stat, double value) {
        stats.put(stat, value);
        return this;
    }

    HeroBuilder attackKind(Hit.Kind attackKind) {
        this.attackKind = attackKind;
        return this;
    }

    HeroBuilder sounds(ActorSounds sounds) {
        this.sounds = sounds;
        return this;
    }

    /**
     * What adds the component that makes its left click attack, given the hero and its inventory.
     */
    HeroBuilder attack(BiConsumer<Entity, InventoryComponent> attack) {
        this.attack = attack;
        return this;
    }

    /**
     * The hero, registered in {@link Heroes}: only call it for a constant there.
     *
     * @throws NullPointerException if a part is missing
     */
    HeroDef register() {
        Objects.requireNonNull(look, heroClass + ": no look");
        Objects.requireNonNull(cursor, heroClass + ": no cursor");
        Objects.requireNonNull(weapons, heroClass + ": no weapons");
        Objects.requireNonNull(weaponSlot, heroClass + ": no weapon slot");
        Objects.requireNonNull(starterWeapon, heroClass + ": no starter weapon");
        Objects.requireNonNull(attackKind, heroClass + ": no attack kind");
        Objects.requireNonNull(sounds, heroClass + ": no sounds");
        Objects.requireNonNull(attack, heroClass + ": no attack");
        return Heroes.REGISTRY.register(new HeroDef(heroClass, look, cursor, weapons, weaponSlot, starterWeapon,
            new BaseStats(stats), attackKind, sounds, attack));
    }
}
