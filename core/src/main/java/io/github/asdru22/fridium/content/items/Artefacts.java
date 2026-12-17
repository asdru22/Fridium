package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.combat.artefacts.PlantTotem;
import io.github.asdru22.fridium.combat.artefacts.ShootBolt;
import io.github.asdru22.fridium.combat.artefacts.Taunt;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Items worn around the neck. A passive one only gives bonuses; an active one is also used with the artefact key
 * ({@link ItemDef#artefact}).
 */
public final class Artefacts {
    /**
     * Self-cast: taunts foes nearby into chasing its wearer alone.
     */
    public static final ItemDef AMULET = ItemDef.artefact("amulet", Sprites.ITEMS_AMULET, Rarity.LEGENDARY, 2,
        new ItemDef.Activation(new Taunt(10, 6), 15, false),
        Bonus.flat(Stat.MAX_HEALTH, 30),
        Bonus.percent(Stat.DAMAGE, 40));
    /**
     * Aimed: shoots a bolt toward the cursor.
     */
    public static final ItemDef STORM_ORB = ItemDef.artefact("storm_orb", Sprites.ITEMS_AMULET, Rarity.RARE,
        1, new ItemDef.Activation(new ShootBolt(Projectiles.BOLT, 14, 25, 0.5f), 3, true),
        Bonus.flat(Stat.MAX_MANA, 10));
    /**
     * Self-cast: heals its wearer and allies nearby.
     */
    public static final ItemDef MENDING_CHARM = ItemDef.artefact("mending_charm", Sprites.ITEMS_AMULET,
        Rarity.RARE, 1, new ItemDef.Activation(new HealBurst(30, 3), 12, false),
        Bonus.flat(Stat.MAX_HEALTH, 10));
    /**
     * Self-cast: plants a shield totem whose dome gives allies inside it defense.
     */
    public static final ItemDef SHIELD_AMULET = ItemDef.artefact("shield_amulet", Sprites.ITEMS_AMULET, Rarity.RARE,
        1, new ItemDef.Activation(new PlantTotem(Totems.SHIELD), 25, false),
        Bonus.flat(Stat.MAX_HEALTH, 15));

    private Artefacts() {
    }
}
