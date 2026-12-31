package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.artefacts.GrantEffect;
import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.combat.artefacts.PlantTotem;
import io.github.asdru22.fridium.combat.artefacts.ShootBolt;
import io.github.asdru22.fridium.combat.artefacts.SlowField;
import io.github.asdru22.fridium.combat.artefacts.SummonPet;
import io.github.asdru22.fridium.combat.artefacts.Taunt;
import io.github.asdru22.fridium.combat.perks.Devour;
import io.github.asdru22.fridium.combat.perks.Outnumbered;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;

/**
 * Items worn around the neck. A passive one works by being worn; an active one is also used with the artefact key
 * ({@link ItemBuilder#activation}).
 */
public final class Artefacts {
    /**
     * Passive: health, more of it than any other artefact gives on the side.
     */
    public static final ItemDef RUBY_RING = ItemDef.builder("ruby_ring")
        .sprite(Sprites.ITEMS_RUBY_RING)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.COMMON)
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 40))
        .register();
    /**
     * Passive: mana, more of it than any other artefact gives on the side.
     */
    public static final ItemDef SAPPHIRE_RING = ItemDef.builder("sapphire_ring")
        .sprite(Sprites.ITEMS_SAPPHIRE_RING)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.COMMON)
        .bonuses(Bonus.flat(Stat.MAX_MANA, 40))
        .register();
    /**
     * Passive: more critical hits.
     */
    public static final ItemDef WHETSTONE = ItemDef.builder("whetstone")
        .sprite(Sprites.ITEMS_WHETSTONE)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.COMMON)
        .bonuses(Bonus.flat(Stat.CRIT_CHANCE, 0.12))
        .register();

    /**
     * Aimed: shoots a bolt toward the cursor.
     */
    public static final ItemDef STORM_ORB = ItemDef.builder("storm_orb")
        .sprite(Sprites.ITEMS_STORM_ORB)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new ShootBolt(Projectiles.BOLT, 14, 25, 0.5f), 6, true))
        .bonuses(Bonus.flat(Stat.MAX_MANA, 10))
        .register();
    /**
     * Self-cast: heals its wearer and allies nearby.
     */
    public static final ItemDef MENDING_CHARM = ItemDef.builder("mending_charm")
        .sprite(Sprites.ITEMS_MENDING_CHARM)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new HealBurst(30, new Sphere(3)), 12, false))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 10))
        .register();
    /**
     * Self-cast: plants a shield totem whose dome gives allies inside it defense.
     */
    public static final ItemDef SHIELD_AMULET = ItemDef.builder("shield_amulet")
        .sprite(Sprites.ITEMS_SHIELD_AMULET)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new PlantTotem(Totems.SHIELD), 25, false))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 15))
        .register();

    /**
     * Self-cast: plants a totem that shoots the nearest foe.
     */
    public static final ItemDef SENTRY_IDOL = ItemDef.builder("sentry_idol")
        .sprite(Sprites.ITEMS_SENTRY_IDOL)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new PlantTotem(Totems.SENTRY), 18, false, 30))
        .bonuses(
            Bonus.flat(Stat.MAX_MANA, 15))
        .register();
    /**
     * Self-cast: plants a totem that heals allies around it.
     */
    public static final ItemDef LIFE_SEED = ItemDef.builder("life_seed")
        .sprite(Sprites.ITEMS_LIFE_SEED)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new PlantTotem(Totems.HEALING), 20, false, 35))
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 20))
        .register();
    /**
     * Self-cast: hides its wearer from foes it has not hit.
     */
    public static final ItemDef SHADOW_CLOAK = ItemDef.builder("shadow_cloak")
        .sprite(Sprites.ITEMS_SHADOW_CLOAK)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.EPIC)
        .activation(new ItemDef.Activation(new GrantEffect(Effects.INVISIBLE, 4, null), 20, false, 20))
        .bonuses(
            Bonus.flat(Stat.MOVE_SPEED, 0.2))
        .register();
    /**
     * Self-cast: rallies its wearer and allies nearby, who hit harder for a while.
     */
    public static final ItemDef WAR_HORN = ItemDef.builder("war_horn")
        .sprite(Sprites.ITEMS_WAR_HORN)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new GrantEffect(Effects.STRENGTH, 6, new Sphere(5)), 20, false, 30))
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 25))
        .register();
    /**
     * Aimed: hurls a great fireball that bursts over everyone near whom it hits.
     */
    public static final ItemDef METEOR_SHARD = ItemDef.builder("meteor_shard")
        .sprite(Sprites.ITEMS_METEOR_SHARD)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.EPIC)
        .activation(new ItemDef.Activation(new ShootBolt(Projectiles.FIREBALL.scaled(1.5f).splash(2), 11, 45, 0.8f), 9, true, 30))
        .bonuses(
            Bonus.percent(Stat.ABILITY_DAMAGE, 25))
        .register();

    /**
     * Self-cast: its wearer walks much faster for a moment.
     */
    public static final ItemDef SWIFT_FEATHER = ItemDef.builder("swift_feather")
        .sprite(Sprites.ITEMS_SWIFT_FEATHER)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .activation(new ItemDef.Activation(new GrantEffect(Effects.SWIFT, 3, null), 12, false))
        .bonuses(Bonus.flat(Stat.MOVE_SPEED, 0.2))
        .register();
    /**
     * Self-cast: calls a spirit wolf that fights for its wearer for as long as it is worn.
     */
    public static final ItemDef WOLF_WHISTLE = ItemDef.builder("wolf_whistle")
        .sprite(Sprites.ITEMS_WOLF_WHISTLE)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.EPIC)
        .activation(new ItemDef.Activation(new SummonPet(Pets.WOLF), 25, false, 30))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 10))
        .register();
    /**
     * Self-cast: calls a siamese cat that fights for its wearer for as long as it is worn.
     */
    public static final ItemDef WOODEN_SPOON = ItemDef.builder("wooden_spoon")
        .sprite(Sprites.ITEMS_WOODEN_SPOON)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.EPIC)
        .activation(new ItemDef.Activation(new SummonPet(Pets.SIAMESE_CAT), 25, false, 30))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 10))
        .register();
    /**
     * Passive: its wearer's kills heal it, the more the higher its level.
     */
    public static final ItemDef VAMPIRE_FANG = ItemDef.builder("vampire_fang")
        .sprite(Sprites.ITEMS_VAMPIRE_FANG)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.EPIC)
        .perks(level -> List.of(new Devour(12 * ItemGrowth.health(level))))
        .described()
        .register();
    /**
     * Passive: one more jump in the air.
     */
    public static final ItemDef CLOUD_CHARM = ItemDef.builder("cloud_charm")
        .sprite(Sprites.ITEMS_CLOUD_CHARM)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.EPIC)
        .bonuses(Bonus.flat(Stat.AIR_JUMPS, 1))
        .described()
        .register();
    /**
     * Self-cast: taunts foes nearby into chasing its wearer alone. Worn, it makes them stronger the more foes are close.
     */
    public static final ItemDef CHAMPIONS_AMULET = ItemDef.builder("champions_amulet")
        .sprite(Sprites.ITEMS_CHAMPIONS_AMULET)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.LEGENDARY)
        .perk(new Outnumbered(8, new Sphere(3), 40))
        .activation(new ItemDef.Activation(new Taunt(new Sphere(10), 6), 15, false))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 20))
        .register();
    /**
     * Self-cast: slows foes and their projectiles around where it was used.
     */
    public static final ItemDef HOURGLASS = ItemDef.builder("hourglass")
        .sprite(Sprites.ITEMS_HOURGLASS)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.LEGENDARY)
        .activation(new ItemDef.Activation(new SlowField(Effects.SLOWED, Effects.SLOWED_PACE, new Sphere(4), 4), 25, false, 30))
        .bonuses(Bonus.flat(Stat.MAX_MANA, 15))
        .register();

    private Artefacts() {
    }
}
