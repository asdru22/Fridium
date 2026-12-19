package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.combat.artefacts.PlantTotem;
import io.github.asdru22.fridium.combat.artefacts.ShootBolt;
import io.github.asdru22.fridium.combat.artefacts.Taunt;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn around the neck. A passive one only gives bonuses; an active one is also used with the artefact key
 * ({@link ItemBuilder#activation}).
 */
public final class Artefacts {
    /**
     * Self-cast: taunts foes nearby into chasing its wearer alone.
     */
    public static final ItemDef AMULET = ItemDef.builder("amulet")
        .sprite(Sprites.ITEMS_AMULET)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.LEGENDARY)
        .level(2)
        .activation(new ItemDef.Activation(new Taunt(10, 6), 15, false))
        .bonuses(
            Bonus.flat(Stat.MAX_HEALTH, 30),
            Bonus.percent(Stat.DAMAGE, 40))
        .register();
    /**
     * Aimed: shoots a bolt toward the cursor.
     */
    public static final ItemDef STORM_ORB = ItemDef.builder("storm_orb")
        .sprite(Sprites.ITEMS_AMULET)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .level(1)
        .activation(new ItemDef.Activation(new ShootBolt(Projectiles.BOLT, 14, 25, 0.5f), 3, true))
        .bonuses(Bonus.flat(Stat.MAX_MANA, 10))
        .register();
    /**
     * Self-cast: heals its wearer and allies nearby.
     */
    public static final ItemDef MENDING_CHARM = ItemDef.builder("mending_charm")
        .sprite(Sprites.ITEMS_AMULET)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .level(1)
        .activation(new ItemDef.Activation(new HealBurst(30, 3), 12, false))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 10))
        .register();
    /**
     * Self-cast: plants a shield totem whose dome gives allies inside it defense.
     */
    public static final ItemDef SHIELD_AMULET = ItemDef.builder("shield_amulet")
        .sprite(Sprites.ITEMS_AMULET)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .level(1)
        .activation(new ItemDef.Activation(new PlantTotem(Totems.SHIELD), 25, false))
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 15))
        .register();

    private Artefacts() {
    }
}
